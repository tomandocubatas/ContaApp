package com.contaapp.android.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.ui.graphics.Brush
import com.contaapp.android.ui.theme.ContaCardDefaults
import com.contaapp.android.ui.theme.ContaSpacing
import com.contaapp.android.ui.theme.ContaRadius
import androidx.compose.ui.res.stringResource
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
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
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.automirrored.filled.ArrowForward
import androidx.compose.foundation.layout.heightIn
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.contaapp.android.ContaUiState
import com.contaapp.android.R
import com.contaapp.android.domain.CalendarDay
import com.contaapp.android.domain.CalendarEvent
import com.contaapp.android.domain.CalendarMonth
import java.time.LocalDate
import java.time.YearMonth
import java.time.format.DateTimeFormatter
import java.util.Locale

@OptIn(androidx.compose.foundation.ExperimentalFoundationApi::class)
@Composable
fun AgendaScreen(
    state: ContaUiState,
    onMonthChanged: (Int, Int) -> Unit
) {
    val initial = state.calendarMonth
    var visibleMonth by remember(initial?.year, initial?.month) {
        mutableStateOf(
            if (initial != null && initial.year > 0 && initial.month > 0) {
                YearMonth.of(initial.year, initial.month)
            } else {
                YearMonth.now()
            }
        )
    }
    var selectedDay by remember { mutableStateOf<CalendarDay?>(null) }
    var selectedEvent by remember { mutableStateOf<CalendarEvent?>(null) }

    LaunchedEffect(visibleMonth) {
        val current = state.calendarMonth
        if (current?.year != visibleMonth.year || current.month != visibleMonth.monthValue) {
            onMonthChanged(visibleMonth.year, visibleMonth.monthValue)
        }
    }

    val calendar = state.calendarMonth?.takeIf {
        it.year == visibleMonth.year && it.month == visibleMonth.monthValue
    } ?: CalendarMonth(visibleMonth.year, visibleMonth.monthValue)
    val allEvents = calendar.days.flatMap { it.events }.sortedBy { it.date }

    LazyColumn(
        modifier = Modifier.fillMaxSize().padding(ContaSpacing.lg),
        verticalArrangement = Arrangement.spacedBy(ContaSpacing.md)
    ) {
        item {
            AgendaHeader(
                month = visibleMonth,
                isLoading = state.isCalendarLoading,
                onPrevious = {
                    selectedDay = null
                    visibleMonth = visibleMonth.minusMonths(1)
                },
                onToday = {
                    selectedDay = null
                    visibleMonth = YearMonth.now()
                },
                onNext = {
                    selectedDay = null
                    visibleMonth = visibleMonth.plusMonths(1)
                }
            )
        }
        item { AgendaSummary(calendar = calendar, hidden = state.privacyMode) }
        item {
            AgendaMonthGrid(
                month = visibleMonth,
                calendar = calendar,
                selectedDate = selectedDay?.date,
                onDaySelected = { day -> selectedDay = day }
            )
        }
        selectedDay?.let { day ->
            item { SectionHeader(stringResource(R.string.agenda_dia_seleccionado), day.date.toReadableDate()) }
            if (day.events.isEmpty()) {
                item { EmptyHint(true, "No hay eventos previstos para este dia.") }
            } else {
                items(day.events, key = { "selected-${it.stableAgendaKey()}" }) { event ->
                    AgendaEventRow(event = event, hidden = state.privacyMode, onClick = { selectedEvent = event })
                }
            }
        }
        item { SectionHeader(stringResource(R.string.agenda_proximos_eventos), "${allEvents.size} en el mes") }
        if (allEvents.isEmpty()) {
            item { EmptyHint(true, "No hay eventos financieros para este mes.") }
        } else {
            calendar.days.filter { it.events.isNotEmpty() }.sortedBy { it.date }.forEach { day ->
                stickyHeader(key = "day-${day.date}") {
                    DayHeader(
                        label = dayHeaderLabel(day.date),
                        count = day.events.size,
                        total = day.totalIncome - day.totalExpense,
                        hidden = state.privacyMode
                    )
                }
                items(day.events, key = { "month-${it.stableAgendaKey()}" }) { event ->
                    AgendaEventRow(event = event, hidden = state.privacyMode, onClick = { selectedEvent = event })
                }
            }
        }
        item { Spacer(Modifier.height(8.dp)) }
    }

    selectedEvent?.let { event ->
        AgendaEventDialog(
            event = event,
            hidden = state.privacyMode,
            onDismiss = { selectedEvent = null }
        )
    }
}

