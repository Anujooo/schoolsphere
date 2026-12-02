package com.example.ui.auth

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.VolumeOff
import androidx.compose.material.icons.automirrored.filled.VolumeUp
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.scale
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.text.input.VisualTransformation
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.data.model.AppLanguage
import com.example.data.model.UserRole
import com.example.ui.components.LocalSoundControl
import com.example.ui.components.roleIcon
import com.example.ui.i18n.LocalAppStrings
import com.example.ui.theme.*
import com.example.viewmodel.LoginFormState

@Composable
fun LoginScreen(
    formState: LoginFormState,
    darkTheme: Boolean,
    language: AppLanguage,
    onToggleTheme: () -> Unit,
    onToggleLanguage: () -> Unit,
    onSelectRole: (UserRole) -> Unit,
    onSchoolCodeChange: (String) -> Unit,
    onUserIdChange: (String) -> Unit,
    onPasswordChange: (String) -> Unit,
    onToggleParentOtp: (Boolean) -> Unit,
    onMobileChange: (String) -> Unit,
    onOtpChange: (String) -> Unit,
    onSendOtp: () -> Unit,
    onSubmitLogin: () -> Unit,
    onForgotPasswordSubmit: (String, String, UserRole) -> Unit,
    onOpenDemoPage: () -> Unit
) {
    var showForgotDialog by remember { mutableStateOf(false) }

    BoxWithConstraints(
        modifier = Modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background)
            .windowInsetsPadding(WindowInsets.safeDrawing)
    ) {
        val isWide = maxWidth >= 740.dp
        if (isWide) {
            // Split Layout: Left = Illustrated School Scene + Tagline, Right = Login Card
            Row(modifier = Modifier.fillMaxSize()) {
                SchoolIllustrationPane(
                    modifier = Modifier
                        .weight(1.05f)
                        .fillMaxHeight()
                        .padding(16.dp),
                    compact = false
                )
                Box(
                    modifier = Modifier
                        .weight(1f)
                        .fillMaxHeight()
                        .verticalScroll(rememberScrollState())
                        .padding(20.dp),
                    contentAlignment = Alignment.Center
                ) {
                    LoginCardContent(
                        formState = formState,
                        darkTheme = darkTheme,
                        language = language,
                        onToggleTheme = onToggleTheme,
                        onToggleLanguage = onToggleLanguage,
                        onSelectRole = onSelectRole,
                        onSchoolCodeChange = onSchoolCodeChange,
                        onUserIdChange = onUserIdChange,
                        onPasswordChange = onPasswordChange,
                        onToggleParentOtp = onToggleParentOtp,
                        onMobileChange = onMobileChange,
                        onOtpChange = onOtpChange,
                        onSendOtp = onSendOtp,
                        onSubmitLogin = onSubmitLogin,
                        onOpenForgot = { showForgotDialog = true },
                        onOpenDemoPage = onOpenDemoPage,
                        modifier = Modifier.widthIn(max = 460.dp)
                    )
                }
            }
        } else {
            // Mobile-first stacked layout: Vivid Illustrated Hero on top + Rounded Login Card below
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .verticalScroll(rememberScrollState())
                    .padding(horizontal = 16.dp, vertical = 12.dp),
                verticalArrangement = Arrangement.spacedBy(16.dp)
            ) {
                SchoolIllustrationPane(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(210.dp),
                    compact = true
                )
                LoginCardContent(
                    formState = formState,
                    darkTheme = darkTheme,
                    language = language,
                    onToggleTheme = onToggleTheme,
                    onToggleLanguage = onToggleLanguage,
                    onSelectRole = onSelectRole,
                    onSchoolCodeChange = onSchoolCodeChange,
                    onUserIdChange = onUserIdChange,
                    onPasswordChange = onPasswordChange,
                    onToggleParentOtp = onToggleParentOtp,
                    onMobileChange = onMobileChange,
                    onOtpChange = onOtpChange,
                    onSendOtp = onSendOtp,
                    onSubmitLogin = onSubmitLogin,
                    onOpenForgot = { showForgotDialog = true },
                    onOpenDemoPage = onOpenDemoPage
                )
                Spacer(Modifier.height(16.dp))
            }
        }
    }

    if (showForgotDialog) {
        ForgotPasswordDialog(
            initialSchoolCode = formState.schoolCode,
            initialUserId = formState.userId,
            role = formState.selectedRole,
            onDismiss = { showForgotDialog = false },
            onSubmit = { code, uid ->
                showForgotDialog = false
                onForgotPasswordSubmit(code, uid, formState.selectedRole)
            }
        )
    }
}

