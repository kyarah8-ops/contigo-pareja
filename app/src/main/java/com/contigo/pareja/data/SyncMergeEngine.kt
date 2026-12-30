package com.contigo.pareja.data

import com.contigo.pareja.model.CheckInEntry
import com.contigo.pareja.model.CommunicationMessage
import com.contigo.pareja.model.ContigoState
import com.contigo.pareja.model.CoupleAgreement
import com.contigo.pareja.model.CoupleProfile
import com.contigo.pareja.model.DailyQuestionEntry
import com.contigo.pareja.model.DatePlanItem
import com.contigo.pareja.model.GamePromptCard
import com.contigo.pareja.model.QuizQuestion
import com.contigo.pareja.model.SpecialDateItem
import com.contigo.pareja.model.TruthOrDareItem
import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable
import kotlinx.serialization.encodeToString
import kotlinx.serialization.json.Json
import kotlinx.serialization.json.JsonElement

@Serializable
enum class SyncItemType {
    PROFILE,
    CHECK_IN,
    MESSAGE,
    AGREEMENT,
    DATE_PLAN,
    SPECIAL_DATE,
    GAME_CARD,
    TRUTH_OR_DARE,
    QUIZ_QUESTION,
    DAILY_QUESTION
}

@Serializable
data class SupabaseSyncRow(
    val id: String,
    @SerialName("couple_code") val coupleCode: String,
    @SerialName("item_type") val itemType: String,
    val payload: JsonElement,
    @SerialName("updated_at") val updatedAt: Long,
    val deleted: Boolean = false
)

object SyncMergeEngine {

    private val json = Json {
        ignoreUnknownKeys = true
        encodeDefaults = true
    }

    fun syncKey(type: SyncItemType, id: String): String = "${type.name}:$id"

    fun exportPendingRows(state: ContigoState): List<SupabaseSyncRow> {
        val code = state.profile.coupleCode.trim().uppercase()
        if (code.isBlank() || state.pendingSyncKeys.isEmpty()) return emptyList()

        val rows = mutableListOf<SupabaseSyncRow>()
        val pending = state.pendingSyncKeys

        fun <T> addIfPending(type: SyncItemType, id: String, updatedAt: Long, deleted: Boolean, value: T, serializer: (T) -> JsonElement) {
            if (syncKey(type, id) in pending) {
                rows.add(
                    SupabaseSyncRow(
                        id = id,
                        coupleCode = code,
                        itemType = type.name,
                        payload = serializer(value),
                        updatedAt = updatedAt,
                        deleted = deleted
                    )
                )
            }
        }

        if (syncKey(SyncItemType.PROFILE, state.profile.id) in pending) {
            rows.add(
                SupabaseSyncRow(
                    id = state.profile.id,
                    coupleCode = code,
                    itemType = SyncItemType.PROFILE.name,
                    payload = json.encodeToJsonElement(CoupleProfile.serializer(), state.profile),
                    updatedAt = state.profile.updatedAt,
                    deleted = false
                )
            )
        }

        state.checkIns.forEach { item ->
            addIfPending(SyncItemType.CHECK_IN, item.id, item.updatedAt, item.deleted, item) {
                json.encodeToJsonElement(CheckInEntry.serializer(), it)
            }
        }
        state.messages.forEach { item ->
            addIfPending(SyncItemType.MESSAGE, item.id, item.updatedAt, item.deleted, item) {
                json.encodeToJsonElement(CommunicationMessage.serializer(), it)
            }
        }
        state.agreements.forEach { item ->
            addIfPending(SyncItemType.AGREEMENT, item.id, item.updatedAt, item.deleted, item) {
                json.encodeToJsonElement(CoupleAgreement.serializer(), it)
            }
        }
        state.datePlans.forEach { item ->
            addIfPending(SyncItemType.DATE_PLAN, item.id, item.updatedAt, item.deleted, item) {
                json.encodeToJsonElement(DatePlanItem.serializer(), it)
            }
        }
        state.specialDates.forEach { item ->
            addIfPending(SyncItemType.SPECIAL_DATE, item.id, item.updatedAt, item.deleted, item) {
                json.encodeToJsonElement(SpecialDateItem.serializer(), it)
            }
        }
        state.gameCards.forEach { item ->
            addIfPending(SyncItemType.GAME_CARD, item.id, item.updatedAt, item.deleted, item) {
                json.encodeToJsonElement(GamePromptCard.serializer(), it)
            }
        }
        state.truthOrDares.forEach { item ->
            addIfPending(SyncItemType.TRUTH_OR_DARE, item.id, item.updatedAt, item.deleted, item) {
                json.encodeToJsonElement(TruthOrDareItem.serializer(), it)
            }
        }
        state.quizQuestions.forEach { item ->
            addIfPending(SyncItemType.QUIZ_QUESTION, item.id, item.updatedAt, item.deleted, item) {
                json.encodeToJsonElement(QuizQuestion.serializer(), it)
            }
        }
        state.dailyQuestions.forEach { item ->
            addIfPending(SyncItemType.DAILY_QUESTION, item.id, item.updatedAt, item.deleted, item) {
                json.encodeToJsonElement(DailyQuestionEntry.serializer(), it)
            }
        }

        return rows
    }

