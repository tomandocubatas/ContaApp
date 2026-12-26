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
import androidx.compose.foundation.layout.FlowRow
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
@OptIn(androidx.compose.foundation.layout.ExperimentalLayoutApi::class)
@Composable
fun AccountsScreen(
    state: ContaUiState,
    focusAccountId: String? = null,
    onFocusConsumed: () -> Unit = {}
) {
    var selectedAccount by remember { mutableStateOf<BankAccountBalance?>(null) }
    var query by remember { mutableStateOf("") }
    var bankFilter by remember { mutableStateOf<String?>(null) }
    var balanceFilter by remember { mutableStateOf(AccountBalanceFilter.All) }
    val banks = state.accounts.map { it.bankName.ifBlank { "Banco" } }.distinct().sorted()
    val filteredAccounts = state.accounts
        .filter { account ->
            val matchesText = query.isBlank() ||
                account.accountName.contains(query, ignoreCase = true)
            val matchesBank = bankFilter == null || account.bankName.ifBlank { "Banco" } == bankFilter
            val matchesBalance = when (balanceFilter) {
                AccountBalanceFilter.All -> true
                AccountBalanceFilter.Positive -> account.balance >= 0.0
                AccountBalanceFilter.Negative -> account.balance < 0.0
            }
            matchesText && matchesBank && matchesBalance
        }
        .sortedByDescending { kotlin.math.abs(it.balance) }

    LaunchedEffect(focusAccountId, state.accounts) {
        focusAccountId?.let { id ->
            selectedAccount = state.accounts.firstOrNull { it.id == id }
            onFocusConsumed()
        }
    }

    BoxWithConstraints(Modifier.fillMaxSize()) {
        val isTablet = maxWidth >= 760.dp

        LazyColumn(Modifier.fillMaxSize().padding(if (isTablet) 24.dp else 16.dp), verticalArrangement = Arrangement.spacedBy(ContaSpacing.sm)) {
            item { SectionHeader(stringResource(R.string.accounts_cuentas), "${filteredAccounts.size} visibles") }
            item {
                AccountsTotalCard(accounts = filteredAccounts, hidden = state.privacyMode)
            }
            item {
                FilterPanel {
                    OutlinedTextField(
                        value = query,
                        onValueChange = { query = it },
                        leadingIcon = { Icon(painterResource(R.drawable.ic_bank), contentDescription = null) },
                        label = { Text(stringResource(R.string.accounts_buscar_cuenta)) },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth()
                    )
                    BankCombo(
                        banks = banks,
                        selected = bankFilter,
                        onSelected = { bankFilter = it }
                    )
                    FlowRow(horizontalArrangement = Arrangement.spacedBy(ContaSpacing.xs), verticalArrangement = Arrangement.spacedBy(ContaSpacing.xs), modifier = Modifier.fillMaxWidth()) {
                        FilterButton(stringResource(R.string.accounts_todas), balanceFilter == AccountBalanceFilter.All) { balanceFilter = AccountBalanceFilter.All }
                        FilterButton(stringResource(R.string.accounts_positivas), balanceFilter == AccountBalanceFilter.Positive) { balanceFilter = AccountBalanceFilter.Positive }
                        FilterButton(stringResource(R.string.accounts_negativas), balanceFilter == AccountBalanceFilter.Negative) { balanceFilter = AccountBalanceFilter.Negative }
                    }
                }
            }
            if (state.isLoading && state.accounts.isEmpty()) {
                item { SkeletonCard(lines = 4) }
                item { SkeletonCard(lines = 4) }
            }
            filteredAccounts.groupBy { it.bankName.ifBlank { "Banco" } }.forEach { (bank, accounts) ->
                item { BankAccountsCard(bank, accounts, state.privacyMode, onClick = { selectedAccount = it }) }
            }
            item { EmptyHint(filteredAccounts.isEmpty(), "No hay cuentas para los filtros actuales.") }
        }
    }

    selectedAccount?.let { account ->
        AccountDetailDialog(
            account = account,
            movements = state.movements.filter { movement -> movement.accountId == account.id || movement.accountName == account.accountName },
            hidden = state.privacyMode,
            onDismiss = { selectedAccount = null }
        )
    }
}

enum class AccountBalanceFilter {
    All,
    Positive,
    Negative
}

