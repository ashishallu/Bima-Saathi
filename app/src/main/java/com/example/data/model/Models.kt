package com.example.data.model

import androidx.annotation.Keep

enum class AppLanguage(
    val code: String,
    val displayName: String,
    val nativeName: String,
    val localeTag: String
) {
    HI("HI", "Hindi", "हिन्दी", "hi-IN"),
    TE("TE", "Telugu", "తెలుగు", "te-IN"),
    TA("TA", "Tamil", "தமிழ்", "ta-IN"),
    EN("EN", "English", "English", "en-IN"),
    MR("MR", "Marathi", "मराठी", "mr-IN"),
    KN("KN", "Kannada", "ಕನ್ನಡ", "kn-IN");

    companion object {
        fun fromCode(raw: String?): AppLanguage =
            entries.firstOrNull { it.code.equals(raw, ignoreCase = true) } ?: EN
    }
}

enum class UserRole(val label: String) {
    CALLER("Family / Caller"),
    HELPER("NGO Helper"),
    VERIFIER("Field Verifier (Vet / Surveyor / Doctor)")
}

enum class CaseStatus(val label: String) {
    INTAKE("Intake"),
    IDENTITY_PENDING("Identity Pending"),
    DETAILS_PENDING("Details Pending"),
    DOCUMENTS_PENDING("Documents Pending"),
    VERIFIER_PENDING("Verifier Pending"),
    HELPER_REVIEW("Helper Review"),
    CHANGES_NEEDED("Changes Needed"),
    READY_TO_PRINT("Ready to Print"),
    SUBMITTED("Submitted"),
    INSURER_QUERY("Insurer Query"),
    SETTLED("Settled"),
    REJECTED("Rejected"),
    WITHDRAWN("Withdrawn");

    fun isTerminal(): Boolean = this == SETTLED || this == REJECTED || this == WITHDRAWN

    fun isActive(): Boolean = !isTerminal()

    companion object {
        fun fromName(raw: String?): CaseStatus =
            entries.firstOrNull { it.name == raw } ?: INTAKE
    }
}

enum class VerificationStatus {
    NEEDS_CONFIRMATION,
    VERIFIED;

    companion object {
        fun fromName(raw: String?): VerificationStatus =
            entries.firstOrNull { it.name == raw } ?: NEEDS_CONFIRMATION
    }
}

enum class TaskStatus {
    OPEN,
    ACCEPTED,
    SCHEDULED,
    COMPLETED;

    companion object {
        fun fromName(raw: String?): TaskStatus =
            entries.firstOrNull { it.name == raw } ?: OPEN
    }
}

@Keep
data class UserProfileRecord(
    val fullName: String = "Anand Rao",
    val village: String = "Suryapet Palli",
    val district: String = "Suryapet",
    val aadhaarNumber: String = "482910345612",
    val aadhaarLinkedMobile: String = "9848011223",
    val insuranceProvider: String = "Agriculture Insurance Company of India (PMFBY)",
    val policyType: String = "PMFBY Crop & Livestock Protection",
    val policyNumber: String = "PMFBY-TS-2026-88421"
) {
    fun maskedAadhaar(): String {
        val digits = aadhaarNumber.filter { it.isDigit() }
        return if (digits.length >= 4) "XXXX-XXXX-${digits.takeLast(4)}" else "Not provided"
    }
}

@Keep
data class GeneratedDocumentRecord(
    val id: String = "",
    val caseId: String = "",
    val title: String = "",
    val subtitle: String = "",
    val schemeCode: String = "C",
    val filePath: String = "",
    val createdDateLabel: String = "",
    val createdEpochMs: Long = 0L,
    val helperApproved: Boolean = false,
    val mimeType: String = "application/pdf",
    val sourceType: String = "CLAIM_PACKET",
    val sourceEmail: String = "",
    val extractedSummary: String = "",
    val policyNumber: String = ""
)

@Keep
data class ChatMessageItem(
    val id: String,
    val isUser: Boolean,
    val text: String,
    val citations: List<Pair<String, String>> = emptyList(),
    val timestampLabel: String = "",
    val imageUri: String? = null,
    val extractedPolicy: ExtractedPolicyDraft? = null,
    val policySaved: Boolean = false
)

@Keep
data class FamilyRecord(
    val id: String = "",
    val userId: String = "",
    val headName: String = "",
    val village: String = "",
    val district: String = "",
    val language: String = "EN",
    val registeredMobile: String = "",
    val dob: String = "",
    val panMasked: String = "",
    val deceasedFlag: Boolean = false,
    val incapacitatedFlag: Boolean = false,
    val nomineeName: String = "",
    val nomineeMobile: String = "",
    val nomineeMinorFlag: Boolean = false,
    val appointeeName: String = "",
    val legalHeirName: String = "",
    val members: List<Map<String, String>> = emptyList(),
    val failedOtpAttempts: Long = 0L,
    val lockedUntilEpochMs: Long = 0L,
    val consentRecorded: Boolean = true
)

