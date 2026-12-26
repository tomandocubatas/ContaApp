@file:OptIn(androidx.compose.material3.ExperimentalMaterial3Api::class)

package com.contaapp.android.ui.screens

import com.contaapp.android.domain.RentalMonth

import androidx.activity.compose.BackHandler
import androidx.annotation.DrawableRes
import com.contaapp.android.ui.theme.ContaSpacing
import com.contaapp.android.ui.theme.ContaRadius
import androidx.compose.ui.res.stringResource
import androidx.compose.animation.Crossfade
import androidx.compose.ui.draw.clip
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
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
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Notifications
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Badge
import androidx.compose.material3.BadgedBox
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.NavigationRail
import androidx.compose.material3.NavigationRailItemDefaults
import androidx.compose.material3.NavigationBarItemDefaults
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationRailItem
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.material3.pulltorefresh.PullToRefreshBox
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
enum class Tab(val label: String, val shortLabel: String, @DrawableRes val iconRes: Int) {
    Home("Inicio", "Inicio", R.drawable.ic_home),
    Agenda("Agenda", "Agenda", R.drawable.ic_calendar),
    Movements("Movimientos", "Movs", R.drawable.ic_receipt),
    Accounts("Cuentas", "Cuentas", R.drawable.ic_bank),
    Charts("Gráficas", "Gráfs", R.drawable.ic_chart),
    Budgets("Presupuestos", "Presup.", R.drawable.ic_receipt),
    Savings("Ahorro", "Ahorro", R.drawable.ic_shield),
    Insights("Análisis", "Análisis", R.drawable.ic_chart),
    Notifications("Avisos", "Avisos", R.drawable.ic_shield),
    Debt("Deuda", "Deuda", R.drawable.ic_credit_card),
    Insurance("Seguros", "Seguro", R.drawable.ic_shield),
    Rentals("Alquileres", "Alquiler", R.drawable.ic_home),
    Settings("Ajustes", "Ajustes", R.drawable.ic_settings),
    More("Más", "Más", R.drawable.ic_menu)
}

