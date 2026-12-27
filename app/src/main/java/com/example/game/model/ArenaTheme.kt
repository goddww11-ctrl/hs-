package com.example.game.model

import androidx.annotation.DrawableRes
import androidx.compose.ui.graphics.Color
import com.example.R

enum class ArenaTheme(
    val titleRu: String,
    val subtitleRu: String,
    val accentColor: Color,
    val particleColor: Color,
    val secondaryParticleColor: Color,
    @DrawableRes val boardRes: Int
) {
    INFERNAL(
        titleRu = "Инфернальная",
        subtitleRu = "Лава и огненные угли",
        accentColor = Color(0xFFF97316),
        particleColor = Color(0xFFFB923C),
        secondaryParticleColor = Color(0xFFEF4444),
        boardRes = R.drawable.img_arena_infernal
    ),
    SHADOW(
        titleRu = "Жуткая",
        subtitleRu = "Тёмная магия и тени",
        accentColor = Color(0xFFA855F7),
        particleColor = Color(0xFFC084FC),
        secondaryParticleColor = Color(0xFF10B981),
        boardRes = R.drawable.img_arena_shadow
    ),
    ARCANE(
        titleRu = "Магическая",
        subtitleRu = "Магия стихий и рун",
        accentColor = Color(0xFF38BDF8),
        particleColor = Color(0xFF60A5FA),
        secondaryParticleColor = Color(0xFFFBBF24),
        boardRes = R.drawable.img_arena_arcane
    );

    fun next(): ArenaTheme = entries[(ordinal + 1) % entries.size]

    companion object {
        fun forBoss(bossId: String?): ArenaTheme = when (bossId) {
            "boss_elza" -> ARCANE
            "boss_mort" -> SHADOW
            "boss_ignis" -> INFERNAL
            else -> INFERNAL
        }
    }
}