@Composable
fun AgendaHeader(
    month: YearMonth,
    isLoading: Boolean,
    onPrevious: () -> Unit,
    onToday: () -> Unit,
    onNext: () -> Unit
) {
    val haptics = androidx.compose.ui.platform.LocalHapticFeedback.current
    Card(
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        elevation = ContaCardDefaults.elevation(), border = ContaCardDefaults.border(),
        shape = RoundedCornerShape(ContaRadius.xl),
        modifier = Modifier.fillMaxWidth()
    ) {
        Column(Modifier.padding(ContaSpacing.lg), verticalArrangement = Arrangement.spacedBy(ContaSpacing.md)) {
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                Column(Modifier.weight(1f)) {
                    Text(stringResource(R.string.agenda_agenda_financiera), color = MaterialTheme.colorScheme.onSurfaceVariant, style = MaterialTheme.typography.labelMedium)
                    Text(month.monthLabel(), color = MaterialTheme.colorScheme.onSurface, style = MaterialTheme.typography.headlineSmall, fontWeight = FontWeight.Black)
                }
            }
            if (isLoading) ThinProgressBar()
            Row(horizontalArrangement = Arrangement.spacedBy(ContaSpacing.sm), modifier = Modifier.fillMaxWidth()) {
                OutlinedButton(
                    onClick = {
                        haptics.performHapticFeedback(androidx.compose.ui.hapticfeedback.HapticFeedbackType.TextHandleMove)
                        onPrevious()
                    },
                    modifier = Modifier.weight(1f).heightIn(min = 46.dp),
                    shape = RoundedCornerShape(50)
                ) {
                    Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Mes anterior")
                }
                OutlinedButton(
                    onClick = {
                        haptics.performHapticFeedback(androidx.compose.ui.hapticfeedback.HapticFeedbackType.TextHandleMove)
                        onToday()
                    },
                    modifier = Modifier.weight(1f).heightIn(min = 46.dp),
                    shape = RoundedCornerShape(50)
                ) { Text(stringResource(R.string.agenda_hoy), fontWeight = FontWeight.Bold) }
                OutlinedButton(
                    onClick = {
                        haptics.performHapticFeedback(androidx.compose.ui.hapticfeedback.HapticFeedbackType.TextHandleMove)
                        onNext()
                    },
                    modifier = Modifier.weight(1f).heightIn(min = 46.dp),
                    shape = RoundedCornerShape(50)
                ) {
                    Icon(Icons.AutoMirrored.Filled.ArrowForward, contentDescription = "Mes siguiente")
                }
            }
        }
    }
}

@Composable
fun AgendaSummary(calendar: CalendarMonth, hidden: Boolean) {
    val income = calendar.days.sumOf { it.totalIncome }
    val expense = calendar.days.sumOf { it.totalExpense }
    val net = income - expense
    val events = calendar.days.sumOf { it.events.size }
    val pending = calendar.days.sumOf { day -> day.events.count { !it.confirmed } }
    val heroBrush = Brush.linearGradient(
        listOf(Color(0xFF09213E), Color(0xFF111D35), Color(0xFF0C1524))
    )
    Card(
        colors = CardDefaults.cardColors(containerColor = Color.Transparent),
        elevation = CardDefaults.cardElevation(defaultElevation = 6.dp),
        border = androidx.compose.foundation.BorderStroke(1.dp, Color(0xFF74B9FF).copy(alpha = 0.36f)),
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
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                Column(Modifier.weight(1f)) {
                    Text(stringResource(R.string.agenda_resumen_mensual).uppercase(), color = Color.White.copy(alpha = 0.68f), style = MaterialTheme.typography.labelSmall, fontWeight = FontWeight.Bold)
                    Text(signedMoney(net, hidden), color = if (net >= 0.0) Color(0xFF2EE8B6) else Color(0xFFFF8A80), style = MaterialTheme.typography.headlineMedium, fontWeight = FontWeight.Black)
                }
                StatusChip("$events eventos", Color(0xFF74B9FF))
            }
            Row(horizontalArrangement = Arrangement.spacedBy(ContaSpacing.sm), modifier = Modifier.fillMaxWidth()) {
                DarkMiniMetric("↑ " + stringResource(R.string.agenda_ingresos), money(income, hidden), Color(0xFF2EE8B6), Modifier.weight(1f))
                DarkMiniMetric("↓ " + stringResource(R.string.agenda_gastos), money(expense, hidden), Color(0xFFFF8A80), Modifier.weight(1f))
                DarkMiniMetric(stringResource(R.string.agenda_previstos), pending.toString(), Color(0xFFFBBF24), Modifier.weight(1f))
            }
        }
    }
}

