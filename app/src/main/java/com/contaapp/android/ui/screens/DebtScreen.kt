@file:OptIn(androidx.compose.material3.ExperimentalMaterial3Api::class)

package com.contaapp.android.ui.screens

import androidx.annotation.DrawableRes
import com.contaapp.android.ui.theme.ContaCardDefaults
import com.contaapp.android.ui.theme.ContaSpacing
import com.contaapp.android.ui.theme.ContaRadius
import androidx.compose.ui.res.stringResource
import androidx.compose.animation.Crossfade
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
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
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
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
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.contaapp.android.ContaUiState
import com.contaapp.android.R
import com.contaapp.android.data.MovementFilters
import com.contaapp.android.domain.BankAccountBalance
import com.contaapp.android.domain.CategoryBreakdown
import com.contaapp.android.domain.DebtDetail
import com.contaapp.android.domain.DebtSummary
import com.contaapp.android.domain.InsurancePolicy
import com.contaapp.android.domain.Movement
import java.time.LocalDate
import java.time.format.DateTimeFormatter
@Composable
fun DebtScreen(
    state: ContaUiState,
    focusDebtId: String? = null,
    onFocusConsumed: () -> Unit = {}
) {
    var selectedDebt by remember { mutableStateOf<DebtDetail?>(null) }
    var query by remember { mutableStateOf("") }
    var source by remember { mutableStateOf<String?>(null) }
    var status by remember { mutableStateOf<String?>(null) }
    val visibleDetails = state.debtDetails.visibleDebtDetails()
    val visibleSummaries = if (visibleDetails.isNotEmpty()) {
        debtSummariesFromDetails(visibleDetails)
    } else {
        state.debts
    }
    val filteredDetails = visibleDetails.filter { debt ->
        val matchesText = query.isBlank() ||
            debt.name.contains(query, ignoreCase = true) ||
            debt.entity.contains(query, ignoreCase = true)
        val matchesSource = source == null || debt.source == source
        val matchesStatus = status == null || debt.status.equals(status, ignoreCase = true)
        matchesText && matchesSource && matchesStatus
    }

    LaunchedEffect(focusDebtId, visibleDetails) {
        focusDebtId?.let { id ->
            selectedDebt = visibleDetails.firstOrNull { it.id == id }
            onFocusConsumed()
        }
    }

    BoxWithConstraints(Modifier.fillMaxSize()) {
        val isTablet = maxWidth >= 760.dp

        LazyColumn(Modifier.fillMaxSize().padding(if (isTablet) 24.dp else 16.dp), verticalArrangement = Arrangement.spacedBy(ContaSpacing.sm)) {
            item { SectionHeader(stringResource(R.string.debt_posicion_de_deuda), "${filteredDetails.size} detalles") }
            item {
                DebtHeroCard(debts = visibleSummaries, hidden = state.privacyMode)
            }
            if (visibleDetails.isNotEmpty()) {
                item {
                    DebtNextPaymentCard(debts = visibleDetails, hidden = state.privacyMode)
                }
                item {
                    DebtCalendarCard(debts = visibleDetails, hidden = state.privacyMode)
                }
                item {
                    FilterPanel {
                        OutlinedTextField(
                            value = query,
                            onValueChange = { query = it },
                            label = { Text(stringResource(R.string.debt_buscar_deuda_o_entidad)) },
                            singleLine = true,
                            modifier = Modifier.fillMaxWidth()
                        )
                        Text(stringResource(R.string.debt_origen), color = MaterialTheme.colorScheme.onSurfaceVariant, style = MaterialTheme.typography.labelMedium, fontWeight = FontWeight.Bold)
                        Row(horizontalArrangement = Arrangement.spacedBy(ContaSpacing.xs), modifier = Modifier.fillMaxWidth()) {
                            FilterButton(stringResource(R.string.debt_todo), source == null) { source = null }
                            FilterButton(stringResource(R.string.debt_prestamos), source == "Prestamo") { source = "Prestamo" }
                            FilterButton(stringResource(R.string.debt_financ), source == "Financiacion") { source = "Financiacion" }
                        }
                        Text(stringResource(R.string.debt_estado), color = MaterialTheme.colorScheme.onSurfaceVariant, style = MaterialTheme.typography.labelMedium, fontWeight = FontWeight.Bold)
                        Row(horizontalArrangement = Arrangement.spacedBy(ContaSpacing.xs), modifier = Modifier.fillMaxWidth()) {
                            FilterButton(stringResource(R.string.debt_estados), status == null) { status = null }
                            FilterButton(stringResource(R.string.debt_avisos), status == "warning") { status = "warning" }
                            FilterButton(stringResource(R.string.debt_vencidas), status == "overdue") { status = "overdue" }
                        }
                    }
                }
                if (state.isLoading && filteredDetails.isEmpty()) {
                    item { SkeletonCard(lines = 4) }
                    item { SkeletonCard(lines = 4) }
                }
                debtSourceGroups(filteredDetails).forEach { (label, rows) ->
                    item {
                        DebtSourceSummaryCard(label = label, debts = rows, hidden = state.privacyMode)
                    }
                    items(rows, key = { it.id.ifBlank { "${it.source}-${it.name}-${it.entity}" } }) { debt -> DebtDetailRow(debt, state.privacyMode) { selectedDebt = debt } }
                }
            } else {
                items(visibleSummaries, key = { it.title }) { debt -> DebtRow(debt, state.privacyMode) }
            }
            item { EmptyHint(visibleSummaries.isEmpty() && filteredDetails.isEmpty(), "No hay deuda activa para los filtros actuales.") }
        }
    }

    selectedDebt?.let { debt ->
        DebtDetailDialog(
            debt = debt,
            hidden = state.privacyMode,
            onDismiss = { selectedDebt = null }
        )
    }
}

