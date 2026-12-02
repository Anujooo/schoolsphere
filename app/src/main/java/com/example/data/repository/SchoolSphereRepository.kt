package com.example.data.repository

import com.example.data.ai.AiSummaryResult
import com.example.data.ai.EarlySupportAiService
import com.example.data.local.*
import com.example.data.model.DisciplineSeverity
import com.example.data.model.UserRole
import kotlinx.coroutines.flow.Flow
import java.util.UUID

sealed interface AuthResult {
    data class Success(val school: SchoolEntity, val user: UserEntity) : AuthResult
    data class Error(val message: String) : AuthResult
}

data class CsvImportReport(
    val importedCount: Int,
    val errors: List<String>
)

class SchoolSphereRepository(
    private val dao: SchoolSphereDao,
    private val aiService: EarlySupportAiService
) {
    suspend fun ensureSeeded() {
        DatabaseSeeder.seedIfNeeded(dao)
    }

    suspend fun getAllSchools(): List<SchoolEntity> = dao.getAllSchools()

    suspend fun getSchoolById(schoolId: String): SchoolEntity? = dao.getSchoolById(schoolId)

    suspend fun getUserById(schoolId: String, userId: String): UserEntity? =
        dao.getUserById(schoolId, userId)

    // --- Authentication (Multi-tenant + Role-verified) ---

    suspend fun loginWithCredentials(
        schoolCode: String,
        loginId: String,
        password: String,
        selectedRole: UserRole
    ): AuthResult {
        val code = schoolCode.trim()
        val uid = loginId.trim()
        if (code.isBlank() || uid.isBlank() || password.isBlank()) {
            return AuthResult.Error("Please fill in School Code, User ID, and Password.")
        }
        val school = dao.getSchoolByCode(code)
            ?: return AuthResult.Error("No school workspace found for code '$code'.")
        val user = dao.findUserForLogin(school.schoolId, uid, selectedRole.dbValue)
            ?: return AuthResult.Error("No active ${selectedRole.dbValue} account found for '$uid' in ${school.name}.")
        if (!SecurityUtils.verifyPassword(password, user.passwordHash)) {
            return AuthResult.Error("Incorrect password. Please check and try again.")
        }
        logAudit(school.schoolId, user.id, user.role, "LOGIN_SUCCESS", "user", user.loginId, "Authenticated into ${selectedRole.routePrefix}")
        return AuthResult.Success(school, user)
    }

    suspend fun loginParentWithOtp(
        schoolCode: String,
        mobile: String,
        otp: String
    ): AuthResult {
        val code = schoolCode.trim()
        val phone = mobile.trim()
        if (code.isBlank() || phone.length < 10) {
            return AuthResult.Error("Enter a valid School Code and 10-digit mobile number.")
        }
        if (otp.trim() != "123456") {
            return AuthResult.Error("Invalid OTP. For demo mode, enter 123456.")
        }
        val school = dao.getSchoolByCode(code)
            ?: return AuthResult.Error("No school workspace found for code '$code'.")
        val parent = dao.findParentByPhone(school.schoolId, phone)
            ?: return AuthResult.Error("No parent registered with mobile $phone in ${school.name}.")
        logAudit(school.schoolId, parent.id, "parent", "OTP_LOGIN_SUCCESS", "user", parent.loginId, "Parent authenticated via mobile OTP.")
        return AuthResult.Success(school, parent)
    }

    suspend fun changePassword(schoolId: String, userId: String, role: String, newPassword: String): Result<Unit> {
        if (newPassword.length < 8) {
            return Result.failure(IllegalArgumentException("Password must be at least 8 characters long."))
        }
        dao.updatePassword(schoolId, userId, SecurityUtils.hashPassword(newPassword))
        logAudit(schoolId, userId, role, "PASSWORD_CHANGED", "user", userId, "User completed password update.")
        return Result.success(Unit)
    }

    suspend fun requestPasswordReset(schoolCode: String, loginId: String, role: UserRole): Result<String> {
        val school = dao.getSchoolByCode(schoolCode.trim())
            ?: return Result.failure(IllegalArgumentException("School code not found."))
        val user = dao.findUserForLogin(school.schoolId, loginId.trim(), role.dbValue)
            ?: return Result.failure(IllegalArgumentException("Account not found for this role."))
        logAudit(school.schoolId, user.id, user.role, "PASSWORD_RESET_REQUESTED", "user", user.loginId, "Reset link sent to ${user.email}")
        return Result.success("Password reset instructions sent to ${user.email}.")
    }

    // --- Reactive Observations (All strictly scoped to schoolId!) ---

    fun observeClasses(schoolId: String): Flow<List<ClassEntity>> = dao.observeClasses(schoolId)
    fun observeSections(schoolId: String): Flow<List<SectionEntity>> = dao.observeSections(schoolId)
    fun observeSubjects(schoolId: String): Flow<List<SubjectEntity>> = dao.observeSubjects(schoolId)
    fun observeAllStudents(schoolId: String): Flow<List<StudentEntity>> = dao.observeAllStudents(schoolId)
    fun observeStudentsInSection(schoolId: String, classId: String, sectionId: String): Flow<List<StudentEntity>> =
        dao.observeStudentsInSection(schoolId, classId, sectionId)
    fun observeUsersByRole(schoolId: String, role: UserRole): Flow<List<UserEntity>> =
        dao.observeUsersByRole(schoolId, role.dbValue)
    fun observeTeachers(schoolId: String): Flow<List<TeacherEntity>> = dao.observeTeachers(schoolId)
    fun observeAssignmentsForTeacher(schoolId: String, teacherUserId: String): Flow<List<TeacherAssignmentEntity>> =
        dao.observeAssignmentsForTeacher(schoolId, teacherUserId)
    fun observeAllAssignments(schoolId: String): Flow<List<TeacherAssignmentEntity>> =
        dao.observeAllAssignments(schoolId)
    fun observeParentLinks(schoolId: String, parentUserId: String): Flow<List<ParentStudentEntity>> =
        dao.observeParentLinks(schoolId, parentUserId)
    fun observeAllParentLinks(schoolId: String): Flow<List<ParentStudentEntity>> =
        dao.observeAllParentLinks(schoolId)

    fun observeAttendanceForSectionDate(schoolId: String, classId: String, sectionId: String, dateIso: String): Flow<List<AttendanceEntity>> =
        dao.observeAttendanceForSectionDate(schoolId, classId, sectionId, dateIso)
    fun observeAttendanceForDate(schoolId: String, dateIso: String): Flow<List<AttendanceEntity>> =
        dao.observeAttendanceForDate(schoolId, dateIso)
    fun observeAttendanceForStudent(schoolId: String, studentId: String): Flow<List<AttendanceEntity>> =
        dao.observeAttendanceForStudent(schoolId, studentId)
    fun observeAllAttendance(schoolId: String): Flow<List<AttendanceEntity>> =
        dao.observeAllAttendance(schoolId)

    fun observeAllDiscipline(schoolId: String): Flow<List<DisciplineRecordEntity>> = dao.observeAllDiscipline(schoolId)
    fun observeDisciplineForStudent(schoolId: String, studentId: String): Flow<List<DisciplineRecordEntity>> =
        dao.observeDisciplineForStudent(schoolId, studentId)

    fun observeAllHomework(schoolId: String): Flow<List<HomeworkEntity>> = dao.observeAllHomework(schoolId)
    fun observeHomeworkForSection(schoolId: String, classId: String, sectionId: String): Flow<List<HomeworkEntity>> =
        dao.observeHomeworkForSection(schoolId, classId, sectionId)

    fun observeAllMarks(schoolId: String): Flow<List<MarkEntity>> = dao.observeAllMarks(schoolId)
    fun observeMarksForStudent(schoolId: String, studentId: String): Flow<List<MarkEntity>> =
        dao.observeMarksForStudent(schoolId, studentId)

    fun observeAllInvoices(schoolId: String): Flow<List<FeeInvoiceEntity>> = dao.observeAllInvoices(schoolId)
    fun observeInvoicesForStudent(schoolId: String, studentId: String): Flow<List<FeeInvoiceEntity>> =
        dao.observeInvoicesForStudent(schoolId, studentId)
    fun observeAllPayments(schoolId: String): Flow<List<PaymentEntity>> = dao.observeAllPayments(schoolId)

    fun observeNotifications(schoolId: String, userId: String): Flow<List<NotificationEntity>> =
        dao.observeNotificationsForUser(schoolId, userId)

    // Risk Flags — ONLY invoked by Teacher & Principal ViewModels, NEVER Parent!
    fun observeRiskFlags(schoolId: String): Flow<List<RiskFlagEntity>> = dao.observeAllRiskFlags(schoolId)

    fun observeAuditLogs(schoolId: String): Flow<List<AuditLogEntity>> = dao.observeAuditLogs(schoolId)
    fun observePositiveNotes(schoolId: String, studentId: String): Flow<List<PositiveNoteEntity>> =
        dao.observePositiveNotesForStudent(schoolId, studentId)
    fun observeNotices(schoolId: String): Flow<List<NoticeEntity>> = dao.observeNotices(schoolId)
    fun observeAllLeaveRequests(schoolId: String): Flow<List<LeaveRequestEntity>> = dao.observeAllLeaveRequests(schoolId)
    fun observeLeaveRequestsForStudent(schoolId: String, studentId: String): Flow<List<LeaveRequestEntity>> =
        dao.observeLeaveRequestsForStudent(schoolId, studentId)
    fun observeMeetingsForStudent(schoolId: String, studentId: String): Flow<List<MeetingRequestEntity>> =
        dao.observeMeetingsForStudent(schoolId, studentId)
    fun observeAccountEntries(schoolId: String): Flow<List<AccountEntryEntity>> = dao.observeAccountEntries(schoolId)
    fun observeAdmissions(schoolId: String): Flow<List<AdmissionApplicationEntity>> = dao.observeAdmissions(schoolId)

    // --- Teacher Operations ---

    suspend fun toggleAttendance(
        schoolId: String,
        student: StudentEntity,
        dateIso: String,
        isPresent: Boolean,
        teacher: UserEntity,
        remark: String = ""
    ) {
        dao.upsertAttendance(
            AttendanceEntity(
                schoolId = schoolId,
                studentId = student.id,
                classId = student.classId,
                sectionId = student.sectionId,
                dateIso = dateIso,
                isPresent = isPresent,
                markedByUserId = teacher.id,
                remark = remark
            )
        )
        if (!isPresent) {
            notifyParentsOfStudent(
                schoolId = schoolId,
                studentId = student.id,
                type = "absence",
                title = "Absence Alert: ${student.fullName}",
                message = "${student.fullName} was marked absent on ${DateUtils.shortDate(dateIso)} by ${teacher.fullName}."
            )
        }
    }

    suspend fun recordMark(
        schoolId: String,
        student: StudentEntity,
        subjectId: String,
        subjectName: String,
        examName: String,
        score: Int,
        maxScore: Int,
        remark: String,
        teacher: UserEntity
    ) {
        val clamped = score.coerceIn(0, maxScore)
        dao.insertMark(
            MarkEntity(
                schoolId = schoolId,
                studentId = student.id,
                subjectId = subjectId,
                classId = student.classId,
                sectionId = student.sectionId,
                examName = examName,
                examOrder = 4,
                score = clamped,
                maxScore = maxScore,
                remark = remark,
                recordedByUserId = teacher.id,
                recordedAt = System.currentTimeMillis()
            )
        )
        if (clamped < (maxScore * 0.5)) {
            notifyParentsOfStudent(
                schoolId = schoolId,
                studentId = student.id,
                type = "low_marks",
                title = "Academic Update: ${student.fullName}",
                message = "$subjectName ($examName): $clamped/$maxScore. Teacher note: ${remark.ifBlank { "Extra practice recommended." }}"
            )
        }
        logAudit(schoolId, teacher.id, teacher.role, "MARKS_RECORDED", "marks", student.studentCode, "$subjectName $examName: $clamped/$maxScore")
    }

    suspend fun addDisciplineRecord(
        schoolId: String,
        student: StudentEntity,
        category: String,
        severity: DisciplineSeverity,
        note: String,
        attachmentName: String,
        teacher: UserEntity
    ) {
        val now = System.currentTimeMillis()
        val id = dao.insertDisciplineRecord(
            DisciplineRecordEntity(
                schoolId = schoolId,
                studentId = student.id,
                reportedByUserId = teacher.id,
                reportedByName = teacher.fullName,
                category = category,
                severity = severity.dbValue,
                note = note,
                attachmentName = attachmentName,
                createdAt = now
            )
        )
        // Notify linked parents immediately
        notifyParentsOfStudent(
            schoolId = schoolId,
            studentId = student.id,
            type = "discipline",
            title = "Discipline Entry (${severity.name}): ${student.fullName}",
            message = "$category — $note (Logged by ${teacher.fullName})"
        )
        // Serious entries ALSO notify the Principal!
        if (severity == DisciplineSeverity.SERIOUS) {
            val principals = dao.getUsersByRole(schoolId, UserRole.PRINCIPAL.dbValue)
            principals.forEach { principal ->
                dao.insertNotification(
                    NotificationEntity(
                        schoolId = schoolId,
                        recipientUserId = principal.id,
                        studentId = student.id,
                        type = "discipline",
                        title = "Serious Discipline Alert: ${student.fullName}",
                        message = "$category (${student.studentCode}): $note — reported by ${teacher.fullName}.",
                        createdAt = now
                    )
                )
            }
        }
        logAudit(
            schoolId = schoolId,
            actorUserId = teacher.id,
            actorRole = teacher.role,
            action = "DISCIPLINE_RECORD_CREATED",
            targetEntity = "discipline_records",
            targetId = id.toString(),
            details = "${student.fullName} (${severity.dbValue}): $category"
        )
    }

    // No hard delete — log correction in audit_logs!
    suspend fun correctDisciplineRecord(
        schoolId: String,
        recordId: Long,
        reason: String,
        actor: UserEntity
    ) {
        dao.markDisciplineCorrected(schoolId, recordId, reason)
        logAudit(
            schoolId = schoolId,
            actorUserId = actor.id,
            actorRole = actor.role,
            action = "DISCIPLINE_RECORD_CORRECTED",
            targetEntity = "discipline_records",
            targetId = recordId.toString(),
            details = "Marked corrected (non-destructive): $reason"
        )
    }

    suspend fun createHomework(
        schoolId: String,
        classId: String,
        sectionId: String,
        subjectId: String,
        subjectName: String,
        title: String,
        description: String,
        dueDateIso: String,
        attachmentName: String,
        teacher: UserEntity
    ) {
        val now = System.currentTimeMillis()
        dao.insertHomework(
            HomeworkEntity(
                schoolId = schoolId,
                classId = classId,
                sectionId = sectionId,
                subjectId = subjectId,
                teacherUserId = teacher.id,
                title = title,
                description = description,
                dueDateIso = dueDateIso,
                attachmentName = attachmentName,
                createdAt = now
            )
        )
        // Notify parents of students in that section immediately
        val sectionStudents = dao.getAllStudents(schoolId).filter { it.classId == classId && it.sectionId == sectionId }
        val notifiedParents = mutableSetOf<String>()
        for (stu in sectionStudents) {
            val links = dao.getParentLinksForStudent(schoolId, stu.id)
            for (link in links) {
                if (notifiedParents.add("${link.parentUserId}:${stu.id}")) {
                    dao.insertNotification(
                        NotificationEntity(
                            schoolId = schoolId,
                            recipientUserId = link.parentUserId,
                            studentId = stu.id,
                            type = "homework",
                            title = "New $subjectName Homework",
                            message = "$title — Due ${DateUtils.shortDate(dueDateIso)}",
                            createdAt = now
                        )
                    )
                }
            }
        }
        logAudit(schoolId, teacher.id, teacher.role, "HOMEWORK_CREATED", "homework", "$classId-$sectionId", "$subjectName: $title")
    }

    suspend fun addPositiveNote(
        schoolId: String,
        student: StudentEntity,
        badgeTitle: String,
        message: String,
        teacher: UserEntity
    ) {
        dao.insertPositiveNote(
            PositiveNoteEntity(
                schoolId = schoolId,
                studentId = student.id,
                teacherName = teacher.fullName,
                badgeTitle = badgeTitle,
                message = message,
                createdAt = System.currentTimeMillis()
            )
        )
        notifyParentsOfStudent(
            schoolId = schoolId,
            studentId = student.id,
            type = "positive",
            title = "Praise for ${student.fullName}: $badgeTitle",
            message = "$message — ${teacher.fullName}"
        )
    }

    // --- Early Support Insights (Nightly Job + AI Summary) ---

    suspend fun recomputeRiskFlags(schoolId: String, triggeredBy: UserEntity) {
        val students = dao.getAllStudents(schoolId)
        val allAttendance = dao.getAllAttendance(schoolId).groupBy { it.studentId }
        val allMarks = dao.getAllMarks(schoolId).groupBy { it.studentId }
        val allDiscipline = dao.getAllDiscipline(schoolId).filter { !it.isCorrected }.groupBy { it.studentId }
        val subjectsMap = dao.getSubjects(schoolId).associateBy { it.id }
        val now = System.currentTimeMillis()

        val updatedFlags = students.map { stu ->
            val existing = dao.getRiskFlagForStudent(schoolId, stu.id)
            val att = allAttendance[stu.id].orEmpty().sortedByDescending { it.dateIso }
            val recentHalf = att.take(6)
            val prevHalf = att.drop(6).take(6)
            val recentPct = if (recentHalf.isNotEmpty()) (recentHalf.count { it.isPresent } * 100) / recentHalf.size else 95
            val prevPct = if (prevHalf.isNotEmpty()) (prevHalf.count { it.isPresent } * 100) / prevHalf.size else recentPct

            val stuMarks = allMarks[stu.id].orEmpty()
            var consecutiveDropSubject: String? = null
            stuMarks.groupBy { it.subjectId }.forEach { (subId, list) ->
                val ordered = list.sortedBy { it.examOrder }
                if (ordered.size >= 3) {
                    val last3 = ordered.takeLast(3)
                    if (last3[2].score < last3[1].score && last3[1].score < last3[0].score) {
                        consecutiveDropSubject = subjectsMap[subId]?.name ?: "a core subject"
                    }
                }
            }

            val strikes = allDiscipline[stu.id].orEmpty().sumOf { DisciplineSeverity.fromDb(it.severity).strikeWeight }
            val hwPct = (existing?.homeworkCompletionPct ?: (if (recentPct < 80) 60 else 92))

            val reasons = mutableListOf<String>()
            if (prevPct - recentPct >= 12) {
                reasons.add("Attendance fell from $prevPct% to $recentPct% in 6 weeks")
            } else if (recentPct < 82) {
                reasons.add("Recent attendance is at $recentPct%")
            }
            if (consecutiveDropSubject != null) {
                reasons.add("Two consecutive score drops in $consecutiveDropSubject")
            }
            if (strikes >= 3) {
                reasons.add("$strikes active discipline strike points")
            }
            if (hwPct < 70) {
                reasons.add("Homework completion is at $hwPct%")
            }

            val level = when {
                reasons.size >= 2 || strikes >= 4 || recentPct < 78 -> "red"
                reasons.size == 1 || recentPct < 86 -> "yellow"
                else -> "green"
            }

            val suggestion = when (level) {
                "red" -> "Talk gently with ${stu.fullName.substringBefore(" ")}, call the parent, and coordinate extra practice or counsellor check-in."
                "yellow" -> "Have an encouraging check-in after class and offer extra practice sheets."
                else -> "Keep celebrating steady progress with a positive note."
            }

            RiskFlagEntity(
                id = existing?.id ?: 0,
                schoolId = schoolId,
                studentId = stu.id,
                level = level,
                attendanceRecentPct = recentPct,
                attendancePreviousPct = prevPct,
                marksSummary = consecutiveDropSubject?.let { "Two consecutive drops in $it" } ?: "Steady assessment performance",
                disciplineStrikes = strikes,
                homeworkCompletionPct = hwPct,
                reasonsText = if (reasons.isEmpty()) "Healthy attendance ($recentPct%) and steady academic engagement." else reasons.joinToString("; ") + ".",
                suggestedAction = suggestion,
                aiKindSummary = existing?.aiKindSummary ?: "",
                status = if (existing?.status == "dismissed") "dismissed" else "active",
                reviewedByUserId = existing?.reviewedByUserId,
                dismissReason = existing?.dismissReason,
                computedAt = now
            )
        }
        dao.insertRiskFlags(updatedFlags)
        logAudit(schoolId, triggeredBy.id, triggeredBy.role, "EARLY_SUPPORT_RECOMPUTED", "risk_flags", schoolId, "Recomputed ${updatedFlags.size} student risk profiles.")
    }

    suspend fun generateAiKindSummaryForStudent(
        schoolId: String,
        student: StudentEntity,
        classLabel: String,
        flag: RiskFlagEntity
    ): AiSummaryResult {
        val result = aiService.generateKindSupportSummary(
            studentFirstName = student.fullName.substringBefore(" "),
            classLabel = classLabel,
            flag = flag
        )
        if (result is AiSummaryResult.Success) {
            dao.updateRiskFlagAiSummary(schoolId, student.id, result.summary)
        }
        return result
    }

    suspend fun updateRiskFlagStatus(
        schoolId: String,
        studentId: String,
        status: String,
        actor: UserEntity,
        reason: String? = null
    ) {
        dao.updateRiskFlagStatus(schoolId, studentId, status, actor.id, reason)
        logAudit(
            schoolId = schoolId,
            actorUserId = actor.id,
            actorRole = actor.role,
            action = "RISK_FLAG_${status.uppercase()}",
            targetEntity = "risk_flags",
            targetId = studentId,
            details = reason ?: "Marked reviewed by ${actor.fullName}"
        )
    }

    // --- Parent Operations ---

    suspend fun markNotificationRead(schoolId: String, notificationId: Long) =
        dao.markNotificationRead(schoolId, notificationId)

    suspend fun markAllNotificationsRead(schoolId: String, userId: String) =
        dao.markAllNotificationsRead(schoolId, userId)

    suspend fun submitLeaveRequest(
        schoolId: String,
        student: StudentEntity,
        parent: UserEntity,
        fromDateIso: String,
        toDateIso: String,
        reason: String
    ) {
        dao.insertLeaveRequest(
            LeaveRequestEntity(
                schoolId = schoolId,
                studentId = student.id,
                parentUserId = parent.id,
                fromDateIso = fromDateIso,
                toDateIso = toDateIso,
                reason = reason,
                createdAt = System.currentTimeMillis()
            )
        )
        val principals = dao.getUsersByRole(schoolId, UserRole.PRINCIPAL.dbValue)
        principals.forEach { p ->
            dao.insertNotification(
                NotificationEntity(
                    schoolId = schoolId,
                    recipientUserId = p.id,
                    studentId = student.id,
                    type = "approval",
                    title = "Leave Request: ${student.fullName}",
                    message = "$fromDateIso to $toDateIso — $reason",
                    createdAt = System.currentTimeMillis()
                )
            )
        }
        logAudit(schoolId, parent.id, "parent", "LEAVE_REQUEST_SUBMITTED", "leave_requests", student.studentCode, "$fromDateIso to $toDateIso")
    }

    suspend fun submitMeetingRequest(
        schoolId: String,
        student: StudentEntity,
        parent: UserEntity,
        teacherUserId: String,
        preferredDateIso: String,
        topic: String
    ) {
        dao.insertMeetingRequest(
            MeetingRequestEntity(
                schoolId = schoolId,
                studentId = student.id,
                parentUserId = parent.id,
                teacherUserId = teacherUserId,
                preferredDateIso = preferredDateIso,
                topic = topic,
                createdAt = System.currentTimeMillis()
            )
        )
        dao.insertNotification(
            NotificationEntity(
                schoolId = schoolId,
                recipientUserId = teacherUserId,
                studentId = student.id,
                type = "notice",
                title = "Parent Meeting Request: ${student.fullName}",
                message = "${parent.fullName} requested a meeting on ${DateUtils.shortDate(preferredDateIso)}: $topic",
                createdAt = System.currentTimeMillis()
            )
        )
    }

    // --- Admin Operations ---

    suspend fun submitAdmission(
        schoolId: String,
        applicantName: String,
        parentName: String,
        parentPhone: String,
        parentEmail: String,
        classId: String,
        sectionId: String,
        documentName: String,
        admin: UserEntity
    ) {
        dao.insertAdmission(
            AdmissionApplicationEntity(
                schoolId = schoolId,
                applicantName = applicantName,
                parentName = parentName,
                parentPhone = parentPhone,
                parentEmail = parentEmail,
                targetClassId = classId,
                targetSectionId = sectionId,
                documentName = documentName.ifBlank { "admission_docs.pdf" },
                createdAt = System.currentTimeMillis()
            )
        )
        logAudit(schoolId, admin.id, admin.role, "ADMISSION_CREATED", "admission_applications", applicantName, "Submitted for $classId / $sectionId")
    }

    suspend fun approveAdmission(
        schoolId: String,
        application: AdmissionApplicationEntity,
        admin: UserEntity
    ): StudentEntity {
        val count = dao.countStudents(schoolId) + 1
        val gradeNum = when (application.targetClassId) {
            "cls_8" -> 8
            "cls_9" -> 9
            else -> 10
        }
        val secLetter = application.targetSectionId.takeLast(1)
        val studentCode = "SUN-$gradeNum$secLetter-${count.toString().padStart(3, '0')}"
        val studentId = "stu_${UUID.randomUUID().toString().take(8)}"

        val newStudent = StudentEntity(
            id = studentId,
            schoolId = schoolId,
            studentCode = studentCode,
            fullName = application.applicantName,
            classId = application.targetClassId,
            sectionId = application.targetSectionId,
            rollNumber = count % 40 + 1,
            avatarColorHex = 0xFF0284C7L,
            admissionDate = DateUtils.todayIso(),
            documentName = application.documentName
        )
        dao.insertStudent(newStudent)

        // Create or link parent account
        val existingParent = dao.findParentByPhone(schoolId, application.parentPhone)
        val parentUserId = if (existingParent != null) {
            existingParent.id
        } else {
            val pid = "u_par_${UUID.randomUUID().toString().take(6)}"
            val loginId = "PAR${(100 + count)}"
            dao.insertUser(
                UserEntity(
                    id = pid,
                    schoolId = schoolId,
                    loginId = loginId,
                    role = "parent",
                    fullName = application.parentName,
                    phone = application.parentPhone,
                    email = application.parentEmail,
                    passwordHash = SecurityUtils.hashPassword("Welcome@123"),
                    mustChangePassword = true
                )
            )
            pid
        }
        dao.insertParentStudent(
            ParentStudentEntity(schoolId = schoolId, parentUserId = parentUserId, studentId = studentId)
        )
        dao.updateAdmission(
            application.copy(status = "approved", generatedStudentCode = studentCode)
        )
        // Generate initial fee invoice
        val cls = dao.getClasses(schoolId).firstOrNull { it.id == application.targetClassId }
        dao.insertInvoice(
            FeeInvoiceEntity(
                id = "inv_${studentId}_adm",
                schoolId = schoolId,
                studentId = studentId,
                title = "Admission & Term Fee",
                amountDue = cls?.termFee ?: 15000,
                amountPaid = 0,
                dueDateIso = DateUtils.daysFromNowIso(15),
                status = "pending"
            )
        )
        logAudit(schoolId, admin.id, admin.role, "ADMISSION_APPROVED", "students", studentCode, "Enrolled ${application.applicantName} and linked parent ${application.parentName}")
        return newStudent
    }

    suspend fun createStaffAccount(
        schoolId: String,
        role: UserRole,
        loginId: String,
        fullName: String,
        phone: String,
        email: String,
        department: String,
        admin: UserEntity
    ): Result<Unit> {
        // Enforce school limits: max 3 admins and 1 principal!
        if (role == UserRole.ADMIN && dao.countActiveUsersByRole(schoolId, "admin") >= 3) {
            return Result.failure(IllegalStateException("School limit reached: maximum 3 Admin accounts per school."))
        }
        if (role == UserRole.PRINCIPAL && dao.countActiveUsersByRole(schoolId, "principal") >= 1) {
            return Result.failure(IllegalStateException("School limit reached: maximum 1 Principal account per school."))
        }
        val uid = "u_${role.dbValue}_${UUID.randomUUID().toString().take(6)}"
        dao.insertUser(
            UserEntity(
                id = uid,
                schoolId = schoolId,
                loginId = loginId.trim().uppercase(),
                role = role.dbValue,
                fullName = fullName.trim(),
                phone = phone.trim(),
                email = email.trim(),
                passwordHash = SecurityUtils.hashPassword("Welcome@123"),
                mustChangePassword = true
            )
        )
        if (role == UserRole.TEACHER) {
            dao.insertTeacher(
                TeacherEntity(
                    id = "t_${UUID.randomUUID().toString().take(6)}",
                    schoolId = schoolId,
                    userId = uid,
                    employeeCode = "EMP-${(200..999).random()}",
                    department = department.ifBlank { "General" },
                    qualification = "B.Ed."
                )
            )
        }
        logAudit(schoolId, admin.id, admin.role, "USER_CREATED", "users", loginId.uppercase(), "Created ${role.dbValue} account for $fullName")
        return Result.success(Unit)
    }

    suspend fun assignTeacherToClass(
        schoolId: String,
        teacherUserId: String,
        classId: String,
        sectionId: String,
        subjectId: String,
        admin: UserEntity
    ) {
        val id = "ta_${UUID.randomUUID().toString().take(6)}"
        dao.insertTeacherAssignment(
            TeacherAssignmentEntity(id, schoolId, teacherUserId, classId, sectionId, subjectId)
        )
        logAudit(schoolId, admin.id, admin.role, "TEACHER_ASSIGNED", "teacher_assignments", id, "Assigned $teacherUserId to $classId/$sectionId/$subjectId")
    }

    suspend fun importStudentsCsv(
        schoolId: String,
        csvText: String,
        admin: UserEntity
    ): CsvImportReport {
        val lines = csvText.lines().map { it.trim() }.filter { it.isNotBlank() }
        val errors = mutableListOf<String>()
        var imported = 0
        var existingCount = dao.countStudents(schoolId)

        lines.forEachIndexed { idx, line ->
            if (idx == 0 && line.lowercase().startsWith("name,")) return@forEachIndexed
            val parts = line.split(",").map { it.trim() }
            if (parts.size < 3) {
                errors.add("Row ${idx + 1}: Expected 'Name, Grade(8-10), Section(A-C)' -> '$line'")
                return@forEachIndexed
            }
            val name = parts[0]
            val grade = parts[1].toIntOrNull()
            val sec = parts[2].uppercase()
            if (name.length < 2) {
                errors.add("Row ${idx + 1}: Invalid student name '$name'")
                return@forEachIndexed
            }
            if (grade !in 8..10) {
                errors.add("Row ${idx + 1}: Grade must be 8, 9, or 10 (got '${parts[1]}')")
                return@forEachIndexed
            }
            if (sec !in listOf("A", "B", "C")) {
                errors.add("Row ${idx + 1}: Section must be A, B, or C (got '$sec')")
                return@forEachIndexed
            }
            existingCount++
            val code = "SUN-$grade$sec-${existingCount.toString().padStart(3, '0')}"
            dao.insertStudent(
                StudentEntity(
                    id = "stu_csv_${UUID.randomUUID().toString().take(8)}",
                    schoolId = schoolId,
                    studentCode = code,
                    fullName = name,
                    classId = "cls_$grade",
                    sectionId = "sec_$grade$sec",
                    rollNumber = existingCount % 40 + 1,
                    avatarColorHex = 0xFF16A34AL,
                    admissionDate = DateUtils.todayIso()
                )
            )
            imported++
        }
        logAudit(schoolId, admin.id, admin.role, "CSV_BULK_IMPORT", "students", schoolId, "Imported $imported students with ${errors.size} validation errors.")
        return CsvImportReport(imported, errors)
    }

    suspend fun recordFeePayment(
        schoolId: String,
        invoice: FeeInvoiceEntity,
        amount: Int,
        method: String,
        admin: UserEntity
    ): PaymentEntity {
        val newPaid = (invoice.amountPaid + amount).coerceAtMost(invoice.amountDue)
        val newStatus = when {
            newPaid >= invoice.amountDue -> "paid"
            newPaid > 0 -> "partial"
            else -> invoice.status
        }
        dao.updateInvoice(invoice.copy(amountPaid = newPaid, status = newStatus))
        val receiptNo = "RCP-2026-${(2000..9999).random()}"
        val payment = PaymentEntity(
            id = "pay_${UUID.randomUUID().toString().take(8)}",
            schoolId = schoolId,
            invoiceId = invoice.id,
            studentId = invoice.studentId,
            amount = amount,
            method = method,
            receiptNo = receiptNo,
            paidAt = System.currentTimeMillis(),
            recordedByUserId = admin.id
        )
        dao.insertPayment(payment)
        dao.insertAccountEntry(
            AccountEntryEntity(
                schoolId = schoolId,
                entryType = "income",
                category = "Fee Collection",
                description = "Receipt $receiptNo ($method)",
                amount = amount,
                dateIso = DateUtils.todayIso(),
                recordedByName = admin.fullName,
                createdAt = System.currentTimeMillis()
            )
        )
        logAudit(schoolId, admin.id, admin.role, "PAYMENT_RECORDED", "payments", receiptNo, "Recorded ₹$amount via $method for invoice ${invoice.id}")
        return payment
    }

    suspend fun sendFeeReminder(schoolId: String, invoice: FeeInvoiceEntity, admin: UserEntity) {
        val balance = (invoice.amountDue - invoice.amountPaid).coerceAtLeast(0)
        dao.updateInvoice(invoice.copy(lastReminderAt = System.currentTimeMillis()))
        notifyParentsOfStudent(
            schoolId = schoolId,
            studentId = invoice.studentId,
            type = "fee_due",
            title = "Fee Reminder: ${invoice.title}",
            message = "Pending balance ₹$balance is due by ${DateUtils.shortDate(invoice.dueDateIso)}."
        )
        logAudit(schoolId, admin.id, admin.role, "FEE_REMINDER_SENT", "fee_invoices", invoice.id, "Sent reminder for ₹$balance balance")
    }

    suspend fun addAccountEntry(
        schoolId: String,
        entryType: String,
        category: String,
        description: String,
        amount: Int,
        admin: UserEntity
    ) {
        dao.insertAccountEntry(
            AccountEntryEntity(
                schoolId = schoolId,
                entryType = entryType,
                category = category,
                description = description,
                amount = amount,
                dateIso = DateUtils.todayIso(),
                recordedByName = admin.fullName,
                createdAt = System.currentTimeMillis()
            )
        )
        logAudit(schoolId, admin.id, admin.role, "ACCOUNT_ENTRY_ADDED", "account_entries", category, "$entryType ₹$amount: $description")
    }

    suspend fun publishNotice(
        schoolId: String,
        targetClassId: String?,
        title: String,
        body: String,
        eventDateIso: String?,
        category: String,
        author: UserEntity
    ) {
        val now = System.currentTimeMillis()
        dao.insertNotice(
            NoticeEntity(
                schoolId = schoolId,
                targetClassId = targetClassId,
                title = title,
                body = body,
                eventDateIso = eventDateIso,
                category = category,
                postedByName = author.fullName,
                createdAt = now
            )
        )
        // Notify parents
        val parents = dao.getUsersByRole(schoolId, "parent").take(25)
        parents.forEach { parent ->
            dao.insertNotification(
                NotificationEntity(
                    schoolId = schoolId,
                    recipientUserId = parent.id,
                    type = "notice",
                    title = "School Notice: $title",
                    message = body.take(120),
                    createdAt = now
                )
            )
        }
        logAudit(schoolId, author.id, author.role, "NOTICE_PUBLISHED", "notices", targetClassId ?: "ALL", title)
    }

    suspend fun decideLeaveRequest(
        schoolId: String,
        request: LeaveRequestEntity,
        approved: Boolean,
        principal: UserEntity
    ) {
        val status = if (approved) "approved" else "rejected"
        dao.updateLeaveStatus(schoolId, request.id, status, principal.fullName)
        dao.insertNotification(
            NotificationEntity(
                schoolId = schoolId,
                recipientUserId = request.parentUserId,
                studentId = request.studentId,
                type = "approval",
                title = "Leave Request ${status.replaceFirstChar { it.uppercase() }}",
                message = "Leave (${request.fromDateIso} to ${request.toDateIso}) was $status by ${principal.fullName}.",
                createdAt = System.currentTimeMillis()
            )
        )
        logAudit(schoolId, principal.id, principal.role, "LEAVE_${status.uppercase()}", "leave_requests", request.id.toString(), "Decided by ${principal.fullName}")
    }

    suspend fun deleteStudent(schoolId: String, student: StudentEntity, admin: UserEntity) {
        dao.deleteStudent(schoolId, student.id)
        logAudit(schoolId, admin.id, admin.role, "STUDENT_REMOVED", "students", student.studentCode, "Removed ${student.fullName}")
    }

    private suspend fun notifyParentsOfStudent(
        schoolId: String,
        studentId: String,
        type: String,
        title: String,
        message: String
    ) {
        val links = dao.getParentLinksForStudent(schoolId, studentId)
        val now = System.currentTimeMillis()
        links.forEach { link ->
            dao.insertNotification(
                NotificationEntity(
                    schoolId = schoolId,
                    recipientUserId = link.parentUserId,
                    studentId = studentId,
                    type = type,
                    title = title,
                    message = message,
                    createdAt = now
                )
            )
        }
    }

    private suspend fun logAudit(
        schoolId: String,
        actorUserId: String,
        actorRole: String,
        action: String,
        targetEntity: String,
        targetId: String,
        details: String
    ) {
        dao.insertAuditLog(
            AuditLogEntity(
                schoolId = schoolId,
                actorUserId = actorUserId,
                actorRole = actorRole,
                action = action,
                targetEntity = targetEntity,
                targetId = targetId,
                details = details,
                createdAt = System.currentTimeMillis()
            )
        )
    }
}
