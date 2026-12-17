package com.example.model

import androidx.annotation.Keep
import com.google.firebase.Timestamp
import com.google.firebase.firestore.DocumentId
import com.google.firebase.firestore.IgnoreExtraProperties
import com.google.firebase.firestore.ServerTimestamp

sealed interface UiState<out T> {
    data object Loading : UiState<Nothing>
    data class Success<T>(val data: T) : UiState<T>
    data class Error(val message: String) : UiState<Nothing>
}

@Keep
@IgnoreExtraProperties
data class UserAccount(
    @DocumentId val id: String = "",
    val authUid: String = "",
    val appUid: String = "",
    val email: String = "",
    val displayName: String = "",
    val department: String = "Arcane Literature",
    val collegeId: String = "",
    val role: String = UserRole.STUDENT.name,
    val approvalStatus: String = ApprovalStatus.PENDING.name,
    val houseId: String = "",
    val housePoints: Long = 0L,
    val goldCoins: Long = 0L,
    val silverCoins: Long = 0L,
    val gems: Map<String, Long> = emptyMap(),
    val inventory: Map<String, Long> = emptyMap(),
    val activeBorrowCount: Long = 0L,
    val completedBorrowCycles: Long = 0L,
    val consecOnTimeReturns: Long = 0L,
    val fineDueInr: Long = 0L,
    val finePaidInr: Long = 0L,
    val hasInitialEgg: Boolean = false,
    val eggHatched: Boolean = false,
    val eggTapCount: Long = 0L,
    val dailyEggTapCount: Long = 0L,
    val eggTapDays: Long = 0L,
    val lastEggTapDay: String = "",
    val eggReadingDays: Long = 0L,
    val lastReadingDay: String = "",
    val dailyStreak: Long = 0L,
    val lastDailyClaimDay: String = "",
    val sparringWins: Long = 0L,
    val sparringLosses: Long = 0L,
    val sparringRating: Long = 1000L,
    val dailySparCount: Long = 0L,
    val lastSparDay: String = "",
    val dungeonVictories: Long = 0L,
    val avatarId: String = "scholar_owl",
    val avatarFrame: String = "frame_lavender",
    val lastBookIssuedAt: Timestamp? = null,
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
) {
    fun roleEnum(): UserRole = UserRole.fromRaw(role)
    fun approvalEnum(): ApprovalStatus = ApprovalStatus.fromRaw(approvalStatus)
    fun gemCount(gem: GemType): Long = gems[gem.name] ?: 0L
    fun itemCount(itemId: String): Long = inventory[itemId] ?: 0L
}

