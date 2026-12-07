package com.nazim.banglavoicekeyboard.engine

import android.graphics.Color

data class KeyboardTheme(
    val id: String,
    val name: String,
    val bgColor: Int,
    val keyColor: Int,
    val fnKeyColor: Int,
    val accentColor: Int,
    val textColor: Int,
    val tealTextColor: Int,
    val enterTextColor: Int
)

object ThemeRegistry {
    val themes = listOf(
        KeyboardTheme(
            "dark-teal", "Dark Teal",
            Color.parseColor("#1D2428"), Color.parseColor("#364147"),
            Color.parseColor("#2B343A"), Color.parseColor("#68C2B4"),
            Color.parseColor("#EEF3F5"), Color.parseColor("#84DCD0"), Color.parseColor("#102421")
        ),
        KeyboardTheme(
            "amoled", "AMOLED Black",
            Color.parseColor("#090B0D"), Color.parseColor("#1B2026"),
            Color.parseColor("#14181D"), Color.parseColor("#5EEAD4"),
            Color.parseColor("#F8FAFC"), Color.parseColor("#99F6E4"), Color.parseColor("#082F2A")
        ),
        KeyboardTheme(
            "ocean-blue", "Ocean Blue",
            Color.parseColor("#131C2B"), Color.parseColor("#24344D"),
            Color.parseColor("#1C293D"), Color.parseColor("#60A5FA"),
            Color.parseColor("#EFF6FF"), Color.parseColor("#93C5FD"), Color.parseColor("#0F172A")
        ),
        KeyboardTheme(
            "emerald", "Emerald Green",
            Color.parseColor("#12201A"), Color.parseColor("#213A2F"),
            Color.parseColor("#1A2F26"), Color.parseColor("#4ADE80"),
            Color.parseColor("#F0FDF4"), Color.parseColor("#86EFAC"), Color.parseColor("#052E16")
        ),
        KeyboardTheme(
            "royal-purple", "Royal Purple",
            Color.parseColor("#1B1526"), Color.parseColor("#312745"),
            Color.parseColor("#271F38"), Color.parseColor("#C084FC"),
            Color.parseColor("#FAF5FF"), Color.parseColor("#D8B4FE"), Color.parseColor("#2E1065")
        ),
        KeyboardTheme(
            "clean-light", "Clean Light",
            Color.parseColor("#E5EAEF"), Color.parseColor("#FFFFFF"),
            Color.parseColor("#CFD7DF"), Color.parseColor("#0D9488"),
            Color.parseColor("#1E293B"), Color.parseColor("#0F766E"), Color.parseColor("#FFFFFF")
        )
    )

    fun getById(id: String): KeyboardTheme = themes.firstOrNull { it.id == id } ?: themes.first()
}
