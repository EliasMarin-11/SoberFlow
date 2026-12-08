# Informe Técnico de Arquitectura: Implementación de WorkManager, Notificaciones Locales e Integración Continua (CI) en SoberFlow

La automatización de tareas periódicas en segundo plano y la entrega oportuna de notificaciones locales son componentes críticos para la retención de usuarios en aplicaciones móviles orientadas al seguimiento de hábitos como **SoberFlow**. En la Historia de Usuario 9 (**HU-09**), se ha diseñado e implementado una arquitectura desacoplada para la programación y emisión del recordatorio diario de sobriedad, acompañada por un flujo de automatización de pruebas y compilación mediante **GitHub Actions**.

Este informe analiza en detalle los fundamentos técnicos, la sintaxis en Kotlin y XML, la gestión de permisos en versiones modernas de Android y la integración DevOps aplicados en el proyecto.

---

## 1. Fundamentos Tecnológicos y Arquitectura de Segundo Plano

### 1.1. Evolución del Procesamiento en Segundo Plano en Android

A lo largo de la evolución del sistema operativo Android, la ejecución de tareas diferidas y repetitivas ha atravesado distintas etapas:

* **`AlarmManager` + `BroadcastReceiver`**: Solución clásica acoplada al reloj del sistema. Presentaba ineficiencias de consumo energético al despertar el procesador incluso durante el modo Doze (`Doze Mode`), requiriendo la reprogramación manual de alarmas tras reiniciar el dispositivo (`ACTION_BOOT_COMPLETED`).
* **`JobScheduler`**: Introducido en Android 5.0 (API 21) para agrupar tareas según condiciones del sistema (red, carga de batería). Presentaba fragmentación en la implementación según el fabricante del dispositivo y la versión de API.
* **Jetpack WorkManager**: La solución estándar recomendada por Google. WorkManager abstrae el procesamiento en segundo plano persistente, eligiendo internamente el mejor mecanismo ejecutor (`JobScheduler` en API 23+ o combinaciones con `BroadcastReceiver`) garantizando la ejecución de la tarea incluso si la aplicación finaliza o el sistema se reinicia.

### 1.2. Integración con Corrutinas mediante `CoroutineWorker`

En **SoberFlow**, la tarea en segundo plano se implementa mediante **`CoroutineWorker`**, una subclase especializada de WorkManager diseñada para interoperar de forma nativa con la suspensión de corrutinas de Kotlin. A diferencia del `Worker` síncrono estándar, `CoroutineWorker` permite ejecutar operaciones asíncronas no bloqueantes dentro del bloque `doWork()`, facilitando operaciones de I/O o acceso a bases de datos SQLite/Room sin bloquear el hilo de trabajo.

---

## 2. Configuración del Manifiesto y Arquitectura de Permisos

### 2.1. Permiso de Notificaciones en el Manifiesto (`AndroidManifest.xml`)

Para que el sistema Android autorice el envío de notificaciones locales, la aplicación debe declarar explícitamente el permiso en la raíz del elemento `<manifest>`.

```xml
<?xml version="1.0" encoding="utf-8"?>
<manifest xmlns:android="http://schemas.android.com/apk/res/android"
    xmlns:tools="http://schemas.android.com/tools">

    <uses-permission android:name="android.permission.POST_NOTIFICATIONS" />

    <application
        android:allowBackup="true"
        android:dataExtractionRules="@xml/data_extraction_rules"
        android:fullBackupContent="@xml/backup_rules"
        android:icon="@mipmap/ic_launcher"
        android:label="@string/app_name"
        android:roundIcon="@mipmap/ic_launcher_round"
        android:supportsRtl="true"
        android:theme="@style/Theme.MyApplicationClone">
        
        <activity
            android:name=".MainActivity"
            android:exported="true"
            android:label="@string/app_name"
            android:theme="@style/Theme.MyApplicationClone"
            android:windowSoftInputMode="adjustResize">
            <intent-filter>
                <action android:name="android.intent.action.MAIN" />
                <category android:name="android.intent.category.LAUNCHER" />
            </intent-filter>
        </activity>
    </application>

</manifest>
```