@Keep
@IgnoreExtraProperties
data class AcademyProfile(
    @DocumentId val id: String = "",
    val authUid: String = "",
    val appUid: String = "",
    val displayName: String = "",
    val department: String = "",
    val role: String = UserRole.STUDENT.name,
    val approvalStatus: String = ApprovalStatus.PENDING.name,
    val houseId: String = "",
    val housePoints: Long = 0L,
    val sparringWins: Long = 0L,
    val sparringRating: Long = 1000L,
    val dungeonVictories: Long = 0L,
    val activePetName: String = "",
    val activeCreatureId: Long = 0L,
    val activePetStage: String = PetStage.BABY.name,
    val activePetStars: Long = 1L,
    val activePetPower: Long = 10L,
    val activePetDefence: Long = 10L,
    val avatarFrame: String = "frame_lavender",
    @ServerTimestamp val updatedAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class OwnedPet(
    @DocumentId val id: String = "",
    val userId: String = "",
    val creatureId: Long = 1L,
    val speciesName: String = "",
    val nickname: String = "",
    val category: String = CreatureCategory.MYTHICAL.name,
    val rarity: String = PetRarity.COMMON.name,
    val stage: String = PetStage.BABY.name,
    val stars: Long = 1L,
    val hp: Long = 100L,
    val energy: Long = 100L,
    val power: Long = 14L,
    val defence: Long = 10L,
    val xp: Long = 0L,
    val activeCompanion: Boolean = true,
    val giftOrigin: String = "",
    val giftId: String = "",
    val namingAllowed: Boolean = true,
    val abilityName: String = "Starlight Pounce",
    val accessoryId: String = "",
    val skinId: String = "",
    val lastHpCalcAt: Timestamp? = null,
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
) {
    fun rarityEnum(): PetRarity = PetRarity.fromRaw(rarity)
    fun stageEnum(): PetStage = PetStage.fromRaw(stage)
    fun conditionEnum(): PetCondition = PetCondition.fromHp(hp.toInt())
}

@Keep
@IgnoreExtraProperties
data class Book(
    @DocumentId val id: String = "",
    val title: String = "",
    val author: String = "",
    val isbn: String = "",
    val department: String = "",
    val category: String = "",
    val subject: String = "",
    val publicationYear: Long = 2024L,
    val language: String = "English",
    val description: String = "",
    val coverColorHex: String = "#6B53A6",
    val shelf: String = "A1",
    val rack: String = "R2",
    val floor: String = "1st Floor",
    val totalCopies: Long = 1L,
    val availableCopies: Long = 1L,
    val reservedCopies: Long = 0L,
    val borrowedCopies: Long = 0L,
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class BorrowRecord(
    @DocumentId val id: String = "",
    val userId: String = "",
    val userAppUid: String = "",
    val userName: String = "",
    val bookId: String = "",
    val bookTitle: String = "",
    val copyCode: String = "",
    val status: String = BorrowStatus.REQUESTED.name,
    val fineAmountInr: Long = 0L,
    val finePaid: Boolean = false,
    val milestoneCounted: Boolean = false,
    val requestedAt: Timestamp? = null,
    val approvedAt: Timestamp? = null,
    val issuedAt: Timestamp? = null,
    val dueAt: Timestamp? = null,
    val returnedAt: Timestamp? = null,
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
) {
    fun statusEnum(): BorrowStatus = BorrowStatus.fromRaw(status)
}

@Keep
@IgnoreExtraProperties
data class BookWaitlistEntry(
    @DocumentId val id: String = "",
    val userId: String = "",
    val userName: String = "",
    val bookId: String = "",
    val bookTitle: String = "",
    val notified: Boolean = false,
    @ServerTimestamp val createdAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class House(
    @DocumentId val id: String = "",
    val name: String = "",
    val motto: String = "",
    val description: String = "",
    val colorHex: String = "#6B53A6",
    val emblem: String = "phoenix",
    val totalPoints: Long = 0L,
    val weeklyPoints: Long = 0L,
    val monthlyPoints: Long = 0L,
    val memberCount: Long = 0L,
    @ServerTimestamp val updatedAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class InboxMessage(
    @DocumentId val id: String = "",
    val userId: String = "",
    val category: String = MessageCategory.PERSONAL.name,
    val senderName: String = "",
    val messengerAnimal: String = MessengerAnimal.OWL.name,
    val title: String = "",
    val body: String = "",
    val read: Boolean = false,
    val archived: Boolean = false,
    val giftId: String = "",
    val giftSummary: String = "",
    val giftRarity: String = PetRarity.COMMON.name,
    val giftClaimed: Boolean = false,
    @ServerTimestamp val createdAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class Announcement(
    @DocumentId val id: String = "",
    val title: String = "",
    val body: String = "",
    val category: String = MessageCategory.LIBRARY_ANNOUNCEMENT.name,
    val senderName: String = "",
    val senderRole: String = "Librarian",
    val messengerAnimal: String = MessengerAnimal.CROW.name,
    val targetAudience: String = "ALL",
    @ServerTimestamp val createdAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class GodGift(
    @DocumentId val id: String = "",
    val recipientUserId: String = "",
    val recipientAppUid: String = "",
    val recipientName: String = "",
    val giftType: String = GiftType.CURRENCY.name,
    val itemId: String = "",
    val itemName: String = "",
    val rarity: String = PetRarity.LEGENDARY.name,
    val quantity: Long = 1L,
    val petCreatureId: Long = 0L,
    val petStage: String = PetStage.BABY.name,
    val petStars: Long = 1L,
    val namingAllowed: Boolean = true,
    val personalMessage: String = "",
    val bundleItems: List<String> = emptyList(),
    val status: String = "PENDING",
    val claimedAt: Timestamp? = null,
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class StoreItem(
    @DocumentId val id: String = "",
    val name: String = "",
    val category: String = "Pet Food",
    val description: String = "",
    val rarity: String = PetRarity.COMMON.name,
    val goldCost: Long = 0L,
    val silverCost: Long = 0L,
    val gemType: String = "",
    val gemCost: Long = 0L,
    val stock: Long = 99L,
    val effectType: String = "HP",
    val effectValue: Long = 10L,
    val enabled: Boolean = true,
    @ServerTimestamp val updatedAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class SparringMatch(
    @DocumentId val id: String = "",
    val challengerUid: String = "",
    val challengerName: String = "",
    val challengerPetName: String = "",
    val challengerCreatureId: Long = 1L,
    val challengerStage: String = PetStage.BABY.name,
    val challengerStars: Long = 1L,
    val challengerPower: Long = 14L,
    val challengerDefence: Long = 10L,
    val challengerHp: Long = 100L,
    val challengerMaxHp: Long = 100L,
    val opponentUid: String = "",
    val opponentName: String = "",
    val opponentPetName: String = "",
    val opponentCreatureId: Long = 1L,
    val opponentStage: String = PetStage.BABY.name,
    val opponentStars: Long = 1L,
    val opponentPower: Long = 14L,
    val opponentDefence: Long = 10L,
    val opponentHp: Long = 100L,
    val opponentMaxHp: Long = 100L,
    val memberUids: List<String> = emptyList(),
    val status: String = "INVITED",
    val turnUid: String = "",
    val winnerUid: String = "",
    val battleLog: List<String> = emptyList(),
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class DungeonRoom(
    @DocumentId val id: String = "",
    val hostUid: String = "",
    val dungeonId: String = DungeonRealm.ENCHANTED_FOREST.name,
    val dungeonName: String = DungeonRealm.ENCHANTED_FOREST.title,
    val difficulty: String = "Normal",
    val monsterName: String = "Shadow Goblin",
    val monsterType: String = MonsterType.SHADOW_GOBLIN.name,
    val monsterLevel: Long = 1L,
    val monsterHp: Long = 150L,
    val monsterMaxHp: Long = 150L,
    val monsterAttack: Long = 16L,
    val monsterDefence: Long = 10L,
    val memberUids: List<String> = emptyList(),
    val partyMembers: List<String> = emptyList(),
    val rewardClaimedUids: List<String> = emptyList(),
    val status: String = "WAITING",
    val turnIndex: Long = 0L,
    val battleLog: List<String> = emptyList(),
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class HouseAssignment(
    @DocumentId val id: String = "",
    val title: String = "",
    val description: String = "",
    val assignmentType: String = "Research",
    val houseId: String = "ALL",
    val pointsReward: Long = 25L,
    val dueDateLabel: String = "This Sunday",
    val active: Boolean = true,
    @ServerTimestamp val createdAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class AssignmentSubmission(
    @DocumentId val id: String = "",
    val userId: String = "",
    val userName: String = "",
    val houseId: String = "",
    val content: String = "",
    val status: String = "SUBMITTED",
    val pointsAwarded: Long = 0L,
    @ServerTimestamp val createdAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class CalendarEvent(
    @DocumentId val id: String = "",
    val title: String = "",
    val description: String = "",
    val category: String = "Library Event",
    val dateIso: String = "2026-12-18",
    val timeLabel: String = "10:00 AM",
    @ServerTimestamp val createdAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class AuditLogEntry(
    @DocumentId val id: String = "",
    val actorUid: String = "",
    val actorName: String = "",
    val action: String = "",
    val details: String = "",
    @ServerTimestamp val createdAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class AppConfig(
    @DocumentId val id: String = "global",
    val maxActiveBorrows: Long = 5L,
    val borrowDays: Long = 15L,
    val finePerDayInr: Long = 5L,
    val babyToTeenXp: Long = 120L,
    val teenToAdultXp: Long = 350L,
    val dailySparLimit: Long = 5L,
    val pointsBorrow: Long = 5L,
    val pointsOnTimeReturn: Long = 15L,
    val pointsCompletedCycle: Long = 10L,
    val pointsReadingVerified: Long = 20L,
    val pointsFiveStreak: Long = 25L,
    @ServerTimestamp val updatedAt: Timestamp? = null
)
