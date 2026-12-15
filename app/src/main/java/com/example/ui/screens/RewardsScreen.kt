package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.Eco
import androidx.compose.material.icons.rounded.EmojiEvents
import androidx.compose.material.icons.rounded.Lock
import androidx.compose.material.icons.rounded.PhotoCameraBack
import androidx.compose.material.icons.rounded.Shield
import androidx.compose.material.icons.rounded.Spa
import androidx.compose.material.icons.rounded.Toll
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.SegmentedButton
import androidx.compose.material3.SegmentedButtonDefaults
import androidx.compose.material3.SingleChoiceSegmentedButtonRow
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.data.AchievementCatalog
import com.example.data.AchievementSpec
import com.example.data.PhotoBoothStyle
import com.example.data.TokenTransaction
import com.example.data.UiState
import com.example.data.UserAchievement
import com.example.data.XpMilestones
import com.example.data.XpTransaction
import com.example.ui.theme.Charcoal
import com.example.ui.theme.CharcoalMuted
import com.example.ui.theme.CoralDeep
import com.example.ui.theme.CoralSoft
import com.example.ui.theme.Cream
import com.example.ui.theme.CreamElevated
import com.example.ui.theme.Earth
import com.example.ui.theme.EarthSoft
import com.example.ui.theme.ForestGreen
import com.example.ui.theme.Mint
import com.example.ui.theme.MintSoft
import com.example.ui.theme.SageGreen
import com.example.ui.theme.Sunlight
import com.example.ui.theme.SunlightDeep
import com.example.ui.theme.SunlightSoft
import com.example.viewmodel.PlantVisionViewModel
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

