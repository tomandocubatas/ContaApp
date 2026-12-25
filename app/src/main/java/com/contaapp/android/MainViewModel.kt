package com.contaapp.android

import android.app.Application
import androidx.annotation.StringRes
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.contaapp.android.R
import com.contaapp.android.core.cache.FinancialSnapshot
import com.contaapp.android.core.cache.SnapshotStore
import com.contaapp.android.core.network.ApiException
import com.contaapp.android.core.notifications.AttentionNotifier
import com.contaapp.android.core.session.SessionExpiredException
import com.contaapp.android.core.session.SessionRefresher
import com.contaapp.android.core.session.SessionStore
import com.contaapp.android.core.settings.AppPreferencesStore
import com.contaapp.android.core.settings.ServerConfigStore
import com.contaapp.android.core.network.ApiClient
import com.contaapp.android.data.ContaRepository
import com.contaapp.android.data.MovementFilters
import com.contaapp.android.data.TwoFactorRequiredException
import com.contaapp.android.domain.BankAccountBalance
import com.contaapp.android.domain.BudgetItem
import com.contaapp.android.domain.CalendarMonth
import com.contaapp.android.domain.CategoryOption
import com.contaapp.android.domain.ChartsSnapshot
import com.contaapp.android.domain.DashboardSummary
import com.contaapp.android.domain.DebtDetail
import com.contaapp.android.domain.DebtSummary
import com.contaapp.android.domain.InsightsOverview
import com.contaapp.android.domain.InsuranceSummary
import com.contaapp.android.domain.InsurancePolicy
import com.contaapp.android.domain.InsuranceCoverage
import com.contaapp.android.domain.InsuranceRenewal
import com.contaapp.android.domain.Movement
import com.contaapp.android.domain.MovementResult
import com.contaapp.android.domain.RemoteNotification
import com.contaapp.android.domain.RentalProperty
import com.contaapp.android.domain.RentalMonth
import com.contaapp.android.domain.RentalSummary
import com.contaapp.android.domain.SavingsOverview
import com.contaapp.android.domain.UserSession
import com.contaapp.android.widget.ContaWidgetProvider
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Job
import kotlinx.coroutines.async
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.ensureActive
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import org.json.JSONException
import java.io.File
import java.io.IOException
import java.time.Instant
import java.time.LocalDate
import java.time.LocalTime
import java.time.ZoneId
import java.time.format.DateTimeFormatter
import java.util.concurrent.atomic.AtomicLong

data class CacheStatusUi(
    val key: String,
    val screen: String,
    val detail: String,
    val cachedAt: String,
    val remaining: String,
    val isFresh: Boolean
)

data class ContaUiState(
    val hasStoredSession: Boolean = false,
    val isUnlocked: Boolean = false,
    val isLoading: Boolean = false,
    val isMovementsLoading: Boolean = false,
    val isCalendarLoading: Boolean = false,
    val isChartsLoading: Boolean = false,
    val isRentalsLoading: Boolean = false,
    val isBudgetsLoading: Boolean = false,
    val isSavingsLoading: Boolean = false,
    val isNotificationsLoading: Boolean = false,
    val isInsightsLoading: Boolean = false,
    val movementResult: MovementResult? = null,
    val movementQueryFilters: MovementFilters? = null,
    val movementLoadedCount: Int = 0,
    val movementTotalCount: Int = 0,
    val movementError: String? = null,
    val isExportingMovements: Boolean = false,
    val exportLoadedCount: Int = 0,
    val exportTotalCount: Int = 0,
    val privacyMode: Boolean = false,
    val privacyDefault: Boolean = false,
    val darkMode: Boolean = false,
    val dynamicColor: Boolean = false,
    val userName: String = "",
    val lastUpdatedLabel: String? = null,
    val baseUrl: String = "",
    val cacheTtlMinutes: Int = 360,
    val autoLockSeconds: Int = 60,
    val refreshTick: Long = 0,
    val serverTestMessage: String? = null,
    val isTestingServer: Boolean = false,
    val pendingTwoFactorToken: String? = null,
    val pendingTwoFactorEmail: String = "",
    val lastExportPath: String? = null,
    val pendingShareFilePath: String? = null,
    val snackbarMessage: String? = null,
    val error: String? = null,
    val dashboard: DashboardSummary? = null,
    val categories: List<CategoryOption> = emptyList(),
    val accounts: List<BankAccountBalance> = emptyList(),
    val movements: List<Movement> = emptyList(),
    val debts: List<DebtSummary> = emptyList(),
    val debtDetails: List<DebtDetail> = emptyList(),
    val insurance: InsuranceSummary? = null,
    val expiringInsurances: List<InsurancePolicy> = emptyList(),
    val insuranceCoverages: List<InsuranceCoverage> = emptyList(),
    val insuranceRenewals: List<InsuranceRenewal> = emptyList(),
    val rentalSummary: RentalSummary? = null,
    val rentalProperties: List<RentalProperty> = emptyList(),
    val rentalMonths: List<RentalMonth> = emptyList(),
    val charts: ChartsSnapshot = ChartsSnapshot(),
    val calendarMonth: CalendarMonth? = null,
    val budgets: List<BudgetItem> = emptyList(),
    val budgetsLoaded: Boolean = false,
    val savings: SavingsOverview = SavingsOverview(),
    val notifications: List<RemoteNotification> = emptyList(),
    val notificationsLoaded: Boolean = false,
    val unreadNotificationsCount: Int = 0,
    val insights: InsightsOverview = InsightsOverview(),
    val cacheStatus: List<CacheStatusUi> = emptyList()
)

private fun initialCacheStatus(snapshot: FinancialSnapshot?, ttlMinutes: Int): List<CacheStatusUi> {
    val loadedAt = snapshot?.loadedAtMillis?.takeIf { it > 0L }?.let(Instant::ofEpochMilli)
    val hasData = snapshot != null && (
        snapshot.dashboard != null ||
            snapshot.categories.isNotEmpty() ||
            snapshot.accounts.isNotEmpty() ||
            snapshot.movements.isNotEmpty() ||
            snapshot.debts.isNotEmpty() ||
            snapshot.debtDetails.isNotEmpty() ||
            snapshot.insurance != null ||
            snapshot.expiringInsurances.isNotEmpty() ||
            snapshot.insuranceCoverages.isNotEmpty() ||
            snapshot.insuranceRenewals.isNotEmpty() ||
            snapshot.rentalSummary != null ||
            snapshot.rentalProperties.isNotEmpty() ||
            snapshot.rentalMonths.isNotEmpty() ||
            snapshot.calendarMonth != null ||
            snapshot.charts.financialSeries.isNotEmpty()
        )
    val screens = listOf(
        "Inicio" to "Dashboard, KPIs y resumen",
        "Agenda" to "Eventos financieros del mes",
        "Graficas" to "Series y distribuciones",
        "Cuentas" to "Saldos por banco",
        "Deuda" to "Prestamos y financiaciones",
        "Seguros" to "Polizas y renovaciones",
        "Alquileres" to "Resumen, propiedades y meses"
    )
    val shared = screens.map { (screen, detail) ->
        initialCacheStatusRow("snapshot", screen, detail, loadedAt, hasData, ttlMinutes)
    }
    return shared + initialCacheStatusRow("movements", "Movimientos", "Listado con filtros activos", null, snapshot?.movements?.isNotEmpty() == true, ttlMinutes)
}

