package com.example.data.ai

import android.util.Log
import com.example.data.local.RiskFlagEntity
import com.google.firebase.Firebase
import com.google.firebase.ai.ai
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.TimeoutCancellationException
import kotlinx.coroutines.withTimeout

private const val TAG = "EarlySupportAiService"

sealed interface AiSummaryResult {
    data class Success(val summary: String) : AiSummaryResult
    data class Error(val message: String) : AiSummaryResult
}

class EarlySupportAiService {
    private val model by lazy {
        Firebase.ai.generativeModel("gemini-3.8-flash")
    }

    suspend fun generateKindSupportSummary(
        studentFirstName: String,
        classLabel: String,
        flag: RiskFlagEntity
    ): AiSummaryResult {
        val prompt = """
            You are assisting a caring school teacher and principal in a school portal called SchoolSphere.
            Write a short, warm, kind, constructive 2-3 sentence summary strictly based on these stored school numbers for $studentFirstName ($classLabel).
            
            STRICT RULES:
            - Never make disciplinary or academic decisions.
            - Never predict, diagnose, or label the child's future or character.
            - Use gentle, human, supportive language focused on noticing patterns early and offering encouragement.
            - Plain text only (no markdown, no bullet points).
            
            Stored metrics:
            - Support tier: ${flag.level.uppercase()}
            - Attendance trend: ${flag.attendancePreviousPct}% previously -> ${flag.attendanceRecentPct}% recently
            - Assessment pattern: ${flag.marksSummary}
            - Discipline strike points: ${flag.disciplineStrikes}
            - Homework completion: ${flag.homeworkCompletionPct}%
            - Key observed factors: ${flag.reasonsText}
            - Suggested supportive step: ${flag.suggestedAction}
        """.trimIndent()

        return try {
            val response = withTimeout(60_000L) {
                model.generateContent(prompt)
            }
            val text = response.text?.trim()
            if (!text.isNullOrBlank()) {
                AiSummaryResult.Success(text)
            } else {
                AiSummaryResult.Error("AI returned an empty summary. Please try again.")
            }
        } catch (e: TimeoutCancellationException) {
            Log.e(TAG, "Early Support AI summary timed out", e)
            AiSummaryResult.Error("Summary generation timed out after 60 seconds. Please try again.")
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            Log.e(TAG, "Firebase AI generation failed", e)
            AiSummaryResult.Error(e.localizedMessage ?: "Unable to generate AI summary right now.")
        }
    }
}
