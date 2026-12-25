@file:OptIn(androidx.compose.material3.ExperimentalMaterial3Api::class)

package com.contaapp.android.ui.screens

import androidx.compose.foundation.background
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import com.contaapp.android.ui.theme.ContaCardDefaults
import com.contaapp.android.ui.theme.ContaSpacing
import com.contaapp.android.ui.theme.ContaRadius
import androidx.compose.ui.res.stringResource
import androidx.compose.foundation.clickable
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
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
import com.contaapp.android.data.MovementFilters
import com.contaapp.android.domain.RentalProperty
import com.contaapp.android.domain.RentalMonth
import kotlinx.coroutines.CancellationException
import java.time.LocalDate

@Composable
fun RentalsScreen(
    state: ContaUiState,
    onRentalsFiltersChanged: (MovementFilters) -> Unit,
    onLoadPropertyMonths: suspend (String, Int) -> List<RentalMonth>,
    focusPropertyId: String? = null,
    onFocusConsumed: () -> Unit = {}
) {
    var year by remember { mutableIntStateOf(LocalDate.now().year) }
    var selectedProperty by remember { mutableStateOf<RentalProperty?>(null) }

    LaunchedEffect(year) {
        onRentalsFiltersChanged(MovementFilters(dateFrom = "$year-01-01", dateTo = "$year-12-31"))
    }

    LaunchedEffect(focusPropertyId, state.rentalProperties) {
        focusPropertyId?.let { id ->
            selectedProperty = state.rentalProperties.firstOrNull { it.id == id }
            onFocusConsumed()
        }
    }

    BoxWithConstraints(Modifier.fillMaxSize()) {
        val isTablet = maxWidth >= 760.dp
        val summary = state.rentalSummary
        val cashflowPoints = state.charts.rentalCashflow
        val cashflow = cashflowPoints.map { it.value }
        val cashflowLabels = cashflowPoints.map { it.label.toAxisLabel() }

        LazyColumn(
            modifier = Modifier
                .fillMaxSize()
                .padding(if (isTablet) 24.dp else 16.dp),
            verticalArrangement = Arrangement.spacedBy(ContaSpacing.md)
        ) {
            item { SectionHeader(stringResource(R.string.rentals_alquileres), "${summary?.activeProperties ?: state.rentalProperties.size} activos") }
            item {
                RentalYearPanel(year = year, onYear = { year = it })
            }
            item {
                if (summary == null) {
                    EmptyHint(true, "No hay informacion de alquileres disponible.")
                } else {
                    RentalHeroCard(
                        income = summary.income,
                        expense = summary.expense,
                        profit = summary.profit,
                        profitability = summary.profitability,
                        activeProperties = summary.activeProperties,
                        hidden = state.privacyMode
                    )
                }
            }
            if (cashflow.isNotEmpty()) {
                item {
                    FinancialLineChart(
                        title = stringResource(R.string.rentals_cashflow_de_alquileres),
                        subtitle = stringResource(R.string.rentals_evolucion_por_mes),
                        values = cashflow,
                        color = ContaTeal,
                        labels = cashflowLabels,
                        xAxisLabel = "Meses",
                        yAxisLabel = "Cashflow",
                        hidden = state.privacyMode
                    )
                }
            }
            item {
                RentalMonthsCard(state.rentalMonths, state.privacyMode)
            }
            item {
                SectionHeader(stringResource(R.string.rentals_propiedades), "${state.rentalProperties.size} con actividad")
            }
            if (state.isLoading && state.rentalProperties.isEmpty()) {
                item { SkeletonCard(lines = 4) }
                item { SkeletonCard(lines = 4) }
            }
            items(state.rentalProperties.take(12)) { property ->
                RentalPropertyRow(property, state.privacyMode) { selectedProperty = property }
            }
            item {
                EmptyHint(state.rentalProperties.isEmpty(), "No hay propiedades con movimientos en el periodo.")
            }
        }
    }

    selectedProperty?.let { property ->
        RentalPropertyDetail(
            property = property,
            year = year,
            refreshTick = state.refreshTick,
            onLoadMonths = onLoadPropertyMonths,
            hidden = state.privacyMode,
            onDismiss = { selectedProperty = null }
        )
    }
}

