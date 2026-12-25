@file:OptIn(androidx.compose.material3.ExperimentalMaterial3Api::class)

package com.contaapp.android.ui.screens

import androidx.compose.foundation.Canvas
import com.contaapp.android.ui.theme.ContaCardDefaults
import com.contaapp.android.ui.theme.ContaSpacing
import com.contaapp.android.ui.theme.ContaRadius
import androidx.compose.ui.res.stringResource
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.foundation.gestures.detectTapGestures
import kotlin.math.roundToInt
import androidx.compose.ui.draw.clip
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.foundation.gestures.detectHorizontalDragGestures
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.contaapp.android.ContaUiState
import com.contaapp.android.R
import com.contaapp.android.core.settings.AppPreferencesStore
import com.contaapp.android.data.MovementFilters
import com.contaapp.android.domain.CategoryBreakdown

@Composable
fun ChartsScreen(state: ContaUiState, onChartFiltersChanged: (MovementFilters) -> Unit) {
    val context = LocalContext.current
    val preferencesStore = remember(context) { AppPreferencesStore(context) }
    var range by remember {
        mutableStateOf(
            runCatching { QuickRange.valueOf(preferencesStore.getString("chartsPeriod", QuickRange.ThisMonth.name)) }
                .getOrDefault(QuickRange.ThisMonth)
        )
    }
    var dateFrom by remember { mutableStateOf("") }
    var dateTo by remember { mutableStateOf("") }
    var chartMode by remember { mutableStateOf(FinancialChartMode.Accumulated) }
    var section by remember {
        mutableStateOf(
            runCatching { ChartSection.valueOf(preferencesStore.getString("chartsSection", ChartSection.Summary.name)) }
                .getOrDefault(ChartSection.Summary)
        )
    }

    LaunchedEffect(range, dateFrom, dateTo) {
        val dates = range.toDates()
        onChartFiltersChanged(
            MovementFilters(
                dateFrom = dateFrom.takeIf { it.isNotBlank() } ?: dates?.first,
                dateTo = dateTo.takeIf { it.isNotBlank() } ?: dates?.second
            )
        )
    }

    BoxWithConstraints(Modifier.fillMaxSize()) {
        val isTablet = maxWidth >= 760.dp
        val charts = state.charts
        val financial = financialChart(charts.financialSeries, chartMode)
        val dashboard = state.dashboard

        LazyColumn(
            modifier = Modifier
                .fillMaxSize()
                .padding(if (isTablet) 24.dp else 16.dp),
            verticalArrangement = Arrangement.spacedBy(ContaSpacing.md)
        ) {
            item { SectionHeader(stringResource(R.string.charts_graficas), "evolucion economica") }
            item {
                ChartPeriodPanel(
                    range = range,
                    onRange = {
                        range = it
                        preferencesStore.setString("chartsPeriod", it.name)
                    },
                    dateFrom = dateFrom,
                    onDateFrom = { dateFrom = it },
                    dateTo = dateTo,
                    onDateTo = { dateTo = it },
                    chartMode = chartMode,
                    onChartMode = { chartMode = it }
                )
            }
            item {
                ChartSectionSelector(
                    section = section,
                    onSection = {
                        section = it
                        preferencesStore.setString("chartsSection", it.name)
                    }
                )
            }
            item {
                ChartsSummaryCard(state)
            }
            when (section) {
                ChartSection.Summary -> {
                    item {
                        FinancialEvolutionDashboardCard(
                            financial = financial,
                            chartMode = chartMode,
                            granularity = charts.granularity,
                            hidden = state.privacyMode
                        )
                    }
                    item {
                        QuickDistributionDashboardCard(dashboard, state.privacyMode)
                    }
                }
                ChartSection.Categories -> {
                    item {
                        CategoryPeriodDashboardCard(
                            expenses = dashboard?.expenseCategories.orEmpty(),
                            income = dashboard?.incomeCategories.orEmpty(),
                            hidden = state.privacyMode
                        )
                    }
                    item {
                        if (isTablet) {
                            Row(horizontalArrangement = Arrangement.spacedBy(ContaSpacing.md), modifier = Modifier.fillMaxWidth()) {
                                CategoryRankingCard(stringResource(R.string.charts_top_gastos), dashboard?.expenseCategories.orEmpty(), state.privacyMode, ContaExpense, Modifier.weight(1f))
                                CategoryRankingCard(stringResource(R.string.charts_top_ingresos), dashboard?.incomeCategories.orEmpty(), state.privacyMode, ContaIncome, Modifier.weight(1f))
                            }
                        } else {
                            Column(verticalArrangement = Arrangement.spacedBy(ContaSpacing.md)) {
                                CategoryRankingCard(stringResource(R.string.charts_top_gastos), dashboard?.expenseCategories.orEmpty(), state.privacyMode, ContaExpense)
                                CategoryRankingCard(stringResource(R.string.charts_top_ingresos), dashboard?.incomeCategories.orEmpty(), state.privacyMode, ContaIncome)
                            }
                        }
                    }
                    item {
                        HistoricalCategoriesDashboardCard(
                            incomeValues = charts.incomeTrend,
                            expenseValues = charts.expenseTrend,
                            hidden = state.privacyMode
                        )
                    }
                }
                ChartSection.Trends -> {
                    item {
                        ChartOrEmpty(
                            title = stringResource(R.string.charts_balance_en_cuentas),
                            subtitle = stringResource(R.string.charts_evolucion_del_patrimonio_bancario),
                            values = charts.balanceTrend.map { it.value },
                            labels = charts.balanceTrend.map { it.label.toAxisLabel() },
                            color = ExecutiveBlue,
                            hidden = state.privacyMode
                        )
                    }
                    item {
                        HistoricalCategoriesDashboardCard(
                            incomeValues = charts.incomeTrend,
                            expenseValues = charts.expenseTrend,
                            hidden = state.privacyMode
                        )
                    }
                }
                ChartSection.Debt -> {
                    item {
                        ChartOrEmpty(
                            title = stringResource(R.string.charts_evolucion_de_deuda),
                            subtitle = stringResource(R.string.charts_capital_pendiente_historico),
                            values = charts.debtTrend.map { it.value },
                            labels = charts.debtTrend.map { it.label.toAxisLabel() },
                            color = ContaAmber,
                            hidden = state.privacyMode
                        )
                    }
                    item { DebtSnapshotChartCard(state) }
                }
                ChartSection.Rentals -> {
                    item {
                        ChartOrEmpty(
                            title = stringResource(R.string.charts_cashflow_de_alquileres),
                            subtitle = stringResource(R.string.charts_rentabilidad_por_periodo),
                            values = charts.rentalCashflow.map { it.value },
                            labels = charts.rentalCashflow.map { it.label.toAxisLabel() },
                            color = ContaTeal,
                            hidden = state.privacyMode
                        )
                    }
                    item { RentalsSnapshotChartCard(state) }
                }
            }
        }
    }
}

