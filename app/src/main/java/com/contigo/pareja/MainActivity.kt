package com.contigo.pareja

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Cake
import androidx.compose.material.icons.filled.Casino
import androidx.compose.material.icons.filled.Favorite
import androidx.compose.material.icons.filled.Forum
import androidx.compose.material.icons.filled.Home
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.NavigationBarItemDefaults
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.unit.dp
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.LocalLifecycleOwner
import androidx.lifecycle.viewmodel.compose.viewModel
import com.contigo.pareja.ui.AppUpdateUiState
import com.contigo.pareja.ui.ContigoViewModel
import com.contigo.pareja.ui.screens.AnniversaryScreen
import com.contigo.pareja.ui.screens.CommunicationScreen
import com.contigo.pareja.ui.screens.CoupleSyncSheet
import com.contigo.pareja.ui.screens.DatesScreen
import com.contigo.pareja.ui.screens.GamesScreen
import com.contigo.pareja.ui.screens.HomeScreen
import com.contigo.pareja.ui.screens.OnboardingScreen
import com.contigo.pareja.ui.theme.ContigoColors
import com.contigo.pareja.ui.theme.ContigoTheme

private enum class MainTab(val label: String, val icon: ImageVector) {
    HOME("Inicio", Icons.Filled.Home),
    CONNECT("Conectar", Icons.Filled.Forum),
    GAMES("Juegos", Icons.Filled.Casino),
    DATES("Citas", Icons.Filled.Favorite),
    ANNIVERSARY("Fechas", Icons.Filled.Cake)
}

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        setContent {
            ContigoTheme {
                ContigoAppRoot()
            }
        }
    }
}

