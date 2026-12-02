package com.example.data.local

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import androidx.room.Update
import kotlinx.coroutines.flow.Flow

@Dao
interface SchoolSphereDao {
    // Schools
    @Query("SELECT COUNT(*) FROM schools")
    suspend fun schoolCount(): Int

    @Query("SELECT * FROM schools")
    suspend fun getAllSchools(): List<SchoolEntity>

    @Query("SELECT * FROM schools WHERE UPPER(schoolCode) = UPPER(:code) LIMIT 1")
    suspend fun getSchoolByCode(code: String): SchoolEntity?

    @Query("SELECT * FROM schools WHERE schoolId = :schoolId LIMIT 1")
    suspend fun getSchoolById(schoolId: String): SchoolEntity?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertSchools(schools: List<SchoolEntity>)

    // Users
    @Query("SELECT * FROM users WHERE schoolId = :schoolId AND UPPER(loginId) = UPPER(:loginId) AND role = :role AND isActive = 1 LIMIT 1")
    suspend fun findUserForLogin(schoolId: String, loginId: String, role: String): UserEntity?

    @Query("SELECT * FROM users WHERE schoolId = :schoolId AND phone = :phone AND role = 'parent' AND isActive = 1 LIMIT 1")
    suspend fun findParentByPhone(schoolId: String, phone: String): UserEntity?

    @Query("SELECT * FROM users WHERE schoolId = :schoolId AND id = :userId LIMIT 1")
    suspend fun getUserById(schoolId: String, userId: String): UserEntity?

    @Query("SELECT * FROM users WHERE schoolId = :schoolId AND role = :role ORDER BY fullName ASC")
    fun observeUsersByRole(schoolId: String, role: String): Flow<List<UserEntity>>

    @Query("SELECT * FROM users WHERE schoolId = :schoolId AND role = :role")
    suspend fun getUsersByRole(schoolId: String, role: String): List<UserEntity>

    @Query("SELECT COUNT(*) FROM users WHERE schoolId = :schoolId AND role = :role AND isActive = 1")
    suspend fun countActiveUsersByRole(schoolId: String, role: String): Int

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertUsers(users: List<UserEntity>)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertUser(user: UserEntity)

    @Update
    suspend fun updateUser(user: UserEntity)

    @Query("UPDATE users SET passwordHash = :newHash, mustChangePassword = 0 WHERE schoolId = :schoolId AND id = :userId")
    suspend fun updatePassword(schoolId: String, userId: String, newHash: String)

    // Classes, Sections, Subjects
    @Query("SELECT * FROM classes WHERE schoolId = :schoolId ORDER BY gradeNumber ASC")
    fun observeClasses(schoolId: String): Flow<List<ClassEntity>>

    @Query("SELECT * FROM classes WHERE schoolId = :schoolId ORDER BY gradeNumber ASC")
    suspend fun getClasses(schoolId: String): List<ClassEntity>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertClasses(classes: List<ClassEntity>)

    @Update
    suspend fun updateClass(cls: ClassEntity)

    @Query("SELECT * FROM sections WHERE schoolId = :schoolId ORDER BY classId ASC, name ASC")
    fun observeSections(schoolId: String): Flow<List<SectionEntity>>

    @Query("SELECT * FROM sections WHERE schoolId = :schoolId ORDER BY classId ASC, name ASC")
    suspend fun getSections(schoolId: String): List<SectionEntity>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertSections(sections: List<SectionEntity>)

    @Query("SELECT * FROM subjects WHERE schoolId = :schoolId ORDER BY name ASC")
    fun observeSubjects(schoolId: String): Flow<List<SubjectEntity>>

    @Query("SELECT * FROM subjects WHERE schoolId = :schoolId ORDER BY name ASC")
    suspend fun getSubjects(schoolId: String): List<SubjectEntity>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertSubjects(subjects: List<SubjectEntity>)

    // Teachers & Assignments
    @Query("SELECT * FROM teachers WHERE schoolId = :schoolId")
    fun observeTeachers(schoolId: String): Flow<List<TeacherEntity>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertTeachers(teachers: List<TeacherEntity>)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertTeacher(teacher: TeacherEntity)

    @Query("SELECT * FROM teacher_assignments WHERE schoolId = :schoolId AND teacherUserId = :teacherUserId")
    fun observeAssignmentsForTeacher(schoolId: String, teacherUserId: String): Flow<List<TeacherAssignmentEntity>>