**Aspectos clave de sintaxis y estructura XML:**

* **Inclusión del Espacio de Nombres (`android:name`)**: Omitir el atributo `android:name=` (por ejemplo, escribiendo `<uses-permission android.permission.POST_NOTIFICATIONS />`) genera un error sintáctico de análisis XML en el compilador `aapt2`, provocando subrayados rojos en Android Studio. La especificación correcta requiere la asignación mediante la clave `android:name="..."`.
* **Ubicación en el XML**: El elemento `<uses-permission>` debe declararse como hijo directo de `<manifest>` y situarse antes del bloque `<application>`.

### 2.2. Modelo de Permisos en Tiempo de Ejecución (Android 13+ / API 33+)

A partir de Android 13 (TIRAMISU, API 33), el permiso `POST_NOTIFICATIONS` pasó de ser un permiso normal a un permiso de tiempo de ejecución (*runtime permission*). Declararlo en el manifiesto es necesario pero insuficiente: la aplicación debe solicitar explícitamente la aprobación del usuario mediante un diálogo modal del sistema.

**Implementación en `MainActivity.kt`:**

```kotlin
package com.example.soberflow

import android.Manifest
import android.content.pm.PackageManager
import android.os.Build
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.core.app.ActivityCompat
import androidx.core.content.ContextCompat
import com.example.soberflow.worker.ReminderScheduler

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)

        // 1. Verificación y solicitud del permiso en tiempo de ejecución (Android 13+)
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            if (ContextCompat.checkSelfPermission(
                    this,
                    Manifest.permission.POST_NOTIFICATIONS
                ) != PackageManager.PERMISSION_GRANTED
            ) {
                ActivityCompat.requestPermissions(
                    this,
                    arrayOf(Manifest.permission.POST_NOTIFICATIONS),
                    101
                )
            }
        }

        // 2. Programación del recordatorio de prueba para validación en emulador
        ReminderScheduler.scheduleTestReminder(this)

        setContent {
            // Interfaz de usuario Jetpack Compose
        }
    }
}
```

**Validación técnica de compatibilidad:**

* **Evaluación de Versión del SDK**: Mediante `Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU`, la comprobación se ejecuta únicamente en dispositivos con API 33 o superior, evitando fallos de compatibilidad en versiones anteriores de Android donde el permiso se concedía implícitamente durante la instalación.
* **Verificación de Estado**: `ContextCompat.checkSelfPermission` consulta el estado actual del permiso antes de desplegar el cuadro de diálogo del sistema con `ActivityCompat.requestPermissions`.

---

## 3. Capa de Ejecución en Segundo Plano: `DailyReminderWorker.kt`

### 3.1. Implementación de `DailyReminderWorker`

La clase `DailyReminderWorker` encapsula la lógica que se ejecutará cuando WorkManager active el trabajo en segundo plano. Hereda de `CoroutineWorker` y gestiona tanto la creación del canal de notificaciones como el armado del banner visual.

```kotlin
package com.example.soberflow.worker

import android.app.NotificationChannel
import android.app.NotificationManager
import android.content.Context
import android.os.Build
import androidx.core.app.NotificationCompat
import androidx.work.CoroutineWorker
import androidx.work.WorkerParameters

class DailyReminderWorker(
    private val context: Context,
    workerParams: WorkerParameters
) : CoroutineWorker(context, workerParams) {

    override suspend fun doWork(): Result {
        showNotification()
        return Result.success()
    }

    private fun showNotification() {
        val channelId = "daily_reminder_channel"
        val notificationManager =
            context.getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager

        // Creación del canal de notificación para Android 8.0+ (API 26+)
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            val channel = NotificationChannel(
                channelId,
                "Recordatorio Diario de Sobriedad",
                NotificationManager.IMPORTANCE_HIGH
            )
            notificationManager.createNotificationChannel(channel)
        }

        // Construcción de la notificación con compatibilidad descendente
        val notification = NotificationCompat.Builder(context, channelId)
            .setSmallIcon(android.R.drawable.ic_dialog_info)
            .setContentTitle("SoberFlow 🌟")
            .setContentText("¡Hora de registrar tu progreso de hoy y mantener tu racha!")
            .setPriority(NotificationCompat.PRIORITY_HIGH)
            .setAutoCancel(true)
            .build()

        notificationManager.notify(1001, notification)
    }
}
```

