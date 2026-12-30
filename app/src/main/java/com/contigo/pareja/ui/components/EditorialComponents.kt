package com.contigo.pareja.ui.components

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.CalendarMonth
import androidx.compose.material.icons.filled.CloudDone
import androidx.compose.material.icons.filled.CloudOff
import androidx.compose.material.icons.filled.CloudSync
import androidx.compose.material.icons.filled.Favorite
import androidx.compose.material.icons.outlined.FavoriteBorder
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.DatePicker
import androidx.compose.material3.DatePickerDialog
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.rememberDatePickerState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.contigo.pareja.domain.AnniversaryCalculator
import com.contigo.pareja.model.SyncFeedback
import com.contigo.pareja.model.SyncStatus
import com.contigo.pareja.ui.theme.ContigoColors
import java.time.Instant
import java.time.LocalDate
import java.time.ZoneOffset
import java.time.format.DateTimeFormatter
import java.util.Locale

private val spanishDateFormatter = DateTimeFormatter.ofPattern("d 'de' MMM yyyy", Locale("es", "ES"))

fun formatSpanishDate(iso: String): String {
    val parsed = AnniversaryCalculator.parseIsoDateOrNull(iso) ?: return iso
    return parsed.format(spanishDateFormatter)
}

@Composable
fun EditorialCard(
    modifier: Modifier = Modifier,
    containerColor: Color = ContigoColors.PureCard,
    borderColor: Color = ContigoColors.WarmBorder,
    content: @Composable ColumnScope.() -> Unit
) {
    Surface(
        modifier = modifier.fillMaxWidth(),
        shape = RoundedCornerShape(24.dp),
        color = containerColor,
        border = BorderStroke(1.dp, borderColor),
        shadowElevation = 0.dp
    ) {
        Column(
            modifier = Modifier.padding(18.dp),
            content = content
        )
    }
}

@Composable
fun GradientHeroCard(
    modifier: Modifier = Modifier,
    content: @Composable ColumnScope.() -> Unit
) {
    Box(
        modifier = modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(26.dp))
            .background(
                Brush.linearGradient(
                    colors = listOf(
                        ContigoColors.Terracotta,
                        Color(0xFFD27664),
                        Color(0xFFE4A296)
                    )
                )
            )
            .padding(20.dp)
    ) {
        Column(content = content)
    }
}

@Composable
fun EditorialSectionHeader(
    title: String,
    subtitle: String? = null,
    modifier: Modifier = Modifier,
    trailing: (@Composable () -> Unit)? = null
) {
    Row(
        modifier = modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween
    ) {
        Column(modifier = Modifier.weight(1f)) {
            Text(
                text = title,
                style = MaterialTheme.typography.headlineSmall
            )
            if (!subtitle.isNullOrBlank()) {
                Spacer(modifier = Modifier.height(2.dp))
                Text(
                    text = subtitle,
                    style = MaterialTheme.typography.bodySmall
                )
            }
        }
        if (trailing != null) {
            Spacer(modifier = Modifier.width(12.dp))
            trailing()
        }
    }
}

@Composable
fun StatusPill(
    text: String,
    backgroundColor: Color = ContigoColors.BlushTint,
    contentColor: Color = ContigoColors.TerracottaDeep,
    modifier: Modifier = Modifier
) {
    Surface(
        modifier = modifier,
        shape = CircleShape,
        color = backgroundColor
    ) {
        Text(
            text = text,
            style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.SemiBold),
            color = contentColor,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
            modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp)
        )
    }
}

@Composable
fun SyncStatusChip(
    feedback: SyncFeedback,
    coupleCode: String,
    onClick: () -> Unit
) {
    val (bg, fg, icon) = when (feedback.status) {
        SyncStatus.SYNCED -> Triple(ContigoColors.SageSoft, ContigoColors.SageLeaf, Icons.Filled.CloudDone)
        SyncStatus.SYNCING -> Triple(ContigoColors.WarmGoldSoft, ContigoColors.WarmGold, Icons.Filled.CloudSync)
        SyncStatus.ERROR -> Triple(Color(0xFFFCE8E6), Color(0xFFB3382C), Icons.Filled.CloudOff)
        SyncStatus.LOCAL_ONLY -> Triple(ContigoColors.WarmLinen, ContigoColors.MutedCocoa, Icons.Filled.CloudOff)
    }

    Surface(
        shape = CircleShape,
        color = bg,
        border = BorderStroke(1.dp, ContigoColors.WarmBorder),
        modifier = Modifier.clickable(onClick = onClick)
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            Icon(
                imageVector = icon,
                contentDescription = null,
                tint = fg,
                modifier = Modifier.size(16.dp)
            )
            Text(
                text = if (coupleCode.isNotBlank()) coupleCode else "Conectar",
                style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                color = fg
            )
        }
    }
}

