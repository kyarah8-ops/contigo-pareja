package com.contigo.pareja.ui

import android.app.Application
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.contigo.pareja.BuildConfig
import com.contigo.pareja.ContigoApplication
import com.contigo.pareja.data.CloudSyncResult
import com.contigo.pareja.domain.ApkDownloadResult
import com.contigo.pareja.domain.AppUpdateCheckResult
import com.contigo.pareja.domain.AppUpdateManager
import com.contigo.pareja.domain.AppUpdateManifest
import com.contigo.pareja.domain.CoupleInvitePayload
import com.contigo.pareja.domain.InviteCodeCodec
import com.contigo.pareja.model.ContigoState
import com.contigo.pareja.model.DateBudget
import com.contigo.pareja.model.DateEnergy
import com.contigo.pareja.model.DatePlace
import com.contigo.pareja.model.DatePlanStatus
import com.contigo.pareja.model.GameCardCategory
import com.contigo.pareja.model.MessageCategory
import com.contigo.pareja.model.MessageStatus
import com.contigo.pareja.model.MoodType
import com.contigo.pareja.model.PartnerRole
import com.contigo.pareja.model.SpecialDateCategory
import com.contigo.pareja.model.SyncFeedback
import com.contigo.pareja.model.TruthOrDareIntensity
import com.contigo.pareja.model.TruthOrDareType
import com.contigo.pareja.notifications.ReminderScheduler
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch
import java.io.File

sealed class AppUpdateUiState {
    data object Idle : AppUpdateUiState()
    data object Checking : AppUpdateUiState()
    data class UpToDate(val versionName: String) : AppUpdateUiState()
    data class Available(val manifest: AppUpdateManifest) : AppUpdateUiState()
    data class Downloading(val manifest: AppUpdateManifest, val progress: Int) : AppUpdateUiState()
    data class NeedsInstallPermission(val manifest: AppUpdateManifest, val apkFile: File) : AppUpdateUiState()
    data class ReadyToInstall(val manifest: AppUpdateManifest, val apkFile: File) : AppUpdateUiState()
    data class Error(val message: String) : AppUpdateUiState()
}

class ContigoViewModel(application: Application) : AndroidViewModel(application) {

    private val repo = (application as ContigoApplication).repository
    private val updateManager = AppUpdateManager()

    val state: StateFlow<ContigoState> = repo.state
    val syncFeedback: StateFlow<SyncFeedback> = repo.syncFeedback

    private val _toastMessage = MutableStateFlow<String?>(null)
    val toastMessage: StateFlow<String?> = _toastMessage.asStateFlow()

    private val _connectionTestMessage = MutableStateFlow<String?>(null)
    val connectionTestMessage: StateFlow<String?> = _connectionTestMessage.asStateFlow()

    private val _appUpdateState = MutableStateFlow<AppUpdateUiState>(AppUpdateUiState.Idle)
    val appUpdateState: StateFlow<AppUpdateUiState> = _appUpdateState.asStateFlow()

    private val _updatePromptDismissed = MutableStateFlow(false)
    val updatePromptDismissed: StateFlow<Boolean> = _updatePromptDismissed.asStateFlow()

    init {
        viewModelScope.launch {
            if (state.value.localPrefs.autoUpdateCheckEnabled) {
                checkForAppUpdate(manual = false)
            }
        }
        viewModelScope.launch {
            while (isActive) {
                if (state.value.localPrefs.onboardingCompleted && repo.hasCloudConfig()) {
                    repo.syncNow()
                }
                delay(15_000L)
            }
        }
    }

    fun consumeToast() {
        _toastMessage.value = null
    }

    fun clearConnectionMessage() {
        _connectionTestMessage.value = null
    }

    fun showToast(msg: String) {
        _toastMessage.value = msg
    }

    fun effectiveSupabaseUrl(): String = repo.effectiveSupabaseUrl()
    fun effectiveSupabaseKey(): String = repo.effectiveSupabaseKey()
    fun effectiveUpdateRepo(): String = repo.effectiveUpdateRepo()
    fun effectiveUpdateManifestUrl(): String = repo.effectiveUpdateManifestUrl()
    fun hasCloudConfig(): Boolean = repo.hasCloudConfig()

    fun dismissUpdatePrompt() {
        _updatePromptDismissed.value = true
    }