### 3.2. Análisis Técnico de Componentes de Notificación

* **Canal de Notificación (`NotificationChannel`)**: Requerido a partir de Android 8.0 (Oreo, API 26). Asigna la importancia **`IMPORTANCE_HIGH`**, lo que permite que la notificación genere un aviso emergente (*heads-up notification*) en la parte superior de la pantalla del usuario.
* **`NotificationCompat.Builder`**: Garantiza la retrocompatibilidad visual en versiones antiguas del sistema. El método `setAutoCancel(true)` asegura que la notificación desaparezca automáticamente cuando el usuario interactúe con ella.
* **Identificador de Notificación (`1001`)**: El parámetro entero suministrado a `notificationManager.notify(1001, notification)` permite actualizar o cancelar esta notificación específica en el futuro sin superponerse con otros avisos de la app.

---

## 4. Capa de Programación y Despacho: `ReminderScheduler.kt`

### 4.1. Patrón Singleton y Desacoplamiento

Para desacoplar la invocación de tareas en segundo plano de las vistas y componentes de ciclo de vida de Android, se implementa el patrón *Singleton* utilizando un `object` en Kotlin denominado `ReminderScheduler`.

```kotlin
package com.example.soberflow.worker

import android.content.Context
import androidx.work.ExistingPeriodicWorkPolicy
import androidx.work.OneTimeWorkRequestBuilder
import androidx.work.PeriodicWorkRequestBuilder
import androidx.work.WorkManager
import java.util.concurrent.TimeUnit

object ReminderScheduler {

    /**
     * Programación de la tarea periódica diaria (cada 24 horas).
     * Garantiza una única cola de ejecución persistente.
     */
    fun scheduleDailyReminder(context: Context) {
        val reminderWorkRequest = PeriodicWorkRequestBuilder<DailyReminderWorker>(24, TimeUnit.HOURS)
            .build()

        WorkManager.getInstance(context).enqueueUniquePeriodicWork(
            "SoberFlowDailyReminder",
            ExistingPeriodicWorkPolicy.KEEP,
            reminderWorkRequest
        )
    }

    /**
     * Método de prueba rápida para entorno de desarrollo/emulación.
     * Ejecuta una tarea única diferida 5 segundos.
     */
    fun scheduleTestReminder(context: Context) {
        val testWorkRequest = OneTimeWorkRequestBuilder<DailyReminderWorker>()
            .setInitialDelay(5, TimeUnit.SECONDS)
            .build()

        WorkManager.getInstance(context).enqueue(testWorkRequest)
    }
}
```

### 4.2. Estrategias de Programación y Control de Concurrencia

1. **Trabajo Periódico Unificado (`enqueueUniquePeriodicWork`)**:
   * Utiliza la clave única `"SoberFlowDailyReminder"`.
   * Aplica la política **`ExistingPeriodicWorkPolicy.KEEP`**, la cual especifica que si ya existe una tarea periódica programada con el mismo nombre, el sistema conservará el temporizador existente en lugar de reemplazarlo o duplicarlo, evitando saturar el sistema con múltiples alarmas diarias.
2. **Prueba Inmediata (`scheduleTestReminder`)**:
   * Emplea `OneTimeWorkRequestBuilder` con `setInitialDelay(5, TimeUnit.SECONDS)`. Esta técnica permite validar el flujo de notificaciones en emuladores o dispositivos de pruebas sin esperar la ventana de 24 horas.

---

## 5. Automatización y DevOps: Integración Continua con GitHub Actions

### 5.1. Estructura del Workflow de CI (`.github/workflows/android-ci.yml`)

Para asegurar la estabilidad del proyecto y evitar regresiones en la rama principal (`main`), se configuró un pipeline de Integración Continua (CI) mediante **GitHub Actions**.

