package com.fpvboy.fintrack

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.darkColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import kotlin.math.abs
import kotlin.math.max

private val Bg = Color(0xFF05060F)
private val Panel = Color(0xFF0B1024)
private val Panel2 = Color(0xFF111634)
private val Ink = Color(0xFFEEF2FF)
private val Muted = Color(0xFF9AA4C7)
private val Line = Color(0x33A0AFFF)
private val Cyan = Color(0xFF7DE9FF)
private val Violet = Color(0xFF9B8CFF)
private val Mint = Color(0xFF6FE3B6)
private val Pink = Color(0xFFFF8AAC)
private val Gold = Color(0xFFFFCC66)

private val FinColors = darkColorScheme(
    primary = Color.White,
    onPrimary = Bg,
    secondary = Cyan,
    onSecondary = Bg,
    background = Bg,
    onBackground = Ink,
    surface = Panel,
    onSurface = Ink,
    surfaceVariant = Panel2,
    onSurfaceVariant = Muted,
    outline = Line,
)

private enum class View { OVERVIEW, OPERATIONS, ANALYTICS }

private val labelFont = FontFamily.Monospace

@Composable
fun App() {
    MaterialTheme(colorScheme = FinColors) {
        var state by remember { mutableStateOf(FinanceStore.load()) }
        var view by remember { mutableStateOf(View.OVERVIEW) }
        var month by remember { mutableStateOf(currentMonth()) }
        var formOpen by remember { mutableStateOf(false) }
        var formType by remember { mutableStateOf(TxType.EXPENSE) }
        var amountText by remember { mutableStateOf("") }
        var categoryId by remember { mutableStateOf("") }
        var dateText by remember { mutableStateOf(todayIso()) }
        var noteText by remember { mutableStateOf("") }
        var formError by remember { mutableStateOf<String?>(null) }
        var confirmClear by remember { mutableStateOf(false) }

        LaunchedEffect(state) { FinanceStore.save(state) }
        LaunchedEffect(formType) { categoryId = "" }

        val monthly = remember(state, month) { filterByMonth(state.transactions, month) }
        val summary = remember(monthly) { summarize(monthly) }
        val previous = remember(state, month) {
            summarize(filterByMonth(state.transactions, addMonths(month, -1)))
        }
        val categories = remember(monthly) { expensesByCategory(monthly) }
        val topCategories = remember(categories) { groupOther(categories, 6) }
        val series = remember(state, month) { monthlySeries(state.transactions, month, 6) }
        val split = remember(monthly) { budgetSplit(monthly) }
        val insights = remember(state, month) { buildInsights(state.transactions, month) }

        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(Brush.verticalGradient(listOf(Color(0xFF0A1026), Bg, Color(0xFF070919)))),
            contentAlignment = Alignment.TopCenter,
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .widthIn(max = 920.dp)
                    .verticalScroll(rememberScrollState())
                    .padding(horizontal = 16.dp, vertical = 20.dp),
                verticalArrangement = Arrangement.spacedBy(14.dp),
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Text("FinTrack", color = Ink, fontSize = 26.sp, fontWeight = FontWeight.Bold)
                    Text(
                        "KMP · ${platformName()}",
                        color = Cyan,
                        fontSize = 11.sp,
                        fontFamily = labelFont,
                    )
                }

                Row(
                    modifier = Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    ChoiceChip("Обзор", view == View.OVERVIEW) { view = View.OVERVIEW }
                    ChoiceChip("Операции", view == View.OPERATIONS) { view = View.OPERATIONS }
                    ChoiceChip("Аналитика", view == View.ANALYTICS) { view = View.ANALYTICS }
                    val current = currentMonth()
                    Spacer(Modifier.width(4.dp))
                    GhostButton("‹", modifier = Modifier.size(34.dp), padding = PaddingValues(0.dp)) {
                        month = addMonths(month, -1)
                    }
                    Text(monthLabel(month), color = Ink, fontSize = 12.sp, fontWeight = FontWeight.SemiBold)
                    GhostButton("›", modifier = Modifier.size(34.dp), padding = PaddingValues(0.dp), enabled = month < current) {
                        month = addMonths(month, 1)
                    }
                }

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Text(
                        when (view) {
                            View.OVERVIEW -> "Финансы под контролем"
                            View.OPERATIONS -> "Все операции"
                            View.ANALYTICS -> "Аналитика месяца"
                        },
                        color = Ink,
                        fontSize = 20.sp,
                        fontWeight = FontWeight.Bold,
                    )
                    WhiteButton(
                        text = if (formOpen) "Закрыть форму" else "Добавить операцию",
                        small = true,
                    ) {
                        formOpen = !formOpen
                        formError = null
                        if (!formOpen) {
                            amountText = ""
                            noteText = ""
                            categoryId = ""
                        }
                    }
                }

                if (!state.isDemo && state.transactions.isEmpty()) {
                    PanelBox {
                        Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                            Text("Журнал пуст · баланс 0 ₽", color = Ink, fontWeight = FontWeight.SemiBold)
                            Text(
                                "Добавьте первую операцию или посмотрите, как выглядят графики на демо-данных за 6 месяцев.",
                                color = Muted,
                                fontSize = 12.sp,
                            )
                            WhiteButton("Показать демо") {
                                state = FinanceState.demo()
                                month = currentMonth()
                            }
                        }
                    }
                }

                if (state.isDemo) {
                    PanelBox {
                        Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                            Text("Демо-режим: 6 месяцев учебных операций", color = Ink, fontWeight = FontWeight.SemiBold)
                            Text(
                                "Изучите графики, затем начните с нуля и внесите свои операции — данные хранятся локально.",
                                color = Muted,
                                fontSize = 12.sp,
                            )
                            if (!confirmClear) {
                                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                    GhostButton("Обновить демо") {
                                        state = FinanceState.demo()
                                        month = currentMonth()
                                    }
                                    WhiteButton("Начать с нуля") { confirmClear = true }
                                }
                            } else {
                                Text("Удалить все операции? Это действие нельзя отменить.", color = Gold, fontSize = 12.sp)
                                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                    WhiteButton("Да, удалить") {
                                        FinanceStore.clear()
                                        state = FinanceState()
                                        confirmClear = false
                                    }
                                    GhostButton("Отмена") { confirmClear = false }
                                }
                            }
                        }
                    }
                }

                if (formOpen) {
                    TransactionFormPanel(
                        type = formType,
                        onTypeChange = { formType = it },
                        amount = amountText,
                        onAmountChange = { amountText = it },
                        categoryId = categoryId,
                        onCategoryChange = { categoryId = it },
                        date = dateText,
                        onDateChange = { dateText = it },
                        note = noteText,
                        onNoteChange = { noteText = it },
                        error = formError,
                        onCancel = {
                            formOpen = false
                            formError = null
                        },
                        onSubmit = {
                            val parsed = parseAmount(amountText)
                            val chosenCategory = categoryId.takeIf { id ->
                                categoriesFor(formType).any { it.id == id }
                            }
                            when {
                                parsed == null -> formError = "Введите сумму больше нуля (до 1 000 000 000)"
                                chosenCategory == null -> formError = "Выберите категорию"
                                !isValidDate(dateText.trim()) -> formError = "Укажите дату в формате ГГГГ-ММ-ДД"
                                else -> {
                                    state = state.add(
                                        formType,
                                        parsed,
                                        chosenCategory,
                                        dateText.trim(),
                                        noteText,
                                    )
                                    month = monthKey(dateText.trim())
                                    formOpen = false
                                    formError = null
                                    amountText = ""
                                    noteText = ""
                                    categoryId = ""
                                    if (view == View.ANALYTICS) view = View.OVERVIEW
                                }
                            }
                        },
                    )
                }

                when (view) {
                    View.OVERVIEW -> OverviewContent(
                        summary = summary,
                        previous = previous,
                        month = month,
                        monthlyEmpty = monthly.isEmpty(),
                        series = series,
                        topCategories = topCategories,
                        monthly = monthly,
                        split = split,
                        insights = insights,
                        onDelete = { id -> state = state.delete(id) },
                        onOpenOperations = { view = View.OPERATIONS },
                    )
                    View.OPERATIONS -> OperationsContent(
                        transactions = state.transactions,
                        onDelete = { id -> state = state.delete(id) },
                    )
                    View.ANALYTICS -> AnalyticsContent(
                        summary = summary,
                        month = month,
                        series = series,
                        topCategories = topCategories,
                        split = split,
                        insights = insights,
                    )
                }

                Text(
                    "FinTrack KMP · офлайн-first · общая логика для Android, Windows и Linux",
                    color = Muted,
                    fontSize = 10.sp,
                    fontFamily = labelFont,
                )
                Spacer(Modifier.height(4.dp))
            }
        }
    }
}