private fun initialCacheStatusRow(
    key: String,
    screen: String,
    detail: String,
    loadedAt: Instant?,
    hasData: Boolean,
    ttlMinutes: Int
): CacheStatusUi {
    val remainingMillis = loadedAt?.let { ttlMinutes * 60_000L - (Instant.now().toEpochMilli() - it.toEpochMilli()) }
    val isFresh = remainingMillis?.let { it > 0L } ?: hasData
    return CacheStatusUi(
        key = key,
        screen = screen,
        detail = detail,
        cachedAt = loadedAt?.atZone(ZoneId.systemDefault())?.format(DateTimeFormatter.ofPattern("HH:mm")) ?: if (hasData) "Cache local" else "Sin cache",
        remaining = remainingMillis?.let { millis ->
            if (millis <= 0L) {
                "Caducada"
            } else {
                val minutes = (millis / 60_000L).coerceAtLeast(1L)
                val hours = minutes / 60
                val mins = minutes % 60
                if (hours > 0) "${hours}h ${mins}m restantes" else "${mins}m restantes"
            }
        } ?: if (hasData) "Fecha no disponible" else "Pendiente de carga",
        isFresh = isFresh
    )
}

class MainViewModel(application: Application) : AndroidViewModel(application) {
    private val sessionStore = SessionStore(application)
    private val snapshotStore = SnapshotStore(application)
    private val preferencesStore = AppPreferencesStore(application)
    private val serverConfigStore = ServerConfigStore(application)
    private val repository = ContaRepository(ApiClient { serverConfigStore.getBaseUrl() })

    private val _uiState = MutableStateFlow(
        ContaUiState(
            baseUrl = serverConfigStore.getBaseUrl(),
            cacheTtlMinutes = preferencesStore.cacheTtlMinutes(),
            autoLockSeconds = preferencesStore.autoLockSeconds(),
            privacyMode = preferencesStore.isPrivacyDefault(),
            privacyDefault = preferencesStore.isPrivacyDefault(),
            darkMode = preferencesStore.isDarkMode(),
            dynamicColor = preferencesStore.isDynamicColor(),
            cacheStatus = initialCacheStatus(null, preferencesStore.cacheTtlMinutes())
        )
    )
    val uiState: StateFlow<ContaUiState> = _uiState
    private var lastHomeFilters: MovementFilters? = null
    private var lastHomeLoadedAt: Instant? = null
    private var homeCache: Map<MovementFilters, CachedHomePayload> = emptyMap()
    private var lastMovementFilters: MovementFilters? = null
    private var movementsCache: Map<MovementFilters, CachedMovements> = emptyMap()
    private var homeJob: Job? = null
    private var chartsJob: Job? = null
    private var rentalsJob: Job? = null
    private var budgetsJob: Job? = null
    private var savingsJob: Job? = null
    private var notificationsJob: Job? = null
    private var insightsJob: Job? = null
    private var movementsJob: Job? = null
    private var exportJob: Job? = null
    private val homeGeneration = AtomicLong()
    private val chartsGeneration = AtomicLong()
    private val rentalsGeneration = AtomicLong()
    private val budgetsGeneration = AtomicLong()
    private val savingsGeneration = AtomicLong()
    private val notificationsGeneration = AtomicLong()
    private val insightsGeneration = AtomicLong()
    private val movementGeneration = AtomicLong()
    private val sessionGeneration = AtomicLong()
    private var backgroundedAtMillis: Long? = null

    init {
        viewModelScope.launch(Dispatchers.IO) {
            val storedSession = sessionStore.get()
            val snapshot = snapshotStore.load()
            snapshot?.loadedAtMillis?.takeIf { it > 0L }?.let { lastHomeLoadedAt = Instant.ofEpochMilli(it) }
            pruneOldExports()
            _uiState.update { current ->
                current.copy(
                    hasStoredSession = storedSession != null || current.hasStoredSession,
                    userName = current.userName.ifBlank { storedSession?.name.orEmpty() },
                    dashboard = current.dashboard ?: snapshot?.dashboard,
                    lastUpdatedLabel = current.lastUpdatedLabel ?: snapshot?.let { str(R.string.vm_cache_local) },
                    categories = current.categories.ifEmpty { snapshot?.categories.orEmpty() },
                    accounts = current.accounts.ifEmpty { snapshot?.accounts.orEmpty() },
                    movements = current.movements.ifEmpty { snapshot?.movements.orEmpty() },
                    debts = current.debts.ifEmpty { snapshot?.debts.orEmpty() },
                    debtDetails = current.debtDetails.ifEmpty { snapshot?.debtDetails.orEmpty() },
                    insurance = current.insurance ?: snapshot?.insurance,
                    expiringInsurances = current.expiringInsurances.ifEmpty { snapshot?.expiringInsurances.orEmpty() },
                    insuranceCoverages = current.insuranceCoverages.ifEmpty { snapshot?.insuranceCoverages.orEmpty() },
                    insuranceRenewals = current.insuranceRenewals.ifEmpty { snapshot?.insuranceRenewals.orEmpty() },
                    rentalSummary = current.rentalSummary ?: snapshot?.rentalSummary,
                    rentalProperties = current.rentalProperties.ifEmpty { snapshot?.rentalProperties.orEmpty() },
                    rentalMonths = current.rentalMonths.ifEmpty { snapshot?.rentalMonths.orEmpty() },
                    charts = if (current.charts.financialSeries.isNotEmpty()) current.charts else (snapshot?.charts ?: ChartsSnapshot()),
                    calendarMonth = current.calendarMonth ?: snapshot?.calendarMonth,
                    cacheStatus = initialCacheStatus(snapshot, preferencesStore.cacheTtlMinutes())
                )
            }
        }
    }

    fun login(email: String, password: String) {
        viewModelScope.launch(Dispatchers.IO) {
            _uiState.update { it.copy(isLoading = true, error = null, pendingTwoFactorToken = null, pendingTwoFactorEmail = "") }
            runCatching {
                repository.login(email, password)
            }.onSuccess { session ->
                completeLogin(session)
            }.onFailure { throwable ->
                if (throwable is TwoFactorRequiredException) {
                    _uiState.update {
                        it.copy(
                            isLoading = false,
                            pendingTwoFactorToken = throwable.pendingToken,
                            pendingTwoFactorEmail = email,
                            error = str(R.string.vm_two_factor_required)
                        )
                    }
                } else {
                    _uiState.update {
                        it.copy(isLoading = false, error = throwable.message ?: str(R.string.vm_login_failed))
                    }
                }
            }
        }
    }

