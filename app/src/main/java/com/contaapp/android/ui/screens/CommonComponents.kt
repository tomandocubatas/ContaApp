@file:OptIn(androidx.compose.material3.ExperimentalMaterial3Api::class)

package com.contaapp.android.ui.screens

import androidx.annotation.DrawableRes
import com.contaapp.android.ui.theme.ContaCardDefaults
import com.contaapp.android.ui.theme.ContaRadius
import com.contaapp.android.ui.theme.ContaSpacing
import androidx.compose.ui.res.stringResource
import androidx.compose.animation.Crossfade
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.filled.Check
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.ui.draw.drawWithContent
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.verticalScroll
import androidx.compose.foundation.rememberScrollState
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.foundation.layout.heightIn
import androidx.compose.ui.semantics.liveRegion
import androidx.compose.ui.draw.clip
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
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
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.automirrored.filled.ArrowForward
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.material3.Icon
import androidx.compose.material3.InputChip
import androidx.compose.material.icons.filled.Close
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.NavigationRail
import androidx.compose.material3.NavigationRailItem
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.ReadOnlyComposable
import com.contaapp.android.ui.theme.LocalContaPalette
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.contaapp.android.ContaUiState
import com.contaapp.android.R
import com.contaapp.android.ui.theme.amountLarge
import com.contaapp.android.ui.theme.amountSmall
import com.contaapp.android.data.MovementFilters
import com.contaapp.android.domain.BankAccountBalance
import com.contaapp.android.domain.CategoryBreakdown
import com.contaapp.android.domain.CategoryOption
import com.contaapp.android.domain.DebtDetail
import com.contaapp.android.domain.DebtSummary
import com.contaapp.android.domain.InsurancePolicy
import com.contaapp.android.domain.Movement
import java.time.LocalDate
import java.time.format.DateTimeFormatter

val ContaCoral: Color @Composable @ReadOnlyComposable get() = LocalContaPalette.current.coral
val ContaTeal: Color @Composable @ReadOnlyComposable get() = LocalContaPalette.current.teal
val ContaAmber: Color @Composable @ReadOnlyComposable get() = LocalContaPalette.current.amber
val ContaDanger: Color @Composable @ReadOnlyComposable get() = LocalContaPalette.current.danger
val ContaInk: Color @Composable @ReadOnlyComposable get() = LocalContaPalette.current.ink
val ContaMuted: Color @Composable @ReadOnlyComposable get() = LocalContaPalette.current.muted
val ContaSurface: Color @Composable @ReadOnlyComposable get() = LocalContaPalette.current.surface
val ExecutiveBlue: Color @Composable @ReadOnlyComposable get() = LocalContaPalette.current.blue
val ExecutiveSky: Color @Composable @ReadOnlyComposable get() = LocalContaPalette.current.sky
val ExecutiveMint: Color @Composable @ReadOnlyComposable get() = LocalContaPalette.current.mint
val ExecutiveOrange: Color @Composable @ReadOnlyComposable get() = LocalContaPalette.current.orange
val ExecutiveBg: Color @Composable @ReadOnlyComposable get() = LocalContaPalette.current.background
val ContaIncome: Color @Composable @ReadOnlyComposable get() = LocalContaPalette.current.income
val ContaExpense: Color @Composable @ReadOnlyComposable get() = LocalContaPalette.current.expense
val ContaWarning: Color @Composable @ReadOnlyComposable get() = LocalContaPalette.current.warning
val ContaDebt: Color @Composable @ReadOnlyComposable get() = LocalContaPalette.current.debt

@Composable
fun HeroBalance(title: String, value: String, subtitle: String) {
    Card(
        colors = CardDefaults.cardColors(containerColor = Color.Transparent),
        shape = RoundedCornerShape(ContaRadius.md),
        modifier = Modifier.fillMaxWidth()
    ) {
        Column(
            Modifier
                .background(
                    Brush.horizontalGradient(listOf(MaterialTheme.colorScheme.primaryContainer, MaterialTheme.colorScheme.secondaryContainer)),
                    RoundedCornerShape(ContaRadius.md)
                )
                .padding(ContaSpacing.lg),
            verticalArrangement = Arrangement.spacedBy(ContaSpacing.sm)
        ) {
            Text(title, color = MaterialTheme.colorScheme.onSurfaceVariant, style = MaterialTheme.typography.titleMedium)
            Text(value, color = MaterialTheme.colorScheme.onSurface, style = MaterialTheme.typography.headlineLarge, fontWeight = FontWeight.Bold)
            Text(subtitle, color = MaterialTheme.colorScheme.onSurfaceVariant)
        }
    }
}

@Composable
fun PeriodHeader(
    title: String = "Periodo actual",
    subtitle: String = "Vista financiera",
    onPrevious: (() -> Unit)? = null,
    onNext: (() -> Unit)? = null
) {
    Card(
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        shape = RoundedCornerShape(ContaRadius.md),
        elevation = ContaCardDefaults.elevation(), border = ContaCardDefaults.border(),
        modifier = Modifier.fillMaxWidth()
    ) {
        Row(
            modifier = Modifier.fillMaxWidth().padding(horizontal = ContaSpacing.lg, vertical = ContaSpacing.md),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            PeriodArrow(Icons.AutoMirrored.Filled.ArrowBack, "Periodo anterior", onPrevious)
            Column(horizontalAlignment = Alignment.CenterHorizontally) {
                Text(subtitle, color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.62f), style = MaterialTheme.typography.labelMedium)
                Text(title, color = MaterialTheme.colorScheme.onSurface, fontWeight = FontWeight.Bold)
            }
            PeriodArrow(Icons.AutoMirrored.Filled.ArrowForward, "Periodo siguiente", onNext)
        }
    }
}

/** Flecha del selector de periodo: área táctil de 48 dp; sin acción conserva el hueco para no mover el título. */
@Composable
private fun PeriodArrow(icon: ImageVector, description: String, onClick: (() -> Unit)?) {
    if (onClick == null) {
        Spacer(Modifier.size(48.dp))
        return
    }
    IconButton(onClick = onClick, modifier = Modifier.size(48.dp)) {
        Icon(icon, contentDescription = description, tint = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.62f))
    }
}

@Composable
fun FinanceRingCard(
    income: Double,
    expense: Double,
    debt: Double,
    hidden: Boolean,
    modifier: Modifier = Modifier
) {
    val ringBrush = Brush.linearGradient(
        listOf(Color(0xFF062D2A), Color(0xFF0A1D36), Color(0xFF0C1524))
    )
    Card(
        colors = CardDefaults.cardColors(containerColor = Color.Transparent),
        elevation = CardDefaults.cardElevation(defaultElevation = 6.dp),
        border = androidx.compose.foundation.BorderStroke(1.dp, Color(0xFF2DD4BF).copy(alpha = 0.32f)),
        shape = RoundedCornerShape(24.dp),
        modifier = modifier.fillMaxWidth()
    ) {
        Row(
            Modifier
                .fillMaxWidth()
                .background(ringBrush, RoundedCornerShape(24.dp))
                .padding(ContaSpacing.lg),
            horizontalArrangement = Arrangement.spacedBy(ContaSpacing.lg),
            verticalAlignment = Alignment.CenterVertically
        ) {
            FinanceRing(income = income, expense = expense, debt = debt, size = 136.dp)
            Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(ContaSpacing.sm)) {
                Text(stringResource(R.string.commoncomponents_actividad), color = Color.White, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.ExtraBold)
                LegendLine(stringResource(R.string.commoncomponents_ingresos), money(income, hidden), Color(0xFF2EE8B6))
                LegendLine(stringResource(R.string.commoncomponents_gastos), money(expense, hidden), Color(0xFFFF7B7B))
                LegendLine(stringResource(R.string.commoncomponents_deuda), money(debt, hidden), Color(0xFFFBBF24))
            }
        }
    }
}

@Composable
fun FinanceRing(income: Double, expense: Double, debt: Double, size: Dp) {
    val values = listOf(income.coerceAtLeast(0.0), expense.coerceAtLeast(0.0))
    val total = values.sum().takeIf { it > 0.0 } ?: 1.0
    val colors = listOf(Color(0xFF2EE8B6), Color(0xFFFF7B7B))
    val incomePct = ((income.coerceAtLeast(0.0) / total) * 100.0).toInt().coerceIn(0, 100)
    val animProgress by androidx.compose.animation.core.animateFloatAsState(
        targetValue = 1f,
        animationSpec = androidx.compose.animation.core.tween(650),
        label = "ring-sweep"
    )

    Box(modifier = Modifier.size(size), contentAlignment = Alignment.Center) {
        Canvas(modifier = Modifier.size(size)) {
            val stroke = Stroke(width = 16.dp.toPx(), cap = StrokeCap.Round)
            val diameter = this.size.minDimension - stroke.width
            val topLeft = (this.size.minDimension - diameter) / 2
            var start = -90f

            drawArc(
                color = Color.White.copy(alpha = 0.10f),
                startAngle = 0f,
                sweepAngle = 360f,
                useCenter = false,
                topLeft = androidx.compose.ui.geometry.Offset(topLeft, topLeft),
                size = Size(diameter, diameter),
                style = stroke
            )

            values.forEachIndexed { index, value ->
                val rawSweep = ((value / total) * 360f).toFloat()
                if (rawSweep > 1f) {
                    val sweep = (rawSweep - 6f).coerceAtLeast(4f) * animProgress
                    drawArc(
                        color = colors[index],
                        startAngle = start + 3f,
                        sweepAngle = sweep,
                        useCenter = false,
                        topLeft = androidx.compose.ui.geometry.Offset(topLeft, topLeft),
                        size = Size(diameter, diameter),
                        style = stroke
                    )
                    start += rawSweep
                }
            }
        }
        Column(horizontalAlignment = Alignment.CenterHorizontally) {
            Text(
                "$incomePct%",
                color = Color.White,
                style = MaterialTheme.typography.titleLarge,
                fontWeight = FontWeight.Black
            )
            Text(
                if (income >= expense) "Superávit" else "Déficit",
                color = if (income >= expense) Color(0xFF2EE8B6) else Color(0xFFFF8A80),
                style = MaterialTheme.typography.labelSmall,
                fontWeight = FontWeight.Bold
            )
        }
    }
}

