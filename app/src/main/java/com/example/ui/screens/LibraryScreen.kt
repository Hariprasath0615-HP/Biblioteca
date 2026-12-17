package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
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
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.model.*
import com.example.ui.components.*
import com.example.ui.theme.*
import kotlin.math.max

@Composable
fun LibraryScreen(
    user: UserAccount,
    books: List<Book>,
    myBorrows: List<BorrowRecord>,
    config: AppConfig,
    onRequestBorrow: (Book) -> Unit,
    onJoinWaitlist: (Book) -> Unit,
    onLogReadingSession: () -> Unit
) {
    var tab by remember { mutableIntStateOf(0) }
    var search by remember { mutableStateOf("") }
    var selectedDept by remember { mutableStateOf("All") }
    var availableOnly by remember { mutableStateOf(false) }
    var favourites by remember { mutableStateOf(setOf<String>()) }

    val departments = remember(books) { listOf("All") + books.map { it.department }.distinct().sorted() }
    val filteredBooks = remember(books, search, selectedDept, availableOnly) {
        books.filter { b ->
            (selectedDept == "All" || b.department == selectedDept) &&
                (!availableOnly || b.availableCopies > 0L) &&
                (search.isBlank() || b.title.contains(search, true) || b.author.contains(search, true) || b.isbn.contains(search, true) || b.subject.contains(search, true))
        }
    }

    val activeIssued = myBorrows.filter { it.status == BorrowStatus.ISSUED.name }
    val cycleProgress = (user.completedBorrowCycles % 3L).toInt()

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        item {
            Box(
                modifier = Modifier.fillMaxWidth().height(150.dp).clip(RoundedCornerShape(22.dp))
            ) {
                Image(
                    painter = painterResource(R.drawable.img_grand_library),
                    contentDescription = "Grand Library",
                    contentScale = ContentScale.Crop,
                    modifier = Modifier.fillMaxSize()
                )
                Box(
                    modifier = Modifier.fillMaxSize().background(Brush.verticalGradient(listOf(Color.Transparent, Color(0xCC1E1833))))
                )
                Column(Modifier.align(Alignment.BottomStart).padding(16.dp)) {
                    Text("The Grand Library", style = MaterialTheme.typography.headlineMedium, color = Color.White)
                    Text(
                        "${activeIssued.size} / ${config.maxActiveBorrows} active books • ${config.borrowDays}-day period • ₹${config.finePerDayInr}/day overdue",
                        style = MaterialTheme.typography.labelMedium,
                        color = MutedGold
                    )
                }
            }
        }

        // Milestone Progress & Reading Session Logger
        item {
            RpgCard(containerColor = MaterialTheme.colorScheme.secondaryContainer.copy(alpha = 0.45f)) {
                Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                    Column(Modifier.weight(1f)) {
                        Text("3-Book Milestone Reward", style = MaterialTheme.typography.titleMedium)
                        Text("$cycleProgress / 3 completed cycles toward Common Reward", style = MaterialTheme.typography.bodySmall)
                        Spacer(Modifier.height(6.dp))
                        LinearProgressIndicator(
                            progress = { cycleProgress / 3f },
                            modifier = Modifier.fillMaxWidth().height(8.dp).clip(RoundedCornerShape(50))
                        )
                    }
                    Spacer(Modifier.width(12.dp))
                    RpgButton(
                        text = "Log Reading",
                        icon = Icons.Filled.Verified,
                        onClick = onLogReadingSession,
                        testTag = "log_reading_session_button"
                    )
                }
            }
        }

        item {
            TabRow(selectedTabIndex = tab) {
                Tab(selected = tab == 0, onClick = { tab = 0 }, text = { Text("Catalogue (${filteredBooks.size})") })
                Tab(selected = tab == 1, onClick = { tab = 1 }, text = { Text("My Borrows (${myBorrows.size})") })
                Tab(selected = tab == 2, onClick = { tab = 2 }, text = { Text("Fines (₹${user.fineDueInr})") })
            }
        }

        if (tab == 0) {
            item {
                OutlinedTextField(
                    value = search,
                    onValueChange = { search = it },
                    placeholder = { Text("Search title, author, ISBN, subject...") },
                    leadingIcon = { Icon(Icons.Filled.Search, contentDescription = null) },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
                Spacer(Modifier.height(8.dp))
                LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    item {
                        FilterChip(
                            selected = availableOnly,
                            onClick = { availableOnly = !availableOnly },
                            label = { Text("Available Only") }
                        )
                    }
                    items(departments) { dept ->
                        FilterChip(
                            selected = selectedDept == dept,
                            onClick = { selectedDept = dept },
                            label = { Text(dept) }
                        )
                    }
                }
            }

            if (filteredBooks.isEmpty()) {
                item {
                    EmptyStateRpg(MessengerAnimal.CROW, "No Tomes Found", "Try clearing your search or department filter.")
                }
            } else {
                items(filteredBooks, key = { it.id }) { book ->
                    val isFav = book.id in favourites
                    RpgCard(modifier = Modifier.fillMaxWidth()) {
                        Row(verticalAlignment = Alignment.Top) {
                            Box(
                                modifier = Modifier
                                    .size(width = 56.dp, height = 78.dp)
                                    .clip(RoundedCornerShape(10.dp))
                                    .background(runCatching { Color(android.graphics.Color.parseColor(book.coverColorHex)) }.getOrDefault(RoyalLavender)),
                                contentAlignment = Alignment.Center
                            ) {
                                Icon(Icons.AutoMirrored.Filled.MenuBook, contentDescription = null, tint = Color.White, modifier = Modifier.size(28.dp))
                            }
                            Spacer(Modifier.width(12.dp))
                            Column(Modifier.weight(1f)) {
                                Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                                    Text(book.title, style = MaterialTheme.typography.titleMedium, modifier = Modifier.weight(1f))
                                    IconButton(onClick = {
                                        favourites = if (isFav) favourites - book.id else favourites + book.id
                                    }) {
                                        Icon(
                                            if (isFav) Icons.Filled.Favorite else Icons.Filled.FavoriteBorder,
                                            contentDescription = "Wishlist",
                                            tint = if (isFav) RoseQuartz else MaterialTheme.colorScheme.onSurfaceVariant,
                                            modifier = Modifier.size(20.dp)
                                        )
                                    }
                                }
                                Text("${book.author} • ${book.publicationYear} (${book.language})", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.primary)
                                Text("ISBN ${book.isbn} • ${book.department}", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                                Spacer(Modifier.height(6.dp))
                                Text(book.description, style = MaterialTheme.typography.bodySmall)
                                Spacer(Modifier.height(8.dp))
                                Text(
                                    "Location: ${book.floor}, Shelf ${book.shelf}, Rack ${book.rack}",
                                    style = MaterialTheme.typography.labelSmall,
                                    fontWeight = FontWeight.Bold
                                )
                                Text(
                                    "Copies — Avail: ${book.availableCopies} | Res: ${book.reservedCopies} | Borrowed: ${book.borrowedCopies} | Total: ${book.totalCopies}",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                                Spacer(Modifier.height(10.dp))
                                if (book.availableCopies > 0L) {
                                    RpgButton(
                                        text = if (user.activeBorrowCount >= config.maxActiveBorrows) "Limit Reached (${user.activeBorrowCount}/${config.maxActiveBorrows})" else "Request Borrow",
                                        enabled = user.activeBorrowCount < config.maxActiveBorrows,
                                        onClick = { onRequestBorrow(book) },
                                        modifier = Modifier.fillMaxWidth()
                                    )
                                } else {
                                    OutlinedButton(
                                        onClick = { onJoinWaitlist(book) },
                                        modifier = Modifier.fillMaxWidth().heightIn(min = 48.dp)
                                    ) {
                                        Icon(Icons.Filled.NotificationsActive, contentDescription = null, modifier = Modifier.size(18.dp))
                                        Spacer(Modifier.width(6.dp))
                                        Text("Notify Me When Available")
                                    }
                                }
                            }
                        }
                    }
                }
            }
        } else if (tab == 1) {
            if (myBorrows.isEmpty()) {
                item {
                    EmptyStateRpg(MessengerAnimal.OWL, "No Borrow History Yet", "Request a tome from the catalogue to start your reading journey.")
                }
            } else {
                items(myBorrows, key = { it.id }) { rec ->
                    val status = rec.statusEnum()
                    RpgCard(modifier = Modifier.fillMaxWidth()) {
                        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                            Text(rec.bookTitle, style = MaterialTheme.typography.titleMedium, modifier = Modifier.weight(1f))
                            Surface(
                                color = MaterialTheme.colorScheme.primaryContainer,
                                shape = RoundedCornerShape(50)
                            ) {
                                Text(status.label, style = MaterialTheme.typography.labelSmall, modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp))
                            }
                        }
                        Spacer(Modifier.height(4.dp))
                        Text("Copy: ${rec.copyCode}", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                        if (rec.dueAt != null && status == BorrowStatus.ISSUED) {
                            val daysLeft = ((rec.dueAt.toDate().time - System.currentTimeMillis()) / 86_400_000L)
                            Text(
                                if (daysLeft >= 0) "$daysLeft days remaining" else "Overdue by ${-daysLeft} days (est. fine ₹${max(0L, -daysLeft) * config.finePerDayInr})",
                                style = MaterialTheme.typography.labelMedium,
                                color = if (daysLeft >= 0) ForestSage else ConditionDeathBed
                            )
                        }
                        if (rec.fineAmountInr > 0L) {
                            Text("Fine recorded: ₹${rec.fineAmountInr} (${if (rec.finePaid) "Paid" else "Due"})", style = MaterialTheme.typography.labelSmall, color = ConditionDeathBed)
                        }
                    }
                }
            }
        } else {
            item {
                RpgCard(modifier = Modifier.fillMaxWidth()) {
                    Text("Fine Summary & Receipts", style = MaterialTheme.typography.titleLarge)
                    Spacer(Modifier.height(8.dp))
                    Text("Current Balance Due: ₹${user.fineDueInr}", style = MaterialTheme.typography.titleMedium, color = if (user.fineDueInr > 0L) ConditionDeathBed else ForestSage)
                    Text("Total Verified Paid: ₹${user.finePaidInr}", style = MaterialTheme.typography.bodyMedium)
                    Spacer(Modifier.height(8.dp))
                    Text(
                        "Fines accrue at ₹${config.finePerDayInr} per overdue calendar day after the ${config.borrowDays}-day borrowing window and stop automatically on physical return. Librarians verify payments at the desk.",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }
        }
    }
}
