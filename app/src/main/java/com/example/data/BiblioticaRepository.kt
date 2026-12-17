package com.example.data

import android.content.Context
import com.example.R
import com.example.model.*
import com.google.firebase.Firebase
import com.google.firebase.Timestamp
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.auth.auth
import com.google.firebase.firestore.DocumentSnapshot
import com.google.firebase.firestore.FieldValue
import com.google.firebase.firestore.FirebaseFirestore
import com.google.firebase.firestore.FirebaseFirestoreException
import com.google.firebase.firestore.snapshots
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.emitAll
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.tasks.await
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import kotlin.math.max
import kotlin.math.min
import kotlin.random.Random

class BiblioticaRepository(
    val db: FirebaseFirestore,
    val auth: FirebaseAuth = Firebase.auth
) {
    constructor(context: Context) : this(
        FirebaseFirestore.getInstance(
            context.applicationContext.getString(R.string.firestore_database_id)
        )
    )

    fun requireUserId(): String =
        auth.currentUser?.uid ?: throw IllegalStateException("User must be signed in with Google.")

    fun todayIso(): String = SimpleDateFormat("yyyy-MM-dd", Locale.US).format(Date())

    fun isVerifiedGodSession(): Boolean {
        val u = auth.currentUser ?: return false
        return u.isEmailVerified && u.email.equals("hariprasath0615@gmail.com", ignoreCase = true)
    }

    fun isInitialSeedLibrarianSession(): Boolean {
        val u = auth.currentUser ?: return false
        return u.isEmailVerified && u.email.equals("mhariprasath26@rgce.edu.in", ignoreCase = true)
    }

    fun isInitialSeedStudentSession(): Boolean {
        val u = auth.currentUser ?: return false
        return u.isEmailVerified && u.email.equals("crazycrack0615@gmail.com", ignoreCase = true)
    }

    fun isInitialSeedAdminSession(): Boolean {
        val u = auth.currentUser ?: return false
        return u.isEmailVerified && u.email.equals("zebraa0627@gmail.com", ignoreCase = true)
    }

    fun isAnyBootstrapAccountSession(): Boolean =
        isVerifiedGodSession() || isInitialSeedLibrarianSession() || isInitialSeedStudentSession() || isInitialSeedAdminSession()

    fun observeIsGodAccount(uid: String): Flow<Boolean> =
        db.collection("god_accounts").document(uid)
            .snapshots()
            .map { snap -> snap.exists() || isVerifiedGodSession() }
            .catch { emit(isVerifiedGodSession()) }

    fun observeUserAccount(uid: String): Flow<UserAccount?> =
        db.collection("users").document(uid)
            .snapshots()
            .map { it.toObject(UserAccount::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE) }

    fun observeOwnedPets(uid: String): Flow<List<OwnedPet>> =
        db.collection("users").document(uid).collection("pets")
            .snapshots()
            .map { it.toObjects(OwnedPet::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE) }

    fun observeInbox(uid: String): Flow<List<InboxMessage>> =
        db.collection("users").document(uid).collection("inbox")
            .snapshots()
            .map { snap ->
                snap.toObjects(InboxMessage::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                    .sortedByDescending { it.createdAt ?: Timestamp(0, 0) }
            }

    fun observeMyPendingGifts(uid: String): Flow<List<GodGift>> =
        db.collection("god_gifts")
            .whereEqualTo("recipientUserId", uid)
            .snapshots()
            .map { snap ->
                snap.toObjects(GodGift::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                    .sortedByDescending { it.createdAt ?: Timestamp(0, 0) }
            }

    fun observeAcademyProfiles(): Flow<List<AcademyProfile>> =
        db.collection("academy_profiles")
            .snapshots()
            .map { it.toObjects(AcademyProfile::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE) }

    fun observeHouses(): Flow<List<House>> =
        db.collection("houses")
            .snapshots()
            .map { snap ->
                val list = snap.toObjects(House::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                list.ifEmpty { BiblioticaSeedData.defaultHouses }.sortedByDescending { it.totalPoints }
            }

    fun observeBooks(): Flow<List<Book>> =
        db.collection("books")
            .snapshots()
            .map { snap ->
                val list = snap.toObjects(Book::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                list.ifEmpty { BiblioticaSeedData.defaultBooks }.sortedBy { it.title }
            }

    fun observeMyBorrowRecords(uid: String): Flow<List<BorrowRecord>> =
        db.collection("borrow_records")
            .whereEqualTo("userId", uid)
            .snapshots()
            .map { snap ->
                snap.toObjects(BorrowRecord::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                    .sortedByDescending { it.createdAt ?: Timestamp(0, 0) }
            }

    fun observeAllBorrowRecords(): Flow<List<BorrowRecord>> =
        db.collection("borrow_records")
            .snapshots()
            .map { snap ->
                snap.toObjects(BorrowRecord::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                    .sortedByDescending { it.createdAt ?: Timestamp(0, 0) }
            }

    fun observeAllUsersForStaff(): Flow<List<UserAccount>> =
        db.collection("users")
            .snapshots()
            .map { snap ->
                snap.toObjects(UserAccount::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                    .sortedBy { it.displayName }
            }

    fun observeAnnouncements(): Flow<List<Announcement>> =
        db.collection("announcements")
            .snapshots()
            .map { snap ->
                snap.toObjects(Announcement::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                    .sortedByDescending { it.createdAt ?: Timestamp(0, 0) }
            }

    fun observeStoreItems(): Flow<List<StoreItem>> =
        db.collection("store_items")
            .snapshots()
            .map { snap ->
                val list = snap.toObjects(StoreItem::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                list.ifEmpty { BiblioticaSeedData.defaultStoreItems }
            }

    fun observeSparringMatches(uid: String): Flow<List<SparringMatch>> =
        db.collection("sparring_matches")
            .whereArrayContains("memberUids", uid)
            .snapshots()
            .map { snap ->
                snap.toObjects(SparringMatch::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                    .sortedByDescending { it.updatedAt ?: it.createdAt ?: Timestamp(0, 0) }
            }

    fun observeDungeonRooms(): Flow<List<DungeonRoom>> =
        db.collection("dungeon_rooms")
            .snapshots()
            .map { snap ->
                snap.toObjects(DungeonRoom::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                    .sortedByDescending { it.updatedAt ?: it.createdAt ?: Timestamp(0, 0) }
            }

    fun observeAssignments(): Flow<List<HouseAssignment>> =
        db.collection("assignments")
            .snapshots()
            .map { snap ->
                val list = snap.toObjects(HouseAssignment::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                list.ifEmpty { BiblioticaSeedData.defaultAssignments }
            }

    fun observeCalendarEvents(): Flow<List<CalendarEvent>> =
        db.collection("calendar_events")
            .snapshots()
            .map { snap ->
                val list = snap.toObjects(CalendarEvent::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                list.ifEmpty { BiblioticaSeedData.defaultEvents }
            }

    fun observeAppConfig(): Flow<AppConfig> =
        db.collection("app_config").document("global")
            .snapshots()
            .map { it.toObject(AppConfig::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE) ?: AppConfig() }

    fun observeAuditLogs(): Flow<List<AuditLogEntry>> =
        db.collection("audit_logs")
            .snapshots()
            .map { snap ->
                snap.toObjects(AuditLogEntry::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                    .sortedByDescending { it.createdAt ?: Timestamp(0, 0) }
            }

    // --- REGISTRATION & UNIQUE IMMUTABLE UID ---
    suspend fun autoBootstrapInitialAccountIfNeeded(): Result<Unit> {
        val u = auth.currentUser ?: return Result.success(Unit)
        if (!isAnyBootstrapAccountSession()) return Result.success(Unit)
        return try {
            val snap = db.collection("users").document(u.uid).get().await()
            val targetRole = when {
                isInitialSeedLibrarianSession() -> UserRole.LIBRARIAN
                isInitialSeedAdminSession() -> UserRole.ADMIN
                else -> UserRole.STUDENT
            }
            val targetHouse = when {
                isVerifiedGodSession() -> "embercrest"
                isInitialSeedLibrarianSession() -> "aetherwing"
                isInitialSeedAdminSession() -> "goldenshade"
                else -> "thornvale"
            }
            if (!snap.exists()) {
                val defaultName = u.displayName?.takeIf { it.isNotBlank() } ?: when {
                    isVerifiedGodSession() -> "Academy Guardian"
                    isInitialSeedLibrarianSession() -> "Head Librarian"
                    isInitialSeedAdminSession() -> "Academy Admin"
                    else -> "Academy Student"
                }
                registerNewUser(
                    displayName = defaultName,
                    department = "Arcane Literature",
                    collegeId = when {
                        isVerifiedGodSession() -> "GOD-001"
                        isInitialSeedLibrarianSession() -> "LIB-0026"
                        isInitialSeedAdminSession() -> "ADM-0627"
                        else -> "STU-0615"
                    },
                    requestedRole = targetRole
                )
            } else {
                val existingRole = snap.getString("role")
                val existingStatus = snap.getString("approvalStatus")
                if (existingRole != targetRole.name || existingStatus != ApprovalStatus.APPROVED.name) {
                    val batch = db.batch()
                    batch.update(
                        db.collection("users").document(u.uid),
                        mapOf(
                            "role" to targetRole.name,
                            "approvalStatus" to ApprovalStatus.APPROVED.name,
                            "houseId" to (snap.getString("houseId")?.takeIf { it.isNotBlank() } ?: targetHouse),
                            "hasInitialEgg" to true,
                            "updatedAt" to FieldValue.serverTimestamp()
                        )
                    )
                    batch.update(
                        db.collection("academy_profiles").document(u.uid),
                        mapOf(
                            "role" to targetRole.name,
                            "approvalStatus" to ApprovalStatus.APPROVED.name,
                            "houseId" to (snap.getString("houseId")?.takeIf { it.isNotBlank() } ?: targetHouse),
                            "updatedAt" to FieldValue.serverTimestamp()
                        )
                    )
                    if (targetRole == UserRole.LIBRARIAN) {
                        batch.set(db.collection("librarians").document(u.uid), mapOf("active" to true))
                    } else if (targetRole == UserRole.ADMIN) {
                        batch.set(db.collection("admins").document(u.uid), mapOf("active" to true))
                    }
                    batch.commit().await()
                }
            }
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.WRITE, "users/${u.uid}")
            Result.failure(e)
        }
    }

    suspend fun registerNewUser(
        displayName: String,
        department: String,
        collegeId: String,
        requestedRole: UserRole
    ): Result<String> {
        val uid = auth.currentUser?.uid ?: return Result.failure(IllegalStateException("Not signed in"))
        val email = auth.currentUser?.email ?: ""
        val isGodOwner = isVerifiedGodSession()
        val isSeedLibrarian = isInitialSeedLibrarianSession()
        val isSeedAdmin = isInitialSeedAdminSession()
        val isSeedStudent = isInitialSeedStudentSession()
        val isPreapproved = isGodOwner || isSeedLibrarian || isSeedAdmin || isSeedStudent
        val safeRole = when {
            isSeedLibrarian -> UserRole.LIBRARIAN
            isSeedAdmin -> UserRole.ADMIN
            isSeedStudent -> UserRole.STUDENT
            requestedRole == UserRole.STAFF -> UserRole.STAFF
            else -> UserRole.STUDENT
        }
        val generatedAppUid = generateUniqueAppUid(uid)
        val path = "users/$uid"
        return try {
            val initialHouse = when {
                isGodOwner -> "embercrest"
                isSeedLibrarian -> "aetherwing"
                isSeedAdmin -> "goldenshade"
                isSeedStudent -> "thornvale"
                else -> ""
            }
            val initialStatus = if (isPreapproved) ApprovalStatus.APPROVED.name else ApprovalStatus.PENDING.name
            val userPayload = mapOf(
                "authUid" to uid,
                "appUid" to generatedAppUid,
                "email" to email,
                "displayName" to displayName.trim().take(80).ifBlank { "Academy Scholar" },
                "department" to department.trim().take(80).ifBlank { "Arcane Literature" },
                "collegeId" to collegeId.trim().take(40).ifBlank { "BIB-${(1000..9999).random()}" },
                "role" to safeRole.name,
                "approvalStatus" to initialStatus,
                "houseId" to initialHouse,
                "housePoints" to 0L,
                "goldCoins" to if (isGodOwner) 120L else 0L,
                "silverCoins" to if (isGodOwner) 250L else 0L,
                "gems" to emptyMap<String, Long>(),
                "inventory" to mapOf("food_normal" to 2L),
                "activeBorrowCount" to 0L,
                "completedBorrowCycles" to 0L,
                "consecOnTimeReturns" to 0L,
                "fineDueInr" to 0L,
                "finePaidInr" to 0L,
                "hasInitialEgg" to isPreapproved,
                "eggHatched" to false,
                "eggTapCount" to 0L,
                "dailyEggTapCount" to 0L,
                "eggTapDays" to 0L,
                "lastEggTapDay" to "",
                "eggReadingDays" to 0L,
                "lastReadingDay" to "",
                "dailyStreak" to 0L,
                "lastDailyClaimDay" to "",
                "sparringWins" to 0L,
                "sparringLosses" to 0L,
                "sparringRating" to 1000L,
                "dailySparCount" to 0L,
                "lastSparDay" to "",
                "dungeonVictories" to 0L,
                "avatarId" to "scholar_owl",
                "avatarFrame" to "frame_lavender",
                "createdAt" to FieldValue.serverTimestamp(),
                "updatedAt" to FieldValue.serverTimestamp()
            )
            val publicPayload = mapOf(
                "authUid" to uid,
                "appUid" to generatedAppUid,
                "displayName" to displayName.trim().take(80).ifBlank { "Academy Scholar" },
                "department" to department.trim().take(80).ifBlank { "Arcane Literature" },
                "role" to safeRole.name,
                "approvalStatus" to initialStatus,
                "houseId" to initialHouse,
                "housePoints" to 0L,
                "sparringWins" to 0L,
                "sparringRating" to 1000L,
                "dungeonVictories" to 0L,
                "activePetName" to "",
                "activeCreatureId" to 0L,
                "activePetStage" to PetStage.BABY.name,
                "activePetStars" to 1L,
                "activePetPower" to 10L,
                "activePetDefence" to 10L,
                "avatarFrame" to "frame_lavender",
                "updatedAt" to FieldValue.serverTimestamp()
            )
            val batch = db.batch()
            batch.set(db.collection("users").document(uid), userPayload)
            batch.set(db.collection("academy_profiles").document(uid), publicPayload)
            if (isSeedLibrarian) {
                batch.set(db.collection("librarians").document(uid), mapOf("active" to true))
            } else if (isSeedAdmin) {
                batch.set(db.collection("admins").document(uid), mapOf("active" to true))
            }
            batch.commit().await()

            if (isGodOwner || isSeedLibrarian || isSeedAdmin) {
                seedAcademyCatalogIfNeeded()
            } else if (isSeedStudent) {
                ensureDefaultHousesSeeded()
            }
            if (isPreapproved) {
                sendInboxMessage(
                    targetUid = uid,
                    category = MessageCategory.APP_UPDATE,
                    senderName = "Bibliotica Council",
                    animal = MessengerAnimal.OWL,
                    title = "Welcome to Bibliotica, Scholar!",
                    body = "Your Magical Monster Egg awaits in the Pet Sanctuary. Tap it up to 20 times a day until 140 taps to hatch!"
                )
            }
            Result.success(generatedAppUid)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.CREATE, path)
            Result.failure(e)
        }
    }

    suspend fun ensureDefaultHousesSeeded() {
        try {
            val housesSnap = db.collection("houses").limit(1).get().await()
            if (housesSnap.isEmpty) {
                val batch = db.batch()
                BiblioticaSeedData.defaultHouses.forEach { h ->
                    batch.set(
                        db.collection("houses").document(h.id),
                        mapOf(
                            "name" to h.name,
                            "motto" to h.motto,
                            "description" to h.description,
                            "colorHex" to h.colorHex,
                            "emblem" to h.emblem,
                            "totalPoints" to h.totalPoints,
                            "weeklyPoints" to h.weeklyPoints,
                            "monthlyPoints" to h.monthlyPoints,
                            "memberCount" to if (h.id == "thornvale" || h.id == "embercrest") 1L else h.memberCount,
                            "updatedAt" to FieldValue.serverTimestamp()
                        )
                    )
                }
                batch.commit().await()
            }
        } catch (e: CancellationException) {
            throw e
        } catch (_: Exception) {
            // Non-fatal if already seeded concurrently
        }
    }

    private fun generateUniqueAppUid(authUid: String): String {
        val hash = authUid.hashCode().let { if (it < 0) -it else it }
        val suffix = ((hash % 899999) + 100000).toString()
        val rand = Random.nextInt(10, 99)
        return "BIB-$suffix$rand"
    }

    suspend fun seedAcademyCatalogIfNeeded(): Result<Unit> {
        return try {
            val housesSnap = db.collection("houses").limit(1).get().await()
            if (housesSnap.isEmpty) {
                val batch = db.batch()
                BiblioticaSeedData.defaultHouses.forEach { h ->
                    batch.set(
                        db.collection("houses").document(h.id),
                        mapOf(
                            "name" to h.name,
                            "motto" to h.motto,
                            "description" to h.description,
                            "colorHex" to h.colorHex,
                            "emblem" to h.emblem,
                            "totalPoints" to h.totalPoints,
                            "weeklyPoints" to h.weeklyPoints,
                            "monthlyPoints" to h.monthlyPoints,
                            "memberCount" to h.memberCount,
                            "updatedAt" to FieldValue.serverTimestamp()
                        )
                    )
                }
                BiblioticaSeedData.defaultBooks.forEach { b ->
                    batch.set(
                        db.collection("books").document(b.id),
                        mapOf(
                            "title" to b.title,
                            "author" to b.author,
                            "isbn" to b.isbn,
                            "department" to b.department,
                            "category" to b.category,
                            "subject" to b.subject,
                            "publicationYear" to b.publicationYear,
                            "language" to b.language,
                            "description" to b.description,
                            "coverColorHex" to b.coverColorHex,
                            "shelf" to b.shelf,
                            "rack" to b.rack,
                            "floor" to b.floor,
                            "totalCopies" to b.totalCopies,
                            "availableCopies" to b.availableCopies,
                            "reservedCopies" to b.reservedCopies,
                            "borrowedCopies" to b.borrowedCopies,
                            "createdAt" to FieldValue.serverTimestamp(),
                            "updatedAt" to FieldValue.serverTimestamp()
                        )
                    )
                }
                BiblioticaSeedData.defaultStoreItems.forEach { s ->
                    batch.set(
                        db.collection("store_items").document(s.id),
                        mapOf(
                            "name" to s.name,
                            "category" to s.category,
                            "description" to s.description,
                            "rarity" to s.rarity,
                            "goldCost" to s.goldCost,
                            "silverCost" to s.silverCost,
                            "gemType" to s.gemType,
                            "gemCost" to s.gemCost,
                            "stock" to s.stock,
                            "effectType" to s.effectType,
                            "effectValue" to s.effectValue,
                            "enabled" to s.enabled,
                            "updatedAt" to FieldValue.serverTimestamp()
                        )
                    )
                }
                BiblioticaSeedData.defaultAssignments.forEach { a ->
                    batch.set(
                        db.collection("assignments").document(a.id),
                        mapOf(
                            "title" to a.title,
                            "description" to a.description,
                            "assignmentType" to a.assignmentType,
                            "houseId" to a.houseId,
                            "pointsReward" to a.pointsReward,
                            "dueDateLabel" to a.dueDateLabel,
                            "active" to a.active,
                            "createdAt" to FieldValue.serverTimestamp()
                        )
                    )
                }
                BiblioticaSeedData.defaultEvents.forEach { ev ->
                    batch.set(
                        db.collection("calendar_events").document(ev.id),
                        mapOf(
                            "title" to ev.title,
                            "description" to ev.description,
                            "category" to ev.category,
                            "dateIso" to ev.dateIso,
                            "timeLabel" to ev.timeLabel,
                            "createdAt" to FieldValue.serverTimestamp()
                        )
                    )
                }
                val cfg = AppConfig()
                batch.set(
                    db.collection("app_config").document("global"),
                    mapOf(
                        "maxActiveBorrows" to cfg.maxActiveBorrows,
                        "borrowDays" to cfg.borrowDays,
                        "finePerDayInr" to cfg.finePerDayInr,
                        "babyToTeenXp" to cfg.babyToTeenXp,
                        "teenToAdultXp" to cfg.teenToAdultXp,
                        "dailySparLimit" to cfg.dailySparLimit,
                        "pointsBorrow" to cfg.pointsBorrow,
                        "pointsOnTimeReturn" to cfg.pointsOnTimeReturn,
                        "pointsCompletedCycle" to cfg.pointsCompletedCycle,
                        "pointsReadingVerified" to cfg.pointsReadingVerified,
                        "pointsFiveStreak" to cfg.pointsFiveStreak,
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                )
                batch.commit().await()
            }
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.WRITE, "seed_catalog")
            Result.failure(e)
        }
    }

    suspend fun sendInboxMessage(
        targetUid: String,
        category: MessageCategory,
        senderName: String,
        animal: MessengerAnimal,
        title: String,
        body: String,
        giftId: String? = null,
        giftSummary: String? = null,
        giftRarity: String? = null
    ): Result<Unit> {
        val msgRef = db.collection("users").document(targetUid).collection("inbox").document()
        return try {
            val payload = mapOf(
                "userId" to targetUid,
                "category" to category.name,
                "senderName" to senderName.take(80),
                "messengerAnimal" to animal.name,
                "title" to title.take(160),
                "body" to body.take(1500),
                "read" to false,
                "archived" to false,
                "giftId" to giftId,
                "giftSummary" to giftSummary,
                "giftRarity" to giftRarity,
                "giftClaimed" to if (giftId != null) false else null,
                "createdAt" to FieldValue.serverTimestamp()
            ).filterValues { it != null } as Map<String, Any>
            msgRef.set(payload).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.CREATE, msgRef.path)
            Result.failure(e)
        }
    }

    // --- LIBRARY BORROWING WORKFLOW (MAX 5 ACTIVE, 15 DAYS, ₹5/DAY FINE, 3-BOOK MILESTONE) ---
    suspend fun requestBorrowBook(user: UserAccount, book: Book, maxLimit: Long): Result<Unit> {
        val uid = requireUserId()
        if (user.approvalEnum() != ApprovalStatus.APPROVED) {
            return Result.failure(IllegalStateException("Your account is still pending librarian verification."))
        }
        if (user.activeBorrowCount >= maxLimit) {
            return Result.failure(IllegalStateException("Borrowing limit reached (${user.activeBorrowCount} / $maxLimit active books). Return a book before requesting another."))
        }
        if (book.availableCopies <= 0L) {
            return Result.failure(IllegalStateException("No copies currently available. Join the Notify Me queue!"))
        }
        val recRef = db.collection("borrow_records").document()
        return try {
            val payload = mapOf(
                "userId" to uid,
                "userAppUid" to user.appUid,
                "userName" to user.displayName,
                "bookId" to book.id,
                "bookTitle" to book.title,
                "copyCode" to "CP-${book.isbn.takeLast(4)}-${(10..99).random()}",
                "status" to BorrowStatus.REQUESTED.name,
                "fineAmountInr" to 0L,
                "finePaid" to false,
                "milestoneCounted" to false,
                "requestedAt" to FieldValue.serverTimestamp(),
                "createdAt" to FieldValue.serverTimestamp(),
                "updatedAt" to FieldValue.serverTimestamp()
            )
            recRef.set(payload).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.CREATE, recRef.path)
            Result.failure(e)
        }
    }

    suspend fun joinBookWaitlist(user: UserAccount, book: Book): Result<Unit> {
        val uid = requireUserId()
        val waitRef = db.collection("book_waitlist").document("${book.id}_$uid")
        return try {
            waitRef.set(
                mapOf(
                    "userId" to uid,
                    "userName" to user.displayName,
                    "bookId" to book.id,
                    "bookTitle" to book.title,
                    "notified" to false,
                    "createdAt" to FieldValue.serverTimestamp()
                )
            ).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.CREATE, waitRef.path)
            Result.failure(e)
        }
    }

    // --- EGG HATCHING (TAPPING ONLY: MAX 20/DAY, HATCHES AT 140 TAPS) ---
    suspend fun tapEgg(user: UserAccount): Result<String> {
        val uid = requireUserId()
        if (user.eggHatched) return Result.failure(IllegalStateException("Your initial egg has already hatched!"))
        if (user.eggTapCount >= 140L) {
            return Result.failure(IllegalStateException("Your egg has reached 140 taps and is ready to hatch!"))
        }
        val today = todayIso()
        val currentTodayTaps = if (user.lastEggTapDay == today) user.dailyEggTapCount else 0L
        if (currentTodayTaps >= 20L) {
            return Result.failure(IllegalStateException("Daily tap limit reached (20 / 20 today). Come back tomorrow!"))
        }
        val newTodayTaps = currentTodayTaps + 1L
        val newTapCount = user.eggTapCount + 1L
        val newTapDays = if (user.lastEggTapDay == today) user.eggTapDays else user.eggTapDays + 1L
        return try {
            db.collection("users").document(uid).update(
                mapOf(
                    "eggTapCount" to newTapCount,
                    "dailyEggTapCount" to newTodayTaps,
                    "eggTapDays" to newTapDays,
                    "lastEggTapDay" to today,
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            ).await()
            Result.success("Tap $newTapCount / 140 recorded! ($newTodayTaps / 20 today)")
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, "users/$uid")
            Result.failure(e)
        }
    }

    suspend fun logVerifiedReadingSession(user: UserAccount, activePet: OwnedPet?): Result<String> {
        val uid = requireUserId()
        val today = todayIso()
        val newReadDays = if (user.lastReadingDay == today) user.eggReadingDays else user.eggReadingDays + 1L
        return try {
            val batch = db.batch()
            batch.update(
                db.collection("users").document(uid),
                mapOf(
                    "eggReadingDays" to newReadDays,
                    "lastReadingDay" to today,
                    "housePoints" to FieldValue.increment(20L),
                    "silverCoins" to FieldValue.increment(15L),
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            )
            if (user.houseId.isNotBlank()) {
                batch.update(
                    db.collection("houses").document(user.houseId),
                    mapOf(
                        "totalPoints" to FieldValue.increment(20L),
                        "weeklyPoints" to FieldValue.increment(20L),
                        "monthlyPoints" to FieldValue.increment(20L),
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                )
            }
            if (activePet != null && activePet.hp > 0) {
                val newHp = min(100L, activePet.hp + 10L)
                val newXp = activePet.xp + 25L
                val updated = computeProgression(activePet, newXp, newHp, activePet.energy)
                batch.update(
                    db.collection("users").document(uid).collection("pets").document(activePet.id),
                    updated
                )
            }
            batch.commit().await()
            Result.success("Reading session verified! +20 House Points, +15 Silver, +10 Pet HP & +25 XP.")
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, "users/$uid")
            Result.failure(e)
        }
    }

    suspend fun hatchInitialEgg(user: UserAccount, speciesId: Int, nickname: String, overrideReady: Boolean = false): Result<OwnedPet> {
        val uid = requireUserId()
        if (user.eggHatched) return Result.failure(IllegalStateException("Normal users can hatch only their initial egg."))
        val tapReady = user.eggTapCount >= 140L
        if (!overrideReady && !tapReady) {
            return Result.failure(IllegalStateException("Your egg needs 140 taps (max 20 taps per day) before it can hatch."))
        }
        val species = CreatureCatalog.getById(speciesId)
        val cleanNick = nickname.trim().take(40).ifBlank { species.name }
        val petRef = db.collection("users").document(uid).collection("pets").document("starter_pet")
        return try {
            val petMap = mapOf(
                "userId" to uid,
                "creatureId" to species.id.toLong(),
                "speciesName" to species.name,
                "nickname" to cleanNick,
                "category" to species.category.name,
                "rarity" to species.rarity.name,
                "stage" to PetStage.BABY.name,
                "stars" to 1L,
                "hp" to 100L,
                "energy" to 100L,
                "power" to species.basePower.toLong(),
                "defence" to species.baseDefence.toLong(),
                "xp" to 0L,
                "activeCompanion" to true,
                "giftOrigin" to "",
                "namingAllowed" to true,
                "abilityName" to species.signatureAbility,
                "lastHpCalcAt" to FieldValue.serverTimestamp(),
                "createdAt" to FieldValue.serverTimestamp(),
                "updatedAt" to FieldValue.serverTimestamp()
            )
            val batch = db.batch()
            batch.set(petRef, petMap)
            batch.update(
                db.collection("users").document(uid),
                mapOf("eggHatched" to true, "updatedAt" to FieldValue.serverTimestamp())
            )
            batch.update(
                db.collection("academy_profiles").document(uid),
                mapOf(
                    "activePetName" to cleanNick,
                    "activeCreatureId" to species.id.toLong(),
                    "activePetStage" to PetStage.BABY.name,
                    "activePetStars" to 1L,
                    "activePetPower" to species.basePower.toLong(),
                    "activePetDefence" to species.baseDefence.toLong(),
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            )
            batch.commit().await()
            Result.success(
                OwnedPet(
                    id = "starter_pet",
                    userId = uid,
                    creatureId = species.id.toLong(),
                    speciesName = species.name,
                    nickname = cleanNick,
                    category = species.category.name,
                    rarity = species.rarity.name,
                    stage = PetStage.BABY.name,
                    stars = 1L,
                    hp = 100L,
                    energy = 100L,
                    power = species.basePower.toLong(),
                    defence = species.baseDefence.toLong(),
                    xp = 0L,
                    activeCompanion = true,
                    abilityName = species.signatureAbility
                )
            )
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.CREATE, petRef.path)
            Result.failure(e)
        }
    }

    suspend fun switchActivePet(allPets: List<OwnedPet>, targetPet: OwnedPet): Result<Unit> {
        val uid = requireUserId()
        return try {
            val batch = db.batch()
            allPets.forEach { pet ->
                val isTarget = pet.id == targetPet.id
                if (pet.activeCompanion != isTarget) {
                    batch.update(
                        db.collection("users").document(uid).collection("pets").document(pet.id),
                        mapOf("activeCompanion" to isTarget, "updatedAt" to FieldValue.serverTimestamp())
                    )
                }
            }
            batch.update(
                db.collection("academy_profiles").document(uid),
                mapOf(
                    "activePetName" to targetPet.nickname,
                    "activeCreatureId" to targetPet.creatureId,
                    "activePetStage" to targetPet.stage,
                    "activePetStars" to targetPet.stars,
                    "activePetPower" to targetPet.power,
                    "activePetDefence" to targetPet.defence,
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            )
            batch.commit().await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, "users/$uid/pets")
            Result.failure(e)
        }
    }

    suspend fun renamePet(pet: OwnedPet, newName: String): Result<Unit> {
        val uid = requireUserId()
        val clean = newName.trim().take(40)
        if (clean.isEmpty()) return Result.failure(IllegalArgumentException("Name cannot be empty"))
        return try {
            val batch = db.batch()
            batch.update(
                db.collection("users").document(uid).collection("pets").document(pet.id),
                mapOf("nickname" to clean, "updatedAt" to FieldValue.serverTimestamp())
            )
            if (pet.activeCompanion) {
                batch.update(
                    db.collection("academy_profiles").document(uid),
                    mapOf("activePetName" to clean, "updatedAt" to FieldValue.serverTimestamp())
                )
            }
            batch.commit().await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, "users/$uid/pets/${pet.id}")
            Result.failure(e)
        }
    }

    suspend fun useConsumableOnPet(user: UserAccount, pet: OwnedPet, itemId: String): Result<String> {
        val uid = requireUserId()
        val ownedQty = user.inventory[itemId] ?: 0L
        if (ownedQty <= 0L) return Result.failure(IllegalStateException("You don't have any left in your vault!"))
        if (pet.hp <= 0L && itemId != "antidote_elixir") {
            return Result.failure(IllegalStateException("Pet is in Zombie condition! Use a Phoenix Tear Antidote with a recent book issuance & reading session to restore 50 HP."))
        }

        val newInv = user.inventory.toMutableMap()
        if (ownedQty <= 1L) newInv.remove(itemId) else newInv[itemId] = ownedQty - 1L

        var newHp = pet.hp
        var newEnergy = pet.energy
        var newXp = pet.xp
        var newPower = pet.power
        var newDef = pet.defence
        var msg = ""

        when (itemId) {
            "food_normal" -> {
                newHp = min(100L, pet.hp + 10L)
                newEnergy = min(100L, pet.energy + 10L)
                msg = "${pet.nickname} munched Starberry Biscuits! +10 HP & +10 Energy."
            }
            "food_premium" -> {
                newHp = min(100L, pet.hp + 20L)
                newEnergy = min(100L, pet.energy + 25L)
                msg = "${pet.nickname} loved the Golden Honey Feast! +20 HP & +25 Energy."
            }
            "potion_healing" -> {
                newHp = min(100L, pet.hp + 30L)
                msg = "Rosewater Potion healed ${pet.nickname} (+30 HP)!"
            }
            "potion_energy" -> {
                newEnergy = min(100L, pet.energy + 40L)
                msg = "Aether Dew refreshed ${pet.nickname} (+40 Energy)!"
            }
            "potion_growth", "creature_token" -> {
                val gain = if (itemId == "creature_token") 100L else 60L
                newXp += gain
                msg = "${pet.nickname} absorbed +$gain XP!"
            }
            "potion_power" -> {
                newPower += 4L
                msg = "${pet.nickname}'s Power permanently rose by +4!"
            }
            "potion_defence" -> {
                newDef += 4L
                msg = "${pet.nickname}'s Defence permanently rose by +4!"
            }
            "potion_dungeon" -> {
                newHp = min(100L, pet.hp + 50L)
                newEnergy = min(100L, pet.energy + 50L)
                msg = "Dungeon Tonic restored ${pet.nickname} (+50 HP & Energy)!"
            }
            "antidote_elixir" -> {
                if (pet.hp > 0L) {
                    newHp = min(100L, pet.hp + 50L)
                    msg = "Antidote purified ${pet.nickname} (+50 HP)!"
                } else {
                    if (user.lastBookIssuedAt == null || user.lastReadingDay.isBlank()) {
                        return Result.failure(IllegalStateException("Zombie recovery requires a physical book issuance AND a verified reading session before consuming Antidote."))
                    }
                    newHp = 50L
                    newEnergy = 60L
                    msg = "${pet.nickname} recovered from Zombie state to 50 HP!"
                }
            }
            "accessory_crown" -> {
                newPower += 2L
                newDef += 2L
                msg = "${pet.nickname} equipped the Velvet Scholar Ribbon (+2 PWR, +2 DEF)!"
            }
            else -> return Result.failure(IllegalArgumentException("Item cannot be applied to pet directly."))
        }

        return try {
            val petUpdates = computeProgression(
                pet.copy(power = newPower, defence = newDef),
                newXp,
                newHp,
                newEnergy
            ).toMutableMap()
            if (itemId == "accessory_crown") {
                petUpdates["accessoryId"] = "accessory_crown"
            }
            val batch = db.batch()
            batch.update(
                db.collection("users").document(uid),
                mapOf("inventory" to newInv, "updatedAt" to FieldValue.serverTimestamp())
            )
            batch.update(
                db.collection("users").document(uid).collection("pets").document(pet.id),
                petUpdates
            )
            if (pet.activeCompanion) {
                batch.update(
                    db.collection("academy_profiles").document(uid),
                    mapOf(
                        "activePetStage" to (petUpdates["stage"] ?: pet.stage),
                        "activePetStars" to (petUpdates["stars"] ?: pet.stars),
                        "activePetPower" to (petUpdates["power"] ?: pet.power),
                        "activePetDefence" to (petUpdates["defence"] ?: pet.defence),
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                )
            }
            batch.commit().await()
            Result.success(msg)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, "users/$uid/pets/${pet.id}")
            Result.failure(e)
        }
    }

    fun computeProgression(pet: OwnedPet, newXp: Long, newHp: Long, newEnergy: Long): Map<String, Any> {
        val stage = when {
            newXp >= 350L || pet.stage == PetStage.ADULT.name -> PetStage.ADULT
            newXp >= 120L || pet.stage == PetStage.TEEN.name -> PetStage.TEEN
            else -> PetStage.BABY
        }
        val stageBonusPwr = if (stage.name != pet.stage) 8L else 0L
        val stageBonusDef = if (stage.name != pet.stage) 6L else 0L
        val nextPower = pet.power + stageBonusPwr
        val nextDef = pet.defence + stageBonusDef

        val stars = when (stage) {
            PetStage.BABY -> 1L
            PetStage.TEEN -> if (nextPower >= 24L || newXp >= 220L) 3L else 2L
            PetStage.ADULT -> if (nextPower >= 40L || newXp >= 600L) 5L else 4L
        }.coerceAtLeast(pet.stars).coerceAtMost(5L)

        return mapOf(
            "hp" to newHp.coerceIn(0L, 100L),
            "energy" to newEnergy.coerceIn(0L, 100L),
            "xp" to newXp,
            "stage" to stage.name,
            "stars" to stars,
            "power" to nextPower,
            "defence" to nextDef,
            "updatedAt" to FieldValue.serverTimestamp()
        )
    }

    suspend fun syncElapsedPetHpDecay(user: UserAccount, pet: OwnedPet): Result<Unit> {
        val uid = requireUserId()
        val refTime = pet.lastHpCalcAt ?: user.lastBookIssuedAt ?: return Result.success(Unit)
        val elapsedDays = ((System.currentTimeMillis() - refTime.toDate().time) / 86_400_000L)
        if (elapsedDays < 4L || pet.hp <= 0L) return Result.success(Unit)
        val periods = (elapsedDays - 2L) / 2L
        if (periods <= 0L) return Result.success(Unit)
        val newHp = max(0L, pet.hp - periods * 10L)
        if (newHp == pet.hp) return Result.success(Unit)
        return try {
            db.collection("users").document(uid).collection("pets").document(pet.id).update(
                mapOf(
                    "hp" to newHp,
                    "lastHpCalcAt" to FieldValue.serverTimestamp(),
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            ).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, "users/$uid/pets/${pet.id}")
            Result.failure(e)
        }
    }
}