    @Query("SELECT * FROM teacher_assignments WHERE schoolId = :schoolId")
    fun observeAllAssignments(schoolId: String): Flow<List<TeacherAssignmentEntity>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertTeacherAssignments(assignments: List<TeacherAssignmentEntity>)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertTeacherAssignment(assignment: TeacherAssignmentEntity)

    @Query("DELETE FROM teacher_assignments WHERE schoolId = :schoolId AND id = :assignmentId")
    suspend fun deleteTeacherAssignment(schoolId: String, assignmentId: String)

    // Students & Parent links
    @Query("SELECT * FROM students WHERE schoolId = :schoolId ORDER BY classId ASC, sectionId ASC, rollNumber ASC")
    fun observeAllStudents(schoolId: String): Flow<List<StudentEntity>>

    @Query("SELECT * FROM students WHERE schoolId = :schoolId")
    suspend fun getAllStudents(schoolId: String): List<StudentEntity>

    @Query("SELECT * FROM students WHERE schoolId = :schoolId AND classId = :classId AND sectionId = :sectionId ORDER BY rollNumber ASC")
    fun observeStudentsInSection(schoolId: String, classId: String, sectionId: String): Flow<List<StudentEntity>>

    @Query("SELECT * FROM students WHERE schoolId = :schoolId AND id = :studentId LIMIT 1")
    suspend fun getStudentById(schoolId: String, studentId: String): StudentEntity?

    @Query("SELECT COUNT(*) FROM students WHERE schoolId = :schoolId")
    suspend fun countStudents(schoolId: String): Int

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertStudents(students: List<StudentEntity>)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertStudent(student: StudentEntity)

    @Update
    suspend fun updateStudent(student: StudentEntity)

    @Query("DELETE FROM students WHERE schoolId = :schoolId AND id = :studentId")
    suspend fun deleteStudent(schoolId: String, studentId: String)

    @Query("SELECT * FROM parent_student WHERE schoolId = :schoolId AND parentUserId = :parentUserId")
    fun observeParentLinks(schoolId: String, parentUserId: String): Flow<List<ParentStudentEntity>>

    @Query("SELECT * FROM parent_student WHERE schoolId = :schoolId AND studentId = :studentId")
    suspend fun getParentLinksForStudent(schoolId: String, studentId: String): List<ParentStudentEntity>

    @Query("SELECT * FROM parent_student WHERE schoolId = :schoolId")
    fun observeAllParentLinks(schoolId: String): Flow<List<ParentStudentEntity>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertParentStudents(links: List<ParentStudentEntity>)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertParentStudent(link: ParentStudentEntity)

    // Attendance
    @Query("SELECT * FROM attendance WHERE schoolId = :schoolId AND classId = :classId AND sectionId = :sectionId AND dateIso = :dateIso")
    fun observeAttendanceForSectionDate(schoolId: String, classId: String, sectionId: String, dateIso: String): Flow<List<AttendanceEntity>>

    @Query("SELECT * FROM attendance WHERE schoolId = :schoolId AND dateIso = :dateIso")
    fun observeAttendanceForDate(schoolId: String, dateIso: String): Flow<List<AttendanceEntity>>

    @Query("SELECT * FROM attendance WHERE schoolId = :schoolId AND studentId = :studentId ORDER BY dateIso DESC")
    fun observeAttendanceForStudent(schoolId: String, studentId: String): Flow<List<AttendanceEntity>>

    @Query("SELECT * FROM attendance WHERE schoolId = :schoolId")
    suspend fun getAllAttendance(schoolId: String): List<AttendanceEntity>

    @Query("SELECT * FROM attendance WHERE schoolId = :schoolId")
    fun observeAllAttendance(schoolId: String): Flow<List<AttendanceEntity>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertAttendanceList(records: List<AttendanceEntity>)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertAttendance(record: AttendanceEntity)

    // Discipline (NO hard delete method — immutable audit trail!)
    @Query("SELECT * FROM discipline_records WHERE schoolId = :schoolId ORDER BY createdAt DESC")
    fun observeAllDiscipline(schoolId: String): Flow<List<DisciplineRecordEntity>>

    @Query("SELECT * FROM discipline_records WHERE schoolId = :schoolId")
    suspend fun getAllDiscipline(schoolId: String): List<DisciplineRecordEntity>

