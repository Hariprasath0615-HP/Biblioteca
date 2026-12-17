package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.GridItemSpan
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Favorite
import androidx.compose.material.icons.filled.FavoriteBorder
import androidx.compose.material.icons.filled.Search
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.model.*
import com.example.ui.components.*

@Composable
fun CreatureAlbumScreen(
    ownedPets: List<OwnedPet>,
    favourites: Set<Int>,
    onToggleFavourite: (Int) -> Unit
) {
    var query by remember { mutableStateOf("") }
    var selectedCategory by remember { mutableStateOf<CreatureCategory?>(null) }
    var selectedRarity by remember { mutableStateOf<PetRarity?>(null) }
    var showOnlyOwned by remember { mutableStateOf(false) }
    var limit by remember { mutableIntStateOf(60) }
    var detailSpecies by remember { mutableStateOf<CreatureSpecies?>(null) }

    val discoveredIds = remember(ownedPets) { ownedPets.map { it.creatureId.toInt() }.toSet() + setOf(1, 2, 3, 4, 5, 6) }
    val activeCreatureIds = remember(ownedPets) { ownedPets.filter { it.activeCompanion }.map { it.creatureId.toInt() }.toSet() }
    val completionPct = ((discoveredIds.size * 100f) / CreatureCatalog.TOTAL_CREATURES).coerceIn(0f, 100f)

    val visibleCreatures = remember(query, selectedCategory, selectedRarity, limit, showOnlyOwned, discoveredIds) {
        val base = CreatureCatalog.search(query = query, category = selectedCategory, rarity = selectedRarity, limit = limit)
        if (showOnlyOwned) base.filter { it.id in discoveredIds } else base
    }

    LazyVerticalGrid(
        columns = GridCells.Adaptive(minSize = 150.dp),
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(16.dp),
        horizontalArrangement = Arrangement.spacedBy(12.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        item(span = { GridItemSpan(maxLineSpan) }) {
            RpgCard(modifier = Modifier.fillMaxWidth()) {
                Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                    Column {
                        Text("Monster Album (${CreatureCatalog.TOTAL_CREATURES} Species)", style = MaterialTheme.typography.titleLarge)
                        Text(
                            "Discovered ${discoveredIds.size} / ${CreatureCatalog.TOTAL_CREATURES} (${"%.1f".format(completionPct)}%)",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.primary
                        )
                    }
                    FilterChip(
                        selected = showOnlyOwned,
                        onClick = { showOnlyOwned = !showOnlyOwned },
                        label = { Text("Discovered") }
                    )
                }
                Spacer(Modifier.height(10.dp))
                OutlinedTextField(
                    value = query,
                    onValueChange = { query = it; limit = 60 },
                    placeholder = { Text("Search name, ID, or category...") },
                    leadingIcon = { Icon(Icons.Filled.Search, contentDescription = null) },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
                Spacer(Modifier.height(8.dp))
                LazyRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    item {
                        FilterChip(selected = selectedRarity == null, onClick = { selectedRarity = null }, label = { Text("All Rarities") })
                    }
                    items(PetRarity.entries) { r ->
                        FilterChip(selected = selectedRarity == r, onClick = { selectedRarity = r }, label = { Text(r.label) })
                    }
                }
                Spacer(Modifier.height(4.dp))
                LazyRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    item {
                        FilterChip(selected = selectedCategory == null, onClick = { selectedCategory = null }, label = { Text("All Types") })
                    }
                    items(CreatureCategory.entries) { c ->
                        FilterChip(selected = selectedCategory == c, onClick = { selectedCategory = c }, label = { Text(c.label) })
                    }
                }
            }
        }

        items(visibleCreatures, key = { it.id }) { species ->
            val isDiscovered = species.id in discoveredIds
            val isFav = species.id in favourites
            val isActive = species.id in activeCreatureIds
            Surface(
                modifier = Modifier.fillMaxWidth().clickable { detailSpecies = species },
                shape = RoundedCornerShape(18.dp),
                color = MaterialTheme.colorScheme.surface,
                border = BorderStroke(1.5.dp, species.rarity.color.copy(alpha = if (isDiscovered) 0.75f else 0.25f)),
                tonalElevation = 2.dp
            ) {
                Column(Modifier.padding(10.dp), horizontalAlignment = Alignment.CenterHorizontally) {
                    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                        Text("#${species.id}", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                        IconButton(onClick = { onToggleFavourite(species.id) }) {
                            Icon(
                                if (isFav) Icons.Filled.Favorite else Icons.Filled.FavoriteBorder,
                                contentDescription = "Favourite creature",
                                tint = if (isFav) species.rarity.color else MaterialTheme.colorScheme.outline,
                                modifier = Modifier.size(18.dp)
                            )
                        }
                    }
                    MonsterIllustration(
                        species = species,
                        stage = PetStage.BABY,
                        isSilhouette = !isDiscovered,
                        modifier = Modifier.size(86.dp)
                    )
                    Spacer(Modifier.height(6.dp))
                    Text(
                        if (isDiscovered) species.name else "??? (${species.category.label})",
                        style = MaterialTheme.typography.titleSmall,
                        fontWeight = FontWeight.Bold,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    Spacer(Modifier.height(4.dp))
                    RarityBadge(species.rarity)
                    if (isActive) {
                        Text("Active Pet", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.primary)
                    }
                }
            }
        }

        if (visibleCreatures.size >= limit && limit < CreatureCatalog.TOTAL_CREATURES) {
            item(span = { GridItemSpan(maxLineSpan) }) {
                RpgButton(
                    text = "Load More Creatures (${visibleCreatures.size} / ${CreatureCatalog.TOTAL_CREATURES})",
                    onClick = { limit = (limit + 60).coerceAtMost(CreatureCatalog.TOTAL_CREATURES) },
                    modifier = Modifier.fillMaxWidth()
                )
            }
        }
    }

    detailSpecies?.let { sp ->
        var previewStage by remember(sp.id) { mutableStateOf(PetStage.BABY) }
        AlertDialog(
            onDismissRequest = { detailSpecies = null },
            title = {
                Column {
                    Text("#${sp.id} • ${sp.stageDisplayName(previewStage)}")
                    RarityBadge(sp.rarity)
                }
            },
            text = {
                Column(horizontalAlignment = Alignment.CenterHorizontally, modifier = Modifier.fillMaxWidth()) {
                    MonsterIllustration(
                        species = sp,
                        stage = previewStage,
                        stars = if (previewStage == PetStage.ADULT) 5 else if (previewStage == PetStage.TEEN) 3 else 1,
                        modifier = Modifier.size(136.dp)
                    )
                    Spacer(Modifier.height(8.dp))
                    Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        PetStage.entries.forEach { st ->
                            FilterChip(selected = previewStage == st, onClick = { previewStage = st }, label = { Text(st.label) })
                        }
                    }
                    Spacer(Modifier.height(8.dp))
                    Text(sp.description, style = MaterialTheme.typography.bodySmall)
                    Spacer(Modifier.height(8.dp))
                    Text(
                        "Category: ${sp.category.label}\nAbility: ${sp.signatureAbility}\nBase Power: ${sp.basePower + previewStage.ordinal * 8} • Base Defence: ${sp.baseDefence + previewStage.ordinal * 6}",
                        style = MaterialTheme.typography.labelMedium
                    )
                }
            },
            confirmButton = {
                TextButton(onClick = { detailSpecies = null }) { Text("Close") }
            }
        )
    }
}
