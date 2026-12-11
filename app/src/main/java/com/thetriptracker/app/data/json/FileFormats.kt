package com.thetriptracker.app.data.json

import kotlinx.serialization.Serializable

/**
 * Every on-disk JSON format lives in this file. Rules (docs/tech-stack.md):
 * - Each file is a JSON object with `schemaVersion`; newer versions are refused, unknown fields ignored.
 * - New fields are added WITH defaults so older files still read. Renaming, removing or changing the
 *   meaning of a field means raising [CURRENT_SCHEMA_VERSION] and writing a migration.
 * - Money is a Long of minor units; timestamps are epoch millis; IDs are strings.
 */
const val CURRENT_SCHEMA_VERSION = 1

object FileNames {
    /** Per-phone settings. Never synced. */
    const val DEVICE = "device.json"
}

/** Settings that belong to this phone. */
@Serializable
data class DeviceFile(
    val schemaVersion: Int = CURRENT_SCHEMA_VERSION,
    /** "system", "light" or "dark"; anything else reads as "system". */
    val theme: String = "system",
)
