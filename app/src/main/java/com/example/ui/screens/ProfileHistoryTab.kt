package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ExitToApp
import androidx.compose.material.icons.automirrored.filled.Login
import androidx.compose.material.icons.filled.EmojiEvents
import androidx.compose.material.icons.filled.LocalFireDepartment
import androidx.compose.material.icons.filled.Star
import androidx.compose.material.icons.filled.Visibility
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.data.MatchRecord
import com.example.data.PlayerProfile
import com.example.game.model.CardCatalog
import com.example.ui.theme.BurnishedGold
import com.example.ui.theme.HealthCrimson
import com.example.ui.theme.ManaCrystalBlue
import com.example.ui.theme.ParchmentCream
import com.example.ui.theme.ParchmentMuted
import com.example.ui.theme.ReadyEmerald
import com.example.ui.theme.TavernBorder
import com.example.ui.theme.TavernObsidian
import com.example.ui.theme.TavernWoodSurface

@Composable
fun ProfileHistoryTab(
    profile: PlayerProfile?,
    history: List<MatchRecord>,
    isGuestMode: Boolean,
    onSignInWithGoogle: () -> Unit,
    onSignOut: () -> Unit,
    modifier: Modifier = Modifier
) {
    val wins = profile?.wins ?: 0L
    val losses = profile?.losses ?: 0L
    val totalGames = wins + losses
    val winRate = if (totalGames > 0) ((wins * 100) / totalGames).toInt() else 0

    Box(
        modifier = modifier.fillMaxSize(),
        contentAlignment = Alignment.TopCenter
    ) {
        LazyColumn(
            modifier = Modifier
                .fillMaxSize()
                .widthIn(max = 680.dp),
            contentPadding = PaddingValues(16.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            item {
                Card(
                    shape = RoundedCornerShape(18.dp),
                    colors = CardDefaults.cardColors(containerColor = TavernWoodSurface),
                    border = BorderStroke(1.5.dp, BurnishedGold.copy(alpha = 0.6f))
                ) {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(16.dp),
                        verticalArrangement = Arrangement.spacedBy(14.dp)
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Column {
                                Text(
                                    text = profile?.displayName ?: "Искатель приключений",
                                    style = MaterialTheme.typography.headlineSmall,
                                    color = BurnishedGold
                                )
                                Text(
                                    text = "Боссов побеждено: ${profile?.defeatedBossIds?.size ?: 0} / ${CardCatalog.campaignBosses.size}",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = ParchmentMuted
                                )
                            }

                            OutlinedButton(
                                onClick = onSignOut,
                                border = BorderStroke(1.dp, TavernBorder),
                                modifier = Modifier.testTag("sign_out_button")
                            ) {
                                Icon(
                                    imageVector = Icons.AutoMirrored.Filled.ExitToApp,
                                    contentDescription = if (isGuestMode) "На экран входа" else "Выйти",
                                    tint = ParchmentMuted
                                )
                                Spacer(modifier = Modifier.width(6.dp))
                                Text(
                                    text = if (isGuestMode) "Экран входа" else "Выйти",
                                    color = ParchmentCream
                                )
                            }
                        }

                        if (isGuestMode) {
                            Surface(
                                shape = RoundedCornerShape(12.dp),
                                color = ManaCrystalBlue.copy(alpha = 0.14f),
                                border = BorderStroke(1.dp, ManaCrystalBlue.copy(alpha = 0.45f)),
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Column(
                                    modifier = Modifier.padding(12.dp),
                                    verticalArrangement = Arrangement.spacedBy(8.dp)
                                ) {
                                    Row(verticalAlignment = Alignment.CenterVertically) {
                                        Icon(
                                            imageVector = Icons.Filled.Visibility,
                                            contentDescription = null,
                                            tint = ManaCrystalBlue
                                        )
                                        Spacer(modifier = Modifier.width(8.dp))
                                        Text(
                                            text = "Режим просмотра без входа",
                                            style = MaterialTheme.typography.titleSmall,
                                            color = ParchmentCream
                                        )
                                    }
                                    Text(
                                        text = "Изменения колод, золото и история боёв действуют только до закрытия приложения. Войдите через Google, чтобы сохранять прогресс.",
                                        style = MaterialTheme.typography.bodySmall,
                                        color = ParchmentMuted
                                    )
                                    Button(
                                        onClick = onSignInWithGoogle,
                                        colors = ButtonDefaults.buttonColors(
                                            containerColor = BurnishedGold,
                                            contentColor = TavernObsidian
                                        ),
                                        shape = RoundedCornerShape(10.dp),
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .testTag("guest_profile_sign_in_button")
                                    ) {
                                        Icon(
                                            imageVector = Icons.AutoMirrored.Filled.Login,
                                            contentDescription = null
                                        )
                                        Spacer(modifier = Modifier.width(6.dp))
                                        Text(
                                            text = "Войти через Google",
                                            fontWeight = FontWeight.Bold
                                        )
                                    }
                                }
                            }
                        }

                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            StatBox(
                                icon = Icons.Filled.Star,
                                tint = BurnishedGold,
                                value = "${profile?.gold ?: 0}",
                                label = "Золото",
                                modifier = Modifier.weight(1f)
                            )
                            StatBox(
                                icon = Icons.Filled.EmojiEvents,
                                tint = ReadyEmerald,
                                value = "$wins / $losses",
                                label = "Побед ($winRate%)",
                                modifier = Modifier.weight(1f)
                            )
                            StatBox(
                                icon = Icons.Filled.LocalFireDepartment,
                                tint = ManaCrystalBlue,
                                value = "${profile?.winStreak ?: 0}",
                                label = "Серия",
                                modifier = Modifier.weight(1f)
                            )
                        }
                    }
                }
            }

            item {
                Text(
                    text = "Летопись последних сражений",
                    style = MaterialTheme.typography.titleLarge,
                    color = BurnishedGold
                )
            }

            if (history.isEmpty()) {
                item {
                    Card(
                        shape = RoundedCornerShape(14.dp),
                        colors = CardDefaults.cardColors(containerColor = TavernWoodSurface),
                        border = BorderStroke(1.dp, TavernBorder),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Text(
                            text = "Сражений пока нет. Сыграйте быструю дуэль или бросьте вызов боссу в таверне!",
                            style = MaterialTheme.typography.bodyMedium,
                            color = ParchmentMuted,
                            modifier = Modifier.padding(16.dp)
                        )
                    }
                }
            } else {
                items(history, key = { it.id }) { record ->
                    MatchHistoryRow(record)
                }
            }
        }
    }
}

