package com.thetriptracker.app.data.device

import com.thetriptracker.app.data.json.FileNames
import com.thetriptracker.app.data.json.JsonFileStore
import com.thetriptracker.app.domain.model.ThemeChoice
import kotlinx.coroutines.test.StandardTestDispatcher
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.rules.TemporaryFolder
import java.io.File

class DeviceSettingsTest {

    @get:Rule
    val tmp = TemporaryFolder()

    @Test
    fun defaultsToSystemThemeWhenNoFileExists() {
        val settings = DeviceSettings(JsonFileStore(tmp.root), StandardTestDispatcher())
        assertEquals(ThemeChoice.SYSTEM, settings.state.value.theme)
    }

    @Test
    fun themeChoiceIsSavedAndReadBack() = runTest {
        val store = JsonFileStore(tmp.root)
        DeviceSettings(store, StandardTestDispatcher(testScheduler)).setTheme(ThemeChoice.DARK)
        assertEquals(ThemeChoice.DARK, DeviceSettings(store, StandardTestDispatcher(testScheduler)).state.value.theme)
    }

    @Test
    fun unknownThemeValueFallsBackToSystem() {
        File(tmp.root, FileNames.DEVICE).writeText("""{"schemaVersion": 1, "theme": "purple"}""")
        val settings = DeviceSettings(JsonFileStore(tmp.root), StandardTestDispatcher())
        assertEquals(ThemeChoice.SYSTEM, settings.state.value.theme)
    }

    @Test
    fun brokenFileFallsBackToDefaults() {
        File(tmp.root, FileNames.DEVICE).writeText("{ not json")
        val settings = DeviceSettings(JsonFileStore(tmp.root), StandardTestDispatcher())
        assertEquals(ThemeChoice.SYSTEM, settings.state.value.theme)
    }

    @Test
    fun themeChoiceDecidesDarkMode() {
        assertTrue(ThemeChoice.SYSTEM.isDark(systemIsDark = true))
        assertFalse(ThemeChoice.SYSTEM.isDark(systemIsDark = false))
        assertFalse(ThemeChoice.LIGHT.isDark(systemIsDark = true))
        assertTrue(ThemeChoice.DARK.isDark(systemIsDark = false))
    }
}
