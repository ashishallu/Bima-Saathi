package com.example.data.gmail

import android.accounts.Account
import android.app.Activity
import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import android.net.Uri
import android.util.Base64
import android.util.Log
import com.example.data.model.UserProfileRecord
import com.google.android.gms.auth.api.identity.AuthorizationRequest
import com.google.android.gms.auth.api.identity.Identity
import com.google.android.gms.common.api.Scope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.suspendCancellableCoroutine
import kotlinx.coroutines.withContext
import okhttp3.MediaType.Companion.toMediaType
import okhttp3.OkHttpClient
import okhttp3.Request
import okhttp3.RequestBody.Companion.toRequestBody
import org.json.JSONArray
import org.json.JSONObject
import java.net.URLEncoder
import java.util.concurrent.TimeUnit
import kotlin.coroutines.resume

data class EmailAttachmentData(
    val filename: String,
    val mimeType: String,
    val bytes: ByteArray
)

data class InsurerEmailReply(
    val messageId: String,
    val threadId: String,
    val from: String,
    val subject: String,
    val bodyText: String,
    val attachments: List<EmailAttachmentData>
)

data class CoverageAnalysisResult(
    val policyNumber: String,
    val insurerName: String,
    val schemeName: String,
    val claimCategory: String,
    val totalCoverage: String,
    val usedCoverage: String,
    val remainingCoverage: String,
    val eligibleClaimAmount: String,
    val procedureOrClaimEligibility: String,
    val fetchedDocuments: List<String>,
    val missingDocuments: List<String>,
    val exclusionsOrNotes: List<String>,
    val spokenSummaryInLanguage: String
)

enum class ClaimEmailStatus {
    IDLE,
    NEEDS_GMAIL_AUTH,
    SENDING,
    WAITING_FOR_REPLY,
    CHECKING_REPLY,
    REPLY_PROCESSED,
    ERROR
}

data class ClaimEmailWorkflowState(
    val status: ClaimEmailStatus = ClaimEmailStatus.IDLE,
    val senderEmail: String = GmailClaimService.NGO_SENDER_EMAIL,
    val recipientEmail: String = GmailClaimService.DEMO_INSURER_EMAIL,
    val caseId: String = "",
    val caseNumber: String = "",
    val claimCategory: String = "",
    val incidentSummary: String = "",
    val collectedDetails: Map<String, String> = emptyMap(),
    val subject: String = "",
    val draftedBody: String = "",
    val threadId: String = "",
    val sentMessageId: String = "",
    val sentAtEpochMs: Long = 0L,
    val replyBodyPreview: String = "",
    val coverageAnalysis: CoverageAnalysisResult? = null,
    val generatedPdfFilePath: String = "",
    val savedAttachmentNames: List<String> = emptyList(),
    val errorMessage: String? = null
)

sealed interface GmailAuthOutcome {
    data class Authorized(val accessToken: String) : GmailAuthOutcome
    data class NeedsConsent(val pendingIntent: PendingIntent) : GmailAuthOutcome
    data class Failed(val message: String) : GmailAuthOutcome
}

/**
 * Handles real Gmail OAuth2 authorization (via Google Identity Services AuthorizationClient),
 * sending policy-paper request emails to ashishallu4@gmail.com, and reading back replies +
 * attachments on the Gmail thread to analyze coverage and assemble claim documentation.
 *
 * Security: Access tokens are held strictly in memory, never logged or written to disk.
 */
object GmailClaimService {
    private const val TAG = "GmailClaimService"
    const val NGO_SENDER_EMAIL = "alluashish04@gmail.com"
    const val DEMO_INSURER_EMAIL = "ashishallu4@gmail.com"
    private const val SCOPE_GMAIL_SEND = "https://www.googleapis.com/auth/gmail.send"
    private const val SCOPE_GMAIL_READONLY = "https://www.googleapis.com/auth/gmail.readonly"
    private const val GMAIL_API_BASE = "https://gmail.googleapis.com/gmail/v1/users/me"
    private const val MAX_ATTACHMENT_BYTES = 8 * 1024 * 1024 // 8 MB safety bound
    private val EMAIL_REGEX = Regex("^[A-Za-z0-9._%+-]+@[A-Za-z0-9.-]+\\.[A-Za-z]{2,}$")