    fun exportAllRows(state: ContigoState): List<SupabaseSyncRow> {
        val keys = buildSet {
            add(syncKey(SyncItemType.PROFILE, state.profile.id))
            state.checkIns.forEach { add(syncKey(SyncItemType.CHECK_IN, it.id)) }
            state.messages.forEach { add(syncKey(SyncItemType.MESSAGE, it.id)) }
            state.agreements.forEach { add(syncKey(SyncItemType.AGREEMENT, it.id)) }
            state.datePlans.forEach { add(syncKey(SyncItemType.DATE_PLAN, it.id)) }
            state.specialDates.forEach { add(syncKey(SyncItemType.SPECIAL_DATE, it.id)) }
            state.gameCards.filter { it.isCustom || it.favorite || it.savedNote.isNotBlank() }
                .forEach { add(syncKey(SyncItemType.GAME_CARD, it.id)) }
            state.truthOrDares.filter { it.isCustom || it.completedCount > 0 }
                .forEach { add(syncKey(SyncItemType.TRUTH_OR_DARE, it.id)) }
            state.quizQuestions.filter { it.isCustom || it.partnerAAnswerIndex != null || it.partnerBAnswerIndex != null }
                .forEach { add(syncKey(SyncItemType.QUIZ_QUESTION, it.id)) }
            state.dailyQuestions.forEach { add(syncKey(SyncItemType.DAILY_QUESTION, it.id)) }
        }
        return exportPendingRows(state.copy(pendingSyncKeys = keys))
    }