@Composable
fun RentalYearPanel(year: Int, onYear: (Int) -> Unit) {
    val current = LocalDate.now().year
    FilterPanel {
        CompactFilterSection(R.drawable.ic_home, "Ejercicio") {
            (current downTo current - 4).forEach { option ->
                FilterButton(option.toString(), year == option) { onYear(option) }
            }
        }
    }
}

@Composable
fun RentalHeroCard(
    income: Double,
    expense: Double,
    profit: Double,
    profitability: Double,
    activeProperties: Int,
    hidden: Boolean
) {
    val heroBrush = Brush.linearGradient(
        listOf(Color(0xFF063126), Color(0xFF0A2036), Color(0xFF0C1524))
    )
    Card(
        colors = CardDefaults.cardColors(containerColor = Color.Transparent),
        elevation = CardDefaults.cardElevation(defaultElevation = 6.dp),
        border = androidx.compose.foundation.BorderStroke(1.dp, Color(0xFF4ADE80).copy(alpha = 0.36f)),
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
                Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(ContaSpacing.xs)) {
                    Text(stringResource(R.string.rentals_rentabilidad_neta).uppercase(), color = Color.White.copy(alpha = 0.68f), style = MaterialTheme.typography.labelSmall, fontWeight = FontWeight.Bold)
                    Text(money(profit, hidden), color = if (profit >= 0.0) Color(0xFF2EE8B6) else Color(0xFFFF8A80), style = MaterialTheme.typography.headlineMedium, fontWeight = FontWeight.Black)
                    Text(stringResource(R.string.rentals_de_margen_propiedades_activas, percent(profitability), activeProperties), color = Color.White.copy(alpha = 0.72f), style = MaterialTheme.typography.bodySmall)
                }
                Box(
                    Modifier
                        .size(50.dp)
                        .background(Color(0xFF2EE8B6).copy(alpha = 0.16f), RoundedCornerShape(ContaRadius.lg)),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(painterResource(R.drawable.ic_home), contentDescription = null, tint = Color(0xFF2EE8B6))
                }
            }
            Row(horizontalArrangement = Arrangement.spacedBy(ContaSpacing.sm), modifier = Modifier.fillMaxWidth()) {
                DarkMiniMetric("↑ " + stringResource(R.string.rentals_ingresos), money(income, hidden), Color(0xFF2EE8B6), Modifier.weight(1f))
                DarkMiniMetric("↓ " + stringResource(R.string.rentals_gastos), money(expense, hidden), Color(0xFFFF8A80), Modifier.weight(1f))
            }
            ProgressBar(
                progress = income.takeIf { it > 0.0 }?.let { (profit / it).coerceIn(0.0, 1.0) } ?: 0.0,
                color = if (profit >= 0.0) ContaIncome else ContaDanger
            )
        }
    }
}