@Composable
private fun OverviewContent(
    summary: MonthSummary,
    previous: MonthSummary,
    month: String,
    monthlyEmpty: Boolean,
    series: List<MonthPoint>,
    topCategories: List<CategoryTotal>,
    monthly: List<Transaction>,
    split: BudgetSplit,
    insights: List<Insight>,
    onDelete: (Long) -> Unit,
    onOpenOperations: () -> Unit,
) {
    Column(verticalArrangement = Arrangement.spacedBy(14.dp)) {
        Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
            StatCard("Баланс месяца", formatMoney(summary.balance), deltaHint(summary.balance, previous.balance, monthlyEmpty), Cyan, Modifier.weight(1f))
            StatCard("Доходы", formatMoney(summary.income), deltaHint(summary.income, previous.income, monthlyEmpty), Mint, Modifier.weight(1f))
        }
        Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
            StatCard(
                "Расходы",
                formatMoney(summary.expenses),
                if (monthlyEmpty) "нет операций за месяц"
                else "${deltaHint(summary.expenses, previous.expenses, false)} · ${monthLabel(addMonths(month, -1), true)}",
                Pink,
                Modifier.weight(1f),
            )
            StatCard(
                "Норма сбережений",
                formatPercent(summary.savingsRate),
                if (summary.income > 0) {
                    if (summary.savingsRate >= 20) "цель 20% достигнута" else "цель 20% дохода"
                } else "нужен доход за месяц",
                Gold,
                Modifier.weight(1f),
            )
        }

        PanelBox {
            Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                SectionHead("6 месяцев", "Доходы и расходы", "до ${monthLabel(month, true)}")
                CashflowChart(series)
            }
        }

        PanelBox {
            Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                SectionHead("Структура", "Категории расходов")
                CategoryDonut(topCategories, summary.expenses)
            }
        }

        PanelBox {
            Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                SectionHead("${monthLabel(month)}", "Последние операции")
                val recent = filterTransactions(monthly, null, "").take(5)
                if (recent.isEmpty()) {
                    EmptyNote("Журнал за месяц пуст.", "Добавьте операцию — аналитика пересчитается автоматически.")
                } else {
                    recent.forEach { tx ->
                        TransactionRow(tx, onDelete)
                    }
                    if (monthly.size > 5) {
                        GhostButton("Все операции (${monthly.size})") { onOpenOperations() }
                    }
                }
            }
        }

        PanelBox {
            Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                SectionHead("Правило 50 / 30 / 20", "Распределение дохода")
                BudgetBars(split)
            }
        }

        InsightsPanel(insights)
    }
}

