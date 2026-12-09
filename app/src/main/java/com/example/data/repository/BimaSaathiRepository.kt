package com.example.data.repository

import android.content.Context
import android.util.Log
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import com.example.data.model.AppLanguage
import com.example.data.model.AuditLogEntry
import com.example.data.model.CaseStatus
import com.example.data.model.ChecklistRecord
import com.example.data.model.ClaimCase
import com.example.data.model.DemoSmsMessage
import com.example.data.model.DroppedCallSnapshot
import com.example.data.model.FamilyRecord
import com.example.data.model.GeneratedDocumentRecord
import com.example.data.model.PolicyRecord
import com.example.data.model.ReminderCallItem
import com.example.data.model.UserProfileRecord
import com.example.data.model.WorkflowTask
import com.example.data.seed.DemoSeedData
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import org.json.JSONArray
import org.json.JSONObject
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import java.util.UUID

private val Context.bimaCacheStore by preferencesDataStore(name = "bima_saathi_cache")

class BimaSaathiRepository private constructor(
    val currentUserId: String,
    private val appContext: Context?,
    initialNowEpochMs: Long
) {
    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.IO)
    private val persistMutex = Mutex()
    private val restoreGuardLock = Any()
    @Volatile
    private var localMutatedBeforeRestore = false

    private val _simulatedNowEpochMs = MutableStateFlow(initialNowEpochMs)
    val simulatedNowEpochMs: StateFlow<Long> = _simulatedNowEpochMs.asStateFlow()

    private val _families = MutableStateFlow<List<FamilyRecord>>(emptyList())
    val families: StateFlow<List<FamilyRecord>> = _families.asStateFlow()

    private val _policies = MutableStateFlow<List<PolicyRecord>>(emptyList())
    val policies: StateFlow<List<PolicyRecord>> = _policies.asStateFlow()

    private val _cases = MutableStateFlow<List<ClaimCase>>(emptyList())
    val cases: StateFlow<List<ClaimCase>> = _cases.asStateFlow()

    private val _checklists = MutableStateFlow<List<ChecklistRecord>>(DemoSeedData.seedChecklists(currentUserId))
    val checklists: StateFlow<List<ChecklistRecord>> = _checklists.asStateFlow()

    private val _tasks = MutableStateFlow<List<WorkflowTask>>(emptyList())
    val tasks: StateFlow<List<WorkflowTask>> = _tasks.asStateFlow()

    private val _smsMessages = MutableStateFlow<List<DemoSmsMessage>>(emptyList())
    val smsMessages: StateFlow<List<DemoSmsMessage>> = _smsMessages.asStateFlow()

    private val _auditLogs = MutableStateFlow<List<AuditLogEntry>>(emptyList())
    val auditLogs: StateFlow<List<AuditLogEntry>> = _auditLogs.asStateFlow()

    private val _droppedCall = MutableStateFlow<DroppedCallSnapshot?>(null)
    val droppedCall: StateFlow<DroppedCallSnapshot?> = _droppedCall.asStateFlow()

    private val _hasChosenLanguage = MutableStateFlow(false)
    val hasChosenLanguage: StateFlow<Boolean> = _hasChosenLanguage.asStateFlow()

    private val _preferredLanguage = MutableStateFlow(AppLanguage.EN)
    val preferredLanguage: StateFlow<AppLanguage> = _preferredLanguage.asStateFlow()

    private val _userProfile = MutableStateFlow(UserProfileRecord())
    val userProfile: StateFlow<UserProfileRecord> = _userProfile.asStateFlow()

    private val _generatedDocuments = MutableStateFlow<List<GeneratedDocumentRecord>>(emptyList())
    val generatedDocuments: StateFlow<List<GeneratedDocumentRecord>> = _generatedDocuments.asStateFlow()

    private val _syncError = MutableStateFlow<String?>(null)
    val syncError: StateFlow<String?> = _syncError.asStateFlow()

    private val _isSeeding = MutableStateFlow(false)
    val isSeeding: StateFlow<Boolean> = _isSeeding.asStateFlow()

    // Webhook stubs (n8n disabled; in-app notifications still run cleanly)
    private val n8nNewCaseUrl: String = ""
    private val n8nVerifierUrl: String = ""
    private val n8nReminderUrl: String = ""

    companion object {
        private const val TAG = "BimaSaathiRepo"
        private val KEY_WORKSPACE_JSON = stringPreferencesKey("workspace_snapshot_json")
        private val KEY_DROPPED_CALL = stringPreferencesKey("dropped_call_json")
        private val KEY_LANGUAGE_CHOSEN = booleanPreferencesKey("language_chosen_v2")
        private val KEY_PREFERRED_LANG = stringPreferencesKey("preferred_lang_code")

        private val LEGACY_DUMMY_FAMILY_IDS = setOf("fam_en_anand", "fam_hi_rameshwar", "fam_te_lakshmi")
        private val LEGACY_DUMMY_POLICY_IDS = setOf(
            "pol_pmfby_101", "pol_hlt_102", "pol_liv_201", "pol_pmjjby_202", "pol_pmsby_301", "pol_pmjay_302"
        )
        private val LEGACY_DUMMY_CASE_IDS = setOf("case_bs_2026_0001", "case_bs_2026_0002", "case_bs_2026_0003")
        private val LEGACY_DUMMY_TASK_IDS = setOf("task_vet_buffalo", "task_helper_crop")
        private val LEGACY_DUMMY_SMS_IDS = setOf("sms_seed_renewal_7d", "sms_seed_crop_deadline", "sms_seed_buffalo_reminder")
        private val LEGACY_DUMMY_AUDIT_IDS = setOf("audit_seed_1")

        fun createLocalWorkspace(
            context: Context,
            userId: String = "local_bima_workspace"
        ): BimaSaathiRepository {
            val nowMs = System.currentTimeMillis()
            val repo = BimaSaathiRepository(
                currentUserId = userId,
                appContext = context.applicationContext,
                initialNowEpochMs = nowMs
            )
            // Real-data workspace: keep ONLY factual official government scheme reference checklists;
            // zero dummy families, policies, cases, tasks, SMS, or documents.
            repo._checklists.value = DemoSeedData.seedChecklists(userId)
            repo.loadOrInitializeLocalWorkspace()
            return repo
        }

        fun createInMemoryForTest(
            userId: String = "test_uid",
            initialNowEpochMs: Long = 1_796_200_000_000L
        ): BimaSaathiRepository {
            val repo = BimaSaathiRepository(userId, null, initialNowEpochMs)
            repo.seedInMemoryOnly(initialNowEpochMs)
            return repo
        }
    }

    private fun seedInMemoryOnly(nowMs: Long) {
        _checklists.value = DemoSeedData.seedChecklists(currentUserId)
        _families.value = DemoSeedData.seedFamilies(currentUserId)
        _policies.value = DemoSeedData.seedPolicies(currentUserId, nowMs)
        _cases.value = DemoSeedData.seedCases(currentUserId, nowMs)
        _tasks.value = DemoSeedData.seedTasks(currentUserId)
        _smsMessages.value = DemoSeedData.seedSmsMessages(currentUserId, nowMs)
        _auditLogs.value = DemoSeedData.seedAuditLogs(currentUserId, nowMs)
        _generatedDocuments.value = emptyList()
    }

    private fun loadOrInitializeLocalWorkspace() {
        val ctx = appContext ?: return
        scope.launch {
            persistMutex.withLock {
                try {
                    val prefs = ctx.bimaCacheStore.data.first()
                    val savedWorkspace = prefs[KEY_WORKSPACE_JSON]
                    val chosen = prefs[KEY_LANGUAGE_CHOSEN] ?: false
                    val savedLang = prefs[KEY_PREFERRED_LANG]?.let { AppLanguage.fromCode(it) }
                    val savedDropped = prefs[KEY_DROPPED_CALL]?.let { parseDroppedCall(it) }

                    var cleanedLegacyDummy = false
                    synchronized(restoreGuardLock) {
                        if (localMutatedBeforeRestore) return@synchronized
                        _hasChosenLanguage.value = chosen
                        if (savedLang != null) {
                            _preferredLanguage.value = savedLang
                        }
                        if (savedDropped != null) {
                            _droppedCall.value = savedDropped
                        }
                        if (!savedWorkspace.isNullOrBlank()) {
                            cleanedLegacyDummy = restoreWorkspaceFromJson(savedWorkspace)
                        }
                    }
                    if ((savedWorkspace.isNullOrBlank() || cleanedLegacyDummy) && !localMutatedBeforeRestore) {
                        persistWorkspaceSnapshotUnlocked(ctx)
                    }
                } catch (e: Exception) {
                    Log.w(TAG, "Local workspace load failed: ${e.message}")
                }
            }
        }
    }

    suspend fun setPreferredLanguage(lang: AppLanguage, markChosen: Boolean = true) {
        synchronized(restoreGuardLock) {
            localMutatedBeforeRestore = true
            _preferredLanguage.value = lang
            if (markChosen) {
                _hasChosenLanguage.value = true
            }
        }
        val ctx = appContext ?: return
        try {
            ctx.bimaCacheStore.edit {
                it[KEY_PREFERRED_LANG] = lang.code
                if (markChosen) {
                    it[KEY_LANGUAGE_CHOSEN] = true
                }
            }
        } catch (e: Exception) {
            Log.w(TAG, "Failed persisting language pref: ${e.message}")
        }
    }

    suspend fun updateUserProfile(profile: UserProfileRecord): Result<UserProfileRecord> {
        val normalized = profile.copy(
            fullName = profile.fullName.trim().take(120),
            village = profile.village.trim().take(120),
            district = profile.district.trim().take(120),
            aadhaarNumber = profile.aadhaarNumber.filter { it.isDigit() }.take(12),
            aadhaarLinkedMobile = profile.aadhaarLinkedMobile.filter { it.isDigit() }.takeLast(10),
            insuranceProvider = profile.insuranceProvider.trim().take(160),
            policyType = profile.policyType.trim().take(160),
            policyNumber = profile.policyNumber.trim().take(80)
        )
        synchronized(restoreGuardLock) {
            localMutatedBeforeRestore = true
            _userProfile.value = normalized
        }

        // Keep primary real family & policy synchronized with user's entered profile
        if (normalized.fullName.isNotBlank() || normalized.village.isNotBlank() || normalized.aadhaarLinkedMobile.isNotBlank()) {
            val famList = _families.value
            val targetFam = famList.firstOrNull { it.id == "fam_self" } ?: famList.firstOrNull()
            val updatedFam = if (targetFam != null) {
                targetFam.copy(
                    headName = normalized.fullName.ifBlank { targetFam.headName },
                    village = normalized.village.ifBlank { targetFam.village },
                    district = normalized.district.ifBlank { targetFam.district },
                    registeredMobile = normalized.aadhaarLinkedMobile.ifBlank { targetFam.registeredMobile },
                    language = _preferredLanguage.value.code
                )
            } else {
                FamilyRecord(
                    id = "fam_self",
                    userId = currentUserId,
                    headName = normalized.fullName,
                    village = normalized.village,
                    district = normalized.district,
                    language = _preferredLanguage.value.code,
                    registeredMobile = normalized.aadhaarLinkedMobile,
                    consentRecorded = true
                )
            }
            _families.value = famList.filterNot { it.id == updatedFam.id } + updatedFam

            if (normalized.policyNumber.isNotBlank()) {
                val matchingPolicy = _policies.value.firstOrNull {
                    it.policyNumber.equals(normalized.policyNumber, ignoreCase = true) || it.id == "pol_self"
                }
                val updatedPolicy = if (matchingPolicy != null) {
                    matchingPolicy.copy(
                        familyId = updatedFam.id,
                        memberName = normalized.fullName.ifBlank { matchingPolicy.memberName },
                        insurer = normalized.insuranceProvider.ifBlank { matchingPolicy.insurer },
                        schemeName = normalized.policyType.ifBlank { matchingPolicy.schemeName },
                        policyNumber = normalized.policyNumber
                    )
                } else {
                    PolicyRecord(
                        id = "pol_self",
                        userId = currentUserId,
                        familyId = updatedFam.id,
                        memberName = normalized.fullName,
                        insurer = normalized.insuranceProvider,
                        schemeCode = "K",
                        schemeName = normalized.policyType,
                        policyNumber = normalized.policyNumber,
                        humanConfirmed = true
                    )
                }
                _policies.value = _policies.value.filterNot { it.id == updatedPolicy.id } + updatedPolicy
            }
        }

        addAuditLog(
            AuditLogEntry(
                action = "UPDATE_USER_PROFILE",
                actor = normalized.fullName.ifBlank { "Claimant" },
                targetId = "profile_self",
                summary = "Updated profile details and policy ${normalized.policyNumber.ifBlank { "(none)" }}.",
                timestampLabel = DemoSeedData.formatIsoDate(_simulatedNowEpochMs.value)
            )
        )
        persistWorkspaceSnapshot()
        return Result.success(normalized)
    }

    suspend fun recordGeneratedDocument(doc: GeneratedDocumentRecord) {
        val updated = listOf(doc) + _generatedDocuments.value.filterNot { it.id == doc.id }
        _generatedDocuments.value = updated.take(100)
        persistWorkspaceSnapshot()
    }

    fun stopListeners() {
        // Local workspace uses reactive StateFlows + DataStore; no external listeners to detach.
    }

    suspend fun resetDemoData(): Result<Unit> {
        val nowMs = System.currentTimeMillis()
        _isSeeding.value = true
        return try {
            _simulatedNowEpochMs.value = nowMs
            _checklists.value = DemoSeedData.seedChecklists(currentUserId)
            _families.value = emptyList()
            _policies.value = emptyList()
            _cases.value = emptyList()
            _tasks.value = emptyList()
            _smsMessages.value = emptyList()
            _auditLogs.value = emptyList()
            _generatedDocuments.value = emptyList()
            _userProfile.value = UserProfileRecord()
            clearDroppedCall()
            persistWorkspaceSnapshot()
            Result.success(Unit)
        } catch (e: Exception) {
            _syncError.value = e.localizedMessage
            Result.failure(e)
        } finally {
            _isSeeding.value = false
        }
    }

    private fun safeDocId(preferred: String, prefix: String): String {
        val clean = preferred.replace(Regex("[^a-zA-Z0-9_\\-]"), "_")
        return if (clean.isNotBlank()) clean.take(120) else "${prefix}_${UUID.randomUUID().toString().take(8)}"
    }

    suspend fun upsertFamily(family: FamilyRecord): Result<FamilyRecord> {
        val docId = safeDocId(family.id, "fam")
        val normalized = family.copy(
            id = docId,
            userId = currentUserId,
            headName = family.headName.ifBlank { "Unknown" }.take(120),
            village = family.village.ifBlank { "Unknown" }.take(120),
            district = family.district.take(120),
            registeredMobile = family.registeredMobile.ifBlank { "0000000000" }.take(20),
            failedOtpAttempts = family.failedOtpAttempts.coerceIn(0L, 10L),
            lockedUntilEpochMs = family.lockedUntilEpochMs.coerceAtLeast(0L)
        )
        _families.value = _families.value.filterNot { it.id == docId } + normalized
        persistWorkspaceSnapshot()
        return Result.success(normalized)
    }

    suspend fun upsertPolicy(policy: PolicyRecord): Result<PolicyRecord> {
        val docId = safeDocId(policy.id, "pol")
        val normalized = policy.copy(
            id = docId,
            userId = currentUserId,
            familyId = policy.familyId.ifBlank { "unregistered" },
            memberName = policy.memberName.ifBlank { "Member" }.take(120),
            insurer = policy.insurer.ifBlank { "Insurer" }.take(160),
            schemeCode = policy.schemeCode.ifBlank { "K" }.take(20),
            schemeName = policy.schemeName.ifBlank { "Policy" }.take(200),
            policyNumber = policy.policyNumber.ifBlank { "PENDING" }.take(80)
        )
        _policies.value = _policies.value.filterNot { it.id == docId } + normalized
        persistWorkspaceSnapshot()
        return Result.success(normalized)
    }

    suspend fun upsertCase(claimCase: ClaimCase): Result<ClaimCase> {
        val docId = safeDocId(claimCase.id, "case")
        val isNew = _cases.value.none { it.id == docId }
        val normalized = claimCase.copy(
            id = docId,
            userId = currentUserId,
            caseNumber = claimCase.caseNumber.ifBlank { "BS-2026-0000" }.take(40),
            familyId = claimCase.familyId.ifBlank { "unregistered" }.take(128),
            claimantName = claimCase.claimantName.ifBlank { "Caller" }.take(120),
            schemeCode = claimCase.schemeCode.ifBlank { "K" }.take(20),
            claimType = claimCase.claimType.ifBlank { "General Claim" }.take(160)
        )
        _cases.value = (_cases.value.filterNot { it.id == docId } + normalized)
            .sortedByDescending { it.caseNumber }
        if (isNew) {
            dispatchWebhookStub(n8nNewCaseUrl, "NEW_CASE", normalized.caseNumber)
        }
        persistWorkspaceSnapshot()
        return Result.success(normalized)
    }

    suspend fun upsertChecklist(checklist: ChecklistRecord): Result<ChecklistRecord> {
        val docId = safeDocId(checklist.id, "chk")
        val normalized = checklist.copy(
            id = docId,
            userId = currentUserId,
            schemeCode = checklist.schemeCode.ifBlank { "X" }.take(20),
            schemeName = checklist.schemeName.ifBlank { "Scheme" }.take(200),
            claimType = checklist.claimType.ifBlank { "Claim" }.take(200)
        )
        _checklists.value = (_checklists.value.filterNot { it.id == docId } + normalized)
            .sortedBy { it.schemeCode }
        persistWorkspaceSnapshot()
        return Result.success(normalized)
    }

    suspend fun upsertTask(task: WorkflowTask): Result<WorkflowTask> {
        val docId = safeDocId(task.id, "task")
        val isNew = _tasks.value.none { it.id == docId }
        val normalized = task.copy(
            id = docId,
            userId = currentUserId,
            taskType = task.taskType.ifBlank { "HELPER_REVIEW_CASE" }.take(60),
            title = task.title.ifBlank { "Task" }.take(200)
        )
        _tasks.value = (_tasks.value.filterNot { it.id == docId } + normalized)
            .sortedByDescending { it.priorityUrgent }
        if (isNew && normalized.assignedRole == "VERIFIER") {
            dispatchWebhookStub(n8nVerifierUrl, "VERIFIER_TASK", normalized.caseId)
        }
        persistWorkspaceSnapshot()
        return Result.success(normalized)
    }

    suspend fun addSmsMessage(msg: DemoSmsMessage): Result<DemoSmsMessage> {
        val docId = safeDocId(msg.id, "sms")
        val normalized = msg.copy(
            id = docId,
            userId = currentUserId,
            recipientMobile = msg.recipientMobile.ifBlank { "0000000000" }.take(20),
            category = msg.category.ifBlank { "CASE_UPDATE" }.take(40),
            title = msg.title.ifBlank { "Message" }.take(200),
            body = msg.body.ifBlank { "-" }.take(2000)
        )
        _smsMessages.value = listOf(normalized) + _smsMessages.value.filterNot { it.id == docId }
        persistWorkspaceSnapshot()
        return Result.success(normalized)
    }

    suspend fun addAuditLog(entry: AuditLogEntry): Result<AuditLogEntry> {
        val docId = safeDocId(entry.id, "log")
        val normalized = entry.copy(
            id = docId,
            userId = currentUserId,
            action = entry.action.ifBlank { "ACTION" }.take(80),
            actor = entry.actor.ifBlank { "System" }.take(120),
            summary = entry.summary.ifBlank { "-" }.take(1000)
        )
        _auditLogs.value = listOf(normalized) + _auditLogs.value.filterNot { it.id == docId }
        persistWorkspaceSnapshot()
        return Result.success(normalized)
    }

    suspend fun deleteFamilyCascade(familyId: String): Result<Unit> {
        _families.value = _families.value.filterNot { it.id == familyId }
        _policies.value = _policies.value.filterNot { it.familyId == familyId }
        _cases.value = _cases.value.filterNot { it.familyId == familyId }
        _tasks.value = _tasks.value.filterNot { it.familyId == familyId }

        addAuditLog(
            AuditLogEntry(
                action = "DELETE_FAMILY_DATA",
                actor = "NGO Helper",
                targetId = familyId,
                summary = "Deleted family record $familyId and linked policies/cases/tasks per privacy request.",
                timestampLabel = DemoSeedData.formatIsoDate(_simulatedNowEpochMs.value)
            )
        )
        return Result.success(Unit)
    }

    suspend fun simulateDateOffsetDays(daysToAdd: Int) {
        val base = if (daysToAdd == 0) System.currentTimeMillis()
        else _simulatedNowEpochMs.value + daysToAdd * 86_400_000L
        _simulatedNowEpochMs.value = base
        evaluateRemindersForDate(base)
        persistWorkspaceSnapshot()
    }

    suspend fun evaluateRemindersForDate(nowEpochMs: Long) {
        val sdf = SimpleDateFormat("yyyy-MM-dd", Locale.US)
        val todayLabel = sdf.format(Date(nowEpochMs))
        val dayMs = 86_400_000L

        for (policy in _policies.value) {
            val endDateMs = try {
                sdf.parse(policy.endDate)?.time
            } catch (_: Exception) {
                null
            } ?: continue
            val daysLeft = ((endDateMs - nowEpochMs) / dayMs).toInt()
            if (daysLeft in listOf(30, 7, 1, 0) || (daysLeft in 1..30 && daysLeft % 7 == 0) || daysLeft == 6) {
                val fam = _families.value.firstOrNull { it.id == policy.familyId }
                val mobile = fam?.registeredMobile ?: "0000000000"
                val keyTag = "rem_${policy.id}_${todayLabel}"
                if (_smsMessages.value.none { it.id == keyTag }) {
                    addSmsMessage(
                        DemoSmsMessage(
                            id = keyTag,
                            recipientMobile = mobile,
                            category = "RENEWAL_REMINDER",
                            title = "${daysLeft.coerceAtLeast(0)}-Day Renewal Alert: ${policy.schemeName}",
                            body = "Reminder for ${policy.memberName}: Policy ${policy.policyNumber} expires on ${policy.endDate} (${daysLeft.coerceAtLeast(0)} day(s) left). Call Bima Saathi or NGO helper Meera Reddy for renewal assistance.",
                            simulatedDateLabel = todayLabel
                        )
                    )
                    dispatchWebhookStub(n8nReminderUrl, "RENEWAL_REMINDER", policy.policyNumber)
                }
            }
        }

        for (claimCase in _cases.value) {
            if (!CaseStatus.fromName(claimCase.status).isActive() || claimCase.deadlineEpochMs <= 0L) continue
            val hoursLeft = (claimCase.deadlineEpochMs - nowEpochMs) / 3_600_000L
            if (hoursLeft <= 24L) {
                val keyTag = "rem_case_${claimCase.id}_$todayLabel"
                if (_smsMessages.value.none { it.id == keyTag }) {
                    val statusNote = if (hoursLeft < 0) "DEADLINE PASSED (${-hoursLeft}h ago) — record anyway and contact helper"
                    else "$hoursLeft hour(s) remaining"
                    addSmsMessage(
                        DemoSmsMessage(
                            id = keyTag,
                            recipientMobile = claimCase.claimantMobile.ifBlank { "9876543210" },
                            category = "DEADLINE_REMINDER",
                            title = "Urgent Claim Deadline: ${claimCase.caseNumber}",
                            body = "${claimCase.claimType} (${claimCase.caseNumber}): $statusNote. ${claimCase.deadlineLabel}",
                            simulatedDateLabel = todayLabel
                        )
                    )
                }
            }
        }
    }

    fun computeReminderCallList(): List<ReminderCallItem> {
        val nowMs = _simulatedNowEpochMs.value
        val dayMs = 86_400_000L
        val sdf = SimpleDateFormat("yyyy-MM-dd", Locale.US)
        val items = mutableListOf<ReminderCallItem>()

        for (claimCase in _cases.value) {
            if (!CaseStatus.fromName(claimCase.status).isActive() || claimCase.deadlineEpochMs <= 0L) continue
            val hoursLeft = (claimCase.deadlineEpochMs - nowMs) / 3_600_000L
            if (hoursLeft <= 48L) {
                val fam = _families.value.firstOrNull { it.id == claimCase.familyId }
                val lang = AppLanguage.fromCode(fam?.language ?: claimCase.language)
                val urgency = if (hoursLeft < 0) "OVERDUE (${-hoursLeft}h past)" else "${hoursLeft}h left"
                items += ReminderCallItem(
                    id = "call_${claimCase.id}",
                    targetName = claimCase.claimantName,
                    mobile = claimCase.claimantMobile,
                    reason = "${claimCase.caseNumber}: ${claimCase.claimType}",
                    urgencyLabel = urgency,
                    language = lang
                )
            }
        }

        for (policy in _policies.value) {
            val endMs = try { sdf.parse(policy.endDate)?.time } catch (_: Exception) { null } ?: continue
            val daysLeft = ((endMs - nowMs) / dayMs).toInt()
            if (daysLeft <= 30) {
                val fam = _families.value.firstOrNull { it.id == policy.familyId }
                val lang = AppLanguage.fromCode(fam?.language)
                items += ReminderCallItem(
                    id = "pol_call_${policy.id}",
                    targetName = policy.memberName,
                    mobile = fam?.registeredMobile ?: "N/A",
                    reason = "Policy renewal: ${policy.schemeName} (${policy.endDate})",
                    urgencyLabel = if (daysLeft < 0) "EXPIRED" else "Expires in $daysLeft day(s)",
                    language = lang
                )
            }
        }
        return items
    }

    suspend fun saveDroppedCall(snapshot: DroppedCallSnapshot) {
        _droppedCall.value = snapshot
        val ctx = appContext ?: return
        try {
            val json = JSONObject().apply {
                put("language", snapshot.language.code)
                put("stepLabel", snapshot.stepLabel)
                put("mode", snapshot.mode)
                put("registeredMobile", snapshot.registeredMobile)
                put("authenticatedFamilyId", snapshot.authenticatedFamilyId ?: "")
                put("activeCaseId", snapshot.activeCaseId ?: "")
                put("transcript", JSONArray(snapshot.transcript))
                put("savedAtEpochMs", snapshot.savedAtEpochMs)
            }
            ctx.bimaCacheStore.edit { it[KEY_DROPPED_CALL] = json.toString() }
        } catch (e: Exception) {
            Log.w(TAG, "Failed saving dropped call snapshot: ${e.message}")
        }
    }

    suspend fun clearDroppedCall() {
        _droppedCall.value = null
        val ctx = appContext ?: return
        try {
            ctx.bimaCacheStore.edit { it.remove(KEY_DROPPED_CALL) }
        } catch (_: Exception) {
        }
    }

    private fun parseDroppedCall(raw: String): DroppedCallSnapshot? = try {
        val obj = JSONObject(raw)
        val arr = obj.optJSONArray("transcript") ?: JSONArray()
        val list = (0 until arr.length()).map { arr.getString(it) }
        DroppedCallSnapshot(
            language = AppLanguage.fromCode(obj.optString("language", "EN")),
            stepLabel = obj.optString("stepLabel", "MENU"),
            mode = obj.optString("mode", "MENU"),
            registeredMobile = obj.optString("registeredMobile", ""),
            authenticatedFamilyId = obj.optString("authenticatedFamilyId").takeIf { it.isNotBlank() },
            activeCaseId = obj.optString("activeCaseId").takeIf { it.isNotBlank() },
            transcript = list,
            savedAtEpochMs = obj.optLong("savedAtEpochMs", 0L)
        )
    } catch (_: Exception) {
        null
    }

    private suspend fun persistWorkspaceSnapshot() {
        localMutatedBeforeRestore = true
        val ctx = appContext ?: return
        persistMutex.withLock {
            persistWorkspaceSnapshotUnlocked(ctx)
        }
    }

    private suspend fun persistWorkspaceSnapshotUnlocked(ctx: Context) {
        try {
            val root = JSONObject().apply {
                put("simulatedNowEpochMs", _simulatedNowEpochMs.value)
                put("userProfile", profileToJson(_userProfile.value))
                put("generatedDocuments", JSONArray(_generatedDocuments.value.map(::docToJson)))
                put("families", JSONArray(_families.value.map(::familyToJson)))
                put("policies", JSONArray(_policies.value.map(::policyToJson)))
                put("cases", JSONArray(_cases.value.map(::caseToJson)))
                put("checklists", JSONArray(_checklists.value.map(::checklistToJson)))
                put("tasks", JSONArray(_tasks.value.map(::taskToJson)))
                put("smsMessages", JSONArray(_smsMessages.value.map(::smsToJson)))
                put("auditLogs", JSONArray(_auditLogs.value.map(::auditToJson)))
            }
            ctx.bimaCacheStore.edit { it[KEY_WORKSPACE_JSON] = root.toString() }
        } catch (e: Exception) {
            Log.w(TAG, "Failed persisting local workspace: ${e.message}")
        }
    }

    private fun isLegacyDummyProfile(p: UserProfileRecord): Boolean {
        return p.fullName.equals("Anand Rao", ignoreCase = true) &&
            p.village.equals("Suryapet Palli", ignoreCase = true) &&
            p.aadhaarNumber == "482910345612" &&
            p.policyNumber.equals("PMFBY-TS-2026-88421", ignoreCase = true)
    }

    /**
     * Restores real workspace data while stripping any legacy dummy seed items from earlier versions.
     * Returns true if legacy dummy data was removed and the cleaned snapshot should be re-persisted.
     */
    private fun restoreWorkspaceFromJson(raw: String): Boolean {
        val root = JSONObject(raw)
        val nowMs = root.optLong("simulatedNowEpochMs", _simulatedNowEpochMs.value)
        val rawProfile = root.optJSONObject("userProfile")?.let(::jsonToProfile)
        var cleanedDummy = false
        val restoredProfile = when {
            rawProfile == null -> null
            isLegacyDummyProfile(rawProfile) -> {
                cleanedDummy = true
                UserProfileRecord()
            }
            else -> rawProfile
        }

        val rawDocs = root.optJSONArray("generatedDocuments")?.let { arr ->
            (0 until arr.length()).map { jsonToDoc(arr.getJSONObject(it)) }
        }
        val restoredDocs = rawDocs?.filterNot { it.id.startsWith("doc_seed_") }
        if (rawDocs != null && restoredDocs != null && restoredDocs.size != rawDocs.size) {
            cleanedDummy = true
        }

        val rawFamilies = root.optJSONArray("families")?.let { arr ->
            (0 until arr.length()).map { jsonToFamily(arr.getJSONObject(it)) }
        }
        val restoredFamilies = rawFamilies?.filterNot { it.id in LEGACY_DUMMY_FAMILY_IDS }
        if (rawFamilies != null && restoredFamilies != null && restoredFamilies.size != rawFamilies.size) {
            cleanedDummy = true
        }

        val rawPolicies = root.optJSONArray("policies")?.let { arr ->
            (0 until arr.length()).map { jsonToPolicy(arr.getJSONObject(it)) }
        }
        val restoredPolicies = rawPolicies?.filterNot { it.id in LEGACY_DUMMY_POLICY_IDS }
        if (rawPolicies != null && restoredPolicies != null && restoredPolicies.size != rawPolicies.size) {
            cleanedDummy = true
        }

        val rawCases = root.optJSONArray("cases")?.let { arr ->
            (0 until arr.length()).map { jsonToCase(arr.getJSONObject(it)) }
                .sortedByDescending { it.caseNumber }
        }
        val restoredCases = rawCases?.filterNot { it.id in LEGACY_DUMMY_CASE_IDS }
        if (rawCases != null && restoredCases != null && restoredCases.size != rawCases.size) {
            cleanedDummy = true
        }

        val restoredChecklists = root.optJSONArray("checklists")?.let { arr ->
            (0 until arr.length()).map { jsonToChecklist(arr.getJSONObject(it)) }
        }

        val rawTasks = root.optJSONArray("tasks")?.let { arr ->
            (0 until arr.length()).map { jsonToTask(arr.getJSONObject(it)) }
                .sortedByDescending { it.priorityUrgent }
        }
        val restoredTasks = rawTasks?.filterNot { it.id in LEGACY_DUMMY_TASK_IDS }
        if (rawTasks != null && restoredTasks != null && restoredTasks.size != rawTasks.size) {
            cleanedDummy = true
        }

        val rawSms = root.optJSONArray("smsMessages")?.let { arr ->
            (0 until arr.length()).map { jsonToSms(arr.getJSONObject(it)) }
        }
        val restoredSms = rawSms?.filterNot { it.id in LEGACY_DUMMY_SMS_IDS }
        if (rawSms != null && restoredSms != null && restoredSms.size != rawSms.size) {
            cleanedDummy = true
        }

        val rawLogs = root.optJSONArray("auditLogs")?.let { arr ->
            (0 until arr.length()).map { jsonToAudit(arr.getJSONObject(it)) }
        }
        val restoredLogs = rawLogs?.filterNot { it.id in LEGACY_DUMMY_AUDIT_IDS }
        if (rawLogs != null && restoredLogs != null && restoredLogs.size != rawLogs.size) {
            cleanedDummy = true
        }

        synchronized(restoreGuardLock) {
            if (localMutatedBeforeRestore) return cleanedDummy
            _simulatedNowEpochMs.value = nowMs
            if (restoredProfile != null) _userProfile.value = restoredProfile
            if (restoredDocs != null) _generatedDocuments.value = restoredDocs
            if (restoredFamilies != null) _families.value = restoredFamilies
            if (restoredPolicies != null) _policies.value = restoredPolicies
            if (restoredCases != null) _cases.value = restoredCases
            if (!restoredChecklists.isNullOrEmpty()) _checklists.value = restoredChecklists.sortedBy { it.schemeCode }
            if (restoredTasks != null) _tasks.value = restoredTasks
            if (restoredSms != null) _smsMessages.value = restoredSms
            if (restoredLogs != null) _auditLogs.value = restoredLogs
        }
        return cleanedDummy
    }

    private fun profileToJson(p: UserProfileRecord): JSONObject = JSONObject().apply {
        put("fullName", p.fullName)
        put("village", p.village)
        put("district", p.district)
        put("aadhaarNumber", p.aadhaarNumber)
        put("aadhaarLinkedMobile", p.aadhaarLinkedMobile)
        put("insuranceProvider", p.insuranceProvider)
        put("policyType", p.policyType)
        put("policyNumber", p.policyNumber)
    }

    private fun jsonToProfile(o: JSONObject): UserProfileRecord = UserProfileRecord(
        fullName = o.optString("fullName", ""),
        village = o.optString("village", ""),
        district = o.optString("district", ""),
        aadhaarNumber = o.optString("aadhaarNumber", ""),
        aadhaarLinkedMobile = o.optString("aadhaarLinkedMobile", ""),
        insuranceProvider = o.optString("insuranceProvider", ""),
        policyType = o.optString("policyType", ""),
        policyNumber = o.optString("policyNumber", "")
    )

    private fun docToJson(d: GeneratedDocumentRecord): JSONObject = JSONObject().apply {
        put("id", d.id)
        put("caseId", d.caseId)
        put("title", d.title)
        put("subtitle", d.subtitle)
        put("schemeCode", d.schemeCode)
        put("filePath", d.filePath)
        put("createdDateLabel", d.createdDateLabel)
        put("createdEpochMs", d.createdEpochMs)
        put("helperApproved", d.helperApproved)
        put("mimeType", d.mimeType)
        put("sourceType", d.sourceType)
        put("sourceEmail", d.sourceEmail)
        put("extractedSummary", d.extractedSummary)
        put("policyNumber", d.policyNumber)
    }

    private fun jsonToDoc(o: JSONObject): GeneratedDocumentRecord = GeneratedDocumentRecord(
        id = o.optString("id"),
        caseId = o.optString("caseId"),
        title = o.optString("title"),
        subtitle = o.optString("subtitle"),
        schemeCode = o.optString("schemeCode", "C"),
        filePath = o.optString("filePath"),
        createdDateLabel = o.optString("createdDateLabel"),
        createdEpochMs = o.optLong("createdEpochMs", 0L),
        helperApproved = o.optBoolean("helperApproved", false),
        mimeType = o.optString("mimeType", "application/pdf"),
        sourceType = o.optString("sourceType", "CLAIM_PACKET"),
        sourceEmail = o.optString("sourceEmail", ""),
        extractedSummary = o.optString("extractedSummary", ""),
        policyNumber = o.optString("policyNumber", "")
    )

    private fun JSONArray?.toStringList(): List<String> =
        if (this == null) emptyList() else (0 until length()).map { optString(it, "") }

    private fun JSONObject?.toStringMap(): Map<String, String> {
        if (this == null) return emptyMap()
        val result = linkedMapOf<String, String>()
        val keys = keys()
        while (keys.hasNext()) {
            val k = keys.next()
            result[k] = optString(k, "")
        }
        return result
    }

    private fun familyToJson(f: FamilyRecord): JSONObject = JSONObject().apply {
        put("id", f.id)
        put("userId", f.userId)
        put("headName", f.headName)
        put("village", f.village)
        put("district", f.district)
        put("language", f.language)
        put("registeredMobile", f.registeredMobile)
        put("dob", f.dob)
        put("panMasked", f.panMasked)
        put("deceasedFlag", f.deceasedFlag)
        put("incapacitatedFlag", f.incapacitatedFlag)
        put("nomineeName", f.nomineeName)
        put("nomineeMobile", f.nomineeMobile)
        put("nomineeMinorFlag", f.nomineeMinorFlag)
        put("appointeeName", f.appointeeName)
        put("legalHeirName", f.legalHeirName)
        put("members", JSONArray(f.members.map { JSONObject(it) }))
        put("failedOtpAttempts", f.failedOtpAttempts)
        put("lockedUntilEpochMs", f.lockedUntilEpochMs)
        put("consentRecorded", f.consentRecorded)
    }

    private fun jsonToFamily(o: JSONObject): FamilyRecord {
        val membersArr = o.optJSONArray("members")
        val members = if (membersArr == null) emptyList() else (0 until membersArr.length()).map {
            membersArr.optJSONObject(it).toStringMap()
        }
        return FamilyRecord(
            id = o.optString("id"),
            userId = o.optString("userId", currentUserId),
            headName = o.optString("headName"),
            village = o.optString("village"),
            district = o.optString("district"),
            language = o.optString("language", "EN"),
            registeredMobile = o.optString("registeredMobile"),
            dob = o.optString("dob"),
            panMasked = o.optString("panMasked"),
            deceasedFlag = o.optBoolean("deceasedFlag", false),
            incapacitatedFlag = o.optBoolean("incapacitatedFlag", false),
            nomineeName = o.optString("nomineeName"),
            nomineeMobile = o.optString("nomineeMobile"),
            nomineeMinorFlag = o.optBoolean("nomineeMinorFlag", false),
            appointeeName = o.optString("appointeeName"),
            legalHeirName = o.optString("legalHeirName"),
            members = members,
            failedOtpAttempts = o.optLong("failedOtpAttempts", 0L),
            lockedUntilEpochMs = o.optLong("lockedUntilEpochMs", 0L),
            consentRecorded = o.optBoolean("consentRecorded", true)
        )
    }

    private fun policyToJson(p: PolicyRecord): JSONObject = JSONObject().apply {
        put("id", p.id)
        put("userId", p.userId)
        put("familyId", p.familyId)
        put("memberName", p.memberName)
        put("insurer", p.insurer)
        put("schemeCode", p.schemeCode)
        put("schemeName", p.schemeName)
        put("policyNumber", p.policyNumber)
        put("nomineeName", p.nomineeName)
        put("sumInsured", p.sumInsured)
        put("premium", p.premium)
        put("startDate", p.startDate)
        put("endDate", p.endDate)
        put("exclusions", JSONArray(p.exclusions))
        put("coverageDetails", p.coverageDetails)
        put("intimationHours", p.intimationHours)
        put("humanConfirmed", p.humanConfirmed)
        put("lostPolicyFlag", p.lostPolicyFlag)
    }

    private fun jsonToPolicy(o: JSONObject): PolicyRecord = PolicyRecord(
        id = o.optString("id"),
        userId = o.optString("userId", currentUserId),
        familyId = o.optString("familyId"),
        memberName = o.optString("memberName"),
        insurer = o.optString("insurer"),
        schemeCode = o.optString("schemeCode"),
        schemeName = o.optString("schemeName"),
        policyNumber = o.optString("policyNumber"),
        nomineeName = o.optString("nomineeName"),
        sumInsured = o.optString("sumInsured"),
        premium = o.optString("premium"),
        startDate = o.optString("startDate"),
        endDate = o.optString("endDate"),
        exclusions = o.optJSONArray("exclusions").toStringList(),
        coverageDetails = o.optString("coverageDetails"),
        intimationHours = o.optLong("intimationHours", 0L),
        humanConfirmed = o.optBoolean("humanConfirmed", false),
        lostPolicyFlag = o.optBoolean("lostPolicyFlag", false)
    )

    private fun caseToJson(c: ClaimCase): JSONObject = JSONObject().apply {
        put("id", c.id)
        put("userId", c.userId)
        put("caseNumber", c.caseNumber)
        put("familyId", c.familyId)
        put("policyId", c.policyId)
        put("claimantName", c.claimantName)
        put("claimantMobile", c.claimantMobile)
        put("schemeCode", c.schemeCode)
        put("claimType", c.claimType)
        put("status", c.status)
        put("eventDate", c.eventDate)
        put("eventTime", c.eventTime)
        put("eventEpochMs", c.eventEpochMs)
        put("eventPlace", c.eventPlace)
        put("incidentDescription", c.incidentDescription)
        put("answers", JSONObject(c.answers))
        put("documentStatuses", JSONObject(c.documentStatuses))
        put("deadlineEpochMs", c.deadlineEpochMs)
        put("deadlineLabel", c.deadlineLabel)
        put("assignedHelper", c.assignedHelper)
        put("assignedVerifier", c.assignedVerifier)
        put("submissionChannel", c.submissionChannel)
        put("insurerReferenceNumber", c.insurerReferenceNumber)
        put("rejectionReason", c.rejectionReason)
        put("settlementAmount", c.settlementAmount)
        put("helperApproved", c.helperApproved)
        put("consentToStore", c.consentToStore)
        put("consentToShareVerifier", c.consentToShareVerifier)
        put("consentToSubmit", c.consentToSubmit)
        put("unverifiedIntakeFlag", c.unverifiedIntakeFlag)
        put("duplicateWarning", c.duplicateWarning)
        put("transcript", JSONArray(c.transcript))
        put("history", JSONArray(c.history))
        put("language", c.language)
    }

    private fun jsonToCase(o: JSONObject): ClaimCase = ClaimCase(
        id = o.optString("id"),
        userId = o.optString("userId", currentUserId),
        caseNumber = o.optString("caseNumber"),
        familyId = o.optString("familyId"),
        policyId = o.optString("policyId"),
        claimantName = o.optString("claimantName"),
        claimantMobile = o.optString("claimantMobile"),
        schemeCode = o.optString("schemeCode"),
        claimType = o.optString("claimType"),
        status = o.optString("status", CaseStatus.INTAKE.name),
        eventDate = o.optString("eventDate"),
        eventTime = o.optString("eventTime"),
        eventEpochMs = o.optLong("eventEpochMs", 0L),
        eventPlace = o.optString("eventPlace"),
        incidentDescription = o.optString("incidentDescription"),
        answers = o.optJSONObject("answers").toStringMap(),
        documentStatuses = o.optJSONObject("documentStatuses").toStringMap(),
        deadlineEpochMs = o.optLong("deadlineEpochMs", 0L),
        deadlineLabel = o.optString("deadlineLabel"),
        assignedHelper = o.optString("assignedHelper", ""),
        assignedVerifier = o.optString("assignedVerifier"),
        submissionChannel = o.optString("submissionChannel"),
        insurerReferenceNumber = o.optString("insurerReferenceNumber"),
        rejectionReason = o.optString("rejectionReason"),
        settlementAmount = o.optString("settlementAmount"),
        helperApproved = o.optBoolean("helperApproved", false),
        consentToStore = o.optBoolean("consentToStore", false),
        consentToShareVerifier = o.optBoolean("consentToShareVerifier", false),
        consentToSubmit = o.optBoolean("consentToSubmit", false),
        unverifiedIntakeFlag = o.optBoolean("unverifiedIntakeFlag", false),
        duplicateWarning = o.optString("duplicateWarning"),
        transcript = o.optJSONArray("transcript").toStringList(),
        history = o.optJSONArray("history").toStringList(),
        language = o.optString("language", "EN")
    )

    private fun checklistToJson(chk: ChecklistRecord): JSONObject = JSONObject().apply {
        put("id", chk.id)
        put("userId", chk.userId)
        put("schemeCode", chk.schemeCode)
        put("schemeName", chk.schemeName)
        put("claimType", chk.claimType)
        put("category", chk.category)
        put("questions", JSONArray(chk.questions))
        put("mandatoryDocs", JSONArray(chk.mandatoryDocs))
        put("conditionalDocs", JSONArray(chk.conditionalDocs))
        put("optionalDocs", JSONArray(chk.optionalDocs))
        put("deadlineRule", chk.deadlineRule)
        put("deadlineHours", chk.deadlineHours)
        put("verifierRole", chk.verifierRole)
        put("submissionChannel", chk.submissionChannel)
        put("sourceName", chk.sourceName)
        put("sourceUrl", chk.sourceUrl)
        put("lastCheckedDate", chk.lastCheckedDate)
        put("verificationStatus", chk.verificationStatus)
        put("guidanceEn", chk.guidanceEn)
        put("guidanceHi", chk.guidanceHi)
        put("guidanceTe", chk.guidanceTe)
    }

    private fun jsonToChecklist(o: JSONObject): ChecklistRecord = ChecklistRecord(
        id = o.optString("id"),
        userId = o.optString("userId", currentUserId),
        schemeCode = o.optString("schemeCode"),
        schemeName = o.optString("schemeName"),
        claimType = o.optString("claimType"),
        category = o.optString("category"),
        questions = o.optJSONArray("questions").toStringList(),
        mandatoryDocs = o.optJSONArray("mandatoryDocs").toStringList(),
        conditionalDocs = o.optJSONArray("conditionalDocs").toStringList(),
        optionalDocs = o.optJSONArray("optionalDocs").toStringList(),
        deadlineRule = o.optString("deadlineRule"),
        deadlineHours = o.optLong("deadlineHours", -1L),
        verifierRole = o.optString("verifierRole"),
        submissionChannel = o.optString("submissionChannel"),
        sourceName = o.optString("sourceName"),
        sourceUrl = o.optString("sourceUrl"),
        lastCheckedDate = o.optString("lastCheckedDate"),
        verificationStatus = o.optString("verificationStatus"),
        guidanceEn = o.optString("guidanceEn"),
        guidanceHi = o.optString("guidanceHi"),
        guidanceTe = o.optString("guidanceTe")
    )

    private fun taskToJson(t: WorkflowTask): JSONObject = JSONObject().apply {
        put("id", t.id)
        put("userId", t.userId)
        put("taskType", t.taskType)
        put("caseId", t.caseId)
        put("familyId", t.familyId)
        put("title", t.title)
        put("description", t.description)
        put("assignedRole", t.assignedRole)
        put("assignedTo", t.assignedTo)
        put("status", t.status)
        put("visitTime", t.visitTime)
        put("reportDate", t.reportDate)
        put("observations", t.observations)
        put("timeOfDeath", t.timeOfDeath)
        put("reportAttachedName", t.reportAttachedName)
        put("newMobileRequested", t.newMobileRequested)
        put("priorityUrgent", t.priorityUrgent)
    }

    private fun jsonToTask(o: JSONObject): WorkflowTask = WorkflowTask(
        id = o.optString("id"),
        userId = o.optString("userId", currentUserId),
        taskType = o.optString("taskType"),
        caseId = o.optString("caseId"),
        familyId = o.optString("familyId"),
        title = o.optString("title"),
        description = o.optString("description"),
        assignedRole = o.optString("assignedRole", "HELPER"),
        assignedTo = o.optString("assignedTo"),
        status = o.optString("status", "OPEN"),
        visitTime = o.optString("visitTime"),
        reportDate = o.optString("reportDate"),
        observations = o.optString("observations"),
        timeOfDeath = o.optString("timeOfDeath"),
        reportAttachedName = o.optString("reportAttachedName"),
        newMobileRequested = o.optString("newMobileRequested"),
        priorityUrgent = o.optBoolean("priorityUrgent", false)
    )

    private fun smsToJson(m: DemoSmsMessage): JSONObject = JSONObject().apply {
        put("id", m.id)
        put("userId", m.userId)
        put("recipientMobile", m.recipientMobile)
        put("category", m.category)
        put("title", m.title)
        put("body", m.body)
        put("otpCode", m.otpCode)
        put("expiresAtEpochMs", m.expiresAtEpochMs)
        put("simulatedDateLabel", m.simulatedDateLabel)
        put("readFlag", m.readFlag)
    }

    private fun jsonToSms(o: JSONObject): DemoSmsMessage = DemoSmsMessage(
        id = o.optString("id"),
        userId = o.optString("userId", currentUserId),
        recipientMobile = o.optString("recipientMobile"),
        category = o.optString("category", "CASE_UPDATE"),
        title = o.optString("title"),
        body = o.optString("body"),
        otpCode = o.optString("otpCode"),
        expiresAtEpochMs = o.optLong("expiresAtEpochMs", 0L),
        simulatedDateLabel = o.optString("simulatedDateLabel"),
        readFlag = o.optBoolean("readFlag", false)
    )

    private fun auditToJson(a: AuditLogEntry): JSONObject = JSONObject().apply {
        put("id", a.id)
        put("userId", a.userId)
        put("action", a.action)
        put("actor", a.actor)
        put("targetId", a.targetId)
        put("summary", a.summary)
        put("timestampLabel", a.timestampLabel)
    }

    private fun jsonToAudit(o: JSONObject): AuditLogEntry = AuditLogEntry(
        id = o.optString("id"),
        userId = o.optString("userId", currentUserId),
        action = o.optString("action"),
        actor = o.optString("actor"),
        targetId = o.optString("targetId"),
        summary = o.optString("summary"),
        timestampLabel = o.optString("timestampLabel")
    )

    private fun dispatchWebhookStub(url: String, event: String, refId: String) {
        // n8n integration intentionally left disabled; log gracefully when empty
        if (url.isBlank()) {
            Log.i(TAG, "In-app notification used for $event ($refId); n8n webhook URL not configured.")
        }
    }
}
