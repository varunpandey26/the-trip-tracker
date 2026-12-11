package com.thetriptracker.app.data.json

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertThrows
import org.junit.Rule
import org.junit.Test
import org.junit.rules.TemporaryFolder
import java.io.File
import java.io.IOException

class JsonFileStoreTest {

    @get:Rule
    val tmp = TemporaryFolder()

    private fun store() = JsonFileStore(tmp.root)

    private fun writeRaw(name: String, text: String) = File(tmp.root, name).apply {
        parentFile?.mkdirs()
        writeText(text)
    }

    @Test
    fun deviceFileRoundTrips() {
        val store = store()
        val file = DeviceFile(theme = "dark")
        store.write(FileNames.DEVICE, DeviceFile.serializer(), file)
        assertEquals(file, store.read(FileNames.DEVICE, DeviceFile.serializer()))
    }

    @Test
    fun missingFileReadsAsNull() {
        assertNull(store().read(FileNames.DEVICE, DeviceFile.serializer()))
    }

    @Test
    fun newerSchemaIsRefused() {
        writeRaw(FileNames.DEVICE, """{"schemaVersion": ${CURRENT_SCHEMA_VERSION + 1}, "theme": "dark"}""")
        assertThrows(UnsupportedSchemaException::class.java) {
            store().read(FileNames.DEVICE, DeviceFile.serializer())
        }
    }

    @Test
    fun olderFileMissingFieldsUsesDefaults() {
        writeRaw(FileNames.DEVICE, """{"schemaVersion": 1}""")
        assertEquals(DeviceFile(), store().read(FileNames.DEVICE, DeviceFile.serializer()))
    }

    @Test
    fun unknownFieldsAreIgnored() {
        writeRaw(FileNames.DEVICE, """{"schemaVersion": 1, "theme": "light", "somethingNew": [1, 2]}""")
        assertEquals(DeviceFile(theme = "light"), store().read(FileNames.DEVICE, DeviceFile.serializer()))
    }

    @Test
    fun writeCheckedRefusesBadDownloadsAndKeepsTheOldFile() {
        val store = store()
        store.write(FileNames.DEVICE, DeviceFile.serializer(), DeviceFile(theme = "dark"))
        assertThrows(IOException::class.java) { store.writeChecked(FileNames.DEVICE, "not json".toByteArray()) }
        assertThrows(UnsupportedSchemaException::class.java) {
            store.writeChecked(FileNames.DEVICE, """{"schemaVersion": 99}""".toByteArray())
        }
        assertEquals(DeviceFile(theme = "dark"), store.read(FileNames.DEVICE, DeviceFile.serializer()))
    }

    @Test
    fun writeCheckedAcceptsAValidFile() {
        val store = store()
        store.writeChecked(FileNames.DEVICE, """{"schemaVersion": 1, "theme": "light"}""".toByteArray())
        assertEquals(DeviceFile(theme = "light"), store.read(FileNames.DEVICE, DeviceFile.serializer()))
    }

    @Test
    fun updatedAtIsReadWithoutDecodingTheWholeFile() {
        writeRaw("x.json", """{"schemaVersion": 1, "updatedAt": 1234}""")
        assertEquals(1234L, store().updatedAt("x.json"))
        assertNull(store().updatedAt("missing.json"))
    }

    @Test
    fun listSkipsTemporaryFilesAndWorksInSubFolders() {
        val store = store()
        store.write(FileNames.DEVICE, DeviceFile.serializer(), DeviceFile())
        store.write("trips/b.json", DeviceFile.serializer(), DeviceFile())
        store.write("trips/a.json", DeviceFile.serializer(), DeviceFile())
        writeRaw("left.json.tmp", "{}")
        assertEquals(listOf(FileNames.DEVICE), store.list())
        assertEquals(listOf("trips/a.json", "trips/b.json"), store.list("trips"))
    }

    @Test
    fun deleteRemovesTheFile() {
        val store = store()
        store.write(FileNames.DEVICE, DeviceFile.serializer(), DeviceFile())
        store.delete(FileNames.DEVICE)
        assertNull(store.read(FileNames.DEVICE, DeviceFile.serializer()))
    }
}
