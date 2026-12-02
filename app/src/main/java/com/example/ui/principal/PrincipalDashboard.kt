package com.example.ui.principal

import android.content.Intent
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
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.data.local.*
import com.example.data.model.AppLanguage
import com.example.data.model.UserRole
import com.example.ui.components.*
import com.example.ui.i18n.LocalAppStrings
import com.example.ui.insights.EarlySupportPanel
import com.example.ui.theme.*
import com.example.viewmodel.SchoolSphereViewModel

enum class PrincipalTab { OVERVIEW, EARLY_SUPPORT, TEACHERS_REVENUE, APPROVALS }

@Composable
fun PrincipalDashboard(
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
    val todayIso = remember { DateUtils.todayIso() }

    val classes by viewModel.repository.observeClasses(school.schoolId).collectAsStateWithLifecycle(emptyList())
    val sections by viewModel.repository.observeSections(school.schoolId).collectAsStateWithLifecycle(emptyList())
    val students by viewModel.repository.observeAllStudents(school.schoolId).collectAsStateWithLifecycle(emptyList())
    val teachers by viewModel.repository.observeUsersByRole(school.schoolId, UserRole.TEACHER).collectAsStateWithLifecycle(emptyList())
    val assignments by viewModel.repository.observeAllAssignments(school.schoolId).collectAsStateWithLifecycle(emptyList())
    val todayAtt by viewModel.repository.observeAttendanceForDate(school.schoolId, todayIso).collectAsStateWithLifecycle(emptyList())
    val allMarks by viewModel.repository.observeAllMarks(school.schoolId).collectAsStateWithLifecycle(emptyList())
    val allHomework by viewModel.repository.observeAllHomework(school.schoolId).collectAsStateWithLifecycle(emptyList())
    val allDiscipline by viewModel.repository.observeAllDiscipline(school.schoolId).collectAsStateWithLifecycle(emptyList())
    val invoices by viewModel.repository.observeAllInvoices(school.schoolId).collectAsStateWithLifecycle(emptyList())
    val accountEntries by viewModel.repository.observeAccountEntries(school.schoolId).collectAsStateWithLifecycle(emptyList())
    val leaveRequests by viewModel.repository.observeAllLeaveRequests(school.schoolId).collectAsStateWithLifecycle(emptyList())
    val riskFlags by viewModel.repository.observeRiskFlags(school.schoolId).collectAsStateWithLifecycle(emptyList())
    val aiState by viewModel.aiCardState.collectAsStateWithLifecycle()
    val isRecomputing by viewModel.isRecomputingRisk.collectAsStateWithLifecycle()

    var activeTab by remember { mutableStateOf(PrincipalTab.OVERVIEW) }

    val navItems = listOf(
        Triple(PrincipalTab.OVERVIEW, strings.overview, Icons.Filled.Dashboard),
        Triple(PrincipalTab.EARLY_SUPPORT, strings.earlySupport, Icons.Filled.VolunteerActivism),
        Triple(PrincipalTab.TEACHERS_REVENUE, "Staff & Revenue", Icons.Filled.BarChart),
        Triple(PrincipalTab.APPROVALS, strings.approvals, Icons.Filled.Approval)
    )

    val presentCount = remember(students, todayAtt) {
        val map = todayAtt.associateBy { it.studentId }
        students.count { map[it.id]?.isPresent != false }
    }
    val attendancePct = if (students.isEmpty()) 0 else (presentCount * 100) / students.size
    val feesCollected = invoices.sumOf { it.amountPaid }
    val feesPending = invoices.sumOf { (it.amountDue - it.amountPaid).coerceAtLeast(0) }
    val seriousDiscipline = allDiscipline.filter { it.severity == "serious" && !it.isCorrected }
    val highRiskCount = riskFlags.count { it.level == "red" && it.status == "active" }

    BoxWithConstraints(modifier = Modifier.fillMaxSize()) {
        val useRail = maxWidth >= 740.dp
        Scaffold(
            topBar = {
                PortalTopAppBar(
                    schoolName = school.name,
                    schoolCode = school.schoolCode,
                    role = UserRole.PRINCIPAL,
                    language = language,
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
                                    modifier = Modifier.testTag("principal_nav_${tab.name.lowercase()}")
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

                Box(modifier = Modifier.weight(1f).fillMaxHeight()) {
                    when (activeTab) {
                        PrincipalTab.OVERVIEW -> PrincipalOverviewTab(
                            school = school,
                            principalName = user.fullName,
                            classes = classes,
                            students = students,
                            teachers = teachers,
                            attendancePct = attendancePct,
                            presentCount = presentCount,
                            feesCollected = feesCollected,
                            feesPending = feesPending,
                            seriousDiscipline = seriousDiscipline,
                            highRiskCount = highRiskCount,
                            allMarks = allMarks,
                            onOpenEarlySupport = { activeTab = PrincipalTab.EARLY_SUPPORT },
                            onDownloadMonthlyReport = {
                                val report = buildString {
                                    appendLine("MONTHLY EXECUTIVE REPORT — ${school.name} (${school.schoolCode})")
                                    appendLine("Generated: ${DateUtils.todayDisplay()}")
                                    appendLine("Total Students: ${students.size} | Teachers: ${teachers.size}")
                                    appendLine("Attendance Today: $attendancePct% ($presentCount/${students.size})")
                                    appendLine("Fees Collected: ₹$feesCollected | Pending Dues: ₹$feesPending")
                                    appendLine("Active Serious Discipline Cases: ${seriousDiscipline.size}")
                                    appendLine("Early Support Red Flags: $highRiskCount")
                                }
                                val intent = Intent(Intent.ACTION_SEND).apply {
                                    type = "text/plain"
                                    putExtra(Intent.EXTRA_SUBJECT, "${school.name} Monthly Report")
                                    putExtra(Intent.EXTRA_TEXT, report)
                                }
                                context.startActivity(Intent.createChooser(intent, "Share / Download Monthly Report"))
                            }
                        )
                        PrincipalTab.EARLY_SUPPORT -> EarlySupportPanel(
                            students = students,
                            sections = sections,
                            classes = classes,
                            flags = riskFlags,
                            aiState = aiState,
                            isRecomputing = isRecomputing,
                            onRunNightlyJob = { viewModel.runEarlySupportNightlyJob() },
                            onGenerateAiSummary = { stu, lbl, flg -> viewModel.generateAiSupportSummary(stu, lbl, flg) },
                            onMarkReviewed = { viewModel.markRiskFlagReviewed(it) },
                            onDismissWithReason = { id, rsn -> viewModel.dismissRiskFlag(id, rsn) }
                        )
                        PrincipalTab.TEACHERS_REVENUE -> PrincipalTeachersAndRevenueTab(
                            classes = classes,
                            students = students,
                            teachers = teachers,
                            assignments = assignments,
                            allHomework = allHomework,
                            allMarks = allMarks,
                            invoices = invoices,
                            accountEntries = accountEntries
                        )
                        PrincipalTab.APPROVALS -> PrincipalApprovalsTab(
                            students = students,
                            leaveRequests = leaveRequests,
                            disciplineRecords = allDiscipline,
                            onDecideLeave = { req, ok -> viewModel.decideLeave(req, ok) },
                            onLogCorrection = { id, reason -> viewModel.correctDisciplineRecord(id, reason) }
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun PrincipalOverviewTab(
    school: SchoolEntity,
    principalName: String,
    classes: List<ClassEntity>,
    students: List<StudentEntity>,
    teachers: List<UserEntity>,
    attendancePct: Int,
    presentCount: Int,
    feesCollected: Int,
    feesPending: Int,
    seriousDiscipline: List<DisciplineRecordEntity>,
    highRiskCount: Int,
    allMarks: List<MarkEntity>,
    onOpenEarlySupport: () -> Unit,
    onDownloadMonthlyReport: () -> Unit
) {
    val classStrengthBars = remember(classes, students) {
        classes.map { cls ->
            cls.name to students.count { it.classId == cls.id }.toFloat()
        }
    }
    val classPerformanceBars = remember(classes, allMarks) {
        classes.map { cls ->
            val clsMarks = allMarks.filter { it.classId == cls.id }
            val avg = if (clsMarks.isEmpty()) 0f else clsMarks.map { it.score.toFloat() }.average().toFloat()
            cls.name to avg
        }
    }

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        item {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(DateUtils.todayDisplay(), style = MaterialTheme.typography.labelMedium, color = SunshineYellow, fontWeight = FontWeight.Bold)
                    Text(principalName, style = MaterialTheme.typography.headlineSmall, fontWeight = FontWeight.Bold)
                    Text("${school.name} · Academic Year ${school.academicYear}", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                }
                FilledTonalButton(
                    onClick = onDownloadMonthlyReport,
                    shape = RoundedCornerShape(14.dp),
                    modifier = Modifier.testTag("principal_download_report_button")
                ) {
                    Icon(Icons.Filled.Download, contentDescription = null, modifier = Modifier.size(16.dp))
                    Spacer(Modifier.width(4.dp))
                    Text("Report")
                }
            }
        }

        // Urgent Alerts Card (Serious Discipline & Sudden Attendance Drops)
        if (seriousDiscipline.isNotEmpty() || highRiskCount > 0) {
            item {
                Surface(
                    color = CoralContainer,
                    shape = RoundedCornerShape(22.dp),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.CenterVertically) {
                            Icon(Icons.Filled.NotificationsActive, contentDescription = null, tint = CoralAccent)
                            Text("Executive Attention Alerts", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold, color = DeepIndigoText)
                        }
                        Text(
                            text = "• ${seriousDiscipline.size} serious discipline case(s) logged\n• $highRiskCount student(s) showing attendance drop or Red Early Support signals",
                            style = MaterialTheme.typography.bodySmall,
                            color = DeepIndigoText
                        )
                        TextButton(onClick = onOpenEarlySupport) {
                            Text("Review Early Support Insights →", color = CoralAccent, fontWeight = FontWeight.Bold)
                        }
                    }
                }
            }
        }

        // 2x2 Big Clear KPI Cards
        item {
            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                StatHighlightCard("Students", students.size.toString(), "Across ${classes.size} grades", Icons.Filled.School, SkyBluePrimary, Modifier.weight(1f))
                StatHighlightCard("Teachers", teachers.size.toString(), "Active faculty", Icons.Filled.Groups, LeafGreenPrimary, Modifier.weight(1f))
            }
        }
        item {
            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                StatHighlightCard("Attendance Today", "$attendancePct%", "$presentCount present today", Icons.Filled.HowToReg, SunshineYellow, Modifier.weight(1f))
                StatHighlightCard("Fees Collected", "₹${feesCollected / 1000}k", "Pending: ₹${feesPending / 1000}k", Icons.Filled.AccountBalanceWallet, CoralAccent, Modifier.weight(1f))
            }
        }

        // Big Clear Charts
        if (classStrengthBars.isNotEmpty()) {
            item {
                BarChartCard(
                    title = "Class-Wise Student Strength",
                    subtitle = "Total enrolled students across Grades 8–10",
                    entries = classStrengthBars,
                    barColors = listOf(SkyBluePrimary, LeafGreenPrimary, SunshineYellow)
                )
            }
        }
        if (classPerformanceBars.isNotEmpty()) {
            item {
                BarChartCard(
                    title = "Class-Wise Performance Average",
                    subtitle = "Mean assessment percentage across subjects",
                    entries = classPerformanceBars,
                    barColors = listOf(Color(0xFF7C3AED), SkyBluePrimary, LeafGreenPrimary),
                    valueFormatter = { "${it.toInt()}%" }
                )
            }
        }
    }
}

@Composable
private fun PrincipalTeachersAndRevenueTab(
    classes: List<ClassEntity>,
    students: List<StudentEntity>,
    teachers: List<UserEntity>,
    assignments: List<TeacherAssignmentEntity>,
    allHomework: List<HomeworkEntity>,
    allMarks: List<MarkEntity>,
    invoices: List<FeeInvoiceEntity>,
    accountEntries: List<AccountEntryEntity>
) {
    val studentMap = remember(students) { students.associateBy { it.id } }
    val classDuesBars = remember(classes, students, invoices) {
        classes.map { cls ->
            val clsStuIds = students.filter { it.classId == cls.id }.map { it.id }.toSet()
            val pendingK = invoices.filter { it.studentId in clsStuIds }
                .sumOf { (it.amountDue - it.amountPaid).coerceAtLeast(0) } / 1000f
            cls.name to pendingK
        }
    }
    val monthlyTrendPoints = listOf(
        "Jul" to 68f, "Aug" to 74f, "Sep" to 81f, "Oct" to 79f, "Nov" to 88f, "Dec" to 92f
    )
    val defaulters = remember(invoices) {
        invoices.filter { it.status == "overdue" }.take(8)
    }
    val totalExpenses = accountEntries.filter { it.entryType == "expense" }.sumOf { it.amount }

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        item {
            ProgressLineChartCard(
                title = "Monthly Fee Collection Rate (%)",
                subtitle = "Steady upward trend across academic term",
                points = monthlyTrendPoints,
                lineColor = LeafGreenPrimary
            )
        }
        if (classDuesBars.isNotEmpty()) {
            item {
                BarChartCard(
                    title = "Class-Wise Pending Dues (₹ Thousands)",
                    subtitle = "Total operational expenses logged: ₹$totalExpenses",
                    entries = classDuesBars,
                    barColors = listOf(CoralAccent, SunshineYellow, SkyBluePrimary),
                    valueFormatter = { "₹${it.toInt()}k" }
                )
            }
        }

        item { SectionHeader(title = "Teacher Activity & Class Performance") }
        items(teachers, key = { it.id }) { tch ->
            val myAssigns = assignments.filter { it.teacherUserId == tch.id }
            val hwCount = allHomework.count { it.teacherUserId == tch.id }
            val mySecIds = myAssigns.map { it.sectionId }.toSet()
            val secMarks = allMarks.filter { it.sectionId in mySecIds }
            val avgScore = if (secMarks.isEmpty()) 0 else secMarks.map { it.score }.average().toInt()
            Card(shape = RoundedCornerShape(18.dp), modifier = Modifier.fillMaxWidth()) {
                Row(
                    modifier = Modifier.fillMaxWidth().padding(14.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text(tch.fullName, style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold)
                        Text("${myAssigns.size} classes covered · $hwCount homework posted", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    }
                    StatusPill(text = "Avg $avgScore%", color = if (avgScore >= 75) LeafGreenPrimary else SkyBluePrimary)
                }
            }
        }

        if (defaulters.isNotEmpty()) {
            item { SectionHeader(title = "Overdue Fee Defaulters", subtitle = "Top accounts needing follow-up") }
            items(defaulters, key = { it.id }) { inv ->
                val stu = studentMap[inv.studentId]
                val bal = (inv.amountDue - inv.amountPaid).coerceAtLeast(0)
                Card(shape = RoundedCornerShape(16.dp), modifier = Modifier.fillMaxWidth()) {
                    Row(
                        modifier = Modifier.fillMaxWidth().padding(12.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column {
                            Text(stu?.fullName ?: inv.studentId, style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold)
                            Text("${stu?.studentCode ?: ""} · Due ${DateUtils.shortDate(inv.dueDateIso)}", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                        }
                        StatusPill(text = "₹$bal overdue", color = RiskRed)
                    }
                }
            }
        }
    }
}

@Composable
private fun PrincipalApprovalsTab(
    students: List<StudentEntity>,
    leaveRequests: List<LeaveRequestEntity>,
    disciplineRecords: List<DisciplineRecordEntity>,
    onDecideLeave: (LeaveRequestEntity, Boolean) -> Unit,
    onLogCorrection: (Long, String) -> Unit
) {
    val studentMap = remember(students) { students.associateBy { it.id } }
    var correctTarget by remember { mutableStateOf<DisciplineRecordEntity?>(null) }

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        item { SectionHeader(title = "Student Leave Approvals", subtitle = "Approve or decline parent leave requests") }
        if (leaveRequests.isEmpty()) {
            item { EmptyStateCard(Icons.Filled.CheckCircle, "No Pending Leaves", "All leave requests are processed.", LeafGreenPrimary) }
        } else {
            items(leaveRequests, key = { it.id }) { req ->
                val stu = studentMap[req.studentId]
                val isPending = req.status == "pending"
                Card(shape = RoundedCornerShape(20.dp), modifier = Modifier.fillMaxWidth()) {
                    Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                            Text(stu?.fullName ?: req.studentId, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                            StatusPill(
                                text = req.status.uppercase(),
                                color = when (req.status) {
                                    "approved" -> LeafGreenPrimary
                                    "rejected" -> RiskRed
                                    else -> SunshineYellow
                                }
                            )
                        }
                        Text("${DateUtils.shortDate(req.fromDateIso)} → ${DateUtils.shortDate(req.toDateIso)} · ${req.reason}", style = MaterialTheme.typography.bodySmall)
                        if (isPending) {
                            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                Button(
                                    onClick = { onDecideLeave(req, true) },
                                    colors = ButtonDefaults.buttonColors(containerColor = LeafGreenPrimary),
                                    shape = RoundedCornerShape(12.dp),
                                    modifier = Modifier.testTag("approve_leave_${req.id}")
                                ) { Text("Approve", color = Color.White) }
                                OutlinedButton(
                                    onClick = { onDecideLeave(req, false) },
                                    shape = RoundedCornerShape(12.dp)
                                ) { Text("Reject") }
                            }
                        }
                    }
                }
            }
        }

        item { SectionHeader(title = "Discipline Records & Corrections", subtitle = "Review entries and log audited corrections") }
        items(disciplineRecords.take(15), key = { it.id }) { rec ->
            val stu = studentMap[rec.studentId]
            Card(shape = RoundedCornerShape(18.dp), modifier = Modifier.fillMaxWidth()) {
                Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                        Text("${stu?.fullName ?: "Student"} · ${rec.category}", style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold)
                        StatusPill(text = rec.severity.uppercase(), color = if (rec.severity == "serious") RiskRed else SunshineYellow)
                    }
                    Text(rec.note, style = MaterialTheme.typography.bodySmall)
                    if (rec.isCorrected) {
                        StatusPill(text = "Corrected: ${rec.correctionReason}", color = LeafGreenPrimary)
                    } else {
                        TextButton(onClick = { correctTarget = rec }) {
                            Text("Approve Correction")
                        }
                    }
                }
            }
        }
    }

    correctTarget?.let { rec ->
        var note by remember { mutableStateOf("") }
        AlertDialog(
            onDismissRequest = { correctTarget = null },
            title = { Text("Principal Correction Approval") },
            text = {
                OutlinedTextField(value = note, onValueChange = { note = it }, label = { Text("Official correction note") })
            },
            confirmButton = {
                Button(enabled = note.isNotBlank(), onClick = {
                    onLogCorrection(rec.id, note.trim())
                    correctTarget = null
                }) { Text("Confirm") }
            },
            dismissButton = { TextButton(onClick = { correctTarget = null }) { Text("Cancel") } }
        )
    }
}
