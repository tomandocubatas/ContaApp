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
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.layout.heightIn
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
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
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
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.contaapp.android.ContaUiState
import com.contaapp.android.R
import com.contaapp.android.ui.theme.amountHero
import com.contaapp.android.ui.theme.amountMedium
import com.contaapp.android.core.settings.AppPreferencesStore
import com.contaapp.android.data.MovementFilters
import com.contaapp.android.domain.BankAccountBalance
import com.contaapp.android.domain.CalendarEvent
import com.contaapp.android.domain.CategoryBreakdown
import com.contaapp.android.domain.DashboardSummary
import com.contaapp.android.domain.DebtDetail
import com.contaapp.android.domain.DebtSummary
import com.contaapp.android.domain.InsurancePolicy
import com.contaapp.android.domain.Movement
import java.time.LocalDate
import java.time.format.DateTimeFormatter
@Composable
fun HomeScreen(
    state: ContaUiState,
    onMovementFiltersChanged: (MovementFilters) -> Unit,
    onNavigate: (Tab) -> Unit = {},
    isSyncing: Boolean = false
) {
    var selectedMovement by remember { mutableStateOf<Movement?>(null) }
    val context = LocalContext.current
    val preferencesStore = remember(context) { AppPreferencesStore(context) }
    var period by remember {
        mutableStateOf(
            runCatching { QuickRange.valueOf(preferencesStore.getString("homePeriod", QuickRange.ThisMonth.name)) }
                .getOrDefault(QuickRange.ThisMonth)
        )
    }
    LaunchedEffect(period) {
        val dates = period.toDates()
        onMovementFiltersChanged(MovementFilters(dateFrom = dates?.first, dateTo = dates?.second))
    }

    BoxWithConstraints(Modifier.fillMaxSize()) {
        val isTablet = maxWidth >= 760.dp
        val dashboard = state.dashboard

        LazyColumn(
            modifier = Modifier
                .fillMaxSize()
                .padding(if (isTablet) 24.dp else 16.dp),
            verticalArrangement = Arrangement.spacedBy(ContaSpacing.md)
        ) {
            item {
                val hour = remember { java.time.LocalTime.now().hour }
                val greeting = when (hour) {
                    in 6..12 -> "☀️ Buenos días"
                    in 13..19 -> "🌤️ Buenas tardes"
                    else -> "🌙 Buenas noches"
                }
                val firstName = state.userName.trim().substringBefore(" ").takeIf { it.isNotBlank() }
                val dateLabel = remember {
                    LocalDate.now()
                        .format(DateTimeFormatter.ofPattern("EEEE, d 'de' MMMM", java.util.Locale("es", "ES")))
                        .replaceFirstChar { it.uppercase() }
                }
                Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                    Text(
                        if (firstName != null) "$greeting, $firstName" else greeting,
                        color = MaterialTheme.colorScheme.onBackground,
                        style = MaterialTheme.typography.titleLarge,
                        fontWeight = FontWeight.ExtraBold
                    )
                    Text(
                        dateLabel,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        style = MaterialTheme.typography.labelMedium
                    )
                }
            }
            item {
                PremiumPeriodSelector(
                    selected = period,
                    onSelected = {
                        period = it
                        preferencesStore.setString("homePeriod", it.name)
                    },
                    title = stringResource(R.string.home_vista_financiera),
                    detail = "Cambia periodo sin salir del dashboard"
                )
            }
            item { HomeAttentionSection(state = state, isTablet = isTablet, onNavigate = onNavigate) }
            item {
                if (dashboard == null) {
                    if (state.isLoading) {
                        SkeletonCard(lines = 4)
                    } else {
                        WelcomeEmptyState(state.error)
                    }
                } else {
                    Box(Modifier.syncingDim(isSyncing)) { HomeHeroDashboard(dashboard, state.privacyMode) }
                }
            }
            item { HomeShortcuts(onNavigate) }
            item {
                Box(Modifier.syncingDim(isSyncing)) {
                    HomeQuickMetrics(dashboard, state.privacyMode, isTablet, state.debtDetails.visibleDebtDetails().sumOf { it.pendingAmount }, state.movements.count { !it.reviewed })
                }
            }
            item {
                HomePeriodComparisonCard(state)
            }
            if (dashboard != null) {
                item {
                    FinancialLineChart(
                        title = stringResource(R.string.home_ingresos_vs_gastos),
                        subtitle = stringResource(R.string.home_tendencia_estimada),
                        values = executiveTrend(dashboard.income, dashboard.expense, dashboard.net),
                        color = ExecutiveBlue,
                        hidden = state.privacyMode
                    )
                }
            }
            item {
                if (isTablet && dashboard != null) {
                    Row(horizontalArrangement = Arrangement.spacedBy(ContaSpacing.md), modifier = Modifier.fillMaxWidth()) {
                        FinancialPulseCard(dashboard, state.privacyMode, Modifier.weight(1f))
                        CategoryRankingCard(
                            title = stringResource(R.string.home_top_gastos),
                            categories = dashboard.expenseCategories,
                            hidden = state.privacyMode,
                            accent = ContaCoral,
                            modifier = Modifier.weight(1f)
                        )
                    }
                } else {
                    dashboard?.let {
                        FinancialPulseCard(it, state.privacyMode)
                    }
                }
            }
            if (!isTablet && dashboard != null) {
                item {
                    CategoryRankingCard(
                        title = stringResource(R.string.home_top_gastos),
                        categories = dashboard.expenseCategories,
                        hidden = state.privacyMode,
                        accent = ContaCoral
                    )
                }
            }
            item { HomeHealthCard(dashboard, state) }
            item {
                HomeAgendaCard(state)
            }
            item { SectionHeader(stringResource(R.string.home_actividad_reciente), "${state.movements.size} mov.") }
            items(
                state.movements.take(if (isTablet) 8 else 5),
                key = { it.id.ifBlank { "${it.date}-${it.description}-${it.amount}" } }
            ) { movement ->
                WalletMovementRow(
                    movement = movement,
                    hidden = state.privacyMode,
                    categories = state.categories,
                    accounts = state.accounts,
                    debts = state.debtDetails,
                    insurances = state.expiringInsurances,
                    onClick = { selectedMovement = movement }
                )
            }
        }
    }

    selectedMovement?.let { movement ->
        MovementDetailSheet(
            movement = movement,
            hidden = state.privacyMode,
            categories = state.categories,
            accounts = state.accounts,
            debts = state.debtDetails,
            insurances = state.expiringInsurances,
            onDismiss = { selectedMovement = null }
        )
    }
}

