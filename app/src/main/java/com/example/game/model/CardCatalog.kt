package com.example.game.model

import androidx.compose.ui.graphics.Color
import com.example.ui.theme.RarityCommon
import com.example.ui.theme.RarityEpic
import com.example.ui.theme.RarityLegendary
import com.example.ui.theme.RarityRare

enum class CardType {
    MINION,
    SPELL
}

enum class CardRarity(val titleRu: String, val craftCost: Int, val color: Color) {
    COMMON("Обычная", 0, RarityCommon),
    RARE("Редкая", 40, RarityRare),
    EPIC("Эпическая", 90, RarityEpic),
    LEGENDARY("Легендарная", 160, RarityLegendary)
}

enum class Keyword(val titleRu: String, val shortRu: String) {
    TAUNT("Провокация", "Щит"),
    DIVINE_SHIELD("Божественный щит", "Бож. щит"),
    CHARGE("Рывок", "Рывок"),
    LIFESTEAL("Похищение жизни", "Вампиризм"),
    POISONOUS("Яд", "Яд"),
    WINDFURY("Неистовство", "2 удара"),
    SPELL_DAMAGE("Урон от заклинаний +1", "+1 Закл.")
}

enum class EffectTiming {
    BATTLECRY,
    DEATHRATTLE,
    SPELL
}

enum class TargetRequirement {
    NONE,
    ANY_ENEMY,
    ANY_CHARACTER,
    FRIENDLY_MINION
}

sealed interface CardEffect {
    val timing: EffectTiming
    val targetRequirement: TargetRequirement

    data class DamageTarget(
        val amount: Int,
        override val timing: EffectTiming,
        override val targetRequirement: TargetRequirement = TargetRequirement.ANY_ENEMY
    ) : CardEffect

    data class DamageAllEnemies(
        val amount: Int,
        override val timing: EffectTiming
    ) : CardEffect {
        override val targetRequirement = TargetRequirement.NONE
    }

    data class DamageAllMinions(
        val amount: Int,
        override val timing: EffectTiming
    ) : CardEffect {
        override val targetRequirement = TargetRequirement.NONE
    }

    data class HealHero(
        val amount: Int,
        override val timing: EffectTiming
    ) : CardEffect {
        override val targetRequirement = TargetRequirement.NONE
    }

    data class GainArmor(
        val amount: Int,
        override val timing: EffectTiming
    ) : CardEffect {
        override val targetRequirement = TargetRequirement.NONE
    }

    data class DrawCards(
        val count: Int,
        override val timing: EffectTiming
    ) : CardEffect {
        override val targetRequirement = TargetRequirement.NONE
    }

    data class SummonToken(
        val tokenId: String,
        val count: Int = 1,
        override val timing: EffectTiming
    ) : CardEffect {
        override val targetRequirement = TargetRequirement.NONE
    }

    data class BuffAllAllies(
        val attackBonus: Int,
        val healthBonus: Int,
        override val timing: EffectTiming
    ) : CardEffect {
        override val targetRequirement = TargetRequirement.NONE
    }

    data class BuffTargetMinion(
        val attackBonus: Int,
        val healthBonus: Int,
        val grantTaunt: Boolean = false,
        val grantDivineShield: Boolean = false,
        override val timing: EffectTiming
    ) : CardEffect {
        override val targetRequirement = TargetRequirement.FRIENDLY_MINION
    }

    data class FreezeTarget(
        val damage: Int,
        override val timing: EffectTiming
    ) : CardEffect {
        override val targetRequirement = TargetRequirement.ANY_ENEMY
    }

    data class FreezeAllEnemyMinions(
        val damage: Int,
        override val timing: EffectTiming
    ) : CardEffect {
        override val targetRequirement = TargetRequirement.NONE
    }

    data class DrainTarget(
        val damage: Int,
        override val timing: EffectTiming
    ) : CardEffect {
        override val targetRequirement = TargetRequirement.ANY_ENEMY
    }

    data class ArmorAndDraw(
        val armor: Int,
        val draw: Int,
        override val timing: EffectTiming
    ) : CardEffect {
        override val targetRequirement = TargetRequirement.NONE
    }

