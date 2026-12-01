package com.example.tasklauncher.ui

import android.app.Application
import android.content.BroadcastReceiver
import android.net.Uri
import android.content.Context
import android.content.Intent
import android.content.IntentFilter
import android.os.Build
import android.app.SearchManager
import android.provider.MediaStore
import android.content.pm.PackageManager
import android.content.pm.ResolveInfo
import android.provider.AlarmClock
import android.content.ComponentName
import android.media.AudioManager
import android.os.SystemClock
import android.view.KeyEvent
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.example.tasklauncher.LauncherNotificationService
import com.example.tasklauncher.data.AppCategory
import com.example.tasklauncher.data.AppInfo
import com.example.tasklauncher.data.LauncherRepository
import com.example.tasklauncher.data.Task
import com.example.tasklauncher.data.Idea
import com.example.tasklauncher.data.TaskUrgency
import com.example.tasklauncher.data.TaskRecurrence
import com.example.tasklauncher.data.TaskSortOption
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.flowOn
import kotlinx.coroutines.Job
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.delay
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch
import java.time.LocalDateTime
import java.time.LocalDate
import java.time.LocalTime

class LauncherViewModel(application: Application) : AndroidViewModel(application) {
    private val repository = LauncherRepository(application)
    private val packageManager = application.packageManager

    private val autoDeleteJobs = mutableMapOf<String, Job>()

    private val _isPlaying = MutableStateFlow(false)
    val isPlaying: StateFlow<Boolean> = _isPlaying.asStateFlow()

    private val _songTitle = MutableStateFlow<String?>(null)
    val songTitle: StateFlow<String?> = combine(
        _songTitle,
        LauncherNotificationService.currentTrack,
        LauncherNotificationService.currentPackage,
        repository.defaultMusicPlayerFlow
    ) { fromReceiver, notifTrack, notifPkg, targetPkg ->
        if (notifPkg == targetPkg && !notifTrack.isNullOrBlank()) {
            notifTrack
        } else if (notifPkg == null && !fromReceiver.isNullOrBlank()) {
            fromReceiver
        } else {
            null
        }
    }.stateIn(viewModelScope, SharingStarted.Lazily, null)

    private val _songArtist = MutableStateFlow<String?>(null)
    val songArtist: StateFlow<String?> = combine(
        _songArtist,
        LauncherNotificationService.currentArtist,
        LauncherNotificationService.currentPackage,
        repository.defaultMusicPlayerFlow
    ) { fromReceiver, notifArtist, notifPkg, targetPkg ->
        if (notifPkg == targetPkg && !notifArtist.isNullOrBlank()) {
            notifArtist
        } else if (notifPkg == null && !fromReceiver.isNullOrBlank()) {
            fromReceiver
        } else {
            null
        }
    }.stateIn(viewModelScope, SharingStarted.Lazily, null)

    private val mediaReceiver = object : BroadcastReceiver() {
        override fun onReceive(context: Context?, intent: Intent?) {
            if (intent == null) return
            
            // Si el intent notifica cambio de estado de reproducción
            if (intent.action?.endsWith("playstatechanged") == true || intent.action?.endsWith("PLAYBACK_STATE_CHANGED") == true) {
                val isPlaying = intent.getBooleanExtra("playing", false) 
                    || intent.getBooleanExtra("playstate", false)
                _isPlaying.value = isPlaying
            }
            
            val bundle = intent.extras ?: return
            
            val track = bundle.getString("track")
                ?: bundle.getString("title")
                ?: bundle.getString("song")
                ?: bundle.getString("track_name")
                ?: bundle.getString("song_name")
                ?: bundle.getCharSequence("android.media.metadata.TITLE")?.toString()

            val artist = bundle.getString("artist")
                ?: bundle.getString("artist_name")
                ?: bundle.getString("album_artist")
                ?: bundle.getCharSequence("android.media.metadata.ARTIST")?.toString()

            if (!track.isNullOrBlank()) {
                _songTitle.value = track
                _songArtist.value = artist ?: ""
            }
        }
    }

    val sortOption: StateFlow<TaskSortOption> = repository.sortOptionFlow
        .stateIn(viewModelScope, SharingStarted.Lazily, TaskSortOption.DUE_DATE)

