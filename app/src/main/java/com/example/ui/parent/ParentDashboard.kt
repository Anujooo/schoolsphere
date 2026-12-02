package com.example.ui.parent

import android.content.Intent
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.data.local.*
import com.example.data.model.AppLanguage
import com.example.data.model.DisciplineSeverity
import com.example.data.model.UserRole
import com.example.ui.components.*
import com.example.ui.i18n.LocalAppStrings
import com.example.ui.theme.*
import com.example.viewmodel.SchoolSphereViewModel

enum class ParentTab { OVERVIEW, ACADEMICS, FEES, LEAVE_EVENTS }

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ParentDashboard(
    school: SchoolEntity,
    user: UserEntity,
    viewModel: SchoolSphereViewModel,
    language: AppLanguage,
    onToggleLanguage: () -> Unit,
    onOpenSettings: () -> Unit,
    onSignOut: () -> Unit
) {
    val strings = LocalAppStrings.current
    val context = LocalContext.current

    // Strict isolation: ONLY query children linked to this parentUserId in this schoolId!
    // Risk flags are NEVER queried or exposed in the Parent dashboard.
    val parentLinks by viewModel.repository.observeParentLinks(school.schoolId, user.id)
        .collectAsStateWithLifecycle(initialValue = emptyList())
    val allStudents by viewModel.repository.observeAllStudents(school.schoolId)
        .collectAsStateWithLifecycle(initialValue = emptyList())
    val classes by viewModel.repository.observeClasses(school.schoolId)
        .collectAsStateWithLifecycle(initialValue = emptyList())
    val sections by viewModel.repository.observeSections(school.schoolId)
        .collectAsStateWithLifecycle(initialValue = emptyList())
    val subjects by viewModel.repository.observeSubjects(school.schoolId)
        .collectAsStateWithLifecycle(initialValue = emptyList())
    val teachers by viewModel.repository.observeUsersByRole(school.schoolId, UserRole.TEACHER)
        .collectAsStateWithLifecycle(initialValue = emptyList())
    val notifications by viewModel.repository.observeNotifications(school.schoolId, user.id)
        .collectAsStateWithLifecycle(initialValue = emptyList())
    val notices by viewModel.repository.observeNotices(school.schoolId)
        .collectAsStateWithLifecycle(initialValue = emptyList())

    val linkedChildIds = remember(parentLinks) { parentLinks.map { it.studentId }.toSet() }
    val myChildren = remember(allStudents, linkedChildIds) {
        allStudents.filter { it.id in linkedChildIds }
    }

    var selectedChildId by remember(myChildren) {
        mutableStateOf(myChildren.firstOrNull()?.id)
    }
    val selectedChild = myChildren.firstOrNull { it.id == selectedChildId } ?: myChildren.firstOrNull()

    var activeTab by remember { mutableStateOf(ParentTab.OVERVIEW) }
    var showNotificationsSheet by remember { mutableStateOf(false) }
    var showLeaveDialog by remember { mutableStateOf(false) }
    var showMeetingDialog by remember { mutableStateOf(false) }

    val unreadCount = notifications.count { !it.isRead }
    val classMap = remember(classes) { classes.associateBy { it.id } }
    val sectionMap = remember(sections) { sections.associateBy { it.id } }
    val subjectMap = remember(subjects) { subjects.associateBy { it.id } }
    val teacherMap = remember(teachers) { teachers.associateBy { it.id } }

    // Child-scoped reactive streams
    val childAttendance by (selectedChild?.let {
        viewModel.repository.observeAttendanceForStudent(school.schoolId, it.id)
    } ?: kotlinx.coroutines.flow.flowOf(emptyList())).collectAsStateWithLifecycle(initialValue = emptyList())

    val childMarks by (selectedChild?.let {
        viewModel.repository.observeMarksForStudent(school.schoolId, it.id)
    } ?: kotlinx.coroutines.flow.flowOf(emptyList())).collectAsStateWithLifecycle(initialValue = emptyList())

    val childHomework by (selectedChild?.let {
        viewModel.repository.observeHomeworkForSection(school.schoolId, it.classId, it.sectionId)
    } ?: kotlinx.coroutines.flow.flowOf(emptyList())).collectAsStateWithLifecycle(initialValue = emptyList())

    val childDiscipline by (selectedChild?.let {
        viewModel.repository.observeDisciplineForStudent(school.schoolId, it.id)
    } ?: kotlinx.coroutines.flow.flowOf(emptyList())).collectAsStateWithLifecycle(initialValue = emptyList())

    val childPositiveNotes by (selectedChild?.let {
        viewModel.repository.observePositiveNotes(school.schoolId, it.id)
    } ?: kotlinx.coroutines.flow.flowOf(emptyList())).collectAsStateWithLifecycle(initialValue = emptyList())

    val childInvoices by (selectedChild?.let {
        viewModel.repository.observeInvoicesForStudent(school.schoolId, it.id)
    } ?: kotlinx.coroutines.flow.flowOf(emptyList())).collectAsStateWithLifecycle(initialValue = emptyList())

    val childLeaves by (selectedChild?.let {
        viewModel.repository.observeLeaveRequestsForStudent(school.schoolId, it.id)
    } ?: kotlinx.coroutines.flow.flowOf(emptyList())).collectAsStateWithLifecycle(initialValue = emptyList())

    val childMeetings by (selectedChild?.let {
        viewModel.repository.observeMeetingsForStudent(school.schoolId, it.id)
    } ?: kotlinx.coroutines.flow.flowOf(emptyList())).collectAsStateWithLifecycle(initialValue = emptyList())

    val navItems = listOf(
        Triple(ParentTab.OVERVIEW, strings.overview, Icons.Filled.Home),
        Triple(ParentTab.ACADEMICS, "Work & Notes", Icons.Filled.MenuBook),
        Triple(ParentTab.FEES, strings.fees, Icons.Filled.AccountBalanceWallet),
        Triple(ParentTab.LEAVE_EVENTS, "Leave & Events", Icons.Filled.EventNote)
    )

    BoxWithConstraints(modifier = Modifier.fillMaxSize()) {
        val useRail = maxWidth >= 740.dp
        Scaffold(
            topBar = {
                PortalTopAppBar(
                    schoolName = school.name,
                    schoolCode = school.schoolCode,
                    role = UserRole.PARENT,
                    language = language,
                    unreadNotifications = unreadCount,
                    showBell = true,
                    onBellClick = { showNotificationsSheet = true },
                    onToggleLanguage = onToggleLanguage,
                    onOpenSettings = onOpenSettings,
                    onSignOut = onSignOut
                )
            },
            bottomBar = {
                if (!useRail) {
                    Column {
                        HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant, thickness = 1.dp)
                        NavigationBar(containerColor = MaterialTheme.colorScheme.surface) {
                            navItems.forEach { (tab, label, icon) ->
                                NavigationBarItem(
                                    selected = activeTab == tab,
                                    onClick = { activeTab = tab },
                                    icon = { Icon(icon, contentDescription = label) },
                                    label = { Text(label, maxLines = 1) },
                                    modifier = Modifier.testTag("parent_nav_${tab.name.lowercase()}")
                                )
                            }
                        }
                    }
                }
            }
        ) { padding ->
            Row(modifier = Modifier.fillMaxSize().padding(padding)) {
                if (useRail) {
                    NavigationRail {
                        Spacer(Modifier.height(12.dp))
                        navItems.forEach { (tab, label, icon) ->
                            NavigationRailItem(
                                selected = activeTab == tab,
                                onClick = { activeTab = tab },
                                icon = { Icon(icon, contentDescription = label) },
                                label = { Text(label) }
                            )
                        }
                    }
                }

                Column(modifier = Modifier.weight(1f).fillMaxHeight()) {
                    // Child Switcher Strip at Top
                    if (myChildren.isNotEmpty()) {
                        LazyRow(
                            contentPadding = PaddingValues(horizontal = 16.dp, vertical = 10.dp),
                            horizontalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            items(myChildren, key = { it.id }) { child ->
                                val selected = child.id == selectedChild?.id
                                val grade = classMap[child.classId]?.gradeNumber ?: ""
                                val sec = sectionMap[child.sectionId]?.name ?: ""
                                Surface(
                                    shape = RoundedCornerShape(18.dp),
                                    color = if (selected) LeafGreenContainer else MaterialTheme.colorScheme.surface,
                                    tonalElevation = if (selected) 3.dp else 1.dp,
                                    modifier = Modifier
                                        .clip(RoundedCornerShape(18.dp))
                                        .border(
                                            width = if (selected) 2.dp else 1.dp,
                                            color = if (selected) LeafGreenPrimary else MaterialTheme.colorScheme.outlineVariant,
                                            shape = RoundedCornerShape(18.dp)
                                        )
                                        .clickable { selectedChildId = child.id }
                                        .testTag("child_switcher_${child.studentCode}")
                                ) {
                                    Row(
                                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp),
                                        horizontalArrangement = Arrangement.spacedBy(10.dp),
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        AvatarCircle(name = child.fullName, colorHex = child.avatarColorHex, size = 38.dp)
                                        Column {
                                            Text(
                                                text = child.fullName,
                                                style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
                                                color = if (selected) DeepIndigoText else MaterialTheme.colorScheme.onSurface
                                            )
                                            Text(
                                                text = "Class $grade-$sec · ${child.studentCode}",
                                                style = MaterialTheme.typography.labelSmall,
                                                color = if (selected) DeepIndigoMuted else MaterialTheme.colorScheme.onSurfaceVariant
                                            )
                                        }
                                    }
                                }
                            }
                        }
                    }

                    if (selectedChild == null) {
                        Box(modifier = Modifier.fillMaxSize().padding(16.dp)) {
                            EmptyStateCard(
                                icon = Icons.Filled.FamilyRestroom,
                                title = "No Linked Children Found",
                                message = "Contact your school office to link your child's student profile."
                            )
                        }
                    } else {
                        val childSection = sectionMap[selectedChild.sectionId]
                        val classTeacher = childSection?.let { teacherMap[it.classTeacherUserId] }
                        val childClassNotices = notices.filter { it.targetClassId == null || it.targetClassId == selectedChild.classId }

                        when (activeTab) {
                            ParentTab.OVERVIEW -> ParentOverviewContent(
                                school = school,
                                child = selectedChild,
                                classLabel = "${classMap[selectedChild.classId]?.gradeNumber ?: ""}-${childSection?.name ?: ""}",
                                attendance = childAttendance,
                                marks = childMarks,
                                homework = childHomework,
                                positiveNotes = childPositiveNotes,
                                invoices = childInvoices,
                                notices = childClassNotices,
                                subjectMap = subjectMap,
                                classTeacher = classTeacher,
                                onRequestMeeting = { showMeetingDialog = true },
                                onDownloadReportCard = {
                                    val reportText = buildString {
                                        appendLine("SCHOOLSPHERE REPORT CARD — ${school.name}")
                                        appendLine("Student: ${selectedChild.fullName} (${selectedChild.studentCode})")
                                        appendLine("Class: ${classMap[selectedChild.classId]?.gradeNumber}-${childSection?.name} · Academic Year ${school.academicYear}")
                                        appendLine("--------------------------------------------------")
                                        childMarks.forEach { m ->
                                            val sub = subjectMap[m.subjectId]?.name ?: m.subjectId
                                            appendLine("$sub (${m.examName}): ${m.score}/${m.maxScore} — ${m.remark}")
                                        }
                                    }
                                    val intent = Intent(Intent.ACTION_SEND).apply {
                                        type = "text/plain"
                                        putExtra(Intent.EXTRA_SUBJECT, "Report Card - ${selectedChild.fullName}")
                                        putExtra(Intent.EXTRA_TEXT, reportText)
                                    }
                                    context.startActivity(Intent.createChooser(intent, "Share / Save Report Card"))
                                }
                            )
                            ParentTab.ACADEMICS -> ParentHomeworkDisciplineTab(
                                homework = childHomework,
                                discipline = childDiscipline,
                                subjectMap = subjectMap
                            )
                            ParentTab.FEES -> ParentFeesTab(invoices = childInvoices)
                            ParentTab.LEAVE_EVENTS -> ParentLeaveAndEventsTab(
                                leaves = childLeaves,
                                meetings = childMeetings,
                                notices = childClassNotices,
                                onOpenLeaveForm = { showLeaveDialog = true },
                                onOpenMeetingForm = { showMeetingDialog = true }
                            )
                        }
                    }
                }
            }
        }
    }

    // Notification Bell Bottom Sheet
    if (showNotificationsSheet) {
        ModalBottomSheet(onDismissRequest = { showNotificationsSheet = false }) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 20.dp)
                    .padding(bottom = 28.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(strings.notifications, style = MaterialTheme.typography.headlineSmall)
                    Row {
                        TextButton(onClick = { viewModel.markAllNotificationsRead() }) { Text("Mark all read") }
                        TextButton(onClick = {
                            showNotificationsSheet = false
                            onOpenSettings()
                        }) { Text("Preferences") }
                    }
                }
                if (notifications.isEmpty()) {
                    EmptyStateCard(Icons.Filled.NotificationsNone, "All Caught Up!", "No notifications yet.")
                } else {
                    LazyColumn(
                        modifier = Modifier.heightIn(max = 380.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        items(notifications, key = { it.id }) { notif ->
                            val accent = when (notif.type) {
                                "absence", "discipline" -> CoralAccent
                                "positive" -> LeafGreenPrimary
                                "fee_due" -> SunshineYellow
                                else -> SkyBluePrimary
                            }
                            Card(
                                onClick = { viewModel.markNotificationRead(notif.id) },
                                shape = RoundedCornerShape(16.dp),
                                colors = CardDefaults.cardColors(
                                    containerColor = if (notif.isRead) MaterialTheme.colorScheme.surface
                                    else accent.copy(alpha = 0.11f)
                                ),
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        horizontalArrangement = Arrangement.SpaceBetween
                                    ) {
                                        Text(notif.title, style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold)
                                        if (!notif.isRead) StatusPill(text = "New", color = accent)
                                    }
                                    Text(notif.message, style = MaterialTheme.typography.bodySmall)
                                    Text(
                                        DateUtils.formatTimestamp(notif.createdAt),
                                        style = MaterialTheme.typography.labelSmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                }
                            }
                        }
                    }
                }
            }
        }
    }

    // Leave Application Dialog
    if (showLeaveDialog && selectedChild != null) {
        var fromDate by remember { mutableStateOf(DateUtils.daysFromNowIso(1)) }
        var toDate by remember { mutableStateOf(DateUtils.daysFromNowIso(2)) }
        var reason by remember { mutableStateOf("") }
        AlertDialog(
            onDismissRequest = { showLeaveDialog = false },
            title = { Text("Leave Application · ${selectedChild.fullName}") },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(value = fromDate, onValueChange = { fromDate = it }, label = { Text("From Date (YYYY-MM-DD)") }, singleLine = true)
                    OutlinedTextField(value = toDate, onValueChange = { toDate = it }, label = { Text("To Date (YYYY-MM-DD)") }, singleLine = true)
                    OutlinedTextField(value = reason, onValueChange = { reason = it }, label = { Text("Reason") }, minLines = 2)
                }
            },
            confirmButton = {
                Button(
                    enabled = reason.isNotBlank(),
                    onClick = {
                        viewModel.submitLeaveApplication(selectedChild, fromDate.trim(), toDate.trim(), reason.trim())
                        showLeaveDialog = false
                    }
                ) { Text("Submit") }
            },
            dismissButton = { TextButton(onClick = { showLeaveDialog = false }) { Text("Cancel") } }
        )
    }

    // Meeting Request Dialog
    if (showMeetingDialog && selectedChild != null) {
        val classTeacherId = sectionMap[selectedChild.sectionId]?.classTeacherUserId ?: teachers.firstOrNull()?.id.orEmpty()
        val classTeacherName = teacherMap[classTeacherId]?.fullName ?: "Class Teacher"
        var prefDate by remember { mutableStateOf(DateUtils.daysFromNowIso(3)) }
        var topic by remember { mutableStateOf("") }
        AlertDialog(
            onDismissRequest = { showMeetingDialog = false },
            title = { Text("Meet $classTeacherName") },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(value = prefDate, onValueChange = { prefDate = it }, label = { Text("Preferred Date (YYYY-MM-DD)") }, singleLine = true)
                    OutlinedTextField(value = topic, onValueChange = { topic = it }, label = { Text("Discussion Topic") }, minLines = 2)
                }
            },
            confirmButton = {
                Button(
                    enabled = topic.isNotBlank() && classTeacherId.isNotBlank(),
                    onClick = {
                        viewModel.submitMeetingRequest(selectedChild, classTeacherId, prefDate.trim(), topic.trim())
                        showMeetingDialog = false
                    }
                ) { Text("Request Slot") }
            },
            dismissButton = { TextButton(onClick = { showMeetingDialog = false }) { Text("Cancel") } }
        )
    }
}

