package com.example.ui.components

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.AutoAwesome
import androidx.compose.material.icons.filled.MonetizationOn
import androidx.compose.material.icons.filled.Star
import androidx.compose.material.icons.outlined.StarOutline
import androidx.compose.material3.*
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.model.*
import com.example.ui.theme.*

@Composable
fun RpgCard(
    modifier: Modifier = Modifier,
    borderColor: Color = MaterialTheme.colorScheme.outline.copy(alpha = 0.55f),
    containerColor: Color = MaterialTheme.colorScheme.surface,
    content: @Composable ColumnScope.() -> Unit
) {
    Surface(
        modifier = modifier,
        shape = RoundedCornerShape(22.dp),
        color = containerColor,
        tonalElevation = 3.dp,
        shadowElevation = 2.dp,
        border = BorderStroke(1.5.dp, borderColor)
    ) {
        Column(modifier = Modifier.padding(16.dp), content = content)
    }
}

@Composable
fun RpgButton(
    text: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    icon: ImageVector? = null,
    enabled: Boolean = true,
    containerColor: Color = MaterialTheme.colorScheme.primary,
    testTag: String = ""
) {
    Button(
        onClick = onClick,
        enabled = enabled,
        modifier = modifier
            .heightIn(min = 48.dp)
            .let { if (testTag.isNotEmpty()) it.testTag(testTag) else it },
        shape = RoundedCornerShape(16.dp),
        colors = ButtonDefaults.buttonColors(containerColor = containerColor),
        contentPadding = PaddingValues(horizontal = 16.dp, vertical = 12.dp)
    ) {
        if (icon != null) {
            Icon(icon, contentDescription = null, modifier = Modifier.size(18.dp))
            Spacer(Modifier.width(8.dp))
        }
        Text(text, style = MaterialTheme.typography.labelLarge, maxLines = 1, overflow = TextOverflow.Ellipsis)
    }
}

@Composable
fun RarityBadge(rarity: PetRarity, modifier: Modifier = Modifier) {
    Surface(
        modifier = modifier,
        shape = RoundedCornerShape(50),
        color = rarity.color.copy(alpha = 0.16f),
        border = BorderStroke(1.dp, rarity.color.copy(alpha = 0.7f))
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(4.dp)
        ) {
            if (rarity == PetRarity.LEGENDARY || rarity == PetRarity.EPIC) {
                Icon(Icons.Filled.AutoAwesome, contentDescription = null, tint = rarity.color, modifier = Modifier.size(12.dp))
            }
            Text(
                text = rarity.label,
                style = MaterialTheme.typography.labelSmall,
                color = rarity.color,
                fontWeight = FontWeight.Bold
            )
        }
    }
}

@Composable
fun StarRatingRow(stars: Int, maxStars: Int = 5, modifier: Modifier = Modifier) {
    Row(modifier = modifier, horizontalArrangement = Arrangement.spacedBy(2.dp), verticalAlignment = Alignment.CenterVertically) {
        for (i in 1..maxStars) {
            Icon(
                imageVector = if (i <= stars) Icons.Filled.Star else Icons.Outlined.StarOutline,
                contentDescription = if (i <= stars) "Earned star" else "Empty star",
                tint = if (i <= stars) MutedGold else MaterialTheme.colorScheme.outline,
                modifier = Modifier.size(16.dp)
            )
        }
    }
}

@Composable
fun StatMeterBar(
    label: String,
    value: Int,
    maxValue: Int,
    barColor: Color,
    modifier: Modifier = Modifier
) {
    val ratio = (value.toFloat() / maxValue.coerceAtLeast(1)).coerceIn(0f, 1f)
    Column(modifier = modifier.fillMaxWidth()) {
        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
            Text(label, style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
            Text("$value / $maxValue", style = MaterialTheme.typography.labelMedium, fontWeight = FontWeight.Bold)
        }
        Spacer(Modifier.height(4.dp))
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .height(10.dp)
                .clip(RoundedCornerShape(50))
                .background(MaterialTheme.colorScheme.surfaceVariant)
        ) {
            Box(
                modifier = Modifier
                    .fillMaxWidth(ratio)
                    .fillMaxHeight()
                    .clip(RoundedCornerShape(50))
                    .background(Brush.horizontalGradient(listOf(barColor.copy(alpha = 0.8f), barColor)))
            )
        }
    }
}