fun debtSourceGroups(debts: List<DebtDetail>): List<Pair<String, List<DebtDetail>>> {
    return listOf(
        "Prestamos" to debts.filter { it.source.equals("Prestamo", true) },
        "Financiaciones" to debts.filter { it.source.equals("Financiacion", true) }
    ).filter { it.second.isNotEmpty() }
}

fun debtSummariesFromDetails(debts: List<DebtDetail>): List<DebtSummary> {
    return debtSourceGroups(debts).map { (label, rows) ->
        DebtSummary(
            title = label,
            pending = rows.sumOf { it.pendingAmount },
            paid = null,
            interest = null
        )
    }
}

@Composable
fun DebtSourceSummaryCard(label: String, debts: List<DebtDetail>, hidden: Boolean) {
    val pending = debts.sumOf { it.pendingAmount }
    val payment = debts.sumOf { it.monthlyPayment }
    Card(
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.68f)),
        elevation = CardDefaults.cardElevation(defaultElevation = 0.dp),
        border = ContaCardDefaults.border(),
        shape = RoundedCornerShape(ContaRadius.xl),
        modifier = Modifier.fillMaxWidth()
    ) {
        Row(
            Modifier.fillMaxWidth().padding(ContaSpacing.md),
            horizontalArrangement = Arrangement.spacedBy(ContaSpacing.sm),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Box(
                Modifier.size(34.dp).background(ContaDanger.copy(alpha = 0.14f), androidx.compose.foundation.shape.CircleShape),
                contentAlignment = Alignment.Center
            ) {
                Icon(painterResource(R.drawable.ic_credit_card), contentDescription = null, tint = ContaDanger, modifier = Modifier.size(17.dp))
            }
            Column(Modifier.weight(1f)) {
                Text(label, color = MaterialTheme.colorScheme.onSurface, fontWeight = FontWeight.Black)
                Text(stringResource(R.string.debt_operaciones_cuota, debts.size, money(payment, hidden)), color = MaterialTheme.colorScheme.onSurfaceVariant, style = MaterialTheme.typography.bodySmall)
            }
            StatusChip(money(pending, hidden), ContaDanger)
        }
    }
}

@Composable
fun DebtCalendarCard(debts: List<DebtDetail>, hidden: Boolean) {
    val next30 = debts.filter { debt ->
        val days = debt.daysUntilPayment
        days != null && days <= 30
    }
    val total = next30.sumOf { it.monthlyPayment }
    AttentionCard(
        title = stringResource(R.string.debt_pagos_proximos_30_dias),
        value = money(total, hidden),
        detail = "${next30.size} cuotas previstas o vencidas",
        color = if (next30.any { (it.daysUntilPayment ?: 99) < 0 }) ContaDanger else ContaWarning
    )
}

@Composable
fun DebtNextPaymentCard(debts: List<DebtDetail>, hidden: Boolean) {
    val next = debts
        .filter { it.daysUntilPayment != null }
        .sortedWith(compareBy<DebtDetail> { it.daysUntilPayment ?: Int.MAX_VALUE }.thenByDescending { it.monthlyPayment })
        .firstOrNull()
    if (next != null) {
        AttentionCard(
            title = stringResource(R.string.debt_proximo_pago_2, next.name),
            value = money(next.monthlyPayment, hidden),
            detail = "${next.entity} - ${nextPaymentText(next)}",
            color = when (next.status.lowercase()) {
                "overdue" -> ContaDanger
                "warning" -> ContaWarning
                else -> ContaTeal
            }
        )
    }
}