    fun verifyTwoFactor(code: String) {
        val pendingToken = _uiState.value.pendingTwoFactorToken ?: return
        viewModelScope.launch(Dispatchers.IO) {
            _uiState.update { it.copy(isLoading = true, error = null) }
            runCatching {
                repository.verifyTwoFactor(pendingToken, code)
            }.onSuccess { session ->
                val email = session.email.ifBlank { _uiState.value.pendingTwoFactorEmail }
                completeLogin(session.copy(email = email))
            }.onFailure { throwable ->
                _uiState.update {
                    it.copy(isLoading = false, error = throwable.message ?: str(R.string.vm_verify_failed))
                }
            }
        }
    }

    fun cancelTwoFactor() {
        _uiState.update {
            it.copy(
                isLoading = false,
                pendingTwoFactorToken = null,
                pendingTwoFactorEmail = "",
                error = null
            )
        }
    }

    private fun completeLogin(session: UserSession) {
        sessionStore.save(session)
        _uiState.update {
            it.copy(
                hasStoredSession = true,
                isUnlocked = true,
                isLoading = false,
                userName = session.name,
                pendingTwoFactorToken = null,
                pendingTwoFactorEmail = "",
                error = null
            )
        }
        loadHome()
    }

    fun unlockAfterBiometric() {
        backgroundedAtMillis = null
        _uiState.update { it.copy(isUnlocked = true, error = null) }
        loadHome()
    }

    fun lockWithError(message: String) {
        _uiState.update { it.copy(error = message) }
    }

    fun onAppBackgrounded() {
        if (_uiState.value.hasStoredSession && _uiState.value.isUnlocked) {
            backgroundedAtMillis = System.currentTimeMillis()
        }
    }

    fun onAppForegrounded() {
        val pausedAt = backgroundedAtMillis ?: return
        backgroundedAtMillis = null
        val timeoutSeconds = preferencesStore.autoLockSeconds()
        if (timeoutSeconds < 0) return
        val elapsed = System.currentTimeMillis() - pausedAt
        if (_uiState.value.hasStoredSession && _uiState.value.isUnlocked && elapsed >= timeoutSeconds * 1000L) {
            _uiState.update { it.copy(isUnlocked = false) }
        }
    }

    fun setAutoLockSeconds(seconds: Int) {
        preferencesStore.setAutoLockSeconds(seconds)
        _uiState.update { it.copy(autoLockSeconds = seconds) }
    }

    fun clearSnackbarMessage() {
        _uiState.update { it.copy(snackbarMessage = null) }
    }

    fun consumePendingShareFile() {
        _uiState.update { it.copy(pendingShareFilePath = null) }
    }

    fun logout() {
        val activeSession = sessionStore.get()
        sessionGeneration.incrementAndGet()
        homeJob?.cancel()
        chartsJob?.cancel()
        rentalsJob?.cancel()
        budgetsJob?.cancel()
        savingsJob?.cancel()
        notificationsJob?.cancel()
        insightsJob?.cancel()
        movementsJob?.cancel()
        exportJob?.cancel()
        homeGeneration.incrementAndGet()
        chartsGeneration.incrementAndGet()
        rentalsGeneration.incrementAndGet()
        budgetsGeneration.incrementAndGet()
        savingsGeneration.incrementAndGet()
        notificationsGeneration.incrementAndGet()
        insightsGeneration.incrementAndGet()
        movementGeneration.incrementAndGet()
        sessionRefresher.clear()
        sessionStore.clear()
        snapshotStore.clear()
        deleteExports()
        ContaWidgetProvider.updateAll(getApplication())
        homeCache = emptyMap()
        movementsCache = emptyMap()
        lastHomeFilters = null
        lastHomeLoadedAt = null
        lastMovementFilters = null
        backgroundedAtMillis = null
        if (activeSession != null) {
            viewModelScope.launch(Dispatchers.IO) {
                runCatching { repository.logout(activeSession.accessToken, activeSession.refreshToken) }
            }
        }
        // Los ajustes del dispositivo (servidor, tema, privacidad, caché) sobreviven al cierre de sesión.
        _uiState.value = ContaUiState(
            baseUrl = serverConfigStore.getBaseUrl(),
            cacheTtlMinutes = preferencesStore.cacheTtlMinutes(),
            autoLockSeconds = preferencesStore.autoLockSeconds(),
            privacyMode = preferencesStore.isPrivacyDefault(),
            privacyDefault = preferencesStore.isPrivacyDefault(),
            darkMode = preferencesStore.isDarkMode(),
            dynamicColor = preferencesStore.isDynamicColor()
        )
    }

    private fun str(@StringRes id: Int, vararg args: Any): String = getApplication<Application>().getString(id, *args)

    private fun exportsDir(): File = File(getApplication<Application>().cacheDir, "exports")

    private fun legacyExternalExportsDir(): File = File(getApplication<Application>().getExternalFilesDir(null), "exports")

    private fun deleteExports() {
        runCatching { exportsDir().deleteRecursively() }
        runCatching { legacyExternalExportsDir().deleteRecursively() }
    }

    private fun pruneOldExports() {
        val cutoff = System.currentTimeMillis() - EXPORT_RETENTION_MS
        runCatching {
            exportsDir().listFiles()?.filter { it.lastModified() < cutoff }?.forEach { it.delete() }
            legacyExternalExportsDir().deleteRecursively()
        }
    }

    fun togglePrivacy() {
        _uiState.update { it.copy(privacyMode = !it.privacyMode) }
    }

    fun toggleDarkMode() {
        val next = !_uiState.value.darkMode
        preferencesStore.setDarkMode(next)
        _uiState.update { it.copy(darkMode = next) }
    }

    fun toggleDynamicColor() {
        val next = !_uiState.value.dynamicColor
        preferencesStore.setDynamicColor(next)
        _uiState.update { it.copy(dynamicColor = next) }
    }

    fun togglePrivacyDefault() {
        val next = !_uiState.value.privacyDefault
        preferencesStore.setPrivacyDefault(next)
        _uiState.update { it.copy(privacyDefault = next, privacyMode = next) }
    }

    fun setCacheTtlMinutes(minutes: Int) {
        preferencesStore.setCacheTtlMinutes(minutes)
        _uiState.update { it.copy(cacheTtlMinutes = preferencesStore.cacheTtlMinutes(), cacheStatus = buildCacheStatus()) }
    }

