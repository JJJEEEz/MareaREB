package com.example.reb.util

import android.content.Context
import android.content.SharedPreferences

class UserPreferences(context: Context) {
    private val prefs: SharedPreferences = context.getSharedPreferences("reb_user_prefs", Context.MODE_PRIVATE)

    var showWeightChart: Boolean
        get() = prefs.getBoolean(KEY_SHOW_WEIGHT_CHART, false)
        set(value) = prefs.edit().putBoolean(KEY_SHOW_WEIGHT_CHART, value).apply()

    companion object {
        private const val KEY_SHOW_WEIGHT_CHART = "key_show_weight_chart"
    }
}