@Composable
private fun ParentOverviewContent(
    school: SchoolEntity,
    child: StudentEntity,
    classLabel: String,
    attendance: List<AttendanceEntity>,
    marks: List<MarkEntity>,
    homework: List<HomeworkEntity>,
    positiveNotes: List<PositiveNoteEntity>,
    invoices: List<FeeInvoiceEntity>,
    notices: List<NoticeEntity>,
    subjectMap: Map<String, SubjectEntity>,
    classTeacher: UserEntity?,
    onRequestMeeting: () -> Unit,
    onDownloadReportCard: () -> Unit
) {
    val strings = LocalAppStrings.current
    val todayAtt = attendance.firstOrNull { it.dateIso == DateUtils.todayIso() }
    val presentLabel = if (todayAtt?.isPresent == false) "Absent" else "Present"
    val nextExamNotice = notices.firstOrNull { it.category == "exam" }?.title ?: "No exam scheduled"
    val pendingFees = invoices.sumOf { (it.amountDue - it.amountPaid).coerceAtLeast(0) }

    // Marks progress chart points averaged per exam
    val progressPoints = remember(marks) {
        marks.groupBy { it.examOrder to it.examName }
            .toList()
            .sortedBy { it.first.first }
            .map { (key, list) ->
                val avg = list.map { (it.score * 100f) / it.maxScore.coerceAtLeast(1) }.average().toFloat()
                key.second to avg
            }
    }

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        // Daily Summary Card
        item {
            Surface(
                shape = RoundedCornerShape(24.dp),
                color = SunshineYellowContainer,
                shadowElevation = 2.dp,
                modifier = Modifier.fillMaxWidth().testTag("parent_daily_summary_card")
            ) {
                Column(modifier = Modifier.padding(18.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.CenterVertically) {
                        Icon(Icons.Filled.WbSunny, contentDescription = null, tint = SunshineYellow)
                        Text(
                            text = "${strings.dailySummary} · ${child.fullName.substringBefore(" ")}",
                            style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                            color = DeepIndigoText
                        )
                    }
                    Text(
                        text = "Today: $presentLabel, ${homework.size} homework due, $nextExamNotice.",
                        style = MaterialTheme.typography.bodyLarge.copy(fontWeight = FontWeight.Medium),
                        color = DeepIndigoText
                    )
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        StatusPill(text = "Today: $presentLabel", color = if (presentLabel == "Present") LeafGreenPrimary else CoralAccent)
                        StatusPill(text = if (pendingFees == 0) "Fees Paid" else "Due: ₹$pendingFees", color = if (pendingFees == 0) LeafGreenPrimary else CoralAccent)
                    }
                }
            }
        }

        // Positive Notes from Teachers (Prominent!)
        if (positiveNotes.isNotEmpty()) {
            item {
                SectionHeader(title = strings.positiveNotes, subtitle = "Moments to celebrate at home!")
            }
            items(positiveNotes, key = { it.id }) { note ->
                Card(
                    shape = RoundedCornerShape(22.dp),
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                    elevation = CardDefaults.cardElevation(defaultElevation = 2.dp),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .background(
                                Brush.horizontalGradient(
                                    listOf(LeafGreenPrimary.copy(alpha = 0.14f), SunshineYellow.copy(alpha = 0.08f))
                                )
                            )
                            .padding(16.dp)
                    ) {
                        Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Row(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.CenterVertically) {
                                    Icon(Icons.Filled.EmojiEvents, contentDescription = null, tint = SunshineYellow)
                                    Text(note.badgeTitle, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                                }
                                StatusPill(text = "Praise", color = LeafGreenPrimary)
                            }
                            Text(note.message, style = MaterialTheme.typography.bodyMedium)
                            Text(
                                text = "— ${note.teacherName} · ${DateUtils.formatTimestamp(note.createdAt)}",
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }
                }
            }
        }

        // Attendance Calendar Strip
        item {
            Card(
                shape = RoundedCornerShape(22.dp),
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                elevation = CardDefaults.cardElevation(defaultElevation = 2.dp),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    val pct = if (attendance.isEmpty()) 100 else (attendance.count { it.isPresent } * 100) / attendance.size
                    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                        Column {
                            Text("Attendance Calendar", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                            Text("Last 10 school days", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                        }
                        StatusPill(text = "$pct% Present", color = if (pct >= 85) LeafGreenPrimary else RiskYellow)
                    }
                    AttendanceCalendarStrip(
                        records = attendance.map { DateUtils.shortDate(it.dateIso) to it.isPresent }
                    )
                }
            }
        }

        // Marks Progress Chart + Report Card Download
        item {
            ProgressLineChartCard(
                title = "Academic Progress · Class $classLabel",
                subtitle = "Average score across recent assessments",
                points = progressPoints,
                lineColor = SkyBluePrimary
            )
        }
        item {
            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                FilledTonalButton(
                    onClick = onDownloadReportCard,
                    shape = RoundedCornerShape(16.dp),
                    modifier = Modifier.weight(1f).testTag("download_report_card_button")
                ) {
                    Icon(Icons.Filled.Download, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(Modifier.width(6.dp))
                    Text("Report Card")
                }
                Button(
                    onClick = onRequestMeeting,
                    colors = ButtonDefaults.buttonColors(containerColor = LeafGreenPrimary),
                    shape = RoundedCornerShape(16.dp),
                    modifier = Modifier.weight(1f).testTag("request_meeting_button")
                ) {
                    Icon(Icons.Filled.CalendarMonth, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(Modifier.width(6.dp))
                    Text("Meet Teacher", color = Color.White)
                }
            }
        }

        // Recent Marks List
        item {
            SectionHeader(title = "Recent Marks")
        }
        items(marks.sortedByDescending { it.recordedAt }.take(6)) { m ->
            val sub = subjectMap[m.subjectId]?.name ?: m.subjectId
            Card(
                shape = RoundedCornerShape(16.dp),
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                modifier = Modifier.fillMaxWidth()
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth().padding(14.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text("$sub · ${m.examName}", style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold)
                        if (m.remark.isNotBlank()) {
                            Text(m.remark, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                        }
                    }
                    StatusPill(
                        text = "${m.score}/${m.maxScore}",
                        color = if (m.score >= 75) LeafGreenPrimary else if (m.score >= 55) SunshineYellow else CoralAccent
                    )
                }
            }
        }

        // Class Teacher Contact Card
        if (classTeacher != null) {
            item {
                Card(
                    shape = RoundedCornerShape(22.dp),
                    colors = CardDefaults.cardColors(containerColor = SkyBlueContainer.copy(alpha = 0.5f)),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth().padding(16.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                            Text("Class Teacher Contact", style = MaterialTheme.typography.labelMedium, color = SkyBluePrimary, fontWeight = FontWeight.Bold)
                            Text(classTeacher.fullName, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                            Text("${classTeacher.email} · ${classTeacher.phone}", style = MaterialTheme.typography.bodySmall)
                        }
                        IconButton(onClick = onRequestMeeting) {
                            Icon(Icons.Filled.Event, contentDescription = "Request meeting", tint = SkyBluePrimary)
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun ParentHomeworkDisciplineTab(
    homework: List<HomeworkEntity>,
    discipline: List<DisciplineRecordEntity>,
    subjectMap: Map<String, SubjectEntity>
) {
    val activeStrikes = discipline.filter { !it.isCorrected }
        .sumOf { DisciplineSeverity.fromDb(it.severity).strikeWeight }

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        item { SectionHeader(title = "Homework & Projects Due", subtitle = "${homework.size} active tasks") }
        if (homework.isEmpty()) {
            item { EmptyStateCard(Icons.Filled.DoneAll, "No Homework Due", "Everything is up to date!") }
        } else {
            items(homework, key = { it.id }) { hw ->
                val sub = subjectMap[hw.subjectId]?.name ?: "Subject"
                Card(
                    shape = RoundedCornerShape(20.dp),
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                            StatusPill(text = sub, color = SkyBluePrimary)
                            StatusPill(text = "Due ${DateUtils.shortDate(hw.dueDateIso)}", color = SunshineYellow)
                        }
                        Text(hw.title, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                        Text(hw.description, style = MaterialTheme.typography.bodySmall)
                        if (hw.attachmentName.isNotBlank()) {
                            Text("Attachment: ${hw.attachmentName}", style = MaterialTheme.typography.labelSmall, color = SkyBluePrimary)
                        }
                    }
                }
            }
        }

        item {
            Spacer(Modifier.height(6.dp))
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text("Discipline Notes", style = MaterialTheme.typography.titleLarge)
                StatusPill(
                    text = "Strike Count: $activeStrikes",
                    color = if (activeStrikes == 0) LeafGreenPrimary else CoralAccent
                )
            }
        }
        if (discipline.isEmpty()) {
            item {
                EmptyStateCard(
                    icon = Icons.Filled.Verified,
                    title = "Clean Conduct Record",
                    message = "No discipline entries recorded.",
                    accentColor = LeafGreenPrimary
                )
            }
        } else {
            items(discipline, key = { it.id }) { rec ->
                val sev = DisciplineSeverity.fromDb(rec.severity)
                val c = when (sev) {
                    DisciplineSeverity.SERIOUS -> RiskRed
                    DisciplineSeverity.MODERATE -> RiskYellow
                    DisciplineSeverity.MINOR -> SkyBluePrimary
                }
                Card(
                    shape = RoundedCornerShape(18.dp),
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                            Text(rec.category, style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold)
                            StatusPill(text = sev.name, color = c)
                        }
                        Text(rec.note, style = MaterialTheme.typography.bodySmall)
                        Text("Logged by ${rec.reportedByName} · ${DateUtils.formatTimestamp(rec.createdAt)}", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    }
                }
            }
        }
    }
}

@Composable
private fun ParentFeesTab(invoices: List<FeeInvoiceEntity>) {
    val totalDue = invoices.sumOf { it.amountDue }
    val totalPaid = invoices.sumOf { it.amountPaid }
    val balance = (totalDue - totalPaid).coerceAtLeast(0)

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        item {
            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                StatHighlightCard("Paid", "₹$totalPaid", "Cleared fees", Icons.Filled.CheckCircle, LeafGreenPrimary, Modifier.weight(1f))
                StatHighlightCard("Pending", "₹$balance", if (balance == 0) "All clear!" else "Balance due", Icons.Filled.AccountBalanceWallet, if (balance == 0) LeafGreenPrimary else CoralAccent, Modifier.weight(1f))
            }
        }
        items(invoices, key = { it.id }) { inv ->
            val rem = (inv.amountDue - inv.amountPaid).coerceAtLeast(0)
            val statusColor = when (inv.status) {
                "paid" -> LeafGreenPrimary
                "overdue" -> RiskRed
                "partial" -> SunshineYellow
                else -> SkyBluePrimary
            }
            Card(
                shape = RoundedCornerShape(20.dp),
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                        Text(inv.title, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                        StatusPill(text = inv.status.uppercase(), color = statusColor)
                    }
                    Text("Total: ₹${inv.amountDue}  ·  Paid: ₹${inv.amountPaid}  ·  Balance: ₹$rem", style = MaterialTheme.typography.bodySmall)
                    Text("Due Date: ${DateUtils.shortDate(inv.dueDateIso)}", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                }
            }
        }
    }
}