    fun clearCache() {
        sessionGeneration.incrementAndGet()
        movementsJob?.cancel()
        exportJob?.cancel()
        movementGeneration.incrementAndGet()
        snapshotStore.clear()
        deleteExports()
        ContaWidgetProvider.updateAll(getApplication())
        lastHomeLoadedAt = null
        lastHomeFilters = null
        homeCache = emptyMap()
        lastMovementFilters = null
        movementsCache = emptyMap()
        _uiState.update {
            it.copy(
                dashboard = null,
                categories = emptyList(),
                accounts = emptyList(),
                movements = emptyList(),
                movementResult = null,
                movementQueryFilters = null,
                isMovementsLoading = false,
                isExportingMovements = false,
                lastExportPath = null,
                debts = emptyList(),
                debtDetails = emptyList(),
                insurance = null,
                expiringInsurances = emptyList(),
                insuranceCoverages = emptyList(),
                insuranceRenewals = emptyList(),
                rentalSummary = null,
                rentalProperties = emptyList(),
                rentalMonths = emptyList(),
                charts = ChartsSnapshot(),
                calendarMonth = null,
                budgets = emptyList(),
                budgetsLoaded = false,
                savings = SavingsOverview(),
                notifications = emptyList(),
                notificationsLoaded = false,
                unreadNotificationsCount = 0,
                insights = InsightsOverview(),
                lastUpdatedLabel = null,
                snackbarMessage = str(R.string.vm_cache_cleared)
            )
        }
        refreshCacheStatus()
    }

    fun showAttentionNotification() {
        AttentionNotifier(getApplication()).show(snapshotStore.load())
        _uiState.update { it.copy(snackbarMessage = str(R.string.vm_notification_requested)) }
    }

    fun updateBaseUrl(baseUrl: String) {
        serverConfigStore.saveBaseUrl(baseUrl)
        _uiState.update { it.copy(baseUrl = serverConfigStore.getBaseUrl(), error = null, serverTestMessage = null) }
    }

    fun testServer(baseUrl: String) {
        updateBaseUrl(baseUrl)
        viewModelScope.launch(Dispatchers.IO) {
            _uiState.update { it.copy(isTestingServer = true, serverTestMessage = null) }
            runCatching { repository.healthCheck() }
                .onSuccess {
                    _uiState.update {
                        it.copy(isTestingServer = false, serverTestMessage = str(R.string.vm_connection_ok))
                    }
                }
                .onFailure { throwable ->
                    _uiState.update {
                        it.copy(
                            isTestingServer = false,
                            serverTestMessage = throwable.message ?: str(R.string.vm_connection_failed)
                        )
                    }
                }
        }
    }

    fun loadHome(filters: MovementFilters = MovementFilters(), force: Boolean = false) {
        val session = sessionStore.get() ?: return expireSession()
        if (!force && applyCachedHome(filters)) return
        homeJob?.cancel()
        val generation = homeGeneration.incrementAndGet()
        val sessionEpoch = sessionGeneration.get()
        homeJob = viewModelScope.launch(Dispatchers.IO) {
            _uiState.update { it.copy(isLoading = true, error = null) }
            runCatching { withSessionSuspend(session) { token -> loadHomePayload(token, filters) } }
            .onSuccess { payload ->
                coroutineContext.ensureActive()
                if (homeGeneration.get() != generation || sessionGeneration.get() != sessionEpoch) return@onSuccess
                val loadedAt = Instant.now()
                val label = freshDataLabel()
                val complete = payload.failedSections.isEmpty()
                if (complete) {
                    // Una carga parcial no se guarda: sobrescribiria datos buenos con secciones vacias.
                    val snapshot = payload.toSnapshot(loadedAt)
                    snapshotStore.save(snapshot)
                    snapshotStore.save(filters.snapshotKey(), snapshot)
                    ContaWidgetProvider.updateAll(getApplication())
                    homeCache = (homeCache + (filters to CachedHomePayload(payload, loadedAt, label)))
                        .entries.toList().takeLast(MAX_HOME_CACHE).associate { it.toPair() }
                }
                lastHomeFilters = filters
                lastHomeLoadedAt = loadedAt
                applyHomePayload(payload, label, isLoading = false)
                if (!complete) {
                    _uiState.update {
                        it.copy(error = str(R.string.vm_sections_failed, payload.failedSections.joinToString(", ")))
                    }
                }
            }.onFailure { throwable ->
                if (throwable is CancellationException || homeGeneration.get() != generation || sessionGeneration.get() != sessionEpoch) return@onFailure
                if (throwable is SessionExpiredException) return@onFailure expireSession()
                val snapshot = snapshotStore.load(filters.snapshotKey()) ?: snapshotStore.load()
                snapshot?.loadedAtMillis?.takeIf { it > 0L }?.let { lastHomeLoadedAt = Instant.ofEpochMilli(it) }
                _uiState.update {
                    if (snapshot != null) {
                        it.copy(
                            isLoading = false,
                            dashboard = snapshot.dashboard,
                            categories = snapshot.categories,
                            accounts = snapshot.accounts,
                            movements = snapshot.movements,
                            debts = snapshot.debts,
                            debtDetails = snapshot.debtDetails,
                            insurance = snapshot.insurance,
                            expiringInsurances = snapshot.expiringInsurances,
                            insuranceCoverages = snapshot.insuranceCoverages,
                            insuranceRenewals = snapshot.insuranceRenewals,
                            rentalSummary = snapshot.rentalSummary,
                            rentalProperties = snapshot.rentalProperties,
                            rentalMonths = snapshot.rentalMonths,
                            charts = snapshot.charts,
                            calendarMonth = snapshot.calendarMonth,
                            lastUpdatedLabel = str(R.string.vm_cache_local),
                            cacheStatus = buildCacheStatus(),
                            error = str(R.string.vm_showing_saved, throwable.message ?: str(R.string.vm_load_failed))
                        )
                    } else {
                        it.copy(isLoading = false, error = throwable.message ?: str(R.string.vm_load_failed))
                    }
                }
                refreshCacheStatus()
            }
        }
    }

    fun refreshHome() {
        movementsCache = emptyMap()
        _uiState.update { it.copy(refreshTick = it.refreshTick + 1) }
        loadHome(lastHomeFilters ?: MovementFilters(), force = true)
    }

    fun refreshCacheEntry(key: String) {
        when (key) {
            "movements" -> {
                movementsCache = movementsCache - (lastMovementFilters ?: MovementFilters())
                loadMovements(lastMovementFilters ?: MovementFilters(), force = true)
            }
            else -> loadHome(lastHomeFilters ?: MovementFilters(), force = true)
        }
    }

