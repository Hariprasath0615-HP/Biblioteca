package com.example.model

import androidx.compose.ui.graphics.Color
import com.example.ui.theme.*

enum class UserRole(val label: String) {
    STUDENT("Student"),
    STAFF("Staff"),
    LIBRARIAN("Librarian"),
    ADMIN("Administrator");

    companion object {
        fun fromRaw(raw: String?): UserRole =
            entries.firstOrNull { it.name == raw } ?: STUDENT
    }
}

enum class ApprovalStatus(val label: String) {
    PENDING("Pending Verification"),
    APPROVED("Approved"),
    REJECTED("Rejected");

    companion object {
        fun fromRaw(raw: String?): ApprovalStatus =
            entries.firstOrNull { it.name == raw } ?: PENDING
    }
}

enum class PetRarity(val label: String, val color: Color, val powerMultiplier: Double) {
    COMMON("Common", RarityCommon, 1.0),
    UNCOMMON("Uncommon", RarityUncommon, 1.25),
    RARE("Rare", RarityRare, 1.55),
    EPIC("Epic", RarityEpic, 1.95),
    LEGENDARY("Legendary", RarityLegendary, 2.5);

    companion object {
        fun fromRaw(raw: String?): PetRarity =
            entries.firstOrNull { it.name == raw } ?: COMMON
    }
}

enum class PetStage(val label: String, val minStars: Int, val maxStars: Int) {
    BABY("Baby", 1, 1),
    TEEN("Teen", 2, 3),
    ADULT("Adult", 4, 5);

    companion object {
        fun fromRaw(raw: String?): PetStage =
            entries.firstOrNull { it.name == raw } ?: BABY
    }
}

enum class PetCondition(val label: String, val color: Color) {
    ACTIVE("Active", ConditionActive),
    TIRED("Tired", ConditionTired),
    DEATH_BED("Death Bed", ConditionDeathBed),
    ZOMBIE("Zombie", ConditionZombie);

    companion object {
        fun fromHp(hp: Int): PetCondition = when {
            hp >= 75 -> ACTIVE
            hp >= 50 -> TIRED
            hp >= 1 -> DEATH_BED
            else -> ZOMBIE
        }
    }
}

enum class CreatureCategory(val label: String) {
    MYTHICAL("Mythical Monsters"),
    DRAGONS("Dragons"),
    CATS_DOGS("Magical Cats & Dogs"),
    BIRDS("Birds"),
    FOXES_RABBITS("Foxes & Rabbits"),
    FOREST("Forest Creatures"),
    AQUATIC("Aquatic Creatures"),
    FAIRIES("Fairies"),
    GHOSTS("Ghosts"),
    FRIENDLY_UNDEAD("Friendly Undead"),
    ELEMENTAL("Elemental Creatures"),
    HYBRID("Hybrid Creatures");

    companion object {
        fun fromRaw(raw: String?): CreatureCategory =
            entries.firstOrNull { it.name == raw } ?: MYTHICAL
    }
}

enum class GemType(val label: String, val color: Color, val rarity: PetRarity, val description: String) {
    RUBY("Ruby", GemRuby, PetRarity.UNCOMMON, "Ember-warm gem forged in Embercrest braziers."),
    SAPPHIRE("Sapphire", GemSapphire, PetRarity.UNCOMMON, "Tidal sky-stone prized by Aetherwing scholars."),
    EMERALD("Emerald", GemEmerald, PetRarity.RARE, "Verdant crystal pulsing with Thornvale vitality."),
    AMETHYST("Amethyst", GemAmethyst, PetRarity.RARE, "Twilight crystal channeling arcane pet affinity."),
    TOPAZ("Topaz", GemTopaz, PetRarity.EPIC, "Sun-spun Goldenshade prism of luck and focus."),
    DIAMOND("Diamond", GemDiamond, PetRarity.EPIC, "Prismatic library starlight hardened into crystal."),
    OBSIDIAN("Obsidian", GemObsidian, PetRarity.LEGENDARY, "Ancient shadow-glass mined from deep dungeon rifts.");

    companion object {
        fun fromRaw(raw: String?): GemType? =
            entries.firstOrNull { it.name == raw }
    }
}

enum class MessengerAnimal(val label: String, val roleDesc: String) {
    MAGICAL_CAT("Magical Cat", "General Announcements"),
    CROW("Messenger Crow", "Book Availability & Pickup"),
    OWL("Wise Owl", "Due-Date Reminders"),
    FOX("Starlight Fox", "House Competitions"),
    RABBIT("Moon Rabbit", "Daily Rewards"),
    BABY_DRAGON("Baby Dragon", "Achievements"),
    SPIRIT("Wisp Spirit", "Overdue Alerts");

    companion object {
        fun fromRaw(raw: String?): MessengerAnimal =
            entries.firstOrNull { it.name == raw } ?: MAGICAL_CAT
    }
}

