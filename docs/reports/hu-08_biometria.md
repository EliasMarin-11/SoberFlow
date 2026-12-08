# Informe Técnico de Seguridad Biométrica: Integración de BiometricPrompt y Bloqueo de Acceso en SoberFlow

En aplicaciones de bienestar personal y seguimiento de hábitos como **SoberFlow**, la privacidad de los datos locales es un pilar fundamental. En la historia de usuario **HU-08** (Issue `#12`), se ha diseñado, implementado y validado el mecanismo nativo de desbloqueo por huella dactilar mediante **`androidx.biometric.BiometricPrompt`**, conectado de forma reactiva con las preferencias almacenadas en **Jetpack DataStore** (`TECH-04`).

Este documento detalla los fundamentos de la API biométrica moderna de Android, la configuración de dependencias, la arquitectura desacoplada por capas, el motivo técnico de migrar `MainActivity` a `FragmentActivity` y la estrategia de pruebas unitarias y validación en emulador.

## 1. Fundamentos Tecnológicos de la Biometría en Android

### 1.1. De `FingerprintManager` a `androidx.biometric.BiometricPrompt`

En versiones antiguas de Android se utilizaba `FingerprintManager`, una API que exigía a cada desarrollador diseñar su propio diálogo de huella y gestionar las diferencias entre fabricantes. Esta API quedó obsoleta en favor de **`androidx.biometric.BiometricPrompt`**, que aporta:

* **Interfaz nativa y homogénea**: El sistema operativo renderiza el diálogo de autenticación, evitando que aplicaciones maliciosas suplanten la pantalla de huella y garantizando coherencia visual con Android.
* **Compatibilidad hacia atrás**: La librería Jetpack (`androidx.biometric:biometric:1.1.0`) unifica el comportamiento desde `minSdk = 24` hasta `targetSdk = 37`.
* **Sin permisos adicionales en el Manifiesto**: La propia librería gestiona internamente el permiso `USE_BIOMETRIC`, por lo que no es necesario modificar `AndroidManifest.xml`.

### 1.2. Uso de `BIOMETRIC_WEAK` y requisito de `FragmentActivity`

* **Nivel de autenticador (`BIOMETRIC_WEAK`)**: Se ha seleccionado `BiometricManager.Authenticators.BIOMETRIC_WEAK` para asegurar compatibilidad total en dispositivos con APIs 24–29 y 30+, evitando excepciones `IllegalArgumentException` que ocurren al combinar autenticadores incompatibles en versiones antiguas.
* **Por qué `MainActivity` hereda de `FragmentActivity`**: `BiometricPrompt` requiere obligatoriamente una `FragmentActivity` (o un `Fragment`) en su constructor, ya que utiliza internamente un fragmento invisible gestionado por el sistema para sobrevivir a cambios de configuración (como rotaciones de pantalla) sin perder el estado del diálogo.

## 2. Configuración de Dependencias

Para mantener la coherencia con **Kotlin 2.2.10** y **AGP 9.4.1**, las librerías se registraron en `gradle/libs.versions.toml` y se añadieron a `app/build.gradle.kts` sin alterar Room, KSP ni las versiones de SDK:

* **`androidx-biometric` (`1.1.0`)**: Proporciona `BiometricManager` y `BiometricPrompt`.
* **`androidx-lifecycle-viewmodel-compose`**: Permite instanciar y observar `BiometricLockViewModel` de forma reactiva dentro de Jetpack Compose.

## 3. Capa Biométrica Nativa (`com.example.soberflow.security`)

Para evitar acoplar el código de la interfaz directamente a las clases del framework de Android, se creó un paquete dedicado con tres componentes:

* **`BiometricAuthStatus.kt`**: Enumeración que traduce los códigos numéricos de `BiometricManager.canAuthenticate()` a estados legibles (`AVAILABLE`, `NOT_ENROLLED`, `NO_HARDWARE`, `UNAVAILABLE`).
* **`BiometricAuthResult.kt`**: `sealed interface` que encapsula cualquier desenlace de la lectura de huella (`Success`, `Cancelled`, `Failed`, `Error(val message: String)`, `Unavailable(val reason: String)`).
* **`BiometricAuthManager.kt`**: Wrapper que recibe `FragmentActivity`, comprueba si el dispositivo dispone de huella configurada (`canAuthenticate()`) y lanza el diálogo nativo (`authenticate(...)`) ejecutando los *callbacks* en el hilo principal mediante `ContextCompat.getMainExecutor(activity)`. Traduce los códigos `ERROR_USER_CANCELED` y `ERROR_NEGATIVE_BUTTON` a `Cancelled` para ofrecer mensajes claros al usuario.

## 4. Estado Reactivo y Pantalla de Bloqueo (`ui/screens/biometric`)

### 4.1. Máquina de Estados (`BiometricLockViewModel.kt`)

La lógica de acceso sigue el patrón **MVVM + UDF** (*Unidirectional Data Flow*) mediante un `StateFlow<BiometricGateState>` con tres estados exclusivos:

