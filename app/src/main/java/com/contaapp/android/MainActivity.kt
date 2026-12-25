package com.contaapp.android

import android.Manifest
import android.content.Intent
import android.content.pm.PackageManager
import android.graphics.Color
import android.os.Build
import android.os.Bundle
import android.view.WindowManager
import androidx.activity.ComponentActivity
import androidx.activity.SystemBarStyle
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.result.contract.ActivityResultContracts
import androidx.activity.viewModels
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.SideEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.core.content.ContextCompat
import androidx.core.content.FileProvider
import androidx.core.view.WindowInsetsControllerCompat
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import com.contaapp.android.core.session.BiometricGate
import com.contaapp.android.ui.screens.AppRoot
import com.contaapp.android.ui.theme.ContaTheme
import java.io.File

class MainActivity : ComponentActivity() {
    private val viewModel: MainViewModel by viewModels()
    private var pendingNotificationAfterPermission = false

    private val notificationPermissionLauncher = registerForActivityResult(
        ActivityResultContracts.RequestPermission()
    ) { granted ->
        if (granted && pendingNotificationAfterPermission) {
            pendingNotificationAfterPermission = false
            viewModel.showAttentionNotification()
        } else {
            pendingNotificationAfterPermission = false
        }
    }

    /**
     * Con la privacidad activa, la vista de apps recientes no muestra la pantalla y se bloquean las capturas.
     * `setRecentsScreenshotEnabled` (API 33+) no lo respetaba en todos los fabricantes, así que se usa FLAG_SECURE, que sí.
     */
    private fun applyRecentsPrivacy(hidden: Boolean) {
        if (Build.VERSION.SDK_INT >= 33) {
            setRecentsScreenshotEnabled(!hidden)
        }
        if (hidden) {
            window.setFlags(WindowManager.LayoutParams.FLAG_SECURE, WindowManager.LayoutParams.FLAG_SECURE)
        } else {
            window.clearFlags(WindowManager.LayoutParams.FLAG_SECURE)
        }
    }

    private fun applySystemBarsTheme(darkMode: Boolean) {
        enableEdgeToEdge(
            statusBarStyle = if (darkMode) {
                SystemBarStyle.dark(Color.TRANSPARENT)
            } else {
                SystemBarStyle.light(Color.TRANSPARENT, Color.argb(0x66, 0x00, 0x00, 0x00))
            },
            navigationBarStyle = if (darkMode) {
                SystemBarStyle.dark(Color.TRANSPARENT)
            } else {
                SystemBarStyle.light(Color.TRANSPARENT, Color.argb(0x66, 0x00, 0x00, 0x00))
            }
        )
        WindowInsetsControllerCompat(window, window.decorView).apply {
            isAppearanceLightStatusBars = !darkMode
            isAppearanceLightNavigationBars = !darkMode
        }
    }

    private fun requestAttentionNotification() {
        if (Build.VERSION.SDK_INT >= 33 &&
            ContextCompat.checkSelfPermission(this, Manifest.permission.POST_NOTIFICATIONS) != PackageManager.PERMISSION_GRANTED
        ) {
            pendingNotificationAfterPermission = true
            notificationPermissionLauncher.launch(Manifest.permission.POST_NOTIFICATIONS)
        } else {
            viewModel.showAttentionNotification()
        }
    }

    private fun shareCsvFile(path: String) {
        val file = File(path)
        if (!file.isFile) return
        runCatching {
            val uri = FileProvider.getUriForFile(this, "$packageName.fileprovider", file)
            val intent = Intent(Intent.ACTION_SEND).apply {
                type = "text/csv"
                putExtra(Intent.EXTRA_STREAM, uri)
                putExtra(Intent.EXTRA_SUBJECT, file.name)
                addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
            }
            startActivity(Intent.createChooser(intent, getString(R.string.movements_export_csv)))
        }
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()

        lifecycle.addObserver(LifecycleEventObserver { _, event ->
            when (event) {
                Lifecycle.Event.ON_STOP -> viewModel.onAppBackgrounded()
                Lifecycle.Event.ON_START -> viewModel.onAppForegrounded()
                else -> Unit
            }
        })

        setContent {
            val state by viewModel.uiState.collectAsState()
            SideEffect {
                applyRecentsPrivacy(state.privacyMode)
                applySystemBarsTheme(state.darkMode)
            }
            LaunchedEffect(state.pendingShareFilePath) {
                state.pendingShareFilePath?.let { path ->
                    shareCsvFile(path)
                    viewModel.consumePendingShareFile()
                }
            }
            ContaTheme(darkMode = state.darkMode, dynamicColor = state.dynamicColor) {
                AppRoot(
                    state = state,
                    onLogin = viewModel::login,
                    onVerifyTwoFactor = viewModel::verifyTwoFactor,
                    onCancelTwoFactor = viewModel::cancelTwoFactor,
                    onBaseUrlChanged = viewModel::updateBaseUrl,
                    onServerTest = viewModel::testServer,
                    onUnlock = {
                        BiometricGate(this).authenticate(
                            onSuccess = viewModel::unlockAfterBiometric,
                            onCancelOrError = viewModel::lockWithError
                        )
                    },
                    onLogout = viewModel::logout,
                    onRefresh = viewModel::refreshHome,
                    onHomeFiltersChanged = viewModel::loadHome,
                    onChartFiltersChanged = viewModel::loadCharts,
                    onRentalsFiltersChanged = viewModel::loadRentals,
                    onLoadBudgets = viewModel::loadBudgets,
                    onLoadSavings = viewModel::loadSavings,
                    onLoadNotifications = viewModel::loadNotifications,
                    onLoadInsights = viewModel::loadInsights,
                    onCalendarMonthChanged = viewModel::loadCalendar,
                    onLoadRentalPropertyMonths = viewModel::loadRentalPropertyMonths,
                    onMovementFiltersChanged = viewModel::loadMovements,
                    onTogglePrivacy = viewModel::togglePrivacy,
                    onToggleDarkMode = viewModel::toggleDarkMode,
                    onToggleDynamicColor = viewModel::toggleDynamicColor,
                    onTogglePrivacyDefault = viewModel::togglePrivacyDefault,
                    onAutoLockSecondsChanged = viewModel::setAutoLockSeconds,
                    onCacheTtlChanged = viewModel::setCacheTtlMinutes,
                    onRefreshCacheEntry = viewModel::refreshCacheEntry,
                    onClearCache = viewModel::clearCache,
                    onExportMovements = viewModel::exportMovementsCsv,
                    onShowAttentionNotification = ::requestAttentionNotification,
                    onClearSnackbar = viewModel::clearSnackbarMessage
                )
            }
        }
    }
}
