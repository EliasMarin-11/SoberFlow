# Informe Técnico de Presentación y Preferencias: Implementación de la Pantalla de Ajustes en SoberFlow

Para que el usuario pueda controlar de forma autónoma su experiencia en **SoberFlow** sin depender de valores fijos en el código, la historia de usuario **HU-07** (Issue `#10`) implementa la **Pantalla de Ajustes (`SettingsScreen`)**. Esta pantalla actúa como la interfaz directa sobre la capa de persistencia reactiva **Jetpack DataStore** (`TECH-04`) y se coordina con la capa de seguridad nativa **`BiometricPrompt`** (`HU-08`).

Este documento detalla la arquitectura **MVVM + UDF** (*Unidirectional Data Flow*), el diseño de la interfaz con **Jetpack Compose y Material 3**, las medidas de accesibilidad **WCAG 2.1 AA** integradas desde el inicio, su conexión en `MainActivity` y la estrategia de pruebas unitarias y validación en emulador.

## 1. Fundamentos de Diseño y Arquitectura Reactiva

La pantalla de Ajustes se ha construido siguiendo tres principios clave de la arquitectura moderna de Android:

* **Flujo Unidireccional de Datos (UDF)**: `SettingsScreen` es un componente *stateless* (sin lógica de negocio ni acceso directo a DataStore). Recibe un objeto inmutable `SettingsUiState` y notifica las acciones del usuario mediante *callbacks* hacia `SettingsViewModel`.
* **Fuente Única de Verdad (*Single Source of Truth*)**: Los controles visuales no mantienen copias locales de las preferencias; reflejan en tiempo real las emisiones de `UserPreferencesRepository.userPreferencesFlow`.
* **Validación Defensiva**: Antes de activar la autenticación biométrica, el `ViewModel` comprueba el estado real del hardware y las huellas registradas (`BiometricAuthStatus`), evitando que el usuario bloquee su propia app en un dispositivo sin biometría configurada.

## 2. Estado y Lógica de Presentación (`ui/screens/settings`)

### 2.1. Modelo de Estado (`SettingsUiState.kt`)

Encapsula en una única `data class` inmutable toda la información necesaria para renderizar la pantalla:

| Campo | Tipo | Valor por defecto | Propósito |
| :--- | :--- | :--- | :--- |
| **`currency`** | `CurrencySymbol` | `CurrencySymbol.EUR` | Moneda activa para mostrar ahorros y estadísticas. |
| **`isBiometricEnabled`** | `Boolean` | `false` | Indica si el bloqueo por huella al abrir la app está activo. |
| **`notificationHour`** | `Int` | `21` | Hora programada para el recordatorio diario (formato 24h). |
| **`notificationMinute`** | `Int` | `0` | Minuto programado para el recordatorio diario. |
| **`isLoading`** | `Boolean` | `true` | Muestra un indicador de carga mientras DataStore emite el primer valor. |
| **`statusMessage`** | `String?` | `null` | Mensaje transitorio para mostrar avisos al usuario en un `Snackbar`. |

### 2.2. ViewModel y Factoría (`SettingsViewModel.kt`)

`SettingsViewModel` recibe `UserPreferencesRepository` (inyectado mediante `SettingsViewModelFactory`) y combina `userPreferencesFlow` con un `MutableStateFlow<String?>` privado para los avisos mediante el operador `combine`, expuesto con `stateIn(..., SharingStarted.WhileSubscribed(5000))`:

* **`onCurrencySelected(currency: CurrencySymbol)`**: Persiste la nueva divisa en DataStore dentro de `viewModelScope`.
* **`onBiometricToggled(enabled: Boolean, biometricStatus: BiometricAuthStatus)`**: Si el usuario intenta activar la huella pero el estado no es `AVAILABLE`, impide la activación y publica un mensaje descriptivo según la causa (`NOT_ENROLLED`, `NO_HARDWARE` o no disponible). Si es válido (o si se desactiva), actualiza DataStore.
* **`onNotificationTimeSelected(hour: Int, minute: Int)`**: Guarda la nueva hora en DataStore capturando posibles `IllegalArgumentException` para informar al usuario en caso de valores fuera de rango.
* **`onStatusMessageShown()`**: Limpia `_statusMessage` tras mostrarse el `Snackbar` para evitar repeticiones al rotar la pantalla.

## 3. Interfaz Material 3 y Accesibilidad (`SettingsScreen.kt`)

Construida sobre un `Scaffold` con `TopAppBar` ("Ajustes") y `SnackbarHost`, la interfaz organiza las preferencias en tres secciones separadas por `HorizontalDivider`:

