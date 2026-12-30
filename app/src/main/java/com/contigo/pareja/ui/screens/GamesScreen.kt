package com.contigo.pareja.ui.screens

import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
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
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Casino
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.Favorite
import androidx.compose.material.icons.filled.Shuffle
import androidx.compose.material.icons.outlined.FavoriteBorder
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.FilterChip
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
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.drawscope.rotate
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import kotlin.math.cos
import kotlin.math.sin
import androidx.compose.ui.unit.dp
import com.contigo.pareja.data.CuratedContent
import com.contigo.pareja.model.ContigoState
import com.contigo.pareja.model.GameCardCategory
import com.contigo.pareja.model.PartnerRole
import com.contigo.pareja.model.TruthOrDareIntensity
import com.contigo.pareja.model.TruthOrDareType
import com.contigo.pareja.ui.components.EditorialCard
import com.contigo.pareja.ui.components.EditorialSectionHeader
import com.contigo.pareja.ui.components.GradientHeroCard
import com.contigo.pareja.ui.components.StatusPill
import com.contigo.pareja.ui.theme.ContigoColors
import kotlin.random.Random

private enum class GameModeTab(val label: String) {
    CARDS("Cartas"),
    QUIZ("Quiz"),
    TRUTH_OR_DARE("Verdad/Reto"),
    WHEEL("Ruleta")
}

