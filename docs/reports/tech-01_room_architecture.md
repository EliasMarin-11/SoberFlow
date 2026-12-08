# Informe Técnico de Arquitectura de Persistencia: Implementación de Room y KSP en SoberFlow

La construcción de aplicaciones móviles nativas modernas en el ecosistema Android exige mecanismos de persistencia robustos, escalables y orientados a la reactividad. En el proyecto **SoberFlow**, la capa de almacenamiento local ha sido diseñada e implementada utilizando **Room**, la biblioteca de abstracción de Jetpack sobre el motor relacional **SQLite**, conjuntamente con **KSP** (*Kotlin Symbol Processing*) y las capacidades asíncronas de **Kotlin Coroutines** y **`Flow`**.

Este documento analiza en detalle la estructura técnica de los nueve archivos que conforman el núcleo de datos del proyecto (`tech-01`), examinando su propósito, su funcionamiento dentro del lenguaje Kotlin y su integración en la arquitectura general de la aplicación.

---

## 1. Fundamentos Tecnológicos y Flujo de Compilación

### La Evolución de la Persistencia en Android: De SQLite a Room y KSP

Tradicionalmente, la persistencia relacional en Android requería la escritura manual de sentencias SQL a través de la clase `SQLiteOpenHelper`, gestionando cursores, conversiones de tipos manualmente y arriesgando fallos de sintaxis en tiempo de ejecución. **Room** aborda este problema introduciendo un mapeo objeto-relacional (ORM) con verificación de consultas en tiempo de compilación.

Para procesar las anotaciones de Room (`@Entity`, `@Dao`, `@Database`), los proyectos Android utilizaban históricamente **kapt** (*Kotlin Annotation Processing Tool*). Sin embargo, en entornos modernos impulsados por Kotlin 2.x y **Android Gradle Plugin (AGP 9+)**, `kapt` ha quedado en desuso debido a su elevada penalización en tiempo de compilación (derivada de la generación intermedia de stubs de Java). **KSP** analiza directamente el árbol de sintaxis abstracta (AST) de Kotlin, ofreciendo un procesamiento de anotaciones hasta dos veces más rápido y libre de dependencias con Java.

### Claves de Configuración en el Entorno Gradle

La correcta integración de la capa de datos en el módulo `app` requirió dos ajustes fundamentales en los archivos de compilación:

* **Generación nativa en Kotlin (`room.generateKotlin = "true"`)**: Por defecto, el compilador de Room genera las implementaciones internas de los DAO en Java. En proyectos basados en Kotlin 2.x con KSP, esto puede generar conflictos de firmas de métodos asíncronos (`unexpected jvm signature V`). Al activar el argumento `room.generateKotlin`, KSP genera archivos `.kt` puros (`CounterDao_Impl.kt`, etc.), eliminando la interoperabilidad redundante con Java.
* **Permiso de Source Sets en Gradle (`android.disallowKotlinSourceSets = false`)**: AGP 9 introduce restricciones estrictas sobre cómo los plugins externos añaden rutas de código fuente. Esta propiedad autoriza a KSP a registrar automáticamente los directorios de código generado (`build/generated/ksp/debug/kotlin`) dentro del modelo de compilación del proyecto.

---

## 2. Capa de Modelo de Datos: Entidades y Conversores

La capa de modelo define el esquema relacional de la base de datos. Se compone de tres entidades relacionales y una enumeración respaldada por una clase conversora de tipos.

### 2.1. Enumeración de Modalidades de Seguimiento (`TrackingType.kt`)

La clase `TrackingType` define las distintas métricas que un usuario puede asociar a un contador de sobriedad o cambio de hábito.

```kotlin
package com.example.soberflow.data.local.entity

enum class TrackingType {
    MONEY_ONLY,
    TIME_ONLY,
    BOTH
}
```

En Kotlin, un `enum class` representa un conjunto cerrado de constantes tipadas. Esta estructura garantiza la seguridad de tipos (*type safety*) en la lógica de negocio de la aplicación, evitando el uso de cadenas de texto arbitrarias o enteros mágicos para identificar la modalidad del contador.

### 2.2. Tabla Principal de Contadores (`CounterEntity.kt`)

