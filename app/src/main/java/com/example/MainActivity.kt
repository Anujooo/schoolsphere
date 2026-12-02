package com.example

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.foundation.layout.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.input.pointer.PointerEventPass
import androidx.compose.ui.input.pointer.changedToDownIgnoreConsumed
import androidx.compose.ui.input.pointer.changedToUpIgnoreConsumed
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import com.example.data.ai.EarlySupportAiService
import com.example.data.ai.configureAppCheck
import com.example.data.local.AppPreferences
import com.example.data.local.SchoolSphereDatabase
import com.example.data.local.SoftSoundPlayer
import com.example.data.model.UserRole
import com.example.data.repository.SchoolSphereRepository
import com.example.ui.admin.AdminDashboard
import com.example.ui.auth.DemoLoginsScreen
import com.example.ui.auth.ForcePasswordChangeScreen
import com.example.ui.auth.LoginScreen
import com.example.ui.auth.SettingsBottomSheet
import com.example.ui.components.LocalSoundControl
import com.example.ui.components.SoundControlState
import com.example.ui.i18n.LocalAppStrings
import com.example.ui.i18n.stringsFor
import com.example.ui.parent.ParentDashboard
import com.example.ui.principal.PrincipalDashboard
import com.example.ui.teacher.TeacherDashboard
import com.example.ui.theme.SchoolSphereTheme
import com.example.viewmodel.SchoolSphereViewModel
import com.example.viewmodel.SessionState

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)

        // STEP 1 (MANDATORY): Configure Firebase App Check with launch intent before UI/ViewModels
        configureAppCheck(this, intent)

        // STEP 2: Enable Edge-to-Edge display
        enableEdgeToEdge()

        val db = SchoolSphereDatabase.getInstance(applicationContext)
        val repository = SchoolSphereRepository(
            dao = db.dao(),
            aiService = EarlySupportAiService()
        )
        val preferences = AppPreferences(applicationContext)

        setContent {
            val viewModel: SchoolSphereViewModel = viewModel(
                factory = SchoolSphereViewModel.provideFactory(repository, preferences)
            )
            SchoolSphereRoot(viewModel = viewModel)
        }
    }
}