enum class ChartSection(val label: String, val badge: String) {
    Summary("Resumen", "📊"),
    Categories("Categorías", "🏷️"),
    Trends("Tendencias", "📈"),
    Debt("Deuda", "🏦"),
    Rentals("Alquileres", "🏠")
}

@Composable
fun ChartSectionSelector(section: ChartSection, onSection: (ChartSection) -> Unit) {
    val haptics = androidx.compose.ui.platform.LocalHapticFeedback.current
    androidx.compose.foundation.lazy.LazyRow(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(ContaSpacing.sm)
    ) {
        items(ChartSection.entries.size) { index ->
            val option = ChartSection.entries[index]
            val selected = section == option
            Box(
                modifier = Modifier
                    .clip(RoundedCornerShape(50))
                    .background(
                        if (selected) MaterialTheme.colorScheme.primary
                        else MaterialTheme.colorScheme.surface
                    )
                    .clickable {
                        haptics.performHapticFeedback(androidx.compose.ui.hapticfeedback.HapticFeedbackType.TextHandleMove)
                        onSection(option)
                    }
                    .padding(horizontal = 14.dp, vertical = 9.dp)
            ) {
                Text(
                    "${option.badge} ${option.label}",
                    color = if (selected) MaterialTheme.colorScheme.onPrimary else MaterialTheme.colorScheme.onSurface,
                    style = MaterialTheme.typography.labelLarge,
                    fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium,
                    maxLines = 1
                )
            }
        }
    }
}

@Composable
fun DebtSnapshotChartCard(state: ContaUiState) {
    val visibleDebt = state.debtDetails.visibleDebtDetails().take(5)
    Card(
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        elevation = ContaCardDefaults.elevation(), border = ContaCardDefaults.border(),
        shape = RoundedCornerShape(ContaRadius.xl),
        modifier = Modifier.fillMaxWidth()
    ) {
        Column(Modifier.padding(ContaSpacing.lg), verticalArrangement = Arrangement.spacedBy(ContaSpacing.sm)) {
            ChartCardHeader(stringResource(R.string.charts_detalle_de_deuda), "préstamos y financiaciones")
            visibleDebt.forEachIndexed { idx, debt ->
                Row(
                    Modifier.fillMaxWidth().padding(vertical = 2.dp),
                    horizontalArrangement = Arrangement.spacedBy(ContaSpacing.sm),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Box(
                        Modifier
                            .size(36.dp)
                            .background(ContaDebt.copy(alpha = 0.14f), androidx.compose.foundation.shape.CircleShape),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(painterResource(R.drawable.ic_credit_card), contentDescription = null, tint = ContaDebt, modifier = Modifier.size(18.dp))
                    }
                    Column(Modifier.weight(1f)) {
                        Text(debt.name, color = MaterialTheme.colorScheme.onSurface, fontWeight = FontWeight.SemiBold, maxLines = 1, overflow = TextOverflow.Ellipsis)
                        Text("${debt.source} · ${debt.entity}", color = MaterialTheme.colorScheme.onSurfaceVariant, style = MaterialTheme.typography.bodySmall, maxLines = 1, overflow = TextOverflow.Ellipsis)
                    }
                    Text(money(debt.pendingAmount, state.privacyMode), color = ContaDebt, fontWeight = FontWeight.Bold)
                }
                if (idx < visibleDebt.lastIndex) {
                    androidx.compose.material3.HorizontalDivider(color = MaterialTheme.colorScheme.outline.copy(alpha = 0.12f))
                }
            }
            EmptyHint(visibleDebt.isEmpty(), "No hay detalle de deuda activa disponible.")
        }
    }
}