@Composable
fun BankCombo(
    banks: List<String>,
    selected: String?,
    onSelected: (String?) -> Unit
) {
    var expanded by remember { mutableStateOf(false) }
    Box {
        OutlinedButton(
            onClick = { expanded = true },
            shape = RoundedCornerShape(ContaRadius.md),
            modifier = Modifier.fillMaxWidth(),
            contentPadding = PaddingValues(horizontal = ContaSpacing.md, vertical = ContaSpacing.md)
        ) {
            Icon(painterResource(R.drawable.ic_bank), contentDescription = null, tint = ContaTeal, modifier = Modifier.size(18.dp))
            Spacer(Modifier.width(8.dp))
            Text(selected ?: "Todos los bancos", modifier = Modifier.weight(1f), maxLines = 1, overflow = TextOverflow.Ellipsis)
            Text(stringResource(R.string.accounts_v), color = MaterialTheme.colorScheme.onSurfaceVariant, fontWeight = FontWeight.Bold)
        }
        DropdownMenu(expanded = expanded, onDismissRequest = { expanded = false }) {
            DropdownMenuItem(
                text = { Text(stringResource(R.string.accounts_todos_los_bancos)) },
                onClick = {
                    onSelected(null)
                    expanded = false
                },
                leadingIcon = { Icon(painterResource(R.drawable.ic_bank), contentDescription = null) }
            )
            banks.forEach { bank ->
                DropdownMenuItem(
                    text = { Text(bank) },
                    onClick = {
                        onSelected(bank)
                        expanded = false
                    },
                    leadingIcon = { Icon(painterResource(R.drawable.ic_bank), contentDescription = null) }
                )
            }
        }
    }
}

@Composable
fun BankAccountsCard(
    bank: String,
    accounts: List<BankAccountBalance>,
    hidden: Boolean,
    onClick: (BankAccountBalance) -> Unit
) {
    val total = accounts.sumOf { it.balance }
    val accent = if (total >= 0.0) ContaTeal else ContaDanger
    Card(
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        elevation = ContaCardDefaults.elevation(),
        border = ContaCardDefaults.accentBorder(accent),
        shape = RoundedCornerShape(22.dp),
        modifier = Modifier.fillMaxWidth()
    ) {
        Column(
            Modifier
                .fillMaxWidth()
                .background(
                    Brush.linearGradient(listOf(accent.copy(alpha = 0.10f), Color.Transparent)),
                    RoundedCornerShape(22.dp)
                )
                .padding(ContaSpacing.lg),
            verticalArrangement = Arrangement.spacedBy(ContaSpacing.sm)
        ) {
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(ContaSpacing.sm), modifier = Modifier.weight(1f)) {
                    Box(
                        Modifier
                            .size(42.dp)
                            .background(accent.copy(alpha = 0.18f), RoundedCornerShape(ContaRadius.md)),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(painterResource(R.drawable.ic_bank), contentDescription = null, tint = accent, modifier = Modifier.size(21.dp))
                    }
                    Column {
                        Text(bank, color = MaterialTheme.colorScheme.onSurface, fontWeight = FontWeight.Bold, maxLines = 1, overflow = TextOverflow.Ellipsis)
                        Text(stringResource(R.string.accounts_cuentas_2, accounts.size), color = MaterialTheme.colorScheme.onSurfaceVariant, style = MaterialTheme.typography.labelMedium)
                    }
                }
                StatusChip(money(total, hidden), if (total >= 0.0) ContaIncome else ContaDanger)
            }
            accounts.forEach { account ->
                Row(
                    Modifier
                        .fillMaxWidth()
                        .background(MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.42f), RoundedCornerShape(ContaRadius.md))
                        .clickable { onClick(account) }
                        .padding(horizontal = ContaSpacing.md, vertical = ContaSpacing.sm),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                        Text(account.accountName.ifBlank { "Cuenta" }, color = MaterialTheme.colorScheme.onSurface, fontWeight = FontWeight.SemiBold, maxLines = 1, overflow = TextOverflow.Ellipsis)
                        Text(account.currency, color = MaterialTheme.colorScheme.onSurfaceVariant, style = MaterialTheme.typography.labelSmall)
                    }
                    Text(
                        money(account.balance, hidden, account.currency),
                        color = if (account.balance >= 0.0) MaterialTheme.colorScheme.onSurface else ContaDanger,
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Black
                    )
                }
            }
        }
    }
}

