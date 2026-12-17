package com.fpvboy.fintrack

import kotlinx.serialization.Serializable
import kotlinx.serialization.encodeToString
import kotlinx.serialization.json.Json
import kotlin.math.abs
import kotlin.math.round

@Serializable
enum class TxType { INCOME, EXPENSE }

@Serializable
enum class CategoryGroup { NEED, WANT, INCOME }

data class Category(
    val id: String,
    val name: String,
    val type: TxType,
    val group: CategoryGroup,
    val color: Long,
    val icon: String,
)

val CATEGORIES = listOf(
    Category("salary", "Зарплата", TxType.INCOME, CategoryGroup.INCOME, 0xFF1F7A5A, "💼"),
    Category("freelance", "Фриланс", TxType.INCOME, CategoryGroup.INCOME, 0xFF3B8F6B, "🧑‍💻"),
    Category("investments", "Инвестиции", TxType.INCOME, CategoryGroup.INCOME, 0xFF5AA57D, "📈"),
    Category("gifts", "Подарки", TxType.INCOME, CategoryGroup.INCOME, 0xFF86BF9D, "🎁"),
    Category("other-income", "Другое", TxType.INCOME, CategoryGroup.INCOME, 0xFFA9D2B9, "✨"),
    Category("housing", "Жильё", TxType.EXPENSE, CategoryGroup.NEED, 0xFF2F6F5E, "🏠"),
    Category("groceries", "Продукты", TxType.EXPENSE, CategoryGroup.NEED, 0xFF6FA14A, "🥑"),
    Category("transport", "Транспорт", TxType.EXPENSE, CategoryGroup.NEED, 0xFF3B82A6, "🚇"),
    Category("health", "Здоровье", TxType.EXPENSE, CategoryGroup.NEED, 0xFFE07A5F, "💊"),
    Category("education", "Образование", TxType.EXPENSE, CategoryGroup.NEED, 0xFF8A7FD1, "📚"),
    Category("utilities", "Связь и ЖКХ", TxType.EXPENSE, CategoryGroup.NEED, 0xFFD9A441, "📱"),
    Category("cafe", "Кафе", TxType.EXPENSE, CategoryGroup.WANT, 0xFFF08A5D, "☕"),
    Category("entertainment", "Развлечения", TxType.EXPENSE, CategoryGroup.WANT, 0xFFD65A7A, "🎬"),
    Category("shopping", "Покупки", TxType.EXPENSE, CategoryGroup.WANT, 0xFFC084FC, "🛍️"),
    Category("travel", "Путешествия", TxType.EXPENSE, CategoryGroup.WANT, 0xFF2DD4BF, "✈️"),
    Category("other-expense", "Другое", TxType.EXPENSE, CategoryGroup.WANT, 0xFF9CA3AF, "🧩"),
)

val OTHER_CATEGORY = Category(
    "other-aggregate", "Остальное", TxType.EXPENSE, CategoryGroup.WANT, 0xFFB8B2A6, "•",
)

fun getCategory(id: String): Category = CATEGORIES.firstOrNull { it.id == id } ?: OTHER_CATEGORY

fun categoriesFor(type: TxType): List<Category> = CATEGORIES.filter { it.type == type }

@Serializable
data class Transaction(
    val id: Long,
    val type: TxType,
    val amount: Double,
    val categoryId: String,
    val date: String,
    val note: String = "",
    val createdAt: Long = 0,
)

@Serializable
data class FinanceState(
    val version: Int = 1,
    val isDemo: Boolean = false,
    val transactions: List<Transaction> = emptyList(),
    val nextId: Long = 1,
) {
    fun add(
        type: TxType,
        amount: Double,
        categoryId: String,
        date: String,
        note: String = "",
    ): FinanceState {
        require(amount.isFinite() && amount > 0 && amount <= 1_000_000_000) { "Сумма должна быть больше нуля" }
        require(categoriesFor(type).any { it.id == categoryId }) { "Выберите категорию" }
        require(isValidDate(date)) { "Укажите дату в формате ГГГГ-ММ-ДД" }
        val tx = Transaction(
            id = nextId,
            type = type,
            amount = round2(amount),
            categoryId = categoryId,
            date = date,
            note = note.trim().take(80),
            createdAt = nextId,
        )
        return copy(transactions = transactions + tx, nextId = nextId + 1)
    }

    fun delete(id: Long): FinanceState = copy(transactions = transactions.filterNot { it.id == id })

    fun clear(): FinanceState = FinanceState()

    companion object {
        fun demo(): FinanceState = demoState()
    }
}

