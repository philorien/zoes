package app.zoes.domain

import java.util.Locale
import kotlin.math.roundToLong

object TimeText {
    /** "0:09", "12:30": a running clock, as the desktop's creating page. */
    fun stopwatch(seconds: Long): String {
        val s = seconds.coerceAtLeast(0)
        return "${s / 60}:${padded(s % 60)}"
    }

    /** "0.4s" under a minute, else the stopwatch, as the desktop's `took`. */
    fun took(seconds: Double): String {
        val tenths = (seconds.coerceAtLeast(0.0) * 10).roundToLong() / 10.0
        return if (tenths < 60) String.format(Locale.ROOT, "%.1fs", tenths) else stopwatch(tenths.toLong())
    }

    /** "now", "12m", "3h", "yesterday", "4d", as the desktop's `util::ago`; empty for no time. */
    fun ago(ms: Long, now: Long): String {
        if (ms <= 0) return ""
        val m = (now - ms).coerceAtLeast(0) / 60_000
        return when {
            m == 0L -> "now"
            m < 60 -> "${m}m"
            m < 24 * 60 -> "${m / 60}h"
            m < 48 * 60 -> "yesterday"
            else -> "${m / (24 * 60)}d"
        }
    }

    private fun padded(n: Long) = n.toString().padStart(2, '0')
}