@Composable
private fun AnalyticsContent(
    summary: MonthSummary,
    month: String,
    series: List<MonthPoint>,
    topCategories: List<CategoryTotal>,
    split: BudgetSplit,
    insights: List<Insight>,
) {
    Column(verticalArrangement = Arrangement.spacedBy(14.dp)) {
        PanelBox {
            Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                SectionHead(monthLabel(month), "Правило 50 / 30 / 20", "доход ${formatMoney(summary.income)}")
                BudgetBars(split)
                Text(
                    "Ориентир для планирования: до 50% дохода — обязательные расходы, до 30% — желания, минимум 20% — сбережения.",
                    color = Muted,
                    fontSize = 11.sp,
                )
            }
        }
        PanelBox {
            Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                SectionHead("Структура", "Куда уходят деньги")
                CategoryDonut(topCategories, summary.expenses)
            }
        }
        PanelBox {
            Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                SectionHead("Динамика за 6 месяцев", "Доходы и расходы")
                CashflowChart(series)
            }
        }
        InsightsPanel(insights)
        PanelBox {
            Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                SectionHead("Помесячно", "Сводка")
                series.asReversed().forEach { point ->
                    Row(
                        modifier = Modifier.fillMaxWidth().padding(vertical = 5.dp),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Text(point.label, color = if (point.month == month) Cyan else Ink, fontSize = 12.sp, modifier = Modifier.weight(0.8f))
                        Text(formatMoney(point.income), color = Mint, fontSize = 11.sp, modifier = Modifier.weight(1.1f))
                        Text(formatMoney(point.expenses), color = Pink, fontSize = 11.sp, modifier = Modifier.weight(1.1f))
                        Text(
                            formatMoney(point.balance),
                            color = if (point.balance < 0) Pink else Mint,
                            fontSize = 11.sp,
                            fontWeight = FontWeight.SemiBold,
                            modifier = Modifier.weight(1.2f),
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun OperationsContent(transactions: List<Transaction>, onDelete: (Long) -> Unit) {
    var typeFilter by remember { mutableStateOf<TxType?>(null) }
    var query by remember { mutableStateOf("") }

    val visible = remember(transactions, typeFilter, query) {
        filterTransactions(transactions, typeFilter, query)
    }

    PanelBox {
        Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
            SectionHead("Журнал операций", "Все операции", "${transactions.size} шт.")
            Row(
                modifier = Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(6.dp),
            ) {
                ChoiceChip("Все", typeFilter == null) { typeFilter = null }
                ChoiceChip("Доходы", typeFilter == TxType.INCOME) { typeFilter = TxType.INCOME }
                ChoiceChip("Расходы", typeFilter == TxType.EXPENSE) { typeFilter = TxType.EXPENSE }
            }
            OutlinedTextField(
                value = query,
                onValueChange = { query = it.take(60) },
                label = { Text("Поиск по категории или комментарию") },
                singleLine = true,
                modifier = Modifier.fillMaxWidth(),
            )
            if (visible.isEmpty()) {
                EmptyNote(
                    if (transactions.isEmpty()) "Операций пока нет." else "Ничего не найдено.",
                    if (transactions.isEmpty()) "Нажмите «Добавить операцию», чтобы начать вести учёт." else "Попробуйте изменить фильтр или поисковый запрос.",
                )
            } else {
                visible.forEach { tx -> TransactionRow(tx, onDelete) }
            }
        }
    }
}

@Composable
private fun TransactionFormPanel(
    type: TxType,
    onTypeChange: (TxType) -> Unit,
    amount: String,
    onAmountChange: (String) -> Unit,
    categoryId: String,
    onCategoryChange: (String) -> Unit,
    date: String,
    onDateChange: (String) -> Unit,
    note: String,
    onNoteChange: (String) -> Unit,
    error: String?,
    onCancel: () -> Unit,
    onSubmit: () -> Unit,
) {
    PanelBox {
        Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
            SectionHead("Новая запись", "Добавить операцию")
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                ChoiceChip("Расход", type == TxType.EXPENSE) { onTypeChange(TxType.EXPENSE) }
                ChoiceChip("Доход", type == TxType.INCOME) { onTypeChange(TxType.INCOME) }
            }
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                OutlinedTextField(
                    value = amount,
                    onValueChange = { onAmountChange(it.filter { ch -> ch.isDigit() || ch == ',' || ch == '.' }.take(12)) },
                    label = { Text("Сумма, ₽") },
                    singleLine = true,
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                    modifier = Modifier.weight(1f),
                )
                OutlinedTextField(
                    value = date,
                    onValueChange = { onDateChange(it.take(10)) },
                    label = { Text("Дата ГГГГ-ММ-ДД") },
                    singleLine = true,
                    modifier = Modifier.weight(1f),
                )
            }
            OutlinedTextField(
                value = note,
                onValueChange = { onNoteChange(it.take(80)) },
                label = { Text("Комментарий") },
                singleLine = true,
                modifier = Modifier.fillMaxWidth(),
            )
            Text("Категория", color = Muted, fontSize = 11.sp, fontFamily = labelFont)
            Row(
                modifier = Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(6.dp),
            ) {
                categoriesFor(type).forEach { category ->
                    ChoiceChip("${category.icon} ${category.name}", categoryId == category.id) {
                        onCategoryChange(category.id)
                    }
                }
            }
            if (error != null) {
                Text(error, color = Pink, fontSize = 12.sp)
            }
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                WhiteButton("Сохранить операцию") { onSubmit() }
                GhostButton("Отмена") { onCancel() }
            }
        }
    }
}