@Composable
fun DebtHeroCard(debts: List<DebtSummary>, hidden: Boolean) {
    val pending = debts.sumOf { it.pending }
    val paid = debts.knownSum { it.paid }
    val interest = debts.knownSum { it.interest }
    val pendingShare = paid?.let { pending / ((pending + it).takeIf { total -> total > 0.0 } ?: 1.0) }

    val heroBrush = Brush.linearGradient(
        listOf(Color(0xFF2D1A09), Color(0xFF1A1624), Color(0xFF0C1524))
    )
    Card(
        colors = CardDefaults.cardColors(containerColor = Color.Transparent),
        elevation = CardDefaults.cardElevation(defaultElevation = 6.dp),
        border = androidx.compose.foundation.BorderStroke(1.dp, Color(0xFFFB923C).copy(alpha = 0.36f)),
        shape = RoundedCornerShape(24.dp),
        modifier = Modifier.fillMaxWidth()
    ) {
        Column(
            Modifier
                .fillMaxWidth()
                .background(heroBrush, RoundedCornerShape(24.dp))
                .padding(20.dp),
            verticalArrangement = Arrangement.spacedBy(ContaSpacing.md)
        ) {
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.Top) {
                Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(3.dp)) {
                    Text(stringResource(R.string.debt_exposicion_financiera).uppercase(), color = Color.White.copy(alpha = 0.68f), style = MaterialTheme.typography.labelSmall, fontWeight = FontWeight.Bold)
                    Text(money(pending, hidden), color = Color.White, style = MaterialTheme.typography.headlineMedium, fontWeight = FontWeight.Black)
                    Text(stringResource(R.string.debt_pendiente_sobre_deuda_historica), color = Color.White.copy(alpha = 0.68f), style = MaterialTheme.typography.bodySmall)
                }
                pendingShare?.let { StatusChip("${(it * 100).toInt()}%", Color(0xFFFF8A80)) }
            }
            pendingShare?.let { ProgressBar(progress = it, color = Color(0xFFFB923C)) }
            Row(horizontalArrangement = Arrangement.spacedBy(ContaSpacing.sm), modifier = Modifier.fillMaxWidth()) {
                DarkMiniMetric(stringResource(R.string.debt_pagado), paid?.let { money(it, hidden) } ?: NO_DATA, Color(0xFF2EE8B6), Modifier.weight(1f))
                DarkMiniMetric(stringResource(R.string.debt_intereses), interest?.let { money(it, hidden) } ?: NO_DATA, Color(0xFFFB923C), Modifier.weight(1f))
            }
        }
    }
}

@Composable
fun DebtDetailRow(debt: DebtDetail, hidden: Boolean, onClick: () -> Unit) {
    val statusColor = when (debt.status.lowercase()) {
        "overdue" -> ContaDanger
        "warning" -> ContaWarning
        else -> ContaTeal
    }

    Card(colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface), shape = RoundedCornerShape(ContaRadius.md)) {
        Row(
            Modifier
                .fillMaxWidth()
                .clickable(onClick = onClick)
                .padding(horizontal = ContaSpacing.md, vertical = ContaSpacing.sm),
            horizontalArrangement = Arrangement.spacedBy(ContaSpacing.md),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Box(
                Modifier
                    .size(44.dp)
                    .background(statusColor.copy(alpha = 0.14f), androidx.compose.foundation.shape.CircleShape),
                contentAlignment = Alignment.Center
            ) {
                Icon(painterResource(R.drawable.ic_credit_card), contentDescription = null, tint = statusColor, modifier = Modifier.size(21.dp))
            }
            Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                Text(debt.name, fontWeight = FontWeight.Bold, maxLines = 1, overflow = TextOverflow.Ellipsis)
                Text("${debt.entity} · ${nextPaymentText(debt)}", color = MaterialTheme.colorScheme.onSurfaceVariant, style = MaterialTheme.typography.bodySmall, maxLines = 1, overflow = TextOverflow.Ellipsis)
                ProgressBar(
                    progress = debt.monthlyPayment / (debt.pendingAmount.takeIf { it > 0 } ?: 1.0),
                    color = statusColor
                )
                Text("Cuota ${money(debt.monthlyPayment, hidden)} · ${if (debt.pendingAmount > 0) "%.1f".format(java.util.Locale("es", "ES"), debt.monthlyPayment / debt.pendingAmount * 100) else "0"}% del pendiente", color = MaterialTheme.colorScheme.onSurfaceVariant, style = MaterialTheme.typography.labelSmall)
            }
            Column(horizontalAlignment = Alignment.End) {
                Text(money(debt.pendingAmount, hidden), fontWeight = FontWeight.Black)
                Text(money(debt.monthlyPayment, hidden), color = statusColor, style = MaterialTheme.typography.labelSmall, fontWeight = FontWeight.Bold)
            }
            Text(
                "›",
                color = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.6f),
                style = MaterialTheme.typography.titleLarge,
                fontWeight = FontWeight.Bold
            )
        }
    }
}