@Keep
data class PolicyRecord(
    val id: String = "",
    val userId: String = "",
    val familyId: String = "",
    val memberName: String = "",
    val insurer: String = "",
    val schemeCode: String = "",
    val schemeName: String = "",
    val policyNumber: String = "",
    val nomineeName: String = "",
    val sumInsured: String = "",
    val premium: String = "",
    val startDate: String = "",
    val endDate: String = "",
    val exclusions: List<String> = emptyList(),
    val coverageDetails: String = "",
    val intimationHours: Long = 0L,
    val humanConfirmed: Boolean = false,
    val lostPolicyFlag: Boolean = false
)

@Keep
data class ClaimCase(
    val id: String = "",
    val userId: String = "",
    val caseNumber: String = "",
    val familyId: String = "",
    val policyId: String = "",
    val claimantName: String = "",
    val claimantMobile: String = "",
    val schemeCode: String = "",
    val claimType: String = "",
    val status: String = CaseStatus.INTAKE.name,
    val eventDate: String = "",
    val eventTime: String = "",
    val eventEpochMs: Long = 0L,
    val eventPlace: String = "",
    val incidentDescription: String = "",
    val answers: Map<String, String> = emptyMap(),
    val documentStatuses: Map<String, String> = emptyMap(),
    val deadlineEpochMs: Long = 0L,
    val deadlineLabel: String = "",
    val assignedHelper: String = "",
    val assignedVerifier: String = "",
    val submissionChannel: String = "",
    val insurerReferenceNumber: String = "",
    val rejectionReason: String = "",
    val settlementAmount: String = "",
    val helperApproved: Boolean = false,
    val consentToStore: Boolean = false,
    val consentToShareVerifier: Boolean = false,
    val consentToSubmit: Boolean = false,
    val unverifiedIntakeFlag: Boolean = false,
    val duplicateWarning: String = "",
    val transcript: List<String> = emptyList(),
    val history: List<String> = emptyList(),
    val language: String = "EN"
)

@Keep
data class ChecklistRecord(
    val id: String = "",
    val userId: String = "",
    val schemeCode: String = "",
    val schemeName: String = "",
    val claimType: String = "",
    val category: String = "",
    val questions: List<String> = emptyList(),
    val mandatoryDocs: List<String> = emptyList(),
    val conditionalDocs: List<String> = emptyList(),
    val optionalDocs: List<String> = emptyList(),
    val deadlineRule: String = "",
    val deadlineHours: Long = -1L,
    val verifierRole: String = "",
    val submissionChannel: String = "",
    val sourceName: String = "",
    val sourceUrl: String = "",
    val lastCheckedDate: String = "",
    val verificationStatus: String = VerificationStatus.NEEDS_CONFIRMATION.name,
    val guidanceEn: String = "",
    val guidanceHi: String = "",
    val guidanceTe: String = ""
)

@Keep
data class WorkflowTask(
    val id: String = "",
    val userId: String = "",
    val taskType: String = "",
    val caseId: String = "",
    val familyId: String = "",
    val title: String = "",
    val description: String = "",
    val assignedRole: String = "HELPER",
    val assignedTo: String = "",
    val status: String = TaskStatus.OPEN.name,
    val visitTime: String = "",
    val reportDate: String = "",
    val observations: String = "",
    val timeOfDeath: String = "",
    val reportAttachedName: String = "",
    val newMobileRequested: String = "",
    val priorityUrgent: Boolean = false
)

@Keep
data class DemoSmsMessage(
    val id: String = "",
    val userId: String = "",
    val recipientMobile: String = "",
    val category: String = "CASE_UPDATE",
    val title: String = "",
    val body: String = "",
    val otpCode: String = "",
    val expiresAtEpochMs: Long = 0L,
    val simulatedDateLabel: String = "",
    val readFlag: Boolean = false
)

@Keep
data class AuditLogEntry(
    val id: String = "",
    val userId: String = "",
    val action: String = "",
    val actor: String = "",
    val targetId: String = "",
    val summary: String = "",
    val timestampLabel: String = ""
)

data class ReminderCallItem(
    val id: String,
    val targetName: String,
    val mobile: String,
    val reason: String,
    val urgencyLabel: String,
    val language: AppLanguage
)

data class ExtractedPolicyDraft(
    val insurer: String = "",
    val schemeCode: String = "K",
    val schemeName: String = "",
    val policyNumber: String = "",
    val memberName: String = "",
    val nomineeName: String = "",
    val sumInsured: String = "",
    val premium: String = "",
    val startDate: String = "",
    val endDate: String = "",
    val exclusions: List<String> = emptyList(),
    val coverageDetails: String = ""
)

data class DroppedCallSnapshot(
    val language: AppLanguage,
    val stepLabel: String,
    val mode: String,
    val registeredMobile: String,
    val authenticatedFamilyId: String?,
    val activeCaseId: String?,
    val transcript: List<String>,
    val savedAtEpochMs: Long
)
