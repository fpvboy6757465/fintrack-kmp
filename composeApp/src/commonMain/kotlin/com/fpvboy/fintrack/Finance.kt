package com.fpvboy.fintrack

enum class TxType { INCOME, EXPENSE }

data class Transaction(
    val id: Long,
    val type: TxType,
    val title: String,
    val category: String,
    val amount: Long,
)

data class FinanceState(
    val transactions: List<Transaction> = emptyList(),
    val nextId: Long = 1,
) {
    val income: Long get() = transactions.filter { it.type == TxType.INCOME }.sumOf { it.amount }
    val expense: Long get() = transactions.filter { it.type == TxType.EXPENSE }.sumOf { it.amount }
    val balance: Long get() = income - expense
    val isEmpty: Boolean get() = transactions.isEmpty()

    fun add(type: TxType, title: String, amount: Long, category: String = defaultCategory(type)): FinanceState {
        require(amount > 0) { "Сумма должна быть больше нуля" }
        val clean = title.trim().ifEmpty { category }
        return copy(
            transactions = transactions + Transaction(nextId, type, clean, category, amount),
            nextId = nextId + 1,
        )
    }

    fun clear(): FinanceState = FinanceState()

    companion object {
        fun defaultCategory(type: TxType): String = if (type == TxType.INCOME) "Доход" else "Расход"

        /** Демо-набор за один месяц: включается только по кнопке. */
        fun demo(): FinanceState =
            FinanceState()
                .add(TxType.INCOME, "Зарплата", 180_000, "Работа")
                .add(TxType.INCOME, "Фриланс", 25_000, "Подработка")
                .add(TxType.EXPENSE, "Квартира", 52_000, "Жильё")
                .add(TxType.EXPENSE, "Продукты", 21_400, "Продукты")
                .add(TxType.EXPENSE, "Транспорт", 4_200, "Транспорт")
                .add(TxType.EXPENSE, "Кафе", 3_900, "Кафе")
                .add(TxType.EXPENSE, "Интернет и связь", 1_900, "Связь")
    }
}

fun formatRubles(value: Long): String {
    val sign = if (value < 0) "-" else ""
    val digits = (if (value < 0) -value else value).toString()
    val grouped = digits.reversed().chunked(3).joinToString(" ").reversed()
    return "$sign$grouped ₽"
}

fun parseAmount(raw: String): Long? =
    raw.filter { it.isDigit() }.takeIf { it.isNotEmpty() }?.toLongOrNull()?.takeIf { it > 0 }