private object JsonCodec {
    val json = Json { ignoreUnknownKeys = true; encodeDefaults = true }
    const val KEY = "fintrack.state.v1"
}

object FinanceStore {
    fun load(): FinanceState {
        val raw = runCatching { LocalStore.get(JsonCodec.KEY) }.getOrNull() ?: return FinanceState()
        return runCatching {
            JsonCodec.json.decodeFromString<FinanceState>(raw)
        }.getOrNull()?.takeIf { it.version == 1 } ?: FinanceState()
    }

    fun save(state: FinanceState) {
        runCatching { LocalStore.put(JsonCodec.KEY, JsonCodec.json.encodeToString(state)) }
    }

    fun clear() {
        runCatching { LocalStore.put(JsonCodec.KEY, null) }
    }
}

// ---------- format ----------

fun round2(value: Double): Double = round(value * 100) / 100
fun round1(value: Double): Double = round(value * 10) / 10

private val MONTHS_LONG = listOf(
    "Январь", "Февраль", "Март", "Апрель", "Май", "Июнь",
    "Июль", "Август", "Сентябрь", "Октябрь", "Ноябрь", "Декабрь",
)
private val MONTHS_SHORT = listOf("Янв", "Фев", "Мар", "Апр", "Май", "Июн", "Июл", "Авг", "Сен", "Окт", "Ноя", "Дек")

fun monthKey(date: String): String = date.take(7)

fun currentMonth(): String = todayIso().take(7)

fun addMonths(month: String, delta: Int): String {
    val parts = month.split("-")
    val year = parts.getOrNull(0)?.toIntOrNull() ?: 2026
    val m = parts.getOrNull(1)?.toIntOrNull() ?: 1
    val total = year * 12 + (m - 1) + delta
    val newYear = total / 12
    val newMonth = total % 12 + 1
    return "$newYear-${newMonth.toString().padStart(2, '0')}"
}

fun monthLabel(month: String, short: Boolean = false): String {
    val parts = month.split("-")
    val year = parts.getOrNull(0)?.toIntOrNull() ?: return month
    val number = parts.getOrNull(1)?.toIntOrNull() ?: return month
    val name = (if (short) MONTHS_SHORT else MONTHS_LONG).getOrNull(number - 1) ?: month
    return if (short) name else "$name $year"
}

fun isValidDate(date: String): Boolean {
    if (!Regex("""\d{4}-\d{2}-\d{2}""").matches(date)) return false
    val month = date.substring(5, 7).toIntOrNull() ?: return false
    val day = date.substring(8, 10).toIntOrNull() ?: return false
    return month in 1..12 && day in 1..31
}

fun formatDateShort(date: String): String {
    if (date.length < 10) return date
    return "${date.substring(8, 10)}.${date.substring(5, 7)}"
}

fun formatDateLong(date: String): String {
    if (date.length < 10) return date
    val month = date.substring(5, 7).toIntOrNull() ?: return date
    val name = (MONTHS_LONG.getOrNull(month - 1) ?: "").lowercase()
    return "${date.substring(8, 10).toIntOrNull() ?: date.substring(8, 10)} $name ${date.substring(0, 4)}"
}

private fun groupDigits(value: Long): String {
    val digits = value.toString()
    val builder = StringBuilder()
    for ((index, ch) in digits.withIndex()) {
        if (index > 0 && (digits.length - index) % 3 == 0) builder.append('\u00A0')
        builder.append(ch)
    }
    return builder.toString()
}

fun formatMoney(value: Double, sign: Boolean = false): String {
    val rounded = round2(value)
    val cents = round(abs(rounded) * 100).toLong()
    val whole = cents / 100
    val fraction = cents % 100
    val negative = rounded < -0.004
    val positiveSign = sign && rounded > 0.004
    val prefix = when {
        negative -> "−"
        positiveSign -> "+"
        else -> ""
    }
    val fractionText = if (fraction != 0L) "," + fraction.toString().padStart(2, '0') else ""
    return "$prefix${groupDigits(whole)}$fractionText\u00A0₽"
}

fun formatPercent(value: Double, digits: Int = 1): String {
    val factor = when (digits) { 0 -> 1.0; 1 -> 10.0; else -> 100.0 }
    val rounded = round(value * factor) / factor
    val negative = rounded < 0
    val absValue = abs(rounded)
    val whole = absValue.toInt()
    val text = if (digits == 0) {
        whole.toString()
    } else {
        val frac = round((absValue - whole) * (if (digits == 1) 10.0 else 100.0)).toInt()
        "$whole,${frac.toString().padStart(digits, '0')}"
    }
    return "${if (negative) "−" else ""}$text%"
}