    data class GainTurnMana(
        val amount: Int,
        override val timing: EffectTiming = EffectTiming.SPELL
    ) : CardEffect {
        override val targetRequirement = TargetRequirement.NONE
    }
}

data class CardDefinition(
    val id: String,
    val nameRu: String,
    val manaCost: Int,
    val type: CardType,
    val heroClass: HeroClass?, // null = Neutral
    val rarity: CardRarity,
    val attack: Int = 0,
    val health: Int = 0,
    val keywords: Set<Keyword> = emptySet(),
    val effects: List<CardEffect> = emptyList(),
    val descriptionRu: String,
    val glyphSymbol: String,
    val isToken: Boolean = false,
    val isSignature: Boolean = false,
    val starterUnlocked: Boolean = true
)

data class CampaignBoss(
    val id: String,
    val nameRu: String,
    val titleRu: String,
    val heroClass: HeroClass,
    val maxHp: Int,
    val heroPowerNameRu: String,
    val heroPowerDescRu: String,
    val heroPowerCost: Int,
    val goldReward: Int,
    val deckCardIds: List<String>,
    val introQuoteRu: String
)

object CardCatalog {

    val tokens: List<CardDefinition> = listOf(
        CardDefinition(
            id = "tok_coin",
            nameRu = "Монетка",
            manaCost = 0,
            type = CardType.SPELL,
            heroClass = null,
            rarity = CardRarity.COMMON,
            effects = listOf(CardEffect.GainTurnMana(1)),
            descriptionRu = "Даёт +1 кристалл маны только на этот ход.",
            glyphSymbol = "◈",
            isToken = true
        ),
        CardDefinition(
            id = "tok_skeleton",
            nameRu = "Восставший скелет",
            manaCost = 1,
            type = CardType.MINION,
            heroClass = HeroClass.WARLOCK,
            rarity = CardRarity.COMMON,
            attack = 1,
            health = 1,
            descriptionRu = "Хрупкий воин из склепа.",
            glyphSymbol = "☠",
            isToken = true
        ),
        CardDefinition(
            id = "tok_golem",
            nameRu = "Рунный голем",
            manaCost = 3,
            type = CardType.MINION,
            heroClass = null,
            rarity = CardRarity.COMMON,
            attack = 3,
            health = 3,
            keywords = setOf(Keyword.TAUNT),
            descriptionRu = "Провокация.",
            glyphSymbol = "❖",
            isToken = true
        ),
        CardDefinition(
            id = "tok_wisp",
            nameRu = "Искра тайны",
            manaCost = 1,
            type = CardType.MINION,
            heroClass = HeroClass.MAGE,
            rarity = CardRarity.COMMON,
            attack = 2,
            health = 1,
            keywords = setOf(Keyword.SPELL_DAMAGE),
            descriptionRu = "Урон от заклинаний +1.",
            glyphSymbol = "✦",
            isToken = true
        )
    )