enum class MessageCategory(val label: String, val defaultAnimal: MessengerAnimal) {
    APP_UPDATE("Application Updates", MessengerAnimal.MAGICAL_CAT),
    LIBRARY_ANNOUNCEMENT("Library Announcements", MessengerAnimal.CROW),
    LIBRARIAN_MESSAGE("Librarian Messages", MessengerAnimal.OWL),
    ADMIN_ANNOUNCEMENT("Administrator Announcements", MessengerAnimal.MAGICAL_CAT),
    PERSONAL("Personal Messages", MessengerAnimal.OWL),
    REWARD("Reward Notifications", MessengerAnimal.RABBIT),
    GOD_GIFT("Special Gift Messages", MessengerAnimal.BABY_DRAGON),
    HOUSE_ANNOUNCEMENT("House Announcements", MessengerAnimal.FOX),
    COMPETITION_RESULT("Competition Results", MessengerAnimal.FOX),
    DUNGEON_EVENT("Dungeon & Event Updates", MessengerAnimal.BABY_DRAGON);

    companion object {
        fun fromRaw(raw: String?): MessageCategory =
            entries.firstOrNull { it.name == raw } ?: PERSONAL
    }
}

enum class BorrowStatus(val label: String) {
    REQUESTED("Requested"),
    APPROVED("Approved (Reserved)"),
    ISSUED("Issued (Active)"),
    RETURNED("Returned"),
    REJECTED("Rejected"),
    EXPIRED("Cancelled / Expired");

    companion object {
        fun fromRaw(raw: String?): BorrowStatus =
            entries.firstOrNull { it.name == raw } ?: REQUESTED
    }
}

enum class DungeonRealm(
    val title: String,
    val subtitle: String,
    val recommendedPower: Int,
    val bgTop: Color,
    val bgBottom: Color,
    val accent: Color
) {
    ENCHANTED_FOREST("Enchanted Forest", "Whispering moss glades", 20, Color(0xFF2D5A47), Color(0xFF1A3429), Color(0xFF7BE0A8)),
    CRYSTAL_CAVERNS("Crystal Caverns", "Prism echo tunnels", 35, Color(0xFF28466E), Color(0xFF182742), Color(0xFF7DD3FC)),
    SHADOW_CASTLE("Shadow Castle", "Velvet battlements", 50, Color(0xFF3E2D5A), Color(0xFF211733), Color(0xFFC084FC)),
    DRAGONS_LAIR("Dragon's Lair", "Ember caldera spire", 70, Color(0xFF6B2D2D), Color(0xFF361519), Color(0xFFFCA5A5)),
    FORGOTTEN_LIBRARY("Forgotten Library", "Floating forbidden aisles", 45, Color(0xFF4D3E6B), Color(0xFF261D3B), Color(0xFFFDE68A)),
    ANCIENT_RUINS("Ancient Ruins", "Sunstone colossus courtyard", 60, Color(0xFF5E4C31), Color(0xFF2E2417), Color(0xFFFCD34D)),
    FROZEN_ABYSS("Frozen Abyss", "Glacial starlight trench", 80, Color(0xFF1F4D66), Color(0xFF0F2638), Color(0xFFA5F3FC)),
    MYSTIC_TOWER("Mystic Tower", "Astral apex sanctum", 95, Color(0xFF312E81), Color(0xFF161342), Color(0xFFE879F9));

    companion object {
        fun fromRaw(raw: String?): DungeonRealm =
            entries.firstOrNull { it.name == raw } ?: ENCHANTED_FOREST
    }
}

enum class MonsterType(val label: String, val baseHp: Int, val baseAtk: Int, val baseDef: Int) {
    SHADOW_GOBLIN("Shadow Goblin", 120, 14, 8),
    CRYSTAL_GOLEM("Crystal Golem", 180, 18, 16),
    FOREST_TROLL("Forest Troll", 210, 20, 14),
    CURSED_SPIRIT("Cursed Spirit", 165, 24, 12),
    ICE_BEAST("Ice Beast", 240, 26, 18),
    FIRE_DRAKE("Fire Drake", 280, 30, 20),
    DUNGEON_GUARDIAN("Dungeon Guardian", 340, 34, 26),
    ANCIENT_SHADOW_DRAGON("Ancient Shadow Dragon", 460, 42, 30);

    companion object {
        fun fromRaw(raw: String?): MonsterType =
            entries.firstOrNull { it.name == raw } ?: SHADOW_GOBLIN
    }
}

enum class GiftType(val label: String) {
    PET("Magical Pet"),
    CURRENCY("Coins"),
    GEM("Gems"),
    CONSUMABLE("Consumable / Potion"),
    TREASURE("Treasure / Collectible"),
    BUNDLE("Custom Bundle");

    companion object {
        fun fromRaw(raw: String?): GiftType =
            entries.firstOrNull { it.name == raw } ?: CURRENCY
    }
}
