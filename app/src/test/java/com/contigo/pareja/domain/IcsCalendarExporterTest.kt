package com.contigo.pareja.domain

import com.contigo.pareja.model.DateBudget
import com.contigo.pareja.model.DateEnergy
import com.contigo.pareja.model.DatePlace
import com.contigo.pareja.model.DatePlanItem
import com.contigo.pareja.model.DatePlanStatus
import com.contigo.pareja.model.SpecialDateCategory
import com.contigo.pareja.model.SpecialDateItem
import org.junit.Assert.assertTrue
import org.junit.Test
import java.time.LocalDateTime

class IcsCalendarExporterTest {

    @Test
    fun `builds valid yearly VEVENT with alarms and escaped text`() {
        val item = SpecialDateItem(
            id = "anniv_1",
            title = "Aniversario, cena y flores",
            dateIso = "2022-06-18",
            category = SpecialDateCategory.ANIVERSARIO,
            repeatYearly = true,
            giftOrPlanIdea = "Reserva especial; llevar carta",
            remindDaysBefore = listOf(7, 0),
            updatedAt = 10L
        )

        val ics = IcsCalendarExporter.buildSpecialDateIcs(
            item = item,
            coupleNames = "Camila & Mateo",
            stampUtc = LocalDateTime.of(2026, 12, 29, 12, 0, 0)
        )

        assertTrue(ics.contains("BEGIN:VCALENDAR"))
        assertTrue(ics.contains("DTSTART;VALUE=DATE:20220618"))
        assertTrue(ics.contains("RRULE:FREQ=YEARLY"))
        assertTrue(ics.contains("SUMMARY:Aniversario\\, cena y flores ♥"))
        assertTrue(ics.contains("TRIGGER:-P7D"))
        assertTrue(ics.contains("TRIGGER:PT9H"))
        assertTrue(ics.contains("END:VCALENDAR"))
    }

    @Test
    fun `builds timed VEVENT for scheduled date plan`() {
        val plan = DatePlanItem(
            id = "date_99",
            title = "Picnic en la sala",
            description = "Velas y música suave",
            budget = DateBudget.ECONOMICA,
            place = DatePlace.EN_CASA,
            energy = DateEnergy.ROMANTICA,
            status = DatePlanStatus.PLANEADA,
            scheduledDateIso = "2027-01-14",
            scheduledTime = "20:15",
            updatedAt = 10L
        )

        val ics = IcsCalendarExporter.buildDatePlanIcs(
            plan = plan,
            coupleNames = "Camila & Mateo",
            stampUtc = LocalDateTime.of(2026, 12, 29, 12, 0, 0)
        )

        assertTrue(ics.contains("DTSTART:20270114T201500"))
        assertTrue(ics.contains("DTEND:20270114T221500"))
        assertTrue(ics.contains("LOCATION:En casa"))
        assertTrue(ics.contains("TRIGGER:-PT2H"))
    }
}
