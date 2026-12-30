package com.contigo.pareja.ui.screens

import android.Manifest
import android.os.Build
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Cake
import androidx.compose.material.icons.filled.DeleteOutline
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.Event
import androidx.compose.material.icons.filled.NotificationsActive
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import com.contigo.pareja.domain.AnniversaryCalculator
import com.contigo.pareja.domain.IcsCalendarExporter
import com.contigo.pareja.model.ContigoState
import com.contigo.pareja.model.SpecialDateCategory
import com.contigo.pareja.model.SpecialDateItem
import com.contigo.pareja.notifications.NotificationHelper
import com.contigo.pareja.ui.components.DatePickerField
import com.contigo.pareja.ui.components.EditorialCard
import com.contigo.pareja.ui.components.EditorialSectionHeader
import com.contigo.pareja.ui.components.GradientHeroCard
import com.contigo.pareja.ui.components.StatusPill
import com.contigo.pareja.ui.components.formatSpanishDate
import com.contigo.pareja.ui.theme.ContigoColors
import java.time.LocalDate

@Composable
fun AnniversaryScreen(
    state: ContigoState,
    onAddSpecialDate: (
        title: String,
        dateIso: String,
        category: SpecialDateCategory,
        repeatYearly: Boolean,
        giftOrPlanIdea: String,
        remindDaysBefore: List<Int>
    ) -> Unit,
    onUpdateGiftIdea: (id: String, idea: String) -> Unit,
    onDeleteSpecialDate: (id: String) -> Unit,
    onOpenReminderSettings: () -> Unit,
    onNotifyTestSent: () -> Unit
) {
    val context = LocalContext.current
    val today = remember { LocalDate.now() }
    val coupleNames = "${state.profile.partnerAName} & ${state.profile.partnerBName}"

    val stats = remember(state.profile.relationshipStartIso, today) {
        AnniversaryCalculator.calculateRelationshipStats(state.profile.relationshipStartIso, today)
    }
    val upcoming = remember(state.specialDates, today) {
        AnniversaryCalculator.evaluateUpcomingDates(state.specialDates, today)
    }

    var hasNotifPermission by remember {
        mutableStateOf(NotificationHelper.hasNotificationPermission(context))
    }
    val permissionLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestPermission()
    ) { granted ->
        hasNotifPermission = granted
        if (granted) {
            NotificationHelper.sendTestReminder(context, coupleNames)
            onNotifyTestSent()
        }
    }

    var showNewDateDialog by remember { mutableStateOf(false) }
    var editingIdeaTarget by remember { mutableStateOf<SpecialDateItem?>(null) }

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(horizontal = 18.dp, vertical = 16.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        item {
            EditorialSectionHeader(
                title = "Aniversarios y recordatorios",
                subtitle = "Cada fecha importante celebrada a tiempo"
            )
        }

        item {
            GradientHeroCard {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    StatusPill(
                        text = "Desde ${formatSpanishDate(state.profile.relationshipStartIso)}",
                        backgroundColor = Color.White.copy(alpha = 0.22f),
                        contentColor = Color.White
                    )
                    StatusPill(
                        text = stats.nextAnniversaryTitle,
                        backgroundColor = Color.White.copy(alpha = 0.22f),
                        contentColor = Color.White
                    )
                }
                Spacer(modifier = Modifier.height(12.dp))
                Text(
                    text = if (stats.daysUntilNextAnniversary == 0L) "¡Feliz ${stats.nextAnniversaryTitle} hoy!"
                    else "Faltan ${stats.daysUntilNextAnniversary} días",
                    style = MaterialTheme.typography.displaySmall,
                    color = Color.White
                )
                Spacer(modifier = Modifier.height(4.dp))
                Text(
                    text = "Para cumplir ${stats.nextAnniversaryNumber} ${if (stats.nextAnniversaryNumber == 1) "año" else "años"} (${formatSpanishDate(stats.nextAnniversaryDate.toString())})",
                    style = MaterialTheme.typography.bodyMedium,
                    color = Color.White.copy(alpha = 0.92f)
                )
                Spacer(modifier = Modifier.height(10.dp))
                Surface(
                    color = Color.White.copy(alpha = 0.16f),
                    shape = RoundedCornerShape(14.dp),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Text(
                        text = "Llevan ${stats.years} años, ${stats.months} meses y ${stats.days} días (${stats.totalDaysTogether} días juntos).",
                        style = MaterialTheme.typography.bodyMedium,
                        color = Color.White,
                        modifier = Modifier.padding(10.dp)
                    )
                }
            }
        }

        item {
            EditorialCard(containerColor = ContigoColors.WarmLinen) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        modifier = Modifier.weight(1f)
                    ) {
                        Icon(
                            Icons.Filled.NotificationsActive,
                            contentDescription = null,
                            tint = ContigoColors.Terracotta
                        )
                        Column {
                            Text("Recordatorios en el teléfono", style = MaterialTheme.typography.titleMedium)
                            Text(
                                if (hasNotifPermission && state.localPrefs.anniversaryNotificationsEnabled)
                                    "Alertas activas 30, 7, 1 día antes y el mismo día"
                                else "Activa las notificaciones para no olvidar ninguna fecha",
                                style = MaterialTheme.typography.bodySmall
                            )
                        }
                    }
                }
                Spacer(modifier = Modifier.height(10.dp))
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU && !hasNotifPermission) {
                        Button(
                            onClick = { permissionLauncher.launch(Manifest.permission.POST_NOTIFICATIONS) },
                            colors = ButtonDefaults.buttonColors(containerColor = ContigoColors.Terracotta),
                            shape = RoundedCornerShape(12.dp)
                        ) {
                            Text("Activar alertas")
                        }
                    } else {
                        OutlinedButton(
                            onClick = {
                                NotificationHelper.sendTestReminder(context, coupleNames)
                                onNotifyTestSent()
                            },
                            shape = RoundedCornerShape(12.dp)
                        ) {
                            Text("Probar notificación")
                        }
                    }
                    TextButton(onClick = onOpenReminderSettings) {
                        Text("Configurar horarios", color = ContigoColors.Terracotta)
                    }
                }
            }
        }

        item {
            Button(
                onClick = { showNewDateDialog = true },
                shape = RoundedCornerShape(16.dp),
                colors = ButtonDefaults.buttonColors(containerColor = ContigoColors.Terracotta),
                modifier = Modifier.fillMaxWidth()
            ) {
                Icon(Icons.Filled.Add, contentDescription = null)
                Spacer(modifier = Modifier.width(6.dp))
                Text("Agregar cumpleaños, hito o fecha especial")
            }
        }

        items(upcoming, key = { it.item.id }) { event ->
            val item = event.item
            val countdownLabel = when (event.daysRemaining) {
                0L -> "¡Es hoy!"
                1L -> "Mañana"
                else -> "En ${event.daysRemaining} días"
            }

            EditorialCard {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        StatusPill(
                            text = countdownLabel,
                            backgroundColor = if (event.daysRemaining <= 7) ContigoColors.Terracotta else ContigoColors.BlushTint,
                            contentColor = if (event.daysRemaining <= 7) Color.White else ContigoColors.TerracottaDeep
                        )
                        StatusPill(
                            text = item.category.label,
                            backgroundColor = ContigoColors.WarmLinen,
                            contentColor = ContigoColors.MutedCocoa
                        )
                    }
                    if (item.id != "anniversary_main") {
                        IconButton(onClick = { onDeleteSpecialDate(item.id) }) {
                            Icon(Icons.Filled.DeleteOutline, contentDescription = "Eliminar", tint = ContigoColors.MutedCocoa)
                        }
                    }
                }

                Spacer(modifier = Modifier.height(6.dp))
                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    Icon(Icons.Filled.Cake, contentDescription = null, tint = ContigoColors.Terracotta, modifier = Modifier.size(20.dp))
                    Text(item.title, style = MaterialTheme.typography.titleLarge)
                }
                Spacer(modifier = Modifier.height(4.dp))
                Text(
                    text = buildString {
                        append("Próxima fecha: ${formatSpanishDate(event.nextOccurrence.toString())}")
                        if (event.turningYears != null) {
                            append(" • Cumple ${event.turningYears} ${if (event.turningYears == 1) "año" else "años"}")
                        }
                    },
                    style = MaterialTheme.typography.bodyMedium
                )
                if (item.remindDaysBefore.isNotEmpty()) {
                    Spacer(modifier = Modifier.height(4.dp))
                    Text(
                        text = "Avisos: " + item.remindDaysBefore.sortedDescending().joinToString(" • ") {
                            if (it == 0) "Mismo día" else "${it}d antes"
                        },
                        style = MaterialTheme.typography.labelSmall,
                        color = ContigoColors.MutedCocoa
                    )
                }

                if (item.giftOrPlanIdea.isNotBlank()) {
                    Spacer(modifier = Modifier.height(8.dp))
                    Surface(
                        color = ContigoColors.WarmLinen,
                        shape = RoundedCornerShape(12.dp),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Text(
                            text = "Idea de regalo / plan: ${item.giftOrPlanIdea}",
                            style = MaterialTheme.typography.bodyMedium,
                            color = ContigoColors.EspressoInk,
                            modifier = Modifier.padding(10.dp)
                        )
                    }
                }

                Spacer(modifier = Modifier.height(10.dp))
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedButton(
                        onClick = {
                            val ics = IcsCalendarExporter.buildSpecialDateIcs(item, coupleNames)
                            IcsCalendarExporter.shareIcsFile(context, item.title, ics)
                        },
                        shape = RoundedCornerShape(12.dp)
                    ) {
                        Icon(Icons.Filled.Event, contentDescription = null, modifier = Modifier.size(16.dp))
                        Spacer(modifier = Modifier.width(4.dp))
                        Text("Google Calendar (.ics)")
                    }
                    TextButton(onClick = { editingIdeaTarget = item }) {
                        Icon(Icons.Filled.Edit, contentDescription = null, modifier = Modifier.size(16.dp))
                        Spacer(modifier = Modifier.width(4.dp))
                        Text("Idea", color = ContigoColors.Terracotta)
                    }
                }
            }
        }
    }

    if (showNewDateDialog) {
        NewSpecialDateDialog(
            onDismiss = { showNewDateDialog = false },
            onSave = { title, dateIso, cat, repeat, idea, reminders ->
                onAddSpecialDate(title, dateIso, cat, repeat, idea, reminders)
                showNewDateDialog = false
            }
        )
    }

    val targetIdea = editingIdeaTarget
    if (targetIdea != null) {
        var ideaText by remember(targetIdea.id) { mutableStateOf(targetIdea.giftOrPlanIdea) }
        AlertDialog(
            onDismissRequest = { editingIdeaTarget = null },
            title = { Text("Idea para ${targetIdea.title}", style = MaterialTheme.typography.headlineSmall) },
            text = {
                OutlinedTextField(
                    value = ideaText,
                    onValueChange = { ideaText = it },
                    label = { Text("Regalo, sorpresa o lugar especial") },
                    minLines = 3,
                    modifier = Modifier.fillMaxWidth()
                )
            },
            confirmButton = {
                Button(
                    onClick = {
                        onUpdateGiftIdea(targetIdea.id, ideaText)
                        editingIdeaTarget = null
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = ContigoColors.Terracotta)
                ) {
                    Text("Guardar")
                }
            },
            dismissButton = {
                TextButton(onClick = { editingIdeaTarget = null }) { Text("Cancelar") }
            }
        )
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun NewSpecialDateDialog(
    onDismiss: () -> Unit,
    onSave: (String, String, SpecialDateCategory, Boolean, String, List<Int>) -> Unit
) {
    var title by remember { mutableStateOf("") }
    var dateIso by remember { mutableStateOf(LocalDate.now().plusMonths(1).toString()) }
    var category by remember { mutableStateOf(SpecialDateCategory.CUMPLEANOS) }
    var repeatYearly by remember { mutableStateOf(true) }
    var giftIdea by remember { mutableStateOf("") }
    var selectedReminders by remember { mutableStateOf(setOf(30, 7, 1, 0)) }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Nueva fecha especial", style = MaterialTheme.typography.headlineSmall) },
        text = {
            Column(
                modifier = Modifier.verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                OutlinedTextField(
                    value = title,
                    onValueChange = { title = it },
                    label = { Text("Nombre (ej. Cumpleaños de mi esposo)") },
                    modifier = Modifier.fillMaxWidth()
                )
                DatePickerField(label = "Fecha", dateIso = dateIso, onDateSelected = { dateIso = it })
                FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    SpecialDateCategory.entries.forEach { cat ->
                        FilterChip(
                            selected = category == cat,
                            onClick = { category = cat },
                            label = { Text(cat.label) }
                        )
                    }
                }
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    FilterChip(
                        selected = repeatYearly,
                        onClick = { repeatYearly = true },
                        label = { Text("Cada año") }
                    )
                    FilterChip(
                        selected = !repeatYearly,
                        onClick = { repeatYearly = false },
                        label = { Text("Una sola vez") }
                    )
                }
                Text("Recordatorios antes de la fecha:", style = MaterialTheme.typography.labelLarge)
                FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    listOf(30 to "30 días", 7 to "7 días", 1 to "1 día", 0 to "El día").forEach { (days, label) ->
                        val active = days in selectedReminders
                        FilterChip(
                            selected = active,
                            onClick = {
                                selectedReminders = if (active) selectedReminders - days else selectedReminders + days
                            },
                            label = { Text(label) }
                        )
                    }
                }
                OutlinedTextField(
                    value = giftIdea,
                    onValueChange = { giftIdea = it },
                    label = { Text("Idea de regalo o sorpresa (opcional)") },
                    minLines = 2,
                    modifier = Modifier.fillMaxWidth()
                )
            }
        },
        confirmButton = {
            Button(
                onClick = {
                    onSave(title, dateIso, category, repeatYearly, giftIdea, selectedReminders.toList())
                },
                enabled = title.isNotBlank(),
                colors = ButtonDefaults.buttonColors(containerColor = ContigoColors.Terracotta)
            ) {
                Text("Guardar fecha")
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text("Cancelar") }
        }
    )
}
