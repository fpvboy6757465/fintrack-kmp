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
        assertEquals(0L, state.balance)
        assertEquals(0L, state.income)
        assertEquals(0L, state.expense)
        assertTrue(state.isEmpty)
        assertEquals("0 ₽", formatRubles(state.balance))
    }

    @Test
    fun addIncomeAndExpense() {
        val state = FinanceState()
            .add(TxType.INCOME, "Зарплата", 100_000)
            .add(TxType.EXPENSE, "Продукты", 12_500, "Продукты")
        assertEquals(100_000L, state.income)
        assertEquals(12_500L, state.expense)
        assertEquals(87_500L, state.balance)
        assertEquals(listOf(1L, 2L), state.transactions.map { it.id })
        assertEquals("Продукты", state.transactions[1].title)
        assertEquals("Продукты", state.transactions[1].category)
    }

    @Test
    fun blankTitleFallsBackToCategory() {
        val state = FinanceState().add(TxType.EXPENSE, "   ", 500)
        assertEquals("Расход", state.transactions.single().title)
        assertEquals("Доход", FinanceState.defaultCategory(TxType.INCOME))
    }

    @Test
    fun rejectsNonPositiveAmount() {
        assertFailsWith<IllegalArgumentException> {
            FinanceState().add(TxType.EXPENSE, "Ноль", 0)
        }
    }

    @Test
    fun demoAndClear() {
        val demo = FinanceState.demo()
        assertEquals(205_000L, demo.income)
        assertEquals(83_400L, demo.expense)
        assertEquals(121_600L, demo.balance)
        assertTrue(demo.transactions.size >= 5)
        assertTrue(demo.clear().isEmpty)
        assertEquals(0L, demo.clear().balance)
    }

    @Test
    fun formatsAndParsesAmounts() {
        assertEquals("1 234 567 ₽", formatRubles(1_234_567))
        assertEquals("-12 500 ₽", formatRubles(-12_500))
        assertEquals(1_234L, parseAmount("1 234"))
        assertEquals(100L, parseAmount("100 ₽"))
        assertNull(parseAmount(""))
        assertNull(parseAmount("0"))
        assertNull(parseAmount("abc"))
    }
}