@Composable
private fun SchoolIllustrationPane(
    modifier: Modifier,
    compact: Boolean
) {
    val strings = LocalAppStrings.current
    Box(
        modifier = modifier
            .clip(RoundedCornerShape(28.dp))
            .background(
                Brush.linearGradient(
                    colors = listOf(Color(0xFF0284C7), Color(0xFF1E3A8A))
                )
            )
    ) {
        Image(
            painter = painterResource(id = R.drawable.img_login_school_scene_1796188297181),
            contentDescription = "Illustrated cheerful school building with sun, books, and pencils",
            contentScale = ContentScale.Crop,
            modifier = Modifier.fillMaxSize()
        )
        // Soft bottom scrim for crisp readable tagline
        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(
                    Brush.verticalGradient(
                        colors = listOf(
                            Color(0x221E2952),
                            Color(0x111E2952),
                            Color(0xD9141B38)
                        )
                    )
                )
        )
        Column(
            modifier = Modifier
                .align(Alignment.BottomStart)
                .padding(if (compact) 16.dp else 28.dp),
            verticalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            Surface(
                color = SunshineYellow,
                shape = RoundedCornerShape(999.dp)
            ) {
                Text(
                    text = strings.staffParentsOnly,
                    style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold),
                    color = DeepIndigoText,
                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 4.dp)
                )
            }
            Text(
                text = strings.appName,
                style = if (compact) MaterialTheme.typography.headlineMedium else MaterialTheme.typography.displayLarge,
                color = Color.White
            )
            Text(
                text = strings.tagline,
                style = MaterialTheme.typography.bodyMedium,
                color = Color.White.copy(alpha = 0.92f)
            )
        }
    }
}