@Composable
fun HomeAgendaCard(state: ContaUiState) {
    val today = LocalDate.now().toString()
    val entries = state.calendarMonth?.days
        .orEmpty()
        .flatMap { it.events }
        .filter { it.date >= today }
        .sortedBy { it.date }
        .take(5)
        .map { it.toAgendaEntry() }
    if (entries.isEmpty()) return
    Card(
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        elevation = ContaCardDefaults.elevation(), border = ContaCardDefaults.border(),
        shape = RoundedCornerShape(ContaRadius.xl),
        modifier = Modifier.fillMaxWidth()
    ) {
        Column(Modifier.padding(ContaSpacing.lg), verticalArrangement = Arrangement.spacedBy(ContaSpacing.md)) {
            SectionHeader(stringResource(R.string.home_agenda_financiera), "${entries.size} proximos hitos")
            entries.forEach { entry ->
                AgendaRow(entry, state.privacyMode)
            }
        }
    }
}

data class AgendaEntry(
    val title: String,
    val typeLabel: String,
    val amount: Double,
    val date: String,
    @DrawableRes val iconRes: Int,
    val accent: Color
)

@Composable
fun AgendaRow(entry: AgendaEntry, hidden: Boolean) {
    Row(
        Modifier.fillMaxWidth().padding(vertical = 2.dp),
        horizontalArrangement = Arrangement.spacedBy(ContaSpacing.sm),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Box(
            Modifier
                .size(42.dp)
                .background(entry.accent.copy(alpha = 0.14f), CircleShape)
                .border(0.8.dp, entry.accent.copy(alpha = 0.28f), CircleShape),
            contentAlignment = Alignment.Center
        ) {
            Icon(painterResource(entry.iconRes), contentDescription = null, tint = entry.accent, modifier = Modifier.size(20.dp))
        }
        Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
            Text(entry.title.privacySafeTitle(hidden), color = MaterialTheme.colorScheme.onSurface, fontWeight = FontWeight.Bold, maxLines = 1, overflow = TextOverflow.Ellipsis)
            Text("${entry.typeLabel} · ${signedMoney(entry.amount, hidden)}", color = MaterialTheme.colorScheme.onSurfaceVariant, style = MaterialTheme.typography.bodySmall, maxLines = 1, overflow = TextOverflow.Ellipsis)
        }
        StatusChip(entry.date, entry.accent)
    }
}

