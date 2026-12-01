# 2. Análisis de Requisitos

Se definen los requisitos funcionales (RF) verificables y las historias de usuario (HU) correspondientes.

## 2.1. Requisitos Funcionales (RF)

Los requisitos funcionales especifican los comportamientos y servicios que debe ofrecer el sistema:

- **RF-01 (Gestión de Contadores de Sobriedad):** El sistema permitirá crear, consultar, editar y eliminar múltiples contadores de sobriedad/adicciones a abandonar, indicando nombre, categoría, fecha y hora de inicio, coste diario estimado (€) y horas diarias invertidas estimadas.

- **RF-02 (Cálculo Asíncrono de Impacto Acumulado):** El sistema calculará y actualizará de forma dinámica los días, horas y minutos transcurridos en sobriedad, así como el acumulado total de dinero ahorrado (€) y tiempo ganado (horas).

- **RF-03 (Registro de Recaídas y Reflexiones):** El sistema permitirá reiniciar un contador de sobriedad activo registrando la fecha/hora del reinicio junto con una nota escrita opcional de reflexión sobre el desencadenante.

- **RF-04 (Gestión de Hábitos Positivos):** El sistema permitirá registrar nuevos hábitos saludables configurando título, descripción, icono/color identificativo y días de frecuencia semanal.

- **RF-05 (Seguimiento y Registro Diario de Hábitos):** El sistema mostrará la lista de hábitos del día actual y permitirá marcar/desmarcar su cumplimiento mediante casillas interactivas con actualización inmediata de la barra de progreso diaria.

- **RF-06 (Historial e Hitos de Progreso):** El sistema evaluará el tiempo sobrio de cada contador y otorgará insignias/hitos visuales al alcanzar metas predefinidas (1 semana, 1 mes, 100 días, 1 año).

- **RF-07 (Autenticación Biométrica Nativa):** El sistema permitirá restringir el acceso a la aplicación o a la consulta del diario mediante la verificación de la huella dactilar del usuario.

- **RF-08 (Programación de Notificaciones Locales):** El sistema permitirá programar un recordatorio diario local a una hora fija configurable para recordar al usuario el registro de sus hábitos.

- **RF-09 (Configuración de Preferencias del Usuario):** El sistema permitirá modificar los parámetros generales de la app (activar/desactivar biometría, hora de notificación y selector de moneda).

- **RF-10 (Funcionamiento Offline-First y Persistencia):** El sistema almacenará toda la información en el almacenamiento local del dispositivo, garantizando el acceso y edición completa sin necesidad de conexión a Internet.

## 2.2. Requisitos No Funcionales (RNF)

Los requisitos no funcionales establecen los criterios de calidad, arquitectura y rendimiento del software:

- **RNF-01 (Persistencia Relacional y Clave-Valor):** La información estructurada (contadores, hábitos, registros) se almacenará en SQLite a través de la librería Room, mientras que las preferencias de usuario se guardarán en Jetpack DataStore.

- **RNF-02 (Concurrencia y No Bloqueo de la UI):** Las operaciones de lectura/escritura en base de datos e I/O se ejecutarán en segundo plano mediante Kotlin Coroutines en Dispatchers.IO, garantizando una interfaz reactiva a 60 FPS en Dispatchers.Main.

- **RNF-03 (Interfaz Declarativa y Accesibilidad):** La interfaz se desarrollará íntegramente en Jetpack Compose aplicando guías de Material Design 3, cumpliendo niveles básicos de accesibilidad WCAG 2.1 AA (contraste de color mínimo 4.5:1, etiquetas contentDescription para VoiceOver/TalkBack y áreas táctiles mínimas de 48dp).

- **RNF-04 (Arquitectura MVVM y Desacoplamiento):** El proyecto aplicará el patrón Model-View-ViewModel (MVVM) con Flujo Unidireccional de Datos (Unidirectional Data Flow), separando estrictamente la capa de presentación de la capa de datos/repositorio.

- **RNF-05 (Privacidad y Seguridad de Datos):** Ningún dato personal, nota de recaída o información de sobriedad se transmitirá a servidores externos, manteniéndose cifrada e inaccesible para otras aplicaciones en la memoria interna del dispositivo.

# 2.3 Historias de Usuario (HU) con Criterios de Aceptación

Formato estándar de especificación (Dado que... Cuando... Entonces...):

## 2.3.1. Módulo: Contadores y Sobriedad

### HU-01: Crear un nuevo contador de sobriedad

**Como** usuario, quiero registrar un nuevo hábito que deseo abandonar, para medir mi tiempo sobrio y el dinero que ahorro.