    @Query("SELECT * FROM discipline_records WHERE schoolId = :schoolId AND studentId = :studentId ORDER BY createdAt DESC")
    fun observeDisciplineForStudent(schoolId: String, studentId: String): Flow<List<DisciplineRecordEntity>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertDisciplineRecords(records: List<DisciplineRecordEntity>)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertDisciplineRecord(record: DisciplineRecordEntity): Long

    @Query("UPDATE discipline_records SET isCorrected = 1, correctionReason = :reason WHERE schoolId = :schoolId AND id = :recordId")
    suspend fun markDisciplineCorrected(schoolId: String, recordId: Long, reason: String)

    // Homework
    @Query("SELECT * FROM homework WHERE schoolId = :schoolId ORDER BY createdAt DESC")
    fun observeAllHomework(schoolId: String): Flow<List<HomeworkEntity>>

    @Query("SELECT * FROM homework WHERE schoolId = :schoolId AND classId = :classId AND sectionId = :sectionId ORDER BY dueDateIso ASC")
    fun observeHomeworkForSection(schoolId: String, classId: String, sectionId: String): Flow<List<HomeworkEntity>>

    @Query("SELECT * FROM homework WHERE schoolId = :schoolId")
    suspend fun getAllHomework(schoolId: String): List<HomeworkEntity>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertHomeworkList(items: List<HomeworkEntity>)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertHomework(item: HomeworkEntity): Long

    // Marks
    @Query("SELECT * FROM marks WHERE schoolId = :schoolId")
    fun observeAllMarks(schoolId: String): Flow<List<MarkEntity>>

    @Query("SELECT * FROM marks WHERE schoolId = :schoolId")
    suspend fun getAllMarks(schoolId: String): List<MarkEntity>

    @Query("SELECT * FROM marks WHERE schoolId = :schoolId AND studentId = :studentId ORDER BY examOrder ASC, subjectId ASC")
    fun observeMarksForStudent(schoolId: String, studentId: String): Flow<List<MarkEntity>>

    @Query("SELECT * FROM marks WHERE schoolId = :schoolId AND classId = :classId AND sectionId = :sectionId AND subjectId = :subjectId ORDER BY examOrder DESC")
    fun observeMarksForSectionSubject(schoolId: String, classId: String, sectionId: String, subjectId: String): Flow<List<MarkEntity>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertMarks(marks: List<MarkEntity>)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertMark(mark: MarkEntity): Long

    // Fees & Payments
    @Query("SELECT * FROM fee_invoices WHERE schoolId = :schoolId ORDER BY dueDateIso ASC")
    fun observeAllInvoices(schoolId: String): Flow<List<FeeInvoiceEntity>>

    @Query("SELECT * FROM fee_invoices WHERE schoolId = :schoolId AND studentId = :studentId ORDER BY dueDateIso ASC")
    fun observeInvoicesForStudent(schoolId: String, studentId: String): Flow<List<FeeInvoiceEntity>>

    @Query("SELECT * FROM fee_invoices WHERE schoolId = :schoolId AND id = :invoiceId LIMIT 1")
    suspend fun getInvoiceById(schoolId: String, invoiceId: String): FeeInvoiceEntity?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertInvoices(invoices: List<FeeInvoiceEntity>)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertInvoice(invoice: FeeInvoiceEntity)

    @Update
    suspend fun updateInvoice(invoice: FeeInvoiceEntity)

    @Query("SELECT * FROM payments WHERE schoolId = :schoolId ORDER BY paidAt DESC")
    fun observeAllPayments(schoolId: String): Flow<List<PaymentEntity>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertPayments(payments: List<PaymentEntity>)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertPayment(payment: PaymentEntity)

    // Notifications
    @Query("SELECT * FROM notifications WHERE schoolId = :schoolId AND recipientUserId = :userId ORDER BY createdAt DESC")
    fun observeNotificationsForUser(schoolId: String, userId: String): Flow<List<NotificationEntity>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertNotifications(notifications: List<NotificationEntity>)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertNotification(notification: NotificationEntity)

    @Query("UPDATE notifications SET isRead = 1 WHERE schoolId = :schoolId AND id = :notificationId")
    suspend fun markNotificationRead(schoolId: String, notificationId: Long)

    @Query("UPDATE notifications SET isRead = 1 WHERE schoolId = :schoolId AND recipientUserId = :userId")
    suspend fun markAllNotificationsRead(schoolId: String, userId: String)