@Composable
fun AccountBankHeader(bank: String, total: Double, hidden: Boolean) {
    val accent = if (total >= 0.0) ContaIncome else ContaDanger
    Column(Modifier.fillMaxWidth().padding(top = ContaSpacing.sm), verticalArrangement = Arrangement.spacedBy(ContaSpacing.xs)) {
        Row(
            Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Row(
                horizontalArrangement = Arrangement.spacedBy(ContaSpacing.sm),
                verticalAlignment = Alignment.CenterVertically,
                modifier = Modifier.weight(1f)
            ) {
                Box(
                    Modifier
                        .size(28.dp)
                        .background(ExecutiveSky.copy(alpha = 0.14f), androidx.compose.foundation.shape.CircleShape),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(painterResource(R.drawable.ic_bank), contentDescription = null, tint = ExecutiveSky, modifier = Modifier.size(15.dp))
                }
                Text(bank, color = MaterialTheme.colorScheme.onSurface, fontWeight = FontWeight.Black, maxLines = 1, overflow = TextOverflow.Ellipsis)
            }
            StatusChip(money(total, hidden), accent)
        }
        androidx.compose.material3.HorizontalDivider(color = MaterialTheme.colorScheme.outline.copy(alpha = 0.16f))
    }
}

@Composable
fun AccountsTotalCard(accounts: List<BankAccountBalance>, hidden: Boolean) {
    val total = accounts.sumOf { it.balance }
    val negative = accounts.count { it.balance < 0.0 }
    val positive = accounts.size - negative
    val vaultBrush = Brush.linearGradient(
        listOf(Color(0xFF07233E), Color(0xFF0A1D35), Color(0xFF0C1524))
    )
    Card(
        colors = CardDefaults.cardColors(containerColor = Color.Transparent),
        elevation = CardDefaults.cardElevation(defaultElevation = 6.dp),
        border = androidx.compose.foundation.BorderStroke(1.dp, Color(0xFF38BDF8).copy(alpha = 0.34f)),
        shape = RoundedCornerShape(24.dp),
        modifier = Modifier.fillMaxWidth()
    ) {
        Box(Modifier.fillMaxWidth().background(vaultBrush, RoundedCornerShape(24.dp))) {
            Canvas(Modifier.matchParentSize()) {
                drawCircle(
                    brush = Brush.radialGradient(
                        listOf(Color(0xFF38BDF8).copy(alpha = 0.22f), Color.Transparent),
                        center = androidx.compose.ui.geometry.Offset(size.width * 0.88f, size.height * 0.16f),
                        radius = size.width * 0.45f
                    ),
                    radius = size.width * 0.45f,
                    center = androidx.compose.ui.geometry.Offset(size.width * 0.88f, size.height * 0.16f)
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
                        stringResource(R.string.accounts_patrimonio_en_cuentas),
                        color = Color.White.copy(alpha = 0.72f),
                        style = MaterialTheme.typography.labelLarge
                    )
                    Box(
                        Modifier
                            .background(Color.White.copy(alpha = 0.12f), RoundedCornerShape(50))
                            .padding(horizontal = 10.dp, vertical = 4.dp)
                    ) {
                        Text(
                            "${accounts.size} ${if (accounts.size == 1) "cuenta" else "cuentas"}",
                            color = Color(0xFF7DD3FC),
                            style = MaterialTheme.typography.labelSmall,
                            fontWeight = FontWeight.Bold
                        )
                    }
                }
                FitText(
                    money(total, hidden),
                    color = Color.White,
                    style = MaterialTheme.typography.headlineMedium,
                    fontWeight = FontWeight.Black
                )
                Row(
                    Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(ContaSpacing.sm)
                ) {
                    DarkMiniMetric(
                        label = "En positivo",
                        value = "$positive",
                        color = Color(0xFF2EE8B6),
                        modifier = Modifier.weight(1f)
                    )
                    DarkMiniMetric(
                        label = "En negativo",
                        value = "$negative",
                        color = if (negative > 0) Color(0xFFFF7B7B) else Color.White.copy(alpha = 0.72f),
                        modifier = Modifier.weight(1f)
                    )
                }
            }
        }
    }
}

