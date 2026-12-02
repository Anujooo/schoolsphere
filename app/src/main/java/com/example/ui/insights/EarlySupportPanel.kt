package com.example.ui.insights

import androidx.compose.foundation.background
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
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.data.local.*
import com.example.data.model.RiskLevel
import com.example.ui.components.*
import com.example.ui.theme.*
import com.example.viewmodel.AiCardState

@Composable
fun EarlySupportPanel(
    students: List<StudentEntity>,
    sections: List<SectionEntity>,
    classes: List<ClassEntity>,
    flags: List<RiskFlagEntity>,
    aiState: AiCardState,
    isRecomputing: Boolean,
    onRunNightlyJob: () -> Unit,
    onGenerateAiSummary: (StudentEntity, String, RiskFlagEntity) -> Unit,
    onMarkReviewed: (String) -> Unit,
    onDismissWithReason: (String, String) -> Unit
) {
    val studentMap = remember(students) { students.associateBy { it.id } }
    val classMap = remember(classes) { classes.associateBy { it.id } }
    val sectionMap = remember(sections) { sections.associateBy { it.id } }

    // Scope strictly to the passed students list (Teacher's classes or Principal's whole school)
    val scopedFlags = remember(flags, studentMap) {
        flags.filter { it.studentId in studentMap }
    }
    val redCount = scopedFlags.count { it.level == "red" && it.status == "active" }
    val yellowCount = scopedFlags.count { it.level == "yellow" && it.status == "active" }
    val greenCount = scopedFlags.count { it.level == "green" }

    var selectedFilter by remember { mutableStateOf("attention") } // attention | red | yellow | green | resolved
    var dismissTargetStudent by remember { mutableStateOf<StudentEntity?>(null) }

    val filteredFlags = remember(scopedFlags, selectedFilter) {
        when (selectedFilter) {
            "red" -> scopedFlags.filter { it.level == "red" && it.status == "active" }
            "yellow" -> scopedFlags.filter { it.level == "yellow" && it.status == "active" }
            "green" -> scopedFlags.filter { it.level == "green" }.take(25)
            "resolved" -> scopedFlags.filter { it.status != "active" }
            else -> scopedFlags.filter { (it.level == "red" || it.level == "yellow") && it.status == "active" }
        }
    }

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        // Privacy & Philosophy Banner
        item {
            Surface(
                color = SkyBlueContainer.copy(alpha = 0.7f),
                shape = RoundedCornerShape(22.dp),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(
                    modifier = Modifier.padding(16.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.CenterVertically) {
                            Icon(Icons.Filled.VolunteerActivism, contentDescription = null, tint = SkyBluePrimary)
                            Text(
                                text = "Early Support Insights",
                                style = MaterialTheme.typography.titleLarge,
                                color = DeepIndigoText
                            )
                        }
                        StatusPill(text = "Staff Only", color = DeepIndigoText)
                    }
                    Text(
                        text = "Visible to teachers and the principal only — never to parents. AI writes short, kind summaries from stored numbers and never makes decisions or labels a child's future.",
                        style = MaterialTheme.typography.bodySmall,
                        color = DeepIndigoText.copy(alpha = 0.85f)
                    )
                    FilledTonalButton(
                        onClick = onRunNightlyJob,
                        enabled = !isRecomputing,
                        shape = RoundedCornerShape(14.dp),
                        modifier = Modifier.testTag("run_early_support_job_button")
                    ) {
                        if (isRecomputing) {
                            CircularProgressIndicator(modifier = Modifier.size(16.dp), strokeWidth = 2.dp)
                            Spacer(Modifier.width(8.dp))
                            Text("Recomputing signals...")
                        } else {
                            Icon(Icons.Filled.AutoGraph, contentDescription = null, modifier = Modifier.size(18.dp))
                            Spacer(Modifier.width(6.dp))
                            Text("Run Nightly Signal Analysis Now")
                        }
                    }
                }
            }
        }

        // Summary KPI row
        item {
            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                StatHighlightCard(
                    title = "Red · Care",
                    value = redCount.toString(),
                    subtitle = "Needs check-in",
                    icon = Icons.Filled.PriorityHigh,
                    accentColor = RiskRed,
                    modifier = Modifier.weight(1f),
                    onClick = { selectedFilter = "red" }
                )
                StatHighlightCard(
                    title = "Yellow · Watch",
                    value = yellowCount.toString(),
                    subtitle = "Gentle follow-up",
                    icon = Icons.Filled.Visibility,
                    accentColor = RiskYellow,
                    modifier = Modifier.weight(1f),
                    onClick = { selectedFilter = "yellow" }
                )
                StatHighlightCard(
                    title = "Green",
                    value = greenCount.toString(),
                    subtitle = "On track",
                    icon = Icons.Filled.CheckCircle,
                    accentColor = RiskGreen,
                    modifier = Modifier.weight(1f),
                    onClick = { selectedFilter = "green" }
                )
            }
        }

        // Filter Chips
        item {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                listOf(
                    "attention" to "Needs Support",
                    "red" to "Red",
                    "yellow" to "Yellow",
                    "resolved" to "Reviewed"
                ).forEach { (key, label) ->
                    FilterChip(
                        selected = selectedFilter == key,
                        onClick = { selectedFilter = key },
                        label = { Text(label) }
                    )
                }
            }
        }

        if (filteredFlags.isEmpty()) {
            item {
                EmptyStateCard(
                    icon = Icons.Filled.Favorite,
                    title = "All Clear in This View",
                    message = "No students match the selected Early Support filter right now.",
                    accentColor = LeafGreenPrimary
                )
            }
        } else {
            items(filteredFlags, key = { it.studentId }) { flag ->
                val student = studentMap[flag.studentId] ?: return@items
                val clsName = classMap[student.classId]?.gradeNumber?.toString() ?: ""
                val secName = sectionMap[student.sectionId]?.name ?: ""
                val classLabel = "$clsName-$secName"
                val level = RiskLevel.fromDb(flag.level)
                val isLoadingAi = student.id in aiState.loadingStudentIds
                val aiError = aiState.errorByStudentId[student.id]

                Card(
                    shape = RoundedCornerShape(22.dp),
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                    elevation = CardDefaults.cardElevation(defaultElevation = 2.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("risk_card_${student.studentCode}")
                ) {
                    Column(
                        modifier = Modifier.padding(16.dp),
                        verticalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Row(
                                horizontalArrangement = Arrangement.spacedBy(10.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                modifier = Modifier.weight(1f)
                            ) {
                                AvatarCircle(name = student.fullName, colorHex = student.avatarColorHex, size = 40.dp)
                                Column {
                                    Text(student.fullName, style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold))
                                    Text(
                                        text = "Class $classLabel · ${student.studentCode}",
                                        style = MaterialTheme.typography.labelSmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                }
                            }
                            RiskBadge(level = level)
                        }

                        // Metric pills
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            StatusPill(
                                text = "Att: ${flag.attendancePreviousPct}% → ${flag.attendanceRecentPct}%",
                                color = if (flag.attendanceRecentPct < 80) RiskRed else SkyBluePrimary
                            )
                            StatusPill(
                                text = "HW: ${flag.homeworkCompletionPct}%",
                                color = if (flag.homeworkCompletionPct < 70) RiskYellow else LeafGreenPrimary
                            )
                            if (flag.disciplineStrikes > 0) {
                                StatusPill(
                                    text = "Strikes: ${flag.disciplineStrikes}",
                                    color = CoralAccent
                                )
                            }
                        }

                        // Plain-language reasons
                        Surface(
                            color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.65f),
                            shape = RoundedCornerShape(14.dp),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                                Text("Why flagged (plain language)", style = MaterialTheme.typography.labelMedium, fontWeight = FontWeight.Bold)
                                Text(flag.reasonsText, style = MaterialTheme.typography.bodySmall)
                            }
                        }

                        // Suggested supportive action
                        Row(
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                            verticalAlignment = Alignment.Top
                        ) {
                            Icon(Icons.Filled.Lightbulb, contentDescription = null, tint = SunshineYellow, modifier = Modifier.size(18.dp))
                            Text(
                                text = "Suggested support: ${flag.suggestedAction}",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurface
                            )
                        }

                        // AI Kind Summary block (Firebase AI Logic)
                        if (flag.aiKindSummary.isNotBlank()) {
                            Surface(
                                color = LeafGreenContainer.copy(alpha = 0.55f),
                                shape = RoundedCornerShape(14.dp),
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                                    Row(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalAlignment = Alignment.CenterVertically) {
                                        Icon(Icons.Filled.AutoAwesome, contentDescription = null, tint = LeafGreenPrimary, modifier = Modifier.size(16.dp))
                                        Text("Kind AI Summary (Drafted from numbers)", style = MaterialTheme.typography.labelMedium, fontWeight = FontWeight.Bold, color = DeepIndigoText)
                                    }
                                    Text(flag.aiKindSummary, style = MaterialTheme.typography.bodySmall, color = DeepIndigoText)
                                }
                            }
                        }

                        if (!aiError.isNullOrBlank()) {
                            Text(
                                text = "AI Summary error: $aiError",
                                style = MaterialTheme.typography.bodySmall,
                                color = RiskRed
                            )
                        }

                        if (flag.status != "active") {
                            StatusPill(
                                text = if (flag.status == "dismissed") "Dismissed: ${flag.dismissReason.orEmpty()}" else "Reviewed by staff",
                                color = LeafGreenPrimary
                            )
                        }

                        // Action Buttons
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            FilledTonalButton(
                                onClick = { onGenerateAiSummary(student, classLabel, flag) },
                                enabled = !isLoadingAi,
                                shape = RoundedCornerShape(12.dp),
                                contentPadding = PaddingValues(horizontal = 12.dp, vertical = 8.dp),
                                modifier = Modifier.testTag("ai_summary_btn_${student.studentCode}")
                            ) {
                                if (isLoadingAi) {
                                    CircularProgressIndicator(modifier = Modifier.size(15.dp), strokeWidth = 2.dp)
                                    Spacer(Modifier.width(6.dp))
                                    Text("Writing...")
                                } else {
                                    Icon(Icons.Filled.AutoAwesome, contentDescription = null, modifier = Modifier.size(16.dp))
                                    Spacer(Modifier.width(6.dp))
                                    Text(if (flag.aiKindSummary.isBlank()) "Kind AI Summary" else "Refresh AI")
                                }
                            }
                            if (flag.status == "active" && level != RiskLevel.GREEN) {
                                OutlinedButton(
                                    onClick = { onMarkReviewed(student.id) },
                                    shape = RoundedCornerShape(12.dp),
                                    contentPadding = PaddingValues(horizontal = 10.dp, vertical = 8.dp),
                                    modifier = Modifier.testTag("review_flag_btn_${student.studentCode}")
                                ) {
                                    Text("Reviewed")
                                }
                                TextButton(
                                    onClick = { dismissTargetStudent = student },
                                    modifier = Modifier.testTag("dismiss_flag_btn_${student.studentCode}")
                                ) {
                                    Text("Dismiss")
                                }
                            }
                        }
                    }
                }
            }
        }
    }

    dismissTargetStudent?.let { stu ->
        var reason by remember { mutableStateOf("") }
        AlertDialog(
            onDismissRequest = { dismissTargetStudent = null },
            title = { Text("Dismiss Flag for ${stu.fullName}") },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text(
                        "Please provide a short reason (logged in the school audit trail).",
                        style = MaterialTheme.typography.bodySmall
                    )
                    OutlinedTextField(
                        value = reason,
                        onValueChange = { reason = it },
                        label = { Text("Reason for dismissing") },
                        placeholder = { Text("e.g. Medical absence cleared by parent") },
                        modifier = Modifier.fillMaxWidth()
                    )
                }
            },
            confirmButton = {
                Button(
                    enabled = reason.trim().length >= 4,
                    onClick = {
                        onDismissWithReason(stu.id, reason.trim())
                        dismissTargetStudent = null
                    }
                ) { Text("Dismiss Flag") }
            },
            dismissButton = {
                TextButton(onClick = { dismissTargetStudent = null }) { Text("Cancel") }
            }
        )
    }
}
