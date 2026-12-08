# Informe Técnico de Arquitectura de Preferencias: Implementación de Jetpack DataStore y Pruebas Unitarias en SoberFlow

En aplicaciones móviles modernas orientadas al enfoque *offline-first* como **SoberFlow**, la persistencia de datos se divide en dos responsabilidades diferenciadas: el almacenamiento relacional de entidades complejas (gestionado mediante **Room** en `tech-01`) y el almacenamiento ligero de configuraciones de usuario de tipo clave-valor. En la tarea técnica **TECH-04**, se ha diseñado, implementado y validado la capa de preferencias locales utilizando **Jetpack DataStore Preferences**, **Kotlin Coroutines**, **`Flow`** y pruebas unitarias aisladas con **JUnit 4** y **`kotlinx-coroutines-test`**.

Este documento analiza los fundamentos tecnológicos, la configuración en Gradle, el propósito de cada clase en Kotlin, el manejo seguro de errores de entrada/salida y la estrategia de testing que respalda los requisitos **RF-09**, **RNF-01**, **HU-08**, **HU-09** y **HU-11**.

---

## 1. Fundamentos Tecnológicos y Evolución de las Preferencias en Android

### 1.1. De `SharedPreferences` a Jetpack DataStore

Históricamente, Android gestionaba las preferencias de usuario mediante la API **`SharedPreferences`**. Aunque sencilla, presentaba limitaciones importantes en arquitecturas reactivas modernas:

* **Operaciones síncronas en el hilo principal**: `SharedPreferences` puede bloquear el hilo de la interfaz de usuario (`Dispatchers.Main`) al cargar archivos XML desde disco, provocando caídas de fotogramas (ANR o *jank*).
* **Ausencia de manejo estructurado de errores**: Los fallos de lectura o escritura no ofrecen un mecanismo reactivo nativo para recuperarse de archivos corruptos.
* **Falta de seguridad transaccional**: Las modificaciones concurrentes no garantizan atomicidad completa.

**Jetpack DataStore (Preferences)** es la solución oficial de Android Jetpack que reemplaza a `SharedPreferences`. Ejecuta todas las lecturas y escrituras de forma asíncrona sobre **`Dispatchers.IO`** mediante corrutinas, expone los cambios de forma reactiva a través de **`Flow`**, garantiza escrituras atómicas transaccionales y permite interceptar excepciones de disco (`IOException`) de manera controlada.

### 1.2. Separación de Responsabilidades: Room vs. DataStore en SoberFlow

| Criterio | Room (`tech-01`) | Jetpack DataStore (`tech-04`) |
| :--- | :--- | :--- |
| **Tipo de datos** | Colecciones relacionales y registros históricos (contadores, hábitos, recaídas). | Configuraciones simples clave-valor (moneda, biometría, hora de aviso). |
| **Motor subyacente** | Base de datos relacional **SQLite**. | Archivo binario ligero (`soberflow_preferences.preferences_pb`). |
| **Consultas** | SQL verificado en tiempo de compilación mediante KSP. | Lectura directa por claves tipadas (`stringPreferencesKey`, `booleanPreferencesKey`, `intPreferencesKey`). |
| **Reactividad** | `Flow<List<Entity>>` | `Flow<UserPreferences>` |

---

## 2. Configuración de Dependencias y Punto de Entrada de la Aplicación

### 2.1. Catálogo de Versiones (`gradle/libs.versions.toml`) y Módulo (`app/build.gradle.kts`)

Para mantener la coherencia con el entorno del proyecto (**Kotlin 2.2.10** y **AGP 9.4.1**), las dependencias se declararon de forma centralizada en `gradle/libs.versions.toml`:

* **`datastorePreferences = "1.1.7"`** (`androidx.datastore:datastore-preferences`): proporciona `DataStore<Preferences>`, el delegado `preferencesDataStore` y los constructores de claves tipadas.
* **`coroutinesTest = "1.10.1"`** (`org.jetbrains.kotlinx:kotlinx-coroutines-test`): habilita `runTest` y `backgroundScope` para ejecutar pruebas unitarias de corrutinas y `Flow` de forma determinista en la JVM local sin necesidad de emulador.

