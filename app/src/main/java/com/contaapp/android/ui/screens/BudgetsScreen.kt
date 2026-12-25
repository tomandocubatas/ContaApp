package com.contaapp.android.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.ui.graphics.Color
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.contaapp.android.ContaUiState
import com.contaapp.android.R
import com.contaapp.android.domain.BudgetCategoryProgress
import com.contaapp.android.domain.BudgetItem
import com.contaapp.android.ui.theme.ContaCardDefaults
import com.contaapp.android.ui.theme.ContaRadius
import com.contaapp.android.ui.theme.ContaSpacing
import com.contaapp.android.ui.theme.amountMedium

@Composable
fun BudgetsScreen(
    state: ContaUiState,
    onLoadBudgets: (Boolean) -> Unit,
    focusBudgetId: String? = null,
    onFocusConsumed: () -> Unit = {}
) {
    var onlyActive by remember { mutableStateOf(true) }
    var expandedId by remember { mutableStateOf<String?>(null) }

    LaunchedEffect(state.refreshTick) {
        onLoadBudgets(state.refreshTick > 0L)
    }

    val visibleBudgets = remember(state.budgets, onlyActive) {
        if (onlyActive) state.budgets.filter { it.status.equals("active", true) } else state.budgets
    }

    LaunchedEffect(focusBudgetId, state.budgets) {
        focusBudgetId?.let { id ->
            if (state.budgets.any { it.id == id && !it.status.equals("active", true) }) {
                onlyActive = false
            }
            expandedId = id
            onFocusConsumed()
        }
    }

    val totalBudgeted = visibleBudgets.sumOf { it.totalBudgeted }
    val totalSpent = visibleBudgets.sumOf { it.totalSpent }
    val totalRemaining = totalBudgeted - totalSpent
    val globalPct = if (totalBudgeted > 0.0) (totalSpent / totalBudgeted) * 100.0 else 0.0

    BoxWithConstraints(Modifier.fillMaxSize()) {
        val isTablet = maxWidth >= 760.dp
        LazyColumn(
            modifier = Modifier.fillMaxSize().padding(if (isTablet) 24.dp else 16.dp),
            verticalArrangement = Arrangement.spacedBy(ContaSpacing.md)
        ) {
            item {
                SectionHeader("Presupuestos", "${visibleBudgets.size} visibles")
            }
            item {
                Row(horizontalArrangement = Arrangement.spacedBy(ContaSpacing.xs)) {
                    FilterButton("Activos", onlyActive) { onlyActive = true }
                    FilterButton("Todos (${state.budgets.size})", !onlyActive) { onlyActive = false }
                }
            }
            if (state.isBudgetsLoading && state.budgets.isEmpty()) {
                item { SkeletonCard(lines = 4) }
                item { SkeletonCard(lines = 5) }
            }
            if (visibleBudgets.isNotEmpty()) {
                item {
                    val accent = when {
                        globalPct >= 100.0 -> Color(0xFFFF8A80)
                        globalPct >= 80.0 -> Color(0xFFFBBF24)
                        else -> Color(0xFF2EE8B6)
                    }
                    val heroBrush = androidx.compose.ui.graphics.Brush.linearGradient(
                        listOf(Color(0xFF06312E), Color(0xFF0B2038), Color(0xFF0C1524))
                    )
                    Card(
                        colors = CardDefaults.cardColors(containerColor = androidx.compose.ui.graphics.Color.Transparent),
                        elevation = CardDefaults.cardElevation(defaultElevation = 6.dp),
                        border = androidx.compose.foundation.BorderStroke(1.dp, accent.copy(alpha = 0.36f)),
                        shape = RoundedCornerShape(24.dp),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Column(
                            Modifier
                                .fillMaxWidth()
                                .background(heroBrush, RoundedCornerShape(24.dp))
                                .padding(20.dp),
                            verticalArrangement = Arrangement.spacedBy(ContaSpacing.sm)
                        ) {
                            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                                Text("RESUMEN GLOBAL", color = androidx.compose.ui.graphics.Color.White.copy(alpha = 0.68f), style = MaterialTheme.typography.labelSmall, fontWeight = FontWeight.Bold)
                                StatusChip(percent(globalPct), accent)
                            }
                            Text(
                                money(totalRemaining, state.privacyMode),
                                color = if (totalRemaining >= 0.0) Color(0xFF2EE8B6) else Color(0xFFFF8A80),
                                style = MaterialTheme.typography.headlineMedium,
                                fontWeight = FontWeight.Black
                            )
                            Text("Disponible restante", color = androidx.compose.ui.graphics.Color.White.copy(alpha = 0.72f), style = MaterialTheme.typography.bodySmall)
                            ProgressBar(progress = (globalPct / 100.0).coerceIn(0.0, 1.0), color = accent)
                            Row(horizontalArrangement = Arrangement.spacedBy(ContaSpacing.sm), modifier = Modifier.fillMaxWidth()) {
                                DarkMiniMetric("Presupuestado", money(totalBudgeted, state.privacyMode), Color(0xFF74B9FF), Modifier.weight(1f))
                                DarkMiniMetric("Gastado", money(totalSpent, state.privacyMode), Color(0xFFFF8A80), Modifier.weight(1f))
                            }
                        }
                    }
                }
            }
            items(visibleBudgets, key = { it.id.ifBlank { it.name } }) { budget ->
                val isExpanded = expandedId == budget.id || visibleBudgets.size == 1
                BudgetSummaryCard(
                    budget = budget,
                    hidden = state.privacyMode,
                    expanded = isExpanded,
                    onToggle = { expandedId = if (expandedId == budget.id) null else budget.id }
                )
            }
            item {
                PremiumEmptyState(
                    show = state.budgetsLoaded && !state.isBudgetsLoading && visibleBudgets.isEmpty(),
                    title = "Sin presupuestos en esta vista",
                    detail = "Cambia a «Todos» o crea un presupuesto en ContMovApp para seguir tu gasto mensual aquí.",
                    iconRes = R.drawable.ic_chart
                )
            }
        }
    }
}

