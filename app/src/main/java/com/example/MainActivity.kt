package com.example

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.credentials.CredentialManager
import androidx.lifecycle.ViewModelProvider.AndroidViewModelFactory.Companion.APPLICATION_KEY
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.lifecycle.viewmodel.initializer
import androidx.lifecycle.viewmodel.viewModelFactory
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.rememberNavController
import com.example.data.PlayerRepository
import com.example.data.attemptAutoSignIn
import com.example.data.authStateFlow
import com.example.data.signOut
import com.example.ui.screens.AuthScreen
import com.example.ui.screens.BattleScreen
import com.example.ui.screens.TavernHomeScreen
import com.example.ui.theme.BurnishedGold
import com.example.ui.theme.TavernaTheme
import com.example.ui.viewmodel.BattleViewModel
import com.example.ui.viewmodel.TavernViewModel
import com.google.firebase.Firebase
import com.google.firebase.auth.auth
import com.google.firebase.firestore.FirebaseFirestore

const val ROUTE_TAVERN = "tavern"
const val ROUTE_BATTLE = "battle"

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        setContent {
            TavernaTheme {
                AppContent()
            }
        }
    }
}

@Composable
fun AppContent() {
    val auth = Firebase.auth
    val currentUser by auth.authStateFlow().collectAsStateWithLifecycle(initialValue = auth.currentUser)
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val credentialManager = remember(context) { CredentialManager.create(context) }

    var checkingAutoSignIn by remember { mutableStateOf(currentUser == null) }

    LaunchedEffect(Unit) {
        if (auth.currentUser == null) {
            attemptAutoSignIn(
                context = context,
                credentialManager = credentialManager,
                onAuthSuccess = { checkingAutoSignIn = false },
                onUnauthenticated = { checkingAutoSignIn = false },
                scope = scope
            )
        } else {
            checkingAutoSignIn = false
        }
    }

    val user = currentUser
    if (user == null) {
        if (checkingAutoSignIn) {
            Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                CircularProgressIndicator(color = BurnishedGold)
            }
        } else {
            AuthScreen(onAuthSuccess = { checkingAutoSignIn = false })
        }
    } else {
        val uid = user.uid
        key(uid) {
            AuthenticatedAppRoot(
                currentUserId = uid,
                userDisplayName = user.displayName,
                onSignOut = {
                    signOut(credentialManager = credentialManager, scope = scope)
                }
            )
        }
    }
}

@Composable
private fun AuthenticatedAppRoot(
    currentUserId: String,
    userDisplayName: String?,
    onSignOut: () -> Unit
) {
    val tavernViewModel: TavernViewModel = viewModel(
        key = currentUserId,
        factory = viewModelFactory {
            initializer {
                val app = checkNotNull(this[APPLICATION_KEY]) {
                    "APPLICATION_KEY missing from CreationExtras"
                }
                val databaseId = app.getString(R.string.firestore_database_id)
                val db = FirebaseFirestore.getInstance(databaseId)
                TavernViewModel(
                    repository = PlayerRepository(db),
                    currentUserId = currentUserId,
                    userDisplayName = userDisplayName
                )
            }
        }
    )

    val battleViewModel: BattleViewModel = viewModel(
        key = "battle_$currentUserId",
        factory = viewModelFactory {
            initializer { BattleViewModel() }
        }
    )

    val navController = rememberNavController()

    NavHost(
        navController = navController,
        startDestination = ROUTE_TAVERN
    ) {
        composable(ROUTE_TAVERN) {
            TavernHomeScreen(
                viewModel = tavernViewModel,
                onLaunchDuel = { playerHero, deckIds, enemyHero ->
                    battleViewModel.startDuel(
                        playerHero = playerHero,
                        playerDeckIds = deckIds,
                        enemyHero = enemyHero,
                        onMatchFinished = { finishedState ->
                            tavernViewModel.recordBattleResult(finishedState)
                        }
                    )
                    navController.navigate(ROUTE_BATTLE)
                },
                onLaunchCampaign = { playerHero, deckIds, boss ->
                    battleViewModel.startCampaign(
                        playerHero = playerHero,
                        playerDeckIds = deckIds,
                        boss = boss,
                        onMatchFinished = { finishedState ->
                            tavernViewModel.recordBattleResult(finishedState)
                        }
                    )
                    navController.navigate(ROUTE_BATTLE)
                },
                onSignOut = onSignOut
            )
        }

        composable(ROUTE_BATTLE) {
            val battleState by battleViewModel.battleState.collectAsStateWithLifecycle()
            val activeState = battleState
            if (activeState == null) {
                LaunchedEffect(Unit) {
                    navController.popBackStack(ROUTE_TAVERN, inclusive = false)
                }
            } else {
                BattleScreen(
                    state = activeState,
                    onToggleMulligan = { battleViewModel.toggleMulliganCard(it) },
                    onConfirmMulligan = { battleViewModel.confirmMulligan() },
                    onHandCardClick = { battleViewModel.onHandCardClicked(it) },
                    onPlayerMinionClick = { battleViewModel.onPlayerMinionClicked(it) },
                    onEnemyMinionClick = { battleViewModel.onEnemyMinionClicked(it) },
                    onPlayerHeroClick = { battleViewModel.onPlayerHeroClicked() },
                    onEnemyHeroClick = { battleViewModel.onEnemyHeroClicked() },
                    onHeroPowerClick = { battleViewModel.onHeroPowerClicked() },
                    onCancelTargeting = { battleViewModel.cancelTargeting() },
                    onEndTurn = { battleViewModel.endTurn() },
                    onConcede = { battleViewModel.concedeMatch() },
                    onDismissInspect = { battleViewModel.dismissInspect() },
                    onExitToTavern = {
                        battleViewModel.clearBattle()
                        navController.popBackStack(ROUTE_TAVERN, inclusive = false)
                    }
                )
            }
        }
    }
}