@Composable
fun GamesScreen(
    state: ContigoState,
    onToggleCardFavorite: (String) -> Unit,
    onSaveCardNote: (String, String) -> Unit,
    onAddCustomCard: (GameCardCategory, String) -> Unit,
    onCompleteTruthOrDare: (String) -> Unit,
    onAddCustomTruthOrDare: (TruthOrDareType, TruthOrDareIntensity, String) -> Unit,
    onAnswerQuiz: (String, Int) -> Unit,
    onAddCustomQuiz: (String, List<String>) -> Unit
) {
    var activeTab by remember { mutableStateOf(GameModeTab.CARDS) }

    Column(modifier = Modifier.fillMaxSize()) {
        Column(modifier = Modifier.padding(horizontal = 18.dp, vertical = 14.dp)) {
            EditorialSectionHeader(
                title = "Juegos en pareja",
                subtitle = "Rían, conózcanse más y salgan de la rutina"
            )
            Spacer(modifier = Modifier.height(12.dp))
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                GameModeTab.entries.forEach { tab ->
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
            item {
                when (activeTab) {
                    GameModeTab.CARDS -> DeepCardsSection(
                        state = state,
                        onToggleFavorite = onToggleCardFavorite,
                        onSaveNote = onSaveCardNote,
                        onAddCustomCard = onAddCustomCard
                    )
                    GameModeTab.QUIZ -> CoupleQuizSection(
                        state = state,
                        onAnswerQuiz = onAnswerQuiz,
                        onAddCustomQuiz = onAddCustomQuiz
                    )
                    GameModeTab.TRUTH_OR_DARE -> TruthOrDareSection(
                        state = state,
                        onComplete = onCompleteTruthOrDare,
                        onAddCustom = onAddCustomTruthOrDare
                    )
                    GameModeTab.WHEEL -> SpinWheelSection()
                }
            }
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun DeepCardsSection(
    state: ContigoState,
    onToggleFavorite: (String) -> Unit,
    onSaveNote: (String, String) -> Unit,
    onAddCustomCard: (GameCardCategory, String) -> Unit
) {
    var selectedCategory by remember { mutableStateOf<GameCardCategory?>(null) }
    var cardIndex by remember { mutableIntStateOf(0) }
    var showAddCardDialog by remember { mutableStateOf(false) }
    var showNoteDialog by remember { mutableStateOf(false) }

    val deck = remember(state.gameCards, selectedCategory) {
        state.gameCards.filter { !it.deleted && (selectedCategory == null || it.category == selectedCategory) }
    }
    val safeIndex = if (deck.isEmpty()) 0 else cardIndex % deck.size
    val currentCard = deck.getOrNull(safeIndex)

    Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
        FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
            FilterChip(
                selected = selectedCategory == null,
                onClick = {
                    selectedCategory = null
                    cardIndex = 0
                },
                label = { Text("Todas (${state.gameCards.count { !it.deleted }})") }
            )
            GameCardCategory.entries.forEach { cat ->
                FilterChip(
                    selected = selectedCategory == cat,
                    onClick = {
                        selectedCategory = if (selectedCategory == cat) null else cat
                        cardIndex = 0
                    },
                    label = { Text(cat.label) }
                )
            }
        }

        if (currentCard != null) {
            AnimatedContent(
                targetState = currentCard,
                contentKey = { it.id },
                label = "card_flip"
            ) { card ->
                GradientHeroCard {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        StatusPill(
                            text = "${card.category.label} • ${safeIndex + 1}/${deck.size}",
                            backgroundColor = Color.White.copy(alpha = 0.22f),
                            contentColor = Color.White
                        )
                        IconButton(onClick = { onToggleFavorite(card.id) }) {
                            Icon(
                                imageVector = if (card.favorite) Icons.Filled.Favorite else Icons.Outlined.FavoriteBorder,
                                contentDescription = "Favorita",
                                tint = Color.White
                            )
                        }
                    }
                    Spacer(modifier = Modifier.height(16.dp))
                    Text(
                        text = card.question,
                        style = MaterialTheme.typography.headlineMedium,
                        color = Color.White
                    )
                    if (card.savedNote.isNotBlank()) {
                        Spacer(modifier = Modifier.height(14.dp))
                        Surface(
                            color = Color.White.copy(alpha = 0.18f),
                            shape = RoundedCornerShape(14.dp),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Text(
                                text = "Nota guardada: ${card.savedNote}",
                                style = MaterialTheme.typography.bodyMedium,
                                color = Color.White,
                                modifier = Modifier.padding(10.dp)
                            )
                        }
                    }
                }
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                OutlinedButton(
                    onClick = {
                        cardIndex = if (deck.size <= 1) 0 else Random.nextInt(deck.size)
                    },
                    shape = RoundedCornerShape(14.dp),
                    modifier = Modifier.weight(1f)
                ) {
                    Icon(Icons.Filled.Shuffle, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(modifier = Modifier.width(4.dp))
                    Text("Azar")
                }
                Button(
                    onClick = { cardIndex = (safeIndex + 1) % deck.size },
                    shape = RoundedCornerShape(14.dp),
                    colors = ButtonDefaults.buttonColors(containerColor = ContigoColors.Terracotta),
                    modifier = Modifier.weight(1f)
                ) {
                    Text("Siguiente carta")
                }
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                TextButton(onClick = { showNoteDialog = true }) {
                    Text("Guardar respuesta / recuerdo", color = ContigoColors.Terracotta)
                }
                TextButton(onClick = { showAddCardDialog = true }) {
                    Icon(Icons.Filled.Add, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(modifier = Modifier.width(4.dp))
                    Text("Crear carta", color = ContigoColors.EspressoInk)
                }
            }
        }
    }

    if (showNoteDialog && currentCard != null) {
        var noteText by remember(currentCard.id) { mutableStateOf(currentCard.savedNote) }
        AlertDialog(
            onDismissRequest = { showNoteDialog = false },
            title = { Text("Guardar qué respondieron", style = MaterialTheme.typography.headlineSmall) },
            text = {
                OutlinedTextField(
                    value = noteText,
                    onValueChange = { noteText = it },
                    label = { Text("Nota de su conversación") },
                    minLines = 3,
                    modifier = Modifier.fillMaxWidth()
                )
            },
            confirmButton = {
                Button(
                    onClick = {
                        onSaveNote(currentCard.id, noteText)
                        showNoteDialog = false
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = ContigoColors.Terracotta)
                ) {
                    Text("Guardar")
                }
            },
            dismissButton = {
                TextButton(onClick = { showNoteDialog = false }) { Text("Cancelar") }
            }
        )
    }

    if (showAddCardDialog) {
        var category by remember { mutableStateOf(GameCardCategory.COMPLICIDAD) }
        var question by remember { mutableStateOf("") }
        AlertDialog(
            onDismissRequest = { showAddCardDialog = false },
            title = { Text("Nueva carta personalizada", style = MaterialTheme.typography.headlineSmall) },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        GameCardCategory.entries.forEach { cat ->
                            FilterChip(
                                selected = category == cat,
                                onClick = { category = cat },
                                label = { Text(cat.label) }
                            )
                        }
                    }
                    OutlinedTextField(
                        value = question,
                        onValueChange = { question = it },
                        label = { Text("Escribe su pregunta") },
                        minLines = 2,
                        modifier = Modifier.fillMaxWidth()
                    )
                }
            },
            confirmButton = {
                Button(
                    onClick = {
                        onAddCustomCard(category, question)
                        showAddCardDialog = false
                    },
                    enabled = question.isNotBlank(),
                    colors = ButtonDefaults.buttonColors(containerColor = ContigoColors.Terracotta)
                ) {
                    Text("Agregar")
                }
            },
            dismissButton = {
                TextButton(onClick = { showAddCardDialog = false }) { Text("Cancelar") }
            }
        )
    }
}

