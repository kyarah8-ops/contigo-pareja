package com.contigo.pareja.ui.screens

import android.content.ClipData
import android.content.ClipboardManager
import android.content.Context
import android.content.Intent
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.CloudSync
import androidx.compose.material.icons.filled.ContentCopy
import androidx.compose.material.icons.filled.Share
import androidx.compose.material.icons.filled.SystemUpdate
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import com.contigo.pareja.BuildConfig
import com.contigo.pareja.domain.InviteCodeCodec
import com.contigo.pareja.model.ContigoState
import com.contigo.pareja.model.PartnerRole
import com.contigo.pareja.model.SyncFeedback
import com.contigo.pareja.ui.AppUpdateUiState
import com.contigo.pareja.ui.components.DatePickerField
import com.contigo.pareja.ui.theme.ContigoColors

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun CoupleSyncSheet(
    state: ContigoState,
    syncFeedback: SyncFeedback,
    effectiveUrl: String,
    effectiveKey: String,
    effectiveUpdateRepo: String,
    effectiveUpdateManifestUrl: String,
    appUpdateState: AppUpdateUiState,
    connectionTestMessage: String?,
    onDismiss: () -> Unit,
    onSwitchRole: (PartnerRole) -> Unit,
    onSaveSettings: (
        coupleCode: String,
        partnerA: String,
        partnerB: String,
        startIso: String,
        title: String,
        url: String,
        key: String,
        dailyReminder: Boolean,
        dailyHour: Int,
        dailyMinute: Int,
        annivNotif: Boolean
    ) -> Unit,
    onSaveUpdateSettings: (Boolean, String, String, String) -> Unit,
    onCheckForUpdate: () -> Unit,
    onDownloadAndInstallUpdate: () -> Unit,
    onOpenInstallPermissionSettings: () -> Unit,
    onTestConnection: (String, String) -> Unit,
    onSyncNow: () -> Unit,
    onJoinWithInvite: (String, PartnerRole) -> Boolean,
    onExportBackupJson: () -> String,
    onImportBackupJson: (String, (Boolean) -> Unit) -> Unit,
    onShowMessage: (String) -> Unit
) {
    val context = LocalContext.current
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)

    var partnerAName by remember(state.profile.partnerAName) { mutableStateOf(state.profile.partnerAName) }
    var partnerBName by remember(state.profile.partnerBName) { mutableStateOf(state.profile.partnerBName) }
    var startIso by remember(state.profile.relationshipStartIso) { mutableStateOf(state.profile.relationshipStartIso) }
    var title by remember(state.profile.relationshipTitle) { mutableStateOf(state.profile.relationshipTitle) }
    var coupleCode by remember(state.profile.coupleCode) { mutableStateOf(state.profile.coupleCode) }
    var supabaseUrl by remember(effectiveUrl) { mutableStateOf(effectiveUrl) }
    var supabaseKey by remember(effectiveKey) { mutableStateOf(effectiveKey) }

    var dailyEnabled by remember(state.localPrefs.dailyCheckInReminderEnabled) {
        mutableStateOf(state.localPrefs.dailyCheckInReminderEnabled)
    }
    var dailyHour by remember(state.localPrefs.dailyReminderHour) {
        mutableIntStateOf(state.localPrefs.dailyReminderHour)
    }
    var annivEnabled by remember(state.localPrefs.anniversaryNotificationsEnabled) {
        mutableStateOf(state.localPrefs.anniversaryNotificationsEnabled)
    }

    var joinInviteText by remember { mutableStateOf("") }
    var backupImportText by remember { mutableStateOf("") }
    var showBackupSection by remember { mutableStateOf(false) }

    var autoUpdateEnabled by remember(state.localPrefs.autoUpdateCheckEnabled) {
        mutableStateOf(state.localPrefs.autoUpdateCheckEnabled)
    }
    var updateRepo by remember(effectiveUpdateRepo) { mutableStateOf(effectiveUpdateRepo) }
    var updateManifestUrl by remember(effectiveUpdateManifestUrl) { mutableStateOf(effectiveUpdateManifestUrl) }
    var updateToken by remember(state.localPrefs.updateGithubToken) {
        mutableStateOf(state.localPrefs.updateGithubToken)
    }
    var showAdvancedUpdate by remember { mutableStateOf(false) }

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = sheetState,
        containerColor = ContigoColors.CreamCanvas
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 20.dp, vertical = 8.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Text("Pareja, nube y recordatorios", style = MaterialTheme.typography.headlineMedium)
            Text(
                text = "Estado de sincronización: ${syncFeedback.message}",
                style = MaterialTheme.typography.bodySmall,
                color = ContigoColors.TerracottaDeep
            )

            HorizontalDivider(color = ContigoColors.WarmBorder)

            Text("¿Quién usa este teléfono?", style = MaterialTheme.typography.titleMedium)
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                FilterChip(
                    selected = state.localPrefs.activeRole == PartnerRole.PARTNER_A,
                    onClick = { onSwitchRole(PartnerRole.PARTNER_A) },
                    label = { Text(partnerAName.ifBlank { "Esposa" }) }
                )
                FilterChip(
                    selected = state.localPrefs.activeRole == PartnerRole.PARTNER_B,
                    onClick = { onSwitchRole(PartnerRole.PARTNER_B) },
                    label = { Text(partnerBName.ifBlank { "Esposo" }) }
                )
            }

            OutlinedTextField(
                value = partnerAName,
                onValueChange = { partnerAName = it },
                label = { Text("Nombre 1 (Esposa)") },
                singleLine = true,
                modifier = Modifier.fillMaxWidth()
            )
            OutlinedTextField(
                value = partnerBName,
                onValueChange = { partnerBName = it },
                label = { Text("Nombre 2 (Esposo)") },
                singleLine = true,
                modifier = Modifier.fillMaxWidth()
            )
            DatePickerField(
                label = "Fecha de aniversario principal",
                dateIso = startIso,
                onDateSelected = { startIso = it }
            )
            OutlinedTextField(
                value = title,
                onValueChange = { title = it },
                label = { Text("Título del aniversario") },
                singleLine = true,
                modifier = Modifier.fillMaxWidth()
            )

            HorizontalDivider(color = ContigoColors.WarmBorder)
            Text("Invitación para compartir con tu esposo", style = MaterialTheme.typography.titleMedium)
            OutlinedTextField(
                value = coupleCode,
                onValueChange = { coupleCode = it.uppercase() },
                label = { Text("Código privado de pareja") },
                singleLine = true,
                modifier = Modifier.fillMaxWidth()
            )

            Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
                Button(
                    onClick = {
                        val inviteMsg = InviteCodeCodec.buildWhatsAppShareMessage(
                            profile = state.profile.copy(
                                coupleCode = coupleCode,
                                partnerAName = partnerAName,
                                partnerBName = partnerBName,
                                relationshipStartIso = startIso,
                                relationshipTitle = title
                            ),
                            supabaseUrl = supabaseUrl,
                            supabaseAnonKey = supabaseKey,
                            inviterRole = state.localPrefs.activeRole
                        )
                        val sendIntent = Intent(Intent.ACTION_SEND).apply {
                            type = "text/plain"
                            putExtra(Intent.EXTRA_TEXT, inviteMsg)
                        }
                        context.startActivity(Intent.createChooser(sendIntent, "Enviar invitación a tu pareja"))
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = ContigoColors.Terracotta),
                    shape = RoundedCornerShape(14.dp),
                    modifier = Modifier.weight(1f)
                ) {
                    Icon(Icons.Filled.Share, contentDescription = null)
                    Spacer(modifier = Modifier.width(6.dp))
                    Text("Enviar invitación")
                }

                OutlinedButton(
                    onClick = {
                        val inviteMsg = InviteCodeCodec.buildWhatsAppShareMessage(
                            profile = state.profile.copy(
                                coupleCode = coupleCode,
                                partnerAName = partnerAName,
                                partnerBName = partnerBName,
                                relationshipStartIso = startIso,
                                relationshipTitle = title
                            ),
                            supabaseUrl = supabaseUrl,
                            supabaseAnonKey = supabaseKey,
                            inviterRole = state.localPrefs.activeRole
                        )
                        val cm = context.getSystemService(Context.CLIPBOARD_SERVICE) as ClipboardManager
                        cm.setPrimaryClip(ClipData.newPlainText("Invitación Contigo", inviteMsg))
                        onShowMessage("Invitación copiada")
                    },
                    shape = RoundedCornerShape(14.dp)
                ) {
                    Icon(Icons.Filled.ContentCopy, contentDescription = null)
                }
            }

            HorizontalDivider(color = ContigoColors.WarmBorder)
            Text("Sincronización en la nube (Supabase)", style = MaterialTheme.typography.titleMedium)
            Surface(
                color = ContigoColors.WarmLinen,
                shape = RoundedCornerShape(14.dp),
                modifier = Modifier.fillMaxWidth()
            ) {
                Text(
                    text = "1) Crea un proyecto gratis en supabase.com.\n2) En SQL Editor ejecuta el archivo supabase/schema.sql.\n3) Pega aquí tu Project URL y Anon Key. Luego envíale la invitación a tu esposo: ¡su celular se configurará automáticamente!",
                    style = MaterialTheme.typography.bodySmall,
                    color = ContigoColors.EspressoInk,
                    modifier = Modifier.padding(12.dp)
                )
            }
            OutlinedTextField(
                value = supabaseUrl,
                onValueChange = { supabaseUrl = it },
                label = { Text("Supabase Project URL") },
                placeholder = { Text("https://tuproyecto.supabase.co") },
                singleLine = true,
                modifier = Modifier.fillMaxWidth()
            )
            OutlinedTextField(
                value = supabaseKey,
                onValueChange = { supabaseKey = it },
                label = { Text("Supabase Anon Key") },
                singleLine = true,
                modifier = Modifier.fillMaxWidth()
            )
            if (!connectionTestMessage.isNullOrBlank()) {
                Text(
                    text = connectionTestMessage,
                    style = MaterialTheme.typography.bodySmall,
                    color = if (connectionTestMessage.startsWith("✓")) ContigoColors.SageLeaf else ContigoColors.TerracottaDeep
                )
            }
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                OutlinedButton(
                    onClick = { onTestConnection(supabaseUrl, supabaseKey) },
                    shape = RoundedCornerShape(12.dp)
                ) {
                    Text("Probar conexión")
                }
                Button(
                    onClick = {
                        onSaveSettings(
                            coupleCode, partnerAName, partnerBName, startIso, title,
                            supabaseUrl, supabaseKey, dailyEnabled, dailyHour, 30, annivEnabled
                        )
                        onSyncNow()
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = ContigoColors.SageLeaf),
                    shape = RoundedCornerShape(12.dp)
                ) {
                    Icon(Icons.Filled.CloudSync, contentDescription = null)
                    Spacer(modifier = Modifier.width(6.dp))
                    Text("Sincronizar ahora")
                }
            }

            HorizontalDivider(color = ContigoColors.WarmBorder)
            Text("Unirse pegando invitación recibida", style = MaterialTheme.typography.titleSmall)
            OutlinedTextField(
                value = joinInviteText,
                onValueChange = { joinInviteText = it },
                label = { Text("Pega aquí CONTIGO-V1:... o código") },
                minLines = 2,
                modifier = Modifier.fillMaxWidth()
            )
            OutlinedButton(
                onClick = {
                    val ok = onJoinWithInvite(joinInviteText, state.localPrefs.activeRole)
                    if (ok) {
                        joinInviteText = ""
                        onDismiss()
                    } else {
                        onShowMessage("No se reconoció la invitación")
                    }
                },
                enabled = joinInviteText.isNotBlank(),
                shape = RoundedCornerShape(12.dp)
            ) {
                Text("Aplicar invitación recibida")
            }

            HorizontalDivider(color = ContigoColors.WarmBorder)
            Text("Notificaciones y horarios", style = MaterialTheme.typography.titleMedium)
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text("Alertas de aniversarios y fechas", style = MaterialTheme.typography.bodyLarge)
                Switch(checked = annivEnabled, onCheckedChange = { annivEnabled = it })
            }
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text("Recordatorio diario de check-in", style = MaterialTheme.typography.bodyLarge)
                Switch(checked = dailyEnabled, onCheckedChange = { dailyEnabled = it })
            }
            if (dailyEnabled) {
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    listOf(19 to "7:30 PM", 20 to "8:30 PM", 21 to "9:30 PM").forEach { (hour, label) ->
                        FilterChip(
                            selected = dailyHour == hour,
                            onClick = { dailyHour = hour },
                            label = { Text(label) }
                        )
                    }
                }
            }

            TextButton(onClick = { showBackupSection = !showBackupSection }) {
                Text(if (showBackupSection) "Ocultar respaldo manual" else "Respaldo manual (JSON)")
            }
            if (showBackupSection) {
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedButton(
                        onClick = {
                            val backup = onExportBackupJson()
                            val intent = Intent(Intent.ACTION_SEND).apply {
                                type = "text/plain"
                                putExtra(Intent.EXTRA_TEXT, backup)
                            }
                            context.startActivity(Intent.createChooser(intent, "Guardar respaldo Contigo"))
                        },
                        shape = RoundedCornerShape(12.dp)
                    ) {
                        Text("Exportar respaldo")
                    }
                }
                OutlinedTextField(
                    value = backupImportText,
                    onValueChange = { backupImportText = it },
                    label = { Text("Pegar JSON para restaurar") },
                    minLines = 2,
                    modifier = Modifier.fillMaxWidth()
                )
                OutlinedButton(
                    onClick = {
                        onImportBackupJson(backupImportText) { ok ->
                            if (ok) backupImportText = ""
                        }
                    },
                    enabled = backupImportText.isNotBlank()
                ) {
                    Text("Restaurar respaldo")
                }
            }

            HorizontalDivider(color = ContigoColors.WarmBorder)
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                Icon(Icons.Filled.SystemUpdate, contentDescription = null, tint = ContigoColors.Terracotta)
                Column {
                    Text("Actualizaciones automáticas de la app", style = MaterialTheme.typography.titleMedium)
                    Text(
                        "Versión instalada: v${BuildConfig.VERSION_NAME} (compilación ${BuildConfig.VERSION_CODE})",
                        style = MaterialTheme.typography.bodySmall
                    )
                }
            }
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text("Buscar actualizaciones al abrir la app", style = MaterialTheme.typography.bodyLarge)
                Switch(checked = autoUpdateEnabled, onCheckedChange = { autoUpdateEnabled = it })
            }

            when (appUpdateState) {
                AppUpdateUiState.Checking -> {
                    Text("Buscando nueva versión...", style = MaterialTheme.typography.bodySmall, color = ContigoColors.Terracotta)
                }
                is AppUpdateUiState.UpToDate -> {
                    Text("✓ Estás usando la última versión (v${appUpdateState.versionName}).", style = MaterialTheme.typography.bodySmall, color = ContigoColors.SageLeaf)
                }
                is AppUpdateUiState.Available -> {
                    Surface(color = ContigoColors.BlushTint, shape = RoundedCornerShape(14.dp), modifier = Modifier.fillMaxWidth()) {
                        Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                            Text("Nueva versión v${appUpdateState.manifest.versionName} disponible", style = MaterialTheme.typography.titleSmall, color = ContigoColors.TerracottaDeep)
                            if (appUpdateState.manifest.releaseNotes.isNotBlank()) {
                                Text(appUpdateState.manifest.releaseNotes, style = MaterialTheme.typography.bodySmall)
                            }
                            Button(
                                onClick = onDownloadAndInstallUpdate,
                                colors = ButtonDefaults.buttonColors(containerColor = ContigoColors.Terracotta),
                                shape = RoundedCornerShape(12.dp)
                            ) {
                                Text("Descargar e instalar ahora")
                            }
                        }
                    }
                }
                is AppUpdateUiState.Downloading -> {
                    Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                        Text("Descargando v${appUpdateState.manifest.versionName}: ${appUpdateState.progress}%", style = MaterialTheme.typography.bodySmall)
                        LinearProgressIndicator(
                            progress = { appUpdateState.progress / 100f },
                            color = ContigoColors.Terracotta,
                            modifier = Modifier.fillMaxWidth()
                        )
                    }
                }
                is AppUpdateUiState.NeedsInstallPermission -> {
                    Surface(color = ContigoColors.WarmGoldSoft, shape = RoundedCornerShape(14.dp), modifier = Modifier.fillMaxWidth()) {
                        Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                            Text("Falta permiso de Android para actualizar desde la app.", style = MaterialTheme.typography.bodySmall)
                            Button(
                                onClick = onOpenInstallPermissionSettings,
                                colors = ButtonDefaults.buttonColors(containerColor = ContigoColors.Terracotta),
                                shape = RoundedCornerShape(12.dp)
                            ) {
                                Text("Permitir actualizaciones de Contigo")
                            }
                        }
                    }
                }
                is AppUpdateUiState.ReadyToInstall -> {
                    Button(
                        onClick = onDownloadAndInstallUpdate,
                        colors = ButtonDefaults.buttonColors(containerColor = ContigoColors.SageLeaf),
                        shape = RoundedCornerShape(12.dp)
                    ) {
                        Text("Instalar v${appUpdateState.manifest.versionName}")
                    }
                }
                is AppUpdateUiState.Error -> {
                    Text(appUpdateState.message, style = MaterialTheme.typography.bodySmall, color = ContigoColors.TerracottaDeep)
                }
                AppUpdateUiState.Idle -> Unit
            }

            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                OutlinedButton(
                    onClick = {
                        onSaveUpdateSettings(autoUpdateEnabled, updateRepo, updateManifestUrl, updateToken)
                        onCheckForUpdate()
                    },
                    shape = RoundedCornerShape(12.dp)
                ) {
                    Text("Buscar actualización")
                }
                TextButton(onClick = { showAdvancedUpdate = !showAdvancedUpdate }) {
                    Text(if (showAdvancedUpdate) "Ocultar origen" else "Origen / Repo")
                }
            }

            if (showAdvancedUpdate) {
                OutlinedTextField(
                    value = updateRepo,
                    onValueChange = { updateRepo = it },
                    label = { Text("Repositorio GitHub (usuario/repo)") },
                    placeholder = { Text("ej. kyarah8-ops/contigo-pareja") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
                OutlinedTextField(
                    value = updateManifestUrl,
                    onValueChange = { updateManifestUrl = it },
                    label = { Text("URL directa de version.json (opcional)") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
                OutlinedTextField(
                    value = updateToken,
                    onValueChange = { updateToken = it },
                    label = { Text("Token de lectura GitHub (solo si el repo es privado)") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
            }

            Spacer(modifier = Modifier.height(6.dp))
            Button(
                onClick = {
                    onSaveUpdateSettings(autoUpdateEnabled, updateRepo, updateManifestUrl, updateToken)
                    onSaveSettings(
                        coupleCode, partnerAName, partnerBName, startIso, title,
                        supabaseUrl, supabaseKey, dailyEnabled, dailyHour, 30, annivEnabled
                    )
                    onDismiss()
                },
                shape = RoundedCornerShape(16.dp),
                colors = ButtonDefaults.buttonColors(containerColor = ContigoColors.Terracotta),
                modifier = Modifier
                    .fillMaxWidth()
                    .height(50.dp)
            ) {
                Text("Guardar cambios")
            }
            Spacer(modifier = Modifier.height(20.dp))
        }
    }
}