    private val client by lazy {
        OkHttpClient.Builder()
            .connectTimeout(15, TimeUnit.SECONDS)
            .readTimeout(25, TimeUnit.SECONDS)
            .writeTimeout(20, TimeUnit.SECONDS)
            .build()
    }

    @Volatile
    private var cachedAccessToken: String? = null
    @Volatile
    private var tokenAcquiredAtMs: Long = 0L

    fun hasValidInMemoryToken(): Boolean {
        val tok = cachedAccessToken
        return !tok.isNullOrBlank() && (System.currentTimeMillis() - tokenAcquiredAtMs) < 50 * 60 * 1000L
    }

    fun currentAccessTokenOrNull(): String? = if (hasValidInMemoryToken()) cachedAccessToken else null

    fun clearToken() {
        cachedAccessToken = null
        tokenAcquiredAtMs = 0L
    }

    suspend fun trySilentGmailAuthorization(activity: Activity): String? {
        currentAccessTokenOrNull()?.let { return it }
        return when (val res = requestGmailAuthorization(activity)) {
            is GmailAuthOutcome.Authorized -> res.accessToken
            else -> null
        }
    }

    suspend fun requestGmailAuthorization(activity: Activity): GmailAuthOutcome {
        currentAccessTokenOrNull()?.let { return GmailAuthOutcome.Authorized(it) }
        // Pin directly to the designated NGO sender Gmail account so Android never asks to choose an email ID
        val pinnedRequest = AuthorizationRequest.builder()
            .setRequestedScopes(listOf(Scope(SCOPE_GMAIL_SEND), Scope(SCOPE_GMAIL_READONLY)))
            .setAccount(Account(NGO_SENDER_EMAIL, "com.google"))
            .build()
        val pinnedOutcome = authorizeWithRequest(activity, pinnedRequest)
        if (pinnedOutcome !is GmailAuthOutcome.Failed) {
            return pinnedOutcome
        }
        Log.w(TAG, "Pinned NGO account ($NGO_SENDER_EMAIL) auth unavailable (${pinnedOutcome.message}); falling back to default Google account")
        val fallbackRequest = AuthorizationRequest.builder()
            .setRequestedScopes(listOf(Scope(SCOPE_GMAIL_SEND), Scope(SCOPE_GMAIL_READONLY)))
            .build()
        return authorizeWithRequest(activity, fallbackRequest)
    }

    private suspend fun authorizeWithRequest(
        activity: Activity,
        request: AuthorizationRequest
    ): GmailAuthOutcome = suspendCancellableCoroutine { cont ->
        Identity.getAuthorizationClient(activity)
            .authorize(request)
            .addOnSuccessListener { result ->
                if (!cont.isActive) return@addOnSuccessListener
                val token = result.accessToken
                val pending = result.pendingIntent
                when {
                    result.hasResolution() && pending != null ->
                        cont.resume(GmailAuthOutcome.NeedsConsent(pending))
                    !token.isNullOrBlank() -> {
                        cachedAccessToken = token
                        tokenAcquiredAtMs = System.currentTimeMillis()
                        cont.resume(GmailAuthOutcome.Authorized(token))
                    }
                    else -> cont.resume(GmailAuthOutcome.Failed("Gmail access token was not returned."))
                }
            }
            .addOnFailureListener { err ->
                if (!cont.isActive) return@addOnFailureListener
                Log.w(TAG, "Gmail OAuth authorization failed: ${err.message}")
                cont.resume(GmailAuthOutcome.Failed(err.localizedMessage ?: "Gmail authorization failed."))
            }
    }

