package com.contigo.pareja.domain

import android.content.Context
import android.content.Intent
import androidx.core.content.FileProvider
import com.contigo.pareja.model.DatePlanItem
import com.contigo.pareja.model.SpecialDateItem
import java.io.File
import java.time.LocalDate
import java.time.LocalDateTime
import java.time.LocalTime
import java.time.ZoneOffset
import java.time.format.DateTimeFormatter

object IcsCalendarExporter {

    private val basicDateFormat = DateTimeFormatter.ofPattern("yyyyMMdd")
    private val basicDateTimeFormat = DateTimeFormatter.ofPattern("yyyyMMdd'T'HHmmss")
    private val utcStampFormat = DateTimeFormatter.ofPattern("yyyyMMdd'T'HHmmss'Z'")

    fun escapeIcsText(raw: String): String = raw
        .replace("\\", "\\\\")
        .replace(";", "\\;")
        .replace(",", "\\,")
        .replace("\r\n", "\\n")
        .replace("\n", "\\n")

    fun buildSpecialDateIcs(
        item: SpecialDateItem,
        coupleNames: String,
        stampUtc: LocalDateTime = LocalDateTime.now(ZoneOffset.UTC)
    ): String {
        val baseDate = AnniversaryCalculator.parseIsoDateOrNull(item.dateIso) ?: LocalDate.now()
        val startStr = baseDate.format(basicDateFormat)
        val endStr = baseDate.plusDays(1).format(basicDateFormat)
        val stampStr = stampUtc.format(utcStampFormat)

        val descParts = buildList {
            add("Recordatorio de Contigo ($coupleNames)")
            if (item.giftOrPlanIdea.isNotBlank()) {
                add("Idea de regalo o plan: ${item.giftOrPlanIdea}")
            }
        }.joinToString("\n")

        return buildString {
            appendLine("BEGIN:VCALENDAR")
            appendLine("VERSION:2.0")
            appendLine("PRODID:-//Contigo Pareja//Recordatorios//ES")
            appendLine("CALSCALE:GREGORIAN")
            appendLine("METHOD:PUBLISH")
            appendLine("BEGIN:VEVENT")
            appendLine("UID:${item.id}@contigo.pareja")
            appendLine("DTSTAMP:$stampStr")
            appendLine("DTSTART;VALUE=DATE:$startStr")
            appendLine("DTEND;VALUE=DATE:$endStr")
            if (item.repeatYearly) {
                appendLine("RRULE:FREQ=YEARLY")
            }
            appendLine("SUMMARY:${escapeIcsText("${item.title} ♥")}")
            appendLine("DESCRIPTION:${escapeIcsText(descParts)}")
            item.remindDaysBefore.distinct().sortedDescending().forEach { days ->
                appendLine("BEGIN:VALARM")
                appendLine("ACTION:DISPLAY")
                appendLine("DESCRIPTION:${escapeIcsText("Pronto: ${item.title}")}")
                if (days <= 0) {
                    appendLine("TRIGGER:PT9H")
                } else {
                    appendLine("TRIGGER:-P${days}D")
                }
                appendLine("END:VALARM")
            }
            appendLine("END:VEVENT")
            appendLine("END:VCALENDAR")
        }
    }

    fun buildDatePlanIcs(
        plan: DatePlanItem,
        coupleNames: String,
        stampUtc: LocalDateTime = LocalDateTime.now(ZoneOffset.UTC)
    ): String {
        val date = AnniversaryCalculator.parseIsoDateOrNull(plan.scheduledDateIso) ?: LocalDate.now().plusDays(1)
        val parsedTime = runCatching {
            if (plan.scheduledTime.isBlank()) LocalTime.of(19, 30)
            else LocalTime.parse(plan.scheduledTime.trim())
        }.getOrElse { LocalTime.of(19, 30) }

        val startDt = LocalDateTime.of(date, parsedTime)
        val endDt = startDt.plusHours(2)
        val stampStr = stampUtc.format(utcStampFormat)

        val description = buildString {
            append("Cita de pareja ($coupleNames)")
            if (plan.description.isNotBlank()) {
                append("\n${plan.description}")
            }
            append("\nLugar: ${plan.place.label} • Presupuesto: ${plan.budget.label}")
        }

        return buildString {
            appendLine("BEGIN:VCALENDAR")
            appendLine("VERSION:2.0")
            appendLine("PRODID:-//Contigo Pareja//Citas//ES")
            appendLine("CALSCALE:GREGORIAN")
            appendLine("BEGIN:VEVENT")
            appendLine("UID:${plan.id}@contigo.pareja")
            appendLine("DTSTAMP:$stampStr")
            appendLine("DTSTART:${startDt.format(basicDateTimeFormat)}")
            appendLine("DTEND:${endDt.format(basicDateTimeFormat)}")
            appendLine("SUMMARY:${escapeIcsText("Cita: ${plan.title}")}")
            appendLine("LOCATION:${escapeIcsText(plan.place.label)}")
            appendLine("DESCRIPTION:${escapeIcsText(description)}")
            appendLine("BEGIN:VALARM")
            appendLine("ACTION:DISPLAY")
            appendLine("DESCRIPTION:${escapeIcsText("Hoy tienen cita: ${plan.title}")}")
            appendLine("TRIGGER:-PT2H")
            appendLine("END:VALARM")
            appendLine("END:VEVENT")
            appendLine("END:VCALENDAR")
        }
    }

    fun shareIcsFile(context: Context, safeSlug: String, icsContent: String) {
        val dir = File(context.cacheDir, "calendar").apply { mkdirs() }
        val cleanSlug = safeSlug.lowercase()
            .replace(Regex("[^a-z0-9]+"), "_")
            .trim('_')
            .ifBlank { "evento_contigo" }
        val file = File(dir, "$cleanSlug.ics")
        file.writeText(icsContent, Charsets.UTF_8)

        val uri = FileProvider.getUriForFile(
            context,
            "${context.packageName}.fileprovider",
            file
        )

        val viewIntent = Intent(Intent.ACTION_VIEW).apply {
            setDataAndType(uri, "text/calendar")
            addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
        }

        val resolved = viewIntent.resolveActivity(context.packageManager)
        if (resolved != null) {
            context.startActivity(Intent.createChooser(viewIntent, "Guardar en calendario"))
        } else {
            val sendIntent = Intent(Intent.ACTION_SEND).apply {
                type = "text/calendar"
                putExtra(Intent.EXTRA_STREAM, uri)
                addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
            }
            context.startActivity(Intent.createChooser(sendIntent, "Compartir archivo .ics"))
        }
    }
}
