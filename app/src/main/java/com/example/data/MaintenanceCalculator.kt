package com.example.data

import java.text.NumberFormat
import java.text.SimpleDateFormat
import java.util.Calendar
import java.util.Date
import java.util.Locale
import kotlin.math.ceil
import kotlin.math.max
import kotlin.math.min

object MaintenanceCalculator {

    private val arabicMonthNames = arrayOf(
        "يناير", "فبراير", "مارس", "أبريل", "مايو", "يونيو",
        "يوليو", "أغسطس", "سبتمبر", "أكتوبر", "نوفمبر", "ديسمبر"
    )

    fun evaluate(
        item: MaintenanceItem,
        currentOdometerKm: Int,
        carLicenseExpiryMillis: Long? = null,
        leadDaysOverride: Int? = null,
        nowMillis: Long = System.currentTimeMillis()
    ): MaintenanceItemState {
        // Compute KM tracking
        val nextDueKm = item.intervalKm?.takeIf { it > 0 }?.let { item.lastDoneKm + it }
        val remainingKm = nextDueKm?.let { it - currentOdometerKm }
        val kmProgress = if (item.intervalKm != null && item.intervalKm > 0 && remainingKm != null) {
            (remainingKm.toFloat() / item.intervalKm.toFloat()).coerceIn(0f, 1f)
        } else null

        val kmStatus = when {
            remainingKm == null || item.intervalKm == null || item.intervalKm <= 0 -> null
            remainingKm <= 0 -> MaintenanceStatus.OVERDUE
            remainingKm <= max(item.remindBeforeKm, (item.intervalKm * 0.12f).toInt()) -> MaintenanceStatus.DUE_SOON
            else -> MaintenanceStatus.OK
        }

        // Compute Date tracking (for License renewal, sync with CarProfile license expiry if provided)
        val effectiveNextDueDateMillis = when {
            item.isLicenseRenewal && carLicenseExpiryMillis != null -> carLicenseExpiryMillis
            item.intervalDays != null && item.intervalDays > 0 -> item.lastDoneDateMillis + item.intervalDays.toLong() * DAY_MILLIS
            else -> null
        }

        val remainingDays = effectiveNextDueDateMillis?.let {
            ceil((it - nowMillis).toDouble() / DAY_MILLIS.toDouble()).toInt()
        }

        val dayInterval = item.intervalDays?.takeIf { it > 0 } ?: 365
        val dayProgress = if (remainingDays != null) {
            (remainingDays.toFloat() / dayInterval.toFloat()).coerceIn(0f, 1f)
        } else null

        val leadDays = max(
            item.remindBeforeDays,
            leadDaysOverride ?: item.remindBeforeDays
        ).coerceAtLeast(1)

        val dayStatus = when {
            remainingDays == null -> null
            remainingDays <= 0 -> MaintenanceStatus.OVERDUE
            remainingDays <= leadDays -> MaintenanceStatus.DUE_SOON
            else -> MaintenanceStatus.OK
        }

        // Pick worst status and tightest remaining progress
        val worstStatus = when {
            kmStatus == MaintenanceStatus.OVERDUE || dayStatus == MaintenanceStatus.OVERDUE -> MaintenanceStatus.OVERDUE
            kmStatus == MaintenanceStatus.DUE_SOON || dayStatus == MaintenanceStatus.DUE_SOON -> MaintenanceStatus.DUE_SOON
            else -> MaintenanceStatus.OK
        }

        val progressRemaining = when {
            kmProgress != null && dayProgress != null -> min(kmProgress, dayProgress)
            kmProgress != null -> kmProgress
            dayProgress != null -> dayProgress
            else -> 1f
        }

        val statusBonus = when (worstStatus) {
            MaintenanceStatus.OVERDUE -> 200.0
            MaintenanceStatus.DUE_SOON -> 100.0
            MaintenanceStatus.OK -> 0.0
        }
        val overdueBoost = if (worstStatus == MaintenanceStatus.OVERDUE) {
            val kmOver = if (remainingKm != null && remainingKm < 0) -remainingKm / 100.0 else 0.0
            val dayOver = if (remainingDays != null && remainingDays < 0) -remainingDays.toDouble() else 0.0
            kmOver + dayOver
        } else 0.0

        val urgencyRank = statusBonus + ((1f - progressRemaining) * 90.0) + overdueBoost

        return MaintenanceItemState(
            item = item,
            status = worstStatus,
            progressRemaining = progressRemaining,
            remainingKm = remainingKm,
            remainingDays = remainingDays,
            nextDueKm = nextDueKm,
            nextDueDateMillis = effectiveNextDueDateMillis,
            urgencyRank = urgencyRank
        )
    }

