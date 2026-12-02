package com.example.ui.teacher

import android.net.Uri
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.data.local.*
import com.example.data.model.DisciplineSeverity
import com.example.ui.components.AvatarCircle
import com.example.ui.components.StatusPill
import com.example.ui.i18n.LocalAppStrings
import com.example.ui.theme.*
import com.example.viewmodel.SchoolSphereViewModel

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun TeacherClassDetailScreen(
    school: SchoolEntity,
    assignment: TeacherAssignmentEntity,
    classTitle: String,
    subjectName: String,
    viewModel: SchoolSphereViewModel,
    onBack: () -> Unit
) {
    BackHandler(onBack = onBack)
    val strings = LocalAppStrings.current
    val todayIso = remember { DateUtils.todayIso() }

    val students by viewModel.repository.observeStudentsInSection(school.schoolId, assignment.classId, assignment.sectionId)
        .collectAsStateWithLifecycle(initialValue = emptyList())
    val todayAtt by viewModel.repository.observeAttendanceForSectionDate(school.schoolId, assignment.classId, assignment.sectionId, todayIso)
        .collectAsStateWithLifecycle(initialValue = emptyList())
    val allDiscipline by viewModel.repository.observeAllDiscipline(school.schoolId)
        .collectAsStateWithLifecycle(initialValue = emptyList())
    val allMarks by viewModel.repository.observeAllMarks(school.schoolId)
        .collectAsStateWithLifecycle(initialValue = emptyList())
    val sectionHw by viewModel.repository.observeHomeworkForSection(school.schoolId, assignment.classId, assignment.sectionId)
        .collectAsStateWithLifecycle(initialValue = emptyList())

    val attMap = remember(todayAtt) { todayAtt.associateBy { it.studentId } }
    val strikesByStudent = remember(allDiscipline) {
        allDiscipline.filter { !it.isCorrected }
            .groupBy { it.studentId }
            .mapValues { (_, list) -> list.sumOf { DisciplineSeverity.fromDb(it.severity).strikeWeight } }
    }
    val latestMarkByStudent = remember(allMarks, assignment.subjectId) {
        allMarks.filter { it.subjectId == assignment.subjectId }
            .groupBy { it.studentId }
            .mapValues { (_, list) -> list.maxByOrNull { it.recordedAt } }
    }

    var searchQuery by remember { mutableStateOf("") }
    var selectedMode by remember { mutableIntStateOf(0) } // 0=Attendance, 1=Marks, 2=Discipline/Praise, 3=Homework

    var markStudent by remember { mutableStateOf<StudentEntity?>(null) }
    var disciplineStudent by remember { mutableStateOf<StudentEntity?>(null) }
    var praiseStudent by remember { mutableStateOf<StudentEntity?>(null) }
    var showCreateHw by remember { mutableStateOf(false) }

    val filteredStudents = remember(students, searchQuery) {
        if (searchQuery.isBlank()) students
        else students.filter {
            it.fullName.contains(searchQuery, ignoreCase = true) ||
                it.studentCode.contains(searchQuery, ignoreCase = true)
        }
    }

    Scaffold(
        topBar = {
            TopAppBar(
                title = {
                    Column {
                        Text(classTitle, style = MaterialTheme.typography.titleLarge)
                        Text(
                            text = "${students.size} students · ${DateUtils.todayDisplay()}",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                },
                navigationIcon = {
                    IconButton(onClick = onBack, modifier = Modifier.testTag("class_detail_back_button")) {
                        Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Back")
                    }
                },
                actions = {
                    if (selectedMode == 3) {
                        FilledTonalButton(
                            onClick = { showCreateHw = true },
                            modifier = Modifier.padding(end = 8.dp).testTag("class_add_homework_button")
                        ) {
                            Icon(Icons.Filled.Add, contentDescription = null, modifier = Modifier.size(16.dp))
                            Spacer(Modifier.width(4.dp))
                            Text("Homework")
                        }
                    }
                }
            )
        }
    ) { padding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(padding)
        ) {
            // Mode Tabs
            PrimaryTabRow(selectedTabIndex = selectedMode) {
                listOf(strings.attendance, strings.marks, "Discipline & Praise", strings.homework).forEachIndexed { idx, label ->
                    Tab(
                        selected = selectedMode == idx,
                        onClick = { selectedMode = idx },
                        text = { Text(label, maxLines = 1) }
                    )
                }
            }

            if (selectedMode != 3) {
                // Search Bar
                OutlinedTextField(
                    value = searchQuery,
                    onValueChange = { searchQuery = it },
                    placeholder = { Text(strings.searchStudents) },
                    leadingIcon = { Icon(Icons.Filled.Search, contentDescription = null) },
                    singleLine = true,
                    shape = RoundedCornerShape(16.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 16.dp, vertical = 10.dp)
                        .testTag("class_student_search_input")
                )
            }

            if (selectedMode == 3) {
                LazyColumn(
                    modifier = Modifier.fillMaxSize(),
                    contentPadding = PaddingValues(16.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    items(sectionHw.filter { it.subjectId == assignment.subjectId }) { hw ->
                        Card(
                            shape = RoundedCornerShape(20.dp),
                            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween
                                ) {
                                    Text(hw.title, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                                    StatusPill(text = "Due ${DateUtils.shortDate(hw.dueDateIso)}", color = SunshineYellow)
                                }
                                Text(hw.description, style = MaterialTheme.typography.bodySmall)
                                if (hw.attachmentName.isNotBlank()) {
                                    Text("Attachment: ${hw.attachmentName}", style = MaterialTheme.typography.labelSmall, color = SkyBluePrimary)
                                }
                            }
                        }
                    }
                }
            } else {
                LazyColumn(
                    modifier = Modifier.fillMaxSize(),
                    contentPadding = PaddingValues(horizontal = 16.dp, vertical = 6.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    if (selectedMode == 0) {
                        item {
                            Text(
                                text = "Default status is Present. Tap any student's pill once to mark Absent (auto-notifies parents).",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }
                    items(filteredStudents, key = { it.id }) { stu ->
                        val isPresent = attMap[stu.id]?.isPresent != false
                        val strikes = strikesByStudent[stu.id] ?: 0
                        val latestMark = latestMarkByStudent[stu.id]

                        Card(
                            shape = RoundedCornerShape(18.dp),
                            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                            elevation = CardDefaults.cardElevation(defaultElevation = 1.dp),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(12.dp),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Row(
                                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    modifier = Modifier.weight(1f)
                                ) {
                                    AvatarCircle(name = stu.fullName, colorHex = stu.avatarColorHex, size = 40.dp)
                                    Column {
                                        Text(stu.fullName, style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold)
                                        Text(
                                            text = "Roll #${stu.rollNumber} · ${stu.studentCode}",
                                            style = MaterialTheme.typography.labelSmall,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant
                                        )
                                        if (selectedMode == 1 && latestMark != null) {
                                            Text(
                                                text = "Latest (${latestMark.examName}): ${latestMark.score}/${latestMark.maxScore}",
                                                style = MaterialTheme.typography.bodySmall,
                                                color = SkyBluePrimary
                                            )
                                        }
                                        if (selectedMode == 2 && strikes > 0) {
                                            Text(
                                                text = "Active Discipline Strikes: $strikes",
                                                style = MaterialTheme.typography.labelMedium,
                                                color = CoralAccent
                                            )
                                        }
                                    }
                                }

                                when (selectedMode) {
                                    0 -> {
                                        Button(
                                            onClick = { viewModel.toggleAttendance(stu, todayIso, !isPresent) },
                                            colors = ButtonDefaults.buttonColors(
                                                containerColor = if (isPresent) LeafGreenPrimary else RiskRed
                                            ),
                                            shape = RoundedCornerShape(14.dp),
                                            contentPadding = PaddingValues(horizontal = 14.dp, vertical = 8.dp),
                                            modifier = Modifier.testTag("attendance_toggle_${stu.studentCode}")
                                        ) {
                                            Icon(
                                                imageVector = if (isPresent) Icons.Filled.Check else Icons.Filled.Close,
                                                contentDescription = null,
                                                modifier = Modifier.size(16.dp),
                                                tint = Color.White
                                            )
                                            Spacer(Modifier.width(4.dp))
                                            Text(if (isPresent) "Present" else "Absent", color = Color.White)
                                        }
                                    }
                                    1 -> {
                                        FilledTonalButton(
                                            onClick = { markStudent = stu },
                                            shape = RoundedCornerShape(12.dp),
                                            modifier = Modifier.testTag("enter_marks_btn_${stu.studentCode}")
                                        ) {
                                            Text("Enter Marks")
                                        }
                                    }
                                    2 -> {
                                        Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                            IconButton(
                                                onClick = { praiseStudent = stu },
                                                modifier = Modifier.testTag("praise_btn_${stu.studentCode}")
                                            ) {
                                                Icon(Icons.Filled.EmojiEvents, contentDescription = "Send praise", tint = SunshineYellow)
                                            }
                                            FilledTonalButton(
                                                onClick = { disciplineStudent = stu },
                                                colors = ButtonDefaults.filledTonalButtonColors(containerColor = CoralContainer),
                                                shape = RoundedCornerShape(12.dp),
                                                contentPadding = PaddingValues(horizontal = 10.dp, vertical = 6.dp),
                                                modifier = Modifier.testTag("log_discipline_btn_${stu.studentCode}")
                                            ) {
                                                Text("Log", color = CoralAccent)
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

    // Enter Marks Dialog
    markStudent?.let { stu ->
        var examName by remember { mutableStateOf("Weekly Quiz") }
        var scoreText by remember { mutableStateOf("") }
        var maxScoreText by remember { mutableStateOf("100") }
        var remark by remember { mutableStateOf("") }

        AlertDialog(
            onDismissRequest = { markStudent = null },
            title = { Text("Enter $subjectName Marks · ${stu.fullName}") },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(value = examName, onValueChange = { examName = it }, label = { Text("Assessment Name") }, singleLine = true)
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        OutlinedTextField(
                            value = scoreText,
                            onValueChange = { scoreText = it.filter(Char::isDigit) },
                            label = { Text("Score") },
                            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                            singleLine = true,
                            modifier = Modifier.weight(1f)
                        )
                        OutlinedTextField(
                            value = maxScoreText,
                            onValueChange = { maxScoreText = it.filter(Char::isDigit) },
                            label = { Text("Max") },
                            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                            singleLine = true,
                            modifier = Modifier.weight(1f)
                        )
                    }
                    OutlinedTextField(value = remark, onValueChange = { remark = it }, label = { Text("Teacher Remark") })
                }
            },
            confirmButton = {
                Button(
                    enabled = scoreText.toIntOrNull() != null && examName.isNotBlank(),
                    onClick = {
                        viewModel.saveStudentMark(
                            student = stu,
                            subjectId = assignment.subjectId,
                            subjectName = subjectName,
                            examName = examName.trim(),
                            score = scoreText.toInt(),
                            maxScore = (maxScoreText.toIntOrNull() ?: 100).coerceAtLeast(10),
                            remark = remark.trim()
                        )
                        markStudent = null
                    }
                ) { Text("Save Marks") }
            },
            dismissButton = { TextButton(onClick = { markStudent = null }) { Text("Cancel") } }
        )
    }

    // Log Discipline Record Dialog (with zero-permission SAF document picker!)
    disciplineStudent?.let { stu ->
        var category by remember { mutableStateOf("Classroom Disruption") }
        var severity by remember { mutableStateOf(DisciplineSeverity.MINOR) }
        var note by remember { mutableStateOf("") }
        var attachmentName by remember { mutableStateOf("") }

        val docPicker = rememberLauncherForActivityResult(ActivityResultContracts.OpenDocument()) { uri: Uri? ->
            uri?.lastPathSegment?.let { seg -> attachmentName = seg.substringAfterLast('/') }
        }

        AlertDialog(
            onDismissRequest = { disciplineStudent = null },
            title = { Text("Discipline Entry · ${stu.fullName}") },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Text(
                        text = "Saving notifies linked parents. Serious entries also alert the Principal.",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    OutlinedTextField(value = category, onValueChange = { category = it }, label = { Text("Category") }, singleLine = true)
                    Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        DisciplineSeverity.entries.forEach { sev ->
                            FilterChip(
                                selected = severity == sev,
                                onClick = { severity = sev },
                                label = { Text(sev.name) }
                            )
                        }
                    }
                    OutlinedTextField(value = note, onValueChange = { note = it }, label = { Text("Observation Note") }, minLines = 2)
                    OutlinedButton(onClick = { docPicker.launch(arrayOf("*/*")) }) {
                        Icon(Icons.Filled.AttachFile, contentDescription = null, modifier = Modifier.size(16.dp))
                        Spacer(Modifier.width(6.dp))
                        Text(if (attachmentName.isBlank()) "Attach Document (Optional)" else attachmentName)
                    }
                }
            },
            confirmButton = {
                Button(
                    enabled = note.isNotBlank() && category.isNotBlank(),
                    colors = ButtonDefaults.buttonColors(containerColor = CoralAccent),
                    onClick = {
                        viewModel.saveDisciplineRecord(stu, category.trim(), severity, note.trim(), attachmentName)
                        disciplineStudent = null
                    }
                ) { Text("Save Record") }
            },
            dismissButton = { TextButton(onClick = { disciplineStudent = null }) { Text("Cancel") } }
        )
    }

    // Positive Praise Note Dialog
    praiseStudent?.let { stu ->
        var badge by remember { mutableStateOf("Star Helper") }
        var msg by remember { mutableStateOf("") }
        AlertDialog(
            onDismissRequest = { praiseStudent = null },
            title = { Text("Share Praise for ${stu.fullName}") },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text("Positive notes are showcased prominently on the Parent dashboard!", style = MaterialTheme.typography.bodySmall)
                    OutlinedTextField(value = badge, onValueChange = { badge = it }, label = { Text("Achievement Badge") }, singleLine = true)
                    OutlinedTextField(value = msg, onValueChange = { msg = it }, label = { Text("Warm Praise Message") }, minLines = 2)
                }
            },
            confirmButton = {
                Button(
                    enabled = msg.isNotBlank(),
                    colors = ButtonDefaults.buttonColors(containerColor = LeafGreenPrimary),
                    onClick = {
                        viewModel.addPositiveNote(stu, badge.trim(), msg.trim())
                        praiseStudent = null
                    }
                ) { Text("Send Praise") }
            },
            dismissButton = { TextButton(onClick = { praiseStudent = null }) { Text("Cancel") } }
        )
    }

    // Create Homework Dialog inside Class
    if (showCreateHw) {
        var title by remember { mutableStateOf("") }
        var desc by remember { mutableStateOf("") }
        var due by remember { mutableStateOf(DateUtils.daysFromNowIso(2)) }
        var attach by remember { mutableStateOf("") }
        val docPicker = rememberLauncherForActivityResult(ActivityResultContracts.OpenDocument()) { uri: Uri? ->
            uri?.lastPathSegment?.let { seg -> attach = seg.substringAfterLast('/') }
        }
        AlertDialog(
            onDismissRequest = { showCreateHw = false },
            title = { Text("New Homework · $classTitle") },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(value = title, onValueChange = { title = it }, label = { Text("Title") }, singleLine = true)
                    OutlinedTextField(value = desc, onValueChange = { desc = it }, label = { Text("Instructions") }, minLines = 2)
                    OutlinedTextField(value = due, onValueChange = { due = it }, label = { Text("Due Date (YYYY-MM-DD)") }, singleLine = true)
                    OutlinedButton(onClick = { docPicker.launch(arrayOf("*/*")) }) {
                        Icon(Icons.Filled.AttachFile, contentDescription = null, modifier = Modifier.size(16.dp))
                        Spacer(Modifier.width(6.dp))
                        Text(if (attach.isBlank()) "Attach Worksheet (Optional)" else attach)
                    }
                }
            },
            confirmButton = {
                Button(
                    enabled = title.isNotBlank(),
                    onClick = {
                        viewModel.createHomework(assignment.classId, assignment.sectionId, assignment.subjectId, subjectName, title.trim(), desc.trim(), due.trim(), attach)
                        showCreateHw = false
                    }
                ) { Text("Publish") }
            },
            dismissButton = { TextButton(onClick = { showCreateHw = false }) { Text("Cancel") } }
        )
    }
}
