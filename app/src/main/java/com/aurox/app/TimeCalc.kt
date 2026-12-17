package com.aurox.app

import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

object TimeCalc {
    val FRAMES = listOf("5s", "10s", "15s", "30s", "1m", "2m", "3m", "5m")

    class TradePlan(
        val entry: String,
        val expiry: String,
        val mtgWindows: List<String>,
        val leadSeconds: Int
    )

    fun secondsFor(label: String): Int = when (label) {
        "5s" -> 5
        "10s" -> 10
        "15s" -> 15
        "30s" -> 30
        "1m" -> 60
        "2m" -> 120
        "3m" -> 180
        "5m" -> 300
        else -> 60
    }

    // Ensures clean whole-minute alignment with at least 18s prep buffer; skips late candles cleanly.
    fun buildPlan(label: String, mtgSteps: Int, nowMs: Long = System.currentTimeMillis()): TradePlan {
        val durMs = secondsFor(label) * 1000L
        val isMinuteBased = durMs >= 60_000L
        val fmt = SimpleDateFormat(if (isMinuteBased) "HH:mm" else "HH:mm:ss", Locale.US)

        val entryMs: Long = if (isMinuteBased) {
            var candidate = (nowMs / 60_000L + 1) * 60_000L
            if (candidate - nowMs < 18_000L) {
                candidate += 60_000L
            }
            candidate
        } else {
            ((nowMs + 4_000L) / 1_000L + 1) * 1_000L
        }

        val expiryMs = entryMs + durMs
        val mtgList = ArrayList<String>()
        for (step in 1..mtgSteps) {
            val sStart = entryMs + durMs * step
            val sEnd = entryMs + durMs * (step + 1)
            mtgList.add("MTG$step: ${fmt.format(Date(sStart))} -> ${fmt.format(Date(sEnd))}")
        }

        val leadSec = ((entryMs - nowMs) / 1_000L).toInt().coerceAtLeast(1)
        return TradePlan(
            entry = fmt.format(Date(entryMs)),
            expiry = fmt.format(Date(expiryMs)),
            mtgWindows = mtgList,
            leadSeconds = leadSec
        )
    }
}