@Composable
fun RentalsSnapshotChartCard(state: ContaUiState) {
    val properties = state.rentalProperties.take(5)
    Card(
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        elevation = ContaCardDefaults.elevation(), border = ContaCardDefaults.border(),
        shape = RoundedCornerShape(ContaRadius.xl),
        modifier = Modifier.fillMaxWidth()
    ) {
        Column(Modifier.padding(ContaSpacing.lg), verticalArrangement = Arrangement.spacedBy(ContaSpacing.sm)) {
            ChartCardHeader(stringResource(R.string.charts_alquileres_por_propiedad), "rentabilidad y cashflow")
            properties.forEachIndexed { idx, property ->
                val accent = if (property.profit >= 0.0) ContaIncome else ContaDanger
                Row(
                    Modifier.fillMaxWidth().padding(vertical = 2.dp),
                    horizontalArrangement = Arrangement.spacedBy(ContaSpacing.sm),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Box(
                        Modifier
                            .size(36.dp)
                            .background(accent.copy(alpha = 0.14f), androidx.compose.foundation.shape.CircleShape),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(painterResource(R.drawable.ic_home), contentDescription = null, tint = accent, modifier = Modifier.size(18.dp))
                    }
                    Column(Modifier.weight(1f)) {
                        Text(property.name, color = MaterialTheme.colorScheme.onSurface, fontWeight = FontWeight.SemiBold, maxLines = 1, overflow = TextOverflow.Ellipsis)
                        Text(stringResource(R.string.charts_margen, percent(property.profitability)), color = MaterialTheme.colorScheme.onSurfaceVariant, style = MaterialTheme.typography.bodySmall)
                    }
                    Text(money(property.profit, state.privacyMode), color = accent, fontWeight = FontWeight.Bold)
                }
                if (idx < properties.lastIndex) {
                    androidx.compose.material3.HorizontalDivider(color = MaterialTheme.colorScheme.outline.copy(alpha = 0.12f))
                }
            }
            EmptyHint(properties.isEmpty(), "No hay propiedades con actividad en el periodo.")
        }
    }
}

@Composable
fun FinancialEvolutionDashboardCard(
    financial: FinancialChartData,
    chartMode: FinancialChartMode,
    granularity: String,
    hidden: Boolean
) {
    Card(
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        elevation = ContaCardDefaults.elevation(), border = ContaCardDefaults.border(),
        shape = RoundedCornerShape(ContaRadius.xl),
        modifier = Modifier.fillMaxWidth()
    ) {
        Column(Modifier.padding(ContaSpacing.lg), verticalArrangement = Arrangement.spacedBy(ContaSpacing.md)) {
            ChartCardHeader(stringResource(R.string.charts_evolucion_financiera), "Ingresos, gastos y neto del periodo")
            Text(
                "Modo ${chartMode.label.lowercase()} · eje X ${if (granularity == "day") "dias" else "meses"}",
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                style = MaterialTheme.typography.labelMedium
            )
            InlineChartPanel(stringResource(R.string.charts_neto), "Balance del periodo", financial.net, financial.labels, MaterialTheme.colorScheme.primary, hidden = hidden)
            InlineChartPanel(stringResource(R.string.charts_ingresos), "Serie ${chartMode.label.lowercase()}", financial.income, financial.labels, ContaIncome, hidden = hidden)
            InlineChartPanel(stringResource(R.string.charts_gastos), "Serie ${chartMode.label.lowercase()}", financial.expense, financial.labels, ContaExpense, hidden = hidden)
        }
    }
}