@Composable
private fun ContigoAppRoot(viewModel: ContigoViewModel = viewModel()) {
    val state by viewModel.state.collectAsState()
    val syncFeedback by viewModel.syncFeedback.collectAsState()
    val toastMessage by viewModel.toastMessage.collectAsState()
    val connectionTestMessage by viewModel.connectionTestMessage.collectAsState()
    val appUpdateState by viewModel.appUpdateState.collectAsState()
    val updatePromptDismissed by viewModel.updatePromptDismissed.collectAsState()

    val snackbarHostState = remember { SnackbarHostState() }
    var currentTab by rememberSaveable { mutableStateOf(MainTab.HOME) }
    var showSyncSheet by remember { mutableStateOf(false) }

    val lifecycleOwner = LocalLifecycleOwner.current
    DisposableEffect(lifecycleOwner) {
        val observer = LifecycleEventObserver { _, event ->
            if (event == Lifecycle.Event.ON_RESUME) {
                viewModel.retryPendingInstallIfAllowed()
            }
        }
        lifecycleOwner.lifecycle.addObserver(observer)
        onDispose { lifecycleOwner.lifecycle.removeObserver(observer) }
    }

    LaunchedEffect(toastMessage) {
        val msg = toastMessage
        if (!msg.isNullOrBlank()) {
            snackbarHostState.showSnackbar(msg)
            viewModel.consumeToast()
        }
    }

    Scaffold(
        containerColor = ContigoColors.CreamCanvas,
        snackbarHost = { SnackbarHost(hostState = snackbarHostState) },
        bottomBar = {
            if (state.localPrefs.onboardingCompleted) {
                NavigationBar(
                    containerColor = ContigoColors.PureCard
                ) {
                    MainTab.entries.forEach { tab ->
                        NavigationBarItem(
                            selected = currentTab == tab,
                            onClick = { currentTab = tab },
                            icon = { Icon(tab.icon, contentDescription = tab.label) },
                            label = { Text(tab.label, style = MaterialTheme.typography.labelSmall) },
                            colors = NavigationBarItemDefaults.colors(
                                selectedIconColor = ContigoColors.Terracotta,
                                selectedTextColor = ContigoColors.TerracottaDeep,
                                indicatorColor = ContigoColors.BlushTint,
                                unselectedIconColor = ContigoColors.MutedCocoa,
                                unselectedTextColor = ContigoColors.MutedCocoa
                            )
                        )
                    }
                }
            }
        }
    ) { innerPadding ->
        Box(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding)
        ) {
            if (!state.localPrefs.onboardingCompleted) {
                OnboardingScreen(
                    state = state,
                    defaultSupabaseUrl = viewModel.effectiveSupabaseUrl(),
                    defaultSupabaseKey = viewModel.effectiveSupabaseKey(),
                    onCreateSpace = viewModel::completeOnboarding,
                    onJoinInvite = viewModel::joinWithInviteText
                )
            } else {
                when (currentTab) {
                    MainTab.HOME -> HomeScreen(
                        state = state,
                        syncFeedback = syncFeedback,
                        onOpenSyncSettings = {
                            viewModel.clearConnectionMessage()
                            showSyncSheet = true
                        },
                        onSwitchRole = viewModel::switchRole,
                        onSaveCheckIn = viewModel::saveTodayCheckIn,
                        onSendHug = viewModel::sendVirtualHug,
                        onSaveDailyQuestion = viewModel::saveDailyQuestionAnswer,
                        onGoToAnniversary = { currentTab = MainTab.ANNIVERSARY }
                    )

                    MainTab.CONNECT -> CommunicationScreen(
                        state = state,
                        onAddMessage = viewModel::addCommunicationMessage,
                        onUpdateMessage = viewModel::updateMessageStatusAndReply,
                        onDeleteMessage = viewModel::deleteMessage,
                        onAddAgreement = viewModel::addAgreement,
                        onToggleAgreement = viewModel::toggleAgreementAccepted,
                        onDeleteAgreement = viewModel::deleteAgreement
                    )

                    MainTab.GAMES -> GamesScreen(
                        state = state,
                        onToggleCardFavorite = viewModel::toggleCardFavorite,
                        onSaveCardNote = viewModel::saveCardNote,
                        onAddCustomCard = viewModel::addCustomGameCard,
                        onCompleteTruthOrDare = viewModel::markTruthOrDareCompleted,
                        onAddCustomTruthOrDare = viewModel::addCustomTruthOrDare,
                        onAnswerQuiz = viewModel::answerQuizQuestion,
                        onAddCustomQuiz = viewModel::addCustomQuizQuestion
                    )

                    MainTab.DATES -> DatesScreen(
                        state = state,
                        onAddDatePlan = viewModel::addDatePlan,
                        onScheduleDatePlan = viewModel::scheduleDatePlan,
                        onUpvoteDatePlan = viewModel::upvoteDatePlan,
                        onConvertDateToMemory = viewModel::convertDateToMemory,
                        onDeleteDatePlan = viewModel::deleteDatePlan
                    )

                    MainTab.ANNIVERSARY -> AnniversaryScreen(
                        state = state,
                        onAddSpecialDate = viewModel::addSpecialDate,
                        onUpdateGiftIdea = viewModel::updateSpecialDateIdea,
                        onDeleteSpecialDate = viewModel::deleteSpecialDate,
                        onOpenReminderSettings = {
                            viewModel.clearConnectionMessage()
                            showSyncSheet = true
                        },
                        onNotifyTestSent = { viewModel.showToast("Notificación de prueba enviada") }
                    )
                }
            }
        }
    }

    if (showSyncSheet) {
        CoupleSyncSheet(
            state = state,
            syncFeedback = syncFeedback,
            effectiveUrl = viewModel.effectiveSupabaseUrl(),
            effectiveKey = viewModel.effectiveSupabaseKey(),
            effectiveUpdateRepo = viewModel.effectiveUpdateRepo(),
            effectiveUpdateManifestUrl = viewModel.effectiveUpdateManifestUrl(),
            appUpdateState = appUpdateState,
            connectionTestMessage = connectionTestMessage,
            onDismiss = { showSyncSheet = false },
            onSwitchRole = viewModel::switchRole,
            onSaveSettings = viewModel::saveSettings,
            onSaveUpdateSettings = viewModel::saveUpdateSettings,
            onCheckForUpdate = { viewModel.checkForAppUpdate(manual = true) },
            onDownloadAndInstallUpdate = viewModel::downloadAndInstallUpdate,
            onOpenInstallPermissionSettings = viewModel::openInstallPermissionSettings,
            onTestConnection = viewModel::testCloudConnection,
            onSyncNow = { viewModel.syncNow(fullPull = true) },
            onJoinWithInvite = viewModel::joinWithInviteText,
            onExportBackupJson = viewModel::exportBackupJson,
            onImportBackupJson = viewModel::importBackupJson,
            onShowMessage = viewModel::showToast
        )
    }

    if (!showSyncSheet && !updatePromptDismissed) {
        AutoUpdatePromptDialog(
            updateState = appUpdateState,
            onDownloadAndInstall = viewModel::downloadAndInstallUpdate,
            onOpenInstallSettings = viewModel::openInstallPermissionSettings,
            onDismiss = viewModel::dismissUpdatePrompt
        )
    }
}

