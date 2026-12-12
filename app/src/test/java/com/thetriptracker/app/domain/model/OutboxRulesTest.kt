package com.thetriptracker.app.domain.model

import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class OutboxRulesTest {
    private fun entry(kind: OutboxKind, at: Long = 100, seen: Boolean = false) =
        OutboxEntry("e1", kind, at, 500, "food", "Lunch", seen = seen)

    @Test fun `a pending add is marked seen and kept`() {
        val out = OutboxRules.reconcile(listOf(entry(OutboxKind.ADD)), mapOf("e1" to DocState(true, null)))
        assertEquals(listOf(entry(OutboxKind.ADD, seen = true)), out)
    }

    @Test fun `a confirmed add is dropped`() {
        val out = OutboxRules.reconcile(listOf(entry(OutboxKind.ADD, seen = true)), mapOf("e1" to DocState(false, null)))
        assertTrue(out.isEmpty())
    }

    @Test fun `a seen add that disappears was refused`() {
        val out = OutboxRules.reconcile(listOf(entry(OutboxKind.ADD, seen = true)), emptyMap())
        assertEquals(true, out.single().rejected)
    }

    @Test fun `an add not yet seen is not judged by an early snapshot`() {
        val out = OutboxRules.reconcile(listOf(entry(OutboxKind.ADD)), emptyMap())
        assertEquals(listOf(entry(OutboxKind.ADD)), out)
    }

    @Test fun `an edit the server carries is dropped`() {
        val out = OutboxRules.reconcile(listOf(entry(OutboxKind.EDIT, at = 7, seen = true)), mapOf("e1" to DocState(false, 7)))
        assertTrue(out.isEmpty())
    }

    @Test fun `a seen edit that was rolled back was refused`() {
        val out = OutboxRules.reconcile(listOf(entry(OutboxKind.DELETE, at = 7, seen = true)), mapOf("e1" to DocState(false, 3)))
        assertEquals(true, out.single().rejected)
    }

    @Test fun `an unseen edit against an old copy waits`() {
        val e = entry(OutboxKind.EDIT, at = 7)
        assertEquals(listOf(e), OutboxRules.reconcile(listOf(e), mapOf("e1" to DocState(false, 3))))
    }

    @Test fun `rejected entries stay until dismissed`() {
        val e = entry(OutboxKind.ADD, seen = true).copy(rejected = true)
        assertEquals(listOf(e), OutboxRules.reconcile(listOf(e), mapOf("e1" to DocState(false, null))))
    }
}
