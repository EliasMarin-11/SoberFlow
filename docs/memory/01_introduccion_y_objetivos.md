# Apartado 1: Introducción y Objetivos

## 1.1. Contexto y Motivación

El ritmo de vida contemporáneo y la constante exposición a hábitos de consumo o conductas repetitivas han incrementado la necesidad de herramientas personales orientadas a la autorregulación, la salud mental y la adopción de un estilo de vida saludable. En este escenario, la tecnología móvil nativa ofrece un canal continuo, privado y accesible para acompañar al usuario.

La presente memoria documenta el diseño, desarrollo y validación de **SoberFlow**, una aplicación móvil nativa para Android concebida para la gestión integral de la sobriedad frente a conductas adictivas o hábitos desfavorables (tales como el consumo de alcohol, tabaco, ludopatía o uso desmedido de redes sociales), combinada con la promoción activa de hábitos diarios positivos.

El proyecto se encuadra de forma explícita en el **Objetivo de Desarrollo Sostenible 3 (ODS 3: Salud y Bienestar)** de la Agenda 2030, promoviendo la prevención y el bienestar personal a través de soluciones digitales centradas en el usuario.

## 1.2. Objetivos del Proyecto

### Objetivo General

Desarrollar una aplicación móvil nativa en Kotlin para Android aplicando patrones de arquitectura modernos (MVVM), persistencia local estructurada (Room) y concurrencia no bloqueante (Corrutinas), proporcionando una experiencia de usuario fluida, accesible y segura.

### Objetivos Específicos

1. **Seguimiento Cuantitativo en Tiempo Real:** Implementar algoritmos asíncronos para el cálculo dinámico del tiempo en sobriedad (días, horas, minutos), cuantificando el impacto económico positivo (dinero ahorrado en euros) y el tiempo recuperado.
2. **Reflexión y Resiliencia:** Proveer un mecanismo de registro de recaídas que incentive la autoevaluación consciente mediante un diario de reflexión personal.
3. **Formación de Hábitos Saludables:** Diseñar una interfaz interactiva en Jetpack Compose para el control diario de metas positivas con indicadores visuales de progreso.
4. **Seguridad y Privacidad:** Integrar mecanismos nativos de autenticación biométrica (`BiometricPrompt`) para garantizar la confidencialidad de la información sensible del usuario de forma local (*offline-first*).
5. **Automatización e Integración Continua:** Establecer un flujo de trabajo colaborativo basado en Git, control de calidad mediante GitHub Actions y cumplimiento de pautas de accesibilidad WCAG 2.1 AA.

## 1.3. Alcance y Público Objetivo

SoberFlow está dirigida a cualquier persona que busque iniciar o mantener un proceso de cambio personal, requiriendo un control cuantitativo y cualitativo de sus metas. La aplicación se ha concebido bajo el principio *offline-first*, garantizando que la totalidad de los datos residan en la memoria local del dispositivo sin requerir servicios en la nube ni conexión a Internet, maximizando así la privacidad del usuario.
