package com.contaapp.android.ui.screens

import androidx.annotation.DrawableRes
import com.contaapp.android.ui.theme.ContaCardDefaults
import com.contaapp.android.ui.theme.ContaSpacing
import com.contaapp.android.ui.theme.ContaRadius
import androidx.compose.ui.res.stringResource
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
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
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.contaapp.android.ContaUiState
import com.contaapp.android.R

@Composable
fun MoreScreen(
    state: ContaUiState,
    onOpen: (Tab) -> Unit,
    onOpenResult: (MoreSearchResult) -> Unit = { onOpen(it.tab) }
) {
    var query by remember { mutableStateOf("") }
    val pendingMovements = state.movements.count { !it.reviewed }
    val debtWarnings = state.debtDetails.visibleDebtDetails().count { it.isDebtAlert() }
    val insuranceWarnings = state.expiringInsurances.visibleInsurancePolicies().count { insuranceUrgency(it.renewalDate ?: it.endDate) != InsuranceUrgency.Future }
    val searchResults = remember(query, state) { globalSearchResults(query, state) }
    LazyColumn(
        modifier = Modifier.fillMaxSize().padding(ContaSpacing.lg),
        verticalArrangement = Arrangement.spacedBy(ContaSpacing.md)
    ) {
        item { SectionHeader(stringResource(R.string.more_mas_opciones), "navegación completa") }
        item {
            MoreExecutiveCard(
                balance = money(state.dashboard?.totalBalance ?: 0.0, state.privacyMode),
                pending = pendingMovements,
                alerts = debtWarnings + insuranceWarnings,
                cacheTtlMinutes = state.cacheTtlMinutes
            )
        }
        item {
            GlobalSearchCard(
                query = query,
                onQuery = { query = it },
                resultCount = searchResults.size
            )
        }
        if (query.isNotBlank()) {
            items(searchResults.take(25)) { result ->
                MoreSearchResultRow(result = result, onOpen = onOpenResult)
            }
            item { EmptyHint(searchResults.isEmpty(), "No hay coincidencias en la caché actual.") }
        }
        item { SectionTitle(stringResource(R.string.more_analisis_y_operaciones)) }
        item {
            val tiles = listOf(
                BentoTileSpec(Tab.Notifications, "Avisos", "${state.unreadNotificationsCount} sin leer", Color(0xFFFF7B7B)),
                BentoTileSpec(Tab.Insights, "Análisis", "FX y salud", Color(0xFFA78BFA)),
                BentoTileSpec(Tab.Budgets, "Presupuestos", "${state.budgets.size} planes", Color(0xFF1FD6A8)),
                BentoTileSpec(Tab.Savings, "Ahorro", "${state.savings.goals.size} metas", Color(0xFF38BDF8)),
                BentoTileSpec(Tab.Agenda, "Agenda", "Calendario", Color(0xFFFBBF24)),
                BentoTileSpec(Tab.Debt, "Deuda", "$debtWarnings alertas", Color(0xFFFB923C)),
                BentoTileSpec(Tab.Insurance, "Seguros", "$insuranceWarnings prox.", Color(0xFF2DD4BF)),
                BentoTileSpec(Tab.Rentals, "Alquileres", "${state.rentalProperties.size} inmuebles", Color(0xFF4ADE80)),
                BentoTileSpec(Tab.Charts, "Gráficas", "Tendencias", Color(0xFF74B9FF)),
                BentoTileSpec(Tab.Settings, "Ajustes", "Seguridad", Color(0xFF94A3B8))
            )
            Column(verticalArrangement = Arrangement.spacedBy(ContaSpacing.sm)) {
                tiles.chunked(2).forEach { pair ->
                    Row(horizontalArrangement = Arrangement.spacedBy(ContaSpacing.sm), modifier = Modifier.fillMaxWidth()) {
                        pair.forEach { spec ->
                            MoreBentoTile(spec = spec, onClick = { onOpen(spec.tab) }, modifier = Modifier.weight(1f))
                        }
                    }
                }
            }
        }
    }
}

