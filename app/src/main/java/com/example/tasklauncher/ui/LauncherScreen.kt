package com.example.tasklauncher.ui

import android.widget.Toast
import androidx.activity.compose.BackHandler
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.clickable
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.gestures.Orientation
import androidx.compose.foundation.gestures.draggable
import androidx.compose.foundation.gestures.rememberDraggableState
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.gestures.detectVerticalDragGestures
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.DateRange
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.KeyboardArrowDown
import androidx.compose.material.icons.filled.KeyboardArrowUp
import androidx.compose.material.icons.filled.Lightbulb
import androidx.compose.material.icons.filled.Pause
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.Schedule
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material.icons.filled.Shuffle
import androidx.compose.material.icons.filled.SkipNext
import androidx.compose.material.icons.filled.SkipPrevious
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.style.TextDecoration
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.LocalLifecycleOwner
import com.example.tasklauncher.data.AppCategory
import com.example.tasklauncher.data.AppInfo
import com.example.tasklauncher.data.Idea
import com.example.tasklauncher.data.Task
import com.example.tasklauncher.data.TaskRecurrence
import com.example.tasklauncher.data.TaskSortOption
import com.example.tasklauncher.data.TaskUrgency
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import java.time.Instant
import java.time.LocalDateTime
import java.time.ZoneId
import java.time.format.DateTimeFormatter

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun LauncherScreen(
    viewModel: LauncherViewModel,
    onNavigateToSettings: () -> Unit
) {
    val tasks by viewModel.tasks.collectAsState()
    val isLeisureUnlocked by viewModel.isLeisureUnlocked.collectAsState()
    val displayedApps by viewModel.displayedApps.collectAsState()
    val blockAppDrawer by viewModel.blockAppDrawer.collectAsState()

    val ideas by viewModel.ideas.collectAsState()

    var showAddTask by remember { mutableStateOf(false) }
    var newTaskTitle by remember { mutableStateOf("") }
    var newTaskDate by remember { mutableStateOf("") }
    var newTaskTime by remember { mutableStateOf("") }
    var newTaskUrgency by remember { mutableStateOf(TaskUrgency.NORMAL) }
    var newTaskRecurrence by remember { mutableStateOf(TaskRecurrence.NONE) }
    var editingTaskId by remember { mutableStateOf<String?>(null) }
    
    var isIdeaMode by remember { mutableStateOf(false) }
    var newIdeaText by remember { mutableStateOf("") }
    var editingIdeaId by remember { mutableStateOf<String?>(null) }
    
    var delayTaskTarget by remember { mutableStateOf<Task?>(null) }
    
    var showDatePicker by remember { mutableStateOf(false) }
    val datePickerState = rememberDatePickerState()
    
    var showTimePicker by remember { mutableStateOf(false) }
    val timePickerState = rememberTimePickerState()

    var expandedAppPackage by remember { mutableStateOf<String?>(null) }
    var appToRename by remember { mutableStateOf<AppInfo?>(null) }
    var newAppName by remember { mutableStateOf("") }

    val sheetState = rememberStandardBottomSheetState(
        initialValue = SheetValue.PartiallyExpanded,
        skipHiddenState = true
    )
    val scaffoldState = rememberBottomSheetScaffoldState(
        bottomSheetState = sheetState
    )
    
    val coroutineScope = rememberCoroutineScope()
    val context = LocalContext.current

    val allAppsListState = rememberLazyListState()

    // Resetear el scroll arriba del todo cuando se expande el cajón
    LaunchedEffect(sheetState.targetValue) {
        if (sheetState.targetValue == SheetValue.Expanded) {
            allAppsListState.scrollToItem(0)
        }
    }

    // Resetear al HOME y al principio del listado al volver a la app (ON_RESUME)
    val lifecycleOwner = LocalLifecycleOwner.current
    DisposableEffect(lifecycleOwner) {
        val observer = LifecycleEventObserver { _, event ->
            if (event == Lifecycle.Event.ON_RESUME) {
                viewModel.checkPlaybackState()
                viewModel.refreshInstalledApps()
                coroutineScope.launch {
                    sheetState.partialExpand()
                    allAppsListState.scrollToItem(0)
                }
            }
        }
        lifecycleOwner.lifecycle.addObserver(observer)
        onDispose {
            lifecycleOwner.lifecycle.removeObserver(observer)
        }
    }

    val handleAppClick: (AppInfo) -> Unit = { app ->
        if (app.category == AppCategory.LEISURE && !isLeisureUnlocked) {
            Toast.makeText(context, "Aún hay tareas pendientes", Toast.LENGTH_SHORT).show()
            coroutineScope.launch {
                sheetState.partialExpand()
            }
        } else {
            viewModel.launchApp(app.packageName)
        }
    }
    
    BackHandler(enabled = sheetState.targetValue == SheetValue.Expanded) {
        coroutineScope.launch {
            sheetState.partialExpand()
        }
    }

    Scaffold(
        floatingActionButton = {
            if (sheetState.targetValue == SheetValue.PartiallyExpanded) {
                FloatingActionButton(onClick = {
                    editingTaskId = null
                    editingIdeaId = null
                    newTaskTitle = ""
                    newIdeaText = ""
                    newTaskDate = ""
                    newTaskTime = ""
                    newTaskUrgency = TaskUrgency.NORMAL
                    newTaskRecurrence = TaskRecurrence.NONE
                    showAddTask = true 
                }) {
                    Icon(Icons.Default.Add, contentDescription = "Add Task")
                }
            }
        }
    ) { paddingWrapper ->
        BottomSheetScaffold(
            modifier = Modifier.padding(paddingWrapper),
            scaffoldState = scaffoldState,
            sheetPeekHeight = 60.dp,
            sheetContainerColor = MaterialTheme.colorScheme.background,
            sheetDragHandle = null,
            sheetContent = {
                // Cabecera / Tirador de la lista
                val isExpanded = sheetState.targetValue == SheetValue.Expanded
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(60.dp) // Reducido el panning para el cajón de aplicaciones
                        .clickable {
                            if (blockAppDrawer && !isLeisureUnlocked) {
                                Toast.makeText(context, "El cajón está bloqueado por tareas pendientes", Toast.LENGTH_SHORT).show()
                            } else {
                                viewModel.refreshInstalledApps()
                                coroutineScope.launch {
                                    if (isExpanded) {
                                        sheetState.partialExpand()
                                    } else {
                                        sheetState.expand()
                                    }
                                }
                            }
                        },
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.Center
                ) {
                    Icon(
                        imageVector = if (isExpanded) Icons.Default.KeyboardArrowDown else Icons.Default.KeyboardArrowUp,
                        contentDescription = if (isExpanded) "Go back to Home" else "Swipe up for all apps",
                        tint = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    Text(
                        text = if (isExpanded) "Inicio" else "Todas las apps",
                        style = MaterialTheme.typography.labelMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
                
                // Contenido de Todas las aplicaciones
                AllAppsScreenContent(
                    allApps = displayedApps,
                    onAppClick = { app ->
                        if (expandedAppPackage == app.packageName) expandedAppPackage = null
                        else handleAppClick(app)
                    },
                    onAppLongClick = { app -> 
                        expandedAppPackage = if (expandedAppPackage == app.packageName) null else app.packageName 
                    },
                    expandedAppPackage = expandedAppPackage,
                    onRenameClick = { app ->
                        newAppName = app.label
                        appToRename = app
                        expandedAppPackage = null
                    },
                    onSettingsClick = { app ->
                        viewModel.openAppSettings(app.packageName)
                        expandedAppPackage = null
                    },
                    onUninstallClick = { app ->
                        viewModel.uninstallApp(app.packageName)
                        expandedAppPackage = null
                    },
                    onClearExpandedApp = { expandedAppPackage = null },
                    listState = allAppsListState
                )
            }
        ) { padding ->
            // Contenido Principal (Home)
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(padding)
            ) {
                MainScreenContent(
                    viewModel = viewModel,
                    tasks = tasks,
                    ideas = ideas,
                    allApps = displayedApps,
                    onNavigateToSettings = onNavigateToSettings,
                    onAppClick = { app ->
                        if (expandedAppPackage == app.packageName) expandedAppPackage = null
                        else handleAppClick(app)
                    },
                    onOpenAllApps = {
                        if (blockAppDrawer && !isLeisureUnlocked) {
                            Toast.makeText(context, "El cajón está bloqueado por tareas pendientes", Toast.LENGTH_SHORT).show()
                        } else {
                            viewModel.refreshInstalledApps()
                            if (sheetState.targetValue == SheetValue.PartiallyExpanded) {
                                coroutineScope.launch {
                                    sheetState.expand()
                                }
                            }
                        }
                    },
                    expandedAppPackage = expandedAppPackage,
                    onAppLongClick = { app -> 
                        expandedAppPackage = if (expandedAppPackage == app.packageName) null else app.packageName 
                    },
                    onRenameClick = { app ->
                        newAppName = app.label
                        appToRename = app
                        expandedAppPackage = null
                    },
                    onSettingsClick = { app ->
                        viewModel.openAppSettings(app.packageName)
                        expandedAppPackage = null
                    },
                    onUninstallClick = { app ->
                        viewModel.uninstallApp(app.packageName)
                        expandedAppPackage = null
                    },
                    onEditTask = { task ->
                        isIdeaMode = false
                        editingTaskId = task.id
                        newTaskTitle = task.title
                        newTaskDate = task.date ?: ""
                        newTaskTime = task.time ?: ""
                        newTaskUrgency = task.urgency
                        newTaskRecurrence = task.recurrence
                        showAddTask = true
                    },
                    onEditIdea = { idea ->
                        isIdeaMode = true
                        editingIdeaId = idea.id
                        newIdeaText = idea.text
                        showAddTask = true
                    },
                    onDelayTask = { task ->
                        delayTaskTarget = task
                    },
                    onClearExpandedApp = { expandedAppPackage = null }
                )
            }

            if (appToRename != null) {
                AlertDialog(
                    onDismissRequest = { appToRename = null },
                    title = { Text("Renombrar ${appToRename!!.label}") },
                    text = {
                        OutlinedTextField(
                            value = newAppName,
                            onValueChange = { newAppName = it },
                            singleLine = true
                        )
                    },
                    confirmButton = {
                        TextButton(onClick = {
                            viewModel.renameApp(appToRename!!.packageName, newAppName)
                            appToRename = null
                        }) { Text("Guardar") }
                    },
                    dismissButton = {
                        TextButton(onClick = { appToRename = null }) { Text("Cancelar") }
                    }
                )
            }

            if (showAddTask) {
                val isEditing = editingTaskId != null || editingIdeaId != null
                val dismissDialog = {
                    showAddTask = false
                    editingTaskId = null
                    editingIdeaId = null
                    newTaskTitle = ""
                    newIdeaText = ""
                    newTaskDate = ""
                    newTaskTime = ""
                    newTaskUrgency = TaskUrgency.NORMAL
                    newTaskRecurrence = TaskRecurrence.NONE
                }
                AlertDialog(
                    onDismissRequest = dismissDialog,
                    title = { 
                        if (isEditing) {
                            Text(if (editingTaskId != null) "Editar Tarea" else "Editar Idea")
                        } else {
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                TextButton(onClick = { isIdeaMode = false }, modifier = Modifier.weight(1f)) {
                                    Text("Tarea", color = if (!isIdeaMode) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant)
                                }
                                TextButton(onClick = { isIdeaMode = true }, modifier = Modifier.weight(1f)) {
                                    Text("Idea", color = if (isIdeaMode) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant)
                                }
                            }
                        }
                    },
                    text = {
                        Column {
                            if (isIdeaMode) {
                                OutlinedTextField(
                                    value = newIdeaText,
                                    onValueChange = { newIdeaText = it },
                                    singleLine = true,
                                    placeholder = { Text("Escribe una idea...") },
                                    modifier = Modifier.fillMaxWidth()
                                )
                            } else {
                                OutlinedTextField(
                                    value = newTaskTitle,
                                    onValueChange = { newTaskTitle = it },
                                    singleLine = true,
                                    placeholder = { Text("¿Qué hay que hacer?") },
                                    modifier = Modifier.fillMaxWidth()
                                )
                                Row(modifier = Modifier.fillMaxWidth().padding(top = 8.dp), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                    Box(modifier = Modifier.weight(1f)) {
                                        OutlinedTextField(
                                            value = newTaskDate,
                                            onValueChange = { },
                                            readOnly = true,
                                            singleLine = true,
                                            placeholder = { Text("Día (ej. 24/12)") },
                                            modifier = Modifier.fillMaxWidth(),
                                            trailingIcon = {
                                                Icon(Icons.Default.DateRange, contentDescription = "Select Date")
                                            }
                                        )
                                        Box(
                                            modifier = Modifier
                                                .matchParentSize()
                                                .clickable { showDatePicker = true }
                                        )
                                    }
                                    
                                    Box(modifier = Modifier.weight(1f)) {
                                        OutlinedTextField(
                                            value = newTaskTime,
                                            onValueChange = { },
                                            readOnly = true,
                                            singleLine = true,
                                            placeholder = { Text("Hora (ej. 16:00)") },
                                            modifier = Modifier.fillMaxWidth(),
                                            trailingIcon = {
                                                Icon(Icons.Default.Schedule, contentDescription = "Select Time")
                                            }
                                        )
                                        Box(
                                            modifier = Modifier
                                                .matchParentSize()
                                                .clickable { showTimePicker = true }
                                        )
                                    }
                                }
                                Row(modifier = Modifier.fillMaxWidth().padding(top = 8.dp), horizontalArrangement = Arrangement.SpaceBetween) {
                                    TextButton(onClick = { 
                                        val values = TaskUrgency.entries.toTypedArray()
                                        newTaskUrgency = values[(newTaskUrgency.ordinal + 1) % values.size] 
                                    }) {
                                        Text("Urgencia: ${newTaskUrgency.name}")
                                    }
                                    TextButton(onClick = { 
                                        val values = TaskRecurrence.entries.toTypedArray()
                                        newTaskRecurrence = values[(newTaskRecurrence.ordinal + 1) % values.size] 
                                    }) {
                                        Text("Repetición: ${newTaskRecurrence.name}")
                                    }
                                }
                            }
                        }
                    },
                    confirmButton = {
                        TextButton(onClick = {
                            if (isIdeaMode) {
                                if (editingIdeaId == null) {
                                    viewModel.addIdea(newIdeaText)
                                } else {
                                    viewModel.updateIdea(editingIdeaId!!, newIdeaText)
                                }
                            } else {
                                if (editingTaskId == null) {
                                    viewModel.addTask(newTaskTitle, newTaskDate, newTaskTime, newTaskUrgency, newTaskRecurrence)
                                } else {
                                    viewModel.updateTask(editingTaskId!!, newTaskTitle, newTaskDate, newTaskTime, newTaskUrgency, newTaskRecurrence)
                                }
                            }
                            
                            newTaskTitle = ""
                            newIdeaText = ""
                            newTaskDate = ""
                            newTaskTime = ""
                            newTaskUrgency = TaskUrgency.NORMAL
                            newTaskRecurrence = TaskRecurrence.NONE
                            showAddTask = false
                        }) {
                            Text(if (isEditing) "Guardar" else "Añadir")
                        }
                    },
                    dismissButton = {
                        TextButton(onClick = dismissDialog) {
                            Text("Cancelar")
                        }
                    }
                )
            }
            
            if (showDatePicker) {
                DatePickerDialog(
                    onDismissRequest = { showDatePicker = false },
                    confirmButton = {
                        TextButton(onClick = {
                            datePickerState.selectedDateMillis?.let { millis ->
                                val localDate = Instant.ofEpochMilli(millis).atZone(ZoneId.systemDefault()).toLocalDate()
                                newTaskDate = localDate.format(DateTimeFormatter.ofPattern("dd/MM"))
                            }
                            showDatePicker = false
                        }) {
                            Text("OK")
                        }
                    },
                    dismissButton = {
                        TextButton(onClick = { showDatePicker = false }) {
                            Text("Cancelar")
                        }
                    }
                ) {
                    DatePicker(state = datePickerState)
                }
            }
            
            if (delayTaskTarget != null) {
                AlertDialog(
                    onDismissRequest = { delayTaskTarget = null },
                    title = { Text("Posponer Tarea") },
                    text = {
                        Column {
                            val options = listOf(
                                1L to "1 hora",
                                3L to "3 horas",
                                6L to "6 horas",
                                12L to "12 horas",
                                24L to "1 día"
                            )
                            options.forEach { (hours, label) ->
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .clickable {
                                            viewModel.delayTask(delayTaskTarget!!.id, hours)
                                            delayTaskTarget = null
                                        }
                                        .padding(vertical = 12.dp, horizontal = 8.dp),
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Icon(
                                        Icons.Default.Schedule, 
                                        contentDescription = null, 
                                        tint = MaterialTheme.colorScheme.primary,
                                        modifier = Modifier.size(20.dp)
                                    )
                                    Spacer(modifier = Modifier.width(12.dp))
                                    Text(text = label, style = MaterialTheme.typography.bodyLarge)
                                }
                            }
                        }
                    },
                    confirmButton = {
                        TextButton(onClick = { delayTaskTarget = null }) {
                            Text("Cancelar")
                        }
                    }
                )
            }
            
            if (showTimePicker) {
                AlertDialog(
                    onDismissRequest = { showTimePicker = false },
                    title = { Text("Seleccionar hora") },
                    text = {
                        TimePicker(state = timePickerState)
                    },
                    confirmButton = {
                        TextButton(onClick = {
                            val hour = timePickerState.hour.toString().padStart(2, '0')
                            val minute = timePickerState.minute.toString().padStart(2, '0')
                            newTaskTime = "$hour:$minute"
                            showTimePicker = false
                        }) {
                            Text("OK")
                        }
                    },
                    dismissButton = {
                        TextButton(onClick = { showTimePicker = false }) {
                            Text("Cancelar")
                        }
                    }
                )
            }
        }
    }
}

