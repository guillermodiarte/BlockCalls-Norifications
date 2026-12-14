package com.guillehack.callblocker.util

import android.content.ComponentName
import android.content.Context
import android.content.pm.PackageManager
import androidx.annotation.DrawableRes
import com.guillehack.callblocker.R
import dagger.hilt.android.qualifiers.ApplicationContext
import javax.inject.Inject
import javax.inject.Singleton

enum class AppDisguise(
    val id: String,
    val labelEs: String,
    val descriptionEs: String,
    val aliasClassName: String,
    @DrawableRes val previewRes: Int
) {
    DEFAULT(
        id = "default",
        labelEs = "Bloqueador de Llamadas",
        descriptionEs = "Icono y nombre originales",
        aliasClassName = "com.guillehack.callblocker.MainActivityDefault",
        previewRes = R.mipmap.ic_launcher
    ),
    CALCULATOR(
        id = "calculator",
        labelEs = "Calculadora",
        descriptionEs = "Herramienta de trabajo",
        aliasClassName = "com.guillehack.callblocker.MainActivityCalculator",
        previewRes = R.mipmap.ic_launcher_calculator
    ),
    NOTES(
        id = "notes",
        labelEs = "Notas",
        descriptionEs = "Productividad y oficina",
        aliasClassName = "com.guillehack.callblocker.MainActivityNotes",
        previewRes = R.mipmap.ic_launcher_notes
    ),
    GAME(
        id = "game",
        labelEs = "Block Puzzle",
        descriptionEs = "Juego de bloques",
        aliasClassName = "com.guillehack.callblocker.MainActivityGame",
        previewRes = R.mipmap.ic_launcher_game
    ),
    WEATHER(
        id = "weather",
        labelEs = "Clima",
        descriptionEs = "Utilidad del tiempo",
        aliasClassName = "com.guillehack.callblocker.MainActivityWeather",
        previewRes = R.mipmap.ic_launcher_weather
    );

    companion object {
        fun fromId(id: String): AppDisguise =
            entries.firstOrNull { it.id == id } ?: DEFAULT
    }
}

@Singleton
class AppIconAliasManager @Inject constructor(
    @ApplicationContext private val context: Context
) {
    fun applyDisguise(selected: AppDisguise) {
        val pm = context.packageManager
        AppDisguise.entries.forEach { disguise ->
            val componentName = ComponentName(context.packageName, disguise.aliasClassName)
            val newState = if (disguise == selected) {
                PackageManager.COMPONENT_ENABLED_STATE_ENABLED
            } else {
                PackageManager.COMPONENT_ENABLED_STATE_DISABLED
            }
            val currentState = pm.getComponentEnabledSetting(componentName)
            if (currentState != newState) {
                pm.setComponentEnabledSetting(
                    componentName,
                    newState,
                    PackageManager.DONT_KILL_APP
                )
            }
        }
    }
}
