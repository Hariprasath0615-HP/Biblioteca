package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import com.example.model.*
import com.example.ui.components.*
import com.example.ui.theme.*
import java.text.SimpleDateFormat
import java.util.Calendar
import java.util.Date
import java.util.Locale

@Composable
fun HouseHallScreen(
    user: UserAccount,
    houses: List<House>,
    academyProfiles: List<AcademyProfile>,
    assignments: List<HouseAssignment>,
    config: AppConfig,
    onSubmitAssignment: (HouseAssignment, String) -> Unit
) {
    var selectedTab by remember { mutableIntStateOf(0) } // 0 = Standings, 1 = Assignments, 2 = Rules & Analytics
    var period by remember { mutableIntStateOf(0) } // 0 = Total, 1 = Weekly, 2 = Monthly
    var activeAssignment by remember { mutableStateOf<HouseAssignment?>(null) }
    var submissionText by remember { mutableStateOf("") }

    val sortedHouses = remember(houses, period) {
        when (period) {
            1 -> houses.sortedByDescending { it.weeklyPoints }
            2 -> houses.sortedByDescending { it.monthlyPoints }
            else -> houses.sortedByDescending { it.totalPoints }
        }
    }
    val memberRankings = remember(academyProfiles) {
        academyProfiles.filter { it.approvalStatus == ApprovalStatus.APPROVED.name }.sortedByDescending { it.housePoints }
    }

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        item {
            RpgCard(containerColor = houseColor(user.houseId).copy(alpha = 0.12f), borderColor = houseColor(user.houseId)) {
                Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                    Column {
                        Text("Academy House Hall", style = MaterialTheme.typography.headlineSmall)
                        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            HouseCrestBadge(user.houseId)
                            Text("Your Points: ${user.housePoints}", style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold)
                        }
                    }
                    Icon(Icons.Filled.Shield, contentDescription = null, tint = houseColor(user.houseId), modifier = Modifier.size(34.dp))
                }
            }
        }

        item {
            TabRow(selectedTabIndex = selectedTab) {
                Tab(selected = selectedTab == 0, onClick = { selectedTab = 0 }, text = { Text("Standings") })
                Tab(selected = selectedTab == 1, onClick = { selectedTab = 1 }, text = { Text("Assignments") })
                Tab(selected = selectedTab == 2, onClick = { selectedTab = 2 }, text = { Text("Analytics") })
            }
        }

        when (selectedTab) {
            0 -> {
                item {
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        listOf("All-Time", "Weekly", "Monthly").forEachIndexed { idx, label ->
                            FilterChip(selected = period == idx, onClick = { period = idx }, label = { Text(label) })
                        }
                    }
                }
                items(sortedHouses, key = { it.id }) { house ->
                    val pts = when (period) {
                        1 -> house.weeklyPoints
                        2 -> house.monthlyPoints
                        else -> house.totalPoints
                    }
                    val clr = houseColor(house.id)
                    RpgCard(modifier = Modifier.fillMaxWidth(), borderColor = clr) {
                        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                            Column(Modifier.weight(1f)) {
                                Text(house.name, style = MaterialTheme.typography.titleLarge, color = clr)
                                Text(house.motto, style = MaterialTheme.typography.labelMedium, fontWeight = FontWeight.Bold)
                                Text(house.description, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                            }
                            Column(horizontalAlignment = Alignment.End) {
                                Text("$pts", style = MaterialTheme.typography.headlineMedium, color = clr)
                                Text("pts • ${house.memberCount} members", style = MaterialTheme.typography.labelSmall)
                            }
                        }
                    }
                }
                item {
                    Text("Top House Scholars", style = MaterialTheme.typography.titleMedium)
                }
                items(memberRankings.take(15), key = { it.authUid }) { member ->
                    RpgCard(modifier = Modifier.fillMaxWidth()) {
                        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                HouseCrestBadge(member.houseId)
                                Column {
                                    Text(member.displayName, style = MaterialTheme.typography.titleSmall)
                                    Text("${member.role} • ${member.activePetName.ifBlank { "Egg" }}", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                                }
                            }
                            Text("${member.housePoints} pts", style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold)
                        }
                    }
                }
            }

            1 -> {
                items(assignments.filter { it.active }, key = { it.id }) { assign ->
                    RpgCard(modifier = Modifier.fillMaxWidth()) {
                        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                            Text(assign.title, style = MaterialTheme.typography.titleMedium, modifier = Modifier.weight(1f))
                            Surface(shape = RoundedCornerShape(50), color = SoftGoldBg) {
                                Text("+${assign.pointsReward} pts", style = MaterialTheme.typography.labelSmall, color = Color(0xFF4F380E), modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp))
                            }
                        }
                        Spacer(Modifier.height(4.dp))
                        Text("${assign.assignmentType} • Due: ${assign.dueDateLabel}", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.primary)
                        Spacer(Modifier.height(6.dp))
                        Text(assign.description, style = MaterialTheme.typography.bodySmall)
                        Spacer(Modifier.height(10.dp))
                        RpgButton(
                            text = "Submit Entry",
                            icon = Icons.Filled.EditNote,
                            onClick = {
                                activeAssignment = assign
                                submissionText = ""
                            },
                            testTag = "submit_assignment_${assign.id}"
                        )
                    }
                }
            }

            2 -> {
                item {
                    RpgCard(modifier = Modifier.fillMaxWidth()) {
                        Text("Your Scholar Analytics", style = MaterialTheme.typography.titleMedium)
                        Spacer(Modifier.height(8.dp))
                        Text("Completed Borrow Cycles: ${user.completedBorrowCycles}", style = MaterialTheme.typography.bodyMedium)
                        Text("Consecutive On-Time Returns: ${user.consecOnTimeReturns}", style = MaterialTheme.typography.bodyMedium)
                        Text("Verified Reading Days: ${user.eggReadingDays}", style = MaterialTheme.typography.bodyMedium)
                        Text("Sparring Wins / Losses: ${user.sparringWins} / ${user.sparringLosses}", style = MaterialTheme.typography.bodyMedium)
                        Text("Dungeon Victories: ${user.dungeonVictories}", style = MaterialTheme.typography.bodyMedium)
                    }
                }
                item {
                    RpgCard(modifier = Modifier.fillMaxWidth()) {
                        Text("Official House Point Rules", style = MaterialTheme.typography.titleMedium)
                        Spacer(Modifier.height(6.dp))
                        Text("• Book Issued: +${config.pointsBorrow} pts")
                        Text("• On-Time Return: +${config.pointsOnTimeReturn} pts")
                        Text("• Completed Borrow Cycle: +${config.pointsCompletedCycle} pts")
                        Text("• Verified Reading Session: +${config.pointsReadingVerified} pts")
                        Text("• 5-Book On-Time Streak Bonus: +${config.pointsFiveStreak} pts")
                    }
                }
            }
        }
    }

    if (activeAssignment != null) {
        val target = activeAssignment!!
        AlertDialog(
            onDismissRequest = { activeAssignment = null },
            title = { Text(target.title) },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text("Reward: +${target.pointsReward} House Points", style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.primary)
                    OutlinedTextField(
                        value = submissionText,
                        onValueChange = { submissionText = it },
                        label = { Text("Write your answer / reflection") },
                        minLines = 3,
                        modifier = Modifier.fillMaxWidth()
                    )
                }
            },
            confirmButton = {
                Button(
                    onClick = {
                        onSubmitAssignment(target, submissionText)
                        activeAssignment = null
                    },
                    enabled = submissionText.trim().length >= 5
                ) { Text("Submit") }
            },
            dismissButton = { TextButton(onClick = { activeAssignment = null }) { Text("Cancel") } }
        )
    }
}

