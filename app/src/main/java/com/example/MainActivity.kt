package com.example

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.BackHandler
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Menu
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.credentials.CredentialManager
import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import com.example.data.BiblioticaArenaAndGodRepo
import com.example.data.BiblioticaRepository
import com.example.data.ThemePrefs
import com.example.model.*
import com.example.ui.components.EmptyStateRpg
import com.example.ui.components.MessengerAnimalIllustration
import com.example.ui.components.RpgButton
import com.example.ui.components.RpgCard
import com.example.ui.screens.*
import com.example.ui.theme.BiblioticaTheme
import com.example.ui.theme.ConditionActive
import com.example.ui.theme.MutedGold
import com.example.viewmodel.BiblioticaViewModel
import com.google.firebase.Firebase
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.auth.FirebaseUser
import com.google.firebase.auth.auth
import kotlinx.coroutines.channels.awaitClose
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.callbackFlow
import kotlinx.coroutines.launch

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        setContent {
            val context = LocalContext.current
            val prefs = remember { ThemePrefs(context.applicationContext) }
            val systemDark = isSystemInDarkTheme()
            val darkPref by prefs.darkThemeFlow.collectAsStateWithLifecycle(initialValue = null)
            val reducedMotion by prefs.reducedMotionFlow.collectAsStateWithLifecycle(initialValue = false)
            val useDark = darkPref ?: systemDark
            val scope = rememberCoroutineScope()

            BiblioticaTheme(darkTheme = useDark, reducedMotion = reducedMotion) {
                BiblioticaRootApp(
                    darkTheme = useDark,
                    reducedMotion = reducedMotion,
                    onToggleTheme = { scope.launch { prefs.setDarkTheme(!useDark) } },
                    onToggleReducedMotion = { scope.launch { prefs.setReducedMotion(!reducedMotion) } }
                )
            }
        }
    }
}

private fun FirebaseAuth.authStateFlow(): Flow<FirebaseUser?> = callbackFlow {
    val listener = FirebaseAuth.AuthStateListener { trySend(it.currentUser) }
    addAuthStateListener(listener)
    awaitClose { removeAuthStateListener(listener) }
}

