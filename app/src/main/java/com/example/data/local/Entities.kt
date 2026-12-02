package com.example.data.local

import androidx.room.Entity
import androidx.room.Index
import androidx.room.PrimaryKey

@Entity(tableName = "schools")
data class SchoolEntity(
    @PrimaryKey val schoolId: String,
    val schoolCode: String,
    val name: String,
    val city: String,
    val tagline: String,
    val academicYear: String
)

@Entity(
    tableName = "users",
    indices = [Index(value = ["schoolId", "loginId"], unique = true)]
)
data class UserEntity(
    @PrimaryKey val id: String,
    val schoolId: String,
    val loginId: String,
    val role: String, // teacher | parent | admin | principal
    val fullName: String,
    val phone: String,
    val email: String,
    val passwordHash: String,
    val mustChangePassword: Boolean = false,
    val isActive: Boolean = true
)

@Entity(
    tableName = "classes",
    indices = [Index(value = ["schoolId"])]
)
data class ClassEntity(
    @PrimaryKey val id: String,
    val schoolId: String,
    val gradeNumber: Int,
    val name: String,
    val annualTuitionFee: Int,
    val termFee: Int
)

@Entity(
    tableName = "sections",
    indices = [Index(value = ["schoolId", "classId"])]
)
data class SectionEntity(
    @PrimaryKey val id: String,
    val schoolId: String,
    val classId: String,
    val name: String,
    val classTeacherUserId: String
)

@Entity(
    tableName = "subjects",
    indices = [Index(value = ["schoolId"])]
)
data class SubjectEntity(
    @PrimaryKey val id: String,
    val schoolId: String,
    val name: String,
    val code: String,
    val accentHex: Long
)

@Entity(
    tableName = "teachers",
    indices = [Index(value = ["schoolId", "userId"])]
)
data class TeacherEntity(
    @PrimaryKey val id: String,
    val schoolId: String,
    val userId: String,
    val employeeCode: String,
    val department: String,
    val qualification: String
)

@Entity(
    tableName = "teacher_assignments",
    indices = [Index(value = ["schoolId", "teacherUserId"])]
)
data class TeacherAssignmentEntity(
    @PrimaryKey val id: String,
    val schoolId: String,
    val teacherUserId: String,
    val classId: String,
    val sectionId: String,
    val subjectId: String
)

@Entity(
    tableName = "students",
    indices = [Index(value = ["schoolId", "classId", "sectionId"])]
)
data class StudentEntity(
    @PrimaryKey val id: String,
    val schoolId: String,
    val studentCode: String,
    val fullName: String,
    val classId: String,
    val sectionId: String,
    val rollNumber: Int,
    val avatarColorHex: Long,
    val admissionDate: String,
    val status: String = "active",
    val documentName: String = ""
)

@Entity(
    tableName = "parent_student",
    indices = [Index(value = ["schoolId", "parentUserId", "studentId"])]
)
data class ParentStudentEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val schoolId: String,
    val parentUserId: String,
    val studentId: String,
    val relationship: String = "Parent"
)

@Entity(
    tableName = "attendance",
    indices = [Index(value = ["schoolId", "studentId", "dateIso"], unique = true)]
)
data class AttendanceEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val schoolId: String,
    val studentId: String,
    val classId: String,
    val sectionId: String,
    val dateIso: String,
    val isPresent: Boolean,
    val markedByUserId: String,
    val remark: String = ""
)

@Entity(
    tableName = "discipline_records",
    indices = [Index(value = ["schoolId", "studentId"])]
)
data class DisciplineRecordEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val schoolId: String,
    val studentId: String,
    val reportedByUserId: String,
    val reportedByName: String,
    val category: String,
    val severity: String, // minor | moderate | serious
    val note: String,
    val attachmentName: String = "",
    val createdAt: Long,
    val isCorrected: Boolean = false,
    val correctionReason: String = ""
)

@Entity(
    tableName = "homework",
    indices = [Index(value = ["schoolId", "classId", "sectionId"])]
)
data class HomeworkEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val schoolId: String,
    val classId: String,
    val sectionId: String,
    val subjectId: String,
    val teacherUserId: String,
    val title: String,
    val description: String,
    val dueDateIso: String,
    val attachmentName: String = "",
    val createdAt: Long
)

@Entity(
    tableName = "marks",
    indices = [Index(value = ["schoolId", "studentId", "subjectId"])]
)
data class MarkEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val schoolId: String,
    val studentId: String,
    val subjectId: String,
    val classId: String,
    val sectionId: String,
    val examName: String,
    val examOrder: Int,
    val score: Int,
    val maxScore: Int = 100,
    val remark: String = "",
    val recordedByUserId: String,
    val recordedAt: Long
)

