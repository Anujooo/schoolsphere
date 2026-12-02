package com.example.ui.auth

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.unit.dp
import com.example.data.local.DatabaseSeeder
import com.example.data.local.SchoolEntity
import com.example.data.local.UserEntity
import com.example.data.local.UserPreferencesState
import com.example.data.model.AppLanguage
import com.example.data.model.UserRole
import com.example.ui.components.StatusPill
import com.example.ui.components.roleIcon
import com.example.ui.i18n.LocalAppStrings
import com.example.ui.theme.*

data class DemoAccountItem(
    val title: String,
    val subtitle: String,
    val role: UserRole,
    val schoolCode: String,
    val loginId: String,
    val password: String,
    val mobileOtp: String? = null,
    val badge: String
)

private val demoAccountsList = listOf(
    DemoAccountItem(
        title = "Anita Sharma · Teacher",
        subtitle = "Assigned to 9-B Maths, 10-C Maths, 8-A Maths · Attendance, Marks, Homework, Discipline & Early Support",
        role = UserRole.TEACHER,
        schoolCode = DatabaseSeeder.DEMO_SCHOOL_CODE,
        loginId = "TCH01",
        password = "Pass@123",
        badge = "3 Classes"
    ),
    DemoAccountItem(
        title = "Sanjay Mehta · Parent (2 Children)",
        subtitle = "Linked to Aarav Mehta (9-B) & Ananya Mehta (8-A) · Positive notes, attendance, marks, fees, leave",
        role = UserRole.PARENT,
        schoolCode = DatabaseSeeder.DEMO_SCHOOL_CODE,
        loginId = "PAR01",
        password = "Pass@123",
        badge = "ID + Password"
    ),
    DemoAccountItem(
        title = "Sanjay Mehta · Parent via Mobile OTP",
        subtitle = "Test mocked OTP login: Mobile 9876543210 · OTP 123456",
        role = UserRole.PARENT,
        schoolCode = DatabaseSeeder.DEMO_SCHOOL_CODE,
        loginId = "PAR01",
        password = "",
        mobileOtp = "9876543210",
        badge = "OTP: 123456"
    ),
    DemoAccountItem(
        title = "Rajesh Kulkarni · School Admin",
        subtitle = "Enrollment, 300 Students/Teachers CRUD, CSV Import, Fees, Accounts, Notices, Audit Logs",
        role = UserRole.ADMIN,
        schoolCode = DatabaseSeeder.DEMO_SCHOOL_CODE,
        loginId = "ADMIN01",
        password = "Pass@123",
        badge = "Full Admin"
    ),
    DemoAccountItem(
        title = "Vikram Joshi · Admin (First-Login Force Change)",
        subtitle = "Tests mandatory password change on first login before entering workspace",
        role = UserRole.ADMIN,
        schoolCode = DatabaseSeeder.DEMO_SCHOOL_CODE,
        loginId = "ADMIN03",
        password = "Welcome@123",
        badge = "First Login"
    ),
    DemoAccountItem(
        title = "Dr. Meera Deshmukh · Principal",
        subtitle = "School overview charts, attendance & marks trends, Early Support Insights, revenue & approvals",
        role = UserRole.PRINCIPAL,
        schoolCode = DatabaseSeeder.DEMO_SCHOOL_CODE,
        loginId = "PRIN01",
        password = "Pass@123",
        badge = "Executive"
    ),
    DemoAccountItem(
        title = "Dr. Nandini Rao · Oakridge Tenant (Isolated)",
        subtitle = "Separate school workspace (OAK-2026) proving Sunbeam data is never visible to another school",
        role = UserRole.PRINCIPAL,
        schoolCode = DatabaseSeeder.SECOND_SCHOOL_CODE,
        loginId = "PRIN01",
        password = "Pass@123",
        badge = "Tenant #2"
    )
)

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun DemoLoginsScreen(
    onBack: () -> Unit,
    onSelectDemo: (DemoAccountItem) -> Unit
) {
    BackHandler(onBack = onBack)
    Scaffold(
        topBar = {
            TopAppBar(
                title = {
                    Column {
                        Text("Demo Logins (/demo)", style = MaterialTheme.typography.titleLarge)
                        Text(
                            "Sunbeam Public Academy · 300 students · Classes 8–10",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                },
                navigationIcon = {
                    IconButton(onClick = onBack, modifier = Modifier.testTag("demo_back_button")) {
                        Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Back to Login")
                    }
                }
            )
        }
    ) { padding ->
        LazyColumn(
            modifier = Modifier
                .fillMaxSize()
                .padding(padding),
            contentPadding = PaddingValues(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            item {
                Surface(
                    color = SunshineYellowContainer,
                    shape = RoundedCornerShape(18.dp),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Row(
                        modifier = Modifier.padding(14.dp),
                        horizontalArrangement = Arrangement.spacedBy(10.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Icon(Icons.Filled.Info, contentDescription = null, tint = DeepIndigoText)
                        Text(
                            text = "Tap any card below to pre-fill credentials on the Login screen and explore every role immediately.",
                            style = MaterialTheme.typography.bodySmall,
                            color = DeepIndigoText
                        )
                    }
                }
            }
            items(demoAccountsList) { item ->
                val accent = item.role.accentColor()
                Card(
                    onClick = { onSelectDemo(item) },
                    shape = RoundedCornerShape(22.dp),
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                    elevation = CardDefaults.cardElevation(defaultElevation = 2.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("demo_card_${item.loginId}_${item.schoolCode}")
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
                            Row(
                                horizontalArrangement = Arrangement.spacedBy(10.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                modifier = Modifier.weight(1f)
                            ) {
                                Box(
                                    modifier = Modifier
                                        .size(38.dp)
                                        .clip(RoundedCornerShape(12.dp))
                                        .background(accent.copy(alpha = 0.16f)),
                                    contentAlignment = Alignment.Center
                                ) {
                                    Icon(roleIcon(item.role), contentDescription = null, tint = accent, modifier = Modifier.size(20.dp))
                                }
                                Text(
                                    text = item.title,
                                    style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold)
                                )
                            }
                            StatusPill(text = item.badge, color = accent)
                        }
                        Text(
                            text = item.subtitle,
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                        Surface(
                            color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.7f),
                            shape = RoundedCornerShape(12.dp)
                        ) {
                            Text(
                                text = if (item.mobileOtp != null) {
                                    "School: ${item.schoolCode}  |  Mobile: ${item.mobileOtp}  |  OTP: 123456"
                                } else {
                                    "School: ${item.schoolCode}  |  ID: ${item.loginId}  |  Pass: ${item.password}"
                                },
                                style = MaterialTheme.typography.labelSmall,
                                modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp)
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
fun ForcePasswordChangeScreen(
    school: SchoolEntity,
    user: UserEntity,
    onSubmit: (String, String, (String) -> Unit) -> Unit,
    onSignOut: () -> Unit
) {
    val strings = LocalAppStrings.current
    var newPass by remember { mutableStateOf("") }
    var confirmPass by remember { mutableStateOf("") }
    var errorMsg by remember { mutableStateOf<String?>(null) }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background)
            .windowInsetsPadding(WindowInsets.safeDrawing)
            .padding(20.dp),
        contentAlignment = Alignment.Center
    ) {
        Card(
            shape = RoundedCornerShape(28.dp),
            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
            elevation = CardDefaults.cardElevation(defaultElevation = 4.dp),
            modifier = Modifier.widthIn(max = 460.dp)
        ) {
            Column(
                modifier = Modifier.padding(24.dp),
                verticalArrangement = Arrangement.spacedBy(14.dp)
            ) {
                Box(
                    modifier = Modifier
                        .size(52.dp)
                        .clip(RoundedCornerShape(16.dp))
                        .background(CoralContainer),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(Icons.Filled.VpnKey, contentDescription = null, tint = CoralAccent, modifier = Modifier.size(28.dp))
                }
                Text(strings.changePasswordTitle, style = MaterialTheme.typography.headlineSmall)
                Text(
                    text = "${user.fullName} (${school.name}) — ${strings.changePasswordSubtitle}",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                OutlinedTextField(
                    value = newPass,
                    onValueChange = { newPass = it; errorMsg = null },
                    label = { Text(strings.newPassword) },
                    visualTransformation = PasswordVisualTransformation(),
                    singleLine = true,
                    shape = RoundedCornerShape(16.dp),
                    modifier = Modifier.fillMaxWidth().testTag("force_new_password_input")
                )
                OutlinedTextField(
                    value = confirmPass,
                    onValueChange = { confirmPass = it; errorMsg = null },
                    label = { Text(strings.confirmPassword) },
                    visualTransformation = PasswordVisualTransformation(),
                    singleLine = true,
                    shape = RoundedCornerShape(16.dp),
                    modifier = Modifier.fillMaxWidth().testTag("force_confirm_password_input")
                )
                if (errorMsg != null) {
                    Text(errorMsg!!, style = MaterialTheme.typography.bodySmall, color = RiskRed)
                }
                Button(
                    onClick = { onSubmit(newPass, confirmPass) { errorMsg = it } },
                    shape = RoundedCornerShape(16.dp),
                    modifier = Modifier.fillMaxWidth().height(50.dp).testTag("force_save_password_button")
                ) {
                    Text(strings.updatePassword)
                }
                TextButton(
                    onClick = onSignOut,
                    modifier = Modifier.align(Alignment.CenterHorizontally)
                ) {
                    Text(strings.signOut)
                }
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun SettingsBottomSheet(
    prefs: UserPreferencesState,
    role: UserRole,
    onDismiss: () -> Unit,
    onSetDarkTheme: (Boolean) -> Unit,
    onSetLanguage: (AppLanguage) -> Unit,
    onSetSounds: (Boolean) -> Unit,
    onSetNotifPref: (String, Boolean) -> Unit,
    onSignOut: () -> Unit
) {
    val strings = LocalAppStrings.current
    ModalBottomSheet(onDismissRequest = onDismiss) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 20.dp)
                .padding(bottom = 32.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            Text(strings.settings, style = MaterialTheme.typography.headlineSmall)

            // Appearance
            SettingToggleRow(
                icon = Icons.Filled.DarkMode,
                title = strings.darkMode,
                subtitle = "Switch between sunlit light and cozy indigo dark mode",
                checked = prefs.darkTheme,
                onCheckedChange = onSetDarkTheme,
                tag = "settings_dark_mode_switch"
            )

            // Sounds
            SettingToggleRow(
                icon = Icons.Filled.VolumeUp,
                title = strings.softSounds,
                subtitle = "Soft tactile tap clicks & gentle success chimes",
                checked = prefs.soundsEnabled,
                onCheckedChange = onSetSounds,
                tag = "settings_sounds_switch"
            )

            // Language Switcher
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(horizontalArrangement = Arrangement.spacedBy(10.dp), verticalAlignment = Alignment.CenterVertically) {
                    Icon(Icons.Filled.Translate, contentDescription = null, tint = SkyBluePrimary)
                    Text(strings.language, style = MaterialTheme.typography.titleSmall)
                }
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    AppLanguage.entries.forEach { lang ->
                        FilterChip(
                            selected = prefs.language == lang,
                            onClick = { onSetLanguage(lang) },
                            label = { Text(lang.nativeLabel) }
                        )
                    }
                }
            }

            // Notification Preferences (specifically highlighted for Parents)
            if (role == UserRole.PARENT) {
                HorizontalDivider()
                Text("Notification Preferences", style = MaterialTheme.typography.titleMedium)
                SettingToggleRow(Icons.Filled.EventBusy, "Absence Alerts", "Instant alert when child is absent", prefs.notifAbsence, { onSetNotifPref("absence", it) }, "pref_absence")
                SettingToggleRow(Icons.Filled.Gavel, "Discipline Notes", "Immediate alert on behaviour entries", prefs.notifDiscipline, { onSetNotifPref("discipline", it) }, "pref_discipline")
                SettingToggleRow(Icons.Filled.MenuBook, "New Homework", "Alert when teachers post assignments", prefs.notifHomework, { onSetNotifPref("homework", it) }, "pref_homework")
                SettingToggleRow(Icons.Filled.TrendingDown, "Low Marks Updates", "Alert when scores dip below 50%", prefs.notifLowMarks, { onSetNotifPref("low_marks", it) }, "pref_marks")
                SettingToggleRow(Icons.Filled.AccountBalanceWallet, "Fee Due Reminders", "Upcoming & overdue invoice alerts", prefs.notifFeeDue, { onSetNotifPref("fee_due", it) }, "pref_fee")
            }

            HorizontalDivider()
            OutlinedButton(
                onClick = {
                    onDismiss()
                    onSignOut()
                },
                colors = ButtonDefaults.outlinedButtonColors(contentColor = CoralAccent),
                shape = RoundedCornerShape(14.dp),
                modifier = Modifier.fillMaxWidth()
            ) {
                Text(strings.signOut)
            }
        }
    }
}

@Composable
private fun SettingToggleRow(
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    title: String,
    subtitle: String,
    checked: Boolean,
    onCheckedChange: (Boolean) -> Unit,
    tag: String
) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
    ) {
        Row(
            modifier = Modifier.weight(1f),
            horizontalArrangement = Arrangement.spacedBy(12.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Icon(icon, contentDescription = null, tint = MaterialTheme.colorScheme.primary)
            Column {
                Text(title, style = MaterialTheme.typography.titleSmall)
                Text(subtitle, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
            }
        }
        Switch(
            checked = checked,
            onCheckedChange = onCheckedChange,
            modifier = Modifier.testTag(tag)
        )
    }
}
