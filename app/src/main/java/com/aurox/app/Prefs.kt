package com.aurox.app

import android.content.Context
import kotlin.random.Random

object Prefs {
    private fun sp(c: Context) = c.getSharedPreferences("aurox_store", Context.MODE_PRIVATE)

    fun assignedPin(c: Context): String {
        val existing = sp(c).getString("assigned_pin", null)
        if (existing != null) return existing
        val generated = Random.nextInt(1000, 9999).toString()
        sp(c).edit().putString("assigned_pin", generated).apply()
        return generated
    }

    fun lockPinToOwner(c: Context) {
        sp(c).edit().putString("assigned_pin", "2484").putBoolean("is_owner", true).apply()
    }

    fun apiKey(c: Context): String = sp(c).getString("api_key", "") ?: ""
    fun setApiKey(c: Context, v: String) = sp(c).edit().putString("api_key", v.trim()).apply()

    fun strategy(c: Context): String = sp(c).getString("strategy_rules", "") ?: ""
    fun setStrategy(c: Context, v: String) = sp(c).edit().putString("strategy_rules", v).apply()

    fun lessons(c: Context): String = sp(c).getString("learned_lessons", "") ?: ""
    fun clearLessons(c: Context) = sp(c).edit().putString("learned_lessons", "").apply()
    fun addLesson(c: Context, entry: String) {
        val items = (lessons(c).split("\n").filter { it.isNotBlank() } + entry.replace("\n", " ")).takeLast(30)
        sp(c).edit().putString("learned_lessons", items.joinToString("\n")).apply()
    }

    fun lastSignalRaw(c: Context): String = sp(c).getString("last_signal_raw", "") ?: ""
    fun setLastSignalRaw(c: Context, v: String) = sp(c).edit().putString("last_signal_raw", v).apply()

    fun moneyPlan(c: Context): String = sp(c).getString("money_plan_text", "") ?: ""
    fun setMoneyPlan(c: Context, v: String) = sp(c).edit().putString("money_plan_text", v).apply()

    fun balance(c: Context): Double = sp(c).getFloat("money_balance", 0f).toDouble()
    fun setBalance(c: Context, v: Double) = sp(c).edit().putFloat("money_balance", v.toFloat()).apply()
}
