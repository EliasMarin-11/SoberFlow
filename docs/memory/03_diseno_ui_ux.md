# Apartado 3: Diseño de la Interfaz y Experiencia de Usuario (UI/UX)

## 3.1. Filosofía de Diseño y Paradigma Declarativo

El diseño de la interfaz de usuario de **SoberFlow** se ha concebido bajo el paradigma de **UI Declarativa**, utilizando **Jetpack Compose** como framework nativo en Kotlin y adhiriéndose a las directrices de **Material Design 3 (M3)**.

A diferencia de las interfaces imperativas tradicionales basadas en XML, Jetpack Compose permite definir las pantallas mediante funciones reactivas `@Composable` que actualizan automáticamente la interfaz al cambiar el estado observable. Esta aproximación elimina la manipulación manual de vistas, reduciendo errores de inconsistencia visual y garantizando una tasa de refresco fluida de 60 FPS en las transiciones.

Los principios clave de diseño aplicados son:

- **Material como metáfora visual:** Uso de elevaciones, capas y sombras suaves para establecer una jerarquía de información intuitiva.
- **Simplicidad y claridad:** Eliminación de elementos decorativos innecesarios para centrar la atención del usuario en su progreso cuantitativo (días sobrio, dinero ahorrado).
- **Feedback inmediato:** Respuesta háptica o visual inmediata ante cada interacción (p. ej., animaciones al completar un hábito o confirmaciones de guardado).

---

## 3.2. Arquitectura de Pantallas y Flujo de Navegación

La aplicación se estructura bajo un esquema de **navegación centralizada** mediante un contenedor único (`NavHost`) apoyado en una barra de navegación inferior (`NavigationBar` / `BottomNavigation`). La navegación es fluida, jerárquica y libre de callejones sin salida.

El siguiente esquema representa el flujo principal de navegación de la aplicación:

```text
                  ┌─────────────────────────────────┐
                  │    Pantalla de Biometría        │
                  │   (BiometricPrompt Dialog)      │
                  └──────────────┬──────────────────┘
                                 │
                           (Autenticado)
                                 │
                                 ▼
                  ┌─────────────────────────────────┐
                  │      Dashboard Principal        │
                  │   (Contadores + Métricas)       │
                  └──────────────┬──────────────────┘
                                 │
               ┌─────────────────┴─────────────────┐
               │                                   │
               ▼                                   ▼
      ┌─────────────────────────┐       ┌─────────────────────────┐
      │  Gestor de Hábitos      │       │  Ajustes y Config.      │
      │  (Progreso diario)      │       │  (Biometría/Notif.)     │
      └────────────┬────────────┘       └─────────────────────────┘
                   │
                   ▼
      ┌─────────────────────────┐
      │ Detalle del Contador    │
      │ (Diario de Recaídas)    │
      └─────────────────────────┘
```

### Descripción de las Pantallas Principales

**1. Pantalla 1: Dashboard de Sobriedad (`DashboardScreen`)**

- **Propósito:** Vista principal que ofrece un resumen visual inmediato del estado del usuario.
- **Componentes:**
  - *Cabecera de Métricas Acumuladas:* Tarjeta destacada con el cálculo total en tiempo real de dinero ahorrado (€) y tiempo ganado.
  - *Grid de Contadores:* Listado de tarjetas individuales (`CounterCard`) con los contadores activos, mostrando días, horas y minutos transcurridos.
  - *Botón de Acción Flotante (FAB):* Acceso rápido para añadir un nuevo contador de sobriedad.

**2. Pantalla 2: Gestor de Hábitos Saludables (`HabitsScreen`)**

- **Propósito:** Control diario e interactivo de rutinas positivas (ejercicio, lectura, meditación).
- **Componentes:**
  - *Barra de Progreso Diaria:* Indicador de porcentaje de cumplimiento del día.
  - *Lista de Hábitos (`HabitItem`):* Filas interactivas con casillas de verificación animadas (*checkboxes*).
  - *Diálogo de Creación:* Ventana modal para registrar un nuevo hábito especificando nombre, icono y frecuencia semanal.

**3. Pantalla 3: Detalle y Diario de Recaídas (`CounterDetailScreen`)**