@Composable
fun LegendLine(label: String, value: String, color: Color) {
    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(ContaSpacing.sm)) {
        Box(Modifier.size(10.dp).background(color, RoundedCornerShape(ContaRadius.sm)))
        Column {
            Text(label, color = Color.White.copy(alpha = 0.72f), style = MaterialTheme.typography.labelMedium)
            Text(value, color = Color.White, fontWeight = FontWeight.SemiBold, maxLines = 1, overflow = TextOverflow.Ellipsis)
        }
    }
}

@Composable
fun CategoryRankingCard(
    title: String,
    categories: List<CategoryBreakdown>,
    hidden: Boolean,
    accent: Color,
    modifier: Modifier = Modifier
) {
    val top = categories
        .sortedByDescending { kotlin.math.abs(it.total) }
        .take(5)
    val max = top.maxOfOrNull { kotlin.math.abs(it.total) }?.takeIf { it > 0.0 } ?: 1.0
    val sumAll = top.sumOf { kotlin.math.abs(it.total) }.takeIf { it > 0.0 } ?: 1.0

    Card(
        colors = CardDefaults.cardColors(
            containerColor = MaterialTheme.colorScheme.surface,
            contentColor = MaterialTheme.colorScheme.onSurface
        ),
        shape = RoundedCornerShape(ContaRadius.xl),
        elevation = ContaCardDefaults.elevation(),
        border = ContaCardDefaults.accentBorder(accent),
        modifier = modifier.fillMaxWidth()
    ) {
        Column(Modifier.padding(ContaSpacing.lg), verticalArrangement = Arrangement.spacedBy(ContaSpacing.md)) {
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                Text(title, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Black)
                StatusChip("${top.sumOf { it.count }} mov.", accent)
            }
            if (top.isEmpty()) {
                Text(stringResource(R.string.commoncomponents_sin_categorias_en_este_periodo), color = MaterialTheme.colorScheme.onSurfaceVariant)
            } else {
                top.forEachIndexed { index, category ->
                    val sharePct = ((kotlin.math.abs(category.total) / sumAll) * 100.0).toInt().coerceIn(0, 100)
                    CategoryBarRow(
                        index = index + 1,
                        category = category,
                        progress = kotlin.math.abs(category.total) / max,
                        sharePct = sharePct,
                        hidden = hidden,
                        accent = accent
                    )
                    if (index < top.lastIndex) {
                        androidx.compose.material3.HorizontalDivider(color = MaterialTheme.colorScheme.outline.copy(alpha = 0.12f))
                    }
                }
            }
        }
    }
}

@Composable
fun CategoryBarRow(
    index: Int,
    category: CategoryBreakdown,
    progress: Double,
    hidden: Boolean,
    accent: Color,
    sharePct: Int? = null
) {
    val badge = when (index) {
        1 -> "🥇"
        2 -> "🥈"
        3 -> "🥉"
        else -> "#$index"
    }
    Column(verticalArrangement = Arrangement.spacedBy(ContaSpacing.xs)) {
        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(ContaSpacing.sm), modifier = Modifier.weight(1f)) {
                Box(
                    Modifier
                        .size(30.dp)
                        .background(accent.copy(alpha = 0.14f), CircleShape),
                    contentAlignment = Alignment.Center
                ) {
                    Text(badge, color = accent, fontWeight = FontWeight.Bold, style = MaterialTheme.typography.labelMedium)
                }
                Column(Modifier.weight(1f)) {
                    Text(category.name, maxLines = 1, overflow = TextOverflow.Ellipsis, fontWeight = FontWeight.Bold)
                    if (sharePct != null) {
                        Text("${category.count} mov. · $sharePct% del top", color = MaterialTheme.colorScheme.onSurfaceVariant, style = MaterialTheme.typography.labelSmall)
                    }
                }
            }
            Text(money(kotlin.math.abs(category.total), hidden), color = MaterialTheme.colorScheme.onSurface, fontWeight = FontWeight.Black)
        }
        ProgressBar(progress = progress, color = accent)
    }
}

@Composable
fun MetricCard(title: String, value: String, modifier: Modifier = Modifier) {
    Card(
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        elevation = ContaCardDefaults.elevation(), border = ContaCardDefaults.border(),
        shape = RoundedCornerShape(ContaRadius.md),
        modifier = modifier
    ) {
        Column(Modifier.padding(ContaSpacing.lg), verticalArrangement = Arrangement.spacedBy(ContaSpacing.sm)) {
            FitText(title, color = MaterialTheme.colorScheme.onSurfaceVariant, style = MaterialTheme.typography.labelLarge)
            FitText(value, color = MaterialTheme.colorScheme.onSurface, style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.SemiBold)
        }
    }
}

