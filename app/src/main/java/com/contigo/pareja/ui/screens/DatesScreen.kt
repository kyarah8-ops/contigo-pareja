package com.contigo.pareja.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.clickable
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
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.AutoAwesome
import androidx.compose.material.icons.filled.CalendarMonth
import androidx.compose.material.icons.filled.Casino
import androidx.compose.material.icons.filled.DeleteOutline
import androidx.compose.material.icons.filled.Event
import androidx.compose.material.icons.filled.Favorite
import androidx.compose.material.icons.filled.Star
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
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import com.contigo.pareja.domain.IcsCalendarExporter
import com.contigo.pareja.model.ContigoState
import com.contigo.pareja.model.DateBudget
import com.contigo.pareja.model.DateEnergy
import com.contigo.pareja.model.DatePlace
import com.contigo.pareja.model.DatePlanItem
import com.contigo.pareja.model.DatePlanStatus
import com.contigo.pareja.ui.components.DatePickerField
import com.contigo.pareja.ui.components.EditorialCard
import com.contigo.pareja.ui.components.EditorialSectionHeader
import com.contigo.pareja.ui.components.EmptyStateCard
import com.contigo.pareja.ui.components.GradientHeroCard
import com.contigo.pareja.ui.components.LoveTankHeartsRow
import com.contigo.pareja.ui.components.StatusPill
import com.contigo.pareja.ui.components.formatSpanishDate
import com.contigo.pareja.ui.theme.ContigoColors
import java.time.LocalDate
import kotlin.random.Random

