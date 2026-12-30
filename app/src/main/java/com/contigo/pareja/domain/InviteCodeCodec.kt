package com.contigo.pareja.domain

import com.contigo.pareja.model.CoupleProfile
import com.contigo.pareja.model.PartnerRole
import kotlinx.serialization.Serializable
import kotlinx.serialization.encodeToString
import kotlinx.serialization.json.Json
import java.security.SecureRandom

@Serializable
data class CoupleInvitePayload(
    val coupleCode: String,
    val partnerAName: String,
    val partnerBName: String,
    val relationshipStartIso: String,
    val relationshipTitle: String,
    val suggestedRole: PartnerRole = PartnerRole.PARTNER_B,
    val supabaseUrl: String = "",
    val supabaseAnonKey: String = ""
)

object InviteCodeCodec {
    private const val PREFIX = "CONTIGO-V1:"
    private const val ALPHABET = "ABCDEFGHJKMNPQRSTUVWXYZ23456789"
    private const val B64_URL_CHARS = "ABCDEFGHIJKLMNOPQRSTUVWXYZabcdefghijklmnopqrstuvwxyz0123456789-_"
    private val random = SecureRandom()
    private val json = Json { ignoreUnknownKeys = true; encodeDefaults = true }

    fun generateCoupleCode(): String {
        val part1 = buildString(4) {
            repeat(4) { append(ALPHABET[random.nextInt(ALPHABET.length)]) }
        }
        val part2 = buildString(4) {
            repeat(4) { append(ALPHABET[random.nextInt(ALPHABET.length)]) }
        }
        return "$part1-$part2"
    }

    fun normalizeCode(raw: String): String =
        raw.trim().uppercase().replace(" ", "")

    fun encodeInviteToken(
        profile: CoupleProfile,
        supabaseUrl: String,
        supabaseAnonKey: String,
        targetRole: PartnerRole = PartnerRole.PARTNER_B
    ): String {
        val payload = CoupleInvitePayload(
            coupleCode = normalizeCode(profile.coupleCode),
            partnerAName = profile.partnerAName.trim(),
            partnerBName = profile.partnerBName.trim(),
            relationshipStartIso = profile.relationshipStartIso.trim(),
            relationshipTitle = profile.relationshipTitle.trim(),
            suggestedRole = targetRole,
            supabaseUrl = supabaseUrl.trim(),
            supabaseAnonKey = supabaseAnonKey.trim()
        )
        val rawJson = json.encodeToString(payload).toByteArray(Charsets.UTF_8)
        val encoded = encodeBase64Url(rawJson)
        return "$PREFIX$encoded"
    }

    fun buildWhatsAppShareMessage(
        profile: CoupleProfile,
        supabaseUrl: String,
        supabaseAnonKey: String,
        inviterRole: PartnerRole
    ): String {
        val token = encodeInviteToken(
            profile = profile,
            supabaseUrl = supabaseUrl,
            supabaseAnonKey = supabaseAnonKey,
            targetRole = inviterRole.other()
        )
        val inviterName = profile.nameFor(inviterRole)
        return buildString {
            appendLine("Hola amor 💕 Te invito a nuestro espacio privado en Contigo.")
            appendLine("Cuando abras la app, toca \"Tengo una invitación\" y pega este código completo:")
            appendLine()
            appendLine(token)
            appendLine()
            append("Código directo de pareja: ${normalizeCode(profile.coupleCode)} — con cariño, $inviterName")
        }
    }

    fun decodeInviteToken(input: String): CoupleInvitePayload? {
        val text = input.trim()
        val idx = text.indexOf(PREFIX)
        if (idx < 0) return null
        val tokenBody = text.substring(idx + PREFIX.length)
            .lineSequence()
            .firstOrNull()
            ?.trim()
            ?.substringBefore(' ')
            .orEmpty()
        if (tokenBody.isBlank()) return null

        return runCatching {
            val bytes = decodeBase64Url(tokenBody) ?: return null
            val decoded = String(bytes, Charsets.UTF_8)
            val parsed = json.decodeFromString<CoupleInvitePayload>(decoded)
            if (parsed.coupleCode.isBlank()) null
            else parsed.copy(coupleCode = normalizeCode(parsed.coupleCode))
        }.getOrNull()
    }

    private fun encodeBase64Url(bytes: ByteArray): String {
        val out = StringBuilder((bytes.size * 4 + 2) / 3)
        var i = 0
        while (i < bytes.size) {
            val b0 = bytes[i].toInt() and 0xFF
            val hasB1 = i + 1 < bytes.size
            val hasB2 = i + 2 < bytes.size
            val b1 = if (hasB1) bytes[i + 1].toInt() and 0xFF else 0
            val b2 = if (hasB2) bytes[i + 2].toInt() and 0xFF else 0

            val c0 = b0 shr 2
            val c1 = ((b0 and 0x03) shl 4) or (b1 shr 4)
            val c2 = ((b1 and 0x0F) shl 2) or (b2 shr 6)
            val c3 = b2 and 0x3F

            out.append(B64_URL_CHARS[c0])
            out.append(B64_URL_CHARS[c1])
            if (hasB1) out.append(B64_URL_CHARS[c2])
            if (hasB2) out.append(B64_URL_CHARS[c3])
            i += 3
        }
        return out.toString()
    }

    private fun decodeBase64Url(input: String): ByteArray? {
        val clean = input.trimEnd('=')
        if (clean.length % 4 == 1) return null
        val out = ArrayList<Byte>((clean.length * 3) / 4)
        var i = 0
        while (i < clean.length) {
            val v0 = B64_URL_CHARS.indexOf(clean[i])
            val v1 = if (i + 1 < clean.length) B64_URL_CHARS.indexOf(clean[i + 1]) else -1
            if (v0 < 0 || v1 < 0) return null

            val hasV2 = i + 2 < clean.length
            val hasV3 = i + 3 < clean.length
            val v2 = if (hasV2) B64_URL_CHARS.indexOf(clean[i + 2]) else 0
            val v3 = if (hasV3) B64_URL_CHARS.indexOf(clean[i + 3]) else 0
            if (v2 < 0 || v3 < 0) return null

            out.add(((v0 shl 2) or (v1 shr 4)).toByte())
            if (hasV2) {
                out.add((((v1 and 0x0F) shl 4) or (v2 shr 2)).toByte())
            }
            if (hasV3) {
                out.add((((v2 and 0x03) shl 6) or v3).toByte())
            }
            i += 4
        }
        return out.toByteArray()
    }
}