@Composable
fun CalendarObservatoryScreen(
    events: List<CalendarEvent>,
    myBorrows: List<BorrowRecord>
) {
    val dateFmt = remember { SimpleDateFormat("yyyy-MM-dd", Locale.US) }
    val monthTitleFmt = remember { SimpleDateFormat("MMMM yyyy", Locale.US) }
    val todayIso = remember { dateFmt.format(Date()) }

    var monthOffset by remember { mutableIntStateOf(0) }
    var selectedDateIso by remember { mutableStateOf(todayIso) }

    val monthCal = remember(monthOffset) {
        Calendar.getInstance().apply {
            set(Calendar.DAY_OF_MONTH, 1)
            add(Calendar.MONTH, monthOffset)
        }
    }
    val monthLabel = remember(monthCal) { monthTitleFmt.format(monthCal.time) }
    val yearInt = monthCal.get(Calendar.YEAR)
    val monthInt = monthCal.get(Calendar.MONTH)
    val firstDayOfWeekOffset = monthCal.get(Calendar.DAY_OF_WEEK) - Calendar.SUNDAY // 0..6
    val daysInMonth = monthCal.getActualMaximum(Calendar.DAY_OF_MONTH)
    val monthPrefix = remember(yearInt, monthInt) {
        String.format(Locale.US, "%04d-%02d-", yearInt, monthInt + 1)
    }

    val allCombinedEvents = remember(events, myBorrows) {
        val dueEvents = myBorrows.filter { it.status == BorrowStatus.ISSUED.name && it.dueAt != null }.map { rec ->
            CalendarEvent(
                id = "due_${rec.id}",
                title = "Book Due: ${rec.bookTitle}",
                description = "Return copy ${rec.copyCode} on time for +15 House Points!",
                category = "Borrowing Due Date",
                dateIso = dateFmt.format(rec.dueAt!!.toDate()),
                timeLabel = "Library Desk"
            )
        }
        (dueEvents + events).sortedBy { it.dateIso }
    }

    val eventsByDate = remember(allCombinedEvents) {
        allCombinedEvents.groupBy { it.dateIso }
    }
    val selectedDayEvents = eventsByDate[selectedDateIso].orEmpty()
    val monthEvents = remember(allCombinedEvents, monthPrefix) {
        allCombinedEvents.filter { it.dateIso.startsWith(monthPrefix) }
    }

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        item {
            RpgCard(containerColor = PowderBlue.copy(alpha = 0.55f), borderColor = ArcaneBlue) {
                Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                    Column(Modifier.weight(1f)) {
                        Text("Monthly Calendar Observatory", style = MaterialTheme.typography.headlineSmall)
                        Text("Tap any date to inspect book deadlines, competitions, and academy events.", style = MaterialTheme.typography.bodySmall)
                    }
                    Icon(Icons.Filled.CalendarMonth, contentDescription = null, tint = ArcaneBlue, modifier = Modifier.size(32.dp))
                }
            }
        }

        // Interactive Monthly Calendar Grid
        item {
            RpgCard(modifier = Modifier.fillMaxWidth()) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    IconButton(onClick = { monthOffset-- }, modifier = Modifier.testTag("calendar_prev_month")) {
                        Icon(Icons.Filled.ChevronLeft, contentDescription = "Previous month")
                    }
                    Text(monthLabel, style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.Bold)
                    IconButton(onClick = { monthOffset++ }, modifier = Modifier.testTag("calendar_next_month")) {
                        Icon(Icons.Filled.ChevronRight, contentDescription = "Next month")
                    }
                }
                Spacer(Modifier.height(8.dp))
                Row(Modifier.fillMaxWidth()) {
                    listOf("Sun", "Mon", "Tue", "Wed", "Thu", "Fri", "Sat").forEach { dayName ->
                        Text(
                            dayName,
                            modifier = Modifier.weight(1f),
                            textAlign = TextAlign.Center,
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            fontWeight = FontWeight.Bold
                        )
                    }
                }
                Spacer(Modifier.height(6.dp))

                val cells = buildList<Int?> {
                    repeat(firstDayOfWeekOffset) { add(null) }
                    for (d in 1..daysInMonth) add(d)
                    while (size % 7 != 0) add(null)
                }
                Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                    cells.chunked(7).forEach { week ->
                        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                            week.forEach { dayNum ->
                                if (dayNum == null) {
                                    Spacer(Modifier.weight(1f).height(48.dp))
                                } else {
                                    val iso = monthPrefix + String.format(Locale.US, "%02d", dayNum)
                                    val isToday = iso == todayIso
                                    val isSelected = iso == selectedDateIso
                                    val hasEvents = !eventsByDate[iso].isNullOrEmpty()
                                    Surface(
                                        modifier = Modifier
                                            .weight(1f)
                                            .heightIn(min = 48.dp)
                                            .clickable { selectedDateIso = iso },
                                        shape = RoundedCornerShape(12.dp),
                                        color = when {
                                            isSelected -> MaterialTheme.colorScheme.primary
                                            isToday -> MaterialTheme.colorScheme.primaryContainer
                                            else -> MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.35f)
                                        },
                                        border = if (isToday && !isSelected) BorderStroke(1.5.dp, MaterialTheme.colorScheme.primary) else null
                                    ) {
                                        Column(
                                            modifier = Modifier.fillMaxSize().padding(vertical = 6.dp),
                                            horizontalAlignment = Alignment.CenterHorizontally,
                                            verticalArrangement = Arrangement.Center
                                        ) {
                                            Text(
                                                "$dayNum",
                                                style = MaterialTheme.typography.labelMedium,
                                                color = if (isSelected) MaterialTheme.colorScheme.onPrimary else MaterialTheme.colorScheme.onSurface,
                                                fontWeight = if (isSelected || isToday) FontWeight.Bold else FontWeight.Normal
                                            )
                                            if (hasEvents) {
                                                Spacer(Modifier.height(3.dp))
                                                Box(
                                                    Modifier
                                                        .size(6.dp)
                                                        .clip(CircleShape)
                                                        .background(if (isSelected) MutedGold else RoseQuartz)
                                                )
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

        item {
            Text("Schedule for $selectedDateIso", style = MaterialTheme.typography.titleMedium)
        }

        if (selectedDayEvents.isEmpty()) {
            item {
                RpgCard(modifier = Modifier.fillMaxWidth()) {
                    Text("No scheduled deadlines or events on $selectedDateIso.", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                }
            }
        } else {
            items(selectedDayEvents, key = { "sel_${it.id}" }) { evt ->
                RpgCard(modifier = Modifier.fillMaxWidth(), borderColor = MaterialTheme.colorScheme.primary) {
                    Text(evt.title, style = MaterialTheme.typography.titleMedium)
                    Text("${evt.category} • ${evt.timeLabel}", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.primary)
                    Spacer(Modifier.height(4.dp))
                    Text(evt.description, style = MaterialTheme.typography.bodySmall)
                }
            }
        }

        item {
            Text("All Events in $monthLabel (${monthEvents.size})", style = MaterialTheme.typography.titleMedium)
        }

        if (monthEvents.isEmpty()) {
            item {
                EmptyStateRpg(MessengerAnimal.OWL, "Quiet Month", "No events recorded for $monthLabel.")
            }
        } else {
            items(monthEvents, key = { "mon_${it.id}" }) { evt ->
                RpgCard(modifier = Modifier.fillMaxWidth()) {
                    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                        Surface(shape = RoundedCornerShape(10.dp), color = MaterialTheme.colorScheme.primaryContainer) {
                            Text(evt.dateIso, style = MaterialTheme.typography.labelMedium, modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp), fontWeight = FontWeight.Bold)
                        }
                        Text(evt.category, style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.primary)
                    }
                    Spacer(Modifier.height(6.dp))
                    Text(evt.title, style = MaterialTheme.typography.titleMedium)
                    Text("${evt.timeLabel} • ${evt.description}", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                }
            }
        }
    }
}