@Composable
fun LoveTankHeartsRow(
    level: Int,
    onSelect: ((Int) -> Unit)? = null,
    sizeDp: Int = 28
) {
    Row(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalAlignment = Alignment.CenterVertically) {
        (1..5).forEach { value ->
            val filled = value <= level
            Icon(
                imageVector = if (filled) Icons.Filled.Favorite else Icons.Outlined.FavoriteBorder,
                contentDescription = "Nivel $value",
                tint = if (filled) ContigoColors.Terracotta else ContigoColors.SoftRose,
                modifier = Modifier
                    .size(sizeDp.dp)
                    .clip(CircleShape)
                    .then(
                        if (onSelect != null) Modifier.clickable { onSelect(value) }
                        else Modifier
                    )
                    .padding(2.dp)
            )
        }
    }
}

@Composable
fun EmptyStateCard(
    title: String,
    description: String,
    actionLabel: String? = null,
    onAction: (() -> Unit)? = null
) {
    EditorialCard(containerColor = ContigoColors.WarmLinen) {
        Text(text = title, style = MaterialTheme.typography.titleMedium)
        Spacer(modifier = Modifier.height(6.dp))
        Text(text = description, style = MaterialTheme.typography.bodyMedium)
        if (!actionLabel.isNullOrBlank() && onAction != null) {
            Spacer(modifier = Modifier.height(12.dp))
            Button(
                onClick = onAction,
                shape = RoundedCornerShape(14.dp),
                colors = ButtonDefaults.buttonColors(containerColor = ContigoColors.Terracotta)
            ) {
                Text(actionLabel)
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun DatePickerField(
    label: String,
    dateIso: String,
    onDateSelected: (String) -> Unit,
    modifier: Modifier = Modifier
) {
    var showDialog by remember { mutableStateOf(false) }

    OutlinedButton(
        onClick = { showDialog = true },
        modifier = modifier.fillMaxWidth(),
        shape = RoundedCornerShape(16.dp),
        border = BorderStroke(1.dp, ContigoColors.WarmBorder)
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(vertical = 4.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Column {
                Text(
                    text = label,
                    style = MaterialTheme.typography.labelSmall,
                    color = ContigoColors.MutedCocoa
                )
                Text(
                    text = if (dateIso.isBlank()) "Elegir fecha" else formatSpanishDate(dateIso),
                    style = MaterialTheme.typography.bodyLarge,
                    color = ContigoColors.EspressoInk
                )
            }
            Icon(
                imageVector = Icons.Filled.CalendarMonth,
                contentDescription = null,
                tint = ContigoColors.Terracotta
            )
        }
    }

    if (showDialog) {
        val initialMillis = remember(dateIso) {
            val local = AnniversaryCalculator.parseIsoDateOrNull(dateIso) ?: LocalDate.now()
            local.atStartOfDay(ZoneOffset.UTC).toInstant().toEpochMilli()
        }
        val pickerState = rememberDatePickerState(initialSelectedDateMillis = initialMillis)

        DatePickerDialog(
            onDismissRequest = { showDialog = false },
            confirmButton = {
                TextButton(
                    onClick = {
                        pickerState.selectedDateMillis?.let { millis ->
                            val picked = Instant.ofEpochMilli(millis)
                                .atZone(ZoneOffset.UTC)
                                .toLocalDate()
                            onDateSelected(picked.toString())
                        }
                        showDialog = false
                    }
                ) {
                    Text("Elegir", color = ContigoColors.Terracotta)
                }
            },
            dismissButton = {
                TextButton(onClick = { showDialog = false }) {
                    Text("Cancelar", color = ContigoColors.MutedCocoa)
                }
            }
        ) {
            DatePicker(state = pickerState)
        }
    }
}
