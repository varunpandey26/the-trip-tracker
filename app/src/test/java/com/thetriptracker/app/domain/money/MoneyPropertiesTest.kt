package com.thetriptracker.app.domain.money

import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import kotlin.random.Random

/**
 * Property checks over many random trips (fixed seeds, so failures repeat). They cover the
 * money-math.md §10 rules that must hold for any data, not just the hand-worked cases.
 */
class MoneyPropertiesTest {

    private data class Trip(val members: List<Member>, val expenses: List<Expense>, val settlements: List<Settlement>)

    private fun randomTrip(rnd: Random): Trip {
        val count = rnd.nextInt(1, 9)
        val members = (0 until count).map { i ->
            // Some members share a join time so the uid tie-break gets exercised.
            Member(uid = "u${rnd.nextInt(1000)}-$i", joinedAt = (i / 2).toLong() * 10)
        }
        val expenses = (0 until rnd.nextInt(0, 25)).map { i ->
            val createdAt = rnd.nextLong(0, 100)
            val eligible = members.filter { it.joinedAt <= createdAt }.ifEmpty { listOf(members.first()) }
            val participants = eligible.filter { rnd.nextInt(4) != 0 }.ifEmpty { listOf(eligible.random(rnd)) }
            Expense(
                id = "e$i-${rnd.nextInt()}",
                paidBy = eligible.random(rnd).uid,
                amount = rnd.nextLong(1, 5_000_000),
                participants = participants.map { it.uid }.shuffled(rnd),
                createdAt = maxOf(createdAt, participants.maxOf { it.joinedAt }),
                deleted = rnd.nextInt(10) == 0,
            )
        }
        val settlements = if (members.size < 2) emptyList() else (0 until rnd.nextInt(0, 5)).map { i ->
            val (from, to) = members.shuffled(rnd).take(2)
            Settlement("s$i", from.uid, to.uid, rnd.nextLong(1, 100_000), SettlementStatus.entries.random(rnd))
        }
        return Trip(members, expenses, settlements)
    }

    private fun forEachTrip(block: (Trip, Random) -> Unit) {
        repeat(500) { seed ->
            val rnd = Random(seed)
            block(randomTrip(rnd), rnd)
        }
    }

    @Test
    fun sharesAlwaysAddUpAndDifferByAtMostOne() {
        val rnd = Random(7)
        repeat(2000) {
            val n = rnd.nextInt(1, 12)
            val people = (0 until n).map { Member("p$it", rnd.nextLong(0, 5)) }
            val amount = rnd.nextLong(1, 10_000_000)
            val shares = EqualSplit.split("x${rnd.nextInt()}", amount, people)
            assertEquals(amount, shares.values.sum())
            assertTrue(shares.values.max() - shares.values.min() <= 1)
            assertEquals(amount / n, shares.values.min())
        }
    }

    @Test
    fun netBalancesAlwaysSumToZero() = forEachTrip { trip, _ ->
        val balances = Balances.compute(trip.members, trip.expenses, trip.settlements)
        assertEquals(0L, balances.values.sumOf { it.net })
    }

    @Test
    fun whoPaysWhomZeroesEveryBalanceInAtMostNMinusOneLines() = forEachTrip { trip, _ ->
        val balances = Balances.compute(trip.members, trip.expenses, trip.settlements)
        val lines = SettlementPlan.whoPaysWhom(trip.members, balances)
        val people = balances.count { it.value.net != 0L }
        assertTrue("${lines.size} lines for $people people", lines.size <= maxOf(0, people - 1))
        val left = balances.mapValues { it.value.net }.toMutableMap()
        for (line in lines) {
            assertTrue(line.amount > 0)
            left[line.from] = left.getValue(line.from) + line.amount
            left[line.to] = left.getValue(line.to) - line.amount
        }
        assertTrue(left.values.all { it == 0L })
    }

    @Test
    fun resultsDoNotDependOnListOrder() = forEachTrip { trip, rnd ->
        val a = Balances.compute(trip.members, trip.expenses, trip.settlements)
        val shuffled = Trip(
            trip.members.shuffled(rnd),
            trip.expenses.shuffled(rnd).map { it.copy(participants = it.participants.shuffled(rnd)) },
            trip.settlements.shuffled(rnd),
        )
        val b = Balances.compute(shuffled.members, shuffled.expenses, shuffled.settlements)
        assertEquals(a, b)
        assertEquals(a.keys.toList(), b.keys.toList())
        assertEquals(
            SettlementPlan.whoPaysWhom(trip.members, a),
            SettlementPlan.whoPaysWhom(shuffled.members, b),
        )
    }

    @Test
    fun paidAndFairShareTotalsMatchLiveExpenses() = forEachTrip { trip, _ ->
        val balances = Balances.compute(trip.members, trip.expenses, trip.settlements)
        val live = trip.expenses.filterNot { it.deleted }.sumOf { it.amount }
        assertEquals(live, balances.values.sumOf { it.paid })
        assertEquals(live, balances.values.sumOf { it.fairShare })
    }

    @Test
    fun selectiveSplitDiffersFromTotalOverHeadcount() {
        val members = listOf(Member("a", 1), Member("b", 2), Member("c", 3), Member("d", 4))
        val expenses = listOf(
            Expense("e1", "a", 4000, listOf("a", "b", "c", "d"), 10),
            Expense("e2", "b", 3000, listOf("b", "c", "d"), 11),
        )
        val b = Balances.compute(members, expenses, emptyList())
        assertEquals(1000L, b.getValue("a").fairShare) // not 7000 / 4 = 1750
        assertEquals(2000L, b.getValue("d").fairShare)
    }

    @Test
    fun deletingAnExpenseAfterASettlementFlipsWhoIsOwed() {
        val members = listOf(Member("a", 1), Member("b", 2))
        val lunch = Expense("e1", "a", 1000, listOf("a", "b"), 10)
        val paidBack = listOf(Settlement("s1", "b", "a", 500, SettlementStatus.CONFIRMED))
        val before = Balances.compute(members, listOf(lunch), paidBack)
        assertEquals(0L, before.getValue("b").net)

        val after = Balances.compute(members, listOf(lunch.copy(deleted = true)), paidBack)
        assertEquals(500L, after.getValue("b").net)
        assertEquals(
            listOf(SettlementLine(from = "a", to = "b", amount = 500)),
            SettlementPlan.whoPaysWhom(members, after),
        )
    }
}
