package com.example.ui.admin

import android.content.Intent
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import com.example.data.local.*
import com.example.ui.components.SectionHeader
import com.example.ui.components.StatHighlightCard
import com.example.ui.components.StatusPill
import com.example.ui.theme.*

@Composable
fun AdminFeesTab(
    classes: List<ClassEntity>,
    students: List<StudentEntity>,
    invoices: List<FeeInvoiceEntity>,
    payments: List<PaymentEntity>,
    onRecordPayment: (FeeInvoiceEntity, Int, String) -> Unit,
    onSendReminder: (FeeInvoiceEntity) -> Unit
) {
    val studentMap = remember(students) { students.associateBy { it.id } }
    var filter by remember { mutableStateOf("pending") } // pending | overdue | paid | all
    var payTarget by remember { mutableStateOf<FeeInvoiceEntity?>(null) }

    val totalBilled = invoices.sumOf { it.amountDue }
    val totalCollected = invoices.sumOf { it.amountPaid }
    val totalPending = (totalBilled - totalCollected).coerceAtLeast(0)

    val filteredInvoices = remember(invoices, filter) {
        when (filter) {
            "pending" -> invoices.filter { it.status == "pending" || it.status == "partial" }
            "overdue" -> invoices.filter { it.status == "overdue" }
            "paid" -> invoices.filter { it.status == "paid" }
            else -> invoices
        }.take(45)
    }

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        item {
            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                StatHighlightCard("Collected", "₹${totalCollected / 1000}k", "${payments.size} receipts", Icons.Filled.Payments, LeafGreenPrimary, Modifier.weight(1f))
                StatHighlightCard("Pending Dues", "₹${totalPending / 1000}k", "${invoices.count { it.status != "paid" }} invoices", Icons.Filled.WarningAmber, CoralAccent, Modifier.weight(1f))
            }
        }

        // Class-wise Fee Structure
        item {
            Card(shape = RoundedCornerShape(20.dp), modifier = Modifier.fillMaxWidth()) {
                Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    Text("Fee Structure per Class", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                    classes.forEach { cls ->
                        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                            Text(cls.name, style = MaterialTheme.typography.bodyMedium, fontWeight = FontWeight.Medium)
                            Text("Annual ₹${cls.annualTuitionFee} · Term ₹${cls.termFee}", style = MaterialTheme.typography.bodySmall, color = SkyBluePrimary)
                        }
                    }
                }
            }
        }

        item {
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                listOf("pending" to "Pending", "overdue" to "Overdue", "paid" to "Paid", "all" to "All").forEach { (k, lbl) ->
                    FilterChip(selected = filter == k, onClick = { filter = k }, label = { Text(lbl) })
                }
            }
        }

        items(filteredInvoices, key = { it.id }) { inv ->
            val stu = studentMap[inv.studentId]
            val rem = (inv.amountDue - inv.amountPaid).coerceAtLeast(0)
            val color = when (inv.status) {
                "paid" -> LeafGreenPrimary
                "overdue" -> RiskRed
                "partial" -> SunshineYellow
                else -> SkyBluePrimary
            }
            Card(shape = RoundedCornerShape(18.dp), modifier = Modifier.fillMaxWidth()) {
                Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(stu?.fullName ?: inv.studentId, style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold)
                            Text("${stu?.studentCode ?: ""} · ${inv.title}", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                        }
                        StatusPill(text = inv.status.uppercase(), color = color)
                    }
                    Text("Paid ₹${inv.amountPaid} / ₹${inv.amountDue} (Balance: ₹$rem)", style = MaterialTheme.typography.bodySmall)
                    if (rem > 0) {
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            Button(
                                onClick = { payTarget = inv },
                                shape = RoundedCornerShape(12.dp),
                                contentPadding = PaddingValues(horizontal = 12.dp, vertical = 6.dp),
                                modifier = Modifier.testTag("record_payment_${inv.id}")
                            ) {
                                Text("Record Payment")
                            }
                            OutlinedButton(
                                onClick = { onSendReminder(inv) },
                                shape = RoundedCornerShape(12.dp),
                                contentPadding = PaddingValues(horizontal = 12.dp, vertical = 6.dp)
                            ) {
                                Text("Send Reminder")
                            }
                        }
                    }
                }
            }
        }
    }

    payTarget?.let { inv ->
        val rem = (inv.amountDue - inv.amountPaid).coerceAtLeast(0)
        var amountStr by remember { mutableStateOf(rem.toString()) }
        var method by remember { mutableStateOf("UPI") }
        AlertDialog(
            onDismissRequest = { payTarget = null },
            title = { Text("Record Fee Payment") },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text("Invoice: ${inv.title} (Balance ₹$rem)", style = MaterialTheme.typography.bodySmall)
                    OutlinedTextField(
                        value = amountStr,
                        onValueChange = { amountStr = it.filter(Char::isDigit) },
                        label = { Text("Amount (₹)") },
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                        singleLine = true
                    )
                    Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        listOf("UPI", "Cash", "Bank Transfer", "Card").forEach { m ->
                            FilterChip(selected = method == m, onClick = { method = m }, label = { Text(m) })
                        }
                    }
                }
            },
            confirmButton = {
                Button(
                    enabled = (amountStr.toIntOrNull() ?: 0) > 0,
                    onClick = {
                        onRecordPayment(inv, amountStr.toInt(), method)
                        payTarget = null
                    }
                ) { Text("Generate Receipt") }
            },
            dismissButton = { TextButton(onClick = { payTarget = null }) { Text("Cancel") } }
        )
    }
}