@Composable
fun MovementRow(movement: Movement, hidden: Boolean, onClick: () -> Unit) {
    val accent = when {
        movement.amount > 0 -> ContaIncome
        movement.amount < 0 -> ContaExpense
        else -> ContaMuted
    }
    val icon = movementIcon(movement)
    Card(
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        elevation = ContaCardDefaults.elevation(), border = ContaCardDefaults.border(),
        shape = RoundedCornerShape(ContaRadius.md)
    ) {
        Row(
            Modifier
                .fillMaxWidth()
                .clickable(onClick = onClick)
                .padding(horizontal = ContaSpacing.md, vertical = ContaSpacing.sm),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Box(
                Modifier
                    .size(40.dp)
                    .background(accent.copy(alpha = 0.12f), RoundedCornerShape(ContaRadius.md)),
                contentAlignment = Alignment.Center
            ) {
                Icon(painterResource(icon), contentDescription = null, tint = accent, modifier = Modifier.size(21.dp))
            }
            Spacer(Modifier.width(12.dp))
            Column(Modifier.weight(1f)) {
                Text(movement.description, fontWeight = FontWeight.SemiBold, maxLines = 1, overflow = TextOverflow.Ellipsis)
                Text("${movement.date.take(10)} - ${movement.categoryName ?: movement.type}", color = MaterialTheme.colorScheme.onSurfaceVariant, style = MaterialTheme.typography.bodySmall)
            }
            Text(signedMoney(movement.amount, hidden), color = accent, style = MaterialTheme.typography.amountSmall)
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun MovementDetailSheet(
    movement: Movement,
    hidden: Boolean,
    categories: List<CategoryOption> = emptyList(),
    accounts: List<BankAccountBalance> = emptyList(),
    debts: List<DebtDetail> = emptyList(),
    insurances: List<InsurancePolicy> = emptyList(),
    parts: List<Movement> = emptyList(),
    onOpenMovement: (Movement) -> Unit = {},
    onDismiss: () -> Unit
) {
    val category = movementCategory(movement, categories)
    val accent = categoryColor(category, if (movement.amount >= 0.0) ContaIncome else ContaDanger)
    val accountName = movementAccountName(movement, accounts)
    val accountCurrency = accounts.firstOrNull { it.id == movement.accountId }?.currency ?: "EUR"
    val link = movementLinkLabel(movement, debts, insurances)
    val haptics = androidx.compose.ui.platform.LocalHapticFeedback.current
    val context = androidx.compose.ui.platform.LocalContext.current
    var copied by remember(movement.id) { mutableStateOf(false) }
    val receiptBrush = Brush.linearGradient(
        listOf(Color(0xFF0A1D35), Color(0xFF0F172A), Color(0xFF0C1524))
    )
    val amountDisplay = signedMoney(movement.amount, hidden, accountCurrency)
    val isIncome = movement.amount >= 0.0

    ModalBottomSheet(onDismissRequest = onDismiss, sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)) {
        Column(
            Modifier.fillMaxWidth().verticalScroll(rememberScrollState()).padding(horizontal = ContaSpacing.lg).padding(bottom = ContaSpacing.xl),
            verticalArrangement = Arrangement.spacedBy(ContaSpacing.md)
        ) {
            // Apple Wallet / Revolut Receipt Hero Card
            Card(
                colors = CardDefaults.cardColors(containerColor = Color.Transparent),
                elevation = CardDefaults.cardElevation(defaultElevation = 6.dp),
                border = androidx.compose.foundation.BorderStroke(1.dp, accent.copy(alpha = 0.36f)),
                shape = RoundedCornerShape(24.dp),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(
                    Modifier
                        .fillMaxWidth()
                        .background(receiptBrush, RoundedCornerShape(24.dp))
                        .padding(horizontal = ContaSpacing.lg, vertical = ContaSpacing.lg),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(ContaSpacing.sm)
                ) {
                    Box(
                        Modifier
                            .size(60.dp)
                            .background(accent.copy(alpha = 0.18f), CircleShape)
                            .border(1.5.dp, accent.copy(alpha = 0.50f), CircleShape),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            painterResource(categoryIcon(category, movement)),
                            contentDescription = null,
                            tint = Color.White,
                            modifier = Modifier.size(28.dp)
                        )
                    }
                    Text(
                        if (isIncome) "↑ INGRESO" else "↓ GASTO",
                        color = if (isIncome) Color(0xFF2EE8B6) else Color(0xFFFF7B7B),
                        style = MaterialTheme.typography.labelMedium,
                        fontWeight = FontWeight.ExtraBold
                    )
                    FitText(
                        amountDisplay,
                        color = Color.White,
                        style = MaterialTheme.typography.headlineLarge,
                        fontWeight = FontWeight.Black
                    )
                    Text(
                        movement.description,
                        color = Color.White,
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Bold,
                        maxLines = 2,
                        overflow = TextOverflow.Ellipsis,
                        textAlign = androidx.compose.ui.text.style.TextAlign.Center
                    )
                    Text(
                        "${movement.date.take(10)} · ${category?.name ?: movement.categoryName ?: movement.type}",
                        color = Color.White.copy(alpha = 0.68f),
                        style = MaterialTheme.typography.bodySmall,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    Row(
                        horizontalArrangement = Arrangement.spacedBy(ContaSpacing.xs),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Box(
                            Modifier
                                .background(
                                    (if (movement.reviewed) Color(0xFF2EE8B6) else Color(0xFFFBBF24)).copy(alpha = 0.18f),
                                    RoundedCornerShape(50)
                                )
                                .border(
                                    0.8.dp,
                                    (if (movement.reviewed) Color(0xFF2EE8B6) else Color(0xFFFBBF24)).copy(alpha = 0.45f),
                                    RoundedCornerShape(50)
                                )
                                .padding(horizontal = 10.dp, vertical = 4.dp)
                        ) {
                            Text(
                                if (movement.reviewed) "✓ Revisado" else "⏳ Pendiente",
                                color = if (movement.reviewed) Color(0xFF2EE8B6) else Color(0xFFFBBF24),
                                style = MaterialTheme.typography.labelSmall,
                                fontWeight = FontWeight.Bold
                            )
                        }
                        if (movement.isDuplicate) {
                            Box(
                                Modifier
                                    .background(Color(0xFFFF7B7B).copy(alpha = 0.18f), RoundedCornerShape(50))
                                    .border(0.8.dp, Color(0xFFFF7B7B).copy(alpha = 0.45f), RoundedCornerShape(50))
                                    .padding(horizontal = 10.dp, vertical = 4.dp)
                            ) {
                                Text(
                                    "Duplicado",
                                    color = Color(0xFFFF7B7B),
                                    style = MaterialTheme.typography.labelSmall,
                                    fontWeight = FontWeight.Bold
                                )
                            }
                        }
                    }
                }
            }

            // Acción rápida de copiar resumen del recibo
            Row(
                Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(ContaSpacing.sm)
            ) {
                OutlinedButton(
                    onClick = {
                        haptics.performHapticFeedback(androidx.compose.ui.hapticfeedback.HapticFeedbackType.TextHandleMove)
                        val clipboard = context.getSystemService(android.content.Context.CLIPBOARD_SERVICE) as? android.content.ClipboardManager
                        val summaryText = "${movement.description} · $amountDisplay (${movement.date.take(10)})"
                        clipboard?.setPrimaryClip(android.content.ClipData.newPlainText("Movimiento ContaApp", summaryText))
                        copied = true
                    },
                    modifier = Modifier.weight(1f).heightIn(min = 44.dp),
                    shape = RoundedCornerShape(50),
                    border = androidx.compose.foundation.BorderStroke(
                        1.dp,
                        if (copied) ContaIncome.copy(alpha = 0.55f) else MaterialTheme.colorScheme.outline.copy(alpha = 0.35f)
                    )
                ) {
                    Text(
                        if (copied) "✓ Resumen copiado" else "Copiar resumen",
                        color = if (copied) ContaIncome else MaterialTheme.colorScheme.onSurface,
                        fontWeight = FontWeight.SemiBold,
                        style = MaterialTheme.typography.labelLarge
                    )
                }
            }

            QualityBadges(movement = movement, accountName = accountName, category = category, link = link)
            MovementContextCard(
                type = movement.type,
                account = accountName ?: "Cuenta no informada por la API",
                category = category?.name ?: movement.categoryName ?: "Sin categoría",
                link = link ?: "Sin vinculación detectada",
                accent = accent
            )
            if (movement.hasSplits && parts.isEmpty()) DetailLine(stringResource(R.string.commoncomponents_desglose), "Movimiento con splits")
            if (parts.isNotEmpty()) {
                Card(
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                    elevation = ContaCardDefaults.elevation(), border = ContaCardDefaults.border(),
                    shape = RoundedCornerShape(ContaRadius.lg)
                ) {
                    Column(Modifier.fillMaxWidth().padding(ContaSpacing.md), verticalArrangement = Arrangement.spacedBy(ContaSpacing.sm)) {
                        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                            Text(if (movement.parentMovementId != null) "Otras partes del desglose · ${parts.size}" else "Desglose · ${parts.size} partes", color = MaterialTheme.colorScheme.onSurface, fontWeight = FontWeight.Black)
                            Text(signedMoney(parts.sumOf { it.amount }, hidden, accountCurrency), color = MaterialTheme.colorScheme.onSurfaceVariant, fontWeight = FontWeight.Bold)
                        }
                        parts.forEach { part ->
                            val partCategory = movementCategory(part, categories)
                            Row(
                                Modifier.fillMaxWidth().clickable { onOpenMovement(part) }.padding(vertical = ContaSpacing.xs),
                                horizontalArrangement = Arrangement.spacedBy(ContaSpacing.md),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Column(Modifier.weight(1f)) {
                                    Text(part.description, fontWeight = FontWeight.SemiBold, maxLines = 1, overflow = TextOverflow.Ellipsis)
                                    Text(partCategory?.name ?: part.categoryName ?: part.type, color = MaterialTheme.colorScheme.onSurfaceVariant, style = MaterialTheme.typography.bodySmall)
                                }
                                Text(signedMoney(part.amount, hidden, accountCurrency), color = if (part.amount >= 0.0) ContaIncome else ContaExpense, fontWeight = FontWeight.Black)
                            }
                        }
                    }
                }
            }
            if (movement.isDuplicate) DetailLine(stringResource(R.string.commoncomponents_duplicado), "Marcado como posible duplicado")
            movement.notes?.let { DetailLine(stringResource(R.string.commoncomponents_notas), it) }
            Button(
                onClick = onDismiss,
                modifier = Modifier.fillMaxWidth().heightIn(min = 48.dp),
                shape = RoundedCornerShape(50)
            ) {
                Text(stringResource(R.string.commoncomponents_cerrar), fontWeight = FontWeight.Bold)
            }
        }
    }
}

@Composable
fun MovementContextCard(type: String, account: String, category: String, link: String, accent: Color) {
    Card(
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        elevation = ContaCardDefaults.elevation(), border = ContaCardDefaults.border(),
        shape = RoundedCornerShape(ContaRadius.xl)
    ) {
        Column(Modifier.fillMaxWidth().padding(ContaSpacing.md), verticalArrangement = Arrangement.spacedBy(ContaSpacing.sm)) {
            Text(stringResource(R.string.commoncomponents_contexto), color = MaterialTheme.colorScheme.onSurface, fontWeight = FontWeight.Black)
            ReceiptRow(stringResource(R.string.commoncomponents_tipo), type)
            androidx.compose.material3.HorizontalDivider(color = MaterialTheme.colorScheme.outline.copy(alpha = 0.14f))
            ReceiptRow(stringResource(R.string.commoncomponents_cuenta), account)
            androidx.compose.material3.HorizontalDivider(color = MaterialTheme.colorScheme.outline.copy(alpha = 0.14f))
            ReceiptRow(stringResource(R.string.commoncomponents_categoria), category)
            Row(
                Modifier.fillMaxWidth().background(accent.copy(alpha = 0.09f), RoundedCornerShape(ContaRadius.md)).padding(ContaSpacing.sm),
                horizontalArrangement = Arrangement.spacedBy(ContaSpacing.sm),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Icon(painterResource(R.drawable.ic_receipt), contentDescription = null, tint = accent, modifier = Modifier.size(18.dp))
                Column(Modifier.weight(1f)) {
                    Text(stringResource(R.string.commoncomponents_vinculacion), color = MaterialTheme.colorScheme.onSurfaceVariant, style = MaterialTheme.typography.labelSmall)
                    Text(link, color = MaterialTheme.colorScheme.onSurface, fontWeight = FontWeight.SemiBold, maxLines = 2, overflow = TextOverflow.Ellipsis)
                }
            }
        }
    }
}

@Composable
private fun ReceiptRow(label: String, value: String) {
    Row(
        Modifier.fillMaxWidth().padding(vertical = 2.dp),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
    ) {
        Text(label, color = MaterialTheme.colorScheme.onSurfaceVariant, style = MaterialTheme.typography.bodySmall)
        Spacer(Modifier.width(ContaSpacing.md))
        Text(
            value,
            color = MaterialTheme.colorScheme.onSurface,
            style = MaterialTheme.typography.bodyMedium,
            fontWeight = FontWeight.SemiBold,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis
        )
    }
}

@Composable
fun DetailLine(label: String, value: String) {
    Column {
        Text(label, color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.62f), style = MaterialTheme.typography.labelMedium)
        Text(value, color = MaterialTheme.colorScheme.onSurface, fontWeight = FontWeight.Medium)
    }
}

@Composable
fun ProgressBar(progress: Double, color: Color) {
    val animatedProgress by androidx.compose.animation.core.animateFloatAsState(
        targetValue = progress.coerceIn(0.0, 1.0).toFloat(),
        animationSpec = androidx.compose.animation.core.tween(durationMillis = 420),
        label = "progress-fill"
    )
    Box(
        Modifier
            .fillMaxWidth()
            .height(9.dp)
            .background(MaterialTheme.colorScheme.outline.copy(alpha = 0.24f), RoundedCornerShape(50))
    ) {
        Box(
            Modifier
                .fillMaxWidth(animatedProgress)
                .height(9.dp)
                .background(
                    Brush.horizontalGradient(listOf(color, color.copy(alpha = 0.78f))),
                    RoundedCornerShape(50)
                )
        )
    }
}

@Composable
fun SectionTitle(text: String) {
    Row(
        modifier = Modifier.padding(top = ContaSpacing.xs),
        horizontalArrangement = Arrangement.spacedBy(ContaSpacing.xs),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Box(
            Modifier
                .size(6.dp)
                .background(MaterialTheme.colorScheme.primary, RoundedCornerShape(50))
        )
        Text(
            text,
            style = MaterialTheme.typography.titleSmall,
            fontWeight = FontWeight.Bold,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )
    }
}