@Composable
private fun AutoUpdatePromptDialog(
    updateState: AppUpdateUiState,
    onDownloadAndInstall: () -> Unit,
    onOpenInstallSettings: () -> Unit,
    onDismiss: () -> Unit
) {
    when (updateState) {
        is AppUpdateUiState.Available -> {
            AlertDialog(
                onDismissRequest = onDismiss,
                title = { Text("Nueva versión v${updateState.manifest.versionName}", style = MaterialTheme.typography.headlineSmall) },
                text = {
                    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        Text(
                            "Hay una actualización lista para Contigo. Se instalará encima de tu app actual sin borrar ninguno de tus recuerdos ni datos.",
                            style = MaterialTheme.typography.bodyMedium
                        )
                        if (updateState.manifest.releaseNotes.isNotBlank()) {
                            Text(updateState.manifest.releaseNotes, style = MaterialTheme.typography.bodySmall)
                        }
                    }
                },
                confirmButton = {
                    Button(
                        onClick = onDownloadAndInstall,
                        colors = ButtonDefaults.buttonColors(containerColor = ContigoColors.Terracotta),
                        shape = RoundedCornerShape(12.dp)
                    ) {
                        Text("Actualizar ahora")
                    }
                },
                dismissButton = {
                    TextButton(onClick = onDismiss) { Text("Después") }
                }
            )
        }
        is AppUpdateUiState.Downloading -> {
            AlertDialog(
                onDismissRequest = {},
                title = { Text("Descargando v${updateState.manifest.versionName}", style = MaterialTheme.typography.headlineSmall) },
                text = {
                    Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                        Text("Progreso: ${updateState.progress}%", style = MaterialTheme.typography.bodyMedium)
                        LinearProgressIndicator(
                            progress = { updateState.progress / 100f },
                            color = ContigoColors.Terracotta,
                            modifier = Modifier.fillMaxWidth()
                        )
                    }
                },
                confirmButton = {}
            )
        }
        is AppUpdateUiState.NeedsInstallPermission -> {
            AlertDialog(
                onDismissRequest = onDismiss,
                title = { Text("Autorizar actualización", style = MaterialTheme.typography.headlineSmall) },
                text = {
                    Text(
                        "Para instalar futuras versiones directamente desde Contigo sin ir al navegador, activa una sola vez el permiso “Instalar aplicaciones desconocidas” para Contigo.",
                        style = MaterialTheme.typography.bodyMedium
                    )
                },
                confirmButton = {
                    Button(
                        onClick = onOpenInstallSettings,
                        colors = ButtonDefaults.buttonColors(containerColor = ContigoColors.Terracotta),
                        shape = RoundedCornerShape(12.dp)
                    ) {
                        Text("Ir a Ajustes")
                    }
                },
                dismissButton = {
                    TextButton(onClick = onDismiss) { Text("Cancelar") }
                }
            )
        }
        is AppUpdateUiState.ReadyToInstall -> {
            AlertDialog(
                onDismissRequest = onDismiss,
                title = { Text("Lista para instalar", style = MaterialTheme.typography.headlineSmall) },
                text = {
                    Text("Toca “Instalar” para aplicar la versión v${updateState.manifest.versionName}.")
                },
                confirmButton = {
                    Button(
                        onClick = onDownloadAndInstall,
                        colors = ButtonDefaults.buttonColors(containerColor = ContigoColors.SageLeaf),
                        shape = RoundedCornerShape(12.dp)
                    ) {
                        Text("Instalar")
                    }
                },
                dismissButton = {
                    TextButton(onClick = onDismiss) { Text("Cerrar") }
                }
            )
        }
        else -> Unit
    }
}