@Composable
fun HomePeriodComparisonCard(state: ContaUiState) {
    val dashboard = state.dashboard ?: return
    val series = state.charts.financialSeries
    val periodLabel = if (series.size >= 2) {
        "${series.first().label.toAxisLabel()} → ${series.last().label.toAxisLabel()}"
    } else {
        "Periodo actual"
    }
    val totalFlow = (dashboard.income + dashboard.expense).takeIf { it > 0.0 } ?: 1.0
    val incomeShare = (dashboard.income / totalFlow).coerceIn(0.0, 1.0)
    Card(
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        elevation = ContaCardDefaults.elevation(), border = ContaCardDefaults.border(),
        shape = RoundedCornerShape(ContaRadius.xl),
        modifier = Modifier.fillMaxWidth()
    ) {
        Column(Modifier.padding(ContaSpacing.lg), verticalArrangement = Arrangement.spacedBy(ContaSpacing.md)) {
            SectionHeader(stringResource(R.string.home_resumen_del_periodo), periodLabel)
            Row(horizontalArrangement = Arrangement.spacedBy(ContaSpacing.sm), modifier = Modifier.fillMaxWidth()) {
                ComparisonMetric(stringResource(R.string.home_ingresos), dashboard.income, ContaIncome, state.privacyMode, Modifier.weight(1f))
                ComparisonMetric(stringResource(R.string.home_gastos), dashboard.expense, ContaExpense, state.privacyMode, Modifier.weight(1f))
                ComparisonMetric(stringResource(R.string.home_balance), dashboard.net, if (dashboard.net >= 0.0) ContaIncome else ContaDanger, state.privacyMode, Modifier.weight(1f))
            }
            ProgressBar(progress = incomeShare, color = if (dashboard.net >= 0.0) ContaIncome else ContaExpense)
        }
    }
}

@Composable
private fun CalendarEvent.toAgendaEntry(): AgendaEntry {
    val accent = when {
        direction == "income" -> ContaIncome
        type == "loan" || type == "financing" -> ExecutiveBlue
        type == "insurance" -> ContaAmber
        else -> ContaCoral
    }
    val icon = when (type) {
        "loan", "financing" -> R.drawable.ic_credit_card
        "insurance" -> R.drawable.ic_shield
        "recurring" -> R.drawable.ic_refresh
        else -> R.drawable.ic_calendar
    }
    val typeLabel = when (type) {
        "loan" -> "Prestamo"
        "financing" -> "Financiacion"
        "insurance" -> "Seguro"
        "recurring" -> "Recurrente"
        else -> "Evento"
    }
    val signed = if (direction == "income") kotlin.math.abs(amount) else -kotlin.math.abs(amount)
    return AgendaEntry(
        title = label,
        typeLabel = typeLabel,
        amount = signed,
        date = date.take(10),
        iconRes = icon,
        accent = accent
    )
}

private fun String.privacySafeTitle(hidden: Boolean): String {
    if (!hidden) return this
    return replace(Regex("""[-+]?\d{1,3}(?:[.\s]\d{3})*(?:,\d+)?\s*€|[-+]?\d+(?:[,.]\d+)?\s*€"""), "•••• €")
}

@Composable
fun ComparisonMetric(title: String, value: Double, color: Color, hidden: Boolean, modifier: Modifier = Modifier, valueText: String? = null) {
    Column(
        modifier
            .background(color.copy(alpha = 0.09f), RoundedCornerShape(ContaRadius.lg))
            .border(0.8.dp, color.copy(alpha = 0.24f), RoundedCornerShape(ContaRadius.lg))
            .padding(ContaSpacing.md),
        verticalArrangement = Arrangement.spacedBy(ContaSpacing.xs)
    ) {
        Text(title, color = MaterialTheme.colorScheme.onSurfaceVariant, style = MaterialTheme.typography.labelSmall, maxLines = 1)
        FitText(
            valueText ?: money(value, hidden),
            color = color,
            style = MaterialTheme.typography.amountMedium,
            fontWeight = FontWeight.Black
        )
    }
}