@Composable
fun QuickDistributionDashboardCard(dashboard: com.contaapp.android.domain.DashboardSummary?, hidden: Boolean) {
    val income = dashboard?.income ?: 0.0
    val expense = dashboard?.expense ?: 0.0
    val debt = dashboard?.totalDebts ?: 0.0
    val net = dashboard?.net ?: 0.0
    Column(verticalArrangement = Arrangement.spacedBy(ContaSpacing.md)) {
        FinanceRingCard(income = income, expense = expense, debt = debt, hidden = hidden)
        Card(
            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
            elevation = ContaCardDefaults.elevation(),
            border = ContaCardDefaults.border(),
            shape = RoundedCornerShape(22.dp),
            modifier = Modifier.fillMaxWidth()
        ) {
            Column(Modifier.padding(ContaSpacing.lg), verticalArrangement = Arrangement.spacedBy(ContaSpacing.md)) {
                ChartCardHeader(stringResource(R.string.charts_distribucion_rapida), "Resumen de ingresos y gastos")
                Row(horizontalArrangement = Arrangement.spacedBy(ContaSpacing.sm), modifier = Modifier.fillMaxWidth()) {
                    PulseLine(stringResource(R.string.charts_ingresos), money(income, hidden), ContaIncome, Modifier.weight(1f))
                    PulseLine(stringResource(R.string.charts_gastos), money(expense, hidden), ContaExpense, Modifier.weight(1f))
                    PulseLine(stringResource(R.string.charts_balance), money(net, hidden), if (net >= 0.0) ContaIncome else ContaDanger, Modifier.weight(1f))
                }
                Row(horizontalArrangement = Arrangement.spacedBy(ContaSpacing.sm), modifier = Modifier.fillMaxWidth()) {
                    StatusChip(stringResource(R.string.charts_cat_gasto, dashboard?.expenseCategories?.size ?: 0), ContaExpense, Modifier.weight(1f))
                    StatusChip(stringResource(R.string.charts_cat_ingreso, dashboard?.incomeCategories?.size ?: 0), ContaIncome, Modifier.weight(1f))
                }
            }
        }
    }
}

@Composable
fun CategoryPeriodDashboardCard(expenses: List<CategoryBreakdown>, income: List<CategoryBreakdown>, hidden: Boolean) {
    var type by remember { mutableStateOf("expense") }
    val categories = if (type == "expense") expenses else income
    val accent = if (type == "expense") ContaExpense else ContaIncome
    Card(
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        elevation = ContaCardDefaults.elevation(), border = ContaCardDefaults.border(),
        shape = RoundedCornerShape(ContaRadius.xl),
        modifier = Modifier.fillMaxWidth()
    ) {
        Column(Modifier.padding(ContaSpacing.lg), verticalArrangement = Arrangement.spacedBy(ContaSpacing.md)) {
            ChartCardHeader(stringResource(R.string.charts_categorias_del_periodo), "Distribucion por categoria")
            Row(horizontalArrangement = Arrangement.spacedBy(ContaSpacing.sm)) {
                FilterButton(stringResource(R.string.charts_gastos), type == "expense") { type = "expense" }
                FilterButton(stringResource(R.string.charts_ingresos), type == "income") { type = "income" }
            }
            CategoryDistributionBars(categories, hidden, accent)
        }
    }
}

@Composable
fun CategoryDistributionBars(categories: List<CategoryBreakdown>, hidden: Boolean, accent: androidx.compose.ui.graphics.Color) {
    val sorted = categories.sortedByDescending { kotlin.math.abs(it.total) }.take(8)
    val max = sorted.maxOfOrNull { kotlin.math.abs(it.total) }?.takeIf { it > 0.0 } ?: 1.0
    val grandTotal = categories.sumOf { kotlin.math.abs(it.total) }.takeIf { it > 0.0 } ?: 1.0
    var selectedName by remember(categories) { mutableStateOf<String?>(null) }
    val palette = listOf(
        Color(0xFF1FD6A8),
        Color(0xFF38BDF8),
        Color(0xFFA78BFA),
        Color(0xFFFBBF24),
        Color(0xFFFF8A80),
        Color(0xFFFB923C),
        Color(0xFF4ADE80),
        Color(0xFF60A5FA)
    )
    if (sorted.isEmpty()) {
        EmptyHint(true, "Sin categorías en este periodo.")
    } else {
        sorted.forEachIndexed { index, category ->
            val barColor = palette[index % palette.size]
            val share = kotlin.math.abs(category.total) / grandTotal * 100.0
            val selected = selectedName == category.name
            val detail = "${category.count} mov. · ${"%.1f".format(java.util.Locale("es", "ES"), share)}% del total"
            Column(
                Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(ContaRadius.md))
                    .background(if (selected) barColor.copy(alpha = 0.12f) else androidx.compose.ui.graphics.Color.Transparent)
                    .clickable(onClickLabel = "Ver detalle de ${category.name}") { selectedName = if (selected) null else category.name }
                    .semantics(mergeDescendants = true) {
                        contentDescription = "${index + 1}. ${category.name}, ${money(kotlin.math.abs(category.total), hidden)}, $detail"
                    }
                    .padding(vertical = ContaSpacing.xs, horizontal = ContaSpacing.xs),
                verticalArrangement = Arrangement.spacedBy(ContaSpacing.xs)
            ) {
                Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(ContaSpacing.xs), verticalAlignment = Alignment.CenterVertically) {
                    StatusChip("#${index + 1}", barColor)
                    Text(category.name, color = MaterialTheme.colorScheme.onSurface, fontWeight = FontWeight.SemiBold, modifier = Modifier.weight(1f), maxLines = 1, overflow = TextOverflow.Ellipsis)
                    Text("${"%.0f".format(share)}%", color = MaterialTheme.colorScheme.onSurfaceVariant, style = MaterialTheme.typography.labelSmall)
                    Text(money(kotlin.math.abs(category.total), hidden), color = barColor, fontWeight = FontWeight.Bold)
                }
                ProgressBar(kotlin.math.abs(category.total) / max, barColor)
                if (selected) {
                    Text(detail, color = MaterialTheme.colorScheme.onSurfaceVariant, style = MaterialTheme.typography.labelMedium)
                }
            }
        }
    }
}