| Estado | Significado | Comportamiento en UI |
| :--- | :--- | :--- |
| **`Loading`** | Estado inicial mientras DataStore lee `isBiometricEnabled` desde disco. | Muestra una pantalla neutra con `CircularProgressIndicator`, impidiendo cualquier parpadeo de datos privados. |
| **`Locked(errorMessage)`** | La biometría está activa y la sesión actual aún no se ha verificado. | Muestra `BiometricLockScreen` y dispara el diálogo nativo `BiometricPrompt`. |
| **`Unlocked`** | La biometría está desactivada o el usuario validó su huella en esta sesión. | Renderiza el contenido principal de **SoberFlow**. |

**Detalle clave de diseño**: Una vez que el estado alcanza `Unlocked` en la sesión activa, las emisiones posteriores de `userPreferencesFlow` (por ejemplo, si el usuario cambia la divisa o la hora de notificación) no vuelven a bloquear la aplicación inesperadamente.

### 4.2. Interfaz Accesible (`BiometricLockScreen.kt`)

Construida con **Jetpack Compose y Material 3**, cumple con las pautas de accesibilidad **WCAG 2.1 AA**:
* Icono de huella (`Icons.Default.Fingerprint`) con `contentDescription` descriptivo para **TalkBack**.
* Mensajes claros de estado y de error (cancelación, huella no reconocida o sensor no disponible).
* Botón **"Desbloquear con huella"** con altura táctil mínima de `48.dp` para facilitar el reintento manual.

## 5. Integración en el Punto de Entrada (`MainActivity.kt`)

`MainActivity` actúa como la puerta de entrada única de la aplicación:
1. Se migró la herencia de `ComponentActivity` a `FragmentActivity`.
2. Se mantuvieron intactas la solicitud del permiso `POST_NOTIFICATIONS` y la programación de `ReminderScheduler`.
3. Dentro de `setContent`, se conectó `BiometricLockViewModel` con `(application as SoberFlowApp).userPreferencesRepository` y `BiometricAuthManager(this)` a través de un `BiometricGate`:
   * En `Locked`, un `LaunchedEffect` comprueba `canAuthenticate()` y lanza el diálogo biométrico automáticamente una sola vez al entrar.
   * En `Unlocked`, deja el contenedor preparado para alojar la navegación principal (`NavHost`) cuando se integren las pantallas del equipo.

## 6. Estrategia de Pruebas y Validación

### 6.1. Pruebas Unitarias Locales (`BiometricLockViewModelTest.kt`)

Implementadas con **JUnit 4**, `kotlinx-coroutines-test` (`StandardTestDispatcher`, `Dispatchers.setMain` / `resetMain`) y un `UserPreferencesRepository` real respaldado por `PreferenceDataStoreFactory` y `TemporaryFolder`:

* Verifica que con `isBiometricEnabled = false` el flujo pasa directamente a `Unlocked`.
* Verifica que con `isBiometricEnabled = true` el flujo pasa a `Locked`.
* Comprueba que `onAuthResult(BiometricAuthResult.Success)` desbloquea la sesión.
* Comprueba que `Cancelled`, `Failed` y `Error` mantienen el estado `Locked` con su mensaje correspondiente.
* Garantiza que nuevas emisiones de DataStore no rebloquean una sesión ya desbloqueada.

### 6.2. Validación Funcional en Emulador

Se probó en Android Studio con huella virtual configurada (**Extended Controls > Fingerprint**):
* **DataStore vacío (`false`)**: acceso directo sin solicitar huella.
* **Biometría activa (`true`)**: bloqueo inmediato al arrancar, rechazo correcto con huella no registrada (`Finger 2`) y desbloqueo exitoso con huella registrada (`Finger 1`).

## 7. Resumen de Responsabilidades y Arquitectura

| Componente | Archivo / Ruta | Capa | Responsabilidad Principal |
| :--- | :--- | :--- | :--- |
| **Catálogo Gradle** | `gradle/libs.versions.toml` / `app/build.gradle.kts` | Configuración | Declara `androidx-biometric` y `androidx-lifecycle-viewmodel-compose`. |
| **Gestor Biométrico** | `security/BiometricAuthManager.kt` | Seguridad / Nativo | Comprueba hardware/huellas y envuelve `BiometricPrompt`. |
| **Modelos Biométricos** | `security/BiometricAuthResult.kt`, `BiometricAuthStatus.kt` | Seguridad / Modelo | Tipa los estados de disponibilidad y resultados de autenticación. |
| **ViewModel de Bloqueo** | `ui/screens/biometric/BiometricLockViewModel.kt` | Presentación | Coordina DataStore y `BiometricGateState` (`Loading`, `Locked`, `Unlocked`). |
| **Pantalla de Bloqueo** | `ui/screens/biometric/BiometricLockScreen.kt` | UI (Compose M3) | Interfaz accesible de bloqueo y reintento manual. |
| **Actividad Principal** | `MainActivity.kt` | Entrada | Hereda de `FragmentActivity` e integra el `BiometricGate`. |
| **Tests Unitarios** | `test/.../BiometricLockViewModelTest.kt` | Calidad / CI | Valida la máquina de estados en JVM local para GitHub Actions. |

### Conclusión

La implementación de **`[HU-08]`** protege el acceso a **SoberFlow** con autenticación biométrica nativa, sin exponer datos privados durante la carga inicial y dejando una arquitectura modular, accesible y verificada mediante pruebas automatizadas listas para CI.
