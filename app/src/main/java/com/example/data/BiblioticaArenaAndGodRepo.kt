package com.example.data

import com.example.model.*
import com.google.firebase.Timestamp
import com.google.firebase.firestore.DocumentSnapshot
import com.google.firebase.firestore.FieldValue
import com.google.firebase.firestore.snapshots
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.tasks.await
import java.util.Date
import kotlin.math.max
import kotlin.math.min
import kotlin.random.Random

class BiblioticaArenaAndGodRepo(private val base: BiblioticaRepository) {
    private val db = base.db

    // --- DAILY LOGIN REWARDS ---
    suspend fun claimDailyLoginReward(user: UserAccount): Result<String> {
        val uid = base.requireUserId()
        val today = base.todayIso()
        if (user.lastDailyClaimDay == today) {
            return Result.failure(IllegalStateException("Daily blessing already claimed today! Return tomorrow."))
        }
        val newStreak = user.dailyStreak + 1L
        val bonusGold = 15L + min(30L, newStreak * 3L)
        val bonusSilver = 40L + newStreak * 10L
        val gemReward = GemType.entries[(newStreak.toInt()) % GemType.entries.size]
        val newGems = user.gems.toMutableMap()
        newGems[gemReward.name] = (newGems[gemReward.name] ?: 0L) + 1L
        val newInv = user.inventory.toMutableMap()
        val bonusItem = if (newStreak % 3L == 0L) "mystery_box" else "food_normal"
        newInv[bonusItem] = (newInv[bonusItem] ?: 0L) + 1L

        return try {
            db.collection("users").document(uid).update(
                mapOf(
                    "dailyStreak" to newStreak,
                    "lastDailyClaimDay" to today,
                    "goldCoins" to FieldValue.increment(bonusGold),
                    "silverCoins" to FieldValue.increment(bonusSilver),
                    "gems" to newGems,
                    "inventory" to newInv,
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            ).await()
            val itemLabel = if (bonusItem == "mystery_box") "1x Enchanted Mystery Chest" else "1x Starberry Pet Biscuits"
            val summary = "Day $newStreak Streak! +$bonusGold Gold, +$bonusSilver Silver, +1 ${gemReward.label}, $itemLabel"
            base.sendInboxMessage(
                targetUid = uid,
                category = MessageCategory.REWARD,
                senderName = "Moon Rabbit",
                animal = MessengerAnimal.RABBIT,
                title = "Daily Blessing Claimed!",
                body = summary
            )
            Result.success(summary)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, "users/$uid")
            Result.failure(e)
        }
    }