@Composable
fun HistoricalCategoriesDashboardCard(
    incomeValues: List<com.contaapp.android.domain.ChartPoint>,
    expenseValues: List<com.contaapp.android.domain.ChartPoint>,
    hidden: Boolean
) {
    var type by remember { mutableStateOf("expense") }
    val points = if (type == "expense") expenseValues else incomeValues
    val accent = if (type == "expense") ContaExpense else ContaIncome
    Card(
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        elevation = ContaCardDefaults.elevation(), border = ContaCardDefaults.border(),
        shape = RoundedCornerShape(ContaRadius.xl),
        modifier = Modifier.fillMaxWidth()
    ) {
        Column(Modifier.padding(ContaSpacing.lg), verticalArrangement = Arrangement.spacedBy(ContaSpacing.md)) {
            ChartCardHeader(stringResource(R.string.charts_historico_por_categorias), "Evolucion mensual de categorias")
            Row(horizontalArrangement = Arrangement.spacedBy(ContaSpacing.sm)) {
                FilterButton(stringResource(R.string.charts_gastos), type == "expense") { type = "expense" }
                FilterButton(stringResource(R.string.charts_ingresos), type == "income") { type = "income" }
            }
            ChartOrEmpty(
                title = if (type == "expense") "Gastos por mes" else "Ingresos por mes",
                subtitle = stringResource(R.string.charts_total_mensual_por_categorias),
                values = points.map { it.value },
                labels = points.map { it.label.toAxisLabel() },
                color = accent,
                hidden = hidden
            )
            points.takeLast(6).reversed().forEach { point ->
                Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                    Text(point.label, color = MaterialTheme.colorScheme.onSurfaceVariant, fontWeight = FontWeight.SemiBold)
                    Text(money(point.value, hidden), color = accent, fontWeight = FontWeight.Bold)
                }
            }
        }
    }
}

@Composable
fun ChartPeriodPanel(
    range: QuickRange,
    onRange: (QuickRange) -> Unit,
    dateFrom: String,
    onDateFrom: (String) -> Unit,
    dateTo: String,
    onDateTo: (String) -> Unit,
    chartMode: FinancialChartMode,
    onChartMode: (FinancialChartMode) -> Unit
) {
    var showCustomDates by remember { mutableStateOf(dateFrom.isNotBlank() || dateTo.isNotBlank()) }
    Column(verticalArrangement = Arrangement.spacedBy(ContaSpacing.sm)) {
        PremiumPeriodSelector(
            selected = range,
            onSelected = onRange,
            title = stringResource(R.string.charts_periodo_de_graficas),
            detail = "El histórico se recalcula con este rango"
        )
        Row(
            Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(ContaSpacing.xs),
            verticalAlignment = Alignment.CenterVertically
        ) {
            FinancialChartMode.entries.forEach { mode ->
                FilterButton(mode.label, chartMode == mode) { onChartMode(mode) }
            }
            FilterButton(if (showCustomDates) "📅 Ocultar fechas" else "📅 Fechas", showCustomDates) {
                showCustomDates = !showCustomDates
            }
        }
        if (showCustomDates) {
            Row(horizontalArrangement = Arrangement.spacedBy(ContaSpacing.sm), modifier = Modifier.fillMaxWidth()) {
                OutlinedTextField(value = dateFrom, onValueChange = onDateFrom, label = { Text(stringResource(R.string.charts_desde)) }, singleLine = true, modifier = Modifier.weight(1f))
                OutlinedTextField(value = dateTo, onValueChange = onDateTo, label = { Text(stringResource(R.string.charts_hasta)) }, singleLine = true, modifier = Modifier.weight(1f))
            }
        }
    }
}