@Composable
fun HomePeriodCombo(period: QuickRange, onPeriod: (QuickRange) -> Unit) {
    var expanded by remember { mutableStateOf(false) }
    Card(
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        elevation = ContaCardDefaults.elevation(), border = ContaCardDefaults.border(),
        shape = RoundedCornerShape(ContaRadius.xl),
        modifier = Modifier.fillMaxWidth()
    ) {
        Row(
            modifier = Modifier.fillMaxWidth().clickable { expanded = true }.padding(horizontal = ContaSpacing.lg, vertical = ContaSpacing.md),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(ContaSpacing.sm), modifier = Modifier.weight(1f)) {
                Box(
                    Modifier.size(38.dp).background(MaterialTheme.colorScheme.primary.copy(alpha = 0.14f), RoundedCornerShape(ContaRadius.md)),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(painterResource(R.drawable.ic_credit_card), contentDescription = null, tint = MaterialTheme.colorScheme.primary, modifier = Modifier.size(20.dp))
                }
                Column {
                    Text(stringResource(R.string.home_vista_financiera), color = MaterialTheme.colorScheme.onSurfaceVariant, style = MaterialTheme.typography.labelMedium)
                    Text(period.homeLabel(), color = MaterialTheme.colorScheme.onSurface, fontWeight = FontWeight.Bold)
                }
            }
            Text(stringResource(R.string.home_v), color = MaterialTheme.colorScheme.onSurfaceVariant, fontWeight = FontWeight.Black)
            DropdownMenu(expanded = expanded, onDismissRequest = { expanded = false }) {
                QuickRange.entries.forEach { option ->
                    DropdownMenuItem(
                        text = { Text(option.homeLabel()) },
                        onClick = {
                            onPeriod(option)
                            expanded = false
                        },
                        leadingIcon = { Icon(painterResource(R.drawable.ic_credit_card), contentDescription = null) }
                    )
                }
            }
        }
    }
}

@Composable
fun HomeHeroDashboard(dashboard: DashboardSummary, hidden: Boolean) {
    val netColor = if (dashboard.net >= 0.0) Color(0xFF2EE8B6) else Color(0xFFFF8A80)
    val heroBrush = Brush.linearGradient(
        colors = listOf(
            Color(0xFF063430),
            Color(0xFF0A223D),
            Color(0xFF0D172B)
        )
    )
    val totalFlow = (dashboard.income + dashboard.expense).coerceAtLeast(1.0)
    val incomeRatio = (dashboard.income / totalFlow).toFloat().coerceIn(0.05f, 0.95f)

    Card(
        colors = CardDefaults.cardColors(containerColor = Color.Transparent),
        shape = RoundedCornerShape(26.dp),
        border = androidx.compose.foundation.BorderStroke(1.dp, Color(0xFF2EE8B6).copy(alpha = 0.35f)),
        elevation = CardDefaults.cardElevation(defaultElevation = 8.dp),
        modifier = Modifier.fillMaxWidth()
    ) {
        Box(
            Modifier
                .fillMaxWidth()
                .background(heroBrush, RoundedCornerShape(26.dp))
        ) {
            Canvas(Modifier.matchParentSize()) {
                drawCircle(
                    color = Color(0xFF1FD6A8).copy(alpha = 0.14f),
                    radius = size.minDimension * 0.72f,
                    center = androidx.compose.ui.geometry.Offset(size.width * 0.95f, size.height * 0.05f)
                )
                drawCircle(
                    color = Color(0xFF4F8BFF).copy(alpha = 0.12f),
                    radius = size.minDimension * 0.55f,
                    center = androidx.compose.ui.geometry.Offset(size.width * 0.05f, size.height * 0.98f)
                )
            }
            Column(
                Modifier.padding(20.dp),
                verticalArrangement = Arrangement.spacedBy(ContaSpacing.md)
            ) {
                Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.Top) {
                    Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                        Text(
                            stringResource(R.string.home_balance_disponible).uppercase(),
                            color = Color.White.copy(alpha = 0.68f),
                            style = MaterialTheme.typography.labelSmall,
                            fontWeight = FontWeight.Bold
                        )
                        Text(
                            money(dashboard.totalBalance, hidden),
                            color = Color.White,
                            style = MaterialTheme.typography.amountHero,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                    StatusChip(
                        signedMoney(dashboard.net, hidden),
                        netColor
                    )
                }

                // Barra proporcional Ingresos vs Gastos
                Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                        Text(
                            "↑ ${money(dashboard.income, hidden)}",
                            color = Color(0xFF2EE8B6),
                            style = MaterialTheme.typography.labelMedium,
                            fontWeight = FontWeight.Bold
                        )
                        Text(
                            "↓ ${money(dashboard.expense, hidden)}",
                            color = Color(0xFFFF8A80),
                            style = MaterialTheme.typography.labelMedium,
                            fontWeight = FontWeight.Bold
                        )
                    }
                    Row(
                        Modifier
                            .fillMaxWidth()
                            .height(10.dp)
                            .background(Color.White.copy(alpha = 0.10f), RoundedCornerShape(50)),
                        horizontalArrangement = Arrangement.spacedBy(3.dp)
                    ) {
                        Box(
                            Modifier
                                .weight(incomeRatio)
                                .height(10.dp)
                                .background(Color(0xFF2EE8B6), RoundedCornerShape(50))
                        )
                        Box(
                            Modifier
                                .weight((1f - incomeRatio).coerceAtLeast(0.05f))
                                .height(10.dp)
                                .background(Color(0xFFFF8A80), RoundedCornerShape(50))
                        )
                    }
                }

                Row(horizontalArrangement = Arrangement.spacedBy(ContaSpacing.sm), modifier = Modifier.fillMaxWidth()) {
                    HeroMiniMetric(stringResource(R.string.home_neto), signedMoney(dashboard.net, hidden), netColor, Modifier.weight(1f))
                    HeroMiniMetric(stringResource(R.string.home_revisado), percent(dashboard.reviewedPct), Color(0xFF74B9FF), Modifier.weight(1f))
                    HeroMiniMetric(stringResource(R.string.home_categ), percent(dashboard.categorizedPct), Color(0xFFFBBF24), Modifier.weight(1f))
                }
            }
        }
    }
}