fun formatSignedPercent(value: Double, digits: Int = 1): String {
    val rounded = round(value * (if (digits == 1) 10.0 else 1.0)) / (if (digits == 1) 10.0 else 1.0)
    val prefix = when {
        rounded > 0 -> "+"
        rounded < 0 -> "−"
        else -> ""
    }
    return prefix + formatPercent(abs(rounded), digits)
}

fun parseAmount(raw: String): Double? {
    val text = raw.trim().replace(',', '.')
    if (!Regex("""\d{1,9}(\.\d{1,2})?""").matches(text)) return null
    val value = text.toDoubleOrNull() ?: return null
    return value.takeIf { it > 0 && it <= 1_000_000_000 }?.let { round2(it) }
}

// ---------- analytics ----------

data class MonthSummary(
    val income: Double,
    val expenses: Double,
    val balance: Double,
    val savings: Double,
    val savingsRate: Double,
)

data class CategoryTotal(val category: Category, val amount: Double, val share: Double)

data class MonthPoint(
    val month: String,
    val label: String,
    val income: Double,
    val expenses: Double,
    val balance: Double,
)

data class BudgetSplit(
    val needs: Double,
    val wants: Double,
    val savings: Double,
    val needsShare: Double,
    val wantsShare: Double,
    val savingsShare: Double,
)

enum class InsightTone { POSITIVE, WARNING, NEUTRAL }

data class Insight(val id: String, val title: String, val text: String, val tone: InsightTone)

fun filterByMonth(transactions: List<Transaction>, month: String): List<Transaction> =
    transactions.filter { monthKey(it.date) == month }

fun summarize(transactions: List<Transaction>): MonthSummary {
    var income = 0.0
    var expenses = 0.0
    for (tx in transactions) {
        if (tx.type == TxType.INCOME) income += tx.amount else expenses += tx.amount
    }
    income = round2(income)
    expenses = round2(expenses)
    val balance = round2(income - expenses)
    return MonthSummary(
        income = income,
        expenses = expenses,
        balance = balance,
        savings = maxOf(balance, 0.0),
        savingsRate = if (income > 0) round1(balance / income * 100) else 0.0,
    )
}

fun expensesByCategory(transactions: List<Transaction>): List<CategoryTotal> {
    val byId = CATEGORIES.associateBy { it.id }
    val totals = linkedMapOf<String, Double>()
    var total = 0.0
    for (tx in transactions) {
        if (tx.type != TxType.EXPENSE) continue
        totals[tx.categoryId] = (totals[tx.categoryId] ?: 0.0) + tx.amount
        total += tx.amount
    }
    return totals.map { (categoryId, amount) ->
        CategoryTotal(
            category = byId[categoryId] ?: OTHER_CATEGORY,
            amount = round2(amount),
            share = if (total > 0) round1(amount / total * 100) else 0.0,
        )
    }.sortedWith(compareByDescending<CategoryTotal> { it.amount }.thenBy { it.category.name })
}

fun groupOther(items: List<CategoryTotal>, limit: Int = 6): List<CategoryTotal> {
    if (items.size <= limit) return items
    val head = items.take(limit - 1)
    val rest = items.drop(limit - 1)
    val restAmount = round2(rest.sumOf { it.amount })
    val total = items.sumOf { it.amount }
    return head + CategoryTotal(
        category = OTHER_CATEGORY,
        amount = restAmount,
        share = if (total > 0) round1(restAmount / total * 100) else 0.0,
    )
}

fun monthlySeries(transactions: List<Transaction>, endMonth: String, count: Int = 6): List<MonthPoint> {
    val months = (0 until count).map { addMonths(endMonth, it - (count - 1)) }
    val totals = months.associateWith { mutableListOf(0.0, 0.0) }
    for (tx in transactions) {
        val bucket = totals[monthKey(tx.date)] ?: continue
        if (tx.type == TxType.INCOME) bucket[0] += tx.amount else bucket[1] += tx.amount
    }
    return months.map { month ->
        val bucket = totals.getValue(month)
        val income = round2(bucket[0])
        val expenses = round2(bucket[1])
        MonthPoint(month, monthLabel(month, true), income, expenses, round2(income - expenses))
    }
}