```yaml
name: Android CI & Validation

on:
  pull_request:
    branches: [ "main" ]

jobs:
  build-and-test:
    runs-on: ubuntu-latest

    steps:
      - name: Checkout code
        uses: actions/checkout@v4

      - name: Set up JDK 17
        uses: actions/setup-java@v4
        with:
          java-version: '17'
          distribution: 'temurin'

      - name: Grant execute permission for gradlew
        run: chmod +x gradlew

      - name: Build Debug APK
        run: ./gradlew assembleDebug

      - name: Run Unit Tests
        run: ./gradlew test
```

### 5.2. Explicación de las Etapas del Pipeline

* **Disparador (`on.pull_request`)**: El workflow se activa automáticamente cada vez que se crea o actualiza una *Pull Request* con destino a la rama `main`.
* **Entorno de Ejecución (`ubuntu-latest`)**: Contenedor virtual donde se instala la distribución Temurin de **Java JDK 17**, requerida por los compiladores de Kotlin 2.x y AGP 9.
* **Validación de Compilatorio (`./gradlew assembleDebug`)**: Compila el proyecto completo y verifica la ausencia de errores sintácticos, dependencias no resueltas o fallos en el manifiesto.
* **Ejecución de Pruebas Unificadas (`./gradlew test`)**: Corre la suite de pruebas unitarias locales en busca de fallos de regresión en la lógica de negocio.

### 5.3. Reglas de Protección de Ramas (*Branch Protection Rules*)

Una vez integrado el archivo YAML en el repositorio, la protección de la rama `main` en la consola web de GitHub se configura mediante:

1. **Require a pull request before merging**: Exige la aprobación de al menos un miembro del equipo.
2. **Require status checks to pass before merging**: Bloquea el botón de *Merge* hasta que el trabajo `Android CI & Validation` finalice con el estado verde 🟢.

---

## 6. Configuración de Identidad y Buenas Prácticas en Git

### 6.1. Configuración de Autoría Local

```bash
# Configuración local para el repositorio actual
git config user.name "Nombre del Desarrollador"
git config user.email "correo_asociado_a_github@ejemplo.com"

# Verificación de credenciales activas
git config user.name
git config user.email
```

### 6.2. Corrección de Autoría en Commits No Fusionados

```bash
git commit --amend --author="Nombre del Desarrollador <correo_asociado_a_github@ejemplo.com>" --no-edit
git push --force-with-lease
```

### 6.3. Estándar de Commits Convencionales y Cierre de Issues

Siguiendo el estándar *Conventional Commits*, las contribuciones de esta historia de usuario se registraron mediante:

```bash
git add .
git commit -m "feat(worker): implement DailyReminderWorker and local notifications using WorkManager. Closes #9"
git push origin feature/hu09-workmanager-recordatorio
```

El uso de `Closes #9` (o `Fixes #9`) en el mensaje del commit o en la descripción de la Pull Request vincula y cierra automáticamente el Issue correspondiente en GitHub Projects tras la fusión exitosa del código.

---

## 7. Resumen de Archivos e Impacto en la Arquitectura

| Archivo / Elemento | Módulo / Ruta | Función Principal |
| :--- | :--- | :--- |
| `AndroidManifest.xml` | `app/src/main/` | Declaración del permiso `POST_NOTIFICATIONS` con sintaxis XML válida. |
| `MainActivity.kt` | `app/src/main/java/.../` | Solicitud dinámica de permisos en Android 13+ y punto de prueba inicial. |
| `DailyReminderWorker.kt` | `app/src/main/java/.../worker/` | Lógica asíncrona de segundo plano, canal de notificación y aviso visual. |
| `ReminderScheduler.kt` | `app/src/main/java/.../worker/` | Singleton para programar tareas periódicas de 24h o pruebas diferidas. |
| `android-ci.yml` | `.github/workflows/` | Automatización CI en GitHub Actions para validación de PRs y compilación. |

Con esta implementación, **SoberFlow** cuenta con un sistema robusto, eficiente energéticamente y desacoplado para la emisión de recordatorios, respaldado por un entorno de integración continua automatizado.