@Entity(
    tableName = "fee_invoices",
    indices = [Index(value = ["schoolId", "studentId"])]
)
data class FeeInvoiceEntity(
    @PrimaryKey val id: String,
    val schoolId: String,
    val studentId: String,
    val title: String,
    val amountDue: Int,
    val amountPaid: Int,
    val dueDateIso: String,
    val status: String, // paid | partial | pending | overdue
    val lastReminderAt: Long? = null
)

@Entity(
    tableName = "payments",
    indices = [Index(value = ["schoolId", "invoiceId"])]
)
data class PaymentEntity(
    @PrimaryKey val id: String,
    val schoolId: String,
    val invoiceId: String,
    val studentId: String,
    val amount: Int,
    val method: String,
    val receiptNo: String,
    val paidAt: Long,
    val recordedByUserId: String
)

@Entity(
    tableName = "notifications",
    indices = [Index(value = ["schoolId", "recipientUserId"])]
)
data class NotificationEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val schoolId: String,
    val recipientUserId: String,
    val studentId: String? = null,
    val type: String, // absence | discipline | homework | low_marks | fee_due | positive | notice | approval
    val title: String,
    val message: String,
    val isRead: Boolean = false,
    val createdAt: Long
)

@Entity(
    tableName = "risk_flags",
    indices = [Index(value = ["schoolId", "studentId"], unique = true)]
)
data class RiskFlagEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val schoolId: String,
    val studentId: String,
    val level: String, // green | yellow | red
    val attendanceRecentPct: Int,
    val attendancePreviousPct: Int,
    val marksSummary: String,
    val disciplineStrikes: Int,
    val homeworkCompletionPct: Int,
    val reasonsText: String,
    val suggestedAction: String,
    val aiKindSummary: String = "",
    val status: String = "active", // active | reviewed | dismissed
    val reviewedByUserId: String? = null,
    val dismissReason: String? = null,
    val computedAt: Long
)

@Entity(
    tableName = "audit_logs",
    indices = [Index(value = ["schoolId", "createdAt"])]
)
data class AuditLogEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val schoolId: String,
    val actorUserId: String,
    val actorRole: String,
    val action: String,
    val targetEntity: String,
    val targetId: String,
    val details: String,
    val createdAt: Long
)

@Entity(
    tableName = "positive_notes",
    indices = [Index(value = ["schoolId", "studentId"])]
)
data class PositiveNoteEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val schoolId: String,
    val studentId: String,
    val teacherName: String,
    val badgeTitle: String,
    val message: String,
    val createdAt: Long
)

@Entity(
    tableName = "notices",
    indices = [Index(value = ["schoolId"])]
)
data class NoticeEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val schoolId: String,
    val targetClassId: String?, // null = school-wide
    val title: String,
    val body: String,
    val eventDateIso: String?,
    val category: String, // announcement | event | exam | holiday
    val postedByName: String,
    val createdAt: Long
)

@Entity(
    tableName = "leave_requests",
    indices = [Index(value = ["schoolId", "studentId"])]
)
data class LeaveRequestEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val schoolId: String,
    val studentId: String,
    val parentUserId: String,
    val fromDateIso: String,
    val toDateIso: String,
    val reason: String,
    val status: String = "pending", // pending | approved | rejected
    val decidedByName: String? = null,
    val createdAt: Long
)

@Entity(
    tableName = "meeting_requests",
    indices = [Index(value = ["schoolId", "studentId"])]
)
data class MeetingRequestEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val schoolId: String,
    val studentId: String,
    val parentUserId: String,
    val teacherUserId: String,
    val preferredDateIso: String,
    val topic: String,
    val status: String = "pending",
    val createdAt: Long
)

@Entity(
    tableName = "account_entries",
    indices = [Index(value = ["schoolId"])]
)
data class AccountEntryEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val schoolId: String,
    val entryType: String, // income | expense
    val category: String,
    val description: String,
    val amount: Int,
    val dateIso: String,
    val recordedByName: String,
    val createdAt: Long
)

@Entity(
    tableName = "admission_applications",
    indices = [Index(value = ["schoolId"])]
)
data class AdmissionApplicationEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val schoolId: String,
    val applicantName: String,
    val parentName: String,
    val parentPhone: String,
    val parentEmail: String,
    val targetClassId: String,
    val targetSectionId: String,
    val documentName: String,
    val status: String = "pending", // pending | approved | rejected
    val generatedStudentCode: String? = null,
    val createdAt: Long
)