    fun handleAuthorizationActivityResult(context: Context, data: Intent?): Result<String> {
        return try {
            val authResult = Identity.getAuthorizationClient(context)
                .getAuthorizationResultFromIntent(data)
            val token = authResult.accessToken
            if (!token.isNullOrBlank()) {
                cachedAccessToken = token
                tokenAcquiredAtMs = System.currentTimeMillis()
                Result.success(token)
            } else {
                Result.failure(IllegalStateException("Gmail permission granted, but access token was empty."))
            }
        } catch (e: Exception) {
            Log.w(TAG, "Failed to read Gmail authorization result: ${e.message}")
            Result.failure(e)
        }
    }

    fun buildPolicyRequestEmail(
        profile: UserProfileRecord,
        caseNumber: String,
        claimCategory: String,
        incidentSummary: String,
        collectedDetails: Map<String, String>
    ): Pair<String, String> {
        val safeName = sanitizeHeader(profile.fullName.ifBlank { "Claimant" })
        val safePolicyNo = sanitizeHeader(profile.policyNumber.ifBlank { "To be located via mobile" })
        val safeCaseNo = sanitizeHeader(caseNumber)
        val subject = "[Bima Saathi Claim Request $safeCaseNo] Policy & Coverage Request - $safeName ($safePolicyNo)"

        val body = buildString {
            appendLine("Dear Insurance Claims & Policy Desk,")
            appendLine()
            appendLine("On behalf of the claimant below (assisted by Prashanti Balamandira Trust — Bima Saathi), we request the insurance policy papers, coverage balance, and required claim forms for filing a claim.")
            appendLine()
            appendLine("=== CLAIMANT & POLICYHOLDER PROFILE ===")
            appendLine("Full Name: ${profile.fullName.ifBlank { "Not provided" }}")
            appendLine("Village / District: ${profile.village.ifBlank { "Not provided" }}, ${profile.district.ifBlank { "Not provided" }}")
            appendLine("Registered Mobile: ${profile.aadhaarLinkedMobile.ifBlank { "Not provided" }}")
            appendLine("Masked Aadhaar: ${profile.maskedAadhaar()}")
            appendLine("Insurance Provider: ${profile.insuranceProvider.ifBlank { "Not provided" }}")
            appendLine("Policy Type / Scheme: ${profile.policyType.ifBlank { "Not provided" }}")
            appendLine("Policy Number: ${profile.policyNumber.ifBlank { "Not provided" }}")
            appendLine()
            appendLine("=== CLAIM DETAILS COLLECTED BY VOICE HELPLINE ===")
            appendLine("Case Reference: $caseNumber")
            appendLine("Claim Category: $claimCategory")
            appendLine("Summary: $incidentSummary")
            collectedDetails.forEach { (k, v) ->
                if (v.isNotBlank()) appendLine("- $k: $v")
            }
            appendLine()
            appendLine("=== REQUESTED DOCUMENTS & COVERAGE CONFIRMATION ===")
            if (claimCategory.contains("HEALTH", ignoreCase = true) || claimCategory.contains("SURGERY", ignoreCase = true)) {
                appendLine("1. Copy of active Health Insurance Policy Schedule & Policy Wordings.")
                appendLine("2. Total Sum Insured / Total Coverage amount.")
                appendLine("3. Coverage already used in the current policy year and remaining available coverage.")
                appendLine("4. Eligibility, sub-limits, waiting period, or co-pay applicable for the reported surgery/treatment.")
                appendLine("5. Official claim form & required hospital document checklist.")
            } else if (claimCategory.contains("LIVESTOCK", ignoreCase = true) || claimCategory.contains("BUFFALO", ignoreCase = true)) {
                appendLine("1. Copy of active Livestock / Cattle Insurance Policy Certificate & Ear Tag details.")
                appendLine("2. Total Sum Insured / Valuation covered for the insured buffalo/animal.")
                appendLine("3. Official livestock death claim form & post-mortem / valuation format required.")
            } else {
                appendLine("1. Copy of active Insurance Policy Certificate & Policy Terms.")
                appendLine("2. Total Sum Insured, used coverage (if any), and eligible claim coverage.")
                appendLine("3. Official claim form and required supporting document list.")
            }
            appendLine()
            appendLine("Kindly reply directly to this email with the policy details/documents attached or written in the reply body so Bima Saathi can prepare the accurate claim documentation packet.")
            appendLine()
            appendLine("Warm regards,")
            appendLine("Bima Saathi Helpline — Prashanti Balamandira Trust")
        }
        return subject to body
    }

