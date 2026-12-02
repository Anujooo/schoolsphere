package com.example.data.local

import android.content.Context
import androidx.room.Database
import androidx.room.Room
import androidx.room.RoomDatabase

@Database(
    entities = [
        SchoolEntity::class,
        UserEntity::class,
        ClassEntity::class,
        SectionEntity::class,
        SubjectEntity::class,
        TeacherEntity::class,
        TeacherAssignmentEntity::class,
        StudentEntity::class,
        ParentStudentEntity::class,
        AttendanceEntity::class,
        DisciplineRecordEntity::class,
        HomeworkEntity::class,
        MarkEntity::class,
        FeeInvoiceEntity::class,
        PaymentEntity::class,
        NotificationEntity::class,
        RiskFlagEntity::class,
        AuditLogEntity::class,
        PositiveNoteEntity::class,
        NoticeEntity::class,
        LeaveRequestEntity::class,
        MeetingRequestEntity::class,
        AccountEntryEntity::class,
        AdmissionApplicationEntity::class
    ],
    version = 1,
    exportSchema = false
)
abstract class SchoolSphereDatabase : RoomDatabase() {
    abstract fun dao(): SchoolSphereDao

    companion object {
        @Volatile
        private var INSTANCE: SchoolSphereDatabase? = null

        fun getInstance(context: Context): SchoolSphereDatabase {
            return INSTANCE ?: synchronized(this) {
                INSTANCE ?: Room.databaseBuilder(
                    context.applicationContext,
                    SchoolSphereDatabase::class.java,
                    "schoolsphere_v1.db"
                )
                    .fallbackToDestructiveMigration(true)
                    .build()
                    .also { INSTANCE = it }
            }
        }
    }
}
