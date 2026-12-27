package com.example.game.tutorial

import com.example.game.engine.BattleEngine
import com.example.game.engine.BattleLogEntry
import com.example.game.engine.BattlePhase
import com.example.game.engine.BattleState
import com.example.game.engine.BoardMinion
import com.example.game.engine.HandCard
import com.example.game.engine.HeroCombatState
import com.example.game.engine.MatchMode
import com.example.game.engine.Side
import com.example.game.model.ArenaTheme
import com.example.game.model.CardCatalog
import com.example.game.model.HeroClass
import com.example.game.model.Keyword

data class TutorialRound(
    val stageIndex: Int, // 1..6
    val id: String,
    val titleRu: String,
    val shortTitleRu: String,
    val mechanicBadgeRu: String,
    val descriptionRu: String,
    val heroClass: HeroClass,
    val arenaTheme: ArenaTheme,
    val isFinalDuel: Boolean = false
)

object TutorialCatalog {

    val rounds: List<TutorialRound> = listOf(
        TutorialRound(
            stageIndex = 1,
            id = "tut_1_summon",
            titleRu = "Раунд 1 • Мана и призыв",
            shortTitleRu = "Призыв",
            mechanicBadgeRu = "Мана и Рывок",
            descriptionRu = "Познакомьтесь с маной, перетаскиванием существ из руки и механикой «Рывок».",
            heroClass = HeroClass.WARRIOR,
            arenaTheme = ArenaTheme.INFERNAL
        ),
        TutorialRound(
            stageIndex = 2,
            id = "tut_2_taunt",
            titleRu = "Раунд 2 • Провокация и атака",
            shortTitleRu = "Провокация",
            mechanicBadgeRu = "Щит и Неистовство",
            descriptionRu = "Научитесь пробивать стража с «Провокацией» и наносить двойной удар «Неистовством».",
            heroClass = HeroClass.WARRIOR,
            arenaTheme = ArenaTheme.INFERNAL
        ),
        TutorialRound(
            stageIndex = 3,
            id = "tut_3_spells",
            titleRu = "Раунд 3 • Заклинания и Лёд",
            shortTitleRu = "Заклинания",
            mechanicBadgeRu = "Заморозка",
            descriptionRu = "Усильте заклинания, заморозьте врага «Ледяной стрелой» и ударьте двойным «Расколом льда».",
            heroClass = HeroClass.MAGE,
            arenaTheme = ArenaTheme.ARCANE
        ),
        TutorialRound(
            stageIndex = 4,
            id = "tut_4_hero_power",
            titleRu = "Раунд 4 • Сила героя",
            shortTitleRu = "Сила героя",
            mechanicBadgeRu = "Улучшение и Вдохновение",
            descriptionRu = "Улучшите силу героя до 1 маны и активируйте существ с «Вдохновением».",
            heroClass = HeroClass.WARRIOR,
            arenaTheme = ArenaTheme.INFERNAL
        ),
        TutorialRound(
            stageIndex = 5,
            id = "tut_5_deathrattle",
            titleRu = "Раунд 5 • Хрип и Вампиризм",
            shortTitleRu = "Хрип",
            mechanicBadgeRu = "Вампиризм и гибель",
            descriptionRu = "Используйте «Похищение жизни» и разменяйте существо с «Предсмертным хрипом».",
            heroClass = HeroClass.WARLOCK,
            arenaTheme = ArenaTheme.SHADOW
        ),
        TutorialRound(
            stageIndex = 6,
            id = "tut_6_final_duel",
            titleRu = "Раунд 6 • Настоящий бой!",
            shortTitleRu = "Финал",
            mechanicBadgeRu = "Полная дуэль",
            descriptionRu = "Сразитесь с настоящим соперником в полной партии. Кнопка «Подсказка» всегда рядом!",
            heroClass = HeroClass.WARRIOR,
            arenaTheme = ArenaTheme.ARCANE,
            isFinalDuel = true
        )
    )

    fun roundByStage(stageIndex: Int): TutorialRound =
        rounds.firstOrNull { it.stageIndex == stageIndex } ?: rounds.first()

    fun buildStageState(stageIndex: Int, preferredHero: HeroClass = HeroClass.WARRIOR): BattleState {
        val round = roundByStage(stageIndex)
        return when (round.stageIndex) {
            1 -> buildStage1Summon(round)
            2 -> buildStage2Taunt(round)
            3 -> buildStage3Spells(round)
            4 -> buildStage4HeroPower(round)
            5 -> buildStage5Deathrattle(round)
            else -> buildStage6FinalDuel(round, preferredHero)
        }
    }

    private fun hand(vararg pairs: Pair<String, String>): List<HandCard> =
        pairs.mapNotNull { (instanceId, cardId) ->
            CardCatalog.getById(cardId)?.let { HandCard(instanceId, it) }
        }