@Composable
fun MoreExecutiveCard(balance: String, pending: Int, alerts: Int, cacheTtlMinutes: Int) {
    val heroBrush = Brush.linearGradient(
        listOf(Color(0xFF06312E), Color(0xFF0A203A), Color(0xFF0C1524))
    )
    Card(
        colors = CardDefaults.cardColors(containerColor = Color.Transparent),
        elevation = CardDefaults.cardElevation(defaultElevation = 6.dp),
        border = androidx.compose.foundation.BorderStroke(1.dp, Color(0xFF1FD6A8).copy(alpha = 0.36f)),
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
            Row(horizontalArrangement = Arrangement.spacedBy(ContaSpacing.md), verticalAlignment = Alignment.CenterVertically) {
                Box(
                    Modifier
                        .size(52.dp)
                        .background(Color(0xFF1FD6A8).copy(alpha = 0.16f), RoundedCornerShape(ContaRadius.lg))
                        .border(1.dp, Color(0xFF1FD6A8).copy(alpha = 0.36f), RoundedCornerShape(ContaRadius.lg)),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(painterResource(R.drawable.ic_brand_mark), contentDescription = null, tint = Color.Unspecified, modifier = Modifier.size(40.dp))
                }
                Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(3.dp)) {
                    Text(stringResource(R.string.more_contaapp_executive), color = Color.White, fontWeight = FontWeight.Black)
                    Text(stringResource(R.string.more_vista_financiera_protegida_y_cachead), color = Color.White.copy(alpha = 0.72f), style = MaterialTheme.typography.bodySmall)
                }
                Column(horizontalAlignment = Alignment.End, verticalArrangement = Arrangement.spacedBy(2.dp)) {
                    Text(stringResource(R.string.more_balance).uppercase(), color = Color.White.copy(alpha = 0.68f), style = MaterialTheme.typography.labelSmall)
                    Text(
                        balance,
                        color = Color(0xFF2EE8B6),
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Black,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
            }
            Row(horizontalArrangement = Arrangement.spacedBy(ContaSpacing.sm), modifier = Modifier.fillMaxWidth()) {
                DarkMiniMetric(stringResource(R.string.more_pendientes), pending.toString(), Color(0xFFFBBF24), Modifier.weight(1f))
                DarkMiniMetric(stringResource(R.string.more_avisos), alerts.toString(), Color(0xFFFF8A80), Modifier.weight(1f))
                DarkMiniMetric(stringResource(R.string.more_cache), ttlLabel(cacheTtlMinutes), Color(0xFF74B9FF), Modifier.weight(1f))
            }
        }
    }
}

@Composable
fun MoreCompactMetric(title: String, value: String, modifier: Modifier = Modifier) {
    Box(
        modifier
            .background(MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.62f), RoundedCornerShape(ContaRadius.md))
            .padding(horizontal = ContaSpacing.md, vertical = ContaSpacing.sm)
    ) {
        Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
            Text(title, color = MaterialTheme.colorScheme.onSurfaceVariant, style = MaterialTheme.typography.labelSmall, maxLines = 1)
            Text(value, color = MaterialTheme.colorScheme.onSurface, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Black, maxLines = 1)
        }
    }
}

@Composable
fun GlobalSearchCard(query: String, onQuery: (String) -> Unit, resultCount: Int) {
    Card(
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        elevation = ContaCardDefaults.elevation(), border = ContaCardDefaults.border(),
        shape = RoundedCornerShape(ContaRadius.xl),
        modifier = Modifier.fillMaxWidth()
    ) {
        Column(Modifier.padding(ContaSpacing.md), verticalArrangement = Arrangement.spacedBy(ContaSpacing.xs)) {
            OutlinedTextField(
                value = query,
                onValueChange = onQuery,
                leadingIcon = { Text("🔍", style = MaterialTheme.typography.bodyLarge) },
                trailingIcon = if (query.isNotEmpty()) {
                    {
                        androidx.compose.material3.IconButton(onClick = { onQuery("") }) {
                            Text("✕", color = MaterialTheme.colorScheme.onSurfaceVariant, fontWeight = FontWeight.Bold)
                        }
                    }
                } else null,
                placeholder = { Text(stringResource(R.string.more_buscar_en_toda_la_cache)) },
                singleLine = true,
                shape = RoundedCornerShape(50),
                modifier = Modifier.fillMaxWidth()
            )
            Text(
                if (query.isBlank()) "Movimientos, cuentas, deuda, seguros, alquileres y agenda" else "$resultCount coincidencias encontradas",
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                style = MaterialTheme.typography.labelSmall,
                modifier = Modifier.padding(horizontal = ContaSpacing.xs)
            )
        }
    }
}

