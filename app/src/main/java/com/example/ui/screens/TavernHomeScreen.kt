package com.example.ui.screens

import androidx.activity.compose.BackHandler
import androidx.compose.animation.Crossfade
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBars
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.Login
import androidx.compose.material.icons.filled.EmojiEvents
import androidx.compose.material.icons.filled.Shield
import androidx.compose.material.icons.filled.Star
import androidx.compose.material.icons.filled.Style
import androidx.compose.material.icons.outlined.EmojiEvents
import androidx.compose.material.icons.outlined.Shield
import androidx.compose.material.icons.outlined.Style
import androidx.compose.foundation.clickable
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.NavigationBarItemDefaults
import androidx.compose.material3.NavigationRail
import androidx.compose.material3.NavigationRailItem
import androidx.compose.material3.NavigationRailItemDefaults
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.game.model.ArenaTheme
import com.example.game.model.CampaignBoss
import com.example.game.model.HeroClass
import com.example.ui.theme.BurnishedGold
import com.example.ui.theme.HealthCrimson
import com.example.ui.theme.ManaCrystalBlue
import com.example.ui.theme.ParchmentCream
import com.example.ui.theme.ParchmentMuted
import com.example.ui.theme.TavernBorder
import com.example.ui.theme.TavernMahogany
import com.example.ui.theme.TavernObsidian
import com.example.ui.theme.TavernWoodSurface
import com.example.ui.viewmodel.TavernViewModel
import com.example.ui.viewmodel.UiState

private data class TavernTab(
    val title: String,
    val selectedIcon: ImageVector,
    val unselectedIcon: ImageVector,
    val testTag: String
)

private val TAVERN_TABS = listOf(
    TavernTab("Таверна", Icons.Filled.Shield, Icons.Outlined.Shield, "nav_tab_play"),
    TavernTab("Колоды", Icons.Filled.Style, Icons.Outlined.Style, "nav_tab_decks"),
    TavernTab("Летопись", Icons.Filled.EmojiEvents, Icons.Outlined.EmojiEvents, "nav_tab_profile")
)