En `app/build.gradle.kts`, estas librerías se incorporaron respetando la configuración existente de Compose, Room, KSP y WorkManager:

```kotlin
implementation(libs.androidx.datastore.preferences)
testImplementation(libs.kotlinx.coroutines.test)
```

### 2.2. Instancia Única en la Aplicación (`SoberFlowApp.kt` y `AndroidManifest.xml`)

Jetpack DataStore exige que exista una **única instancia activa** por archivo de preferencias dentro del mismo proceso; abrir múltiples instancias simultáneas contra el mismo archivo lanza una `IllegalStateException`. Para garantizarlo, se creó la clase `SoberFlowApp` extendiendo de `Application`:

```kotlin
package com.example.soberflow

import android.app.Application
import com.example.soberflow.data.local.preferences.UserPreferencesRepository
import com.example.soberflow.data.local.preferences.userPreferencesDataStore

class SoberFlowApp : Application() {
    val userPreferencesRepository: UserPreferencesRepository by lazy {
        UserPreferencesRepository(userPreferencesDataStore)
    }
}
```

* **Inicialización perezosa (`by lazy`)**: El repositorio no se instancia hasta que algún componente de la app lo solicita por primera vez, optimizando el tiempo de arranque en frío (*cold start*).
* **Registro en `AndroidManifest.xml`**: Se añadió el atributo `android:name=".SoberFlowApp"` en la etiqueta `<application>` para que Android instancie nuestra subclase al iniciar la app, conservando intactos el permiso `POST_NOTIFICATIONS` y la declaración de `MainActivity`.

---

## 3. Capa de Modelo de Preferencias

Los modelos residen en el paquete `com.example.soberflow.data.local.preferences` y garantizan seguridad de tipos (*type safety*) e inmutabilidad.

### 3.1. Enumeración de Divisas (`CurrencySymbol.kt`)

```kotlin
package com.example.soberflow.data.local.preferences

enum class CurrencySymbol(val symbol: String) {
    EUR("€"),
    USD("$"),
    GBP("£");

    companion object {
        fun fromSymbol(symbol: String?): CurrencySymbol {
            if (symbol == null) return EUR
            return entries.find { it.symbol == symbol || it.name == symbol } ?: EUR
        }
    }
}
```

#### Aspectos Técnicos Destacados:
* **Conjunto cerrado de valores**: Evita el uso de cadenas arbitrarias en el cálculo de ahorros del Dashboard (HU-11), restringiendo las divisas soportadas a euro (`€`), dólar (`$`) y libra (`£`).
* **Conversión defensiva (`fromSymbol`)**: Acepta tanto el símbolo visual (`"$"`) como el nombre de la constante (`"USD"`). Ante un valor nulo o desconocido, devuelve `CurrencySymbol.EUR` como valor seguro por defecto, impidiendo cierres inesperados.

### 3.2. Modelo Inmutable de Preferencias (`UserPreferences.kt`)

```kotlin
package com.example.soberflow.data.local.preferences

data class UserPreferences(
    val currency: CurrencySymbol = CurrencySymbol.EUR,
    val isBiometricEnabled: Boolean = false,
    val notificationHour: Int = 21,
    val notificationMinute: Int = 0
)
```

Al tratarse de una `data class` inmutable con valores por defecto, representa el estado inicial completo de la aplicación tras su primera instalación: divisa en euros (`EUR`), bloqueo biométrico desactivado (`false`) y recordatorio diario fijado a las `21:00`.

---

## 4. Capa de Repositorio y Acceso Reactivo (`UserPreferencesRepository.kt`)

La clase `UserPreferencesRepository` encapsula toda la lectura, validación y escritura sobre DataStore, desacoplando a los `ViewModel` de las claves internas de almacenamiento.