@Composable
private fun CoupleQuizSection(
    state: ContigoState,
    onAnswerQuiz: (String, Int) -> Unit,
    onAddCustomQuiz: (String, List<String>) -> Unit
) {
    val activeRole = state.localPrefs.activeRole
    val activeName = state.profile.nameFor(activeRole)
    val partnerName = state.profile.nameFor(activeRole.other())
    val questions = state.quizQuestions.filter { !it.deleted }

    val bothAnswered = questions.filter { it.partnerAAnswerIndex != null && it.partnerBAnswerIndex != null }
    val matches = bothAnswered.count { it.partnerAAnswerIndex == it.partnerBAnswerIndex }

    var showAddQuizDialog by remember { mutableStateOf(false) }

    Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
        EditorialCard(containerColor = ContigoColors.WarmLinen) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text("¿Qué tanto coincidimos?", style = MaterialTheme.typography.titleLarge)
                    Text(
                        "Cada uno responde desde su teléfono (o por turnos). Al responder ambos, se revelan las coincidencias.",
                        style = MaterialTheme.typography.bodySmall
                    )
                }
                StatusPill(
                    text = "$matches / ${bothAnswered.size} iguales",
                    backgroundColor = ContigoColors.SageSoft,
                    contentColor = ContigoColors.SageLeaf
                )
            }
            Spacer(modifier = Modifier.height(8.dp))
            TextButton(onClick = { showAddQuizDialog = true }) {
                Icon(Icons.Filled.Add, contentDescription = null, modifier = Modifier.size(18.dp))
                Spacer(modifier = Modifier.width(4.dp))
                Text("Crear pregunta sobre nosotros", color = ContigoColors.Terracotta)
            }
        }

        questions.forEach { q ->
            val myChoice = if (activeRole == PartnerRole.PARTNER_A) q.partnerAAnswerIndex else q.partnerBAnswerIndex
            val partnerChoice = if (activeRole == PartnerRole.PARTNER_A) q.partnerBAnswerIndex else q.partnerAAnswerIndex

            EditorialCard {
                Text(q.prompt, style = MaterialTheme.typography.titleLarge)
                Spacer(modifier = Modifier.height(10.dp))
                q.options.forEachIndexed { idx, opt ->
                    val selected = myChoice == idx
                    val partnerPickedThis = partnerChoice == idx && myChoice != null
                    Surface(
                        shape = RoundedCornerShape(14.dp),
                        color = when {
                            selected -> ContigoColors.Terracotta
                            partnerPickedThis -> ContigoColors.SageSoft
                            else -> ContigoColors.WarmLinen
                        },
                        border = BorderStroke(
                            1.dp,
                            if (partnerPickedThis) ContigoColors.SageLeaf else ContigoColors.WarmBorder
                        ),
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(vertical = 3.dp)
                            .clickable { onAnswerQuiz(q.id, idx) }
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 14.dp, vertical = 10.dp),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(
                                text = opt,
                                style = MaterialTheme.typography.bodyLarge,
                                color = if (selected) Color.White else ContigoColors.EspressoInk,
                                modifier = Modifier.weight(1f)
                            )
                            if (selected) {
                                Text(
                                    text = activeName,
                                    style = MaterialTheme.typography.labelSmall,
                                    color = Color.White
                                )
                            } else if (partnerPickedThis) {
                                Text(
                                    text = partnerName,
                                    style = MaterialTheme.typography.labelSmall,
                                    color = ContigoColors.SageLeaf
                                )
                            }
                        }
                    }
                }
                if (myChoice != null && partnerChoice != null) {
                    Spacer(modifier = Modifier.height(6.dp))
                    Text(
                        text = if (myChoice == partnerChoice) "✨ ¡Coincidieron exactamente!"
                        else "$partnerName eligió: ${q.options.getOrNull(partnerChoice).orEmpty()}",
                        style = MaterialTheme.typography.labelLarge,
                        color = if (myChoice == partnerChoice) ContigoColors.SageLeaf else ContigoColors.TerracottaDeep
                    )
                } else if (myChoice != null) {
                    Spacer(modifier = Modifier.height(6.dp))
                    Text(
                        text = "Tu respuesta está guardada. Esperando la respuesta de $partnerName.",
                        style = MaterialTheme.typography.bodySmall
                    )
                }
            }
        }
    }

    if (showAddQuizDialog) {
        var prompt by remember { mutableStateOf("") }
        var opt1 by remember { mutableStateOf("") }
        var opt2 by remember { mutableStateOf("") }
        var opt3 by remember { mutableStateOf("") }
        AlertDialog(
            onDismissRequest = { showAddQuizDialog = false },
            title = { Text("Nueva pregunta de Quiz", style = MaterialTheme.typography.headlineSmall) },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(
                        value = prompt,
                        onValueChange = { prompt = it },
                        label = { Text("Pregunta") },
                        modifier = Modifier.fillMaxWidth()
                    )
                    OutlinedTextField(
                        value = opt1,
                        onValueChange = { opt1 = it },
                        label = { Text("Opción 1") },
                        modifier = Modifier.fillMaxWidth()
                    )
                    OutlinedTextField(
                        value = opt2,
                        onValueChange = { opt2 = it },
                        label = { Text("Opción 2") },
                        modifier = Modifier.fillMaxWidth()
                    )
                    OutlinedTextField(
                        value = opt3,
                        onValueChange = { opt3 = it },
                        label = { Text("Opción 3 (opcional)") },
                        modifier = Modifier.fillMaxWidth()
                    )
                }
            },
            confirmButton = {
                Button(
                    onClick = {
                        onAddCustomQuiz(prompt, listOf(opt1, opt2, opt3))
                        showAddQuizDialog = false
                    },
                    enabled = prompt.isNotBlank() && opt1.isNotBlank() && opt2.isNotBlank(),
                    colors = ButtonDefaults.buttonColors(containerColor = ContigoColors.Terracotta)
                ) {
                    Text("Agregar")
                }
            },
            dismissButton = {
                TextButton(onClick = { showAddQuizDialog = false }) { Text("Cancelar") }
            }
        )
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun TruthOrDareSection(
    state: ContigoState,
    onComplete: (String) -> Unit,
    onAddCustom: (TruthOrDareType, TruthOrDareIntensity, String) -> Unit
) {
    var filterType by remember { mutableStateOf<TruthOrDareType?>(null) }
    var filterIntensity by remember { mutableStateOf<TruthOrDareIntensity?>(null) }
    var turnRole by remember { mutableStateOf(state.localPrefs.activeRole) }
    var currentIndex by remember { mutableIntStateOf(0) }
    var showAddDialog by remember { mutableStateOf(false) }

    val pool = remember(state.truthOrDares, filterType, filterIntensity) {
        state.truthOrDares.filter { item ->
            !item.deleted &&
                (filterType == null || item.type == filterType) &&
                (filterIntensity == null || item.intensity == filterIntensity)
        }
    }
    val current = pool.getOrNull(if (pool.isEmpty()) 0 else currentIndex % pool.size)

    Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
        EditorialCard(containerColor = ContigoColors.WarmLinen) {
            Text(
                text = "Turno de: ${state.profile.nameFor(turnRole)}",
                style = MaterialTheme.typography.titleLarge,
                color = ContigoColors.TerracottaDeep
            )
            Spacer(modifier = Modifier.height(8.dp))
            FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                FilterChip(
                    selected = filterType == null,
                    onClick = { filterType = null; currentIndex = 0 },
                    label = { Text("Todo") }
                )
                TruthOrDareType.entries.forEach { type ->
                    FilterChip(
                        selected = filterType == type,
                        onClick = { filterType = if (filterType == type) null else type; currentIndex = 0 },
                        label = { Text(type.label) }
                    )
                }
            }
            Spacer(modifier = Modifier.height(4.dp))
            FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                TruthOrDareIntensity.entries.forEach { intensity ->
                    FilterChip(
                        selected = filterIntensity == intensity,
                        onClick = { filterIntensity = if (filterIntensity == intensity) null else intensity; currentIndex = 0 },
                        label = { Text(intensity.label) }
                    )
                }
            }
        }

        if (current != null) {
            GradientHeroCard {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    StatusPill(
                        text = "${current.type.label} • ${current.intensity.label}",
                        backgroundColor = Color.White.copy(alpha = 0.22f),
                        contentColor = Color.White
                    )
                    if (current.completedCount > 0) {
                        StatusPill(
                            text = "Cumplido ${current.completedCount}x",
                            backgroundColor = Color.White.copy(alpha = 0.22f),
                            contentColor = Color.White
                        )
                    }
                }
                Spacer(modifier = Modifier.height(14.dp))
                Text(
                    text = current.prompt,
                    style = MaterialTheme.typography.headlineMedium,
                    color = Color.White
                )
            }

            Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
                OutlinedButton(
                    onClick = {
                        onComplete(current.id)
                        turnRole = turnRole.other()
                        currentIndex = if (pool.size <= 1) 0 else Random.nextInt(pool.size)
                    },
                    shape = RoundedCornerShape(14.dp),
                    modifier = Modifier.weight(1f)
                ) {
                    Icon(Icons.Filled.Check, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(modifier = Modifier.width(4.dp))
                    Text("¡Cumplido!")
                }
                Button(
                    onClick = {
                        turnRole = turnRole.other()
                        currentIndex = if (pool.size <= 1) 0 else Random.nextInt(pool.size)
                    },
                    shape = RoundedCornerShape(14.dp),
                    colors = ButtonDefaults.buttonColors(containerColor = ContigoColors.Terracotta),
                    modifier = Modifier.weight(1f)
                ) {
                    Text("Siguiente turno")
                }
            }
        }

        TextButton(onClick = { showAddDialog = true }) {
            Icon(Icons.Filled.Add, contentDescription = null, modifier = Modifier.size(18.dp))
            Spacer(modifier = Modifier.width(4.dp))
            Text("Agregar verdad o reto propio", color = ContigoColors.Terracotta)
        }
    }

    if (showAddDialog) {
        var type by remember { mutableStateOf(TruthOrDareType.RETO) }
        var intensity by remember { mutableStateOf(TruthOrDareIntensity.ROMANTICO) }
        var prompt by remember { mutableStateOf("") }
        AlertDialog(
            onDismissRequest = { showAddDialog = false },
            title = { Text("Agregar Verdad o Reto", style = MaterialTheme.typography.headlineSmall) },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        TruthOrDareType.entries.forEach { t ->
                            FilterChip(selected = type == t, onClick = { type = t }, label = { Text(t.label) })
                        }
                    }
                    FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        TruthOrDareIntensity.entries.forEach { i ->
                            FilterChip(selected = intensity == i, onClick = { intensity = i }, label = { Text(i.label) })
                        }
                    }
                    OutlinedTextField(
                        value = prompt,
                        onValueChange = { prompt = it },
                        label = { Text("Escribe la verdad o el reto") },
                        minLines = 2,
                        modifier = Modifier.fillMaxWidth()
                    )
                }
            },
            confirmButton = {
                Button(
                    onClick = {
                        onAddCustom(type, intensity, prompt)
                        showAddDialog = false
                    },
                    enabled = prompt.isNotBlank(),
                    colors = ButtonDefaults.buttonColors(containerColor = ContigoColors.Terracotta)
                ) {
                    Text("Guardar")
                }
            },
            dismissButton = {
                TextButton(onClick = { showAddDialog = false }) { Text("Cancelar") }
            }
        )
    }
}

