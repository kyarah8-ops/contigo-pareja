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
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Favorite
import androidx.compose.material.icons.filled.QuestionAnswer
import androidx.compose.material.icons.filled.SwapHoriz
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.LinearProgressIndicator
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
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.contigo.pareja.data.CuratedContent
import com.contigo.pareja.domain.AnniversaryCalculator
import com.contigo.pareja.model.ContigoState
import com.contigo.pareja.model.MoodType
import com.contigo.pareja.model.PartnerRole
import com.contigo.pareja.model.SyncFeedback
import com.contigo.pareja.ui.components.EditorialCard
import com.contigo.pareja.ui.components.EditorialSectionHeader
import com.contigo.pareja.ui.components.GradientHeroCard
import com.contigo.pareja.ui.components.LoveTankHeartsRow
import com.contigo.pareja.ui.components.StatusPill
import com.contigo.pareja.ui.components.SyncStatusChip
import com.contigo.pareja.ui.components.formatSpanishDate
import com.contigo.pareja.ui.theme.ContigoColors
import java.time.LocalDate

private val quickNeedOptions = listOf(
    "Escucharme con calma",
    "Un abrazo largo",
    "Tiempo juntos sin pantallas",
    "Un pequeño detalle",
    "Ayuda práctica hoy",
    "Espacio tranquilo"
)

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun HomeScreen(
    state: ContigoState,
    syncFeedback: SyncFeedback,
    onOpenSyncSettings: () -> Unit,
    onSwitchRole: (PartnerRole) -> Unit,
    onSaveCheckIn: (MoodType, Int, String, String) -> Unit,
    onSendHug: (String) -> Unit,
    onSaveDailyQuestion: (String, String, String) -> Unit,
    onGoToAnniversary: () -> Unit
) {
    val today = remember { LocalDate.now() }
    val todayIso = today.toString()
    val myRole = state.localPrefs.activeRole
    val partnerRole = myRole.other()
    val myName = state.profile.nameFor(myRole)
    val partnerName = state.profile.nameFor(partnerRole)

    val stats = remember(state.profile.relationshipStartIso, todayIso) {
        AnniversaryCalculator.calculateRelationshipStats(state.profile.relationshipStartIso, today)
    }

    val myTodayCheckIn = state.checkIns.firstOrNull {
        !it.deleted && it.dateIso == todayIso && it.authorRole == myRole
    }
    val partnerLatestCheckIn = state.checkIns.firstOrNull {
        !it.deleted && it.authorRole == partnerRole
    }

    var selectedMood by remember(myRole, todayIso) {
        mutableStateOf(myTodayCheckIn?.mood ?: MoodType.CARINOSO)
    }
    var loveTank by remember(myRole, todayIso) {
        mutableIntStateOf(myTodayCheckIn?.loveTankLevel ?: 4)
    }
    var selectedNeed by remember(myRole, todayIso) {
        mutableStateOf(myTodayCheckIn?.needToday ?: quickNeedOptions.first())
    }
    var gratitudeNote by remember(myRole, todayIso) {
        mutableStateOf(myTodayCheckIn?.gratitudeNote ?: "")
    }

    LaunchedEffect(myTodayCheckIn?.updatedAt) {
        if (myTodayCheckIn != null) {
            selectedMood = myTodayCheckIn.mood
            loveTank = myTodayCheckIn.loveTankLevel
            if (myTodayCheckIn.needToday.isNotBlank()) {
                selectedNeed = myTodayCheckIn.needToday
            }
            gratitudeNote = myTodayCheckIn.gratitudeNote
        }
    }

    val dailyPrompt = remember(todayIso) { CuratedContent.dailyQuestionFor(today) }
    val dailyEntry = state.dailyQuestions.firstOrNull { !it.deleted && it.dateIso == todayIso }
    val mySavedDailyAnswer = when (myRole) {
        PartnerRole.PARTNER_A -> dailyEntry?.partnerAAnswer.orEmpty()
        PartnerRole.PARTNER_B -> dailyEntry?.partnerBAnswer.orEmpty()
    }
    val partnerSavedDailyAnswer = when (partnerRole) {
        PartnerRole.PARTNER_A -> dailyEntry?.partnerAAnswer.orEmpty()
        PartnerRole.PARTNER_B -> dailyEntry?.partnerBAnswer.orEmpty()
    }
    var dailyAnswerInput by remember(myRole, todayIso, mySavedDailyAnswer) {
        mutableStateOf(mySavedDailyAnswer)
    }

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(horizontal = 18.dp, vertical = 16.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        item {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = "Hola, $myName ♥",
                        style = MaterialTheme.typography.headlineMedium
                    )
                    Text(
                        text = "Espacio compartido con $partnerName",
                        style = MaterialTheme.typography.bodyMedium
                    )
                }
                SyncStatusChip(
                    feedback = syncFeedback,
                    coupleCode = state.profile.coupleCode,
                    onClick = onOpenSyncSettings
                )
            }
        }

        item {
            Surface(
                shape = CircleShape,
                color = ContigoColors.WarmLinen,
                border = BorderStroke(1.dp, ContigoColors.WarmBorder),
                modifier = Modifier.clickable { onSwitchRole(partnerRole) }
            ) {
                Row(
                    modifier = Modifier.padding(horizontal = 14.dp, vertical = 8.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Icon(
                        imageVector = Icons.Filled.SwapHoriz,
                        contentDescription = null,
                        tint = ContigoColors.Terracotta,
                        modifier = Modifier.size(18.dp)
                    )
                    Text(
                        text = "Escribiendo como $myName • Toca para cambiar a $partnerName",
                        style = MaterialTheme.typography.labelSmall,
                        color = ContigoColors.EspressoInk
                    )
                }
            }
        }

        item {
            GradientHeroCard(modifier = Modifier.clickable(onClick = onGoToAnniversary)) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    StatusPill(
                        text = state.profile.relationshipTitle,
                        backgroundColor = Color.White.copy(alpha = 0.22f),
                        contentColor = Color.White
                    )
                    Text(
                        text = if (stats.daysUntilNextAnniversary == 0L) "¡Feliz aniversario hoy!"
                        else "Faltan ${stats.daysUntilNextAnniversary} días",
                        style = MaterialTheme.typography.labelLarge,
                        color = Color.White
                    )
                }
                Spacer(modifier = Modifier.height(12.dp))
                Text(
                    text = "${stats.totalDaysTogether} días juntos",
                    style = MaterialTheme.typography.displaySmall,
                    color = Color.White
                )
                Spacer(modifier = Modifier.height(4.dp))
                Text(
                    text = "${stats.years} años, ${stats.months} meses y ${stats.days} días • Próximo: ${stats.nextAnniversaryTitle}",
                    style = MaterialTheme.typography.bodyMedium,
                    color = Color.White.copy(alpha = 0.92f)
                )
                if (stats.nextDayMilestone != null && stats.daysUntilDayMilestone != null) {
                    Spacer(modifier = Modifier.height(12.dp))
                    val progress = ((stats.totalDaysTogether.toFloat() / stats.nextDayMilestone.toFloat()).coerceIn(0f, 1f))
                    LinearProgressIndicator(
                        progress = { progress },
                        color = Color.White,
                        trackColor = Color.White.copy(alpha = 0.28f),
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(6.dp)
                            .clip(CircleShape)
                    )
                    Spacer(modifier = Modifier.height(4.dp))
                    Text(
                        text = "Próximo hito: ${stats.nextDayMilestone} días (en ${stats.daysUntilDayMilestone} días)",
                        style = MaterialTheme.typography.labelSmall,
                        color = Color.White.copy(alpha = 0.9f)
                    )
                }
            }
        }

        item {
            EditorialSectionHeader(
                title = "Termómetro emocional de hoy",
                subtitle = "Comparte cómo está tu corazón y qué te haría bien"
            )
        }

        item {
            EditorialCard {
                Text("¿Cómo te sientes hoy, $myName?", style = MaterialTheme.typography.titleMedium)
                Spacer(modifier = Modifier.height(10.dp))
                FlowRow(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    MoodType.entries.forEach { mood ->
                        val selected = selectedMood == mood
                        FilterChip(
                            selected = selected,
                            onClick = { selectedMood = mood },
                            label = { Text("${mood.emoji} ${mood.label}") },
                            colors = FilterChipDefaults.filterChipColors(
                                selectedContainerColor = ContigoColors.Terracotta,
                                selectedLabelColor = Color.White
                            )
                        )
                    }
                }

                Spacer(modifier = Modifier.height(14.dp))
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text("Tu tanque de energía afectiva", style = MaterialTheme.typography.titleSmall)
                    Text("$loveTank / 5", style = MaterialTheme.typography.labelLarge, color = ContigoColors.Terracotta)
                }
                Spacer(modifier = Modifier.height(6.dp))
                LoveTankHeartsRow(level = loveTank, onSelect = { loveTank = it }, sizeDp = 32)

                Spacer(modifier = Modifier.height(14.dp))
                Text("Lo que más agradecería hoy", style = MaterialTheme.typography.titleSmall)
                Spacer(modifier = Modifier.height(8.dp))
                FlowRow(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    quickNeedOptions.forEach { option ->
                        FilterChip(
                            selected = selectedNeed == option,
                            onClick = { selectedNeed = option },
                            label = { Text(option) },
                            colors = FilterChipDefaults.filterChipColors(
                                selectedContainerColor = ContigoColors.BlushTint,
                                selectedLabelColor = ContigoColors.TerracottaDeep
                            )
                        )
                    }
                }

                Spacer(modifier = Modifier.height(12.dp))
                OutlinedTextField(
                    value = gratitudeNote,
                    onValueChange = { gratitudeNote = it },
                    label = { Text("Hoy agradezco de $partnerName...") },
                    placeholder = { Text("Un detalle, una palabra, o simplemente estar ahí") },
                    minLines = 2,
                    maxLines = 4,
                    shape = RoundedCornerShape(16.dp),
                    modifier = Modifier.fillMaxWidth()
                )
                Spacer(modifier = Modifier.height(12.dp))
                Button(
                    onClick = { onSaveCheckIn(selectedMood, loveTank, selectedNeed, gratitudeNote) },
                    shape = RoundedCornerShape(16.dp),
                    colors = ButtonDefaults.buttonColors(containerColor = ContigoColors.Terracotta),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Text(if (myTodayCheckIn == null) "Compartir mi estado de hoy" else "Actualizar mi estado de hoy")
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
                    Text("¿Cómo está $partnerName?", style = MaterialTheme.typography.titleLarge)
                    if (partnerLatestCheckIn != null) {
                        StatusPill(text = formatSpanishDate(partnerLatestCheckIn.dateIso))
                    }
                }
                Spacer(modifier = Modifier.height(8.dp))
                if (partnerLatestCheckIn == null) {
                    Text(
                        text = "$partnerName aún no ha compartido su check-in. Pueden sincronizar sus celulares con el código ${state.profile.coupleCode} o cambiar de perfil arriba para probar juntos.",
                        style = MaterialTheme.typography.bodyMedium
                    )
                } else {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Text(
                            text = "${partnerLatestCheckIn.mood.emoji} ${partnerLatestCheckIn.mood.label}",
                            style = MaterialTheme.typography.titleMedium
                        )
                        LoveTankHeartsRow(level = partnerLatestCheckIn.loveTankLevel, sizeDp = 20)
                    }
                    if (partnerLatestCheckIn.needToday.isNotBlank()) {
                        Spacer(modifier = Modifier.height(6.dp))
                        Text(
                            text = "Le ayudaría: ${partnerLatestCheckIn.needToday}",
                            style = MaterialTheme.typography.bodyMedium,
                            color = ContigoColors.EspressoInk
                        )
                    }
                    if (partnerLatestCheckIn.gratitudeNote.isNotBlank()) {
                        Spacer(modifier = Modifier.height(6.dp))
                        Text(
                            text = "“${partnerLatestCheckIn.gratitudeNote}”",
                            style = MaterialTheme.typography.bodyMedium,
                            color = ContigoColors.TerracottaDeep
                        )
                    }
                    Spacer(modifier = Modifier.height(10.dp))
                    OutlinedButton(
                        onClick = { onSendHug(partnerLatestCheckIn.id) },
                        shape = RoundedCornerShape(14.dp),
                        border = BorderStroke(1.dp, ContigoColors.Terracotta)
                    ) {
                        Icon(
                            imageVector = Icons.Filled.Favorite,
                            contentDescription = null,
                            tint = ContigoColors.Terracotta,
                            modifier = Modifier.size(16.dp)
                        )
                        Spacer(modifier = Modifier.width(6.dp))
                        Text(
                            text = if (partnerLatestCheckIn.hugCount > 0)
                                "Enviar otro abrazo (${partnerLatestCheckIn.hugCount} ♥)"
                            else "Enviar abrazo virtual",
                            color = ContigoColors.Terracotta
                        )
                    }
                }
            }
        }

        item {
            EditorialCard {
                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    Icon(Icons.Filled.QuestionAnswer, contentDescription = null, tint = ContigoColors.Terracotta)
                    Text("Pregunta del día para los dos", style = MaterialTheme.typography.titleLarge)
                }
                Spacer(modifier = Modifier.height(8.dp))
                Text(
                    text = dailyPrompt,
                    style = MaterialTheme.typography.headlineSmall,
                    color = ContigoColors.EspressoInk
                )
                Spacer(modifier = Modifier.height(12.dp))
                OutlinedTextField(
                    value = dailyAnswerInput,
                    onValueChange = { dailyAnswerInput = it },
                    label = { Text("Tu respuesta ($myName)") },
                    minLines = 2,
                    shape = RoundedCornerShape(14.dp),
                    modifier = Modifier.fillMaxWidth()
                )
                Spacer(modifier = Modifier.height(8.dp))
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.End
                ) {
                    TextButton(
                        onClick = { onSaveDailyQuestion(todayIso, dailyPrompt, dailyAnswerInput) },
                        enabled = dailyAnswerInput.isNotBlank()
                    ) {
                        Text("Guardar respuesta", color = ContigoColors.Terracotta)
                    }
                }
                if (partnerSavedDailyAnswer.isNotBlank()) {
                    HorizontalDivider(color = ContigoColors.WarmBorder)
                    Spacer(modifier = Modifier.height(10.dp))
                    Text(
                        text = "Respuesta de $partnerName:",
                        style = MaterialTheme.typography.labelLarge,
                        color = ContigoColors.TerracottaDeep
                    )
                    Spacer(modifier = Modifier.height(4.dp))
                    Text(text = partnerSavedDailyAnswer, style = MaterialTheme.typography.bodyLarge)
                }
            }
        }
    }
}