private enum class DatesTab(val label: String) {
    ROULETTE("Ruleta de citas"),
    PLANS("Planeadas y Deseos"),
    MEMORIES("Recuerdos")
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun DatesScreen(
    state: ContigoState,
    onAddDatePlan: (
        title: String,
        description: String,
        budget: DateBudget,
        place: DatePlace,
        energy: DateEnergy,
        status: DatePlanStatus,
        dateIso: String,
        time: String
    ) -> Unit,
    onScheduleDatePlan: (id: String, dateIso: String, time: String) -> Unit,
    onUpvoteDatePlan: (id: String) -> Unit,
    onConvertDateToMemory: (id: String, note: String, rating: Int) -> Unit,
    onDeleteDatePlan: (id: String) -> Unit
) {
    val context = LocalContext.current
    val coupleNames = "${state.profile.partnerAName} & ${state.profile.partnerBName}"

    var activeTab by remember { mutableStateOf(DatesTab.ROULETTE) }
    var filterPlace by remember { mutableStateOf<DatePlace?>(null) }
    var filterBudget by remember { mutableStateOf<DateBudget?>(null) }
    var filterEnergy by remember { mutableStateOf<DateEnergy?>(null) }
    var pickedIdea by remember { mutableStateOf<DatePlanItem?>(null) }

    var showNewDateDialog by remember { mutableStateOf(false) }
    var scheduleTarget by remember { mutableStateOf<DatePlanItem?>(null) }
    var memoryTarget by remember { mutableStateOf<DatePlanItem?>(null) }

    val activePlans = state.datePlans.filter { !it.deleted }
    val wishlistAndIdeas = activePlans.filter { it.status == DatePlanStatus.DESEO }
    val scheduledDates = activePlans.filter { it.status == DatePlanStatus.PLANEADA }
    val memories = activePlans.filter { it.status == DatePlanStatus.RECUERDO }

    val matchingIdeas = remember(wishlistAndIdeas, filterPlace, filterBudget, filterEnergy) {
        wishlistAndIdeas.filter { item ->
            (filterPlace == null || item.place == filterPlace) &&
                (filterBudget == null || item.budget == filterBudget) &&
                (filterEnergy == null || item.energy == filterEnergy)
        }
    }

    Column(modifier = Modifier.fillMaxSize()) {
        Column(modifier = Modifier.padding(horizontal = 18.dp, vertical = 14.dp)) {
            EditorialSectionHeader(
                title = "Citas y recuerdos",
                subtitle = "Planear momentos especiales sin complicarse"
            )
            Spacer(modifier = Modifier.height(12.dp))
            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                DatesTab.entries.forEach { tab ->
                    val selected = activeTab == tab
                    Surface(
                        shape = CircleShape,
                        color = if (selected) ContigoColors.Terracotta else ContigoColors.WarmLinen,
                        border = BorderStroke(1.dp, if (selected) ContigoColors.Terracotta else ContigoColors.WarmBorder),
                        modifier = Modifier
                            .weight(1f)
                            .clickable { activeTab = tab }
                    ) {
                        Text(
                            text = tab.label,
                            style = MaterialTheme.typography.labelLarge,
                            color = if (selected) Color.White else ContigoColors.EspressoInk,
                            textAlign = TextAlign.Center,
                            overflow = TextOverflow.Ellipsis,
                            maxLines = 1,
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(vertical = 8.dp, horizontal = 4.dp)
                        )
                    }
                }
            }
        }

        LazyColumn(
            modifier = Modifier.fillMaxSize(),
            contentPadding = PaddingValues(start = 18.dp, end = 18.dp, bottom = 24.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            when (activeTab) {
                DatesTab.ROULETTE -> {
                    item {
                        EditorialCard {
                            Text("Elige cómo quieren su cita", style = MaterialTheme.typography.titleLarge)
                            Spacer(modifier = Modifier.height(10.dp))
                            Text("Lugar", style = MaterialTheme.typography.labelLarge)
                            FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                DatePlace.entries.forEach { place ->
                                    FilterChip(
                                        selected = filterPlace == place,
                                        onClick = { filterPlace = if (filterPlace == place) null else place },
                                        label = { Text(place.label) }
                                    )
                                }
                            }
                            Spacer(modifier = Modifier.height(6.dp))
                            Text("Presupuesto", style = MaterialTheme.typography.labelLarge)
                            FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                DateBudget.entries.forEach { budget ->
                                    FilterChip(
                                        selected = filterBudget == budget,
                                        onClick = { filterBudget = if (filterBudget == budget) null else budget },
                                        label = { Text("${budget.label} (${budget.symbol})") }
                                    )
                                }
                            }
                            Spacer(modifier = Modifier.height(6.dp))
                            Text("Ambiente", style = MaterialTheme.typography.labelLarge)
                            FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                DateEnergy.entries.forEach { energy ->
                                    FilterChip(
                                        selected = filterEnergy == energy,
                                        onClick = { filterEnergy = if (filterEnergy == energy) null else energy },
                                        label = { Text(energy.label) }
                                    )
                                }
                            }
                            Spacer(modifier = Modifier.height(14.dp))
                            Button(
                                onClick = {
                                    val pool = if (matchingIdeas.isNotEmpty()) matchingIdeas else wishlistAndIdeas
                                    pickedIdea = if (pool.isEmpty()) null else pool[Random.nextInt(pool.size)]
                                },
                                shape = RoundedCornerShape(16.dp),
                                colors = ButtonDefaults.buttonColors(containerColor = ContigoColors.Terracotta),
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height(50.dp)
                            ) {
                                Icon(Icons.Filled.Casino, contentDescription = null)
                                Spacer(modifier = Modifier.width(8.dp))
                                Text("Sorpréndenos con una cita (${matchingIdeas.size})")
                            }
                        }
                    }

                    val chosen = pickedIdea
                    if (chosen != null) {
                        item {
                            GradientHeroCard {
                                StatusPill(
                                    text = "${chosen.place.label} • ${chosen.budget.symbol} • ${chosen.energy.label}",
                                    backgroundColor = Color.White.copy(alpha = 0.22f),
                                    contentColor = Color.White
                                )
                                Spacer(modifier = Modifier.height(10.dp))
                                Text(
                                    text = chosen.title,
                                    style = MaterialTheme.typography.headlineMedium,
                                    color = Color.White
                                )
                                if (chosen.description.isNotBlank()) {
                                    Spacer(modifier = Modifier.height(6.dp))
                                    Text(
                                        text = chosen.description,
                                        style = MaterialTheme.typography.bodyMedium,
                                        color = Color.White.copy(alpha = 0.92f)
                                    )
                                }
                                Spacer(modifier = Modifier.height(14.dp))
                                Button(
                                    onClick = { scheduleTarget = chosen },
                                    colors = ButtonDefaults.buttonColors(
                                        containerColor = Color.White,
                                        contentColor = ContigoColors.TerracottaDeep
                                    ),
                                    shape = RoundedCornerShape(14.dp),
                                    modifier = Modifier.fillMaxWidth()
                                ) {
                                    Icon(Icons.Filled.CalendarMonth, contentDescription = null)
                                    Spacer(modifier = Modifier.width(6.dp))
                                    Text("Agendar esta cita", fontWeight = FontWeight.Bold)
                                }
                            }
                        }
                    }
                }

                DatesTab.PLANS -> {
                    item {
                        Button(
                            onClick = { showNewDateDialog = true },
                            shape = RoundedCornerShape(16.dp),
                            colors = ButtonDefaults.buttonColors(containerColor = ContigoColors.Terracotta),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Icon(Icons.Filled.Add, contentDescription = null)
                            Spacer(modifier = Modifier.width(6.dp))
                            Text("Agregar nueva idea o cita")
                        }
                    }

                    if (scheduledDates.isNotEmpty()) {
                        item {
                            EditorialSectionHeader(
                                title = "Citas agendadas",
                                subtitle = "Expórtenlas a su calendario con un toque"
                            )
                        }
                        items(scheduledDates, key = { it.id }) { plan ->
                            EditorialCard(containerColor = ContigoColors.BlushTint) {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    StatusPill(
                                        text = if (plan.scheduledDateIso.isNotBlank()) {
                                            "${formatSpanishDate(plan.scheduledDateIso)} ${plan.scheduledTime}".trim()
                                        } else "Por confirmar fecha"
                                    )
                                    IconButton(onClick = { onDeleteDatePlan(plan.id) }) {
                                        Icon(Icons.Filled.DeleteOutline, contentDescription = "Eliminar", tint = ContigoColors.MutedCocoa)
                                    }
                                }
                                Text(plan.title, style = MaterialTheme.typography.titleLarge)
                                if (plan.description.isNotBlank()) {
                                    Spacer(modifier = Modifier.height(4.dp))
                                    Text(plan.description, style = MaterialTheme.typography.bodyMedium)
                                }
                                Spacer(modifier = Modifier.height(10.dp))
                                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                    OutlinedButton(
                                        onClick = {
                                            val ics = IcsCalendarExporter.buildDatePlanIcs(plan, coupleNames)
                                            IcsCalendarExporter.shareIcsFile(context, plan.title, ics)
                                        },
                                        shape = RoundedCornerShape(12.dp)
                                    ) {
                                        Icon(Icons.Filled.Event, contentDescription = null, modifier = Modifier.size(16.dp))
                                        Spacer(modifier = Modifier.width(4.dp))
                                        Text("Calendario")
                                    }
                                    Button(
                                        onClick = { memoryTarget = plan },
                                        shape = RoundedCornerShape(12.dp),
                                        colors = ButtonDefaults.buttonColors(containerColor = ContigoColors.Terracotta)
                                    ) {
                                        Icon(Icons.Filled.AutoAwesome, contentDescription = null, modifier = Modifier.size(16.dp))
                                        Spacer(modifier = Modifier.width(4.dp))
                                        Text("Ya la vivimos ✨")
                                    }
                                }
                            }
                        }
                    }

