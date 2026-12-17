package com.example.ui.screens

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.model.*
import com.example.ui.components.*
import com.example.ui.theme.*

private enum class GodSection(val label: String) {
    OVERVIEW("1. Overview"),
    USERS("2. Users"),
    UID_GIFT("3. UID Gift Studio"),
    PET_DICT("4. Pet Dictionary"),
    TREASURES("5. Treasures"),
    CURRENCY("6. Currency"),
    GEMS("7. Gems"),
    POTIONS("8. Potions"),
    STORE("9. Store Inv."),
    MONSTERS("10. Monsters"),
    DUNGEONS("11. Dungeons"),
    HOUSES("12. Houses"),
    REWARDS("13. Rewards"),
    CONTROLS("14. Global Rules"),
    HISTORY("15. Gift History"),
    AUDIT_LOGS("16. God Logs"),
    SETTINGS("17. Settings")
}

@Composable
fun GodSecretDashboardScreen(
    allUsers: List<UserAccount>,
    academyProfiles: List<AcademyProfile>,
    houses: List<House>,
    storeItems: List<StoreItem>,
    godGifts: List<GodGift>,
    godAuditLogs: List<AuditLogEntry>,
    config: AppConfig,
    onSendGodGift: (
        recipient: AcademyProfile,
        giftType: GiftType,
        itemId: String,
        itemName: String,
        rarity: PetRarity,
        quantity: Long,
        petCreatureId: Long,
        petStage: PetStage,
        petStars: Long,
        namingAllowed: Boolean,
        personalMessage: String
    ) -> Unit,
    onRevokeGift: (GodGift) -> Unit,
    onAdjustBalances: (UserAccount, Long, Long, Long) -> Unit,
    onUpdateConfig: (AppConfig) -> Unit,
    onExit: () -> Unit
) {
    BackHandler { onExit() }

    var activeSection by remember { mutableStateOf(GodSection.UID_GIFT) }
    var uidSearch by remember { mutableStateOf("") }
    var selectedRecipient by remember { mutableStateOf<AcademyProfile?>(academyProfiles.firstOrNull()) }

    // UID Gift Studio state
    var giftType by remember { mutableStateOf(GiftType.PET) }
    var selectedRarity by remember { mutableStateOf(PetRarity.LEGENDARY) }
    var creatureIdText by remember { mutableStateOf("25") }
    var petStage by remember { mutableStateOf(PetStage.ADULT) }
    var petStars by remember { mutableStateOf(5L) }
    var giftItemId by remember { mutableStateOf("mystery_box") }
    var giftItemName by remember { mutableStateOf("Astral Dragon") }
    var giftQtyText by remember { mutableStateOf("1") }
    var giftPersonalMsg by remember { mutableStateOf("") }
    var namingAllowed by remember { mutableStateOf(true) }

    val matchingProfiles = remember(academyProfiles, uidSearch) {
        if (uidSearch.isBlank()) academyProfiles
        else academyProfiles.filter {
            it.appUid.contains(uidSearch, ignoreCase = true) ||
                it.displayName.contains(uidSearch, ignoreCase = true)
        }
    }

    Scaffold(
        contentWindowInsets = WindowInsets.safeDrawing,
        topBar = {
            Surface(color = Color(0xFF1E1736), tonalElevation = 4.dp) {
                Row(
                    modifier = Modifier.fillMaxWidth().statusBarsPadding().padding(horizontal = 8.dp, vertical = 10.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    IconButton(onClick = onExit) {
                        Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Leave Celestial Sanctuary", tint = MutedGold)
                    }
                    Column(Modifier.weight(1f)) {
                        Text("Celestial Sanctuary", style = MaterialTheme.typography.titleLarge, color = MutedGold)
                        Text("Isolated Owner Command & UID Gift Studio", style = MaterialTheme.typography.labelSmall, color = Color.White.copy(alpha = 0.75f))
                    }
                    Icon(Icons.Filled.AutoAwesome, contentDescription = null, tint = MutedGold)
                }
            }
        }
    ) { padding ->
        LazyColumn(
            modifier = Modifier.fillMaxSize().padding(padding),
            contentPadding = PaddingValues(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            // 17-Section Scroll Strip
            item {
                Row(
                    modifier = Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    GodSection.entries.forEach { sec ->
                        FilterChip(
                            selected = activeSection == sec,
                            onClick = { activeSection = sec },
                            label = { Text(sec.label) }
                        )
                    }
                }
            }

            when (activeSection) {
                GodSection.OVERVIEW -> {
                    item {
                        RpgCard(containerColor = Color(0xFF282044), borderColor = MutedGold) {
                            Text("Academy Celestial Metrics", style = MaterialTheme.typography.titleLarge, color = MutedGold)
                            Spacer(Modifier.height(8.dp))
                            Text("Total Registered Accounts: ${allUsers.size}", color = Color.White)
                            Text("Approved Scholars: ${allUsers.count { it.approvalStatus == ApprovalStatus.APPROVED.name }}", color = Color.White)
                            Text("Total Gold Circulating: ${allUsers.sumOf { it.goldCoins }}", color = Color.White)
                            Text("Celestial Gifts Issued: ${godGifts.size} (Claimed: ${godGifts.count { it.status == "CLAIMED" }})", color = Color.White)
                        }
                    }
                }

                GodSection.USERS, GodSection.CURRENCY, GodSection.HOUSES -> {
                    item {
                        OutlinedTextField(
                            value = uidSearch,
                            onValueChange = { uidSearch = it },
                            label = { Text("Search user by UID (BIB-...) or Name") },
                            modifier = Modifier.fillMaxWidth()
                        )
                    }
                    items(allUsers.filter { uidSearch.isBlank() || it.appUid.contains(uidSearch, true) || it.displayName.contains(uidSearch, true) }, key = { it.authUid }) { u ->
                        RpgCard(modifier = Modifier.fillMaxWidth()) {
                            Text("${u.displayName} • ${u.appUid}", style = MaterialTheme.typography.titleMedium)
                            Text("${u.email} • ${u.roleEnum().label} • House: ${u.houseId}", style = MaterialTheme.typography.bodySmall)
                            Text("Gold: ${u.goldCoins} | Silver: ${u.silverCoins} | House Pts: ${u.housePoints}", style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.primary)
                            Spacer(Modifier.height(8.dp))
                            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                RpgButton(text = "+100 Gold", containerColor = MutedGold, onClick = { onAdjustBalances(u, 100L, 0L, 0L) }, modifier = Modifier.weight(1f))
                                RpgButton(text = "+500 Silver", onClick = { onAdjustBalances(u, 0L, 500L, 0L) }, modifier = Modifier.weight(1f))
                                RpgButton(text = "+50 HousePts", containerColor = ForestSage, onClick = { onAdjustBalances(u, 0L, 0L, 50L) }, modifier = Modifier.weight(1f))
                            }
                        }
                    }
                }

                GodSection.UID_GIFT, GodSection.GEMS, GodSection.POTIONS, GodSection.TREASURES -> {
                    // Sync presets if tab entered via Gems/Potions/Treasures
                    item {
                        RpgCard(modifier = Modifier.fillMaxWidth(), borderColor = MutedGold) {
                            Text("1. Find & Confirm Recipient by Immutable UID", style = MaterialTheme.typography.titleMedium)
                            Spacer(Modifier.height(6.dp))
                            OutlinedTextField(
                                value = uidSearch,
                                onValueChange = { uidSearch = it },
                                placeholder = { Text("Enter BIB-XXXXXX or scholar name...") },
                                leadingIcon = { Icon(Icons.Filled.Search, contentDescription = null) },
                                modifier = Modifier.fillMaxWidth().testTag("god_uid_search_input")
                            )
                            Spacer(Modifier.height(8.dp))
                            matchingProfiles.take(6).forEach { prof ->
                                val picked = selectedRecipient?.authUid == prof.authUid
                                Surface(
                                    modifier = Modifier.fillMaxWidth().padding(vertical = 3.dp).clickable { selectedRecipient = prof },
                                    shape = RoundedCornerShape(12.dp),
                                    color = if (picked) MutedGold.copy(alpha = 0.2f) else MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.45f),
                                    border = BorderStroke(1.dp, if (picked) MutedGold else Color.Transparent)
                                ) {
                                    Row(Modifier.padding(10.dp), horizontalArrangement = Arrangement.SpaceBetween) {
                                        Text("${prof.displayName} (${prof.appUid})", fontWeight = FontWeight.Bold)
                                        Text(prof.houseId.ifBlank { prof.role }, style = MaterialTheme.typography.labelSmall)
                                    }
                                }
                            }
                        }
                    }

                    item {
                        RpgCard(modifier = Modifier.fillMaxWidth()) {
                            Text("2. Configure Celestial Gift", style = MaterialTheme.typography.titleMedium)
                            Spacer(Modifier.height(8.dp))
                            Row(Modifier.horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                GiftType.entries.forEach { gt ->
                                    FilterChip(
                                        selected = giftType == gt,
                                        onClick = {
                                            giftType = gt
                                            when (gt) {
                                                GiftType.PET -> {
                                                    val sp = CreatureCatalog.getById(creatureIdText.toIntOrNull() ?: 25)
                                                    giftItemName = sp.stageDisplayName(petStage)
                                                }
                                                GiftType.CURRENCY -> { giftItemId = "gold"; giftItemName = "Gold Coins"; giftQtyText = "250" }
                                                GiftType.GEM -> { giftItemId = GemType.DIAMOND.name; giftItemName = "Diamond"; giftQtyText = "3" }
                                                GiftType.CONSUMABLE -> { giftItemId = "potion_growth"; giftItemName = "Moonblossom Growth Potion"; giftQtyText = "2" }
                                                GiftType.TREASURE -> { giftItemId = "mystery_box"; giftItemName = "Enchanted Mystery Chest"; giftQtyText = "2" }
                                                GiftType.BUNDLE -> { giftItemId = "celestial_bundle"; giftItemName = "Celestial Scholar Bundle"; giftQtyText = "1" }
                                            }
                                        },
                                        label = { Text(gt.label) }
                                    )
                                }
                            }
                            Spacer(Modifier.height(8.dp))
                            Row(Modifier.horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                PetRarity.entries.forEach { rar ->
                                    FilterChip(selected = selectedRarity == rar, onClick = { selectedRarity = rar }, label = { Text(rar.label) })
                                }
                            }

                            if (giftType == GiftType.PET) {
                                val cid = (creatureIdText.toIntOrNull() ?: 25).coerceIn(1, CreatureCatalog.TOTAL_CREATURES)
                                val sp = CreatureCatalog.getById(cid)
                                Spacer(Modifier.height(8.dp))
                                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                                    MonsterIllustration(sp, stage = petStage, stars = petStars.toInt(), modifier = Modifier.size(86.dp))
                                    Column(Modifier.weight(1f)) {
                                        OutlinedTextField(
                                            value = creatureIdText,
                                            onValueChange = {
                                                creatureIdText = it
                                                it.toIntOrNull()?.let { id ->
                                                    giftItemName = CreatureCatalog.getById(id).stageDisplayName(petStage)
                                                }
                                            },
                                            label = { Text("Creature ID (1-1050)") },
                                            singleLine = true
                                        )
                                        Text("${sp.stageDisplayName(petStage)} (${sp.rarity.label})", style = MaterialTheme.typography.labelMedium)
                                    }
                                }
                                Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                    PetStage.entries.forEach { st ->
                                        FilterChip(selected = petStage == st, onClick = {
                                            petStage = st
                                            petStars = st.maxStars.toLong()
                                            giftItemName = sp.stageDisplayName(st)
                                        }, label = { Text(st.label) })
                                    }
                                }
                                Row(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalAlignment = Alignment.CenterVertically) {
                                    Text("Stars:")
                                    (1L..5L).forEach { s ->
                                        FilterChip(selected = petStars == s, onClick = { petStars = s }, label = { Text("$s★") })
                                    }
                                }
                            } else {
                                Spacer(Modifier.height(8.dp))
                                if (giftType == GiftType.GEM) {
                                    Row(Modifier.horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                        GemType.entries.forEach { g ->
                                            FilterChip(selected = giftItemId == g.name, onClick = { giftItemId = g.name; giftItemName = g.label }, label = { Text(g.label) })
                                        }
                                    }
                                } else if (giftType == GiftType.CURRENCY) {
                                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                        FilterChip(selected = giftItemId == "gold", onClick = { giftItemId = "gold"; giftItemName = "Gold Coins" }, label = { Text("Gold Coins") })
                                        FilterChip(selected = giftItemId == "silver", onClick = { giftItemId = "silver"; giftItemName = "Silver Coins" }, label = { Text("Silver Coins") })
                                    }
                                }
                                OutlinedTextField(value = giftQtyText, onValueChange = { giftQtyText = it }, label = { Text("Quantity") }, singleLine = true, modifier = Modifier.fillMaxWidth())
                            }

                            Spacer(Modifier.height(8.dp))
                            OutlinedTextField(value = giftItemName, onValueChange = { giftItemName = it }, label = { Text("Gift Display Name") }, modifier = Modifier.fillMaxWidth())
                            Spacer(Modifier.height(8.dp))
                            OutlinedTextField(value = giftPersonalMsg, onValueChange = { giftPersonalMsg = it }, label = { Text("Personal Message (Sender shown as God)") }, modifier = Modifier.fillMaxWidth())
                            Spacer(Modifier.height(12.dp))
                            RpgButton(
                                text = selectedRecipient?.let { "Send Gift to ${it.displayName} (${it.appUid})" } ?: "Select a Recipient First",
                                icon = Icons.Filled.CardGiftcard,
                                containerColor = MutedGold,
                                enabled = selectedRecipient != null && giftItemName.isNotBlank(),
                                onClick = {
                                    val rec = selectedRecipient ?: return@RpgButton
                                    val cid = (creatureIdText.toIntOrNull() ?: 25).coerceIn(1, CreatureCatalog.TOTAL_CREATURES).toLong()
                                    val qty = giftQtyText.toLongOrNull()?.coerceAtLeast(1L) ?: 1L
                                    onSendGodGift(rec, giftType, giftItemId, giftItemName, selectedRarity, qty, cid, petStage, petStars, namingAllowed, giftPersonalMsg)
                                    giftPersonalMsg = ""
                                },
                                modifier = Modifier.fillMaxWidth(),
                                testTag = "god_send_gift_button"
                            )
                        }
                    }
                }

                GodSection.PET_DICT -> {
                    val sampleLegendary = (1030..1050).map { CreatureCatalog.getById(it) }
                    item { Text("Legendary Vault Preview (IDs 1030-1050 of 1,050)", style = MaterialTheme.typography.titleMedium) }
                    items(sampleLegendary, key = { it.id }) { sp ->
                        RpgCard(modifier = Modifier.fillMaxWidth()) {
                            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                                MonsterIllustration(sp, stage = PetStage.ADULT, stars = 5, modifier = Modifier.size(64.dp))
                                Column(Modifier.weight(1f)) {
                                    Text("#${sp.id} ${sp.adultName}", style = MaterialTheme.typography.titleSmall)
                                    RarityBadge(sp.rarity)
                                }
                                RpgButton(text = "Load in Studio", onClick = {
                                    creatureIdText = sp.id.toString()
                                    giftType = GiftType.PET
                                    selectedRarity = sp.rarity
                                    petStage = PetStage.ADULT
                                    petStars = 5L
                                    giftItemName = sp.adultName
                                    activeSection = GodSection.UID_GIFT
                                })
                            }
                        }
                    }
                }

                GodSection.STORE -> {
                    items(storeItems, key = { it.id }) { item ->
                        RpgCard(modifier = Modifier.fillMaxWidth()) {
                            Text("${item.name} (${item.category})", style = MaterialTheme.typography.titleSmall)
                            Text("Gold: ${item.goldCost} • Silver: ${item.silverCost} • Stock: ${item.stock}", style = MaterialTheme.typography.bodySmall)
                        }
                    }
                }

                GodSection.MONSTERS, GodSection.DUNGEONS -> {
                    items(DungeonRealm.entries) { realm ->
                        val boss = MonsterType.entries[realm.ordinal % MonsterType.entries.size]
                        RpgCard(modifier = Modifier.fillMaxWidth(), containerColor = realm.bgBottom, borderColor = realm.accent) {
                            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                                DungeonMonsterIllustration(boss, sizeDp = 56.dp)
                                Column {
                                    Text(realm.title, style = MaterialTheme.typography.titleMedium, color = Color.White)
                                    Text("Boss: ${boss.label} • HP ${boss.baseHp} • Rec PWR ${realm.recommendedPower}", style = MaterialTheme.typography.bodySmall, color = realm.accent)
                                }
                            }
                        }
                    }
                }

                GodSection.REWARDS, GodSection.CONTROLS -> {
                    item {
                        var maxB by remember(config) { mutableStateOf(config.maxActiveBorrows.toString()) }
                        var daysB by remember(config) { mutableStateOf(config.borrowDays.toString()) }
                        var fineD by remember(config) { mutableStateOf(config.finePerDayInr.toString()) }
                        var sparL by remember(config) { mutableStateOf(config.dailySparLimit.toString()) }
                        RpgCard(modifier = Modifier.fillMaxWidth()) {
                            Text("Global Engine Overrides", style = MaterialTheme.typography.titleMedium)
                            Spacer(Modifier.height(8.dp))
                            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                OutlinedTextField(value = maxB, onValueChange = { maxB = it }, label = { Text("Max Borrows") }, modifier = Modifier.weight(1f))
                                OutlinedTextField(value = daysB, onValueChange = { daysB = it }, label = { Text("Borrow Days") }, modifier = Modifier.weight(1f))
                            }
                            Spacer(Modifier.height(8.dp))
                            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                OutlinedTextField(value = fineD, onValueChange = { fineD = it }, label = { Text("Fine ₹/day") }, modifier = Modifier.weight(1f))
                                OutlinedTextField(value = sparL, onValueChange = { sparL = it }, label = { Text("Daily Spar") }, modifier = Modifier.weight(1f))
                            }
                            Spacer(Modifier.height(10.dp))
                            RpgButton(
                                text = "Apply Global Controls",
                                containerColor = MutedGold,
                                onClick = {
                                    onUpdateConfig(
                                        config.copy(
                                            maxActiveBorrows = maxB.toLongOrNull() ?: config.maxActiveBorrows,
                                            borrowDays = daysB.toLongOrNull() ?: config.borrowDays,
                                            finePerDayInr = fineD.toLongOrNull() ?: config.finePerDayInr,
                                            dailySparLimit = sparL.toLongOrNull() ?: config.dailySparLimit
                                        )
                                    )
                                },
                                modifier = Modifier.fillMaxWidth()
                            )
                        }
                    }
                }

                GodSection.HISTORY -> {
                    if (godGifts.isEmpty()) {
                        item { EmptyStateRpg(MessengerAnimal.BABY_DRAGON, "No Gifts Sent Yet", "Use the UID Gift Studio to bless any scholar.") }
                    } else {
                        items(godGifts, key = { it.id }) { g ->
                            RpgCard(modifier = Modifier.fillMaxWidth()) {
                                Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                                    Column(Modifier.weight(1f)) {
                                        Text("${g.quantity}x ${g.itemName} -> ${g.recipientName} (${g.recipientAppUid})", style = MaterialTheme.typography.titleSmall)
                                        Text("Status: ${g.status} • Rarity: ${g.rarity}", style = MaterialTheme.typography.bodySmall)
                                    }
                                    if (g.status == "PENDING") {
                                        OutlinedButton(onClick = { onRevokeGift(g) }, modifier = Modifier.heightIn(min = 48.dp)) { Text("Revoke") }
                                    }
                                }
                            }
                        }
                    }
                }

                GodSection.AUDIT_LOGS -> {
                    items(godAuditLogs, key = { it.id }) { log ->
                        RpgCard(modifier = Modifier.fillMaxWidth()) {
                            Text("${log.action}", style = MaterialTheme.typography.labelMedium, color = MutedGold, fontWeight = FontWeight.Bold)
                            Text(log.details, style = MaterialTheme.typography.bodySmall)
                        }
                    }
                }

                GodSection.SETTINGS -> {
                    item {
                        RpgCard(containerColor = Color(0xFF282044), borderColor = MutedGold) {
                            Text("Celestial Session Protection", style = MaterialTheme.typography.titleMedium, color = MutedGold)
                            Spacer(Modifier.height(6.dp))
                            Text(
                                "This sanctuary is protected by server-side Firestore Rules tied to your verified owner session. It never appears in normal Admin role lists, user dashboards, or ordinary audit logs.",
                                style = MaterialTheme.typography.bodySmall,
                                color = Color.White
                            )
                        }
                    }
                }
            }
        }
    }
}