@DrawableRes
fun movementIcon(movement: Movement): Int {
    val text = "${movement.description} ${movement.categoryName.orEmpty()} ${movement.type}".lowercase()
    return when {
        movement.amount > 0 -> R.drawable.ic_bank
        "seguro" in text || "alarma" in text -> R.drawable.ic_shield
        "hipoteca" in text || "prestamo" in text || "pres." in text -> R.drawable.ic_home
        "visa" in text || "payment" in text || "tarjeta" in text -> R.drawable.ic_credit_card
        else -> R.drawable.ic_receipt
    }
}

@DrawableRes
fun categoryIcon(category: CategoryOption?, movement: Movement): Int {
    val icon = category?.icon.orEmpty().lowercase()
    val name = "${category?.name.orEmpty()} ${movement.description}".lowercase()
    val categoryName = (category?.name ?: movement.categoryName).orEmpty().lowercase()
    return when {
        listOf("restaur", "comida", "cafe", "café", "bar", "menu").any { it in categoryName } -> R.drawable.ic_cat_restaurant
        listOf("supermercado", "aliment", "compra").any { it in categoryName } -> R.drawable.ic_cat_cart
        listOf("gasolina", "gasoil", "combustible").any { it in categoryName } -> R.drawable.ic_cat_fuel
        listOf("transporte", "vehiculo", "vehículo", "coche", "parking", "peaje", "taxi").any { it in categoryName } -> R.drawable.ic_cat_car
        listOf("salud", "farmacia", "medic", "sanidad").any { it in categoryName } -> R.drawable.ic_cat_health
        listOf("ocio", "cine", "viaje", "vacacion", "deporte").any { it in categoryName } -> R.drawable.ic_cat_leisure
        listOf("traspaso", "transferencia", "bizum").any { it in categoryName } -> R.drawable.ic_cat_transfer
        listOf("suscrip", "recurrente").any { it in categoryName } -> R.drawable.ic_cat_repeat
        listOf("nomina", "nómina", "salario", "sueldo", "ingreso").any { it in categoryName } -> R.drawable.ic_cat_work
        "🏠" in icon || "home" in icon || "house" in icon || "apartment" in icon || "hipoteca" in name || "hogar" in name || "comunidad" in name || "alquiler" in name -> R.drawable.ic_home
        "🏦" in icon || "bank" in icon || "account_balance" in icon || "impuesto" in name || "banco" in name || "interes" in name || "interés" in name -> R.drawable.ic_bank
        "🛡" in icon || "shield" in icon || "seguro" in name || "alarma" in name || "security" in icon || "proteccion" in name -> R.drawable.ic_shield
        "💳" in icon || "card" in icon || "credit" in icon || "visa" in name || "tarjeta" in name || "payment" in name || "pago" in name -> R.drawable.ic_credit_card
        "chart" in icon || "analytics" in icon || "graf" in name || "inversion" in name -> R.drawable.ic_chart
        "settings" in icon || "gear" in icon || "servicio" in name || "suministro" in name -> R.drawable.ic_settings
        else -> movementIcon(movement)
    }
}

fun categoryColor(category: CategoryOption?, fallback: Color): Color {
    val raw = category?.color?.trim() ?: return fallback
    return runCatching {
        Color(android.graphics.Color.parseColor(if (raw.startsWith("#")) raw else "#$raw"))
    }.getOrDefault(fallback)
}

fun movementAccountName(movement: Movement, accounts: List<BankAccountBalance>): String? {
    return movement.accountName?.takeIf { it.isNotBlank() && it != "Cuenta desconocida" }
        ?: accounts.firstOrNull { it.id == movement.accountId }?.let { account ->
            listOf(account.bankName, account.accountName).filter { it.isNotBlank() }.joinToString(" · ")
        }
}

fun movementCategory(movement: Movement, categories: List<CategoryOption>): CategoryOption? {
    return categories.firstOrNull { it.id == movement.categoryId }
        ?: categories.firstOrNull { it.name.equals(movement.categoryName, ignoreCase = true) }
}

fun movementLinkLabel(
    movement: Movement,
    debts: List<DebtDetail> = emptyList(),
    insurances: List<InsurancePolicy> = emptyList()
): String? {
    val debt = debts.firstOrNull { it.id == movement.loanId || it.id == movement.financingId }
    val insurance = insurances.firstOrNull { it.id == movement.insuranceId }
    return when {
        movement.loanId != null -> "Prestamo · ${debt?.let { "${it.name} (${it.entity})" } ?: movement.loanId}"
        movement.financingId != null -> "Financiacion · ${debt?.let { "${it.name} (${it.entity})" } ?: movement.financingId}"
        movement.propertyId != null -> "Propiedad · ${movement.propertyId}"
        movement.insuranceId != null -> "Seguro · ${insurance?.name ?: movement.insuranceId}"
        movement.parentMovementId != null || movement.hasSplits -> if (movement.parentMovementId != null) "Desglose · parte de un movimiento dividido" else "Desglose · movimiento dividido"
        movement.isDuplicate -> "Duplicado · posible movimiento repetido"
        else -> null
    }
}

fun Movement.hasBusinessLink(): Boolean {
    return loanId != null ||
        financingId != null ||
        propertyId != null ||
        insuranceId != null ||
        parentMovementId != null ||
        hasSplits
}

fun List<DebtDetail>.visibleDebtDetails(): List<DebtDetail> {
    return filter { debt ->
        debt.pendingAmount > 0.0 &&
            debt.status.lowercase() !in setOf("paid", "cancelled", "canceled", "closed", "expired", "inactive")
    }
}

fun DebtDetail.isDebtAlert(): Boolean {
    return status.equals("overdue", true) || status.equals("warning", true)
}

fun List<InsurancePolicy>.visibleInsurancePolicies(): List<InsurancePolicy> {
    return filter { policy ->
        val status = policy.status.orEmpty().lowercase()
        // Las de fecha pasada se muestran (como "Vencido"): son las que mas atencion necesitan.
        status !in setOf("expired", "cancelled", "canceled", "inactive")
    }
}

@Composable
fun PremiumPeriodSelector(
    selected: QuickRange,
    onSelected: (QuickRange) -> Unit,
    modifier: Modifier = Modifier,
    title: String = "Periodo",
    detail: String = "Vista financiera"
) {
    var open by remember { mutableStateOf(false) }
    val dates = selected.toDates()
    val haptic = androidx.compose.ui.platform.LocalHapticFeedback.current
    Card(
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        elevation = ContaCardDefaults.elevation(),
        border = ContaCardDefaults.border(),
        shape = RoundedCornerShape(50),
        modifier = modifier
            .fillMaxWidth()
            .semantics { contentDescription = "Selector de periodo ${selected.homeLabel()}" }
            .clickable {
                haptic.performHapticFeedback(androidx.compose.ui.hapticfeedback.HapticFeedbackType.TextHandleMove)
                open = true
            }
    ) {
        Row(
            Modifier
                .fillMaxWidth()
                .padding(horizontal = ContaSpacing.md, vertical = 10.dp),
            horizontalArrangement = Arrangement.spacedBy(ContaSpacing.sm),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Box(
                Modifier
                    .size(32.dp)
                    .background(MaterialTheme.colorScheme.primary.copy(alpha = 0.14f), CircleShape),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    painterResource(R.drawable.ic_calendar),
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.primary,
                    modifier = Modifier.size(16.dp)
                )
            }
            Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(1.dp)) {
                Text(
                    selected.homeLabel(),
                    color = MaterialTheme.colorScheme.onSurface,
                    style = MaterialTheme.typography.labelLarge,
                    fontWeight = FontWeight.Bold,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                Text(
                    dates?.let { "${it.first} → ${it.second}" } ?: detail,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    style = MaterialTheme.typography.labelSmall,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
            StatusChip(stringResource(R.string.commoncomponents_cambiar) + " ▾", MaterialTheme.colorScheme.primary)
        }
    }

    if (open) {
        ModalBottomSheet(onDismissRequest = { open = false }) {
            PeriodSelectorSheet(
                selected = selected,
                onSelected = {
                    onSelected(it)
                    open = false
                },
                onDismiss = { open = false }
            )
        }
    }
}

@Composable
fun PeriodSelectorSheet(
    selected: QuickRange,
    onSelected: (QuickRange) -> Unit,
    onDismiss: () -> Unit
) {
    Column(
        Modifier
            .fillMaxWidth()
            .padding(horizontal = ContaSpacing.lg, vertical = ContaSpacing.sm),
        verticalArrangement = Arrangement.spacedBy(ContaSpacing.sm)
    ) {
        SectionHeader(stringResource(R.string.commoncomponents_seleccionar_periodo), "afecta a KPIs, graficas y listados")
        premiumPeriodOptions().forEach { option ->
            PeriodOptionRow(
                option = option,
                selected = selected == option,
                onClick = { onSelected(option) }
            )
        }
        WalletActionButton(stringResource(R.string.commoncomponents_cerrar), onDismiss, Modifier.fillMaxWidth().padding(top = ContaSpacing.xs, bottom = ContaSpacing.lg))
    }
}

@Composable
fun PeriodOptionRow(option: QuickRange, selected: Boolean, onClick: () -> Unit) {
    val dates = option.toDates()
    val accent = if (selected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant
    Card(
        colors = CardDefaults.cardColors(
            containerColor = if (selected) MaterialTheme.colorScheme.primary.copy(alpha = 0.12f) else MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.52f)
        ),
        elevation = CardDefaults.cardElevation(defaultElevation = 0.dp),
        shape = RoundedCornerShape(ContaRadius.lg),
        modifier = Modifier.fillMaxWidth().clickable(onClick = onClick)
    ) {
        Row(
            Modifier.fillMaxWidth().padding(ContaSpacing.md),
            horizontalArrangement = Arrangement.spacedBy(ContaSpacing.md),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Box(
                Modifier.size(38.dp).background(accent.copy(alpha = 0.12f), RoundedCornerShape(ContaRadius.md)),
                contentAlignment = Alignment.Center
            ) {
                Icon(painterResource(R.drawable.ic_credit_card), contentDescription = null, tint = accent, modifier = Modifier.size(19.dp))
            }
            Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                Text(option.homeLabel(), color = MaterialTheme.colorScheme.onSurface, fontWeight = FontWeight.Bold)
                Text(
                    dates?.let { "${it.first} - ${it.second}" } ?: "Sin limite de fechas",
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    style = MaterialTheme.typography.bodySmall
                )
            }
            if (selected) StatusChip(stringResource(R.string.commoncomponents_activo), MaterialTheme.colorScheme.primary)
        }
    }
}

