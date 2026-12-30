package com.contigo.pareja.model

import kotlinx.serialization.Serializable

@Serializable
enum class PartnerRole(val defaultLabel: String) {
    PARTNER_A("Esposa"),
    PARTNER_B("Esposo");

    fun other(): PartnerRole = if (this == PARTNER_A) PARTNER_B else PARTNER_A
}

@Serializable
data class CoupleProfile(
    val id: String = PROFILE_ITEM_ID,
    val coupleCode: String = "",
    val partnerAName: String = "Camila",
    val partnerBName: String = "Mateo",
    val relationshipStartIso: String = "2022-06-18",
    val relationshipTitle: String = "Nuestro aniversario",
    val updatedAt: Long = 0L
) {
    fun nameFor(role: PartnerRole): String = when (role) {
        PartnerRole.PARTNER_A -> partnerAName.ifBlank { role.defaultLabel }
        PartnerRole.PARTNER_B -> partnerBName.ifBlank { role.defaultLabel }
    }

    companion object {
        const val PROFILE_ITEM_ID = "couple_profile"
    }
}

@Serializable
data class LocalDevicePrefs(
    val activeRole: PartnerRole = PartnerRole.PARTNER_A,
    val onboardingCompleted: Boolean = false,
    val supabaseUrl: String = "",
    val supabaseAnonKey: String = "",
    val lastCloudSyncAt: Long = 0L,
    val dailyCheckInReminderEnabled: Boolean = true,
    val dailyReminderHour: Int = 20,
    val dailyReminderMinute: Int = 30,
    val anniversaryNotificationsEnabled: Boolean = true,
    val autoUpdateCheckEnabled: Boolean = true,
    val updateManifestUrl: String = "",
    val updateGithubRepo: String = "",
    val updateGithubToken: String = ""
)

@Serializable
enum class MoodType(val label: String, val emoji: String) {
    RADIANTE("Radiante", "✨"),
    CARINOSO("Cariñoso/a", "🥰"),
    TRANQUILO("En calma", "🌿"),
    CANSADO("Cansado/a", "🌙"),
    ESTRESADO("Con estrés", "🌊"),
    NECESITO_ABRAZO("Necesito abrazo", "🤍")
}

@Serializable
data class CheckInEntry(
    val id: String,
    val authorRole: PartnerRole,
    val dateIso: String,
    val mood: MoodType,
    val loveTankLevel: Int = 4,
    val needToday: String = "",
    val gratitudeNote: String = "",
    val hugCount: Int = 0,
    val updatedAt: Long,
    val deleted: Boolean = false
)

@Serializable
enum class MessageCategory(val label: String, val hint: String) {
    APRECIO("Aprecio", "Me encantó cuando..."),
    PETICION("Petición con calma", "Cuando pasa..., me siento..., me ayudaría si..."),
    CONVERSACION("Hablemos juntos", "Me gustaría conversar con tranquilidad sobre..."),
    PERDON("Reconciliación", "Quiero cuidar nuestro vínculo y decirte...")
}

@Serializable
enum class MessageStatus(val label: String) {
    PENDIENTE("Por leer juntos"),
    LEIDO("Leído con amor"),
    HABLADO("Conversado")
}

@Serializable
data class CommunicationMessage(
    val id: String,
    val authorRole: PartnerRole,
    val category: MessageCategory,
    val observation: String = "",
    val feeling: String = "",
    val requestOrNote: String,
    val partnerReply: String = "",
    val status: MessageStatus = MessageStatus.PENDIENTE,
    val createdAt: Long,
    val updatedAt: Long,
    val deleted: Boolean = false
)

@Serializable
data class CoupleAgreement(
    val id: String,
    val title: String,
    val detail: String,
    val proposedBy: PartnerRole,
    val acceptedByPartner: Boolean = false,
    val active: Boolean = true,
    val updatedAt: Long,
    val deleted: Boolean = false
)

@Serializable
enum class DateBudget(val label: String, val symbol: String) {
    GRATIS("Sin costo", "$0"),
    ECONOMICA("Económica", "$"),
    ESPECIAL("Ocasión especial", "$$")
}

@Serializable
enum class DatePlace(val label: String) {
    EN_CASA("En casa"),
    AIRE_LIBRE("Al aire libre"),
    SALIR("Salir")
}

@Serializable
enum class DateEnergy(val label: String) {
    RELAJADA("Relajada"),
    ROMANTICA("Romántica"),
    AVENTURA("Divertida / Activa")
}

@Serializable
enum class DatePlanStatus(val label: String) {
    DESEO("Lista de deseos"),
    PLANEADA("Cita planeada"),
    RECUERDO("Recuerdo vivido")
}