```kotlin
package com.example.soberflow.data.local.preferences

import android.content.Context
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.emptyPreferences
import androidx.datastore.preferences.core.intPreferencesKey
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.map
import java.io.IOException

val Context.userPreferencesDataStore: DataStore<Preferences> by preferencesDataStore(name = "soberflow_preferences")

class UserPreferencesRepository(private val dataStore: DataStore<Preferences>) {

    private companion object {
        val CURRENCY_SYMBOL_KEY = stringPreferencesKey("currency_symbol")
        val BIOMETRIC_ENABLED_KEY = booleanPreferencesKey("biometric_enabled")
        val NOTIFICATION_HOUR_KEY = intPreferencesKey("notification_hour")
        val NOTIFICATION_MINUTE_KEY = intPreferencesKey("notification_minute")
    }

    val userPreferencesFlow: Flow<UserPreferences> = dataStore.data
        .catch { exception ->
            if (exception is IOException) {
                emit(emptyPreferences())
            } else {
                throw exception
            }
        }
        .map { preferences ->
            val currencyStr = preferences[CURRENCY_SYMBOL_KEY]
            val currency = CurrencySymbol.fromSymbol(currencyStr)
            val isBiometricEnabled = preferences[BIOMETRIC_ENABLED_KEY] ?: false
            val notificationHour = preferences[NOTIFICATION_HOUR_KEY] ?: 21
            val notificationMinute = preferences[NOTIFICATION_MINUTE_KEY] ?: 0

            UserPreferences(
                currency = currency,
                isBiometricEnabled = isBiometricEnabled,
                notificationHour = notificationHour,
                notificationMinute = notificationMinute
            )
        }

    suspend fun updateCurrency(currency: CurrencySymbol) {
        dataStore.edit { preferences ->
            preferences[CURRENCY_SYMBOL_KEY] = currency.symbol
        }
    }

    suspend fun updateBiometricEnabled(enabled: Boolean) {
        dataStore.edit { preferences ->
            preferences[BIOMETRIC_ENABLED_KEY] = enabled
        }
    }

    suspend fun updateNotificationTime(hour: Int, minute: Int) {
        require(hour in 0..23) { "Hour must be in 0..23" }
        require(minute in 0..59) { "Minute must be in 0..59" }
        dataStore.edit { preferences ->
            preferences[NOTIFICATION_HOUR_KEY] = hour
            preferences[NOTIFICATION_MINUTE_KEY] = minute
        }
    }
}
```

### Conceptos Clave de Diseño Aplicados:

1. **Inyección de dependencias por constructor**: Recibir `dataStore: DataStore<Preferences>` en lugar de recibir un `Context` directamente permite sustituir el almacenamiento real por un archivo temporal durante las pruebas unitarias en JVM.
2. **Tolerancia a fallos de disco (`.catch`)**: Si ocurre una `IOException` al leer el archivo binario, el flujo emite `emptyPreferences()` y la aplicación continúa operando con los valores predeterminados en lugar de cerrarse. Cualquier otra excepción inesperada se propaga para no ocultar errores de programación.
3. **Validación previa de invariantes (`require`)**: Antes de abrir la transacción `dataStore.edit` en `updateNotificationTime`, se comprueba que la hora pertenezca al rango `0..23` y los minutos a `0..59`. Si el dato es inválido, se lanza `IllegalArgumentException` sin modificar ni corromper la configuración guardada anteriormente.
4. **Operaciones `suspend` no bloqueantes**: Todas las funciones de escritura son suspendibles, cumpliendo con el requisito **RNF-02** de no bloquear el hilo de interfaz.

---

## 5. Estrategia de Pruebas Unitarias Locales (`UserPreferencesRepositoryTest.kt`)

Para garantizar la fiabilidad de la capa de preferencias y cumplir con la validación automática de **GitHub Actions** (`./gradlew test`), se implementó una suite de 6 pruebas unitarias locales en `app/src/test/java/com/example/soberflow/data/local/preferences/UserPreferencesRepositoryTest.kt`.

### 5.1. Aislamiento de Archivos y Control de Corrutinas

```kotlin
@get:Rule
val tempFolder = TemporaryFolder()

private fun createRepository(scope: CoroutineScope): UserPreferencesRepository {
    val testFile = tempFolder.newFile("test_prefs_${System.nanoTime()}.preferences_pb")
    val dataStore = PreferenceDataStoreFactory.create(
        scope = scope,
        produceFile = { testFile }
    )
    return UserPreferencesRepository(dataStore)
}
```