@Composable
fun AgendaMonthGrid(
    month: YearMonth,
    calendar: CalendarMonth,
    selectedDate: String?,
    onDaySelected: (CalendarDay) -> Unit
) {
    val dayMap = calendar.days.associateBy { it.date }
    val cells = remember(month, calendar.days) { buildAgendaCells(month, dayMap) }
    Card(
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        elevation = ContaCardDefaults.elevation(), border = ContaCardDefaults.border(),
        shape = RoundedCornerShape(ContaRadius.xl),
        modifier = Modifier.fillMaxWidth()
    ) {
        Column(Modifier.padding(ContaSpacing.md), verticalArrangement = Arrangement.spacedBy(ContaSpacing.sm)) {
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(ContaSpacing.xs)) {
                listOf("L", "M", "X", "J", "V", "S", "D").forEach { label ->
                    Box(Modifier.weight(1f), contentAlignment = Alignment.Center) {
                        Text(label, color = MaterialTheme.colorScheme.onSurfaceVariant, style = MaterialTheme.typography.labelSmall, fontWeight = FontWeight.Bold)
                    }
                }
            }
            cells.chunked(7).forEach { week ->
                Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(ContaSpacing.xs)) {
                    week.forEach { cell ->
                        AgendaDayCell(
                            cell = cell,
                            selected = cell.day?.date == selectedDate,
                            onClick = { cell.day?.let(onDaySelected) },
                            modifier = Modifier.weight(1f)
                        )
                    }
                }
            }
        }
    }
}

@Composable
fun AgendaDayCell(cell: AgendaCell, selected: Boolean, onClick: () -> Unit, modifier: Modifier = Modifier) {
    val day = cell.day
    val todayStr = remember { LocalDate.now().toString() }
    val isToday = day?.date?.take(10) == todayStr
    val bgColor = when {
        selected -> MaterialTheme.colorScheme.primary.copy(alpha = 0.22f)
        isToday -> MaterialTheme.colorScheme.primary.copy(alpha = 0.08f)
        else -> MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.36f)
    }
    Box(
        modifier
            .height(50.dp)
            .background(bgColor, RoundedCornerShape(ContaRadius.md))
            .let { base ->
                when {
                    selected -> base.border(1.4.dp, MaterialTheme.colorScheme.primary, RoundedCornerShape(ContaRadius.md))
                    isToday -> base.border(1.dp, MaterialTheme.colorScheme.primary.copy(alpha = 0.55f), RoundedCornerShape(ContaRadius.md))
                    else -> base
                }
            }
            .clickable(enabled = day != null, onClick = onClick)
            .padding(ContaSpacing.xs),
        contentAlignment = Alignment.Center
    ) {
        if (day != null) {
            Column(horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(ContaSpacing.xs)) {
                Text(
                    cell.number.toString(),
                    color = if (selected || isToday) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurface,
                    style = MaterialTheme.typography.labelMedium,
                    fontWeight = if (selected || isToday) FontWeight.Black else FontWeight.SemiBold
                )
                Row(horizontalArrangement = Arrangement.spacedBy(3.dp)) {
                    day.events.take(3).forEach { ev ->
                        val dotColor = if (ev.direction == "income") ContaIncome else ContaCoral
                        Box(Modifier.size(5.dp).background(dotColor, CircleShape))
                    }
                }
            }
        }
    }
}