@Composable
fun RentalPropertyRow(property: RentalProperty, hidden: Boolean, onClick: () -> Unit) {
    val accent = if (property.profit >= 0.0) ContaIncome else ContaDanger
    Card(
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        elevation = ContaCardDefaults.elevation(), border = ContaCardDefaults.border(),
        shape = RoundedCornerShape(ContaRadius.lg),
        modifier = Modifier.fillMaxWidth().clickable { onClick() }
    ) {
        Row(
            Modifier.fillMaxWidth().padding(ContaSpacing.md),
            horizontalArrangement = Arrangement.spacedBy(ContaSpacing.md),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Box(
                Modifier.size(44.dp).background(accent.copy(alpha = 0.14f), androidx.compose.foundation.shape.CircleShape),
                contentAlignment = Alignment.Center
            ) {
                Icon(painterResource(R.drawable.ic_home), contentDescription = null, tint = accent, modifier = Modifier.size(21.dp))
            }
            Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(3.dp)) {
                Text(property.name, color = MaterialTheme.colorScheme.onSurface, fontWeight = FontWeight.Bold, maxLines = 1, overflow = TextOverflow.Ellipsis)
                Text(
                    "Ingresos ${money(property.income, hidden)} · Gastos ${money(property.expense, hidden)}",
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    style = MaterialTheme.typography.bodySmall,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
            Column(horizontalAlignment = Alignment.End) {
                Text(money(property.profit, hidden), color = accent, fontWeight = FontWeight.Black)
                Text(percent(property.profitability), color = MaterialTheme.colorScheme.onSurfaceVariant, style = MaterialTheme.typography.labelSmall)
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
private fun RentalPropertyDetail(
    property: RentalProperty,
    year: Int,
    refreshTick: Long,
    onLoadMonths: suspend (String, Int) -> List<RentalMonth>,
    hidden: Boolean,
    onDismiss: () -> Unit
) {
    var months by remember(property.id, year, refreshTick) { mutableStateOf<List<RentalMonth>>(emptyList()) }
    var isLoading by remember(property.id, year, refreshTick) { mutableStateOf(true) }
    var error by remember(property.id, year, refreshTick) { mutableStateOf<String?>(null) }
    var retryTick by remember { mutableIntStateOf(0) }
    val failureMessage = stringResource(R.string.rentals_property_months_failed)
    LaunchedEffect(property.id, year, refreshTick, retryTick) {
        isLoading = true
        error = null
        months = emptyList()
        try {
            months = onLoadMonths(property.id, year)
        } catch (cancelled: CancellationException) {
            throw cancelled
        } catch (failure: Exception) {
            error = failureMessage
        } finally {
            isLoading = false
        }
    }
    // Los totales y el mejor/peor mes salen de la misma propiedad y ejercicio.
    val income = months.sumOf { it.income }
    val expense = months.sumOf { it.expense }
    val profit = months.sumOf { it.profit }
    RentalPropertyDetailDialog(
        property = property.copy(
            income = income,
            expense = expense,
            profit = profit,
            profitability = if (income > 0) profit / income * 100 else 0.0
        ),
        year = year,
        months = months,
        isLoading = isLoading,
        error = error,
        onRetry = { retryTick++ },
        hidden = hidden,
        onDismiss = onDismiss
    )
}

@Composable
fun RentalPropertyDetailDialog(
    property: RentalProperty,
    year: Int,
    months: List<com.contaapp.android.domain.RentalMonth>,
    isLoading: Boolean,
    error: String?,
    onRetry: () -> Unit,
    hidden: Boolean,
    onDismiss: () -> Unit
) {
    val accent = if (property.profit >= 0.0) Color(0xFF2EE8B6) else Color(0xFFFF7B7B)
    val heroBrush = Brush.linearGradient(
        listOf(Color(0xFF063126), Color(0xFF0A2036), Color(0xFF0C1524))
    )
    val activeMonths = months.filter { it.income > 0.0 || it.expense > 0.0 }
    val bestMonth = activeMonths.maxByOrNull { it.profit }
    val worstMonth = activeMonths.minByOrNull { it.profit }
    val haptics = androidx.compose.ui.platform.LocalHapticFeedback.current
    val context = androidx.compose.ui.platform.LocalContext.current
    var copied by remember(property.id, year) { mutableStateOf(false) }

    androidx.compose.material3.ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = androidx.compose.material3.rememberModalBottomSheetState(skipPartiallyExpanded = true)
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = ContaSpacing.lg)
                .padding(bottom = ContaSpacing.xl),
            verticalArrangement = Arrangement.spacedBy(ContaSpacing.md)
        ) {
            when {
                isLoading -> SkeletonCard(lines = 4)
                error != null -> {
                    Text(error, color = MaterialTheme.colorScheme.error)
                    TextButton(onClick = onRetry) { Text(stringResource(R.string.rentals_property_months_retry)) }
                }
                else -> {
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
                                .background(heroBrush, RoundedCornerShape(24.dp))
                                .padding(ContaSpacing.lg),
                            horizontalAlignment = Alignment.CenterHorizontally,
                            verticalArrangement = Arrangement.spacedBy(ContaSpacing.sm)
                        ) {
                            Box(
                                Modifier
                                    .size(56.dp)
                                    .background(accent.copy(alpha = 0.16f), androidx.compose.foundation.shape.CircleShape),
                                contentAlignment = Alignment.Center
                            ) {
                                Icon(painterResource(R.drawable.ic_home), contentDescription = null, tint = Color.White, modifier = Modifier.size(26.dp))
                            }
                            Text(
                                "EJERCICIO $year",
                                color = Color.White.copy(alpha = 0.68f),
                                style = MaterialTheme.typography.labelSmall,
                                fontWeight = FontWeight.Bold
                            )
                            FitText(
                                money(property.profit, hidden),
                                color = Color.White,
                                style = MaterialTheme.typography.headlineLarge,
                                fontWeight = FontWeight.Black
                            )
                            Text(
                                property.name.ifBlank { "Propiedad" },
                                color = Color.White,
                                style = MaterialTheme.typography.titleMedium,
                                fontWeight = FontWeight.Bold,
                                maxLines = 2,
                                overflow = TextOverflow.Ellipsis
                            )
                            StatusChip("Margen ${percent(property.profitability)}", accent)
                            Row(horizontalArrangement = Arrangement.spacedBy(ContaSpacing.sm), modifier = Modifier.fillMaxWidth()) {
                                DarkMiniMetric("↑ " + stringResource(R.string.rentals_ingresos), money(property.income, hidden), Color(0xFF2EE8B6), Modifier.weight(1f))
                                DarkMiniMetric("↓ " + stringResource(R.string.rentals_gastos), money(property.expense, hidden), Color(0xFFFF8A80), Modifier.weight(1f))
                            }
                            ProgressBar(
                                progress = property.income.takeIf { it > 0.0 }?.let { (property.profit / it).coerceIn(0.0, 1.0) } ?: 0.0,
                                color = accent
                            )
                        }
                    }

                    OutlinedButton(
                        onClick = {
                            haptics.performHapticFeedback(androidx.compose.ui.hapticfeedback.HapticFeedbackType.TextHandleMove)
                            val clipboard = context.getSystemService(android.content.Context.CLIPBOARD_SERVICE) as? android.content.ClipboardManager
                            val summary = "${property.name} ($year) · Neto: ${money(property.profit, hidden)} (${percent(property.profitability)}) · Ingresos: ${money(property.income, hidden)} · Gastos: ${money(property.expense, hidden)}"
                            clipboard?.setPrimaryClip(android.content.ClipData.newPlainText("Alquiler ContaApp", summary))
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
                            if (copied) "✓ Resumen copiado" else "Copiar resumen anual",
                            color = if (copied) ContaIncome else MaterialTheme.colorScheme.onSurface,
                            fontWeight = FontWeight.SemiBold
                        )
                    }

                    if (bestMonth != null || worstMonth != null) {
                        Card(
                            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                            elevation = ContaCardDefaults.elevation(), border = ContaCardDefaults.border(),
                            shape = RoundedCornerShape(ContaRadius.xl)
                        ) {
                            Column(Modifier.fillMaxWidth().padding(ContaSpacing.md), verticalArrangement = Arrangement.spacedBy(ContaSpacing.sm)) {
                                bestMonth?.let {
                                    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                                        Text(stringResource(R.string.rentals_mejor_mes), color = MaterialTheme.colorScheme.onSurfaceVariant, style = MaterialTheme.typography.bodySmall)
                                        Text("${it.monthName} · ${money(it.profit, hidden)}", color = ContaIncome, fontWeight = FontWeight.Bold, style = MaterialTheme.typography.bodyMedium)
                                    }
                                }
                                if (bestMonth != null && worstMonth != null) {
                                    androidx.compose.material3.HorizontalDivider(color = MaterialTheme.colorScheme.outline.copy(alpha = 0.14f))
                                }
                                worstMonth?.let {
                                    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                                        Text(stringResource(R.string.rentals_mes_mas_flojo), color = MaterialTheme.colorScheme.onSurfaceVariant, style = MaterialTheme.typography.bodySmall)
                                        Text("${it.monthName} · ${money(it.profit, hidden)}", color = ContaDanger, fontWeight = FontWeight.Bold, style = MaterialTheme.typography.bodyMedium)
                                    }
                                }
                            }
                        }
                    }

                    if (activeMonths.isNotEmpty()) {
                        Text(stringResource(R.string.rentals_detalle_mensual), color = MaterialTheme.colorScheme.onSurface, fontWeight = FontWeight.Bold)
                        Card(
                            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                            elevation = ContaCardDefaults.elevation(), border = ContaCardDefaults.border(),
                            shape = RoundedCornerShape(ContaRadius.xl)
                        ) {
                            Column(Modifier.fillMaxWidth().padding(ContaSpacing.md), verticalArrangement = Arrangement.spacedBy(ContaSpacing.sm)) {
                                activeMonths.forEachIndexed { index, month ->
                                    Column(Modifier.fillMaxWidth(), verticalArrangement = Arrangement.spacedBy(ContaSpacing.xs)) {
                                        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                                            Text(month.monthName, color = MaterialTheme.colorScheme.onSurface, fontWeight = FontWeight.Bold)
                                            Text(money(month.profit, hidden), color = if (month.profit >= 0.0) ContaIncome else ContaDanger, fontWeight = FontWeight.Black)
                                        }
                                        Text(
                                            "Ingresos ${money(month.income, hidden)} · gastos ${money(month.expense, hidden)}",
                                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                                            style = MaterialTheme.typography.labelMedium
                                        )
                                        month.categories.take(3).forEach { category ->
                                            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                                                Text(category.categoryName, color = MaterialTheme.colorScheme.onSurfaceVariant, style = MaterialTheme.typography.labelSmall, maxLines = 1, overflow = TextOverflow.Ellipsis, modifier = Modifier.weight(1f))
                                                Text(money(category.total, hidden), color = ContaExpense, style = MaterialTheme.typography.labelSmall, fontWeight = FontWeight.Bold)
                                            }
                                        }
                                    }
                                    if (index < activeMonths.lastIndex) {
                                        androidx.compose.material3.HorizontalDivider(color = MaterialTheme.colorScheme.outline.copy(alpha = 0.14f))
                                    }
                                }
                            }
                        }
                    }
                    if (activeMonths.isEmpty()) {
                        EmptyHint(true, stringResource(R.string.rentals_property_months_empty))
                    }
                }
            }

            Button(
                onClick = onDismiss,
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(50)
            ) {
                Text(stringResource(R.string.rentals_cerrar), fontWeight = FontWeight.Bold)
            }
        }
    }
}
@Composable
fun RentalMonthsCard(months: List<com.contaapp.android.domain.RentalMonth>, hidden: Boolean) {
    Card(
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        elevation = ContaCardDefaults.elevation(), border = ContaCardDefaults.border(),
        shape = RoundedCornerShape(ContaRadius.xl),
        modifier = Modifier.fillMaxWidth()
    ) {
        Column(Modifier.padding(ContaSpacing.lg), verticalArrangement = Arrangement.spacedBy(ContaSpacing.sm)) {
            SectionHeader(stringResource(R.string.rentals_detalle_mensual), "${months.count { it.income > 0.0 || it.expense > 0.0 }} meses activos")
            if (months.isEmpty()) {
                Text(stringResource(R.string.rentals_no_hay_detalle_mensual_para_este_eje), color = MaterialTheme.colorScheme.onSurfaceVariant)
            } else {
                months.forEach { month ->
                    RentalMonthRow(month, hidden)
                }
            }
        }
    }
}

