package com.contigo.pareja.data

import android.content.Context
import com.contigo.pareja.BuildConfig
import com.contigo.pareja.domain.CoupleInvitePayload
import com.contigo.pareja.domain.InviteCodeCodec
import com.contigo.pareja.model.CheckInEntry
import com.contigo.pareja.model.CommunicationMessage
import com.contigo.pareja.model.ContigoState
import com.contigo.pareja.model.CoupleAgreement
import com.contigo.pareja.model.CoupleProfile
import com.contigo.pareja.model.DailyQuestionEntry
import com.contigo.pareja.model.DateBudget
import com.contigo.pareja.model.DateEnergy
import com.contigo.pareja.model.DatePlace
import com.contigo.pareja.model.DatePlanItem
import com.contigo.pareja.model.DatePlanStatus
import com.contigo.pareja.model.GameCardCategory
import com.contigo.pareja.model.GamePromptCard
import com.contigo.pareja.model.LocalDevicePrefs
import com.contigo.pareja.model.MessageCategory
import com.contigo.pareja.model.MessageStatus
import com.contigo.pareja.model.MoodType
import com.contigo.pareja.model.PartnerRole
import com.contigo.pareja.model.QuizQuestion
import com.contigo.pareja.model.SpecialDateCategory
import com.contigo.pareja.model.SpecialDateItem
import com.contigo.pareja.model.SyncFeedback
import com.contigo.pareja.model.SyncStatus
import com.contigo.pareja.model.TruthOrDareIntensity
import com.contigo.pareja.model.TruthOrDareItem
import com.contigo.pareja.model.TruthOrDareType
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import kotlinx.serialization.encodeToString
import kotlinx.serialization.json.Json
import java.io.File
import java.time.LocalDate
import java.util.UUID