@Composable
private fun LoginCardContent(
    formState: LoginFormState,
    darkTheme: Boolean,
    language: AppLanguage,
    onToggleTheme: () -> Unit,
    onToggleLanguage: () -> Unit,
    onSelectRole: (UserRole) -> Unit,
    onSchoolCodeChange: (String) -> Unit,
    onUserIdChange: (String) -> Unit,
    onPasswordChange: (String) -> Unit,
    onToggleParentOtp: (Boolean) -> Unit,
    onMobileChange: (String) -> Unit,
    onOtpChange: (String) -> Unit,
    onSendOtp: () -> Unit,
    onSubmitLogin: () -> Unit,
    onOpenForgot: () -> Unit,
    onOpenDemoPage: () -> Unit,
    modifier: Modifier = Modifier
) {
    val strings = LocalAppStrings.current
    val soundControl = LocalSoundControl.current
    val accent = formState.selectedRole.accentColor()
    var passwordVisible by remember { mutableStateOf(false) }

    Card(
        modifier = modifier.fillMaxWidth(),
        shape = RoundedCornerShape(28.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
        elevation = CardDefaults.cardElevation(defaultElevation = 3.dp)
    ) {
        Column(
            modifier = Modifier.padding(20.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            // Top bar inside card: Portal Title + Sound + EN/HI + Theme Toggle
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = strings.signIn,
                        style = MaterialTheme.typography.headlineSmall.copy(fontWeight = FontWeight.Bold)
                    )
                    Text(
                        text = "Select your role to continue",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(2.dp)) {
                    IconButton(
                        onClick = soundControl.onToggle,
                        modifier = Modifier.testTag("login_sound_button")
                    ) {
                        Icon(
                            imageVector = if (soundControl.enabled) Icons.AutoMirrored.Filled.VolumeUp else Icons.AutoMirrored.Filled.VolumeOff,
                            contentDescription = strings.softSounds,
                            tint = if (soundControl.enabled) accent else MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                    FilledTonalButton(
                        onClick = onToggleLanguage,
                        contentPadding = PaddingValues(horizontal = 10.dp, vertical = 4.dp),
                        modifier = Modifier.testTag("login_language_button")
                    ) {
                        Text(if (language == AppLanguage.EN) "हिन्दी" else "EN")
                    }
                    IconButton(
                        onClick = onToggleTheme,
                        modifier = Modifier.testTag("login_theme_button")
                    ) {
                        Icon(
                            imageVector = if (darkTheme) Icons.Filled.LightMode else Icons.Filled.DarkMode,
                            contentDescription = strings.darkMode
                        )
                    }
                }
            }

            // 4 Role Tabs with spring micro-animation, unique icons, and accent colors
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                UserRole.entries.forEach { role ->
                    val selected = formState.selectedRole == role
                    val rAccent = role.accentColor()
                    val tabScale by animateFloatAsState(
                        targetValue = if (selected) 1.03f else 0.98f,
                        animationSpec = spring(dampingRatio = 0.65f, stiffness = 450f),
                        label = "role_tab_scale"
                    )
                    Column(
                        modifier = Modifier
                            .weight(1f)
                            .scale(tabScale)
                            .clip(RoundedCornerShape(16.dp))
                            .background(
                                if (selected) rAccent.copy(alpha = 0.16f)
                                else MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.55f)
                            )
                            .border(
                                width = if (selected) 2.dp else 1.dp,
                                color = if (selected) rAccent else MaterialTheme.colorScheme.outlineVariant,
                                shape = RoundedCornerShape(16.dp)
                            )
                            .clickable { onSelectRole(role) }
                            .padding(vertical = 10.dp, horizontal = 4.dp)
                            .testTag("role_tab_${role.dbValue}"),
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        Box(
                            modifier = Modifier
                                .size(30.dp)
                                .clip(CircleShape)
                                .background(if (selected) rAccent else rAccent.copy(alpha = 0.14f)),
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(
                                imageVector = roleIcon(role),
                                contentDescription = strings.roleLabel(role),
                                tint = if (selected) Color.White else rAccent,
                                modifier = Modifier.size(17.dp)
                            )
                        }
                        Text(
                            text = strings.roleLabel(role),
                            style = MaterialTheme.typography.labelMedium.copy(
                                fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium
                            ),
                            color = if (selected) rAccent else MaterialTheme.colorScheme.onSurface,
                            maxLines = 1
                        )
                    }
                }
            }

            // Parent OTP switcher
            AnimatedVisibility(visible = formState.selectedRole == UserRole.PARENT) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(14.dp))
                        .background(MaterialTheme.colorScheme.surfaceVariant)
                        .padding(4.dp),
                    horizontalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    listOf(false to strings.loginWithPassword, true to strings.loginWithOtp).forEach { (isOtp, label) ->
                        val active = formState.useParentOtp == isOtp
                        Box(
                            modifier = Modifier
                                .weight(1f)
                                .clip(RoundedCornerShape(10.dp))
                                .background(if (active) MaterialTheme.colorScheme.surface else Color.Transparent)
                                .clickable { onToggleParentOtp(isOtp) }
                                .padding(vertical = 8.dp)
                                .testTag(if (isOtp) "parent_otp_mode_tab" else "parent_password_mode_tab"),
                            contentAlignment = Alignment.Center
                        ) {
                            Text(
                                text = label,
                                style = MaterialTheme.typography.labelLarge,
                                color = if (active) accent else MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }
                }
            }

            // School Code
            OutlinedTextField(
                value = formState.schoolCode,
                onValueChange = onSchoolCodeChange,
                label = { Text(strings.schoolCode) },
                placeholder = { Text("e.g. SUN-2026") },
                leadingIcon = { Icon(Icons.Filled.Apartment, contentDescription = null, tint = accent) },
                singleLine = true,
                shape = RoundedCornerShape(16.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("school_code_input")
            )

            if (formState.selectedRole == UserRole.PARENT && formState.useParentOtp) {
                // Mobile + Mocked OTP
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    OutlinedTextField(
                        value = formState.mobileNumber,
                        onValueChange = onMobileChange,
                        label = { Text(strings.mobileNumber) },
                        placeholder = { Text("9876543210") },
                        leadingIcon = { Icon(Icons.Filled.PhoneAndroid, contentDescription = null, tint = accent) },
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Phone),
                        singleLine = true,
                        shape = RoundedCornerShape(16.dp),
                        modifier = Modifier
                            .weight(1f)
                            .testTag("parent_mobile_input")
                    )
                    FilledTonalButton(
                        onClick = onSendOtp,
                        shape = RoundedCornerShape(14.dp),
                        modifier = Modifier
                            .height(54.dp)
                            .testTag("send_otp_button")
                    ) {
                        Text(strings.sendOtp)
                    }
                }
                OutlinedTextField(
                    value = formState.otpCode,
                    onValueChange = onOtpChange,
                    label = { Text(strings.otpCode) },
                    placeholder = { Text("123456") },
                    leadingIcon = { Icon(Icons.Filled.Pin, contentDescription = null, tint = accent) },
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                    singleLine = true,
                    shape = RoundedCornerShape(16.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("parent_otp_input")
                )
            } else {
                // User ID + Password
                OutlinedTextField(
                    value = formState.userId,
                    onValueChange = onUserIdChange,
                    label = { Text(strings.userId) },
                    placeholder = {
                        Text(
                            when (formState.selectedRole) {
                                UserRole.TEACHER -> "e.g. TCH01"
                                UserRole.PARENT -> "e.g. PAR01"
                                UserRole.ADMIN -> "e.g. ADMIN01"
                                UserRole.PRINCIPAL -> "e.g. PRIN01"
                            }
                        )
                    },
                    leadingIcon = { Icon(Icons.Filled.Badge, contentDescription = null, tint = accent) },
                    singleLine = true,
                    shape = RoundedCornerShape(16.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("user_id_input")
                )
                OutlinedTextField(
                    value = formState.password,
                    onValueChange = onPasswordChange,
                    label = { Text(strings.password) },
                    leadingIcon = { Icon(Icons.Filled.Lock, contentDescription = null, tint = accent) },
                    trailingIcon = {
                        IconButton(
                            onClick = { passwordVisible = !passwordVisible },
                            modifier = Modifier.testTag("toggle_password_visibility")
                        ) {
                            Icon(
                                imageVector = if (passwordVisible) Icons.Filled.VisibilityOff else Icons.Filled.Visibility,
                                contentDescription = "Toggle password visibility"
                            )
                        }
                    },
                    visualTransformation = if (passwordVisible) VisualTransformation.None else PasswordVisualTransformation(),
                    singleLine = true,
                    shape = RoundedCornerShape(16.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("password_input")
                )
            }

            // Error / Info states
            AnimatedVisibility(visible = !formState.errorMessage.isNullOrBlank()) {
                Surface(
                    color = RiskRedBg,
                    shape = RoundedCornerShape(14.dp),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Row(
                        modifier = Modifier.padding(12.dp),
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Icon(Icons.Filled.ErrorOutline, contentDescription = null, tint = RiskRed, modifier = Modifier.size(18.dp))
                        Text(
                            text = formState.errorMessage.orEmpty(),
                            style = MaterialTheme.typography.bodySmall,
                            color = RiskRed
                        )
                    }
                }
            }
            AnimatedVisibility(visible = !formState.infoMessage.isNullOrBlank()) {
                Surface(
                    color = RiskGreenBg,
                    shape = RoundedCornerShape(14.dp),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Row(
                        modifier = Modifier.padding(12.dp),
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Icon(Icons.Filled.CheckCircleOutline, contentDescription = null, tint = RiskGreen, modifier = Modifier.size(18.dp))
                        Text(
                            text = formState.infoMessage.orEmpty(),
                            style = MaterialTheme.typography.bodySmall,
                            color = RiskGreen
                        )
                    }
                }
            }

            // Sign In CTA
            Button(
                onClick = onSubmitLogin,
                enabled = !formState.isLoading,
                colors = ButtonDefaults.buttonColors(containerColor = accent),
                shape = RoundedCornerShape(16.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .height(52.dp)
                    .testTag("login_submit_button")
            ) {
                if (formState.isLoading) {
                    CircularProgressIndicator(
                        color = Color.White,
                        strokeWidth = 2.5.dp,
                        modifier = Modifier.size(22.dp)
                    )
                } else {
                    Text(
                        text = "${strings.signIn} · ${strings.roleLabel(formState.selectedRole)}",
                        style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Bold),
                        color = Color.White
                    )
                }
            }

            // Forgot Password & Demo Logins row
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                TextButton(
                    onClick = onOpenForgot,
                    modifier = Modifier.testTag("forgot_password_button")
                ) {
                    Text(strings.forgotPassword)
                }
                FilledTonalButton(
                    onClick = onOpenDemoPage,
                    shape = RoundedCornerShape(14.dp),
                    modifier = Modifier.testTag("open_demo_logins_button")
                ) {
                    Icon(Icons.Filled.Key, contentDescription = null, modifier = Modifier.size(16.dp))
                    Spacer(Modifier.width(6.dp))
                    Text(strings.demoLogins)
                }
            }
        }
    }
}

@Composable
private fun ForgotPasswordDialog(
    initialSchoolCode: String,
    initialUserId: String,
    role: UserRole,
    onDismiss: () -> Unit,
    onSubmit: (String, String) -> Unit
) {
    var code by remember { mutableStateOf(initialSchoolCode) }
    var uid by remember { mutableStateOf(initialUserId) }
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Reset Password") },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Text(
                    "Enter your School Code and User ID to receive a reset link at your registered email.",
                    style = MaterialTheme.typography.bodySmall
                )
                OutlinedTextField(
                    value = code,
                    onValueChange = { code = it },
                    label = { Text("School Code") },
                    singleLine = true
                )
                OutlinedTextField(
                    value = uid,
                    onValueChange = { uid = it },
                    label = { Text("User ID (${role.dbValue})") },
                    singleLine = true
                )
            }
        },
        confirmButton = {
            Button(onClick = { onSubmit(code, uid) }) { Text("Send Reset Link") }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text("Cancel") }
        }
    )
}
