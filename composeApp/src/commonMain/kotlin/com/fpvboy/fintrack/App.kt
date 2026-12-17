package com.fpvboy.fintrack

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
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
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp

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

private val FinColors = darkColorScheme(
    primary = Cyan,
    onPrimary = Color(0xFF05060F),
    secondary = Violet,
    onSecondary = Color(0xFF05060F),
    background = Bg,
    onBackground = Ink,
    surface = Panel,
    onSurface = Ink,
    surfaceVariant = Panel2,
    onSurfaceVariant = Muted,
    outline = Line,
)

@Composable
fun App() {
    MaterialTheme(colorScheme = FinColors) {
        var state by remember { mutableStateOf(FinanceState()) }
        var type by remember { mutableStateOf(TxType.EXPENSE) }
        var amountText by remember { mutableStateOf("") }
        var titleText by remember { mutableStateOf("") }
        val amount = parseAmount(amountText)

        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(
                    Brush.verticalGradient(
                        listOf(Color(0xFF0A1026), Bg, Color(0xFF070919)),
                    ),
                ),
            contentAlignment = Alignment.TopCenter,
        ) {
            Column(
                modifier = Modifier
                    .widthIn(max = 760.dp)
                    .fillMaxWidth()
                    .verticalScroll(rememberScrollState())
                    .padding(horizontal = 24.dp, vertical = 28.dp),
                verticalArrangement = Arrangement.spacedBy(16.dp),
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Text(
                        text = "FinTrack",
                        color = Ink,
                        fontSize = 26.sp,
                        fontWeight = FontWeight.Bold,
                    )
                    Text(
                        text = "Kotlin Multiplatform · ${platformName()}",
                        color = Cyan,
                        fontSize = 12.sp,
                        fontFamily = FontFamily.Monospace,
                    )
                }

                BalanceCard(state)

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(12.dp),
                ) {
                    StatCard("Доходы", formatRubles(state.income), Mint, Modifier.weight(1f))
                    StatCard("Расходы", formatRubles(state.expense), Pink, Modifier.weight(1f))
                }

                Surface(
                    color = Panel,
                    shape = RoundedCornerShape(20.dp),
                    modifier = Modifier.fillMaxWidth().border(1.dp, Line, RoundedCornerShape(20.dp)),
                ) {
                    Column(
                        modifier = Modifier.padding(18.dp),
                        verticalArrangement = Arrangement.spacedBy(12.dp),
                    ) {
                        Text("Новая операция", color = Ink, fontWeight = FontWeight.SemiBold)
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            TypeButton("Расход", type == TxType.EXPENSE, Pink) { type = TxType.EXPENSE }
                            TypeButton("Доход", type == TxType.INCOME, Mint) { type = TxType.INCOME }
                        }
                        Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                            OutlinedTextField(
                                value = amountText,
                                onValueChange = { amountText = it.filter(Char::isDigit).take(9) },
                                label = { Text("Сумма, ₽") },
                                singleLine = true,
                                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                                modifier = Modifier.weight(0.8f),
                            )
                            OutlinedTextField(
                                value = titleText,
                                onValueChange = { titleText = it.take(40) },
                                label = { Text("Комментарий") },
                                singleLine = true,
                                modifier = Modifier.weight(1.2f),
                            )
                        }
                        Button(
                            onClick = {
                                val value = amount ?: return@Button
                                state = state.add(type, titleText, value)
                                amountText = ""
                                titleText = ""
                            },
                            enabled = amount != null,
                            colors = ButtonDefaults.buttonColors(containerColor = Cyan, contentColor = Color(0xFF05060F)),
                            shape = RoundedCornerShape(999.dp),
                            modifier = Modifier.fillMaxWidth().height(46.dp),
                        ) {
                            Text("Добавить", fontWeight = FontWeight.Bold)
                        }
                    }
                }

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                ) {
                    OutlinedButton(
                        onClick = { state = FinanceState.demo() },
                        shape = RoundedCornerShape(999.dp),
                        modifier = Modifier.weight(1f),
                    ) { Text("Показать демо", color = Ink) }
                    OutlinedButton(
                        onClick = { state = state.clear() },
                        shape = RoundedCornerShape(999.dp),
                        modifier = Modifier.weight(1f),
                    ) { Text("Начать с нуля", color = Ink) }
                }

                Surface(
                    color = Panel,
                    shape = RoundedCornerShape(20.dp),
                    modifier = Modifier.fillMaxWidth().border(1.dp, Line, RoundedCornerShape(20.dp)),
                ) {
                    Column(modifier = Modifier.padding(18.dp)) {
                        Text(
                            text = if (state.isEmpty) "Журнал пуст · баланс 0 ₽" else "Операции · ${state.transactions.size}",
                            color = Ink,
                            fontWeight = FontWeight.SemiBold,
                        )
                        if (state.isEmpty) {
                            Text(
                                "Добавьте первый доход или расход — данные никуда не отправляются.",
                                color = Muted,
                                fontSize = 13.sp,
                                modifier = Modifier.padding(top = 6.dp),
                            )
                        } else {
                            state.transactions.reversed().forEach { tx ->
                                Row(
                                    modifier = Modifier.fillMaxWidth().padding(top = 12.dp),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically,
                                ) {
                                    Column(modifier = Modifier.weight(1f)) {
                                        Text(tx.title, color = Ink, fontSize = 14.sp)
                                        Text(tx.category, color = Muted, fontSize = 11.sp)
                                    }
                                    Text(
                                        text = (if (tx.type == TxType.INCOME) "+" else "-") + formatRubles(tx.amount),
                                        color = if (tx.type == TxType.INCOME) Mint else Pink,
                                        fontWeight = FontWeight.SemiBold,
                                    )
                                }
                            }
                        }
                    }
                }
                Spacer(Modifier.height(8.dp))
                Text(
                    "Офлайн-first · общая логика для Android, Windows и Linux",
                    color = Muted,
                    fontSize = 11.sp,
                    fontFamily = FontFamily.Monospace,
                )
            }
        }
    }
}