La clase `CounterEntity` mapea la tabla `counters` dentro de SQLite. Cada instancia de esta clase representa un registro único de seguimiento.

```kotlin
package com.example.soberflow.data.local.entity

import androidx.room.Entity
import androidx.room.PrimaryKey

@Entity(tableName = "counters")
data class CounterEntity(
    @PrimaryKey(autoGenerate = true)
    val id: Long = 0,
    val name: String,
    val startDate: Long,
    val trackingType: TrackingType,
    val monthlyCost: Double? = null,
    val dailyMinutes: Int? = null
)
```

#### Aspectos Técnicos Destacados:
* **`data class` en Kotlin**: Las clases de datos en Kotlin generan automáticamente métodos fundamentales como `equals()`, `hashCode()`, `toString()` y `copy()`, lo que facilita la inmutabilidad y la manipulación de estados en la arquitectura UI.
* **Clave Primaria Autogenerada**: La anotación `@PrimaryKey(autoGenerate = true)` delega en SQLite la asignación incremental de IDs. El valor predeterminado `id: Long = 0` permite instanciar objetos sin especificar un identificador antes de su inserción en la base de datos.
* **Manejo de Nulos (`Double?`, `Int?`)**: Kotlin diferencia explícitamente entre tipos que aceptan nulos y tipos no nulos. Los campos `monthlyCost` y `dailyMinutes` son opcionales porque solo se requieren si el `TrackingType` incluye seguimiento financiero o temporal respectivamente. En SQLite, estos campos se traducen como columnas con soporte para valores `NULL`.

### 2.3. Tabla de Hábitos Saludables (`HabitEntity.kt`)

La entidad `HabitEntity` modela los hábitos positivos asociados a la recuperación que el usuario desea cultivar diariamente.

```kotlin
package com.example.soberflow.data.local.entity

import androidx.room.Entity
import androidx.room.PrimaryKey

@Entity(tableName = "habits")
data class HabitEntity(
    @PrimaryKey(autoGenerate = true)
    val id: Long = 0,
    val counterId: Long,
    val name: String,
    val isCompletedToday: Boolean = false,
    val streakDays: Int = 0
)
```

El campo `counterId` actúa como la clave foránea relacional que vincula cada hábito con su contador padre. Los valores predeterminados (`isCompletedToday = false`, `streakDays = 0`) simplifican la creación de nuevos registros desde la interfaz gráfica.

### 2.4. Tabla del Diario de Recaídas (`RelapseEntity.kt`)

La clase `RelapseEntity` almacena los registros de recaídas y reflexiones personales, permitiendo analizar desencadenantes de ansiedad o estrés.

```kotlin
package com.example.soberflow.data.local.entity

import androidx.room.Entity
import androidx.room.PrimaryKey

@Entity(tableName = "relapses")
data class RelapseEntity(
    @PrimaryKey(autoGenerate = true)
    val id: Long = 0,
    val counterId: Long,
    val timestamp: Long,
    val trigger: String,
    val note: String
)
```

El campo `timestamp` almacena la fecha y hora exacta del evento en milisegundos desde la época Unix (`System.currentTimeMillis()`), permitiendo ordenaciones cronológicas eficientes en SQLite.

### 2.5. Conversor de Tipos (`Converters.kt`)

SQLite nativamente solo admite cinco tipos de datos: `INTEGER`, `REAL`, `TEXT`, `BLOB` y `NULL`. Como SQLite no comprende tipos complejos ni enumeraciones de Kotlin, se requiere una clase conversora.

```kotlin
package com.example.soberflow.data.local

import androidx.room.TypeConverter
import com.example.soberflow.data.local.entity.TrackingType

class Converters {
    @TypeConverter
    fun fromTrackingType(type: TrackingType): String {
        return type.name
    }

    @TypeConverter
    fun toTrackingType(value: String): TrackingType {
        return TrackingType.valueOf(value)
    }
}
```

La anotación `@TypeConverter` le enseña a Room cómo transformar bidireccionalmente el objeto `TrackingType`: al escribir en el disco, convierte la constante en una cadena `TEXT` (`fromTrackingType`); al leer del disco, reconstruye la constante tipada mediante `TrackingType.valueOf()` (`toTrackingType`).