@Composable
fun DebtDetailDialog(
    debt: DebtDetail,
    hidden: Boolean,
    onDismiss: () -> Unit
) {
    val monthsLeft = if (debt.monthlyPayment > 0.0) kotlin.math.ceil(debt.pendingAmount / debt.monthlyPayment).toInt() else null
    val monthlyRatio = debt.monthlyPayment / (debt.pendingAmount.takeIf { it > 0.0 } ?: 1.0)
    val statusColor = when {
        debt.status.equals("overdue", true) -> Color(0xFFFF7B7B)
        debt.status.equals("warning", true) -> Color(0xFFFBBF24)
        else -> Color(0xFF2EE8B6)
    }
    val heroBrush = Brush.linearGradient(
        listOf(Color(0xFF2B1221), Color(0xFF1A1633), Color(0xFF0C1524))
    )
    val haptics = androidx.compose.ui.platform.LocalHapticFeedback.current
    val context = androidx.compose.ui.platform.LocalContext.current
    var copied by remember(debt.id) { mutableStateOf(false) }

    androidx.compose.material3.ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = androidx.compose.material3.rememberModalBottomSheetState(skipPartiallyExpanded = true)
    ) {
        Column(
            Modifier
                .fillMaxWidth()
                .padding(horizontal = ContaSpacing.lg)
                .padding(bottom = ContaSpacing.xl),
            verticalArrangement = Arrangement.spacedBy(ContaSpacing.md)
        ) {
            Card(
                colors = CardDefaults.cardColors(containerColor = Color.Transparent),
                elevation = CardDefaults.cardElevation(defaultElevation = 6.dp),
                border = androidx.compose.foundation.BorderStroke(1.dp, statusColor.copy(alpha = 0.38f)),
                shape = RoundedCornerShape(24.dp),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(
                    Modifier
                        .fillMaxWidth()
                        .background(heroBrush, RoundedCornerShape(24.dp))
                        .padding(ContaSpacing.lg),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(ContaSpacing.sm)
                ) {
                    Box(
                        Modifier
                            .size(56.dp)
                            .background(statusColor.copy(alpha = 0.16f), androidx.compose.foundation.shape.CircleShape),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(painterResource(R.drawable.ic_credit_card), contentDescription = null, tint = Color.White, modifier = Modifier.size(26.dp))
                    }
                    Text(
                        debt.entity.uppercase(),
                        color = Color.White.copy(alpha = 0.68f),
                        style = MaterialTheme.typography.labelSmall,
                        fontWeight = FontWeight.Bold
                    )
                    FitText(
                        money(debt.pendingAmount, hidden),
                        color = Color.White,
                        style = MaterialTheme.typography.headlineLarge,
                        fontWeight = FontWeight.Black
                    )
                    Text(
                        debt.name,
                        color = Color.White,
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Bold,
                        maxLines = 2,
                        overflow = TextOverflow.Ellipsis
                    )
                    ProgressBar(progress = monthlyRatio.coerceIn(0.0, 1.0), color = statusColor)
                    Row(horizontalArrangement = Arrangement.spacedBy(ContaSpacing.sm), modifier = Modifier.fillMaxWidth()) {
                        DarkMiniMetric(stringResource(R.string.debt_meses_est), monthsLeft?.let { "$it meses" } ?: "N/D", Color(0xFFFBBF24), Modifier.weight(1f))
                        DarkMiniMetric(stringResource(R.string.debt_cuota), money(debt.monthlyPayment, hidden), statusColor, Modifier.weight(1f))
                    }
                }
            }

            OutlinedButton(
                onClick = {
                    haptics.performHapticFeedback(androidx.compose.ui.hapticfeedback.HapticFeedbackType.TextHandleMove)
                    val clipboard = context.getSystemService(android.content.Context.CLIPBOARD_SERVICE) as? android.content.ClipboardManager
                    val summary = "${debt.name} (${debt.entity}) · Pendiente: ${money(debt.pendingAmount, hidden)} · Cuota: ${money(debt.monthlyPayment, hidden)}"
                    clipboard?.setPrimaryClip(android.content.ClipData.newPlainText("Deuda ContaApp", summary))
                    copied = true
                },
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(50),
                border = androidx.compose.foundation.BorderStroke(
                    1.dp,
                    if (copied) ContaIncome.copy(alpha = 0.55f) else MaterialTheme.colorScheme.outline.copy(alpha = 0.35f)
                )
            ) {
                Text(
                    if (copied) "✓ Resumen copiado" else "Copiar ficha de deuda",
                    color = if (copied) ContaIncome else MaterialTheme.colorScheme.onSurface,
                    fontWeight = FontWeight.SemiBold
                )
            }

            Card(
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                elevation = ContaCardDefaults.elevation(), border = ContaCardDefaults.border(),
                shape = RoundedCornerShape(ContaRadius.xl)
            ) {
                Column(Modifier.fillMaxWidth().padding(ContaSpacing.md), verticalArrangement = Arrangement.spacedBy(ContaSpacing.sm)) {
                    DebtInfoRow(stringResource(R.string.debt_proximo_pago), nextPaymentText(debt))
                    androidx.compose.material3.HorizontalDivider(color = MaterialTheme.colorScheme.outline.copy(alpha = 0.14f))
                    DebtInfoRow(stringResource(R.string.debt_cuota_mensual), money(debt.monthlyPayment, hidden))
                    androidx.compose.material3.HorizontalDivider(color = MaterialTheme.colorScheme.outline.copy(alpha = 0.14f))
                    DebtInfoRow(stringResource(R.string.debt_origen), debt.source)
                    androidx.compose.material3.HorizontalDivider(color = MaterialTheme.colorScheme.outline.copy(alpha = 0.14f))
                    DebtInfoRow(stringResource(R.string.debt_tipo), debt.type)
                }
            }

            Button(
                onClick = onDismiss,
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(50)
            ) {
                Text(stringResource(R.string.debt_cerrar), fontWeight = FontWeight.Bold)
            }
        }
    }
}

