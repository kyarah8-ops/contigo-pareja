package com.contigo.pareja.ui.screens

import androidx.compose.animation.AnimatedVisibility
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
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.DeleteOutline
import androidx.compose.material.icons.filled.ExpandLess
import androidx.compose.material.icons.filled.ExpandMore
import androidx.compose.material.icons.filled.Pause
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.RestartAlt
import androidx.compose.material.icons.filled.SelfImprovement
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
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
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import com.contigo.pareja.data.CuratedContent
import com.contigo.pareja.model.CommunicationMessage
import com.contigo.pareja.model.ContigoState
import com.contigo.pareja.model.MessageCategory
import com.contigo.pareja.model.MessageStatus
import com.contigo.pareja.ui.components.EditorialCard
import com.contigo.pareja.ui.components.EditorialSectionHeader
import com.contigo.pareja.ui.components.EmptyStateCard
import com.contigo.pareja.ui.components.StatusPill
import com.contigo.pareja.ui.theme.ContigoColors
import kotlinx.coroutines.delay

private enum class CommTab(val label: String) {
    MAILBOX("Buzón afectivo"),
    AGREEMENTS("Acuerdos"),
    GUIDES("Guías y Calma")
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun CommunicationScreen(
    state: ContigoState,
    onAddMessage: (MessageCategory, String, String, String) -> Unit,
    onUpdateMessage: (String, MessageStatus, String) -> Unit,
    onDeleteMessage: (String) -> Unit,
    onAddAgreement: (String, String) -> Unit,
    onToggleAgreement: (String) -> Unit,
    onDeleteAgreement: (String) -> Unit
) {
    var activeTab by remember { mutableStateOf(CommTab.MAILBOX) }
    var selectedCategoryFilter by remember { mutableStateOf<MessageCategory?>(null) }
    var showNewMessageDialog by remember { mutableStateOf(false) }
    var showNewAgreementDialog by remember { mutableStateOf(false) }
    var replyTargetMessage by remember { mutableStateOf<CommunicationMessage?>(null) }

    val visibleMessages = state.messages
        .filter { !it.deleted }
        .filter { selectedCategoryFilter == null || it.category == selectedCategoryFilter }

    val visibleAgreements = state.agreements.filter { !it.deleted }

    Column(modifier = Modifier.fillMaxSize()) {
        Column(modifier = Modifier.padding(horizontal = 18.dp, vertical = 14.dp)) {
            EditorialSectionHeader(
                title = "Comunicación consciente",
                subtitle = "Espacio seguro para hablar con amor y sin reproches"
            )
            Spacer(modifier = Modifier.height(12.dp))
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                CommTab.entries.forEach { tab ->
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
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(vertical = 9.dp, horizontal = 6.dp),
                            maxLines = 1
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
                CommTab.MAILBOX -> {
                    item {
                        Button(
                            onClick = { showNewMessageDialog = true },
                            shape = RoundedCornerShape(16.dp),
                            colors = ButtonDefaults.buttonColors(containerColor = ContigoColors.Terracotta),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Icon(Icons.Filled.Add, contentDescription = null)
                            Spacer(modifier = Modifier.width(6.dp))
                            Text("Escribir una nota o petición con calma")
                        }
                    }

                    item {
                        FlowRow(
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                            verticalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            FilterChip(
                                selected = selectedCategoryFilter == null,
                                onClick = { selectedCategoryFilter = null },
                                label = { Text("Todas") }
                            )
                            MessageCategory.entries.forEach { category ->
                                FilterChip(
                                    selected = selectedCategoryFilter == category,
                                    onClick = {
                                        selectedCategoryFilter =
                                            if (selectedCategoryFilter == category) null else category
                                    },
                                    label = { Text(category.label) }
                                )
                            }
                        }
                    }

                    if (visibleMessages.isEmpty()) {
                        item {
                            EmptyStateCard(
                                title = "Su buzón afectivo está esperando",
                                description = "Empiecen agradeciendo algo pequeño de hoy o haciendo una petición suave usando el formato Yo-Siento.",
                                actionLabel = "Escribir primera nota",
                                onAction = { showNewMessageDialog = true }
                            )
                        }
                    } else {
                        items(visibleMessages, key = { it.id }) { msg ->
                            val authorName = state.profile.nameFor(msg.authorRole)
                            val statusColors = when (msg.status) {
                                MessageStatus.PENDIENTE -> ContigoColors.WarmGoldSoft to ContigoColors.WarmGold
                                MessageStatus.LEIDO -> ContigoColors.BlushTint to ContigoColors.TerracottaDeep
                                MessageStatus.HABLADO -> ContigoColors.SageSoft to ContigoColors.SageLeaf
                            }

                            EditorialCard {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                        StatusPill(text = msg.category.label)
                                        StatusPill(
                                            text = msg.status.label,
                                            backgroundColor = statusColors.first,
                                            contentColor = statusColors.second
                                        )
                                    }
                                    IconButton(onClick = { onDeleteMessage(msg.id) }) {
                                        Icon(
                                            Icons.Filled.DeleteOutline,
                                            contentDescription = "Eliminar",
                                            tint = ContigoColors.MutedCocoa
                                        )
                                    }
                                }
                                Text(
                                    text = "De $authorName",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = ContigoColors.MutedCocoa
                                )
                                Spacer(modifier = Modifier.height(6.dp))
                                if (msg.observation.isNotBlank()) {
                                    Text(
                                        text = "Cuando: ${msg.observation}",
                                        style = MaterialTheme.typography.bodyMedium
                                    )
                                }
                                if (msg.feeling.isNotBlank()) {
                                    Text(
                                        text = "Me sentí: ${msg.feeling}",
                                        style = MaterialTheme.typography.bodyMedium
                                    )
                                }
                                Spacer(modifier = Modifier.height(4.dp))
                                Text(
                                    text = msg.requestOrNote,
                                    style = MaterialTheme.typography.bodyLarge,
                                    fontWeight = FontWeight.Medium
                                )
                                if (msg.partnerReply.isNotBlank()) {
                                    Spacer(modifier = Modifier.height(10.dp))
                                    Surface(
                                        color = ContigoColors.WarmLinen,
                                        shape = RoundedCornerShape(12.dp),
                                        modifier = Modifier.fillMaxWidth()
                                    ) {
                                        Text(
                                            text = "Respuesta: ${msg.partnerReply}",
                                            style = MaterialTheme.typography.bodyMedium,
                                            color = ContigoColors.EspressoInk,
                                            modifier = Modifier.padding(10.dp)
                                        )
                                    }
                                }
                                Spacer(modifier = Modifier.height(10.dp))
                                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                    OutlinedButton(
                                        onClick = { replyTargetMessage = msg },
                                        shape = RoundedCornerShape(12.dp)
                                    ) {
                                        Text("Responder")
                                    }
                                    if (msg.status != MessageStatus.HABLADO) {
                                        TextButton(
                                            onClick = {
                                                val next = if (msg.status == MessageStatus.PENDIENTE) {
                                                    MessageStatus.LEIDO
                                                } else {
                                                    MessageStatus.HABLADO
                                                }
                                                onUpdateMessage(msg.id, next, msg.partnerReply)
                                            }
                                        ) {
                                            Text(
                                                if (msg.status == MessageStatus.PENDIENTE) "Marcar leído ♥"
                                                else "Marcar conversado ✓",
                                                color = ContigoColors.SageLeaf
                                            )
                                        }
                                    }
                                }
                            }
                        }
                    }
                }

                CommTab.AGREEMENTS -> {
                    item {
                        Button(
                            onClick = { showNewAgreementDialog = true },
                            shape = RoundedCornerShape(16.dp),
                            colors = ButtonDefaults.buttonColors(containerColor = ContigoColors.Terracotta),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Icon(Icons.Filled.Add, contentDescription = null)
                            Spacer(modifier = Modifier.width(6.dp))
                            Text("Proponer nuevo acuerdo de pareja")
                        }
                    }

                    items(visibleAgreements, key = { it.id }) { agreement ->
                        EditorialCard(
                            containerColor = if (agreement.acceptedByPartner) ContigoColors.PureCard else ContigoColors.WarmLinen
                        ) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                StatusPill(
                                    text = if (agreement.acceptedByPartner) "Acordado por ambos ✓" else "Propuesta de ${state.profile.nameFor(agreement.proposedBy)}",
                                    backgroundColor = if (agreement.acceptedByPartner) ContigoColors.SageSoft else ContigoColors.WarmGoldSoft,
                                    contentColor = if (agreement.acceptedByPartner) ContigoColors.SageLeaf else ContigoColors.WarmGold
                                )
                                IconButton(onClick = { onDeleteAgreement(agreement.id) }) {
                                    Icon(Icons.Filled.DeleteOutline, contentDescription = "Eliminar", tint = ContigoColors.MutedCocoa)
                                }
                            }
                            Text(text = agreement.title, style = MaterialTheme.typography.titleLarge)
                            if (agreement.detail.isNotBlank()) {
                                Spacer(modifier = Modifier.height(6.dp))
                                Text(text = agreement.detail, style = MaterialTheme.typography.bodyMedium)
                            }
                            Spacer(modifier = Modifier.height(10.dp))
                            OutlinedButton(
                                onClick = { onToggleAgreement(agreement.id) },
                                shape = RoundedCornerShape(12.dp)
                            ) {
                                Icon(Icons.Filled.CheckCircle, contentDescription = null, modifier = Modifier.size(18.dp))
                                Spacer(modifier = Modifier.width(6.dp))
                                Text(
                                    if (agreement.acceptedByPartner) "Acuerdo activo" else "Aceptar juntos"
                                )
                            }
                        }
                    }
                }

                CommTab.GUIDES -> {
                    item { CalmPauseTimerCard() }
                    items(CuratedContent.communicationGuides, key = { it.id }) { guide ->
                        var expanded by remember { mutableStateOf(false) }
                        EditorialCard(
                            modifier = Modifier.clickable { expanded = !expanded }
                        ) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(guide.title, style = MaterialTheme.typography.titleLarge)
                                    Text(guide.subtitle, style = MaterialTheme.typography.bodySmall)
                                }
                                Icon(
                                    imageVector = if (expanded) Icons.Filled.ExpandLess else Icons.Filled.ExpandMore,
                                    contentDescription = null,
                                    tint = ContigoColors.Terracotta
                                )
                            }
                            AnimatedVisibility(visible = expanded) {
                                Column(modifier = Modifier.padding(top = 12.dp)) {
                                    HorizontalDivider(color = ContigoColors.WarmBorder)
                                    Spacer(modifier = Modifier.height(10.dp))
                                    guide.steps.forEach { step ->
                                        Text(
                                            text = "• $step",
                                            style = MaterialTheme.typography.bodyMedium,
                                            color = ContigoColors.EspressoInk,
                                            modifier = Modifier.padding(vertical = 3.dp)
                                        )
                                    }
                                    Spacer(modifier = Modifier.height(8.dp))
                                    Surface(
                                        color = ContigoColors.BlushTint,
                                        shape = RoundedCornerShape(14.dp),
                                        modifier = Modifier.fillMaxWidth()
                                    ) {
                                        Text(
                                            text = "Frase sugerida: “${guide.examplePhrase}”",
                                            style = MaterialTheme.typography.bodyMedium,
                                            color = ContigoColors.TerracottaDeep,
                                            modifier = Modifier.padding(12.dp)
                                        )
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }
    }

    if (showNewMessageDialog) {
        NewMessageDialog(
            onDismiss = { showNewMessageDialog = false },
            onSave = { cat, obs, feel, req ->
                onAddMessage(cat, obs, feel, req)
                showNewMessageDialog = false
            }
        )
    }

    if (showNewAgreementDialog) {
        NewAgreementDialog(
            onDismiss = { showNewAgreementDialog = false },
            onSave = { title, detail ->
                onAddAgreement(title, detail)
                showNewAgreementDialog = false
            }
        )
    }

    val target = replyTargetMessage
    if (target != null) {
        ReplyMessageDialog(
            message = target,
            onDismiss = { replyTargetMessage = null },
            onSave = { status, reply ->
                onUpdateMessage(target.id, status, reply)
                replyTargetMessage = null
            }
        )
    }
}