fun budgetSplit(transactions: List<Transaction>): BudgetSplit {
    val byId = CATEGORIES.associateBy { it.id }
    var income = 0.0
    var needs = 0.0
    var wants = 0.0
    for (tx in transactions) {
        if (tx.type == TxType.INCOME) {
            income += tx.amount
            continue
        }
        val group = byId[tx.categoryId]?.group ?: CategoryGroup.WANT
        if (group == CategoryGroup.NEED) needs += tx.amount else wants += tx.amount
    }
    income = round2(income)
    needs = round2(needs)
    wants = round2(wants)
    val savings = round2(income - needs - wants)
    fun share(value: Double) = if (income > 0) round1(value / income * 100) else 0.0
    return BudgetSplit(needs, wants, savings, share(needs), share(wants), share(savings))
}

fun buildInsights(allTransactions: List<Transaction>, month: String): List<Insight> {
    val monthly = filterByMonth(allTransactions, month)
    if (monthly.isEmpty()) {
        return listOf(
            Insight("empty", "Нет данных за месяц", "Добавьте операции или переключитесь на другой месяц — аналитика появится сразу.", InsightTone.NEUTRAL),
        )
    }
    val summary = summarize(monthly)
    val previous = summarize(filterByMonth(allTransactions, addMonths(month, -1)))
    val insights = mutableListOf<Insight>()

    if (summary.income > 0) {
        if (summary.savingsRate >= 20) {
            insights += Insight("savings", "Норма сбережений", "Вы сохраняете ${formatPercent(summary.savingsRate)} дохода — это не ниже цели 20%.", InsightTone.POSITIVE)
        } else if (summary.balance >= 0) {
            insights += Insight("savings", "Норма сбережений", "Сейчас ${formatPercent(summary.savingsRate)} дохода. Цель — 20%: осталось ${formatMoney(maxOf(0.0, summary.income * 0.2 - summary.balance))}.", InsightTone.NEUTRAL)
        } else {
            insights += Insight("savings", "Дефицит месяца", "Расходы превышают доходы на ${formatMoney(abs(summary.balance))}.", InsightTone.WARNING)
        }
    } else {
        insights += Insight("no-income", "Нет доходов", "За месяц расходы составили ${formatMoney(summary.expenses)}. Добавьте доход, чтобы увидеть норму сбережений.", InsightTone.WARNING)
    }

    expensesByCategory(monthly).firstOrNull()?.let { top ->
        insights += Insight("top-category", "Крупнейшая категория", "${top.category.name} — ${formatPercent(top.share)} расходов, или ${formatMoney(top.amount)}.", InsightTone.NEUTRAL)
    }

    if (previous.expenses > 0) {
        val delta = (summary.expenses - previous.expenses) / previous.expenses * 100
        when {
            abs(delta) < 0.5 -> insights += Insight("trend", "Расходы стабильны", "Сумма расходов почти не изменилась к прошлому месяцу.", InsightTone.NEUTRAL)
            delta > 0 -> insights += Insight("trend", "Расходы растут", "К прошлому месяцу расходы выросли на ${formatPercent(delta)}.", InsightTone.WARNING)
            else -> insights += Insight("trend", "Расходы снижаются", "К прошлому месяцу расходы снизились на ${formatPercent(abs(delta))}.", InsightTone.POSITIVE)
        }
    }

    val expenses = monthly.filter { it.type == TxType.EXPENSE }
    if (expenses.isNotEmpty()) {
        val total = expenses.sumOf { it.amount }
        val largest = expenses.maxOf { it.amount }
        insights += Insight("average", "Средний чек", "${formatMoney(total / expenses.size)} за операцию, крупнейшая — ${formatMoney(largest)}.", InsightTone.NEUTRAL)
    }
    return insights
}

fun filterTransactions(
    transactions: List<Transaction>,
    type: TxType?,
    query: String,
): List<Transaction> {
    val q = query.trim().lowercase()
    return transactions.filter { tx ->
        if (type != null && tx.type != type) return@filter false
        if (q.isEmpty()) return@filter true
        val categoryName = getCategory(tx.categoryId).name.lowercase()
        tx.note.lowercase().contains(q) || categoryName.contains(q)
    }.sortedWith(compareByDescending<Transaction> { it.date }.thenByDescending { it.createdAt })
}

// ---------- demo ----------

