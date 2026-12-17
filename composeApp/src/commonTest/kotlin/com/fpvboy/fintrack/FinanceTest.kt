package com.fpvboy.fintrack

import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFailsWith
import kotlin.test.assertNull
import kotlin.test.assertTrue

class FinanceTest {
    @Test
    fun startsFromZero() {
        val state = FinanceState()
        assertTrue(state.transactions.isEmpty())
        assertEquals(1L, state.nextId)
        val summary = summarize(state.transactions)
        assertEquals(0.0, summary.balance)
        assertEquals(0.0, summary.income)
        assertEquals(0.0, summary.expenses)
        assertEquals("0\u00A0₽", formatMoney(summary.balance))
    }

    @Test
    fun addIncomeAndExpense() {
        val state = FinanceState()
            .add(TxType.INCOME, 100_000.0, "salary", "2026-02-05", "Зарплата")
            .add(TxType.EXPENSE, 12_500.5, "groceries", "2026-02-06", " Продукты ")
        val summary = summarize(state.transactions)
        assertEquals(100_000.0, summary.income)
        assertEquals(12_500.5, summary.expenses)
        assertEquals(87_499.5, summary.balance)
        assertEquals(listOf(1L, 2L), state.transactions.map { it.id })
        assertEquals("Продукты", state.transactions[1].note)
    }

    @Test
    fun rejectsInvalidInput() {
        val state = FinanceState()
        assertFailsWith<IllegalArgumentException> { state.add(TxType.EXPENSE, 0.0, "cafe", "2026-02-01") }
        assertFailsWith<IllegalArgumentException> { state.add(TxType.EXPENSE, -5.0, "cafe", "2026-02-01") }
        assertFailsWith<IllegalArgumentException> { state.add(TxType.EXPENSE, 100.0, "salary", "2026-02-01") }
        assertFailsWith<IllegalArgumentException> { state.add(TxType.EXPENSE, 100.0, "cafe", "01.02.2026") }
    }

    @Test
    fun deleteAndClear() {
        val state = FinanceState()
            .add(TxType.INCOME, 1000.0, "salary", "2026-02-05")
            .add(TxType.EXPENSE, 200.0, "cafe", "2026-02-06")
        val afterDelete = state.delete(1L)
        assertEquals(1, afterDelete.transactions.size)
        assertEquals(2L, afterDelete.transactions.single().id)
        assertTrue(state.clear().transactions.isEmpty())
        assertEquals(1L, state.clear().nextId)
    }

    @Test
    fun demoHasSixMonthsOfHistoryForCurrentMonth() {
        val demo = FinanceState.demo()
        assertTrue(demo.isDemo)
        val month = currentMonth()
        val monthly = filterByMonth(demo.transactions, month)
        assertTrue(monthly.isNotEmpty())
        assertTrue(summarize(monthly).income > 0)
        assertTrue(monthly.all { it.date.startsWith(month) })
        val distinctMonths = demo.transactions.map { monthKey(it.date) }.toSet()
        assertTrue(distinctMonths.size >= 5)
    }

    @Test
    fun analyticsSummariesAndBudgetSplit() {
        val tx = listOf(
            Transaction(1, TxType.INCOME, 100_000.0, "salary", "2026-02-05", "", 1),
            Transaction(2, TxType.EXPENSE, 40_000.0, "housing", "2026-02-03", "", 2),
            Transaction(3, TxType.EXPENSE, 10_000.0, "cafe", "2026-02-07", "", 3),
            Transaction(4, TxType.EXPENSE, 30_000.0, "travel", "2026-02-09", "", 4),
        )
        val summary = summarize(tx)
        assertEquals(100_000.0, summary.income)
        assertEquals(80_000.0, summary.expenses)
        assertEquals(20_000.0, summary.balance)
        assertEquals(20.0, summary.savingsRate)

        val split = budgetSplit(tx)
        assertEquals(40_000.0, split.needs)
        assertEquals(40_000.0, split.wants)
        assertEquals(20_000.0, split.savings)
        assertEquals(40.0, split.needsShare)

        val cats = expensesByCategory(tx)
        assertEquals("housing", cats.first().category.id)
        assertEquals(50.0, cats.first().share)

        val series = monthlySeries(tx, "2026-02", 6)
        assertEquals(6, series.size)
        assertEquals("2026-02", series.last().month)
        assertEquals(100_000.0, series.last().income)
        assertEquals(0.0, series.first().income)

        val insights = buildInsights(tx, "2026-02")
        assertTrue(insights.any { it.id == "savings" })
        assertTrue(buildInsights(emptyList(), "2026-02").single().id == "empty")
    }

    @Test
    fun groupingOtherAndFiltering() {
        val items = (8 downTo 1).map { index ->
            CategoryTotal(getCategory("cafe"), index * 100.0, index.toDouble())
        }
        val grouped = groupOther(items, 6)
        assertEquals(6, grouped.size)
        assertEquals(OTHER_CATEGORY.id, grouped.last().category.id)
        assertEquals(600.0, grouped.last().amount)

        val tx = listOf(
            Transaction(1, TxType.EXPENSE, 500.0, "cafe", "2026-02-07", "Кофе", 1),
            Transaction(2, TxType.INCOME, 1000.0, "salary", "2026-02-05", "Зарплата", 2),
        )
        assertEquals(1, filterTransactions(tx, TxType.INCOME, "").size)
        assertEquals(1, filterTransactions(tx, null, "кофе").size)
        assertEquals("2026-02-07", filterTransactions(tx, null, "").first().date)
    }

    @Test
    fun formatsAndParses() {
        assertEquals("1\u00A0234\u00A0567\u00A0₽", formatMoney(1_234_567.0))
        assertEquals("-12\u00A0500,50\u00A0₽".replace('-', '−'), formatMoney(-12_500.5))
        assertEquals("+1\u00A0234\u00A0₽", formatMoney(1234.0, sign = true))
        assertEquals("20,0%", formatPercent(20.0))
        assertEquals("−3,5%", formatSignedPercent(-3.5))
        assertEquals(1234.5, parseAmount("1 234,5".replace(" ", "")))
        assertEquals(100.0, parseAmount("100"))
        assertNull(parseAmount(""))
        assertNull(parseAmount("0"))
        assertNull(parseAmount("abc"))
        assertNull(parseAmount("-50"))
        assertEquals("2026-03", addMonths("2026-01", 2))
        assertEquals("2025-12", addMonths("2026-01", -1))
        assertEquals("Февраль 2026", monthLabel("2026-02"))
        assertEquals("Фев", monthLabel("2026-02", short = true))
        assertTrue(isValidDate("2026-02-28"))
        assertTrue(!isValidDate("2026-13-01"))
    }
}
