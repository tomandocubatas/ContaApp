package com.contaapp.android.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.ui.graphics.Color
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.contaapp.android.ContaUiState
import com.contaapp.android.R
import com.contaapp.android.domain.AnnualExpenseItem
import com.contaapp.android.domain.EmergencyFundSummary
import com.contaapp.android.domain.SavingsGoalItem
import com.contaapp.android.ui.theme.ContaCardDefaults
import com.contaapp.android.ui.theme.ContaRadius
import com.contaapp.android.ui.theme.ContaSpacing
import com.contaapp.android.ui.theme.amountMedium
import java.util.Locale

@Composable
fun SavingsScreen(
    state: ContaUiState,
    onLoadSavings: (Boolean) -> Unit
) {
    LaunchedEffect(state.refreshTick) {
        onLoadSavings(state.refreshTick > 0L)
    }

    val savings = state.savings
    val hidden = state.privacyMode

    BoxWithConstraints(Modifier.fillMaxSize()) {
        val isTablet = maxWidth >= 760.dp
        LazyColumn(
            modifier = Modifier.fillMaxSize().padding(if (isTablet) 24.dp else 16.dp),
            verticalArrangement = Arrangement.spacedBy(ContaSpacing.md)
        ) {
            item {
                SectionHeader("Ahorro y colchón", "${savings.goals.size} objetivos · ${savings.annual.items.size} anuales")
            }
            if (state.isSavingsLoading && !savings.loaded) {
                item { SkeletonCard(lines = 4) }
                item { SkeletonCard(lines = 4) }
            }
            savings.emergency?.let { emergency ->
                item { EmergencyFundCard(emergency = emergency, hidden = hidden) }
            }
            if (savings.goals.isNotEmpty()) {
                item { SectionTitle("Objetivos de ahorro") }
                items(savings.goals, key = { it.id.ifBlank { it.name } }) { goal ->
                    SavingsGoalCard(goal = goal, hidden = hidden)
                }
            }
            if (savings.annual.items.isNotEmpty()) {
                item {
                    SectionHeader(
                        "Gastos anuales apartados",
                        "${money(savings.annual.monthly, hidden)}/mes · hucha ${money(savings.annual.shouldHave, hidden)}"
                    )
                }
                items(savings.annual.items, key = { it.id.ifBlank { it.name } }) { item ->
                    AnnualExpenseRow(item = item, hidden = hidden)
                }
            }
            item {
                PremiumEmptyState(
                    show = savings.loaded && !state.isSavingsLoading && savings.emergency == null && savings.goals.isEmpty() && savings.annual.items.isEmpty(),
                    title = "Sin objetivos de ahorro configurados",
                    detail = "Configura tu fondo de emergencia, objetivos o gastos anuales en ContMovApp para consultarlos aquí.",
                    iconRes = R.drawable.ic_shield
                )
            }
        }
    }
}

@Composable
private fun EmergencyFundCard(emergency: EmergencyFundSummary, hidden: Boolean) {
    val pct = if (emergency.target > 0.0) (emergency.saved / emergency.target) * 100.0 else 0.0
    val accent = when {
        pct >= 100.0 -> Color(0xFF2EE8B6)
        pct >= 60.0 -> Color(0xFFFBBF24)
        else -> Color(0xFFFF8A80)
    }
    val heroBrush = androidx.compose.ui.graphics.Brush.linearGradient(
        listOf(Color(0xFF07273C), Color(0xFF0B1E36), Color(0xFF0C1524))
    )
    val coveredLabel = emergency.monthsCovered?.let {
        "${String.format(Locale("es", "ES"), "%.1f", it)} / ${emergency.targetMonths} meses"
    } ?: "Objetivo ${emergency.targetMonths} meses"

    Card(
        colors = CardDefaults.cardColors(containerColor = Color.Transparent),
        elevation = CardDefaults.cardElevation(defaultElevation = 6.dp),
        border = androidx.compose.foundation.BorderStroke(1.dp, Color(0xFF38BDF8).copy(alpha = 0.36f)),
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
                Text("FONDO DE EMERGENCIA", color = Color.White.copy(alpha = 0.68f), style = MaterialTheme.typography.labelSmall, fontWeight = FontWeight.Bold)
                StatusChip(coveredLabel, accent)
            }
            Text(
                money(emergency.saved, hidden, emergency.currency),
                color = Color.White,
                style = MaterialTheme.typography.headlineMedium,
                fontWeight = FontWeight.Black
            )
            ProgressBar(progress = (pct / 100.0).coerceIn(0.0, 1.0), color = accent)
            Row(horizontalArrangement = Arrangement.spacedBy(ContaSpacing.sm), modifier = Modifier.fillMaxWidth()) {
                DarkMiniMetric("Objetivo", money(emergency.target, hidden, emergency.currency), Color(0xFF74B9FF), Modifier.weight(1f))
                DarkMiniMetric(
                    if (emergency.missing > 0.0) "Falta" else "Estado",
                    if (emergency.missing > 0.0) money(emergency.missing, hidden, emergency.currency) else "Cubierto",
                    if (emergency.missing > 0.0) Color(0xFFFBBF24) else Color(0xFF2EE8B6),
                    Modifier.weight(1f)
                )
            }
            if (emergency.monthlyExpense > 0.0) {
                val basisLabel = if (emergency.basis.equals("fixed", true)) "gastos fijos" else "gasto medio total"
                Text(
                    "Base mensual ($basisLabel): ${money(emergency.monthlyExpense, hidden, emergency.currency)}",
                    color = Color.White.copy(alpha = 0.72f),
                    style = MaterialTheme.typography.bodySmall
                )
            }
        }
    }
}

