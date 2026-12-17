package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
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

@Composable
fun PetArenaScreen(
    user: UserAccount,
    activePet: OwnedPet?,
    academyProfiles: List<AcademyProfile>,
    matches: List<SparringMatch>,
    config: AppConfig,
    onSendChallenge: (AcademyProfile) -> Unit,
    onRespondInvite: (SparringMatch, Boolean) -> Unit,
    onPerformMove: (SparringMatch, Boolean) -> Unit
) {
    var selectedTab by remember { mutableIntStateOf(0) } // 0 = Matches & Battle, 1 = Challengers, 2 = Rankings
    val opponents = remember(academyProfiles, user.authUid) {
        academyProfiles.filter { it.authUid != user.authUid && it.approvalStatus == ApprovalStatus.APPROVED.name }
    }
    val rankedProfiles = remember(academyProfiles) {
        academyProfiles.filter { it.approvalStatus == ApprovalStatus.APPROVED.name }.sortedByDescending { it.sparringRating }
    }

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        item {
            RpgCard(containerColor = BlushPink.copy(alpha = 0.45f), borderColor = RoseQuartz) {
                Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                    Column(Modifier.weight(1f)) {
                        Text("Friendly Battle Arena", style = MaterialTheme.typography.headlineSmall)
                        Text(
                            "Temporary battle HP only — real pet health stays safe! Wins: ${user.sparringWins} • Rating: ${user.sparringRating}",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                    Icon(Icons.Filled.SportsKabaddi, contentDescription = null, tint = RoseQuartz, modifier = Modifier.size(32.dp))
                }
            }
        }

        item {
            TabRow(selectedTabIndex = selectedTab) {
                Tab(selected = selectedTab == 0, onClick = { selectedTab = 0 }, text = { Text("Matches (${matches.size})") })
                Tab(selected = selectedTab == 1, onClick = { selectedTab = 1 }, text = { Text("Opponents") })
                Tab(selected = selectedTab == 2, onClick = { selectedTab = 2 }, text = { Text("Rankings") })
            }
        }

        when (selectedTab) {
            0 -> {
                if (matches.isEmpty()) {
                    item {
                        EmptyStateRpg(
                            animal = MessengerAnimal.FOX,
                            title = "No Active Sparring Matches",
                            subtitle = "Switch to Opponents to challenge another scholar's companion!"
                        )
                    }
                } else {
                    items(matches, key = { it.id }) { match ->
                        val chalSp = CreatureCatalog.getById(match.challengerCreatureId.toInt())
                        val oppSp = CreatureCatalog.getById(match.opponentCreatureId.toInt())
                        val isOpponent = user.authUid == match.opponentUid
                        RpgCard(modifier = Modifier.fillMaxWidth()) {
                            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                                Text("${match.challengerPetName} vs ${match.opponentPetName}", style = MaterialTheme.typography.titleMedium)
                                Surface(shape = RoundedCornerShape(50), color = MaterialTheme.colorScheme.primaryContainer) {
                                    Text(match.status, style = MaterialTheme.typography.labelSmall, modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp))
                                }
                            }
                            Spacer(Modifier.height(10.dp))
                            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceEvenly, verticalAlignment = Alignment.CenterVertically) {
                                Column(horizontalAlignment = Alignment.CenterHorizontally, modifier = Modifier.weight(1f)) {
                                    MonsterIllustration(chalSp, stage = PetStage.fromRaw(match.challengerStage), stars = match.challengerStars.toInt(), modifier = Modifier.size(72.dp))
                                    Text(match.challengerPetName, style = MaterialTheme.typography.labelMedium, fontWeight = FontWeight.Bold)
                                    StatMeterBar("HP", match.challengerHp.toInt(), match.challengerMaxHp.toInt(), ConditionActive)
                                }
                                Text("VS", style = MaterialTheme.typography.titleLarge, color = RoseQuartz, modifier = Modifier.padding(horizontal = 8.dp))
                                Column(horizontalAlignment = Alignment.CenterHorizontally, modifier = Modifier.weight(1f)) {
                                    MonsterIllustration(oppSp, stage = PetStage.fromRaw(match.opponentStage), stars = match.opponentStars.toInt(), modifier = Modifier.size(72.dp))
                                    Text(match.opponentPetName, style = MaterialTheme.typography.labelMedium, fontWeight = FontWeight.Bold)
                                    StatMeterBar("HP", match.opponentHp.toInt(), match.opponentMaxHp.toInt(), ArcaneBlue)
                                }
                            }
                            if (match.battleLog.isNotEmpty()) {
                                Spacer(Modifier.height(8.dp))
                                Surface(color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.55f), shape = RoundedCornerShape(12.dp), modifier = Modifier.fillMaxWidth()) {
                                    Column(Modifier.padding(10.dp)) {
                                        match.battleLog.takeLast(3).forEach { line ->
                                            Text("• $line", style = MaterialTheme.typography.bodySmall)
                                        }
                                    }
                                }
                            }
                            Spacer(Modifier.height(10.dp))
                            if (match.status == "INVITED" && isOpponent) {
                                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                    RpgButton(text = "Accept", onClick = { onRespondInvite(match, true) }, modifier = Modifier.weight(1f), testTag = "accept_spar_${match.id}")
                                    OutlinedButton(onClick = { onRespondInvite(match, false) }, modifier = Modifier.weight(1f).heightIn(min = 48.dp)) {
                                        Text("Decline")
                                    }
                                }
                            } else if (match.status == "ACTIVE" || (match.status == "INVITED" && !isOpponent)) {
                                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                    RpgButton(
                                        text = "Basic Strike",
                                        icon = Icons.Filled.Bolt,
                                        onClick = { onPerformMove(match, false) },
                                        modifier = Modifier.weight(1f),
                                        testTag = "spar_basic_${match.id}"
                                    )
                                    RpgButton(
                                        text = "Special Move",
                                        icon = Icons.Filled.AutoAwesome,
                                        containerColor = RoseQuartz,
                                        onClick = { onPerformMove(match, true) },
                                        modifier = Modifier.weight(1f),
                                        testTag = "spar_special_${match.id}"
                                    )
                                }
                            } else if (match.status == "FINISHED") {
                                val won = match.winnerUid == user.authUid
                                Text(
                                    if (won) "Victory! +45 Silver, +5 Gold & +35 Pet XP" else "Good effort! +15 Silver & +15 Pet XP",
                                    style = MaterialTheme.typography.labelMedium,
                                    color = if (won) ConditionActive else MaterialTheme.colorScheme.onSurfaceVariant,
                                    fontWeight = FontWeight.Bold
                                )
                            }
                        }
                    }
                }
            }

            1 -> {
                if (activePet == null) {
                    item {
                        EmptyStateRpg(
                            animal = MessengerAnimal.BABY_DRAGON,
                            title = "Hatch Your Companion First",
                            subtitle = "Visit the Pet Sanctuary to hatch your Magical Monster Egg before entering sparring."
                        )
                    }
                } else if (opponents.isEmpty()) {
                    item {
                        EmptyStateRpg(
                            animal = MessengerAnimal.OWL,
                            title = "No Other Approved Scholars Yet",
                            subtitle = "As more classmates join and receive Librarian approval, they will appear here for friendly sparring."
                        )
                    }
                } else {
                    items(opponents, key = { it.authUid }) { opp ->
                        RpgCard(modifier = Modifier.fillMaxWidth()) {
                            Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.SpaceBetween) {
                                Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.weight(1f)) {
                                    val sp = CreatureCatalog.getById(opp.activeCreatureId.toInt().coerceAtLeast(1))
                                    MonsterIllustration(sp, stage = PetStage.fromRaw(opp.activePetStage), stars = opp.activePetStars.toInt(), modifier = Modifier.size(54.dp))
                                    Spacer(Modifier.width(10.dp))
                                    Column {
                                        Text(opp.displayName, style = MaterialTheme.typography.titleSmall)
                                        Text("${opp.activePetName.ifBlank { "Companion" }} • PWR ${opp.activePetPower} • Rating ${opp.sparringRating}", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                                    }
                                }
                                RpgButton(
                                    text = "Challenge",
                                    onClick = { onSendChallenge(opp) },
                                    enabled = user.dailySparCount < config.dailySparLimit || user.lastSparDay.isBlank(),
                                    testTag = "challenge_${opp.appUid}"
                                )
                            }
                        }
                    }
                }
            }

            2 -> {
                items(rankedProfiles.take(30), key = { it.authUid }) { profile ->
                    RpgCard(modifier = Modifier.fillMaxWidth()) {
                        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                            Column {
                                Text(profile.displayName, style = MaterialTheme.typography.titleSmall)
                                HouseCrestBadge(profile.houseId)
                            }
                            Column(horizontalAlignment = Alignment.End) {
                                Text("Rating ${profile.sparringRating}", style = MaterialTheme.typography.titleSmall, color = MaterialTheme.colorScheme.primary)
                                Text("${profile.sparringWins} Wins", style = MaterialTheme.typography.labelSmall)
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
fun DungeonWorldScreen(
    user: UserAccount,
    activePet: OwnedPet?,
    rooms: List<DungeonRoom>,
    onCreateRoom: (DungeonRealm, MonsterType, String) -> Unit,
    onJoinRoom: (DungeonRoom) -> Unit,
    onStrikeBoss: (DungeonRoom, Boolean) -> Unit,
    onClaimLoot: (DungeonRoom) -> Unit
) {
    var selectedRealm by remember { mutableStateOf(DungeonRealm.ENCHANTED_FOREST) }
    var selectedMonster by remember { mutableStateOf(MonsterType.SHADOW_GOBLIN) }
    var difficulty by remember { mutableStateOf("Normal") }

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        item {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(170.dp)
                    .clip(RoundedCornerShape(22.dp))
            ) {
                Image(
                    painter = painterResource(R.drawable.img_dungeon_realm),
                    contentDescription = "Bibliotica 2D Dungeon Gate",
                    contentScale = ContentScale.Crop,
                    modifier = Modifier.fillMaxSize()
                )
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .background(
                            Brush.verticalGradient(
                                listOf(selectedRealm.bgTop.copy(alpha = 0.45f), selectedRealm.bgBottom.copy(alpha = 0.85f))
                            )
                        )
                )
                Column(modifier = Modifier.align(Alignment.BottomStart).padding(16.dp)) {
                    Text(selectedRealm.title, style = MaterialTheme.typography.headlineSmall, color = Color.White)
                    Text("${selectedRealm.subtitle} • Recommended PWR ${selectedRealm.recommendedPower}", style = MaterialTheme.typography.bodySmall, color = selectedRealm.accent)
                }
            }
        }

        // 8 Realm Cards Selector
        item {
            Text("Choose Dungeon Realm (8 Worlds)", style = MaterialTheme.typography.titleMedium)
            Spacer(Modifier.height(6.dp))
            Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                DungeonRealm.entries.chunked(2).forEach { pair ->
                    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        pair.forEach { realm ->
                            val picked = selectedRealm == realm
                            Surface(
                                modifier = Modifier
                                    .weight(1f)
                                    .heightIn(min = 48.dp)
                                    .clickable {
                                        selectedRealm = realm
                                        selectedMonster = MonsterType.entries[realm.ordinal % MonsterType.entries.size]
                                    },
                                shape = RoundedCornerShape(14.dp),
                                color = if (picked) realm.bgTop else MaterialTheme.colorScheme.surface,
                                border = BorderStroke(1.5.dp, if (picked) realm.accent else MaterialTheme.colorScheme.outline)
                            ) {
                                Column(Modifier.padding(10.dp)) {
                                    Text(realm.title, style = MaterialTheme.typography.labelMedium, color = if (picked) Color.White else MaterialTheme.colorScheme.onSurface, fontWeight = FontWeight.Bold)
                                    Text(realm.subtitle, style = MaterialTheme.typography.labelSmall, color = if (picked) realm.accent else MaterialTheme.colorScheme.onSurfaceVariant)
                                }
                            }
                        }
                    }
                }
            }
        }

        // Launch New Co-op Expedition Card
        item {
            RpgCard(modifier = Modifier.fillMaxWidth()) {
                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                    DungeonMonsterIllustration(selectedMonster, sizeDp = 76.dp)
                    Column(Modifier.weight(1f)) {
                        Text("Guardian: ${selectedMonster.label}", style = MaterialTheme.typography.titleMedium)
                        Text("HP ${selectedMonster.baseHp} • ATK ${selectedMonster.baseAtk} • DEF ${selectedMonster.baseDef}", style = MaterialTheme.typography.labelSmall)
                        Spacer(Modifier.height(6.dp))
                        Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                            listOf("Normal", "Heroic", "Mythic").forEach { diff ->
                                FilterChip(selected = difficulty == diff, onClick = { difficulty = diff }, label = { Text(diff) })
                            }
                        }
                    }
                }
                Spacer(Modifier.height(10.dp))
                RpgButton(
                    text = if (activePet == null) "Hatch Pet to Enter" else "Open Co-op Dungeon Room",
                    icon = Icons.Filled.Explore,
                    enabled = activePet != null,
                    onClick = { onCreateRoom(selectedRealm, selectedMonster, difficulty) },
                    modifier = Modifier.fillMaxWidth(),
                    testTag = "create_dungeon_room_button"
                )
            }
        }

        item {
            Text("Active Expeditions (${rooms.size})", style = MaterialTheme.typography.titleMedium)
        }

        if (rooms.isEmpty()) {
            item {
                EmptyStateRpg(
                    animal = MessengerAnimal.BABY_DRAGON,
                    title = "No Active Expeditions",
                    subtitle = "Open a dungeon room above for 2-4 players to battle monsters and earn gems!"
                )
            }
        } else {
            items(rooms, key = { it.id }) { room ->
                val realm = DungeonRealm.fromRaw(room.dungeonId)
                val bossType = MonsterType.fromRaw(room.monsterType)
                val isMember = user.authUid in room.memberUids
                val claimed = user.authUid in room.rewardClaimedUids

                RpgCard(
                    modifier = Modifier.fillMaxWidth(),
                    containerColor = realm.bgBottom.copy(alpha = 0.92f),
                    borderColor = realm.accent
                ) {
                    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                        Column(Modifier.weight(1f)) {
                            Text("${room.dungeonName} (${room.difficulty})", style = MaterialTheme.typography.titleMedium, color = Color.White)
                            Text("Boss: ${room.monsterName} Lv.${room.monsterLevel}", style = MaterialTheme.typography.labelSmall, color = realm.accent)
                        }
                        Surface(shape = RoundedCornerShape(50), color = realm.accent.copy(alpha = 0.25f)) {
                            Text("${room.memberUids.size}/4 Party", style = MaterialTheme.typography.labelSmall, color = Color.White, modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp))
                        }
                    }
                    Spacer(Modifier.height(8.dp))
                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                        DungeonMonsterIllustration(bossType, sizeDp = 68.dp)
                        Column(Modifier.weight(1f)) {
                            StatMeterBar("Boss HP", room.monsterHp.toInt(), room.monsterMaxHp.toInt(), RoseQuartz)
                            Spacer(Modifier.height(4.dp))
                            Text(room.partyMembers.joinToString(", "), style = MaterialTheme.typography.labelSmall, color = Color.White.copy(alpha = 0.85f))
                        }
                    }
                    if (room.battleLog.isNotEmpty()) {
                        Spacer(Modifier.height(6.dp))
                        Text(room.battleLog.last(), style = MaterialTheme.typography.bodySmall, color = Color.White.copy(alpha = 0.9f))
                    }
                    Spacer(Modifier.height(10.dp))
                    if (!isMember && room.status != "VICTORY") {
                        RpgButton(
                            text = "Join Expedition",
                            enabled = activePet != null && room.memberUids.size < 4,
                            onClick = { onJoinRoom(room) },
                            modifier = Modifier.fillMaxWidth(),
                            testTag = "join_dungeon_${room.id}"
                        )
                    } else if (room.status == "VICTORY") {
                        RpgButton(
                            text = if (claimed) "Loot Claimed" else "Claim Victory Treasure",
                            enabled = !claimed,
                            containerColor = MutedGold,
                            onClick = { onClaimLoot(room) },
                            modifier = Modifier.fillMaxWidth(),
                            testTag = "claim_dungeon_${room.id}"
                        )
                    } else {
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            RpgButton(
                                text = "Co-op Strike",
                                enabled = activePet != null,
                                onClick = { onStrikeBoss(room, false) },
                                modifier = Modifier.weight(1f),
                                testTag = "strike_dungeon_${room.id}"
                            )
                            RpgButton(
                                text = "Special Burst",
                                enabled = activePet != null,
                                containerColor = RoseQuartz,
                                onClick = { onStrikeBoss(room, true) },
                                modifier = Modifier.weight(1f),
                                testTag = "special_dungeon_${room.id}"
                            )
                        }
                    }
                }
            }
        }
    }
}