@Composable
fun ChartsSummaryCard(state: ContaUiState) {
    val dashboard = state.dashboard
    val income = dashboard?.income ?: 0.0
    val expense = dashboard?.expense ?: 0.0
    val net = dashboard?.net ?: 0.0
    val savingsRate = if (income > 0.0) ((net / income) * 100.0).coerceIn(-100.0, 100.0) else 0.0
    val positiveNet = net >= 0.0
    val vaultBrush = Brush.linearGradient(
        listOf(Color(0xFF062A2C), Color(0xFF0A1D35), Color(0xFF0C1524))
    )
    Card(
        colors = CardDefaults.cardColors(containerColor = Color.Transparent),
        elevation = CardDefaults.cardElevation(defaultElevation = 6.dp),
        border = androidx.compose.foundation.BorderStroke(
            1.dp,
            (if (positiveNet) Color(0xFF2EE8B6) else Color(0xFFFF7B7B)).copy(alpha = 0.34f)
        ),
        shape = RoundedCornerShape(24.dp),
        modifier = Modifier.fillMaxWidth()
    ) {
        Box(Modifier.fillMaxWidth().background(vaultBrush, RoundedCornerShape(24.dp))) {
            Canvas(Modifier.matchParentSize()) {
                drawCircle(
                    brush = Brush.radialGradient(
                        listOf(Color(0xFF2EE8B6).copy(alpha = 0.18f), Color.Transparent),
                        center = androidx.compose.ui.geometry.Offset(size.width * 0.86f, size.height * 0.18f),
                        radius = size.width * 0.44f
                    ),
                    radius = size.width * 0.44f,
                    center = androidx.compose.ui.geometry.Offset(size.width * 0.86f, size.height * 0.18f)
                )
            }
            Column(
                Modifier.fillMaxWidth().padding(ContaSpacing.lg),
                verticalArrangement = Arrangement.spacedBy(ContaSpacing.md)
            ) {
                Row(
                    Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        stringResource(R.string.charts_panel_de_evolucion),
                        color = Color.White.copy(alpha = 0.72f),
                        style = MaterialTheme.typography.labelLarge
                    )
                    Box(
                        Modifier
                            .background(
                                (if (positiveNet) Color(0xFF2EE8B6) else Color(0xFFFF7B7B)).copy(alpha = 0.18f),
                                RoundedCornerShape(50)
                            )
                            .padding(horizontal = 10.dp, vertical = 4.dp)
                    ) {
                        Text(
                            if (income > 0.0) "Ahorro ${percent(savingsRate)}" else "Sin ingresos",
                            color = if (positiveNet) Color(0xFF2EE8B6) else Color(0xFFFF7B7B),
                            style = MaterialTheme.typography.labelSmall,
                            fontWeight = FontWeight.Bold
                        )
                    }
                }
                Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                    FitText(
                        signedMoney(net, state.privacyMode),
                        color = Color.White,
                        style = MaterialTheme.typography.headlineMedium,
                        fontWeight = FontWeight.Black
                    )
                    Text(
                        "Balance total ${money(dashboard?.totalBalance ?: 0.0, state.privacyMode)}",
                        color = Color.White.copy(alpha = 0.68f),
                        style = MaterialTheme.typography.bodySmall
                    )
                }
                Row(
                    Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(ContaSpacing.sm)
                ) {
                    DarkMiniMetric(
                        label = "↑ Ingresos",
                        value = money(income, state.privacyMode),
                        color = Color(0xFF2EE8B6),
                        modifier = Modifier.weight(1f)
                    )
                    DarkMiniMetric(
                        label = "↓ Gastos",
                        value = money(expense, state.privacyMode),
                        color = Color(0xFFFF7B7B),
                        modifier = Modifier.weight(1f)
                    )
                }
            }
        }
    }
}

@Composable
fun ChartCardHeader(title: String, subtitle: String) {
    Column(Modifier.fillMaxWidth(), verticalArrangement = Arrangement.spacedBy(3.dp)) {
        Text(
            title,
            color = MaterialTheme.colorScheme.onSurface,
            style = MaterialTheme.typography.titleMedium,
            fontWeight = FontWeight.Black,
            maxLines = 2,
            overflow = TextOverflow.Ellipsis
        )
        Text(
            subtitle,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            style = MaterialTheme.typography.bodySmall,
            maxLines = 2,
            overflow = TextOverflow.Ellipsis
        )
    }
}