    /**
     * Sends the drafted policy-paper request email to ashishallu4@gmail.com via Gmail REST API.
     * Returns Pair(messageId, threadId).
     */
    suspend fun sendPolicyRequestEmail(
        accessToken: String,
        toEmail: String = DEMO_INSURER_EMAIL,
        subject: String,
        bodyText: String
    ): Result<Pair<String, String>> = withContext(Dispatchers.IO) {
        try {
            val safeTo = sanitizeHeader(toEmail)
            if (!EMAIL_REGEX.matches(safeTo)) {
                return@withContext Result.failure(IllegalArgumentException("Invalid recipient email address."))
            }
            val safeSubj = sanitizeHeader(subject)
            val rfc2822 = buildString {
                append("From: Prashanti Balamandira Trust - Bima Saathi NGO <").append(NGO_SENDER_EMAIL).append(">\r\n")
                append("To: ").append(safeTo).append("\r\n")
                append("Subject: ").append(safeSubj).append("\r\n")
                append("MIME-Version: 1.0\r\n")
                append("Content-Type: text/plain; charset=\"UTF-8\"\r\n")
                append("\r\n")
                append(bodyText)
            }
            val encodedRaw = Base64.encodeToString(
                rfc2822.toByteArray(Charsets.UTF_8),
                Base64.URL_SAFE or Base64.NO_WRAP or Base64.NO_PADDING
            )
            val payload = JSONObject().put("raw", encodedRaw).toString()
            val req = Request.Builder()
                .url("$GMAIL_API_BASE/messages/send")
                .header("Authorization", "Bearer $accessToken")
                .post(payload.toRequestBody("application/json; charset=utf-8".toMediaType()))
                .build()

            client.newCall(req).execute().use { resp ->
                val respBody = resp.body?.string().orEmpty()
                if (resp.code == 401) {
                    clearToken()
                    return@withContext Result.failure(IllegalStateException("Gmail session expired. Please authorize Gmail again."))
                }
                if (!resp.isSuccessful) {
                    return@withContext Result.failure(IllegalStateException("Gmail send failed (HTTP ${resp.code}): ${respBody.take(180)}"))
                }
                val json = JSONObject(respBody)
                val msgId = json.optString("id")
                val threadId = json.optString("threadId")
                Result.success(msgId to threadId)
            }
        } catch (e: Exception) {
            Log.e(TAG, "Failed to send Gmail policy request", e)
            Result.failure(e)
        }
    }

