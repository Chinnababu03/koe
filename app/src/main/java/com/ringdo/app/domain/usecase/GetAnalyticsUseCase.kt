package com.ringdo.app.domain.usecase

import com.ringdo.app.data.local.entity.Outcome
import com.ringdo.app.data.repository.ReminderRepository
import java.util.Calendar
import java.util.concurrent.TimeUnit
import javax.inject.Inject

data class AnalyticsData(
    val completionRate: Float,
    val currentStreak: Int,
    val longestStreak: Int,
    val totalSet: Int,
    val totalCompleted: Int,
    val last7DaysCounts: List<DayCount>
)

data class DayCount(
    val dayLabel: String,
    val answered: Int,
    val snoozed: Int,
    val missed: Int
)

class GetAnalyticsUseCase @Inject constructor(
    private val reminderRepository: ReminderRepository
) {
    suspend operator fun invoke(): AnalyticsData {
        val now = System.currentTimeMillis()
        val sevenDaysAgo = now - TimeUnit.DAYS.toMillis(7)

        val outcomeCounts = reminderRepository.getOutcomeCountsForRange(sevenDaysAgo, now)
        val logsForRange = reminderRepository.getLogsForRange(sevenDaysAgo, now)

        val answeredCount = outcomeCounts.firstOrNull { it.outcome == Outcome.ANSWERED.name }?.count ?: 0
        val snoozedCount = outcomeCounts.firstOrNull { it.outcome == Outcome.SNOOZED.name }?.count ?: 0
        val missedCount = outcomeCounts.firstOrNull { it.outcome == Outcome.MISSED.name }?.count ?: 0
        val totalInRange = answeredCount + snoozedCount + missedCount

        val completionRate = if (totalInRange > 0) {
            answeredCount.toFloat() / totalInRange.toFloat()
        } else 0f

        // Build per-day counts for last 7 days
        val dayLabels = listOf("Mon", "Tue", "Wed", "Thu", "Fri", "Sat", "Sun")
        val last7Days = (6 downTo 0).map { daysBack ->
            val cal = Calendar.getInstance().apply {
                timeInMillis = now
                add(Calendar.DAY_OF_YEAR, -daysBack)
            }
            val dayStart = cal.apply {
                set(Calendar.HOUR_OF_DAY, 0); set(Calendar.MINUTE, 0)
                set(Calendar.SECOND, 0); set(Calendar.MILLISECOND, 0)
            }.timeInMillis
            val dayEnd = dayStart + TimeUnit.DAYS.toMillis(1) - 1
            val dayOfWeek = cal.get(Calendar.DAY_OF_WEEK) // 1=Sun, 2=Mon...
            val label = dayLabels[(dayOfWeek + 5) % 7]

            val dayLogs = logsForRange.filter { it.triggeredAt in dayStart..dayEnd }
            DayCount(
                dayLabel = label,
                answered = dayLogs.count { it.outcome == Outcome.ANSWERED },
                snoozed = dayLogs.count { it.outcome == Outcome.SNOOZED },
                missed = dayLogs.count { it.outcome == Outcome.MISSED }
            )
        }

        // Streak calculation: a day "counts" if at least one ANSWERED log
        val streakDays = last7Days.map { it.answered > 0 }
        var currentStreak = 0
        var longestStreak = 0
        var runningStreak = 0

        for (i in streakDays.indices.reversed()) {
            if (streakDays[i]) {
                runningStreak++
                if (i == streakDays.size - 1 || currentStreak == runningStreak - 1) {
                    currentStreak = runningStreak
                }
            } else {
                runningStreak = 0
                if (i == streakDays.size - 1) currentStreak = 0
            }
            if (runningStreak > longestStreak) longestStreak = runningStreak
        }

        return AnalyticsData(
            completionRate = completionRate,
            currentStreak = currentStreak,
            longestStreak = longestStreak,
            totalSet = totalInRange,
            totalCompleted = answeredCount,
            last7DaysCounts = last7Days
        )
    }
}