@Composable
fun InlineChartPanel(
    title: String,
    subtitle: String,
    values: List<Double>,
    labels: List<String>,
    color: androidx.compose.ui.graphics.Color,
    hidden: Boolean = false,
    modifier: Modifier = Modifier
) {
    val cleanValues = values.map { if (it.isFinite()) it else 0.0 }
    var selectedIndex by remember(cleanValues, labels) { mutableStateOf(cleanValues.lastIndex.coerceAtLeast(0)) }
    val gridColor = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.10f)
    Column(
        modifier
            .fillMaxWidth()
            .background(MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.48f), RoundedCornerShape(ContaRadius.lg))
            .padding(ContaSpacing.md),
        verticalArrangement = Arrangement.spacedBy(ContaSpacing.sm)
    ) {
        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.Top) {
            Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                Text(title, color = MaterialTheme.colorScheme.onSurface, fontWeight = FontWeight.Black, maxLines = 1, overflow = TextOverflow.Ellipsis)
                Text(subtitle, color = MaterialTheme.colorScheme.onSurfaceVariant, style = MaterialTheme.typography.labelMedium, maxLines = 1, overflow = TextOverflow.Ellipsis)
            }
            Text(
                cleanValues.lastOrNull()?.let { money(it, hidden) } ?: "Sin datos",
                color = color,
                fontWeight = FontWeight.Black,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }
        if (cleanValues.size >= 2) {
            val min = cleanValues.minOrNull() ?: 0.0
            val max = cleanValues.maxOrNull() ?: 0.0
            val safeIndex = selectedIndex.coerceIn(0, cleanValues.lastIndex)
            val selectedLabel = labels.getOrNull(safeIndex).orEmpty()
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                Text(stringResource(if (cleanValues.size == 1) R.string.charts_punto else R.string.charts_puntos, cleanValues.size), color = MaterialTheme.colorScheme.onSurfaceVariant, style = MaterialTheme.typography.labelSmall)
                Text(stringResource(R.string.charts_rango, money(min, hidden), money(max, hidden)), color = MaterialTheme.colorScheme.onSurfaceVariant, style = MaterialTheme.typography.labelSmall, maxLines = 1, overflow = TextOverflow.Ellipsis)
            }
            Row(
                Modifier.fillMaxWidth().background(color.copy(alpha = 0.10f), RoundedCornerShape(ContaRadius.md)).padding(ContaSpacing.sm),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column(Modifier.weight(1f)) {
                    Text(stringResource(R.string.charts_punto_destacado), color = MaterialTheme.colorScheme.onSurfaceVariant, style = MaterialTheme.typography.labelSmall)
                    Text(selectedLabel.ifBlank { "Indice ${safeIndex + 1}" }, color = MaterialTheme.colorScheme.onSurface, fontWeight = FontWeight.Bold)
                }
                Text(money(cleanValues[safeIndex], hidden), color = color, fontWeight = FontWeight.Black)
            }
            ChartPointSelector(
                size = cleanValues.size,
                selected = safeIndex,
                onSelected = { selectedIndex = it }
            )
            Canvas(
                Modifier
                    .fillMaxWidth()
                    .height(148.dp)
                    .semantics {
                        contentDescription = "Grafica $title. Punto ${selectedLabel.ifBlank { "${safeIndex + 1}" }}: ${money(cleanValues[safeIndex], hidden)}. Rango de ${money(min, hidden)} a ${money(max, hidden)}. Usa Inicio, Centro y Fin para cambiar de punto."
                    }
                    .pointerInput(cleanValues) {
                        detectTapGestures { offset ->
                            val step = if (cleanValues.size > 1) size.width / (cleanValues.size - 1) else size.width
                            selectedIndex = (offset.x / step).toInt().coerceIn(0, cleanValues.lastIndex)
                        }
                    }
                    .pointerInput(cleanValues) {
                        detectHorizontalDragGestures { change, _ ->
                            val step = if (cleanValues.size > 1) size.width / (cleanValues.size - 1) else size.width
                            selectedIndex = (change.position.x / step).roundToInt().coerceIn(0, cleanValues.lastIndex)
                        }
                    }
            ) {
                val dash = androidx.compose.ui.graphics.PathEffect.dashPathEffect(floatArrayOf(10f, 10f), 0f)
                repeat(3) { line ->
                    val y = size.height * (line + 1) / 4f
                    drawLine(
                        color = gridColor,
                        start = androidx.compose.ui.geometry.Offset(0f, y),
                        end = androidx.compose.ui.geometry.Offset(size.width, y),
                        strokeWidth = 1.dp.toPx(),
                        pathEffect = dash
                    )
                }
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
                val selectedPt = pts[safeIndex]
                drawLine(
                    color = color.copy(alpha = 0.45f),
                    start = androidx.compose.ui.geometry.Offset(selectedPt.x, 0f),
                    end = androidx.compose.ui.geometry.Offset(selectedPt.x, size.height),
                    strokeWidth = 1.2.dp.toPx(),
                    pathEffect = dash
                )
                drawCircle(color = color.copy(alpha = 0.24f), radius = 11.dp.toPx(), center = selectedPt)
                drawCircle(color = color, radius = 5.dp.toPx(), center = selectedPt)
                drawCircle(color = Color.White, radius = 2.2.dp.toPx(), center = selectedPt)
            }
            AxisLabels(labels)
        } else if (cleanValues.size == 1) {
            Row(
                Modifier.fillMaxWidth().background(color.copy(alpha = 0.10f), RoundedCornerShape(ContaRadius.md)).padding(ContaSpacing.md),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(stringResource(R.string.charts_dato_unico_del_periodo), color = MaterialTheme.colorScheme.onSurfaceVariant, style = MaterialTheme.typography.labelMedium)
                Text(labels.firstOrNull().orEmpty(), color = MaterialTheme.colorScheme.onSurfaceVariant, style = MaterialTheme.typography.labelMedium)
            }
        } else {
            EmptyHint(true, "No hay suficientes datos para esta grafica.")
        }
    }
}