fun premiumPeriodOptions(): List<QuickRange> = listOf(
    QuickRange.ThisMonth,
    QuickRange.LastMonth,
    QuickRange.ThisQuarter,
    QuickRange.ThisYear,
    QuickRange.LastYear,
    QuickRange.Last30Days,
    QuickRange.All
)

@Composable
fun PremiumPeriodChip(text: String, selected: Boolean, onClick: () -> Unit) {
    val bg = if (selected) MaterialTheme.colorScheme.primary.copy(alpha = 0.16f) else MaterialTheme.colorScheme.surface
    val border = if (selected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.outline.copy(alpha = 0.55f)
    Box(
        modifier = Modifier
            .background(bg, RoundedCornerShape(50))
            .border(1.dp, border, RoundedCornerShape(50))
            .clickable(onClick = onClick)
            .padding(horizontal = ContaSpacing.md, vertical = ContaSpacing.sm)
    ) {
        Text(
            text,
            color = if (selected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant,
            style = MaterialTheme.typography.labelMedium,
            fontWeight = if (selected) FontWeight.Black else FontWeight.SemiBold,
            maxLines = 1
        )
    }
}

@Composable
fun FilterButton(text: String, selected: Boolean, onClick: () -> Unit) {
    val haptic = androidx.compose.ui.platform.LocalHapticFeedback.current
    val container by androidx.compose.animation.animateColorAsState(
        targetValue = if (selected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.surface,
        animationSpec = androidx.compose.animation.core.tween(180),
        label = "filter-bg"
    )
    val content by androidx.compose.animation.animateColorAsState(
        targetValue = if (selected) MaterialTheme.colorScheme.onPrimary else MaterialTheme.colorScheme.onSurfaceVariant,
        animationSpec = androidx.compose.animation.core.tween(180),
        label = "filter-fg"
    )
    val borderColor by androidx.compose.animation.animateColorAsState(
        targetValue = if (selected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.outline.copy(alpha = 0.55f),
        animationSpec = androidx.compose.animation.core.tween(180),
        label = "filter-border"
    )
    OutlinedButton(
        onClick = {
            haptic.performHapticFeedback(androidx.compose.ui.hapticfeedback.HapticFeedbackType.TextHandleMove)
            onClick()
        },
        shape = RoundedCornerShape(50),
        border = androidx.compose.foundation.BorderStroke(1.dp, borderColor),
        colors = ButtonDefaults.outlinedButtonColors(containerColor = container, contentColor = content),
        contentPadding = PaddingValues(horizontal = ContaSpacing.md, vertical = ContaSpacing.sm)
    ) {
        Text(
            text,
            style = MaterialTheme.typography.labelMedium,
            fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium,
            maxLines = 1
        )
    }
}

@Composable
fun StatusChip(text: String, color: Color, modifier: Modifier = Modifier) {
    Box(
        modifier
            .background(color.copy(alpha = 0.13f), RoundedCornerShape(50))
            .border(0.8.dp, color.copy(alpha = 0.30f), RoundedCornerShape(50))
            .padding(horizontal = 10.dp, vertical = 4.dp),
        contentAlignment = Alignment.Center
    ) {
        Text(text, color = color, style = MaterialTheme.typography.labelSmall, fontWeight = FontWeight.Bold, maxLines = 1, overflow = TextOverflow.Ellipsis)
    }
}

@Composable
fun QualityBadges(
    movement: Movement,
    accountName: String?,
    category: CategoryOption?,
    link: String?,
    modifier: Modifier = Modifier
) {
    Row(modifier, horizontalArrangement = Arrangement.spacedBy(ContaSpacing.xs), verticalAlignment = Alignment.CenterVertically) {
        if (accountName.isNullOrBlank()) StatusChip(stringResource(R.string.commoncomponents_sin_cuenta), ContaWarning)
        if (category == null && movement.categoryName.isNullOrBlank()) StatusChip(stringResource(R.string.commoncomponents_sin_categoria), ContaWarning)
        if (!movement.reviewed) StatusChip(stringResource(R.string.commoncomponents_pendiente), ContaWarning)
        if (link != null) StatusChip(stringResource(R.string.commoncomponents_vinculado), ExecutiveBlue)
        if (movement.isDuplicate) StatusChip(stringResource(R.string.commoncomponents_duplicado), ContaDanger)
    }
}

@Composable
fun AttentionCard(title: String, value: String, detail: String, color: Color, modifier: Modifier = Modifier, onClick: (() -> Unit)? = null) {
    val compactValue = value.length <= 3 && !value.contains(" ")
    Card(
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        elevation = ContaCardDefaults.elevation(), border = ContaCardDefaults.border(),
        shape = RoundedCornerShape(ContaRadius.lg),
        modifier = modifier
            .fillMaxWidth()
            .let { base ->
                if (onClick == null) base
                else base.clip(RoundedCornerShape(ContaRadius.lg)).clickable(onClickLabel = "Abrir $title", onClick = onClick)
            }
    ) {
        Row(
            Modifier.fillMaxWidth().padding(horizontal = ContaSpacing.md, vertical = ContaSpacing.md),
            horizontalArrangement = Arrangement.spacedBy(ContaSpacing.md),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Box(
                Modifier
                    .width(4.dp)
                    .height(38.dp)
                    .background(color, RoundedCornerShape(50))
            )
            Box(
                Modifier
                    .height(42.dp)
                    .widthIn(min = if (compactValue) 42.dp else 82.dp, max = 116.dp)
                    .background(color.copy(alpha = 0.12f), RoundedCornerShape(ContaRadius.md))
                    .border(0.8.dp, color.copy(alpha = 0.28f), RoundedCornerShape(ContaRadius.md))
                    .padding(horizontal = ContaSpacing.sm),
                contentAlignment = Alignment.Center
            ) {
                Text(
                    value,
                    color = color,
                    fontWeight = FontWeight.Black,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    style = MaterialTheme.typography.titleMedium
                )
            }
            Column(Modifier.weight(1f)) {
                Text(title, color = MaterialTheme.colorScheme.onSurface, fontWeight = FontWeight.SemiBold, maxLines = 2, overflow = TextOverflow.Ellipsis)
                Text(detail, color = MaterialTheme.colorScheme.onSurfaceVariant, style = MaterialTheme.typography.bodySmall)
            }
            if (onClick != null) {
                Text(
                    "›",
                    color = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.65f),
                    style = MaterialTheme.typography.titleLarge,
                    fontWeight = FontWeight.Bold
                )
            }
        }
    }
}

@OptIn(androidx.compose.foundation.layout.ExperimentalLayoutApi::class)
@Composable
fun SectionHeader(title: String, detail: String? = null) {
    // FlowRow: con la fuente muy grande el detalle pasa a la línea siguiente en vez de pisar el título.
    FlowRow(
        Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalArrangement = Arrangement.spacedBy(ContaSpacing.xs)
    ) {
        Row(
            horizontalArrangement = Arrangement.spacedBy(ContaSpacing.sm),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Box(
                Modifier
                    .width(4.dp)
                    .height(18.dp)
                    .background(
                        Brush.verticalGradient(listOf(MaterialTheme.colorScheme.primary, MaterialTheme.colorScheme.secondary)),
                        RoundedCornerShape(50)
                    )
            )
            Text(title, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Black, color = MaterialTheme.colorScheme.onBackground)
        }
        if (!detail.isNullOrBlank()) {
            Text(
                detail,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                style = MaterialTheme.typography.labelMedium,
                fontWeight = FontWeight.SemiBold,
                modifier = Modifier
                    .background(MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.62f), RoundedCornerShape(50))
                    .border(0.7.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.24f), RoundedCornerShape(50))
                    .padding(horizontal = 10.dp, vertical = 3.dp)
            )
        }
    }
}

/** Limita la escala de fuente en barras de altura fija (superior e inferior), como recomienda Material; el contenido de las pantallas sigue la escala completa. */
@Composable
fun WithCappedFontScale(maxScale: Float = 1.3f, content: @Composable () -> Unit) {
    val density = androidx.compose.ui.platform.LocalDensity.current
    androidx.compose.runtime.CompositionLocalProvider(
        androidx.compose.ui.platform.LocalDensity provides androidx.compose.ui.unit.Density(density.density, density.fontScale.coerceAtMost(maxScale)),
        content = content
    )
}

@Composable
fun WalletActionButton(text: String, onClick: () -> Unit, modifier: Modifier = Modifier, danger: Boolean = false) {
    val accent = if (danger) ContaDanger else MaterialTheme.colorScheme.primary
    OutlinedButton(
        onClick = onClick,
        shape = RoundedCornerShape(50),
        border = androidx.compose.foundation.BorderStroke(1.dp, accent.copy(alpha = 0.45f)),
        colors = ButtonDefaults.outlinedButtonColors(
            containerColor = accent.copy(alpha = 0.08f),
            contentColor = accent
        ),
        modifier = modifier,
        contentPadding = PaddingValues(horizontal = ContaSpacing.md, vertical = ContaSpacing.sm)
    ) {
        Text(
            text,
            color = accent,
            style = MaterialTheme.typography.labelLarge,
            fontWeight = FontWeight.SemiBold,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis
        )
    }
}

@Composable
fun ExecutiveKpiCard(
    title: String,
    value: String,
    detail: String,
    @DrawableRes iconRes: Int,
    color: Color,
    modifier: Modifier = Modifier,
    sparkValues: List<Double> = emptyList()
) {
    val surface = MaterialTheme.colorScheme.surface
    val onSurface = MaterialTheme.colorScheme.onSurface
    Card(
        colors = CardDefaults.cardColors(containerColor = surface),
        elevation = ContaCardDefaults.elevation(),
        border = ContaCardDefaults.accentBorder(color),
        shape = RoundedCornerShape(ContaRadius.xl),
        modifier = modifier
    ) {
        Row(
            Modifier.fillMaxWidth().padding(ContaSpacing.md),
            horizontalArrangement = Arrangement.spacedBy(ContaSpacing.md),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Box(
                Modifier
                    .size(44.dp)
                    .background(
                        Brush.linearGradient(listOf(color.copy(alpha = 0.22f), color.copy(alpha = 0.08f))),
                        CircleShape
                    )
                    .border(1.dp, color.copy(alpha = 0.36f), CircleShape),
                contentAlignment = Alignment.Center
            ) {
                Icon(painterResource(iconRes), contentDescription = null, tint = color, modifier = Modifier.size(21.dp))
            }
            Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                Text(title, color = MaterialTheme.colorScheme.onSurfaceVariant, style = MaterialTheme.typography.labelMedium, maxLines = 1, overflow = TextOverflow.Ellipsis)
                FitText(value, color = onSurface, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Black)
                Text(detail, color = color, style = MaterialTheme.typography.labelSmall, fontWeight = FontWeight.SemiBold, maxLines = 1, overflow = TextOverflow.Ellipsis)
            }
            if (sparkValues.isNotEmpty()) {
                MiniSparkline(sparkValues, color, Modifier.size(width = 58.dp, height = 34.dp))
            }
        }
    }
}