    // --- MAGICAL STORE & GEM EXCHANGE (NO PETS SOLD) ---
    suspend fun purchaseStoreItem(user: UserAccount, item: StoreItem): Result<String> {
        val uid = base.requireUserId()
        if (!item.enabled || item.stock <= 0L) {
            return Result.failure(IllegalStateException("${item.name} is currently out of stock."))
        }
        if (user.goldCoins < item.goldCost) {
            return Result.failure(IllegalStateException("Need ${item.goldCost} Gold Coins."))
        }
        if (user.silverCoins < item.silverCost) {
            return Result.failure(IllegalStateException("Need ${item.silverCost} Silver Coins."))
        }
        val newGems = user.gems.toMutableMap()
        if (item.gemCost > 0L && item.gemType.isNotBlank()) {
            val haveGem = newGems[item.gemType] ?: 0L
            if (haveGem < item.gemCost) {
                val gName = GemType.fromRaw(item.gemType)?.label ?: item.gemType
                return Result.failure(IllegalStateException("Need ${item.gemCost} $gName."))
            }
            val remain = haveGem - item.gemCost
            if (remain <= 0L) newGems.remove(item.gemType) else newGems[item.gemType] = remain
        }

        val newInv = user.inventory.toMutableMap()
        if (item.effectType != "FRAME") {
            newInv[item.id] = (newInv[item.id] ?: 0L) + 1L
        }

        return try {
            val batch = db.batch()
            val userUpdates = mutableMapOf<String, Any>(
                "goldCoins" to (user.goldCoins - item.goldCost),
                "silverCoins" to (user.silverCoins - item.silverCost),
                "gems" to newGems,
                "inventory" to newInv,
                "updatedAt" to FieldValue.serverTimestamp()
            )
            if (item.effectType == "FRAME") {
                userUpdates["avatarFrame"] = item.id
            }
            batch.update(db.collection("users").document(uid), userUpdates)
            if (item.effectType == "FRAME") {
                batch.update(
                    db.collection("academy_profiles").document(uid),
                    mapOf("avatarFrame" to item.id, "updatedAt" to FieldValue.serverTimestamp())
                )
            }
            // Only decrement stock in Firestore if doc exists
            val storeDoc = db.collection("store_items").document(item.id).get().await()
            if (storeDoc.exists()) {
                batch.update(
                    db.collection("store_items").document(item.id),
                    mapOf("stock" to max(0L, item.stock - 1L), "updatedAt" to FieldValue.serverTimestamp())
                )
            }
            batch.commit().await()
            Result.success("Purchased ${item.name}!")
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, "users/$uid")
            Result.failure(e)
        }
    }

    suspend fun exchangeGemForCoins(user: UserAccount, gem: GemType, qty: Long = 1L): Result<String> {
        val uid = base.requireUserId()
        val owned = user.gems[gem.name] ?: 0L
        if (owned < qty) return Result.failure(IllegalStateException("Not enough ${gem.label} to exchange."))
        val goldGain = (gem.rarity.ordinal + 1) * 12L * qty
        val silverGain = (gem.rarity.ordinal + 1) * 35L * qty
        val newGems = user.gems.toMutableMap()
        if (owned - qty <= 0L) newGems.remove(gem.name) else newGems[gem.name] = owned - qty
        return try {
            db.collection("users").document(uid).update(
                mapOf(
                    "gems" to newGems,
                    "goldCoins" to FieldValue.increment(goldGain),
                    "silverCoins" to FieldValue.increment(silverGain),
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            ).await()
            Result.success("Exchanged ${qty}x ${gem.label} for +$goldGain Gold & +$silverGain Silver!")
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, "users/$uid")
            Result.failure(e)
        }
    }

    suspend fun openMysteryChest(user: UserAccount): Result<String> {
        val uid = base.requireUserId()
        val boxes = user.inventory["mystery_box"] ?: 0L
        if (boxes <= 0L) return Result.failure(IllegalStateException("No Enchanted Mystery Chests in your vault."))
        val newInv = user.inventory.toMutableMap()
        if (boxes <= 1L) newInv.remove("mystery_box") else newInv["mystery_box"] = boxes - 1L

        val rollGem = GemType.entries.random()
        val newGems = user.gems.toMutableMap()
        newGems[rollGem.name] = (newGems[rollGem.name] ?: 0L) + 1L
        val goldGain = Random.nextLong(20L, 55L)
        val silverGain = Random.nextLong(40L, 120L)
        val bonusPotion = listOf("potion_healing", "potion_growth", "potion_energy", "food_premium").random()
        newInv[bonusPotion] = (newInv[bonusPotion] ?: 0L) + 1L

        return try {
            db.collection("users").document(uid).update(
                mapOf(
                    "inventory" to newInv,
                    "gems" to newGems,
                    "goldCoins" to FieldValue.increment(goldGain),
                    "silverCoins" to FieldValue.increment(silverGain),
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            ).await()
            Result.success("Mystery Chest opened! Found +$goldGain Gold, +$silverGain Silver, 1x ${rollGem.label}, and a rare supply!")
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, "users/$uid")
            Result.failure(e)
        }
    }

    // --- PET SPARRING ARENA ---
    suspend fun sendSparringChallenge(user: UserAccount, myPet: OwnedPet, opponent: AcademyProfile, dailyLimit: Long): Result<Unit> {
        val uid = base.requireUserId()
        val today = base.todayIso()
        val todayCount = if (user.lastSparDay == today) user.dailySparCount else 0L
        if (todayCount >= dailyLimit) {
            return Result.failure(IllegalStateException("Daily sparring limit reached ($dailyLimit / $dailyLimit). Rest until tomorrow!"))
        }
        val matchRef = db.collection("sparring_matches").document()
        val oppPower = max(10L, opponent.activePetPower)
        val oppDef = max(8L, opponent.activePetDefence)
        return try {
            matchRef.set(
                mapOf(
                    "challengerUid" to uid,
                    "challengerName" to user.displayName,
                    "challengerPetName" to myPet.nickname,
                    "challengerCreatureId" to myPet.creatureId,
                    "challengerStage" to myPet.stage,
                    "challengerStars" to myPet.stars,
                    "challengerPower" to myPet.power,
                    "challengerDefence" to myPet.defence,
                    "challengerHp" to 100L,
                    "challengerMaxHp" to 100L,
                    "opponentUid" to opponent.authUid,
                    "opponentName" to opponent.displayName,
                    "opponentPetName" to opponent.activePetName.ifBlank { "Academy Spirit" },
                    "opponentCreatureId" to max(1L, opponent.activeCreatureId),
                    "opponentStage" to opponent.activePetStage,
                    "opponentStars" to max(1L, opponent.activePetStars),
                    "opponentPower" to oppPower,
                    "opponentDefence" to oppDef,
                    "opponentHp" to 100L,
                    "opponentMaxHp" to 100L,
                    "memberUids" to listOf(uid, opponent.authUid),
                    "status" to "INVITED",
                    "turnUid" to uid,
                    "winnerUid" to "",
                    "battleLog" to listOf("${user.displayName}'s ${myPet.nickname} challenged ${opponent.displayName}!"),
                    "createdAt" to FieldValue.serverTimestamp(),
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            ).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.CREATE, matchRef.path)
            Result.failure(e)
        }
    }

    suspend fun respondSparringInvite(match: SparringMatch, accept: Boolean): Result<Unit> {
        base.requireUserId()
        return try {
            db.collection("sparring_matches").document(match.id).update(
                mapOf(
                    "status" to if (accept) "ACTIVE" else "REJECTED",
                    "turnUid" to match.challengerUid,
                    "battleLog" to match.battleLog + (if (accept) "Challenge accepted! Battle begins." else "Challenge declined."),
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            ).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, "sparring_matches/${match.id}")
            Result.failure(e)
        }
    }

    suspend fun performSparringMove(user: UserAccount, myPet: OwnedPet?, match: SparringMatch, specialAbility: Boolean): Result<String> {
        val uid = base.requireUserId()
        if (match.status != "ACTIVE" && match.status != "INVITED") {
            return Result.failure(IllegalStateException("Match is already finished."))
        }
        val isChallenger = uid == match.challengerUid
        val atkPwr = if (isChallenger) match.challengerPower else match.opponentPower
        val targetDef = if (isChallenger) match.opponentDefence else match.challengerDefence
        val rawDmg = max(12L, (atkPwr * (if (specialAbility) 2L else 1L)) - (targetDef / 2L) + Random.nextLong(4L, 12L))

        var newChalHp = match.challengerHp
        var newOppHp = match.opponentHp
        val actorPetName = if (isChallenger) match.challengerPetName else match.opponentPetName
        val moveLabel = if (specialAbility) "Special Ability" else "Basic Strike"
        val logs = match.battleLog.toMutableList()

        if (isChallenger) {
            newOppHp = max(0L, match.opponentHp - rawDmg)
            logs.add("$actorPetName used $moveLabel for $rawDmg dmg!")
        } else {
            newChalHp = max(0L, match.challengerHp - rawDmg)
            logs.add("$actorPetName used $moveLabel for $rawDmg dmg!")
        }

        // If friendly AI auto-counter for offline opponent responsiveness when opponent hasn't moved
        var newStatus = "ACTIVE"
        var winnerUid = ""
        if (newOppHp <= 0L) {
            newStatus = "FINISHED"
            winnerUid = match.challengerUid
            logs.add("${match.challengerPetName} wins the friendly spar!")
        } else if (newChalHp <= 0L) {
            newStatus = "FINISHED"
            winnerUid = match.opponentUid
            logs.add("${match.opponentPetName} wins the friendly spar!")
        } else if (isChallenger) {
            // Opponent counter-strikes cleanly so solo/async sparring plays smoothly
            val counterDmg = max(8L, match.opponentPower - (match.challengerDefence / 2L) + Random.nextLong(2L, 9L))
            newChalHp = max(0L, newChalHp - counterDmg)
            logs.add("${match.opponentPetName} countered for $counterDmg dmg!")
            if (newChalHp <= 0L) {
                newStatus = "FINISHED"
                winnerUid = match.opponentUid
                logs.add("${match.opponentPetName} wins the friendly spar!")
            }
        }

        return try {
            val batch = db.batch()
            batch.update(
                db.collection("sparring_matches").document(match.id),
                mapOf(
                    "challengerHp" to newChalHp,
                    "opponentHp" to newOppHp,
                    "status" to newStatus,
                    "winnerUid" to winnerUid,
                    "turnUid" to uid,
                    "battleLog" to logs.takeLast(30),
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            )
            if (newStatus == "FINISHED") {
                val today = base.todayIso()
                val won = winnerUid == uid
                val silverGain = if (won) 45L else 15L
                val goldGain = if (won) 5L else 0L
                val xpGain = if (won) 35L else 15L
                val todayCount = if (user.lastSparDay == today) user.dailySparCount + 1L else 1L
                batch.update(
                    db.collection("users").document(uid),
                    mapOf(
                        "silverCoins" to FieldValue.increment(silverGain),
                        "goldCoins" to FieldValue.increment(goldGain),
                        "sparringWins" to FieldValue.increment(if (won) 1L else 0L),
                        "sparringLosses" to FieldValue.increment(if (won) 0L else 1L),
                        "sparringRating" to FieldValue.increment(if (won) 15L else -5L),
                        "dailySparCount" to todayCount,
                        "lastSparDay" to today,
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                )
                batch.update(
                    db.collection("academy_profiles").document(uid),
                    mapOf(
                        "sparringWins" to FieldValue.increment(if (won) 1L else 0L),
                        "sparringRating" to FieldValue.increment(if (won) 15L else -5L),
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                )
                if (myPet != null) {
                    batch.update(
                        db.collection("users").document(uid).collection("pets").document(myPet.id),
                        base.computeProgression(myPet, myPet.xp + xpGain, myPet.hp, myPet.energy)
                    )
                }
            }
            batch.commit().await()
            Result.success(if (newStatus == "FINISHED") "Sparring complete! Earned rewards & XP." else "Turn resolved!")
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, "sparring_matches/${match.id}")
            Result.failure(e)
        }
    }

    // --- COOPERATIVE DUNGEONS (2-4 PLAYERS, 8 REALMS, 8 MONSTER TYPES) ---
    suspend fun createDungeonRoom(user: UserAccount, myPet: OwnedPet, realm: DungeonRealm, monster: MonsterType, difficulty: String): Result<String> {
        val uid = base.requireUserId()
        val mult = when (difficulty) {
            "Heroic" -> 1.5
            "Mythic" -> 2.1
            else -> 1.0
        }
        val maxHp = (monster.baseHp * mult).toLong()
        val roomRef = db.collection("dungeon_rooms").document()
        return try {
            roomRef.set(
                mapOf(
                    "hostUid" to uid,
                    "dungeonId" to realm.name,
                    "dungeonName" to realm.title,
                    "difficulty" to difficulty,
                    "monsterName" to monster.label,
                    "monsterType" to monster.name,
                    "monsterLevel" to (if (difficulty == "Mythic") 15L else if (difficulty == "Heroic") 8L else 3L),
                    "monsterHp" to maxHp,
                    "monsterMaxHp" to maxHp,
                    "monsterAttack" to (monster.baseAtk * mult).toLong(),
                    "monsterDefence" to (monster.baseDef * mult).toLong(),
                    "memberUids" to listOf(uid),
                    "partyMembers" to listOf("${user.displayName} (${myPet.nickname} ★${myPet.stars})"),
                    "rewardClaimedUids" to emptyList<String>(),
                    "status" to "WAITING",
                    "turnIndex" to 0L,
                    "battleLog" to listOf("Expedition opened in ${realm.title}! Seeking 2-4 companions (or launch co-op)."),
                    "createdAt" to FieldValue.serverTimestamp(),
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            ).await()
            Result.success(roomRef.id)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.CREATE, roomRef.path)
            Result.failure(e)
        }
    }

    suspend fun joinDungeonRoom(user: UserAccount, myPet: OwnedPet, room: DungeonRoom): Result<Unit> {
        val uid = base.requireUserId()
        if (uid in room.memberUids) return Result.success(Unit)
        if (room.memberUids.size >= 4) return Result.failure(IllegalStateException("Party is full (4/4)."))
        return try {
            db.collection("dungeon_rooms").document(room.id).update(
                mapOf(
                    "memberUids" to (room.memberUids + uid),
                    "partyMembers" to (room.partyMembers + "${user.displayName} (${myPet.nickname} ★${myPet.stars})"),
                    "battleLog" to (room.battleLog + "${user.displayName} joined the expedition!"),
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            ).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, "dungeon_rooms/${room.id}")
            Result.failure(e)
        }
    }

    suspend fun startOrStrikeDungeon(user: UserAccount, myPet: OwnedPet, room: DungeonRoom, isSpecial: Boolean): Result<String> {
        val uid = base.requireUserId()
        val partySize = max(1, room.memberUids.size)
        val teamFactor = if (partySize >= 2) partySize else 2 // Ally NPC spirit assists solo scholar if needed
        val rawStrike = max(18L, (myPet.power * (if (isSpecial) 3L else 2L) + teamFactor * 6L) - (room.monsterDefence / 3L))
        val nextHp = max(0L, room.monsterHp - rawStrike)
        val logs = (room.battleLog + "${myPet.nickname} & party struck ${room.monsterName} for $rawStrike damage!").takeLast(40)
        val nextStatus = if (nextHp <= 0L) "VICTORY" else "IN_BATTLE"

        return try {
            db.collection("dungeon_rooms").document(room.id).update(
                mapOf(
                    "monsterHp" to nextHp,
                    "status" to nextStatus,
                    "turnIndex" to (room.turnIndex + 1L),
                    "battleLog" to if (nextStatus == "VICTORY") logs + "Victory! ${room.monsterName} was vanquished!" else logs,
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            ).await()
            Result.success(if (nextStatus == "VICTORY") "Boss defeated! Claim your treasure!" else "Dealt $rawStrike damage!")
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, "dungeon_rooms/${room.id}")
            Result.failure(e)
        }
    }

    suspend fun claimDungeonVictoryRewards(user: UserAccount, myPet: OwnedPet?, room: DungeonRoom): Result<String> {
        val uid = base.requireUserId()
        if (room.status != "VICTORY") return Result.failure(IllegalStateException("Dungeon not yet cleared."))
        if (uid in room.rewardClaimedUids) return Result.failure(IllegalStateException("Rewards already claimed for this expedition."))

        val mult = when (room.difficulty) {
            "Heroic" -> 2L
            "Mythic" -> 3L
            else -> 1L
        }
        val goldGain = 20L * mult
        val silverGain = 65L * mult
        val xpGain = 45L * mult
        val gemReward = GemType.entries.random()
        val newGems = user.gems.toMutableMap()
        newGems[gemReward.name] = (newGems[gemReward.name] ?: 0L) + 1L
        val newInv = user.inventory.toMutableMap()
        newInv["potion_healing"] = (newInv["potion_healing"] ?: 0L) + 1L

        return try {
            val batch = db.batch()
            batch.update(
                db.collection("dungeon_rooms").document(room.id),
                mapOf(
                    "rewardClaimedUids" to (room.rewardClaimedUids + uid),
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            )
            batch.update(
                db.collection("users").document(uid),
                mapOf(
                    "goldCoins" to FieldValue.increment(goldGain),
                    "silverCoins" to FieldValue.increment(silverGain),
                    "dungeonVictories" to FieldValue.increment(1L),
                    "gems" to newGems,
                    "inventory" to newInv,
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            )
            batch.update(
                db.collection("academy_profiles").document(uid),
                mapOf(
                    "dungeonVictories" to FieldValue.increment(1L),
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            )
            if (myPet != null) {
                batch.update(
                    db.collection("users").document(uid).collection("pets").document(myPet.id),
                    base.computeProgression(myPet, myPet.xp + xpGain, myPet.hp, max(10L, myPet.energy - 10L))
                )
            }
            batch.commit().await()
            Result.success("Loot claimed: +$goldGain Gold, +$silverGain Silver, 1x ${gemReward.label}, 1x Healing Potion & +$xpGain Pet XP!")
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, "dungeon_rooms/${room.id}")
            Result.failure(e)
        }
    }

    // --- INBOX & GOD GIFT CLAIMING ---
    suspend fun markInboxRead(msgId: String, archived: Boolean? = null): Result<Unit> {
        val uid = base.requireUserId()
        val updates = mutableMapOf<String, Any>("read" to true)
        if (archived != null) updates["archived"] = archived
        return try {
            db.collection("users").document(uid).collection("inbox").document(msgId).update(updates).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, "users/$uid/inbox/$msgId")
            Result.failure(e)
        }
    }

    suspend fun claimGodGift(user: UserAccount, gift: GodGift, inboxMsgId: String? = null): Result<String> {
        val uid = base.requireUserId()
        if (gift.status != "PENDING") return Result.failure(IllegalStateException("This gift has already been claimed or revoked."))
        if (gift.recipientUserId != uid) return Result.failure(IllegalStateException("This gift belongs to another scholar."))

        return try {
            val batch = db.batch()
            val newGems = user.gems.toMutableMap()
            val newInv = user.inventory.toMutableMap()
            var goldInc = 0L
            var silverInc = 0L

            when (GiftType.fromRaw(gift.giftType)) {
                GiftType.PET -> {
                    val species = CreatureCatalog.getById(gift.petCreatureId.toInt().coerceAtLeast(1))
                    val petDoc = db.collection("users").document(uid).collection("pets").document("gift_${gift.id}")
                    val stage = PetStage.fromRaw(gift.petStage)
                    val stageBonus = stage.ordinal * 10L
                    batch.set(
                        petDoc,
                        mapOf(
                            "userId" to uid,
                            "creatureId" to species.id.toLong(),
                            "speciesName" to species.stageDisplayName(stage),
                            "nickname" to gift.itemName.ifBlank { species.stageDisplayName(stage) },
                            "category" to species.category.name,
                            "rarity" to gift.rarity,
                            "stage" to stage.name,
                            "stars" to gift.petStars.coerceIn(1L, 5L),
                            "hp" to 100L,
                            "energy" to 100L,
                            "power" to (species.basePower + stageBonus + gift.petStars * 4L),
                            "defence" to (species.baseDefence + stageBonus + gift.petStars * 3L),
                            "xp" to (if (stage == PetStage.ADULT) 400L else if (stage == PetStage.TEEN) 150L else 0L),
                            "activeCompanion" to false,
                            "giftOrigin" to "GOD",
                            "giftId" to gift.id,
                            "namingAllowed" to gift.namingAllowed,
                            "abilityName" to species.signatureAbility,
                            "lastHpCalcAt" to FieldValue.serverTimestamp(),
                            "createdAt" to FieldValue.serverTimestamp(),
                            "updatedAt" to FieldValue.serverTimestamp()
                        )
                    )
                }
                GiftType.CURRENCY -> {
                    if (gift.itemId == "silver") silverInc += gift.quantity else goldInc += gift.quantity
                }
                GiftType.GEM -> {
                    val gemKey = GemType.fromRaw(gift.itemId)?.name ?: GemType.DIAMOND.name
                    newGems[gemKey] = (newGems[gemKey] ?: 0L) + gift.quantity
                }
                GiftType.CONSUMABLE, GiftType.TREASURE -> {
                    val itemKey = gift.itemId.ifBlank { "mystery_box" }
                    newInv[itemKey] = (newInv[itemKey] ?: 0L) + gift.quantity
                }
                GiftType.BUNDLE -> {
                    goldInc += 100L * gift.quantity
                    silverInc += 250L * gift.quantity
                    newGems[GemType.DIAMOND.name] = (newGems[GemType.DIAMOND.name] ?: 0L) + gift.quantity
                    newInv["food_premium"] = (newInv["food_premium"] ?: 0L) + gift.quantity
                    newInv["mystery_box"] = (newInv["mystery_box"] ?: 0L) + gift.quantity
                }
            }

            val userUpdates = mutableMapOf<String, Any>(
                "gems" to newGems,
                "inventory" to newInv,
                "updatedAt" to FieldValue.serverTimestamp()
            )
            if (goldInc > 0L) userUpdates["goldCoins"] = FieldValue.increment(goldInc)
            if (silverInc > 0L) userUpdates["silverCoins"] = FieldValue.increment(silverInc)
            batch.update(db.collection("users").document(uid), userUpdates)

            batch.update(
                db.collection("god_gifts").document(gift.id),
                mapOf(
                    "status" to "CLAIMED",
                    "claimedAt" to FieldValue.serverTimestamp(),
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            )
            if (inboxMsgId != null) {
                batch.update(
                    db.collection("users").document(uid).collection("inbox").document(inboxMsgId),
                    mapOf("read" to true, "giftClaimed" to true)
                )
            }
            batch.commit().await()
            Result.success("Received ${gift.quantity}x ${gift.itemName} from God!")
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, "god_gifts/${gift.id}")
            Result.failure(e)
        }
    }

    // --- WEEKLY HOUSE ASSIGNMENTS ---
    suspend fun submitAssignment(user: UserAccount, assignment: HouseAssignment, content: String): Result<Unit> {
        val uid = base.requireUserId()
        val subRef = db.collection("assignments").document(assignment.id).collection("submissions").document(uid)
        return try {
            val existing = subRef.get().await()
            if (existing.exists()) return Result.failure(IllegalStateException("You have already submitted this assignment."))
            subRef.set(
                mapOf(
                    "userId" to uid,
                    "userName" to user.displayName,
                    "houseId" to user.houseId,
                    "content" to content.trim().take(1000),
                    "status" to "SUBMITTED",
                    "pointsAwarded" to assignment.pointsReward,
                    "createdAt" to FieldValue.serverTimestamp()
                )
            ).await()
            // Award participation points
            if (user.houseId.isNotBlank()) {
                val batch = db.batch()
                batch.update(
                    db.collection("users").document(uid),
                    mapOf("housePoints" to FieldValue.increment(assignment.pointsReward), "updatedAt" to FieldValue.serverTimestamp())
                )
                batch.update(
                    db.collection("houses").document(user.houseId),
                    mapOf(
                        "totalPoints" to FieldValue.increment(assignment.pointsReward),
                        "weeklyPoints" to FieldValue.increment(assignment.pointsReward),
                        "monthlyPoints" to FieldValue.increment(assignment.pointsReward),
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                )
                batch.commit().await()
            }
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.CREATE, subRef.path)
            Result.failure(e)
        }
    }

    // --- LIBRARIAN & ADMIN OPERATIONS ---
    suspend fun approveOrRejectRegistration(target: UserAccount, approve: Boolean, houses: List<House>): Result<String> {
        val actorUid = base.requireUserId()
        val assignedHouse = if (approve) {
            houses.minByOrNull { it.memberCount }?.id ?: "embercrest"
        } else ""
        return try {
            val batch = db.batch()
            batch.update(
                db.collection("users").document(target.authUid),
                mapOf(
                    "approvalStatus" to if (approve) ApprovalStatus.APPROVED.name else ApprovalStatus.REJECTED.name,
                    "houseId" to assignedHouse,
                    "hasInitialEgg" to approve,
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            )
            batch.update(
                db.collection("academy_profiles").document(target.authUid),
                mapOf(
                    "approvalStatus" to if (approve) ApprovalStatus.APPROVED.name else ApprovalStatus.REJECTED.name,
                    "houseId" to assignedHouse,
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            )
            if (approve && assignedHouse.isNotBlank()) {
                batch.update(
                    db.collection("houses").document(assignedHouse),
                    mapOf("memberCount" to FieldValue.increment(1L), "updatedAt" to FieldValue.serverTimestamp())
                )
            }
            batch.set(
                db.collection("audit_logs").document(),
                mapOf(
                    "actorUid" to actorUid,
                    "actorName" to (base.auth.currentUser?.displayName ?: "Librarian"),
                    "action" to if (approve) "APPROVE_USER" else "REJECT_USER",
                    "details" to "${target.displayName} (${target.appUid}) -> $assignedHouse",
                    "createdAt" to FieldValue.serverTimestamp()
                )
            )
            batch.commit().await()
            if (approve) {
                base.sendInboxMessage(
                    targetUid = target.authUid,
                    category = MessageCategory.HOUSE_ANNOUNCEMENT,
                    senderName = "Head Librarian",
                    animal = MessengerAnimal.OWL,
                    title = "Welcome to House ${assignedHouse.replaceFirstChar { it.uppercase() }}!",
                    body = "Your registration is approved! Your Magical Monster Egg is waiting in the Pet Sanctuary."
                )
            }
            Result.success(if (approve) "Approved & placed in $assignedHouse" else "Registration rejected")
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, "users/${target.authUid}")
            Result.failure(e)
        }
    }

    suspend fun advanceBorrowRecord(record: BorrowRecord, nextStatus: BorrowStatus, book: Book?, targetUser: UserAccount?, config: AppConfig): Result<String> {
        val actorUid = base.requireUserId()
        return try {
            val batch = db.batch()
            val recUpdates = mutableMapOf<String, Any>(
                "status" to nextStatus.name,
                "updatedAt" to FieldValue.serverTimestamp()
            )
            var resultMsg = "Updated to ${nextStatus.label}"

            when (nextStatus) {
                BorrowStatus.APPROVED -> {
                    recUpdates["approvedAt"] = FieldValue.serverTimestamp()
                    if (book != null && book.availableCopies > 0L) {
                        batch.update(
                            db.collection("books").document(book.id),
                            mapOf(
                                "availableCopies" to max(0L, book.availableCopies - 1L),
                                "reservedCopies" to book.reservedCopies + 1L,
                                "updatedAt" to FieldValue.serverTimestamp()
                            )
                        )
                    }
                    base.sendInboxMessage(
                        targetUid = record.userId,
                        category = MessageCategory.LIBRARY_ANNOUNCEMENT,
                        senderName = "Messenger Crow",
                        animal = MessengerAnimal.CROW,
                        title = "Book Ready for Pickup!",
                        body = "\"${record.bookTitle}\" (${record.copyCode}) is reserved for you at the Grand Library desk."
                    )
                }
                BorrowStatus.ISSUED -> {
                    if ((targetUser?.activeBorrowCount ?: 0L) >= config.maxActiveBorrows) {
                        return Result.failure(IllegalStateException("User already has ${config.maxActiveBorrows}/${config.maxActiveBorrows} active books."))
                    }
                    val dueMillis = System.currentTimeMillis() + config.borrowDays * 86_400_000L
                    recUpdates["issuedAt"] = FieldValue.serverTimestamp()
                    recUpdates["dueAt"] = Timestamp(Date(dueMillis))
                    if (book != null) {
                        val availDec = if (record.status == BorrowStatus.REQUESTED.name) 1L else 0L
                        val resDec = if (record.status == BorrowStatus.APPROVED.name) 1L else 0L
                        batch.update(
                            db.collection("books").document(book.id),
                            mapOf(
                                "availableCopies" to max(0L, book.availableCopies - availDec),
                                "reservedCopies" to max(0L, book.reservedCopies - resDec),
                                "borrowedCopies" to book.borrowedCopies + 1L,
                                "updatedAt" to FieldValue.serverTimestamp()
                            )
                        )
                    }
                    batch.update(
                        db.collection("users").document(record.userId),
                        mapOf(
                            "activeBorrowCount" to FieldValue.increment(1L),
                            "housePoints" to FieldValue.increment(config.pointsBorrow),
                            "lastBookIssuedAt" to FieldValue.serverTimestamp(),
                            "updatedAt" to FieldValue.serverTimestamp()
                        )
                    )
                    if (targetUser != null && targetUser.houseId.isNotBlank()) {
                        batch.update(
                            db.collection("houses").document(targetUser.houseId),
                            mapOf(
                                "totalPoints" to FieldValue.increment(config.pointsBorrow),
                                "weeklyPoints" to FieldValue.increment(config.pointsBorrow),
                                "monthlyPoints" to FieldValue.increment(config.pointsBorrow),
                                "updatedAt" to FieldValue.serverTimestamp()
                            )
                        )
                    }
                    resultMsg = "Physically issued! 15-day period started."
                }
                BorrowStatus.RETURNED -> {
                    val nowMs = System.currentTimeMillis()
                    val dueMs = record.dueAt?.toDate()?.time ?: nowMs
                    val overdueDays = max(0L, (nowMs - dueMs) / 86_400_000L)
                    val fineInr = overdueDays * config.finePerDayInr
                    recUpdates["returnedAt"] = FieldValue.serverTimestamp()
                    recUpdates["fineAmountInr"] = fineInr
                    recUpdates["milestoneCounted"] = true

                    if (book != null) {
                        batch.update(
                            db.collection("books").document(book.id),
                            mapOf(
                                "availableCopies" to min(book.totalCopies, book.availableCopies + 1L),
                                "borrowedCopies" to max(0L, book.borrowedCopies - 1L),
                                "updatedAt" to FieldValue.serverTimestamp()
                            )
                        )
                    }

                    val newCycles = (targetUser?.completedBorrowCycles ?: 0L) + 1L
                    val onTime = overdueDays == 0L
                    val newConsec = if (onTime) (targetUser?.consecOnTimeReturns ?: 0L) + 1L else 0L
                    val pointsGain = config.pointsCompletedCycle +
                        (if (onTime) config.pointsOnTimeReturn else 0L) +
                        (if (newConsec > 0L && newConsec % 5L == 0L) config.pointsFiveStreak else 0L)

                    val userUpdates = mutableMapOf<String, Any>(
                        "activeBorrowCount" to FieldValue.increment(-1L),
                        "completedBorrowCycles" to FieldValue.increment(1L),
                        "consecOnTimeReturns" to newConsec,
                        "fineDueInr" to FieldValue.increment(fineInr),
                        "housePoints" to FieldValue.increment(pointsGain),
                        "updatedAt" to FieldValue.serverTimestamp()
                    )

                    // Every 3 completed borrowing cycles -> Common Milestone Reward!
                    if (newCycles % 3L == 0L) {
                        val commonPool = listOf(
                            "food_normal" to "2x Starberry Pet Biscuits",
                            "potion_healing" to "1x Rosewater Healing Potion",
                            "potion_energy" to "1x Aether Dew Energy Potion",
                            "creature_token" to "1x Scholar's Creature Token"
                        )
                        val picked = commonPool.random()
                        val newInv = (targetUser?.inventory ?: emptyMap()).toMutableMap()
                        newInv[picked.first] = (newInv[picked.first] ?: 0L) + 1L
                        userUpdates["inventory"] = newInv
                        userUpdates["silverCoins"] = FieldValue.increment(50L)
                        base.sendInboxMessage(
                            targetUid = record.userId,
                            category = MessageCategory.REWARD,
                            senderName = "Moon Rabbit",
                            animal = MessengerAnimal.RABBIT,
                            title = "3-Book Milestone Reward ($newCycles Cycles)!",
                            body = "You earned +50 Silver Coins and ${picked.second} for completing $newCycles borrowing cycles!"
                        )
                    }
                    batch.update(db.collection("users").document(record.userId), userUpdates)
                    if (targetUser != null && targetUser.houseId.isNotBlank()) {
                        batch.update(
                            db.collection("houses").document(targetUser.houseId),
                            mapOf(
                                "totalPoints" to FieldValue.increment(pointsGain),
                                "weeklyPoints" to FieldValue.increment(pointsGain),
                                "monthlyPoints" to FieldValue.increment(pointsGain),
                                "updatedAt" to FieldValue.serverTimestamp()
                            )
                        )
                    }
                    resultMsg = if (fineInr > 0L) "Returned with ₹$fineInr overdue fine ($overdueDays days)." else "Returned on time! +$pointsGain House Points."
                }
                BorrowStatus.REJECTED -> {
                    if (book != null && record.status == BorrowStatus.APPROVED.name) {
                        batch.update(
                            db.collection("books").document(book.id),
                            mapOf(
                                "availableCopies" to min(book.totalCopies, book.availableCopies + 1L),
                                "reservedCopies" to max(0L, book.reservedCopies - 1L),
                                "updatedAt" to FieldValue.serverTimestamp()
                            )
                        )
                    }
                }
                else -> {}
            }

            batch.update(db.collection("borrow_records").document(record.id), recUpdates)
            batch.set(
                db.collection("audit_logs").document(),
                mapOf(
                    "actorUid" to actorUid,
                    "actorName" to (base.auth.currentUser?.displayName ?: "Librarian"),
                    "action" to "BORROW_${nextStatus.name}",
                    "details" to "${record.userName}: ${record.bookTitle}",
                    "createdAt" to FieldValue.serverTimestamp()
                )
            )
            batch.commit().await()
            Result.success(resultMsg)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, "borrow_records/${record.id}")
            Result.failure(e)
        }
    }

    suspend fun verifyFinePayment(target: UserAccount, amountPaid: Long): Result<Unit> {
        val actorUid = base.requireUserId()
        return try {
            val batch = db.batch()
            batch.update(
                db.collection("users").document(target.authUid),
                mapOf(
                    "fineDueInr" to max(0L, target.fineDueInr - amountPaid),
                    "finePaidInr" to (target.finePaidInr + amountPaid),
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            )
            batch.set(
                db.collection("audit_logs").document(),
                mapOf(
                    "actorUid" to actorUid,
                    "actorName" to (base.auth.currentUser?.displayName ?: "Librarian"),
                    "action" to "VERIFY_FINE_PAYMENT",
                    "details" to "Verified ₹$amountPaid from ${target.displayName} (${target.appUid})",
                    "createdAt" to FieldValue.serverTimestamp()
                )
            )
            batch.commit().await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, "users/${target.authUid}")
            Result.failure(e)
        }
    }

    suspend fun addOrUpdateBook(book: Book): Result<Unit> {
        val actorUid = base.requireUserId()
        val id = book.id.ifBlank { "book_${System.currentTimeMillis()}" }
        return try {
            val batch = db.batch()
            batch.set(
                db.collection("books").document(id),
                mapOf(
                    "title" to book.title.take(160),
                    "author" to book.author.take(120),
                    "isbn" to book.isbn.take(40),
                    "department" to book.department.take(80),
                    "category" to book.category.take(80),
                    "subject" to book.subject,
                    "publicationYear" to book.publicationYear,
                    "language" to book.language,
                    "description" to book.description.take(1000),
                    "coverColorHex" to book.coverColorHex,
                    "shelf" to book.shelf.take(40),
                    "rack" to book.rack.take(40),
                    "floor" to book.floor.take(40),
                    "totalCopies" to book.totalCopies,
                    "availableCopies" to book.availableCopies.coerceAtMost(book.totalCopies),
                    "reservedCopies" to book.reservedCopies,
                    "borrowedCopies" to book.borrowedCopies,
                    "createdAt" to (book.createdAt ?: FieldValue.serverTimestamp()),
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            )
            batch.set(
                db.collection("audit_logs").document(),
                mapOf(
                    "actorUid" to actorUid,
                    "actorName" to (base.auth.currentUser?.displayName ?: "Librarian"),
                    "action" to "UPSERT_BOOK",
                    "details" to book.title,
                    "createdAt" to FieldValue.serverTimestamp()
                )
            )
            batch.commit().await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.WRITE, "books/$id")
            Result.failure(e)
        }
    }

    suspend fun publishAnnouncement(title: String, body: String, category: MessageCategory, targetAudience: String): Result<Unit> {
        base.requireUserId()
        return try {
            db.collection("announcements").document().set(
                mapOf(
                    "title" to title.take(160),
                    "body" to body.take(1500),
                    "category" to category.name,
                    "senderName" to (base.auth.currentUser?.displayName ?: "Academy Council"),
                    "senderRole" to "Official Notice",
                    "messengerAnimal" to category.defaultAnimal.name,
                    "targetAudience" to targetAudience,
                    "createdAt" to FieldValue.serverTimestamp()
                )
            ).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.CREATE, "announcements")
            Result.failure(e)
        }
    }

    suspend fun adminUpdateNormalUserRole(target: UserAccount, newRole: UserRole, newHouseId: String): Result<Unit> {
        val actorUid = base.requireUserId()
        return try {
            val batch = db.batch()
            batch.update(
                db.collection("users").document(target.authUid),
                mapOf("role" to newRole.name, "houseId" to newHouseId, "updatedAt" to FieldValue.serverTimestamp())
            )
            batch.update(
                db.collection("academy_profiles").document(target.authUid),
                mapOf("role" to newRole.name, "houseId" to newHouseId, "updatedAt" to FieldValue.serverTimestamp())
            )
            if (newRole == UserRole.LIBRARIAN) {
                batch.set(db.collection("librarians").document(target.authUid), mapOf("active" to true))
            } else if (newRole == UserRole.ADMIN) {
                batch.set(db.collection("admins").document(target.authUid), mapOf("active" to true))
            }
            batch.set(
                db.collection("audit_logs").document(),
                mapOf(
                    "actorUid" to actorUid,
                    "actorName" to (base.auth.currentUser?.displayName ?: "Admin"),
                    "action" to "UPDATE_ROLE_OR_HOUSE",
                    "details" to "${target.displayName} (${target.appUid}) -> ${newRole.name} / $newHouseId",
                    "createdAt" to FieldValue.serverTimestamp()
                )
            )
            batch.commit().await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, "users/${target.authUid}")
            Result.failure(e)
        }
    }

    suspend fun updateAppConfig(config: AppConfig): Result<Unit> {
        base.requireUserId()
        return try {
            db.collection("app_config").document("global").set(
                mapOf(
                    "maxActiveBorrows" to config.maxActiveBorrows,
                    "borrowDays" to config.borrowDays,
                    "finePerDayInr" to config.finePerDayInr,
                    "babyToTeenXp" to config.babyToTeenXp,
                    "teenToAdultXp" to config.teenToAdultXp,
                    "dailySparLimit" to config.dailySparLimit,
                    "pointsBorrow" to config.pointsBorrow,
                    "pointsOnTimeReturn" to config.pointsOnTimeReturn,
                    "pointsCompletedCycle" to config.pointsCompletedCycle,
                    "pointsReadingVerified" to config.pointsReadingVerified,
                    "pointsFiveStreak" to config.pointsFiveStreak,
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            ).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.WRITE, "app_config/global")
            Result.failure(e)
        }
    }

    // --- SECRET GOD OPERATIONS (PROTECTED BY SERVER RULES & VERIFIED GOD SESSION) ---
    fun observeAllGodGifts(): Flow<List<GodGift>> =
        db.collection("god_gifts")
            .snapshots()
            .map { snap ->
                snap.toObjects(GodGift::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                    .sortedByDescending { it.createdAt ?: Timestamp(0, 0) }
            }

    fun observeGodAuditLogs(): Flow<List<AuditLogEntry>> =
        db.collection("god_audit_logs")
            .snapshots()
            .map { snap ->
                snap.toObjects(AuditLogEntry::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                    .sortedByDescending { it.createdAt ?: Timestamp(0, 0) }
            }

    suspend fun godSendGift(
        recipient: AcademyProfile,
        giftType: GiftType,
        itemId: String,
        itemName: String,
        rarity: PetRarity,
        quantity: Long,
        petCreatureId: Long = 0L,
        petStage: PetStage = PetStage.BABY,
        petStars: Long = 1L,
        namingAllowed: Boolean = true,
        personalMessage: String = ""
    ): Result<String> {
        val actorUid = base.requireUserId()
        val giftRef = db.collection("god_gifts").document()
        val summary = when (giftType) {
            GiftType.PET -> "${petStage.label} $itemName (${petStars}★ ${rarity.label})"
            else -> "${quantity}x $itemName (${rarity.label})"
        }
        return try {
            val batch = db.batch()
            batch.set(
                giftRef,
                mapOf(
                    "recipientUserId" to recipient.authUid,
                    "recipientAppUid" to recipient.appUid,
                    "recipientName" to recipient.displayName,
                    "giftType" to giftType.name,
                    "itemId" to itemId,
                    "itemName" to itemName.take(120),
                    "rarity" to rarity.name,
                    "quantity" to quantity.coerceAtLeast(1L),
                    "petCreatureId" to petCreatureId,
                    "petStage" to petStage.name,
                    "petStars" to petStars.coerceIn(1L, 5L),
                    "namingAllowed" to namingAllowed,
                    "personalMessage" to personalMessage.take(500),
                    "bundleItems" to emptyList<String>(),
                    "status" to "PENDING",
                    "createdAt" to FieldValue.serverTimestamp(),
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            )
            // Send private gift envelope with sender displayed exclusively as "God"
            val msgRef = db.collection("users").document(recipient.authUid).collection("inbox").document()
            batch.set(
                msgRef,
                mapOf(
                    "userId" to recipient.authUid,
                    "category" to MessageCategory.GOD_GIFT.name,
                    "senderName" to "God",
                    "messengerAnimal" to MessengerAnimal.BABY_DRAGON.name,
                    "title" to "A Mysterious Gift from God!",
                    "body" to (personalMessage.ifBlank { "A celestial blessing has arrived for you: $summary." }),
                    "read" to false,
                    "archived" to false,
                    "giftId" to giftRef.id,
                    "giftSummary" to summary,
                    "giftRarity" to rarity.name,
                    "giftClaimed" to false,
                    "createdAt" to FieldValue.serverTimestamp()
                )
            )
            batch.set(
                db.collection("god_audit_logs").document(),
                mapOf(
                    "actorUid" to actorUid,
                    "actorName" to "God",
                    "action" to "SEND_GIFT_${giftType.name}",
                    "details" to "To ${recipient.displayName} (${recipient.appUid}): $summary",
                    "createdAt" to FieldValue.serverTimestamp()
                )
            )
            batch.commit().await()
            Result.success("Gift delivered to ${recipient.displayName} (${recipient.appUid})!")
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.CREATE, giftRef.path)
            Result.failure(e)
        }
    }

    suspend fun godRevokeGift(gift: GodGift): Result<Unit> {
        val actorUid = base.requireUserId()
        if (gift.status != "PENDING") return Result.failure(IllegalStateException("Only PENDING gifts can be revoked."))
        return try {
            val batch = db.batch()
            batch.update(
                db.collection("god_gifts").document(gift.id),
                mapOf("status" to "REVOKED", "updatedAt" to FieldValue.serverTimestamp())
            )
            batch.set(
                db.collection("god_audit_logs").document(),
                mapOf(
                    "actorUid" to actorUid,
                    "actorName" to "God",
                    "action" to "REVOKE_GIFT",
                    "details" to "Revoked ${gift.itemName} from ${gift.recipientAppUid}",
                    "createdAt" to FieldValue.serverTimestamp()
                )
            )
            batch.commit().await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, "god_gifts/${gift.id}")
            Result.failure(e)
        }
    }

    suspend fun godAdjustUserBalances(target: UserAccount, goldDelta: Long, silverDelta: Long, housePointsDelta: Long): Result<Unit> {
        val actorUid = base.requireUserId()
        return try {
            val batch = db.batch()
            batch.update(
                db.collection("users").document(target.authUid),
                mapOf(
                    "goldCoins" to max(0L, target.goldCoins + goldDelta),
                    "silverCoins" to max(0L, target.silverCoins + silverDelta),
                    "housePoints" to max(0L, target.housePoints + housePointsDelta),
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            )
            batch.update(
                db.collection("academy_profiles").document(target.authUid),
                mapOf(
                    "housePoints" to max(0L, target.housePoints + housePointsDelta),
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            )
            batch.set(
                db.collection("god_audit_logs").document(),
                mapOf(
                    "actorUid" to actorUid,
                    "actorName" to "God",
                    "action" to "GLOBAL_BALANCE_OVERRIDE",
                    "details" to "${target.appUid}: Gold $goldDelta, Silver $silverDelta, HousePts $housePointsDelta",
                    "createdAt" to FieldValue.serverTimestamp()
                )
            )
            batch.commit().await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, "users/${target.authUid}")
            Result.failure(e)
        }
    }
}