@Composable
fun AccountRow(account: BankAccountBalance, hidden: Boolean, onClick: () -> Unit) {
    val isPositive = account.balance >= 0.0
    val accent = if (isPositive) ExecutiveSky else ContaDanger
    Card(
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        elevation = ContaCardDefaults.elevation(), border = ContaCardDefaults.border(),
        shape = RoundedCornerShape(ContaRadius.lg)
    ) {
        Row(
            Modifier.fillMaxWidth().clickable(onClick = onClick).padding(horizontal = ContaSpacing.md, vertical = ContaSpacing.md),
            horizontalArrangement = Arrangement.spacedBy(ContaSpacing.md),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Box(
                Modifier
                    .size(44.dp)
                    .background(accent.copy(alpha = 0.14f), androidx.compose.foundation.shape.CircleShape),
                contentAlignment = Alignment.Center
            ) {
                Text(account.bankName.take(1).ifBlank { "C" }, color = accent, fontWeight = FontWeight.Black)
            }
            Column(Modifier.weight(1f)) {
                Text(account.accountName.ifBlank { "Cuenta" }, fontWeight = FontWeight.Bold, maxLines = 1, overflow = TextOverflow.Ellipsis)
                Text(account.bankName.ifBlank { "Banco" }, color = MaterialTheme.colorScheme.onSurfaceVariant, style = MaterialTheme.typography.bodySmall, maxLines = 1, overflow = TextOverflow.Ellipsis)
            }
            Text(
                money(account.balance, hidden, account.currency),
                color = if (isPositive) MaterialTheme.colorScheme.onSurface else ContaDanger,
                fontWeight = FontWeight.Black
            )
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
fun AccountDetailDialog(
    account: BankAccountBalance,
    movements: List<com.contaapp.android.domain.Movement>,
    hidden: Boolean,
    onDismiss: () -> Unit
) {
    val income = movements.filter { it.amount > 0.0 }.sumOf { it.amount }
    val expense = movements.filter { it.amount < 0.0 }.sumOf { kotlin.math.abs(it.amount) }
    val net = income - expense
    val isPositive = account.balance >= 0.0
    val accent = if (isPositive) Color(0xFF2EE8B6) else Color(0xFFFF7B7B)
    val vaultBrush = Brush.linearGradient(
        listOf(Color(0xFF07233E), Color(0xFF0A1D35), Color(0xFF0C1524))
    )
    val haptics = androidx.compose.ui.platform.LocalHapticFeedback.current
    val context = androidx.compose.ui.platform.LocalContext.current
    var copied by remember(account.id) { mutableStateOf(false) }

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
                border = androidx.compose.foundation.BorderStroke(1.dp, accent.copy(alpha = 0.36f)),
                shape = RoundedCornerShape(24.dp),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(
                    Modifier
                        .fillMaxWidth()
                        .background(vaultBrush, RoundedCornerShape(24.dp))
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
                        Icon(painterResource(R.drawable.ic_bank), contentDescription = null, tint = Color.White, modifier = Modifier.size(26.dp))
                    }
                    Text(
                        account.bankName.ifBlank { "Banco" }.uppercase(),
                        color = Color.White.copy(alpha = 0.68f),
                        style = MaterialTheme.typography.labelSmall,
                        fontWeight = FontWeight.Bold
                    )
                    FitText(
                        money(account.balance, hidden, account.currency),
                        color = Color.White,
                        style = MaterialTheme.typography.headlineLarge,
                        fontWeight = FontWeight.Black
                    )
                    Text(
                        account.accountName.ifBlank { "Cuenta" },
                        color = Color.White,
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Bold,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    Row(horizontalArrangement = Arrangement.spacedBy(ContaSpacing.xs)) {
                        StatusChip(account.currency, Color(0xFF7DD3FC))
                        StatusChip(if (isPositive) "✓ Saldo positivo" else "En negativo", accent)
                    }
                }
            }

            OutlinedButton(
                onClick = {
                    haptics.performHapticFeedback(androidx.compose.ui.hapticfeedback.HapticFeedbackType.TextHandleMove)
                    val clipboard = context.getSystemService(android.content.Context.CLIPBOARD_SERVICE) as? android.content.ClipboardManager
                    val summary = "${account.bankName} · ${account.accountName}: ${money(account.balance, hidden, account.currency)}"
                    clipboard?.setPrimaryClip(android.content.ClipData.newPlainText("Cuenta ContaApp", summary))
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
                    if (copied) "✓ Resumen copiado" else "Copiar saldo de cuenta",
                    color = if (copied) ContaIncome else MaterialTheme.colorScheme.onSurface,
                    fontWeight = FontWeight.SemiBold
                )
            }

            if (movements.isNotEmpty()) {
                Text(stringResource(R.string.accounts_resumen_visible), color = MaterialTheme.colorScheme.onSurface, fontWeight = FontWeight.Bold)
                Row(horizontalArrangement = Arrangement.spacedBy(ContaSpacing.sm), modifier = Modifier.fillMaxWidth()) {
                    AccountDetailMetric(stringResource(R.string.accounts_ingresos), money(income, hidden, account.currency), ContaIncome, Modifier.weight(1f))
                    AccountDetailMetric(stringResource(R.string.accounts_gastos), money(expense, hidden, account.currency), ContaExpense, Modifier.weight(1f))
                    AccountDetailMetric(stringResource(R.string.accounts_neto), money(net, hidden, account.currency), if (net >= 0.0) ContaIncome else ContaDanger, Modifier.weight(1f))
                }
                Card(
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                    elevation = ContaCardDefaults.elevation(), border = ContaCardDefaults.border(),
                    shape = RoundedCornerShape(ContaRadius.xl)
                ) {
                    Column(Modifier.fillMaxWidth().padding(ContaSpacing.md), verticalArrangement = Arrangement.spacedBy(ContaSpacing.sm)) {
                        Text(stringResource(R.string.accounts_actividad_reciente), color = MaterialTheme.colorScheme.onSurface, fontWeight = FontWeight.Bold)
                        val recent = movements.sortedByDescending { it.date }.take(4)
                        recent.forEachIndexed { index, movement ->
                            AccountMovementMiniRow(movement, hidden)
                            if (index < recent.lastIndex) {
                                androidx.compose.material3.HorizontalDivider(color = MaterialTheme.colorScheme.outline.copy(alpha = 0.14f))
                            }
                        }
                    }
                }
            } else {
                EmptyHint(true, "No hay movimientos visibles vinculados a esta cuenta en la caché actual.")
            }

            Button(
                onClick = onDismiss,
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(50)
            ) {
                Text(stringResource(R.string.accounts_cerrar), fontWeight = FontWeight.Bold)
            }
        }
    }
}