@Composable
fun RewardsScreen(
    viewModel: PlantVisionViewModel,
    onOpenPhotoBooth: () -> Unit
) {
    val profileState by viewModel.userProfileState.collectAsStateWithLifecycle()
    val achievementsState by viewModel.achievementsState.collectAsStateWithLifecycle()
    val tokenTxState by viewModel.tokenTransactionsState.collectAsStateWithLifecycle()
    val xpTxState by viewModel.xpTransactionsState.collectAsStateWithLifecycle()

    val profile = (profileState as? UiState.Success)?.data
    val unlockedAchievements = (achievementsState as? UiState.Success)?.data.orEmpty()
    val unlockedByCode = remember(unlockedAchievements) {
        unlockedAchievements.associateBy { it.code }
    }
    val tokenTransactions = (tokenTxState as? UiState.Success)?.data.orEmpty()
    val xpTransactions = (xpTxState as? UiState.Success)?.data.orEmpty()

    val xpBalance = profile?.xpBalance ?: 0L
    val tokenBalance = profile?.tokenBalance ?: 0L
    var selectedHistoryTab by remember { mutableIntStateOf(0) }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(Cream),
        contentAlignment = Alignment.TopCenter
    ) {
        LazyColumn(
            modifier = Modifier
                .fillMaxSize()
                .widthIn(max = 840.dp)
                .testTag("rewards_scroll_list"),
            contentPadding = PaddingValues(horizontal = 20.dp, vertical = 16.dp),
            verticalArrangement = Arrangement.spacedBy(20.dp)
        ) {
            item(key = "rewards_header") {
                Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                    Text(
                        text = "Rewards & Economy",
                        style = MaterialTheme.typography.headlineMedium,
                        color = ForestGreen,
                        fontWeight = FontWeight.Bold
                    )
                    Text(
                        text = "Earn cumulative care XP and independent Plant Tokens for mindful plant habits.",
                        style = MaterialTheme.typography.bodyMedium,
                        color = CharcoalMuted
                    )
                }
            }

            // 1. Independent Plant Token Wallet
            item(key = "token_wallet_card") {
                TokenWalletHeroCard(
                    tokenBalance = tokenBalance,
                    onOpenPhotoBooth = onOpenPhotoBooth
                )
            }

            // 2. Cumulative XP & Garden Evolution (strictly NO numbered player levels)
            item(key = "cumulative_xp_card") {
                CumulativeXpEvolutionCard(xpBalance = xpBalance)
            }

            // 3. Fair & Transparent Reward Guide
            item(key = "earn_guide") {
                RewardRulesCard()
            }

            // 4. Achievements & Milestones
            item(key = "achievements_header") {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = "Milestones & Badges",
                        style = MaterialTheme.typography.titleLarge,
                        color = ForestGreen,
                        fontWeight = FontWeight.Bold
                    )
                    Surface(
                        shape = RoundedCornerShape(12.dp),
                        color = MintSoft
                    ) {
                        Text(
                            text = "${unlockedAchievements.size} / ${AchievementCatalog.all.size} unlocked",
                            style = MaterialTheme.typography.labelMedium,
                            color = ForestGreen,
                            fontWeight = FontWeight.SemiBold,
                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp)
                        )
                    }
                }
            }

            items(AchievementCatalog.all, key = { "ach_${it.code}" }) { spec ->
                val unlocked = unlockedByCode[spec.code]
                AchievementMilestoneCard(spec = spec, unlocked = unlocked)
            }

            // 5. Segmented Transaction Ledger
            item(key = "ledger_header") {
                Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                    Text(
                        text = "Activity Ledger",
                        style = MaterialTheme.typography.titleLarge,
                        color = ForestGreen,
                        fontWeight = FontWeight.Bold
                    )
                    SingleChoiceSegmentedButtonRow(
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("rewards_ledger_switcher")
                    ) {
                        SegmentedButton(
                            selected = selectedHistoryTab == 0,
                            onClick = { selectedHistoryTab = 0 },
                            shape = SegmentedButtonDefaults.itemShape(index = 0, count = 2),
                            modifier = Modifier
                                .heightIn(min = 48.dp)
                                .testTag("ledger_tab_tokens"),
                            icon = {
                                Icon(
                                    imageVector = Icons.Rounded.Toll,
                                    contentDescription = null,
                                    modifier = Modifier.size(18.dp)
                                )
                            }
                        ) {
                            Text("Plant Tokens (${tokenTransactions.size})")
                        }
                        SegmentedButton(
                            selected = selectedHistoryTab == 1,
                            onClick = { selectedHistoryTab = 1 },
                            shape = SegmentedButtonDefaults.itemShape(index = 1, count = 2),
                            modifier = Modifier
                                .heightIn(min = 48.dp)
                                .testTag("ledger_tab_xp"),
                            icon = {
                                Icon(
                                    imageVector = Icons.Rounded.AutoAwesome,
                                    contentDescription = null,
                                    modifier = Modifier.size(18.dp)
                                )
                            }
                        ) {
                            Text("XP History (${xpTransactions.size})")
                        }
                    }
                }
            }

            if (selectedHistoryTab == 0) {
                if (tokenTransactions.isEmpty()) {
                    item(key = "empty_token_tx") {
                        SoftEmptyCard(
                            icon = Icons.Rounded.Toll,
                            title = "No Plant Token transactions yet",
                            body = "Log a soil-checked care action or complete a 4-stage AI scan to see your verified token ledger here."
                        )
                    }
                } else {
                    items(tokenTransactions.take(25), key = { "tok_${it.id}" }) { tx ->
                        TokenTransactionRow(tx = tx)
                    }
                }
            } else {
                if (xpTransactions.isEmpty()) {
                    item(key = "empty_xp_tx") {
                        SoftEmptyCard(
                            icon = Icons.Rounded.AutoAwesome,
                            title = "No XP activity recorded yet",
                            body = "Every mindful plant care check, AI scan, and growth photo builds your cumulative botanical XP."
                        )
                    }
                } else {
                    items(xpTransactions.take(25), key = { "xp_${it.id}" }) { tx ->
                        XpTransactionRow(tx = tx)
                    }
                }
            }

            item { Spacer(modifier = Modifier.height(24.dp)) }
        }
    }
}