@Composable
private fun BudgetSummaryCard(
    budget: BudgetItem,
    hidden: Boolean,
    expanded: Boolean,
    onToggle: () -> Unit
) {
    val pct = if (budget.totalBudgeted > 0.0) (budget.totalSpent / budget.totalBudgeted) * 100.0 else 0.0
    val accent = when {
        pct >= budget.alertThreshold2 -> ContaDanger
        pct >= budget.alertThreshold1 -> ContaWarning
        else -> ContaIncome
    }
    val remaining = budget.totalBudgeted - budget.totalSpent
    val haptics = androidx.compose.ui.platform.LocalHapticFeedback.current

    Card(
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        elevation = ContaCardDefaults.elevation(),
        border = ContaCardDefaults.border(),
        shape = RoundedCornerShape(ContaRadius.xl),
        modifier = Modifier.fillMaxWidth().clickable {
            haptics.performHapticFeedback(androidx.compose.ui.hapticfeedback.HapticFeedbackType.TextHandleMove)
            onToggle()
        }
    ) {
        Column(Modifier.padding(ContaSpacing.lg), verticalArrangement = Arrangement.spacedBy(ContaSpacing.sm)) {
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                    Text(budget.name, color = MaterialTheme.colorScheme.onSurface, fontWeight = FontWeight.Bold, maxLines = 1, overflow = TextOverflow.Ellipsis)
                    val period = listOf(budget.startDate.take(10), budget.endDate.take(10)).filter { it.isNotBlank() }.joinToString(" → ")
                    val subtitle = listOfNotNull(
                        period.takeIf { it.isNotBlank() },
                        if (budget.method.equals("envelopes", true)) "Sobres" else "Límites",
                        budget.tag?.let { "#$it" }
                    ).joinToString(" · ")
                    Text(subtitle, color = MaterialTheme.colorScheme.onSurfaceVariant, style = MaterialTheme.typography.bodySmall, maxLines = 1, overflow = TextOverflow.Ellipsis)
                }
                Row(horizontalArrangement = Arrangement.spacedBy(ContaSpacing.xs), verticalAlignment = Alignment.CenterVertically) {
                    StatusChip(percent(pct), accent)
                    if (budget.categories.isNotEmpty()) {
                        Text(
                            if (expanded) "▾" else "▸",
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.Bold
                        )
                    }
                }
            }
            ProgressBar(progress = (pct / 100.0).coerceIn(0.0, 1.0), color = accent)
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                Text(
                    "${money(budget.totalSpent, hidden)} / ${money(budget.totalBudgeted, hidden)}",
                    color = MaterialTheme.colorScheme.onSurface,
                    style = MaterialTheme.typography.amountMedium
                )
                Text(
                    if (remaining >= 0.0) "Quedan ${money(remaining, hidden)}" else "Exceso ${money(-remaining, hidden)}",
                    color = if (remaining >= 0.0) ContaIncome else ContaDanger,
                    style = MaterialTheme.typography.bodySmall,
                    fontWeight = FontWeight.SemiBold
                )
            }
            if (expanded && budget.categories.isNotEmpty()) {
                androidx.compose.material3.HorizontalDivider(color = MaterialTheme.colorScheme.outline.copy(alpha = 0.14f))
                Column(
                    modifier = Modifier.padding(top = ContaSpacing.xs),
                    verticalArrangement = Arrangement.spacedBy(ContaSpacing.sm)
                ) {
                    budget.categories.forEach { category ->
                        BudgetCategoryRow(category = category, hidden = hidden)
                    }
                }
            } else if (budget.categories.isNotEmpty()) {
                Text(
                    "Toca para ver ${budget.categories.size} categorías",
                    color = MaterialTheme.colorScheme.primary,
                    style = MaterialTheme.typography.labelSmall,
                    fontWeight = FontWeight.SemiBold
                )
            }
        }
    }
}

@Composable
private fun BudgetCategoryRow(category: BudgetCategoryProgress, hidden: Boolean) {
    val accent = when {
        category.percentageUsed >= 100.0 || category.status.equals("exceeded", true) -> ContaDanger
        category.percentageUsed >= 80.0 || category.status.equals("warning", true) -> ContaWarning
        else -> ContaIncome
    }
    Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
            Text(
                category.categoryName,
                color = MaterialTheme.colorScheme.onSurface,
                style = MaterialTheme.typography.bodyMedium,
                fontWeight = FontWeight.Medium,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
                modifier = Modifier.weight(1f)
            )
            Text(
                "${money(category.spentAmount, hidden)} / ${money(category.budgetedAmount, hidden)}",
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                style = MaterialTheme.typography.bodySmall
            )
        }
        ProgressBar(progress = (category.percentageUsed / 100.0).coerceIn(0.0, 1.0), color = accent)
        if (category.reservedAmount > 0.0) {
            Text(
                "Incluye ${money(category.reservedAmount, hidden)} apartados de gastos anuales",
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                style = MaterialTheme.typography.labelSmall
            )
        }
    }
}