@Composable
fun AdminAccountsTab(
    school: SchoolEntity,
    entries: List<AccountEntryEntity>,
    onAddEntry: (String, String, String, Int) -> Unit
) {
    val context = LocalContext.current
    var showAdd by remember { mutableStateOf(false) }

    val totalIncome = entries.filter { it.entryType == "income" }.sumOf { it.amount }
    val totalExpense = entries.filter { it.entryType == "expense" }.sumOf { it.amount }
    val todayCollected = entries.filter { it.entryType == "income" && it.dateIso == DateUtils.todayIso() }.sumOf { it.amount }

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        item {
            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                StatHighlightCard("Today Collection", "₹$todayCollected", "Daily income", Icons.Filled.Today, LeafGreenPrimary, Modifier.weight(1f))
                StatHighlightCard("Net Balance", "₹${totalIncome - totalExpense}", "Income - Expense", Icons.Filled.AccountBalance, SkyBluePrimary, Modifier.weight(1f))
            }
        }
        item {
            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                Button(onClick = { showAdd = true }, shape = RoundedCornerShape(14.dp), modifier = Modifier.weight(1f)) {
                    Icon(Icons.Filled.Add, contentDescription = null, modifier = Modifier.size(16.dp))
                    Spacer(Modifier.width(4.dp))
                    Text("Add Entry")
                }
                FilledTonalButton(
                    onClick = {
                        val csv = buildString {
                            appendLine("Date,Type,Category,Description,Amount,RecordedBy")
                            entries.forEach { e ->
                                appendLine("${e.dateIso},${e.entryType},\"${e.category}\",\"${e.description}\",${e.amount},\"${e.recordedByName}\"")
                            }
                        }
                        val intent = Intent(Intent.ACTION_SEND).apply {
                            type = "text/csv"
                            putExtra(Intent.EXTRA_SUBJECT, "${school.name} Accounts Ledger CSV")
                            putExtra(Intent.EXTRA_TEXT, csv)
                        }
                        context.startActivity(Intent.createChooser(intent, "Export Accounts CSV"))
                    },
                    shape = RoundedCornerShape(14.dp),
                    modifier = Modifier.weight(1f).testTag("export_accounts_csv_button")
                ) {
                    Icon(Icons.Filled.Download, contentDescription = null, modifier = Modifier.size(16.dp))
                    Spacer(Modifier.width(4.dp))
                    Text("Export CSV")
                }
            }
        }
        item { SectionHeader(title = "Income & Expense Ledger") }
        items(entries, key = { it.id }) { e ->
            val isInc = e.entryType == "income"
            Card(shape = RoundedCornerShape(18.dp), modifier = Modifier.fillMaxWidth()) {
                Row(
                    modifier = Modifier.fillMaxWidth().padding(14.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text(e.category, style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold)
                        Text(e.description, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                        Text("${DateUtils.shortDate(e.dateIso)} · ${e.recordedByName}", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    }
                    StatusPill(
                        text = "${if (isInc) "+" else "-"}₹${e.amount}",
                        color = if (isInc) LeafGreenPrimary else CoralAccent
                    )
                }
            }
        }
    }

    if (showAdd) {
        var type by remember { mutableStateOf("income") }
        var category by remember { mutableStateOf("") }
        var desc by remember { mutableStateOf("") }
        var amt by remember { mutableStateOf("") }
        AlertDialog(
            onDismissRequest = { showAdd = false },
            title = { Text("Add Ledger Entry") },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        FilterChip(selected = type == "income", onClick = { type = "income" }, label = { Text("Income") })
                        FilterChip(selected = type == "expense", onClick = { type = "expense" }, label = { Text("Expense") })
                    }
                    OutlinedTextField(value = category, onValueChange = { category = it }, label = { Text("Category") }, singleLine = true)
                    OutlinedTextField(value = desc, onValueChange = { desc = it }, label = { Text("Description") }, singleLine = true)
                    OutlinedTextField(value = amt, onValueChange = { amt = it.filter(Char::isDigit) }, label = { Text("Amount (₹)") }, keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number), singleLine = true)
                }
            },
            confirmButton = {
                Button(
                    enabled = category.isNotBlank() && (amt.toIntOrNull() ?: 0) > 0,
                    onClick = {
                        onAddEntry(type, category.trim(), desc.trim(), amt.toInt())
                        showAdd = false
                    }
                ) { Text("Save") }
            },
            dismissButton = { TextButton(onClick = { showAdd = false }) { Text("Cancel") } }
        )
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun AdminNoticesAndAuditTab(
    classes: List<ClassEntity>,
    notices: List<NoticeEntity>,
    auditLogs: List<AuditLogEntity>,
    onPublishNotice: (String?, String, String, String?, String) -> Unit
) {
    var subTab by remember { mutableIntStateOf(0) } // 0=Notices, 1=Audit Logs
    var showCreateNotice by remember { mutableStateOf(false) }

    Column(modifier = Modifier.fillMaxSize()) {
        PrimaryTabRow(selectedTabIndex = subTab) {
            Tab(selected = subTab == 0, onClick = { subTab = 0 }, text = { Text("Notices (${notices.size})") })
            Tab(selected = subTab == 1, onClick = { subTab = 1 }, text = { Text("Audit Logs (${auditLogs.size})") })
        }

        if (subTab == 0) {
            LazyColumn(
                contentPadding = PaddingValues(16.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                item {
                    SectionHeader(
                        title = "School Announcements",
                        subtitle = "Send school-wide or class-wise notices",
                        actionLabel = "+ Publish",
                        onAction = { showCreateNotice = true }
                    )
                }
                items(notices, key = { it.id }) { n ->
                    Card(shape = RoundedCornerShape(18.dp), modifier = Modifier.fillMaxWidth()) {
                        Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                                StatusPill(text = n.targetClassId?.replace("cls_", "Class ") ?: "School-Wide", color = SkyBluePrimary)
                                StatusPill(text = n.category.uppercase(), color = SunshineYellow)
                            }
                            Text(n.title, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                            Text(n.body, style = MaterialTheme.typography.bodySmall)
                            Text("By ${n.postedByName} · ${DateUtils.formatTimestamp(n.createdAt)}", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                        }
                    }
                }
            }
        } else {
            LazyColumn(
                contentPadding = PaddingValues(16.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                item {
                    SectionHeader(title = "Immutable Audit Log Viewer", subtitle = "Tracks logins, corrections, payments, imports & approvals")
                }
                items(auditLogs, key = { it.id }) { log ->
                    Card(shape = RoundedCornerShape(16.dp), modifier = Modifier.fillMaxWidth()) {
                        Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(3.dp)) {
                            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                                Text(log.action, style = MaterialTheme.typography.labelLarge, fontWeight = FontWeight.Bold, color = SkyBluePrimary)
                                StatusPill(text = log.actorRole.uppercase(), color = CoralAccent)
                            }
                            Text(log.details, style = MaterialTheme.typography.bodySmall)
                            Text("${log.targetEntity} #${log.targetId} · ${DateUtils.formatTimestamp(log.createdAt)}", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                        }
                    }
                }
            }
        }
    }

    if (showCreateNotice) {
        var targetClassId by remember { mutableStateOf<String?>(null) }
        var title by remember { mutableStateOf("") }
        var body by remember { mutableStateOf("") }
        var evDate by remember { mutableStateOf(DateUtils.daysFromNowIso(5)) }
        var category by remember { mutableStateOf("announcement") }

        AlertDialog(
            onDismissRequest = { showCreateNotice = false },
            title = { Text("Publish Notice") },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Row(horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                        FilterChip(selected = targetClassId == null, onClick = { targetClassId = null }, label = { Text("All") })
                        classes.forEach { c ->
                            FilterChip(selected = targetClassId == c.id, onClick = { targetClassId = c.id }, label = { Text("G${c.gradeNumber}") })
                        }
                    }
                    Row(horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                        listOf("announcement", "event", "exam", "holiday").forEach { cat ->
                            FilterChip(selected = category == cat, onClick = { category = cat }, label = { Text(cat.take(5)) })
                        }
                    }
                    OutlinedTextField(value = title, onValueChange = { title = it }, label = { Text("Title") }, singleLine = true)
                    OutlinedTextField(value = body, onValueChange = { body = it }, label = { Text("Message") }, minLines = 2)
                    OutlinedTextField(value = evDate, onValueChange = { evDate = it }, label = { Text("Event Date (optional)") }, singleLine = true)
                }
            },
            confirmButton = {
                Button(
                    enabled = title.isNotBlank() && body.isNotBlank(),
                    onClick = {
                        onPublishNotice(targetClassId, title.trim(), body.trim(), evDate.ifBlank { null }, category)
                        showCreateNotice = false
                    }
                ) { Text("Publish") }
            },
            dismissButton = { TextButton(onClick = { showCreateNotice = false }) { Text("Cancel") } }
        )
    }
}
