package com.example.data.model

import androidx.compose.ui.graphics.Color
import com.example.ui.theme.CoralAccent
import com.example.ui.theme.CoralContainer
import com.example.ui.theme.LeafGreenContainer
import com.example.ui.theme.LeafGreenPrimary
import com.example.ui.theme.SkyBlueContainer
import com.example.ui.theme.SkyBluePrimary
import com.example.ui.theme.SunshineYellow
import com.example.ui.theme.SunshineYellowContainer

enum class UserRole(val dbValue: String, val routePrefix: String) {
    TEACHER("teacher", "/teacher"),
    PARENT("parent", "/parent"),
    ADMIN("admin", "/admin"),
    PRINCIPAL("principal", "/principal");

    fun accentColor(): Color = when (this) {
        TEACHER -> SkyBluePrimary
        PARENT -> LeafGreenPrimary
        ADMIN -> CoralAccent
        PRINCIPAL -> SunshineYellow
    }

    fun containerColor(): Color = when (this) {
        TEACHER -> SkyBlueContainer
        PARENT -> LeafGreenContainer
        ADMIN -> CoralContainer
        PRINCIPAL -> SunshineYellowContainer
    }

    companion object {
        fun fromDb(value: String): UserRole =
            entries.firstOrNull { it.dbValue.equals(value, ignoreCase = true) } ?: PARENT
    }
}

enum class AppLanguage(val code: String, val nativeLabel: String) {
    EN("en", "English"),
    HI("hi", "हिन्दी")
}

enum class DisciplineSeverity(val dbValue: String, val strikeWeight: Int) {
    MINOR("minor", 1),
    MODERATE("moderate", 2),
    SERIOUS("serious", 3);

    companion object {
        fun fromDb(value: String): DisciplineSeverity =
            entries.firstOrNull { it.dbValue.equals(value, ignoreCase = true) } ?: MINOR
    }
}

enum class RiskLevel(val dbValue: String) {
    GREEN("green"),
    YELLOW("yellow"),
    RED("red");

    companion object {
        fun fromDb(value: String): RiskLevel =
            entries.firstOrNull { it.dbValue.equals(value, ignoreCase = true) } ?: GREEN
    }
}

enum class FeeStatus(val dbValue: String) {
    PAID("paid"),
    PARTIAL("partial"),
    PENDING("pending"),
    OVERDUE("overdue");

    companion object {
        fun fromDb(value: String): FeeStatus =
            entries.firstOrNull { it.dbValue.equals(value, ignoreCase = true) } ?: PENDING
    }
}

enum class ApprovalStatus(val dbValue: String) {
    PENDING("pending"),
    APPROVED("approved"),
    REJECTED("rejected");

    companion object {
        fun fromDb(value: String): ApprovalStatus =
            entries.firstOrNull { it.dbValue.equals(value, ignoreCase = true) } ?: PENDING
    }
}

enum class AccountEntryType(val dbValue: String) {
    INCOME("income"),
    EXPENSE("expense");

    companion object {
        fun fromDb(value: String): AccountEntryType =
            entries.firstOrNull { it.dbValue.equals(value, ignoreCase = true) } ?: INCOME
    }
}
