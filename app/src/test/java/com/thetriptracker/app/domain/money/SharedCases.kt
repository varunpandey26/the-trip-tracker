package com.thetriptracker.app.domain.money

import kotlinx.serialization.json.Json
import kotlinx.serialization.json.JsonArray
import kotlinx.serialization.json.JsonElement
import kotlinx.serialization.json.JsonNull
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.boolean
import kotlinx.serialization.json.jsonArray
import kotlinx.serialization.json.jsonObject
import kotlinx.serialization.json.jsonPrimitive
import kotlinx.serialization.json.long
import java.io.File

/** Reads the language-neutral cases in testdata/money/ (shared with the server's TypeScript copy). */
object SharedCases {
    private val dir: File by lazy {
        generateSequence(File("").absoluteFile) { it.parentFile }
            .map { File(it, "testdata/money") }
            .firstOrNull { it.isDirectory }
            ?: error("testdata/money not found above ${File("").absolutePath}")
    }

    fun load(name: String): JsonObject =
        Json.parseToJsonElement(File(dir, name).readText()).jsonObject

    fun JsonObject.str(key: String): String = getValue(key).jsonPrimitive.content
    fun JsonObject.num(key: String): Long = getValue(key).jsonPrimitive.long
    fun JsonObject.arr(key: String): JsonArray = getValue(key).jsonArray
    fun JsonObject.obj(key: String): JsonObject = getValue(key).jsonObject
    fun JsonObject.strOrNull(key: String): String? =
        get(key)?.takeIf { it != JsonNull }?.jsonPrimitive?.content
    fun JsonObject.numOrNull(key: String): Long? =
        get(key)?.takeIf { it != JsonNull }?.jsonPrimitive?.long

    fun JsonElement.member(): Member {
        val o = jsonObject
        val removal = o["removal"]?.jsonObject?.let {
            Removal(at = it.num("at"), mode = RemovalMode.fromWire(it.str("mode")))
        }
        return Member(uid = o.str("uid"), joinedAt = o.num("joinedAt"), removal = removal)
    }

    fun JsonElement.expense(): Expense {
        val o = jsonObject
        return Expense(
            id = o.str("id"),
            paidBy = o.str("paidBy"),
            amount = o.num("amount"),
            participants = o.arr("participants").map { it.jsonPrimitive.content },
            createdAt = o.num("createdAt"),
            deleted = o["deleted"]?.jsonPrimitive?.boolean ?: false,
        )
    }

    fun JsonElement.settlement(): Settlement {
        val o = jsonObject
        return Settlement(
            id = o.str("id"),
            from = o.str("from"),
            to = o.str("to"),
            amount = o.num("amount"),
            status = SettlementStatus.fromWire(o.str("status")),
        )
    }

    fun JsonElement.line(): SettlementLine {
        val o = jsonObject
        return SettlementLine(from = o.str("from"), to = o.str("to"), amount = o.num("amount"))
    }

    fun JsonObject.members() = arr("members").map { it.member() }
    fun JsonObject.expenses() = arr("expenses").map { it.expense() }
    fun JsonObject.settlements() = arr("settlements").map { it.settlement() }
    fun JsonObject.longMap(key: String): Map<String, Long> =
        obj(key).mapValues { it.value.jsonPrimitive.long }
}
