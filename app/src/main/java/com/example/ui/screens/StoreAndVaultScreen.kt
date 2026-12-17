package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.model.*
import com.example.ui.components.*
import com.example.ui.theme.*

@Composable
fun StoreAndVaultScreen(
    user: UserAccount,
    storeItems: List<StoreItem>,
    activePet: OwnedPet?,
    onBuyItem: (StoreItem) -> Unit,
    onExchangeGem: (GemType) -> Unit,
    onOpenMysteryChest: () -> Unit,
    onUseVaultItemOnPet: (String) -> Unit
) {
    var selectedTab by remember { mutableIntStateOf(0) } // 0 = Market, 1 = Gems Exchange, 2 = Treasure Vault
    var selectedCategory by remember { mutableStateOf("All") }
    val categories = remember(storeItems) {
        listOf("All") + storeItems.map { it.category }.distinct()
    }
    val filteredStore = remember(storeItems, selectedCategory) {
        storeItems.filter { it.enabled && (selectedCategory == "All" || it.category == selectedCategory) }
    }

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        item {
            RpgCard(containerColor = SoftGoldBg.copy(alpha = 0.65f), borderColor = MutedGold) {
                Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                    Column(Modifier.weight(1f)) {
                        Text("Magical Market & Vault", style = MaterialTheme.typography.headlineSmall)
                        Text(
                            "Foods, potions, accessories & gems. Companions come only from hatching or Celestial gifts!",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                    Icon(Icons.Filled.Storefront, contentDescription = null, tint = MutedGold, modifier = Modifier.size(32.dp))
                }
                Spacer(Modifier.height(10.dp))
                CurrencyStrip(user = user)
            }
        }

        item {
            TabRow(selectedTabIndex = selectedTab) {
                Tab(selected = selectedTab == 0, onClick = { selectedTab = 0 }, text = { Text("Market") }, modifier = Modifier.testTag("tab_market"))
                Tab(selected = selectedTab == 1, onClick = { selectedTab = 1 }, text = { Text("Gems") }, modifier = Modifier.testTag("tab_gems"))
                Tab(selected = selectedTab == 2, onClick = { selectedTab = 2 }, text = { Text("Vault") }, modifier = Modifier.testTag("tab_vault"))
            }
        }

        when (selectedTab) {
            0 -> {
                item {
                    Row(
                        modifier = Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        categories.forEach { cat ->
                            FilterChip(
                                selected = selectedCategory == cat,
                                onClick = { selectedCategory = cat },
                                label = { Text(cat) }
                            )
                        }
                    }
                }
                items(filteredStore, key = { it.id }) { item ->
                    val rarity = PetRarity.fromRaw(item.rarity)
                    val ownedQty = user.itemCount(item.id)
                    RpgCard(modifier = Modifier.fillMaxWidth(), borderColor = rarity.color.copy(alpha = 0.6f)) {
                        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.Top) {
                            Column(Modifier.weight(1f)) {
                                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                    Text(item.name, style = MaterialTheme.typography.titleMedium)
                                    RarityBadge(rarity)
                                }
                                Text(item.category, style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.primary)
                            }
                            if (ownedQty > 0) {
                                Surface(shape = RoundedCornerShape(50), color = SageGreen) {
                                    Text("Owned: $ownedQty", style = MaterialTheme.typography.labelSmall, color = ForestSage, modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp))
                                }
                            }
                        }
                        Spacer(Modifier.height(6.dp))
                        Text(item.description, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                        Spacer(Modifier.height(10.dp))
                        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                            val costParts = buildList {
                                if (item.goldCost > 0) add("${item.goldCost} Gold")
                                if (item.silverCost > 0) add("${item.silverCost} Silver")
                                if (item.gemCost > 0 && item.gemType.isNotBlank()) {
                                    add("${item.gemCost} ${GemType.fromRaw(item.gemType)?.label ?: item.gemType}")
                                }
                            }.joinToString(" + ").ifBlank { "Free" }
                            Column {
                                Text("Price: $costParts", style = MaterialTheme.typography.labelMedium, fontWeight = FontWeight.Bold)
                                Text("Stock: ${item.stock}", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                            }
                            RpgButton(
                                text = "Buy",
                                icon = Icons.Filled.ShoppingBag,
                                onClick = { onBuyItem(item) },
                                enabled = item.stock > 0L,
                                testTag = "buy_${item.id}"
                            )
                        }
                    }
                }
            }

            1 -> {
                item {
                    RpgCard(modifier = Modifier.fillMaxWidth()) {
                        Text("Seven Academy Gems", style = MaterialTheme.typography.titleMedium)
                        Text(
                            "Exchange rare gems forged in daily blessings and dungeons for Gold & Silver Coins.",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
                items(GemType.entries) { gem ->
                    val count = user.gemCount(gem)
                    val goldValue = (gem.rarity.ordinal + 1) * 12L
                    val silverValue = (gem.rarity.ordinal + 1) * 35L
                    RpgCard(modifier = Modifier.fillMaxWidth(), borderColor = gem.color.copy(alpha = 0.7f)) {
                        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                            GemIllustration(gem = gem, sizeDp = 46.dp)
                            Column(Modifier.weight(1f)) {
                                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                    Text(gem.label, style = MaterialTheme.typography.titleMedium)
                                    RarityBadge(gem.rarity)
                                }
                                Text(gem.description, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                                Spacer(Modifier.height(4.dp))
                                Text("Owned: $count  •  Rate: +$goldValue Gold & +$silverValue Silver", style = MaterialTheme.typography.labelSmall, fontWeight = FontWeight.Bold)
                            }
                            RpgButton(
                                text = "Trade 1",
                                enabled = count > 0L,
                                onClick = { onExchangeGem(gem) },
                                testTag = "trade_gem_${gem.name.lowercase()}"
                            )
                        }
                    }
                }
            }

            2 -> {
                val ownedEntries = user.inventory.entries.filter { it.value > 0L }.toList()
                item {
                    RpgCard(modifier = Modifier.fillMaxWidth()) {
                        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                            Column(Modifier.weight(1f)) {
                                Text("Scholar's Treasure Vault", style = MaterialTheme.typography.titleMedium)
                                Text(
                                    "Avatar Frame: ${user.avatarFrame.replace('_', ' ')}",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = MaterialTheme.colorScheme.primary
                                )
                            }
                            val boxes = user.itemCount("mystery_box")
                            if (boxes > 0L) {
                                RpgButton(
                                    text = "Open Chest ($boxes)",
                                    icon = Icons.Filled.CardGiftcard,
                                    containerColor = MutedGold,
                                    onClick = onOpenMysteryChest,
                                    testTag = "open_mystery_chest_button"
                                )
                            }
                        }
                    }
                }

                if (ownedEntries.isEmpty()) {
                    item {
                        EmptyStateRpg(
                            animal = MessengerAnimal.RABBIT,
                            title = "Vault is Empty",
                            subtitle = "Claim Daily Blessings, clear Dungeons, or visit the Market to fill your vault."
                        )
                    }
                } else {
                    items(ownedEntries, key = { it.key }) { (itemId, qty) ->
                        val catalogItem = storeItems.firstOrNull { it.id == itemId }
                        val label = catalogItem?.name ?: itemId.replace('_', ' ').replaceFirstChar { it.uppercase() }
                        val isPetConsumable = itemId != "mystery_box" && itemId != "frame_starlight"
                        RpgCard(modifier = Modifier.fillMaxWidth()) {
                            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                                Column(Modifier.weight(1f)) {
                                    Text("$label  (x$qty)", style = MaterialTheme.typography.titleSmall)
                                    Text(
                                        catalogItem?.description ?: "Collected academy treasure.",
                                        style = MaterialTheme.typography.bodySmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                }
                                if (itemId == "mystery_box") {
                                    RpgButton(text = "Open", onClick = onOpenMysteryChest, testTag = "vault_open_chest")
                                } else if (isPetConsumable) {
                                    RpgButton(
                                        text = "Use on Pet",
                                        enabled = activePet != null,
                                        onClick = { onUseVaultItemOnPet(itemId) },
                                        testTag = "vault_use_$itemId"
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
