package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.clickable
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
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.model.*
import com.example.ui.components.*
import com.example.ui.theme.*

@Composable
fun MessagesAndGiftsScreen(
    inbox: List<InboxMessage>,
    announcements: List<Announcement>,
    pendingGifts: List<GodGift>,
    onMarkRead: (String, Boolean?) -> Unit,
    onClaimGift: (GodGift, String?) -> Unit
) {
    var selectedCategory by remember { mutableStateOf<MessageCategory?>(null) }
    var showArchived by remember { mutableStateOf(false) }
    var search by remember { mutableStateOf("") }
    var openedMessage by remember { mutableStateOf<InboxMessage?>(null) }
    var giftToReveal by remember { mutableStateOf<Pair<GodGift, String?>?>(null) }

    val activePendingGifts = remember(pendingGifts) { pendingGifts.filter { it.status == "PENDING" } }
    val filteredInbox = remember(inbox, selectedCategory, showArchived, search) {
        inbox.filter { msg ->
            (msg.archived == showArchived) &&
                (selectedCategory == null || msg.category == selectedCategory!!.name) &&
                (search.isBlank() || msg.title.contains(search, ignoreCase = true) || msg.body.contains(search, ignoreCase = true))
        }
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
                        Text("Enchanted Message Tower", style = MaterialTheme.typography.headlineSmall)
                        Text(
                            "Sealed scrolls carried by Bibliotica's seven animal messengers.",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                    MessengerAnimalIllustration(MessengerAnimal.OWL, sizeDp = 50.dp)
                }
            }
        }

        // Unclaimed Celestial Gifts Banner
        if (activePendingGifts.isNotEmpty()) {
            item {
                Text("Mysterious Gifts Waiting (${activePendingGifts.size})", style = MaterialTheme.typography.titleMedium, color = MutedGold)
            }
            items(activePendingGifts, key = { it.id }) { gift ->
                val rarity = PetRarity.fromRaw(gift.rarity)
                val matchingInbox = inbox.firstOrNull { it.giftId == gift.id }?.id
                RpgCard(
                    modifier = Modifier.fillMaxWidth().clickable { giftToReveal = gift to matchingInbox },
                    borderColor = MutedGold,
                    containerColor = SoftGoldBg.copy(alpha = 0.75f)
                ) {
                    Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.SpaceBetween) {
                        Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.weight(1f)) {
                            MessengerAnimalIllustration(MessengerAnimal.BABY_DRAGON, sizeDp = 48.dp)
                            Spacer(Modifier.width(10.dp))
                            Column {
                                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                    Text("Gift from God", style = MaterialTheme.typography.titleSmall, color = Color(0xFF4F380E))
                                    RarityBadge(rarity)
                                }
                                Text("${gift.quantity}x ${gift.itemName}", style = MaterialTheme.typography.bodySmall, color = Color(0xFF4F380E), fontWeight = FontWeight.Bold)
                            }
                        }
                        RpgButton(
                            text = "Open",
                            icon = Icons.Filled.CardGiftcard,
                            containerColor = MutedGold,
                            onClick = { giftToReveal = gift to matchingInbox },
                            testTag = "open_gift_${gift.id}"
                        )
                    }
                }
            }
        }

        // Search & Filter Strip
        item {
            OutlinedTextField(
                value = search,
                onValueChange = { search = it },
                placeholder = { Text("Search messages & scrolls...") },
                leadingIcon = { Icon(Icons.Filled.Search, contentDescription = null) },
                singleLine = true,
                modifier = Modifier.fillMaxWidth()
            )
            Spacer(Modifier.height(8.dp))
            Row(
                modifier = Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                FilterChip(selected = !showArchived, onClick = { showArchived = false }, label = { Text("Inbox") })
                FilterChip(selected = showArchived, onClick = { showArchived = true }, label = { Text("Archived") })
                FilterChip(selected = selectedCategory == null, onClick = { selectedCategory = null }, label = { Text("All Categories") })
                MessageCategory.entries.forEach { cat ->
                    FilterChip(
                        selected = selectedCategory == cat,
                        onClick = { selectedCategory = if (selectedCategory == cat) null else cat },
                        label = { Text(cat.label) }
                    )
                }
            }
        }

        // Personal Inbox Envelopes
        if (filteredInbox.isEmpty()) {
            item {
                EmptyStateRpg(
                    animal = MessengerAnimal.CROW,
                    title = if (showArchived) "No Archived Scrolls" else "Inbox Clear",
                    subtitle = "Messenger animals will deliver notices, rewards, and gifts here."
                )
            }
        } else {
            items(filteredInbox, key = { it.id }) { msg ->
                val animal = MessengerAnimal.fromRaw(msg.messengerAnimal)
                val cat = MessageCategory.fromRaw(msg.category)
                RpgCard(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clickable {
                            openedMessage = msg
                            if (!msg.read) onMarkRead(msg.id, null)
                        },
                    borderColor = if (!msg.read) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.outline.copy(alpha = 0.45f)
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                        MessengerAnimalIllustration(animal = animal, sizeDp = 46.dp)
                        Column(Modifier.weight(1f)) {
                            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                                Text(cat.label, style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.primary)
                                if (!msg.read) {
                                    Surface(shape = RoundedCornerShape(50), color = RoseQuartz) {
                                        Text("NEW", style = MaterialTheme.typography.labelSmall, color = Color.White, modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp))
                                    }
                                }
                            }
                            Text(msg.title, style = MaterialTheme.typography.titleSmall, maxLines = 1, overflow = TextOverflow.Ellipsis)
                            Text("From ${msg.senderName} • ${msg.body}", style = MaterialTheme.typography.bodySmall, maxLines = 2, overflow = TextOverflow.Ellipsis, color = MaterialTheme.colorScheme.onSurfaceVariant)
                        }
                    }
                }
            }
        }

        // Public Academy Announcements
        if (announcements.isNotEmpty() && !showArchived) {
            item {
                Text("Academy Notice Board", style = MaterialTheme.typography.titleMedium)
            }
            items(announcements, key = { it.id }) { ann ->
                val animal = MessengerAnimal.fromRaw(ann.messengerAnimal)
                RpgCard(modifier = Modifier.fillMaxWidth(), containerColor = LavenderMist.copy(alpha = 0.4f)) {
                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                        MessengerAnimalIllustration(animal = animal, sizeDp = 42.dp)
                        Column(Modifier.weight(1f)) {
                            Text(ann.title, style = MaterialTheme.typography.titleSmall)
                            Text("${ann.senderName} (${ann.targetAudience})", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.primary)
                            Spacer(Modifier.height(4.dp))
                            Text(ann.body, style = MaterialTheme.typography.bodySmall)
                        }
                    }
                }
            }
        }
    }

    if (openedMessage != null) {
        val m = openedMessage!!
        val animal = MessengerAnimal.fromRaw(m.messengerAnimal)
        val matchingGift = if (m.giftId.isNotBlank()) pendingGifts.firstOrNull { it.id == m.giftId } else null
        AlertDialog(
            onDismissRequest = { openedMessage = null },
            title = {
                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    MessengerAnimalIllustration(animal, sizeDp = 36.dp)
                    Text(m.title, style = MaterialTheme.typography.titleMedium)
                }
            },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text("From: ${m.senderName} (via ${animal.label})", style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.primary)
                    Text(m.body, style = MaterialTheme.typography.bodyMedium)
                    if (matchingGift != null && matchingGift.status == "PENDING") {
                        RpgButton(
                            text = "Unwrap Gift!",
                            icon = Icons.Filled.CardGiftcard,
                            containerColor = MutedGold,
                            onClick = {
                                openedMessage = null
                                giftToReveal = matchingGift to m.id
                            },
                            modifier = Modifier.fillMaxWidth()
                        )
                    }
                }
            },
            confirmButton = {
                TextButton(onClick = {
                    onMarkRead(m.id, !m.archived)
                    openedMessage = null
                }) {
                    Text(if (m.archived) "Unarchive" else "Archive")
                }
            },
            dismissButton = {
                TextButton(onClick = { openedMessage = null }) { Text("Close") }
            }
        )
    }

    if (giftToReveal != null) {
        val (gift, msgId) = giftToReveal!!
        val rarity = PetRarity.fromRaw(gift.rarity)
        AlertDialog(
            onDismissRequest = { giftToReveal = null },
            title = {
                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    Icon(Icons.Filled.AutoAwesome, contentDescription = null, tint = MutedGold)
                    Text("A Gift from God!")
                }
            },
            text = {
                Column(horizontalAlignment = Alignment.CenterHorizontally, modifier = Modifier.fillMaxWidth(), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    if (GiftType.fromRaw(gift.giftType) == GiftType.PET) {
                        val sp = CreatureCatalog.getById(gift.petCreatureId.toInt().coerceAtLeast(1))
                        MonsterIllustration(
                            species = sp,
                            stage = PetStage.fromRaw(gift.petStage),
                            stars = gift.petStars.toInt(),
                            reaction = PetReaction.LEVEL_UP,
                            modifier = Modifier.size(130.dp)
                        )
                        StarRatingRow(gift.petStars.toInt())
                    } else if (GiftType.fromRaw(gift.giftType) == GiftType.GEM) {
                        val gem = GemType.fromRaw(gift.itemId) ?: GemType.DIAMOND
                        GemIllustration(gem = gem, sizeDp = 76.dp)
                    } else {
                        MessengerAnimalIllustration(MessengerAnimal.BABY_DRAGON, sizeDp = 84.dp)
                    }
                    Text("${gift.quantity}x ${gift.itemName}", style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.Bold)
                    RarityBadge(rarity)
                    Text("Sender: God", style = MaterialTheme.typography.labelMedium, color = MutedGold)
                    if (gift.personalMessage.isNotBlank()) {
                        Surface(shape = RoundedCornerShape(12.dp), color = MaterialTheme.colorScheme.surfaceVariant, modifier = Modifier.fillMaxWidth()) {
                            Text("\"${gift.personalMessage}\"", style = MaterialTheme.typography.bodySmall, modifier = Modifier.padding(10.dp))
                        }
                    }
                }
            },
            confirmButton = {
                Button(
                    onClick = {
                        onClaimGift(gift, msgId)
                        giftToReveal = null
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = MutedGold),
                    modifier = Modifier.testTag("claim_god_gift_button")
                ) {
                    Text("Claim Gift")
                }
            },
            dismissButton = {
                TextButton(onClick = { giftToReveal = null }) { Text("Later") }
            }
        )
    }
}