@Composable
private fun TokenWalletHeroCard(
    tokenBalance: Long,
    onOpenPhotoBooth: () -> Unit
) {
    val canCreateBooth = tokenBalance >= PhotoBoothStyle.TOKEN_COST
    val needed = (PhotoBoothStyle.TOKEN_COST - tokenBalance).coerceAtLeast(0L)

    Card(
        shape = RoundedCornerShape(26.dp),
        colors = CardDefaults.cardColors(containerColor = ForestGreen),
        elevation = CardDefaults.cardElevation(defaultElevation = 3.dp),
        modifier = Modifier
            .fillMaxWidth()
            .testTag("rewards_token_wallet_card")
    ) {
        Column(
            modifier = Modifier.padding(22.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Surface(
                        shape = CircleShape,
                        color = Sunlight.copy(alpha = 0.2f),
                        modifier = Modifier.size(44.dp)
                    ) {
                        Box(contentAlignment = Alignment.Center) {
                            Icon(
                                imageVector = Icons.Rounded.Toll,
                                contentDescription = "Plant Token Wallet",
                                tint = Sunlight,
                                modifier = Modifier.size(24.dp)
                            )
                        }
                    }
                    Column {
                        Text(
                            text = "PLANT TOKEN WALLET",
                            style = MaterialTheme.typography.labelSmall,
                            color = Mint,
                            fontWeight = FontWeight.Bold
                        )
                        Text(
                            text = "Independent creative currency",
                            style = MaterialTheme.typography.bodySmall,
                            color = Cream.copy(alpha = 0.8f)
                        )
                    }
                }

                Surface(
                    shape = RoundedCornerShape(16.dp),
                    color = Color.White.copy(alpha = 0.14f)
                ) {
                    Text(
                        text = "$tokenBalance Tokens",
                        style = MaterialTheme.typography.titleLarge,
                        color = Sunlight,
                        fontWeight = FontWeight.Bold,
                        modifier = Modifier.padding(horizontal = 14.dp, vertical = 8.dp)
                    )
                }
            }

            val progress = (tokenBalance.toFloat() / PhotoBoothStyle.TOKEN_COST.toFloat()).coerceIn(0f, 1f)
            Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                LinearProgressIndicator(
                    progress = { progress },
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(10.dp)
                        .clip(RoundedCornerShape(8.dp)),
                    color = Sunlight,
                    trackColor = Color.White.copy(alpha = 0.16f)
                )
                Text(
                    text = if (canCreateBooth) {
                        "Ready for the Cinematic Photo Booth (${PhotoBoothStyle.TOKEN_COST} Tokens per studio keepsake)."
                    } else {
                        "$needed more Plant Tokens needed for your next Cinematic Photo Booth keepsake."
                    },
                    style = MaterialTheme.typography.bodySmall,
                    color = Cream.copy(alpha = 0.9f)
                )
            }

            Button(
                onClick = onOpenPhotoBooth,
                shape = RoundedCornerShape(16.dp),
                colors = ButtonDefaults.buttonColors(
                    containerColor = Sunlight,
                    contentColor = Charcoal
                ),
                modifier = Modifier
                    .fillMaxWidth()
                    .heightIn(min = 50.dp)
                    .testTag("rewards_open_photobooth_button")
            ) {
                Icon(
                    imageVector = Icons.Rounded.PhotoCameraBack,
                    contentDescription = null,
                    modifier = Modifier.size(20.dp)
                )
                Spacer(modifier = Modifier.width(8.dp))
                Text(
                    text = if (canCreateBooth) "Open Cinematic Photo Booth" else "Preview Photo Booth Studio",
                    style = MaterialTheme.typography.labelLarge,
                    fontWeight = FontWeight.Bold
                )
            }
        }
    }
}

