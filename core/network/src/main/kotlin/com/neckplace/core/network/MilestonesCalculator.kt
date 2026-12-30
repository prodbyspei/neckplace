package com.neckplace.core.network

import java.time.Instant
import java.time.LocalDate
import java.time.YearMonth
import java.time.ZoneId
import java.time.ZoneOffset
import java.time.temporal.ChronoUnit

enum class MilestoneKind(val labelTr: String) {
    YEARLY_ANNIVERSARY("Yıl Dönümü"),
    MONTHLY_ANNIVERSARY("Ay Dönümü"),
    DAY_COUNT("Gün Dönümü"),
    CUSTOM_ANNUAL("Özel Gün"),
}

data class CustomSpecialDay(
    val id: String,
    val title: String,
    val month: Int,
    val dayOfMonth: Int,
)

data class MilestoneCountdown(
    val id: String,
    val title: String,
    val kind: MilestoneKind,
    val targetDateEpochMillis: Long,
    val daysRemaining: Int,
    val dateLabelTr: String,
)

/**
 * Pure Kotlin calculator for yearly/monthly anniversaries, day-count milestones,
 * custom annual special days (e.g., birthdays), and local reminder trigger times.
 */
object MilestonesCalculator {
    const val MAX_CUSTOM_DAYS = 20
    const val MAX_CUSTOM_TITLE_LENGTH = 60
    const val DEFAULT_REMINDER_HOUR = 9

    private val DAY_MILESTONES = listOf(
        30, 50, 100, 200, 300, 365, 500, 730, 1000, 1500, 2000, 3000, 3650, 5000,
    )
    private val ISTANBUL_ZONE: ZoneId = ZoneId.of("Europe/Istanbul")

    fun nextAnnualOccurrence(
        month: Int,
        dayOfMonth: Int,
        today: LocalDate,
    ): LocalDate {
        val safeMonth = month.coerceIn(1, 12)
        val thisYearDate = safeDate(today.year, safeMonth, dayOfMonth)
        return if (!thisYearDate.isBefore(today)) {
            thisYearDate
        } else {
            safeDate(today.year + 1, safeMonth, dayOfMonth)
        }
    }

    fun nextMonthlyOccurrence(
        startDate: LocalDate,
        today: LocalDate,
    ): Pair<LocalDate, Long> {
        val baseMonths = ChronoUnit.MONTHS.between(
            YearMonth.from(startDate),
            YearMonth.from(today),
        ).coerceAtLeast(1L)
        var monthsAhead = baseMonths
        while (true) {
            val ym = YearMonth.from(startDate).plusMonths(monthsAhead)
            val candidate = safeDate(ym.year, ym.monthValue, startDate.dayOfMonth)
            if (!candidate.isBefore(today)) {
                return candidate to monthsAhead
            }
            monthsAhead++
        }
    }

    fun nextDayMilestone(
        startDate: LocalDate,
        today: LocalDate,
    ): Pair<LocalDate, Int> {
        val elapsedDays = ChronoUnit.DAYS.between(startDate, today).toInt().coerceAtLeast(0)
        val targetCount = DAY_MILESTONES.firstOrNull { it >= elapsedDays }
            ?: (((elapsedDays / 500) + 1) * 500)
        return startDate.plusDays(targetCount.toLong()) to targetCount
    }

