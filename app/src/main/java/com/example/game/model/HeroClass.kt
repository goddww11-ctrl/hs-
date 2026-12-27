package com.example.game.model

import androidx.annotation.DrawableRes
import androidx.compose.ui.graphics.Color
import com.example.R
import com.example.ui.theme.MageSapphire
import com.example.ui.theme.WarlockViolet
import com.example.ui.theme.WarriorCrimson

enum class HeroClass(
    val titleRu: String,
    val heroNameRu: String,
    val titleBadgeRu: String,
    val loreRu: String,
    val heroPowerNameRu: String,
    val heroPowerDescRu: String,
    val heroPowerCost: Int,
    val passiveNameRu: String,
    val passiveDescRu: String,
    val signatureCardId: String,
    val accentColor: Color,
    @DrawableRes val portraitRes: Int,
    @DrawableRes val bannerArtRes: Int
) {
    WARRIOR(
        titleRu = "Воин",
        heroNameRu = "Гаррет Стальной Щит",
        titleBadgeRu = "Рыцарь Горна",
        loreRu = "Закалённый в битвах защитник, черпающий силу в броне и сокрушительных атаках.",
        heroPowerNameRu = "Поднять щит",
        heroPowerDescRu = "Даёт герою +2 к броне и +1 к атаке в этом ходу.",
        heroPowerCost = 2,
        passiveNameRu = "Закалённая сталь",
        passiveDescRu = "В начале вашего хода герой получает +1 к броне. Существа с Провокацией выходят с +1 к здоровью.",
        signatureCardId = "w_sig_bulwark",
        accentColor = WarriorCrimson,
        portraitRes = R.drawable.img_hero_warrior,
        bannerArtRes = R.drawable.img_art_warrior
    ),
    MAGE(
        titleRu = "Маг",
        heroNameRu = "Архимаг Лира",
        titleBadgeRu = "Владычица Рун",
        loreRu = "Повелительница тайной магии и льда, сжигающая врагов точными заклинаниями.",
        heroPowerNameRu = "Вспышка огня",
        heroPowerDescRu = "Наносит 1 ед. урона выбранному персонажу.",
        heroPowerCost = 2,
        passiveNameRu = "Поток тайны",
        passiveDescRu = "Первое заклинание, которое вы разыгрываете в каждом ходу, стоит на 1 ману меньше.",
        signatureCardId = "m_sig_chronomancy",
        accentColor = MageSapphire,
        portraitRes = R.drawable.img_hero_mage,
        bannerArtRes = R.drawable.img_art_mage
    ),
    WARLOCK(
        titleRu = "Чернокнижник",
        heroNameRu = "Малгор Хранитель Теней",
        titleBadgeRu = "Владыка Душ",
        loreRu = "Повелитель скверны и нежити, жертвующий жизненной силой ради карт и слуг.",
        heroPowerNameRu = "Жизнеотвод",
        heroPowerDescRu = "Герой теряет 2 HP, но вы берёте 1 карту.",
        heroPowerCost = 2,
        passiveNameRu = "Жатва скверны",
        passiveDescRu = "Когда ваше существо погибает, герой восстанавливает 2 HP и наносит 1 урон вражескому герою.",
        signatureCardId = "k_sig_soulreaper",
        accentColor = WarlockViolet,
        portraitRes = R.drawable.img_hero_warlock,
        bannerArtRes = R.drawable.img_art_warlock
    );

    companion object {
        fun fromString(raw: String?): HeroClass =
            entries.firstOrNull { it.name.equals(raw, ignoreCase = true) } ?: WARRIOR
    }
}
