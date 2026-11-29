package com.periodtrader.app.data

import com.periodtrader.app.domain.model.AppPreferences
import com.periodtrader.app.domain.model.SaveSlotState
import java.io.File
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.withContext
import kotlinx.serialization.json.Json

/**
 * Atomic Ironman storage repository managing the 3 save slots and persistent user preferences.
 * Slots cannot rewind to historical turns once committed, while pause/suspend and resume are always safe.
 */
class IronmanSaveRepository(private val storageDir: File) {
    private val json =
        Json {
            ignoreUnknownKeys = true
            prettyPrint = false
        }

    private val _slots = MutableStateFlow<List<SaveSlotState?>>(List(MAX_SLOTS) { null })
    val slots: StateFlow<List<SaveSlotState?>> = _slots.asStateFlow()

    private val _preferences = MutableStateFlow(AppPreferences())
    val preferences: StateFlow<AppPreferences> = _preferences.asStateFlow()

    suspend fun loadAll() {
        withContext(Dispatchers.IO) {
            storageDir.mkdirs()
            val loaded =
                (0 until MAX_SLOTS).map { idx ->
                    val file = slotFile(idx)
                    if (!file.exists()) {
                        null
                    } else {
                        runCatching { json.decodeFromString<SaveSlotState>(file.readText()) }.getOrNull()
                    }
                }
            _slots.value = loaded

            val prefFile = File(storageDir, PREFS_FILE)
            if (prefFile.exists()) {
                runCatching { json.decodeFromString<AppPreferences>(prefFile.readText()) }
                    .getOrNull()
                    ?.let { _preferences.value = it }
            }
        }
    }

    suspend fun saveSlot(state: SaveSlotState) {
        require(state.slotIndex in 0 until MAX_SLOTS) { "Invalid slot index ${state.slotIndex}" }
        withContext(Dispatchers.IO) {
            storageDir.mkdirs()
            atomicWrite(slotFile(state.slotIndex), json.encodeToString(state))
            val updated = _slots.value.toMutableList()
            updated[state.slotIndex] = state
            _slots.value = updated
        }
    }

    suspend fun deleteSlot(slotIndex: Int) {
        if (slotIndex !in 0 until MAX_SLOTS) return
        withContext(Dispatchers.IO) {
            slotFile(slotIndex).delete()
            val updated = _slots.value.toMutableList()
            updated[slotIndex] = null
            _slots.value = updated
        }
    }

    suspend fun savePreferences(prefs: AppPreferences) {
        withContext(Dispatchers.IO) {
            storageDir.mkdirs()
            atomicWrite(File(storageDir, PREFS_FILE), json.encodeToString(prefs))
            _preferences.value = prefs
        }
    }

    fun firstEmptySlotIndex(): Int = _slots.value.indexOfFirst { it == null }

    private fun slotFile(index: Int): File = File(storageDir, "slot_$index.json")

    private fun atomicWrite(target: File, content: String) {
        val tmp = File(target.parentFile, "${target.name}.tmp")
        tmp.writeText(content, Charsets.UTF_8)
        if (!tmp.renameTo(target)) {
            target.writeText(content, Charsets.UTF_8)
            tmp.delete()
        }
    }

    companion object {
        const val MAX_SLOTS = 3
        private const val PREFS_FILE = "preferences.json"
    }
}
