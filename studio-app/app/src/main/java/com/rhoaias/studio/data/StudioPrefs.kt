package com.rhoaias.studio.data

import android.content.Context

enum class ThemeMode { SYSTEM, LIGHT, DARK }
enum class HomeSort { RECENT, NAME, CREATED }

/** Preferencias del propio Estudio (tema, orden del inicio). */
class StudioPrefs(context: Context) {
    private val sp = context.getSharedPreferences("estudio", Context.MODE_PRIVATE)

    var themeMode: ThemeMode
        get() = runCatching { ThemeMode.valueOf(sp.getString("tema", "SYSTEM")!!) }.getOrDefault(ThemeMode.SYSTEM)
        set(v) = sp.edit().putString("tema", v.name).apply()

    var dynamicColor: Boolean
        get() = sp.getBoolean("color_dinamico", true)
        set(v) = sp.edit().putBoolean("color_dinamico", v).apply()

    var sort: HomeSort
        get() = runCatching { HomeSort.valueOf(sp.getString("orden", "RECENT")!!) }.getOrDefault(HomeSort.RECENT)
        set(v) = sp.edit().putString("orden", v.name).apply()
}
