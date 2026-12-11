package com.thetriptracker.app.data.device

import com.thetriptracker.app.data.json.DeviceFile
import com.thetriptracker.app.data.json.FileNames
import com.thetriptracker.app.data.json.JsonFileStore
import com.thetriptracker.app.data.json.themeFromJson
import com.thetriptracker.app.data.json.toJson
import com.thetriptracker.app.domain.model.ThemeChoice
import kotlinx.coroutines.CoroutineDispatcher
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import kotlinx.coroutines.withContext

/** Settings that belong to this phone, kept in device.json (never synced or backed up). */
data class DeviceState(val theme: ThemeChoice = ThemeChoice.SYSTEM)

class DeviceSettings(
    private val store: JsonFileStore,
    private val io: CoroutineDispatcher,
) {
    private val mutex = Mutex()

    // Read up front so the first frame already has the right theme. The file is tiny.
    private val _state = MutableStateFlow(
        runCatching { store.read(FileNames.DEVICE, DeviceFile.serializer()) }.getOrNull().toState(),
    )
    val state: StateFlow<DeviceState> = _state.asStateFlow()

    suspend fun setTheme(theme: ThemeChoice) = update { it.copy(theme = theme) }

    private suspend fun update(change: (DeviceState) -> DeviceState) = mutex.withLock {
        val next = change(_state.value)
        withContext(io) { store.write(FileNames.DEVICE, DeviceFile.serializer(), next.toFile()) }
        _state.value = next
    }

    private fun DeviceFile?.toState() = DeviceState(theme = themeFromJson(this?.theme ?: "system"))

    private fun DeviceState.toFile() = DeviceFile(theme = theme.toJson())
}