    val collectibleCards: List<CardDefinition> = listOf(
        // === NEUTRAL ===
        CardDefinition(
            id = "n_squire",
            nameRu = "Оруженосец Таверны",
            manaCost = 1,
            type = CardType.MINION,
            heroClass = null,
            rarity = CardRarity.COMMON,
            attack = 1,
            health = 2,
            keywords = setOf(Keyword.TAUNT),
            descriptionRu = "Провокация. Верный страж порога.",
            glyphSymbol = "🛡"
        ),
        CardDefinition(
            id = "n_wolf",
            nameRu = "Стремительный волк",
            manaCost = 2,
            type = CardType.MINION,
            heroClass = null,
            rarity = CardRarity.COMMON,
            attack = 2,
            health = 2,
            keywords = setOf(Keyword.CHARGE),
            descriptionRu = "Рывок. Может атаковать сразу.",
            glyphSymbol = "🐺"
        ),
        CardDefinition(
            id = "n_scholar",
            nameRu = "Следопыт Свитков",
            manaCost = 2,
            type = CardType.MINION,
            heroClass = null,
            rarity = CardRarity.COMMON,
            attack = 2,
            health = 1,
            effects = listOf(CardEffect.DrawCards(1, EffectTiming.BATTLECRY)),
            descriptionRu = "Боевой клич: вы берёте 1 карту.",
            glyphSymbol = "📜"
        ),
        CardDefinition(
            id = "n_cleric",
            nameRu = "Целительница рассвета",
            manaCost = 3,
            type = CardType.MINION,
            heroClass = null,
            rarity = CardRarity.COMMON,
            attack = 2,
            health = 4,
            effects = listOf(CardEffect.HealHero(3, EffectTiming.BATTLECRY)),
            descriptionRu = "Боевой клич: восстанавливает вашему герою 3 HP.",
            glyphSymbol = "✚"
        ),
        CardDefinition(
            id = "n_viper",
            nameRu = "Болотная гадюка",
            manaCost = 3,
            type = CardType.MINION,
            heroClass = null,
            rarity = CardRarity.RARE,
            attack = 1,
            health = 3,
            keywords = setOf(Keyword.POISONOUS, Keyword.TAUNT),
            descriptionRu = "Провокация. Яд: уничтожает любое существо при уроне.",
            glyphSymbol = "🐍"
        ),
        CardDefinition(
            id = "n_crusader",
            nameRu = "Солнечный паладин",
            manaCost = 4,
            type = CardType.MINION,
            heroClass = null,
            rarity = CardRarity.RARE,
            attack = 4,
            health = 3,
            keywords = setOf(Keyword.DIVINE_SHIELD),
            descriptionRu = "Божественный щит.",
            glyphSymbol = "☀"
        ),
        CardDefinition(
            id = "n_sentinel",
            nameRu = "Страж рунных врат",
            manaCost = 5,
            type = CardType.MINION,
            heroClass = null,
            rarity = CardRarity.COMMON,
            attack = 4,
            health = 6,
            keywords = setOf(Keyword.TAUNT),
            descriptionRu = "Провокация. Несокрушимый бастион.",
            glyphSymbol = "⛩"
        ),
        CardDefinition(
            id = "n_dragonling",
            nameRu = "Лазурный дрейк",
            manaCost = 5,
            type = CardType.MINION,
            heroClass = null,
            rarity = CardRarity.EPIC,
            attack = 4,
            health = 4,
            keywords = setOf(Keyword.SPELL_DAMAGE),
            effects = listOf(CardEffect.DrawCards(1, EffectTiming.BATTLECRY)),
            descriptionRu = "Урон от заклинаний +1. Боевой клич: берёте карту.",
            glyphSymbol = "🐉",
            starterUnlocked = false
        ),
        CardDefinition(
            id = "n_ragnaros",
            nameRu = "Титан Кузни Солнца",
            manaCost = 7,
            type = CardType.MINION,
            heroClass = null,
            rarity = CardRarity.LEGENDARY,
            attack = 7,
            health = 7,
            keywords = setOf(Keyword.DIVINE_SHIELD),
            effects = listOf(CardEffect.DamageAllEnemies(2, EffectTiming.BATTLECRY)),
            descriptionRu = "Божественный щит. Боевой клич: 2 урона всем врагам.",
            glyphSymbol = "👑",
            starterUnlocked = false
        ),

        // === WARRIOR ===
        CardDefinition(
            id = "w_shieldbearer",
            nameRu = "Железный латник",
            manaCost = 1,
            type = CardType.MINION,
            heroClass = HeroClass.WARRIOR,
            rarity = CardRarity.COMMON,
            attack = 1,
            health = 3,
            effects = listOf(CardEffect.GainArmor(2, EffectTiming.BATTLECRY)),
            descriptionRu = "Боевой клич: +2 к броне героя.",
            glyphSymbol = "⚔"
        ),
        CardDefinition(
            id = "w_bash",
            nameRu = "Удар щитом",
            manaCost = 2,
            type = CardType.SPELL,
            heroClass = HeroClass.WARRIOR,
            rarity = CardRarity.COMMON,
            effects = listOf(
                CardEffect.DamageTarget(3, EffectTiming.SPELL, TargetRequirement.ANY_ENEMY)
            ),
            descriptionRu = "Наносит 3 ед. урона выбранному врагу.",
            glyphSymbol = "💥"
        ),
        CardDefinition(
            id = "w_berserker",
            nameRu = "Яростный берсерк",
            manaCost = 2,
            type = CardType.MINION,
            heroClass = HeroClass.WARRIOR,
            rarity = CardRarity.COMMON,
            attack = 3,
            health = 2,
            keywords = setOf(Keyword.CHARGE),
            descriptionRu = "Рывок. Врывается в бой мгновенно.",
            glyphSymbol = "🪓"
        ),
        CardDefinition(
            id = "w_block",
            nameRu = "Глухая оборона",
            manaCost = 3,
            type = CardType.SPELL,
            heroClass = HeroClass.WARRIOR,
            rarity = CardRarity.COMMON,
            effects = listOf(CardEffect.ArmorAndDraw(5, 1, EffectTiming.SPELL)),
            descriptionRu = "Даёт +5 к броне. Вы берёте 1 карту.",
            glyphSymbol = "🛡"
        ),
        CardDefinition(
            id = "w_captain",
            nameRu = "Знаменосец Горна",
            manaCost = 3,
            type = CardType.MINION,
            heroClass = HeroClass.WARRIOR,
            rarity = CardRarity.RARE,
            attack = 3,
            health = 3,
            effects = listOf(CardEffect.BuffAllAllies(1, 1, EffectTiming.BATTLECRY)),
            descriptionRu = "Боевой клич: даёт всем союзным существам +1/+1.",
            glyphSymbol = "🚩"
        ),
        CardDefinition(
            id = "w_whirlwind",
            nameRu = "Вихрь клинков",
            manaCost = 4,
            type = CardType.SPELL,
            heroClass = HeroClass.WARRIOR,
            rarity = CardRarity.RARE,
            effects = listOf(CardEffect.DamageAllEnemies(2, EffectTiming.SPELL)),
            descriptionRu = "Наносит 2 ед. урона всем врагам.",
            glyphSymbol = "🌪"
        ),
        CardDefinition(
            id = "w_champion",
            nameRu = "Чемпион арены",
            manaCost = 4,
            type = CardType.MINION,
            heroClass = HeroClass.WARRIOR,
            rarity = CardRarity.COMMON,
            attack = 4,
            health = 4,
            keywords = setOf(Keyword.WINDFURY),
            descriptionRu = "Неистовство: может атаковать дважды за ход.",
            glyphSymbol = "⚡"
        ),
        CardDefinition(
            id = "w_colossus",
            nameRu = "Стальной колосс",
            manaCost = 6,
            type = CardType.MINION,
            heroClass = HeroClass.WARRIOR,
            rarity = CardRarity.EPIC,
            attack = 5,
            health = 7,
            keywords = setOf(Keyword.TAUNT),
            effects = listOf(CardEffect.GainArmor(4, EffectTiming.BATTLECRY)),
            descriptionRu = "Провокация. Боевой клич: +4 к броне героя.",
            glyphSymbol = "🏰",
            starterUnlocked = false
        ),
        CardDefinition(
            id = "w_grom",
            nameRu = "Торвальд Неукротимый",
            manaCost = 7,
            type = CardType.MINION,
            heroClass = HeroClass.WARRIOR,
            rarity = CardRarity.LEGENDARY,
            attack = 6,
            health = 6,
            keywords = setOf(Keyword.CHARGE, Keyword.WINDFURY),
            descriptionRu = "Рывок. Неистовство. Легендарный воитель севера.",
            glyphSymbol = "🔥",
            starterUnlocked = false
        ),

        // === MAGE ===
        CardDefinition(
            id = "m_bolt",
            nameRu = "Ледяная стрела",
            manaCost = 2,
            type = CardType.SPELL,
            heroClass = HeroClass.MAGE,
            rarity = CardRarity.COMMON,
            effects = listOf(CardEffect.FreezeTarget(3, EffectTiming.SPELL)),
            descriptionRu = "Наносит 3 ед. урона врагу и замораживает его.",
            glyphSymbol = "❄"
        ),
        CardDefinition(
            id = "m_apprentice",
            nameRu = "Ученица рун",
            manaCost = 2,
            type = CardType.MINION,
            heroClass = HeroClass.MAGE,
            rarity = CardRarity.COMMON,
            attack = 2,
            health = 3,
            keywords = setOf(Keyword.SPELL_DAMAGE),
            descriptionRu = "Урон от заклинаний +1.",
            glyphSymbol = "🔮"
        ),
        CardDefinition(
            id = "m_intellect",
            nameRu = "Тайный фолиант",
            manaCost = 3,
            type = CardType.SPELL,
            heroClass = HeroClass.MAGE,
            rarity = CardRarity.COMMON,
            effects = listOf(CardEffect.DrawCards(2, EffectTiming.SPELL)),
            descriptionRu = "Вы берёте 2 карты.",
            glyphSymbol = "📖"
        ),
        CardDefinition(
            id = "m_elemental",
            nameRu = "Водный элементаль",
            manaCost = 3,
            type = CardType.MINION,
            heroClass = HeroClass.MAGE,
            rarity = CardRarity.RARE,
            attack = 3,
            health = 4,
            effects = listOf(CardEffect.SummonToken("tok_wisp", 1, EffectTiming.BATTLECRY)),
            descriptionRu = "Боевой клич: призывает Искру тайны (2/1, +1 к заклинаниям).",
            glyphSymbol = "💧"
        ),
        CardDefinition(
            id = "m_fireball",
            nameRu = "Огненный шар",
            manaCost = 4,
            type = CardType.SPELL,
            heroClass = HeroClass.MAGE,
            rarity = CardRarity.COMMON,
            effects = listOf(
                CardEffect.DamageTarget(6, EffectTiming.SPELL, TargetRequirement.ANY_ENEMY)
            ),
            descriptionRu = "Наносит 6 ед. урона выбранному врагу.",
            glyphSymbol = "☄"
        ),
        CardDefinition(
            id = "m_nova",
            nameRu = "Кольцо льда",
            manaCost = 4,
            type = CardType.SPELL,
            heroClass = HeroClass.MAGE,
            rarity = CardRarity.RARE,
            effects = listOf(CardEffect.FreezeAllEnemyMinions(2, EffectTiming.SPELL)),
            descriptionRu = "Наносит 2 урона всем существам врага и замораживает их.",
            glyphSymbol = "❅"
        ),
        CardDefinition(
            id = "m_spellweaver",
            nameRu = "Ткач заклинаний",
            manaCost = 5,
            type = CardType.MINION,
            heroClass = HeroClass.MAGE,
            rarity = CardRarity.COMMON,
            attack = 4,
            health = 5,
            keywords = setOf(Keyword.DIVINE_SHIELD, Keyword.SPELL_DAMAGE),
            descriptionRu = "Божественный щит. Урон от заклинаний +1.",
            glyphSymbol = "✨"
        ),
        CardDefinition(
            id = "m_flamestrike",
            nameRu = "Огненная буря",
            manaCost = 6,
            type = CardType.SPELL,
            heroClass = HeroClass.MAGE,
            rarity = CardRarity.EPIC,
            effects = listOf(CardEffect.DamageAllEnemies(4, EffectTiming.SPELL)),
            descriptionRu = "Наносит 4 ед. урона всем вражеским персонажам.",
            glyphSymbol = "🌋",
            starterUnlocked = false
        ),
        CardDefinition(
            id = "m_antonidas",
            nameRu = "Соларис Звёздный",
            manaCost = 7,
            type = CardType.MINION,
            heroClass = HeroClass.MAGE,
            rarity = CardRarity.LEGENDARY,
            attack = 5,
            health = 7,
            keywords = setOf(Keyword.SPELL_DAMAGE),
            effects = listOf(
                CardEffect.DamageAllEnemies(3, EffectTiming.BATTLECRY),
                CardEffect.DrawCards(1, EffectTiming.BATTLECRY)
            ),
            descriptionRu = "+1 к закл. Боевой клич: 3 урона всем врагам и берёте карту.",
            glyphSymbol = "🌟",
            starterUnlocked = false
        ),

        // === WARLOCK ===
        CardDefinition(
            id = "k_imp",
            nameRu = "Пламенный бес",
            manaCost = 1,
            type = CardType.MINION,
            heroClass = HeroClass.WARLOCK,
            rarity = CardRarity.COMMON,
            attack = 2,
            health = 2,
            effects = listOf(CardEffect.SummonToken("tok_skeleton", 1, EffectTiming.DEATHRATTLE)),
            descriptionRu = "Предсмертный хрип: призывает скелета 1/1.",
            glyphSymbol = "😈"
        ),
        CardDefinition(
            id = "k_drain",
            nameRu = "Вытягивание души",
            manaCost = 2,
            type = CardType.SPELL,
            heroClass = HeroClass.WARLOCK,
            rarity = CardRarity.COMMON,
            effects = listOf(CardEffect.DrainTarget(3, EffectTiming.SPELL)),
            descriptionRu = "Наносит 3 урона врагу и лечит вашего героя на 3 HP.",
            glyphSymbol = "🩸"
        ),
        CardDefinition(
            id = "k_acolyte",
            nameRu = "Жнец склепа",
            manaCost = 2,
            type = CardType.MINION,
            heroClass = HeroClass.WARLOCK,
            rarity = CardRarity.COMMON,
            attack = 2,
            health = 3,
            keywords = setOf(Keyword.LIFESTEAL),
            descriptionRu = "Похищение жизни.",
            glyphSymbol = "🦇"
        ),
        CardDefinition(
            id = "k_necromancer",
            nameRu = "Костяной призыватель",
            manaCost = 3,
            type = CardType.MINION,
            heroClass = HeroClass.WARLOCK,
            rarity = CardRarity.RARE,
            attack = 2,
            health = 3,
            effects = listOf(CardEffect.SummonToken("tok_skeleton", 2, EffectTiming.BATTLECRY)),
            descriptionRu = "Боевой клич: призывает двух скелетов 1/1.",
            glyphSymbol = "💀"
        ),
        CardDefinition(
            id = "k_hellfire",
            nameRu = "Адское пламя",
            manaCost = 4,
            type = CardType.SPELL,
            heroClass = HeroClass.WARLOCK,
            rarity = CardRarity.COMMON,
            effects = listOf(CardEffect.DamageAllMinions(3, EffectTiming.SPELL)),
            descriptionRu = "Наносит 3 ед. урона ВСЕМ существам на поле боя.",
            glyphSymbol = "🔥"
        ),
        CardDefinition(
            id = "k_ritual",
            nameRu = "Тёмный пакт",
            manaCost = 3,
            type = CardType.SPELL,
            heroClass = HeroClass.WARLOCK,
            rarity = CardRarity.RARE,
            effects = listOf(
                CardEffect.BuffTargetMinion(3, 3, grantTaunt = true, grantDivineShield = false, EffectTiming.SPELL)
            ),
            descriptionRu = "Даёт выбранному вашему существу +3/+3 и Провокацию.",
            glyphSymbol = "🕯"
        ),
        CardDefinition(
            id = "k_voidwalker",
            nameRu = "Страж Бездны",
            manaCost = 5,
            type = CardType.MINION,
            heroClass = HeroClass.WARLOCK,
            rarity = CardRarity.COMMON,
            attack = 4,
            health = 5,
            keywords = setOf(Keyword.TAUNT, Keyword.LIFESTEAL),
            descriptionRu = "Провокация. Похищение жизни.",
            glyphSymbol = "👁"
        ),
        CardDefinition(
            id = "k_lich",
            nameRu = "Верховный лич",
            manaCost = 6,
            type = CardType.MINION,
            heroClass = HeroClass.WARLOCK,
            rarity = CardRarity.EPIC,
            attack = 5,
            health = 5,
            effects = listOf(
                CardEffect.SummonToken("tok_golem", 1, EffectTiming.DEATHRATTLE),
                CardEffect.DrawCards(1, EffectTiming.BATTLECRY)
            ),
            descriptionRu = "Клич: берёте карту. Хрип: призывает голема 3/3 с Провокацией.",
            glyphSymbol = "☠",
            starterUnlocked = false
        ),
        CardDefinition(
            id = "k_malganis",
            nameRu = "Владыка Скверны Азриэль",
            manaCost = 7,
            type = CardType.MINION,
            heroClass = HeroClass.WARLOCK,
            rarity = CardRarity.LEGENDARY,
            attack = 6,
            health = 8,
            keywords = setOf(Keyword.LIFESTEAL),
            effects = listOf(
                CardEffect.BuffAllAllies(2, 2, EffectTiming.BATTLECRY)
            ),
            descriptionRu = "Похищение жизни. Боевой клич: все союзные существа получают +2/+2.",
            glyphSymbol = "😈",
            starterUnlocked = false
        ),

        // === HERO SIGNATURE CLASS CARDS (Exclusive to hero deck) ===
        CardDefinition(
            id = "w_sig_bulwark",
            nameRu = "Бастион Железной Короны",
            manaCost = 5,
            type = CardType.MINION,
            heroClass = HeroClass.WARRIOR,
            rarity = CardRarity.LEGENDARY,
            attack = 4,
            health = 6,
            keywords = setOf(Keyword.TAUNT),
            effects = listOf(
                CardEffect.GainArmor(4, EffectTiming.BATTLECRY),
                CardEffect.BuffAllAllies(1, 1, EffectTiming.BATTLECRY)
            ),
            descriptionRu = "Только Воин. Провокация. Клич: +4 к броне и +1/+1 всем союзникам.",
            glyphSymbol = "⚜",
            isSignature = true,
            starterUnlocked = true
        ),
        CardDefinition(
            id = "m_sig_chronomancy",
            nameRu = "Зеркало Звёздных Рун",
            manaCost = 5,
            type = CardType.SPELL,
            heroClass = HeroClass.MAGE,
            rarity = CardRarity.LEGENDARY,
            effects = listOf(
                CardEffect.FreezeTarget(4, EffectTiming.SPELL),
                CardEffect.SummonToken("tok_wisp", 2, EffectTiming.SPELL)
            ),
            descriptionRu = "Только Маг. 4 урона и заморозка врагу. Призывает двух Искр тайны (2/1, +1 закл.).",
            glyphSymbol = "🌌",
            isSignature = true,
            starterUnlocked = true
        ),
        CardDefinition(
            id = "k_sig_soulreaper",
            nameRu = "Жнец Вечной Бездны",
            manaCost = 5,
            type = CardType.MINION,
            heroClass = HeroClass.WARLOCK,
            rarity = CardRarity.LEGENDARY,
            attack = 5,
            health = 5,
            keywords = setOf(Keyword.LIFESTEAL),
            effects = listOf(
                CardEffect.SummonToken("tok_skeleton", 2, EffectTiming.BATTLECRY),
                CardEffect.DamageAllEnemies(2, EffectTiming.DEATHRATTLE)
            ),
            descriptionRu = "Только Чернокнижник. Вампиризм. Клич: 2 скелета 1/1. Хрип: 2 урона всем врагам.",
            glyphSymbol = "🜂",
            isSignature = true,
            starterUnlocked = true
        )
    )