@Composable
fun HeroMiniMetric(label: String, value: String, color: Color, modifier: Modifier = Modifier) {
    Column(
        modifier.background(Color.White.copy(alpha = 0.12f), RoundedCornerShape(ContaRadius.md)).padding(ContaSpacing.sm),
        verticalArrangement = Arrangement.spacedBy(ContaSpacing.xs)
    ) {
        Text(label, color = Color.White.copy(alpha = 0.72f), style = MaterialTheme.typography.labelMedium)
        FitText(value, color = color, fontWeight = FontWeight.Black)
    }
}

@Composable
fun LightHeroMiniMetric(label: String, value: String, color: Color, modifier: Modifier = Modifier) {
    Column(
        modifier
            .background(MaterialTheme.colorScheme.surface.copy(alpha = 0.84f), RoundedCornerShape(ContaRadius.lg))
            .padding(horizontal = ContaSpacing.md, vertical = ContaSpacing.sm),
        verticalArrangement = Arrangement.spacedBy(ContaSpacing.xs)
    ) {
        Text(label, color = MaterialTheme.colorScheme.onSurfaceVariant, style = MaterialTheme.typography.labelSmall)
        FitText(value, color = color, fontWeight = FontWeight.Black)
    }
}

@Composable
fun HomeQuickMetrics(dashboard: DashboardSummary?, hidden: Boolean, isTablet: Boolean, activeDebt: Double? = null, pendingReview: Int = 0) {
    val columns = if (isTablet) 4 else 2
    val metrics = listOf(
        ExecutiveMetricSpec("Ingresos", money(dashboard?.income ?: 0.0, hidden), "+ actividad", R.drawable.ic_bank, ContaIncome, listOf(2.0, 3.0, 3.4, 4.0, 4.8, 5.2)),
        ExecutiveMetricSpec("Gastos", money(dashboard?.expense ?: 0.0, hidden), "control mensual", R.drawable.ic_receipt, ContaExpense, listOf(3.0, 3.6, 3.1, 4.0, 3.8, 4.2)),
        ExecutiveMetricSpec("Deuda", money(activeDebt?.takeIf { it > 0.0 } ?: dashboard?.totalDebts ?: 0.0, hidden), "exposición", R.drawable.ic_credit_card, ContaDebt, listOf(5.0, 4.8, 4.6, 4.4, 4.1, 3.9)),
        ExecutiveMetricSpec(stringResource(R.string.home_pendientes), pendingReview.toString(), stringResource(R.string.home_movimientos_por_revisar), R.drawable.ic_shield, ExecutiveBlue, listOf(1.0, 2.0, 2.8, 3.4, 4.2, 5.0))
    )
    Column(verticalArrangement = Arrangement.spacedBy(ContaSpacing.sm)) {
        metrics.chunked(columns).forEach { row ->
            Row(horizontalArrangement = Arrangement.spacedBy(ContaSpacing.sm), modifier = Modifier.fillMaxWidth()) {
                row.forEach { metric ->
                    ExecutiveKpiCard(
                        title = metric.title,
                        value = metric.value,
                        detail = metric.detail,
                        iconRes = metric.icon,
                        color = metric.color,
                        sparkValues = if (isTablet) metric.spark else emptyList(),
                        modifier = Modifier.weight(1f)
                    )
                }
                repeat(columns - row.size) { Spacer(Modifier.weight(1f)) }
            }
        }
    }
}

