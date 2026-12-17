package com.example.viewmodel

import android.util.Log
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.data.BiblioticaArenaAndGodRepo
import com.example.data.BiblioticaRepository
import com.example.model.*
import com.google.firebase.firestore.FirebaseFirestoreException
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.*
import kotlinx.coroutines.launch

@OptIn(ExperimentalCoroutinesApi::class)
class BiblioticaViewModel(
    val repo: BiblioticaRepository,
    val arenaRepo: BiblioticaArenaAndGodRepo,
    val currentUserId: String
) : ViewModel() {

    private val _bannerMessage = MutableStateFlow<Pair<Boolean, String>?>(null)
    val bannerMessage: StateFlow<Pair<Boolean, String>?> = _bannerMessage.asStateFlow()

    private val _favouriteCreatures = MutableStateFlow<Set<Int>>(setOf(1, 7, 25))
    val favouriteCreatures: StateFlow<Set<Int>> = _favouriteCreatures.asStateFlow()

    val isVerifiedGod: StateFlow<Boolean> = repo.observeIsGodAccount(currentUserId)
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000L), repo.isVerifiedGodSession())

    val userState: StateFlow<UiState<UserAccount?>> = repo.observeUserAccount(currentUserId)
        .map<UserAccount?, UiState<UserAccount?>> { UiState.Success(it) }
        .catch { err ->
            val fs = unwrapFirestore(err) ?: if (err is CancellationException) throw err else err
            Log.w(TAG, "Error observing user", fs)
            emit(UiState.Error(fs.message ?: "Unable to load scholar profile"))
        }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000L), UiState.Loading)

    val pets: StateFlow<List<OwnedPet>> = repo.observeOwnedPets(currentUserId)
        .catch { err -> if (unwrapFirestore(err) == null && err is CancellationException) throw err }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000L), emptyList())

    val inbox: StateFlow<List<InboxMessage>> = repo.observeInbox(currentUserId)
        .catch { err -> if (unwrapFirestore(err) == null && err is CancellationException) throw err }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000L), emptyList())

    val myGodGifts: StateFlow<List<GodGift>> = repo.observeMyPendingGifts(currentUserId)
        .catch { err -> if (unwrapFirestore(err) == null && err is CancellationException) throw err }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000L), emptyList())

    val houses: StateFlow<List<House>> = repo.observeHouses()
        .catch { err -> if (unwrapFirestore(err) == null && err is CancellationException) throw err }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000L), emptyList())

    val academyProfiles: StateFlow<List<AcademyProfile>> = repo.observeAcademyProfiles()
        .catch { err -> if (unwrapFirestore(err) == null && err is CancellationException) throw err }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000L), emptyList())

    val books: StateFlow<List<Book>> = repo.observeBooks()
        .catch { err -> if (unwrapFirestore(err) == null && err is CancellationException) throw err }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000L), emptyList())

    val myBorrows: StateFlow<List<BorrowRecord>> = repo.observeMyBorrowRecords(currentUserId)
        .catch { err -> if (unwrapFirestore(err) == null && err is CancellationException) throw err }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000L), emptyList())

    val announcements: StateFlow<List<Announcement>> = repo.observeAnnouncements()
        .catch { err -> if (unwrapFirestore(err) == null && err is CancellationException) throw err }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000L), emptyList())

    val storeItems: StateFlow<List<StoreItem>> = repo.observeStoreItems()
        .catch { err -> if (unwrapFirestore(err) == null && err is CancellationException) throw err }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000L), emptyList())

    val sparringMatches: StateFlow<List<SparringMatch>> = repo.observeSparringMatches(currentUserId)
        .catch { err -> if (unwrapFirestore(err) == null && err is CancellationException) throw err }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000L), emptyList())

    val dungeonRooms: StateFlow<List<DungeonRoom>> = repo.observeDungeonRooms()
        .catch { err -> if (unwrapFirestore(err) == null && err is CancellationException) throw err }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000L), emptyList())

    val assignments: StateFlow<List<HouseAssignment>> = repo.observeAssignments()
        .catch { err -> if (unwrapFirestore(err) == null && err is CancellationException) throw err }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000L), emptyList())

    val calendarEvents: StateFlow<List<CalendarEvent>> = repo.observeCalendarEvents()
        .catch { err -> if (unwrapFirestore(err) == null && err is CancellationException) throw err }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000L), emptyList())

    val appConfig: StateFlow<AppConfig> = repo.observeAppConfig()
        .catch { err -> if (unwrapFirestore(err) == null && err is CancellationException) throw err }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000L), AppConfig())

    private val isPrivilegedStaffFlow: Flow<Boolean> = combine(userState, isVerifiedGod) { uState, god ->
        val role = (uState as? UiState.Success)?.data?.roleEnum()
        god || role == UserRole.LIBRARIAN || role == UserRole.ADMIN
    }.distinctUntilChanged()

    val staffAllUsers: StateFlow<List<UserAccount>> = isPrivilegedStaffFlow
        .flatMapLatest { allowed ->
            if (allowed) repo.observeAllUsersForStaff().catch { emit(emptyList()) } else flowOf(emptyList())
        }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000L), emptyList())

    val staffAllBorrows: StateFlow<List<BorrowRecord>> = isPrivilegedStaffFlow
        .flatMapLatest { allowed ->
            if (allowed) repo.observeAllBorrowRecords().catch { emit(emptyList()) } else flowOf(emptyList())
        }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000L), emptyList())

    val auditLogs: StateFlow<List<AuditLogEntry>> = isPrivilegedStaffFlow
        .flatMapLatest { allowed ->
            if (allowed) repo.observeAuditLogs().catch { emit(emptyList()) } else flowOf(emptyList())
        }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000L), emptyList())

    // Strictly isolated Secret God streams (NEVER subscribed for normal or Admin users)
    val godAllGifts: StateFlow<List<GodGift>> = isVerifiedGod
        .flatMapLatest { god ->
            if (god) arenaRepo.observeAllGodGifts().catch { emit(emptyList()) } else flowOf(emptyList())
        }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000L), emptyList())

    val godAuditLogs: StateFlow<List<AuditLogEntry>> = isVerifiedGod
        .flatMapLatest { god ->
            if (god) arenaRepo.observeGodAuditLogs().catch { emit(emptyList()) } else flowOf(emptyList())
        }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000L), emptyList())

    fun dismissBanner() {
        _bannerMessage.value = null
    }

    fun showBanner(success: Boolean, text: String) {
        _bannerMessage.value = success to text
    }

    fun toggleFavouriteCreature(id: Int) {
        _favouriteCreatures.update { set ->
            if (id in set) set - id else set + id
        }
    }

    fun runAction(block: suspend () -> Result<Any>, successFallback: String = "Done!") {
        viewModelScope.launch {
            val res = block()
            res.onSuccess { value ->
                val msg = (value as? String)?.takeIf { it.isNotBlank() } ?: successFallback
                _bannerMessage.value = true to msg
            }.onFailure { err ->
                _bannerMessage.value = false to (err.localizedMessage ?: "Action failed")
            }
        }
    }

    private fun unwrapFirestore(err: Throwable): FirebaseFirestoreException? =
        generateSequence(err) { it.cause }.filterIsInstance<FirebaseFirestoreException>().firstOrNull()

    private companion object {
        const val TAG = "BiblioticaVM"
    }
}