    private val _currentTime = MutableStateFlow(LocalDateTime.now())
    val currentTime: StateFlow<LocalDateTime> = _currentTime.asStateFlow()

    private fun isTaskTimeReached(task: Task, now: LocalDateTime): Boolean {
        if (task.date.isNullOrBlank() && task.time.isNullOrBlank()) return true
        
        val createdDate = java.time.Instant.ofEpochMilli(task.timestamp).atZone(java.time.ZoneId.systemDefault()).toLocalDateTime()
        var targetYear = createdDate.year
        var month = createdDate.monthValue
        var day = createdDate.dayOfMonth
        
        if (!task.date.isNullOrBlank()) {
            val parts = task.date.split("/")
            day = parts.getOrNull(0)?.toIntOrNull() ?: day
            month = parts.getOrNull(1)?.toIntOrNull() ?: month
            
            // Si el mes objetivo es menor que el mes en que se creó (ej. se crea en Diciembre para Enero)
            if (month < createdDate.monthValue) {
                targetYear += 1
            }
        }
        
        var hour = 10
        var minute = 0
        
        if (!task.time.isNullOrBlank()) {
            val parts = task.time.split(":")
            hour = parts.getOrNull(0)?.toIntOrNull() ?: hour
            minute = parts.getOrNull(1)?.toIntOrNull() ?: minute
        }
        
        return try {
            val targetDateTime = LocalDateTime.of(targetYear, month, day, hour, minute)
            !now.isBefore(targetDateTime)
        } catch (_: Exception) {
            true // Si la fecha es inválida, se muestra siempre
        }
    }

    val tasks: StateFlow<List<Task>> = repository.tasksFlow
        .combine(_currentTime) { taskList, now ->
            taskList.filter { !it.isHidden && isTaskTimeReached(it, now) }
        }
        .combine(repository.sortOptionFlow) { taskList, sort ->
            sortTasks(taskList, sort)
        }
        .flowOn(Dispatchers.Default)
        .stateIn(viewModelScope, SharingStarted.Lazily, emptyList())

    val futureTasks: StateFlow<List<Task>> = repository.tasksFlow
        .combine(_currentTime) { taskList, now ->
            taskList.filter { !it.isHidden && !isTaskTimeReached(it, now) }
        }
        .combine(repository.sortOptionFlow) { taskList, sort ->
            sortTasks(taskList, sort)
        }
        .flowOn(Dispatchers.Default)
        .stateIn(viewModelScope, SharingStarted.Lazily, emptyList())

    val themePref: StateFlow<Int> = repository.themePrefFlow.stateIn(viewModelScope, SharingStarted.Lazily, 0)
    val blockingUrgency: StateFlow<TaskUrgency> = repository.blockingUrgencyFlow.stateIn(viewModelScope, SharingStarted.Lazily, TaskUrgency.LOW)
    val blockAppDrawer: StateFlow<Boolean> = repository.blockAppDrawerFlow.stateIn(viewModelScope, SharingStarted.Lazily, false)
    val hideBlockedApps: StateFlow<Boolean> = repository.hideBlockedAppsFlow.stateIn(viewModelScope, SharingStarted.Lazily, false)
    val defaultMusicPlayer: StateFlow<String> = repository.defaultMusicPlayerFlow.stateIn(viewModelScope, SharingStarted.Lazily, "com.cyanchill.missingcore.music")

    val isLeisureUnlocked: StateFlow<Boolean> = repository.tasksFlow
        .combine(_currentTime) { taskList, now -> taskList to now }
        .combine(repository.blockingUrgencyFlow) { (allTasksList, now), blockUrgency -> 
            val visibleTasks = allTasksList.filter { !it.isHidden && isTaskTimeReached(it, now) }
            val blockingTasks = visibleTasks.filter { it.urgency >= blockUrgency }
            // Leisure unlocks if there are NO incomplete blocking tasks
            blockingTasks.none { !it.isCompleted }
        }
        .flowOn(Dispatchers.Default)
        .stateIn(viewModelScope, SharingStarted.Lazily, false)

    private val _refreshAppsTrigger = MutableStateFlow(System.currentTimeMillis())

    fun refreshInstalledApps() {
        _refreshAppsTrigger.value = System.currentTimeMillis()
    }

    fun checkPlaybackState() {
        viewModelScope.launch(Dispatchers.IO) {
            val audioManager = getApplication<Application>().getSystemService(Context.AUDIO_SERVICE) as AudioManager
            _isPlaying.value = audioManager.isMusicActive
        }
    }