                    item {
                        EditorialSectionHeader(
                            title = "Lista de deseos de pareja",
                            subtitle = "Voten sus favoritas y agéndenlas cuando quieran"
                        )
                    }

                    items(wishlistAndIdeas.sortedByDescending { it.votesCount }, key = { it.id }) { idea ->
                        EditorialCard {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                StatusPill(text = "${idea.place.label} • ${idea.budget.symbol}")
                                Row(verticalAlignment = Alignment.CenterVertically) {
                                    TextButton(onClick = { onUpvoteDatePlan(idea.id) }) {
                                        Icon(
                                            Icons.Filled.Favorite,
                                            contentDescription = "Votar",
                                            tint = ContigoColors.Terracotta,
                                            modifier = Modifier.size(18.dp)
                                        )
                                        Spacer(modifier = Modifier.width(4.dp))
                                        Text("${idea.votesCount}", color = ContigoColors.Terracotta)
                                    }
                                    IconButton(onClick = { onDeleteDatePlan(idea.id) }) {
                                        Icon(Icons.Filled.DeleteOutline, contentDescription = "Eliminar", tint = ContigoColors.MutedCocoa)
                                    }
                                }
                            }
                            Text(idea.title, style = MaterialTheme.typography.titleLarge)
                            if (idea.description.isNotBlank()) {
                                Spacer(modifier = Modifier.height(4.dp))
                                Text(idea.description, style = MaterialTheme.typography.bodyMedium)
                            }
                            Spacer(modifier = Modifier.height(10.dp))
                            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                OutlinedButton(
                                    onClick = { scheduleTarget = idea },
                                    shape = RoundedCornerShape(12.dp)
                                ) {
                                    Text("Agendar")
                                }
                                TextButton(onClick = { memoryTarget = idea }) {
                                    Text("Marcar como recuerdo", color = ContigoColors.SageLeaf)
                                }
                            }
                        }
                    }
                }

                DatesTab.MEMORIES -> {
                    if (memories.isEmpty()) {
                        item {
                            EmptyStateCard(
                                title = "Su álbum de recuerdos está listo",
                                description = "Cuando terminen una cita planeada, tóquenle en “Ya la vivimos” para guardar qué fue lo mejor.",
                                actionLabel = "Ver citas planeadas",
                                onAction = { activeTab = DatesTab.PLANS }
                            )
                        }
                    } else {
                        items(memories, key = { it.id }) { mem ->
                            EditorialCard(containerColor = ContigoColors.WarmLinen) {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    StatusPill(
                                        text = if (mem.scheduledDateIso.isNotBlank()) formatSpanishDate(mem.scheduledDateIso)
                                        else "Recuerdo guardado",
                                        backgroundColor = ContigoColors.SageSoft,
                                        contentColor = ContigoColors.SageLeaf
                                    )
                                    LoveTankHeartsRow(level = mem.rating, sizeDp = 18)
                                }
                                Spacer(modifier = Modifier.height(8.dp))
                                Text(mem.title, style = MaterialTheme.typography.titleLarge)
                                if (mem.memoryNote.isNotBlank()) {
                                    Spacer(modifier = Modifier.height(6.dp))
                                    Text("“${mem.memoryNote}”", style = MaterialTheme.typography.bodyLarge)
                                }
                            }
                        }
                    }
                }
            }
        }
    }

    if (showNewDateDialog) {
        NewDateDialog(
            onDismiss = { showNewDateDialog = false },
            onSave = { title, desc, budget, place, energy, scheduled, dateIso, time ->
                onAddDatePlan(
                    title,
                    desc,
                    budget,
                    place,
                    energy,
                    if (scheduled) DatePlanStatus.PLANEADA else DatePlanStatus.DESEO,
                    dateIso,
                    time
                )
                showNewDateDialog = false
                activeTab = DatesTab.PLANS
            }
        )
    }

    val targetToSchedule = scheduleTarget
    if (targetToSchedule != null) {
        ScheduleDateDialog(
            plan = targetToSchedule,
            onDismiss = { scheduleTarget = null },
            onConfirm = { dateIso, time ->
                onScheduleDatePlan(targetToSchedule.id, dateIso, time)
                scheduleTarget = null
                activeTab = DatesTab.PLANS
            }
        )
    }

    val targetToMemory = memoryTarget
    if (targetToMemory != null) {
        ConvertMemoryDialog(
            plan = targetToMemory,
            onDismiss = { memoryTarget = null },
            onConfirm = { note, rating ->
                onConvertDateToMemory(targetToMemory.id, note, rating)
                memoryTarget = null
                activeTab = DatesTab.MEMORIES
            }
        )
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun NewDateDialog(
    onDismiss: () -> Unit,
    onSave: (String, String, DateBudget, DatePlace, DateEnergy, Boolean, String, String) -> Unit
) {
    var title by remember { mutableStateOf("") }
    var description by remember { mutableStateOf("") }
    var budget by remember { mutableStateOf(DateBudget.ECONOMICA) }
    var place by remember { mutableStateOf(DatePlace.EN_CASA) }
    var energy by remember { mutableStateOf(DateEnergy.ROMANTICA) }
    var scheduleNow by remember { mutableStateOf(false) }
    var dateIso by remember { mutableStateOf(LocalDate.now().plusDays(2).toString()) }
    var timeText by remember { mutableStateOf("20:00") }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Nueva idea de cita", style = MaterialTheme.typography.headlineSmall) },
        text = {
            Column(
                modifier = Modifier.verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                OutlinedTextField(
                    value = title,
                    onValueChange = { title = it },
                    label = { Text("Nombre del plan") },
                    modifier = Modifier.fillMaxWidth()
                )
                OutlinedTextField(
                    value = description,
                    onValueChange = { description = it },
                    label = { Text("Detalles (opcional)") },
                    modifier = Modifier.fillMaxWidth()
                )
                FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    DatePlace.entries.forEach { p ->
                        FilterChip(selected = place == p, onClick = { place = p }, label = { Text(p.label) })
                    }
                }
                FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    DateBudget.entries.forEach { b ->
                        FilterChip(selected = budget == b, onClick = { budget = b }, label = { Text(b.label) })
                    }
                }
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    FilterChip(
                        selected = !scheduleNow,
                        onClick = { scheduleNow = false },
                        label = { Text("Guardar en deseos") }
                    )
                    FilterChip(
                        selected = scheduleNow,
                        onClick = { scheduleNow = true },
                        label = { Text("Agendar fecha") }
                    )
                }
                if (scheduleNow) {
                    DatePickerField(label = "Fecha", dateIso = dateIso, onDateSelected = { dateIso = it })
                    OutlinedTextField(
                        value = timeText,
                        onValueChange = { timeText = it },
                        label = { Text("Hora (ej. 20:00)") },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth()
                    )
                }
            }
        },
        confirmButton = {
            Button(
                onClick = { onSave(title, description, budget, place, energy, scheduleNow, dateIso, timeText) },
                enabled = title.isNotBlank(),
                colors = ButtonDefaults.buttonColors(containerColor = ContigoColors.Terracotta)
            ) {
                Text("Guardar")
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text("Cancelar") }
        }
    )
}