@Composable
fun RentalMonthRow(month: com.contaapp.android.domain.RentalMonth, hidden: Boolean) {
    val accent = if (month.profit >= 0.0) ContaIncome else ContaDanger
    Column(verticalArrangement = Arrangement.spacedBy(ContaSpacing.xs)) {
        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
            Column(Modifier.weight(1f)) {
                Text(month.monthName, color = MaterialTheme.colorScheme.onSurface, fontWeight = FontWeight.Bold)
                Text(
                    "Ingresos ${money(month.income, hidden)} · Gastos ${money(month.expense, hidden)}",
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    style = MaterialTheme.typography.bodySmall
                )
            }
            Column(horizontalAlignment = Alignment.End) {
                Text(money(month.profit, hidden), color = accent, fontWeight = FontWeight.Black)
                Text(percent(month.profitability), color = MaterialTheme.colorScheme.onSurfaceVariant, style = MaterialTheme.typography.labelSmall)
            }
        }
        ProgressBar(progress = month.income.takeIf { it > 0.0 }?.let { (month.profit / it).coerceIn(0.0, 1.0) } ?: 0.0, color = accent)
        month.categories.take(4).forEach { category ->
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                Text(
                    category.categoryName,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    style = MaterialTheme.typography.labelMedium,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.weight(1f)
                )
                Text(money(category.total, hidden), color = ContaExpense, style = MaterialTheme.typography.labelMedium, fontWeight = FontWeight.Bold)
            }
        }
    }
}