    val installedApps: StateFlow<List<AppInfo>> = combine(
        _refreshAppsTrigger,
        repository.appCategoriesFlow,
        repository.appCustomNamesFlow
    ) { _, categoryMap, customNamesMap ->
        loadInstalledApps(categoryMap, customNamesMap)
    }.flowOn(Dispatchers.IO).stateIn(viewModelScope, SharingStarted.Lazily, emptyList())
    
    val ideas: StateFlow<List<Idea>> = repository.ideasFlow.stateIn(viewModelScope, SharingStarted.Lazily, emptyList())

    val displayedApps: StateFlow<List<AppInfo>> = combine(
        installedApps,
        isLeisureUnlocked,
        repository.hideBlockedAppsFlow
    ) { apps, unlocked, hideBlocked ->
        if (hideBlocked && !unlocked) {
            apps.filter { it.category != AppCategory.LEISURE }
        } else {
            apps
        }
    }.flowOn(Dispatchers.Default).stateIn(viewModelScope, SharingStarted.Lazily, emptyList())

    init {
        val app = getApplication<Application>()
        val filter = IntentFilter().apply {
            addAction("com.android.music.metachanged")
            addAction("com.android.music.playstatechanged")
            addAction("com.android.music.updateprogress")
            addAction("com.cyanchill.missingcore.music.metachanged")
            addAction("com.cyanchill.missingcore.music.playstatechanged")
            addAction("com.cyanchill.missingcore.music.METADATA_CHANGED")
            addAction("com.cyanchill.missingcore.music.PLAYBACK_STATE_CHANGED")
            addAction("com.spotify.music.metachanged")
            addAction("com.sec.android.app.music.metachanged")
            addAction("com.miui.player.metachanged")
            addAction("com.htc.music.metachanged")
            addAction("fm.last.android.metachanged")
            addAction("com.nullsoft.winamp.metachanged")
        }
        
        try {
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                app.registerReceiver(mediaReceiver, filter, Context.RECEIVER_EXPORTED)
            } else {
                // A partir de Android 14, RECEIVER_EXPORTED es obligatorio
                @Suppress("UnspecifiedRegisterReceiverFlag")
                app.registerReceiver(mediaReceiver, filter)
            }
        } catch (e: Exception) {
            e.printStackTrace()
        }