private data class MonthProfile(
    val salary: Double,
    val freelance: Double,
    val housing: Double,
    val groceries: List<Double>,
    val transport: Double,
    val utilities: Double,
    val health: Double,
    val education: Double,
    val cafes: List<Double>,
    val entertainment: Double,
    val shopping: Double,
    val travel: Double,
)

private val DEMO_PROFILES = listOf(
    MonthProfile(175000.0, 0.0, 50000.0, listOf(7000.0, 5100.0, 3600.0), 4100.0, 3500.0, 0.0, 0.0, listOf(2200.0, 1400.0), 2500.0, 8500.0, 0.0),
    MonthProfile(175000.0, 22000.0, 50000.0, listOf(7300.0, 4800.0, 4100.0), 4300.0, 3600.0, 3500.0, 0.0, listOf(2600.0, 1600.0), 3200.0, 6400.0, 0.0),
    MonthProfile(190000.0, 0.0, 52000.0, listOf(7600.0, 5200.0, 3900.0), 4500.0, 3700.0, 0.0, 0.0, listOf(2400.0, 1800.0), 4500.0, 9200.0, 38000.0),
    MonthProfile(185000.0, 28000.0, 52000.0, listOf(7100.0, 5000.0, 3700.0), 4200.0, 3800.0, 2800.0, 12000.0, listOf(2100.0, 1300.0), 2800.0, 5800.0, 0.0),
    MonthProfile(185000.0, 18000.0, 52000.0, listOf(7800.0, 5300.0, 4100.0), 4600.0, 3900.0, 0.0, 12000.0, listOf(2900.0, 1900.0), 3600.0, 11200.0, 0.0),
    MonthProfile(185000.0, 0.0, 52000.0, listOf(6400.0, 3200.0, 2100.0), 4400.0, 3900.0, 2400.0, 12000.0, listOf(1450.0, 900.0), 2800.0, 6900.0, 0.0),
)

private fun demoState(): FinanceState {
    val baseMonth = currentMonth()
    val today = todayIso()
    val todayDay = today.substring(8, 10).toIntOrNull() ?: 1
    var state = FinanceState()
    var sequence = 0L

    fun add(monthOffset: Int, day: Int, type: TxType, amount: Double, categoryId: String, note: String) {
        if (amount <= 0) return
        val month = addMonths(baseMonth, monthOffset)
        val safeDay = if (monthOffset == 0) maxOf(1, minOf(day, todayDay)) else day
        val date = "$month-${safeDay.toString().padStart(2, '0')}"
        sequence += 1
        val tx = Transaction(sequence, type, round2(amount), categoryId, date, note, sequence)
        state = state.copy(transactions = state.transactions + tx, nextId = sequence + 1)
    }

    DEMO_PROFILES.forEachIndexed { index, profile ->
        val offset = index - (DEMO_PROFILES.size - 1)
        add(offset, 5, TxType.INCOME, profile.salary, "salary", "Зарплата")
        add(offset, 20, TxType.INCOME, profile.freelance, "freelance", "Фриланс-проект")
        add(offset, 3, TxType.EXPENSE, profile.housing, "housing", "Аренда квартиры")
        profile.groceries.forEachIndexed { i, amount ->
            add(offset, listOf(4, 12, 22).getOrElse(i) { 25 }, TxType.EXPENSE, amount, "groceries", listOf("Продукты на неделю", "Продукты и быт", "Быстрый закуп").getOrElse(i) { "Продукты" })
        }
        val metro = round(profile.transport * 0.45)
        add(offset, 6, TxType.EXPENSE, metro, "transport", "Метро")
        add(offset, 18, TxType.EXPENSE, profile.transport - metro, "transport", "Такси")
        add(offset, 8, TxType.EXPENSE, profile.utilities, "utilities", "Связь и ЖКХ")
        add(offset, 14, TxType.EXPENSE, profile.health, "health", "Аптека и врачи")
        add(offset, 10, TxType.EXPENSE, profile.education, "education", "Курс английского")
        profile.cafes.forEachIndexed { i, amount ->
            add(offset, listOf(7, 15).getOrElse(i) { 16 }, TxType.EXPENSE, amount, "cafe", if (i == 0) "Кофейня" else "Ужин с друзьями")
        }
        add(offset, 16, TxType.EXPENSE, profile.entertainment, "entertainment", "Кино и подписки")
        add(offset, 13, TxType.EXPENSE, profile.shopping, "shopping", "Покупки")
        add(offset, 9, TxType.EXPENSE, profile.travel, "travel", "Поездка в Казань")
    }
    return state.copy(isDemo = true)
}