---

## 3. Capa de Acceso a Datos: Interfaces DAO (Data Access Objects)

Los DAO representan la abstracción directa sobre la ejecución de sentencias SQL. En Room, los DAO se definen mediante `interface`, dejando que KSP genere la implementación concreta durante la compilación.

### 3.1. Acceso a Contadores (`CounterDao.kt`)

```kotlin
package com.example.soberflow.data.local.dao

import androidx.room.*
import com.example.soberflow.data.local.entity.CounterEntity
import kotlinx.coroutines.flow.Flow

@Dao
interface CounterDao {
    @Query("SELECT * FROM counters ORDER BY startDate DESC")
    fun getAllCounters(): Flow<List<CounterEntity>>

    @Query("SELECT * FROM counters WHERE id = :id")
    suspend fun getCounterById(id: Long): CounterEntity?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertCounter(counter: CounterEntity): Long

    @Update
    suspend fun updateCounter(counter: CounterEntity): Int

    @Delete
    suspend fun deleteCounter(counter: CounterEntity): Int
}
```

#### Conceptos Clave de Kotlin y Concurrencia:
* **Programación Reactiva con `Flow`**: El método `getAllCounters()` no devuelve un valor estático `List<CounterEntity>`, sino un stream reactivo `Flow<List<CounterEntity>>`. Cuando la tabla `counters` sufre una modificación (inserción, actualización o borrado), Room emite automáticamente la nueva lista a través del flujo. Esto permite que las pantallas construidas con **Jetpack Compose** se redibujen automáticamente en tiempo real.
* **Corrutinas y la palabra clave `suspend`**: Las operaciones de escritura (`insertCounter`, `updateCounter`, `deleteCounter`) están marcadas como `suspend`. En Kotlin, una función de suspensión puede pausar su ejecución sin bloquear el hilo de ejecución de la interfaz de usuario (`Dispatchers.Main`), garantizando una experiencia fluida al ejecutarse en hilos de entrada/salida (`Dispatchers.IO`).
* **Tipos de Retorno Explícitos**: Asignar tipos de retorno explícitos (`Long` para la id generada en `@Insert`, e `Int` para el número de filas afectadas en `@Update` y `@Delete`) evita que KSP interprete el retorno como un tipo `Void` / `Unit` sin tipar, previniendo incoherencias de firmas JVM.

### 3.2. Acceso a Hábitos (`HabitDao.kt`)

```kotlin
package com.example.soberflow.data.local.dao

import androidx.room.*
import com.example.soberflow.data.local.entity.HabitEntity
import kotlinx.coroutines.flow.Flow

@Dao
interface HabitDao {
    @Query("SELECT * FROM habits WHERE counterId = :counterId")
    fun getHabitsByCounter(counterId: Long): Flow<List<HabitEntity>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertHabit(habit: HabitEntity): Long

    @Update
    suspend fun updateHabit(habit: HabitEntity): Int

    @Delete
    suspend fun deleteHabit(habit: HabitEntity): Int
}
```

La consulta `getHabitsByCounter` utiliza la sintaxis `:counterId` para vincular dinámicamente el parámetro pasado por código Kotlin dentro de la sentencia SQL compilada.

### 3.3. Acceso al Diario de Recaídas (`RelapseDao.kt`)

```kotlin
package com.example.soberflow.data.local.dao

import androidx.room.*
import com.example.soberflow.data.local.entity.RelapseEntity
import kotlinx.coroutines.flow.Flow

@Dao
interface RelapseDao {
    @Query("SELECT * FROM relapses WHERE counterId = :counterId ORDER BY timestamp DESC")
    fun getRelapsesByCounter(counterId: Long): Flow<List<RelapseEntity>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertRelapse(relapse: RelapseEntity): Long
}
```

La cláusula `ORDER BY timestamp DESC` garantiza que las recaídas se devuelvan ordenadas desde la más reciente a la más antigua, ideal para alimentar la vista del historial reflexivo.

---

## 4. Capa Central: Punto de Entrada a la Base de Datos (`AppDatabase.kt`)