    fun loadMovements(filters: MovementFilters, force: Boolean = false) {
        val session = sessionStore.get() ?: return expireSession()
        movementsJob?.cancel()
        val generation = movementGeneration.incrementAndGet()
        val sessionEpoch = sessionGeneration.get()
        lastMovementFilters = filters
        val cached = movementsCache[filters]?.takeIf { !force && it.sessionEpoch == sessionEpoch && isFresh(it.loadedAt) }
        _uiState.update {
            it.copy(
                movementQueryFilters = filters, movementResult = cached?.result,
                isMovementsLoading = cached == null, movementError = null,
                movementLoadedCount = cached?.result?.items?.size ?: 0,
                movementTotalCount = cached?.result?.items?.size ?: 0,
                lastUpdatedLabel = cached?.label ?: it.lastUpdatedLabel
            )
        }
        if (cached != null) return
        movementsJob = viewModelScope.launch(Dispatchers.IO) {
            runCatching {
                withSession(session) { token ->
                    repository.movementResult(token, filters) { loaded, total ->
                        coroutineContext.ensureActive()
                        if (movementGeneration.get() == generation) _uiState.update {
                            if (movementGeneration.get() != generation) it else it.copy(movementLoadedCount = loaded, movementTotalCount = total)
                        }
                    }
                }
            }.onSuccess { result ->
                coroutineContext.ensureActive()
                if (movementGeneration.get() != generation) return@onSuccess
                val label = freshDataLabel()
                movementsCache = (movementsCache + (filters to CachedMovements(result, Instant.now(), label, sessionEpoch)))
                    .entries.toList().takeLast(3).associate { it.toPair() }
                _uiState.update {
                    if (movementGeneration.get() != generation) it else it.copy(isMovementsLoading = false, movementResult = result, lastUpdatedLabel = label, cacheStatus = buildCacheStatus())
                }
            }.onFailure { error ->
                if (error is CancellationException || movementGeneration.get() != generation) return@onFailure
                if (error is SessionExpiredException) return@onFailure expireSession()
                _uiState.update {
                    if (movementGeneration.get() != generation) it else it.copy(isMovementsLoading = false, movementError = error.message ?: str(R.string.vm_movements_failed))
                }
            }
        }
    }

    fun loadCharts(filters: MovementFilters) {
        val session = sessionStore.get() ?: return expireSession()
        chartsJob?.cancel()
        val generation = chartsGeneration.incrementAndGet()
        val sessionEpoch = sessionGeneration.get()
        chartsJob = viewModelScope.launch(Dispatchers.IO) {
            _uiState.update { it.copy(isChartsLoading = true, error = null) }
            runCatching {
                withSession(session) { token ->
                    val dashboardResponse = repository.dashboardResponse(token, filters)
                    repository.charts(token, dashboardResponse, filters)
                }
            }.onSuccess { charts ->
                coroutineContext.ensureActive()
                if (chartsGeneration.get() != generation || sessionGeneration.get() != sessionEpoch) return@onSuccess
                _uiState.update {
                    it.copy(
                        isChartsLoading = false,
                        charts = charts,
                        lastUpdatedLabel = freshDataLabel()
                    )
                }
            }.onFailure { error ->
                if (error is CancellationException || chartsGeneration.get() != generation || sessionGeneration.get() != sessionEpoch) return@onFailure
                if (error is SessionExpiredException) return@onFailure expireSession()
                _uiState.update { it.copy(isChartsLoading = false, error = error.message ?: str(R.string.vm_load_failed)) }
            }
        }
    }

    fun loadRentals(filters: MovementFilters) {
        val session = sessionStore.get() ?: return expireSession()
        rentalsJob?.cancel()
        val generation = rentalsGeneration.incrementAndGet()
        val sessionEpoch = sessionGeneration.get()
        rentalsJob = viewModelScope.launch(Dispatchers.IO) {
            _uiState.update { it.copy(isRentalsLoading = true, error = null) }
            runCatching {
                withSessionSuspend(session) { token ->
                    coroutineScope {
                        val summary = async(Dispatchers.IO) { repository.rentalSummary(token, filters) }
                        val properties = async(Dispatchers.IO) { repository.rentalProperties(token, filters) }
                        val months = async(Dispatchers.IO) { repository.rentalMonths(token, filters) }
                        Triple(summary.await(), properties.await(), months.await())
                    }
                }
            }.onSuccess { (summary, properties, months) ->
                coroutineContext.ensureActive()
                if (rentalsGeneration.get() != generation || sessionGeneration.get() != sessionEpoch) return@onSuccess
                _uiState.update {
                    it.copy(
                        isRentalsLoading = false,
                        rentalSummary = summary,
                        rentalProperties = properties,
                        rentalMonths = months,
                        lastUpdatedLabel = freshDataLabel()
                    )
                }
            }.onFailure { error ->
                if (error is CancellationException || rentalsGeneration.get() != generation || sessionGeneration.get() != sessionEpoch) return@onFailure
                if (error is SessionExpiredException) return@onFailure expireSession()
                _uiState.update { it.copy(isRentalsLoading = false, error = error.message ?: str(R.string.vm_load_failed)) }
            }
        }
    }

    fun loadBudgets(force: Boolean = false) {
        if (!force && _uiState.value.budgetsLoaded) return
        val session = sessionStore.get() ?: return expireSession()
        budgetsJob?.cancel()
        val generation = budgetsGeneration.incrementAndGet()
        val sessionEpoch = sessionGeneration.get()
        budgetsJob = viewModelScope.launch(Dispatchers.IO) {
            _uiState.update { it.copy(isBudgetsLoading = true, error = null) }
            runCatching { withSession(session) { token -> repository.budgets(token) } }
                .onSuccess { list ->
                    coroutineContext.ensureActive()
                    if (budgetsGeneration.get() != generation || sessionGeneration.get() != sessionEpoch) return@onSuccess
                    _uiState.update {
                        it.copy(
                            isBudgetsLoading = false,
                            budgets = list,
                            budgetsLoaded = true,
                            lastUpdatedLabel = freshDataLabel()
                        )
                    }
                }
                .onFailure { error ->
                    if (error is CancellationException || budgetsGeneration.get() != generation || sessionGeneration.get() != sessionEpoch) return@onFailure
                    if (error is SessionExpiredException) return@onFailure expireSession()
                    _uiState.update { it.copy(isBudgetsLoading = false, error = error.message ?: str(R.string.vm_load_failed)) }
                }
        }
    }

    fun loadSavings(force: Boolean = false) {
        if (!force && _uiState.value.savings.loaded) return
        val session = sessionStore.get() ?: return expireSession()
        savingsJob?.cancel()
        val generation = savingsGeneration.incrementAndGet()
        val sessionEpoch = sessionGeneration.get()
        savingsJob = viewModelScope.launch(Dispatchers.IO) {
            _uiState.update { it.copy(isSavingsLoading = true, error = null) }
            runCatching {
                withSessionSuspend(session) { token ->
                    coroutineScope {
                        val goalsDeferred = async(Dispatchers.IO) { runCatching { repository.savingsGoals(token) }.getOrElse { emptyList() } }
                        val emergencyDeferred = async(Dispatchers.IO) { runCatching { repository.emergencyFund(token) }.getOrNull() }
                        val annualDeferred = async(Dispatchers.IO) { runCatching { repository.annualExpenses(token) }.getOrElse { com.contaapp.android.domain.AnnualExpensesSummary() } }
                        SavingsOverview(
                            goals = goalsDeferred.await(),
                            emergency = emergencyDeferred.await(),
                            annual = annualDeferred.await(),
                            loaded = true
                        )
                    }
                }
            }.onSuccess { overview ->
                coroutineContext.ensureActive()
                if (savingsGeneration.get() != generation || sessionGeneration.get() != sessionEpoch) return@onSuccess
                _uiState.update {
                    it.copy(
                        isSavingsLoading = false,
                        savings = overview,
                        lastUpdatedLabel = freshDataLabel()
                    )
                }
            }.onFailure { error ->
                if (error is CancellationException || savingsGeneration.get() != generation || sessionGeneration.get() != sessionEpoch) return@onFailure
                if (error is SessionExpiredException) return@onFailure expireSession()
                _uiState.update { it.copy(isSavingsLoading = false, error = error.message ?: str(R.string.vm_load_failed)) }
            }
        }
    }

