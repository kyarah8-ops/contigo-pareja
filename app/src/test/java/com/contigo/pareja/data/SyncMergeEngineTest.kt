package com.contigo.pareja.data

import com.contigo.pareja.model.CheckInEntry
import com.contigo.pareja.model.CommunicationMessage
import com.contigo.pareja.model.ContigoState
import com.contigo.pareja.model.CoupleProfile
import com.contigo.pareja.model.MessageCategory
import com.contigo.pareja.model.MoodType
import com.contigo.pareja.model.PartnerRole
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class SyncMergeEngineTest {

    @Test
    fun `exports pending rows and merges newer remote items without clobbering newer pending edits`() {
        val localMsg = CommunicationMessage(
            id = "msg_1",
            authorRole = PartnerRole.PARTNER_A,
            category = MessageCategory.APRECIO,
            requestOrNote = "Versión local más reciente",
            createdAt = 100L,
            updatedAt = 500L
        )
        val localCheckIn = CheckInEntry(
            id = "chk_a",
            authorRole = PartnerRole.PARTNER_A,
            dateIso = "2026-12-29",
            mood = MoodType.RADIANTE,
            loveTankLevel = 5,
            gratitudeNote = "Gracias por el café",
            updatedAt = 200L
        )
        val partnerCheckIn = CheckInEntry(
            id = "chk_b",
            authorRole = PartnerRole.PARTNER_B,
            dateIso = "2026-12-29",
            mood = MoodType.CARINOSO,
            loveTankLevel = 5,
            gratitudeNote = "Te amo",
            updatedAt = 600L
        )

        val localState = ContigoState(
            profile = CoupleProfile(coupleCode = "SOL-4821", updatedAt = 100L),
            checkIns = listOf(localCheckIn),
            messages = listOf(localMsg),
            pendingSyncKeys = setOf(
                SyncMergeEngine.syncKey(SyncItemType.MESSAGE, "msg_1"),
                SyncMergeEngine.syncKey(SyncItemType.CHECK_IN, "chk_a")
            )
        )

        val exported = SyncMergeEngine.exportPendingRows(localState)
        assertEquals(2, exported.size)

        // Simulate partner device sending a stale msg_1 (updatedAt=300) and a new chk_b (updatedAt=600)
        val partnerState = ContigoState(
            profile = CoupleProfile(coupleCode = "SOL-4821", updatedAt = 100L),
            checkIns = listOf(partnerCheckIn),
            messages = listOf(localMsg.copy(requestOrNote = "Versión vieja remota", updatedAt = 300L)),
            pendingSyncKeys = setOf(
                SyncMergeEngine.syncKey(SyncItemType.CHECK_IN, "chk_b"),
                SyncMergeEngine.syncKey(SyncItemType.MESSAGE, "msg_1")
            )
        )
        val remoteRows = SyncMergeEngine.exportPendingRows(partnerState)

        val merged = SyncMergeEngine.mergeRemoteRows(localState, remoteRows)
        val mergedMsg = merged.messages.first { it.id == "msg_1" }
        assertEquals("Versión local más reciente", mergedMsg.requestOrNote)
        assertEquals(2, merged.checkIns.size)
        assertTrue(merged.checkIns.any { it.id == "chk_b" && it.gratitudeNote == "Te amo" })
    }
}