@Composable
private fun ScheduleDateDialog(
    plan: DatePlanItem,
    onDismiss: () -> Unit,
    onConfirm: (String, String) -> Unit
) {
    var dateIso by remember {
        mutableStateOf(plan.scheduledDateIso.ifBlank { LocalDate.now().plusDays(2).toString() })
    }
    var time by remember { mutableStateOf(plan.scheduledTime.ifBlank { "19:30" }) }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Agendar: ${plan.title}", style = MaterialTheme.typography.headlineSmall) },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                DatePickerField(label = "Fecha de la cita", dateIso = dateIso, onDateSelected = { dateIso = it })
                OutlinedTextField(
                    value = time,
                    onValueChange = { time = it },
                    label = { Text("Hora (formato 24h, ej. 19:30)") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
            }
        },
        confirmButton = {
            Button(
                onClick = { onConfirm(dateIso, time) },
                colors = ButtonDefaults.buttonColors(containerColor = ContigoColors.Terracotta)
            ) {
                Text("Confirmar cita")
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text("Cancelar") }
        }
    )
}

@Composable
private fun ConvertMemoryDialog(
    plan: DatePlanItem,
    onDismiss: () -> Unit,
    onConfirm: (String, Int) -> Unit
) {
    var note by remember { mutableStateOf("") }
    var rating by remember { mutableIntStateOf(5) }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Guardar en recuerdos ✨", style = MaterialTheme.typography.headlineSmall) },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Text("¿Cómo estuvo “${plan.title}”?", style = MaterialTheme.typography.bodyMedium)
                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    Icon(Icons.Filled.Star, contentDescription = null, tint = ContigoColors.WarmGold)
                    LoveTankHeartsRow(level = rating, onSelect = { rating = it }, sizeDp = 30)
                }
                OutlinedTextField(
                    value = note,
                    onValueChange = { note = it },
                    label = { Text("Qué fue lo que más les gustó") },
                    minLines = 3,
                    modifier = Modifier.fillMaxWidth()
                )
            }
        },
        confirmButton = {
            Button(
                onClick = { onConfirm(note, rating) },
                colors = ButtonDefaults.buttonColors(containerColor = ContigoColors.Terracotta)
            ) {
                Text("Guardar recuerdo")
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text("Cancelar") }
        }
    )
}
