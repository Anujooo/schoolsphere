package com.example.viewmodel

import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import com.example.data.ai.AiSummaryResult
import com.example.data.local.*
import com.example.data.model.AppLanguage
import com.example.data.model.DisciplineSeverity
import com.example.data.model.UserRole
import com.example.data.repository.AuthResult
import com.example.data.repository.CsvImportReport
import com.example.data.repository.SchoolSphereRepository
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.*
import kotlinx.coroutines.launch

sealed interface SessionState {
    data object Loading : SessionState
    data object LoggedOut : SessionState
    data class MustChangePassword(val school: SchoolEntity, val user: UserEntity, val role: UserRole) : SessionState
    data class Authenticated(val school: SchoolEntity, val user: UserEntity, val role: UserRole) : SessionState
}

data class LoginFormState(
    val selectedRole: UserRole = UserRole.TEACHER,
    val schoolCode: String = DatabaseSeeder.DEMO_SCHOOL_CODE,
    val userId: String = "",
    val password: String = "",
    val useParentOtp: Boolean = false,
    val mobileNumber: String = "",
    val otpCode: String = "",
    val otpSent: Boolean = false,
    val isLoading: Boolean = false,
    val errorMessage: String? = null,
    val infoMessage: String? = null
)

data class AiCardState(
    val loadingStudentIds: Set<String> = emptySet(),
    val errorByStudentId: Map<String, String> = emptyMap()
)