@Composable
fun TavernHomeScreen(
    viewModel: TavernViewModel,
    isGuestMode: Boolean,
    onRequestSignIn: () -> Unit,
    onLaunchDuel: (playerHero: HeroClass, deckIds: List<String>, enemyHero: HeroClass, arenaTheme: ArenaTheme) -> Unit,
    onLaunchCampaign: (playerHero: HeroClass, deckIds: List<String>, boss: CampaignBoss) -> Unit,
    completedTutorialStages: Set<Int> = emptySet(),
    onLaunchTutorial: (stageIndex: Int, preferredHero: HeroClass) -> Unit = { _, _ -> },
    onSignOut: () -> Unit
) {
    val profileState by viewModel.profileState.collectAsStateWithLifecycle()
    val decksState by viewModel.decksState.collectAsStateWithLifecycle()
    val historyState by viewModel.matchHistoryState.collectAsStateWithLifecycle()
    val feedback by viewModel.feedbackMessage.collectAsStateWithLifecycle()

    var selectedTab by rememberSaveable { mutableIntStateOf(0) }
    val snackbarHostState = remember { SnackbarHostState() }

    BackHandler(enabled = isGuestMode) {
        onSignOut()
    }

    LaunchedEffect(feedback) {
        val msg = feedback
        if (msg != null) {
            snackbarHostState.showSnackbar(msg)
            viewModel.clearFeedback()
        }
    }

    val profile = (profileState as? UiState.Success)?.data
    val decks = (decksState as? UiState.Success)?.data ?: emptyList()
    val history = (historyState as? UiState.Success)?.data ?: emptyList()

    BoxWithConstraints(modifier = Modifier.fillMaxSize()) {
        val isWideScreen = maxWidth >= 680.dp

        Scaffold(
            containerColor = TavernObsidian,
            snackbarHost = { SnackbarHost(hostState = snackbarHostState) },
            contentWindowInsets = WindowInsets.statusBars,
            topBar = {
                Surface(
                    color = TavernMahogany,
                    border = BorderStroke(1.dp, TavernBorder),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .windowInsetsPadding(WindowInsets.statusBars)
                            .padding(horizontal = 16.dp, vertical = 12.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = "Таверна Легенд",
                            style = MaterialTheme.typography.headlineSmall,
                            color = BurnishedGold
                        )

                        Row(
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            if (isGuestMode) {
                                Surface(
                                    shape = RoundedCornerShape(12.dp),
                                    color = ManaCrystalBlue.copy(alpha = 0.16f),
                                    border = BorderStroke(1.dp, ManaCrystalBlue.copy(alpha = 0.6f)),
                                    modifier = Modifier
                                        .minimumInteractiveComponentSize()
                                        .clickable { onRequestSignIn() }
                                        .testTag("topbar_guest_sign_in")
                                ) {
                                    Row(
                                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp),
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        Icon(
                                            imageVector = Icons.AutoMirrored.Filled.Login,
                                            contentDescription = "Войти",
                                            tint = ManaCrystalBlue,
                                            modifier = Modifier.size(16.dp)
                                        )
                                        Spacer(modifier = Modifier.width(4.dp))
                                        Text(
                                            text = "Гость • Войти",
                                            style = MaterialTheme.typography.labelMedium,
                                            fontWeight = FontWeight.SemiBold,
                                            color = ParchmentCream
                                        )
                                    }
                                }
                            }

                            Surface(
                                shape = RoundedCornerShape(12.dp),
                                color = TavernWoodSurface,
                                border = BorderStroke(1.dp, BurnishedGold.copy(alpha = 0.6f))
                            ) {
                                Row(
                                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp),
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Icon(
                                        imageVector = Icons.Filled.Star,
                                        contentDescription = "Золото",
                                        tint = BurnishedGold,
                                        modifier = Modifier.size(16.dp)
                                    )
                                    Spacer(modifier = Modifier.width(4.dp))
                                    Text(
                                        text = "${profile?.gold ?: 0}",
                                        style = MaterialTheme.typography.labelLarge,
                                        fontWeight = FontWeight.Bold,
                                        color = ParchmentCream
                                    )
                                }
                            }
                        }
                    }
                }
            },
            bottomBar = {
                if (!isWideScreen) {
                    NavigationBar(
                        containerColor = TavernMahogany,
                        windowInsets = WindowInsets.navigationBars
                    ) {
                        TAVERN_TABS.forEachIndexed { index, tab ->
                            val selected = selectedTab == index
                            NavigationBarItem(
                                selected = selected,
                                onClick = { selectedTab = index },
                                icon = {
                                    Icon(
                                        imageVector = if (selected) tab.selectedIcon else tab.unselectedIcon,
                                        contentDescription = tab.title
                                    )
                                },
                                label = { Text(tab.title) },
                                colors = NavigationBarItemDefaults.colors(
                                    selectedIconColor = TavernObsidian,
                                    selectedTextColor = BurnishedGold,
                                    indicatorColor = BurnishedGold,
                                    unselectedIconColor = ParchmentMuted,
                                    unselectedTextColor = ParchmentMuted
                                ),
                                modifier = Modifier.testTag(tab.testTag)
                            )
                        }
                    }
                }
            }
        ) { innerPadding ->
            Row(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(innerPadding)
            ) {
                if (isWideScreen) {
                    NavigationRail(
                        containerColor = TavernMahogany,
                        modifier = Modifier
                            .fillMaxHeight()
                            .windowInsetsPadding(WindowInsets.navigationBars)
                    ) {
                        TAVERN_TABS.forEachIndexed { index, tab ->
                            val selected = selectedTab == index
                            NavigationRailItem(
                                selected = selected,
                                onClick = { selectedTab = index },
                                icon = {
                                    Icon(
                                        imageVector = if (selected) tab.selectedIcon else tab.unselectedIcon,
                                        contentDescription = tab.title
                                    )
                                },
                                label = { Text(tab.title) },
                                colors = NavigationRailItemDefaults.colors(
                                    selectedIconColor = TavernObsidian,
                                    selectedTextColor = BurnishedGold,
                                    indicatorColor = BurnishedGold,
                                    unselectedIconColor = ParchmentMuted,
                                    unselectedTextColor = ParchmentMuted
                                ),
                                modifier = Modifier.testTag(tab.testTag)
                            )
                        }
                    }
                }

                Box(modifier = Modifier.weight(1f).fillMaxSize()) {
                    when (val pState = profileState) {
                        is UiState.Loading -> {
                            Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                                CircularProgressIndicator(color = BurnishedGold)
                            }
                        }
                        is UiState.Error -> {
                            Box(
                                modifier = Modifier
                                    .fillMaxSize()
                                    .padding(24.dp),
                                contentAlignment = Alignment.Center
                            ) {
                                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                                    Text(
                                        text = "Ошибка загрузки данных",
                                        style = MaterialTheme.typography.titleLarge,
                                        color = HealthCrimson
                                    )
                                    Text(
                                        text = pState.message,
                                        style = MaterialTheme.typography.bodyMedium,
                                        color = ParchmentMuted
                                    )
                                }
                            }
                        }
                        is UiState.Success -> {
                            Crossfade(
                                targetState = selectedTab,
                                animationSpec = tween(200),
                                label = "tavern_tab_crossfade"
                            ) { tabIndex ->
                                when (tabIndex) {
                                    0 -> TavernPlayTab(
                                        profile = profile,
                                        decks = decks,
                                        onSelectHero = { viewModel.selectHeroAndStarterDeck(it) },
                                        onSelectPresetDeck = { viewModel.selectPresetDeck(it) },
                                        completedTutorialStages = completedTutorialStages,
                                        onStartTutorial = { stageIndex, heroClass ->
                                            onLaunchTutorial(stageIndex, heroClass)
                                        },
                                        onStartDuel = { enemyHero, arenaTheme ->
                                            val (hero, deckCards) = viewModel.resolveActiveDeckCards(profile, decks)
                                            onLaunchDuel(hero, deckCards, enemyHero, arenaTheme)
                                        },
                                        onStartCampaign = { boss ->
                                            val (hero, deckCards) = viewModel.resolveActiveDeckCards(profile, decks)
                                            onLaunchCampaign(hero, deckCards, boss)
                                        }
                                    )
                                    1 -> DeckBuilderTab(
                                        profile = profile,
                                        decks = decks,
                                        onSelectDeck = { viewModel.selectCustomDeck(it) },
                                        onSaveDeck = { id, name, hero, cardIds ->
                                            viewModel.saveCustomDeck(id, name, hero, cardIds)
                                        },
                                        onDeleteDeck = { viewModel.deleteCustomDeck(it) },
                                        onCraftCard = { viewModel.craftCard(it) }
                                    )
                                    else -> ProfileHistoryTab(
                                        profile = profile,
                                        history = history,
                                        isGuestMode = isGuestMode,
                                        onSignInWithGoogle = onRequestSignIn,
                                        onSignOut = onSignOut
                                    )
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}