@Composable
private fun CalmPauseTimerCard() {
    var selectedMinutes by remember { mutableIntStateOf(15) }
    var remainingSeconds by remember { mutableIntStateOf(15 * 60) }
    var running by remember { mutableStateOf(false) }

    LaunchedEffect(running, remainingSeconds) {
        if (running && remainingSeconds > 0) {
            delay(1000L)
            remainingSeconds -= 1
            if (remainingSeconds == 0) {
                running = false
            }
        }
    }

    val mins = remainingSeconds / 60
    val secs = remainingSeconds % 60
    val formatted = "%02d:%02d".format(mins, secs)

    EditorialCard(containerColor = ContigoColors.SageSoft, borderColor = ContigoColors.SageLeaf.copy(alpha = 0.35f)) {
        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            Icon(Icons.Filled.SelfImprovement, contentDescription = null, tint = ContigoColors.SageLeaf)
            Text("Temporizador Pausa de Calma", style = MaterialTheme.typography.titleLarge)
        }
        Spacer(modifier = Modifier.height(4.dp))
        Text(
            "Si una conversación sube de tono, tómense unos minutos para respirar y volver con cariño.",
            style = MaterialTheme.typography.bodySmall
        )
        Spacer(modifier = Modifier.height(10.dp))
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(
                text = formatted,
                style = MaterialTheme.typography.displaySmall,
                color = ContigoColors.SageLeaf
            )
            Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                listOf(5, 15, 20).forEach { m ->
                    FilterChip(
                        selected = selectedMinutes == m,
                        onClick = {
                            running = false
                            selectedMinutes = m
                            remainingSeconds = m * 60
                        },
                        label = { Text("${m}m") }
                    )
                }
            }
        }
        Spacer(modifier = Modifier.height(8.dp))
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            Button(
                onClick = { running = !running },
                colors = ButtonDefaults.buttonColors(containerColor = ContigoColors.SageLeaf),
                shape = RoundedCornerShape(14.dp)
            ) {
                Icon(
                    if (running) Icons.Filled.Pause else Icons.Filled.PlayArrow,
                    contentDescription = null
                )
                Spacer(modifier = Modifier.width(4.dp))
                Text(if (running) "Pausar" else "Iniciar pausa")
            }
            OutlinedButton(
                onClick = {
                    running = false
                    remainingSeconds = selectedMinutes * 60
                },
                shape = RoundedCornerShape(14.dp)
            ) {
                Icon(Icons.Filled.RestartAlt, contentDescription = null)
                Spacer(modifier = Modifier.width(4.dp))
                Text("Reiniciar")
            }
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun NewMessageDialog(
    onDismiss: () -> Unit,
    onSave: (MessageCategory, String, String, String) -> Unit
) {
    var category by remember { mutableStateOf(MessageCategory.APRECIO) }
    var observation by remember { mutableStateOf("") }
    var feeling by remember { mutableStateOf("") }
    var requestNote by remember { mutableStateOf("") }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Nueva nota afectiva", style = MaterialTheme.typography.headlineSmall) },
        text = {
            Column(
                modifier = Modifier.verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    MessageCategory.entries.forEach { cat ->
                        FilterChip(
                            selected = category == cat,
                            onClick = { category = cat },
                            label = { Text(cat.label) }
                        )
                    }
                }
                if (category == MessageCategory.PETICION || category == MessageCategory.CONVERSACION) {
                    OutlinedTextField(
                        value = observation,
                        onValueChange = { observation = it },
                        label = { Text("Cuando ocurrió... (hecho sin juicio)") },
                        modifier = Modifier.fillMaxWidth()
                    )
                    OutlinedTextField(
                        value = feeling,
                        onValueChange = { feeling = it },
                        label = { Text("Yo me sentí...") },
                        modifier = Modifier.fillMaxWidth()
                    )
                }
                OutlinedTextField(
                    value = requestNote,
                    onValueChange = { requestNote = it },
                    label = { Text(category.hint) },
                    minLines = 3,
                    modifier = Modifier.fillMaxWidth()
                )
            }
        },
        confirmButton = {
            Button(
                onClick = { onSave(category, observation, feeling, requestNote) },
                enabled = requestNote.isNotBlank(),
                colors = ButtonDefaults.buttonColors(containerColor = ContigoColors.Terracotta)
            ) {
                Text("Guardar en buzón")
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text("Cancelar") }
        }
    )
}