    fun checkForAppUpdate(manual: Boolean = true) {
        val prefs = state.value.localPrefs
        val repoSlug = repo.effectiveUpdateRepo(prefs)
        val manifestUrl = repo.effectiveUpdateManifestUrl(prefs)
        if (!manual && repoSlug.isBlank() && manifestUrl.isBlank()) return

        viewModelScope.launch {
            if (manual) _updatePromptDismissed.value = false
            _appUpdateState.value = AppUpdateUiState.Checking
            val result = updateManager.checkForUpdate(
                currentVersionCode = BuildConfig.VERSION_CODE,
                manifestUrl = manifestUrl,
                githubRepo = repoSlug,
                githubToken = prefs.updateGithubToken
            )
            _appUpdateState.value = when (result) {
                is AppUpdateCheckResult.UpdateAvailable -> {
                    _updatePromptDismissed.value = false
                    AppUpdateUiState.Available(result.manifest)
                }
                is AppUpdateCheckResult.UpToDate -> {
                    if (manual) _toastMessage.value = "Ya tienes la última versión (${BuildConfig.VERSION_NAME})"
                    AppUpdateUiState.UpToDate(BuildConfig.VERSION_NAME)
                }
                is AppUpdateCheckResult.Error -> {
                    if (manual) AppUpdateUiState.Error(result.message) else AppUpdateUiState.Idle
                }
            }
        }
    }

    fun downloadAndInstallUpdate() {
        val manifest = when (val current = _appUpdateState.value) {
            is AppUpdateUiState.Available -> current.manifest
            is AppUpdateUiState.NeedsInstallPermission -> current.manifest
            is AppUpdateUiState.ReadyToInstall -> {
                installDownloadedFile(current.manifest, current.apkFile)
                return
            }
            else -> return
        }

        val prefs = state.value.localPrefs
        viewModelScope.launch {
            _appUpdateState.value = AppUpdateUiState.Downloading(manifest, 0)
            val result = updateManager.downloadApk(
                context = getApplication(),
                apkUrl = manifest.apkUrl,
                githubToken = prefs.updateGithubToken,
                onProgress = { pct ->
                    _appUpdateState.value = AppUpdateUiState.Downloading(manifest, pct)
                }
            )
            when (result) {
                is ApkDownloadResult.Downloaded -> installDownloadedFile(manifest, result.file)
                is ApkDownloadResult.Error -> {
                    _appUpdateState.value = AppUpdateUiState.Error(result.message)
                    _toastMessage.value = result.message
                }
            }
        }
    }

    fun retryPendingInstallIfAllowed() {
        val current = _appUpdateState.value
        if (current is AppUpdateUiState.NeedsInstallPermission) {
            installDownloadedFile(current.manifest, current.apkFile)
        }
    }

    fun openInstallPermissionSettings() {
        AppUpdateManager.openInstallPermissionSettings(getApplication())
    }

    private fun installDownloadedFile(manifest: AppUpdateManifest, file: File) {
        val ctx = getApplication<Application>()
        if (!AppUpdateManager.canRequestPackageInstalls(ctx)) {
            _appUpdateState.value = AppUpdateUiState.NeedsInstallPermission(manifest, file)
            return
        }
        _appUpdateState.value = AppUpdateUiState.ReadyToInstall(manifest, file)
        val launched = AppUpdateManager.launchApkInstaller(ctx, file)
        if (!launched) {
            _appUpdateState.value = AppUpdateUiState.Error("No se pudo abrir el instalador de Android.")
        }
    }

    fun saveUpdateSettings(
        autoUpdateEnabled: Boolean,
        githubRepo: String,
        manifestUrl: String,
        githubToken: String
    ) {
        viewModelScope.launch {
            repo.updateAppUpdatePrefs(autoUpdateEnabled, githubRepo, manifestUrl, githubToken)
            _toastMessage.value = "Preferencias de actualización guardadas"
        }
    }

    fun completeOnboarding(
        partnerAName: String,
        partnerBName: String,
        activeRole: PartnerRole,
        relationshipStartIso: String,
        relationshipTitle: String,
        coupleCode: String,
        supabaseUrl: String,
        supabaseAnonKey: String
    ) {
        viewModelScope.launch {
            repo.completeOnboarding(
                partnerAName = partnerAName,
                partnerBName = partnerBName,
                activeRole = activeRole,
                relationshipStartIso = relationshipStartIso,
                relationshipTitle = relationshipTitle,
                coupleCodeInput = coupleCode,
                supabaseUrl = supabaseUrl,
                supabaseAnonKey = supabaseAnonKey
            )
            ReminderScheduler.triggerImmediateCheck(getApplication())
            _toastMessage.value = "¡Bienvenidos a Contigo!"
        }
    }