    private fun minion(
        instanceId: String,
        cardId: String,
        attack: Int? = null,
        health: Int? = null,
        extraKeywords: Set<Keyword> = emptySet(),
        attacksRemaining: Int = 1,
        frozen: Boolean = false
    ): BoardMinion {
        val def = CardCatalog.getById(cardId) ?: error("Missing card $cardId")
        val hp = health ?: def.health
        return BoardMinion(
            instanceId = instanceId,
            definition = def,
            attack = attack ?: def.attack,
            currentHealth = hp,
            maxHealth = hp,
            keywords = def.keywords + extraKeywords,
            attacksRemainingThisTurn = attacksRemaining,
            frozen = frozen
        )
    }

    private fun fillerDeck(ids: List<String>) = ids.mapNotNull { CardCatalog.getById(it) }

    private fun buildStage1Summon(round: TutorialRound): BattleState = BattleState(
        mode = MatchMode.TUTORIAL,
        tutorialStage = round.stageIndex,
        arenaTheme = round.arenaTheme,
        phase = BattlePhase.PLAYER_TURN,
        turnNumber = 1,
        player = HeroCombatState(
            side = Side.PLAYER,
            nameRu = "Ученик",
            heroClass = HeroClass.WARRIOR,
            hp = 30,
            maxHp = 30,
            armor = 1,
            mana = 3,
            maxMana = 3,
            deck = fillerDeck(listOf("w_bash", "w_captain", "n_wolf", "w_block", "n_cleric")),
            hand = hand("tut_hc_1" to "w_berserker", "tut_hc_2" to "n_squire")
        ),
        enemy = HeroCombatState(
            side = Side.ENEMY,
            nameRu = "Манекен Таверны",
            heroClass = HeroClass.MAGE,
            hp = 6,
            maxHp = 6,
            mana = 1,
            maxMana = 1,
            deck = fillerDeck(listOf("n_squire", "n_wolf", "n_scholar")),
            hand = hand("tut_ec_1" to "n_squire")
        ),
        battleLog = listOf(
            BattleLogEntry("log_0", 1, "Раунд 1: перетащите «Яростного берсерка» на стол и атакуйте!", true)
        ),
        nextInstanceSeq = 200
    )

    private fun buildStage2Taunt(round: TutorialRound): BattleState = BattleState(
        mode = MatchMode.TUTORIAL,
        tutorialStage = round.stageIndex,
        arenaTheme = round.arenaTheme,
        phase = BattlePhase.PLAYER_TURN,
        turnNumber = 2,
        player = HeroCombatState(
            side = Side.PLAYER,
            nameRu = "Ученик",
            heroClass = HeroClass.WARRIOR,
            hp = 26,
            maxHp = 30,
            armor = 2,
            mana = 3,
            maxMana = 3,
            deck = fillerDeck(listOf("w_block", "n_cleric", "w_captain", "n_sentinel")),
            hand = hand("tut_hc_1" to "w_bash", "tut_hc_2" to "w_shieldbearer"),
            board = listOf(minion("tut_pm_1", "w_champion", attacksRemaining = 2))
        ),
        enemy = HeroCombatState(
            side = Side.ENEMY,
            nameRu = "Страж Порога",
            heroClass = HeroClass.WARRIOR,
            hp = 4,
            maxHp = 4,
            mana = 2,
            maxMana = 2,
            deck = fillerDeck(listOf("n_squire", "n_wolf")),
            hand = hand("tut_ec_1" to "n_squire"),
            board = listOf(minion("tut_em_1", "n_squire", attack = 1, health = 2, attacksRemaining = 0))
        ),
        battleLog = listOf(
            BattleLogEntry("log_0", 2, "Раунд 2: сначала уберите врага с «Провокацией», затем бейте героя!", true)
        ),
        nextInstanceSeq = 200
    )

    private fun buildStage3Spells(round: TutorialRound): BattleState = BattleState(
        mode = MatchMode.TUTORIAL,
        tutorialStage = round.stageIndex,
        arenaTheme = round.arenaTheme,
        phase = BattlePhase.PLAYER_TURN,
        turnNumber = 3,
        player = HeroCombatState(
            side = Side.PLAYER,
            nameRu = "Ученик Магии",
            heroClass = HeroClass.MAGE,
            hp = 25,
            maxHp = 30,
            mana = 6,
            maxMana = 6,
            deck = fillerDeck(listOf("m_intellect", "m_fireball", "m_nova", "m_elemental")),
            hand = hand(
                "tut_hc_1" to "m_apprentice",
                "tut_hc_2" to "m_bolt",
                "tut_hc_3" to "m_frost_shatter"
            )
        ),
        enemy = HeroCombatState(
            side = Side.ENEMY,
            nameRu = "Ледяной Голем",
            heroClass = HeroClass.WARRIOR,
            hp = 10,
            maxHp = 10,
            mana = 3,
            maxMana = 3,
            deck = fillerDeck(listOf("n_squire", "n_wolf")),
            hand = hand("tut_ec_1" to "n_wolf"),
            board = listOf(minion("tut_em_1", "n_sentinel", attack = 3, health = 6, attacksRemaining = 0))
        ),
        battleLog = listOf(
            BattleLogEntry("log_0", 3, "Раунд 3: поставьте Ученицу рун (+1 к закл.), заморозьте и разбейте врага!", true)
        ),
        nextInstanceSeq = 200
    )