@Composable
private fun SchoolSphereRoot(viewModel: SchoolSphereViewModel) {
    val prefs by viewModel.prefsState.collectAsStateWithLifecycle()
    val session by viewModel.sessionState.collectAsStateWithLifecycle()
    val loginForm by viewModel.loginForm.collectAsStateWithLifecycle()
    val snackbarHostState = remember { SnackbarHostState() }

    var showDemoPage by remember { mutableStateOf(false) }
    var showSettingsSheet by remember { mutableStateOf(false) }

    LaunchedEffect(Unit) {
        viewModel.snackbarMessage.collect { msg ->
            snackbarHostState.showSnackbar(msg, duration = SnackbarDuration.Short)
        }
    }

    val localizedStrings = remember(prefs.language) { stringsFor(prefs.language) }
    val soundControl = remember(prefs.soundsEnabled) {
        SoundControlState(
            enabled = prefs.soundsEnabled,
            onToggle = { viewModel.setSoundsEnabled(!prefs.soundsEnabled) }
        )
    }

    SchoolSphereTheme(darkTheme = prefs.darkTheme) {
        CompositionLocalProvider(
            LocalAppStrings provides localizedStrings,
            LocalSoundControl provides soundControl
        ) {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .pointerInput(prefs.soundsEnabled) {
                        if (!prefs.soundsEnabled) return@pointerInput
                        awaitPointerEventScope {
                            var downPos: androidx.compose.ui.geometry.Offset? = null
                            while (true) {
                                val event = awaitPointerEvent(PointerEventPass.Initial)
                                val first = event.changes.firstOrNull() ?: continue
                                if (first.changedToDownIgnoreConsumed()) {
                                    downPos = first.position
                                } else if (first.changedToUpIgnoreConsumed()) {
                                    val start = downPos
                                    downPos = null
                                    if (start != null && (first.position - start).getDistance() < 28f) {
                                        SoftSoundPlayer.playClick(true)
                                    }
                                }
                            }
                        }
                    }
            ) {
                when (val s = session) {
                    SessionState.Loading -> {
                        Surface(modifier = Modifier.fillMaxSize(), color = MaterialTheme.colorScheme.background) {
                            Column(
                                modifier = Modifier.fillMaxSize(),
                                horizontalAlignment = Alignment.CenterHorizontally,
                                verticalArrangement = Arrangement.Center
                            ) {
                                CircularProgressIndicator()
                                Spacer(Modifier.height(14.dp))
                                Text("Preparing SchoolSphere workspace...", style = MaterialTheme.typography.titleMedium)
                            }
                        }
                    }

                    SessionState.LoggedOut -> {
                        if (showDemoPage) {
                            DemoLoginsScreen(
                                onBack = { showDemoPage = false },
                                onSelectDemo = { item ->
                                    viewModel.applyDemoCredentials(
                                        role = item.role,
                                        schoolCode = item.schoolCode,
                                        loginId = item.loginId,
                                        password = item.password,
                                        mobile = item.mobileOtp
                                    )
                                    showDemoPage = false
                                }
                            )
                        } else {
                            LoginScreen(
                                formState = loginForm,
                                darkTheme = prefs.darkTheme,
                                language = prefs.language,
                                onToggleTheme = { viewModel.setDarkTheme(!prefs.darkTheme) },
                                onToggleLanguage = { viewModel.toggleLanguage() },
                                onSelectRole = { viewModel.selectLoginRole(it) },
                                onSchoolCodeChange = { viewModel.updateSchoolCode(it) },
                                onUserIdChange = { viewModel.updateUserId(it) },
                                onPasswordChange = { viewModel.updatePassword(it) },
                                onToggleParentOtp = { viewModel.toggleParentOtpMode(it) },
                                onMobileChange = { viewModel.updateMobileNumber(it) },
                                onOtpChange = { viewModel.updateOtpCode(it) },
                                onSendOtp = { viewModel.sendMockOtp() },
                                onSubmitLogin = { viewModel.submitLogin() },
                                onForgotPasswordSubmit = { code, uid, role ->
                                    viewModel.requestPasswordReset(code, uid, role)
                                },
                                onOpenDemoPage = { showDemoPage = true }
                            )
                        }
                    }

                    is SessionState.MustChangePassword -> {
                        ForcePasswordChangeScreen(
                            school = s.school,
                            user = s.user,
                            onSubmit = { newPass, confirmPass, onErr ->
                                viewModel.completeFirstLoginPasswordChange(newPass, confirmPass, onErr)
                            },
                            onSignOut = { viewModel.signOut() }
                        )
                    }

                    is SessionState.Authenticated -> {
                        // Strict role isolation — each role can ONLY enter its own portal!
                        key(s.school.schoolId, s.user.id, s.role) {
                            when (s.role) {
                                UserRole.TEACHER -> TeacherDashboard(
                                    school = s.school,
                                    user = s.user,
                                    viewModel = viewModel,
                                    language = prefs.language,
                                    onToggleLanguage = { viewModel.toggleLanguage() },
                                    onOpenSettings = { showSettingsSheet = true },
                                    onSignOut = { viewModel.signOut() }
                                )
                                UserRole.PARENT -> ParentDashboard(
                                    school = s.school,
                                    user = s.user,
                                    viewModel = viewModel,
                                    language = prefs.language,
                                    onToggleLanguage = { viewModel.toggleLanguage() },
                                    onOpenSettings = { showSettingsSheet = true },
                                    onSignOut = { viewModel.signOut() }
                                )
                                UserRole.ADMIN -> AdminDashboard(
                                    school = s.school,
                                    user = s.user,
                                    viewModel = viewModel,
                                    language = prefs.language,
                                    onToggleLanguage = { viewModel.toggleLanguage() },
                                    onOpenSettings = { showSettingsSheet = true },
                                    onSignOut = { viewModel.signOut() }
                                )
                                UserRole.PRINCIPAL -> PrincipalDashboard(
                                    school = s.school,
                                    user = s.user,
                                    viewModel = viewModel,
                                    language = prefs.language,
                                    onToggleLanguage = { viewModel.toggleLanguage() },
                                    onOpenSettings = { showSettingsSheet = true },
                                    onSignOut = { viewModel.signOut() }
                                )
                            }
                        }

                        if (showSettingsSheet) {
                            SettingsBottomSheet(
                                prefs = prefs,
                                role = s.role,
                                onDismiss = { showSettingsSheet = false },
                                onSetDarkTheme = { viewModel.setDarkTheme(it) },
                                onSetLanguage = { viewModel.setLanguage(it) },
                                onSetSounds = { viewModel.setSoundsEnabled(it) },
                                onSetNotifPref = { k, v -> viewModel.setNotifPreference(k, v) },
                                onSignOut = { viewModel.signOut() }
                            )
                        }
                    }
                }

                SnackbarHost(
                    hostState = snackbarHostState,
                    modifier = Modifier
                        .align(Alignment.BottomCenter)
                        .navigationBarsPadding()
                        .padding(bottom = 80.dp)
                )
            }
        }
    }
}