@Composable
private fun StatBox(
    icon: ImageVector,
    tint: Color,
    value: String,
    label: String,
    modifier: Modifier = Modifier
) {
    Surface(
        modifier = modifier,
        shape = RoundedCornerShape(12.dp),
        color = TavernWoodSurface,
        border = BorderStroke(1.dp, TavernBorder)
    ) {
        Column(
            modifier = Modifier.padding(vertical = 10.dp, horizontal = 8.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(4.dp)
        ) {
            Icon(imageVector = icon, contentDescription = null, tint = tint)
            Text(
                text = value,
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.Bold,
                color = ParchmentCream
            )
            Text(
                text = label,
                style = MaterialTheme.typography.bodySmall,
                color = ParchmentMuted
            )
        }
    }
}

@Composable
private fun MatchHistoryRow(record: MatchRecord) {
    val outcomeColor = if (record.won) ReadyEmerald else HealthCrimson
    Card(
        shape = RoundedCornerShape(14.dp),
        colors = CardDefaults.cardColors(containerColor = TavernWoodSurface),
        border = BorderStroke(1.dp, outcomeColor.copy(alpha = 0.45f)),
        modifier = Modifier.fillMaxWidth()
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(14.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Column(modifier = Modifier.weight(1f)) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Surface(
                        shape = RoundedCornerShape(6.dp),
                        color = outcomeColor.copy(alpha = 0.18f)
                    ) {
                        Text(
                            text = if (record.won) "Победа" else "Поражение",
                            style = MaterialTheme.typography.labelSmall,
                            color = outcomeColor,
                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 2.dp)
                        )
                    }
                    Spacer(modifier = Modifier.width(8.dp))
                    Text(
                        text = if (record.mode == "CAMPAIGN") "Кампания" else "Дуэль",
                        style = MaterialTheme.typography.labelSmall,
                        color = BurnishedGold
                    )
                }
                Spacer(modifier = Modifier.height(6.dp))
                Text(
                    text = "${record.hero.titleRu} против ${record.opponentName}",
                    style = MaterialTheme.typography.titleMedium,
                    color = ParchmentCream
                )
                Text(
                    text = "Ходов: ${record.turns} • Урона нанесено: ${record.damageDealt}",
                    style = MaterialTheme.typography.bodySmall,
                    color = ParchmentMuted
                )
            }
            Text(
                text = "+${record.goldEarned} ✦",
                style = MaterialTheme.typography.titleMedium,
                color = BurnishedGold,
                fontWeight = FontWeight.Bold
            )
        }
    }
}
