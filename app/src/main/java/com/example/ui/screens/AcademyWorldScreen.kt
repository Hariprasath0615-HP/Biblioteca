package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.MenuBook
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalClipboardManager
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.model.*
import com.example.ui.components.*
import com.example.ui.theme.*

enum class AppDestination(val label: String, val icon: ImageVector) {
    WORLD("Academy", Icons.Filled.Castle),
    LIBRARY("Library", Icons.AutoMirrored.Filled.MenuBook),
    SANCTUARY("Sanctuary", Icons.Filled.Pets),
    ALBUM("Album", Icons.Filled.CollectionsBookmark),
    MARKET("Market", Icons.Filled.Storefront),
    ARENA("Arena", Icons.Filled.SportsKabaddi),
    DUNGEONS("Dungeons", Icons.Filled.Explore),
    HOUSES("Houses", Icons.Filled.Shield),
    CALENDAR("Calendar", Icons.Filled.CalendarMonth),
    MESSAGES("Messages", Icons.Filled.MarkunreadMailbox),
    STAFF_DESK("Staff Desk", Icons.Filled.AdminPanelSettings)
}

@Composable
fun AcademyWorldScreen(
    user: UserAccount,
    activePet: OwnedPet?,
    houses: List<House>,
    myBorrows: List<BorrowRecord>,
    unreadCount: Int,
    pendingGiftCount: Int,
    config: AppConfig,
    isVerifiedGod: Boolean,
    darkTheme: Boolean,
    reducedMotion: Boolean,
    onToggleTheme: () -> Unit,
    onToggleReducedMotion: () -> Unit,
    onNavigate: (AppDestination) -> Unit,
    onClaimDailyReward: () -> Unit,
    onOpenSecretGodRealm: () -> Unit,
    onSignOut: () -> Unit
) {
    val clipboard = LocalClipboardManager.current
    var copiedUid by remember { mutableStateOf(false) }
    val houseRank = houses.indexOfFirst { it.id == user.houseId }.let { if (it >= 0) "#${it + 1}" else "-" }
    val activeBorrowed = myBorrows.count { it.status == BorrowStatus.ISSUED.name }
    val canClaimDaily = user.lastDailyClaimDay != java.text.SimpleDateFormat("yyyy-MM-dd", java.util.Locale.US).format(java.util.Date())

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        // Top RPG Scholar Banner + Currency
        item {
            RpgCard(
                containerColor = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.55f),
                borderColor = MaterialTheme.colorScheme.primary.copy(alpha = 0.4f)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text(user.displayName, style = MaterialTheme.typography.headlineSmall, maxLines = 1, overflow = TextOverflow.Ellipsis)
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Text("UID: ${user.appUid}", style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.primary)
                            IconButton(
                                onClick = {
                                    clipboard.setText(AnnotatedString(user.appUid))
                                    copiedUid = true
                                },
                                modifier = Modifier.testTag("copy_uid_button")
                            ) {
                                Icon(Icons.Filled.ContentCopy, contentDescription = "Copy UID", modifier = Modifier.size(16.dp))
                            }
                            if (copiedUid) {
                                Text("Copied!", style = MaterialTheme.typography.labelSmall, color = ForestSage)
                            }
                        }
                        Row(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalAlignment = Alignment.CenterVertically) {
                            HouseCrestBadge(user.houseId)
                            Text("Rank $houseRank • ${user.roleEnum().label}", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                        }
                    }

                    Column(horizontalAlignment = Alignment.End) {
                        Row {
                            IconButton(onClick = onToggleTheme) {
                                Icon(
                                    if (darkTheme) Icons.Filled.LightMode else Icons.Filled.DarkMode,
                                    contentDescription = "Toggle Light or Dark theme",
                                    modifier = Modifier.size(20.dp)
                                )
                            }
                            IconButton(onClick = onToggleReducedMotion) {
                                Icon(
                                    Icons.Filled.AccessibilityNew,
                                    contentDescription = if (reducedMotion) "Reduced motion on" else "Reduced motion off",
                                    tint = if (reducedMotion) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant,
                                    modifier = Modifier.size(20.dp)
                                )
                            }
                            IconButton(onClick = onSignOut) {
                                Icon(Icons.Filled.Logout, contentDescription = "Sign out", modifier = Modifier.size(20.dp))
                            }
                        }
                    }
                }
                Spacer(Modifier.height(10.dp))
                CurrencyStrip(user = user)
            }
        }

        // Interactive 2D Magical Academy World Map
        item {
            RpgCard(modifier = Modifier.fillMaxWidth()) {
                Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                    Text("Magical Academy World", style = MaterialTheme.typography.titleLarge)
                    Text("Tap a realm", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.primary)
                }
                Spacer(Modifier.height(10.dp))
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(210.dp)
                        .clip(RoundedCornerShape(18.dp))
                ) {
                    Image(
                        painter = painterResource(R.drawable.img_academy_world),
                        contentDescription = "Interactive 2D Bibliotica World Map",
                        contentScale = ContentScale.Crop,
                        modifier = Modifier.fillMaxSize()
                    )
                    Box(
                        modifier = Modifier
                            .fillMaxSize()
                            .background(Color.Black.copy(alpha = 0.14f))
                    )
                    // Interactive Destination Pins layered over map
                    MapPinChip("Library", Icons.AutoMirrored.Filled.MenuBook, Modifier.align(Alignment.TopCenter).padding(top = 14.dp)) { onNavigate(AppDestination.LIBRARY) }
                    MapPinChip("Sanctuary", Icons.Filled.Pets, Modifier.align(Alignment.TopEnd).padding(top = 24.dp, end = 12.dp)) { onNavigate(AppDestination.SANCTUARY) }
                    MapPinChip("Market", Icons.Filled.Storefront, Modifier.align(Alignment.BottomCenter).padding(bottom = 12.dp)) { onNavigate(AppDestination.MARKET) }
                    MapPinChip("Arena", Icons.Filled.SportsKabaddi, Modifier.align(Alignment.CenterEnd).padding(end = 12.dp)) { onNavigate(AppDestination.ARENA) }
                    MapPinChip("Dungeon", Icons.Filled.Explore, Modifier.align(Alignment.BottomStart).padding(bottom = 16.dp, start = 12.dp)) { onNavigate(AppDestination.DUNGEONS) }
                    MapPinChip("Messages", Icons.Filled.MarkunreadMailbox, Modifier.align(Alignment.TopStart).padding(top = 18.dp, start = 12.dp), badge = unreadCount + pendingGiftCount) { onNavigate(AppDestination.MESSAGES) }
                }
            }
        }

        // Active Pet + Daily Blessing Row
        item {
            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                RpgCard(
                    modifier = Modifier.weight(1.15f).clickable { onNavigate(AppDestination.SANCTUARY) }
                ) {
                    Text("Active Companion", style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.primary)
                    Spacer(Modifier.height(6.dp))
                    if (activePet != null) {
                        val species = CreatureCatalog.getById(activePet.creatureId.toInt())
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            MonsterIllustration(
                                species = species,
                                stage = activePet.stageEnum(),
                                stars = activePet.stars.toInt(),
                                condition = activePet.conditionEnum(),
                                modifier = Modifier.size(64.dp)
                            )
                            Spacer(Modifier.width(8.dp))
                            Column {
                                Text(activePet.nickname, style = MaterialTheme.typography.titleSmall, maxLines = 1, overflow = TextOverflow.Ellipsis)
                                StarRatingRow(activePet.stars.toInt())
                                Text("${activePet.stageEnum().label} • HP ${activePet.hp}/100", style = MaterialTheme.typography.labelSmall, color = activePet.conditionEnum().color)
                            }
                        }
                    } else {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            MagicalEggIllustration(progressFraction = (user.eggTapCount / 140f).coerceIn(0f, 1f), wobble = true, modifier = Modifier.size(58.dp))
                            Spacer(Modifier.width(8.dp))
                            Column {
                                Text("Monster Egg", style = MaterialTheme.typography.titleSmall)
                                Text("Tap to hatch in Sanctuary", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                            }
                        }
                    }
                }

                RpgCard(modifier = Modifier.weight(0.85f)) {
                    Text("Daily Blessing", style = MaterialTheme.typography.labelMedium, color = RoseQuartz)
                    Spacer(Modifier.height(6.dp))
                    Text("Streak: ${user.dailyStreak} days", style = MaterialTheme.typography.titleSmall)
                    Spacer(Modifier.height(8.dp))
                    RpgButton(
                        text = if (canClaimDaily) "Claim" else "Claimed",
                        enabled = canClaimDaily,
                        onClick = onClaimDailyReward,
                        modifier = Modifier.fillMaxWidth(),
                        testTag = "claim_daily_reward_button"
                    )
                }
            }
        }

        // Library Quota & Milestone Summary
        item {
            RpgCard(modifier = Modifier.fillMaxWidth().clickable { onNavigate(AppDestination.LIBRARY) }) {
                Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                    Column {
                        Text("Grand Library Status", style = MaterialTheme.typography.titleMedium)
                        Text(
                            "$activeBorrowed / ${config.maxActiveBorrows} active books • ${user.completedBorrowCycles % 3} / 3 toward next reward",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                    if (user.fineDueInr > 0L) {
                        Surface(color = ConditionDeathBed.copy(alpha = 0.15f), shape = RoundedCornerShape(12.dp)) {
                            Text("Fine ₹${user.fineDueInr}", color = ConditionDeathBed, style = MaterialTheme.typography.labelMedium, modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp))
                        }
                    } else {
                        Icon(Icons.AutoMirrored.Filled.MenuBook, contentDescription = null, tint = MaterialTheme.colorScheme.primary)
                    }
                }
            }
        }

        // All 9 Academy Locations Quick-Access Grid
        item {
            Text("Quick Destinations", style = MaterialTheme.typography.titleMedium)
            Spacer(Modifier.height(8.dp))
            val destinations = listOf(
                Triple(AppDestination.LIBRARY, "Books & Fines", PowderBlue),
                Triple(AppDestination.SANCTUARY, "Pets & Egg", SageGreen),
                Triple(AppDestination.ALBUM, "1,050+ Album", LavenderMist),
                Triple(AppDestination.MARKET, "Store & Vault", SoftGoldBg),
                Triple(AppDestination.ARENA, "Pet Sparring", BlushPink),
                Triple(AppDestination.DUNGEONS, "Co-op Raids", LavenderMist),
                Triple(AppDestination.HOUSES, "House Hall", SageGreen),
                Triple(AppDestination.CALENDAR, "Observatory", PowderBlue),
                Triple(AppDestination.MESSAGES, "Inbox (${unreadCount + pendingGiftCount})", BlushPink)
            )
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                destinations.chunked(3).forEach { rowItems ->
                    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                        rowItems.forEach { (dest, sub, tint) ->
                            Surface(
                                modifier = Modifier
                                    .weight(1f)
                                    .heightIn(min = 84.dp)
                                    .clickable { onNavigate(dest) }
                                    .testTag("dest_${dest.name.lowercase()}"),
                                shape = RoundedCornerShape(18.dp),
                                color = tint.copy(alpha = 0.45f),
                                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.5f))
                            ) {
                                Column(
                                    modifier = Modifier.padding(10.dp),
                                    horizontalAlignment = Alignment.CenterHorizontally,
                                    verticalArrangement = Arrangement.Center
                                ) {
                                    Icon(dest.icon, contentDescription = dest.label, tint = MaterialTheme.colorScheme.onSurface, modifier = Modifier.size(22.dp))
                                    Spacer(Modifier.height(4.dp))
                                    Text(dest.label, style = MaterialTheme.typography.labelMedium, maxLines = 1, overflow = TextOverflow.Ellipsis)
                                    Text(sub, style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant, maxLines = 1, overflow = TextOverflow.Ellipsis)
                                }
                            }
                        }
                    }
                }
            }
        }

        // Librarian / Admin Desk Entry (Visible only to Librarian, Admin, or verified owner)
        if (user.roleEnum() == UserRole.LIBRARIAN || user.roleEnum() == UserRole.ADMIN || isVerifiedGod) {
            item {
                RpgCard(
                    modifier = Modifier.fillMaxWidth().clickable { onNavigate(AppDestination.STAFF_DESK) },
                    containerColor = MaterialTheme.colorScheme.secondaryContainer.copy(alpha = 0.5f)
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(Icons.Filled.AdminPanelSettings, contentDescription = null, tint = MaterialTheme.colorScheme.secondary)
                        Spacer(Modifier.width(12.dp))
                        Column(Modifier.weight(1f)) {
                            Text("Librarian & Admin Council Desk", style = MaterialTheme.typography.titleMedium)
                            Text("Verify registrations, issue/return books, manage houses, store & analytics.", style = MaterialTheme.typography.bodySmall)
                        }
                        Icon(Icons.Filled.ChevronRight, contentDescription = null)
                    }
                }
            }
        }

        // Completely Private Secret God Entry — ONLY rendered when server-verified God session is active
        if (isVerifiedGod) {
            item {
                RpgCard(
                    modifier = Modifier.fillMaxWidth().clickable { onOpenSecretGodRealm() }.testTag("secret_god_entry"),
                    borderColor = MutedGold,
                    containerColor = Color(0xFF282044)
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(Icons.Filled.AutoAwesome, contentDescription = "Celestial Sanctuary", tint = MutedGold)
                        Spacer(Modifier.width(12.dp))
                        Column(Modifier.weight(1f)) {
                            Text("Celestial Sanctuary", style = MaterialTheme.typography.titleMedium, color = MutedGold)
                            Text("Private UID Gift Studio & Global Academy Controls", style = MaterialTheme.typography.bodySmall, color = Color.White.copy(alpha = 0.8f))
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun MapPinChip(
    title: String,
    icon: ImageVector,
    modifier: Modifier = Modifier,
    badge: Int = 0,
    onClick: () -> Unit
) {
    Surface(
        modifier = modifier
            .defaultMinSize(minWidth = 48.dp, minHeight = 48.dp)
            .clickable(onClick = onClick),
        shape = RoundedCornerShape(50),
        color = Color(0xEEFAF6FF),
        border = BorderStroke(1.5.dp, RoyalLavender),
        shadowElevation = 4.dp
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(4.dp)
        ) {
            Icon(icon, contentDescription = title, tint = RoyalLavender, modifier = Modifier.size(16.dp))
            Text(title, style = MaterialTheme.typography.labelSmall, color = Color(0xFF231D36), fontWeight = FontWeight.Bold)
            if (badge > 0) {
                Box(
                    modifier = Modifier.size(18.dp).clip(CircleShape).background(RoseQuartz),
                    contentAlignment = Alignment.Center
                ) {
                    Text("$badge", style = MaterialTheme.typography.labelSmall, color = Color.White)
                }
            }
        }
    }
}