    fun mergeRemoteRows(local: ContigoState, remoteRows: List<SupabaseSyncRow>): ContigoState {
        if (remoteRows.isEmpty()) return local

        var profile = local.profile
        val checkIns = local.checkIns.associateBy { it.id }.toMutableMap()
        val messages = local.messages.associateBy { it.id }.toMutableMap()
        val agreements = local.agreements.associateBy { it.id }.toMutableMap()
        val datePlans = local.datePlans.associateBy { it.id }.toMutableMap()
        val specialDates = local.specialDates.associateBy { it.id }.toMutableMap()
        val gameCards = local.gameCards.associateBy { it.id }.toMutableMap()
        val truthOrDares = local.truthOrDares.associateBy { it.id }.toMutableMap()
        val quizQuestions = local.quizQuestions.associateBy { it.id }.toMutableMap()
        val dailyQuestions = local.dailyQuestions.associateBy { it.id }.toMutableMap()

        for (row in remoteRows) {
            val type = runCatching { SyncItemType.valueOf(row.itemType) }.getOrNull() ?: continue
            val key = syncKey(type, row.id)
            val isLocallyPending = key in local.pendingSyncKeys

            when (type) {
                SyncItemType.PROFILE -> {
                    val incoming = runCatching {
                        json.decodeFromJsonElement(CoupleProfile.serializer(), row.payload)
                    }.getOrNull() ?: continue
                    if (shouldAcceptRemote(profile.updatedAt, row.updatedAt, isLocallyPending)) {
                        profile = incoming
                    }
                }

                SyncItemType.CHECK_IN -> {
                    val incoming = decodeItem<CheckInEntry>(row, CheckInEntry.serializer()) ?: continue
                    val current = checkIns[row.id]
                    if (current == null || shouldAcceptRemote(current.updatedAt, incoming.updatedAt, isLocallyPending)) {
                        checkIns[row.id] = incoming.copy(deleted = row.deleted || incoming.deleted)
                    }
                }

                SyncItemType.MESSAGE -> {
                    val incoming = decodeItem(row, CommunicationMessage.serializer()) ?: continue
                    val current = messages[row.id]
                    if (current == null || shouldAcceptRemote(current.updatedAt, incoming.updatedAt, isLocallyPending)) {
                        messages[row.id] = incoming.copy(deleted = row.deleted || incoming.deleted)
                    }
                }

                SyncItemType.AGREEMENT -> {
                    val incoming = decodeItem(row, CoupleAgreement.serializer()) ?: continue
                    val current = agreements[row.id]
                    if (current == null || shouldAcceptRemote(current.updatedAt, incoming.updatedAt, isLocallyPending)) {
                        agreements[row.id] = incoming.copy(deleted = row.deleted || incoming.deleted)
                    }
                }

                SyncItemType.DATE_PLAN -> {
                    val incoming = decodeItem(row, DatePlanItem.serializer()) ?: continue
                    val current = datePlans[row.id]
                    if (current == null || shouldAcceptRemote(current.updatedAt, incoming.updatedAt, isLocallyPending)) {
                        datePlans[row.id] = incoming.copy(deleted = row.deleted || incoming.deleted)
                    }
                }

                SyncItemType.SPECIAL_DATE -> {
                    val incoming = decodeItem(row, SpecialDateItem.serializer()) ?: continue
                    val current = specialDates[row.id]
                    if (current == null || shouldAcceptRemote(current.updatedAt, incoming.updatedAt, isLocallyPending)) {
                        specialDates[row.id] = incoming.copy(deleted = row.deleted || incoming.deleted)
                    }
                }

                SyncItemType.GAME_CARD -> {
                    val incoming = decodeItem(row, GamePromptCard.serializer()) ?: continue
                    val current = gameCards[row.id]
                    if (current == null || shouldAcceptRemote(current.updatedAt, incoming.updatedAt, isLocallyPending)) {
                        gameCards[row.id] = incoming.copy(deleted = row.deleted || incoming.deleted)
                    }
                }

                SyncItemType.TRUTH_OR_DARE -> {
                    val incoming = decodeItem(row, TruthOrDareItem.serializer()) ?: continue
                    val current = truthOrDares[row.id]
                    if (current == null || shouldAcceptRemote(current.updatedAt, incoming.updatedAt, isLocallyPending)) {
                        truthOrDares[row.id] = incoming.copy(deleted = row.deleted || incoming.deleted)
                    }
                }

                SyncItemType.QUIZ_QUESTION -> {
                    val incoming = decodeItem(row, QuizQuestion.serializer()) ?: continue
                    val current = quizQuestions[row.id]
                    if (current == null || shouldAcceptRemote(current.updatedAt, incoming.updatedAt, isLocallyPending)) {
                        quizQuestions[row.id] = incoming.copy(deleted = row.deleted || incoming.deleted)
                    }
                }

                SyncItemType.DAILY_QUESTION -> {
                    val incoming = decodeItem(row, DailyQuestionEntry.serializer()) ?: continue
                    val current = dailyQuestions[row.id]
                    if (current == null || shouldAcceptRemote(current.updatedAt, incoming.updatedAt, isLocallyPending)) {
                        dailyQuestions[row.id] = incoming.copy(deleted = row.deleted || incoming.deleted)
                    }
                }
            }
        }

        return local.copy(
            profile = profile,
            checkIns = checkIns.values.sortedByDescending { it.updatedAt },
            messages = messages.values.sortedByDescending { it.createdAt },
            agreements = agreements.values.sortedByDescending { it.updatedAt },
            datePlans = datePlans.values.sortedByDescending { it.updatedAt },
            specialDates = specialDates.values.sortedBy { it.dateIso },
            gameCards = gameCards.values.toList(),
            truthOrDares = truthOrDares.values.toList(),
            quizQuestions = quizQuestions.values.toList(),
            dailyQuestions = dailyQuestions.values.sortedByDescending { it.dateIso }
        )
    }

    private fun shouldAcceptRemote(localUpdatedAt: Long, remoteUpdatedAt: Long, isLocallyPending: Boolean): Boolean {
        return if (isLocallyPending) {
            remoteUpdatedAt > localUpdatedAt
        } else {
            remoteUpdatedAt >= localUpdatedAt
        }
    }

    private fun <T> decodeItem(
        row: SupabaseSyncRow,
        serializer: kotlinx.serialization.KSerializer<T>
    ): T? = runCatching { json.decodeFromJsonElement(serializer, row.payload) }.getOrNull()

    fun encodeRowsJson(rows: List<SupabaseSyncRow>): String = json.encodeToString(rows)

    fun decodeRowsJson(raw: String): List<SupabaseSyncRow> =
        json.decodeFromString(raw)
}
