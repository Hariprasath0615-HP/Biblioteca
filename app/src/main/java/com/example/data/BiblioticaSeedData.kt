package com.example.data

import com.example.model.*

object BiblioticaSeedData {
    val defaultHouses = listOf(
        House(
            id = "embercrest",
            name = "Embercrest",
            motto = "Courage in Every Chapter",
            description = "Scholars of daring curiosity, firelight debates, and bold dungeon expeditions.",
            colorHex = "#D65A4F",
            emblem = "phoenix",
            totalPoints = 120L,
            weeklyPoints = 45L,
            monthlyPoints = 120L,
            memberCount = 0L
        ),
        House(
            id = "thornvale",
            name = "Thornvale",
            motto = "Wisdom Rooted Deep",
            description = "Keepers of botanical lore, gentle creature care, and steadfast library stewardship.",
            colorHex = "#3D8B5E",
            emblem = "stag",
            totalPoints = 115L,
            weeklyPoints = 40L,
            monthlyPoints = 115L,
            memberCount = 0L
        ),
        House(
            id = "aetherwing",
            name = "Aetherwing",
            motto = "Beyond the Horizon Spire",
            description = "Astral researchers, quick-witted duelists, and seekers of lost star-charts.",
            colorHex = "#4788C7",
            emblem = "owl",
            totalPoints = 118L,
            weeklyPoints = 42L,
            monthlyPoints = 118L,
            memberCount = 0L
        ),
        House(
            id = "goldenshade",
            name = "Goldenshade",
            motto = "Honor, Craft, and Light",
            description = "Artisans of gemcraft, diligent readers, and guardians of the Grand Vault.",
            colorHex = "#D6A134",
            emblem = "lion",
            totalPoints = 110L,
            weeklyPoints = 38L,
            monthlyPoints = 110L,
            memberCount = 0L
        )
    )

    val defaultBooks = listOf(
        Book(
            id = "book_arcane_botany",
            title = "Compendium of Luminescent Flora",
            author = "Prof. Elara Moss",
            isbn = "978-1-4028-9462-1",
            department = "Magical Botany",
            category = "Science & Alchemy",
            subject = "Herbology",
            publicationYear = 2024,
            language = "English",
            description = "An illustrated field manual covering glowing ferns, moon-lotus nectar, and soothing tonics for tired familiars.",
            coverColorHex = "#3E7D5B",
            shelf = "S-04",
            rack = "R-02",
            floor = "1st Floor",
            totalCopies = 5,
            availableCopies = 5
        ),
        Book(
            id = "book_starlight_algorithms",
            title = "Astral Data Structures & Runic Logic",
            author = "Archmage K. Turing",
            isbn = "978-1-4028-9463-8",
            department = "Computer Science",
            category = "Engineering",
            subject = "Algorithms",
            publicationYear = 2025,
            language = "English",
            description = "Bridges classic graph theory with enchanted labyrinth pathfinding and cooperative dungeon tactics.",
            coverColorHex = "#3A7CA5",
            shelf = "S-12",
            rack = "R-05",
            floor = "2nd Floor",
            totalCopies = 4,
            availableCopies = 4
        ),
        Book(
            id = "book_dragon_anatomy",
            title = "Three Stages of Companion Evolution",
            author = "Dr. Lyra Ember",
            isbn = "978-1-4028-9464-5",
            department = "Creature Studies",
            category = "Bestiary",
            subject = "Pet Evolution",
            publicationYear = 2023,
            language = "English",
            description = "Documents the Baby, Teen, and Adult transformations across 1,000+ academy creatures and star milestones.",
            coverColorHex = "#6B53A6",
            shelf = "S-01",
            rack = "R-01",
            floor = "1st Floor",
            totalCopies = 6,
            availableCopies = 6
        ),
        Book(
            id = "book_crystal_physics",
            title = "Prism Harmonics & Seven Gems",
            author = "Master Orion Vale",
            isbn = "978-1-4028-9465-2",
            department = "Physics & Gems",
            category = "Science & Alchemy",
            subject = "Crystallography",
            publicationYear = 2022,
            language = "English",
            description = "Explores the lattice properties of Ruby, Sapphire, Emerald, Amethyst, Topaz, Diamond, and Obsidian.",
            coverColorHex = "#C25B7E",
            shelf = "S-08",
            rack = "R-03",
            floor = "2nd Floor",
            totalCopies = 3,
            availableCopies = 3
        ),
        Book(
            id = "book_forgotten_chronicles",
            title = "Chronicles of the Forgotten Library",
            author = "Vespera Quill",
            isbn = "978-1-4028-9466-9",
            department = "Arcane Literature",
            category = "History & Lore",
            subject = "Academy History",
            publicationYear = 2021,
            language = "English",
            description = "Uncovers the founding of Embercrest, Thornvale, Aetherwing, and Goldenshade houses.",
            coverColorHex = "#D4A74A",
            shelf = "S-02",
            rack = "R-04",
            floor = "3rd Floor",
            totalCopies = 4,
            availableCopies = 4
        ),
        Book(
            id = "book_sparring_tactics",
            title = "Gentle Sparring & Arena Etiquette",
            author = "Coach Rowan Gale",
            isbn = "978-1-4028-9467-6",
            department = "Battle Arts",
            category = "Strategy",
            subject = "Arena Combat",
            publicationYear = 2024,
            language = "English",
            description = "Teaches non-lethal turn-based pet sparring strategies, defence timing, and sportsmanship.",
            coverColorHex = "#D65A4F",
            shelf = "S-15",
            rack = "R-01",
            floor = "1st Floor",
            totalCopies = 5,
            availableCopies = 5
        ),
        Book(
            id = "book_calculus_spellcraft",
            title = "Differential Equations for Potion Brewing",
            author = "Prof. H. Euler",
            isbn = "978-1-4028-9468-3",
            department = "Mathematics",
            category = "Mathematics",
            subject = "Calculus",
            publicationYear = 2023,
            language = "English",
            description = "Applies rate-of-change models to healing elixirs, energy restoration, and antidote stabilization.",
            coverColorHex = "#4788C7",
            shelf = "S-09",
            rack = "R-06",
            floor = "2nd Floor",
            totalCopies = 4,
            availableCopies = 4
        ),
        Book(
            id = "book_mythic_languages",
            title = "Lexicon of Owl & Crow Messengers",
            author = "Scribe Miriam Thorne",
            isbn = "978-1-4028-9469-0",
            department = "Arcane Literature",
            category = "Languages",
            subject = "Linguistics",
            publicationYear = 2020,
            language = "French",
            description = "Decodes the chirps, glyphs, and envelope seals used by Bibliotica's animal messengers.",
            coverColorHex = "#8B5CF6",
            shelf = "S-06",
            rack = "R-02",
            floor = "3rd Floor",
            totalCopies = 3,
            availableCopies = 3
        )
    )