    fun computeUpcomingMilestones(
        dates: RelationshipDates,
        customDays: List<CustomSpecialDay>,
        today: LocalDate = LocalDate.now(ISTANBUL_ZONE),
        maxItems: Int = 6,
    ): List<MilestoneCountdown> {
        val items = mutableListOf<MilestoneCountdown>()
        val primaryStartMillis = dates.anniversaryDateEpochMillis ?: dates.firstMetDateEpochMillis
        if (primaryStartMillis != null) {
            val startDate = Instant.ofEpochMilli(primaryStartMillis).atZone(ZoneOffset.UTC).toLocalDate()
            val annualTarget = nextAnnualOccurrence(startDate.monthValue, startDate.dayOfMonth, today)
            val yearsCount = (annualTarget.year - startDate.year).coerceAtLeast(1)
            items.add(
                toCountdown(
                    id = "auto_yearly",
                    title = "$yearsCount. Yıl Dönümü",
                    kind = MilestoneKind.YEARLY_ANNIVERSARY,
                    targetDate = annualTarget,
                    today = today,
                ),
            )

            val (monthlyTarget, monthsCount) = nextMonthlyOccurrence(startDate, today)
            if (monthlyTarget != annualTarget) {
                items.add(
                    toCountdown(
                        id = "auto_monthly",
                        title = "$monthsCount. Ay Dönümü",
                        kind = MilestoneKind.MONTHLY_ANNIVERSARY,
                        targetDate = monthlyTarget,
                        today = today,
                    ),
                )
            }

            val (dayTarget, dayCount) = nextDayMilestone(startDate, today)
            items.add(
                toCountdown(
                    id = "auto_day_$dayCount",
                    title = "$dayCount. Gün",
                    kind = MilestoneKind.DAY_COUNT,
                    targetDate = dayTarget,
                    today = today,
                ),
            )
        }

        customDays.forEach { custom ->
            val targetDate = nextAnnualOccurrence(custom.month, custom.dayOfMonth, today)
            items.add(
                toCountdown(
                    id = "custom_${custom.id}",
                    title = custom.title,
                    kind = MilestoneKind.CUSTOM_ANNUAL,
                    targetDate = targetDate,
                    today = today,
                ),
            )
        }

        return items
            .sortedWith(compareBy<MilestoneCountdown> { it.daysRemaining }.thenBy { it.kind.ordinal })
            .take(maxItems.coerceAtLeast(1))
    }

    fun formatRemainingLabelTr(daysRemaining: Int): String {
        return when {
            daysRemaining <= 0 -> "Bugün!"
            daysRemaining == 1 -> "Yarın"
            else -> "$daysRemaining gün kaldı"
        }
    }

    /**
     * Parses `GG.AA` or `GG.AA.YYYY` into `(dayOfMonth, month)` using leap-year validation for `29.02`.
     */
    fun parseDayMonthInput(raw: String): Result<Pair<Int, Int>> {
        val clean = raw.trim()
        val parts = clean.split('.', '/', '-')
        if (parts.size < 2 || parts.size > 3) {
            return Result.failure(IllegalArgumentException("Biçim GG.AA olmalı (ör. 14.02)."))
        }
        val day = parts[0].toIntOrNull()
        val month = parts[1].toIntOrNull()
        if (day == null || month == null || month !in 1..12 || day !in 1..31) {
            return Result.failure(IllegalArgumentException("Geçerli bir gün ve ay gir (ör. 14.02)."))
        }
        val validationYear = 2024 // leap year so 29.02 is accepted
        val valid = runCatching { LocalDate.of(validationYear, month, day) }.isSuccess
        if (!valid) {
            return Result.failure(IllegalArgumentException("Geçersiz takvim günü girdin (ör. 14.02)."))
        }
        return Result.success(day to month)
    }

    fun computeReminderTriggerEpochMillis(
        milestone: MilestoneCountdown,
        daysBefore: Int,
        hourOfDay: Int = DEFAULT_REMINDER_HOUR,
        nowEpochMillis: Long = System.currentTimeMillis(),
        zoneId: ZoneId = ISTANBUL_ZONE,
    ): Long? {
        val targetDate = Instant.ofEpochMilli(milestone.targetDateEpochMillis)
            .atZone(ZoneOffset.UTC)
            .toLocalDate()
        val reminderDate = targetDate.minusDays(daysBefore.coerceAtLeast(0).toLong())
        val triggerMillis = reminderDate
            .atTime(hourOfDay.coerceIn(0, 23), 0)
            .atZone(zoneId)
            .toInstant()
            .toEpochMilli()
        return if (triggerMillis > nowEpochMillis) triggerMillis else null
    }

    private fun safeDate(year: Int, month: Int, desiredDay: Int): LocalDate {
        val ym = YearMonth.of(year, month)
        return ym.atDay(desiredDay.coerceIn(1, ym.lengthOfMonth()))
    }

    private fun toCountdown(
        id: String,
        title: String,
        kind: MilestoneKind,
        targetDate: LocalDate,
        today: LocalDate,
    ): MilestoneCountdown {
        val epochMillis = targetDate.atStartOfDay().toInstant(ZoneOffset.UTC).toEpochMilli()
        val daysRemaining = ChronoUnit.DAYS.between(today, targetDate).toInt().coerceAtLeast(0)
        return MilestoneCountdown(
            id = id,
            title = title,
            kind = kind,
            targetDateEpochMillis = epochMillis,
            daysRemaining = daysRemaining,
            dateLabelTr = CoupleDocumentMapper.formatEpochForDisplay(epochMillis),
        )
    }
}