**Criterio de Aceptación:** Dado que el usuario pulsa el botón de añadir contador, cuando reintroduce el nombre, fecha de inicio y gasto diario estimado y pulsa "Guardar", entonces el nuevo contador aparece en el Dashboard y la BBDD local guarda el registro.

### HU-02: Visualizar el tiempo sobrio y ahorros en tiempo real

**Como** usuario, quiero ver el tiempo transcurrido y las métricas financieras acumuladas, para mantenerme motivado.

**Criterio de Aceptación:** Dado que existen contadores activos, cuando el usuario abre el Dashboard, entonces el sistema calcula y muestra de forma síncrona/reactiva los días/horas transcurridos y la suma total de euros ahorrados.

### HU-03: Registrar una recaída con nota de reflexión

**Como** usuario, quiero reiniciar el contador si sufro una recaída y escribir qué ocurrió, para analizar mis desencadenantes.

**Criterio de Aceptación:** Dado que el usuario está en el detalle de un contador, cuando pulsa "Reiniciar", confirma la acción y añade una nota, entonces la fecha de inicio se actualiza a la hora actual y la nota queda guardada en el historial de recaídas.

### HU-04: Consultar el historial de hitos y logros

**Como** usuario, quiero ver qué insignias o metas he alcanzado según mi tiempo sobrio, para celebrar mi progreso.

**Criterio de Aceptación:** Dado que un contador supera los 7, 30 o 100 días, cuando el usuario entra al detalle, entonces la app muestra destacada la insignia correspondiente desbloqueada.

## 2.3.2. Módulo: Hábitos Positivos

### HU-05: Crear un hábito saludable

**Como** usuario, quiero añadir un nuevo hábito positivo diario, para reemplazar conductas negativas.

**Criterio de Aceptación:** Dado que el usuario pulsa "Crear Hábito", cuando indica título, icono y días de la semana y guarda, entonces el hábito queda registrado en la base de datos Room.

### HU-06: Marcar hábito diario como completado

**Como** usuario, quiero marcar con un toque los hábitos completados hoy, para llevar un control ágil.

**Criterio de Aceptación:** Dado que el usuario está en la vista de hábitos del día, cuando pulsa en la casilla de verificación (checkbox), entonces la casilla se anima, el estado cambia a completado en la BBDD y la barra de progreso del día se actualiza.

### HU-07: Ver el progreso global del día

**Como** usuario, quiero ver qué porcentaje de mis hábitos he cumplido hoy, para evaluar mi rendimiento diario.

**Criterio de Aceptación:** Dado que hay 4 hábitos programados para hoy y se marcan 2, cuando el usuario observa la cabecera, entonces la barra muestra un 50% de cumplimiento en tiempo real.

## 2.3.3. Módulo: Sistema, Notificaciones y Biometría

### HU-08: Desbloquear la aplicación mediante huella dactilar

**Como** usuario, quiero proteger el acceso a la app con mi huella dactilar, para mantener mis registros en privado.

**Criterio de Aceptación:** Dado que la biometría está activada en Ajustes, cuando se inicia la aplicación, entonces se lanza el prompt nativo BiometricPrompt y no se muestra el contenido hasta que la lectura sea exitosa [4].

### HU-09: Configurar la hora de recordatorio diario

**Como** usuario, quiero recibir una notificación diaria a una hora concreta, para no olvidar registrar mis hábitos.

**Criterio de Aceptación:** Dado que el usuario accede a Ajustes y selecciona las 21:00 h, cuando guarda los cambios, entonces se programa la tarea en WorkManager para lanzar la notificación local cada día a esa hora [22].

### HU-10: Recibir la notificación local de recordatorio

**Como** usuario, quiero recibir una alerta en mi dispositivo incluso si la app está cerrada, para recordar mi seguimiento diario.

**Criterio de Aceptación:** Dado que llega la hora programada, cuando se ejecuta el worker en segundo plano, entonces el sistema muestra una notificación local en la barra superior que al pulsarse abre la pantalla de hábitos.

### HU-11: Modificar la moneda de cálculo de ahorro

**Como** usuario, quiero cambiar el símbolo de moneda (€, $, £), para adaptar las estadísticas a mi región.

**Criterio de Aceptación:** Dado que el usuario cambia la moneda a "$" en Ajustes, cuando vuelve al Dashboard, entonces todos los valores financieros se muestran formateados con el nuevo símbolo guardado en DataStore.

### HU-12: Editar o eliminar un hábito/contador existente

**Como** usuario, quiero poder modificar o borrar elementos antiguos, para mantener mi aplicación organizada.

**Criterio de Aceptación:** Dado que el usuario mantiene pulsado un elemento o entra a su edición, cuando selecciona "Eliminar" y confirma, entonces se elimina el registro y sus dependencias en cascada de la base de datos Room.
