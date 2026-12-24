package com.yuukifst.orpheus.ui.theme

import com.yuukifst.orpheus.data.preferences.AppThemeMode

enum class AppThemeScheme(val isDark: Boolean = true) {
    LYRE, STYX, EMBER, EURYDICE, PHOSPHOR, COVER, LIGHT(isDark = false), SAKURA(isDark = false)
}

fun resolveAppTheme(appThemeMode: String, systemDark: Boolean): AppThemeScheme =
    when (AppThemeMode.fromStored(appThemeMode)) {
        AppThemeMode.STYX -> AppThemeScheme.STYX
        AppThemeMode.EMBER -> AppThemeScheme.EMBER
        AppThemeMode.EURYDICE -> AppThemeScheme.EURYDICE
        AppThemeMode.PHOSPHOR -> AppThemeScheme.PHOSPHOR
        AppThemeMode.COVER -> AppThemeScheme.COVER
        AppThemeMode.LIGHT -> AppThemeScheme.LIGHT
        AppThemeMode.SAKURA -> AppThemeScheme.SAKURA
        AppThemeMode.FOLLOW_SYSTEM -> if (systemDark) AppThemeScheme.LYRE else AppThemeScheme.LIGHT
        else -> AppThemeScheme.LYRE
    }