data class ExecutiveMetricSpec(
    val title: String,
    val value: String,
    val detail: String,
    @DrawableRes val icon: Int,
    val color: Color,
    val spark: List<Double>
)

@Composable
fun WalletMetricCard(title: String, value: String, color: Color, modifier: Modifier = Modifier) {
    Card(
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        elevation = ContaCardDefaults.elevation(), border = ContaCardDefaults.border(),
        shape = RoundedCornerShape(ContaRadius.lg),
        modifier = modifier
    ) {
        Column(Modifier.padding(ContaSpacing.md), verticalArrangement = Arrangement.spacedBy(ContaSpacing.sm)) {
            Box(Modifier.size(28.dp).background(color.copy(alpha = 0.12f), RoundedCornerShape(ContaRadius.md)), contentAlignment = Alignment.Center) {
                Box(Modifier.size(9.dp).background(color, RoundedCornerShape(50)))
            }
            Text(title, color = MaterialTheme.colorScheme.onSurfaceVariant, style = MaterialTheme.typography.labelMedium)
            FitText(value, color = MaterialTheme.colorScheme.onSurface, fontWeight = FontWeight.Black)
        }
    }
}

@Composable
fun FinancialPulseCard(dashboard: DashboardSummary, hidden: Boolean, modifier: Modifier = Modifier) {
    val activityTotal = (dashboard.income + dashboard.expense).takeIf { it > 0.0 } ?: 1.0
    val incomeProgress = dashboard.income / activityTotal
    val incomePct = (incomeProgress * 100.0).toInt().coerceIn(0, 100)
    Card(
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        elevation = ContaCardDefaults.elevation(), border = ContaCardDefaults.border(),
        shape = RoundedCornerShape(ContaRadius.xl),
        modifier = modifier.fillMaxWidth()
    ) {
        Column(Modifier.padding(ContaSpacing.lg), verticalArrangement = Arrangement.spacedBy(ContaSpacing.md)) {
            SectionHeader(stringResource(R.string.home_pulso_financiero), "$incomePct% ingresos")
            Row(horizontalArrangement = Arrangement.spacedBy(ContaSpacing.xs), modifier = Modifier.fillMaxWidth()) {
                Box(Modifier.weight(incomeProgress.toFloat().coerceAtLeast(0.08f)).height(10.dp).background(ContaIncome, RoundedCornerShape(50)))
                Box(Modifier.weight((1.0 - incomeProgress).toFloat().coerceAtLeast(0.08f)).height(10.dp).background(ContaExpense, RoundedCornerShape(50)))
            }
            Row(horizontalArrangement = Arrangement.spacedBy(ContaSpacing.sm), modifier = Modifier.fillMaxWidth()) {
                ComparisonMetric(stringResource(R.string.home_ingresos), dashboard.income, ContaIncome, hidden, Modifier.weight(1f))
                ComparisonMetric(stringResource(R.string.home_gastos), dashboard.expense, ContaExpense, hidden, Modifier.weight(1f))
            }
            androidx.compose.material3.HorizontalDivider(color = MaterialTheme.colorScheme.outline.copy(alpha = 0.14f))
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                Text(stringResource(R.string.home_neto_del_periodo), color = MaterialTheme.colorScheme.onSurfaceVariant, style = MaterialTheme.typography.labelLarge)
                Text(signedMoney(dashboard.net, hidden), color = if (dashboard.net >= 0.0) ContaIncome else ContaDanger, fontWeight = FontWeight.Black, style = MaterialTheme.typography.titleMedium)
            }
        }
    }
}

@Composable
fun PulseLine(label: String, value: String, color: Color, modifier: Modifier = Modifier) {
    Column(modifier, verticalArrangement = Arrangement.spacedBy(2.dp)) {
        Text(label, color = MaterialTheme.colorScheme.onSurfaceVariant, style = MaterialTheme.typography.labelMedium)
        FitText(value, color = color, fontWeight = FontWeight.Bold)
    }
}

fun executiveTrend(income: Double, expense: Double, net: Double): List<Double> {
    val base = (income - expense).takeIf { it != 0.0 } ?: net.takeIf { it != 0.0 } ?: 1.0
    return listOf(0.12, 0.22, 0.34, 0.42, 0.57, 0.63, 0.71, 0.82, 0.92, 1.0).mapIndexed { index, factor ->
        base * factor + (income * 0.025 * (index % 3))
    }
}