    /**
     * Checks the Gmail thread (and falls back to searching recent replies from ashishallu4@gmail.com)
     * for any reply message newer than our sent request. Returns null if no reply has arrived yet.
     */
    suspend fun checkForInsurerReply(
        accessToken: String,
        threadId: String,
        sentMessageId: String,
        caseNumber: String,
        insurerEmail: String = DEMO_INSURER_EMAIL,
        sentAtEpochMs: Long = 0L
    ): Result<InsurerEmailReply?> = withContext(Dispatchers.IO) {
        try {
            // 1. Check the exact Gmail thread first
            if (threadId.isNotBlank()) {
                val threadReq = Request.Builder()
                    .url("$GMAIL_API_BASE/threads/${URLEncoder.encode(threadId, "UTF-8")}?format=full")
                    .header("Authorization", "Bearer $accessToken")
                    .get()
                    .build()

                client.newCall(threadReq).execute().use { resp ->
                    if (resp.code == 401) {
                        clearToken()
                        return@withContext Result.failure(IllegalStateException("Gmail session expired. Please authorize Gmail again."))
                    }
                    if (resp.isSuccessful) {
                        val json = JSONObject(resp.body?.string().orEmpty())
                        val messages = json.optJSONArray("messages") ?: JSONArray()
                        // Look for any message in the thread that is NOT our original sent message
                        for (i in messages.length() - 1 downTo 0) {
                            val msg = messages.getJSONObject(i)
                            val id = msg.optString("id")
                            if (id != sentMessageId) {
                                val parsed = parseFullGmailMessage(accessToken, msg)
                                return@withContext Result.success(parsed)
                            }
                        }
                    }
                }
            }

            // 2. Fallback: search inbox for fresh reply from ashishallu4@gmail.com received after our request
            val afterEpochSec = if (sentAtEpochMs > 0L) ((sentAtEpochMs - 60_000L) / 1000L).coerceAtLeast(0L) else 0L
            val query = if (afterEpochSec > 0L) {
                "from:$insurerEmail after:$afterEpochSec"
            } else if (caseNumber.isNotBlank()) {
                "from:$insurerEmail ($caseNumber OR policy OR coverage OR claim)"
            } else {
                "from:$insurerEmail newer_than:1d"
            }
            val listUrl = "$GMAIL_API_BASE/messages?maxResults=5&q=${URLEncoder.encode(query, "UTF-8")}"
            val listReq = Request.Builder()
                .url(listUrl)
                .header("Authorization", "Bearer $accessToken")
                .get()
                .build()

            client.newCall(listReq).execute().use { resp ->
                if (resp.code == 401) {
                    clearToken()
                    return@withContext Result.failure(IllegalStateException("Gmail session expired. Please authorize Gmail again."))
                }
                if (!resp.isSuccessful) return@withContext Result.success(null)
                val listJson = JSONObject(resp.body?.string().orEmpty())
                val msgs = listJson.optJSONArray("messages") ?: return@withContext Result.success(null)
                for (i in 0 until msgs.length()) {
                    val candidateId = msgs.getJSONObject(i).optString("id")
                    if (candidateId.isBlank() || candidateId == sentMessageId) continue
                    val fullMsg = fetchMessageById(accessToken, candidateId, sentAtEpochMs) ?: continue
                    return@withContext Result.success(fullMsg)
                }
            }

            Result.success(null)
        } catch (e: Exception) {
            Log.e(TAG, "Failed checking Gmail replies", e)
            Result.failure(e)
        }
    }

    private fun fetchMessageById(
        accessToken: String,
        messageId: String,
        minInternalDateMs: Long = 0L
    ): InsurerEmailReply? {
        val req = Request.Builder()
            .url("$GMAIL_API_BASE/messages/${URLEncoder.encode(messageId, "UTF-8")}?format=full")
            .header("Authorization", "Bearer $accessToken")
            .get()
            .build()
        return client.newCall(req).execute().use { resp ->
            if (!resp.isSuccessful) return null
            val json = JSONObject(resp.body?.string().orEmpty())
            val internalDate = json.optString("internalDate").toLongOrNull() ?: 0L
            if (minInternalDateMs > 0L && internalDate > 0L && internalDate < (minInternalDateMs - 60_000L)) {
                return null
            }
            parseFullGmailMessage(accessToken, json)
        }
    }

    private fun parseFullGmailMessage(accessToken: String, msgJson: JSONObject): InsurerEmailReply {
        val id = msgJson.optString("id")
        val threadId = msgJson.optString("threadId")
        val payload = msgJson.optJSONObject("payload") ?: JSONObject()
        val headers = payload.optJSONArray("headers") ?: JSONArray()
        var from = ""
        var subject = ""
        for (i in 0 until headers.length()) {
            val h = headers.getJSONObject(i)
            when (h.optString("name").lowercase()) {
                "from" -> from = h.optString("value")
                "subject" -> subject = h.optString("value")
            }
        }
        val textParts = mutableListOf<String>()
        val attachments = mutableListOf<EmailAttachmentData>()
        extractPartsRecursive(accessToken, id, payload, textParts, attachments)
        val combinedBody = textParts.joinToString("\n\n").ifBlank { msgJson.optString("snippet") }
        return InsurerEmailReply(
            messageId = id,
            threadId = threadId,
            from = from,
            subject = subject,
            bodyText = combinedBody.trim(),
            attachments = attachments
        )
    }

