# 📱 TaskLauncher

[Español](#español) | [English](#english)

---

## <a name="español"></a>🇪🇸 Español

### 🚀 Descripción General
**TaskLauncher** es un lanzador de aplicaciones (Launcher) para Android **minimalista y enfocado en la productividad**, diseñado en **Kotlin y Jetpack Compose**. Su objetivo principal es reducir las distracciones digitales y el uso impulsivo del teléfono, condicionando el acceso a aplicaciones de ocio (*Leisure Apps*) a la resolución y cumplimiento de tus tareas diarias pendientes.

---

### ✨ Características Principales

#### 🎯 1. Gestión de Tareas e Ideas
* **Bloqueo Inteligente de Ocio**: Las aplicaciones de ocio permanecen bloqueadas hasta que completas tus tareas pendientes con el nivel de urgencia configurado.
* **Sección de Ideas (💡)**: Pestaña separada e independiente para anotar pensamientos e ideas rápidas que no bloquean las aplicaciones de ocio ni requieren fechas límite.
* **Posponer Tareas Rápido (⏱️)**: Botón de reloj en cada tarea para posponerla de forma relativa a la hora actual (+1h, +3h, +6h, +12h, +1 día).
* **Repetición Inteligente**: Soporte para tareas recurrentes (Diaria, Semanal, Bisemanal y Mensual a 28 días exactos). Al completarse, se recalcula la siguiente fecha a partir de la fecha escrita o el día actual.
* **Gestión de Tareas Futuras**: Pantalla en los Ajustes para inspeccionar, editar, borrar o adelantar el marcado de tareas programadas para días/horas posteriores.

#### 📱 2. Pantalla Principal y Cajón de Aplicaciones
* **Pantalla de Inicio Minimalista**: Reloj grande, fecha, estado e información del reproductor de música actual, lista de tareas fijada y hasta 5 aplicaciones *HOME* de acceso rápido.
* **Acciones en Línea (Inline Actions)**: Mantén pulsada cualquier app en el Home o en el Cajón para desplegar iconos inmediatos para **Renombrar**, **Abrir Ajustes** o **Desinstalar**. Altura fija sin saltos visuales (*Layout Shift*).
* **Categorización de Aplicaciones**:
  * `HOME`: Apps fijadas en la pantalla de inicio (máximo 5).
  * `UTILITY`: Apps de trabajo o esenciales (siempre accesibles).
  * `LEISURE`: Apps de entretenimiento (bloqueadas si hay tareas pendientes).
  * `HIDDEN`: Apps ocultas del cajón.
  * `UNCATEGORIZED`: Apps sin clasificar.

#### 🎵 3. Integración Multimedia
* **Controles Compactos**: Controles sencillos (*Anterior*, *Play/Pausa*, *Siguiente*) integrados directamente en el Home.
* **Vinculación Exclusiva**: Muestra la canción y artista únicamente de la aplicación de música predeterminada seleccionada en Ajustes (ej. *MissingCore*), ignorando otras fuentes multimedia.
* **Acceso Directo**: Tocar el texto de la música abre la app de música predeterminada o solicita el acceso al oyente de notificaciones si no está concedido.

#### ⚙️ 4. Ajustes Avanzados del Lanzador
* **Gestor de Tareas Futuras**: Control total sobre la programación del futuro.
* **Organizador de Categorías de Apps**: Clasificador visual para cada app instalada.
* **Modo Claro / Oscuro / Sistema**: Soporte completo para el tema Oscuro OLED (*AMOLED Pitch Black*).
* **Filtros de Urgencia**: Elige qué nivel de urgencia (`LOW`, `NORMAL`, `HIGH`) activa el bloqueo de apps.
* **Bloquear Cajón de Apps**: Opción para impedir desplegar el cajón si hay tareas pendientes.
* **Ocultar Apps Bloqueadas**: Opción para hacer desaparecer las apps de ocio en lugar de mostrar avisos.
* **Selección de Reproductor**: Elige qué app de música instalada controlarán los botones del Home.

---

### ⚡ Rendimiento y Ahorro de Batería
* **Orientación Vertical Forzada**: Inmune a giros accidentales de pantalla.
* **Reloj del Sistema Pasivo (`ACTION_TIME_TICK`)**: Sin bucles infinitos en segundo plano; Android despierta el reloj exactamente al cambiar de minuto.
* **Anotaciones `@Immutable` en Compose**: Modelos de datos optimizados para que Jetpack Compose omita la recomposición de elementos que no han cambiado al hacer scroll.
* **Hilo Secundario (`Dispatchers.Default` & `IO`)**: Filtrado y ordenación de tareas ejecutados fuera del hilo principal de interfaz para garantizar 60 FPS constantes.
* **Protección contra Actividades Duplicadas**: Filtrado automático de accesos directos duplicados en aplicaciones de ciertos fabricantes.

---

### 🛠️ Arquitectura y Tecnologías
* **Lenguaje**: Kotlin
* **UI**: Jetpack Compose + Material Design 3
* **Arquitectura**: MVVM (Model - View - ViewModel) + StateFlow / SharedFlow
* **Persistencia**: Jetpack DataStore (Preferences) + Gson
* **Inyección / ViewModel**: AndroidX Lifecycle ViewModel & LiveData/Flow Compose

---

## <a name="english"></a>🇬🇧 English

### 🚀 Overview
**TaskLauncher** is a **minimalist, productivity-focused Android Launcher** built with **Kotlin and Jetpack Compose**. Its primary goal is to reduce digital distractions and impulsive phone usage by tying access to leisure applications (*Leisure Apps*) to the completion of your pending daily tasks.

---

### ✨ Key Features

#### 🎯 1. Task & Idea Management
* **Productivity-Based App Locking**: Leisure apps remain locked until you complete pending tasks matching your configured urgency threshold.
* **Ideas Section (💡)**: A separate tab for capturing quick thoughts and notes that never block leisure apps or require deadlines.
* **Quick Task Delay (⏱️)**: Clock button on each task to postpone it relative to the current moment (+1h, +3h, +6h, +12h, +1 day).
* **Smart Recurrence**: Support for recurring tasks (Daily, Weekly, Biweekly, and Monthly at exactly 28 days). Upon completion, the next due date is recalculated based on the scheduled date or current day.
* **Future Tasks Management**: Dedicated Settings screen to inspect, edit, delete, or complete future/scheduled tasks ahead of time.

#### 📱 2. Home Screen & App Drawer
* **Minimalist Home Screen**: Clean clock, date, current song & artist info, mini media controls, fixed height task list, and up to 5 pinned *HOME* apps.
* **Inline Actions**: Long-press any app in the Home screen or App Drawer to reveal immediate inline action buttons (**Rename**, **Open Settings**, or **Uninstall**) with fixed row height to avoid layout shift.
* **App Categorization**:
  * `HOME`: Pinned home screen apps (max 5).
  * `UTILITY`: Essential / work apps (always accessible).
  * `LEISURE`: Entertainment apps (locked when blocking tasks are pending).
  * `HIDDEN`: Hidden from app drawer.
  * `UNCATEGORIZED`: Unclassified apps.

#### 🎵 3. Music Player Integration
* **Compact Controls**: Clean 3-button playback controls (*Previous*, *Play/Pause*, *Next*) embedded on the home screen.
* **Exclusive App Target**: Displays track and artist info exclusively for your selected default music app (e.g., *MissingCore*), ignoring all other media notifications.
* **Direct Shortcut**: Tapping the music info opens your default music app or prompts for Notification Listener access if missing.

#### ⚙️ 4. Advanced Launcher Settings
* **Future Tasks Manager**: Complete control over upcoming schedule.
* **App Categories Organizer**: Visual categorizer for all installed applications.
* **Light / Dark / System Theme**: Full support for AMOLED Pitch Black dark theme.
* **Urgency Blocking Threshold**: Choose which urgency level (`LOW`, `NORMAL`, `HIGH`) triggers leisure app locking.
* **Lock App Drawer**: Option to block swiping up the app drawer when tasks are pending.
* **Hide Blocked Apps**: Option to completely remove leisure apps from lists instead of showing block toasts.
* **Default Music Player Picker**: Select which installed music app is controlled by the home screen player.

---

### ⚡ Performance & Battery Optimizations
* **Forced Portrait Orientation**: Prevents unwanted layout rotations.
* **Passive System Clock (`ACTION_TIME_TICK`)**: No background polling loops; Android wakes up the clock exactly on minute boundaries.
* **`@Immutable` Compose Annotations**: Optimized data models allowing Jetpack Compose to skip recomposition of untouched list items during scrolling.
* **Background Threading (`Dispatchers.Default` & `IO`)**: Offloaded task filtering and sorting routines from the UI thread to guarantee a solid 60 FPS.
* **Duplicate Activity Shield**: Automatic filtering for duplicate launcher entries on custom vendor ROMs.

---

### 🛠️ Architecture & Tech Stack
* **Language**: Kotlin
* **UI Framework**: Jetpack Compose + Material Design 3
* **Architecture**: MVVM (Model - View - ViewModel) + StateFlow / SharedFlow
* **Persistence**: Jetpack DataStore (Preferences) + Gson
* **Build System**: Gradle (KTS)

---

### 📦 License
Distributed under the MIT License. See `LICENSE` for more information.