fun QuickRange.homeLabel(): String {
    return when (this) {
        QuickRange.All -> "Todo el histórico"
        QuickRange.Last30Days -> "Últimos 30 días"
        QuickRange.LastMonth -> "Mes pasado"
        QuickRange.ThisQuarter -> "Trimestre actual"
        QuickRange.ThisYear -> "Año actual"
        QuickRange.LastYear -> "Año pasado"
        QuickRange.ThisMonth -> "Mes actual"
    }
}

fun QuickRange.previousHomeRange(): QuickRange {
    return when (this) {
        QuickRange.ThisMonth -> QuickRange.LastMonth
        QuickRange.ThisQuarter -> QuickRange.LastMonth
        QuickRange.ThisYear -> QuickRange.ThisQuarter
        QuickRange.LastYear -> QuickRange.ThisYear
        QuickRange.LastMonth -> QuickRange.Last30Days
        QuickRange.Last30Days -> QuickRange.All
        QuickRange.All -> QuickRange.ThisMonth
    }
}

fun QuickRange.nextHomeRange(): QuickRange {
    return when (this) {
        QuickRange.All -> QuickRange.Last30Days
        QuickRange.Last30Days -> QuickRange.LastMonth
        QuickRange.LastMonth -> QuickRange.ThisQuarter
        QuickRange.ThisQuarter -> QuickRange.ThisYear
        QuickRange.ThisYear -> QuickRange.LastYear
        QuickRange.LastYear -> QuickRange.ThisMonth
        QuickRange.ThisMonth -> QuickRange.All
    }
}

@Composable
fun HomeHealthCard(dashboard: DashboardSummary?, state: ContaUiState, modifier: Modifier = Modifier) {
    val pendingMovements = state.movements.count { !it.reviewed }
    val urgentDebt = state.debtDetails.visibleDebtDetails().count { it.isDebtAlert() }
    val score = ((dashboard?.reviewedPct ?: 0.0) * 0.45 + (dashboard?.categorizedPct ?: 0.0) * 0.35 + if (urgentDebt == 0) 20.0 else 5.0).coerceIn(0.0, 100.0)
    val color = when {
        score >= 75.0 -> ContaTeal
        score >= 45.0 -> ContaWarning
        else -> ContaDanger
    }
    val animatedSweep by androidx.compose.animation.core.animateFloatAsState(
        targetValue = (score / 100.0).toFloat() * 270f,
        animationSpec = androidx.compose.animation.core.tween(600),
        label = "home-health-gauge"
    )
    Card(
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        elevation = ContaCardDefaults.elevation(), border = ContaCardDefaults.accentBorder(color),
        shape = RoundedCornerShape(ContaRadius.xl),
        modifier = modifier.fillMaxWidth()
    ) {
        Row(
            Modifier.fillMaxWidth().padding(ContaSpacing.lg),
            horizontalArrangement = Arrangement.spacedBy(ContaSpacing.md),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Box(Modifier.size(62.dp), contentAlignment = Alignment.Center) {
                Canvas(Modifier.size(62.dp)) {
                    val stroke = Stroke(width = 7.dp.toPx(), cap = StrokeCap.Round)
                    val pad = stroke.width / 2f
                    val arcSize = Size(size.width - stroke.width, size.height - stroke.width)
                    drawArc(
                        color = color.copy(alpha = 0.16f),
                        startAngle = 135f,
                        sweepAngle = 270f,
                        useCenter = false,
                        topLeft = androidx.compose.ui.geometry.Offset(pad, pad),
                        size = arcSize,
                        style = stroke
                    )
                    drawArc(
                        color = color,
                        startAngle = 135f,
                        sweepAngle = animatedSweep,
                        useCenter = false,
                        topLeft = androidx.compose.ui.geometry.Offset(pad, pad),
                        size = arcSize,
                        style = stroke
                    )
                }
                Text(
                    "${score.toInt()}",
                    color = MaterialTheme.colorScheme.onSurface,
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.Black
                )
            }
            Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                    Text(stringResource(R.string.home_salud_financiera), color = MaterialTheme.colorScheme.onSurface, fontWeight = FontWeight.Bold)
                    StatusChip(percent(score), color)
                }
                Text(stringResource(R.string.home_pendientes_avisos, pendingMovements, urgentDebt), color = MaterialTheme.colorScheme.onSurfaceVariant, style = MaterialTheme.typography.bodySmall)
                ProgressBar(progress = score / 100.0, color = color)
            }
        }
    }
}