@Composable
fun MainScreenContent(
    viewModel: LauncherViewModel,
    tasks: List<Task>,
    ideas: List<Idea>,
    allApps: List<AppInfo>,
    onNavigateToSettings: () -> Unit,
    onAppClick: (AppInfo) -> Unit,
    onOpenAllApps: () -> Unit,
    expandedAppPackage: String?,
    onAppLongClick: (AppInfo) -> Unit,
    onRenameClick: (AppInfo) -> Unit,
    onSettingsClick: (AppInfo) -> Unit,
    onUninstallClick: (AppInfo) -> Unit,
    onEditTask: (Task) -> Unit,
    onEditIdea: (Idea) -> Unit,
    onDelayTask: (Task) -> Unit,
    onClearExpandedApp: () -> Unit
) {
    val isPlaying by viewModel.isPlaying.collectAsState()
    val songTitle by viewModel.songTitle.collectAsState()
    val songArtist by viewModel.songArtist.collectAsState()
    
    var showIdeasTab by remember { mutableStateOf(false) }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .pointerInput(Unit) {
                detectTapGestures(
                    onTap = { onClearExpandedApp() },
                    onLongPress = { 
                        onClearExpandedApp()
                        onNavigateToSettings() 
                    }
                )
            }
            .draggable(
                orientation = Orientation.Vertical,
                state = rememberDraggableState { delta ->
                    if (delta < -12) {
                        onOpenAllApps()
                    } else if (delta > 12) {
                        viewModel.openQuickSettings()
                    }
                }
            )
            .padding(horizontal = 16.dp)
    ) {
        // Clock Section
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .padding(top = 12.dp, bottom = 8.dp),
            contentAlignment = Alignment.Center
        ) {
            Column(horizontalAlignment = Alignment.CenterHorizontally) {
                ClockWidget(
                    currentTime = viewModel.currentTime.collectAsState().value,
                    onClick = { 
                    if (expandedAppPackage != null) onClearExpandedApp()
                    else viewModel.launchClock() 
                })
                
                // Info de Canción actual
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(36.dp) // Altura fija ajustada para reducir el espacio
                        .clickable { 
                            if (expandedAppPackage != null) onClearExpandedApp()
                            else viewModel.launchMusicApp() 
                        },
                    contentAlignment = Alignment.Center
                ) {
                    if (!songTitle.isNullOrBlank()) {
                        Column(horizontalAlignment = Alignment.CenterHorizontally) {
                            Text(
                                text = songTitle!!,
                                style = MaterialTheme.typography.bodyMedium,
                                color = MaterialTheme.colorScheme.onSurface,
                                maxLines = 1
                            )
                            if (!songArtist.isNullOrBlank()) {
                                Text(
                                    text = songArtist!!,
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                    maxLines = 1
                                )
                            }
                        }
                    } else {
                        Text(
                            text = "No se está reproduciendo música",
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
                
                // Mini reproductor
                Row(
                    modifier = Modifier.padding(top = 0.dp),
                    horizontalArrangement = Arrangement.Center,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    IconButton(onClick = { 
                        if (expandedAppPackage != null) onClearExpandedApp()
                        else viewModel.previousMusic() 
                    }) {
                        Icon(Icons.Default.SkipPrevious, contentDescription = "Anterior", tint = MaterialTheme.colorScheme.onSurfaceVariant)
                    }
                    IconButton(onClick = { 
                        if (expandedAppPackage != null) onClearExpandedApp()
                        else viewModel.togglePlayPause() 
                    }) {
                        Icon(
                            imageVector = if (isPlaying) Icons.Default.Pause else Icons.Default.PlayArrow,
                            contentDescription = if (isPlaying) "Pausa" else "Reproducir",
                            tint = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                    IconButton(onClick = { 
                        if (expandedAppPackage != null) onClearExpandedApp()
                        else viewModel.nextMusic() 
                    }) {
                        Icon(Icons.Default.SkipNext, contentDescription = "Siguiente", tint = MaterialTheme.colorScheme.onSurfaceVariant)
                    }
                }
            }
        }

        // Task Section
        val sortOption by viewModel.sortOption.collectAsState()
        val taskListState = rememberLazyListState()

        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Text(if (showIdeasTab) "Ideas" else "Tareas", style = MaterialTheme.typography.titleLarge)
                Spacer(modifier = Modifier.width(8.dp))
                IconButton(onClick = { showIdeasTab = !showIdeasTab }) {
                    Icon(
                        imageVector = if (showIdeasTab) Icons.Default.DateRange else Icons.Default.Lightbulb,
                        contentDescription = "Alternar Tareas/Ideas",
                        tint = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }
            if (!showIdeasTab) {
                TextButton(onClick = { 
                    if (expandedAppPackage != null) onClearExpandedApp()
                    else viewModel.cycleSortOption() 
                }) {
                    val label = when (sortOption) {
                        TaskSortOption.DUE_DATE -> "Fecha Límite"
                        TaskSortOption.URGENCY -> "Urgencia"
                        TaskSortOption.CREATION_DATE -> "Creación"
                    }
                    Text("Orden: $label", style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
                }
            }
        }
        Spacer(modifier = Modifier.height(4.dp))
        
        if (showIdeasTab) {
            val ideasListState = rememberLazyListState()
            LazyColumn(
                state = ideasListState,
                modifier = Modifier
                    .height(205.dp)
                    .pointerInput(Unit) {
                        detectVerticalDragGestures(
                            onVerticalDrag = { _, dragAmount ->
                                if (dragAmount > 8 && ideasListState.firstVisibleItemIndex == 0 && ideasListState.firstVisibleItemScrollOffset == 0) {
                                    viewModel.openQuickSettings()
                                } else if (dragAmount < -8 && !ideasListState.canScrollForward) {
                                    onOpenAllApps()
                                }
                            }
                        )
                    }
            ) {
                items(ideas, key = { it.id }) { idea ->
                    IdeaItem(
                        idea = idea,
                        onDelete = { 
                            if (expandedAppPackage != null) onClearExpandedApp()
                            else viewModel.deleteIdea(idea.id) 
                        },
                        onEdit = { 
                            if (expandedAppPackage != null) onClearExpandedApp()
                            else onEditIdea(idea) 
                        }
                    )
                }
            }
        } else {
            LazyColumn(
                state = taskListState,
                modifier = Modifier
                    .height(205.dp)
                    .pointerInput(Unit) {
                        detectVerticalDragGestures(
                            onVerticalDrag = { _, dragAmount ->
                                if (dragAmount > 8 && taskListState.firstVisibleItemIndex == 0 && taskListState.firstVisibleItemScrollOffset == 0) {
                                    viewModel.openQuickSettings()
                                } else if (dragAmount < -8 && !taskListState.canScrollForward) {
                                    onOpenAllApps()
                                }
                            }
                        )
                    }
            ) {
                items(tasks, key = { it.id }) { task ->
                    TaskItem(
                        task = task,
                        onToggle = { 
                            if (expandedAppPackage != null) onClearExpandedApp()
                            else viewModel.toggleTask(task.id) 
                        },
                        onDelay = { 
                            if (expandedAppPackage != null) onClearExpandedApp()
                            else onDelayTask(task) 
                        },
                        onEdit = { 
                            if (expandedAppPackage != null) onClearExpandedApp()
                            else onEditTask(task) 
                        }
                    )
                }
            }
        }

        HorizontalDivider(modifier = Modifier.padding(vertical = 8.dp))

        // Home Apps Section
        val homeApps = remember(allApps) { allApps.filter { it.category == AppCategory.HOME }.take(5) }
        
        Column(modifier = Modifier.padding(bottom = 0.dp)) {
            if (homeApps.isEmpty()) {
                Text(
                    "Configura hasta 5 apps como 'HOME' en los ajustes",
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            } else {
                homeApps.forEach { app ->
                    AppItem(
                        app = app, 
                        onClick = { onAppClick(app) },
                        onLongClick = { onAppLongClick(app) },
                        showActions = expandedAppPackage == app.packageName,
                        onRenameClick = { onRenameClick(app) },
                        onSettingsClick = { onSettingsClick(app) },
                        onUninstallClick = { onUninstallClick(app) },
                        textStyle = MaterialTheme.typography.titleLarge,
                        itemHeight = 40.dp
                    )
                }
            }
        }
    }
}

@Composable
fun AllAppsScreenContent(
    allApps: List<AppInfo>,
    onAppClick: (AppInfo) -> Unit,
    onAppLongClick: (AppInfo) -> Unit,
    expandedAppPackage: String?,
    onRenameClick: (AppInfo) -> Unit,
    onSettingsClick: (AppInfo) -> Unit,
    onUninstallClick: (AppInfo) -> Unit,
    onClearExpandedApp: () -> Unit,
    listState: androidx.compose.foundation.lazy.LazyListState = rememberLazyListState()
) {
    val visibleApps = remember(allApps) { allApps.filter { it.category != AppCategory.HIDDEN } }

    LazyColumn(
        state = listState,
        modifier = Modifier
            .fillMaxSize()
            .padding(horizontal = 16.dp)
    ) {
        item {
            Text(
                "Todas las aplicaciones", 
                style = MaterialTheme.typography.headlineMedium,
                modifier = Modifier.clickable { onClearExpandedApp() }
            )
            Spacer(modifier = Modifier.height(16.dp))
        }
        
        items(visibleApps, key = { it.packageName }) { app ->
            AppItem(
                app = app, 
                onClick = { 
                    if (expandedAppPackage != null) onClearExpandedApp()
                    else onAppClick(app) 
                },
                onLongClick = { onAppLongClick(app) },
                showActions = expandedAppPackage == app.packageName,
                onRenameClick = { onRenameClick(app) },
                onSettingsClick = { onSettingsClick(app) },
                onUninstallClick = { onUninstallClick(app) },
                textStyle = MaterialTheme.typography.bodyLarge.copy(fontSize = 18.sp),
                itemHeight = 44.dp
            )
        }
    }
}

@OptIn(ExperimentalFoundationApi::class)
@Composable
fun TaskItem(task: Task, onToggle: () -> Unit, onDelay: () -> Unit, onEdit: () -> Unit) {
    var isCheckedLocally by remember(task.id, task.isCompleted) { mutableStateOf(task.isCompleted) }

    Row(
        modifier = Modifier
            .fillMaxWidth()
            .combinedClickable(
                onClick = { 
                    isCheckedLocally = !isCheckedLocally
                    onToggle() 
                },
                onLongClick = { onEdit() }
            )
            .padding(vertical = 1.dp), // Padding ultra reducido
        verticalAlignment = Alignment.CenterVertically
    ) {
        Checkbox(
            checked = isCheckedLocally, 
            onCheckedChange = { 
                isCheckedLocally = it
                onToggle() 
            }
        )
        Spacer(modifier = Modifier.width(4.dp))
        Column(modifier = Modifier.weight(1f)) {
            Text(
                text = task.title,
                style = MaterialTheme.typography.bodyMedium.copy(
                    textDecoration = if (isCheckedLocally) TextDecoration.LineThrough else TextDecoration.None
                ),
                color = if (isCheckedLocally) MaterialTheme.colorScheme.onSurfaceVariant else MaterialTheme.colorScheme.onSurface
            )
        }
        IconButton(
            onClick = onDelay,
            modifier = Modifier.size(36.dp)
        ) {
            Icon(
                Icons.Default.Schedule, 
                contentDescription = "Delay Task",
                modifier = Modifier.size(18.dp)
            )
        }
    }
}

@OptIn(ExperimentalFoundationApi::class)
@Composable
fun IdeaItem(idea: Idea, onDelete: () -> Unit, onEdit: () -> Unit) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .combinedClickable(
                onClick = { },
                onLongClick = { onEdit() }
            )
            .padding(vertical = 4.dp, horizontal = 12.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Icon(Icons.Default.Lightbulb, contentDescription = "Idea", tint = MaterialTheme.colorScheme.primary, modifier = Modifier.size(20.dp))
        Spacer(modifier = Modifier.width(12.dp))
        Text(
            text = idea.text,
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurface,
            modifier = Modifier.weight(1f)
        )
        IconButton(
            onClick = onDelete,
            modifier = Modifier.size(36.dp)
        ) {
            Icon(
                Icons.Default.Delete, 
                contentDescription = "Delete Idea",
                modifier = Modifier.size(18.dp)
            )
        }
    }
}

@OptIn(ExperimentalFoundationApi::class)
@Composable
fun AppItem(
    app: AppInfo, 
    onClick: () -> Unit,
    onLongClick: () -> Unit = {},
    showActions: Boolean = false,
    onRenameClick: () -> Unit = {},
    onSettingsClick: () -> Unit = {},
    onUninstallClick: () -> Unit = {},
    textStyle: TextStyle = MaterialTheme.typography.bodyLarge,
    itemHeight: androidx.compose.ui.unit.Dp = 44.dp
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .height(itemHeight)
            .combinedClickable(
                onClick = onClick,
                onLongClick = onLongClick
            ),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Text(
            text = app.label,
            style = textStyle,
            modifier = Modifier.weight(1f)
        )
        if (showActions) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Box(modifier = Modifier.size(32.dp).clickable { onRenameClick() }, contentAlignment = Alignment.Center) { 
                    Icon(Icons.Default.Edit, contentDescription = "Renombrar", modifier = Modifier.size(20.dp), tint = MaterialTheme.colorScheme.onSurface) 
                }
                Spacer(modifier = Modifier.width(4.dp))
                Box(modifier = Modifier.size(32.dp).clickable { onSettingsClick() }, contentAlignment = Alignment.Center) { 
                    Icon(Icons.Default.Settings, contentDescription = "Ajustes", modifier = Modifier.size(20.dp), tint = MaterialTheme.colorScheme.onSurface) 
                }
                Spacer(modifier = Modifier.width(4.dp))
                Box(modifier = Modifier.size(32.dp).clickable { onUninstallClick() }, contentAlignment = Alignment.Center) { 
                    Icon(Icons.Default.Delete, contentDescription = "Desinstalar", tint = MaterialTheme.colorScheme.error, modifier = Modifier.size(20.dp)) 
                }
            }
        }
    }
}

@Composable
fun ClockWidget(currentTime: LocalDateTime, onClick: () -> Unit) {
    val timeFormatter = DateTimeFormatter.ofPattern("HH:mm")
    val dateFormatter = DateTimeFormatter.ofPattern("EEEE, d MMMM")

    Column(
        horizontalAlignment = Alignment.CenterHorizontally,
        modifier = Modifier.clickable { onClick() }
    ) {
        Text(
            text = currentTime.format(timeFormatter),
            fontSize = 64.sp,
            color = MaterialTheme.colorScheme.onBackground
        )
        Text(
            text = currentTime.format(dateFormatter).replaceFirstChar { it.uppercase() },
            style = MaterialTheme.typography.titleMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )
    }
}