    fun joinWithInviteText(rawText: String, myRole: PartnerRole): Boolean {
        val decoded: CoupleInvitePayload? = InviteCodeCodec.decodeInviteToken(rawText)
        if (decoded != null) {
            viewModelScope.launch {
                repo.joinViaInvite(decoded, myRole)
                ReminderScheduler.triggerImmediateCheck(getApplication())
                _toastMessage.value = "¡Conectados al espacio ${decoded.coupleCode}!"
            }
            return true
        }
        val normalized = InviteCodeCodec.normalizeCode(rawText)
        if (normalized.length >= 4 && !rawText.contains(" ")) {
            viewModelScope.launch {
                repo.joinViaInvite(
                    CoupleInvitePayload(
                        coupleCode = normalized,
                        partnerAName = "",
                        partnerBName = "",
                        relationshipStartIso = "",
                        relationshipTitle = ""
                    ),
                    myRole
                )
                _toastMessage.value = "Código $normalized guardado"
            }
            return true
        }
        return false
    }

    fun switchRole(role: PartnerRole) {
        viewModelScope.launch {
            repo.switchActiveRole(role)
            val name = state.value.profile.nameFor(role)
            _toastMessage.value = "Perfil activo: $name"
        }
    }

    fun saveSettings(
        coupleCode: String,
        partnerAName: String,
        partnerBName: String,
        relationshipStartIso: String,
        relationshipTitle: String,
        supabaseUrl: String,
        supabaseAnonKey: String,
        dailyReminderEnabled: Boolean,
        dailyReminderHour: Int,
        dailyReminderMinute: Int,
        anniversaryNotificationsEnabled: Boolean
    ) {
        viewModelScope.launch {
            repo.updateCloudAndReminderPrefs(
                coupleCode = coupleCode,
                partnerAName = partnerAName,
                partnerBName = partnerBName,
                relationshipStartIso = relationshipStartIso,
                relationshipTitle = relationshipTitle,
                supabaseUrl = supabaseUrl,
                supabaseAnonKey = supabaseAnonKey,
                dailyReminderEnabled = dailyReminderEnabled,
                dailyReminderHour = dailyReminderHour,
                dailyReminderMinute = dailyReminderMinute,
                anniversaryNotificationsEnabled = anniversaryNotificationsEnabled
            )
            ReminderScheduler.schedulePeriodicChecks(getApplication())
            ReminderScheduler.triggerImmediateCheck(getApplication())
            if (repo.hasCloudConfig()) {
                repo.syncNow(fullPull = true, pushAllLocal = true)
            }
            _toastMessage.value = "Configuración guardada"
        }
    }

    fun testCloudConnection(url: String, anonKey: String) {
        viewModelScope.launch {
            _connectionTestMessage.value = "Probando conexión..."
            when (val res = repo.testCloudConnection(url, anonKey)) {
                is CloudSyncResult.Success -> _connectionTestMessage.value = "✓ ${res.data}"
                is CloudSyncResult.Error -> _connectionTestMessage.value = "✕ ${res.reason}"
            }
        }
    }

    fun syncNow(fullPull: Boolean = false) {
        viewModelScope.launch {
            when (val res = repo.syncNow(fullPull = fullPull, pushAllLocal = false)) {
                is CloudSyncResult.Success -> _toastMessage.value = res.data
                is CloudSyncResult.Error -> _toastMessage.value = res.reason
            }
        }
    }

    fun saveTodayCheckIn(mood: MoodType, loveTankLevel: Int, needToday: String, gratitudeNote: String) {
        viewModelScope.launch {
            repo.saveTodayCheckIn(mood, loveTankLevel, needToday, gratitudeNote)
            _toastMessage.value = "Check-in guardado con cariño"
        }
    }

    fun sendVirtualHug(targetEntryId: String) {
        viewModelScope.launch {
            repo.sendVirtualHug(targetEntryId)
            _toastMessage.value = "Abrazo enviado 💕"
        }
    }

    fun saveDailyQuestionAnswer(dateIso: String, question: String, answer: String) {
        viewModelScope.launch {
            repo.saveDailyQuestionAnswer(dateIso, question, answer)
            _toastMessage.value = "Respuesta compartida"
        }
    }

    fun addCommunicationMessage(
        category: MessageCategory,
        observation: String,
        feeling: String,
        requestOrNote: String
    ) {
        viewModelScope.launch {
            repo.addCommunicationMessage(category, observation, feeling, requestOrNote)
            _toastMessage.value = "Nota agregada al buzón"
        }
    }

    fun updateMessageStatusAndReply(id: String, status: MessageStatus, reply: String) {
        viewModelScope.launch {
            repo.updateMessageStatusAndReply(id, status, reply)
            _toastMessage.value = "Actualizado"
        }
    }