@Composable
private fun DebtInfoRow(label: String, value: String) {
    Row(Modifier.fillMaxWidth().padding(vertical = 2.dp), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
        Text(label, color = MaterialTheme.colorScheme.onSurfaceVariant, style = MaterialTheme.typography.bodySmall)
        Spacer(Modifier.width(ContaSpacing.md))
        Text(value, color = MaterialTheme.colorScheme.onSurface, style = MaterialTheme.typography.bodyMedium, fontWeight = FontWeight.SemiBold, maxLines = 1, overflow = TextOverflow.Ellipsis)
    }
}

@Composable
fun nextPaymentText(debt: DebtDetail): String {
    val days = debt.daysUntilPayment
    val date = debt.nextPaymentDate?.take(10)
    return when {
        days == null && date == null -> "sin proximo pago"
        days == null -> date.orEmpty()
        days < 0 -> "vencido hace ${kotlin.math.abs(days)} dias"
        days == 0 -> "vence hoy"
        days == 1 -> "vence manana"
        else -> "$date en $days dias"
    }
}

@Composable
fun DebtRow(debt: DebtSummary, hidden: Boolean) {
    Card(colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface), shape = RoundedCornerShape(ContaRadius.md)) {
        Column(Modifier.fillMaxWidth().padding(ContaSpacing.lg), verticalArrangement = Arrangement.spacedBy(ContaSpacing.sm)) {
            Text(debt.title, fontWeight = FontWeight.SemiBold)
            Row(horizontalArrangement = Arrangement.spacedBy(ContaSpacing.md), modifier = Modifier.fillMaxWidth()) {
                MetricCard(stringResource(R.string.debt_pendiente), money(debt.pending, hidden), Modifier.weight(1f))
                MetricCard(stringResource(R.string.debt_pagado), debt.paid?.let { money(it, hidden) } ?: NO_DATA, Modifier.weight(1f))
            }
            debt.paid?.let { paid ->
                ProgressBar(
                    progress = debt.pending / ((debt.pending + paid).takeIf { it > 0 } ?: 1.0),
                    color = ContaCoral
                )
            }
            Text(stringResource(R.string.debt_intereses_2, debt.interest?.let { money(it, hidden) } ?: NO_DATA), color = MaterialTheme.colorScheme.onSurfaceVariant)
        }
    }
}




private const val NO_DATA = "—"

/** Suma solo si todos los valores son conocidos; con alguno desconocido el total tampoco se conoce. */
internal fun List<DebtSummary>.knownSum(selector: (DebtSummary) -> Double?): Double? {
    val values = map(selector)
    return if (values.isEmpty() || values.any { it == null }) null else values.filterNotNull().sum()
}
