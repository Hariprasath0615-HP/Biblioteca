package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.model.*
import com.example.ui.components.*
import com.example.ui.theme.*
import kotlinx.coroutines.delay
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

@Composable
fun PetSanctuaryScreen(
    user: UserAccount,
    pets: List<OwnedPet>,
    config: AppConfig,
    isVerifiedGod: Boolean,
    onTapEgg: () -> Unit,
    onHatchEgg: (speciesId: Int, nickname: String, overrideReady: Boolean) -> Unit,
    onSwitchPet: (OwnedPet) -> Unit,
    onRenamePet: (OwnedPet, String) -> Unit,
    onUseConsumable: (OwnedPet, String) -> Unit
) {
    val activePet = pets.firstOrNull { it.activeCompanion } ?: pets.firstOrNull()
    var reaction by remember { mutableStateOf(PetReaction.IDLE) }
    var showRenameDialog by remember { mutableStateOf(false) }
    var nicknameDraft by remember { mutableStateOf("") }
    var selectedStarterId by remember { mutableIntStateOf(1) }

    LaunchedEffect(reaction) {
        if (reaction != PetReaction.IDLE) {
            delay(900)
            reaction = PetReaction.IDLE
        }
    }

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        // Sanctuary 2D Environment Stage
        item {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(290.dp)
                    .clip(RoundedCornerShape(26.dp))
            ) {
                Image(
                    painter = painterResource(R.drawable.img_sanctuary_meadow),
                    contentDescription = "Pet Sanctuary Meadow",
                    contentScale = ContentScale.Crop,
                    modifier = Modifier.fillMaxSize()
                )
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .background(Color.Black.copy(alpha = 0.12f))
                )

                if (!user.eggHatched || activePet == null) {
                    val todayIso = remember { SimpleDateFormat("yyyy-MM-dd", Locale.US).format(Date()) }
                    val tapsToday = if (user.lastEggTapDay == todayIso) user.dailyEggTapCount.toInt() else 0
                    val canTapToday = tapsToday < 20 && user.eggTapCount < 140L
                    val tapProgress = (user.eggTapCount / 140f).coerceIn(0f, 1f)
                    Column(
                        modifier = Modifier.fillMaxSize().padding(16.dp),
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.Center
                    ) {
                        MagicalEggIllustration(
                            progressFraction = tapProgress,
                            wobble = true,
                            modifier = Modifier
                                .size(160.dp)
                                .clickable(enabled = canTapToday) { onTapEgg() }
                                .testTag("egg_tap_target")
                        )
                        Surface(
                            shape = RoundedCornerShape(50),
                            color = Color(0xEEFAF6FF)
                        ) {
                            Text(
                                if (user.eggTapCount >= 140L) "Ready to Hatch! (${user.eggTapCount}/140)"
                                else if (!canTapToday) "Today's Limit Reached (20/20)"
                                else "Tap Egg to Warm ($tapsToday/20 today)",
                                style = MaterialTheme.typography.labelMedium,
                                color = Color(0xFF231D36),
                                modifier = Modifier.padding(horizontal = 14.dp, vertical = 6.dp)
                            )
                        }
                    }
                } else {
                    val species = CreatureCatalog.getById(activePet.creatureId.toInt())
                    Column(
                        modifier = Modifier.fillMaxSize().padding(14.dp),
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.SpaceBetween
                    ) {
                        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                            Surface(color = Color(0xEEFAF6FF), shape = RoundedCornerShape(50)) {
                                Row(Modifier.padding(horizontal = 12.dp, vertical = 6.dp), verticalAlignment = Alignment.CenterVertically) {
                                    Text(activePet.nickname, style = MaterialTheme.typography.titleSmall, color = Color(0xFF231D36))
                                    Spacer(Modifier.width(6.dp))
                                    StarRatingRow(activePet.stars.toInt())
                                }
                            }
                            RarityBadge(activePet.rarityEnum())
                        }

                        MonsterIllustration(
                            species = species,
                            stage = activePet.stageEnum(),
                            stars = activePet.stars.toInt(),
                            condition = activePet.conditionEnum(),
                            reaction = reaction,
                            hasAccessory = activePet.accessoryId.isNotBlank(),
                            modifier = Modifier
                                .size(165.dp)
                                .clickable { reaction = PetReaction.HAPPY }
                                .testTag("active_pet_canvas")
                        )

                        Surface(color = Color(0xEEFAF6FF), shape = RoundedCornerShape(50)) {
                            Text(
                                "${species.stageDisplayName(activePet.stageEnum())} • ${activePet.stageEnum().label} Stage • ${activePet.conditionEnum().label}",
                                style = MaterialTheme.typography.labelMedium,
                                color = activePet.conditionEnum().color,
                                modifier = Modifier.padding(horizontal = 14.dp, vertical = 6.dp)
                            )
                        }
                    }
                }
            }
        }

        // Egg Hatching Controls (Tapping Only: 20/day, 140 total) OR Active Pet Stats & Care
        if (!user.eggHatched || activePet == null) {
            item {
                val todayIso = remember { SimpleDateFormat("yyyy-MM-dd", Locale.US).format(Date()) }
                val tapsToday = if (user.lastEggTapDay == todayIso) user.dailyEggTapCount.toInt() else 0
                val tapReady = user.eggTapCount >= 140L
                val canTapToday = tapsToday < 20 && !tapReady
                RpgCard(modifier = Modifier.fillMaxWidth()) {
                    Text("Egg Hatching (Tap Method Only)", style = MaterialTheme.typography.titleLarge)
                    Spacer(Modifier.height(10.dp))
                    StatMeterBar("Total Taps (140 required to hatch)", user.eggTapCount.toInt().coerceAtMost(140), 140, RoyalLavender)
                    Spacer(Modifier.height(8.dp))
                    StatMeterBar("Today's Taps (Max 20 per day)", tapsToday.coerceAtMost(20), 20, RoseQuartz)
                    Text("Active Tap Days: ${user.eggTapDays}", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    Spacer(Modifier.height(12.dp))

                    Text("Choose Your Starter Resonance", style = MaterialTheme.typography.labelMedium)
                    Spacer(Modifier.height(6.dp))
                    LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        items(CreatureCatalog.starterPool()) { sp ->
                            Surface(
                                modifier = Modifier.clickable { selectedStarterId = sp.id },
                                shape = RoundedCornerShape(14.dp),
                                color = if (selectedStarterId == sp.id) MaterialTheme.colorScheme.primaryContainer else MaterialTheme.colorScheme.surfaceVariant,
                                border = BorderStroke(1.5.dp, if (selectedStarterId == sp.id) MaterialTheme.colorScheme.primary else Color.Transparent)
                            ) {
                                Column(Modifier.padding(8.dp), horizontalAlignment = Alignment.CenterHorizontally) {
                                    MonsterIllustration(sp, modifier = Modifier.size(54.dp))
                                    Text(sp.name, style = MaterialTheme.typography.labelSmall)
                                }
                            }
                        }
                    }
                    Spacer(Modifier.height(10.dp))
                    OutlinedTextField(
                        value = nicknameDraft,
                        onValueChange = { nicknameDraft = it },
                        label = { Text("Companion Nickname") },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth()
                    )
                    Spacer(Modifier.height(12.dp))
                    Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                        RpgButton(
                            text = if (tapReady) "140/140 Done" else if (!canTapToday) "20/20 Today" else "Tap Egg ($tapsToday/20)",
                            icon = Icons.Filled.TouchApp,
                            enabled = canTapToday,
                            onClick = onTapEgg,
                            modifier = Modifier.weight(1f),
                            testTag = "tap_egg_button"
                        )
                        RpgButton(
                            text = "Hatch Egg",
                            icon = Icons.Filled.AutoAwesome,
                            enabled = tapReady || isVerifiedGod,
                            onClick = { onHatchEgg(selectedStarterId, nicknameDraft, isVerifiedGod) },
                            modifier = Modifier.weight(1f),
                            containerColor = ForestSage,
                            testTag = "hatch_egg_button"
                        )
                    }
                    if (!tapReady && !isVerifiedGod) {
                        Spacer(Modifier.height(6.dp))
                        Text(
                            "Tap your Magical Egg up to 20 times per day. Once you reach 140 total taps, it hatches into your starter pet!",
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
            }
        } else {
            item {
                val nextStageXp = when (activePet.stageEnum()) {
                    PetStage.BABY -> config.babyToTeenXp.toInt()
                    PetStage.TEEN -> config.teenToAdultXp.toInt()
                    PetStage.ADULT -> 600
                }
                RpgCard(modifier = Modifier.fillMaxWidth()) {
                    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                        Column {
                            Text("${activePet.nickname} (${activePet.speciesName})", style = MaterialTheme.typography.titleLarge)
                            Text("Ability: ${activePet.abilityName} • Power ${activePet.power} • Def ${activePet.defence}", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.primary)
                        }
                        IconButton(onClick = {
                            nicknameDraft = activePet.nickname
                            showRenameDialog = true
                        }) {
                            Icon(Icons.Filled.Edit, contentDescription = "Rename pet", modifier = Modifier.size(20.dp))
                        }
                    }
                    Spacer(Modifier.height(12.dp))
                    StatMeterBar("Health (${activePet.conditionEnum().label})", activePet.hp.toInt(), 100, activePet.conditionEnum().color)
                    Spacer(Modifier.height(8.dp))
                    StatMeterBar("Energy", activePet.energy.toInt(), 100, ArcaneBlue)
                    Spacer(Modifier.height(8.dp))
                    StatMeterBar("Evolution XP (${activePet.stageEnum().label})", activePet.xp.toInt(), nextStageXp, MutedGold)

                    if (activePet.conditionEnum() == PetCondition.ZOMBIE) {
                        Spacer(Modifier.height(10.dp))
                        Surface(color = ConditionZombie.copy(alpha = 0.16f), shape = RoundedCornerShape(12.dp)) {
                            Text(
                                "Zombie Condition! Recovery steps: 1) Obtain Antidote, 2) Physical Book Issuance, 3) Verified Reading Session, 4) Consume Antidote to restore 50 HP.",
                                style = MaterialTheme.typography.bodySmall,
                                modifier = Modifier.padding(10.dp)
                            )
                        }
                    }

                    Spacer(Modifier.height(12.dp))
                    Text("Quick Feed & Potions (From Treasure Vault)", style = MaterialTheme.typography.labelMedium)
                    Spacer(Modifier.height(8.dp))
                    val quickSupplies = listOf(
                        "food_normal" to "Biscuits (+10 HP)",
                        "food_premium" to "Honey Feast (+20 HP)",
                        "potion_healing" to "Heal Potion (+30 HP)",
                        "potion_energy" to "Energy Tonic (+40)",
                        "potion_growth" to "Growth (+60 XP)",
                        "potion_power" to "Power (+4)",
                        "antidote_elixir" to "Antidote"
                    )
                    LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        items(quickSupplies) { (itemId, label) ->
                            val qty = user.itemCount(itemId)
                            FilledTonalButton(
                                onClick = {
                                    reaction = if (itemId.contains("growth")) PetReaction.LEVEL_UP else PetReaction.HEAL
                                    onUseConsumable(activePet, itemId)
                                },
                                enabled = qty > 0L,
                                modifier = Modifier.heightIn(min = 48.dp)
                            ) {
                                Text("$label ($qty)")
                            }
                        }
                    }
                }
            }

            // My Pets Storage & Switching (Preserves all owned pets; extra pets come strictly from God gifts)
            item {
                RpgCard(modifier = Modifier.fillMaxWidth()) {
                    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                        Text("My Pets (${pets.size})", style = MaterialTheme.typography.titleLarge)
                        Text("Only God can gift additional pets", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    }
                    Spacer(Modifier.height(10.dp))
                    pets.forEach { pet ->
                        val sp = CreatureCatalog.getById(pet.creatureId.toInt())
                        Surface(
                            modifier = Modifier.fillMaxWidth().padding(vertical = 4.dp),
                            shape = RoundedCornerShape(16.dp),
                            color = if (pet.activeCompanion) MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.6f) else MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.5f),
                            border = BorderStroke(1.2.dp, if (pet.activeCompanion) MaterialTheme.colorScheme.primary else Color.Transparent)
                        ) {
                            Row(Modifier.padding(10.dp), verticalAlignment = Alignment.CenterVertically) {
                                MonsterIllustration(sp, pet.stageEnum(), pet.stars.toInt(), pet.conditionEnum(), modifier = Modifier.size(56.dp))
                                Spacer(Modifier.width(10.dp))
                                Column(Modifier.weight(1f)) {
                                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                        Text(pet.nickname, style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold)
                                        RarityBadge(pet.rarityEnum())
                                    }
                                    StarRatingRow(pet.stars.toInt())
                                    Text("${pet.stageEnum().label} • HP ${pet.hp}/100 • PWR ${pet.power}", style = MaterialTheme.typography.labelSmall)
                                    if (pet.giftOrigin == "GOD") {
                                        Text("Special Gift from God", style = MaterialTheme.typography.labelSmall, color = MutedGold, fontWeight = FontWeight.Bold)
                                    }
                                }
                                if (pet.activeCompanion) {
                                    AssistChip(onClick = {}, label = { Text("Active") })
                                } else {
                                    Button(onClick = { onSwitchPet(pet) }, modifier = Modifier.heightIn(min = 48.dp)) {
                                        Text("Set Active")
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }
    }

    if (showRenameDialog && activePet != null) {
        AlertDialog(
            onDismissRequest = { showRenameDialog = false },
            title = { Text("Rename ${activePet.nickname}") },
            text = {
                OutlinedTextField(
                    value = nicknameDraft,
                    onValueChange = { nicknameDraft = it },
                    label = { Text("New Nickname") },
                    singleLine = true
                )
            },
            confirmButton = {
                TextButton(onClick = {
                    onRenamePet(activePet, nicknameDraft)
                    showRenameDialog = false
                }) { Text("Save") }
            },
            dismissButton = {
                TextButton(onClick = { showRenameDialog = false }) { Text("Cancel") }
            }
        )
    }
}