@Composable
private fun SectionHead(eyebrow: String, title: String, meta: String? = null) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.Bottom,
    ) {
        Column(Modifier.weight(1f)) {
            Text(eyebrow.uppercase(), color = Cyan, fontSize = 10.sp, fontFamily = labelFont)
            Text(title, color = Ink, fontSize = 17.sp, fontWeight = FontWeight.Bold)
        }
        if (meta != null) {
            Text(meta, color = Muted, fontSize = 10.sp, fontFamily = labelFont)
        }
    }
}

@Composable
private fun PanelBox(content: @Composable () -> Unit) {
    Surface(
        color = Panel,
        shape = RoundedCornerShape(20.dp),
        modifier = Modifier.fillMaxWidth().border(1.dp, Line, RoundedCornerShape(20.dp)),
        content = content,
    )
}

@Composable
private fun StatCard(label: String, value: String, hint: String, accent: Color, modifier: Modifier = Modifier) {
    Surface(
        color = Panel,
        shape = RoundedCornerShape(18.dp),
        modifier = modifier.border(1.dp, Line, RoundedCornerShape(18.dp)),
    ) {
        Column(Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
            Text(label.uppercase(), color = accent, fontSize = 9.sp, fontFamily = labelFont)
            Text(value, color = Ink, fontSize = 20.sp, fontWeight = FontWeight.Bold)
            Text(hint, color = Muted, fontSize = 10.sp, maxLines = 2, overflow = TextOverflow.Ellipsis)
        }
    }
}

