package com.contaapp.android.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.contaapp.android.ContaUiState
import com.contaapp.android.R
import com.contaapp.android.domain.RemoteNotification
import com.contaapp.android.ui.theme.ContaCardDefaults
import com.contaapp.android.ui.theme.ContaRadius
import com.contaapp.android.ui.theme.ContaSpacing

@Composable
fun NotificationsScreen(
    state: ContaUiState,
    onLoadNotifications: (Boolean) -> Unit
) {
    var onlyPending by remember { mutableStateOf(true) }

    LaunchedEffect(state.refreshTick) {
        onLoadNotifications(state.refreshTick > 0L)
    }

    val visible = remember(state.notifications, onlyPending) {
        if (onlyPending) {
            state.notifications.filter { !it.read && it.snoozedUntil == null }
        } else {
            state.notifications
        }
    }

    BoxWithConstraints(Modifier.fillMaxSize()) {
        val isTablet = maxWidth >= 760.dp
        LazyColumn(
            modifier = Modifier.fillMaxSize().padding(if (isTablet) 24.dp else 16.dp),
            verticalArrangement = Arrangement.spacedBy(ContaSpacing.md)
        ) {
            item {
                SectionHeader("Bandeja de avisos", "${state.unreadNotificationsCount} sin leer")
            }
            item {
                val hasUnread = state.unreadNotificationsCount > 0
                val heroAccent = if (hasUnread) androidx.compose.ui.graphics.Color(0xFFFBBF24) else androidx.compose.ui.graphics.Color(0xFF2EE8B6)
                val heroBrush = androidx.compose.ui.graphics.Brush.linearGradient(
                    listOf(
                        androidx.compose.ui.graphics.Color(0xFF1A1438),
                        androidx.compose.ui.graphics.Color(0xFF0E1A33),
                        androidx.compose.ui.graphics.Color(0xFF0C1524)
                    )
                )
                Card(
                    colors = CardDefaults.cardColors(containerColor = androidx.compose.ui.graphics.Color.Transparent),
                    elevation = CardDefaults.cardElevation(defaultElevation = 6.dp),
                    border = androidx.compose.foundation.BorderStroke(1.dp, heroAccent.copy(alpha = 0.36f)),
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
                            Text("CENTRO DE AVISOS", color = androidx.compose.ui.graphics.Color.White.copy(alpha = 0.68f), style = MaterialTheme.typography.labelSmall, fontWeight = FontWeight.Bold)
                            StatusChip(if (hasUnread) "🔔 Activos" else "✨ Al día", heroAccent)
                        }
                        Text(
                            if (hasUnread) "${state.unreadNotificationsCount} ${if (state.unreadNotificationsCount == 1) "aviso pendiente" else "avisos pendientes"}" else "Sin alertas pendientes",
                            color = androidx.compose.ui.graphics.Color.White,
                            style = MaterialTheme.typography.headlineSmall,
                            fontWeight = FontWeight.Black
                        )
                        Row(horizontalArrangement = Arrangement.spacedBy(ContaSpacing.sm), modifier = Modifier.fillMaxWidth()) {
                            DarkMiniMetric("Sin leer", "${state.unreadNotificationsCount}", heroAccent, Modifier.weight(1f))
                            DarkMiniMetric("Historial", "${state.notifications.size}", androidx.compose.ui.graphics.Color(0xFF7DD3FC), Modifier.weight(1f))
                        }
                    }
                }
            }
            item {
                Row(horizontalArrangement = Arrangement.spacedBy(ContaSpacing.xs)) {
                    FilterButton("Pendientes (${state.unreadNotificationsCount})", onlyPending) { onlyPending = true }
                    FilterButton("Todas (${state.notifications.size})", !onlyPending) { onlyPending = false }
                }
            }
            if (state.isNotificationsLoading && !state.notificationsLoaded) {
                item { SkeletonCard(lines = 3) }
                item { SkeletonCard(lines = 3) }
            }
            items(visible, key = { it.id.ifBlank { "${it.createdAt}-${it.title}" } }) { notice ->
                RemoteNotificationCard(notice)
            }
            item {
                PremiumEmptyState(
                    show = state.notificationsLoaded && !state.isNotificationsLoading && visible.isEmpty(),
                    title = if (onlyPending) "Todo al día" else "Sin avisos registrados",
                    detail = if (onlyPending) "No tienes notificaciones pendientes de revisar." else "Cuando ContMovApp detecte vencimientos o alertas aparecerán aquí.",
                    iconRes = R.drawable.ic_shield
                )
            }
        }
    }
}

@Composable
private fun RemoteNotificationCard(notice: RemoteNotification) {
    val accent = when (notice.priority.lowercase()) {
        "high" -> ContaDanger
        "medium" -> ContaWarning
        else -> ExecutiveBlue
    }
    val priorityLabel = when (notice.priority.lowercase()) {
        "high" -> "Alta"
        "medium" -> "Media"
        else -> "Baja"
    }
    Card(
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        elevation = ContaCardDefaults.elevation(),
        border = if (!notice.read) ContaCardDefaults.accentBorder(accent) else ContaCardDefaults.border(),
        shape = RoundedCornerShape(ContaRadius.lg),
        modifier = Modifier.fillMaxWidth()
    ) {
        Row(
            Modifier.fillMaxWidth().padding(ContaSpacing.md),
            horizontalArrangement = Arrangement.spacedBy(ContaSpacing.md),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Box(
                Modifier
                    .size(width = 4.dp, height = 44.dp)
                    .background(if (!notice.read) accent else accent.copy(alpha = 0.25f), RoundedCornerShape(50))
            )
            Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(ContaSpacing.xs)) {
                Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                    Row(
                        modifier = Modifier.weight(1f),
                        horizontalArrangement = Arrangement.spacedBy(ContaSpacing.xs),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        if (!notice.read) {
                            Box(Modifier.size(8.dp).background(accent, CircleShape))
                        }
                        Text(
                            notice.title,
                            color = MaterialTheme.colorScheme.onSurface,
                            fontWeight = if (notice.read) FontWeight.Medium else FontWeight.Bold,
                            maxLines = 2,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                    StatusChip(priorityLabel, accent)
                }
                if (notice.message.isNotBlank()) {
                    Text(
                        notice.message,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        style = MaterialTheme.typography.bodySmall
                    )
                }
                val meta = listOfNotNull(
                    notice.createdAt.take(10).takeIf { it.isNotBlank() },
                    if (notice.times > 1) "×${notice.times} avisos" else null,
                    notice.snoozedUntil?.take(10)?.let { "Pospuesto hasta $it" },
                    if (notice.read) "Leído" else null
                ).joinToString(" · ")
                if (meta.isNotBlank()) {
                    Text(meta, color = MaterialTheme.colorScheme.onSurfaceVariant, style = MaterialTheme.typography.labelSmall)
                }
            }
        }
    }
}
