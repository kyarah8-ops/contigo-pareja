package com.contigo.pareja.domain

import com.contigo.pareja.model.SpecialDateItem
import java.time.LocalDate
import java.time.Period
import java.time.Year
import java.time.temporal.ChronoUnit

data class RelationshipStats(
    val startDate: LocalDate,
    val totalDaysTogether: Long,
    val years: Int,
    val months: Int,
    val days: Int,
    val daysUntilNextAnniversary: Long,
    val nextAnniversaryDate: LocalDate,
    val nextAnniversaryNumber: Int,
    val nextAnniversaryTitle: String,
    val nextDayMilestone: Int?,
    val daysUntilDayMilestone: Long?
)

data class UpcomingSpecialDate(
    val item: SpecialDateItem,
    val nextOccurrence: LocalDate,
    val daysRemaining: Long,
    val turningYears: Int?,
    val shouldNotifyToday: Boolean
)

object AnniversaryCalculator {

    private val dayMilestones = listOf(
        100, 200, 365, 500, 730, 1000, 1500, 1825, 2000, 2500, 3000, 3650, 4000, 5000, 7300, 10000
    )

    private val anniversaryThemes = mapOf(
        1 to "Bodas de Papel",
        2 to "Bodas de Algodón",
        3 to "Bodas de Cuero",
        4 to "Bodas de Lino",
        5 to "Bodas de Madera",
        6 to "Bodas de Hierro",
        7 to "Bodas de Lana",
        8 to "Bodas de Bronce",
        9 to "Bodas de Arcilla",
        10 to "Bodas de Aluminio",
        11 to "Bodas de Acero",
        12 to "Bodas de Seda",
        13 to "Bodas de Encaje",
        14 to "Bodas de Marfil",
        15 to "Bodas de Cristal",
        20 to "Bodas de Porcelana",
        25 to "Bodas de Plata",
        30 to "Bodas de Perla",
        35 to "Bodas de Coral",
        40 to "Bodas de Rubí",
        50 to "Bodas de Oro"
    )

    fun parseIsoDateOrNull(iso: String): LocalDate? =
        runCatching { LocalDate.parse(iso.trim()) }.getOrNull()

    fun safeDateInYear(origin: LocalDate, year: Int): LocalDate {
        val day = if (origin.monthValue == 2 && origin.dayOfMonth == 29 && !Year.isLeap(year.toLong())) {
            28
        } else {
            origin.dayOfMonth
        }
        return LocalDate.of(year, origin.monthValue, day)
    }

    fun traditionalNameForYear(yearNumber: Int): String =
        anniversaryThemes[yearNumber] ?: "Aniversario #$yearNumber"

    fun calculateRelationshipStats(
        startIso: String,
        today: LocalDate = LocalDate.now()
    ): RelationshipStats {
        val parsed = parseIsoDateOrNull(startIso) ?: today
        val effectiveStart = if (parsed.isAfter(today)) today else parsed

        val totalDays = ChronoUnit.DAYS.between(effectiveStart, today).coerceAtLeast(0L)
        val period = Period.between(effectiveStart, today)

        val candidateThisYear = safeDateInYear(effectiveStart, today.year)
        val nextAnniversary = if (!candidateThisYear.isBefore(today)) {
            candidateThisYear
        } else {
            safeDateInYear(effectiveStart, today.year + 1)
        }

        val daysUntilNext = ChronoUnit.DAYS.between(today, nextAnniversary).coerceAtLeast(0L)
        val nextYearNumber = (nextAnniversary.year - effectiveStart.year).coerceAtLeast(1)

        val nextMilestone = dayMilestones.firstOrNull { it > totalDays }
        val daysToMilestone = nextMilestone?.let { it.toLong() - totalDays }

        return RelationshipStats(
            startDate = effectiveStart,
            totalDaysTogether = totalDays,
            years = period.years.coerceAtLeast(0),
            months = period.months.coerceAtLeast(0),
            days = period.days.coerceAtLeast(0),
            daysUntilNextAnniversary = daysUntilNext,
            nextAnniversaryDate = nextAnniversary,
            nextAnniversaryNumber = nextYearNumber,
            nextAnniversaryTitle = traditionalNameForYear(nextYearNumber),
            nextDayMilestone = nextMilestone,
            daysUntilDayMilestone = daysToMilestone
        )
    }

    fun evaluateUpcomingDates(
        items: List<SpecialDateItem>,
        today: LocalDate = LocalDate.now()
    ): List<UpcomingSpecialDate> {
        return items.asSequence()
            .filter { !it.deleted }
            .mapNotNull { item ->
                val baseDate = parseIsoDateOrNull(item.dateIso) ?: return@mapNotNull null
                val nextOccurrence = if (item.repeatYearly) {
                    val thisYear = safeDateInYear(baseDate, today.year)
                    if (!thisYear.isBefore(today)) thisYear else safeDateInYear(baseDate, today.year + 1)
                } else {
                    baseDate
                }
                val daysRemaining = ChronoUnit.DAYS.between(today, nextOccurrence)
                if (!item.repeatYearly && daysRemaining < 0L) {
                    return@mapNotNull null
                }
                val years = if (item.repeatYearly) {
                    (nextOccurrence.year - baseDate.year).takeIf { it > 0 }
                } else {
                    null
                }
                UpcomingSpecialDate(
                    item = item,
                    nextOccurrence = nextOccurrence,
                    daysRemaining = daysRemaining.coerceAtLeast(0L),
                    turningYears = years,
                    shouldNotifyToday = daysRemaining.toInt() in item.remindDaysBefore
                )
            }
            .sortedBy { it.daysRemaining }
            .toList()
    }
}
