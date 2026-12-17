package com.example.ui.screens

import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalClipboardManager
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.model.*
import com.example.ui.components.*
import com.example.ui.theme.*

@Composable
fun StaffLibrarianAdminScreen(
    currentUser: UserAccount,
    allUsers: List<UserAccount>,
    allBorrows: List<BorrowRecord>,
    books: List<Book>,
    houses: List<House>,
    auditLogs: List<AuditLogEntry>,
    config: AppConfig,
    onApproveUser: (UserAccount, Boolean) -> Unit,
    onAdvanceBorrow: (BorrowRecord, BorrowStatus) -> Unit,
    onVerifyFine: (UserAccount, Long) -> Unit,
    onUpsertBook: (Book) -> Unit,
    onPublishAnnouncement: (String, String, MessageCategory, String) -> Unit,
    onAdminUpdateUserRole: (UserAccount, UserRole, String) -> Unit,
    onUpdateConfig: (AppConfig) -> Unit
) {
    val isAdmin = currentUser.roleEnum() == UserRole.ADMIN
    var selectedTab by remember { mutableIntStateOf(0) }
    var showAddBookDialog by remember { mutableStateOf(false) }
    var annTitle by remember { mutableStateOf("") }
    var annBody by remember { mutableStateOf("") }
    val clipboard = LocalClipboardManager.current

    val pendingUsers = remember(allUsers) { allUsers.filter { it.approvalStatus == ApprovalStatus.PENDING.name } }
    val finedUsers = remember(allUsers) { allUsers.filter { it.fineDueInr > 0L } }

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        item {
            RpgCard(containerColor = MaterialTheme.colorScheme.secondaryContainer.copy(alpha = 0.5f)) {
                Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                    Column(Modifier.weight(1f)) {
                        Text("Librarian & Admin Council Desk", style = MaterialTheme.typography.headlineSmall)
                        Text("Role: ${currentUser.roleEnum().label} • Pending Verifications: ${pendingUsers.size}", style = MaterialTheme.typography.bodySmall)
                    }
                    Icon(Icons.Filled.AdminPanelSettings, contentDescription = null, modifier = Modifier.size(32.dp))
                }
            }
        }

        item {
            ScrollableTabRow(selectedTabIndex = selectedTab, edgePadding = 0.dp) {
                Tab(selected = selectedTab == 0, onClick = { selectedTab = 0 }, text = { Text("Registrations (${pendingUsers.size})") })
                Tab(selected = selectedTab == 1, onClick = { selectedTab = 1 }, text = { Text("Borrows (${allBorrows.size})") })
                Tab(selected = selectedTab == 2, onClick = { selectedTab = 2 }, text = { Text("Books & Fines") })
                Tab(selected = selectedTab == 3, onClick = { selectedTab = 3 }, text = { Text("Notices") })
                Tab(selected = selectedTab == 4, onClick = { selectedTab = 4 }, text = { Text("Admin & Reports") })
            }
        }

        when (selectedTab) {
            0 -> {
                if (pendingUsers.isEmpty()) {
                    item {
                        EmptyStateRpg(MessengerAnimal.OWL, "All Scholars Verified", "No pending registration approvals right now.")
                    }
                } else {
                    items(pendingUsers, key = { it.authUid }) { u ->
                        RpgCard(modifier = Modifier.fillMaxWidth()) {
                            Text("${u.displayName} (${u.appUid})", style = MaterialTheme.typography.titleMedium)
                            Text("${u.roleEnum().label} • ${u.department} • College ID: ${u.collegeId}", style = MaterialTheme.typography.bodySmall)
                            Spacer(Modifier.height(10.dp))
                            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                RpgButton(
                                    text = "Approve & Assign House",
                                    onClick = { onApproveUser(u, true) },
                                    modifier = Modifier.weight(1f),
                                    testTag = "approve_user_${u.appUid}"
                                )
                                OutlinedButton(
                                    onClick = { onApproveUser(u, false) },
                                    modifier = Modifier.heightIn(min = 48.dp)
                                ) { Text("Reject") }
                            }
                        }
                    }
                }
            }

            1 -> {
                if (allBorrows.isEmpty()) {
                    item {
                        EmptyStateRpg(MessengerAnimal.CROW, "No Borrow Requests", "Borrow requests from scholars will appear here.")
                    }
                } else {
                    items(allBorrows, key = { it.id }) { rec ->
                        val st = rec.statusEnum()
                        RpgCard(modifier = Modifier.fillMaxWidth()) {
                            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                                Text(rec.bookTitle, style = MaterialTheme.typography.titleMedium, modifier = Modifier.weight(1f))
                                Surface(shape = RoundedCornerShape(50), color = MaterialTheme.colorScheme.primaryContainer) {
                                    Text(st.label, style = MaterialTheme.typography.labelSmall, modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp))
                                }
                            }
                            Text("Scholar: ${rec.userName} (${rec.userAppUid}) • Copy: ${rec.copyCode}", style = MaterialTheme.typography.bodySmall)
                            Spacer(Modifier.height(8.dp))
                            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                when (st) {
                                    BorrowStatus.REQUESTED -> {
                                        RpgButton(text = "Approve", onClick = { onAdvanceBorrow(rec, BorrowStatus.APPROVED) }, modifier = Modifier.weight(1f))
                                        RpgButton(text = "Issue Now", containerColor = ForestSage, onClick = { onAdvanceBorrow(rec, BorrowStatus.ISSUED) }, modifier = Modifier.weight(1f))
                                        OutlinedButton(onClick = { onAdvanceBorrow(rec, BorrowStatus.REJECTED) }, modifier = Modifier.heightIn(min = 48.dp)) { Text("Reject") }
                                    }
                                    BorrowStatus.APPROVED -> {
                                        RpgButton(text = "Physically Issue (15d)", containerColor = ForestSage, onClick = { onAdvanceBorrow(rec, BorrowStatus.ISSUED) }, modifier = Modifier.weight(1f))
                                        OutlinedButton(onClick = { onAdvanceBorrow(rec, BorrowStatus.REJECTED) }, modifier = Modifier.heightIn(min = 48.dp)) { Text("Cancel") }
                                    }
                                    BorrowStatus.ISSUED -> {
                                        RpgButton(text = "Mark Returned", containerColor = ArcaneBlue, onClick = { onAdvanceBorrow(rec, BorrowStatus.RETURNED) }, modifier = Modifier.fillMaxWidth())
                                    }
                                    else -> {
                                        Text("Completed • Fine: ₹${rec.fineAmountInr}", style = MaterialTheme.typography.labelSmall)
                                    }
                                }
                            }
                        }
                    }
                }
            }

            2 -> {
                item {
                    RpgButton(
                        text = "Add New Book to Catalogue",
                        icon = Icons.Filled.Add,
                        onClick = { showAddBookDialog = true },
                        modifier = Modifier.fillMaxWidth(),
                        testTag = "add_book_button"
                    )
                }
                if (finedUsers.isNotEmpty()) {
                    item { Text("Pending Fine Verifications", style = MaterialTheme.typography.titleMedium) }
                    items(finedUsers, key = { "fine_${it.authUid}" }) { fu ->
                        RpgCard(modifier = Modifier.fillMaxWidth(), borderColor = ConditionDeathBed) {
                            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                                Column {
                                    Text("${fu.displayName} (${fu.appUid})", style = MaterialTheme.typography.titleSmall)
                                    Text("Fine Due: ₹${fu.fineDueInr}", color = ConditionDeathBed, fontWeight = FontWeight.Bold)
                                }
                                RpgButton(text = "Verify Paid", containerColor = ForestSage, onClick = { onVerifyFine(fu, fu.fineDueInr) })
                            }
                        }
                    }
                }
                item { Text("Catalogue Inventory (${books.size} Titles)", style = MaterialTheme.typography.titleMedium) }
                items(books, key = { it.id }) { b ->
                    RpgCard(modifier = Modifier.fillMaxWidth()) {
                        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                            Column(Modifier.weight(1f)) {
                                Text(b.title, style = MaterialTheme.typography.titleSmall)
                                Text("Shelf ${b.shelf} / Rack ${b.rack} • Avail ${b.availableCopies}/${b.totalCopies}", style = MaterialTheme.typography.bodySmall)
                            }
                            OutlinedButton(
                                onClick = { onUpsertBook(b.copy(totalCopies = b.totalCopies + 1L, availableCopies = b.availableCopies + 1L)) },
                                modifier = Modifier.heightIn(min = 48.dp)
                            ) { Text("+1 Copy") }
                        }
                    }
                }
            }

            3 -> {
                item {
                    RpgCard(modifier = Modifier.fillMaxWidth()) {
                        Text("Send Official Announcement", style = MaterialTheme.typography.titleMedium)
                        Spacer(Modifier.height(8.dp))
                        OutlinedTextField(value = annTitle, onValueChange = { annTitle = it }, label = { Text("Headline") }, modifier = Modifier.fillMaxWidth())
                        Spacer(Modifier.height(8.dp))
                        OutlinedTextField(value = annBody, onValueChange = { annBody = it }, label = { Text("Announcement Message") }, minLines = 3, modifier = Modifier.fillMaxWidth())
                        Spacer(Modifier.height(10.dp))
                        RpgButton(
                            text = "Dispatch Messenger Crow",
                            icon = Icons.Filled.Send,
                            enabled = annTitle.isNotBlank() && annBody.isNotBlank(),
                            onClick = {
                                onPublishAnnouncement(annTitle, annBody, MessageCategory.LIBRARY_ANNOUNCEMENT, "ALL")
                                annTitle = ""; annBody = ""
                            },
                            modifier = Modifier.fillMaxWidth()
                        )
                    }
                }
            }

            4 -> {
                // Analytics & Exportable Report (CSV copied cleanly)
                item {
                    val totalFinesCollected = allUsers.sumOf { it.finePaidInr }
                    val totalFinesPending = allUsers.sumOf { it.fineDueInr }
                    val activeIssued = allBorrows.count { it.status == BorrowStatus.ISSUED.name }
                    val csvReport = buildString {
                        appendLine("AppUID,Name,Role,House,HousePoints,ActiveBorrows,Cycles,FineDueINR")
                        allUsers.forEach {
                            appendLine("${it.appUid},\"${it.displayName}\",${it.role},${it.houseId},${it.housePoints},${it.activeBorrowCount},${it.completedBorrowCycles},${it.fineDueInr}")
                        }
                    }
                    RpgCard(modifier = Modifier.fillMaxWidth()) {
                        Text("Academy Analytics & Reports", style = MaterialTheme.typography.titleMedium)
                        Spacer(Modifier.height(6.dp))
                        Text("Scholars: ${allUsers.size} • Active Borrows: $activeIssued")
                        Text("Fines Collected: ₹$totalFinesCollected • Pending Fines: ₹$totalFinesPending")
                        Spacer(Modifier.height(8.dp))
                        RpgButton(
                            text = "Copy CSV Analytics Report",
                            icon = Icons.Filled.Download,
                            onClick = { clipboard.setText(AnnotatedString(csvReport)) },
                            modifier = Modifier.fillMaxWidth()
                        )
                    }
                }

                // Normal User Role & House Assignment (Strictly NO God role exposed!)
                item { Text("Role & House Management (Standard Roles Only)", style = MaterialTheme.typography.titleMedium) }
                items(allUsers, key = { "adm_${it.authUid}" }) { target ->
                    RpgCard(modifier = Modifier.fillMaxWidth()) {
                        Text("${target.displayName} (${target.appUid})", style = MaterialTheme.typography.titleSmall)
                        Text("Current: ${target.roleEnum().label} • House: ${target.houseId.ifBlank { "None" }}", style = MaterialTheme.typography.bodySmall)
                        if (isAdmin) {
                            Spacer(Modifier.height(6.dp))
                            Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                UserRole.entries.forEach { r ->
                                    FilterChip(
                                        selected = target.roleEnum() == r,
                                        onClick = { onAdminUpdateUserRole(target, r, target.houseId.ifBlank { "embercrest" }) },
                                        label = { Text(r.name.take(4)) }
                                    )
                                }
                            }
                            Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                houses.forEach { h ->
                                    FilterChip(
                                        selected = target.houseId == h.id,
                                        onClick = { onAdminUpdateUserRole(target, target.roleEnum(), h.id) },
                                        label = { Text(h.name.take(5)) }
                                    )
                                }
                            }
                        }
                    }
                }

                // Global Config (Admin)
                if (isAdmin) {
                    item {
                        var maxBooks by remember(config) { mutableStateOf(config.maxActiveBorrows.toString()) }
                        var finePerDay by remember(config) { mutableStateOf(config.finePerDayInr.toString()) }
                        RpgCard(modifier = Modifier.fillMaxWidth()) {
                            Text("Library Policy Rules", style = MaterialTheme.typography.titleMedium)
                            Spacer(Modifier.height(6.dp))
                            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                OutlinedTextField(value = maxBooks, onValueChange = { maxBooks = it }, label = { Text("Max Books") }, modifier = Modifier.weight(1f))
                                OutlinedTextField(value = finePerDay, onValueChange = { finePerDay = it }, label = { Text("Fine ₹/day") }, modifier = Modifier.weight(1f))
                            }
                            Spacer(Modifier.height(8.dp))
                            RpgButton(
                                text = "Save Rules",
                                onClick = {
                                    onUpdateConfig(
                                        config.copy(
                                            maxActiveBorrows = maxBooks.toLongOrNull()?.coerceIn(1L, 15L) ?: config.maxActiveBorrows,
                                            finePerDayInr = finePerDay.toLongOrNull()?.coerceIn(1L, 50L) ?: config.finePerDayInr
                                        )
                                    )
                                }
                            )
                        }
                    }
                }

                // Standard Audit Logs (No God Audit Logs ever shown here)
                item { Text("Recent Library & Admin Audit Logs (${auditLogs.size})", style = MaterialTheme.typography.titleMedium) }
                items(auditLogs.take(20), key = { it.id }) { log ->
                    RpgCard(modifier = Modifier.fillMaxWidth()) {
                        Text("${log.action} — ${log.actorName}", style = MaterialTheme.typography.labelMedium, fontWeight = FontWeight.Bold)
                        Text(log.details, style = MaterialTheme.typography.bodySmall)
                    }
                }
            }
        }
    }

    if (showAddBookDialog) {
        var title by remember { mutableStateOf("") }
        var author by remember { mutableStateOf("") }
        var isbn by remember { mutableStateOf("978-1-4028-9999-1") }
        var dept by remember { mutableStateOf("Arcane Literature") }
        var copies by remember { mutableStateOf("3") }
        AlertDialog(
            onDismissRequest = { showAddBookDialog = false },
            title = { Text("Add Library Book") },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(value = title, onValueChange = { title = it }, label = { Text("Book Title") })
                    OutlinedTextField(value = author, onValueChange = { author = it }, label = { Text("Author") })
                    OutlinedTextField(value = isbn, onValueChange = { isbn = it }, label = { Text("ISBN") })
                    OutlinedTextField(value = dept, onValueChange = { dept = it }, label = { Text("Department") })
                    OutlinedTextField(value = copies, onValueChange = { copies = it }, label = { Text("Total Copies") })
                }
            },
            confirmButton = {
                Button(
                    onClick = {
                        val c = copies.toLongOrNull()?.coerceAtLeast(1L) ?: 1L
                        onUpsertBook(
                            Book(
                                title = title.trim(),
                                author = author.trim(),
                                isbn = isbn.trim(),
                                department = dept.trim(),
                                category = dept.trim(),
                                totalCopies = c,
                                availableCopies = c
                            )
                        )
                        showAddBookDialog = false
                    },
                    enabled = title.isNotBlank() && author.isNotBlank()
                ) { Text("Add Book") }
            },
            dismissButton = { TextButton(onClick = { showAddBookDialog = false }) { Text("Cancel") } }
        )
    }
}