@Composable
fun HomeAttentionSection(state: ContaUiState, isTablet: Boolean, modifier: Modifier = Modifier, onNavigate: (Tab) -> Unit = {}) {
    val pendingMovements = state.movements.count { !it.reviewed }
    val urgentDebt = state.debtDetails.visibleDebtDetails().count { it.isDebtAlert() }
    val upcomingInsurance = state.expiringInsurances.visibleInsurancePolicies().count {
        val raw = it.renewalDate ?: it.endDate
        val date = raw?.take(10)?.let { value -> runCatching { LocalDate.parse(value) }.getOrNull() }
        date != null && !date.isBefore(LocalDate.now()) && !date.isAfter(LocalDate.now().plusDays(30))
    }

    val alerts = buildList<@Composable (Modifier) -> Unit> {
        if (pendingMovements > 0) add { m -> AttentionCard(stringResource(R.string.home_movimientos_pendientes), pendingMovements.toString(), "Revisa clasificación y estado", ContaWarning, m, onClick = { onNavigate(Tab.Movements) }) }
        if (urgentDebt > 0) add { m -> AttentionCard(stringResource(R.string.home_deudas_con_aviso), urgentDebt.toString(), "Vencidas o próximas a pago", ContaDanger, m, onClick = { onNavigate(Tab.Debt) }) }
        if (upcomingInsurance > 0) add { m -> AttentionCard(stringResource(R.string.home_seguros_proximos), upcomingInsurance.toString(), "Renovaciones a 30 días", ContaTeal, m, onClick = { onNavigate(Tab.Insurance) }) }
    }

    Column(modifier, verticalArrangement = Arrangement.spacedBy(ContaSpacing.sm)) {
        SectionHeader(stringResource(R.string.home_requiere_atencion), if (alerts.isEmpty()) "✨ al día" else "${alerts.size} avisos")
        if (alerts.isEmpty()) {
            AttentionCard("Sin avisos", "✨ OK", "No hay movimientos pendientes, deudas con aviso ni seguros próximos", ContaTeal)
        } else if (isTablet) {
            Row(horizontalArrangement = Arrangement.spacedBy(ContaSpacing.md), modifier = Modifier.fillMaxWidth()) {
                alerts.forEach { alert -> alert(Modifier.weight(1f)) }
            }
        } else {
            alerts.forEach { alert -> alert(Modifier) }
        }
    }
}

/** Atajos a las pantallas de uso más frecuente, bajo el resumen. */
@Composable
fun HomeShortcuts(onNavigate: (Tab) -> Unit) {
    val haptic = androidx.compose.ui.platform.LocalHapticFeedback.current
    val actions = listOf(
        Triple(Tab.Budgets, "Presupuestos", Color(0xFF1FD6A8)),
        Triple(Tab.Savings, "Ahorro", Color(0xFF38BDF8)),
        Triple(Tab.Insights, "Análisis", Color(0xFFA78BFA)),
        Triple(Tab.Agenda, "Agenda", Color(0xFFFBBF24))
    )
    Row(
        horizontalArrangement = Arrangement.SpaceBetween,
        modifier = Modifier
            .fillMaxWidth()
            .padding(vertical = ContaSpacing.xs)
    ) {
        actions.forEach { (tab, label, accent) ->
            Column(
                modifier = Modifier
                    .weight(1f)
                    .clickable {
                        haptic.performHapticFeedback(androidx.compose.ui.hapticfeedback.HapticFeedbackType.TextHandleMove)
                        onNavigate(tab)
                    },
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                Box(
                    modifier = Modifier
                        .size(54.dp)
                        .background(
                            Brush.linearGradient(listOf(accent.copy(alpha = 0.24f), accent.copy(alpha = 0.10f))),
                            CircleShape
                        )
                        .border(1.dp, accent.copy(alpha = 0.42f), CircleShape),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        painterResource(tab.iconRes),
                        contentDescription = label,
                        tint = accent,
                        modifier = Modifier.size(24.dp)
                    )
                }
                Text(
                    label,
                    color = MaterialTheme.colorScheme.onBackground,
                    style = MaterialTheme.typography.labelSmall,
                    fontWeight = FontWeight.SemiBold,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
        }
    }
}

@Composable
fun WelcomeEmptyState(error: String?) {
    Card(
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        shape = RoundedCornerShape(ContaRadius.md),
        elevation = ContaCardDefaults.elevation(), border = ContaCardDefaults.border(),
        modifier = Modifier.fillMaxWidth()
    ) {
        Column(Modifier.padding(ContaSpacing.lg), verticalArrangement = Arrangement.spacedBy(ContaSpacing.sm)) {
            Text(stringResource(R.string.home_preparando_tus_datos), style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.Bold)
            Text(
                "Cuando la API responda, aqui veras el balance, ingresos, gastos y movimientos recientes.",
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
    }
}