private data class DetailTarget(val tab: Tab, val id: String?)

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun MainScaffold(
    state: ContaUiState,
    onLogout: () -> Unit,
    onRefresh: () -> Unit,
    onHomeFiltersChanged: (MovementFilters) -> Unit,
    onChartFiltersChanged: (MovementFilters) -> Unit,
    onRentalsFiltersChanged: (MovementFilters) -> Unit = onChartFiltersChanged,
    onLoadBudgets: (Boolean) -> Unit = {},
    onLoadSavings: (Boolean) -> Unit = {},
    onLoadNotifications: (Boolean) -> Unit = {},
    onLoadInsights: (Boolean) -> Unit = {},
    onCalendarMonthChanged: (Int, Int) -> Unit,
    onLoadRentalPropertyMonths: suspend (String, Int) -> List<RentalMonth>,
    onMovementFiltersChanged: (MovementFilters) -> Unit,
    onTogglePrivacy: () -> Unit,
    onToggleDarkMode: () -> Unit,
    onToggleDynamicColor: () -> Unit,
    onTogglePrivacyDefault: () -> Unit,
    onAutoLockSecondsChanged: (Int) -> Unit = {},
    onCacheTtlChanged: (Int) -> Unit,
    onRefreshCacheEntry: (String) -> Unit,
    onClearCache: () -> Unit,
    onExportMovements: () -> Unit,
    onShowAttentionNotification: () -> Unit,
    onClearSnackbar: () -> Unit = {}
) {
    var selectedTab by remember { mutableStateOf(Tab.Home) }
    var detailTarget by remember { mutableStateOf<DetailTarget?>(null) }
    BackHandler(enabled = selectedTab != Tab.Home) {
        selectedTab = Tab.Home
    }
    var showExportConfirmation by remember { mutableStateOf(false) }
    val snackbarHostState = remember { SnackbarHostState() }
    LaunchedEffect(state.snackbarMessage) {
        state.snackbarMessage?.let { message ->
            snackbarHostState.showSnackbar(message)
            onClearSnackbar()
        }
    }
    val requestExport = {
        if (state.privacyMode) showExportConfirmation = true else onExportMovements()
    }
    if (showExportConfirmation) {
        androidx.compose.material3.AlertDialog(
            onDismissRequest = { showExportConfirmation = false },
            title = { Text(stringResource(R.string.movements_export_private_title)) },
            text = { Text(stringResource(R.string.movements_export_private_message)) },
            confirmButton = {
                androidx.compose.material3.TextButton(onClick = { showExportConfirmation = false; onExportMovements() }) {
                    Text(stringResource(R.string.movements_export_csv))
                }
            },
            dismissButton = {
                androidx.compose.material3.TextButton(onClick = { showExportConfirmation = false }) {
                    Text(stringResource(R.string.movements_export_cancel))
                }
            }
        )
    }

    BoxWithConstraints(Modifier.fillMaxSize()) {
        val isTablet = maxWidth >= 720.dp
        LaunchedEffect(isTablet, selectedTab) {
            if (isTablet && selectedTab == Tab.More) {
                selectedTab = Tab.Home
            }
        }

        Scaffold(
            snackbarHost = {
                SnackbarHost(snackbarHostState) { data ->
                    androidx.compose.material3.Snackbar(
                        snackbarData = data,
                        shape = RoundedCornerShape(ContaRadius.lg),
                        containerColor = MaterialTheme.colorScheme.surfaceVariant,
                        contentColor = MaterialTheme.colorScheme.onSurface
                    )
                }
            },
            topBar = {
                AppTopBar(
                    selectedTab = selectedTab,
                    userName = state.userName,
                    lastUpdatedLabel = state.lastUpdatedLabel,
                    privacyMode = state.privacyMode,
                    unreadNotificationsCount = state.unreadNotificationsCount,
                    onOpenNotifications = { selectedTab = Tab.Notifications },
                    onTogglePrivacy = onTogglePrivacy,
                    onRefresh = onRefresh,
                    onLogout = onLogout
                )
            },
            bottomBar = {
                if (!isTablet) {
                    ContaBottomBar(selectedTab = selectedTab, onSelected = { selectedTab = it })
                }
            }
        ) { padding ->
            Row(
                modifier = Modifier
                    .fillMaxSize()
                    .background(MaterialTheme.colorScheme.background)
                    .padding(padding)
            ) {
                if (isTablet) {
                    ContaNavigationRail(selectedTab = selectedTab, onSelected = { selectedTab = it })
                }

                Column(
                    modifier = Modifier
                        .fillMaxSize()
                        .weight(1f)
                ) {
                    ErrorBanner(state.error, onRetry = onRefresh)
                    val isSyncingAny = state.isLoading || state.isMovementsLoading || state.isCalendarLoading || state.isChartsLoading || state.isRentalsLoading || state.isBudgetsLoading || state.isSavingsLoading || state.isNotificationsLoading || state.isInsightsLoading
                    val syncPhase = rememberSyncPhase(isSyncingAny)
                    Box(Modifier.fillMaxWidth().weight(1f)) {
                    PullToRefreshBox(
                        isRefreshing = isSyncingAny,
                        onRefresh = onRefresh,
                        modifier = Modifier.fillMaxSize(),
                        indicator = {}
                    ) {
                        AdaptiveScreenFrame(isTablet = isTablet) {
                            Crossfade(targetState = selectedTab, label = "tab-transition") { currentTab ->
                            when (currentTab) {
                                Tab.Home -> HomeScreen(state, onHomeFiltersChanged, onNavigate = { selectedTab = it }, isSyncing = syncPhase == SyncPhase.Syncing)
                                Tab.Agenda -> AgendaScreen(
                                    state = state,
                                    onMonthChanged = onCalendarMonthChanged
                                )
                                Tab.Movements -> MovementsScreen(
                                    state = state,
                                    onMovementFiltersChanged = onMovementFiltersChanged,
                                    onExportMovements = requestExport,
                                    focusMovementId = detailTarget.takeIf { it?.tab == Tab.Movements }?.id,
                                    onFocusConsumed = { detailTarget = null }
                                )
                                Tab.Accounts -> AccountsScreen(
                                    state = state,
                                    focusAccountId = detailTarget.takeIf { it?.tab == Tab.Accounts }?.id,
                                    onFocusConsumed = { detailTarget = null }
                                )
                                Tab.Charts -> ChartsScreen(state, onChartFiltersChanged)
                                Tab.Budgets -> BudgetsScreen(
                                    state = state,
                                    onLoadBudgets = onLoadBudgets,
                                    focusBudgetId = detailTarget.takeIf { it?.tab == Tab.Budgets }?.id,
                                    onFocusConsumed = { detailTarget = null }
                                )
                                Tab.Savings -> SavingsScreen(
                                    state = state,
                                    onLoadSavings = onLoadSavings
                                )
                                Tab.Insights -> InsightsScreen(
                                    state = state,
                                    onLoadInsights = onLoadInsights
                                )
                                Tab.Notifications -> NotificationsScreen(
                                    state = state,
                                    onLoadNotifications = onLoadNotifications
                                )
                                Tab.Debt -> DebtScreen(
                                    state = state,
                                    focusDebtId = detailTarget.takeIf { it?.tab == Tab.Debt }?.id,
                                    onFocusConsumed = { detailTarget = null }
                                )
                                Tab.Insurance -> InsuranceScreen(
                                    state = state,
                                    focusInsuranceId = detailTarget.takeIf { it?.tab == Tab.Insurance }?.id,
                                    onFocusConsumed = { detailTarget = null }
                                )
                                Tab.Rentals -> RentalsScreen(
                                    state = state,
                                    onRentalsFiltersChanged = onRentalsFiltersChanged,
                                    onLoadPropertyMonths = onLoadRentalPropertyMonths,
                                    focusPropertyId = detailTarget.takeIf { it?.tab == Tab.Rentals }?.id,
                                    onFocusConsumed = { detailTarget = null }
                                )
                                Tab.Settings -> SettingsScreen(
                                    state = state,
                                    onRefresh = onRefresh,
                                    onToggleDarkMode = onToggleDarkMode,
                                    onToggleDynamicColor = onToggleDynamicColor,
                                    onTogglePrivacyDefault = onTogglePrivacyDefault,
                                    onAutoLockSecondsChanged = onAutoLockSecondsChanged,
                                    onCacheTtlChanged = onCacheTtlChanged,
                                    onRefreshCacheEntry = onRefreshCacheEntry,
                                    onClearCache = onClearCache,
                                    onExportMovements = requestExport,
                                    onShowAttentionNotification = onShowAttentionNotification,
                                    onLogout = onLogout
                                )
                                Tab.More -> MoreScreen(
                                    state = state,
                                    onOpen = { selectedTab = it },
                                    onOpenResult = { result ->
                                        selectedTab = result.tab
                                        detailTarget = DetailTarget(result.tab, result.targetId)
                                    }
                                )
                            }
                            }
                        }
                    }
                    SyncCapsule(syncPhase, Modifier.align(Alignment.TopCenter))
                }
                }
            }
        }
    }
}