@Composable
fun MiniSparkline(values: List<Double>, color: Color, modifier: Modifier = Modifier) {
    Canvas(modifier) {
        if (values.size < 2) return@Canvas
        val min = values.minOrNull() ?: 0.0
        val max = values.maxOrNull() ?: 1.0
        val range = (max - min).takeIf { it > 0.0 } ?: 1.0
        val padY = 4.dp.toPx()
        val usableH = (size.height - padY * 2f).coerceAtLeast(1f)
        val step = size.width / (values.size - 1)
        val pts = values.mapIndexed { idx, v ->
            androidx.compose.ui.geometry.Offset(
                x = step * idx,
                y = padY + usableH - (((v - min) / range).toFloat() * usableH)
            )
        }
        val linePath = androidx.compose.ui.graphics.Path().apply {
            moveTo(pts.first().x, pts.first().y)
            for (i in 0 until pts.lastIndex) {
                val p0 = pts[i]
                val p1 = pts[i + 1]
                val midX = (p0.x + p1.x) / 2f
                cubicTo(midX, p0.y, midX, p1.y, p1.x, p1.y)
            }
        }
        val fillPath = androidx.compose.ui.graphics.Path().apply {
            addPath(linePath)
            lineTo(pts.last().x, size.height)
            lineTo(pts.first().x, size.height)
            close()
        }
        drawPath(
            path = fillPath,
            brush = Brush.verticalGradient(listOf(color.copy(alpha = 0.28f), Color.Transparent))
        )
        drawPath(
            path = linePath,
            color = color,
            style = Stroke(width = 2.4.dp.toPx(), cap = StrokeCap.Round)
        )
        drawCircle(color = color, radius = 3.2.dp.toPx(), center = pts.last())
    }
}

@Composable
fun ExecutiveProgressCard(
    title: String,
    value: String,
    detail: String,
    progress: Double,
    color: Color,
    modifier: Modifier = Modifier
) {
    Card(
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        elevation = ContaCardDefaults.elevation(), border = ContaCardDefaults.border(),
        shape = RoundedCornerShape(ContaRadius.xl),
        modifier = modifier.fillMaxWidth()
    ) {
        Column(Modifier.padding(ContaSpacing.lg), verticalArrangement = Arrangement.spacedBy(ContaSpacing.sm)) {
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                Column(Modifier.weight(1f)) {
                    Text(title, color = MaterialTheme.colorScheme.onSurface, fontWeight = FontWeight.Bold)
                    Text(detail, color = MaterialTheme.colorScheme.onSurfaceVariant, style = MaterialTheme.typography.bodySmall)
                }
                Text(value, color = color, fontWeight = FontWeight.Black, style = MaterialTheme.typography.titleLarge)
            }
            ProgressBar(progress = progress, color = color)
        }
    }
}

@Composable
fun FinancialLineChart(
    title: String,
    subtitle: String,
    values: List<Double>,
    color: Color,
    labels: List<String> = emptyList(),
    xAxisLabel: String = "Periodo",
    yAxisLabel: String = "Importe",
    hidden: Boolean = false,
    modifier: Modifier = Modifier
) {
    val surface = MaterialTheme.colorScheme.surface
    val grid = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.12f)
    val cleanValues = values.map { if (it.isFinite()) it else 0.0 }
    val minValue = cleanValues.minOrNull() ?: 0.0
    val maxValue = cleanValues.maxOrNull() ?: 0.0
    val midValue = (minValue + maxValue) / 2.0
    var selectedIdx by remember(cleanValues) { mutableStateOf(cleanValues.lastIndex.coerceAtLeast(0)) }
    val deltaPct = if (cleanValues.size >= 2 && kotlin.math.abs(cleanValues.first()) > 0.01) {
        ((cleanValues.last() - cleanValues.first()) / kotlin.math.abs(cleanValues.first())) * 100.0
    } else null

    Card(
        colors = CardDefaults.cardColors(containerColor = surface),
        elevation = ContaCardDefaults.elevation(),
        border = ContaCardDefaults.accentBorder(color),
        shape = RoundedCornerShape(22.dp),
        modifier = modifier.fillMaxWidth()
    ) {
        Column(Modifier.padding(ContaSpacing.lg), verticalArrangement = Arrangement.spacedBy(ContaSpacing.md)) {
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                Column(Modifier.weight(1f)) {
                    SectionHeader(title, subtitle)
                }
                deltaPct?.let { pct ->
                    val sign = if (pct >= 0.0) "+" else ""
                    StatusChip(
                        "$sign${String.format(java.util.Locale("es", "ES"), "%.1f", pct)}%",
                        if (pct >= 0.0) ContaIncome else ContaDanger
                    )
                }
            }
            if (cleanValues.isNotEmpty()) {
                val safeIdx = selectedIdx.coerceIn(0, cleanValues.lastIndex)
                Row(
                    Modifier
                        .fillMaxWidth()
                        .background(color.copy(alpha = 0.10f), RoundedCornerShape(ContaRadius.md))
                        .padding(horizontal = ContaSpacing.md, vertical = ContaSpacing.sm),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        labels.getOrNull(safeIdx)?.takeIf { it.isNotBlank() } ?: "Punto ${safeIdx + 1}",
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        style = MaterialTheme.typography.labelMedium,
                        fontWeight = FontWeight.SemiBold
                    )
                    Text(
                        money(cleanValues[safeIdx], hidden),
                        color = color,
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Black
                    )
                }
            }
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(ContaSpacing.sm)) {
                Column(
                    Modifier.height(168.dp),
                    verticalArrangement = Arrangement.SpaceBetween,
                    horizontalAlignment = Alignment.End
                ) {
                    Text(axisMoney(maxValue, hidden), color = MaterialTheme.colorScheme.onSurfaceVariant, style = MaterialTheme.typography.labelSmall)
                    Text(axisMoney(midValue, hidden), color = MaterialTheme.colorScheme.onSurfaceVariant, style = MaterialTheme.typography.labelSmall)
                    Text(axisMoney(minValue, hidden), color = MaterialTheme.colorScheme.onSurfaceVariant, style = MaterialTheme.typography.labelSmall)
                }
                Canvas(
                    Modifier
                        .weight(1f)
                        .height(168.dp)
                        .clickable {
                            if (cleanValues.size >= 2) {
                                selectedIdx = (selectedIdx + 1) % cleanValues.size
                            }
                        }
                ) {
                    val dash = androidx.compose.ui.graphics.PathEffect.dashPathEffect(floatArrayOf(10f, 10f), 0f)
                    repeat(4) { line ->
                        val y = size.height * (line + 1) / 5f
                        drawLine(
                            color = grid,
                            start = androidx.compose.ui.geometry.Offset(0f, y),
                            end = androidx.compose.ui.geometry.Offset(size.width, y),
                            strokeWidth = 1.dp.toPx(),
                            pathEffect = dash
                        )
                    }
                    if (cleanValues.size >= 2) {
                        val min = cleanValues.minOrNull() ?: 0.0
                        val max = cleanValues.maxOrNull() ?: 1.0
                        val range = (max - min).takeIf { it > 0.0 } ?: 1.0
                        val padY = 12.dp.toPx()
                        val usableH = (size.height - padY * 2f).coerceAtLeast(1f)
                        val step = size.width / (cleanValues.size - 1)
                        val pts = cleanValues.mapIndexed { idx, v ->
                            androidx.compose.ui.geometry.Offset(
                                x = step * idx,
                                y = padY + usableH - (((v - min) / range).toFloat() * usableH)
                            )
                        }
                        val linePath = androidx.compose.ui.graphics.Path().apply {
                            moveTo(pts.first().x, pts.first().y)
                            for (i in 0 until pts.lastIndex) {
                                val p0 = pts[i]
                                val p1 = pts[i + 1]
                                val midX = (p0.x + p1.x) / 2f
                                cubicTo(midX, p0.y, midX, p1.y, p1.x, p1.y)
                            }
                        }
                        val fillPath = androidx.compose.ui.graphics.Path().apply {
                            addPath(linePath)
                            lineTo(pts.last().x, size.height)
                            lineTo(pts.first().x, size.height)
                            close()
                        }
                        drawPath(
                            path = fillPath,
                            brush = Brush.verticalGradient(listOf(color.copy(alpha = 0.34f), Color.Transparent))
                        )
                        drawPath(
                            path = linePath,
                            color = color,
                            style = Stroke(width = 3.2.dp.toPx(), cap = StrokeCap.Round)
                        )
                        val safeIdx = selectedIdx.coerceIn(0, pts.lastIndex)
                        val pt = pts[safeIdx]
                        drawLine(
                            color = color.copy(alpha = 0.45f),
                            start = androidx.compose.ui.geometry.Offset(pt.x, 0f),
                            end = androidx.compose.ui.geometry.Offset(pt.x, size.height),
                            strokeWidth = 1.2.dp.toPx(),
                            pathEffect = dash
                        )
                        drawCircle(color = color.copy(alpha = 0.24f), radius = 11.dp.toPx(), center = pt)
                        drawCircle(color = color, radius = 5.dp.toPx(), center = pt)
                        drawCircle(color = Color.White, radius = 2.2.dp.toPx(), center = pt)
                    }
                }
            }
            if (labels.isNotEmpty()) {
                val first = labels.firstOrNull().orEmpty()
                val middle = labels.getOrNull(labels.size / 2).orEmpty()
                val last = labels.lastOrNull().orEmpty()
                Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                    Text(first, color = MaterialTheme.colorScheme.onSurfaceVariant, style = MaterialTheme.typography.labelSmall, maxLines = 1)
                    if (middle != first && middle != last) {
                        Text(middle, color = MaterialTheme.colorScheme.onSurfaceVariant, style = MaterialTheme.typography.labelSmall, maxLines = 1)
                    }
                    Text(last, color = MaterialTheme.colorScheme.onSurfaceVariant, style = MaterialTheme.typography.labelSmall, maxLines = 1)
                }
            }
        }
    }
}