La clase `AppDatabase` es la pieza central del esquema relacional. Se define como una clase abstracta que extiende de `RoomDatabase`.

```kotlin
package com.example.soberflow.data.local

import androidx.room.Database
import androidx.room.RoomDatabase
import androidx.room.TypeConverters
import com.example.soberflow.data.local.dao.CounterDao
import com.example.soberflow.data.local.dao.HabitDao
import com.example.soberflow.data.local.dao.RelapseDao
import com.example.soberflow.data.local.entity.CounterEntity
import com.example.soberflow.data.local.entity.HabitEntity
import com.example.soberflow.data.local.entity.RelapseEntity

@Database(
    entities = [
        CounterEntity::class,
        HabitEntity::class,
        RelapseEntity::class
    ],
    version = 1,
    exportSchema = false
)
@TypeConverters(Converters::class)
abstract class AppDatabase : RoomDatabase() {
    abstract fun counterDao(): CounterDao
    abstract fun habitDao(): HabitDao
    abstract fun relapseDao(): RelapseDao
}
```

### Funciones de la anotación `@Database`:
* **`entities`**: Registra la lista de clases `@Entity` que conforman el esquema de la base de datos.
* **`version`**: Define la versión actual del esquema (iniciada en `1`). Cuando se modifique la estructura de las tablas en el futuro, se incrementará la versión y se definirán migraciones.
* **`@TypeConverters`**: Aplica la clase `Converters` a nivel global para que todas las tablas y DAOs sepan manejar la enumeración `TrackingType`.
* **Métodos Abstractos de DAO**: Al compilar el proyecto, KSP genera la implementación concreta `AppDatabase_Impl`, rellenando el cuerpo de las funciones `counterDao()`, `habitDao()` y `relapseDao()` con las instancias de los DAOs correspondientes.

---

## 5. Resumen de Responsabilidades y Arquitectura de Datos

Para visualizar cómo interactúan estos nueve componentes dentro del patrón arquitectónico **Clean Architecture / MVVM** recomendado para Android, la siguiente tabla detalla la función de cada elemento:

| Componente | Archivo | Patrón / Capa | Responsabilidad Principal |
| :--- | :--- | :--- | :--- |
| **Enum** | `TrackingType.kt` | Modelo de Dominio | Define las modalidades fijas de seguimiento (Dinero, Tiempo, Ambos). |
| **Entity** | `CounterEntity.kt` | Capa de Datos (Tabla) | Almacena los contadores principales, fechas de inicio y costes. |
| **Entity** | `HabitEntity.kt` | Capa de Datos (Tabla) | Almacena los hábitos vinculados a un contador y sus rachas diarias. |
| **Entity** | `RelapseEntity.kt` | Capa de Datos (Tabla) | Almacena el historial de recaídas, desencadenantes y notas reflexivas. |
| **Converter** | `Converters.kt` | Capa de Datos (Mapeo) | Traduce tipos no nativos (`TrackingType`) a tipos legibles por SQLite (`String`). |
| **DAO** | `CounterDao.kt` | Capa de Acceso (Persistencia) | Expone flujos reactivos (`Flow`) y operaciones de escritura asíncronas para contadores. |
| **DAO** | `HabitDao.kt` | Capa de Acceso (Persistencia) | Consulta y actualiza los hábitos y sus estados de cumplimiento diario. |
| **DAO** | `HabitDao.kt` | Capa de Acceso (Persistencia) | Registra y consulta cronológicamente el historial de recaídas. |
| **Database** | `AppDatabase.kt` | Núcleo de Persistencia | Une las tablas, conversores y DAOs en una instancia única de SQLite. |

### Conclusión

La arquitectura de datos implementada para la issue **`[TECH-01]`** proporciona una base sólida, tipada e inmutable para **SoberFlow**. Gracias a la combinación de **Room**, **KSP**, **Corrutinas** y **`Flow`**, la aplicación cuenta con un motor de almacenamiento reactivo que garantiza un rendimiento óptimo en la interfaz de usuario, liberando al hilo principal de trabajo pesado y asegurando la integridad de los datos locales del usuario.