    fun daysUntil(targetMillis: Long, nowMillis: Long = System.currentTimeMillis()): Int {
        return ceil((targetMillis - nowMillis).toDouble() / DAY_MILLIS.toDouble()).toInt()
    }

    fun computeMonthlySpending(logs: List<ServiceLog>, monthsCount: Int = 6): List<MonthlySpending> {
        val cal = Calendar.getInstance()
        val result = mutableListOf<MonthlySpending>()
        // Go oldest -> newest so chart flows chronologically (reversed/natural in RTL or LTR clearly labeled)
        for (offset in monthsCount - 1 downTo 0) {
            val monthCal = (cal.clone() as Calendar).apply {
                set(Calendar.DAY_OF_MONTH, 1)
                set(Calendar.HOUR_OF_DAY, 0)
                set(Calendar.MINUTE, 0)
                set(Calendar.SECOND, 0)
                set(Calendar.MILLISECOND, 0)
                add(Calendar.MONTH, -offset)
            }
            val year = monthCal.get(Calendar.YEAR)
            val month = monthCal.get(Calendar.MONTH)
            val matching = logs.filter { log ->
                val lc = Calendar.getInstance().apply { timeInMillis = log.dateMillis }
                lc.get(Calendar.YEAR) == year && lc.get(Calendar.MONTH) == month
            }
            result.add(
                MonthlySpending(
                    year = year,
                    monthZeroIndexed = month,
                    labelAr = arabicMonthNames[month],
                    totalEgp = matching.sumOf { it.costEgp },
                    count = matching.size
                )
            )
        }
        return result
    }

    fun formatNumber(value: Int): String {
        val nf = NumberFormat.getIntegerInstance(Locale.US)
        return nf.format(value)
    }

    fun formatCost(value: Double): String {
        val nf = NumberFormat.getIntegerInstance(Locale.US)
        return "${nf.format(value.toLong())} ج.م"
    }

    fun formatDateAr(millis: Long): String {
        val cal = Calendar.getInstance().apply { timeInMillis = millis }
        val day = cal.get(Calendar.DAY_OF_MONTH)
        val month = arabicMonthNames[cal.get(Calendar.MONTH)]
        val year = cal.get(Calendar.YEAR)
        return "$day $month $year"
    }

    fun formatShortDate(millis: Long): String {
        val fmt = SimpleDateFormat("dd/MM/yyyy", Locale.US)
        return fmt.format(Date(millis))
    }

    fun formatRemainingKmAr(remainingKm: Int): String {
        return when {
            remainingKm < 0 -> "عدّت بـ ${formatNumber(-remainingKm)} كم"
            remainingKm == 0 -> "ميعادها دلوقتي"
            else -> "فاضل ${formatNumber(remainingKm)} كم"
        }
    }

    fun formatRemainingDaysAr(remainingDays: Int): String {
        return when {
            remainingDays < -1 -> "عدّت بـ ${formatNumber(-remainingDays)} يوم"
            remainingDays == -1 -> "عدّت امبارح"
            remainingDays == 0 -> "ميعادها النهاردة"
            remainingDays == 1 -> "فاضل يوم واحد"
            remainingDays == 2 -> "فاضل يومين"
            remainingDays in 3..10 -> "فاضل ${formatNumber(remainingDays)} أيام"
            else -> "فاضل ${formatNumber(remainingDays)} يوم"
        }
    }

    fun formatMonthsLabel(days: Int): String {
        return when {
            days >= 365 && days % 365 == 0 -> {
                val years = days / 365
                when (years) {
                    1 -> "سنة"
                    2 -> "سنتين"
                    else -> "$years سنين"
                }
            }
            days >= 30 && days % 30 == 0 -> {
                val months = days / 30
                when (months) {
                    1 -> "شهر"
                    2 -> "شهرين"
                    in 3..10 -> "$months شهور"
                    else -> "$months شهر"
                }
            }
            else -> "$days يوم"
        }
    }
}