    fun loadNotifications(force: Boolean = false) {
        if (!force && _uiState.value.notificationsLoaded) return
        val session = sessionStore.get() ?: return expireSession()
        notificationsJob?.cancel()
        val generation = notificationsGeneration.incrementAndGet()
        val sessionEpoch = sessionGeneration.get()
        notificationsJob = viewModelScope.launch(Dispatchers.IO) {
            _uiState.update { it.copy(isNotificationsLoading = true, error = null) }
            runCatching { withSession(session) { token -> repository.notifications(token) } }
                .onSuccess { list ->
                    coroutineContext.ensureActive()
                    if (notificationsGeneration.get() != generation || sessionGeneration.get() != sessionEpoch) return@onSuccess
                    val unread = list.count { !it.read && it.snoozedUntil == null }
                    _uiState.update {
                        it.copy(
                            isNotificationsLoading = false,
                            notifications = list,
                            notificationsLoaded = true,
                            unreadNotificationsCount = unread,
                            lastUpdatedLabel = freshDataLabel()
                        )
                    }
                }
                .onFailure { error ->
                    if (error is CancellationException || notificationsGeneration.get() != generation || sessionGeneration.get() != sessionEpoch) return@onFailure
                    if (error is SessionExpiredException) return@onFailure expireSession()
                    _uiState.update { it.copy(isNotificationsLoading = false, error = error.message ?: str(R.string.vm_load_failed)) }
                }
        }
    }

    fun loadInsights(force: Boolean = false) {
        if (!force && _uiState.value.insights.loaded) return
        val session = sessionStore.get() ?: return expireSession()
        insightsJob?.cancel()
        val generation = insightsGeneration.incrementAndGet()
        val sessionEpoch = sessionGeneration.get()
        insightsJob = viewModelScope.launch(Dispatchers.IO) {
            _uiState.update { it.copy(isInsightsLoading = true, error = null) }
            runCatching {
                withSessionSuspend(session) { token ->
                    coroutineScope {
                        val wealthDeferred = async(Dispatchers.IO) { runCatching { repository.fxWealth(token) }.getOrNull() }
                        val healthDeferred = async(Dispatchers.IO) { runCatching { repository.financialHealth(token) }.getOrNull() }
                        val watchDeferred = async(Dispatchers.IO) { runCatching { repository.insightsWatch(token) }.getOrNull() }
                        val watch = watchDeferred.await() ?: InsightsOverview(loaded = true)
                        watch.copy(
                            wealth = wealthDeferred.await(),
                            health = healthDeferred.await(),
                            loaded = true
                        )
                    }
                }
            }.onSuccess { overview ->
                coroutineContext.ensureActive()
                if (insightsGeneration.get() != generation || sessionGeneration.get() != sessionEpoch) return@onSuccess
                _uiState.update {
                    it.copy(
                        isInsightsLoading = false,
                        insights = overview,
                        lastUpdatedLabel = freshDataLabel()
                    )
                }
            }.onFailure { error ->
                if (error is CancellationException || insightsGeneration.get() != generation || sessionGeneration.get() != sessionEpoch) return@onFailure
                if (error is SessionExpiredException) return@onFailure expireSession()
                _uiState.update { it.copy(isInsightsLoading = false, error = error.message ?: str(R.string.vm_load_failed)) }
            }
        }
    }

    fun loadCalendar(year: Int, month: Int) {
        val session = sessionStore.get() ?: return expireSession()
        viewModelScope.launch(Dispatchers.IO) {
            _uiState.update { it.copy(isCalendarLoading = true, error = null) }
            runCatching { withSession(session) { token -> repository.calendarMonth(token, year, month) } }
                .onSuccess { calendar ->
                    _uiState.update {
                        it.copy(
                            isCalendarLoading = false,
                            calendarMonth = calendar,
                            lastUpdatedLabel = freshDataLabel(),
                            cacheStatus = buildCacheStatus()
                        )
                    }
                }.onFailure { throwable ->
                    if (throwable is SessionExpiredException) return@onFailure expireSession()
                    _uiState.update {
                        it.copy(isCalendarLoading = false, error = throwable.message ?: str(R.string.vm_agenda_failed))
                    }
                }
        }
    }

    suspend fun loadRentalPropertyMonths(propertyId: String, year: Int): List<RentalMonth> = withContext(Dispatchers.IO) {
        val session = sessionStore.get() ?: run {
            expireSession()
            throw SessionExpiredException(str(R.string.vm_session_expired))
        }
        try {
            withSession(session) { token -> repository.rentalPropertyMonths(token, propertyId, year) }
        } catch (error: CancellationException) {
            throw error
        } catch (error: SessionExpiredException) {
            expireSession()
            throw error
        }
    }

    fun exportMovementsCsv() {
        if (_uiState.value.isExportingMovements) return
        val session = sessionStore.get() ?: return expireSession()
        val filters = lastMovementFilters ?: MovementFilters()
        val sessionEpoch = sessionGeneration.get()
        _uiState.update {
            it.copy(isExportingMovements = true, exportLoadedCount = 0, exportTotalCount = 0, lastExportPath = null, error = null)
        }
        exportJob = viewModelScope.launch(Dispatchers.IO) {
            var temporary: File? = null
            runCatching {
                val dir = exportsDir().also { it.mkdirs() }
                val partial = File.createTempFile("movimientos-", ".part", dir).also { temporary = it }
                withSession(session) { token ->
                    partial.bufferedWriter(Charsets.UTF_8).use { writer ->
                        repository.exportMovementsCsv(token, filters, writer) { loaded, total ->
                            coroutineContext.ensureActive()
                            _uiState.update { if (sessionGeneration.get() != sessionEpoch) it else it.copy(exportLoadedCount = loaded, exportTotalCount = total) }
                        }
                    }
                }
                coroutineContext.ensureActive()
                val target = File(dir, partial.nameWithoutExtension + ".csv")
                if (!partial.renameTo(target)) throw IOException("No se pudo guardar el CSV completo")
                target.absolutePath
            }.onSuccess { path ->
                if (sessionGeneration.get() != sessionEpoch) {
                    File(path).delete()
                    return@onSuccess
                }
                _uiState.update {
                    if (sessionGeneration.get() != sessionEpoch) it
                    else it.copy(
                        isExportingMovements = false,
                        lastExportPath = path,
                        pendingShareFilePath = path,
                        snackbarMessage = str(R.string.vm_csv_exported, File(path).name)
                    )
                }
            }.onFailure { error ->
                temporary?.delete()
                if (error is CancellationException || sessionGeneration.get() != sessionEpoch) return@onFailure
                if (error is SessionExpiredException) return@onFailure expireSession()
                _uiState.update { it.copy(isExportingMovements = false, error = error.message ?: str(R.string.vm_csv_failed)) }
            }
        }
    }

