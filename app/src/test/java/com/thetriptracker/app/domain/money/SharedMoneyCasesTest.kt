package com.thetriptracker.app.domain.money

import com.thetriptracker.app.domain.money.SharedCases.arr
import com.thetriptracker.app.domain.money.SharedCases.expense
import com.thetriptracker.app.domain.money.SharedCases.expenses
import com.thetriptracker.app.domain.money.SharedCases.line
import com.thetriptracker.app.domain.money.SharedCases.longMap
import com.thetriptracker.app.domain.money.SharedCases.member
import com.thetriptracker.app.domain.money.SharedCases.members
import com.thetriptracker.app.domain.money.SharedCases.num
import com.thetriptracker.app.domain.money.SharedCases.numOrNull
import com.thetriptracker.app.domain.money.SharedCases.obj
import com.thetriptracker.app.domain.money.SharedCases.settlements
import com.thetriptracker.app.domain.money.SharedCases.str
import com.thetriptracker.app.domain.money.SharedCases.strOrNull
import kotlinx.serialization.json.JsonNull
import kotlinx.serialization.json.jsonObject
import kotlinx.serialization.json.jsonPrimitive
import kotlinx.serialization.json.long
import org.junit.Assert.assertEquals
import org.junit.Assert.assertThrows
import org.junit.Assert.assertTrue
import org.junit.Test

/** Runs every case in testdata/money/. The server's TypeScript copy must pass the same cases. */
class SharedMoneyCasesTest {

    @Test
    fun fnv1aHash() {
        val cases = SharedCases.load("hash.json").arr("cases")
        assertTrue(cases.isNotEmpty())
        for (c in cases) {
            val o = c.jsonObject
            assertEquals("hash of '${o.str("text")}'", o.num("fnv1a32"), Fnv1a.hash32(o.str("text")))
        }
    }

    @Test
    fun equalSplits() {
        val cases = SharedCases.load("splits.json").arr("cases")
        assertTrue(cases.isNotEmpty())
        for (c in cases) {
            val o = c.jsonObject
            val shares = EqualSplit.split(
                expenseId = o.str("expenseId"),
                amount = o.num("amount"),
                participants = o.arr("participants").map { it.member() },
            )
            assertEquals(o.str("name"), o.longMap("expected"), shares)
            assertEquals(o.str("name"), o.num("amount"), shares.values.sum())
        }
    }

    @Test
    fun rejectedSplits() {
        val cases = SharedCases.load("splits.json").arr("rejected")
        assertTrue(cases.isNotEmpty())
        for (c in cases) {
            val o = c.jsonObject
            assertThrows(o.str("name"), IllegalArgumentException::class.java) {
                EqualSplit.split(o.str("expenseId"), o.num("amount"), o.arr("participants").map { it.member() })
            }
        }
    }

    @Test
    fun tripScenarios() {
        val cases = SharedCases.load("scenarios.json").arr("cases")
        assertTrue(cases.isNotEmpty())
        for (c in cases) {
            val o = c.jsonObject
            val name = o.str("name")
            val members = o.members()
            val settlements = o.settlements()
            val balances = Balances.compute(members, o.expenses(), settlements)
            val expected = o.obj("expected")

            val wantBalances = expected.obj("balances").mapValues { (_, v) ->
                val b = v.jsonObject
                MemberBalance(
                    paid = b.num("paid"), fairShare = b.num("fairShare"),
                    sent = b.num("sent"), received = b.num("received"),
                )
            }
            assertEquals(name, wantBalances, balances)
            expected.obj("balances").forEach { (uid, v) ->
                assertEquals("$name: net of $uid", v.jsonObject.num("net"), balances.getValue(uid).net)
            }
            assertEquals("$name: nets sum to zero", 0L, balances.values.sumOf { it.net })

            val lines = SettlementPlan.whoPaysWhom(members, balances)
            assertEquals(name, expected.arr("lines").map { it.line() }, lines)
            assertEquals(
                "$name: can close",
                expected.getValue("canClose").jsonPrimitive.content.toBoolean(),
                SettlementPlan.canClose(balances, settlements),
            )
        }
    }

    @Test
    fun expenseValidation() {
        val cases = SharedCases.load("scenarios.json").arr("invalidExpenses")
        assertTrue(cases.isNotEmpty())
        for (c in cases) {
            val o = c.jsonObject
            val want = o.strOrNull("problem")?.let { ExpenseProblem.fromWire(it) }
            assertEquals(o.str("name"), want, ExpenseValidation.check(o.getValue("expense").expense(), o.members()))
        }
    }

    @Test
    fun settleOutsideLines() {
        val cases = SharedCases.load("settle-outside.json").arr("cases")
        assertTrue(cases.isNotEmpty())
        for (c in cases) {
            val o = c.jsonObject
            val members = o.members()
            val balances = Balances.compute(members, o.expenses(), o.settlements())
            assertEquals(
                o.str("name"),
                o.arr("expectedLines").map { it.line() },
                SettlementPlan.linesFor(o.str("uid"), members, balances),
            )
        }
    }

    @Test
    fun budgetPercentages() {
        val cases = SharedCases.load("budget.json").arr("percentages")
        assertTrue(cases.isNotEmpty())
        for (c in cases) {
            val o = c.jsonObject
            val name = o.str("name")
            val summary = BudgetMath.summary(o.num("budget"), o.members(), o.longMap("paid"))
            val expected = o.obj("expected")
            assertEquals(name, expected.num("share"), summary.share)
            assertEquals("$name: group", expected.numOrNull("groupPercent"), summary.groupPercent)
            val wantPersons = expected.obj("personPercent").mapValues { (_, v) ->
                if (v == JsonNull) null else v.jsonPrimitive.long
            }
            assertEquals(name, wantPersons, summary.personPercent)
        }
    }

    @Test
    fun budgetAlerts() {
        val cases = SharedCases.load("budget.json").arr("alerts")
        assertTrue(cases.isNotEmpty())
        for (c in cases) {
            val o = c.jsonObject
            val fired = o.arr("alreadyFired").map { it.jsonPrimitive.content }.toSet()
            val due = BudgetMath.dueAlerts(o.num("budget"), o.members(), o.longMap("paid"), fired)
            assertEquals(o.str("name"), o.arr("expectedDue").map { it.jsonPrimitive.content }, due.map { it.key })
        }
    }
}