class ContigoRepository(
    context: Context,
    private val syncClient: SupabaseSyncClient = SupabaseSyncClient()
) {
    private val appContext = context.applicationContext
    private val stateFile = File(appContext.filesDir, "contigo_state_v1.json")
    private val stateTempFile = File(appContext.filesDir, "contigo_state_v1.tmp")
    private val mutex = Mutex()
    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.IO)

    private val json = Json {
        ignoreUnknownKeys = true
        encodeDefaults = true
        prettyPrint = false
    }

    private val _state = MutableStateFlow(loadOrCreateInitialState())
    val state: StateFlow<ContigoState> = _state.asStateFlow()

    private val _syncFeedback = MutableStateFlow(initialSyncFeedback(_state.value.localPrefs))
    val syncFeedback: StateFlow<SyncFeedback> = _syncFeedback.asStateFlow()

    private fun initialSyncFeedback(prefs: LocalDevicePrefs): SyncFeedback {
        val url = effectiveSupabaseUrl(prefs)
        val key = effectiveSupabaseKey(prefs)
        return if (syncClient.isConfigured(url, key)) {
            SyncFeedback(
                status = if (prefs.lastCloudSyncAt > 0L) SyncStatus.SYNCED else SyncStatus.LOCAL_ONLY,
                message = if (prefs.lastCloudSyncAt > 0L) "Nube conectada" else "Listo para sincronizar",
                lastSyncedAt = prefs.lastCloudSyncAt
            )
        } else {
            SyncFeedback(SyncStatus.LOCAL_ONLY, "Modo local (sin nube)", 0L)
        }
    }

    fun effectiveSupabaseUrl(prefs: LocalDevicePrefs = _state.value.localPrefs): String =
        prefs.supabaseUrl.ifBlank { BuildConfig.DEFAULT_SUPABASE_URL }

    fun effectiveSupabaseKey(prefs: LocalDevicePrefs = _state.value.localPrefs): String =
        prefs.supabaseAnonKey.ifBlank { BuildConfig.DEFAULT_SUPABASE_ANON_KEY }

    fun effectiveUpdateRepo(prefs: LocalDevicePrefs = _state.value.localPrefs): String =
        prefs.updateGithubRepo.ifBlank { BuildConfig.DEFAULT_UPDATE_REPO }

    fun effectiveUpdateManifestUrl(prefs: LocalDevicePrefs = _state.value.localPrefs): String =
        prefs.updateManifestUrl.ifBlank { BuildConfig.DEFAULT_UPDATE_MANIFEST_URL }

    fun hasCloudConfig(prefs: LocalDevicePrefs = _state.value.localPrefs): Boolean =
        syncClient.isConfigured(effectiveSupabaseUrl(prefs), effectiveSupabaseKey(prefs))

    private fun loadOrCreateInitialState(): ContigoState {
        if (stateFile.exists()) {
            val loaded = runCatching {
                json.decodeFromString<ContigoState>(stateFile.readText(Charsets.UTF_8))
            }.getOrNull()
            if (loaded != null) {
                return ensureCuratedBaseline(loaded)
            }
        }

        val now = System.currentTimeMillis()
        val generatedCode = InviteCodeCodec.generateCoupleCode()
        val startIso = LocalDate.now().minusYears(2).toString()
        val initial = ContigoState(
            profile = CoupleProfile(
                coupleCode = generatedCode,
                partnerAName = "Camila",
                partnerBName = "Mateo",
                relationshipStartIso = startIso,
                relationshipTitle = "Nuestro aniversario",
                updatedAt = now
            ),
            localPrefs = LocalDevicePrefs(
                activeRole = PartnerRole.PARTNER_A,
                onboardingCompleted = false,
                supabaseUrl = BuildConfig.DEFAULT_SUPABASE_URL,
                supabaseAnonKey = BuildConfig.DEFAULT_SUPABASE_ANON_KEY,
                updateGithubRepo = BuildConfig.DEFAULT_UPDATE_REPO,
                updateManifestUrl = BuildConfig.DEFAULT_UPDATE_MANIFEST_URL
            ),
            agreements = CuratedContent.starterAgreements(now),
            datePlans = CuratedContent.starterDatePlans(now),
            specialDates = CuratedContent.starterSpecialDates(startIso, "Nuestro aniversario", now),
            gameCards = CuratedContent.starterCards(),
            truthOrDares = CuratedContent.starterTruthOrDares(),
            quizQuestions = CuratedContent.starterQuizQuestions()
        )
        persistLocked(initial)
        return initial
    }

    private fun ensureCuratedBaseline(loaded: ContigoState): ContigoState {
        val existingCardIds = loaded.gameCards.mapTo(HashSet()) { it.id }
        val missingCards = CuratedContent.starterCards().filter { it.id !in existingCardIds }
        val existingTdIds = loaded.truthOrDares.mapTo(HashSet()) { it.id }
        val missingTds = CuratedContent.starterTruthOrDares().filter { it.id !in existingTdIds }
        val existingQuizIds = loaded.quizQuestions.mapTo(HashSet()) { it.id }
        val missingQuizzes = CuratedContent.starterQuizQuestions().filter { it.id !in existingQuizIds }

        return if (missingCards.isEmpty() && missingTds.isEmpty() && missingQuizzes.isEmpty()) {
            loaded
        } else {
            loaded.copy(
                gameCards = loaded.gameCards + missingCards,
                truthOrDares = loaded.truthOrDares + missingTds,
                quizQuestions = loaded.quizQuestions + missingQuizzes
            )
        }
    }

    private fun persistLocked(next: ContigoState) {
        runCatching {
            val encoded = json.encodeToString(next)
            stateTempFile.writeText(encoded, Charsets.UTF_8)
            if (stateFile.exists()) {
                stateFile.delete()
            }
            stateTempFile.renameTo(stateFile)
        }
    }

    private suspend fun mutate(
        triggerSync: Boolean = true,
        transform: (ContigoState, Long) -> ContigoState
    ) {
        mutex.withLock {
            val now = System.currentTimeMillis()
            val updated = transform(_state.value, now)
            _state.value = updated
            persistLocked(updated)
        }
        if (triggerSync && hasCloudConfig()) {
            scope.launch { syncNow() }
        }
    }

    suspend fun completeOnboarding(
        partnerAName: String,
        partnerBName: String,
        activeRole: PartnerRole,
        relationshipStartIso: String,
        relationshipTitle: String,
        coupleCodeInput: String,
        supabaseUrl: String,
        supabaseAnonKey: String
    ) {
        val normalizedCode = InviteCodeCodec.normalizeCode(coupleCodeInput)
            .ifBlank { InviteCodeCodec.generateCoupleCode() }
        val cleanStart = relationshipStartIso.trim().ifBlank { LocalDate.now().toString() }
        val cleanTitle = relationshipTitle.trim().ifBlank { "Nuestro aniversario" }

        mutate(triggerSync = false) { current, now ->
            val updatedProfile = current.profile.copy(
                coupleCode = normalizedCode,
                partnerAName = partnerAName.trim().ifBlank { "Esposa" },
                partnerBName = partnerBName.trim().ifBlank { "Esposo" },
                relationshipStartIso = cleanStart,
                relationshipTitle = cleanTitle,
                updatedAt = now
            )

            val updatedDates = current.specialDates.map { item ->
                if (item.id == "anniversary_main") {
                    item.copy(
                        title = cleanTitle,
                        dateIso = cleanStart,
                        updatedAt = now
                    )
                } else {
                    item
                }
            }

            val keysToPush = buildSet {
                addAll(current.pendingSyncKeys)
                add(SyncMergeEngine.syncKey(SyncItemType.PROFILE, updatedProfile.id))
                add(SyncMergeEngine.syncKey(SyncItemType.SPECIAL_DATE, "anniversary_main"))
            }

            current.copy(
                profile = updatedProfile,
                specialDates = updatedDates,
                localPrefs = current.localPrefs.copy(
                    activeRole = activeRole,
                    onboardingCompleted = true,
                    supabaseUrl = supabaseUrl.trim(),
                    supabaseAnonKey = supabaseAnonKey.trim()
                ),
                pendingSyncKeys = keysToPush
            )
        }

        if (hasCloudConfig()) {
            syncNow(fullPull = true, pushAllLocal = true)
        }
    }

    suspend fun joinViaInvite(payload: CoupleInvitePayload, myRole: PartnerRole) {
        mutate(triggerSync = false) { current, now ->
            val updatedProfile = current.profile.copy(
                coupleCode = InviteCodeCodec.normalizeCode(payload.coupleCode),
                partnerAName = payload.partnerAName.ifBlank { current.profile.partnerAName },
                partnerBName = payload.partnerBName.ifBlank { current.profile.partnerBName },
                relationshipStartIso = payload.relationshipStartIso.ifBlank { current.profile.relationshipStartIso },
                relationshipTitle = payload.relationshipTitle.ifBlank { current.profile.relationshipTitle },
                updatedAt = 1L
            )
            val updatedDates = current.specialDates.map {
                if (it.id == "anniversary_main") {
                    it.copy(
                        title = updatedProfile.relationshipTitle,
                        dateIso = updatedProfile.relationshipStartIso,
                        updatedAt = 1L
                    )
                } else it
            }
            current.copy(
                profile = updatedProfile,
                specialDates = updatedDates,
                localPrefs = current.localPrefs.copy(
                    activeRole = myRole,
                    onboardingCompleted = true,
                    supabaseUrl = payload.supabaseUrl.ifBlank { current.localPrefs.supabaseUrl },
                    supabaseAnonKey = payload.supabaseAnonKey.ifBlank { current.localPrefs.supabaseAnonKey },
                    lastCloudSyncAt = 0L
                ),
                pendingSyncKeys = emptySet()
            )
        }

        if (hasCloudConfig()) {
            syncNow(fullPull = true, pushAllLocal = false)
        }
    }

    suspend fun switchActiveRole(role: PartnerRole) {
        mutate(triggerSync = false) { current, _ ->
            current.copy(localPrefs = current.localPrefs.copy(activeRole = role))
        }
    }

    suspend fun updateCloudAndReminderPrefs(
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
        val normalizedCode = InviteCodeCodec.normalizeCode(coupleCode)
            .ifBlank { _state.value.profile.coupleCode }
        val cleanStart = relationshipStartIso.trim().ifBlank { _state.value.profile.relationshipStartIso }
        val cleanTitle = relationshipTitle.trim().ifBlank { "Nuestro aniversario" }

        mutate(triggerSync = false) { current, now ->
            val codeChanged = normalizedCode != current.profile.coupleCode
            val updatedProfile = current.profile.copy(
                coupleCode = normalizedCode,
                partnerAName = partnerAName.trim().ifBlank { current.profile.partnerAName },
                partnerBName = partnerBName.trim().ifBlank { current.profile.partnerBName },
                relationshipStartIso = cleanStart,
                relationshipTitle = cleanTitle,
                updatedAt = now
            )
            val updatedDates = current.specialDates.map {
                if (it.id == "anniversary_main") {
                    it.copy(title = cleanTitle, dateIso = cleanStart, updatedAt = now)
                } else it
            }
            val nextPending = current.pendingSyncKeys +
                SyncMergeEngine.syncKey(SyncItemType.PROFILE, updatedProfile.id) +
                SyncMergeEngine.syncKey(SyncItemType.SPECIAL_DATE, "anniversary_main")

            current.copy(
                profile = updatedProfile,
                specialDates = updatedDates,
                localPrefs = current.localPrefs.copy(
                    supabaseUrl = supabaseUrl.trim(),
                    supabaseAnonKey = supabaseAnonKey.trim(),
                    lastCloudSyncAt = if (codeChanged) 0L else current.localPrefs.lastCloudSyncAt,
                    dailyCheckInReminderEnabled = dailyReminderEnabled,
                    dailyReminderHour = dailyReminderHour,
                    dailyReminderMinute = dailyReminderMinute,
                    anniversaryNotificationsEnabled = anniversaryNotificationsEnabled
                ),
                pendingSyncKeys = nextPending
            )
        }
    }

    suspend fun updateAppUpdatePrefs(
        autoUpdateEnabled: Boolean,
        updateGithubRepo: String,
        updateManifestUrl: String,
        updateGithubToken: String
    ) {
        mutate(triggerSync = false) { current, _ ->
            current.copy(
                localPrefs = current.localPrefs.copy(
                    autoUpdateCheckEnabled = autoUpdateEnabled,
                    updateGithubRepo = updateGithubRepo.trim(),
                    updateManifestUrl = updateManifestUrl.trim(),
                    updateGithubToken = updateGithubToken.trim()
                )
            )
        }
    }

    suspend fun testCloudConnection(url: String, anonKey: String): CloudSyncResult<String> =
        syncClient.testConnection(url, anonKey)

    suspend fun syncNow(
        fullPull: Boolean = false,
        pushAllLocal: Boolean = false
    ): CloudSyncResult<String> {
        val snapshot = _state.value
        val url = effectiveSupabaseUrl(snapshot.localPrefs)
        val key = effectiveSupabaseKey(snapshot.localPrefs)
        val code = snapshot.profile.coupleCode.trim().uppercase()

        if (!syncClient.isConfigured(url, key) || code.isBlank()) {
            _syncFeedback.value = SyncFeedback(
                status = SyncStatus.LOCAL_ONLY,
                message = "Modo local activo (configura Supabase para sincronizar ambos teléfonos)",
                lastSyncedAt = snapshot.localPrefs.lastCloudSyncAt
            )
            return CloudSyncResult.Error("Supabase no configurado")
        }

        _syncFeedback.value = _syncFeedback.value.copy(
            status = SyncStatus.SYNCING,
            message = "Sincronizando con tu pareja..."
        )

        val rowsToPush = if (pushAllLocal) {
            SyncMergeEngine.exportAllRows(snapshot)
        } else {
            SyncMergeEngine.exportPendingRows(snapshot)
        }

        if (rowsToPush.isNotEmpty()) {
            when (val pushRes = syncClient.pushRows(url, key, rowsToPush)) {
                is CloudSyncResult.Error -> {
                    _syncFeedback.value = SyncFeedback(
                        status = SyncStatus.ERROR,
                        message = pushRes.reason,
                        lastSyncedAt = snapshot.localPrefs.lastCloudSyncAt
                    )
                    return pushRes
                }
                is CloudSyncResult.Success -> Unit
            }
        }

        val since = if (fullPull) 0L else (snapshot.localPrefs.lastCloudSyncAt - 5_000L).coerceAtLeast(0L)
        return when (val pullRes = syncClient.pullRows(url, key, code, since)) {
            is CloudSyncResult.Error -> {
                _syncFeedback.value = SyncFeedback(
                    status = SyncStatus.ERROR,
                    message = pullRes.reason,
                    lastSyncedAt = snapshot.localPrefs.lastCloudSyncAt
                )
                pullRes
            }
            is CloudSyncResult.Success -> {
                val now = System.currentTimeMillis()
                val pushedKeys = rowsToPush.mapTo(HashSet()) { row ->
                    "${row.itemType}:${row.id}"
                }
                mutex.withLock {
                    val latest = _state.value
                    val merged = SyncMergeEngine.mergeRemoteRows(latest, pullRes.data)
                    val remainingPending = latest.pendingSyncKeys - pushedKeys
                    val finalState = merged.copy(
                        localPrefs = merged.localPrefs.copy(lastCloudSyncAt = now),
                        pendingSyncKeys = remainingPending
                    )
                    _state.value = finalState
                    persistLocked(finalState)
                }
                val summary = if (pullRes.data.isEmpty() && rowsToPush.isEmpty()) {
                    "Al día entre ambos"
                } else {
                    "Sincronizado (${rowsToPush.size}↑ ${pullRes.data.size}↓)"
                }
                _syncFeedback.value = SyncFeedback(
                    status = SyncStatus.SYNCED,
                    message = summary,
                    lastSyncedAt = now
                )
                CloudSyncResult.Success(summary)
            }
        }
    }

    suspend fun saveTodayCheckIn(
        mood: MoodType,
        loveTankLevel: Int,
        needToday: String,
        gratitudeNote: String
    ) {
        val todayIso = LocalDate.now().toString()
        mutate { current, now ->
            val role = current.localPrefs.activeRole
            val id = "checkin_${todayIso}_${role.name}"
            val existing = current.checkIns.firstOrNull { it.id == id }
            val entry = CheckInEntry(
                id = id,
                authorRole = role,
                dateIso = todayIso,
                mood = mood,
                loveTankLevel = loveTankLevel.coerceIn(1, 5),
                needToday = needToday.trim(),
                gratitudeNote = gratitudeNote.trim(),
                hugCount = existing?.hugCount ?: 0,
                updatedAt = now
            )
            val list = current.checkIns.filterNot { it.id == id } + entry
            current.copy(
                checkIns = list.sortedByDescending { it.updatedAt },
                pendingSyncKeys = current.pendingSyncKeys + SyncMergeEngine.syncKey(SyncItemType.CHECK_IN, id)
            )
        }
    }

    suspend fun sendVirtualHug(targetEntryId: String) {
        mutate { current, now ->
            val updated = current.checkIns.map { entry ->
                if (entry.id == targetEntryId) {
                    entry.copy(hugCount = entry.hugCount + 1, updatedAt = now)
                } else entry
            }
            current.copy(
                checkIns = updated,
                pendingSyncKeys = current.pendingSyncKeys + SyncMergeEngine.syncKey(SyncItemType.CHECK_IN, targetEntryId)
            )
        }
    }

    suspend fun saveDailyQuestionAnswer(dateIso: String, question: String, answer: String) {
        val cleanAnswer = answer.trim()
        if (cleanAnswer.isBlank()) return
        mutate { current, now ->
            val id = "daily_$dateIso"
            val existing = current.dailyQuestions.firstOrNull { it.id == id }
                ?: DailyQuestionEntry(id = id, dateIso = dateIso, question = question)
            val updated = when (current.localPrefs.activeRole) {
                PartnerRole.PARTNER_A -> existing.copy(partnerAAnswer = cleanAnswer, updatedAt = now)
                PartnerRole.PARTNER_B -> existing.copy(partnerBAnswer = cleanAnswer, updatedAt = now)
            }
            val list = current.dailyQuestions.filterNot { it.id == id } + updated
            current.copy(
                dailyQuestions = list.sortedByDescending { it.dateIso },
                pendingSyncKeys = current.pendingSyncKeys + SyncMergeEngine.syncKey(SyncItemType.DAILY_QUESTION, id)
            )
        }
    }

    suspend fun addCommunicationMessage(
        category: MessageCategory,
        observation: String,
        feeling: String,
        requestOrNote: String
    ) {
        if (requestOrNote.isBlank()) return
        mutate { current, now ->
            val id = "msg_${UUID.randomUUID()}"
            val msg = CommunicationMessage(
                id = id,
                authorRole = current.localPrefs.activeRole,
                category = category,
                observation = observation.trim(),
                feeling = feeling.trim(),
                requestOrNote = requestOrNote.trim(),
                status = MessageStatus.PENDIENTE,
                createdAt = now,
                updatedAt = now
            )
            current.copy(
                messages = listOf(msg) + current.messages,
                pendingSyncKeys = current.pendingSyncKeys + SyncMergeEngine.syncKey(SyncItemType.MESSAGE, id)
            )
        }
    }

    suspend fun updateMessageStatusAndReply(id: String, status: MessageStatus, reply: String) {
        mutate { current, now ->
            val updated = current.messages.map { msg ->
                if (msg.id == id) {
                    msg.copy(
                        status = status,
                        partnerReply = reply.trim().ifBlank { msg.partnerReply },
                        updatedAt = now
                    )
                } else msg
            }
            current.copy(
                messages = updated,
                pendingSyncKeys = current.pendingSyncKeys + SyncMergeEngine.syncKey(SyncItemType.MESSAGE, id)
            )
        }
    }

    suspend fun deleteMessage(id: String) {
        mutate { current, now ->
            val updated = current.messages.map {
                if (it.id == id) it.copy(deleted = true, updatedAt = now) else it
            }
            current.copy(
                messages = updated,
                pendingSyncKeys = current.pendingSyncKeys + SyncMergeEngine.syncKey(SyncItemType.MESSAGE, id)
            )
        }
    }

    suspend fun addAgreement(title: String, detail: String) {
        if (title.isBlank()) return
        mutate { current, now ->
            val id = "agr_${UUID.randomUUID()}"
            val agreement = CoupleAgreement(
                id = id,
                title = title.trim(),
                detail = detail.trim(),
                proposedBy = current.localPrefs.activeRole,
                acceptedByPartner = false,
                active = true,
                updatedAt = now
            )
            current.copy(
                agreements = listOf(agreement) + current.agreements,
                pendingSyncKeys = current.pendingSyncKeys + SyncMergeEngine.syncKey(SyncItemType.AGREEMENT, id)
            )
        }
    }

    suspend fun toggleAgreementAccepted(id: String) {
        mutate { current, now ->
            val updated = current.agreements.map { agr ->
                if (agr.id == id) agr.copy(acceptedByPartner = !agr.acceptedByPartner, updatedAt = now)
                else agr
            }
            current.copy(
                agreements = updated,
                pendingSyncKeys = current.pendingSyncKeys + SyncMergeEngine.syncKey(SyncItemType.AGREEMENT, id)
            )
        }
    }

    suspend fun deleteAgreement(id: String) {
        mutate { current, now ->
            val updated = current.agreements.map {
                if (it.id == id) it.copy(deleted = true, updatedAt = now) else it
            }
            current.copy(
                agreements = updated,
                pendingSyncKeys = current.pendingSyncKeys + SyncMergeEngine.syncKey(SyncItemType.AGREEMENT, id)
            )
        }
    }

    suspend fun addDatePlan(
        title: String,
        description: String,
        budget: DateBudget,
        place: DatePlace,
        energy: DateEnergy,
        status: DatePlanStatus,
        scheduledDateIso: String = "",
        scheduledTime: String = ""
    ) {
        if (title.isBlank()) return
        mutate { current, now ->
            val id = "date_${UUID.randomUUID()}"
            val plan = DatePlanItem(
                id = id,
                title = title.trim(),
                description = description.trim(),
                budget = budget,
                place = place,
                energy = energy,
                status = status,
                scheduledDateIso = scheduledDateIso.trim(),
                scheduledTime = scheduledTime.trim(),
                createdBy = current.localPrefs.activeRole,
                votesCount = 1,
                updatedAt = now
            )
            current.copy(
                datePlans = listOf(plan) + current.datePlans,
                pendingSyncKeys = current.pendingSyncKeys + SyncMergeEngine.syncKey(SyncItemType.DATE_PLAN, id)
            )
        }
    }

    suspend fun scheduleDatePlan(id: String, dateIso: String, time: String) {
        mutate { current, now ->
            val updated = current.datePlans.map { item ->
                if (item.id == id) {
                    item.copy(
                        status = DatePlanStatus.PLANEADA,
                        scheduledDateIso = dateIso.trim(),
                        scheduledTime = time.trim(),
                        updatedAt = now
                    )
                } else item
            }
            current.copy(
                datePlans = updated,
                pendingSyncKeys = current.pendingSyncKeys + SyncMergeEngine.syncKey(SyncItemType.DATE_PLAN, id)
            )
        }
    }

    suspend fun upvoteDatePlan(id: String) {
        mutate { current, now ->
            val updated = current.datePlans.map { item ->
                if (item.id == id) item.copy(votesCount = item.votesCount + 1, updatedAt = now) else item
            }
            current.copy(
                datePlans = updated,
                pendingSyncKeys = current.pendingSyncKeys + SyncMergeEngine.syncKey(SyncItemType.DATE_PLAN, id)
            )
        }
    }

    suspend fun convertDateToMemory(id: String, memoryNote: String, rating: Int) {
        mutate { current, now ->
            val updated = current.datePlans.map { item ->
                if (item.id == id) {
                    item.copy(
                        status = DatePlanStatus.RECUERDO,
                        scheduledDateIso = item.scheduledDateIso.ifBlank { LocalDate.now().toString() },
                        memoryNote = memoryNote.trim(),
                        rating = rating.coerceIn(1, 5),
                        updatedAt = now
                    )
                } else item
            }
            current.copy(
                datePlans = updated,
                pendingSyncKeys = current.pendingSyncKeys + SyncMergeEngine.syncKey(SyncItemType.DATE_PLAN, id)
            )
        }
    }

    suspend fun deleteDatePlan(id: String) {
        mutate { current, now ->
            val updated = current.datePlans.map {
                if (it.id == id) it.copy(deleted = true, updatedAt = now) else it
            }
            current.copy(
                datePlans = updated,
                pendingSyncKeys = current.pendingSyncKeys + SyncMergeEngine.syncKey(SyncItemType.DATE_PLAN, id)
            )
        }
    }

    suspend fun addSpecialDate(
        title: String,
        dateIso: String,
        category: SpecialDateCategory,
        repeatYearly: Boolean,
        giftOrPlanIdea: String,
        remindDaysBefore: List<Int>
    ) {
        if (title.isBlank() || dateIso.isBlank()) return
        mutate { current, now ->
            val id = "sdate_${UUID.randomUUID()}"
            val item = SpecialDateItem(
                id = id,
                title = title.trim(),
                dateIso = dateIso.trim(),
                category = category,
                repeatYearly = repeatYearly,
                giftOrPlanIdea = giftOrPlanIdea.trim(),
                remindDaysBefore = remindDaysBefore.ifEmpty { listOf(7, 1, 0) },
                updatedAt = now
            )
            current.copy(
                specialDates = (current.specialDates + item).sortedBy { it.dateIso },
                pendingSyncKeys = current.pendingSyncKeys + SyncMergeEngine.syncKey(SyncItemType.SPECIAL_DATE, id)
            )
        }
    }

    suspend fun updateSpecialDateIdea(id: String, idea: String) {
        mutate { current, now ->
            val updated = current.specialDates.map { item ->
                if (item.id == id) item.copy(giftOrPlanIdea = idea.trim(), updatedAt = now) else item
            }
            current.copy(
                specialDates = updated,
                pendingSyncKeys = current.pendingSyncKeys + SyncMergeEngine.syncKey(SyncItemType.SPECIAL_DATE, id)
            )
        }
    }

    suspend fun deleteSpecialDate(id: String) {
        if (id == "anniversary_main") return
        mutate { current, now ->
            val updated = current.specialDates.map {
                if (it.id == id) it.copy(deleted = true, updatedAt = now) else it
            }
            current.copy(
                specialDates = updated,
                pendingSyncKeys = current.pendingSyncKeys + SyncMergeEngine.syncKey(SyncItemType.SPECIAL_DATE, id)
            )
        }
    }

    suspend fun toggleCardFavorite(id: String) {
        mutate { current, now ->
            val updated = current.gameCards.map { card ->
                if (card.id == id) card.copy(favorite = !card.favorite, updatedAt = now) else card
            }
            current.copy(
                gameCards = updated,
                pendingSyncKeys = current.pendingSyncKeys + SyncMergeEngine.syncKey(SyncItemType.GAME_CARD, id)
            )
        }
    }

    suspend fun saveCardNote(id: String, note: String) {
        mutate { current, now ->
            val updated = current.gameCards.map { card ->
                if (card.id == id) card.copy(savedNote = note.trim(), updatedAt = now) else card
            }
            current.copy(
                gameCards = updated,
                pendingSyncKeys = current.pendingSyncKeys + SyncMergeEngine.syncKey(SyncItemType.GAME_CARD, id)
            )
        }
    }

    suspend fun addCustomGameCard(category: GameCardCategory, question: String) {
        if (question.isBlank()) return
        mutate { current, now ->
            val id = "card_custom_${UUID.randomUUID()}"
            val card = GamePromptCard(
                id = id,
                category = category,
                question = question.trim(),
                isCustom = true,
                updatedAt = now
            )
            current.copy(
                gameCards = listOf(card) + current.gameCards,
                pendingSyncKeys = current.pendingSyncKeys + SyncMergeEngine.syncKey(SyncItemType.GAME_CARD, id)
            )
        }
    }

    suspend fun markTruthOrDareCompleted(id: String) {
        mutate { current, now ->
            val updated = current.truthOrDares.map { item ->
                if (item.id == id) item.copy(completedCount = item.completedCount + 1, updatedAt = now) else item
            }
            current.copy(
                truthOrDares = updated,
                pendingSyncKeys = current.pendingSyncKeys + SyncMergeEngine.syncKey(SyncItemType.TRUTH_OR_DARE, id)
            )
        }
    }

    suspend fun addCustomTruthOrDare(
        type: TruthOrDareType,
        intensity: TruthOrDareIntensity,
        prompt: String
    ) {
        if (prompt.isBlank()) return
        mutate { current, now ->
            val id = "td_custom_${UUID.randomUUID()}"
            val item = TruthOrDareItem(
                id = id,
                type = type,
                intensity = intensity,
                prompt = prompt.trim(),
                isCustom = true,
                updatedAt = now
            )
            current.copy(
                truthOrDares = listOf(item) + current.truthOrDares,
                pendingSyncKeys = current.pendingSyncKeys + SyncMergeEngine.syncKey(SyncItemType.TRUTH_OR_DARE, id)
            )
        }
    }

    suspend fun answerQuizQuestion(questionId: String, optionIndex: Int) {
        mutate { current, now ->
            val role = current.localPrefs.activeRole
            val updated = current.quizQuestions.map { q ->
                if (q.id == questionId) {
                    when (role) {
                        PartnerRole.PARTNER_A -> q.copy(partnerAAnswerIndex = optionIndex, updatedAt = now)
                        PartnerRole.PARTNER_B -> q.copy(partnerBAnswerIndex = optionIndex, updatedAt = now)
                    }
                } else q
            }
            current.copy(
                quizQuestions = updated,
                pendingSyncKeys = current.pendingSyncKeys + SyncMergeEngine.syncKey(SyncItemType.QUIZ_QUESTION, questionId)
            )
        }
    }

    suspend fun addCustomQuizQuestion(prompt: String, options: List<String>) {
        val cleanOptions = options.map { it.trim() }.filter { it.isNotBlank() }
        if (prompt.isBlank() || cleanOptions.size < 2) return
        mutate { current, now ->
            val id = "quiz_custom_${UUID.randomUUID()}"
            val q = QuizQuestion(
                id = id,
                prompt = prompt.trim(),
                options = cleanOptions.take(4),
                isCustom = true,
                updatedAt = now
            )
            current.copy(
                quizQuestions = listOf(q) + current.quizQuestions,
                pendingSyncKeys = current.pendingSyncKeys + SyncMergeEngine.syncKey(SyncItemType.QUIZ_QUESTION, id)
            )
        }
    }

    fun exportBackupJson(): String = json.encodeToString(_state.value)

    suspend fun importBackupJson(rawJson: String): Boolean {
        val parsed = runCatching { json.decodeFromString<ContigoState>(rawJson.trim()) }.getOrNull()
            ?: return false
        mutate(triggerSync = false) { _, _ ->
            ensureCuratedBaseline(parsed)
        }
        return true
    }
}