* **`TemporaryFolder` + `System.nanoTime()`**: Cada test crea su propio archivo `.preferences_pb` efímero que se destruye automáticamente al finalizar, evitando interferencias entre pruebas.
* **Uso de `backgroundScope` dentro de `runTest`**: DataStore mantiene corrutinas internas activas para observar el archivo. Al asociarlo al `backgroundScope` de `runTest`, el framework cancela automáticamente esas tareas al terminar cada prueba, evitando errores de tipo `UncompletedCoroutinesError`.

### 5.2. Cobertura de Escenarios Validados

| Test Unitario | Comportamiento Verificado |
| :--- | :--- |
| `defaultValuesWhenDataStoreIsEmpty` | Comprueba que un DataStore vacío emite `EUR`, `isBiometricEnabled = false` y `21:00`. |
| `updateCurrencyPersistsAndEmitsUSDAndGBP` | Verifica la persistencia y emisión reactiva al cambiar la moneda a `USD` y `GBP`. |
| `updateBiometricEnabledPersistsAndEmitsTrueAndFalse` | Comprueba la activación (`true`) y posterior desactivación (`false`) de la biometría. |
| `updateNotificationTimePersistsAndEmitsValidTime` | Valida el guardado correcto de una hora válida (`08:30`). |
| `updateNotificationTimeThrowsExceptionForInvalidTimeWithoutOverwritingPreviousValues` | Verifica que valores fuera de rango (`24`, `-1`, `60`, `-1`) lanzan `IllegalArgumentException` y mantienen intacta la hora previa (`10:15`). |
| `currencySymbolFromSymbolReturnsEURForNullOrUnknown` | Comprueba el mapeo de todos los símbolos válidos y el fallback a `EUR` ante `null`, cadena vacía o texto desconocido. |

La ejecución local mediante `./gradlew assembleDebug` y `./gradlew test` finalizó con éxito (**7/7 pruebas aprobadas**, sumando los 6 tests de DataStore y `ExampleUnitTest`).

---

## 6. Integración con el Ecosistema SoberFlow

Esta capa proporciona la infraestructura reactiva que consumirán el resto de módulos de la aplicación:

* **Dashboard de Sobriedad (HU-11)**: Observa `userPreferencesFlow` para formatear en tiempo real el dinero ahorrado con `currency.symbol` (`€`, `$`, `£`).
* **Protección Biométrica (HU-08)**: Consulta `isBiometricEnabled` al iniciar la aplicación para decidir si desplegar el diálogo nativo `BiometricPrompt`.
* **Recordatorios Locales (HU-09)**: Lee `notificationHour` y `notificationMinute` para programar la tarea periódica en `WorkManager` (`ReminderScheduler`).

---

## 7. Resumen de Responsabilidades y Arquitectura

| Componente | Archivo / Ruta | Capa | Responsabilidad Principal |
| :--- | :--- | :--- | :--- |
| **Catálogo Gradle** | `gradle/libs.versions.toml` / `app/build.gradle.kts` | Configuración | Declara `androidx-datastore-preferences` y `kotlinx-coroutines-test`. |
| **Application** | `SoberFlowApp.kt` / `AndroidManifest.xml` | Infraestructura | Expone una instancia Singleton perezosa de `UserPreferencesRepository`. |
| **Enum Divisa** | `data/local/preferences/CurrencySymbol.kt` | Modelo | Define divisas soportadas (`EUR`, `USD`, `GBP`) con conversión segura `fromSymbol`. |
| **Modelo Estado** | `data/local/preferences/UserPreferences.kt` | Modelo | Agrupa las preferencias inmutables del usuario y sus valores por defecto. |
| **Repositorio** | `data/local/preferences/UserPreferencesRepository.kt` | Datos (DataStore) | Gestiona lectura reactiva (`Flow`), recuperación ante `IOException` y escrituras validadas. |
| **Tests Unitarios** | `test/.../UserPreferencesRepositoryTest.kt` | Calidad / CI | Valida persistencia, reactividad y manejo de errores en JVM local sin emulador. |

### Conclusión

La implementación de **`[TECH-04]`** dota a **SoberFlow** de una capa de preferencias asíncrona, inmutable, tolerante a fallos y respaldada por pruebas unitarias rápidas listas para Integración Continua. Con ello, el proyecto cumple con el principio *offline-first* y deja preparado el soporte de datos para la futura pantalla de Ajustes (`SettingsScreen`) y las integraciones nativas de seguridad y notificaciones.
