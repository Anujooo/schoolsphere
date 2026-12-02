package com.example.data.local

import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import kotlin.random.Random

object DatabaseSeeder {
    const val DEMO_SCHOOL_ID = "school_sunbeam"
    const val DEMO_SCHOOL_CODE = "SUN-2026"
    const val SECOND_SCHOOL_ID = "school_oakridge"
    const val SECOND_SCHOOL_CODE = "OAK-2026"

    private val firstNames = listOf(
        "Aarav", "Ananya", "Kabir", "Diya", "Vihaan", "Ishita", "Reyansh", "Myra",
        "Arjun", "Saanvi", "Aditya", "Aadhya", "Rohan", "Pari", "Krishna", "Meera",
        "Dhruv", "Kavya", "Aryan", "Riya", "Siddharth", "Nisha", "Pranav", "Tara",
        "Yash", "Sanya", "Dev", "Zoya", "Karan", "Mahi", "Om", "Navya",
        "Nikhil", "Aditi", "Manav", "Shreya", "Varun", "Tanvi", "Harsh", "Kriti"
    )
    private val lastNames = listOf(
        "Mehta", "Kapoor", "Sharma", "Verma", "Patel", "Iyer", "Nair", "Kulkarni",
        "Rao", "Gupta", "Joshi", "Malhotra", "Bhatia", "Desai", "Sen", "Chatterjee",
        "Reddy", "Bose", "Sinha", "Mishra", "Tiwari", "Banerjee", "Saxena", "Chauhan"
    )
    private val avatarColors = listOf(
        0xFF0284C7L, 0xFF16A34AL, 0xFFF59E0BL, 0xFFEA584CL,
        0xFF7C3AEDL, 0xFF0D9488L, 0xFFDB2777L, 0xFF2563EBL
    )