@Composable
private fun CumulativeXpEvolutionCard(xpBalance: Long) {
    val nextMilestone = XpMilestones.all.firstOrNull { xpBalance < it.targetXp }
    val unlockedCount = XpMilestones.all.count { xpBalance >= it.targetXp }

    Card(
        shape = RoundedCornerShape(24.dp),
        colors = CardDefaults.cardColors(containerColor = CreamElevated),
        border = BorderStroke(1.dp, Mint),
        modifier = Modifier
            .fillMaxWidth()
            .testTag("rewards_xp_evolution_card")
    ) {
        Column(
            modifier = Modifier.padding(20.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Surface(
                        shape = CircleShape,
                        color = MintSoft,
                        modifier = Modifier.size(42.dp)
                    ) {
                        Box(contentAlignment = Alignment.Center) {
                            Icon(
                                imageVector = Icons.Rounded.Spa,
                                contentDescription = "Cumulative XP",
                                tint = ForestGreen,
                                modifier = Modifier.size(22.dp)
                            )
                        }
                    }
                    Column {
                        Text(
                            text = "Cumulative Care XP",
                            style = MaterialTheme.typography.titleMedium,
                            color = ForestGreen,
                            fontWeight = FontWeight.Bold
                        )
                        Text(
                            text = "Evolves your personal botanical conservatory",
                            style = MaterialTheme.typography.bodySmall,
                            color = CharcoalMuted
                        )
                    }
                }
                Text(
                    text = "$xpBalance XP",
                    style = MaterialTheme.typography.headlineSmall,
                    color = ForestGreen,
                    fontWeight = FontWeight.Bold
                )
            }

            val targetXp = nextMilestone?.targetXp ?: XpMilestones.all.last().targetXp
            val progress = (xpBalance.toFloat() / targetXp.toFloat()).coerceIn(0f, 1f)
            LinearProgressIndicator(
                progress = { progress },
                modifier = Modifier
                    .fillMaxWidth()
                    .height(10.dp)
                    .clip(RoundedCornerShape(8.dp)),
                color = SageGreen,
                trackColor = MintSoft
            )

            Text(
                text = if (nextMilestone != null) {
                    "${nextMilestone.targetXp - xpBalance} XP until ${nextMilestone.title} — ${nextMilestone.gardenPerk}"
                } else {
                    "All $unlockedCount Conservatory Evolution blooms unlocked in your garden!"
                },
                style = MaterialTheme.typography.bodySmall,
                color = Charcoal
            )

            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                XpMilestones.all.forEach { milestone ->
                    val reached = xpBalance >= milestone.targetXp
                    Surface(
                        shape = RoundedCornerShape(14.dp),
                        color = if (reached) MintSoft else Cream,
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            Icon(
                                imageVector = if (reached) Icons.Rounded.CheckCircle else Icons.Rounded.Eco,
                                contentDescription = null,
                                tint = if (reached) ForestGreen else Earth,
                                modifier = Modifier.size(20.dp)
                            )
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = milestone.title,
                                    style = MaterialTheme.typography.titleSmall,
                                    color = Charcoal,
                                    fontWeight = FontWeight.SemiBold
                                )
                                Text(
                                    text = milestone.gardenPerk,
                                    style = MaterialTheme.typography.bodySmall,
                                    color = CharcoalMuted
                                )
                            }
                            Text(
                                text = "${milestone.targetXp} XP",
                                style = MaterialTheme.typography.labelMedium,
                                color = if (reached) ForestGreen else CharcoalMuted,
                                fontWeight = FontWeight.Bold
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun RewardRulesCard() {
    Surface(
        shape = RoundedCornerShape(22.dp),
        color = EarthSoft.copy(alpha = 0.5f),
        border = BorderStroke(1.dp, Earth.copy(alpha = 0.35f)),
        modifier = Modifier.fillMaxWidth()
    ) {
        Column(
            modifier = Modifier.padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Icon(
                    imageVector = Icons.Rounded.Shield,
                    contentDescription = null,
                    tint = ForestGreen,
                    modifier = Modifier.size(20.dp)
                )
                Text(
                    text = "How Rewards Work",
                    style = MaterialTheme.typography.titleSmall,
                    color = ForestGreen,
                    fontWeight = FontWeight.Bold
                )
            }
            RewardRuleRow("Guided 4-Stage Plant Scan", "+25 XP • +25 Tokens", "1 rewarded scan per plant/day")
            RewardRuleRow("Soil-Checked Care Action", "+15 XP • +15 Tokens", "1 reward per plant & task/day")
            RewardRuleRow("Weekly Plant Review", "+40 XP • +35 Tokens", "Once per plant each week")
            RewardRuleRow("Add Plant Profile", "+20 XP • +20 Tokens", "Per new garden plant")
            RewardRuleRow("Cinematic Photo Booth", "-100 Tokens", "Atomic transaction • Zero fee on errors")
        }
    }
}

@Composable
private fun RewardRuleRow(title: String, value: String, cap: String) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
    ) {
        Column(modifier = Modifier.weight(1f)) {
            Text(
                text = title,
                style = MaterialTheme.typography.bodyMedium,
                color = Charcoal,
                fontWeight = FontWeight.Medium
            )
            Text(
                text = cap,
                style = MaterialTheme.typography.labelSmall,
                color = CharcoalMuted
            )
        }
        Surface(
            shape = RoundedCornerShape(10.dp),
            color = CreamElevated
        ) {
            Text(
                text = value,
                style = MaterialTheme.typography.labelSmall,
                color = ForestGreen,
                fontWeight = FontWeight.Bold,
                modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
            )
        }
    }
}