    private val allById: Map<String, CardDefinition> = (collectibleCards + tokens).associateBy { it.id }

    fun getById(id: String): CardDefinition? = allById[id]

    fun signatureCardFor(heroClass: HeroClass): CardDefinition? = getById(heroClass.signatureCardId)

    fun starterUnlockedIds(): List<String> =
        collectibleCards.filter { it.starterUnlocked }.map { it.id }

    fun starterDeckFor(heroClass: HeroClass): List<String> = when (heroClass) {
        HeroClass.WARRIOR -> listOf(
            "w_shieldbearer", "w_shieldbearer", "n_squire", "n_squire",
            "w_bash", "w_bash", "w_berserker", "w_berserker", "n_wolf",
            "w_block", "w_block", "w_captain", "n_cleric",
            "w_whirlwind", "w_champion", "w_champion", "n_crusader",
            "w_sig_bulwark", "n_sentinel", "n_viper"
        )
        HeroClass.MAGE -> listOf(
            "n_squire", "n_scholar", "n_scholar",
            "m_bolt", "m_bolt", "m_apprentice", "m_apprentice", "n_wolf",
            "m_intellect", "m_intellect", "m_elemental", "m_elemental", "n_cleric",
            "m_fireball", "m_fireball", "m_nova", "n_crusader",
            "m_sig_chronomancy", "m_spellweaver", "n_sentinel"
        )
        HeroClass.WARLOCK -> listOf(
            "k_imp", "k_imp", "n_squire", "n_squire",
            "k_drain", "k_drain", "k_acolyte", "k_acolyte", "n_scholar",
            "k_necromancer", "k_necromancer", "k_ritual", "n_viper",
            "k_hellfire", "k_hellfire", "n_cleric", "n_crusader",
            "k_sig_soulreaper", "k_voidwalker", "n_sentinel"
        )
    }