@Composable
fun CurrencyStrip(user: UserAccount, modifier: Modifier = Modifier) {
    val totalGems = user.gems.values.sum()
    Row(modifier = modifier, horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.CenterVertically) {
        Surface(
            shape = RoundedCornerShape(50),
            color = SoftGoldBg.copy(alpha = 0.85f),
            border = BorderStroke(1.dp, MutedGold)
        ) {
            Row(Modifier.padding(horizontal = 10.dp, vertical = 5.dp), verticalAlignment = Alignment.CenterVertically) {
                Icon(Icons.Filled.MonetizationOn, contentDescription = "Gold coins", tint = MutedGold, modifier = Modifier.size(16.dp))
                Spacer(Modifier.width(4.dp))
                Text("${user.goldCoins}", style = MaterialTheme.typography.labelMedium, color = Color(0xFF4F380E))
            }
        }
        Surface(
            shape = RoundedCornerShape(50),
            color = PowderBlue.copy(alpha = 0.7f),
            border = BorderStroke(1.dp, ArcaneBlue.copy(alpha = 0.5f))
        ) {
            Row(Modifier.padding(horizontal = 10.dp, vertical = 5.dp), verticalAlignment = Alignment.CenterVertically) {
                Box(Modifier.size(10.dp).clip(CircleShape).background(Color(0xFF9CA3AF)).border(1.dp, Color(0xFF4B5563), CircleShape))
                Spacer(Modifier.width(5.dp))
                Text("${user.silverCoins}", style = MaterialTheme.typography.labelMedium, color = Color(0xFF1E3A5F))
            }
        }
        Surface(
            shape = RoundedCornerShape(50),
            color = LavenderMist,
            border = BorderStroke(1.dp, RoyalLavender.copy(alpha = 0.5f))
        ) {
            Row(Modifier.padding(horizontal = 10.dp, vertical = 5.dp), verticalAlignment = Alignment.CenterVertically) {
                Icon(Icons.Filled.AutoAwesome, contentDescription = "Gems", tint = RoyalLavender, modifier = Modifier.size(14.dp))
                Spacer(Modifier.width(4.dp))
                Text("$totalGems Gems", style = MaterialTheme.typography.labelMedium, color = Color(0xFF2B1C54))
            }
        }
    }
}

fun houseColor(houseId: String): Color = when (houseId.lowercase()) {
    "embercrest" -> HouseEmbercrest
    "thornvale" -> HouseThornvale
    "aetherwing" -> HouseAetherwing
    "goldenshade" -> HouseGoldenshade
    else -> RoyalLavender
}

@Composable
fun HouseCrestBadge(houseId: String, modifier: Modifier = Modifier) {
    val clr = houseColor(houseId)
    val label = houseId.ifBlank { "Unassigned" }.replaceFirstChar { it.uppercase() }
    Surface(
        modifier = modifier,
        shape = RoundedCornerShape(50),
        color = clr.copy(alpha = 0.16f),
        border = BorderStroke(1.2.dp, clr)
    ) {
        Text(
            text = label,
            style = MaterialTheme.typography.labelMedium,
            color = clr,
            fontWeight = FontWeight.Bold,
            modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp)
        )
    }
}

@Composable
fun EmptyStateRpg(
    animal: MessengerAnimal,
    title: String,
    subtitle: String,
    modifier: Modifier = Modifier
) {
    RpgCard(modifier = modifier.fillMaxWidth()) {
        Column(
            modifier = Modifier.fillMaxWidth().padding(vertical = 12.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            MessengerAnimalIllustration(animal = animal, sizeDp = 64.dp)
            Spacer(Modifier.height(10.dp))
            Text(title, style = MaterialTheme.typography.titleMedium)
            Spacer(Modifier.height(4.dp))
            Text(subtitle, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
        }
    }
}
