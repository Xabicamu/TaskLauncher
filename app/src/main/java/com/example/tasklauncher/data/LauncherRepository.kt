package com.example.tasklauncher.data

import android.content.Context
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.core.intPreferencesKey
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import com.google.gson.Gson
import com.google.gson.reflect.TypeToken
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map
import java.util.UUID

private val Context.dataStore by preferencesDataStore(name = "launcher_settings")

class LauncherRepository(private val context: Context) {
    private val gson = Gson()

    companion object {
        val TASKS_KEY = stringPreferencesKey("tasks")
        val IDEAS_KEY = stringPreferencesKey("ideas")
        val APP_CATEGORIES_KEY = stringPreferencesKey("app_categories")
        val SORT_OPTION_KEY = stringPreferencesKey("task_sort_option")
        val APP_CUSTOM_NAMES_KEY = stringPreferencesKey("app_custom_names")
        
        val THEME_PREF_KEY = intPreferencesKey("theme_pref") // 0=System, 1=Light, 2=Dark
        val BLOCKING_URGENCY_KEY = stringPreferencesKey("blocking_urgency")
        val BLOCK_APP_DRAWER_KEY = booleanPreferencesKey("block_app_drawer")
        val HIDE_BLOCKED_APPS_KEY = booleanPreferencesKey("hide_blocked_apps")
        val DEFAULT_MUSIC_PLAYER_KEY = stringPreferencesKey("default_music_player")
    }

    // SETTINGS FLOWS
    val themePrefFlow: Flow<Int> = context.dataStore.data.map { it[THEME_PREF_KEY] ?: 0 }
    val blockingUrgencyFlow: Flow<TaskUrgency> = context.dataStore.data.map { pref ->
        try { TaskUrgency.valueOf(pref[BLOCKING_URGENCY_KEY] ?: "LOW") } catch (e: Exception) { TaskUrgency.LOW }
    }
    val blockAppDrawerFlow: Flow<Boolean> = context.dataStore.data.map { it[BLOCK_APP_DRAWER_KEY] ?: false }
    val hideBlockedAppsFlow: Flow<Boolean> = context.dataStore.data.map { it[HIDE_BLOCKED_APPS_KEY] ?: false }
    val defaultMusicPlayerFlow: Flow<String> = context.dataStore.data.map { it[DEFAULT_MUSIC_PLAYER_KEY] ?: "com.cyanchill.missingcore.music" }

    suspend fun setThemePref(pref: Int) = context.dataStore.edit { it[THEME_PREF_KEY] = pref }
    suspend fun setBlockingUrgency(urgency: TaskUrgency) = context.dataStore.edit { it[BLOCKING_URGENCY_KEY] = urgency.name }
    suspend fun setBlockAppDrawer(block: Boolean) = context.dataStore.edit { it[BLOCK_APP_DRAWER_KEY] = block }
    suspend fun setHideBlockedApps(hide: Boolean) = context.dataStore.edit { it[HIDE_BLOCKED_APPS_KEY] = hide }
    suspend fun setDefaultMusicPlayer(packageName: String) = context.dataStore.edit { it[DEFAULT_MUSIC_PLAYER_KEY] = packageName }

    val sortOptionFlow: Flow<TaskSortOption> = context.dataStore.data.map { preferences ->
        val name = preferences[SORT_OPTION_KEY]
        if (name.isNullOrEmpty()) {
            TaskSortOption.DUE_DATE
        } else {
            try { TaskSortOption.valueOf(name) } catch (e: Exception) { TaskSortOption.DUE_DATE }
        }
    }

    suspend fun setSortOption(option: TaskSortOption) {
        context.dataStore.edit { preferences ->
            preferences[SORT_OPTION_KEY] = option.name
        }
    }

    // TASKS
    val tasksFlow: Flow<List<Task>> = context.dataStore.data.map { preferences ->
        val json = preferences[TASKS_KEY]
        if (json.isNullOrEmpty()) {
            emptyList()
        } else {
            val type = object : TypeToken<List<Task>>() {}.type
            gson.fromJson(json, type)
        }
    }

    suspend fun updateTask(updatedTask: Task) {
        context.dataStore.edit { preferences ->
            val currentJson = preferences[TASKS_KEY]
            if (!currentJson.isNullOrEmpty()) {
                val type = object : TypeToken<List<Task>>() {}.type
                val currentList: MutableList<Task> = gson.fromJson(currentJson, type)
                val index = currentList.indexOfFirst { it.id == updatedTask.id }
                if (index != -1) {
                    currentList[index] = updatedTask
                    preferences[TASKS_KEY] = gson.toJson(currentList)
                }
            }
        }
    }

    suspend fun addTask(title: String, date: String?, time: String?, urgency: TaskUrgency, recurrence: TaskRecurrence) {
        val newTask = Task(
            id = UUID.randomUUID().toString(),
            title = title,
            date = date,
            time = time,
            urgency = urgency,
            recurrence = recurrence
        )
        context.dataStore.edit { preferences ->
            val currentJson = preferences[TASKS_KEY]
            val type = object : TypeToken<List<Task>>() {}.type
            val currentList: MutableList<Task> = if (currentJson.isNullOrEmpty()) {
                mutableListOf()
            } else {
                gson.fromJson(currentJson, type)
            }
            currentList.add(0, newTask) // add to top
            preferences[TASKS_KEY] = gson.toJson(currentList)
        }
    }

