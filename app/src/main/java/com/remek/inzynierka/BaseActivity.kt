package com.remek.inzynierka

import android.content.Context
import android.content.SharedPreferences
import android.os.Build
import android.os.Bundle
import android.os.VibrationEffect
import android.os.Vibrator
import androidx.appcompat.app.AppCompatActivity
import com.remek.inzynierka.R

abstract class BaseActivity : AppCompatActivity() {

    lateinit var sharedPreferences: SharedPreferences

    companion object {
        const val PREFS_NAME = "RoomGuardPrefs"
        const val ALARM_MODE_KEY = "alarm_mode"
        const val DARK_MODE_KEY = "dark_mode"
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        sharedPreferences = getSharedPreferences(PREFS_NAME, MODE_PRIVATE)
        setAppTheme()
        super.onCreate(savedInstanceState)
    }

    private fun setAppTheme() {
        val isDarkMode = sharedPreferences.getBoolean(DARK_MODE_KEY, false)
        val isAlarmMode = sharedPreferences.getBoolean(ALARM_MODE_KEY, false)

        val theme = when {
            isAlarmMode && isDarkMode -> R.style.Theme_Inzynierka_Dark_Alarm
            isAlarmMode && !isDarkMode -> R.style.Theme_Inzynierka_Light_Alarm
            isDarkMode -> R.style.Theme_Inzynierka_Dark
            else -> R.style.Theme_Inzynierka_Light
        }
        setTheme(theme)
    }

    fun isDarkMode(): Boolean {
        return sharedPreferences.getBoolean(DARK_MODE_KEY, false)
    }

    fun vibrate() {
        val vibrator = getSystemService(Context.VIBRATOR_SERVICE) as Vibrator
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            vibrator.vibrate(VibrationEffect.createOneShot(50, VibrationEffect.DEFAULT_AMPLITUDE))
        } else {
            @Suppress("DEPRECATION")
            vibrator.vibrate(50)
        }
    }
}