@Composable
private fun SavingsGoalCard(goal: SavingsGoalItem, hidden: Boolean) {
    val accent = when {
        goal.percentage >= 100.0 || goal.status.equals("completed", true) -> ContaIncome
        goal.status.equals("behind", true) || goal.status.equals("at_risk", true) -> ContaWarning
        else -> ExecutiveBlue
    }
    Card(
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        elevation = ContaCardDefaults.elevation(),
        border = ContaCardDefaults.accentBorder(accent),
        shape = RoundedCornerShape(ContaRadius.xl),
        modifier = Modifier.fillMaxWidth()
    ) {
        Column(Modifier.padding(ContaSpacing.lg), verticalArrangement = Arrangement.spacedBy(ContaSpacing.sm)) {
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                    Text(goal.name, color = MaterialTheme.colorScheme.onSurface, fontWeight = FontWeight.Bold, maxLines = 1, overflow = TextOverflow.Ellipsis)
                    val subtitle = listOfNotNull(
                        goal.accountName,
                        goal.targetDate?.take(10)?.let { "Meta $it" }
                    ).joinToString(" · ")
                    if (subtitle.isNotBlank()) {
                        Text(subtitle, color = MaterialTheme.colorScheme.onSurfaceVariant, style = MaterialTheme.typography.bodySmall)
                    }
                }
                StatusChip(percent(goal.percentage), accent)
            }
            ProgressBar(progress = (goal.percentage / 100.0).coerceIn(0.0, 1.0), color = accent)
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                Text(
                    "${money(goal.saved, hidden, goal.currency)} / ${money(goal.targetAmount, hidden, goal.currency)}",
                    color = MaterialTheme.colorScheme.onSurface,
                    style = MaterialTheme.typography.amountMedium
                )
                Text(
                    if (goal.left > 0.0) "Faltan ${money(goal.left, hidden, goal.currency)}" else "Completado",
                    color = if (goal.left > 0.0) MaterialTheme.colorScheme.onSurfaceVariant else ContaIncome,
                    style = MaterialTheme.typography.bodySmall
                )
            }
            val paceInfo = listOfNotNull(
                goal.monthlyNeeded?.takeIf { it > 0.0 }?.let { "Necesario: ${money(it, hidden, goal.currency)}/mes" },
                goal.monthlyPace.takeIf { it > 0.0 }?.let { "Ritmo: ${money(it, hidden, goal.currency)}/mes" },
                goal.estimatedDate?.take(10)?.let { "Estimado: $it" }
            ).joinToString(" · ")
            if (paceInfo.isNotBlank()) {
                Text(paceInfo, color = MaterialTheme.colorScheme.onSurfaceVariant, style = MaterialTheme.typography.labelSmall)
            }
        }
    }
}

@Composable
private fun AnnualExpenseRow(item: AnnualExpenseItem, hidden: Boolean) {
    val accent = when {
        item.daysLeft <= 30 -> ContaWarning
        else -> ExecutiveBlue
    }
    Card(
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        elevation = ContaCardDefaults.elevation(),
        border = ContaCardDefaults.border(),
        shape = RoundedCornerShape(ContaRadius.lg),
        modifier = Modifier.fillMaxWidth()
    ) {
        Row(
            Modifier.fillMaxWidth().padding(ContaSpacing.md),
            horizontalArrangement = Arrangement.spacedBy(ContaSpacing.md),
            verticalAlignment = Alignment.CenterVertically
        ) {
            androidx.compose.foundation.layout.Box(
                Modifier
                    .size(40.dp)
                    .background(accent.copy(alpha = 0.14f), androidx.compose.foundation.shape.CircleShape),
                contentAlignment = Alignment.Center
            ) {
                Text(
                    item.name.trim().take(1).uppercase().ifBlank { "G" },
                    color = accent,
                    fontWeight = FontWeight.Black
                )
            }
            Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                Text(item.name, color = MaterialTheme.colorScheme.onSurface, fontWeight = FontWeight.Bold, maxLines = 1, overflow = TextOverflow.Ellipsis)
                Text(
                    "Próx. ${item.nextDate.take(10)} · ${money(item.monthly, hidden)}/mes · apartado ${money(item.shouldHave, hidden)}",
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    style = MaterialTheme.typography.bodySmall,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
            Column(horizontalAlignment = Alignment.End, verticalArrangement = Arrangement.spacedBy(4.dp)) {
                Text(money(item.amount, hidden), color = MaterialTheme.colorScheme.onSurface, style = MaterialTheme.typography.amountMedium)
                StatusChip("en ${item.daysLeft}d", accent)
            }
        }
    }
}