1. **General (Moneda principal)**: Muestra la descripción del ajuste y una fila de `FilterChip` generados dinámicamente desde `CurrencySymbol.entries` (por ejemplo, `EUR (€)`, `USD ($)`, `GBP (£)`).
2. **Seguridad (Desbloqueo biométrico)**: Fila interactiva con icono `Icons.Default.Fingerprint`, título, subtítulo explicativo y un `Switch` conectado a la validación de `BiometricAuthStatus`.
3. **Notificaciones (Recordatorio diario)**: Muestra la hora actual formateada en `HH:mm` y, al pulsar, despliega un `AlertDialog` con el selector nativo `TimePicker` de Material 3 configurado en formato 24 horas (`is24Hour = true`).

### Cumplimiento WCAG 2.1 AA y Previsualización

* **Áreas táctiles mínimas**: Todas las filas clicables, `FilterChip` y `Switch` incorporan `defaultMinSize(minHeight = 48.dp)`.
* **Soporte para TalkBack**: Los iconos incluyen `contentDescription` descriptivos y cada fila agrupa sus elementos con `semantics(mergeDescendants = true)` para una lectura natural por el lector de pantalla.
* **Soporte de diseño**: Incluye la función `SettingsScreenPreview()` con `@Preview` para inspeccionar el diseño directamente desde Android Studio sin necesidad de ejecutar el emulador.

## 4. Integración en `MainActivity.kt`

Mientras se integra el grafo de navegación principal (`NavHost` en otra issue), `SettingsScreen` se ha conectado dentro de la rama `BiometricGateState.Unlocked` de `MainActivity.kt`:
* Instancia `SettingsViewModel` mediante `SettingsViewModelFactory` usando `(application as SoberFlowApp).userPreferencesRepository`.
* Obtiene el estado biométrico del dispositivo con `biometricAuthManager.canAuthenticate()` y lo pasa a `SettingsScreen`.
* Mantiene intacto todo el flujo previo de `BiometricGate`, `BiometricLockScreen` y la capa de hábitos.

## 5. Estrategia de Pruebas y Validación

### 5.1. Pruebas Unitarias Locales (`SettingsViewModelTest.kt`)

Implementadas con **JUnit 4**, `kotlinx-coroutines-test` (`UnconfinedTestDispatcher`, `Dispatchers.setMain` / `resetMain`) y un `UserPreferencesRepository` real respaldado por `PreferenceDataStoreFactory` y `TemporaryFolder`:

1. **Carga inicial**: Verifica que `isLoading` pasa a `false` y carga los valores por defecto (`EUR`, biometría desactivada, `21:00`).
2. **Cambio de moneda**: Comprueba que `onCurrencySelected(CurrencySymbol.USD)` actualiza `uiState` y persiste en DataStore.
3. **Activación y desactivación biométrica**: Valida el ciclo completo de encendido y apagado cuando `BiometricAuthStatus.AVAILABLE`.
4. **Bloqueo ante sensor no disponible**: Comprueba que con `NOT_ENROLLED` no se activa la preferencia, se emite el mensaje de aviso esperado y `onStatusMessageShown()` lo limpia.
5. **Hora de notificación**: Verifica que `onNotificationTimeSelected(8, 30)` refleja la nueva hora en el estado y la persiste en disco.

### 5.2. Validación Funcional en Emulador

Probado de extremo a extremo en el emulador de Android Studio:
* Los cambios de moneda y hora de recordatorio persisten tras cerrar y reiniciar la aplicación.
* Al activar el interruptor de **Desbloqueo biométrico**, reiniciar la app dispara automáticamente `BiometricLockScreen` y el diálogo nativo de huella; al desactivarlo, la app vuelve a entrar directamente.

## 6. Resumen de Responsabilidades y Arquitectura

| Componente | Archivo / Ruta | Capa | Responsabilidad Principal |
| :--- | :--- | :--- | :--- |
| **Estado de UI** | `ui/screens/settings/SettingsUiState.kt` | Presentación | Modela de forma inmutable las preferencias, carga y mensajes de estado. |
| **ViewModel** | `ui/screens/settings/SettingsViewModel.kt` | Presentación | Conecta DataStore con la UI y valida la disponibilidad biométrica. |
| **Pantalla de Ajustes** | `ui/screens/settings/SettingsScreen.kt` | UI (Compose M3) | Renderiza las secciones de ajustes, `TimePicker`, `Snackbar` y accesibilidad. |
| **Actividad Principal** | `MainActivity.kt` | Entrada | Conecta `SettingsScreen` dentro del estado `Unlocked` del `BiometricGate`. |
| **Tests Unitarios** | `test/.../SettingsViewModelTest.kt` | Calidad / CI | Verifica los 5 flujos de estado y persistencia real en JVM local. |

### Conclusión

La implementación de **`[HU-07]`** completa el circuito de configuración de **SoberFlow**, uniendo la persistencia en **DataStore** (`TECH-04`) y el bloqueo con **`BiometricPrompt`** (`HU-08`) bajo una interfaz Material 3 accesible, reactiva y respaldada por pruebas unitarias listas para el pipeline de CI.