    private suspend fun loadHomePayload(token: String, filters: MovementFilters): HomePayload = coroutineScope {
        val failed = java.util.Collections.synchronizedList(mutableListOf<String>())
        // Secciones secundarias: un fallo no tumba la carga, pero se avisa en lugar de mostrar ceros.
        fun <T> optional(section: String, fallback: T, load: () -> T): T {
            return try {
                load()
            } catch (error: ApiException) {
                if (error.statusCode == 401) throw error
                failed += section
                fallback
            } catch (error: IOException) {
                failed += section
                fallback
            } catch (error: JSONException) {
                failed += section
                fallback
            }
        }

        val dashboardDeferred = async(Dispatchers.IO) { repository.dashboardResponse(token, filters) }
        val insuranceDeferred = async(Dispatchers.IO) {
            optional<com.contaapp.android.data.InsuranceOverview?>("seguros", null) { repository.insuranceOverview(token) }
        }
        val categoriesDeferred = async(Dispatchers.IO) { optional("categorias", emptyList()) { repository.categories(token) } }
        val accountsDeferred = async(Dispatchers.IO) { repository.accountBalances(token) }
        val movementsDeferred = async(Dispatchers.IO) { repository.recentMovements(token, filters) }
        val debtsDeferred = async(Dispatchers.IO) { repository.debt(token) }
        val debtDetailsDeferred = async(Dispatchers.IO) { repository.debtDetails(token) }
        val coveragesDeferred = async(Dispatchers.IO) { optional("coberturas", emptyList()) { repository.insuranceCoverages(token) } }
        val rentalSummaryDeferred = async(Dispatchers.IO) { optional<RentalSummary?>("alquileres", null) { repository.rentalSummary(token, filters) } }
        val rentalPropsDeferred = async(Dispatchers.IO) { optional("propiedades", emptyList()) { repository.rentalProperties(token, filters) } }
        val rentalMonthsDeferred = async(Dispatchers.IO) { optional("meses de alquiler", emptyList()) { repository.rentalMonths(token, filters) } }
        val calendarDeferred = async(Dispatchers.IO) {
            optional<CalendarMonth?>("agenda", null) {
                val today = LocalDate.now()
                repository.calendarMonth(token, today.year, today.monthValue)
            }
        }
        val unreadDeferred = async(Dispatchers.IO) {
            runCatching { repository.unreadNotificationsCount(token) }.getOrNull()
        }

        val dashboardResponse = dashboardDeferred.await()
        val chartsDeferred = async(Dispatchers.IO) {
            optional("graficas", ChartsSnapshot()) { repository.charts(token, dashboardResponse, filters) }
        }
        val insurance = insuranceDeferred.await()

        HomePayload(
            dashboard = repository.dashboardFrom(dashboardResponse),
            categories = categoriesDeferred.await(),
            accounts = accountsDeferred.await(),
            movements = movementsDeferred.await(),
            debts = debtsDeferred.await(),
            debtDetails = debtDetailsDeferred.await(),
            insurance = insurance?.summary,
            expiringInsurances = insurance?.policies.orEmpty(),
            insuranceCoverages = coveragesDeferred.await(),
            insuranceRenewals = insurance?.renewals.orEmpty(),
            rentalSummary = rentalSummaryDeferred.await(),
            rentalProperties = rentalPropsDeferred.await(),
            rentalMonths = rentalMonthsDeferred.await(),
            charts = chartsDeferred.await(),
            calendarMonth = calendarDeferred.await(),
            unreadNotificationsCount = unreadDeferred.await(),
            failedSections = failed.toList()
        )
    }

    private val sessionRefresher = SessionRefresher(repository::refresh, sessionStore::save)

    private fun <T> withSession(session: UserSession, call: (String) -> T): T = sessionRefresher.run(session, call)

    private suspend fun <T> withSessionSuspend(session: UserSession, call: suspend (String) -> T): T =
        sessionRefresher.runSuspend(session, call)

    private companion object {
        const val AUTO_LOCK_TIMEOUT_MS = 60_000L
        const val EXPORT_RETENTION_MS = 24 * 60 * 60 * 1000L
        const val MAX_HOME_CACHE = 4
    }

    /** La sesion ya no sirve: se limpia todo (tambien la cache y el widget) y se vuelve al login con aviso. */
    private fun expireSession() {
        logout()
        _uiState.update { it.copy(error = str(R.string.vm_session_expired)) }
    }

    private fun applyCachedHome(filters: MovementFilters): Boolean {
        val cached = homeCache[filters]
        if (cached != null && isFresh(cached.loadedAt)) {
            lastHomeFilters = filters
            lastHomeLoadedAt = cached.loadedAt
            applyHomePayload(cached.payload, cached.label, isLoading = false)
            return true
        }
        val snapshot = snapshotStore.load(filters.snapshotKey()) ?: return false
        val loadedAt = snapshot.loadedAtMillis.takeIf { it > 0L }?.let(Instant::ofEpochMilli) ?: return false
        if (!isFresh(loadedAt)) return false
        val payload = snapshot.toHomePayloadOrNull() ?: return false
        val label = "Cache ${loadedAt.atZone(ZoneId.systemDefault()).format(DateTimeFormatter.ofPattern("HH:mm"))}"
        homeCache = homeCache + (filters to CachedHomePayload(payload, loadedAt, label))
        lastHomeFilters = filters
        lastHomeLoadedAt = loadedAt
        applyHomePayload(payload, label, isLoading = false)
        return true
    }

    private fun applyHomePayload(payload: HomePayload, label: String, isLoading: Boolean) {
        _uiState.update {
            it.copy(
                isLoading = isLoading,
                dashboard = payload.dashboard,
                categories = payload.categories,
                accounts = payload.accounts,
                movements = payload.movements,
                debts = payload.debts,
                debtDetails = payload.debtDetails,
                insurance = payload.insurance,
                expiringInsurances = payload.expiringInsurances,
                insuranceCoverages = payload.insuranceCoverages,
                insuranceRenewals = payload.insuranceRenewals,
                rentalSummary = payload.rentalSummary,
                rentalProperties = payload.rentalProperties,
                rentalMonths = payload.rentalMonths,
                charts = payload.charts,
                calendarMonth = payload.calendarMonth,
                unreadNotificationsCount = payload.unreadNotificationsCount ?: it.unreadNotificationsCount,
                lastUpdatedLabel = label,
                cacheStatus = buildCacheStatus()
            )
        }
    }

    private fun isFresh(loadedAt: Instant): Boolean {
        val ttlMillis = preferencesStore.cacheTtlMinutes() * 60_000L
        return Instant.now().toEpochMilli() - loadedAt.toEpochMilli() < ttlMillis
    }

    private fun freshDataLabel(): String {
        return "Act. ${LocalTime.now().format(DateTimeFormatter.ofPattern("HH:mm"))}"
    }

