# SoberFlow

> **Aplicación móvil nativa en Kotlin para el seguimiento de sobriedad, gestión de hábitos saludables y control de ahorro personal.**

---

## Descripción del Proyecto

**SoberFlow** es una aplicación móvil nativa desarrollada en Kotlin para Android que ayuda a los usuarios a realizar un seguimiento preciso de su tiempo sobrio frente a múltiples adicciones o conductas a abandonar (alcohol, tabaco, apuestas, redes sociales, etc.).

El proyecto se alinea con el **ODS 3 (Salud y Bienestar)** de la Agenda 2030, ofreciendo herramientas visuales para calcular en tiempo real el dinero ahorrado (€) y el tiempo ganado, junto a un diario de reflexión ante recaídas, seguimiento de hábitos positivos diarios, protección biométrica por huella dactilar y notificaciones locales programadas.

*Proyecto desarrollado para la asignatura **Programación de Aplicaciones Móviles Nativas (PAMN)** del Grado en Ingeniería Informática (ULPGC).*

---

## Características Principales

- **Dashboard Multi-Contador:** Registro y seguimiento en tiempo real de días, horas y minutos en sobriedad.
- **Cálculo de Impacto Económico y Temporal:** Estadísticas acumuladas de ahorro (€) y tiempo recuperado.
- **Diario de Recaídas y Reflexión:** Registro de desencadenantes y notas de aprendizaje al reiniciar un contador.
- **Gestor de Hábitos Saludables:** Listado interactivo diario con barra de progreso de cumplimiento.
- **Seguridad Biométrica Nativa:** Restricción de acceso mediante huella dactilar (`BiometricPrompt`).
- **Recordatorios Locales:** Notificaciones diarias programadas mediante `WorkManager`.
- **Diseño Declarativo y Accesible:** Interfaz adaptada a Material Design 3 con Jetpack Compose y accesibilidad WCAG 2.1 AA.

---

## 🛠️ Stack Tecnológico y Arquitectura

- **Lenguaje:** Kotlin (SDK Mínimo 26 / Target 34).
- **UI Framework:** Jetpack Compose + Material Design 3.
- **Arquitectura:** MVVM (Model-View-ViewModel) + Unidirectional Data Flow (UDF).
- **Persistencia de Datos:**
  - Base de Datos Relacional: **Room (SQLite)**.
  - Preferencias: **Jetpack DataStore**.
- **Concurrencia:** Kotlin Coroutines (`Dispatchers.IO` / `Dispatchers.Main`) + `StateFlow`.
- **Componentes Nativos:** `BiometricPrompt` & `WorkManager`.
- **CI/CD:** GitHub Actions (`android.yml`).

---

## Integrantes del Equipo

- **Desarrollador/a 1:** [Miguel Alonso Corimanya Rojas / miguelalonsocorimanyarojas-boop] — *Capa de Datos, Room y Dominio*.
- **Desarrollador/a 2:** [Elías Marín Otero / EliasMarin-11] — *Capa de Presentación, ViewModel y Compose UI*.
- **Desarrollador/a 3:** [Alejandro José Mentado García / Alejajadro05] — *Integraciones Nativas, CI/CD y Calidad*.

---

## 🚀 Instalación y Compilación

```bash
# Clonar repositorio
git clone URL_DEL_REPOSITORIO

# Entrar en el directorio del proyecto
cd SoberFlow

# Abrir en Android Studio y compilar
./gradlew assembleDebug
