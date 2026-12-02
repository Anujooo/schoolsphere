package com.example.ui.admin

import android.net.Uri
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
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
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.data.local.*
import com.example.data.model.AppLanguage
import com.example.data.model.UserRole
import com.example.data.repository.CsvImportReport
import com.example.ui.components.*
import com.example.ui.i18n.LocalAppStrings
import com.example.ui.theme.*
import com.example.viewmodel.SchoolSphereViewModel

enum class AdminTab { ENROLLMENT, DIRECTORY, FEES, ACCOUNTS, NOTICES_AUDIT }

@Composable
fun AdminDashboard(
    school: SchoolEntity,
    user: UserEntity,
    viewModel: SchoolSphereViewModel,
    language: AppLanguage,
    onToggleLanguage: () -> Unit,
    onOpenSettings: () -> Unit,
    onSignOut: () -> Unit
) {
    val strings = LocalAppStrings.current
    val classes by viewModel.repository.observeClasses(school.schoolId).collectAsStateWithLifecycle(emptyList())
    val sections by viewModel.repository.observeSections(school.schoolId).collectAsStateWithLifecycle(emptyList())
    val subjects by viewModel.repository.observeSubjects(school.schoolId).collectAsStateWithLifecycle(emptyList())
    val students by viewModel.repository.observeAllStudents(school.schoolId).collectAsStateWithLifecycle(emptyList())
    val teachers by viewModel.repository.observeUsersByRole(school.schoolId, UserRole.TEACHER).collectAsStateWithLifecycle(emptyList())
    val admins by viewModel.repository.observeUsersByRole(school.schoolId, UserRole.ADMIN).collectAsStateWithLifecycle(emptyList())
    val parents by viewModel.repository.observeUsersByRole(school.schoolId, UserRole.PARENT).collectAsStateWithLifecycle(emptyList())
    val assignments by viewModel.repository.observeAllAssignments(school.schoolId).collectAsStateWithLifecycle(emptyList())
    val admissions by viewModel.repository.observeAdmissions(school.schoolId).collectAsStateWithLifecycle(emptyList())
    val invoices by viewModel.repository.observeAllInvoices(school.schoolId).collectAsStateWithLifecycle(emptyList())
    val payments by viewModel.repository.observeAllPayments(school.schoolId).collectAsStateWithLifecycle(emptyList())
    val accountEntries by viewModel.repository.observeAccountEntries(school.schoolId).collectAsStateWithLifecycle(emptyList())
    val notices by viewModel.repository.observeNotices(school.schoolId).collectAsStateWithLifecycle(emptyList())
    val auditLogs by viewModel.repository.observeAuditLogs(school.schoolId).collectAsStateWithLifecycle(emptyList())
    val lastCsvReport by viewModel.lastCsvReport.collectAsStateWithLifecycle()

    var activeTab by remember { mutableStateOf(AdminTab.ENROLLMENT) }

    val navItems = listOf(
        Triple(AdminTab.ENROLLMENT, strings.enrollment, Icons.Filled.PersonAdd),
        Triple(AdminTab.DIRECTORY, "People", Icons.Filled.People),
        Triple(AdminTab.FEES, strings.fees, Icons.Filled.ReceiptLong),
        Triple(AdminTab.ACCOUNTS, strings.accounts, Icons.Filled.AccountBalance),
        Triple(AdminTab.NOTICES_AUDIT, "Notices & Logs", Icons.Filled.Campaign)
    )

    BoxWithConstraints(modifier = Modifier.fillMaxSize()) {
        val useRail = maxWidth >= 740.dp
        Scaffold(
            topBar = {
                PortalTopAppBar(
                    schoolName = school.name,
                    schoolCode = school.schoolCode,
                    role = UserRole.ADMIN,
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
                                    modifier = Modifier.testTag("admin_nav_${tab.name.lowercase()}")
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
                        AdminTab.ENROLLMENT -> AdminEnrollmentTab(
                            classes = classes,
                            sections = sections,
                            admissions = admissions,
                            studentCount = students.size,
                            adminCount = admins.size,
                            onSubmitAdmission = { name, pName, pPhone, pEmail, clsId, secId, doc ->
                                viewModel.submitAdmission(name, pName, pPhone, pEmail, clsId, secId, doc)
                            },
                            onApprove = { viewModel.approveAdmission(it) }
                        )
                        AdminTab.DIRECTORY -> AdminDirectoryTab(
                            classes = classes,
                            sections = sections,
                            subjects = subjects,
                            students = students,
                            teachers = teachers,
                            parents = parents,
                            admins = admins,
                            assignments = assignments,
                            lastCsvReport = lastCsvReport,
                            onCreateStaff = { role, lid, name, phone, email, dept ->
                                viewModel.createStaffAccount(role, lid, name, phone, email, dept)
                            },
                            onAssignTeacher = { tid, cid, sid, subId ->
                                viewModel.assignTeacher(tid, cid, sid, subId)
                            },
                            onImportCsv = { viewModel.runBulkCsvImport(it) },
                            onDeleteStudent = { viewModel.deleteStudent(it) }
                        )
                        AdminTab.FEES -> AdminFeesTab(
                            classes = classes,
                            students = students,
                            invoices = invoices,
                            payments = payments,
                            onRecordPayment = { inv, amt, method -> viewModel.recordPayment(inv, amt, method) },
                            onSendReminder = { viewModel.sendFeeReminder(it) }
                        )
                        AdminTab.ACCOUNTS -> AdminAccountsTab(
                            school = school,
                            entries = accountEntries,
                            onAddEntry = { type, cat, desc, amt -> viewModel.addAccountEntry(type, cat, desc, amt) }
                        )
                        AdminTab.NOTICES_AUDIT -> AdminNoticesAndAuditTab(
                            classes = classes,
                            notices = notices,
                            auditLogs = auditLogs,
                            onPublishNotice = { clsId, title, body, evDate, cat ->
                                viewModel.publishNotice(clsId, title, body, evDate, cat)
                            }
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun AdminEnrollmentTab(
    classes: List<ClassEntity>,
    sections: List<SectionEntity>,
    admissions: List<AdmissionApplicationEntity>,
    studentCount: Int,
    adminCount: Int,
    onSubmitAdmission: (String, String, String, String, String, String, String) -> Unit,
    onApprove: (AdmissionApplicationEntity) -> Unit
) {
    var showNewForm by remember { mutableStateOf(false) }

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        item {
            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                StatHighlightCard("Total Students", studentCount.toString(), "Active in Classes 8–10", Icons.Filled.Groups, SkyBluePrimary, Modifier.weight(1f))
                StatHighlightCard("Admin Slots", "$adminCount / 3", "Max 3 admins · 1 principal", Icons.Filled.AdminPanelSettings, CoralAccent, Modifier.weight(1f))
            }
        }
        item {
            SectionHeader(
                title = "Admissions & Enrollment",
                subtitle = "Approve applications to auto-generate student IDs and link parent accounts",
                actionLabel = "+ New Admission",
                onAction = { showNewForm = true }
            )
        }
        items(admissions, key = { it.id }) { app ->
            val clsName = classes.firstOrNull { it.id == app.targetClassId }?.name ?: app.targetClassId
            val secName = sections.firstOrNull { it.id == app.targetSectionId }?.name ?: ""
            val isPending = app.status == "pending"
            Card(
                shape = RoundedCornerShape(20.dp),
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                elevation = CardDefaults.cardElevation(defaultElevation = 2.dp),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                        Text(app.applicantName, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                        StatusPill(text = app.status.uppercase(), color = if (isPending) SunshineYellow else LeafGreenPrimary)
                    }
                    Text("Target: $clsName-$secName · Parent: ${app.parentName} (${app.parentPhone})", style = MaterialTheme.typography.bodySmall)
                    Text("Uploaded doc: ${app.documentName}", style = MaterialTheme.typography.labelSmall, color = SkyBluePrimary)
                    app.generatedStudentCode?.let {
                        Text("Assigned Student ID: $it", style = MaterialTheme.typography.labelMedium, color = LeafGreenPrimary, fontWeight = FontWeight.Bold)
                    }
                    if (isPending) {
                        Button(
                            onClick = { onApprove(app) },
                            colors = ButtonDefaults.buttonColors(containerColor = LeafGreenPrimary),
                            shape = RoundedCornerShape(14.dp),
                            modifier = Modifier.testTag("approve_admission_${app.id}")
                        ) {
                            Icon(Icons.Filled.CheckCircle, contentDescription = null, modifier = Modifier.size(16.dp))
                            Spacer(Modifier.width(6.dp))
                            Text("Approve, Assign & Auto-Generate ID")
                        }
                    }
                }
            }
        }
    }

    if (showNewForm && classes.isNotEmpty() && sections.isNotEmpty()) {
        var studentName by remember { mutableStateOf("") }
        var parentName by remember { mutableStateOf("") }
        var parentPhone by remember { mutableStateOf("") }
        var parentEmail by remember { mutableStateOf("") }
        var selectedClassId by remember { mutableStateOf(classes.first().id) }
        val matchingSections = sections.filter { it.classId == selectedClassId }
        var selectedSectionId by remember(selectedClassId) { mutableStateOf(matchingSections.firstOrNull()?.id ?: sections.first().id) }
        var docName by remember { mutableStateOf("") }

        val docPicker = rememberLauncherForActivityResult(ActivityResultContracts.OpenDocument()) { uri: Uri? ->
            uri?.lastPathSegment?.let { docName = it.substringAfterLast('/') }
        }

        AlertDialog(
            onDismissRequest = { showNewForm = false },
            title = { Text("New Student Admission") },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(value = studentName, onValueChange = { studentName = it }, label = { Text("Student Full Name") }, singleLine = true)
                    OutlinedTextField(value = parentName, onValueChange = { parentName = it }, label = { Text("Parent Name") }, singleLine = true)
                    OutlinedTextField(value = parentPhone, onValueChange = { parentPhone = it }, label = { Text("Parent Mobile") }, singleLine = true)
                    OutlinedTextField(value = parentEmail, onValueChange = { parentEmail = it }, label = { Text("Parent Email") }, singleLine = true)
                    Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        classes.forEach { cls ->
                            FilterChip(selected = selectedClassId == cls.id, onClick = { selectedClassId = cls.id }, label = { Text(cls.name) })
                        }
                    }
                    Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        matchingSections.forEach { sec ->
                            FilterChip(selected = selectedSectionId == sec.id, onClick = { selectedSectionId = sec.id }, label = { Text("Sec ${sec.name}") })
                        }
                    }
                    OutlinedButton(onClick = { docPicker.launch(arrayOf("*/*")) }) {
                        Icon(Icons.Filled.UploadFile, contentDescription = null, modifier = Modifier.size(16.dp))
                        Spacer(Modifier.width(6.dp))
                        Text(if (docName.isBlank()) "Upload Birth/Transfer Cert" else docName)
                    }
                }
            },
            confirmButton = {
                Button(
                    enabled = studentName.isNotBlank() && parentName.isNotBlank() && parentPhone.isNotBlank(),
                    onClick = {
                        onSubmitAdmission(studentName.trim(), parentName.trim(), parentPhone.trim(), parentEmail.trim(), selectedClassId, selectedSectionId, docName)
                        showNewForm = false
                    }
                ) { Text("Submit") }
            },
            dismissButton = { TextButton(onClick = { showNewForm = false }) { Text("Cancel") } }
        )
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun AdminDirectoryTab(
    classes: List<ClassEntity>,
    sections: List<SectionEntity>,
    subjects: List<SubjectEntity>,
    students: List<StudentEntity>,
    teachers: List<UserEntity>,
    parents: List<UserEntity>,
    admins: List<UserEntity>,
    assignments: List<TeacherAssignmentEntity>,
    lastCsvReport: CsvImportReport?,
    onCreateStaff: (UserRole, String, String, String, String, String) -> Unit,
    onAssignTeacher: (String, String, String, String) -> Unit,
    onImportCsv: (String) -> Unit,
    onDeleteStudent: (StudentEntity) -> Unit
) {
    var subTab by remember { mutableIntStateOf(0) } // 0=Students, 1=Teachers, 2=Parents, 3=CSV Import
    var search by remember { mutableStateOf("") }
    var showAddStaff by remember { mutableStateOf(false) }
    var showAssignDialog by remember { mutableStateOf(false) }

    Column(modifier = Modifier.fillMaxSize()) {
        PrimaryTabRow(selectedTabIndex = subTab) {
            listOf("Students (${students.size})", "Teachers (${teachers.size})", "Parents (${parents.size})", "CSV Import").forEachIndexed { idx, label ->
                Tab(selected = subTab == idx, onClick = { subTab = idx }, text = { Text(label, maxLines = 1) })
            }
        }

        when (subTab) {
            0 -> {
                val filtered = remember(students, search) {
                    if (search.isBlank()) students.take(50)
                    else students.filter {
                        it.fullName.contains(search, ignoreCase = true) ||
                            it.studentCode.contains(search, ignoreCase = true)
                    }.take(50)
                }
                OutlinedTextField(
                    value = search,
                    onValueChange = { search = it },
                    placeholder = { Text("Search ${students.size} students by name or ID...") },
                    leadingIcon = { Icon(Icons.Filled.Search, contentDescription = null) },
                    singleLine = true,
                    shape = RoundedCornerShape(16.dp),
                    modifier = Modifier.fillMaxWidth().padding(16.dp)
                )
                LazyColumn(
                    contentPadding = PaddingValues(horizontal = 16.dp, vertical = 4.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    items(filtered, key = { it.id }) { stu ->
                        Card(shape = RoundedCornerShape(16.dp), modifier = Modifier.fillMaxWidth()) {
                            Row(
                                modifier = Modifier.fillMaxWidth().padding(12.dp),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Row(horizontalArrangement = Arrangement.spacedBy(10.dp), verticalAlignment = Alignment.CenterVertically) {
                                    AvatarCircle(stu.fullName, stu.avatarColorHex, 36.dp)
                                    Column {
                                        Text(stu.fullName, style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold)
                                        Text("${stu.studentCode} · Admitted ${stu.admissionDate}", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                                    }
                                }
                                IconButton(onClick = { onDeleteStudent(stu) }) {
                                    Icon(Icons.Filled.DeleteOutline, contentDescription = "Remove student", tint = CoralAccent)
                                }
                            }
                        }
                    }
                }
            }
            1 -> {
                LazyColumn(
                    contentPadding = PaddingValues(16.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    item {
                        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            Button(onClick = { showAddStaff = true }, shape = RoundedCornerShape(14.dp), modifier = Modifier.weight(1f)) {
                                Text("+ Add Staff / Admin")
                            }
                            FilledTonalButton(onClick = { showAssignDialog = true }, shape = RoundedCornerShape(14.dp), modifier = Modifier.weight(1f)) {
                                Text("Assign Class")
                            }
                        }
                    }
                    item {
                        Text("School Admins (${admins.size}/3 max): ${admins.joinToString { it.fullName }}", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    }
                    items(teachers, key = { it.id }) { tch ->
                        val myAssigns = assignments.filter { it.teacherUserId == tch.id }
                        Card(shape = RoundedCornerShape(18.dp), modifier = Modifier.fillMaxWidth()) {
                            Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                                    Text("${tch.fullName} (${tch.loginId})", style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold)
                                    StatusPill(text = "${myAssigns.size} classes", color = SkyBluePrimary)
                                }
                                Text("${tch.email} · ${tch.phone}", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                            }
                        }
                    }
                }
            }
            2 -> {
                LazyColumn(
                    contentPadding = PaddingValues(16.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    items(parents.take(50), key = { it.id }) { p ->
                        Card(shape = RoundedCornerShape(16.dp), modifier = Modifier.fillMaxWidth()) {
                            Row(
                                modifier = Modifier.fillMaxWidth().padding(14.dp),
                                horizontalArrangement = Arrangement.SpaceBetween
                            ) {
                                Column {
                                    Text("${p.fullName} (${p.loginId})", style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold)
                                    Text("${p.phone} · ${p.email}", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                                }
                                StatusPill(text = "Parent", color = LeafGreenPrimary)
                            }
                        }
                    }
                }
            }
            3 -> {
                var csvInput by remember {
                    mutableStateOf(
                        "Name,Grade,Section\nMeera Deshpande,9,B\nKunal Sharma,10,A\nInvalid Row,12,Z"
                    )
                }
                LazyColumn(
                    contentPadding = PaddingValues(16.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    item {
                        Text("Bulk CSV Student Import", style = MaterialTheme.typography.titleLarge)
                        Text("Format: Name, Grade (8-10), Section (A-C). Invalid rows are safely skipped and listed in the validation report.", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    }
                    item {
                        OutlinedTextField(
                            value = csvInput,
                            onValueChange = { csvInput = it },
                            label = { Text("Paste CSV rows") },
                            minLines = 5,
                            modifier = Modifier.fillMaxWidth().testTag("csv_import_input")
                        )
                    }
                    item {
                        Button(
                            onClick = { onImportCsv(csvInput) },
                            shape = RoundedCornerShape(14.dp),
                            modifier = Modifier.fillMaxWidth().testTag("run_csv_import_button")
                        ) {
                            Icon(Icons.Filled.Upload, contentDescription = null)
                            Spacer(Modifier.width(6.dp))
                            Text("Validate & Import CSV")
                        }
                    }
                    lastCsvReport?.let { rep ->
                        item {
                            Card(
                                shape = RoundedCornerShape(18.dp),
                                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceVariant),
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                                    Text("Import Report: ${rep.importedCount} imported · ${rep.errors.size} errors", style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold)
                                    rep.errors.forEach { err ->
                                        Text("• $err", style = MaterialTheme.typography.bodySmall, color = RiskRed)
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }
    }

    if (showAddStaff) {
        var role by remember { mutableStateOf(UserRole.TEACHER) }
        var loginId by remember { mutableStateOf("TCH09") }
        var name by remember { mutableStateOf("") }
        var phone by remember { mutableStateOf("") }
        var email by remember { mutableStateOf("") }
        var dept by remember { mutableStateOf("Mathematics") }
        AlertDialog(
            onDismissRequest = { showAddStaff = false },
            title = { Text("Create Staff Account") },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        listOf(UserRole.TEACHER, UserRole.ADMIN, UserRole.PRINCIPAL).forEach { r ->
                            FilterChip(selected = role == r, onClick = { role = r }, label = { Text(r.name) })
                        }
                    }
                    OutlinedTextField(value = loginId, onValueChange = { loginId = it }, label = { Text("User ID") }, singleLine = true)
                    OutlinedTextField(value = name, onValueChange = { name = it }, label = { Text("Full Name") }, singleLine = true)
                    OutlinedTextField(value = phone, onValueChange = { phone = it }, label = { Text("Phone") }, singleLine = true)
                    OutlinedTextField(value = email, onValueChange = { email = it }, label = { Text("Email") }, singleLine = true)
                    if (role == UserRole.TEACHER) {
                        OutlinedTextField(value = dept, onValueChange = { dept = it }, label = { Text("Department") }, singleLine = true)
                    }
                }
            },
            confirmButton = {
                Button(
                    enabled = name.isNotBlank() && loginId.isNotBlank(),
                    onClick = {
                        onCreateStaff(role, loginId, name, phone, email, dept)
                        showAddStaff = false
                    }
                ) { Text("Create") }
            },
            dismissButton = { TextButton(onClick = { showAddStaff = false }) { Text("Cancel") } }
        )
    }

    if (showAssignDialog && teachers.isNotEmpty() && classes.isNotEmpty() && sections.isNotEmpty() && subjects.isNotEmpty()) {
        var tIdx by remember { mutableIntStateOf(0) }
        var secIdx by remember { mutableIntStateOf(0) }
        var subIdx by remember { mutableIntStateOf(0) }
        AlertDialog(
            onDismissRequest = { showAssignDialog = false },
            title = { Text("Assign Teacher to Class & Subject") },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text("Teacher:", style = MaterialTheme.typography.labelMedium)
                    Row(horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                        teachers.take(4).forEachIndexed { idx, t ->
                            FilterChip(selected = tIdx == idx, onClick = { tIdx = idx }, label = { Text(t.loginId) })
                        }
                    }
                    Text("Section:", style = MaterialTheme.typography.labelMedium)
                    Row(horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                        sections.take(4).forEachIndexed { idx, s ->
                            FilterChip(selected = secIdx == idx, onClick = { secIdx = idx }, label = { Text(s.id.removePrefix("sec_")) })
                        }
                    }
                    Text("Subject:", style = MaterialTheme.typography.labelMedium)
                    Row(horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                        subjects.take(4).forEachIndexed { idx, sub ->
                            FilterChip(selected = subIdx == idx, onClick = { subIdx = idx }, label = { Text(sub.code) })
                        }
                    }
                }
            },
            confirmButton = {
                Button(onClick = {
                    val sec = sections[secIdx]
                    onAssignTeacher(teachers[tIdx].id, sec.classId, sec.id, subjects[subIdx].id)
                    showAssignDialog = false
                }) { Text("Assign") }
            },
            dismissButton = { TextButton(onClick = { showAssignDialog = false }) { Text("Cancel") } }
        )
    }
}