@Composable
fun AgendaEventRow(event: CalendarEvent, hidden: Boolean, onClick: () -> Unit) {
    val accent = eventAccent(event)
    Card(
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        elevation = ContaCardDefaults.elevation(), border = ContaCardDefaults.border(),
        shape = RoundedCornerShape(ContaRadius.lg),
        modifier = Modifier.fillMaxWidth().clickable { onClick() }
    ) {
        Row(
            Modifier.fillMaxWidth().padding(ContaSpacing.md),
            horizontalArrangement = Arrangement.spacedBy(ContaSpacing.sm),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Box(
                Modifier
                    .size(44.dp)
                    .background(accent.copy(alpha = 0.16f), CircleShape)
                    .border(1.dp, accent.copy(alpha = 0.34f), CircleShape),
                contentAlignment = Alignment.Center
            ) {
                Icon(painterResource(eventIcon(event)), contentDescription = null, tint = accent, modifier = Modifier.size(20.dp))
            }
            Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                Text(event.label, color = MaterialTheme.colorScheme.onSurface, fontWeight = FontWeight.Bold, maxLines = 1, overflow = TextOverflow.Ellipsis)
                Text("${event.date.toReadableDate()} · ${event.typeLabel()}", color = MaterialTheme.colorScheme.onSurfaceVariant, style = MaterialTheme.typography.bodySmall, maxLines = 1, overflow = TextOverflow.Ellipsis)
            }
            Column(horizontalAlignment = Alignment.End, verticalArrangement = Arrangement.spacedBy(ContaSpacing.xs)) {
                Text(signedMoney(event.signedAmount(), hidden, event.currency), color = accent, fontWeight = FontWeight.Black, maxLines = 1)
                StatusChip(if (event.confirmed) "Confirmado" else "Previsto", if (event.confirmed) ContaIncome else ContaWarning)
            }
        }
    }
}

@OptIn(androidx.compose.material3.ExperimentalMaterial3Api::class)
@Composable
fun AgendaEventDialog(event: CalendarEvent, hidden: Boolean, onDismiss: () -> Unit) {
    val isIncome = event.direction == "income"
    val accent = if (isIncome) Color(0xFF2EE8B6) else Color(0xFFFF7B7B)
    val heroBrush = Brush.linearGradient(
        listOf(Color(0xFF09213E), Color(0xFF111D35), Color(0xFF0C1524))
    )
    val haptics = androidx.compose.ui.platform.LocalHapticFeedback.current
    val context = androidx.compose.ui.platform.LocalContext.current
    var copied by remember(event.id, event.date) { mutableStateOf(false) }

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
                        .background(heroBrush, RoundedCornerShape(24.dp))
                        .padding(ContaSpacing.lg),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(ContaSpacing.sm)
                ) {
                    Box(
                        Modifier
                            .size(56.dp)
                            .background(accent.copy(alpha = 0.16f), CircleShape),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(painterResource(eventIcon(event)), contentDescription = null, tint = Color.White, modifier = Modifier.size(26.dp))
                    }
                    Text(
                        event.typeLabel().uppercase(),
                        color = Color.White.copy(alpha = 0.68f),
                        style = MaterialTheme.typography.labelSmall,
                        fontWeight = FontWeight.Bold
                    )
                    FitText(
                        signedMoney(event.signedAmount(), hidden, event.currency),
                        color = Color.White,
                        style = MaterialTheme.typography.headlineLarge,
                        fontWeight = FontWeight.Black
                    )
                    Text(
                        event.label,
                        color = Color.White,
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Bold,
                        maxLines = 2,
                        overflow = TextOverflow.Ellipsis
                    )
                    StatusChip(
                        if (event.confirmed) "✓ Movimiento confirmado" else "⏳ Proyección pendiente",
                        if (event.confirmed) Color(0xFF2EE8B6) else Color(0xFFFBBF24)
                    )
                }
            }

            OutlinedButton(
                onClick = {
                    haptics.performHapticFeedback(androidx.compose.ui.hapticfeedback.HapticFeedbackType.TextHandleMove)
                    val clipboard = context.getSystemService(android.content.Context.CLIPBOARD_SERVICE) as? android.content.ClipboardManager
                    val summary = "${event.label} · ${signedMoney(event.signedAmount(), hidden, event.currency)} (${event.date.toReadableDate()})"
                    clipboard?.setPrimaryClip(android.content.ClipData.newPlainText("Evento Agenda ContaApp", summary))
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
                    if (copied) "✓ Evento copiado" else "Copiar evento",
                    color = if (copied) ContaIncome else MaterialTheme.colorScheme.onSurface,
                    fontWeight = FontWeight.SemiBold
                )
            }

            Card(
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                elevation = ContaCardDefaults.elevation(), border = ContaCardDefaults.border(),
                shape = RoundedCornerShape(ContaRadius.xl)
            ) {
                Column(Modifier.fillMaxWidth().padding(ContaSpacing.md), verticalArrangement = Arrangement.spacedBy(ContaSpacing.sm)) {
                    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                        Text("Fecha", color = MaterialTheme.colorScheme.onSurfaceVariant, style = MaterialTheme.typography.bodySmall)
                        Text(event.date.toReadableDate(), color = MaterialTheme.colorScheme.onSurface, fontWeight = FontWeight.SemiBold, style = MaterialTheme.typography.bodyMedium)
                    }
                    androidx.compose.material3.HorizontalDivider(color = MaterialTheme.colorScheme.outline.copy(alpha = 0.14f))
                    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                        Text("Categoría", color = MaterialTheme.colorScheme.onSurfaceVariant, style = MaterialTheme.typography.bodySmall)
                        Text(event.typeLabel(), color = MaterialTheme.colorScheme.onSurface, fontWeight = FontWeight.SemiBold, style = MaterialTheme.typography.bodyMedium)
                    }
                    androidx.compose.material3.HorizontalDivider(color = MaterialTheme.colorScheme.outline.copy(alpha = 0.14f))
                    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                        Text("Estado", color = MaterialTheme.colorScheme.onSurfaceVariant, style = MaterialTheme.typography.bodySmall)
                        Text(if (event.confirmed) "Confirmado" else "Previsto", color = if (event.confirmed) ContaIncome else ContaWarning, fontWeight = FontWeight.Bold, style = MaterialTheme.typography.bodyMedium)
                    }
                }
            }

            androidx.compose.material3.Button(
                onClick = onDismiss,
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(50)
            ) {
                Text(stringResource(R.string.agenda_cerrar), fontWeight = FontWeight.Bold)
            }
        }
    }
}