@Composable
private fun BalanceCard(state: FinanceState) {
    Surface(
        color = Panel2,
        shape = RoundedCornerShape(24.dp),
        modifier = Modifier.fillMaxWidth().border(1.dp, Line, RoundedCornerShape(24.dp)),
    ) {
        Column(
            modifier = Modifier
                .background(
                    Brush.linearGradient(
                        listOf(Color(0x337DE9FF), Color(0x229B8CFF), Color(0x000B1024)),
                    ),
                )
                .padding(22.dp),
        ) {
            Text("БАЛАНС", color = Cyan, fontSize = 11.sp, fontFamily = FontFamily.Monospace)
            Text(
                text = formatRubles(state.balance),
                color = Ink,
                fontSize = 40.sp,
                fontWeight = FontWeight.Bold,
                modifier = Modifier.padding(top = 6.dp),
            )
            Text(
                text = if (state.isEmpty) "Старт с нуля: добавьте первую операцию" else "Доходы минус расходы",
                color = Muted,
                fontSize = 12.sp,
                modifier = Modifier.padding(top = 4.dp),
            )
        }
    }
}

@Composable
private fun StatCard(label: String, value: String, accent: Color, modifier: Modifier = Modifier) {
    Surface(
        color = Panel,
        shape = RoundedCornerShape(18.dp),
        modifier = modifier.border(1.dp, Line, RoundedCornerShape(18.dp)),
    ) {
        Column(modifier = Modifier.padding(16.dp)) {
            Text(label, color = accent, fontSize = 11.sp, fontFamily = FontFamily.Monospace)
            Text(
                text = value,
                color = Ink,
                fontSize = 18.sp,
                fontWeight = FontWeight.SemiBold,
                modifier = Modifier.padding(top = 6.dp),
            )
        }
    }
}

@Composable
private fun TypeButton(label: String, active: Boolean, accent: Color, onClick: () -> Unit) {
    val bg = if (active) accent else Color.Transparent
    val fg = if (active) Color(0xFF05060F) else Muted
    Button(
        onClick = onClick,
        colors = ButtonDefaults.buttonColors(containerColor = bg, contentColor = fg),
        shape = RoundedCornerShape(999.dp),
        border = if (active) null else androidx.compose.foundation.BorderStroke(1.dp, Line),
        contentPadding = androidx.compose.foundation.layout.PaddingValues(horizontal = 18.dp, vertical = 8.dp),
    ) { Text(label, fontSize = 13.sp, fontWeight = FontWeight.SemiBold) }
}
