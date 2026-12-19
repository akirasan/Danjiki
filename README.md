# Danjiki (断食)

App Android minimalista y **100 % open source** para el seguimiento de ayuno intermitente.

![Danjiki - Capturas principales](docs/screenshots/hero.png)

> **Privacidad por diseño:** sin anuncios, sin cuentas, sin rastreadores y **sin permiso de `INTERNET`**. Todo tu historial de ayunos se guarda exclusivamente en tu dispositivo.

## Descarga rápida (APK lista para instalar)

Si no quieres compilar desde Android Studio, puedes descargar el archivo `.apk` optimizado directamente desde la última release:

- **[Descargar Danjiki v1.0.0 (.apk · 3,7 MB)](https://github.com/akirasan/Danjiki/releases/latest)** *(requiere Android 13 / API 33 o superior)*.

## Capturas

<p align="center">
  <img src="docs/screenshots/showcase-01-timer.webp" width="49%" alt="Temporizador modo oscuro Zen y modo claro Trama ASCII" />
  <img src="docs/screenshots/showcase-02-phases.webp" width="49%" alt="Fases metabólicas y privacidad" />
</p>
<p align="center">
  <img src="docs/screenshots/showcase-03-history.webp" width="49%" alt="Estadísticas, gráfica semanal e historial JSON" />
  <img src="docs/screenshots/showcase-04-settings.webp" width="49%" alt="Personalización y estilos de anillo" />
</p>

## Características principales

- **Temporizador de ayuno y comida en tiempo real:**
  - Objetivos rápidos (`12:12`, `14:10`, `16:8`, `18:6`, `20:4`, `24h`, `36h`, `48h`) y objetivo personalizado hasta 168 h.
  - Edición de fecha y hora de inicio en cualquier momento y notas opcionales al finalizar cada ayuno.
- **Fases metabólicas interactivas y editables:**
  - Incluye 6 etapas metabólicas por defecto (*Digestión y absorción*, *Descenso de insulina*, *Quema de grasas*, *Cetosis metabólica*, *Autofagia celular* y *Renovación profunda*).
  - Permite añadir, editar, eliminar o restaurar las fases y su color.
- **4 estilos visuales para el anillo de progreso:**
  - *Trama ASCII*, *Halo punteado*, *Trazado Zen* y *Filamento doble*.
  - Color automático según fase metabólica, color del tema o selector de color personalizado.
- **Historial, estadísticas y gráfica semanal:**
  - Tarjetas de métricas (ayunos registrados, metas cumplidas, promedio, récord personal y racha actual).
  - Gráfica de progreso de la semana actual e historial agrupado por año y mes con edición y registro manual.
  - **Importar y exportar historial en JSON** con detección de duplicados.
- **Personalización y notificaciones locales:**
  - Tema Claro, Oscuro o Sistema + 6 paletas (*Esmeralda*, *Ámbar*, *Índigo*, *Coral*, *Océano* y *Material You*).
  - Avisos locales al cumplir el objetivo o cambiar de fase metabólica (reprogramados automáticamente tras reiniciar el dispositivo).
- **Widget adaptable para la pantalla de inicio:**
  - Tres tamaños responsivos (*Compact*, *Standard* y *Expanded*) con cronómetro en directo y fase actual.

## Permisos

El manifiesto declara únicamente dos permisos locales:

- `android.permission.POST_NOTIFICATIONS` (opcional, para avisos de objetivo y cambio de fase).
- `android.permission.RECEIVE_BOOT_COMPLETED` (para reprogramar alarmas locales tras reiniciar el móvil).

No solicita permiso de `INTERNET` ni incluye SDKs de analítica o publicidad.

## Stack técnico

- **Lenguaje:** Kotlin 2.2
- **UI:** Jetpack Compose + Material 3 (Compose BOM `2026.02.01`)
- **Persistencia:** SQLite local (`danjiki.db`) + `SharedPreferences` + backup JSON
- **SDK:** `minSdk = 33` (Android 13+), `compileSdk = 37`, `targetSdk = 37`
- **Widget:** Android `AppWidgetProvider` con `RemoteViews` responsivos

## Compilar desde Android Studio o terminal

1. Clona el repositorio:
   ```bash
   git clone https://github.com/akirasan/Danjiki.git
   cd Danjiki
   ```
2. Abre la carpeta en **Android Studio** (con Android SDK 37 y JDK 11+) o compila desde terminal:
   ```bash
   ./gradlew assembleDebug
   ```
   En Windows:
   ```powershell
   .\gradlew.bat assembleDebug
   ```

## Autor

Creada por **Jorge Pérez (`akirasan`)**:

- Blog: [akirasan.es](https://akirasan.es)
- X: [@akirasan](https://x.com/akirasan)
- Instagram: [@akirasan.maker](https://www.instagram.com/akirasan.maker/)

## Licencia

Distribuido bajo licencia **MIT**. Consulta [LICENSE](./LICENSE) para más detalles.
