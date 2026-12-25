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
import com.contaapp.android.domain.FinancialHealthSummary
import com.contaapp.android.domain.FxWealthSummary
import com.contaapp.android.domain.InsightSignal
import com.contaapp.android.domain.InsightSubscription
import com.contaapp.android.ui.theme.ContaCardDefaults
import com.contaapp.android.ui.theme.ContaRadius
import com.contaapp.android.ui.theme.ContaSpacing
import com.contaapp.android.ui.theme.amountMedium
import java.util.Locale

@Composable
fun InsightsScreen(
    state: ContaUiState,
    onLoadInsights: (Boolean) -> Unit
) {
    LaunchedEffect(state.refreshTick) {
        onLoadInsights(state.refreshTick > 0L)
    }

    val insights = state.insights
    val hidden = state.privacyMode
    val activeSubs = insights.subscriptions.filterNot { it.cancelled }

    BoxWithConstraints(Modifier.fillMaxSize()) {
        val isTablet = maxWidth >= 760.dp
        LazyColumn(
            modifier = Modifier.fillMaxSize().padding(if (isTablet) 24.dp else 16.dp),
            verticalArrangement = Arrangement.spacedBy(ContaSpacing.md)
        ) {
            item {
                SectionHeader("Patrimonio y análisis", "multimoneda, salud y suscripciones")
            }
            if (state.isInsightsLoading && !insights.loaded) {
                item { SkeletonCard(lines = 4) }
                item { SkeletonCard(lines = 4) }
            }
            insights.wealth?.let { wealth ->
                item { FxWealthCard(wealth = wealth, hidden = hidden) }
            }
            insights.health?.let { health ->
                item { FinancialHealthCard(health = health) }
            }
            if (insights.signals.isNotEmpty()) {
                item { SectionTitle("Señales detectadas (${insights.signals.size})") }
                items(insights.signals, key = { it.id.ifBlank { it.title } }) { signal ->
                    InsightSignalCard(signal)
                }
            }
            if (activeSubs.isNotEmpty()) {
                item {
                    SectionHeader(
                        "Suscripciones recurrentes",
                        "${money(insights.subscriptionsMonthly, hidden, insights.currency)}/mes · ${money(insights.subscriptionsYearly, hidden, insights.currency)}/año"
                    )
                }
                items(activeSubs, key = { "${it.name}-${it.amount}" }) { sub ->
                    SubscriptionRow(sub = sub, currency = insights.currency, hidden = hidden)
                }
            }
            item {
                PremiumEmptyState(
                    show = insights.loaded && !state.isInsightsLoading && insights.wealth == null && insights.health == null && activeSubs.isEmpty() && insights.signals.isEmpty(),
                    title = "Sin análisis disponible",
                    detail = "Cuando ContMovApp tenga histórico suficiente verás aquí tu patrimonio multimoneda, salud financiera y suscripciones.",
                    iconRes = R.drawable.ic_chart
                )
            }
        }
    }
}