    // Risk Flags (Teachers & Principal ONLY — never queried by Parent!)
    @Query("SELECT * FROM risk_flags WHERE schoolId = :schoolId ORDER BY CASE level WHEN 'red' THEN 1 WHEN 'yellow' THEN 2 ELSE 3 END, attendanceRecentPct ASC")
    fun observeAllRiskFlags(schoolId: String): Flow<List<RiskFlagEntity>>

    @Query("SELECT * FROM risk_flags WHERE schoolId = :schoolId AND studentId = :studentId LIMIT 1")
    suspend fun getRiskFlagForStudent(schoolId: String, studentId: String): RiskFlagEntity?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertRiskFlags(flags: List<RiskFlagEntity>)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertRiskFlag(flag: RiskFlagEntity)

    @Query("UPDATE risk_flags SET status = :status, reviewedByUserId = :userId, dismissReason = :reason WHERE schoolId = :schoolId AND studentId = :studentId")
    suspend fun updateRiskFlagStatus(schoolId: String, studentId: String, status: String, userId: String, reason: String?)

    @Query("UPDATE risk_flags SET aiKindSummary = :summary WHERE schoolId = :schoolId AND studentId = :studentId")
    suspend fun updateRiskFlagAiSummary(schoolId: String, studentId: String, summary: String)

    // Audit Logs
    @Query("SELECT * FROM audit_logs WHERE schoolId = :schoolId ORDER BY createdAt DESC LIMIT 200")
    fun observeAuditLogs(schoolId: String): Flow<List<AuditLogEntity>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertAuditLog(log: AuditLogEntity)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertAuditLogs(logs: List<AuditLogEntity>)

    // Positive Notes
    @Query("SELECT * FROM positive_notes WHERE schoolId = :schoolId AND studentId = :studentId ORDER BY createdAt DESC")
    fun observePositiveNotesForStudent(schoolId: String, studentId: String): Flow<List<PositiveNoteEntity>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertPositiveNotes(notes: List<PositiveNoteEntity>)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertPositiveNote(note: PositiveNoteEntity)

    // Notices & Events
    @Query("SELECT * FROM notices WHERE schoolId = :schoolId ORDER BY createdAt DESC")
    fun observeNotices(schoolId: String): Flow<List<NoticeEntity>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertNotices(notices: List<NoticeEntity>)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertNotice(notice: NoticeEntity)

    // Leave Requests
    @Query("SELECT * FROM leave_requests WHERE schoolId = :schoolId ORDER BY createdAt DESC")
    fun observeAllLeaveRequests(schoolId: String): Flow<List<LeaveRequestEntity>>

    @Query("SELECT * FROM leave_requests WHERE schoolId = :schoolId AND studentId = :studentId ORDER BY createdAt DESC")
    fun observeLeaveRequestsForStudent(schoolId: String, studentId: String): Flow<List<LeaveRequestEntity>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertLeaveRequests(items: List<LeaveRequestEntity>)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertLeaveRequest(item: LeaveRequestEntity)

    @Query("UPDATE leave_requests SET status = :status, decidedByName = :decider WHERE schoolId = :schoolId AND id = :requestId")
    suspend fun updateLeaveStatus(schoolId: String, requestId: Long, status: String, decider: String)

    // Meeting Requests
    @Query("SELECT * FROM meeting_requests WHERE schoolId = :schoolId AND studentId = :studentId ORDER BY createdAt DESC")
    fun observeMeetingsForStudent(schoolId: String, studentId: String): Flow<List<MeetingRequestEntity>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertMeetingRequest(item: MeetingRequestEntity)

    // Account Entries (Income/Expense)
    @Query("SELECT * FROM account_entries WHERE schoolId = :schoolId ORDER BY dateIso DESC, createdAt DESC")
    fun observeAccountEntries(schoolId: String): Flow<List<AccountEntryEntity>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertAccountEntries(entries: List<AccountEntryEntity>)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertAccountEntry(entry: AccountEntryEntity)

    // Admissions
    @Query("SELECT * FROM admission_applications WHERE schoolId = :schoolId ORDER BY createdAt DESC")
    fun observeAdmissions(schoolId: String): Flow<List<AdmissionApplicationEntity>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertAdmissions(items: List<AdmissionApplicationEntity>)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertAdmission(item: AdmissionApplicationEntity): Long

    @Update
    suspend fun updateAdmission(item: AdmissionApplicationEntity)
}