        viewModelScope.launch {
            val intentFilter = IntentFilter(Intent.ACTION_TIME_TICK)
            val timeReceiver = object : BroadcastReceiver() {
                override fun onReceive(context: Context?, intent: Intent?) {
                    _currentTime.value = LocalDateTime.now()
                }
            }
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                app.registerReceiver(timeReceiver, intentFilter, Context.RECEIVER_EXPORTED)
            } else {
                @Suppress("UnspecifiedRegisterReceiverFlag")
                app.registerReceiver(timeReceiver, intentFilter)
            }
        }

        // Eliminar bucle de comprobación de isMusicActive.
        // Se asume que el MediaButtonReceiver y la función togglePlayPause() actualizarán este valor
        // y así eliminamos el wake-lock infinito que consume batería.

        // Programar borrado automático suave tras completar una tarea (300ms para permitir ver la animación del checkbox)
        viewModelScope.launch(Dispatchers.IO) {
            tasks.collect { currentTasks ->
                currentTasks.filter { it.isCompleted }.forEach { completedTask ->
                    if (!autoDeleteJobs.containsKey(completedTask.id)) {
                        autoDeleteJobs[completedTask.id] = viewModelScope.launch(Dispatchers.IO) {
                            delay(300)
                            
                            // Re-crear tarea si es recurrente
                            if (completedTask.recurrence != TaskRecurrence.NONE) {
                                val nextDate = calculateNextDate(completedTask.date, completedTask.recurrence)
                                repository.addTask(
                                    title = completedTask.title,
                                    date = nextDate,
                                    time = completedTask.time,
                                    urgency = completedTask.urgency,
                                    recurrence = completedTask.recurrence
                                )
                            }
                            
                            repository.deleteTask(completedTask.id)
                            autoDeleteJobs.remove(completedTask.id)
                        }
                    }
                }
            }
        }
    }

    private fun calculateNextDate(currentDate: String?, recurrence: TaskRecurrence): String? {
        if (recurrence == TaskRecurrence.NONE) return null
        val now = java.time.LocalDate.now()
        val parsedDate = if (!currentDate.isNullOrBlank()) {
            try {
                val parts = currentDate.split("/")
                val day = parts[0].toInt()
                val month = parts[1].toInt()
                java.time.LocalDate.of(now.year, month, day)
            } catch (_: Exception) {
                now
            }
        } else {
            now
        }

        var nextDate = when (recurrence) {
            TaskRecurrence.DAILY -> parsedDate.plusDays(1)
            TaskRecurrence.WEEKLY -> parsedDate.plusWeeks(1)
            TaskRecurrence.BIWEEKLY -> parsedDate.plusWeeks(2)
            TaskRecurrence.MONTHLY -> parsedDate.plusDays(28) // Ajustado a 28 días exactos
            else -> parsedDate
        }

        if (nextDate.isBefore(now)) {
            nextDate = when (recurrence) {
                TaskRecurrence.DAILY -> now.plusDays(1)
                TaskRecurrence.WEEKLY -> now.plusWeeks(1)
                TaskRecurrence.BIWEEKLY -> now.plusWeeks(2)
                TaskRecurrence.MONTHLY -> now.plusDays(28)
                else -> now
            }
        }

        return nextDate.format(java.time.format.DateTimeFormatter.ofPattern("dd/MM"))
    }

    private fun loadInstalledApps(categoryMap: Map<String, String>, customNamesMap: Map<String, String>): List<AppInfo> {
        val intent = Intent(Intent.ACTION_MAIN, null).apply {
            addCategory(Intent.CATEGORY_LAUNCHER)
        }
        val resolveInfos: List<ResolveInfo> = packageManager.queryIntentActivities(intent, 0)
        
        // Optimización: Usar asSequence() para evitar listas intermedias mapeando grandes cantidades de apps
        // distinctBy asegura que si una app tiene varios accesos directos (activities), solo mostremos uno
        return resolveInfos.asSequence()
            .distinctBy { it.activityInfo.packageName }
            .map { resolveInfo ->
                val packageName = resolveInfo.activityInfo.packageName
                val categoryStr = categoryMap[packageName] ?: AppCategory.UNCATEGORIZED.name
                val originalLabel = resolveInfo.loadLabel(packageManager).toString()
                AppInfo(
                    packageName = packageName,
                    label = customNamesMap[packageName] ?: originalLabel,
                    icon = resolveInfo.loadIcon(packageManager),
                    category = AppCategory.valueOf(categoryStr)
                )
            }.sortedBy { it.label.lowercase() }.toList()
    }

    fun setThemePref(pref: Int) = viewModelScope.launch { repository.setThemePref(pref) }
    fun setBlockingUrgency(urgency: TaskUrgency) = viewModelScope.launch { repository.setBlockingUrgency(urgency) }
    fun setBlockAppDrawer(block: Boolean) = viewModelScope.launch { repository.setBlockAppDrawer(block) }
    fun setHideBlockedApps(hide: Boolean) = viewModelScope.launch { repository.setHideBlockedApps(hide) }
    fun setDefaultMusicPlayer(packageName: String) = viewModelScope.launch { repository.setDefaultMusicPlayer(packageName) }

    fun renameApp(packageName: String, newName: String) {
        viewModelScope.launch {
            repository.setAppCustomName(packageName, newName)
        }
    }

    fun openAppSettings(packageName: String) {
        val intent = Intent(android.provider.Settings.ACTION_APPLICATION_DETAILS_SETTINGS).apply {
            data = Uri.parse("package:$packageName")
            addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        }
        try {
            getApplication<Application>().startActivity(intent)
        } catch (e: Exception) {
            e.printStackTrace()
        }
    }

    fun uninstallApp(packageName: String) {
        val intent = Intent(Intent.ACTION_DELETE).apply {
            data = Uri.parse("package:$packageName")
            addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        }
        try {
            getApplication<Application>().startActivity(intent)
        } catch (e: Exception) {
            e.printStackTrace()
            android.widget.Toast.makeText(getApplication(), "Las apps del sistema no se pueden desinstalar", android.widget.Toast.LENGTH_SHORT).show()
        }
    }

    fun cycleSortOption() {
        viewModelScope.launch {
            val current = sortOption.value
            val next = when (current) {
                TaskSortOption.DUE_DATE -> TaskSortOption.URGENCY
                TaskSortOption.URGENCY -> TaskSortOption.CREATION_DATE
                TaskSortOption.CREATION_DATE -> TaskSortOption.DUE_DATE
            }
            repository.setSortOption(next)
        }
    }

    private fun sortTasks(tasks: List<Task>, sortOption: TaskSortOption): List<Task> {
        fun getDueDateKey(task: Task): Long {
            if (task.date.isNullOrBlank()) return 99999999999L
            val createdDate = java.time.Instant.ofEpochMilli(task.timestamp).atZone(java.time.ZoneId.systemDefault()).toLocalDateTime()
            val parts = task.date.split("/")
            val day = parts.getOrNull(0)?.toIntOrNull() ?: 31
            val month = parts.getOrNull(1)?.toIntOrNull() ?: 12
            var year = createdDate.year
            if (month < createdDate.monthValue) {
                year += 1
            }

            val timeKey = if (!task.time.isNullOrBlank()) {
                val timeParts = task.time.split(":")
                val h = timeParts.getOrNull(0)?.toIntOrNull() ?: 23
                val m = timeParts.getOrNull(1)?.toIntOrNull() ?: 59
                h * 60 + m
            } else 1440

            val dateKey = year * 10000L + month * 100L + day
            return dateKey * 10000L + timeKey
        }

        fun getUrgencyKey(task: Task): Int {
            return when (task.urgency) {
                TaskUrgency.HIGH -> 0
                TaskUrgency.NORMAL -> 1
                TaskUrgency.LOW -> 2
            }
        }

        fun getCreationKey(task: Task): Long {
            return task.timestamp
        }

        return tasks.sortedWith { t1, t2 ->
            // Las tareas completadas siempre van al final
            val c1 = if (t1.isCompleted) 1 else 0
            val c2 = if (t2.isCompleted) 1 else 0
            if (c1 != c2) return@sortedWith c1.compareTo(c2)

            when (sortOption) {
                TaskSortOption.DUE_DATE -> {
                    // Orden primario: Fecha Límite
                    // Desempate: Urgencia -> Fecha Creación
                    val d = getDueDateKey(t1).compareTo(getDueDateKey(t2))
                    if (d != 0) return@sortedWith d

                    val u = getUrgencyKey(t1).compareTo(getUrgencyKey(t2))
                    if (u != 0) return@sortedWith u

                    getCreationKey(t1).compareTo(getCreationKey(t2))
                }
                TaskSortOption.URGENCY -> {
                    // Orden primario: Urgencia
                    // Desempate: Fecha Límite -> Fecha Creación
                    val u = getUrgencyKey(t1).compareTo(getUrgencyKey(t2))
                    if (u != 0) return@sortedWith u

                    val d = getDueDateKey(t1).compareTo(getDueDateKey(t2))
                    if (d != 0) return@sortedWith d

                    getCreationKey(t1).compareTo(getCreationKey(t2))
                }
                TaskSortOption.CREATION_DATE -> {
                    // Orden primario: Fecha Creación
                    // Desempate: Fecha Límite -> Urgencia
                    val cr = getCreationKey(t1).compareTo(getCreationKey(t2))
                    if (cr != 0) return@sortedWith cr

                    val d = getDueDateKey(t1).compareTo(getDueDateKey(t2))
                    if (d != 0) return@sortedWith d

                    getUrgencyKey(t1).compareTo(getUrgencyKey(t2))
                }
            }
        }
    }

    fun addTask(
        title: String, 
        date: String? = null, 
        time: String? = null, 
        urgency: TaskUrgency = TaskUrgency.NORMAL, 
        recurrence: TaskRecurrence = TaskRecurrence.NONE
    ) {
        if (title.isNotBlank()) {
            viewModelScope.launch {
                repository.addTask(title, date?.takeIf { it.isNotBlank() }, time?.takeIf { it.isNotBlank() }, urgency, recurrence)
            }
        }
    }

    fun updateTask(
        id: String,
        title: String, 
        date: String? = null, 
        time: String? = null, 
        urgency: TaskUrgency = TaskUrgency.NORMAL, 
        recurrence: TaskRecurrence = TaskRecurrence.NONE
    ) {
        if (title.isNotBlank()) {
            viewModelScope.launch {
                val existingTasks = tasks.value
                val taskToUpdate = existingTasks.find { it.id == id }
                if (taskToUpdate != null) {
                    val updated = taskToUpdate.copy(
                        title = title,
                        date = date?.takeIf { it.isNotBlank() },
                        time = time?.takeIf { it.isNotBlank() },
                        urgency = urgency,
                        recurrence = recurrence
                    )
                    repository.updateTask(updated)
                }
            }
        }
    }

    fun delayTask(taskId: String, hours: Long) {
        viewModelScope.launch(Dispatchers.IO) {
            val existingTasks = tasks.value
            val taskToUpdate = existingTasks.find { it.id == taskId }
            if (taskToUpdate != null) {
                // Sumamos el tiempo directamente a la hora actual de este momento
                val now = LocalDateTime.now()
                val newTarget = now.plusHours(hours)
                
                val newDate = newTarget.format(java.time.format.DateTimeFormatter.ofPattern("dd/MM"))
                val newTime = newTarget.format(java.time.format.DateTimeFormatter.ofPattern("HH:mm"))
                
                val updated = taskToUpdate.copy(
                    date = newDate,
                    time = newTime
                )
                repository.updateTask(updated)
            }
        }
    }

    fun toggleTask(taskId: String) {
        viewModelScope.launch(Dispatchers.IO) {
            // Si la tarea ya estaba programada para borrarse (es decir, ya estaba completada)
            // y se vuelve a tocar, significa que se va a desmarcar. Cancelamos el borrado.
            if (autoDeleteJobs.containsKey(taskId)) {
                autoDeleteJobs[taskId]?.cancel()
                autoDeleteJobs.remove(taskId)
            }
            repository.toggleTaskCompleted(taskId)
        }
    }

    fun deleteTask(taskId: String) {
        viewModelScope.launch {
            repository.deleteTask(taskId)
        }
    }
    
    fun addIdea(text: String) {
        if (text.isNotBlank()) {
            viewModelScope.launch {
                repository.addIdea(text)
            }
        }
    }
    
    fun updateIdea(id: String, text: String) {
        if (text.isNotBlank()) {
            viewModelScope.launch {
                repository.updateIdea(id, text)
            }
        }
    }
    
    fun deleteIdea(id: String) {
        viewModelScope.launch {
            repository.deleteIdea(id)
        }
    }

    fun updateAppCategory(packageName: String, category: AppCategory) {
        viewModelScope.launch {
            repository.setAppCategory(packageName, category)
        }
    }

    fun launchApp(packageName: String) {
        val intent = packageManager.getLaunchIntentForPackage(packageName)
        if (intent != null) {
            intent.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            getApplication<Application>().startActivity(intent)
        }
    }

    fun openQuickSettings() {
        try {
            val statusBarService = getApplication<Application>().getSystemService("statusbar")
            val statusBarManager = Class.forName("android.app.StatusBarManager")
            val method = statusBarManager.getMethod("expandSettingsPanel")
            method.invoke(statusBarService)
        } catch (e: Exception) {
            e.printStackTrace()
            // Fallback: despliega el panel de notificaciones normal si expandSettingsPanel falla
            try {
                val statusBarService = getApplication<Application>().getSystemService("statusbar")
                val statusBarManager = Class.forName("android.app.StatusBarManager")
                val method = statusBarManager.getMethod("expandNotificationsPanel")
                method.invoke(statusBarService)
            } catch (e2: Exception) {
                e2.printStackTrace()
            }
        }
    }

    fun launchMusicApp() {
        val app = getApplication<Application>()
        val flat = android.provider.Settings.Secure.getString(app.contentResolver, "enabled_notification_listeners")
        val isGranted = flat != null && flat.contains(app.packageName)
        if (!isGranted) {
            val intent = Intent(android.provider.Settings.ACTION_NOTIFICATION_LISTENER_SETTINGS).apply {
                addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            }
            app.startActivity(intent)
        } else {
            launchApp(defaultMusicPlayer.value)
        }
    }

    fun launchClock() {
        val packageManager = getApplication<Application>().packageManager
        
        // 1. Intent Oficial de Android
        val intent = Intent(AlarmClock.ACTION_SHOW_ALARMS).apply {
            addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        }
        
        try {
            if (intent.resolveActivity(packageManager) != null) {
                getApplication<Application>().startActivity(intent)
                return
            }
        } catch (e: Exception) {
            e.printStackTrace() // Falló el intent principal
        }
        
        // 2. Fallbacks si el fabricante eliminó el Intent oficial
        val clockPackages = listOf(
            "com.oplus.alarmclock", // Realme UI / ColorOS nuevo
            "com.coloros.alarmclock", // Realme UI / ColorOS antiguo
            "com.google.android.deskclock", // Pixel, Stock Android
            "com.sec.android.app.clockpackage", // Samsung
            "com.android.deskclock", // Generic
            "com.oneplus.deskclock" // OnePlus
        )
        
        for (pkg in clockPackages) {
            try {
                val fallbackIntent = packageManager.getLaunchIntentForPackage(pkg)
                if (fallbackIntent != null) {
                    fallbackIntent.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
                    getApplication<Application>().startActivity(fallbackIntent)
                    return
                }
            } catch (e: Exception) {
                e.printStackTrace()
            }
        }
        
        // 3. Fallback hiper-genérico de calendario/reloj si todo lo demás falla
    }

    fun togglePlayPause() {
        sendMediaCommand(KeyEvent.KEYCODE_MEDIA_PLAY_PAUSE)
        viewModelScope.launch {
            delay(200L)
            val audioManager = getApplication<Application>().getSystemService(Context.AUDIO_SERVICE) as AudioManager
            _isPlaying.value = audioManager.isMusicActive
            delay(500L)
            _isPlaying.value = audioManager.isMusicActive
        }
    }

    fun nextMusic() {
        sendMediaCommand(KeyEvent.KEYCODE_MEDIA_NEXT)
    }

    fun previousMusic() {
        sendMediaCommand(KeyEvent.KEYCODE_MEDIA_PREVIOUS)
    }

    fun playRandomMusic() {
        // En lugar de una búsqueda global, lanzamos la app objetivo directamente con su propia lista "Todo" si la soporta
        val targetPackage = defaultMusicPlayer.value
        val intent = Intent(MediaStore.INTENT_ACTION_MEDIA_PLAY_FROM_SEARCH).apply {
            putExtra(SearchManager.QUERY, "Todo")
            putExtra(MediaStore.EXTRA_MEDIA_FOCUS, MediaStore.Audio.Playlists.ENTRY_CONTENT_TYPE)
            setPackage(targetPackage) 
            addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        }
        
        try {
            getApplication<Application>().startActivity(intent)
        } catch (e: Exception) {
            e.printStackTrace()
            val launchIntent = packageManager.getLaunchIntentForPackage(targetPackage)
            if (launchIntent != null) {
                launchIntent.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
                getApplication<Application>().startActivity(launchIntent)
            }
        }
    }

    private fun sendMediaCommand(keyCode: Int) {
        val audioManager = getApplication<Application>().getSystemService(Context.AUDIO_SERVICE) as AudioManager
        val eventTime = SystemClock.uptimeMillis()
        val targetPackage = defaultMusicPlayer.value
        
        val downEvent = KeyEvent(eventTime, eventTime, KeyEvent.ACTION_DOWN, keyCode, 0)
        val upEvent = KeyEvent(eventTime, eventTime, KeyEvent.ACTION_UP, keyCode, 0)

        // Intento 1: Mandar el evento de hardware clásico
        try {
            audioManager.dispatchMediaKeyEvent(downEvent)
            audioManager.dispatchMediaKeyEvent(upEvent)
        } catch (e: Exception) {
            e.printStackTrace()
        }
        
        // Intento 2: Broadcast directo dirigido al paquete
        try {
            val intentDown = Intent(Intent.ACTION_MEDIA_BUTTON).apply {
                setPackage(targetPackage)
                putExtra(Intent.EXTRA_KEY_EVENT, downEvent)
            }
            val intentUp = Intent(Intent.ACTION_MEDIA_BUTTON).apply {
                setPackage(targetPackage)
                putExtra(Intent.EXTRA_KEY_EVENT, upEvent)
            }
            getApplication<Application>().sendBroadcast(intentDown)
            getApplication<Application>().sendBroadcast(intentUp)
        } catch (e: Exception) {
            e.printStackTrace()
        }
    }
}