@Composable
private fun ParentLeaveAndEventsTab(
    leaves: List<LeaveRequestEntity>,
    meetings: List<MeetingRequestEntity>,
    notices: List<NoticeEntity>,
    onOpenLeaveForm: () -> Unit,
    onOpenMeetingForm: () -> Unit
) {
    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        item {
            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                Button(
                    onClick = onOpenLeaveForm,
                    shape = RoundedCornerShape(16.dp),
                    modifier = Modifier.weight(1f).testTag("apply_leave_button")
                ) {
                    Icon(Icons.Filled.EventBusy, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(Modifier.width(6.dp))
                    Text("Apply Leave")
                }
                FilledTonalButton(
                    onClick = onOpenMeetingForm,
                    shape = RoundedCornerShape(16.dp),
                    modifier = Modifier.weight(1f)
                ) {
                    Icon(Icons.Filled.Groups, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(Modifier.width(6.dp))
                    Text("Book Meeting")
                }
            }
        }

        if (leaves.isNotEmpty()) {
            item { SectionHeader(title = "Leave Applications") }
            items(leaves, key = { it.id }) { lr ->
                val c = when (lr.status) {
                    "approved" -> LeafGreenPrimary
                    "rejected" -> RiskRed
                    else -> SunshineYellow
                }
                Card(shape = RoundedCornerShape(18.dp), modifier = Modifier.fillMaxWidth()) {
                    Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                            Text("${DateUtils.shortDate(lr.fromDateIso)} → ${DateUtils.shortDate(lr.toDateIso)}", style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold)
                            StatusPill(text = lr.status.uppercase(), color = c)
                        }
                        Text(lr.reason, style = MaterialTheme.typography.bodySmall)
                    }
                }
            }
        }

        if (meetings.isNotEmpty()) {
            item { SectionHeader(title = "Teacher Meeting Requests") }
            items(meetings, key = { it.id }) { m ->
                Card(shape = RoundedCornerShape(18.dp), modifier = Modifier.fillMaxWidth()) {
                    Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                        Text("Preferred Date: ${DateUtils.shortDate(m.preferredDateIso)}", style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold)
                        Text(m.topic, style = MaterialTheme.typography.bodySmall)
                    }
                }
            }
        }

        item { SectionHeader(title = "School Notices & Events Calendar") }
        items(notices, key = { it.id }) { n ->
            Card(
                shape = RoundedCornerShape(20.dp),
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                        StatusPill(text = n.category.uppercase(), color = SkyBluePrimary)
                        n.eventDateIso?.let { StatusPill(text = DateUtils.shortDate(it), color = SunshineYellow) }
                    }
                    Text(n.title, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                    Text(n.body, style = MaterialTheme.typography.bodySmall)
                    Text("Posted by ${n.postedByName}", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                }
            }
        }
    }
}