@Composable
private fun FxWealthCard(wealth: FxWealthSummary, hidden: Boolean) {
    val heroBrush = androidx.compose.ui.graphics.Brush.linearGradient(
        listOf(Color(0xFF1D123B), Color(0xFF0F1D3A), Color(0xFF0C1524))
    )
    Card(
        colors = CardDefaults.cardColors(containerColor = Color.Transparent),
        elevation = CardDefaults.cardElevation(defaultElevation = 6.dp),
        border = androidx.compose.foundation.BorderStroke(1.dp, Color(0xFFA78BFA).copy(alpha = 0.38f)),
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
                Text("PATRIMONIO CONVERTIDO", color = Color.White.copy(alpha = 0.68f), style = MaterialTheme.typography.labelSmall, fontWeight = FontWeight.Bold)
                StatusChip("Base ${wealth.base}", Color(0xFFA78BFA))
            }
            wealth.total?.let { total ->
                Text(
                    money(total, hidden, wealth.base),
                    color = Color.White,
                    style = MaterialTheme.typography.headlineMedium,
                    fontWeight = FontWeight.Black
                )
            }
            if (wealth.properties != null || wealth.debts != null) {
                Row(horizontalArrangement = Arrangement.spacedBy(ContaSpacing.sm), modifier = Modifier.fillMaxWidth()) {
                    wealth.properties?.let {
                        DarkMiniMetric("Inmuebles", money(it, hidden, wealth.base), Color(0xFF2EE8B6), Modifier.weight(1f))
                    }
                    wealth.debts?.let {
                        DarkMiniMetric("Deuda", money(it, hidden, wealth.base), Color(0xFFFF8A80), Modifier.weight(1f))
                    }
                }
            }
            wealth.parts.forEach { part ->
                Row(
                    Modifier
                        .fillMaxWidth()
                        .background(Color.White.copy(alpha = 0.06f), RoundedCornerShape(ContaRadius.md))
                        .padding(horizontal = ContaSpacing.md, vertical = ContaSpacing.sm),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column(Modifier.weight(1f)) {
                        Text(
                            "${part.currency} (${part.count} cuentas)",
                            color = Color.White,
                            style = MaterialTheme.typography.bodyMedium,
                            fontWeight = FontWeight.SemiBold
                        )
                        val rateText = part.rate?.let {
                            "Tipo ${String.format(Locale("es", "ES"), "%.4f", it)}${part.date?.let { d -> " · $d" }.orEmpty()}"
                        } ?: "Sin tipo de cambio"
                        Text(rateText, color = Color.White.copy(alpha = 0.68f), style = MaterialTheme.typography.labelSmall)
                    }
                    Column(horizontalAlignment = Alignment.End) {
                        Text(money(part.accountsTotal, hidden, part.currency), color = Color.White, style = MaterialTheme.typography.amountMedium)
                        part.converted?.let {
                            if (!part.currency.equals(wealth.base, true)) {
                                Text("≈ ${money(it, hidden, wealth.base)}", color = Color(0xFFA78BFA), style = MaterialTheme.typography.labelSmall)
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun FinancialHealthCard(health: FinancialHealthSummary) {
    val score = health.score ?: 0.0
    val accent = when (health.level.lowercase()) {
        "excellent", "good" -> ContaIncome
        "fair" -> ContaWarning
        "poor" -> ContaDanger
        else -> ExecutiveBlue
    }
    val levelLabel = when (health.level.lowercase()) {
        "excellent" -> "Excelente"
        "good" -> "Buena"
        "fair" -> "Mejorable"
        "poor" -> "Atención"
        else -> "En cálculo"
    }
    Card(
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        elevation = ContaCardDefaults.elevation(),
        border = ContaCardDefaults.accentBorder(MaterialTheme.colorScheme.primary),
        shape = RoundedCornerShape(ContaRadius.xl),
        modifier = Modifier.fillMaxWidth()
    ) {
        Column(Modifier.padding(ContaSpacing.lg), verticalArrangement = Arrangement.spacedBy(ContaSpacing.sm)) {
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                Text("Salud financiera", color = MaterialTheme.colorScheme.onSurface, fontWeight = FontWeight.Bold)
                StatusChip("$levelLabel · ${score.toInt()}/100", accent)
            }
            ProgressBar(progress = (score / 100.0).coerceIn(0.0, 1.0), color = accent)
            health.factors.forEach { factor ->
                Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                    Text(factor.name, color = MaterialTheme.colorScheme.onSurfaceVariant, style = MaterialTheme.typography.bodySmall)
                    Text(
                        factor.score?.let { "${it.toInt()}/100" } ?: factor.detail.orEmpty(),
                        color = MaterialTheme.colorScheme.onSurface,
                        style = MaterialTheme.typography.bodySmall,
                        fontWeight = FontWeight.SemiBold
                    )
                }
            }
            health.recommendations.take(3).forEach { rec ->
                Text("• $rec", color = MaterialTheme.colorScheme.onSurfaceVariant, style = MaterialTheme.typography.bodySmall)
            }
        }
    }
}

@Composable
private fun InsightSignalCard(signal: InsightSignal) {
    val accent = when (signal.severity.lowercase()) {
        "high", "critical" -> ContaDanger
        "medium", "warning" -> ContaWarning
        else -> ExecutiveBlue
    }
    Card(
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        elevation = ContaCardDefaults.elevation(),
        border = ContaCardDefaults.border(),
        shape = RoundedCornerShape(ContaRadius.md),
        modifier = Modifier.fillMaxWidth()
    ) {
        Column(Modifier.padding(ContaSpacing.md), verticalArrangement = Arrangement.spacedBy(4.dp)) {
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                Text(signal.title, color = MaterialTheme.colorScheme.onSurface, fontWeight = FontWeight.Bold, modifier = Modifier.weight(1f))
                StatusChip(signal.severity, accent)
            }
            if (signal.detail.isNotBlank()) {
                Text(signal.detail, color = MaterialTheme.colorScheme.onSurfaceVariant, style = MaterialTheme.typography.bodySmall)
            }
        }
    }
}

@Composable
private fun SubscriptionRow(sub: InsightSubscription, currency: String, hidden: Boolean) {
    Card(
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        elevation = ContaCardDefaults.elevation(),
        border = ContaCardDefaults.border(),
        shape = RoundedCornerShape(ContaRadius.md),
        modifier = Modifier.fillMaxWidth()
    ) {
        Row(
            Modifier.fillMaxWidth().padding(ContaSpacing.md),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                Text(sub.name, color = MaterialTheme.colorScheme.onSurface, fontWeight = FontWeight.Bold, maxLines = 1, overflow = TextOverflow.Ellipsis)
                val detail = listOfNotNull(
                    sub.frequency,
                    sub.nextDate?.take(10)?.let { "Próx. $it" }
                ).joinToString(" · ")
                Text(detail, color = MaterialTheme.colorScheme.onSurfaceVariant, style = MaterialTheme.typography.bodySmall)
            }
            Column(horizontalAlignment = Alignment.End) {
                Text(money(sub.amount, hidden, currency), color = MaterialTheme.colorScheme.onSurface, style = MaterialTheme.typography.amountMedium)
                Text("${money(sub.monthly, hidden, currency)}/mes", color = MaterialTheme.colorScheme.onSurfaceVariant, style = MaterialTheme.typography.labelSmall)
            }
        }
    }
}