    // Note: Store NEVER sells additional pets (per requirement 16 & 27.8)
    val defaultStoreItems = listOf(
        StoreItem(
            id = "food_normal",
            name = "Starberry Pet Biscuits",
            category = "Pet Food",
            description = "Crunchy baked treats that restore +10 Pet HP and +10 Energy.",
            rarity = PetRarity.COMMON.name,
            silverCost = 25,
            stock = 999,
            effectType = "HP_10",
            effectValue = 10
        ),
        StoreItem(
            id = "food_premium",
            name = "Golden Honey Feast",
            category = "Premium Pet Food",
            description = "Gourmet academy banquet that restores +20 Pet HP and +25 Energy.",
            rarity = PetRarity.UNCOMMON.name,
            goldCost = 10,
            silverCost = 80,
            stock = 500,
            effectType = "HP_20",
            effectValue = 20
        ),
        StoreItem(
            id = "potion_healing",
            name = "Rosewater Healing Potion",
            category = "Healing Potions",
            description = "Soothing pastel elixir restoring +30 Pet HP immediately.",
            rarity = PetRarity.UNCOMMON.name,
            silverCost = 60,
            gemType = GemType.RUBY.name,
            gemCost = 1,
            stock = 500,
            effectType = "HP_30",
            effectValue = 30
        ),
        StoreItem(
            id = "potion_energy",
            name = "Aether Dew Energy Potion",
            category = "Energy Potions",
            description = "Sparkling blue tonic refilling +40 Pet Energy for adventures.",
            rarity = PetRarity.UNCOMMON.name,
            silverCost = 50,
            gemType = GemType.SAPPHIRE.name,
            gemCost = 1,
            stock = 500,
            effectType = "ENERGY_40",
            effectValue = 40
        ),
        StoreItem(
            id = "potion_growth",
            name = "Moonblossom Growth Potion",
            category = "Growth Potions",
            description = "Grants +60 Pet XP toward Baby -> Teen -> Adult evolution.",
            rarity = PetRarity.RARE.name,
            goldCost = 25,
            gemType = GemType.EMERALD.name,
            gemCost = 2,
            stock = 300,
            effectType = "XP_60",
            effectValue = 60
        ),
        StoreItem(
            id = "potion_power",
            name = "Embercrest Power Booster",
            category = "Pet Power Boosters",
            description = "Permanently raises your active pet's Power by +4.",
            rarity = PetRarity.RARE.name,
            goldCost = 30,
            gemType = GemType.TOPAZ.name,
            gemCost = 2,
            stock = 200,
            effectType = "POWER_4",
            effectValue = 4
        ),
        StoreItem(
            id = "potion_defence",
            name = "Thornvale Shield Draught",
            category = "Battle Potions",
            description = "Permanently reinforces your active pet's Defence by +4.",
            rarity = PetRarity.RARE.name,
            goldCost = 30,
            gemType = GemType.AMETHYST.name,
            gemCost = 2,
            stock = 200,
            effectType = "DEFENCE_4",
            effectValue = 4
        ),
        StoreItem(
            id = "antidote_elixir",
            name = "Phoenix Tear Antidote",
            category = "Antidotes",
            description = "Essential cure required alongside a physical book & reading session to revive a Zombie pet to 50 HP.",
            rarity = PetRarity.RARE.name,
            goldCost = 20,
            silverCost = 100,
            stock = 400,
            effectType = "ANTIDOTE",
            effectValue = 50
        ),
        StoreItem(
            id = "potion_dungeon",
            name = "Crystal Cavern Dungeon Tonic",
            category = "Battle Potions",
            description = "Restores +50 HP and boosts battle spirit inside cooperative dungeons.",
            rarity = PetRarity.EPIC.name,
            goldCost = 40,
            gemType = GemType.DIAMOND.name,
            gemCost = 1,
            stock = 150,
            effectType = "HP_50",
            effectValue = 50
        ),
        StoreItem(
            id = "creature_token",
            name = "Scholar's Creature Token",
            category = "Creature Tokens",
            description = "Collectible academy token traded for prestige and +100 Pet XP.",
            rarity = PetRarity.RARE.name,
            silverCost = 120,
            gemType = GemType.AMETHYST.name,
            gemCost = 1,
            stock = 250,
            effectType = "XP_100",
            effectValue = 100
        ),
        StoreItem(
            id = "mystery_box",
            name = "Enchanted Mystery Chest",
            category = "Mystery Boxes",
            description = "Opens to reveal random coins, rare gems, potions, or collectibles!",
            rarity = PetRarity.EPIC.name,
            goldCost = 45,
            gemType = GemType.TOPAZ.name,
            gemCost = 2,
            stock = 120,
            effectType = "CHEST",
            effectValue = 1
        ),
        StoreItem(
            id = "frame_starlight",
            name = "Starlight Archivist Frame",
            category = "Avatar Frames",
            description = "Equippable golden-lavender frame for your Academy Profile.",
            rarity = PetRarity.EPIC.name,
            goldCost = 60,
            gemType = GemType.DIAMOND.name,
            gemCost = 2,
            stock = 100,
            effectType = "FRAME",
            effectValue = 1
        ),
        StoreItem(
            id = "accessory_crown",
            name = "Velvet Scholar Ribbon",
            category = "Pet Accessories",
            description = "A charming enchanted ribbon your companion wears proudly (+2 Power & +2 Defence).",
            rarity = PetRarity.UNCOMMON.name,
            silverCost = 90,
            stock = 300,
            effectType = "ACCESSORY",
            effectValue = 2
        )
    )