@Composable
fun ChartPointSelector(size: Int, selected: Int, onSelected: (Int) -> Unit) {
    if (size < 2) return
    val options = listOf(0, size / 2, size - 1).distinct()
    Row(horizontalArrangement = Arrangement.spacedBy(ContaSpacing.sm), modifier = Modifier.fillMaxWidth()) {
        options.forEach { index ->
            val active = selected == index
            Box(
                Modifier
                    .weight(1f)
                    .background(
                        if (active) MaterialTheme.colorScheme.primary.copy(alpha = 0.14f) else MaterialTheme.colorScheme.surface,
                        RoundedCornerShape(50)
                    )
                    .clickable { onSelected(index) }
                    .padding(vertical = ContaSpacing.sm),
                contentAlignment = Alignment.Center
            ) {
                Text(
                    when (index) {
                        0 -> "Inicio"
                        size - 1 -> "Fin"
                        else -> "Centro"
                    },
                    color = if (active) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant,
                    style = MaterialTheme.typography.labelMedium,
                    fontWeight = if (active) FontWeight.Black else FontWeight.SemiBold
                )
            }
        }
    }
}

@Composable
fun AxisLabels(labels: List<String>) {
    if (labels.isEmpty()) return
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

@Composable
fun ChartOrEmpty(title: String, subtitle: String, values: List<Double>, labels: List<String>, color: androidx.compose.ui.graphics.Color, hidden: Boolean = false, modifier: Modifier = Modifier) {
    if (values.size >= 2) {
        FinancialLineChart(title = title, subtitle = subtitle, values = values, color = color, labels = labels, hidden = hidden, modifier = modifier)
    } else if (values.size == 1) {
        InlineChartPanel(title = title, subtitle = subtitle, values = values, labels = labels, color = color, hidden = hidden, modifier = modifier)
    } else {
        Card(
            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
            elevation = ContaCardDefaults.elevation(), border = ContaCardDefaults.border(),
            shape = RoundedCornerShape(ContaRadius.xl),
            modifier = modifier.fillMaxWidth()
        ) {
            Column(Modifier.padding(ContaSpacing.lg), verticalArrangement = Arrangement.spacedBy(ContaSpacing.sm)) {
                SectionHeader(title, subtitle)
                EmptyHint(true, "No hay suficientes puntos para dibujar esta evolucion.")
            }
        }
    }
}

enum class FinancialChartMode(val label: String) {
    Daily("Diario"),
    Accumulated("Acumulado"),
    Monthly("Mensual")
}

data class FinancialChartData(
    val labels: List<String>,
    val income: List<Double>,
    val expense: List<Double>,
    val net: List<Double>
)

fun financialChart(points: List<com.contaapp.android.domain.FinancialSeriesPoint>, mode: FinancialChartMode): FinancialChartData {
    if (points.isEmpty()) return FinancialChartData(emptyList(), emptyList(), emptyList(), emptyList())
    if (mode == FinancialChartMode.Daily) {
        return FinancialChartData(
            labels = points.map { it.label.toAxisLabel() },
            income = points.map { it.income },
            expense = points.map { it.expense },
            net = points.map { it.net }
        )
    }
    if (mode == FinancialChartMode.Accumulated) {
        var income = 0.0
        var expense = 0.0
        var net = 0.0
        return FinancialChartData(
            labels = points.map { it.label.toAxisLabel() },
            income = points.map { income += it.income; income },
            expense = points.map { expense += it.expense; expense },
            net = points.map { net += it.net; net }
        )
    }
    val buckets = linkedMapOf<String, Triple<Double, Double, Double>>()
    points.forEach { point ->
        val key = point.label.take(7)
        val current = buckets[key] ?: Triple(0.0, 0.0, 0.0)
        buckets[key] = Triple(current.first + point.income, current.second + point.expense, current.third + point.net)
    }
    return FinancialChartData(
        labels = buckets.keys.map { it.toAxisLabel() },
        income = buckets.values.map { it.first },
        expense = buckets.values.map { it.second },
        net = buckets.values.map { it.third }
    )
}

fun String.toAxisLabel(): String {
    return when {
        length >= 10 -> substring(5, 10)
        length >= 7 -> substring(0, 7)
        else -> this
    }
}