@Composable
fun AccountMovementMiniRow(movement: com.contaapp.android.domain.Movement, hidden: Boolean) {
    val accent = if (movement.amount >= 0.0) ContaIncome else ContaDanger
    Row(Modifier.fillMaxWidth().padding(vertical = 2.dp), horizontalArrangement = Arrangement.spacedBy(ContaSpacing.sm), verticalAlignment = Alignment.CenterVertically) {
        Box(Modifier.size(34.dp).background(accent.copy(alpha = 0.12f), androidx.compose.foundation.shape.CircleShape), contentAlignment = Alignment.Center) {
            Icon(painterResource(movementIcon(movement)), contentDescription = null, tint = accent, modifier = Modifier.size(16.dp))
        }
        Column(Modifier.weight(1f)) {
            Text(movement.description, color = MaterialTheme.colorScheme.onSurface, style = MaterialTheme.typography.labelMedium, fontWeight = FontWeight.Bold, maxLines = 1, overflow = TextOverflow.Ellipsis)
            Text(movement.date.take(10), color = MaterialTheme.colorScheme.onSurfaceVariant, style = MaterialTheme.typography.labelSmall)
        }
        Text(signedMoney(movement.amount, hidden), color = accent, fontWeight = FontWeight.Black, style = MaterialTheme.typography.labelMedium)
    }
}

@Composable
fun AccountDetailMetric(title: String, value: String, color: Color, modifier: Modifier = Modifier) {
    Column(
        modifier
            .background(color.copy(alpha = 0.10f), RoundedCornerShape(ContaRadius.lg))
            .padding(ContaSpacing.sm),
        verticalArrangement = Arrangement.spacedBy(2.dp)
    ) {
        Text(title, color = MaterialTheme.colorScheme.onSurfaceVariant, style = MaterialTheme.typography.labelSmall, maxLines = 1)
        FitText(value, color = color, fontWeight = FontWeight.Black, style = MaterialTheme.typography.labelMedium)
    }
}



