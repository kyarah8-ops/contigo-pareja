package com.contigo.pareja.domain

import com.contigo.pareja.model.SpecialDateCategory
import com.contigo.pareja.model.SpecialDateItem
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import java.time.LocalDate

class AnniversaryCalculatorTest {

    @Test
    fun `calculates total days and next anniversary accurately`() {
        val today = LocalDate.of(2026, 12, 29)
        val stats = AnniversaryCalculator.calculateRelationshipStats("2024-06-18", today)

        assertEquals(2, stats.years)
        assertEquals(6, stats.months)
        assertEquals(11, stats.days)
        assertEquals(924L, stats.totalDaysTogether)
        assertEquals(LocalDate.of(2027, 6, 18), stats.nextAnniversaryDate)
        assertEquals(3, stats.nextAnniversaryNumber)
        assertEquals("Bodas de Cuero", stats.nextAnniversaryTitle)
        assertEquals(1000, stats.nextDayMilestone)
        assertEquals(76L, stats.daysUntilDayMilestone)
    }

    @Test
    fun `handles leap day anniversary in non leap years`() {
        val today = LocalDate.of(2025, 2, 1)
        val stats = AnniversaryCalculator.calculateRelationshipStats("2024-02-29", today)

        assertEquals(LocalDate.of(2025, 2, 28), stats.nextAnniversaryDate)
        assertEquals(27L, stats.daysUntilNextAnniversary)
    }

    @Test
    fun `evaluates upcoming special dates and reminder triggers`() {
        val today = LocalDate.of(2026, 12, 29)
        val dates = listOf(
            SpecialDateItem(
                id = "bday",
                title = "Cumpleaños de Mateo",
                dateIso = "1994-01-05",
                category = SpecialDateCategory.CUMPLEANOS,
                repeatYearly = true,
                remindDaysBefore = listOf(30, 7, 1, 0),
                updatedAt = 1L
            ),
            SpecialDateItem(
                id = "one_time_past",
                title = "Evento pasado",
                dateIso = "2025-01-01",
                category = SpecialDateCategory.OTRA,
                repeatYearly = false,
                updatedAt = 1L
            )
        )

        val upcoming = AnniversaryCalculator.evaluateUpcomingDates(dates, today)
        assertEquals(1, upcoming.size)
        val first = upcoming.first()
        assertEquals(7L, first.daysRemaining)
        assertEquals(33, first.turningYears)
        assertTrue(first.shouldNotifyToday)
        assertFalse(first.item.deleted)
    }
}