    val campaignBosses: List<CampaignBoss> = listOf(
        CampaignBoss(
            id = "boss_grog",
            nameRu = "Трактирщик Грог",
            titleRu = "Глава I • Порог Таверны",
            heroClass = HeroClass.WARRIOR,
            maxHp = 24,
            heroPowerNameRu = "Крепкий эль",
            heroPowerDescRu = "Получает +2 к броне.",
            heroPowerCost = 2,
            goldReward = 60,
            deckCardIds = starterDeckFor(HeroClass.WARRIOR),
            introQuoteRu = "Садись к огню, путник! Сначала докажи, что достоин моей лучшей кружки!"
        ),
        CampaignBoss(
            id = "boss_elza",
            nameRu = "Ведьма Мороза Эльза",
            titleRu = "Глава II • Ледяной Шпиль",
            heroClass = HeroClass.MAGE,
            maxHp = 28,
            heroPowerNameRu = "Ледяной осколок",
            heroPowerDescRu = "Наносит 1 урон и замораживает цель.",
            heroPowerCost = 2,
            goldReward = 90,
            deckCardIds = starterDeckFor(HeroClass.MAGE),
            introQuoteRu = "Твоя колода превратится в хрустальный лёд ещё до третьего хода."
        ),
        CampaignBoss(
            id = "boss_mort",
            nameRu = "Алхимик Морт",
            titleRu = "Глава III • Подземелье Скверны",
            heroClass = HeroClass.WARLOCK,
            maxHp = 30,
            heroPowerNameRu = "Восстаньте!",
            heroPowerDescRu = "Призывает скелета 1/1.",
            heroPowerCost = 2,
            goldReward = 120,
            deckCardIds = starterDeckFor(HeroClass.WARLOCK),
            introQuoteRu = "Каждая твоя ошибка накормит мою армию костей и теней!"
        ),
        CampaignBoss(
            id = "boss_ignis",
            nameRu = "Лорд Драконов Игнис",
            titleRu = "Финал • Цитадель Пепла",
            heroClass = HeroClass.WARRIOR,
            maxHp = 35,
            heroPowerNameRu = "Дыхание пепла",
            heroPowerDescRu = "Наносит 1 урон всем вашим существам.",
            heroPowerCost = 2,
            goldReward = 200,
            deckCardIds = listOf(
                "w_shieldbearer", "w_shieldbearer", "w_bash", "w_bash",
                "w_berserker", "w_berserker", "w_block", "w_captain",
                "w_whirlwind", "w_champion", "w_champion", "w_colossus",
                "w_colossus", "n_crusader", "n_dragonling", "n_dragonling",
                "n_sentinel", "n_ragnaros", "w_grom", "n_viper"
            ),
            introQuoteRu = "Я испепелил сотни претендентов. Покажи мне силу своей легенды!"
        )
    )
}
