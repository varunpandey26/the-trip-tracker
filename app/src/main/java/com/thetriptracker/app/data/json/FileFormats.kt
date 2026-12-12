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

/** My expense changes not yet confirmed by the server, per trip: `outbox/<tripId>.json`. Never backed up. */
@Serializable
data class OutboxFile(
    val schemaVersion: Int = CURRENT_SCHEMA_VERSION,
    val entries: List<OutboxEntryJson> = emptyList(),
)

@Serializable
data class OutboxEntryJson(
    val expenseId: String,
    /** "add", "edit" or "delete". */
    val kind: String,
    val at: Long,
    val amountMinor: Long,
    val categoryId: String,
    val note: String = "",
    val seen: Boolean = false,
    val rejected: Boolean = false,
)
