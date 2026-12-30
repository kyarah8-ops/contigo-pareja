package com.contigo.pareja.ui.screens

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Cloud
import androidx.compose.material.icons.filled.Favorite
import androidx.compose.material.icons.filled.Key
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.contigo.pareja.domain.InviteCodeCodec
import com.contigo.pareja.model.ContigoState
import com.contigo.pareja.model.PartnerRole
import com.contigo.pareja.ui.components.DatePickerField
import com.contigo.pareja.ui.components.EditorialCard
import com.contigo.pareja.ui.components.GradientHeroCard
import com.contigo.pareja.ui.theme.ContigoColors

@Composable
fun OnboardingScreen(
    state: ContigoState,
    defaultSupabaseUrl: String,
    defaultSupabaseKey: String,
    onCreateSpace: (
        partnerA: String,
        partnerB: String,
        activeRole: PartnerRole,
        startIso: String,
        title: String,
        code: String,
        url: String,
        key: String
    ) -> Unit,
    onJoinInvite: (rawText: String, myRole: PartnerRole) -> Boolean
) {
    var joinMode by remember { mutableStateOf(false) }

    var partnerAName by remember { mutableStateOf(state.profile.partnerAName) }
    var partnerBName by remember { mutableStateOf(state.profile.partnerBName) }
    var activeRole by remember { mutableStateOf(PartnerRole.PARTNER_A) }
    var anniversaryIso by remember { mutableStateOf(state.profile.relationshipStartIso) }
    var anniversaryTitle by remember { mutableStateOf(state.profile.relationshipTitle) }
    var coupleCode by remember {
        mutableStateOf(state.profile.coupleCode.ifBlank { InviteCodeCodec.generateCoupleCode() })
    }
    var showCloudFields by remember { mutableStateOf(false) }
    var supabaseUrl by remember { mutableStateOf(defaultSupabaseUrl) }
    var supabaseKey by remember { mutableStateOf(defaultSupabaseKey) }

    var inviteInput by remember { mutableStateOf("") }
    var inviteError by remember { mutableStateOf<String?>(null) }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(ContigoColors.CreamCanvas)
            .verticalScroll(rememberScrollState())
            .padding(horizontal = 20.dp, vertical = 28.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        GradientHeroCard {
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                Icon(Icons.Filled.Favorite, contentDescription = null, tint = androidx.compose.ui.graphics.Color.White)
                Text(
                    text = "CONTIGO • NUESTRO ESPACIO",
                    style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                    color = androidx.compose.ui.graphics.Color.White.copy(alpha = 0.9f)
                )
            }
            Spacer(modifier = Modifier.height(10.dp))
            Text(
                text = "Cuiden su amor todos los días",
                style = MaterialTheme.typography.displaySmall,
                color = androidx.compose.ui.graphics.Color.White
            )
            Spacer(modifier = Modifier.height(6.dp))
            Text(
                text = "Comunicación con calma, juegos para reír juntos, citas inolvidables y recordatorios de sus fechas especiales.",
                style = MaterialTheme.typography.bodyMedium,
                color = androidx.compose.ui.graphics.Color.White.copy(alpha = 0.92f)
            )
        }

        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            FilterChip(
                selected = !joinMode,
                onClick = { joinMode = false },
                label = { Text("Crear nuestro espacio") },
                colors = FilterChipDefaults.filterChipColors(
                    selectedContainerColor = ContigoColors.Terracotta,
                    selectedLabelColor = androidx.compose.ui.graphics.Color.White
                ),
                modifier = Modifier.weight(1f)
            )
            FilterChip(
                selected = joinMode,
                onClick = { joinMode = true },
                label = { Text("Tengo invitación") },
                colors = FilterChipDefaults.filterChipColors(
                    selectedContainerColor = ContigoColors.Terracotta,
                    selectedLabelColor = androidx.compose.ui.graphics.Color.White
                ),
                modifier = Modifier.weight(1f)
            )
        }

        if (!joinMode) {
            EditorialCard {
                Text("1. Sus nombres", style = MaterialTheme.typography.titleLarge)
                Spacer(modifier = Modifier.height(10.dp))
                OutlinedTextField(
                    value = partnerAName,
                    onValueChange = { partnerAName = it },
                    label = { Text("Tu nombre o apodo (Esposa)") },
                    singleLine = true,
                    shape = RoundedCornerShape(14.dp),
                    modifier = Modifier.fillMaxWidth()
                )
                Spacer(modifier = Modifier.height(10.dp))
                OutlinedTextField(
                    value = partnerBName,
                    onValueChange = { partnerBName = it },
                    label = { Text("Nombre de tu esposo") },
                    singleLine = true,
                    shape = RoundedCornerShape(14.dp),
                    modifier = Modifier.fillMaxWidth()
                )

                Spacer(modifier = Modifier.height(14.dp))
                Text("¿Quién usará este teléfono?", style = MaterialTheme.typography.titleSmall)
                Spacer(modifier = Modifier.height(6.dp))
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    FilterChip(
                        selected = activeRole == PartnerRole.PARTNER_A,
                        onClick = { activeRole = PartnerRole.PARTNER_A },
                        label = { Text(partnerAName.ifBlank { "Esposa" }) }
                    )
                    FilterChip(
                        selected = activeRole == PartnerRole.PARTNER_B,
                        onClick = { activeRole = PartnerRole.PARTNER_B },
                        label = { Text(partnerBName.ifBlank { "Esposo" }) }
                    )
                }

                Spacer(modifier = Modifier.height(16.dp))
                Text("2. Su fecha de aniversario", style = MaterialTheme.typography.titleLarge)
                Spacer(modifier = Modifier.height(10.dp))
                DatePickerField(
                    label = "Fecha especial principal",
                    dateIso = anniversaryIso,
                    onDateSelected = { anniversaryIso = it }
                )
                Spacer(modifier = Modifier.height(10.dp))
                OutlinedTextField(
                    value = anniversaryTitle,
                    onValueChange = { anniversaryTitle = it },
                    label = { Text("Título (ej. Nuestro aniversario de bodas)") },
                    singleLine = true,
                    shape = RoundedCornerShape(14.dp),
                    modifier = Modifier.fillMaxWidth()
                )

                Spacer(modifier = Modifier.height(16.dp))
                Text("3. Código privado de pareja", style = MaterialTheme.typography.titleLarge)
                Spacer(modifier = Modifier.height(4.dp))
                Text(
                    "Con este código compartirán su espacio entre ambos celulares.",
                    style = MaterialTheme.typography.bodySmall
                )
                Spacer(modifier = Modifier.height(8.dp))
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    OutlinedTextField(
                        value = coupleCode,
                        onValueChange = { coupleCode = it.uppercase() },
                        label = { Text("Código") },
                        singleLine = true,
                        leadingIcon = { Icon(Icons.Filled.Key, contentDescription = null) },
                        shape = RoundedCornerShape(14.dp),
                        modifier = Modifier.weight(1f)
                    )
                    TextButton(onClick = { coupleCode = InviteCodeCodec.generateCoupleCode() }) {
                        Text("Nuevo")
                    }
                }

                Spacer(modifier = Modifier.height(8.dp))
                TextButton(onClick = { showCloudFields = !showCloudFields }) {
                    Icon(Icons.Filled.Cloud, contentDescription = null, modifier = Modifier.padding(end = 6.dp))
                    Text(
                        if (showCloudFields) "Ocultar configuración de Supabase"
                        else "Configurar nube Supabase ahora (opcional)"
                    )
                }

                AnimatedVisibility(visible = showCloudFields) {
                    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        Text(
                            "Pueden empezar hoy mismo en modo local y conectar Supabase después desde Ajustes.",
                            style = MaterialTheme.typography.bodySmall
                        )
                        OutlinedTextField(
                            value = supabaseUrl,
                            onValueChange = { supabaseUrl = it },
                            label = { Text("Supabase Project URL (https://...)") },
                            singleLine = true,
                            shape = RoundedCornerShape(14.dp),
                            modifier = Modifier.fillMaxWidth()
                        )
                        OutlinedTextField(
                            value = supabaseKey,
                            onValueChange = { supabaseKey = it },
                            label = { Text("Supabase Anon Key") },
                            singleLine = true,
                            shape = RoundedCornerShape(14.dp),
                            modifier = Modifier.fillMaxWidth()
                        )
                    }
                }
            }

            Button(
                onClick = {
                    onCreateSpace(
                        partnerAName,
                        partnerBName,
                        activeRole,
                        anniversaryIso,
                        anniversaryTitle,
                        coupleCode,
                        supabaseUrl,
                        supabaseKey
                    )
                },
                shape = RoundedCornerShape(18.dp),
                colors = ButtonDefaults.buttonColors(containerColor = ContigoColors.Terracotta),
                modifier = Modifier
                    .fillMaxWidth()
                    .height(54.dp)
            ) {
                Text("Comenzar juntos", style = MaterialTheme.typography.titleMedium, color = androidx.compose.ui.graphics.Color.White)
            }
        } else {
            EditorialCard {
                Text("Unirse al espacio de tu pareja", style = MaterialTheme.typography.titleLarge)
                Spacer(modifier = Modifier.height(6.dp))
                Text(
                    "Pega el mensaje completo de invitación que te enviaron por WhatsApp (o escribe el código de pareja).",
                    style = MaterialTheme.typography.bodyMedium
                )
                Spacer(modifier = Modifier.height(12.dp))
                OutlinedTextField(
                    value = inviteInput,
                    onValueChange = {
                        inviteInput = it
                        inviteError = null
                    },
                    label = { Text("Mensaje de invitación o código (ej. AMOR-4K8P)") },
                    minLines = 3,
                    maxLines = 6,
                    shape = RoundedCornerShape(14.dp),
                    modifier = Modifier.fillMaxWidth()
                )
                if (!inviteError.isNullOrBlank()) {
                    Spacer(modifier = Modifier.height(6.dp))
                    Text(
                        text = inviteError!!,
                        style = MaterialTheme.typography.bodySmall,
                        color = ContigoColors.TerracottaDeep
                    )
                }
                Spacer(modifier = Modifier.height(12.dp))
                Text("¿Quién eres en este teléfono?", style = MaterialTheme.typography.titleSmall)
                Spacer(modifier = Modifier.height(6.dp))
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    FilterChip(
                        selected = activeRole == PartnerRole.PARTNER_B,
                        onClick = { activeRole = PartnerRole.PARTNER_B },
                        label = { Text("Esposo") }
                    )
                    FilterChip(
                        selected = activeRole == PartnerRole.PARTNER_A,
                        onClick = { activeRole = PartnerRole.PARTNER_A },
                        label = { Text("Esposa") }
                    )
                }
                Spacer(modifier = Modifier.height(14.dp))
                OutlinedButton(
                    onClick = {
                        val ok = onJoinInvite(inviteInput, activeRole)
                        if (!ok) {
                            inviteError = "No se reconoció el código. Pega el texto CONTIGO-V1:... completo o un código sin espacios."
                        }
                    },
                    shape = RoundedCornerShape(16.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(50.dp)
                ) {
                    Text("Entrar a nuestro espacio", color = ContigoColors.Terracotta)
                }
            }
        }
    }
}