@Composable
private fun AchievementMilestoneCard(
    spec: AchievementSpec,
    unlocked: UserAchievement?
) {
    val isUnlocked = unlocked != null
    val dateFmt = remember { SimpleDateFormat("MMM d, yyyy", Locale.US) }

    Card(
        shape = RoundedCornerShape(20.dp),
        colors = CardDefaults.cardColors(
            containerColor = if (isUnlocked) CreamElevated else CreamElevated.copy(alpha = 0.65f)
        ),
        border = BorderStroke(
            width = 1.dp,
            color = if (isUnlocked) Sunlight else Color(0xFFE1DDD0)
        ),
        modifier = Modifier
            .fillMaxWidth()
            .testTag("achievement_${spec.code}")
    ) {
        Row(
            modifier = Modifier.padding(16.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            Surface(
                shape = CircleShape,
                color = if (isUnlocked) SunlightSoft else MintSoft.copy(alpha = 0.55f),
                modifier = Modifier.size(48.dp)
            ) {
                Box(contentAlignment = Alignment.Center) {
                    Icon(
                        imageVector = if (isUnlocked) Icons.Rounded.EmojiEvents else Icons.Rounded.Lock,
                        contentDescription = if (isUnlocked) "Unlocked badge" else "Locked badge",
                        tint = if (isUnlocked) SunlightDeep else CharcoalMuted,
                        modifier = Modifier.size(24.dp)
                    )
                }
            }
            Column(
                modifier = Modifier.weight(1f),
                verticalArrangement = Arrangement.spacedBy(3.dp)
            ) {
                Text(
                    text = spec.title,
                    style = MaterialTheme.typography.titleSmall,
                    color = if (isUnlocked) ForestGreen else CharcoalMuted,
                    fontWeight = FontWeight.Bold
                )
                Text(
                    text = spec.description,
                    style = MaterialTheme.typography.bodySmall,
                    color = CharcoalMuted
                )
                val bonusLabel = if (isUnlocked && unlocked?.unlockedAt != null) {
                    "Unlocked ${dateFmt.format(unlocked.unlockedAt.toDate())} • +${spec.xpBonus} XP, +${spec.tokenBonus} Tokens"
                } else {
                    "Reward: +${spec.xpBonus} XP • +${spec.tokenBonus} Tokens"
                }
                Text(
                    text = bonusLabel,
                    style = MaterialTheme.typography.labelSmall,
                    color = if (isUnlocked) SunlightDeep else SageGreen,
                    fontWeight = FontWeight.SemiBold
                )
            }
        }
    }
}

@Composable
private fun TokenTransactionRow(tx: TokenTransaction) {
    val isSpend = tx.direction == "spend"
    val dateFmt = remember { SimpleDateFormat("MMM d • h:mm a", Locale.US) }
    val dateText = tx.createdAt?.toDate()?.let { dateFmt.format(it) } ?: "Just now"

    Surface(
        shape = RoundedCornerShape(18.dp),
        color = CreamElevated,
        tonalElevation = 1.dp,
        modifier = Modifier.fillMaxWidth()
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 16.dp, vertical = 14.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Surface(
                shape = CircleShape,
                color = if (isSpend) CoralSoft else SunlightSoft,
                modifier = Modifier.size(40.dp)
            ) {
                Box(contentAlignment = Alignment.Center) {
                    Icon(
                        imageVector = if (isSpend) Icons.Rounded.PhotoCameraBack else Icons.Rounded.Toll,
                        contentDescription = null,
                        tint = if (isSpend) CoralDeep else SunlightDeep,
                        modifier = Modifier.size(20.dp)
                    )
                }
            }
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = tx.reason,
                    style = MaterialTheme.typography.bodyMedium,
                    color = Charcoal,
                    fontWeight = FontWeight.SemiBold,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis
                )
                Text(
                    text = "$dateText • Balance: ${tx.balanceAfter}",
                    style = MaterialTheme.typography.labelSmall,
                    color = CharcoalMuted
                )
            }
            Text(
                text = if (isSpend) "-${tx.amount}" else "+${tx.amount}",
                style = MaterialTheme.typography.titleMedium,
                color = if (isSpend) CoralDeep else ForestGreen,
                fontWeight = FontWeight.Bold
            )
        }
    }
}

@Composable
private fun XpTransactionRow(tx: XpTransaction) {
    val dateFmt = remember { SimpleDateFormat("MMM d • h:mm a", Locale.US) }
    val dateText = tx.createdAt?.toDate()?.let { dateFmt.format(it) } ?: "Just now"

    Surface(
        shape = RoundedCornerShape(18.dp),
        color = CreamElevated,
        tonalElevation = 1.dp,
        modifier = Modifier.fillMaxWidth()
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 16.dp, vertical = 14.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Surface(
                shape = CircleShape,
                color = MintSoft,
                modifier = Modifier.size(40.dp)
            ) {
                Box(contentAlignment = Alignment.Center) {
                    Icon(
                        imageVector = Icons.Rounded.AutoAwesome,
                        contentDescription = null,
                        tint = ForestGreen,
                        modifier = Modifier.size(20.dp)
                    )
                }
            }
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = tx.description,
                    style = MaterialTheme.typography.bodyMedium,
                    color = Charcoal,
                    fontWeight = FontWeight.SemiBold,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis
                )
                Text(
                    text = dateText,
                    style = MaterialTheme.typography.labelSmall,
                    color = CharcoalMuted
                )
            }
            Text(
                text = "+${tx.amount} XP",
                style = MaterialTheme.typography.titleSmall,
                color = ForestGreen,
                fontWeight = FontWeight.Bold
            )
        }
    }
}