    val defaultAssignments = listOf(
        HouseAssignment(
            id = "assign_week_1",
            title = "Comparative Study: Luminescent Flora & Potions",
            description = "Borrow a Magical Botany or Mathematics tome and write a short 3-sentence summary comparing how herbs stabilize healing potions.",
            assignmentType = "Book Comparison",
            houseId = "ALL",
            pointsReward = 25L,
            dueDateLabel = "Sunday 11:59 PM",
            active = true
        ),
        HouseAssignment(
            id = "assign_week_2",
            title = "Creature Lore Quiz: Three-Stage Evolution",
            description = "Inspect any 3 creatures in the 1,050+ Monster Album and describe their Baby-to-Adult growth traits.",
            assignmentType = "Magical Knowledge Challenge",
            houseId = "ALL",
            pointsReward = 20L,
            dueDateLabel = "Next Wednesday",
            active = true
        )
    )

    val defaultEvents = listOf(
        CalendarEvent(
            id = "evt_daily_reward",
            title = "Moon Rabbit Daily Blessing",
            description = "Claim your daily coins, gems, and streak bonus from the Sanctuary.",
            category = "Reward Availability",
            dateIso = "2026-12-16",
            timeLabel = "All Day"
        ),
        CalendarEvent(
            id = "evt_crystal_raid",
            title = "Crystal Caverns Co-op Expedition",
            description = "Form a 2-4 scholar party to challenge the Crystal Golem boss for Sapphire & Diamond drops.",
            category = "Dungeon Event",
            dateIso = "2026-12-17",
            timeLabel = "4:00 PM"
        ),
        CalendarEvent(
            id = "evt_house_cup",
            title = "Inter-House Sparring & Reading Cup",
            description = "Earn bonus house points through on-time returns and friendly pet sparring.",
            category = "Competition",
            dateIso = "2026-12-19",
            timeLabel = "2:00 PM"
        ),
        CalendarEvent(
            id = "evt_assignment_due",
            title = "Weekly House Assignment Deadline",
            description = "Submit your house research summary before midnight.",
            category = "Weekly Assignment",
            dateIso = "2026-12-20",
            timeLabel = "11:59 PM"
        )
    )
}