    private fun extractPartsRecursive(
        accessToken: String,
        messageId: String,
        part: JSONObject,
        textOut: MutableList<String>,
        attachmentsOut: MutableList<EmailAttachmentData>
    ) {
        val mimeType = part.optString("mimeType").lowercase()
        val filename = part.optString("filename")
        val body = part.optJSONObject("body")

        if (filename.isNotBlank() && body != null && attachmentsOut.size < 5) {
            val declaredSize = body.optInt("size", 0)
            if (declaredSize in 0..MAX_ATTACHMENT_BYTES) {
                val attId = body.optString("attachmentId")
                val inlineData = body.optString("data")
                val bytes = when {
                    attId.isNotBlank() -> fetchAttachmentBytes(accessToken, messageId, attId)
                    inlineData.isNotBlank() -> decodeUrlSafeBase64(inlineData)
                    else -> null
                }
                if (bytes != null && bytes.isNotEmpty() && bytes.size <= MAX_ATTACHMENT_BYTES) {
                    attachmentsOut.add(EmailAttachmentData(filename, mimeType.ifBlank { "application/octet-stream" }, bytes))
                }
            }
        } else if (body != null && (mimeType == "text/plain" || mimeType == "text/html")) {
            val data = body.optString("data")
            if (data.isNotBlank()) {
                val decoded = String(decodeUrlSafeBase64(data), Charsets.UTF_8)
                val clean = if (mimeType == "text/html") {
                    decoded
                        .replace(Regex("(?is)<(script|style)[^>]*>.*?</\\1>"), " ")
                        .replace(Regex("<[^>]+>"), " ")
                        .replace(Regex("\\s+"), " ")
                        .trim()
                } else decoded.trim()
                if (clean.isNotBlank()) textOut.add(clean)
            }
        }

        val subParts = part.optJSONArray("parts")
        if (subParts != null) {
            for (i in 0 until subParts.length()) {
                extractPartsRecursive(accessToken, messageId, subParts.getJSONObject(i), textOut, attachmentsOut)
            }
        }
    }

    private fun fetchAttachmentBytes(accessToken: String, messageId: String, attachmentId: String): ByteArray? {
        return try {
            val req = Request.Builder()
                .url("$GMAIL_API_BASE/messages/${URLEncoder.encode(messageId, "UTF-8")}/attachments/${URLEncoder.encode(attachmentId, "UTF-8")}")
                .header("Authorization", "Bearer $accessToken")
                .get()
                .build()
            client.newCall(req).execute().use { resp ->
                if (!resp.isSuccessful) return null
                val json = JSONObject(resp.body?.string().orEmpty())
                val data = json.optString("data")
                if (data.isNotBlank()) decodeUrlSafeBase64(data) else null
            }
        } catch (e: Exception) {
            Log.w(TAG, "Attachment download skipped: ${e.message}")
            null
        }
    }

    private fun decodeUrlSafeBase64(input: String): ByteArray {
        return try {
            Base64.decode(input, Base64.URL_SAFE or Base64.NO_WRAP)
        } catch (_: Exception) {
            ByteArray(0)
        }
    }

    private fun sanitizeHeader(value: String): String =
        value.replace("\r", " ").replace("\n", " ").trim()

    /**
     * Fallback: opens device email client pre-addressed to ashishallu4@gmail.com if Gmail OAuth
     * cannot run on an emulator without a Google account signed in.
     */
    fun openFallbackEmailComposer(context: Context, toEmail: String, subject: String, body: String): Boolean {
        return try {
            val uri = Uri.parse(
                "mailto:${Uri.encode(toEmail)}?subject=${Uri.encode(subject)}&body=${Uri.encode(body)}"
            )
            val intent = Intent(Intent.ACTION_SENDTO, uri).apply {
                addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            }
            context.startActivity(intent)
            true
        } catch (e: Exception) {
            Log.w(TAG, "No email app available on device: ${e.message}")
            false
        }
    }
}