@Composable
private fun EmptyNote(title: String, text: String) {
    Column(Modifier.padding(vertical = 12.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
        Text(title, color = Ink, fontSize = 14.sp, fontWeight = FontWeight.SemiBold)
        Text(text, color = Muted, fontSize = 12.sp)
    }
}

@Composable
private fun TransactionRow(tx: Transaction, onDelete: (Long) -> Unit) {
    val category = getCategory(tx.categoryId)
    Row(
        modifier = Modifier.fillMaxWidth().padding(vertical = 5.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(10.dp),
    ) {
        Box(
            modifier = Modifier.size(36.dp).background(Panel2, RoundedCornerShape(10.dp)),
            contentAlignment = Alignment.Center,
        ) {
            Text(category.icon, fontSize = 17.sp)
        }
        Column(Modifier.weight(1f)) {
            Text(category.name, color = Ink, fontSize = 13.sp, fontWeight = FontWeight.SemiBold)
            Text(
                "${formatDateShort(tx.date)} · ${tx.note.ifBlank { "Без комментария" }}",
                color = Muted,
                fontSize = 11.sp,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
        }
        Text(
            text = (if (tx.type == TxType.INCOME) "+" else "−") + formatMoney(tx.amount),
            color = if (tx.type == TxType.INCOME) Mint else Pink,
            fontSize = 12.sp,
            fontWeight = FontWeight.SemiBold,
        )
        GhostButton("×", modifier = Modifier.size(32.dp), padding = PaddingValues(0.dp)) {
            onDelete(tx.id)
        }
    }
}

@Composable
private fun CashflowChart(points: List<MonthPoint>) {
    val maxValue = max(1.0, points.flatMap { listOf(it.income, it.expenses) }.maxOrNull() ?: 1.0)
    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
        Row(horizontalArrangement = Arrangement.spacedBy(14.dp)) {
            LegendDot("Доходы", Mint)
            LegendDot("Расходы", Pink)
        }
        Canvas(modifier = Modifier.fillMaxWidth().height(150.dp)) {
            val gridColor = Line.copy(alpha = 0.55f)
            for (fraction in listOf(0f, 0.5f, 1f)) {
                val y = size.height * (1f - fraction)
                drawLine(gridColor, Offset(0f, y), Offset(size.width, y), strokeWidth = 1.dp.toPx())
            }
            val count = max(1, points.size)
            val groupWidth = size.width / count
            val barWidth = groupWidth * 0.2f
            val gap = groupWidth * 0.06f
            points.forEachIndexed { index, point ->
                val left = groupWidth * index + (groupWidth - (barWidth * 2 + gap)) / 2f
                val incomeHeight = (point.income / maxValue * size.height).toFloat().coerceAtLeast(2f)
                val expenseHeight = (point.expenses / maxValue * size.height).toFloat().coerceAtLeast(2f)
                drawRect(
                    color = Mint,
                    topLeft = Offset(left, size.height - incomeHeight),
                    size = Size(barWidth, incomeHeight),
                )
                drawRect(
                    color = Pink,
                    topLeft = Offset(left + barWidth + gap, size.height - expenseHeight),
                    size = Size(barWidth, expenseHeight),
                )
            }
        }
        Row(modifier = Modifier.fillMaxWidth()) {
            points.forEach { point ->
                Text(
                    point.label,
                    color = Muted,
                    fontSize = 10.sp,
                    fontFamily = labelFont,
                    modifier = Modifier.weight(1f),
                )
            }
        }
    }
}

@Composable
private fun LegendDot(label: String, color: Color) {
    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(5.dp)) {
        Box(Modifier.size(8.dp).background(color, RoundedCornerShape(999.dp)))
        Text(label, color = Muted, fontSize = 11.sp)
    }
}

@Composable
private fun CategoryDonut(items: List<CategoryTotal>, total: Double) {
    val visible = items.filter { it.amount > 0 }
    if (visible.isEmpty()) {
        EmptyNote("Расходов пока нет.", "Добавьте расход или включите демо, чтобы увидеть структуру категорий.")
        return
    }
    val sum = visible.sumOf { it.amount }.takeIf { it > 0 } ?: 1.0
    Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
        Box(modifier = Modifier.fillMaxWidth().height(170.dp), contentAlignment = Alignment.Center) {
            Canvas(modifier = Modifier.size(160.dp)) {
                val strokeWidth = 22.dp.toPx()
                val inset = strokeWidth / 2f
                val arcSize = Size(size.width - strokeWidth, size.height - strokeWidth)
                val topLeft = Offset(inset, inset)
                drawArc(
                    color = Panel2,
                    startAngle = -90f,
                    sweepAngle = 360f,
                    useCenter = false,
                    topLeft = topLeft,
                    size = arcSize,
                    style = Stroke(strokeWidth, cap = StrokeCap.Butt),
                )
                var start = -90f
                visible.forEach { item ->
                    val sweep = (item.amount / sum * 360.0).toFloat()
                    drawArc(
                        color = Color(item.category.color),
                        startAngle = start,
                        sweepAngle = max(0.5f, sweep),
                        useCenter = false,
                        topLeft = topLeft,
                        size = arcSize,
                        style = Stroke(strokeWidth, cap = StrokeCap.Butt),
                    )
                    start += sweep
                }
            }
            Column(horizontalAlignment = Alignment.CenterHorizontally) {
                Text("Расходы", color = Muted, fontSize = 10.sp, fontFamily = labelFont)
                Text(formatMoney(total), color = Ink, fontSize = 15.sp, fontWeight = FontWeight.Bold)
            }
        }
        visible.forEach { item ->
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                Text(item.category.icon, fontSize = 14.sp)
                Text(item.category.name, color = Ink, fontSize = 12.sp, modifier = Modifier.weight(1f))
                Text("${formatPercent(item.share, 0)}", color = Muted, fontSize = 11.sp, fontFamily = labelFont)
                Text(formatMoney(item.amount), color = Ink, fontSize = 11.sp, fontWeight = FontWeight.SemiBold)
            }
        }
    }
}