@Composable
fun AppTopBar(
    selectedTab: Tab,
    userName: String,
    lastUpdatedLabel: String?,
    privacyMode: Boolean,
    unreadNotificationsCount: Int = 0,
    onOpenNotifications: () -> Unit = {},
    onTogglePrivacy: () -> Unit,
    onRefresh: () -> Unit,
    onLogout: () -> Unit
) {
    TopAppBar(
        title = {
            WithCappedFontScale {
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(ContaSpacing.md)) {
                Box(
                    Modifier
                        .size(38.dp)
                        .background(MaterialTheme.colorScheme.primary.copy(alpha = 0.13f), RoundedCornerShape(ContaRadius.md)),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(painterResource(R.drawable.ic_brand_mark), contentDescription = null, tint = Color.Unspecified, modifier = Modifier.size(30.dp))
                }
                Column {
                    Text(selectedTab.label, fontWeight = FontWeight.ExtraBold, style = MaterialTheme.typography.headlineSmall)
                    Row(
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Box(
                            Modifier
                                .size(7.dp)
                                .background(MaterialTheme.colorScheme.primary, CircleShape)
                        )
                        Text(
                            listOfNotNull(
                                userName.ifBlank { "Vista segura" },
                                lastUpdatedLabel?.takeIf { it.isNotBlank() }
                            ).joinToString(" · "),
                            style = MaterialTheme.typography.labelMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                }
            }
            }
        },
        actions = {
            val haptic = androidx.compose.ui.platform.LocalHapticFeedback.current
            val notificationsActive = selectedTab == Tab.Notifications
            Box(
                modifier = Modifier
                    .padding(end = ContaSpacing.xs)
                    .size(40.dp)
                    .background(
                        if (notificationsActive) MaterialTheme.colorScheme.primary.copy(alpha = 0.18f) else MaterialTheme.colorScheme.surface,
                        CircleShape
                    )
                    .border(
                        1.dp,
                        if (notificationsActive) MaterialTheme.colorScheme.primary.copy(alpha = 0.55f) else MaterialTheme.colorScheme.outline.copy(alpha = 0.42f),
                        CircleShape
                    ),
                contentAlignment = Alignment.Center
            ) {
                IconButton(onClick = {
                    haptic.performHapticFeedback(androidx.compose.ui.hapticfeedback.HapticFeedbackType.TextHandleMove)
                    onOpenNotifications()
                }) {
                    BadgedBox(
                        badge = {
                            if (unreadNotificationsCount > 0) {
                                Badge(containerColor = ContaCoral, contentColor = Color.White) {
                                    Text(if (unreadNotificationsCount > 9) "9+" else "$unreadNotificationsCount")
                                }
                            }
                        }
                    ) {
                        Icon(
                            Icons.Outlined.Notifications,
                            contentDescription = "Bandeja de avisos",
                            tint = if (notificationsActive) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurface,
                            modifier = Modifier.size(19.dp)
                        )
                    }
                }
            }
            HeaderIconButton(
                iconRes = if (privacyMode) R.drawable.ic_visibility else R.drawable.ic_visibility_off,
                contentDescription = if (privacyMode) "Mostrar importes" else "Ocultar importes",
                tint = if (privacyMode) ContaAmber else MaterialTheme.colorScheme.onSurface,
                highlighted = privacyMode,
                onClick = onTogglePrivacy
            )
            HeaderIconButton(iconRes = R.drawable.ic_refresh, contentDescription = stringResource(R.string.navigation_actualizar), onClick = onRefresh)
            HeaderIconButton(iconRes = R.drawable.ic_logout, contentDescription = stringResource(R.string.navigation_salir), onClick = onLogout)
        },
        colors = TopAppBarDefaults.topAppBarColors(containerColor = MaterialTheme.colorScheme.background)
    )
}

@Composable
fun HeaderIconButton(
    @DrawableRes iconRes: Int,
    contentDescription: String,
    tint: Color = MaterialTheme.colorScheme.onSurface,
    highlighted: Boolean = false,
    onClick: () -> Unit
) {
    val haptic = androidx.compose.ui.platform.LocalHapticFeedback.current
    Box(
        modifier = Modifier
            .padding(end = ContaSpacing.xs)
            .size(40.dp)
            .background(
                if (highlighted) tint.copy(alpha = 0.18f) else MaterialTheme.colorScheme.surface,
                CircleShape
            )
            .border(
                1.dp,
                if (highlighted) tint.copy(alpha = 0.55f) else MaterialTheme.colorScheme.outline.copy(alpha = 0.42f),
                CircleShape
            ),
        contentAlignment = Alignment.Center
    ) {
        IconButton(onClick = {
            haptic.performHapticFeedback(androidx.compose.ui.hapticfeedback.HapticFeedbackType.TextHandleMove)
            onClick()
        }) {
            Icon(painterResource(iconRes), contentDescription = contentDescription, tint = tint, modifier = Modifier.size(19.dp))
        }
    }
}

@Composable
fun AdaptiveScreenFrame(isTablet: Boolean, content: @Composable () -> Unit) {
    Box(
        modifier = Modifier.fillMaxSize(),
        contentAlignment = if (isTablet) Alignment.TopCenter else Alignment.TopStart
    ) {
        Box(
            modifier = Modifier
                .fillMaxSize()
                .widthIn(max = if (isTablet) 980.dp else Dp.Unspecified)
        ) {
            content()
        }
    }
}

@Composable
fun ContaNavigationRail(selectedTab: Tab, onSelected: (Tab) -> Unit) {
    NavigationRail(
        containerColor = MaterialTheme.colorScheme.surface,
        contentColor = MaterialTheme.colorScheme.onSurfaceVariant
    ) {
        Spacer(Modifier.height(14.dp))
        Box(
            Modifier
                .size(52.dp)
                .background(MaterialTheme.colorScheme.primary.copy(alpha = 0.12f), RoundedCornerShape(ContaRadius.md)),
            contentAlignment = Alignment.Center
        ) {
            Icon(painterResource(R.drawable.ic_brand_mark), contentDescription = null, tint = Color.Unspecified, modifier = Modifier.size(42.dp))
        }
        Spacer(Modifier.height(18.dp))
        tabletTabs().forEach { tab ->
            NavigationRailItem(
                selected = selectedTab == tab,
                onClick = { onSelected(tab) },
                icon = { Icon(painterResource(tab.iconRes), contentDescription = null) },
                label = { Text(tab.label, maxLines = 1) },
                colors = NavigationRailItemDefaults.colors(
                    selectedIconColor = MaterialTheme.colorScheme.primary,
                    selectedTextColor = MaterialTheme.colorScheme.primary,
                    indicatorColor = MaterialTheme.colorScheme.primary.copy(alpha = 0.14f)
                )
            )
        }
    }
}

/** Floating Pill Navigation Dock estilo app fintech moderna. */
@Composable
fun ContaBottomBar(selectedTab: Tab, onSelected: (Tab) -> Unit) {
    val visibleTabs = bottomTabs()
    val haptic = androidx.compose.ui.platform.LocalHapticFeedback.current
    WithCappedFontScale {
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .background(MaterialTheme.colorScheme.background)
                .navigationBarsPadding()
                .padding(horizontal = 14.dp, vertical = 10.dp)
        ) {
            androidx.compose.material3.Surface(
                shape = RoundedCornerShape(28.dp),
                color = MaterialTheme.colorScheme.surface.copy(alpha = 0.96f),
                shadowElevation = 10.dp,
                border = androidx.compose.foundation.BorderStroke(
                    1.dp,
                    MaterialTheme.colorScheme.outline.copy(alpha = 0.48f)
                ),
                modifier = Modifier.fillMaxWidth()
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 8.dp, vertical = 6.dp),
                    horizontalArrangement = Arrangement.SpaceEvenly,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    visibleTabs.forEach { tab ->
                        val selected = selectedTab == tab || (tab == Tab.More && selectedTab !in visibleTabs)
                        val bg by androidx.compose.animation.animateColorAsState(
                            targetValue = if (selected) MaterialTheme.colorScheme.primary.copy(alpha = 0.16f) else Color.Transparent,
                            animationSpec = androidx.compose.animation.core.tween(200),
                            label = "dock-bg"
                        )
                        val fg by androidx.compose.animation.animateColorAsState(
                            targetValue = if (selected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant,
                            animationSpec = androidx.compose.animation.core.tween(200),
                            label = "dock-fg"
                        )
                        Column(
                            modifier = Modifier
                                .weight(1f)
                                .clip(RoundedCornerShape(22.dp))
                                .background(bg, RoundedCornerShape(22.dp))
                                .clickable {
                                    haptic.performHapticFeedback(androidx.compose.ui.hapticfeedback.HapticFeedbackType.TextHandleMove)
                                    onSelected(tab)
                                }
                                .padding(vertical = 7.dp, horizontal = 4.dp),
                            horizontalAlignment = Alignment.CenterHorizontally,
                            verticalArrangement = Arrangement.spacedBy(2.dp)
                        ) {
                            Icon(
                                painterResource(tab.iconRes),
                                contentDescription = tab.label,
                                tint = fg,
                                modifier = Modifier.size(21.dp)
                            )
                            Text(
                                tab.shortLabel,
                                color = fg,
                                style = MaterialTheme.typography.labelSmall,
                                fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                            Box(
                                Modifier
                                    .size(width = if (selected) 18.dp else 0.dp, height = 3.dp)
                                    .background(MaterialTheme.colorScheme.primary, RoundedCornerShape(50))
                            )
                        }
                    }
                }
            }
        }
    }
}

private fun bottomTabs(): List<Tab> = listOf(Tab.Home, Tab.Movements, Tab.Accounts, Tab.Charts, Tab.More)

private fun tabletTabs(): List<Tab> = listOf(Tab.Home, Tab.Agenda, Tab.Movements, Tab.Accounts, Tab.Charts, Tab.Debt, Tab.Insurance, Tab.Rentals, Tab.Settings)