@Composable
private fun SpinWheelSection() {
    val challenges = CuratedContent.spinWheelChallenges
    val sliceColors = remember {
        listOf(
            Color(0xFFC26148),
            Color(0xFFE0A296),
            Color(0xFFC99850),
            Color(0xFF648870),
            Color(0xFF7E4A5C),
            Color(0xFFD67D67),
            Color(0xFFB5835A),
            Color(0xFF8C6268)
        )
    }

    var targetRotation by remember { mutableFloatStateOf(0f) }
    var selectedChallenge by remember { mutableStateOf<String?>(null) }

    val animatedRotation by animateFloatAsState(
        targetValue = targetRotation,
        animationSpec = tween(durationMillis = 2100, easing = FastOutSlowInEasing),
        finishedListener = { finalDeg ->
            val sweep = 360f / challenges.size
            // Top pointer is at 270 degrees in Canvas coordinates
            val normalized = (((270f - (finalDeg % 360f)) % 360f) + 360f) % 360f
            val index = (normalized / sweep).toInt().coerceIn(0, challenges.lastIndex)
            selectedChallenge = challenges[index]
        },
        label = "wheel_spin"
    )

    Column(
        verticalArrangement = Arrangement.spacedBy(14.dp),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        EditorialCard {
            Text("Ruleta de mimos y retos express", style = MaterialTheme.typography.titleLarge)
            Spacer(modifier = Modifier.height(4.dp))
            Text(
                "Giren la ruleta para regalarse un detalle espontáneo hoy.",
                style = MaterialTheme.typography.bodySmall
            )
            Spacer(modifier = Modifier.height(16.dp))

            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(250.dp),
                contentAlignment = Alignment.Center
            ) {
                Canvas(modifier = Modifier.size(230.dp)) {
                    val padding = 20f
                    val diameter = size.minDimension - padding * 2f
                    val radius = diameter / 2f
                    val center = Offset(size.width / 2f, size.height / 2f)
                    val topLeft = Offset(center.x - radius, center.y - radius)
                    val arcSize = Size(diameter, diameter)
                    val sweep = 360f / challenges.size

                    rotate(animatedRotation, pivot = center) {
                        challenges.indices.forEach { i ->
                            val startDeg = i * sweep
                            drawArc(
                                color = sliceColors[i % sliceColors.size],
                                startAngle = startDeg,
                                sweepAngle = sweep,
                                useCenter = true,
                                topLeft = topLeft,
                                size = arcSize
                            )
                            val rad = Math.toRadians(startDeg.toDouble())
                            drawLine(
                                color = Color(0xFFFDF8F5),
                                start = center,
                                end = Offset(
                                    center.x + (radius * cos(rad)).toFloat(),
                                    center.y + (radius * sin(rad)).toFloat()
                                ),
                                strokeWidth = 3f
                            )
                        }
                    }

                    drawCircle(
                        color = Color(0xFFFDF8F5),
                        radius = diameter * 0.14f,
                        center = center
                    )
                    drawCircle(
                        color = ContigoColors.Terracotta,
                        radius = diameter * 0.08f,
                        center = center
                    )

                    // Top pointer arrow (inside canvas bounds)
                    val cx = center.x
                    val pointerTipY = center.y - radius + 12f
                    val pointerPath = Path().apply {
                        moveTo(cx, pointerTipY)
                        lineTo(cx - 14f, 2f)
                        lineTo(cx + 14f, 2f)
                        close()
                    }
                    drawPath(pointerPath, color = ContigoColors.EspressoInk)
                }
            }

            Spacer(modifier = Modifier.height(14.dp))
            Button(
                onClick = {
                    val extraSpins = 360f * (4 + Random.nextInt(3))
                    val randomAngle = Random.nextFloat() * 360f
                    targetRotation += extraSpins + randomAngle
                },
                shape = RoundedCornerShape(16.dp),
                colors = ButtonDefaults.buttonColors(containerColor = ContigoColors.Terracotta),
                modifier = Modifier
                    .fillMaxWidth()
                    .height(50.dp)
            ) {
                Icon(Icons.Filled.Casino, contentDescription = null)
                Spacer(modifier = Modifier.width(8.dp))
                Text("¡Girar ruleta!", style = MaterialTheme.typography.titleMedium, color = Color.White)
            }
        }

        if (selectedChallenge != null) {
            GradientHeroCard {
                StatusPill(
                    text = "Resultado para hoy ♥",
                    backgroundColor = Color.White.copy(alpha = 0.22f),
                    contentColor = Color.White
                )
                Spacer(modifier = Modifier.height(10.dp))
                Text(
                    text = selectedChallenge!!,
                    style = MaterialTheme.typography.headlineSmall,
                    color = Color.White
                )
            }
        }

        EditorialCard(containerColor = ContigoColors.WarmLinen) {
            Text("Posibles premios de la ruleta", style = MaterialTheme.typography.titleSmall)
            Spacer(modifier = Modifier.height(6.dp))
            challenges.forEachIndexed { idx, item ->
                if (idx > 0) HorizontalDivider(color = ContigoColors.WarmBorder)
                Text(
                    text = "${idx + 1}. $item",
                    style = MaterialTheme.typography.bodySmall,
                    color = ContigoColors.EspressoInk,
                    modifier = Modifier.padding(vertical = 5.dp)
                )
            }
        }
    }
}