@Composable
fun MoreSearchResultRow(result: MoreSearchResult, onOpen: (MoreSearchResult) -> Unit) {
    Card(
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        elevation = ContaCardDefaults.elevation(), border = ContaCardDefaults.border(),
        shape = RoundedCornerShape(ContaRadius.lg),
        modifier = Modifier.fillMaxWidth().clickable { onOpen(result) }
    ) {
        Row(
            Modifier.fillMaxWidth().padding(ContaSpacing.md),
            horizontalArrangement = Arrangement.spacedBy(ContaSpacing.sm),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Box(
                Modifier.size(40.dp).background(MaterialTheme.colorScheme.primary.copy(alpha = 0.14f), CircleShape),
                contentAlignment = Alignment.Center
            ) {
                Icon(painterResource(result.tab.iconRes), contentDescription = null, tint = MaterialTheme.colorScheme.primary, modifier = Modifier.size(19.dp))
            }
            Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                Text(result.title, color = MaterialTheme.colorScheme.onSurface, fontWeight = FontWeight.Bold, maxLines = 1, overflow = TextOverflow.Ellipsis)
                Text(result.detail, color = MaterialTheme.colorScheme.onSurfaceVariant, style = MaterialTheme.typography.bodySmall, maxLines = 1, overflow = TextOverflow.Ellipsis)
            }
            StatusChip(result.type, MaterialTheme.colorScheme.primary)
            Text(
                "›",
                color = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.6f),
                style = MaterialTheme.typography.titleLarge,
                fontWeight = FontWeight.Bold
            )
        }
    }
}

data class MoreSearchResult(
    val title: String,
    val detail: String,
    val type: String,
    val tab: Tab,
    val targetId: String? = null
)

fun globalSearchResults(query: String, state: ContaUiState): List<MoreSearchResult> {
    val term = query.trim()
    if (term.isBlank()) return emptyList()
    fun String?.matchesTerm() = this?.contains(term, ignoreCase = true) == true
    return buildList {
        state.movements.filter {
            it.description.matchesTerm() || it.categoryName.matchesTerm() || it.accountName.matchesTerm()
        }.take(8).forEach {
            add(MoreSearchResult(it.description, "${it.date.take(10)} · ${it.categoryName ?: it.type} · ${money(it.amount, state.privacyMode)}", "Mov", Tab.Movements, it.id))
        }
        state.accounts.filter {
            it.accountName.matchesTerm() || it.bankName.matchesTerm()
        }.take(6).forEach {
            add(MoreSearchResult(it.accountName, "${it.bankName} · ${money(it.balance, state.privacyMode, it.currency)}", "Cuenta", Tab.Accounts, it.id))
        }
        state.debtDetails.visibleDebtDetails().filter {
            it.name.matchesTerm() || it.entity.matchesTerm() || it.type.matchesTerm()
        }.take(6).forEach {
            add(MoreSearchResult(it.name, "${it.source} · ${it.entity} · ${money(it.pendingAmount, state.privacyMode)}", "Deuda", Tab.Debt, it.id))
        }
        state.expiringInsurances.visibleInsurancePolicies().filter {
            it.name.matchesTerm() || it.company.matchesTerm() || it.type.matchesTerm()
        }.take(6).forEach {
            add(MoreSearchResult(it.name.ifBlank { "Seguro" }, "${it.company ?: it.type} · ${money(it.annualPremium, state.privacyMode)}", "Seguro", Tab.Insurance, it.id))
        }
        state.rentalProperties.filter {
            it.name.matchesTerm()
        }.take(6).forEach {
            add(MoreSearchResult(it.name, "Cashflow ${money(it.profit, state.privacyMode)} · ${percent(it.profitability)}", "Alquiler", Tab.Rentals, it.id))
        }
        state.calendarMonth?.days.orEmpty()
            .flatMap { it.events }
            .filter { it.label.matchesTerm() || it.type.matchesTerm() }
            .take(6)
            .forEach {
                add(MoreSearchResult(it.label, "${it.date.take(10)} · ${money(if (it.direction == "income") kotlin.math.abs(it.amount) else -kotlin.math.abs(it.amount), state.privacyMode)}", "Agenda", Tab.Agenda, it.id))
            }
        state.budgets.filter {
            it.name.matchesTerm() || it.tag.matchesTerm()
        }.take(6).forEach {
            add(MoreSearchResult(it.name, "${money(it.totalSpent, state.privacyMode)} / ${money(it.totalBudgeted, state.privacyMode)}", "Presup.", Tab.Budgets, it.id))
        }
        state.savings.goals.filter {
            it.name.matchesTerm() || it.accountName.matchesTerm()
        }.take(6).forEach {
            add(MoreSearchResult(it.name, "${money(it.saved, state.privacyMode, it.currency)} / ${money(it.targetAmount, state.privacyMode, it.currency)} (${percent(it.percentage)})", "Ahorro", Tab.Savings, it.id))
        }
    }
}

