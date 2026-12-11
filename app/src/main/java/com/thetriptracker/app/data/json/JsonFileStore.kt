package com.thetriptracker.app.data.json

import kotlinx.serialization.KSerializer
import kotlinx.serialization.json.Json
import kotlinx.serialization.json.int
import kotlinx.serialization.json.jsonObject
import kotlinx.serialization.json.jsonPrimitive
import kotlinx.serialization.json.long
import java.io.File
import java.io.FileOutputStream
import java.io.IOException
import java.nio.file.AtomicMoveNotSupportedException
import java.nio.file.Files
import java.nio.file.StandardCopyOption

class UnsupportedSchemaException(file: String, version: Int) :
    IOException("$file has schema version $version; this app supports up to $CURRENT_SCHEMA_VERSION. Update the app.")

/**
 * Reads and writes the JSON data files in one folder. Blocking: call it off the main thread.
 *
 * Writes are crash-safe: the new content goes to a temporary file, is flushed to disk, and then
 * replaces the old file in a single rename. A crash leaves either the old file or the new one,
 * never a half-written mix.
 *
 * Names may include one sub-folder, e.g. `trips/<tripId>.json`.
 */
class JsonFileStore(
    private val dir: File,
    private val json: Json = DefaultJson,
) {

    fun <T> read(name: String, serializer: KSerializer<T>): T? {
        val file = File(dir, name)
        if (!file.exists()) return null
        val text = file.readText()
        checkVersion(name, json.parseToJsonElement(text).jsonObject["schemaVersion"]?.jsonPrimitive?.int ?: 1)
        return json.decodeFromString(serializer, text)
    }

    fun <T> write(name: String, serializer: KSerializer<T>, value: T) =
        writeBytes(name, json.encodeToString(serializer, value).toByteArray(Charsets.UTF_8))

    /** The file's raw bytes, for the Drive backup. */
    fun readBytes(name: String): ByteArray? = File(dir, name).takeIf { it.exists() }?.readBytes()

    /**
     * Replaces a file with bytes from elsewhere (a Drive download). Refuses anything that isn't a
     * JSON object this app can read, so a bad download never replaces good data.
     */
    fun writeChecked(name: String, bytes: ByteArray) {
        val obj = try {
            json.parseToJsonElement(bytes.toString(Charsets.UTF_8)).jsonObject
        } catch (e: Exception) {
            throw IOException("$name is not valid JSON", e)
        }
        checkVersion(name, obj["schemaVersion"]?.jsonPrimitive?.int ?: 1)
        writeBytes(name, bytes)
    }

    /** The file's `updatedAt`, or null if it has none or doesn't exist. */
    fun updatedAt(name: String): Long? {
        val bytes = readBytes(name) ?: return null
        return runCatching {
            json.parseToJsonElement(bytes.toString(Charsets.UTF_8)).jsonObject["updatedAt"]?.jsonPrimitive?.long
        }.getOrNull()
    }

    fun delete(name: String) {
        File(dir, name).delete()
    }

    /** Names of the data files in [folder] (the top folder by default), leftover temporary files excluded. */
    fun list(folder: String = ""): List<String> {
        val base = if (folder.isEmpty()) dir else File(dir, folder)
        val prefix = if (folder.isEmpty()) "" else "$folder/"
        return base.listFiles { f -> f.isFile && f.name.endsWith(".json") }
            ?.map { prefix + it.name }?.sorted().orEmpty()
    }

    private fun checkVersion(name: String, version: Int) {
        if (version > CURRENT_SCHEMA_VERSION) throw UnsupportedSchemaException(name, version)
    }

    private fun writeBytes(name: String, bytes: ByteArray) {
        val target = File(dir, name)
        target.parentFile?.mkdirs()
        val tmp = File(target.parentFile, "${target.name}.tmp")
        FileOutputStream(tmp).use { out ->
            out.write(bytes)
            out.fd.sync()
        }
        try {
            Files.move(tmp.toPath(), target.toPath(), StandardCopyOption.ATOMIC_MOVE, StandardCopyOption.REPLACE_EXISTING)
        } catch (_: AtomicMoveNotSupportedException) {
            Files.move(tmp.toPath(), target.toPath(), StandardCopyOption.REPLACE_EXISTING)
        }
    }

    companion object {
        val DefaultJson = Json {
            ignoreUnknownKeys = true
            encodeDefaults = true
            prettyPrint = true
        }
    }
}