private fun axisMoney(value: Double, hidden: Boolean): String {
    if (hidden) return "•••• €"
    val abs = kotlin.math.abs(value)
    val scaled = when {
        abs >= 1_000_000.0 -> value / 1_000_000.0
        abs >= 1_000.0 -> value / 1_000.0
        else -> value
    }
    val suffix = when {
        abs >= 1_000_000.0 -> "M"
        abs >= 1_000.0 -> "K"
        else -> ""
    }
    return String.format(java.util.Locale("es", "ES"), "%.1f%s €", scaled, suffix)
}

/** Filtro activo mostrado como chip; `onRemove` lo quita sin abrir la hoja de filtros. */
data class ActiveFilter(val label: String, val onRemove: () -> Unit)

@OptIn(androidx.compose.foundation.layout.ExperimentalLayoutApi::class, androidx.compose.material3.ExperimentalMaterial3Api::class)
@Composable
fun ActiveFilterBar(
    filters: List<ActiveFilter>,
    onOpenFilters: () -> Unit,
    onClearAll: () -> Unit,
    modifier: Modifier = Modifier
) {
    Card(
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        elevation = ContaCardDefaults.elevation(),
        border = ContaCardDefaults.border(),
        shape = RoundedCornerShape(ContaRadius.xl),
        modifier = modifier.fillMaxWidth()
    ) {
        Column(Modifier.fillMaxWidth().padding(horizontal = ContaSpacing.md, vertical = 10.dp), verticalArrangement = Arrangement.spacedBy(ContaSpacing.xs)) {
            Row(
                Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(ContaSpacing.sm),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Box(
                    Modifier.size(34.dp).background(MaterialTheme.colorScheme.primary.copy(alpha = 0.14f), CircleShape),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(painterResource(R.drawable.ic_settings), contentDescription = null, tint = MaterialTheme.colorScheme.primary, modifier = Modifier.size(17.dp))
                }
                Column(Modifier.weight(1f)) {
                    Text(
                        if (filters.isEmpty()) "Sin filtros activos" else if (filters.size == 1) "1 filtro activo" else "${filters.size} filtros activos",
                        color = MaterialTheme.colorScheme.onSurface,
                        style = MaterialTheme.typography.labelLarge,
                        fontWeight = FontWeight.Bold
                    )
                }
                Button(
                    onClick = onOpenFilters,
                    shape = RoundedCornerShape(50),
                    colors = ButtonDefaults.buttonColors(containerColor = MaterialTheme.colorScheme.primary),
                    contentPadding = PaddingValues(horizontal = ContaSpacing.md, vertical = 6.dp)
                ) {
                    Text(
                        if (filters.isEmpty()) "Filtrar" else "Filtrar · ${filters.size}",
                        color = MaterialTheme.colorScheme.onPrimary,
                        style = MaterialTheme.typography.labelMedium,
                        fontWeight = FontWeight.Bold
                    )
                }
            }
            if (filters.isNotEmpty()) {
                FlowRow(
                    horizontalArrangement = Arrangement.spacedBy(ContaSpacing.xs),
                    verticalArrangement = Arrangement.spacedBy(ContaSpacing.xs),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    filters.forEach { filter ->
                        InputChip(
                            selected = true,
                            onClick = filter.onRemove,
                            shape = RoundedCornerShape(50),
                            label = { Text(filter.label, style = MaterialTheme.typography.labelSmall, maxLines = 1, overflow = TextOverflow.Ellipsis) },
                            trailingIcon = {
                                Icon(Icons.Default.Close, contentDescription = "Quitar filtro ${filter.label}", modifier = Modifier.size(15.dp))
                            }
                        )
                    }
                    TextButton(onClick = onClearAll) { Text("Limpiar todo", style = MaterialTheme.typography.labelMedium) }
                }
            }
        }
    }
}

@Composable
fun FilterPanel(content: @Composable () -> Unit) {
    Card(
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        elevation = ContaCardDefaults.elevation(), border = ContaCardDefaults.border(),
        shape = RoundedCornerShape(ContaRadius.xl),
        modifier = Modifier.fillMaxWidth()
    ) {
        Column(Modifier.padding(ContaSpacing.md), verticalArrangement = Arrangement.spacedBy(ContaSpacing.sm)) {
            content()
        }
    }
}

@Composable
fun InlineLoading(text: String) {
    Row(
        Modifier
            .fillMaxWidth()
            .background(MaterialTheme.colorScheme.surface, RoundedCornerShape(ContaRadius.md))
            .padding(ContaSpacing.md),
        horizontalArrangement = Arrangement.spacedBy(ContaSpacing.sm),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Column(verticalArrangement = Arrangement.spacedBy(ContaSpacing.sm), modifier = Modifier.fillMaxWidth()) {
            Text(text, color = MaterialTheme.colorScheme.onSurfaceVariant, style = MaterialTheme.typography.bodySmall)
            ThinProgressBar()
        }
    }
}

enum class SyncPhase { Idle, Syncing, Done }

/** Atenúa el contenido y le pasa el brillo mientras se sincroniza. */
@Composable
fun Modifier.syncingDim(active: Boolean): Modifier =
    if (active) this.alpha(0.55f).shimmer() else this

/** Fase visible de la sincronización: muestra al menos 750 ms y confirma brevemente 950 ms. */
@Composable
fun rememberSyncPhase(loading: Boolean): SyncPhase {
    var phase by remember { mutableStateOf(SyncPhase.Idle) }
    var startedAt by remember { mutableStateOf(0L) }
    LaunchedEffect(loading) {
        if (loading) {
            startedAt = System.currentTimeMillis()
            phase = SyncPhase.Syncing
        } else if (phase == SyncPhase.Syncing) {
            kotlinx.coroutines.delay((750L - (System.currentTimeMillis() - startedAt)).coerceAtLeast(0L))
            phase = SyncPhase.Done
            kotlinx.coroutines.delay(950L)
            phase = SyncPhase.Idle
        }
    }
    return phase
}

/** Píldora flotante minimalista estilo Dynamic Island: icono giratorio suave al sincronizar y check esmeralda al finalizar. */
@Composable
fun SyncCapsule(phase: SyncPhase, modifier: Modifier = Modifier) {
    val rotation by rememberInfiniteTransition(label = "sync-spin").animateFloat(
        initialValue = 0f,
        targetValue = 360f,
        animationSpec = infiniteRepeatable(tween(1100, easing = LinearEasing), RepeatMode.Restart),
        label = "sync-angle"
    )
    androidx.compose.animation.AnimatedVisibility(
        visible = phase != SyncPhase.Idle,
        modifier = modifier,
        enter = androidx.compose.animation.slideInVertically { -it / 2 } + androidx.compose.animation.fadeIn(tween(180)),
        exit = androidx.compose.animation.slideOutVertically { -it / 2 } + androidx.compose.animation.fadeOut(tween(220))
    ) {
        val shape = RoundedCornerShape(50)
        val done = phase == SyncPhase.Done
        val accent = if (done) Color(0xFF2EE8B6) else Color(0xFF74B9FF)
        Row(
            Modifier
                .padding(top = ContaSpacing.sm)
                .shadow(10.dp, shape)
                .background(Color(0xEE0A1626), shape)
                .border(1.dp, accent.copy(alpha = 0.45f), shape)
                .padding(start = 8.dp, end = 14.dp, top = 6.dp, bottom = 6.dp)
                .semantics(mergeDescendants = true) { liveRegion = androidx.compose.ui.semantics.LiveRegionMode.Polite },
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Box(
                Modifier
                    .size(22.dp)
                    .background(accent.copy(alpha = 0.20f), CircleShape),
                contentAlignment = Alignment.Center
            ) {
                if (done) {
                    Icon(
                        Icons.Filled.Check,
                        contentDescription = null,
                        tint = accent,
                        modifier = Modifier.size(14.dp)
                    )
                } else {
                    Icon(
                        painterResource(R.drawable.ic_refresh),
                        contentDescription = null,
                        tint = accent,
                        modifier = Modifier
                            .size(13.dp)
                            .graphicsLayer { rotationZ = rotation }
                    )
                }
            }
            Text(
                if (done) "✨ Al día" else "Sincronizando…",
                color = Color.White,
                style = MaterialTheme.typography.labelMedium,
                fontWeight = FontWeight.SemiBold
            )
        }
    }
}