- **Propósito:** Inspección profunda de un contador específico y gestión reflexiva del reinicio.
- **Componentes:**
  - *Reloj/Desglose Temporal:* Cronómetro detallado de tiempo sobrio.
  - *Botonera de Acción:* Botón de reinicio que despliega el *Diario de Reflexión* para registrar desencadenantes antes de poner el contador a cero.
  - *Historial de Recaídas:* Lista cronológica de reinicios pasados con sus notas asociadas.

**4. Pantalla 4: Ajustes y Configuración (`SettingsScreen`)**

- **Propósito:** Gestión de la privacidad y personalización general.
- **Componentes:**
  - *Interruptor de Biometría (`Switch`):* Activa/desactiva la protección por huella dactilar (`BiometricPrompt`).
  - *Selector de Hora de Notificación:* Configuración del recordatorio diario en segundo plano.
  - *Selector de Divisa:* Selección de moneda regional (€, $, £).

---

## 3.3. Usabilidad y Accesibilidad (WCAG 2.1 AA y Reglas de Shneiderman)

La usabilidad se ha estructurado siguiendo las **Ocho Reglas de Oro del Diseño de Interfaces** de Ben Shneiderman. En materia de accesibilidad, el proyecto cumple con los **cuatro principios fundamentales de las WCAG** (Perceptible, Operable, Comprensible y Robusto) y garantiza la conformidad con el **Nivel AA de las WCAG 2.1** y el Real Decreto 1112/2018.

### Aplicación de las 8 Reglas de Oro de Ben Shneiderman

1. **Esforzarse por la consistencia:** Todos los botones primarios, tarjetas e iconos mantienen un estilo y posicionamiento uniforme en las 4 pantallas mediante el tema centralizado de Material 3.
2. **Permitir atajos para usuarios frecuentes:** Acceso directo desde la pantalla principal mediante el botón flotante (`FAB`) y gestos rápidos para marcar hábitos completados sin entrar al detalle.
3. **Ofrecer retroalimentación informativa:** Indicadores visuales de carga durante consultas a Room y animaciones de confirmación al guardar un diario o marcar un hábito.
4. **Diseñar diálogos que produzcan cierre:** Las ventanas modales muestran botones claros de *"Guardar"* o *"Cancelar"*, seguidos de un mensaje de confirmación (*Snackbar*).
5. **Ofrecer prevención y manejo de errores simples:** Deshabilitación automática del botón *"Guardar"* en formularios cuando los campos obligatorios estén vacíos o contengan valores inválidos.
6. **Permitir deshacer acciones:** Opción de *"Deshacer"* temporal vía *Snackbar* tras marcar por error un hábito como completado o al eliminar una entrada del diario.
7. **Apoyar el control interno del usuario:** El usuario decide cuándo reiniciar un contador o activar la biometría, sin procesos automáticos no solicitados.
8. **Reducir la carga de memoria a corto plazo:** Presentación visual de datos mediante tarjetas descriptivas con iconos claros, evitando que el usuario deba recordar cifras o nombres de memoria.

### Cumplimiento del Nivel AA de Accesibilidad (WCAG 2.1)

- **Contraste de Color Accesible:** Se asegura una relación de contraste mínima de **4.5:1** en texto normal sobre fondo para cumplir con el nivel AA.
- **Compatibilidad con Lectores de Pantalla (TalkBack):** Todos los elementos interactivos incorporan etiquetas de accesibilidad mediante `contentDescription` en Jetpack Compose.
- **Áreas Táctiles Mínimas:** Los elementos interactivos garantizan una dimensión táctil mínima adecuada (mínimo **48dp x 48dp**) para facilitar la interacción.
- **Tipografía Escalable:** Las fuentes se definen en unidades `sp` (Scale-independent Pixels), permitiendo ajustar el texto según las preferencias del sistema sin romper la maquetación.

---

## 3.4. Adaptabilidad y Consistencia Visual

SoberFlow implementa un tema adaptativo completo:

- **Soporte para Modo Claro / Oscuro Dinámico:** Esquemas de color adaptativos en `ui/theme/Color.kt` compatibles con color dinámico (*Material You*) en Android 12 o superior.
- **Layouts Flexibles:** Uso de componentes como `LazyColumn` y `LazyVerticalGrid` que se reestructuran automáticamente según la orientación y el tamaño del dispositivo.