@Serializable
data class DatePlanItem(
    val id: String,
    val title: String,
    val description: String = "",
    val budget: DateBudget = DateBudget.ECONOMICA,
    val place: DatePlace = DatePlace.EN_CASA,
    val energy: DateEnergy = DateEnergy.ROMANTICA,
    val status: DatePlanStatus = DatePlanStatus.DESEO,
    val scheduledDateIso: String = "",
    val scheduledTime: String = "",
    val createdBy: PartnerRole = PartnerRole.PARTNER_A,
    val votesCount: Int = 1,
    val memoryNote: String = "",
    val rating: Int = 5,
    val updatedAt: Long,
    val deleted: Boolean = false
)

@Serializable
enum class SpecialDateCategory(val label: String) {
    ANIVERSARIO("Aniversario"),
    CUMPLEANOS("Cumpleaños"),
    HITO("Hito especial"),
    OTRA("Fecha importante")
}

@Serializable
data class SpecialDateItem(
    val id: String,
    val title: String,
    val dateIso: String,
    val category: SpecialDateCategory = SpecialDateCategory.OTRA,
    val repeatYearly: Boolean = true,
    val giftOrPlanIdea: String = "",
    val remindDaysBefore: List<Int> = listOf(30, 7, 1, 0),
    val updatedAt: Long,
    val deleted: Boolean = false
)

@Serializable
enum class GameCardCategory(val label: String) {
    HISTORIA("Nuestra historia"),
    SUENOS("Sueños y futuro"),
    COMPLICIDAD("Complicidad"),
    INTIMIDAD("Intimidad emocional"),
    GRATITUD("Gratitud")
}

@Serializable
data class GamePromptCard(
    val id: String,
    val category: GameCardCategory,
    val question: String,
    val isCustom: Boolean = false,
    val favorite: Boolean = false,
    val savedNote: String = "",
    val updatedAt: Long = 0L,
    val deleted: Boolean = false
)

@Serializable
enum class TruthOrDareType(val label: String) {
    VERDAD("Verdad"),
    RETO("Reto")
}

@Serializable
enum class TruthOrDareIntensity(val label: String) {
    TIERNO("Tierno"),
    DIVERTIDO("Divertido"),
    PROFUNDO("Profundo"),
    ROMANTICO("Romántico")
}

@Serializable
data class TruthOrDareItem(
    val id: String,
    val type: TruthOrDareType,
    val intensity: TruthOrDareIntensity,
    val prompt: String,
    val isCustom: Boolean = false,
    val completedCount: Int = 0,
    val updatedAt: Long = 0L,
    val deleted: Boolean = false
)

@Serializable
data class QuizQuestion(
    val id: String,
    val prompt: String,
    val options: List<String>,
    val partnerAAnswerIndex: Int? = null,
    val partnerBAnswerIndex: Int? = null,
    val isCustom: Boolean = false,
    val updatedAt: Long = 0L,
    val deleted: Boolean = false
)

@Serializable
data class DailyQuestionEntry(
    val id: String,
    val dateIso: String,
    val question: String,
    val partnerAAnswer: String = "",
    val partnerBAnswer: String = "",
    val updatedAt: Long = 0L,
    val deleted: Boolean = false
)

@Serializable
data class ContigoState(
    val profile: CoupleProfile = CoupleProfile(),
    val localPrefs: LocalDevicePrefs = LocalDevicePrefs(),
    val checkIns: List<CheckInEntry> = emptyList(),
    val messages: List<CommunicationMessage> = emptyList(),
    val agreements: List<CoupleAgreement> = emptyList(),
    val datePlans: List<DatePlanItem> = emptyList(),
    val specialDates: List<SpecialDateItem> = emptyList(),
    val gameCards: List<GamePromptCard> = emptyList(),
    val truthOrDares: List<TruthOrDareItem> = emptyList(),
    val quizQuestions: List<QuizQuestion> = emptyList(),
    val dailyQuestions: List<DailyQuestionEntry> = emptyList(),
    val pendingSyncKeys: Set<String> = emptySet()
)

data class CommunicationGuide(
    val id: String,
    val title: String,
    val subtitle: String,
    val steps: List<String>,
    val examplePhrase: String
)

enum class SyncStatus {
    LOCAL_ONLY,
    SYNCING,
    SYNCED,
    ERROR
}

data class SyncFeedback(
    val status: SyncStatus = SyncStatus.LOCAL_ONLY,
    val message: String = "Modo local activo",
    val lastSyncedAt: Long = 0L
)