data class AgendaCell(val number: Int?, val day: CalendarDay?)

private fun buildAgendaCells(month: YearMonth, dayMap: Map<String, CalendarDay>): List<AgendaCell> {
    val first = month.atDay(1)
    val leading = first.dayOfWeek.value - 1
    val cells = mutableListOf<AgendaCell>()
    repeat(leading) { cells.add(AgendaCell(null, null)) }
    for (day in 1..month.lengthOfMonth()) {
        val date = month.atDay(day).toString()
        cells.add(AgendaCell(day, dayMap[date] ?: CalendarDay(date, emptyList(), 0.0, 0.0)))
    }
    while (cells.size % 7 != 0) cells.add(AgendaCell(null, null))
    return cells
}

private fun YearMonth.monthLabel(): String {
    val formatter = DateTimeFormatter.ofPattern("MMMM yyyy", Locale("es", "ES"))
    return atDay(1).format(formatter).replaceFirstChar { it.uppercase() }
}

private fun String.toReadableDate(): String {
    return runCatching {
        LocalDate.parse(take(10)).format(DateTimeFormatter.ofPattern("dd MMM", Locale("es", "ES")))
    }.getOrDefault(take(10))
}

private fun CalendarEvent.signedAmount(): Double {
    val value = kotlin.math.abs(amount)
    return if (direction == "income") value else -value
}

private fun CalendarEvent.typeLabel(): String {
    return when (type) {
        "recurring" -> "Recurrente"
        "loan" -> "Prestamo"
        "financing" -> "Financiacion"
        "insurance" -> "Seguro"
        else -> "Evento"
    }
}

@Composable
private fun eventAccent(event: CalendarEvent): Color {
    return when {
        event.direction == "income" -> ContaIncome
        event.type == "loan" || event.type == "financing" -> ExecutiveBlue
        event.type == "insurance" -> ContaAmber
        else -> ContaCoral
    }
}

private fun eventIcon(event: CalendarEvent): Int {
    return when (event.type) {
        "loan", "financing" -> R.drawable.ic_credit_card
        "insurance" -> R.drawable.ic_shield
        "recurring" -> R.drawable.ic_refresh
        else -> R.drawable.ic_calendar
    }
}

private fun CalendarEvent.stableAgendaKey(): String {
    return listOf(id, type, sourceId, date, label).joinToString("|")
}