/** Barra de progreso indeterminada y fina, sustituye a la rueda circular. */
@Composable
fun ThinProgressBar(
    modifier: Modifier = Modifier,
    color: Color = MaterialTheme.colorScheme.primary,
    trackColor: Color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.08f)
) {
    LinearProgressIndicator(
        modifier = modifier.fillMaxWidth().height(4.dp).clip(RoundedCornerShape(50)),
        color = color,
        trackColor = trackColor
    )
}

/** Brillo que recorre el elemento; queda estático si el usuario desactivó las animaciones del sistema. */
@Composable
fun Modifier.shimmer(): Modifier {
    val context = androidx.compose.ui.platform.LocalContext.current
    val animationsOff = remember {
        android.provider.Settings.Global.getFloat(context.contentResolver, android.provider.Settings.Global.ANIMATOR_DURATION_SCALE, 1f) == 0f
    }
    if (animationsOff) return this
    val progress by rememberInfiniteTransition(label = "shimmer").animateFloat(
        initialValue = -1f, targetValue = 2f,
        animationSpec = infiniteRepeatable(tween(1400, easing = LinearEasing), RepeatMode.Restart),
        label = "shimmerProgress"
    )
    val highlight = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.10f)
    return drawWithContent {
        drawContent()
        val width = size.width
        val x = progress * width
        drawRect(
            brush = Brush.linearGradient(
                colors = listOf(Color.Transparent, highlight, Color.Transparent),
                start = androidx.compose.ui.geometry.Offset(x - width * 0.4f, 0f),
                end = androidx.compose.ui.geometry.Offset(x + width * 0.4f, size.height)
            )
        )
    }
}

@Composable
fun SkeletonCard(lines: Int = 3, modifier: Modifier = Modifier) {
    Card(
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.70f)),
        elevation = CardDefaults.cardElevation(defaultElevation = 0.dp),
        shape = RoundedCornerShape(ContaRadius.xl),
        modifier = modifier.fillMaxWidth().clip(RoundedCornerShape(ContaRadius.xl)).shimmer()
    ) {
        Column(Modifier.padding(ContaSpacing.lg), verticalArrangement = Arrangement.spacedBy(ContaSpacing.sm)) {
            repeat(lines) { index ->
                Box(
                    Modifier
                        .fillMaxWidth(if (index == lines - 1) 0.62f else 1f)
                        .height(if (index == 0) 22.dp else 14.dp)
                        .background(MaterialTheme.colorScheme.onSurface.copy(alpha = 0.08f), RoundedCornerShape(50))
                )
            }
        }
    }
}

/** Aviso de fallo (red, sesión, servidor) con acción de reintentar; no aparece si no hay error. */
@Composable
fun ErrorBanner(error: String?, onRetry: () -> Unit, modifier: Modifier = Modifier) {
    if (error.isNullOrBlank()) return
    Row(
        modifier
            .fillMaxWidth()
            .padding(horizontal = ContaSpacing.lg, vertical = ContaSpacing.xs)
            .background(MaterialTheme.colorScheme.errorContainer, RoundedCornerShape(ContaRadius.lg))
            .border(0.85.dp, MaterialTheme.colorScheme.error.copy(alpha = 0.35f), RoundedCornerShape(ContaRadius.lg))
            .padding(horizontal = ContaSpacing.md, vertical = ContaSpacing.sm)
            .semantics(mergeDescendants = true) { liveRegion = androidx.compose.ui.semantics.LiveRegionMode.Polite },
        horizontalArrangement = Arrangement.spacedBy(ContaSpacing.md),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
            Text("No se pudo actualizar", color = MaterialTheme.colorScheme.onErrorContainer, fontWeight = FontWeight.Bold, style = MaterialTheme.typography.labelLarge)
            Text(error, color = MaterialTheme.colorScheme.onErrorContainer.copy(alpha = 0.9f), style = MaterialTheme.typography.bodySmall, maxLines = 3, overflow = TextOverflow.Ellipsis)
        }
        TextButton(onClick = onRetry, modifier = Modifier.heightIn(min = 44.dp)) {
            Text("Reintentar", color = MaterialTheme.colorScheme.onErrorContainer, fontWeight = FontWeight.Bold)
        }
    }
}

@Composable
fun ErrorText(error: String?) {
    if (!error.isNullOrBlank()) {
        Text(error, color = MaterialTheme.colorScheme.error)
    }
}

@Composable
fun EmptyHint(show: Boolean, text: String) {
    if (show) {
        Card(
            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface.copy(alpha = 0.72f)),
            elevation = CardDefaults.cardElevation(defaultElevation = 0.dp),
            shape = RoundedCornerShape(ContaRadius.md),
            modifier = Modifier.fillMaxWidth()
        ) {
            Box(Modifier.fillMaxWidth().padding(ContaSpacing.lg), contentAlignment = Alignment.Center) {
                Text(text, color = MaterialTheme.colorScheme.onSurfaceVariant, style = MaterialTheme.typography.bodyMedium)
            }
        }
    }
}

@Composable
fun PremiumEmptyState(show: Boolean, title: String, detail: String, @DrawableRes iconRes: Int = R.drawable.ic_receipt) {
    if (show) {
        Card(
            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.55f)),
            elevation = CardDefaults.cardElevation(defaultElevation = 0.dp),
            border = ContaCardDefaults.border(),
            shape = RoundedCornerShape(ContaRadius.xl),
            modifier = Modifier.fillMaxWidth()
        ) {
            Row(Modifier.fillMaxWidth().padding(ContaSpacing.lg), horizontalArrangement = Arrangement.spacedBy(ContaSpacing.md), verticalAlignment = Alignment.CenterVertically) {
                Box(
                    Modifier
                        .size(50.dp)
                        .background(
                            Brush.linearGradient(
                                listOf(
                                    MaterialTheme.colorScheme.primary.copy(alpha = 0.22f),
                                    MaterialTheme.colorScheme.secondary.copy(alpha = 0.14f)
                                )
                            ),
                            RoundedCornerShape(ContaRadius.lg)
                        )
                        .border(0.8.dp, MaterialTheme.colorScheme.primary.copy(alpha = 0.30f), RoundedCornerShape(ContaRadius.lg)),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(painterResource(iconRes), contentDescription = null, tint = MaterialTheme.colorScheme.primary, modifier = Modifier.size(24.dp))
                }
                Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(ContaSpacing.xs)) {
                    Text(title, color = MaterialTheme.colorScheme.onSurface, fontWeight = FontWeight.Bold)
                    Text(detail, color = MaterialTheme.colorScheme.onSurfaceVariant, style = MaterialTheme.typography.bodySmall)
                }
            }
        }
    }
}

@Composable
fun DarkMiniMetric(label: String, value: String, color: Color, modifier: Modifier = Modifier) {
    Column(
        modifier.background(Color.White.copy(alpha = 0.08f), RoundedCornerShape(ContaRadius.md)).padding(ContaSpacing.md),
        verticalArrangement = Arrangement.spacedBy(ContaSpacing.xs)
    ) {
        Text(label, color = Color.White.copy(alpha = 0.68f), style = MaterialTheme.typography.labelMedium)
        FitText(value, color = color, fontWeight = FontWeight.Bold, style = MaterialTheme.typography.titleLarge)
    }
}




/** Texto de una linea que reduce su tamano hasta caber, en lugar de cortarse con "...". */
@Composable
fun FitText(
    text: String,
    modifier: Modifier = Modifier,
    color: Color = Color.Unspecified,
    style: androidx.compose.ui.text.TextStyle = MaterialTheme.typography.bodyLarge,
    fontWeight: FontWeight? = null
) {
    var scale by remember(text) { androidx.compose.runtime.mutableFloatStateOf(1f) }
    Text(
        text = text,
        modifier = modifier,
        color = color,
        style = style,
        fontSize = style.fontSize * scale,
        fontWeight = fontWeight,
        maxLines = 1,
        softWrap = false,
        onTextLayout = { result ->
            if (result.hasVisualOverflow && scale > 0.55f) scale *= 0.9f
        }
    )
}

/** Etiqueta de día para cabeceras de lista: «Hoy», «Ayer» o «lun 27 oct». */
fun dayHeaderLabel(rawDate: String): String {
    val date = runCatching { java.time.LocalDate.parse(rawDate.take(10)) }.getOrNull() ?: return "Sin fecha"
    val today = java.time.LocalDate.now()
    return when (date) {
        today -> "Hoy"
        today.minusDays(1) -> "Ayer"
        today.plusDays(1) -> "Mañana"
        else -> date.format(java.time.format.DateTimeFormatter.ofPattern("EEE d MMM", java.util.Locale("es", "ES")))
    }
}

/** Cabecera de grupo con fondo opaco para usarla como `stickyHeader`: etiqueta, número de elementos y total con signo. */
@Composable
fun DayHeader(label: String, count: Int, total: Double, hidden: Boolean, modifier: Modifier = Modifier, currency: String = "EUR") {
    Column(
        modifier
            .fillMaxWidth()
            .background(MaterialTheme.colorScheme.background.copy(alpha = 0.96f))
    ) {
        Row(
            Modifier
                .fillMaxWidth()
                .padding(top = ContaSpacing.sm, bottom = ContaSpacing.xs),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Column {
                Text(
                    label.replaceFirstChar { it.uppercase() },
                    color = MaterialTheme.colorScheme.onSurface,
                    style = MaterialTheme.typography.titleSmall,
                    fontWeight = FontWeight.Bold
                )
                Text(
                    "$count ${if (count == 1) "movimiento" else "movimientos"}",
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    style = MaterialTheme.typography.labelSmall
                )
            }
            StatusChip(signedMoney(total, hidden, currency), if (total >= 0.0) ContaIncome else ContaDanger)
        }
        androidx.compose.material3.HorizontalDivider(color = MaterialTheme.colorScheme.outline.copy(alpha = 0.18f))
    }
}