class SchoolSphereViewModel(
    val repository: SchoolSphereRepository,
    private val preferences: AppPreferences
) : ViewModel() {

    val prefsState: StateFlow<UserPreferencesState> = preferences.preferencesFlow
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), UserPreferencesState())

    private val _sessionState = MutableStateFlow<SessionState>(SessionState.Loading)
    val sessionState: StateFlow<SessionState> = _sessionState.asStateFlow()

    private val _loginForm = MutableStateFlow(LoginFormState())
    val loginForm: StateFlow<LoginFormState> = _loginForm.asStateFlow()

    private val _snackbarMessage = MutableSharedFlow<String>(extraBufferCapacity = 8)
    val snackbarMessage: SharedFlow<String> = _snackbarMessage.asSharedFlow()

    private val _aiCardState = MutableStateFlow(AiCardState())
    val aiCardState: StateFlow<AiCardState> = _aiCardState.asStateFlow()

    private val _lastCsvReport = MutableStateFlow<CsvImportReport?>(null)
    val lastCsvReport: StateFlow<CsvImportReport?> = _lastCsvReport.asStateFlow()

    private val _isRecomputingRisk = MutableStateFlow(false)
    val isRecomputingRisk: StateFlow<Boolean> = _isRecomputingRisk.asStateFlow()

    init {
        viewModelScope.launch {
            repository.ensureSeeded()
            // Restore persisted session if valid
            val saved = preferences.preferencesFlow.first()
            if (!saved.sessionSchoolId.isNullOrBlank() && !saved.sessionUserId.isNullOrBlank()) {
                val school = repository.getSchoolById(saved.sessionSchoolId)
                val user = repository.getUserById(saved.sessionSchoolId, saved.sessionUserId)
                if (school != null && user != null && user.isActive) {
                    val role = UserRole.fromDb(user.role)
                    _sessionState.value = if (user.mustChangePassword) {
                        SessionState.MustChangePassword(school, user, role)
                    } else {
                        SessionState.Authenticated(school, user, role)
                    }
                    return@launch
                }
            }
            _sessionState.value = SessionState.LoggedOut
        }
    }

    // --- Preferences & Feedback ---

    fun setDarkTheme(enabled: Boolean) = viewModelScope.launch {
        preferences.setDarkTheme(enabled)
        SoftSoundPlayer.playClick(prefsState.value.soundsEnabled)
    }

    fun toggleLanguage() = viewModelScope.launch {
        val next = if (prefsState.value.language == AppLanguage.EN) AppLanguage.HI else AppLanguage.EN
        preferences.setLanguage(next)
        SoftSoundPlayer.playClick(prefsState.value.soundsEnabled)
    }

    fun setLanguage(lang: AppLanguage) = viewModelScope.launch {
        preferences.setLanguage(lang)
    }

    fun setSoundsEnabled(enabled: Boolean) = viewModelScope.launch {
        preferences.setSoundsEnabled(enabled)
        if (enabled) SoftSoundPlayer.playSuccess(true)
    }

    fun setNotifPreference(key: String, enabled: Boolean) = viewModelScope.launch {
        preferences.setNotifPreference(key, enabled)
    }

    fun emitMessage(message: String) {
        _snackbarMessage.tryEmit(message)
    }

    // --- Login Form Actions ---

    fun selectLoginRole(role: UserRole) {
        SoftSoundPlayer.playClick(prefsState.value.soundsEnabled)
        _loginForm.update {
            it.copy(
                selectedRole = role,
                useParentOtp = if (role != UserRole.PARENT) false else it.useParentOtp,
                errorMessage = null,
                infoMessage = null
            )
        }
    }

    fun updateSchoolCode(value: String) = _loginForm.update { it.copy(schoolCode = value, errorMessage = null) }
    fun updateUserId(value: String) = _loginForm.update { it.copy(userId = value, errorMessage = null) }
    fun updatePassword(value: String) = _loginForm.update { it.copy(password = value, errorMessage = null) }
    fun updateMobileNumber(value: String) = _loginForm.update { it.copy(mobileNumber = value, errorMessage = null) }
    fun updateOtpCode(value: String) = _loginForm.update { it.copy(otpCode = value, errorMessage = null) }
    fun toggleParentOtpMode(useOtp: Boolean) = _loginForm.update { it.copy(useParentOtp = useOtp, errorMessage = null, infoMessage = null) }

    fun sendMockOtp() {
        val mobile = _loginForm.value.mobileNumber.trim()
        if (mobile.length < 10) {
            _loginForm.update { it.copy(errorMessage = "Please enter a valid 10-digit parent mobile number.") }
            return
        }
        SoftSoundPlayer.playSuccess(prefsState.value.soundsEnabled)
        _loginForm.update {
            it.copy(
                otpSent = true,
                otpCode = "123456",
                errorMessage = null,
                infoMessage = "Demo OTP sent to $mobile: use 123456"
            )
        }
    }

    fun applyDemoCredentials(
        role: UserRole,
        schoolCode: String,
        loginId: String,
        password: String,
        mobile: String? = null
    ) {
        SoftSoundPlayer.playClick(prefsState.value.soundsEnabled)
        _loginForm.value = LoginFormState(
            selectedRole = role,
            schoolCode = schoolCode,
            userId = loginId,
            password = password,
            useParentOtp = mobile != null,
            mobileNumber = mobile ?: "",
            otpCode = if (mobile != null) "123456" else "",
            otpSent = mobile != null,
            infoMessage = if (mobile != null) "Demo OTP pre-filled (123456). Tap Sign In!" else "Demo credentials filled. Tap Sign In!"
        )
    }

    fun submitLogin() {
        val form = _loginForm.value
        viewModelScope.launch {
            _loginForm.update { it.copy(isLoading = true, errorMessage = null, infoMessage = null) }
            val result = if (form.selectedRole == UserRole.PARENT && form.useParentOtp) {
                repository.loginParentWithOtp(form.schoolCode, form.mobileNumber, form.otpCode)
            } else {
                repository.loginWithCredentials(form.schoolCode, form.userId, form.password, form.selectedRole)
            }
            when (result) {
                is AuthResult.Success -> {
                    SoftSoundPlayer.playSuccess(prefsState.value.soundsEnabled)
                    val role = UserRole.fromDb(result.user.role)
                    preferences.saveSession(result.school.schoolId, result.user.id, role.dbValue)
                    _loginForm.update { it.copy(isLoading = false, password = "", otpCode = "") }
                    _sessionState.value = if (result.user.mustChangePassword) {
                        SessionState.MustChangePassword(result.school, result.user, role)
                    } else {
                        SessionState.Authenticated(result.school, result.user, role)
                    }
                }
                is AuthResult.Error -> {
                    _loginForm.update { it.copy(isLoading = false, errorMessage = result.message) }
                }
            }
        }
    }

    fun requestPasswordReset(schoolCode: String, loginId: String, role: UserRole) {
        viewModelScope.launch {
            val res = repository.requestPasswordReset(schoolCode, loginId, role)
            res.onSuccess { msg ->
                _loginForm.update { it.copy(infoMessage = msg, errorMessage = null) }
            }.onFailure { err ->
                _loginForm.update { it.copy(errorMessage = err.message ?: "Unable to process reset.") }
            }
        }
    }

    fun completeFirstLoginPasswordChange(newPassword: String, confirmPassword: String, onError: (String) -> Unit) {
        val current = _sessionState.value
        if (current !is SessionState.MustChangePassword) return
        if (newPassword.length < 8) {
            onError("Password must be at least 8 characters.")
            return
        }
        if (newPassword != confirmPassword) {
            onError("Passwords do not match.")
            return
        }
        viewModelScope.launch {
            repository.changePassword(current.school.schoolId, current.user.id, current.user.role, newPassword)
                .onSuccess {
                    SoftSoundPlayer.playSuccess(prefsState.value.soundsEnabled)
                    val updatedUser = current.user.copy(mustChangePassword = false)
                    _sessionState.value = SessionState.Authenticated(current.school, updatedUser, current.role)
                    emitMessage("Password updated securely. Welcome to ${current.school.name}!")
                }
                .onFailure { onError(it.message ?: "Failed to update password.") }
        }
    }

    fun signOut() {
        viewModelScope.launch {
            SoftSoundPlayer.playClick(prefsState.value.soundsEnabled)
            preferences.clearSession()
            _sessionState.value = SessionState.LoggedOut
            _loginForm.update { it.copy(password = "", otpCode = "", errorMessage = null, infoMessage = null) }
        }
    }

    // --- Role-Guarded Action Wrappers ---

    private fun currentAuth(): SessionState.Authenticated? = _sessionState.value as? SessionState.Authenticated

    fun toggleAttendance(student: StudentEntity, dateIso: String, isPresent: Boolean, remark: String = "") {
        val auth = currentAuth() ?: return
        if (auth.role != UserRole.TEACHER) return
        viewModelScope.launch {
            repository.toggleAttendance(auth.school.schoolId, student, dateIso, isPresent, auth.user, remark)
            SoftSoundPlayer.playClick(prefsState.value.soundsEnabled)
        }
    }

    fun saveStudentMark(
        student: StudentEntity,
        subjectId: String,
        subjectName: String,
        examName: String,
        score: Int,
        maxScore: Int,
        remark: String
    ) {
        val auth = currentAuth() ?: return
        if (auth.role != UserRole.TEACHER) return
        viewModelScope.launch {
            repository.recordMark(auth.school.schoolId, student, subjectId, subjectName, examName, score, maxScore, remark, auth.user)
            SoftSoundPlayer.playSuccess(prefsState.value.soundsEnabled)
            emitMessage("Marks saved for ${student.fullName} ($score/$maxScore)")
        }
    }

    fun saveDisciplineRecord(
        student: StudentEntity,
        category: String,
        severity: DisciplineSeverity,
        note: String,
        attachmentName: String
    ) {
        val auth = currentAuth() ?: return
        if (auth.role != UserRole.TEACHER && auth.role != UserRole.PRINCIPAL) return
        viewModelScope.launch {
            repository.addDisciplineRecord(auth.school.schoolId, student, category, severity, note, attachmentName, auth.user)
            SoftSoundPlayer.playSuccess(prefsState.value.soundsEnabled)
            val extra = if (severity == DisciplineSeverity.SERIOUS) " Parents & Principal notified." else " Linked parents notified."
            emitMessage("Discipline record saved.$extra")
        }
    }

    fun correctDisciplineRecord(recordId: Long, reason: String) {
        val auth = currentAuth() ?: return
        if (auth.role != UserRole.TEACHER && auth.role != UserRole.PRINCIPAL) return
        viewModelScope.launch {
            repository.correctDisciplineRecord(auth.school.schoolId, recordId, reason, auth.user)
            emitMessage("Correction recorded in immutable audit log.")
        }
    }

    fun createHomework(
        classId: String,
        sectionId: String,
        subjectId: String,
        subjectName: String,
        title: String,
        description: String,
        dueDateIso: String,
        attachmentName: String
    ) {
        val auth = currentAuth() ?: return
        if (auth.role != UserRole.TEACHER) return
        viewModelScope.launch {
            repository.createHomework(auth.school.schoolId, classId, sectionId, subjectId, subjectName, title, description, dueDateIso, attachmentName, auth.user)
            SoftSoundPlayer.playSuccess(prefsState.value.soundsEnabled)
            emitMessage("Homework published! Parents can see it right away.")
        }
    }

    fun addPositiveNote(student: StudentEntity, badgeTitle: String, message: String) {
        val auth = currentAuth() ?: return
        if (auth.role != UserRole.TEACHER) return
        viewModelScope.launch {
            repository.addPositiveNote(auth.school.schoolId, student, badgeTitle, message, auth.user)
            SoftSoundPlayer.playSuccess(prefsState.value.soundsEnabled)
            emitMessage("Positive praise note shared with ${student.fullName}'s parents!")
        }
    }

    // --- Early Support Insights (Teacher & Principal ONLY — strictly blocked for Parents!) ---

    fun runEarlySupportNightlyJob() {
        val auth = currentAuth() ?: return
        if (auth.role != UserRole.TEACHER && auth.role != UserRole.PRINCIPAL) return
        viewModelScope.launch {
            _isRecomputingRisk.value = true
            repository.recomputeRiskFlags(auth.school.schoolId, auth.user)
            _isRecomputingRisk.value = false
            SoftSoundPlayer.playSuccess(prefsState.value.soundsEnabled)
            emitMessage("Early Support Insights refreshed from latest attendance, marks & homework.")
        }
    }

    fun generateAiSupportSummary(student: StudentEntity, classLabel: String, flag: RiskFlagEntity) {
        val auth = currentAuth() ?: return
        if (auth.role != UserRole.TEACHER && auth.role != UserRole.PRINCIPAL) return
        viewModelScope.launch {
            _aiCardState.update {
                it.copy(
                    loadingStudentIds = it.loadingStudentIds + student.id,
                    errorByStudentId = it.errorByStudentId - student.id
                )
            }
            when (val res = repository.generateAiKindSummaryForStudent(auth.school.schoolId, student, classLabel, flag)) {
                is AiSummaryResult.Success -> {
                    SoftSoundPlayer.playSuccess(prefsState.value.soundsEnabled)
                    _aiCardState.update { it.copy(loadingStudentIds = it.loadingStudentIds - student.id) }
                }
                is AiSummaryResult.Error -> {
                    _aiCardState.update {
                        it.copy(
                            loadingStudentIds = it.loadingStudentIds - student.id,
                            errorByStudentId = it.errorByStudentId + (student.id to res.message)
                        )
                    }
                }
            }
        }
    }

    fun markRiskFlagReviewed(studentId: String) {
        val auth = currentAuth() ?: return
        if (auth.role != UserRole.TEACHER && auth.role != UserRole.PRINCIPAL) return
        viewModelScope.launch {
            repository.updateRiskFlagStatus(auth.school.schoolId, studentId, "reviewed", auth.user, null)
            SoftSoundPlayer.playSuccess(prefsState.value.soundsEnabled)
            emitMessage("Support insight marked as reviewed.")
        }
    }

    fun dismissRiskFlag(studentId: String, reason: String) {
        val auth = currentAuth() ?: return
        if (auth.role != UserRole.TEACHER && auth.role != UserRole.PRINCIPAL) return
        viewModelScope.launch {
            repository.updateRiskFlagStatus(auth.school.schoolId, studentId, "dismissed", auth.user, reason)
            emitMessage("Flag dismissed and logged in audit trail.")
        }
    }

    // --- Parent Actions ---

    fun markNotificationRead(id: Long) {
        val auth = currentAuth() ?: return
        viewModelScope.launch { repository.markNotificationRead(auth.school.schoolId, id) }
    }

    fun markAllNotificationsRead() {
        val auth = currentAuth() ?: return
        viewModelScope.launch { repository.markAllNotificationsRead(auth.school.schoolId, auth.user.id) }
    }

    fun submitLeaveApplication(student: StudentEntity, fromDate: String, toDate: String, reason: String) {
        val auth = currentAuth() ?: return
        if (auth.role != UserRole.PARENT) return
        viewModelScope.launch {
            repository.submitLeaveRequest(auth.school.schoolId, student, auth.user, fromDate, toDate, reason)
            SoftSoundPlayer.playSuccess(prefsState.value.soundsEnabled)
            emitMessage("Leave application submitted for Principal approval.")
        }
    }

    fun submitMeetingRequest(student: StudentEntity, teacherUserId: String, preferredDate: String, topic: String) {
        val auth = currentAuth() ?: return
        if (auth.role != UserRole.PARENT) return
        viewModelScope.launch {
            repository.submitMeetingRequest(auth.school.schoolId, student, auth.user, teacherUserId, preferredDate, topic)
            SoftSoundPlayer.playSuccess(prefsState.value.soundsEnabled)
            emitMessage("Meeting request sent to the class teacher!")
        }
    }

    // --- Admin Actions ---

    fun submitAdmission(
        applicantName: String,
        parentName: String,
        parentPhone: String,
        parentEmail: String,
        classId: String,
        sectionId: String,
        documentName: String
    ) {
        val auth = currentAuth() ?: return
        if (auth.role != UserRole.ADMIN) return
        viewModelScope.launch {
            repository.submitAdmission(auth.school.schoolId, applicantName, parentName, parentPhone, parentEmail, classId, sectionId, documentName, auth.user)
            SoftSoundPlayer.playSuccess(prefsState.value.soundsEnabled)
            emitMessage("Admission application added for $applicantName.")
        }
    }

    fun approveAdmission(application: AdmissionApplicationEntity) {
        val auth = currentAuth() ?: return
        if (auth.role != UserRole.ADMIN) return
        viewModelScope.launch {
            val student = repository.approveAdmission(auth.school.schoolId, application, auth.user)
            SoftSoundPlayer.playSuccess(prefsState.value.soundsEnabled)
            emitMessage("Approved! Generated ID ${student.studentCode} & linked parent account.")
        }
    }

    fun createStaffAccount(role: UserRole, loginId: String, fullName: String, phone: String, email: String, dept: String) {
        val auth = currentAuth() ?: return
        if (auth.role != UserRole.ADMIN) return
        viewModelScope.launch {
            repository.createStaffAccount(auth.school.schoolId, role, loginId, fullName, phone, email, dept, auth.user)
                .onSuccess {
                    SoftSoundPlayer.playSuccess(prefsState.value.soundsEnabled)
                    emitMessage("Created ${role.dbValue} account $loginId (first-login password: Welcome@123).")
                }
                .onFailure { emitMessage(it.message ?: "Unable to create account.") }
        }
    }

    fun assignTeacher(teacherUserId: String, classId: String, sectionId: String, subjectId: String) {
        val auth = currentAuth() ?: return
        if (auth.role != UserRole.ADMIN) return
        viewModelScope.launch {
            repository.assignTeacherToClass(auth.school.schoolId, teacherUserId, classId, sectionId, subjectId, auth.user)
            SoftSoundPlayer.playSuccess(prefsState.value.soundsEnabled)
            emitMessage("Teacher assignment updated.")
        }
    }

    fun runBulkCsvImport(csvText: String) {
        val auth = currentAuth() ?: return
        if (auth.role != UserRole.ADMIN) return
        viewModelScope.launch {
            val report = repository.importStudentsCsv(auth.school.schoolId, csvText, auth.user)
            _lastCsvReport.value = report
            SoftSoundPlayer.playSuccess(prefsState.value.soundsEnabled)
            emitMessage("CSV Import: ${report.importedCount} added, ${report.errors.size} errors.")
        }
    }

    fun recordPayment(invoice: FeeInvoiceEntity, amount: Int, method: String) {
        val auth = currentAuth() ?: return
        if (auth.role != UserRole.ADMIN) return
        viewModelScope.launch {
            val pay = repository.recordFeePayment(auth.school.schoolId, invoice, amount, method, auth.user)
            SoftSoundPlayer.playSuccess(prefsState.value.soundsEnabled)
            emitMessage("Payment ₹${pay.amount} recorded · Receipt ${pay.receiptNo}")
        }
    }

    fun sendFeeReminder(invoice: FeeInvoiceEntity) {
        val auth = currentAuth() ?: return
        if (auth.role != UserRole.ADMIN) return
        viewModelScope.launch {
            repository.sendFeeReminder(auth.school.schoolId, invoice, auth.user)
            emitMessage("Fee due reminder sent to linked parent.")
        }
    }

    fun addAccountEntry(entryType: String, category: String, description: String, amount: Int) {
        val auth = currentAuth() ?: return
        if (auth.role != UserRole.ADMIN) return
        viewModelScope.launch {
            repository.addAccountEntry(auth.school.schoolId, entryType, category, description, amount, auth.user)
            SoftSoundPlayer.playSuccess(prefsState.value.soundsEnabled)
            emitMessage("Ledger entry saved: $category (₹$amount)")
        }
    }

    fun publishNotice(targetClassId: String?, title: String, body: String, eventDateIso: String?, category: String) {
        val auth = currentAuth() ?: return
        if (auth.role != UserRole.ADMIN && auth.role != UserRole.PRINCIPAL) return
        viewModelScope.launch {
            repository.publishNotice(auth.school.schoolId, targetClassId, title, body, eventDateIso, category, auth.user)
            SoftSoundPlayer.playSuccess(prefsState.value.soundsEnabled)
            emitMessage("Notice published to school workspace!")
        }
    }

    fun deleteStudent(student: StudentEntity) {
        val auth = currentAuth() ?: return
        if (auth.role != UserRole.ADMIN) return
        viewModelScope.launch {
            repository.deleteStudent(auth.school.schoolId, student, auth.user)
            emitMessage("Removed student ${student.fullName}.")
        }
    }

    // --- Principal Actions ---

    fun decideLeave(request: LeaveRequestEntity, approved: Boolean) {
        val auth = currentAuth() ?: return
        if (auth.role != UserRole.PRINCIPAL) return
        viewModelScope.launch {
            repository.decideLeaveRequest(auth.school.schoolId, request, approved, auth.user)
            SoftSoundPlayer.playSuccess(prefsState.value.soundsEnabled)
            emitMessage("Leave request ${if (approved) "approved" else "rejected"}.")
        }
    }

    companion object {
        fun provideFactory(
            repository: SchoolSphereRepository,
            preferences: AppPreferences
        ): ViewModelProvider.Factory = object : ViewModelProvider.Factory {
            @Suppress("UNCHECKED_CAST")
            override fun <T : ViewModel> create(modelClass: Class<T>): T {
                return SchoolSphereViewModel(repository, preferences) as T
            }
        }
    }
}
