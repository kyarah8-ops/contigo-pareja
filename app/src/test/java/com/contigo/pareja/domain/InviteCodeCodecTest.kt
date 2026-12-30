package com.contigo.pareja.domain

import com.contigo.pareja.model.CoupleProfile
import com.contigo.pareja.model.PartnerRole
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class InviteCodeCodecTest {

    @Test
    fun `round trips whatsapp share message with invite payload`() {
        val profile = CoupleProfile(
            coupleCode = "amor-7k9p",
            partnerAName = "Camila",
            partnerBName = "Mateo",
            relationshipStartIso = "2021-05-10",
            relationshipTitle = "Bodas de Papel"
        )

        val message = InviteCodeCodec.buildWhatsAppShareMessage(
            profile = profile,
            supabaseUrl = "https://demo.supabase.co",
            supabaseAnonKey = "anon_key_12345678901234567890",
            inviterRole = PartnerRole.PARTNER_A
        )

        assertTrue(message.contains("CONTIGO-V1:"))
        val decoded = InviteCodeCodec.decodeInviteToken(message)
        assertNotNull(decoded)
        assertEquals("AMOR-7K9P", decoded?.coupleCode)
        assertEquals("Camila", decoded?.partnerAName)
        assertEquals("Mateo", decoded?.partnerBName)
        assertEquals("https://demo.supabase.co", decoded?.supabaseUrl)
        assertEquals(PartnerRole.PARTNER_B, decoded?.suggestedRole)
    }

    @Test
    fun `returns null for invalid token`() {
        assertNull(InviteCodeCodec.decodeInviteToken("CONTIGO-V1:not-valid-base64"))
        assertNull(InviteCodeCodec.decodeInviteToken("hola amor"))
    }
}