    private fun buildStage4HeroPower(round: TutorialRound): BattleState = BattleState(
        mode = MatchMode.TUTORIAL,
        tutorialStage = round.stageIndex,
        arenaTheme = round.arenaTheme,
        phase = BattlePhase.PLAYER_TURN,
        turnNumber = 4,
        player = HeroCombatState(
            side = Side.PLAYER,
            nameRu = "Воевода",
            heroClass = HeroClass.WARRIOR,
            hp = 24,
            maxHp = 30,
            armor = 2,
            mana = 8,
            maxMana = 8,
            deck = fillerDeck(listOf("w_block", "w_captain", "w_whirlwind")),
            hand = hand(
                "tut_hc_1" to "w_justicar_blade",
                "tut_hc_2" to "w_shield_slam"
            ),
            board = listOf(minion("tut_pm_1", "w_banner_inspire", attacksRemaining = 1))
        ),
        enemy = HeroCombatState(
            side = Side.ENEMY,
            nameRu = "Чемпион Кубка",
            heroClass = HeroClass.MAGE,
            hp = 9,
            maxHp = 9,
            mana = 3,
            maxMana = 3,
            deck = fillerDeck(listOf("n_squire", "n_wolf")),
            hand = hand("tut_ec_1" to "n_squire"),
            board = listOf(minion("tut_em_1", "tok_skeleton", attack = 1, health = 1, attacksRemaining = 0))
        ),
        battleLog = listOf(
            BattleLogEntry("log_0", 4, "Раунд 4: улучшите силу героя, примените её и добейте врага броней!", true)
        ),
        nextInstanceSeq = 200
    )

    private fun buildStage5Deathrattle(round: TutorialRound): BattleState = BattleState(
        mode = MatchMode.TUTORIAL,
        tutorialStage = round.stageIndex,
        arenaTheme = round.arenaTheme,
        phase = BattlePhase.PLAYER_TURN,
        turnNumber = 4,
        player = HeroCombatState(
            side = Side.PLAYER,
            nameRu = "Тёмный Адепт",
            heroClass = HeroClass.WARLOCK,
            hp = 18,
            maxHp = 30,
            mana = 5,
            maxMana = 5,
            deck = fillerDeck(listOf("k_imp", "k_acolyte", "k_voidwalker", "n_cleric")),
            hand = hand(
                "tut_hc_1" to "k_drain",
                "tut_hc_2" to "k_grave_pact"
            ),
            board = listOf(minion("tut_pm_1", "k_soul_alchemist", attacksRemaining = 1))
        ),
        enemy = HeroCombatState(
            side = Side.ENEMY,
            nameRu = "Рыцарь Рассвета",
            heroClass = HeroClass.WARRIOR,
            hp = 8,
            maxHp = 8,
            mana = 3,
            maxMana = 3,
            deck = fillerDeck(listOf("n_squire", "n_wolf")),
            hand = hand("tut_ec_1" to "n_squire"),
            board = listOf(minion("tut_em_1", "n_crusader", attack = 4, health = 3, attacksRemaining = 0))
        ),
        battleLog = listOf(
            BattleLogEntry("log_0", 4, "Раунд 5: полечитесь Вампиризмом и вызовите Предсмертный хрип!", true)
        ),
        nextInstanceSeq = 200
    )

    private fun buildStage6FinalDuel(round: TutorialRound, preferredHero: HeroClass): BattleState {
        val enemyHero = if (preferredHero == HeroClass.MAGE) HeroClass.WARLOCK else HeroClass.MAGE
        val deckIds = CardCatalog.presetDecksFor(preferredHero).firstOrNull()?.cardIds
            ?: CardCatalog.starterDeckFor(preferredHero)
        val raw = BattleEngine.createDuelMatch(
            playerHero = preferredHero,
            playerDeckIds = deckIds,
            enemyHero = enemyHero,
            arenaTheme = round.arenaTheme,
            enemyName = "Наставник Таверны (${enemyHero.titleRu})"
        ).copy(
            mode = MatchMode.TUTORIAL,
            tutorialStage = round.stageIndex
        )
        return BattleEngine.confirmMulligan(raw).copy(
            battleLog = listOf(
                BattleLogEntry("log_0", 1, "Финальный бой обучения! Если нужно — жмите «Подсказка».", true)
            )
        )
    }
}