    suspend fun toggleTaskCompleted(taskId: String) {
        context.dataStore.edit { preferences ->
            val currentJson = preferences[TASKS_KEY]
            if (!currentJson.isNullOrEmpty()) {
                val type = object : TypeToken<List<Task>>() {}.type
                val currentList: MutableList<Task> = gson.fromJson(currentJson, type)
                val index = currentList.indexOfFirst { it.id == taskId }
                if (index != -1) {
                    currentList[index] = currentList[index].copy(isCompleted = !currentList[index].isCompleted)
                    preferences[TASKS_KEY] = gson.toJson(currentList)
                }
            }
        }
    }

    suspend fun deleteTask(taskId: String) {
        context.dataStore.edit { preferences ->
            val currentJson = preferences[TASKS_KEY]
            if (!currentJson.isNullOrEmpty()) {
                val type = object : TypeToken<List<Task>>() {}.type
                val currentList: MutableList<Task> = gson.fromJson(currentJson, type)
                currentList.removeAll { it.id == taskId }
                preferences[TASKS_KEY] = gson.toJson(currentList)
            }
        }
    }

    // IDEAS
    val ideasFlow: Flow<List<Idea>> = context.dataStore.data.map { preferences ->
        val json = preferences[IDEAS_KEY]
        if (json.isNullOrEmpty()) {
            emptyList()
        } else {
            val type = object : TypeToken<List<Idea>>() {}.type
            gson.fromJson(json, type)
        }
    }

    suspend fun addIdea(text: String) {
        val newIdea = Idea(id = UUID.randomUUID().toString(), text = text)
        context.dataStore.edit { preferences ->
            val currentJson = preferences[IDEAS_KEY]
            val type = object : TypeToken<List<Idea>>() {}.type
            val currentList: MutableList<Idea> = if (currentJson.isNullOrEmpty()) {
                mutableListOf()
            } else {
                gson.fromJson(currentJson, type)
            }
            currentList.add(0, newIdea)
            preferences[IDEAS_KEY] = gson.toJson(currentList)
        }
    }

    suspend fun updateIdea(id: String, text: String) {
        context.dataStore.edit { preferences ->
            val currentJson = preferences[IDEAS_KEY]
            if (!currentJson.isNullOrEmpty()) {
                val type = object : TypeToken<List<Idea>>() {}.type
                val currentList: MutableList<Idea> = gson.fromJson(currentJson, type)
                val index = currentList.indexOfFirst { it.id == id }
                if (index != -1) {
                    currentList[index] = currentList[index].copy(text = text)
                    preferences[IDEAS_KEY] = gson.toJson(currentList)
                }
            }
        }
    }

    suspend fun deleteIdea(id: String) {
        context.dataStore.edit { preferences ->
            val currentJson = preferences[IDEAS_KEY]
            if (!currentJson.isNullOrEmpty()) {
                val type = object : TypeToken<List<Idea>>() {}.type
                val currentList: MutableList<Idea> = gson.fromJson(currentJson, type)
                currentList.removeAll { it.id == id }
                preferences[IDEAS_KEY] = gson.toJson(currentList)
            }
        }
    }

    // APP CATEGORIES
    // Map of packageName to AppCategory name
    val appCategoriesFlow: Flow<Map<String, String>> = context.dataStore.data.map { preferences ->
        val json = preferences[APP_CATEGORIES_KEY]
        if (json.isNullOrEmpty()) {
            emptyMap()
        } else {
            val type = object : TypeToken<Map<String, String>>() {}.type
            gson.fromJson(json, type)
        }
    }

    val appCustomNamesFlow: Flow<Map<String, String>> = context.dataStore.data.map { preferences ->
        val json = preferences[APP_CUSTOM_NAMES_KEY]
        if (json.isNullOrEmpty()) {
            emptyMap()
        } else {
            val type = object : TypeToken<Map<String, String>>() {}.type
            gson.fromJson(json, type)
        }
    }

    suspend fun setAppCustomName(packageName: String, customName: String) {
        context.dataStore.edit { preferences ->
            val currentJson = preferences[APP_CUSTOM_NAMES_KEY]
            val type = object : TypeToken<Map<String, String>>() {}.type
            val currentMap: MutableMap<String, String> = if (currentJson.isNullOrEmpty()) {
                mutableMapOf()
            } else {
                gson.fromJson(currentJson, type)
            }
            if (customName.isBlank()) {
                currentMap.remove(packageName)
            } else {
                currentMap[packageName] = customName
            }
            preferences[APP_CUSTOM_NAMES_KEY] = gson.toJson(currentMap)
        }
    }

    suspend fun setAppCategory(packageName: String, category: AppCategory) {
        context.dataStore.edit { preferences ->
            val currentJson = preferences[APP_CATEGORIES_KEY]
            val type = object : TypeToken<Map<String, String>>() {}.type
            val currentMap: MutableMap<String, String> = if (currentJson.isNullOrEmpty()) {
                mutableMapOf()
            } else {
                gson.fromJson(currentJson, type)
            }
            currentMap[packageName] = category.name
            preferences[APP_CATEGORIES_KEY] = gson.toJson(currentMap)
        }
    }
}
