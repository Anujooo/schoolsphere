package com.example.ui.teacher

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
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
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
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
import com.example.ui.insights.EarlySupportPanel
import com.example.ui.theme.*
import com.example.viewmodel.SchoolSphereViewModel

enum class TeacherTab { CLASSES, HOMEWORK, DISCIPLINE, EARLY_SUPPORT }

@Composable
fun TeacherDashboard(
    school: SchoolEntity,
    user: UserEntity,
    viewModel: SchoolSphereViewModel,
    language: AppLanguage,
    onToggleLanguage: () -> Unit,
    onOpenSettings: () -> Unit,
    onSignOut: () -> Unit
) {
    val strings = LocalAppStrings.current
    val todayIso = remember { DateUtils.todayIso() }

    val assignments by viewModel.repository.observeAssignmentsForTeacher(school.schoolId, user.id)
        .collectAsStateWithLifecycle(initialValue = emptyList())
    val classes by viewModel.repository.observeClasses(school.schoolId)
        .collectAsStateWithLifecycle(initialValue = emptyList())
    val sections by viewModel.repository.observeSections(school.schoolId)
        .collectAsStateWithLifecycle(initialValue = emptyList())
    val subjects by viewModel.repository.observeSubjects(school.schoolId)
        .collectAsStateWithLifecycle(initialValue = emptyList())
    val allStudents by viewModel.repository.observeAllStudents(school.schoolId)
        .collectAsStateWithLifecycle(initialValue = emptyList())
    val todayAttendance by viewModel.repository.observeAttendanceForDate(school.schoolId, todayIso)
        .collectAsStateWithLifecycle(initialValue = emptyList())
    val allHomework by viewModel.repository.observeAllHomework(school.schoolId)
        .collectAsStateWithLifecycle(initialValue = emptyList())
    val allDiscipline by viewModel.repository.observeAllDiscipline(school.schoolId)
        .collectAsStateWithLifecycle(initialValue = emptyList())
    val allRiskFlags by viewModel.repository.observeRiskFlags(school.schoolId)
        .collectAsStateWithLifecycle(initialValue = emptyList())
    val aiState by viewModel.aiCardState.collectAsStateWithLifecycle()
    val isRecomputing by viewModel.isRecomputingRisk.collectAsStateWithLifecycle()

    // Teacher ONLY sees their assigned sections/students!
    val assignedSectionIds = remember(assignments) { assignments.map { it.sectionId }.toSet() }
    val myStudents = remember(allStudents, assignedSectionIds) {
        allStudents.filter { it.sectionId in assignedSectionIds }
    }
    val myStudentIds = remember(myStudents) { myStudents.map { it.id }.toSet() }
    val myHomework = remember(allHomework, assignments) {
        val keys = assignments.map { "${it.sectionId}:${it.subjectId}" }.toSet()
        allHomework.filter { "${it.sectionId}:${it.subjectId}" in keys }
    }
    val myDiscipline = remember(allDiscipline, myStudentIds) {
        allDiscipline.filter { it.studentId in myStudentIds }
    }

    var activeTab by remember { mutableStateOf(TeacherTab.CLASSES) }
    var selectedAssignment by remember { mutableStateOf<TeacherAssignmentEntity?>(null) }

    val classMap = remember(classes) { classes.associateBy { it.id } }
    val sectionMap = remember(sections) { sections.associateBy { it.id } }
    val subjectMap = remember(subjects) { subjects.associateBy { it.id } }

    // If a class card is opened, show full TeacherClassDetailScreen
    val openAssignment = selectedAssignment
    if (openAssignment != null) {
        val cls = classMap[openAssignment.classId]
        val sec = sectionMap[openAssignment.sectionId]
        val sub = subjectMap[openAssignment.subjectId]
        TeacherClassDetailScreen(
            school = school,
            assignment = openAssignment,
            classTitle = "${cls?.gradeNumber ?: ""}-${sec?.name ?: ""} · ${sub?.name ?: ""}",
            subjectName = sub?.name ?: "Subject",
            viewModel = viewModel,
            onBack = { selectedAssignment = null }
        )
        return
    }

    val navItems = listOf(
        Triple(TeacherTab.CLASSES, strings.myClasses, Icons.Filled.Class),
        Triple(TeacherTab.HOMEWORK, strings.homework, Icons.Filled.MenuBook),
        Triple(TeacherTab.DISCIPLINE, strings.discipline, Icons.Filled.Gavel),
        Triple(TeacherTab.EARLY_SUPPORT, strings.earlySupport, Icons.Filled.VolunteerActivism)
    )

    BoxWithConstraints(modifier = Modifier.fillMaxSize()) {
        val useRail = maxWidth >= 740.dp
        Scaffold(
            topBar = {
                PortalTopAppBar(
                    schoolName = school.name,
                    schoolCode = school.schoolCode,
                    role = UserRole.TEACHER,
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
                                    modifier = Modifier.testTag("teacher_nav_${tab.name.lowercase()}")
                                )
                            }
                        }
                    }
                }
            }
        ) { padding ->
            Row(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(padding)
            ) {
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
                        TeacherTab.CLASSES -> TeacherClassesHome(
                            teacherName = user.fullName,
                            assignments = assignments,
                            classMap = classMap,
                            sectionMap = sectionMap,
                            subjectMap = subjectMap,
                            myStudents = myStudents,
                            todayAttendance = todayAttendance,
                            myHomework = myHomework,
                            allRiskFlags = allRiskFlags,
                            onOpenClass = { selectedAssignment = it }
                        )
                        TeacherTab.HOMEWORK -> TeacherHomeworkOverview(
                            assignments = assignments,
                            classMap = classMap,
                            sectionMap = sectionMap,
                            subjectMap = subjectMap,
                            homeworkList = myHomework,
                            onCreateHomework = { assign, title, desc, due, attach ->
                                val subName = subjectMap[assign.subjectId]?.name ?: "Subject"
                                viewModel.createHomework(assign.classId, assign.sectionId, assign.subjectId, subName, title, desc, due, attach)
                            }
                        )
                        TeacherTab.DISCIPLINE -> TeacherDisciplineOverview(
                            students = myStudents,
                            records = myDiscipline,
                            onCorrectRecord = { id, reason -> viewModel.correctDisciplineRecord(id, reason) }
                        )
                        TeacherTab.EARLY_SUPPORT -> EarlySupportPanel(
                            students = myStudents,
                            sections = sections,
                            classes = classes,
                            flags = allRiskFlags,
                            aiState = aiState,
                            isRecomputing = isRecomputing,
                            onRunNightlyJob = { viewModel.runEarlySupportNightlyJob() },
                            onGenerateAiSummary = { stu, lbl, flg -> viewModel.generateAiSupportSummary(stu, lbl, flg) },
                            onMarkReviewed = { viewModel.markRiskFlagReviewed(it) },
                            onDismissWithReason = { id, rsn -> viewModel.dismissRiskFlag(id, rsn) }
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun TeacherClassesHome(
    teacherName: String,
    assignments: List<TeacherAssignmentEntity>,
    classMap: Map<String, ClassEntity>,
    sectionMap: Map<String, SectionEntity>,
    subjectMap: Map<String, SubjectEntity>,
    myStudents: List<StudentEntity>,
    todayAttendance: List<AttendanceEntity>,
    myHomework: List<HomeworkEntity>,
    allRiskFlags: List<RiskFlagEntity>,
    onOpenClass: (TeacherAssignmentEntity) -> Unit
) {
    val strings = LocalAppStrings.current
    val myStudentIds = remember(myStudents) { myStudents.map { it.id }.toSet() }
    val attendanceMap = remember(todayAttendance) { todayAttendance.associateBy { it.studentId } }
    val presentToday = myStudents.count { attendanceMap[it.id]?.isPresent != false }
    val flaggedCount = allRiskFlags.count { it.studentId in myStudentIds && it.status == "active" && (it.level == "red" || it.level == "yellow") }
    val cardAccents = listOf(SkyBluePrimary, LeafGreenPrimary, SunshineYellow, CoralAccent, Color(0xFF7C3AED))

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        // Greeting Hero Banner
        item {
            Surface(
                shape = RoundedCornerShape(24.dp),
                color = MaterialTheme.colorScheme.surface,
                shadowElevation = 2.dp,
                modifier = Modifier.fillMaxWidth()
            ) {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .background(
                            Brush.linearGradient(
                                colors = listOf(SkyBluePrimary.copy(alpha = 0.16f), SunshineYellow.copy(alpha = 0.14f))
                            )
                        )
                        .padding(18.dp)
                ) {
                    Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                        Text(
                            text = DateUtils.todayDisplay(),
                            style = MaterialTheme.typography.labelMedium,
                            color = SkyBluePrimary,
                            fontWeight = FontWeight.Bold
                        )
                        Text(
                            text = "${strings.goodMorning}, ${teacherName.substringBefore(" ")}!",
                            style = MaterialTheme.typography.headlineSmall.copy(fontWeight = FontWeight.Bold)
                        )
                        Text(
                            text = "You have ${assignments.size} assigned classes and ${myStudents.size} students today.",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
            }
        }

        // Quick Stats Row
        item {
            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                StatHighlightCard(
                    title = "Present Today",
                    value = "$presentToday/${myStudents.size}",
                    subtitle = "${if (myStudents.isEmpty()) 0 else (presentToday * 100 / myStudents.size)}% attendance",
                    icon = Icons.Filled.HowToReg,
                    accentColor = LeafGreenPrimary,
                    modifier = Modifier.weight(1f)
                )
                StatHighlightCard(
                    title = "Early Support",
                    value = flaggedCount.toString(),
                    subtitle = "Flagged in my classes",
                    icon = Icons.Filled.VolunteerActivism,
                    accentColor = CoralAccent,
                    modifier = Modifier.weight(1f)
                )
            }
        }

        item {
            SectionHeader(
                title = strings.myClasses,
                subtitle = "Tap any class to mark attendance, enter marks, log discipline or post homework"
            )
        }

        if (assignments.isEmpty()) {
            item {
                EmptyStateCard(
                    icon = Icons.Filled.Class,
                    title = "No Classes Assigned",
                    message = "Ask your school admin to assign classes and subjects to your profile."
                )
            }
        } else {
            items(assignments.indices.toList()) { idx ->
                val assign = assignments[idx]
                val cls = classMap[assign.classId]
                val sec = sectionMap[assign.sectionId]
                val sub = subjectMap[assign.subjectId]
                val accent = cardAccents[idx % cardAccents.size]

                val secStudents = myStudents.filter { it.sectionId == assign.sectionId }
                val secStudentIds = secStudents.map { it.id }.toSet()
                val secPresent = secStudents.count { attendanceMap[it.id]?.isPresent != false }
                val secHwCount = myHomework.count { it.sectionId == assign.sectionId && it.subjectId == assign.subjectId }
                val secFlagged = allRiskFlags.count {
                    it.studentId in secStudentIds && it.status == "active" && (it.level == "red" || it.level == "yellow")
                }

                Card(
                    onClick = { onOpenClass(assign) },
                    shape = RoundedCornerShape(24.dp),
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                    elevation = CardDefaults.cardElevation(defaultElevation = 3.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("teacher_class_card_${assign.sectionId}_${assign.subjectId}")
                ) {
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .background(
                                Brush.horizontalGradient(
                                    colors = listOf(accent.copy(alpha = 0.16f), MaterialTheme.colorScheme.surface)
                                )
                            )
                            .padding(18.dp)
                    ) {
                        Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Row(horizontalArrangement = Arrangement.spacedBy(12.dp), verticalAlignment = Alignment.CenterVertically) {
                                    Box(
                                        modifier = Modifier
                                            .size(46.dp)
                                            .clip(RoundedCornerShape(14.dp))
                                            .background(accent),
                                        contentAlignment = Alignment.Center
                                    ) {
                                        Text(
                                            text = "${cls?.gradeNumber ?: ""}${sec?.name ?: ""}",
                                            style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                                            color = Color.White
                                        )
                                    }
                                    Column {
                                        Text(
                                            text = "${cls?.gradeNumber ?: ""}-${sec?.name ?: ""} ${sub?.name ?: ""}",
                                            style = MaterialTheme.typography.titleLarge.copy(fontWeight = FontWeight.Bold)
                                        )
                                        Text(
                                            text = "${secStudents.size} students enrolled",
                                            style = MaterialTheme.typography.bodySmall,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant
                                        )
                                    }
                                }
                                Icon(Icons.Filled.ChevronRight, contentDescription = "Open class", tint = accent)
                            }
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                StatusPill(text = "Present: $secPresent/${secStudents.size}", color = LeafGreenPrimary)
                                StatusPill(text = "HW: $secHwCount", color = SkyBluePrimary)
                                if (secFlagged > 0) {
                                    StatusPill(text = "Flagged: $secFlagged", color = CoralAccent)
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun TeacherHomeworkOverview(
    assignments: List<TeacherAssignmentEntity>,
    classMap: Map<String, ClassEntity>,
    sectionMap: Map<String, SectionEntity>,
    subjectMap: Map<String, SubjectEntity>,
    homeworkList: List<HomeworkEntity>,
    onCreateHomework: (TeacherAssignmentEntity, String, String, String, String) -> Unit
) {
    var showCreate by remember { mutableStateOf(false) }

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        item {
            SectionHeader(
                title = "Homework & Projects",
                subtitle = "Parents see newly published homework immediately",
                actionLabel = if (assignments.isNotEmpty()) "+ New" else null,
                onAction = { showCreate = true }
            )
        }
        if (homeworkList.isEmpty()) {
            item {
                EmptyStateCard(Icons.Filled.MenuBook, "No Homework Yet", "Create a homework assignment or project for your classes.")
            }
        } else {
            items(homeworkList) { hw ->
                val cls = classMap[hw.classId]?.gradeNumber ?: ""
                val sec = sectionMap[hw.sectionId]?.name ?: ""
                val sub = subjectMap[hw.subjectId]?.name ?: ""
                Card(
                    shape = RoundedCornerShape(20.dp),
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                    elevation = CardDefaults.cardElevation(defaultElevation = 2.dp),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            StatusPill(text = "$cls-$sec · $sub", color = SkyBluePrimary)
                            StatusPill(text = "Due ${DateUtils.shortDate(hw.dueDateIso)}", color = SunshineYellow)
                        }
                        Text(hw.title, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                        Text(hw.description, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                        if (hw.attachmentName.isNotBlank()) {
                            Row(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalAlignment = Alignment.CenterVertically) {
                                Icon(Icons.Filled.AttachFile, contentDescription = null, modifier = Modifier.size(16.dp), tint = SkyBluePrimary)
                                Text(hw.attachmentName, style = MaterialTheme.typography.labelSmall, color = SkyBluePrimary)
                            }
                        }
                    }
                }
            }
        }
    }

    if (showCreate && assignments.isNotEmpty()) {
        var chosenIdx by remember { mutableIntStateOf(0) }
        var title by remember { mutableStateOf("") }
        var desc by remember { mutableStateOf("") }
        var due by remember { mutableStateOf(DateUtils.daysFromNowIso(2)) }
        var attach by remember { mutableStateOf("worksheet.pdf") }

        AlertDialog(
            onDismissRequest = { showCreate = false },
            title = { Text("Assign Homework / Project") },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        assignments.forEachIndexed { i, a ->
                            val lbl = "${classMap[a.classId]?.gradeNumber ?: ""}-${sectionMap[a.sectionId]?.name ?: ""}"
                            FilterChip(selected = chosenIdx == i, onClick = { chosenIdx = i }, label = { Text(lbl) })
                        }
                    }
                    OutlinedTextField(value = title, onValueChange = { title = it }, label = { Text("Title") }, singleLine = true)
                    OutlinedTextField(value = desc, onValueChange = { desc = it }, label = { Text("Description") }, minLines = 2)
                    OutlinedTextField(value = due, onValueChange = { due = it }, label = { Text("Due Date (YYYY-MM-DD)") }, singleLine = true)
                    OutlinedTextField(value = attach, onValueChange = { attach = it }, label = { Text("Attachment filename (optional)") }, singleLine = true)
                }
            },
            confirmButton = {
                Button(
                    enabled = title.isNotBlank(),
                    onClick = {
                        onCreateHomework(assignments[chosenIdx], title.trim(), desc.trim(), due.trim(), attach.trim())
                        showCreate = false
                    }
                ) { Text("Publish") }
            },
            dismissButton = { TextButton(onClick = { showCreate = false }) { Text("Cancel") } }
        )
    }
}

@Composable
private fun TeacherDisciplineOverview(
    students: List<StudentEntity>,
    records: List<DisciplineRecordEntity>,
    onCorrectRecord: (Long, String) -> Unit
) {
    val studentMap = remember(students) { students.associateBy { it.id } }
    var correctTarget by remember { mutableStateOf<DisciplineRecordEntity?>(null) }

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        item {
            SectionHeader(
                title = "Discipline Records",
                subtitle = "No hard deletes — corrections are permanently recorded in audit_logs"
            )
        }
        if (records.isEmpty()) {
            item {
                EmptyStateCard(Icons.Filled.VerifiedUser, "Great Classroom Harmony", "No discipline entries logged for your students.", LeafGreenPrimary)
            }
        } else {
            items(records, key = { it.id }) { rec ->
                val stu = studentMap[rec.studentId]
                val sev = DisciplineSeverity.fromDb(rec.severity)
                val sevColor = when (sev) {
                    DisciplineSeverity.SERIOUS -> RiskRed
                    DisciplineSeverity.MODERATE -> RiskYellow
                    DisciplineSeverity.MINOR -> SkyBluePrimary
                }
                val activeStrikes = records
                    .filter { it.studentId == rec.studentId && !it.isCorrected }
                    .sumOf { DisciplineSeverity.fromDb(it.severity).strikeWeight }

                Card(
                    shape = RoundedCornerShape(20.dp),
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                    elevation = CardDefaults.cardElevation(defaultElevation = 2.dp),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(stu?.fullName ?: "Student", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                            Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                StatusPill(text = sev.name, color = sevColor)
                                StatusPill(text = "Strikes: $activeStrikes", color = CoralAccent)
                            }
                        }
                        Text(rec.category, style = MaterialTheme.typography.titleSmall, color = sevColor)
                        Text(rec.note, style = MaterialTheme.typography.bodySmall)
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(
                                text = "By ${rec.reportedByName} · ${DateUtils.formatTimestamp(rec.createdAt)}",
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                            if (rec.isCorrected) {
                                StatusPill(text = "Corrected", color = LeafGreenPrimary)
                            } else {
                                TextButton(onClick = { correctTarget = rec }) {
                                    Text("Log Correction")
                                }
                            }
                        }
                        if (rec.isCorrected && rec.correctionReason.isNotBlank()) {
                            Text(
                                text = "Correction note: ${rec.correctionReason}",
                                style = MaterialTheme.typography.bodySmall,
                                color = LeafGreenPrimary
                            )
                        }
                    }
                }
            }
        }
    }

    correctTarget?.let { rec ->
        var reason by remember { mutableStateOf("") }
        AlertDialog(
            onDismissRequest = { correctTarget = null },
            title = { Text("Log Audit Correction") },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text("Records cannot be deleted. Enter a correction note to append to audit_logs.", style = MaterialTheme.typography.bodySmall)
                    OutlinedTextField(value = reason, onValueChange = { reason = it }, label = { Text("Correction Reason") })
                }
            },
            confirmButton = {
                Button(
                    enabled = reason.trim().length >= 3,
                    onClick = {
                        onCorrectRecord(rec.id, reason.trim())
                        correctTarget = null
                    }
                ) { Text("Save Correction") }
            },
            dismissButton = { TextButton(onClick = { correctTarget = null }) { Text("Cancel") } }
        )
    }
}
