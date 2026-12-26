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
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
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
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Share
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
import com.contaapp.android.ui.theme.amountSmall
import com.contaapp.android.core.settings.AppPreferencesStore
import com.contaapp.android.data.MovementFilters
import com.contaapp.android.data.MovementTypeGroups
import com.contaapp.android.domain.BankAccountBalance
import com.contaapp.android.domain.CategoryBreakdown
import com.contaapp.android.domain.CategoryOption
import com.contaapp.android.domain.DebtDetail
import com.contaapp.android.domain.DebtSummary
import com.contaapp.android.domain.InsurancePolicy
import com.contaapp.android.domain.Movement
import com.contaapp.android.domain.MovementTotal
import java.time.LocalDate
import java.time.format.DateTimeFormatter
@OptIn(androidx.compose.foundation.ExperimentalFoundationApi::class)
@Composable
fun MovementsScreen(
    state: ContaUiState,
    onMovementFiltersChanged: (MovementFilters) -> Unit,
    onExportMovements: () -> Unit,
    focusMovementId: String? = null,
    onFocusConsumed: () -> Unit = {}
) {
    val context = LocalContext.current
    val preferencesStore = remember(context) { AppPreferencesStore(context) }
    var text by remember { mutableStateOf("") }
    var type by remember { mutableStateOf<String?>(null) }
    var reviewed by remember { mutableStateOf<Boolean?>(null) }
    var range by remember { mutableStateOf(QuickRange.ThisMonth) }
    var groupMode by remember { mutableStateOf(MovementGroupMode.Date) }
    var categoryId by remember { mutableStateOf<String?>(null) }
    var accountId by remember { mutableStateOf<String?>(null) }
    var dateFrom by remember { mutableStateOf("") }
    var dateTo by remember { mutableStateOf("") }
    var minAmount by remember { mutableStateOf("") }
    var maxAmount by remember { mutableStateOf("") }
    var onlyLinked by remember { mutableStateOf(false) }
    var onlyDuplicates by remember { mutableStateOf(false) }
    var savedFilterToken by remember { mutableStateOf(preferencesStore.getString("movementSavedFilter", "")) }
    var selectedMovement by remember { mutableStateOf<Movement?>(null) }
    var showFilters by remember { mutableStateOf(false) }

    val selectedCategoryName = state.categories.firstOrNull { it.id == categoryId }?.name
    val selectedAccountName = state.accounts.firstOrNull { it.id == accountId }?.accountName
    val dates = range.toDates()
    val activeFilters = MovementFilters(
        text = text.trim(), type = type, reviewed = reviewed,
        dateFrom = dateFrom.takeIf { it.isNotBlank() } ?: dates?.first,
        dateTo = dateTo.takeIf { it.isNotBlank() } ?: dates?.second,
        accountId = accountId, categoryId = categoryId,
        minAmount = minAmount.replace(',', '.').toDoubleOrNull(),
        maxAmount = maxAmount.replace(',', '.').toDoubleOrNull(),
        onlyLinked = onlyLinked, onlyDuplicates = onlyDuplicates
    )
    val result = state.movementResult.takeIf { state.movementQueryFilters == activeFilters }
    val visibleMovements = result?.items.orEmpty()
    val accountsById = state.accounts.associateBy { it.id }
    val pendingQuickActive = reviewed == false && range == QuickRange.ThisMonth && type == null
    val monthExpensesActive = type == MovementTypeGroups.Expense && reviewed == null && range == QuickRange.ThisMonth
    val monthIncomeActive = type == MovementTypeGroups.Income && reviewed == null && range == QuickRange.ThisMonth

    LaunchedEffect(activeFilters, state.refreshTick) {
        onMovementFiltersChanged(activeFilters)
    }

    LaunchedEffect(focusMovementId, visibleMovements) {
        focusMovementId?.let { id ->
            visibleMovements.firstOrNull { it.id == id }?.let {
                selectedMovement = it
                onFocusConsumed()
            }
        }
    }

    BoxWithConstraints(Modifier.fillMaxSize()) {
        val isTablet = maxWidth >= 760.dp

        LazyColumn(
            Modifier.fillMaxSize().padding(if (isTablet) 24.dp else 16.dp),
            verticalArrangement = Arrangement.spacedBy(ContaSpacing.sm)
        ) {
            item {
                Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                    Box(Modifier.weight(1f)) {
                        SectionHeader(stringResource(R.string.movements_movimientos_recientes), "${visibleMovements.size} resultados")
                    }
                    OutlinedButton(
                        onClick = onExportMovements,
                        enabled = !state.isExportingMovements && state.movementQueryFilters == activeFilters,
                        shape = RoundedCornerShape(50),
                        contentPadding = PaddingValues(horizontal = 14.dp, vertical = 8.dp)
                    ) {
                        Icon(Icons.Default.Share, contentDescription = null, modifier = Modifier.size(16.dp))
                        Spacer(Modifier.width(ContaSpacing.xs))
                        Text(stringResource(R.string.movements_export_csv), style = MaterialTheme.typography.labelLarge, fontWeight = FontWeight.SemiBold)
                    }
                }
            }
            item {
                result?.let { MovementsInsightCard(it.totals, state.privacyMode) }
            }
            if (state.isExportingMovements) {
                item { InlineLoading(stringResource(R.string.movements_export_progress, state.exportLoadedCount, state.exportTotalCount)) }
            }
            state.lastExportPath?.let { path ->
                item { StatusNote(stringResource(R.string.settings_ultima_exportacion), path) }
            }
            state.movementError?.let { error ->
                item {
                    Text(error, color = MaterialTheme.colorScheme.error)
                    TextButton(onClick = { onMovementFiltersChanged(activeFilters) }) { Text(stringResource(R.string.rentals_property_months_retry)) }
                }
            }
            item {
                MovementQuickActions(
                    onlyLinked = onlyLinked,
                    onOnlyLinked = { onlyLinked = !onlyLinked },
                    onlyDuplicates = onlyDuplicates,
                    onOnlyDuplicates = { onlyDuplicates = !onlyDuplicates },
                    pendingActive = pendingQuickActive,
                    onPending = {
                        if (pendingQuickActive) {
                            reviewed = null
                            range = QuickRange.All
                        } else {
                            type = null
                            reviewed = false
                            range = QuickRange.ThisMonth
                        }
                    },
                    monthExpensesActive = monthExpensesActive,
                    onMonthExpenses = {
                        if (monthExpensesActive) {
                            type = null
                            range = QuickRange.All
                        } else {
                            type = MovementTypeGroups.Expense
                            reviewed = null
                            range = QuickRange.ThisMonth
                        }
                    },
                    monthIncomeActive = monthIncomeActive,
                    onMonthIncome = {
                        if (monthIncomeActive) {
                            type = null
                            range = QuickRange.All
                        } else {
                            type = MovementTypeGroups.Income
                            reviewed = null
                            range = QuickRange.ThisMonth
                        }
                    },
                    hasSavedFilter = savedFilterToken.isNotBlank(),
                    onSaveFilter = {
                        savedFilterToken = encodeMovementSavedFilter(
                            MovementSavedFilter(
                                text = text,
                                type = type,
                                reviewed = reviewed,
                                range = range,
                                groupMode = groupMode,
                                categoryId = categoryId,
                                accountId = accountId,
                                dateFrom = dateFrom,
                                dateTo = dateTo,
                                minAmount = minAmount,
                                maxAmount = maxAmount,
                                onlyLinked = onlyLinked,
                                onlyDuplicates = onlyDuplicates
                            )
                        )
                        preferencesStore.setString("movementSavedFilter", savedFilterToken)
                    },
                    onRestoreFilter = {
                        decodeMovementSavedFilter(savedFilterToken)?.let { saved ->
                            text = saved.text
                            type = saved.type
                            reviewed = saved.reviewed
                            range = saved.range
                            groupMode = saved.groupMode
                            categoryId = saved.categoryId
                            accountId = saved.accountId
                            dateFrom = saved.dateFrom
                            dateTo = saved.dateTo
                            minAmount = saved.minAmount
                            maxAmount = saved.maxAmount
                            onlyLinked = saved.onlyLinked
                            onlyDuplicates = saved.onlyDuplicates
                        }
                    }
                )
            }
            item {
                ActiveFilterBar(
                    filters = buildList {
                        if (text.isNotBlank()) add(ActiveFilter("Texto: ${text.trim()}") { text = "" })
                        type?.let { add(ActiveFilter(if (it == MovementTypeGroups.Income || it == "ingreso") "Ingresos" else "Gastos") { type = null }) }
                        reviewed?.let { add(ActiveFilter(if (it) "Revisadas" else "Pendientes") { reviewed = null }) }
                        if (range != QuickRange.All) add(ActiveFilter(range.activeLabel()) { range = QuickRange.All })
                        selectedCategoryName?.let { add(ActiveFilter("Categoria: $it") { categoryId = null }) }
                        selectedAccountName?.let { add(ActiveFilter("Cuenta: $it") { accountId = null }) }
                        if (dateFrom.isNotBlank() || dateTo.isNotBlank()) add(ActiveFilter("Fechas") { dateFrom = ""; dateTo = "" })
                        if (minAmount.isNotBlank() || maxAmount.isNotBlank()) add(ActiveFilter("Importe") { minAmount = ""; maxAmount = "" })
                        if (groupMode != MovementGroupMode.Date) add(ActiveFilter("Agr. ${if (groupMode == MovementGroupMode.Category) "categoria" else "cuenta"}") { groupMode = MovementGroupMode.Date })
                        if (onlyLinked) add(ActiveFilter("Vinculados") { onlyLinked = false })
                        if (onlyDuplicates) add(ActiveFilter("Duplicados") { onlyDuplicates = false })
                    },
                    onOpenFilters = { showFilters = true },
                    onClearAll = {
                        text = ""
                        type = null
                        reviewed = null
                        range = QuickRange.All
                        groupMode = MovementGroupMode.Date
                        categoryId = null
                        accountId = null
                        dateFrom = ""
                        dateTo = ""
                        minAmount = ""
                        maxAmount = ""
                        onlyLinked = false
                        onlyDuplicates = false
                    }
                )
            }
            if (state.isMovementsLoading) {
                item { InlineLoading(stringResource(R.string.movements_load_progress, state.movementLoadedCount, state.movementTotalCount)) }
                if (visibleMovements.isEmpty()) {
                    item { SkeletonCard(lines = 5) }
                    item { SkeletonCard(lines = 4) }
                }
            }
            val groups = visibleMovements.groupBy {
                val label = when (groupMode) {
                    MovementGroupMode.Date -> it.date.take(10)
                    MovementGroupMode.Category -> it.categoryName ?: "Sin categoria"
                    MovementGroupMode.Account -> it.accountName ?: "Sin cuenta"
                }
                label to (accountsById[it.accountId]?.currency ?: "EUR")
            }
            groups.forEach { (group, movements) ->
                val (label, currency) = group
                stickyHeader(key = "group-$label-$currency") {
                    DayHeader(
                        label = if (groupMode == MovementGroupMode.Date) dayHeaderLabel(label) else label,
                        count = movements.size,
                        total = movements.sumOf { it.amount },
                        hidden = state.privacyMode,
                        currency = currency
                    )
                }
                items(movements, key = { it.id.ifBlank { "${it.date}-${it.description}-${it.amount}" } }) { movement ->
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
            item {
                PremiumEmptyState(
                    show = result != null && visibleMovements.isEmpty() && !state.isMovementsLoading,
                    title = stringResource(R.string.movements_sin_movimientos_visibles),
                    detail = "Prueba a ampliar el periodo, limpiar filtros o refrescar desde la cabecera.",
                    iconRes = R.drawable.ic_receipt
                )
            }
        }
    }

    selectedMovement?.let { movement ->
        MovementDetailSheet(
            movement = movement,
            parts = visibleMovements.filter { other ->
                other.id != movement.id && (other.parentMovementId == movement.id ||
                    (movement.parentMovementId != null && other.parentMovementId == movement.parentMovementId))
            },
            onOpenMovement = { selectedMovement = it },
            hidden = state.privacyMode,
            categories = state.categories,
            accounts = state.accounts,
            debts = state.debtDetails,
            insurances = state.expiringInsurances,
            onDismiss = { selectedMovement = null }
        )
    }

    if (showFilters) {
        ModalBottomSheet(onDismissRequest = { showFilters = false }) {
            MovementFilterSheet(
                text = text,
                onText = { text = it },
                minAmount = minAmount,
                onMinAmount = { minAmount = it },
                maxAmount = maxAmount,
                onMaxAmount = { maxAmount = it },
                categories = state.categories,
                categoryId = categoryId,
                onCategoryId = { categoryId = it },
                accounts = state.accounts,
                accountId = accountId,
                onAccountId = { accountId = it },
                dateFrom = dateFrom,
                onDateFrom = { dateFrom = it },
                dateTo = dateTo,
                onDateTo = { dateTo = it },
                type = type,
                onType = { type = it },
                range = range,
                onRange = { range = it },
                reviewed = reviewed,
                onReviewed = { reviewed = it },
                groupMode = groupMode,
                onGroupMode = { groupMode = it },
                onClear = {
                    text = ""
                    type = null
                    reviewed = null
                    range = QuickRange.All
                    groupMode = MovementGroupMode.Date
                    categoryId = null
                    accountId = null
                    dateFrom = ""
                    dateTo = ""
                    minAmount = ""
                    maxAmount = ""
                    onlyLinked = false
                    onlyDuplicates = false
                },
                onApply = { showFilters = false }
            )
        }
    }
}

@Composable
fun MovementQuickActions(
    onlyLinked: Boolean,
    onOnlyLinked: () -> Unit,
    onlyDuplicates: Boolean,
    onOnlyDuplicates: () -> Unit,
    pendingActive: Boolean,
    onPending: () -> Unit,
    monthExpensesActive: Boolean,
    onMonthExpenses: () -> Unit,
    monthIncomeActive: Boolean,
    onMonthIncome: () -> Unit,
    hasSavedFilter: Boolean,
    onSaveFilter: () -> Unit,
    onRestoreFilter: () -> Unit
) {
    LazyRow(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(ContaSpacing.xs),
        verticalAlignment = Alignment.CenterVertically
    ) {
        item { FilterButton("⏳ " + stringResource(R.string.movements_pendientes), pendingActive, onPending) }
        item { FilterButton("↓ " + stringResource(R.string.movements_gastos_mes), monthExpensesActive, onMonthExpenses) }
        item { FilterButton("↑ " + stringResource(R.string.movements_ingresos_mes), monthIncomeActive, onMonthIncome) }
        item { FilterButton("🔗 " + stringResource(R.string.movements_vinculados), onlyLinked, onOnlyLinked) }
        item { FilterButton("⚠️ " + stringResource(R.string.movements_duplicados), onlyDuplicates, onOnlyDuplicates) }
        item { FilterButton("💾 " + stringResource(R.string.movements_guardar_actual), false, onSaveFilter) }
        if (hasSavedFilter) {
            item { FilterButton("✨ " + stringResource(R.string.movements_restaurar), true, onRestoreFilter) }
        }
    }
}

enum class MovementGroupMode {
    Date,
    Category,
    Account
}

@Composable
fun MovementDateHeader(label: String, count: Int) {
    Row(
        Modifier.fillMaxWidth().padding(top = ContaSpacing.xs),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
    ) {
        Text(label, color = MaterialTheme.colorScheme.onSurface, fontWeight = FontWeight.Bold)
        StatusChip("$count", MaterialTheme.colorScheme.onSurfaceVariant)
    }
}

@Composable
fun WalletMovementRow(
    movement: Movement,
    hidden: Boolean,
    categories: List<CategoryOption> = emptyList(),
    accounts: List<BankAccountBalance> = emptyList(),
    debts: List<DebtDetail> = emptyList(),
    insurances: List<InsurancePolicy> = emptyList(),
    onClick: () -> Unit
) {
    val category = movementCategory(movement, categories)
    val accent = categoryColor(category, if (movement.amount >= 0.0) ContaIncome else ContaDanger)
    val amountColor = if (movement.amount >= 0.0) ContaIncome else ContaExpense
    val accountName = movementAccountName(movement, accounts)
    val currency = accounts.firstOrNull { it.id == movement.accountId }?.currency ?: "EUR"
    val link = movementLinkLabel(movement, debts, insurances)
    Card(
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        elevation = ContaCardDefaults.elevation(), border = ContaCardDefaults.border(),
        shape = RoundedCornerShape(ContaRadius.md)
    ) {
        Row(
            Modifier.fillMaxWidth().clickable(onClick = onClick).padding(horizontal = ContaSpacing.md, vertical = ContaSpacing.sm),
            horizontalArrangement = Arrangement.spacedBy(ContaSpacing.md),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Box(
                Modifier
                    .size(46.dp)
                    .background(
                        Brush.linearGradient(listOf(accent.copy(alpha = 0.24f), accent.copy(alpha = 0.10f))),
                        CircleShape
                    )
                    .border(1.dp, accent.copy(alpha = 0.36f), CircleShape),
                contentAlignment = Alignment.Center
            ) {
                Icon(painterResource(categoryIcon(category, movement)), contentDescription = null, tint = accent, modifier = Modifier.size(21.dp))
            }
            Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                Text(movement.description, color = MaterialTheme.colorScheme.onSurface, fontWeight = FontWeight.Bold, maxLines = 1, overflow = TextOverflow.Ellipsis)
                Text(
                    listOfNotNull(movement.date.take(10), category?.name ?: movement.categoryName ?: movement.type, accountName).joinToString(" · "),
                    color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.62f),
                    style = MaterialTheme.typography.bodySmall,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                link?.let {
                    Text(
                        "Vinculado: $it",
                        color = ExecutiveBlue,
                        style = MaterialTheme.typography.labelSmall,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
            }
            Column(horizontalAlignment = Alignment.End, verticalArrangement = Arrangement.spacedBy(ContaSpacing.xs)) {
                if (movement.amount > 0.0) {
                    StatusChip(signedMoney(movement.amount, hidden, currency), ContaIncome)
                } else {
                    Text(signedMoney(movement.amount, hidden, currency), color = amountColor, style = MaterialTheme.typography.amountSmall, fontWeight = FontWeight.Black)
                }
                if (!movement.reviewed) {
                    StatusChip(stringResource(R.string.movements_pend), ContaWarning)
                }
            }
        }
    }
}

@Composable
fun MovementFilterSheet(
    text: String,
    onText: (String) -> Unit,
    minAmount: String,
    onMinAmount: (String) -> Unit,
    maxAmount: String,
    onMaxAmount: (String) -> Unit,
    categories: List<CategoryOption>,
    categoryId: String?,
    onCategoryId: (String?) -> Unit,
    accounts: List<BankAccountBalance>,
    accountId: String?,
    onAccountId: (String?) -> Unit,
    dateFrom: String,
    onDateFrom: (String) -> Unit,
    dateTo: String,
    onDateTo: (String) -> Unit,
    type: String?,
    onType: (String?) -> Unit,
    range: QuickRange,
    onRange: (QuickRange) -> Unit,
    reviewed: Boolean?,
    onReviewed: (Boolean?) -> Unit,
    groupMode: MovementGroupMode,
    onGroupMode: (MovementGroupMode) -> Unit,
    onClear: () -> Unit,
    onApply: () -> Unit
) {
    val topCategories = categories.take(8)
    val topAccounts = accounts.take(8)
    val haptics = androidx.compose.ui.platform.LocalHapticFeedback.current
    Column(
        Modifier
            .fillMaxWidth()
            .heightIn(max = 720.dp)
            .navigationBarsPadding()
            .padding(horizontal = ContaSpacing.lg, vertical = ContaSpacing.sm),
        verticalArrangement = Arrangement.spacedBy(ContaSpacing.sm)
    ) {
        SectionHeader(stringResource(R.string.movements_filtros_de_movimientos), "búsqueda avanzada")
        Text(
            "Combina texto, fechas, cuenta, categoría, importe y agrupación.",
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            style = MaterialTheme.typography.bodySmall
        )
        LazyColumn(
            modifier = Modifier.weight(1f, fill = false),
            verticalArrangement = Arrangement.spacedBy(ContaSpacing.md)
        ) {
            item {
                OutlinedTextField(
                    value = text,
                    onValueChange = onText,
                    leadingIcon = { Text("🔍", style = MaterialTheme.typography.bodyLarge) },
                    trailingIcon = if (text.isNotEmpty()) {
                        {
                            IconButton(onClick = { onText("") }) {
                                Text("✕", color = MaterialTheme.colorScheme.onSurfaceVariant, fontWeight = FontWeight.Bold)
                            }
                        }
                    } else null,
                    label = { Text(stringResource(R.string.movements_buscar_concepto_comercio_o_texto)) },
                    singleLine = true,
                    shape = RoundedCornerShape(ContaRadius.lg),
                    modifier = Modifier.fillMaxWidth()
                )
            }
            item {
                CompactFilterSection(R.drawable.ic_credit_card, "Periodo") {
                    premiumPeriodOptions().forEach { option ->
                        FilterButton(
                            option.homeLabel()
                                .replace("Todo el histórico", "Histórico")
                                .replace("Mes actual", "Mes")
                                .replace("Trimestre actual", "Trimestre")
                                .replace("Año actual", "Año"),
                            range == option
                        ) { onRange(option) }
                    }
                }
            }
            item {
                Row(horizontalArrangement = Arrangement.spacedBy(ContaSpacing.sm), modifier = Modifier.fillMaxWidth()) {
                    OutlinedTextField(value = dateFrom, onValueChange = onDateFrom, label = { Text(stringResource(R.string.movements_desde)) }, singleLine = true, shape = RoundedCornerShape(ContaRadius.lg), modifier = Modifier.weight(1f))
                    OutlinedTextField(value = dateTo, onValueChange = onDateTo, label = { Text(stringResource(R.string.movements_hasta)) }, singleLine = true, shape = RoundedCornerShape(ContaRadius.lg), modifier = Modifier.weight(1f))
                }
            }
            item { androidx.compose.material3.HorizontalDivider(color = MaterialTheme.colorScheme.outline.copy(alpha = 0.14f)) }
            item {
                CompactFilterSection(R.drawable.ic_receipt, "Tipo") {
                    FilterButton(stringResource(R.string.movements_todos), type == null) { onType(null) }
                    FilterButton(stringResource(R.string.movements_ingresos), type == MovementTypeGroups.Income) { onType(MovementTypeGroups.Income) }
                    FilterButton(stringResource(R.string.movements_gastos), type == MovementTypeGroups.Expense) { onType(MovementTypeGroups.Expense) }
                }
            }
            item {
                CompactFilterSection(R.drawable.ic_bank, "Cuenta") {
                    FilterButton(stringResource(R.string.movements_todas), accountId == null) { onAccountId(null) }
                    topAccounts.forEach { account ->
                        FilterButton(account.accountName.take(14), accountId == account.id) { onAccountId(account.id) }
                    }
                }
            }
            item {
                CompactFilterSection(R.drawable.ic_settings, "Categoría") {
                    FilterButton(stringResource(R.string.movements_todas), categoryId == null) { onCategoryId(null) }
                    topCategories.forEach { category ->
                        FilterButton(category.name.take(14), categoryId == category.id) { onCategoryId(category.id) }
                    }
                }
            }
            item {
                CompactFilterSection(R.drawable.ic_shield, "Revisión") {
                    FilterButton(stringResource(R.string.movements_todas), reviewed == null) { onReviewed(null) }
                    FilterButton(stringResource(R.string.movements_pendientes), reviewed == false) { onReviewed(false) }
                    FilterButton(stringResource(R.string.movements_revisadas), reviewed == true) { onReviewed(true) }
                }
            }
            item {
                Row(horizontalArrangement = Arrangement.spacedBy(ContaSpacing.sm), modifier = Modifier.fillMaxWidth()) {
                    OutlinedTextField(value = minAmount, onValueChange = onMinAmount, label = { Text(stringResource(R.string.movements_importe_min)) }, singleLine = true, shape = RoundedCornerShape(ContaRadius.lg), modifier = Modifier.weight(1f))
                    OutlinedTextField(value = maxAmount, onValueChange = onMaxAmount, label = { Text(stringResource(R.string.movements_importe_max)) }, singleLine = true, shape = RoundedCornerShape(ContaRadius.lg), modifier = Modifier.weight(1f))
                }
            }
            item {
                CompactFilterSection(R.drawable.ic_bank, "Agrupar") {
                    FilterButton(stringResource(R.string.movements_fecha), groupMode == MovementGroupMode.Date) { onGroupMode(MovementGroupMode.Date) }
                    FilterButton(stringResource(R.string.movements_categoria), groupMode == MovementGroupMode.Category) { onGroupMode(MovementGroupMode.Category) }
                    FilterButton(stringResource(R.string.movements_cuenta), groupMode == MovementGroupMode.Account) { onGroupMode(MovementGroupMode.Account) }
                }
            }
        }
        androidx.compose.material3.HorizontalDivider(color = MaterialTheme.colorScheme.outline.copy(alpha = 0.14f))
        Row(horizontalArrangement = Arrangement.spacedBy(ContaSpacing.sm), modifier = Modifier.fillMaxWidth()) {
            WalletActionButton(
                stringResource(R.string.movements_limpiar),
                {
                    haptics.performHapticFeedback(androidx.compose.ui.hapticfeedback.HapticFeedbackType.TextHandleMove)
                    onClear()
                },
                Modifier.weight(1f),
                danger = true
            )
            Button(
                onClick = {
                    haptics.performHapticFeedback(androidx.compose.ui.hapticfeedback.HapticFeedbackType.TextHandleMove)
                    onApply()
                },
                shape = RoundedCornerShape(50),
                modifier = Modifier.weight(1f)
            ) { Text(stringResource(R.string.movements_aplicar), fontWeight = FontWeight.Bold) }
        }
    }
}

@Composable
@OptIn(androidx.compose.foundation.layout.ExperimentalLayoutApi::class)
fun CompactFilterSection(@DrawableRes iconRes: Int, title: String, content: @Composable () -> Unit) {
    Column(verticalArrangement = Arrangement.spacedBy(ContaSpacing.sm)) {
        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(ContaSpacing.sm)) {
            Icon(painterResource(iconRes), contentDescription = null, tint = MaterialTheme.colorScheme.onSurfaceVariant, modifier = Modifier.size(16.dp))
            Text(title, color = MaterialTheme.colorScheme.onSurfaceVariant, style = MaterialTheme.typography.labelMedium, fontWeight = FontWeight.Bold)
        }
        FlowRow(
            horizontalArrangement = Arrangement.spacedBy(ContaSpacing.xs),
            verticalArrangement = Arrangement.spacedBy(ContaSpacing.xs),
            modifier = Modifier.fillMaxWidth()
        ) {
            content()
        }
    }
}

data class MovementSavedFilter(
    val text: String,
    val type: String?,
    val reviewed: Boolean?,
    val range: QuickRange,
    val groupMode: MovementGroupMode,
    val categoryId: String?,
    val accountId: String?,
    val dateFrom: String,
    val dateTo: String,
    val minAmount: String,
    val maxAmount: String,
    val onlyLinked: Boolean,
    val onlyDuplicates: Boolean
)

fun encodeMovementSavedFilter(filter: MovementSavedFilter): String {
    return listOf(
        filter.text,
        filter.type.orEmpty(),
        filter.reviewed?.toString().orEmpty(),
        filter.range.name,
        filter.groupMode.name,
        filter.categoryId.orEmpty(),
        filter.accountId.orEmpty(),
        filter.dateFrom,
        filter.dateTo,
        filter.minAmount,
        filter.maxAmount,
        filter.onlyLinked.toString(),
        filter.onlyDuplicates.toString()
    ).joinToString("|") { it.urlPart() }
}

fun decodeMovementSavedFilter(raw: String): MovementSavedFilter? {
    if (raw.isBlank()) return null
    return runCatching {
        val parts = raw.split("|").map { java.net.URLDecoder.decode(it, Charsets.UTF_8.name()) }
        MovementSavedFilter(
            text = parts.getOrNull(0).orEmpty(),
            type = parts.getOrNull(1)?.takeIf { it.isNotBlank() },
            reviewed = parts.getOrNull(2)?.takeIf { it.isNotBlank() }?.toBooleanStrictOrNull(),
            range = parts.getOrNull(3)?.let { QuickRange.valueOf(it) } ?: QuickRange.All,
            groupMode = parts.getOrNull(4)?.let { MovementGroupMode.valueOf(it) } ?: MovementGroupMode.Date,
            categoryId = parts.getOrNull(5)?.takeIf { it.isNotBlank() },
            accountId = parts.getOrNull(6)?.takeIf { it.isNotBlank() },
            dateFrom = parts.getOrNull(7).orEmpty(),
            dateTo = parts.getOrNull(8).orEmpty(),
            minAmount = parts.getOrNull(9).orEmpty(),
            maxAmount = parts.getOrNull(10).orEmpty(),
            onlyLinked = parts.getOrNull(11)?.toBooleanStrictOrNull() ?: false,
            onlyDuplicates = parts.getOrNull(12)?.toBooleanStrictOrNull() ?: false
        )
    }.getOrNull()
}

private fun String.urlPart(): String = java.net.URLEncoder.encode(this, Charsets.UTF_8.name())

enum class QuickRange {
    All,
    Last30Days,
    LastMonth,
    ThisQuarter,
    ThisYear,
    LastYear,
    ThisMonth;

    fun activeLabel(): String = when (this) {
        Last30Days -> "30 días"
        LastMonth -> "Mes pasado"
        ThisQuarter -> "Trimestre"
        ThisYear -> "Año"
        LastYear -> "Año pasado"
        ThisMonth -> "Mes"
        All -> "Todo"
    }

    fun toDates(today: LocalDate = LocalDate.now()): Pair<String, String>? {
        val formatter = DateTimeFormatter.ISO_LOCAL_DATE
        return when (this) {
            All -> null
            Last30Days -> today.minusDays(30).format(formatter) to today.format(formatter)
            LastMonth -> {
                val start = today.minusMonths(1).withDayOfMonth(1)
                start.format(formatter) to start.withDayOfMonth(start.lengthOfMonth()).format(formatter)
            }
            ThisQuarter -> {
                val quarterStartMonth = (((today.monthValue - 1) / 3) * 3) + 1
                val start = LocalDate.of(today.year, quarterStartMonth, 1)
                start.format(formatter) to today.format(formatter)
            }
            ThisYear -> LocalDate.of(today.year, 1, 1).format(formatter) to today.format(formatter)
            LastYear -> {
                val start = LocalDate.of(today.year - 1, 1, 1)
                start.format(formatter) to LocalDate.of(today.year - 1, 12, 31).format(formatter)
            }
            ThisMonth -> today.withDayOfMonth(1).format(formatter) to today.format(formatter)
        }
    }
}

@Composable
fun MovementsInsightCard(totals: List<MovementTotal>, hidden: Boolean) {
    val rows = totals.ifEmpty { listOf(MovementTotal("EUR", 0, 0.0, 0.0, 0.0)) }
    val heroBrush = Brush.linearGradient(
        colors = listOf(Color(0xFF07312E), Color(0xFF0B213A), Color(0xFF0C1729))
    )
    Card(
        colors = CardDefaults.cardColors(containerColor = Color.Transparent),
        elevation = CardDefaults.cardElevation(defaultElevation = 6.dp),
        border = androidx.compose.foundation.BorderStroke(1.dp, Color(0xFF1FD6A8).copy(alpha = 0.34f)),
        shape = RoundedCornerShape(24.dp),
        modifier = Modifier.fillMaxWidth()
    ) {
        Column(
            Modifier
                .fillMaxWidth()
                .background(heroBrush, RoundedCornerShape(24.dp))
                .padding(18.dp),
            verticalArrangement = Arrangement.spacedBy(ContaSpacing.md)
        ) {
            rows.forEach { total ->
                val flowTotal = (total.income + total.expense).coerceAtLeast(1.0)
                val incomeRatio = (total.income / flowTotal).toFloat().coerceIn(0.05f, 0.95f)
                Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                    Column(Modifier.weight(1f)) {
                        Text(
                            (stringResource(R.string.movements_resultado_visible) + " · " + total.currency).uppercase(),
                            color = Color.White.copy(alpha = 0.68f),
                            style = MaterialTheme.typography.labelSmall,
                            fontWeight = FontWeight.Bold
                        )
                        Text(
                            signedMoney(total.net, hidden, total.currency),
                            color = if (total.net >= 0.0) Color(0xFF2EE8B6) else Color(0xFFFF8A80),
                            style = MaterialTheme.typography.headlineMedium,
                            fontWeight = FontWeight.Black
                        )
                    }
                    StatusChip(stringResource(R.string.movements_mov, total.count), Color(0xFF74B9FF))
                }
                Row(
                    Modifier
                        .fillMaxWidth()
                        .height(8.dp)
                        .background(Color.White.copy(alpha = 0.10f), RoundedCornerShape(50)),
                    horizontalArrangement = Arrangement.spacedBy(3.dp)
                ) {
                    Box(Modifier.weight(incomeRatio).height(8.dp).background(Color(0xFF2EE8B6), RoundedCornerShape(50)))
                    Box(Modifier.weight((1f - incomeRatio).coerceAtLeast(0.05f)).height(8.dp).background(Color(0xFFFF8A80), RoundedCornerShape(50)))
                }
                Row(horizontalArrangement = Arrangement.spacedBy(ContaSpacing.sm), modifier = Modifier.fillMaxWidth()) {
                    DarkMiniMetric("↑ " + stringResource(R.string.movements_ingresos), money(total.income, hidden, total.currency), Color(0xFF2EE8B6), Modifier.weight(1f))
                    DarkMiniMetric("↓ " + stringResource(R.string.movements_gastos), money(total.expense, hidden, total.currency), Color(0xFFFF8A80), Modifier.weight(1f))
                }
            }
        }
    }
}