private data class BentoTileSpec(
    val tab: Tab,
    val title: String,
    val subtitle: String,
    val accent: Color
)

@Composable
private fun MoreBentoTile(spec: BentoTileSpec, onClick: () -> Unit, modifier: Modifier = Modifier) {
    val haptic = androidx.compose.ui.platform.LocalHapticFeedback.current
    Card(
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        elevation = ContaCardDefaults.elevation(),
        border = ContaCardDefaults.accentBorder(spec.accent),
        shape = RoundedCornerShape(22.dp),
        modifier = modifier.clickable {
            haptic.performHapticFeedback(androidx.compose.ui.hapticfeedback.HapticFeedbackType.TextHandleMove)
            onClick()
        }
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .background(
                    Brush.linearGradient(
                        listOf(spec.accent.copy(alpha = 0.10f), Color.Transparent)
                    ),
                    RoundedCornerShape(22.dp)
                )
                .padding(ContaSpacing.md),
            verticalArrangement = Arrangement.spacedBy(ContaSpacing.sm)
        ) {
            Box(
                Modifier
                    .size(42.dp)
                    .background(spec.accent.copy(alpha = 0.18f), CircleShape)
                    .border(1.dp, spec.accent.copy(alpha = 0.36f), CircleShape),
                contentAlignment = Alignment.Center
            ) {
                Icon(painterResource(spec.tab.iconRes), contentDescription = null, tint = spec.accent, modifier = Modifier.size(20.dp))
            }
            Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                Text(spec.title, color = MaterialTheme.colorScheme.onSurface, fontWeight = FontWeight.Bold, maxLines = 1, overflow = TextOverflow.Ellipsis)
                Text(spec.subtitle, color = spec.accent, style = MaterialTheme.typography.labelSmall, fontWeight = FontWeight.SemiBold, maxLines = 1, overflow = TextOverflow.Ellipsis)
            }
        }
    }
}

@Composable
fun MoreRow(tab: Tab, detail: String, onOpen: (Tab) -> Unit) {
    Card(
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        elevation = ContaCardDefaults.elevation(), border = ContaCardDefaults.border(),
        shape = RoundedCornerShape(ContaRadius.lg),
        modifier = Modifier.fillMaxWidth().clickable { onOpen(tab) }
    ) {
        Row(
            Modifier.fillMaxWidth().padding(ContaSpacing.md),
            horizontalArrangement = Arrangement.spacedBy(ContaSpacing.md),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Box(
                Modifier.size(44.dp).background(MaterialTheme.colorScheme.primary.copy(alpha = 0.12f), RoundedCornerShape(ContaRadius.md)),
                contentAlignment = Alignment.Center
            ) {
                Icon(painterResource(tab.iconRes), contentDescription = null, tint = MaterialTheme.colorScheme.primary)
            }
            Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(3.dp)) {
                Text(tab.label, color = MaterialTheme.colorScheme.onSurface, fontWeight = FontWeight.Bold)
                Text(detail, color = MaterialTheme.colorScheme.onSurfaceVariant, style = MaterialTheme.typography.bodySmall, maxLines = 1, overflow = TextOverflow.Ellipsis)
            }
            Text(">", color = MaterialTheme.colorScheme.onSurfaceVariant, fontWeight = FontWeight.Bold)
        }
    }
}


private fun ttlLabel(minutes: Int): String = if (minutes >= 60 && minutes % 60 == 0) "${minutes / 60}h" else "${minutes}m"
