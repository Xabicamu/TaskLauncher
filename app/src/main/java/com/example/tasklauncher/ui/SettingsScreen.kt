package com.example.tasklauncher.ui

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.DateRange
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.Schedule
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import com.example.tasklauncher.data.AppCategory
import com.example.tasklauncher.data.AppInfo
import com.example.tasklauncher.data.Task
import com.example.tasklauncher.data.TaskRecurrence
import com.example.tasklauncher.data.TaskUrgency
import java.time.Instant
import java.time.ZoneId
import java.time.format.DateTimeFormatter

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun SettingsScreen(
    viewModel: LauncherViewModel,
    onNavigateBack: () -> Unit
) {
    var showAppCategoriesScreen by remember { mutableStateOf(false) }
    var showFutureTasksScreen by remember { mutableStateOf(false) }

    if (showAppCategoriesScreen) {
        AppCategoriesScreen(
            viewModel = viewModel,
            onNavigateBack = { showAppCategoriesScreen = false }
        )
        return
    }

    if (showFutureTasksScreen) {
        FutureTasksScreen(
            viewModel = viewModel,
            onNavigateBack = { showFutureTasksScreen = false }
        )
        return
    }

    val themePref by viewModel.themePref.collectAsState()
    val blockingUrgency by viewModel.blockingUrgency.collectAsState()
    val blockAppDrawer by viewModel.blockAppDrawer.collectAsState()
    val hideBlockedApps by viewModel.hideBlockedApps.collectAsState()
    val defaultMusicPlayer by viewModel.defaultMusicPlayer.collectAsState()
    val installedApps by viewModel.installedApps.collectAsState()

    var showThemeDialog by remember { mutableStateOf(false) }
    var showUrgencyDialog by remember { mutableStateOf(false) }
    var showMusicDialog by remember { mutableStateOf(false) }

    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text("Ajustes del Launcher") },
                navigationIcon = {
                    IconButton(onClick = onNavigateBack) {
                        Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Atrás")
                    }
                }
            )
        }
    ) { padding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(padding)
                .verticalScroll(rememberScrollState())
        ) {
            ListItem(
                headlineContent = { Text("Gestionar tareas futuras") },
                supportingContent = { Text("Ver, modificar, borrar o completar tareas programadas") },
                modifier = Modifier.clickable { showFutureTasksScreen = true }
            )
            HorizontalDivider()

            ListItem(
                headlineContent = { Text("Organizar los tipos de apps") },
                modifier = Modifier.clickable { showAppCategoriesScreen = true }
            )
            HorizontalDivider()

            ListItem(
                headlineContent = { Text("Modo Claro o Oscuro") },
                supportingContent = { 
                    val themeName = when (themePref) {
                        1 -> "Claro"
                        2 -> "Oscuro"
                        else -> "Sistema"
                    }
                    Text(themeName) 
                },
                modifier = Modifier.clickable { showThemeDialog = true }
            )
            HorizontalDivider()

            ListItem(
                headlineContent = { Text("Urgencia para bloquear apps") },
                supportingContent = { Text("Bloquear si hay tareas con urgencia: ${blockingUrgency.name} o superior") },
                modifier = Modifier.clickable { showUrgencyDialog = true }
            )
            HorizontalDivider()

            ListItem(
                headlineContent = { Text("Bloquear cajón de apps") },
                supportingContent = { Text("Impide abrir el cajón si hay tareas bloqueantes") },
                trailingContent = {
                    Switch(
                        checked = blockAppDrawer,
                        onCheckedChange = { viewModel.setBlockAppDrawer(it) }
                    )
                }
            )
            HorizontalDivider()

            ListItem(
                headlineContent = { Text("Eliminar apps bloqueadas de la lista") },
                supportingContent = { Text("En lugar de mostrar un aviso, se ocultan por completo") },
                trailingContent = {
                    Switch(
                        checked = hideBlockedApps,
                        onCheckedChange = { viewModel.setHideBlockedApps(it) }
                    )
                }
            )
            HorizontalDivider()

            ListItem(
                headlineContent = { Text("Reproductor de música predeterminado") },
                supportingContent = { 
                    val appName = installedApps.find { it.packageName == defaultMusicPlayer }?.label ?: defaultMusicPlayer
                    Text(appName) 
                },
                modifier = Modifier.clickable { showMusicDialog = true }
            )
            HorizontalDivider()
        }

        if (showThemeDialog) {
            AlertDialog(
                onDismissRequest = { showThemeDialog = false },
                title = { Text("Tema") },
                text = {
                    Column {
                        val options = listOf(0 to "Sistema", 1 to "Claro", 2 to "Oscuro")
                        options.forEach { (value, label) ->
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clickable {
                                        viewModel.setThemePref(value)
                                        showThemeDialog = false
                                    }
                                    .padding(vertical = 12.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                RadioButton(selected = themePref == value, onClick = null)
                                Spacer(modifier = Modifier.width(8.dp))
                                Text(label)
                            }
                        }
                    }
                },
                confirmButton = {
                    TextButton(onClick = { showThemeDialog = false }) { Text("Cerrar") }
                }
            )
        }

        if (showUrgencyDialog) {
            AlertDialog(
                onDismissRequest = { showUrgencyDialog = false },
                title = { Text("Nivel de Urgencia") },
                text = {
                    Column {
                        TaskUrgency.entries.forEach { urgency ->
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clickable {
                                        viewModel.setBlockingUrgency(urgency)
                                        showUrgencyDialog = false
                                    }
                                    .padding(vertical = 12.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                RadioButton(selected = blockingUrgency == urgency, onClick = null)
                                Spacer(modifier = Modifier.width(8.dp))
                                Text(urgency.name)
                            }
                        }
                    }
                },
                confirmButton = {
                    TextButton(onClick = { showUrgencyDialog = false }) { Text("Cerrar") }
                }
            )
        }

        if (showMusicDialog) {
            AlertDialog(
                onDismissRequest = { showMusicDialog = false },
                title = { Text("Reproductor de música") },
                text = {
                    LazyColumn(modifier = Modifier.heightIn(max = 300.dp)) {
                        items(installedApps, key = { it.packageName }) { app ->
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clickable {
                                        viewModel.setDefaultMusicPlayer(app.packageName)
                                        showMusicDialog = false
                                    }
                                    .padding(vertical = 12.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                RadioButton(selected = defaultMusicPlayer == app.packageName, onClick = null)
                                Spacer(modifier = Modifier.width(8.dp))
                                Text(app.label)
                            }
                        }
                    }
                },
                confirmButton = {
                    TextButton(onClick = { showMusicDialog = false }) { Text("Cerrar") }
                }
            )
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun FutureTasksScreen(
    viewModel: LauncherViewModel,
    onNavigateBack: () -> Unit
) {
    val futureTasks by viewModel.futureTasks.collectAsState()
    var editingTask by remember { mutableStateOf<Task?>(null) }
    var editTitle by remember { mutableStateOf("") }
    var editDate by remember { mutableStateOf("") }
    var editTime by remember { mutableStateOf("") }
    var editUrgency by remember { mutableStateOf(TaskUrgency.NORMAL) }
    var editRecurrence by remember { mutableStateOf(TaskRecurrence.NONE) }
    
    var showDatePicker by remember { mutableStateOf(false) }
    val datePickerState = rememberDatePickerState()
    
    var showTimePicker by remember { mutableStateOf(false) }
    val timePickerState = rememberTimePickerState()

    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text("Tareas Futuras (${futureTasks.size})") },
                navigationIcon = {
                    IconButton(onClick = onNavigateBack) {
                        Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Atrás")
                    }
                }
            )
        }
    ) { padding ->
        if (futureTasks.isEmpty()) {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(padding),
                contentAlignment = Alignment.Center
            ) {
                Text(
                    "No hay tareas programadas para el futuro",
                    style = MaterialTheme.typography.bodyLarge,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        } else {
            LazyColumn(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(padding)
            ) {
                items(futureTasks, key = { it.id }) { task ->
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 16.dp, vertical = 8.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Checkbox(
                            checked = task.isCompleted,
                            onCheckedChange = { viewModel.toggleTask(task.id) }
                        )
                        Spacer(modifier = Modifier.width(8.dp))
                        Column(modifier = Modifier.weight(1f)) {
                            Text(text = task.title, style = MaterialTheme.typography.bodyLarge)
                            val details = listOfNotNull(
                                task.date?.let { "Fecha: $it" },
                                task.time?.let { "Hora: $it" },
                                if (task.urgency != TaskUrgency.NORMAL) "Urgencia: ${task.urgency.name}" else null,
                                if (task.recurrence != TaskRecurrence.NONE) "Repite: ${task.recurrence.name}" else null
                            ).joinToString(" • ")
                            if (details.isNotEmpty()) {
                                Text(
                                    text = details,
                                    style = MaterialTheme.typography.labelMedium,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                        }
                        IconButton(onClick = {
                            editingTask = task
                            editTitle = task.title
                            editDate = task.date ?: ""
                            editTime = task.time ?: ""
                            editUrgency = task.urgency
                            editRecurrence = task.recurrence
                        }) {
                            Icon(Icons.Default.Edit, contentDescription = "Editar")
                        }
                        IconButton(onClick = { viewModel.deleteTask(task.id) }) {
                            Icon(Icons.Default.Delete, contentDescription = "Borrar", tint = MaterialTheme.colorScheme.error)
                        }
                    }
                    HorizontalDivider()
                }
            }
        }

        if (editingTask != null) {
            AlertDialog(
                onDismissRequest = { editingTask = null },
                title = { Text("Editar Tarea Futura") },
                text = {
                    Column {
                        OutlinedTextField(
                            value = editTitle,
                            onValueChange = { editTitle = it },
                            singleLine = true,
                            placeholder = { Text("Título") },
                            modifier = Modifier.fillMaxWidth()
                        )
                        Row(modifier = Modifier.fillMaxWidth().padding(top = 8.dp), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            Box(modifier = Modifier.weight(1f)) {
                                OutlinedTextField(
                                    value = editDate,
                                    onValueChange = { },
                                    readOnly = true,
                                    singleLine = true,
                                    placeholder = { Text("Día (dd/MM)") },
                                    modifier = Modifier.fillMaxWidth(),
                                    trailingIcon = { Icon(Icons.Default.DateRange, contentDescription = "Día") }
                                )
                                Box(modifier = Modifier.matchParentSize().clickable { showDatePicker = true })
                            }
                            Box(modifier = Modifier.weight(1f)) {
                                OutlinedTextField(
                                    value = editTime,
                                    onValueChange = { },
                                    readOnly = true,
                                    singleLine = true,
                                    placeholder = { Text("Hora (HH:mm)") },
                                    modifier = Modifier.fillMaxWidth(),
                                    trailingIcon = { Icon(Icons.Default.Schedule, contentDescription = "Hora") }
                                )
                                Box(modifier = Modifier.matchParentSize().clickable { showTimePicker = true })
                            }
                        }
                        Row(modifier = Modifier.fillMaxWidth().padding(top = 8.dp), horizontalArrangement = Arrangement.SpaceBetween) {
                            TextButton(onClick = { 
                                val values = TaskUrgency.entries.toTypedArray()
                                editUrgency = values[(editUrgency.ordinal + 1) % values.size] 
                            }) {
                                Text("Urgencia: ${editUrgency.name}")
                            }
                            TextButton(onClick = { 
                                val values = TaskRecurrence.entries.toTypedArray()
                                editRecurrence = values[(editRecurrence.ordinal + 1) % values.size] 
                            }) {
                                Text("Repetición: ${editRecurrence.name}")
                            }
                        }
                    }
                },
                confirmButton = {
                    TextButton(onClick = {
                        viewModel.updateTask(
                            id = editingTask!!.id,
                            title = editTitle,
                            date = editDate,
                            time = editTime,
                            urgency = editUrgency,
                            recurrence = editRecurrence
                        )
                        editingTask = null
                    }) {
                        Text("Guardar")
                    }
                },
                dismissButton = {
                    TextButton(onClick = { editingTask = null }) {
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
                            editDate = localDate.format(DateTimeFormatter.ofPattern("dd/MM"))
                        }
                        showDatePicker = false
                    }) {
                        Text("OK")
                    }
                },
                dismissButton = {
                    TextButton(onClick = { showDatePicker = false }) { Text("Cancelar") }
                }
            ) {
                DatePicker(state = datePickerState)
            }
        }

        if (showTimePicker) {
            AlertDialog(
                onDismissRequest = { showTimePicker = false },
                title = { Text("Seleccionar hora") },
                text = { TimePicker(state = timePickerState) },
                confirmButton = {
                    TextButton(onClick = {
                        val hour = timePickerState.hour.toString().padStart(2, '0')
                        val minute = timePickerState.minute.toString().padStart(2, '0')
                        editTime = "$hour:$minute"
                        showTimePicker = false
                    }) { Text("OK") }
                },
                dismissButton = {
                    TextButton(onClick = { showTimePicker = false }) { Text("Cancelar") }
                }
            )
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun AppCategoriesScreen(
    viewModel: LauncherViewModel,
    onNavigateBack: () -> Unit
) {
    val allApps by viewModel.installedApps.collectAsState()
    var showCategoryDialog by remember { mutableStateOf<AppInfo?>(null) }

    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text("Tipos de Apps") },
                navigationIcon = {
                    IconButton(onClick = onNavigateBack) {
                        Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Atrás")
                    }
                }
            )
        }
    ) { padding ->
        LazyColumn(
            modifier = Modifier
                .fillMaxSize()
                .padding(padding)
        ) {
            items(allApps, key = { it.packageName }) { app ->
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clickable { showCategoryDialog = app }
                        .padding(16.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(text = app.label, style = MaterialTheme.typography.bodyLarge)
                    Text(text = app.category.name, style = MaterialTheme.typography.labelLarge, color = MaterialTheme.colorScheme.primary)
                }
                HorizontalDivider()
            }
        }

        showCategoryDialog?.let { app ->
            AlertDialog(
                onDismissRequest = { showCategoryDialog = null },
                title = { Text("Categorizar ${app.label}") },
                text = {
                    Column {
                        AppCategory.entries.forEach { category ->
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clickable {
                                        viewModel.updateAppCategory(app.packageName, category)
                                        showCategoryDialog = null
                                    }
                                    .padding(vertical = 12.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                RadioButton(
                                    selected = app.category == category,
                                    onClick = null
                                )
                                Spacer(modifier = Modifier.width(8.dp))
                                Text(text = category.name)
                            }
                        }
                    }
                },
                confirmButton = {
                    TextButton(onClick = { showCategoryDialog = null }) {
                        Text("Cancelar")
                    }
                }
            )
        }
    }
}