    private fun refreshCacheStatus() {
        _uiState.update { it.copy(cacheStatus = buildCacheStatus()) }
    }

    private fun buildCacheStatus(): List<CacheStatusUi> {
        val sharedScreens = listOf(
            "Inicio" to "Dashboard, KPIs y resumen",
            "Agenda" to "Eventos financieros del mes",
            "Graficas" to "Series y distribuciones",
            "Cuentas" to "Saldos por banco",
            "Deuda" to "Prestamos y financiaciones",
            "Seguros" to "Polizas y renovaciones",
            "Alquileres" to "Resumen, propiedades y meses"
        )
        val hasSharedSnapshot = hasSharedVisibleData()
        val snapshotDetailSuffix = if (homeCache.isNotEmpty()) " · ${homeCache.size} rango(s) en memoria" else ""
        val shared = sharedScreens.map { (screen, detail) ->
            cacheStatus("snapshot", screen, detail + snapshotDetailSuffix, lastHomeLoadedAt, hasSharedSnapshot)
        }
        val movementLoadedAt = lastMovementFilters?.let { movementsCache[it]?.loadedAt }
        return shared + cacheStatus("movements", "Movimientos", "Listado ${lastMovementFilters?.cacheLabel() ?: "sin filtros activos"}", movementLoadedAt, hasMovementVisibleData())
    }

    private fun cacheStatus(key: String, screen: String, detail: String, loadedAt: Instant?, hasData: Boolean): CacheStatusUi {
        val fresh = loadedAt?.let { isFresh(it) } ?: hasData
        return CacheStatusUi(
            key = key,
            screen = screen,
            detail = detail,
            cachedAt = loadedAt?.let { formatInstant(it) } ?: if (hasData) "Cache local" else "Sin cache",
            remaining = loadedAt?.let { remainingLabel(it) } ?: if (hasData) "Fecha no disponible" else "Pendiente de carga",
            isFresh = fresh
        )
    }

    private fun hasSharedVisibleData(): Boolean {
        val state = _uiState.value
        return state.dashboard != null ||
            state.categories.isNotEmpty() ||
            state.accounts.isNotEmpty() ||
            state.debts.isNotEmpty() ||
            state.debtDetails.isNotEmpty() ||
            state.insurance != null ||
            state.expiringInsurances.isNotEmpty() ||
            state.insuranceCoverages.isNotEmpty() ||
            state.insuranceRenewals.isNotEmpty() ||
            state.rentalSummary != null ||
            state.rentalProperties.isNotEmpty() ||
            state.rentalMonths.isNotEmpty() ||
            state.charts.financialSeries.isNotEmpty() ||
            state.calendarMonth != null ||
            state.charts.incomeTrend.isNotEmpty() ||
            state.charts.expenseTrend.isNotEmpty()
    }

    private fun hasMovementVisibleData(): Boolean {
        return _uiState.value.movementResult != null
    }

    private fun formatInstant(instant: Instant): String {
        return instant.atZone(ZoneId.systemDefault()).format(DateTimeFormatter.ofPattern("HH:mm"))
    }

    private fun remainingLabel(instant: Instant): String {
        val ttlMillis = preferencesStore.cacheTtlMinutes() * 60_000L
        val remainingMillis = ttlMillis - (Instant.now().toEpochMilli() - instant.toEpochMilli())
        if (remainingMillis <= 0L) return "Caducada"
        val minutes = (remainingMillis / 60_000L).coerceAtLeast(1L)
        val hours = minutes / 60
        val mins = minutes % 60
        return if (hours > 0) "${hours}h ${mins}m restantes" else "${mins}m restantes"
    }
}

private data class CachedMovements(
    val result: MovementResult,
    val loadedAt: Instant,
    val label: String,
    val sessionEpoch: Long
)

private data class CachedHomePayload(
    val payload: HomePayload,
    val loadedAt: Instant,
    val label: String
)

private fun MovementFilters.cacheLabel(): String {
    val parts = buildList {
        if (text.isNotBlank()) add("texto")
        if (type != null) add("tipo")
        if (reviewed != null) add("revision")
        if (dateFrom != null || dateTo != null) add("fechas")
        if (accountId != null) add("cuenta")
        if (categoryId != null) add("categoria")
        if (minAmount != null || maxAmount != null) add("importe")
    }
    return if (parts.isEmpty()) "sin filtros activos" else "filtros: ${parts.joinToString(", ")}"
}

private data class HomePayload(
    val dashboard: DashboardSummary,
    val categories: List<CategoryOption>,
    val accounts: List<BankAccountBalance>,
    val movements: List<Movement>,
    val debts: List<DebtSummary>,
    val debtDetails: List<DebtDetail>,
    val insurance: InsuranceSummary?,
    val expiringInsurances: List<InsurancePolicy>,
    val insuranceCoverages: List<InsuranceCoverage>,
    val insuranceRenewals: List<InsuranceRenewal>,
    val rentalSummary: RentalSummary?,
    val rentalProperties: List<RentalProperty>,
    val rentalMonths: List<RentalMonth>,
    val charts: ChartsSnapshot,
    val calendarMonth: CalendarMonth?,
    val unreadNotificationsCount: Int? = null,
    val failedSections: List<String> = emptyList()
)

private fun HomePayload.toSnapshot(loadedAt: Instant): FinancialSnapshot {
    return FinancialSnapshot(
        loadedAtMillis = loadedAt.toEpochMilli(),
        dashboard = dashboard,
        categories = categories,
        accounts = accounts,
        movements = movements,
        debts = debts,
        debtDetails = debtDetails,
        insurance = insurance,
        expiringInsurances = expiringInsurances,
        insuranceCoverages = insuranceCoverages,
        insuranceRenewals = insuranceRenewals,
        rentalSummary = rentalSummary,
        rentalProperties = rentalProperties,
        rentalMonths = rentalMonths,
        charts = charts,
        calendarMonth = calendarMonth
    )
}

private fun FinancialSnapshot.toHomePayloadOrNull(): HomePayload? {
    return HomePayload(
        dashboard = dashboard ?: return null,
        categories = categories,
        accounts = accounts,
        movements = movements,
        debts = debts,
        debtDetails = debtDetails,
        insurance = insurance,
        expiringInsurances = expiringInsurances,
        insuranceCoverages = insuranceCoverages,
        insuranceRenewals = insuranceRenewals,
        rentalSummary = rentalSummary,
        rentalProperties = rentalProperties,
        rentalMonths = rentalMonths,
        charts = charts,
        calendarMonth = calendarMonth
    )
}

private fun MovementFilters.snapshotKey(): String {
    return listOf(
        "home-v2",
        text.trim(),
        type.orEmpty(),
        reviewed?.toString().orEmpty(),
        dateFrom.orEmpty(),
        dateTo.orEmpty(),
        accountId.orEmpty(),
        categoryId.orEmpty(),
        minAmount?.toString().orEmpty(),
        maxAmount?.toString().orEmpty()
    ).joinToString("|")
}