    fun deleteMessage(id: String) {
        viewModelScope.launch { repo.deleteMessage(id) }
    }

    fun addAgreement(title: String, detail: String) {
        viewModelScope.launch {
            repo.addAgreement(title, detail)
            _toastMessage.value = "Acuerdo propuesto"
        }
    }

    fun toggleAgreementAccepted(id: String) {
        viewModelScope.launch { repo.toggleAgreementAccepted(id) }
    }

    fun deleteAgreement(id: String) {
        viewModelScope.launch { repo.deleteAgreement(id) }
    }

    fun addDatePlan(
        title: String,
        description: String,
        budget: DateBudget,
        place: DatePlace,
        energy: DateEnergy,
        status: DatePlanStatus,
        scheduledDateIso: String = "",
        scheduledTime: String = ""
    ) {
        viewModelScope.launch {
            repo.addDatePlan(title, description, budget, place, energy, status, scheduledDateIso, scheduledTime)
            _toastMessage.value = if (status == DatePlanStatus.PLANEADA) "Cita agendada" else "Agregado a la lista de deseos"
        }
    }

    fun scheduleDatePlan(id: String, dateIso: String, time: String) {
        viewModelScope.launch {
            repo.scheduleDatePlan(id, dateIso, time)
            _toastMessage.value = "¡Cita agendada!"
        }
    }

    fun upvoteDatePlan(id: String) {
        viewModelScope.launch { repo.upvoteDatePlan(id) }
    }

    fun convertDateToMemory(id: String, memoryNote: String, rating: Int) {
        viewModelScope.launch {
            repo.convertDateToMemory(id, memoryNote, rating)
            _toastMessage.value = "Guardado en su álbum de recuerdos"
        }
    }

    fun deleteDatePlan(id: String) {
        viewModelScope.launch { repo.deleteDatePlan(id) }
    }

    fun addSpecialDate(
        title: String,
        dateIso: String,
        category: SpecialDateCategory,
        repeatYearly: Boolean,
        giftOrPlanIdea: String,
        remindDaysBefore: List<Int>
    ) {
        viewModelScope.launch {
            repo.addSpecialDate(title, dateIso, category, repeatYearly, giftOrPlanIdea, remindDaysBefore)
            ReminderScheduler.triggerImmediateCheck(getApplication())
            _toastMessage.value = "Fecha especial guardada"
        }
    }

    fun updateSpecialDateIdea(id: String, idea: String) {
        viewModelScope.launch {
            repo.updateSpecialDateIdea(id, idea)
            _toastMessage.value = "Idea actualizada"
        }
    }

    fun deleteSpecialDate(id: String) {
        viewModelScope.launch { repo.deleteSpecialDate(id) }
    }

    fun toggleCardFavorite(id: String) {
        viewModelScope.launch { repo.toggleCardFavorite(id) }
    }

    fun saveCardNote(id: String, note: String) {
        viewModelScope.launch {
            repo.saveCardNote(id, note)
            _toastMessage.value = "Nota de carta guardada"
        }
    }

    fun addCustomGameCard(category: GameCardCategory, question: String) {
        viewModelScope.launch {
            repo.addCustomGameCard(category, question)
            _toastMessage.value = "Carta agregada al mazo"
        }
    }

    fun markTruthOrDareCompleted(id: String) {
        viewModelScope.launch {
            repo.markTruthOrDareCompleted(id)
            _toastMessage.value = "¡Completado! +1 punto de complicidad"
        }
    }

    fun addCustomTruthOrDare(type: TruthOrDareType, intensity: TruthOrDareIntensity, prompt: String) {
        viewModelScope.launch {
            repo.addCustomTruthOrDare(type, intensity, prompt)
            _toastMessage.value = "Carta agregada"
        }
    }

    fun answerQuizQuestion(questionId: String, optionIndex: Int) {
        viewModelScope.launch { repo.answerQuizQuestion(questionId, optionIndex) }
    }

    fun addCustomQuizQuestion(prompt: String, options: List<String>) {
        viewModelScope.launch {
            repo.addCustomQuizQuestion(prompt, options)
            _toastMessage.value = "Pregunta agregada al Quiz"
        }
    }

    fun exportBackupJson(): String = repo.exportBackupJson()

    fun importBackupJson(rawJson: String, onResult: (Boolean) -> Unit) {
        viewModelScope.launch {
            val ok = repo.importBackupJson(rawJson)
            onResult(ok)
            _toastMessage.value = if (ok) "Respaldo restaurado" else "El texto no corresponde a un respaldo válido"
        }
    }
}