@Composable
private fun BiblioticaRootApp(
    darkTheme: Boolean,
    reducedMotion: Boolean,
    onToggleTheme: () -> Unit,
    onToggleReducedMotion: () -> Unit
) {
    val auth = remember { Firebase.auth }
    val currentUser by auth.authStateFlow().collectAsStateWithLifecycle(initialValue = auth.currentUser)

    val user = currentUser
    if (user == null) {
        AuthScreen(onAuthSuccess = {})
        return
    }

    key(user.uid) {
        val context = LocalContext.current
        val repo = remember(user.uid) { BiblioticaRepository(context.applicationContext) }
        val arenaRepo = remember(user.uid) { BiblioticaArenaAndGodRepo(repo) }
        val vm: BiblioticaViewModel = viewModel(
            key = user.uid,
            factory = object : ViewModelProvider.Factory {
                @Suppress("UNCHECKED_CAST")
                override fun <T : ViewModel> create(modelClass: Class<T>): T {
                    return BiblioticaViewModel(repo, arenaRepo, user.uid) as T
                }
            }
        )
        AuthenticatedBiblioticaShell(
            firebaseUser = user,
            vm = vm,
            darkTheme = darkTheme,
            reducedMotion = reducedMotion,
            onToggleTheme = onToggleTheme,
            onToggleReducedMotion = onToggleReducedMotion
        )
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun AuthenticatedBiblioticaShell(
    firebaseUser: FirebaseUser,
    vm: BiblioticaViewModel,
    darkTheme: Boolean,
    reducedMotion: Boolean,
    onToggleTheme: () -> Unit,
    onToggleReducedMotion: () -> Unit
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val credentialManager = remember { CredentialManager.create(context) }

    val userState by vm.userState.collectAsStateWithLifecycle()
    val isVerifiedGod by vm.isVerifiedGod.collectAsStateWithLifecycle()
    val pets by vm.pets.collectAsStateWithLifecycle()
    val inbox by vm.inbox.collectAsStateWithLifecycle()
    val pendingGifts by vm.myGodGifts.collectAsStateWithLifecycle()
    val houses by vm.houses.collectAsStateWithLifecycle()
    val academyProfiles by vm.academyProfiles.collectAsStateWithLifecycle()
    val books by vm.books.collectAsStateWithLifecycle()
    val myBorrows by vm.myBorrows.collectAsStateWithLifecycle()
    val announcements by vm.announcements.collectAsStateWithLifecycle()
    val storeItems by vm.storeItems.collectAsStateWithLifecycle()
    val sparringMatches by vm.sparringMatches.collectAsStateWithLifecycle()
    val dungeonRooms by vm.dungeonRooms.collectAsStateWithLifecycle()
    val assignments by vm.assignments.collectAsStateWithLifecycle()
    val calendarEvents by vm.calendarEvents.collectAsStateWithLifecycle()
    val appConfig by vm.appConfig.collectAsStateWithLifecycle()
    val staffAllUsers by vm.staffAllUsers.collectAsStateWithLifecycle()
    val staffAllBorrows by vm.staffAllBorrows.collectAsStateWithLifecycle()
    val auditLogs by vm.auditLogs.collectAsStateWithLifecycle()
    val godAllGifts by vm.godAllGifts.collectAsStateWithLifecycle()
    val godAuditLogs by vm.godAuditLogs.collectAsStateWithLifecycle()
    val banner by vm.bannerMessage.collectAsStateWithLifecycle()
    val favourites by vm.favouriteCreatures.collectAsStateWithLifecycle()

    LaunchedEffect(banner) {
        if (banner != null) {
            delay(4200L)
            vm.dismissBanner()
        }
    }

    val doSignOut: () -> Unit = {
        signOutUser(credentialManager, scope) {}
    }

    when (val state = userState) {
        UiState.Loading -> {
            Scaffold(contentWindowInsets = WindowInsets.safeDrawing) { pad ->
                Box(Modifier.fillMaxSize().padding(pad), contentAlignment = Alignment.Center) {
                    Column(horizontalAlignment = Alignment.CenterHorizontally) {
                        MessengerAnimalIllustration(MessengerAnimal.OWL, sizeDp = 82.dp)
                        Spacer(Modifier.height(14.dp))
                        CircularProgressIndicator()
                        Spacer(Modifier.height(10.dp))
                        Text("Opening Academy Gates...", style = MaterialTheme.typography.titleMedium)
                    }
                }
            }
        }
        is UiState.Error -> {
            Scaffold(contentWindowInsets = WindowInsets.safeDrawing) { pad ->
                Box(Modifier.fillMaxSize().padding(pad).padding(24.dp), contentAlignment = Alignment.Center) {
                    RpgCard(modifier = Modifier.fillMaxWidth()) {
                        Text("Academy Connection Issue", style = MaterialTheme.typography.titleLarge)
                        Spacer(Modifier.height(6.dp))
                        Text(state.message, style = MaterialTheme.typography.bodySmall)
                        Spacer(Modifier.height(12.dp))
                        RpgButton(text = "Sign Out", onClick = doSignOut, modifier = Modifier.fillMaxWidth())
                    }
                }
            }
        }
        is UiState.Success -> {
            val account = state.data
            if (account == null) {
                val isBootstrapUser = remember(firebaseUser.uid) {
                    vm.repo.isAnyBootstrapAccountSession()
                }
                if (isBootstrapUser) {
                    LaunchedEffect(firebaseUser.uid) {
                        vm.repo.autoBootstrapInitialAccountIfNeeded()
                    }
                    Scaffold(contentWindowInsets = WindowInsets.safeDrawing) { pad ->
                        Box(Modifier.fillMaxSize().padding(pad), contentAlignment = Alignment.Center) {
                            Column(horizontalAlignment = Alignment.CenterHorizontally) {
                                MessengerAnimalIllustration(MessengerAnimal.BABY_DRAGON, sizeDp = 82.dp)
                                Spacer(Modifier.height(14.dp))
                                CircularProgressIndicator()
                                Spacer(Modifier.height(10.dp))
                                Text("Preparing Your Academy Account...", style = MaterialTheme.typography.titleMedium)
                            }
                        }
                    }
                    return
                }
                RegistrationScrollScreen(
                    defaultName = firebaseUser.displayName ?: "Academy Scholar",
                    onRegister = { name, dept, collegeId, role ->
                        vm.runAction(
                            { vm.repo.registerNewUser(name, dept, collegeId, role) },
                            "Registration submitted!"
                        )
                    },
                    onSignOut = doSignOut
                )
                return
            }

            if (account.approvalEnum() != ApprovalStatus.APPROVED && !isVerifiedGod) {
                PendingApprovalScreen(user = account, onSignOut = doSignOut)
                return
            }

            val activePet = pets.firstOrNull { it.activeCompanion } ?: pets.firstOrNull()
            LaunchedEffect(account.authUid, account.role, activePet?.id) {
                if (vm.repo.isAnyBootstrapAccountSession()) {
                    vm.repo.autoBootstrapInitialAccountIfNeeded()
                }
                if (isVerifiedGod || account.roleEnum() == UserRole.LIBRARIAN || account.roleEnum() == UserRole.ADMIN) {
                    vm.repo.seedAcademyCatalogIfNeeded()
                }
                if (activePet != null) {
                    vm.repo.syncElapsedPetHpDecay(account, activePet)
                }
            }

            var currentDest by remember { mutableStateOf(AppDestination.WORLD) }
            var showSecretGodRealm by remember { mutableStateOf(false) }

            if (showSecretGodRealm && isVerifiedGod) {
                GodSecretDashboardScreen(
                    allUsers = staffAllUsers,
                    academyProfiles = academyProfiles,
                    houses = houses,
                    storeItems = storeItems,
                    godGifts = godAllGifts,
                    godAuditLogs = godAuditLogs,
                    config = appConfig,
                    onSendGodGift = { recipient, gType, itemId, itemName, rarity, qty, creatureId, stage, stars, naming, msg ->
                        vm.runAction({
                            vm.arenaRepo.godSendGift(recipient, gType, itemId, itemName, rarity, qty, creatureId, stage, stars, naming, msg)
                        })
                    },
                    onRevokeGift = { gift ->
                        vm.runAction({ vm.arenaRepo.godRevokeGift(gift) }, "Gift revoked")
                    },
                    onAdjustBalances = { target, g, s, hp ->
                        vm.runAction({ vm.arenaRepo.godAdjustUserBalances(target, g, s, hp) }, "Balances updated")
                    },
                    onUpdateConfig = { cfg ->
                        vm.runAction({ vm.arenaRepo.updateAppConfig(cfg) }, "Global rules updated")
                    },
                    onExit = { showSecretGodRealm = false }
                )
                return
            }

            BackHandler(enabled = currentDest != AppDestination.WORLD) {
                currentDest = AppDestination.WORLD
            }

            val drawerState = rememberDrawerState(DrawerValue.Closed)
            val unreadCount = inbox.count { !it.read && !it.archived }
            val pendingGiftCount = pendingGifts.count { it.status == "PENDING" }
            val showStaffDesk = isVerifiedGod || account.roleEnum() == UserRole.LIBRARIAN || account.roleEnum() == UserRole.ADMIN
            LaunchedEffect(currentDest, showStaffDesk) {
                if (!showStaffDesk && currentDest == AppDestination.STAFF_DESK) {
                    currentDest = AppDestination.WORLD
                }
            }
            val allNavItems = remember(showStaffDesk) {
                AppDestination.entries.filter { it != AppDestination.STAFF_DESK || showStaffDesk }
            }
            val primaryBarItems = listOf(
                AppDestination.WORLD,
                AppDestination.LIBRARY,
                AppDestination.SANCTUARY,
                AppDestination.DUNGEONS,
                AppDestination.MESSAGES
            )

            ModalNavigationDrawer(
                drawerState = drawerState,
                drawerContent = {
                    ModalDrawerSheet {
                        Spacer(Modifier.height(12.dp))
                        Text("Bibliotica Menu", style = MaterialTheme.typography.titleLarge, modifier = Modifier.padding(horizontal = 20.dp, vertical = 8.dp))
                        Text("UID: ${account.appUid}", style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.primary, modifier = Modifier.padding(horizontal = 20.dp, vertical = 4.dp))
                        HorizontalDivider(Modifier.padding(vertical = 8.dp))
                        allNavItems.forEach { dest ->
                            NavigationDrawerItem(
                                selected = currentDest == dest,
                                onClick = {
                                    currentDest = dest
                                    scope.launch { drawerState.close() }
                                },
                                icon = { Icon(dest.icon, contentDescription = null) },
                                label = { Text(dest.label) },
                                modifier = Modifier.padding(NavigationDrawerItemDefaults.ItemPadding)
                            )
                        }
                    }
                }
            ) {
                BoxWithConstraints(modifier = Modifier.fillMaxSize()) {
                    val isWideScreen = maxWidth >= 700.dp

                    Row(modifier = Modifier.fillMaxSize()) {
                        if (isWideScreen) {
                            NavigationRail {
                                Spacer(Modifier.height(12.dp))
                                IconButton(onClick = { scope.launch { drawerState.open() } }) {
                                    Icon(Icons.Filled.Menu, contentDescription = "Open menu")
                                }
                                primaryBarItems.forEach { dest ->
                                    NavigationRailItem(
                                        selected = currentDest == dest,
                                        onClick = { currentDest = dest },
                                        icon = { Icon(dest.icon, contentDescription = dest.label) },
                                        label = { Text(dest.label) }
                                    )
                                }
                            }
                        }

                        Scaffold(
                            contentWindowInsets = WindowInsets.safeDrawing,
                            topBar = {
                                TopAppBar(
                                    title = { Text(currentDest.label, style = MaterialTheme.typography.titleLarge) },
                                    navigationIcon = {
                                        IconButton(
                                            onClick = { scope.launch { drawerState.open() } },
                                            modifier = Modifier.testTag("open_drawer_button")
                                        ) {
                                            Icon(Icons.Filled.Menu, contentDescription = "Open navigation menu")
                                        }
                                    },
                                    actions = {
                                        if (unreadCount + pendingGiftCount > 0 && currentDest != AppDestination.MESSAGES) {
                                            TextButton(onClick = { currentDest = AppDestination.MESSAGES }) {
                                                Text("${unreadCount + pendingGiftCount} New", color = MaterialTheme.colorScheme.primary)
                                            }
                                        }
                                    }
                                )
                            },
                            bottomBar = {
                                if (!isWideScreen) {
                                    NavigationBar {
                                        primaryBarItems.forEach { dest ->
                                            NavigationBarItem(
                                                selected = currentDest == dest,
                                                onClick = { currentDest = dest },
                                                icon = { Icon(dest.icon, contentDescription = dest.label) },
                                                label = { Text(dest.label) }
                                            )
                                        }
                                    }
                                }
                            }
                        ) { innerPadding ->
                            Box(modifier = Modifier.fillMaxSize().padding(innerPadding)) {
                                when (currentDest) {
                                    AppDestination.WORLD -> AcademyWorldScreen(
                                        user = account,
                                        activePet = activePet,
                                        houses = houses,
                                        myBorrows = myBorrows,
                                        unreadCount = unreadCount,
                                        pendingGiftCount = pendingGiftCount,
                                        config = appConfig,
                                        isVerifiedGod = isVerifiedGod,
                                        darkTheme = darkTheme,
                                        reducedMotion = reducedMotion,
                                        onToggleTheme = onToggleTheme,
                                        onToggleReducedMotion = onToggleReducedMotion,
                                        onNavigate = { currentDest = it },
                                        onClaimDailyReward = {
                                            vm.runAction({ vm.arenaRepo.claimDailyLoginReward(account) })
                                        },
                                        onOpenSecretGodRealm = { showSecretGodRealm = true },
                                        onSignOut = doSignOut
                                    )

                                    AppDestination.LIBRARY -> LibraryScreen(
                                        user = account,
                                        books = books,
                                        myBorrows = myBorrows,
                                        config = appConfig,
                                        onRequestBorrow = { book ->
                                            vm.runAction({ vm.repo.requestBorrowBook(account, book, appConfig.maxActiveBorrows) }, "Borrow request submitted!")
                                        },
                                        onJoinWaitlist = { book ->
                                            vm.runAction({ vm.repo.joinBookWaitlist(account, book) }, "Added to Notify Me waitlist!")
                                        },
                                        onLogReadingSession = {
                                            vm.runAction({ vm.repo.logVerifiedReadingSession(account, activePet) })
                                        }
                                    )

                                    AppDestination.SANCTUARY -> PetSanctuaryScreen(
                                        user = account,
                                        pets = pets,
                                        config = appConfig,
                                        isVerifiedGod = isVerifiedGod,
                                        onTapEgg = { vm.runAction({ vm.repo.tapEgg(account) }) },
                                        onHatchEgg = { speciesId, nick, overrideReady ->
                                            vm.runAction({ vm.repo.hatchInitialEgg(account, speciesId, nick, overrideReady) }, "Your Magical Egg hatched!")
                                        },
                                        onSwitchPet = { pet ->
                                            vm.runAction({ vm.repo.switchActivePet(pets, pet) }, "${pet.nickname} is now your active companion!")
                                        },
                                        onRenamePet = { pet, newName ->
                                            vm.runAction({ vm.repo.renamePet(pet, newName) }, "Companion renamed!")
                                        },
                                        onUseConsumable = { pet, itemId ->
                                            vm.runAction({ vm.repo.useConsumableOnPet(account, pet, itemId) })
                                        }
                                    )

                                    AppDestination.ALBUM -> CreatureAlbumScreen(
                                        ownedPets = pets,
                                        favourites = favourites,
                                        onToggleFavourite = vm::toggleFavouriteCreature
                                    )

                                    AppDestination.MARKET -> StoreAndVaultScreen(
                                        user = account,
                                        storeItems = storeItems,
                                        activePet = activePet,
                                        onBuyItem = { item ->
                                            vm.runAction({ vm.arenaRepo.purchaseStoreItem(account, item) })
                                        },
                                        onExchangeGem = { gem ->
                                            vm.runAction({ vm.arenaRepo.exchangeGemForCoins(account, gem, 1L) })
                                        },
                                        onOpenMysteryChest = {
                                            vm.runAction({ vm.arenaRepo.openMysteryChest(account) })
                                        },
                                        onUseVaultItemOnPet = { itemId ->
                                            if (activePet != null) {
                                                vm.runAction({ vm.repo.useConsumableOnPet(account, activePet, itemId) })
                                            }
                                        }
                                    )

                                    AppDestination.ARENA -> PetArenaScreen(
                                        user = account,
                                        activePet = activePet,
                                        academyProfiles = academyProfiles,
                                        matches = sparringMatches,
                                        config = appConfig,
                                        onSendChallenge = { opp ->
                                            if (activePet != null) {
                                                vm.runAction({ vm.arenaRepo.sendSparringChallenge(account, activePet, opp, appConfig.dailySparLimit) }, "Sparring invite sent!")
                                            }
                                        },
                                        onRespondInvite = { match, accept ->
                                            vm.runAction({ vm.arenaRepo.respondSparringInvite(match, accept) }, if (accept) "Challenge accepted!" else "Declined")
                                        },
                                        onPerformMove = { match, special ->
                                            vm.runAction({ vm.arenaRepo.performSparringMove(account, activePet, match, special) })
                                        }
                                    )

                                    AppDestination.DUNGEONS -> DungeonWorldScreen(
                                        user = account,
                                        activePet = activePet,
                                        rooms = dungeonRooms,
                                        onCreateRoom = { realm, monster, diff ->
                                            if (activePet != null) {
                                                vm.runAction({ vm.arenaRepo.createDungeonRoom(account, activePet, realm, monster, diff) }, "Dungeon room opened!")
                                            }
                                        },
                                        onJoinRoom = { room ->
                                            if (activePet != null) {
                                                vm.runAction({ vm.arenaRepo.joinDungeonRoom(account, activePet, room) }, "Joined expedition!")
                                            }
                                        },
                                        onStrikeBoss = { room, special ->
                                            if (activePet != null) {
                                                vm.runAction({ vm.arenaRepo.startOrStrikeDungeon(account, activePet, room, special) })
                                            }
                                        },
                                        onClaimLoot = { room ->
                                            vm.runAction({ vm.arenaRepo.claimDungeonVictoryRewards(account, activePet, room) })
                                        }
                                    )

                                    AppDestination.HOUSES -> HouseHallScreen(
                                        user = account,
                                        houses = houses,
                                        academyProfiles = academyProfiles,
                                        assignments = assignments,
                                        config = appConfig,
                                        onSubmitAssignment = { assign, text ->
                                            vm.runAction({ vm.arenaRepo.submitAssignment(account, assign, text) }, "Assignment submitted! Points awarded.")
                                        }
                                    )

                                    AppDestination.CALENDAR -> CalendarObservatoryScreen(
                                        events = calendarEvents,
                                        myBorrows = myBorrows
                                    )

                                    AppDestination.MESSAGES -> MessagesAndGiftsScreen(
                                        inbox = inbox,
                                        announcements = announcements,
                                        pendingGifts = pendingGifts,
                                        onMarkRead = { msgId, archived ->
                                            vm.runAction({ vm.arenaRepo.markInboxRead(msgId, archived) }, "")
                                        },
                                        onClaimGift = { gift, msgId ->
                                            vm.runAction({ vm.arenaRepo.claimGodGift(account, gift, msgId) })
                                        }
                                    )

                                    AppDestination.STAFF_DESK -> {
                                        if (showStaffDesk) {
                                            StaffLibrarianAdminScreen(
                                                currentUser = account,
                                                allUsers = staffAllUsers,
                                                allBorrows = staffAllBorrows,
                                                books = books,
                                                houses = houses,
                                                auditLogs = auditLogs,
                                                config = appConfig,
                                                onApproveUser = { target, approve ->
                                                    vm.runAction({ vm.arenaRepo.approveOrRejectRegistration(target, approve, houses) })
                                                },
                                                onAdvanceBorrow = { rec, nextStatus ->
                                                    val book = books.firstOrNull { it.id == rec.bookId }
                                                    val borrower = staffAllUsers.firstOrNull { it.authUid == rec.userId }
                                                    vm.runAction({ vm.arenaRepo.advanceBorrowRecord(rec, nextStatus, book, borrower, appConfig) })
                                                },
                                                onVerifyFine = { target, paid ->
                                                    vm.runAction({ vm.arenaRepo.verifyFinePayment(target, paid) }, "Fine payment verified!")
                                                },
                                                onUpsertBook = { book ->
                                                    vm.runAction({ vm.arenaRepo.addOrUpdateBook(book) }, "Book catalogue updated!")
                                                },
                                                onPublishAnnouncement = { title, body, cat, audience ->
                                                    vm.runAction({ vm.arenaRepo.publishAnnouncement(title, body, cat, audience) }, "Announcement dispatched!")
                                                },
                                                onAdminUpdateUserRole = { target, role, houseId ->
                                                    vm.runAction({ vm.arenaRepo.adminUpdateNormalUserRole(target, role, houseId) }, "User updated!")
                                                },
                                                onUpdateConfig = { cfg ->
                                                    vm.runAction({ vm.arenaRepo.updateAppConfig(cfg) }, "Policy saved!")
                                                }
                                            )
                                        } else {
                                            EmptyStateRpg(
                                                animal = MessengerAnimal.OWL,
                                                title = "Council Desk Restricted",
                                                subtitle = "The Staff Desk is disabled for Student accounts."
                                            )
                                        }
                                    }
                                }

                                // Floating Feedback Toast Banner
                                androidx.compose.animation.AnimatedVisibility(
                                    visible = banner != null,
                                    modifier = Modifier.align(Alignment.BottomCenter).padding(16.dp)
                                ) {
                                    banner?.let { (ok, text) ->
                                        if (text.isNotBlank()) {
                                            Surface(
                                                shape = RoundedCornerShape(16.dp),
                                                color = if (ok) ConditionActive else MaterialTheme.colorScheme.error,
                                                shadowElevation = 6.dp,
                                                border = BorderStroke(1.dp, MutedGold)
                                            ) {
                                                Row(
                                                    modifier = Modifier.padding(horizontal = 14.dp, vertical = 10.dp),
                                                    verticalAlignment = Alignment.CenterVertically
                                                ) {
                                                    Text(
                                                        text,
                                                        color = androidx.compose.ui.graphics.Color.White,
                                                        fontWeight = FontWeight.SemiBold,
                                                        modifier = Modifier.weight(1f, fill = false)
                                                    )
                                                    Spacer(Modifier.width(8.dp))
                                                    IconButton(onClick = vm::dismissBanner) {
                                                        Icon(Icons.Filled.Close, contentDescription = "Dismiss message", tint = androidx.compose.ui.graphics.Color.White)
                                                    }
                                                }
                                            }
                                        }
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}