@Composable
private fun BudgetBars(split: BudgetSplit) {
    data class RowData(val label: String, val hint: String, val amount: Double, val share: Double, val target: Int, val color: Color)
    val rows = listOf(
        RowData("Обязательные", "жильё, продукты, транспорт, здоровье", split.needs, split.needsShare, 50, Cyan),
        RowData("Желания", "кафе, развлечения, покупки", split.wants, split.wantsShare, 30, Violet),
        RowData("Сбережения", "доходы минус расходы", split.savings, split.savingsShare, 20, Mint),
    )
    Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
        rows.forEach { row ->
            Column(verticalArrangement = Arrangement.spacedBy(5.dp)) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.Bottom,
                ) {
                    Column(Modifier.weight(1f)) {
                        Text(row.label, color = Ink, fontSize = 13.sp, fontWeight = FontWeight.SemiBold)
                        Text(row.hint, color = Muted, fontSize = 10.sp)
                    }
                    Column(horizontalAlignment = Alignment.End) {
                        Text(formatMoney(row.amount), color = Ink, fontSize = 13.sp, fontWeight = FontWeight.SemiBold)
                        Text("${formatPercent(row.share, 1)} · цель ${row.target}%", color = Muted, fontSize = 10.sp, fontFamily = labelFont)
                    }
                }
                Box(
                    modifier = Modifier.fillMaxWidth().height(10.dp).background(Panel2, RoundedCornerShape(999.dp)),
                ) {
                    val fraction = (row.share / 100.0).toFloat().coerceIn(0f, 1f)
                    if (fraction > 0f) {
                        Box(
                            modifier = Modifier
                                .fillMaxWidth(fraction)
                                .height(10.dp)
                                .background(row.color, RoundedCornerShape(999.dp)),
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun InsightsPanel(insights: List<Insight>) {
    PanelBox {
        Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
            SectionHead("Наблюдения", "Что это значит")
            insights.forEach { insight ->
                val accent = when (insight.tone) {
                    InsightTone.POSITIVE -> Mint
                    InsightTone.WARNING -> Gold
                    InsightTone.NEUTRAL -> Muted
                }
                Surface(
                    color = Panel2,
                    shape = RoundedCornerShape(14.dp),
                    modifier = Modifier.fillMaxWidth(),
                ) {
                    Column(Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(3.dp)) {
                        Text(insight.title, color = accent, fontSize = 12.sp, fontWeight = FontWeight.Bold)
                        Text(insight.text, color = Ink, fontSize = 12.sp)
                    }
                }
            }
        }
    }
}

@Composable
private fun WhiteButton(
    text: String,
    modifier: Modifier = Modifier,
    enabled: Boolean = true,
    small: Boolean = false,
    padding: PaddingValues? = null,
    onClick: () -> Unit,
) {
    Button(
        onClick = onClick,
        enabled = enabled,
        shape = RoundedCornerShape(999.dp),
        colors = ButtonDefaults.buttonColors(
            containerColor = Color.White,
            contentColor = Bg,
            disabledContainerColor = Color(0xFF2A3350),
            disabledContentColor = Muted,
        ),
        contentPadding = padding ?: PaddingValues(
            horizontal = if (small) 12.dp else 16.dp,
            vertical = if (small) 6.dp else 9.dp,
        ),
        modifier = modifier,
    ) {
        Text(text, fontWeight = FontWeight.Bold, fontSize = if (small) 12.sp else 13.sp)
    }
}

@Composable
private fun GhostButton(
    text: String,
    modifier: Modifier = Modifier,
    enabled: Boolean = true,
    padding: PaddingValues? = null,
    onClick: () -> Unit,
) {
    OutlinedButton(
        onClick = onClick,
        enabled = enabled,
        shape = RoundedCornerShape(999.dp),
        border = BorderStroke(1.dp, Line),
        colors = ButtonDefaults.outlinedButtonColors(
            containerColor = Color.Transparent,
            contentColor = Ink,
            disabledContentColor = Muted,
        ),
        contentPadding = padding ?: PaddingValues(horizontal = 14.dp, vertical = 7.dp),
        modifier = modifier,
    ) {
        Text(text, fontWeight = FontWeight.SemiBold, fontSize = 12.sp)
    }
}

@Composable
private fun ChoiceChip(text: String, selected: Boolean, onClick: () -> Unit) {
    Button(
        onClick = onClick,
        shape = RoundedCornerShape(999.dp),
        colors = ButtonDefaults.buttonColors(
            containerColor = if (selected) Color.White else Panel2,
            contentColor = if (selected) Bg else Ink,
        ),
        border = if (selected) null else BorderStroke(1.dp, Line),
        contentPadding = PaddingValues(horizontal = 12.dp, vertical = 6.dp),
    ) {
        Text(text, fontSize = 12.sp, fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium)
    }
}

private fun deltaHint(current: Double, previous: Double, empty: Boolean): String {
    if (empty) return "нет операций за месяц"
    if (previous == 0.0) return "нет базы для сравнения"
    val value = (current - previous) / abs(previous) * 100
    return "${formatSignedPercent(value, 1)} к прошлому месяцу"
}