    suspend fun seedIfNeeded(dao: SchoolSphereDao) = withContext(Dispatchers.IO) {
        if (dao.schoolCount() > 0) return@withContext

        val now = System.currentTimeMillis()
        val demoPassHash = SecurityUtils.hashPassword("Pass@123")
        val firstLoginPassHash = SecurityUtils.hashPassword("Welcome@123")

        // 1. Two completely isolated tenant schools
        dao.insertSchools(
            listOf(
                SchoolEntity(
                    schoolId = DEMO_SCHOOL_ID,
                    schoolCode = DEMO_SCHOOL_CODE,
                    name = "Sunbeam Public Academy",
                    city = "Pune, India",
                    tagline = "Bright minds, joyful classrooms, connected families",
                    academicYear = "2026-27"
                ),
                SchoolEntity(
                    schoolId = SECOND_SCHOOL_ID,
                    schoolCode = SECOND_SCHOOL_CODE,
                    name = "Oakridge Valley School",
                    city = "Bengaluru, India",
                    tagline = "Isolated second tenant workspace",
                    academicYear = "2026-27"
                )
            )
        )

        // 2. Users for SUN-2026: 1 Principal, 3 Admins (max), 8 Teachers, Demo Parents
        val users = mutableListOf(
            UserEntity("u_prin_1", DEMO_SCHOOL_ID, "PRIN01", "principal", "Dr. Meera Deshmukh", "9820010001", "principal@sunbeam.edu", demoPassHash, mustChangePassword = false),
            UserEntity("u_adm_1", DEMO_SCHOOL_ID, "ADMIN01", "admin", "Rajesh Kulkarni", "9820010011", "admin1@sunbeam.edu", demoPassHash, mustChangePassword = false),
            UserEntity("u_adm_2", DEMO_SCHOOL_ID, "ADMIN02", "admin", "Kavita Nair", "9820010012", "admin2@sunbeam.edu", demoPassHash, mustChangePassword = false),
            UserEntity("u_adm_3", DEMO_SCHOOL_ID, "ADMIN03", "admin", "Vikram Joshi", "9820010013", "admin3@sunbeam.edu", firstLoginPassHash, mustChangePassword = true),
            // 8 Teachers
            UserEntity("u_tch_1", DEMO_SCHOOL_ID, "TCH01", "teacher", "Anita Sharma", "9820020001", "anita.sharma@sunbeam.edu", demoPassHash),
            UserEntity("u_tch_2", DEMO_SCHOOL_ID, "TCH02", "teacher", "Rohan Verma", "9820020002", "rohan.verma@sunbeam.edu", demoPassHash),
            UserEntity("u_tch_3", DEMO_SCHOOL_ID, "TCH03", "teacher", "Priya Menon", "9820020003", "priya.menon@sunbeam.edu", demoPassHash),
            UserEntity("u_tch_4", DEMO_SCHOOL_ID, "TCH04", "teacher", "Suresh Iyer", "9820020004", "suresh.iyer@sunbeam.edu", demoPassHash),
            UserEntity("u_tch_5", DEMO_SCHOOL_ID, "TCH05", "teacher", "Neha Gupta", "9820020005", "neha.gupta@sunbeam.edu", demoPassHash),
            UserEntity("u_tch_6", DEMO_SCHOOL_ID, "TCH06", "teacher", "Deepak Rao", "9820020006", "deepak.rao@sunbeam.edu", demoPassHash),
            UserEntity("u_tch_7", DEMO_SCHOOL_ID, "TCH07", "teacher", "Sunita Patel", "9820020007", "sunita.patel@sunbeam.edu", demoPassHash),
            UserEntity("u_tch_8", DEMO_SCHOOL_ID, "TCH08", "teacher", "Arjun Chatterjee", "9820020008", "arjun.c@sunbeam.edu", demoPassHash),
            // Primary demo parents (each with 2 children!)
            UserEntity("u_par_1", DEMO_SCHOOL_ID, "PAR01", "parent", "Sanjay Mehta", "9876543210", "sanjay.mehta@mail.com", demoPassHash),
            UserEntity("u_par_2", DEMO_SCHOOL_ID, "PAR02", "parent", "Rekha Kapoor", "9876500002", "rekha.kapoor@mail.com", demoPassHash),
            UserEntity("u_par_3", DEMO_SCHOOL_ID, "PAR03", "parent", "Amitabh Verma", "9876500003", "amitabh.verma@mail.com", demoPassHash),
            // Isolated second school tenant user (verifies tenant boundary!)
            UserEntity("u_oak_prin", SECOND_SCHOOL_ID, "PRIN01", "principal", "Dr. Nandini Rao", "9900010001", "principal@oakridge.edu", demoPassHash)
        )

        // Additional parent accounts for families across the 300 students
        for (pIdx in 4..60) {
            val fn = firstNames[pIdx % firstNames.size]
            val ln = lastNames[(pIdx * 3) % lastNames.size]
            users.add(
                UserEntity(
                    id = "u_par_$pIdx",
                    schoolId = DEMO_SCHOOL_ID,
                    loginId = "PAR${pIdx.toString().padStart(2, '0')}",
                    role = "parent",
                    fullName = "$fn $ln",
                    phone = "98765${(10000 + pIdx)}",
                    email = "parent$pIdx@mail.com",
                    passwordHash = demoPassHash
                )
            )
        }
        dao.insertUsers(users)

        // 3. Teachers metadata
        dao.insertTeachers(
            listOf(
                TeacherEntity("t1", DEMO_SCHOOL_ID, "u_tch_1", "EMP-101", "Mathematics", "M.Sc. Mathematics, B.Ed."),
                TeacherEntity("t2", DEMO_SCHOOL_ID, "u_tch_2", "EMP-102", "Science", "M.Sc. Physics, B.Ed."),
                TeacherEntity("t3", DEMO_SCHOOL_ID, "u_tch_3", "EMP-103", "English", "M.A. English Lit., B.Ed."),
                TeacherEntity("t4", DEMO_SCHOOL_ID, "u_tch_4", "EMP-104", "Social Studies", "M.A. History, B.Ed."),
                TeacherEntity("t5", DEMO_SCHOOL_ID, "u_tch_5", "EMP-105", "Hindi", "M.A. Hindi, B.Ed."),
                TeacherEntity("t6", DEMO_SCHOOL_ID, "u_tch_6", "EMP-106", "Computer Science", "MCA, B.Ed."),
                TeacherEntity("t7", DEMO_SCHOOL_ID, "u_tch_7", "EMP-107", "Mathematics", "M.Sc. Applied Maths"),
                TeacherEntity("t8", DEMO_SCHOOL_ID, "u_tch_8", "EMP-108", "Science", "M.Sc. Chemistry, B.Ed.")
            )
        )

        // 4. Classes 8, 9, 10 + 3 Sections each (A, B, C) + 6 Subjects
        val classes = listOf(
            ClassEntity("cls_8", DEMO_SCHOOL_ID, 8, "Class 8", annualTuitionFee = 42000, termFee = 14000),
            ClassEntity("cls_9", DEMO_SCHOOL_ID, 9, "Class 9", annualTuitionFee = 46000, termFee = 15500),
            ClassEntity("cls_10", DEMO_SCHOOL_ID, 10, "Class 10", annualTuitionFee = 51000, termFee = 17000),
            ClassEntity("oak_cls_8", SECOND_SCHOOL_ID, 8, "Class 8", annualTuitionFee = 55000, termFee = 18500)
        )
        dao.insertClasses(classes)

        val sections = listOf(
            SectionEntity("sec_8A", DEMO_SCHOOL_ID, "cls_8", "A", "u_tch_3"),
            SectionEntity("sec_8B", DEMO_SCHOOL_ID, "cls_8", "B", "u_tch_4"),
            SectionEntity("sec_8C", DEMO_SCHOOL_ID, "cls_8", "C", "u_tch_5"),
            SectionEntity("sec_9A", DEMO_SCHOOL_ID, "cls_9", "A", "u_tch_2"),
            SectionEntity("sec_9B", DEMO_SCHOOL_ID, "cls_9", "B", "u_tch_1"),
            SectionEntity("sec_9C", DEMO_SCHOOL_ID, "cls_9", "C", "u_tch_6"),
            SectionEntity("sec_10A", DEMO_SCHOOL_ID, "cls_10", "A", "u_tch_7"),
            SectionEntity("sec_10B", DEMO_SCHOOL_ID, "cls_10", "B", "u_tch_8"),
            SectionEntity("sec_10C", DEMO_SCHOOL_ID, "cls_10", "C", "u_tch_1"),
            SectionEntity("oak_sec_8A", SECOND_SCHOOL_ID, "oak_cls_8", "A", "u_oak_prin")
        )
        dao.insertSections(sections)

        val subjects = listOf(
            SubjectEntity("sub_math", DEMO_SCHOOL_ID, "Mathematics", "MATH", 0xFF0284C7L),
            SubjectEntity("sub_sci", DEMO_SCHOOL_ID, "Science", "SCI", 0xFF16A34AL),
            SubjectEntity("sub_eng", DEMO_SCHOOL_ID, "English", "ENG", 0xFFF59E0BL),
            SubjectEntity("sub_sst", DEMO_SCHOOL_ID, "Social Studies", "SST", 0xFFEA584CL),
            SubjectEntity("sub_hin", DEMO_SCHOOL_ID, "Hindi", "HIN", 0xFF7C3AEDL),
            SubjectEntity("sub_cs", DEMO_SCHOOL_ID, "Computer Science", "CS", 0xFF0D9488L)
        )
        dao.insertSubjects(subjects)

        // 5. Teacher assignments (TCH01 teaches 9-B Maths, 10-C Maths, 8-A Maths!)
        val assignments = listOf(
            TeacherAssignmentEntity("ta_1", DEMO_SCHOOL_ID, "u_tch_1", "cls_9", "sec_9B", "sub_math"),
            TeacherAssignmentEntity("ta_2", DEMO_SCHOOL_ID, "u_tch_1", "cls_10", "sec_10C", "sub_math"),
            TeacherAssignmentEntity("ta_3", DEMO_SCHOOL_ID, "u_tch_1", "cls_8", "sec_8A", "sub_math"),
            TeacherAssignmentEntity("ta_4", DEMO_SCHOOL_ID, "u_tch_2", "cls_9", "sec_9A", "sub_sci"),
            TeacherAssignmentEntity("ta_5", DEMO_SCHOOL_ID, "u_tch_2", "cls_9", "sec_9B", "sub_sci"),
            TeacherAssignmentEntity("ta_6", DEMO_SCHOOL_ID, "u_tch_3", "cls_8", "sec_8A", "sub_eng"),
            TeacherAssignmentEntity("ta_7", DEMO_SCHOOL_ID, "u_tch_3", "cls_9", "sec_9B", "sub_eng"),
            TeacherAssignmentEntity("ta_8", DEMO_SCHOOL_ID, "u_tch_4", "cls_8", "sec_8B", "sub_sst"),
            TeacherAssignmentEntity("ta_9", DEMO_SCHOOL_ID, "u_tch_4", "cls_10", "sec_10A", "sub_sst"),
            TeacherAssignmentEntity("ta_10", DEMO_SCHOOL_ID, "u_tch_5", "cls_8", "sec_8C", "sub_hin"),
            TeacherAssignmentEntity("ta_11", DEMO_SCHOOL_ID, "u_tch_5", "cls_9", "sec_9B", "sub_hin"),
            TeacherAssignmentEntity("ta_12", DEMO_SCHOOL_ID, "u_tch_6", "cls_9", "sec_9C", "sub_cs"),
            TeacherAssignmentEntity("ta_13", DEMO_SCHOOL_ID, "u_tch_6", "cls_10", "sec_10B", "sub_cs"),
            TeacherAssignmentEntity("ta_14", DEMO_SCHOOL_ID, "u_tch_7", "cls_10", "sec_10A", "sub_math"),
            TeacherAssignmentEntity("ta_15", DEMO_SCHOOL_ID, "u_tch_7", "cls_9", "sec_9A", "sub_math"),
            TeacherAssignmentEntity("ta_16", DEMO_SCHOOL_ID, "u_tch_8", "cls_10", "sec_10B", "sub_sci"),
            TeacherAssignmentEntity("ta_17", DEMO_SCHOOL_ID, "u_tch_8", "cls_8", "sec_8B", "sub_sci")
        )
        dao.insertTeacherAssignments(assignments)

        // 6. Exactly 300 Students across Classes 8–10 (9 sections: 33 or 34 per section = 300)
        val demoSections = sections.filter { it.schoolId == DEMO_SCHOOL_ID }
        val sectionCounts = listOf(34, 33, 33, 33, 34, 33, 34, 33, 33) // sum = 300
        val students = mutableListOf<StudentEntity>()
        val parentLinks = mutableListOf<ParentStudentEntity>()
        val rng = Random(2026)

        var globalIndex = 0
        demoSections.forEachIndexed { secIdx, section ->
            val count = sectionCounts[secIdx]
            val gradeNum = when (section.classId) {
                "cls_8" -> 8
                "cls_9" -> 9
                else -> 10
            }
            for (roll in 1..count) {
                globalIndex++
                val studentId = "stu_${globalIndex.toString().padStart(3, '0')}"
                val studentCode = "SUN-${gradeNum}${section.name}-${roll.toString().padStart(2, '0')}"

                // Featured recognizable students for rich demo journeys
                val fullName = when {
                    section.id == "sec_9B" && roll == 1 -> "Aarav Mehta"
                    section.id == "sec_8A" && roll == 1 -> "Ananya Mehta"
                    section.id == "sec_9B" && roll == 2 -> "Kabir Kapoor"
                    section.id == "sec_10A" && roll == 1 -> "Diya Kapoor"
                    section.id == "sec_9B" && roll == 3 -> "Rohan Verma Jr."
                    section.id == "sec_9B" && roll == 4 -> "Ishita Nair"
                    section.id == "sec_9B" && roll == 5 -> "Vihaan Sharma"
                    else -> {
                        val fn = firstNames[(globalIndex * 7 + roll) % firstNames.size]
                        val ln = lastNames[(globalIndex * 5 + secIdx) % lastNames.size]
                        "$fn $ln"
                    }
                }

                students.add(
                    StudentEntity(
                        id = studentId,
                        schoolId = DEMO_SCHOOL_ID,
                        studentCode = studentCode,
                        fullName = fullName,
                        classId = section.classId,
                        sectionId = section.id,
                        rollNumber = roll,
                        avatarColorHex = avatarColors[globalIndex % avatarColors.size],
                        admissionDate = "2025-04-05",
                        status = "active",
                        documentName = "birth_cert_${studentCode}.pdf"
                    )
                )

                // Link parents (PAR01 has Aarav Mehta in 9-B AND Ananya Mehta in 8-A; PAR02 has Kabir & Diya)
                val parentId = when (fullName) {
                    "Aarav Mehta", "Ananya Mehta" -> "u_par_1"
                    "Kabir Kapoor", "Diya Kapoor" -> "u_par_2"
                    "Rohan Verma Jr." -> "u_par_3"
                    else -> "u_par_${4 + (globalIndex % 57)}"
                }
                parentLinks.add(
                    ParentStudentEntity(
                        schoolId = DEMO_SCHOOL_ID,
                        parentUserId = parentId,
                        studentId = studentId,
                        relationship = if (parentId == "u_par_1") "Father" else "Parent"
                    )
                )
            }
        }
        // Add 2 students in Oakridge isolated tenant
        students.add(
            StudentEntity("oak_stu_1", SECOND_SCHOOL_ID, "OAK-8A-01", "Nikhil Reddy", "oak_cls_8", "oak_sec_8A", 1, 0xFF0284C7L, "2025-04-10")
        )
        dao.insertStudents(students)
        dao.insertParentStudents(parentLinks)

        val sunbeamStudents = students.filter { it.schoolId == DEMO_SCHOOL_ID }
        val aarav = sunbeamStudents.first { it.fullName == "Aarav Mehta" }
        val ananya = sunbeamStudents.first { it.fullName == "Ananya Mehta" }
        val kabir = sunbeamStudents.first { it.fullName == "Kabir Kapoor" }
        val rohanJr = sunbeamStudents.first { it.fullName == "Rohan Verma Jr." }
        val ishita = sunbeamStudents.first { it.fullName == "Ishita Nair" }
        val vihaan = sunbeamStudents.first { it.fullName == "Vihaan Sharma" }

        // 7. Attendance records across last 12 school days (fast & rich for charts & trends)
        val attendanceList = mutableListOf<AttendanceEntity>()
        val today = DateUtils.todayIso()
        val highRiskIds = setOf(kabir.id, rohanJr.id, vihaan.id) +
            sunbeamStudents.filterIndexed { idx, _ -> idx % 29 == 7 }.map { it.id }
        val yellowRiskIds = setOf(ishita.id) +
            sunbeamStudents.filterIndexed { idx, _ -> idx % 17 == 5 && idx % 29 != 7 }.map { it.id }

        for (dayOffset in 0..11) {
            val dateIso = DateUtils.daysAgoIso(dayOffset)
            for (stu in sunbeamStudents) {
                val present = when {
                    stu.id == aarav.id -> dayOffset != 6 // Present today, 92% overall
                    stu.id == ananya.id -> true // 100% present!
                    stu.id in highRiskIds -> if (dayOffset < 6) (dayOffset % 2 == 0) else true // Dropped from 100% to 50%!
                    stu.id in yellowRiskIds -> if (dayOffset < 6) (dayOffset != 1 && dayOffset != 3) else true
                    else -> rng.nextInt(100) < 92
                }
                attendanceList.add(
                    AttendanceEntity(
                        schoolId = DEMO_SCHOOL_ID,
                        studentId = stu.id,
                        classId = stu.classId,
                        sectionId = stu.sectionId,
                        dateIso = dateIso,
                        isPresent = present,
                        markedByUserId = "u_tch_1",
                        remark = if (!present && dayOffset == 0) "Informed absent" else ""
                    )
                )
            }
        }
        dao.insertAttendanceList(attendanceList)

        // 8. Marks across 3 exams (Unit Test 1, Mid-Term, Unit Test 2) for featured + section students
        val marks = mutableListOf<MarkEntity>()
        val examNames = listOf("Unit Test 1", "Mid-Term", "Unit Test 2")
        for (stu in sunbeamStudents) {
            val subIds = listOf("sub_math", "sub_sci", "sub_eng")
            for (subId in subIds) {
                val baseScore = when {
                    stu.id == aarav.id && subId == "sub_math" -> listOf(78, 84, 91)
                    stu.id == aarav.id && subId == "sub_sci" -> listOf(82, 85, 88)
                    stu.id == aarav.id -> listOf(80, 82, 86)
                    stu.id == ananya.id -> listOf(88, 91, 95)
                    stu.id == kabir.id && subId == "sub_math" -> listOf(74, 61, 48) // Two consecutive drops!
                    stu.id == rohanJr.id && subId == "sub_math" -> listOf(70, 58, 44) // Two consecutive drops!
                    stu.id == vihaan.id && subId == "sub_sci" -> listOf(68, 55, 46)
                    stu.id in highRiskIds -> listOf(72, 60, 49)
                    stu.id in yellowRiskIds -> listOf(76, 68, 63)
                    else -> {
                        val b = 68 + rng.nextInt(26)
                        listOf((b - 2).coerceIn(45, 98), b.coerceIn(45, 98), (b + 2).coerceIn(45, 99))
                    }
                }
                examNames.forEachIndexed { idx, exam ->
                    marks.add(
                        MarkEntity(
                            schoolId = DEMO_SCHOOL_ID,
                            studentId = stu.id,
                            subjectId = subId,
                            classId = stu.classId,
                            sectionId = stu.sectionId,
                            examName = exam,
                            examOrder = idx + 1,
                            score = baseScore[idx],
                            maxScore = 100,
                            remark = when {
                                baseScore[idx] >= 88 -> "Excellent consistency!"
                                baseScore[idx] < 55 -> "Needs focused revision"
                                else -> "Good progress"
                            },
                            recordedByUserId = if (subId == "sub_math") "u_tch_1" else "u_tch_2",
                            recordedAt = now - ((3 - idx) * 86_400_000L * 10)
                        )
                    )
                }
            }
        }
        dao.insertMarks(marks)

        // 9. Homework assignments
        dao.insertHomeworkList(
            listOf(
                HomeworkEntity(
                    schoolId = DEMO_SCHOOL_ID,
                    classId = "cls_9",
                    sectionId = "sec_9B",
                    subjectId = "sub_math",
                    teacherUserId = "u_tch_1",
                    title = "Linear Equations Practice Set 4.2",
                    description = "Solve exercises 1 to 10 in your Maths notebook and highlight graph intercepts.",
                    dueDateIso = DateUtils.daysFromNowIso(1),
                    attachmentName = "ch4_linear_worksheet.pdf",
                    createdAt = now - 86_400_000L
                ),
                HomeworkEntity(
                    schoolId = DEMO_SCHOOL_ID,
                    classId = "cls_9",
                    sectionId = "sec_9B",
                    subjectId = "sub_sci",
                    teacherUserId = "u_tch_2",
                    title = "Newton's Laws Lab Reflection",
                    description = "Draw a free-body diagram for two real-world forces and explain inertia.",
                    dueDateIso = DateUtils.daysFromNowIso(2),
                    attachmentName = "physics_lab_guide.pdf",
                    createdAt = now - 43_200_000L
                ),
                HomeworkEntity(
                    schoolId = DEMO_SCHOOL_ID,
                    classId = "cls_8",
                    sectionId = "sec_8A",
                    subjectId = "sub_math",
                    teacherUserId = "u_tch_1",
                    title = "Quadrilaterals Angle Sum Worksheet",
                    description = "Complete problems 1–8 and bring geometry compass tomorrow.",
                    dueDateIso = DateUtils.daysFromNowIso(1),
                    attachmentName = "quadrilaterals_sheet.pdf",
                    createdAt = now - 36_000_000L
                ),
                HomeworkEntity(
                    schoolId = DEMO_SCHOOL_ID,
                    classId = "cls_10",
                    sectionId = "sec_10C",
                    subjectId = "sub_math",
                    teacherUserId = "u_tch_1",
                    title = "Trigonometry Identities Revision",
                    description = "Board exam practice sheet — submit solutions before Friday quiz.",
                    dueDateIso = DateUtils.daysFromNowIso(3),
                    attachmentName = "trig_revision_2026.pdf",
                    createdAt = now - 20_000_000L
                )
            )
        )

        // 10. Discipline records (immutable — never hard deleted)
        dao.insertDisciplineRecords(
            listOf(
                DisciplineRecordEntity(
                    schoolId = DEMO_SCHOOL_ID,
                    studentId = kabir.id,
                    reportedByUserId = "u_tch_1",
                    reportedByName = "Anita Sharma",
                    category = "Classroom Disruption",
                    severity = "moderate",
                    note = "Repeatedly interrupted group problem-solving after two gentle reminders.",
                    attachmentName = "",
                    createdAt = now - 86_400_000L * 4
                ),
                DisciplineRecordEntity(
                    schoolId = DEMO_SCHOOL_ID,
                    studentId = kabir.id,
                    reportedByUserId = "u_tch_2",
                    reportedByName = "Rohan Verma",
                    category = "Lab Safety Breach",
                    severity = "serious",
                    note = "Handled heating apparatus without goggles during Science practical.",
                    attachmentName = "lab_safety_note.pdf",
                    createdAt = now - 86_400_000L * 1
                ),
                DisciplineRecordEntity(
                    schoolId = DEMO_SCHOOL_ID,
                    studentId = rohanJr.id,
                    reportedByUserId = "u_tch_1",
                    reportedByName = "Anita Sharma",
                    category = "Late Arrival",
                    severity = "minor",
                    note = "Arrived 20 minutes after first bell three times this week.",
                    createdAt = now - 86_400_000L * 2
                ),
                DisciplineRecordEntity(
                    schoolId = DEMO_SCHOOL_ID,
                    studentId = aarav.id,
                    reportedByUserId = "u_tch_3",
                    reportedByName = "Priya Menon",
                    category = "Uniform Reminder",
                    severity = "minor",
                    note = "Forgot sports house tie on assembly day.",
                    createdAt = now - 86_400_000L * 9
                )
            )
        )

        // 11. Positive Notes (shown prominently on Parent Dashboard!)
        dao.insertPositiveNotes(
            listOf(
                PositiveNoteEntity(
                    schoolId = DEMO_SCHOOL_ID,
                    studentId = aarav.id,
                    teacherName = "Anita Sharma (Maths)",
                    badgeTitle = "Peer Mentor Star",
                    message = "Aarav patiently helped two classmates understand quadratic graphs today. Wonderful leadership!",
                    createdAt = now - 7_200_000L
                ),
                PositiveNoteEntity(
                    schoolId = DEMO_SCHOOL_ID,
                    studentId = aarav.id,
                    teacherName = "Rohan Verma (Science)",
                    badgeTitle = "Science Fair Finalist",
                    message = "His solar water purifier prototype was selected for the inter-school showcase!",
                    createdAt = now - 86_400_000L * 3
                ),
                PositiveNoteEntity(
                    schoolId = DEMO_SCHOOL_ID,
                    studentId = ananya.id,
                    teacherName = "Priya Menon (English)",
                    badgeTitle = "Eloquent Speaker",
                    message = "Ananya delivered an inspiring morning assembly poem with remarkable confidence.",
                    createdAt = now - 14_400_000L
                )
            )
        )

        // 12. Fee Invoices & Payments across all 300 students
        val invoices = mutableListOf<FeeInvoiceEntity>()
        val payments = mutableListOf<PaymentEntity>()
        sunbeamStudents.forEachIndexed { idx, stu ->
            val termFee = when (stu.classId) {
                "cls_8" -> 14000
                "cls_9" -> 15500
                else -> 17000
            }
            val status = when {
                stu.id == aarav.id -> "paid"
                stu.id == ananya.id -> "pending"
                idx % 10 < 6 -> "paid"
                idx % 10 < 8 -> "partial"
                idx % 10 == 8 -> "pending"
                else -> "overdue"
            }
            val paidAmt = when (status) {
                "paid" -> termFee
                "partial" -> termFee / 2
                else -> 0
            }
            val invId = "inv_${stu.id}_t2"
            invoices.add(
                FeeInvoiceEntity(
                    id = invId,
                    schoolId = DEMO_SCHOOL_ID,
                    studentId = stu.id,
                    title = "Term 2 Tuition & Lab Fee",
                    amountDue = termFee,
                    amountPaid = paidAmt,
                    dueDateIso = if (status == "overdue") DateUtils.daysAgoIso(8) else DateUtils.daysFromNowIso(12),
                    status = status
                )
            )
            if (paidAmt > 0) {
                payments.add(
                    PaymentEntity(
                        id = "pay_${stu.id}_1",
                        schoolId = DEMO_SCHOOL_ID,
                        invoiceId = invId,
                        studentId = stu.id,
                        amount = paidAmt,
                        method = if (idx % 2 == 0) "UPI" else "Bank Transfer",
                        receiptNo = "RCP-2026-${(1000 + idx)}",
                        paidAt = now - (idx % 20) * 86_400_000L,
                        recordedByUserId = "u_adm_1"
                    )
                )
            }
        }
        dao.insertInvoices(invoices)
        dao.insertPayments(payments)

        // 13. Account Ledger Entries (Income & Expenses)
        dao.insertAccountEntries(
            listOf(
                AccountEntryEntity(schoolId = DEMO_SCHOOL_ID, entryType = "income", category = "Term 2 Tuition", description = "Online UPI batch collection (32 students)", amount = 486000, dateIso = today, recordedByName = "Rajesh Kulkarni", createdAt = now - 3_600_000L),
                AccountEntryEntity(schoolId = DEMO_SCHOOL_ID, entryType = "income", category = "Transport Fee", description = "School bus pass renewals — Route A & B", amount = 64000, dateIso = DateUtils.daysAgoIso(1), recordedByName = "Kavita Nair", createdAt = now - 86_400_000L),
                AccountEntryEntity(schoolId = DEMO_SCHOOL_ID, entryType = "expense", category = "Science Lab Equipment", description = "Microscope lenses & physics kits", amount = 42500, dateIso = today, recordedByName = "Rajesh Kulkarni", createdAt = now - 5_000_000L),
                AccountEntryEntity(schoolId = DEMO_SCHOOL_ID, entryType = "expense", category = "Library Books", description = "NCERT & Olympiad reference collection", amount = 28000, dateIso = DateUtils.daysAgoIso(2), recordedByName = "Kavita Nair", createdAt = now - 172_800_000L),
                AccountEntryEntity(schoolId = DEMO_SCHOOL_ID, entryType = "expense", category = "Campus Utilities", description = "Solar backup maintenance & electricity", amount = 36500, dateIso = DateUtils.daysAgoIso(4), recordedByName = "Rajesh Kulkarni", createdAt = now - 345_600_000L)
            )
        )

        // 14. Notices & Events Calendar
        dao.insertNotices(
            listOf(
                NoticeEntity(schoolId = DEMO_SCHOOL_ID, targetClassId = null, title = "Annual Science & Innovation Exhibition", body = "Parents are warmly invited to visit student stalls in the sunlit courtyard from 10 AM to 2 PM.", eventDateIso = DateUtils.daysFromNowIso(6), category = "event", postedByName = "Dr. Meera Deshmukh", createdAt = now - 10_000_000L),
                NoticeEntity(schoolId = DEMO_SCHOOL_ID, targetClassId = "cls_9", title = "Class 9 Maths Quiz on Friday", body = "Chapters 3 & 4 (Coordinate Geometry and Linear Equations). Bring graph sheets.", eventDateIso = DateUtils.daysFromNowIso(3), category = "exam", postedByName = "Anita Sharma", createdAt = now - 25_000_000L),
                NoticeEntity(schoolId = DEMO_SCHOOL_ID, targetClassId = null, title = "Parent-Teacher Dialogue Day", body = "Book your 15-minute slot directly through the Parent portal to meet your child's class teacher.", eventDateIso = DateUtils.daysFromNowIso(10), category = "announcement", postedByName = "Rajesh Kulkarni", createdAt = now - 90_000_000L),
                NoticeEntity(schoolId = DEMO_SCHOOL_ID, targetClassId = "cls_10", title = "Class 10 Pre-Board Timetable Published", body = "Mock exams begin next month. Extra doubt-clearing sessions run every Wednesday afternoon.", eventDateIso = DateUtils.daysFromNowIso(18), category = "exam", postedByName = "Dr. Meera Deshmukh", createdAt = now - 140_000_000L)
            )
        )

        // 15. Notifications for Parent & Principal
        dao.insertNotifications(
            listOf(
                NotificationEntity(schoolId = DEMO_SCHOOL_ID, recipientUserId = "u_par_1", studentId = aarav.id, type = "homework", title = "New Maths Homework (9-B)", message = "Linear Equations Practice Set 4.2 due tomorrow.", isRead = false, createdAt = now - 3_600_000L),
                NotificationEntity(schoolId = DEMO_SCHOOL_ID, recipientUserId = "u_par_1", studentId = aarav.id, type = "positive", title = "Praise from Anita Sharma", message = "Aarav earned the Peer Mentor Star badge today!", isRead = false, createdAt = now - 7_200_000L),
                NotificationEntity(schoolId = DEMO_SCHOOL_ID, recipientUserId = "u_par_1", studentId = ananya.id, type = "fee_due", title = "Term 2 Fee Reminder (Ananya)", message = "Invoice Term 2 Tuition & Lab Fee (₹14,000) is due in 12 days.", isRead = false, createdAt = now - 40_000_000L),
                NotificationEntity(schoolId = DEMO_SCHOOL_ID, recipientUserId = "u_par_2", studentId = kabir.id, type = "discipline", title = "Discipline Note: Serious (Kabir)", message = "Lab Safety Breach logged by Rohan Verma. Please review.", isRead = false, createdAt = now - 20_000_000L),
                NotificationEntity(schoolId = DEMO_SCHOOL_ID, recipientUserId = "u_prin_1", studentId = kabir.id, type = "discipline", title = "Serious Discipline Alert — Kabir Kapoor (9-B)", message = "Lab Safety Breach logged by Rohan Verma. Strike count: 5.", isRead = false, createdAt = now - 20_000_000L)
            )
        )

        // 16. Pending Leave Requests & Admissions for Approvals
        dao.insertLeaveRequests(
            listOf(
                LeaveRequestEntity(schoolId = DEMO_SCHOOL_ID, studentId = aarav.id, parentUserId = "u_par_1", fromDateIso = DateUtils.daysFromNowIso(4), toDateIso = DateUtils.daysFromNowIso(5), reason = "Family wedding out of town", status = "pending", createdAt = now - 18_000_000L),
                LeaveRequestEntity(schoolId = DEMO_SCHOOL_ID, studentId = kabir.id, parentUserId = "u_par_2", fromDateIso = DateUtils.daysFromNowIso(1), toDateIso = DateUtils.daysFromNowIso(2), reason = "Dental appointment & recovery", status = "pending", createdAt = now - 9_000_000L)
            )
        )

        dao.insertAdmissions(
            listOf(
                AdmissionApplicationEntity(schoolId = DEMO_SCHOOL_ID, applicantName = "Rhea Deshpande", parentName = "Milind Deshpande", parentPhone = "9822334455", parentEmail = "milind.d@mail.com", targetClassId = "cls_8", targetSectionId = "sec_8B", documentName = "transfer_cert_rhea.pdf", status = "pending", createdAt = now - 15_000_000L),
                AdmissionApplicationEntity(schoolId = DEMO_SCHOOL_ID, applicantName = "Samarth Joshi", parentName = "Pooja Joshi", parentPhone = "9822334466", parentEmail = "pooja.j@mail.com", targetClassId = "cls_9", targetSectionId = "sec_9A", documentName = "report_card_samarth.pdf", status = "pending", createdAt = now - 29_000_000L)
            )
        )

        // 17. Pre-compute Early Support Insights (Risk Flags) for all 300 students
        val riskFlags = sunbeamStudents.map { stu ->
            val isRed = stu.id in highRiskIds
            val isYellow = stu.id in yellowRiskIds
            when {
                stu.id == kabir.id -> RiskFlagEntity(
                    schoolId = DEMO_SCHOOL_ID,
                    studentId = stu.id,
                    level = "red",
                    attendanceRecentPct = 76,
                    attendancePreviousPct = 95,
                    marksSummary = "Two consecutive drops in Maths (74 -> 61 -> 48)",
                    disciplineStrikes = 5,
                    homeworkCompletionPct = 55,
                    reasonsText = "Attendance fell from 95% to 76% in 6 weeks; two consecutive drops in Maths; 2 recent discipline notes (5 strike points).",
                    suggestedAction = "Schedule a gentle 1-on-1 check-in with Kabir, call parent Rekha Kapoor, and offer Maths doubt-clearing support.",
                    status = "active",
                    computedAt = now - 12_000_000L
                )
                stu.id == rohanJr.id -> RiskFlagEntity(
                    schoolId = DEMO_SCHOOL_ID,
                    studentId = stu.id,
                    level = "red",
                    attendanceRecentPct = 78,
                    attendancePreviousPct = 94,
                    marksSummary = "Two consecutive drops in Maths (70 -> 58 -> 44)",
                    disciplineStrikes = 1,
                    homeworkCompletionPct = 62,
                    reasonsText = "Attendance fell from 94% to 78% in 6 weeks; two consecutive drops in Maths; 3 late arrivals recorded.",
                    suggestedAction = "Talk warmly with the student about morning routines and arrange extra guided Maths practice.",
                    status = "active",
                    computedAt = now - 12_000_000L
                )
                isRed -> RiskFlagEntity(
                    schoolId = DEMO_SCHOOL_ID,
                    studentId = stu.id,
                    level = "red",
                    attendanceRecentPct = 75,
                    attendancePreviousPct = 93,
                    marksSummary = "Consecutive dip across Maths & Science assessments",
                    disciplineStrikes = 2,
                    homeworkCompletionPct = 58,
                    reasonsText = "Attendance fell from 93% to 75% over 6 weeks; scores dipped across 2 consecutive unit tests; homework completion at 58%.",
                    suggestedAction = "Call parent to check wellbeing and connect with school counsellor for a supportive study plan.",
                    status = "active",
                    computedAt = now - 12_000_000L
                )
                isYellow -> RiskFlagEntity(
                    schoolId = DEMO_SCHOOL_ID,
                    studentId = stu.id,
                    level = "yellow",
                    attendanceRecentPct = 84,
                    attendancePreviousPct = 94,
                    marksSummary = "Slight dip in recent Unit Test 2 (-8 pts)",
                    disciplineStrikes = 0,
                    homeworkCompletionPct = 76,
                    reasonsText = "Attendance eased from 94% to 84% recently; mild dip in Unit Test 2 scores.",
                    suggestedAction = "Check in casually after class and suggest peer study group practice.",
                    status = "active",
                    computedAt = now - 12_000_000L
                )
                else -> RiskFlagEntity(
                    schoolId = DEMO_SCHOOL_ID,
                    studentId = stu.id,
                    level = "green",
                    attendanceRecentPct = 95,
                    attendancePreviousPct = 94,
                    marksSummary = "Steady or improving scores across subjects",
                    disciplineStrikes = 0,
                    homeworkCompletionPct = 94,
                    reasonsText = "Consistent attendance (95%), steady assessment scores, and strong homework engagement.",
                    suggestedAction = "Continue encouraging strengths and share a positive note with parents.",
                    status = "active",
                    computedAt = now - 12_000_000L
                )
            }
        }
        dao.insertRiskFlags(riskFlags)

        // 18. Initial Audit Logs
        dao.insertAuditLogs(
            listOf(
                AuditLogEntity(schoolId = DEMO_SCHOOL_ID, actorUserId = "u_adm_1", actorRole = "admin", action = "WORKSPACE_INITIALIZED", targetEntity = "school", targetId = DEMO_SCHOOL_CODE, details = "Provisioned Sunbeam Public Academy with 300 students across Classes 8–10, 8 teachers, 3 admins, 1 principal.", createdAt = now - 86_400_000L * 5),
                AuditLogEntity(schoolId = DEMO_SCHOOL_ID, actorUserId = "u_tch_2", actorRole = "teacher", action = "DISCIPLINE_CREATED", targetEntity = "discipline_records", targetId = kabir.studentCode, details = "Logged Serious Lab Safety Breach; notified parent Rekha Kapoor and Principal Dr. Meera Deshmukh.", createdAt = now - 86_400_000L),
                AuditLogEntity(schoolId = DEMO_SCHOOL_ID, actorUserId = "u_adm_1", actorRole = "admin", action = "PAYMENT_RECORDED", targetEntity = "payments", targetId = "RCP-2026-1000", details = "Recorded ₹15,500 Term 2 tuition payment via UPI for Aarav Mehta.", createdAt = now - 18_000_000L),
                AuditLogEntity(schoolId = DEMO_SCHOOL_ID, actorUserId = "system", actorRole = "system", action = "NIGHTLY_EARLY_SUPPORT_JOB", targetEntity = "risk_flags", targetId = DEMO_SCHOOL_CODE, details = "Recomputed Early Support Insights across 300 students.", createdAt = now - 12_000_000L)
            )
        )
    }
}