@Composable
private fun NewAgreementDialog(
    onDismiss: () -> Unit,
    onSave: (String, String) -> Unit
) {
    var title by remember { mutableStateOf("") }
    var detail by remember { mutableStateOf("") }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Nuevo acuerdo de pareja", style = MaterialTheme.typography.headlineSmall) },
        text = {
            Column(
                modifier = Modifier.verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                OutlinedTextField(
                    value = title,
                    onValueChange = { title = it },
                    label = { Text("Título del acuerdo") },
                    placeholder = { Text("Ej. Desayunar juntos los sábados") },
                    modifier = Modifier.fillMaxWidth()
                )
                OutlinedTextField(
                    value = detail,
                    onValueChange = { detail = it },
                    label = { Text("Cómo lo cuidaremos (opcional)") },
                    minLines = 2,
                    modifier = Modifier.fillMaxWidth()
                )
            }
        },
        confirmButton = {
            Button(
                onClick = { onSave(title, detail) },
                enabled = title.isNotBlank(),
                colors = ButtonDefaults.buttonColors(containerColor = ContigoColors.Terracotta)
            ) {
                Text("Proponer acuerdo")
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text("Cancelar") }
        }
    )
}

@Composable
private fun ReplyMessageDialog(
    message: CommunicationMessage,
    onDismiss: () -> Unit,
    onSave: (MessageStatus, String) -> Unit
) {
    var reply by remember { mutableStateOf(message.partnerReply) }
    var status by remember { mutableStateOf(MessageStatus.HABLADO) }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Responder con cariño", style = MaterialTheme.typography.headlineSmall) },
        text = {
            Column(
                modifier = Modifier.verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Text("“${message.requestOrNote}”", style = MaterialTheme.typography.bodyMedium)
                OutlinedTextField(
                    value = reply,
                    onValueChange = { reply = it },
                    label = { Text("Tu respuesta") },
                    minLines = 2,
                    modifier = Modifier.fillMaxWidth()
                )
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    FilterChip(
                        selected = status == MessageStatus.LEIDO,
                        onClick = { status = MessageStatus.LEIDO },
                        label = { Text("Leído") }
                    )
                    FilterChip(
                        selected = status == MessageStatus.HABLADO,
                        onClick = { status = MessageStatus.HABLADO },
                        label = { Text("Conversado") }
                    )
                }
            }
        },
        confirmButton = {
            Button(
                onClick = { onSave(status, reply) },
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
