package com.example.data.firebase

import android.app.Activity
import android.content.Context
import android.util.Log
import androidx.credentials.CredentialManager
import androidx.credentials.CustomCredential
import androidx.credentials.GetCredentialRequest
import androidx.credentials.exceptions.GetCredentialCancellationException
import androidx.credentials.exceptions.GetCredentialException
import com.example.R
import com.example.data.model.AppLanguage
import com.example.data.model.ClaimCase
import com.example.data.model.FamilyRecord
import com.example.data.model.GeneratedDocumentRecord
import com.example.data.model.PolicyRecord
import com.example.data.model.UserProfileRecord
import com.example.data.repository.BimaSaathiRepository
import com.google.android.libraries.identity.googleid.GetSignInWithGoogleOption
import com.google.android.libraries.identity.googleid.GoogleIdTokenCredential
import com.google.firebase.Firebase
import com.google.firebase.auth.GoogleAuthProvider
import com.google.firebase.auth.auth
import com.google.firebase.firestore.FieldValue
import com.google.firebase.firestore.FirebaseFirestore
import com.google.firebase.firestore.SetOptions
import kotlinx.coroutines.tasks.await

/**
 * Optional Firebase Cloud Sync triggered ONLY from Profile Sheet when the user chooses to back up
 * their profile, families, policies, and claim cases to Cloud Firestore.
 * App startup NEVER gates on sign-in, and this class NEVER uses anonymous auth.
 */
object FirestoreCloudSync {

    private const val TAG = "FirestoreCloudSync"

    fun currentSignedInLabel(): String? {
        val user = Firebase.auth.currentUser ?: return null
        return user.email ?: user.displayName ?: user.uid.take(10)
    }

    suspend fun signInWithGoogleAndSync(
        activity: Activity,
        repository: BimaSaathiRepository,
        preferredLanguage: AppLanguage
    ): Result<String> {
        return try {
            val webClientId = activity.getString(R.string.default_web_client_id)
            val option = GetSignInWithGoogleOption.Builder(webClientId).build()
            val request = GetCredentialRequest.Builder()
                .addCredentialOption(option)
                .build()

            val credentialManager = CredentialManager.create(activity)
            val result = credentialManager.getCredential(
                request = request,
                context = activity
            )
            val credential = result.credential
            if (credential is CustomCredential &&
                credential.type == GoogleIdTokenCredential.TYPE_GOOGLE_ID_TOKEN_CREDENTIAL
            ) {
                val googleCred = GoogleIdTokenCredential.createFrom(credential.data)
                val firebaseCred = GoogleAuthProvider.getCredential(googleCred.idToken, null)
                val authResult = Firebase.auth.signInWithCredential(firebaseCred).await()
                val uid = authResult.user?.uid
                    ?: return Result.failure(IllegalStateException("Google Sign-In did not return a user ID."))
                syncAllToFirestore(activity, uid, repository, preferredLanguage)
            } else {
                Result.failure(IllegalStateException("Unexpected credential type received."))
            }
        } catch (e: GetCredentialCancellationException) {
            Result.failure(Exception("Google Sign-In was cancelled."))
        } catch (e: GetCredentialException) {
            Log.w(TAG, "CredentialManager sign-in failed: ${e.message}")
            Result.failure(Exception(e.localizedMessage ?: "Google Sign-In unavailable on this device."))
        } catch (e: Exception) {
            Log.w(TAG, "Cloud sync error: ${e.message}")
            Result.failure(e)
        }
    }

    suspend fun syncIfSignedIn(
        context: Context,
        repository: BimaSaathiRepository,
        preferredLanguage: AppLanguage
    ): Result<String> {
        val uid = Firebase.auth.currentUser?.uid
            ?: return Result.failure(IllegalStateException("Sign in inside Profile to enable cloud backup."))
        return syncAllToFirestore(context, uid, repository, preferredLanguage)
    }

    private suspend fun syncAllToFirestore(
        context: Context,
        uid: String,
        repository: BimaSaathiRepository,
        preferredLanguage: AppLanguage
    ): Result<String> {
        return try {
            val dbId = context.getString(R.string.firestore_database_id)
            val db = FirebaseFirestore.getInstance(dbId)
            val userDocRef = db.collection("users").document(uid)

            val profile = repository.userProfile.value
            val userPayload = mapOf(
                "userId" to uid,
                "displayName" to (profile.fullName.ifBlank { "Bima Saathi User" }).take(120),
                "email" to (Firebase.auth.currentUser?.email ?: ""),
                "role" to "HELPER",
                "preferredLanguage" to preferredLanguage.code,
                "aadhaarMasked" to profile.maskedAadhaar(),
                "linkedMobile" to profile.aadhaarLinkedMobile.takeLast(10),
                "insuranceProvider" to profile.insuranceProvider.take(160),
                "policyType" to profile.policyType.take(160),
                "policyNumber" to profile.policyNumber.take(80),
                "createdAt" to FieldValue.serverTimestamp(),
                "updatedAt" to FieldValue.serverTimestamp()
            )
            userDocRef.set(userPayload, SetOptions.merge()).await()

            repository.families.value.forEach { fam ->
                userDocRef.collection("families").document(fam.id)
                    .set(familyToFirestoreMap(uid, fam), SetOptions.merge()).await()
            }
            repository.policies.value.forEach { pol ->
                userDocRef.collection("policies").document(pol.id)
                    .set(policyToFirestoreMap(uid, pol), SetOptions.merge()).await()
            }
            repository.cases.value.forEach { claimCase ->
                userDocRef.collection("cases").document(claimCase.id)
                    .set(caseToFirestoreMap(uid, claimCase), SetOptions.merge()).await()
            }
            repository.generatedDocuments.value.forEach { docRec ->
                val safeDocId = docRec.id.replace(Regex("[^a-zA-Z0-9_\\-]"), "_").ifBlank { "doc_${docRec.createdEpochMs}" }.take(120)
                userDocRef.collection("documents").document(safeDocId)
                    .set(documentToFirestoreMap(uid, docRec), SetOptions.merge()).await()
            }

            val label = Firebase.auth.currentUser?.email ?: "Firebase Cloud"
            Result.success(
                "Synced profile, ${repository.policies.value.size} policies, ${repository.cases.value.size} cases, and ${repository.generatedDocuments.value.size} documents to Firebase ($label)."
            )
        } catch (e: Exception) {
            Log.e(TAG, "Firestore sync failed", e)
            Result.failure(e)
        }
    }

    fun signOutCloud() {
        Firebase.auth.signOut()
    }

    private fun familyToFirestoreMap(uid: String, f: FamilyRecord): Map<String, Any?> = mapOf(
        "userId" to uid,
        "headName" to f.headName.ifBlank { "Unknown" }.take(120),
        "village" to f.village.ifBlank { "Unknown" }.take(120),
        "district" to f.district.take(120),
        "language" to AppLanguage.fromCode(f.language).code,
        "registeredMobile" to f.registeredMobile.ifBlank { "0000000000" }.take(20),
        "dob" to f.dob.take(20),
        "panMasked" to f.panMasked.take(24),
        "deceasedFlag" to f.deceasedFlag,
        "incapacitatedFlag" to f.incapacitatedFlag,
        "nomineeName" to f.nomineeName.take(120),
        "nomineeMobile" to f.nomineeMobile.take(20),
        "nomineeMinorFlag" to f.nomineeMinorFlag,
        "appointeeName" to f.appointeeName.take(120),
        "legalHeirName" to f.legalHeirName.take(120),
        "members" to f.members.take(20),
        "failedOtpAttempts" to f.failedOtpAttempts.coerceIn(0L, 10L),
        "lockedUntilEpochMs" to f.lockedUntilEpochMs.coerceAtLeast(0L),
        "consentRecorded" to f.consentRecorded,
        "createdAt" to FieldValue.serverTimestamp(),
        "updatedAt" to FieldValue.serverTimestamp()
    )

    private fun policyToFirestoreMap(uid: String, p: PolicyRecord): Map<String, Any?> = mapOf(
        "userId" to uid,
        "familyId" to p.familyId.ifBlank { "unregistered" }.take(128),
        "memberName" to p.memberName.ifBlank { "Member" }.take(120),
        "insurer" to p.insurer.ifBlank { "Insurer" }.take(160),
        "schemeCode" to p.schemeCode.ifBlank { "K" }.take(20),
        "schemeName" to p.schemeName.ifBlank { "Policy" }.take(200),
        "policyNumber" to p.policyNumber.ifBlank { "PENDING" }.take(80),
        "nomineeName" to p.nomineeName.take(120),
        "sumInsured" to p.sumInsured.take(80),
        "premium" to p.premium.take(80),
        "startDate" to p.startDate.take(20),
        "endDate" to p.endDate.take(20),
        "exclusions" to p.exclusions.take(30),
        "coverageDetails" to p.coverageDetails.take(2500),
        "intimationHours" to p.intimationHours.coerceIn(0L, 10_000L),
        "humanConfirmed" to p.humanConfirmed,
        "lostPolicyFlag" to p.lostPolicyFlag,
        "createdAt" to FieldValue.serverTimestamp(),
        "updatedAt" to FieldValue.serverTimestamp()
    )

    private fun caseToFirestoreMap(uid: String, c: ClaimCase): Map<String, Any?> = mapOf(
        "userId" to uid,
        "caseNumber" to c.caseNumber.ifBlank { "BS-2026-0000" }.take(40),
        "familyId" to c.familyId.ifBlank { "unregistered" }.take(128),
        "policyId" to c.policyId.take(128),
        "claimantName" to c.claimantName.ifBlank { "Caller" }.take(120),
        "claimantMobile" to c.claimantMobile.take(20),
        "schemeCode" to c.schemeCode.ifBlank { "K" }.take(20),
        "claimType" to c.claimType.ifBlank { "General Claim" }.take(160),
        "status" to c.status,
        "eventDate" to c.eventDate.take(30),
        "eventTime" to c.eventTime.take(30),
        "eventEpochMs" to c.eventEpochMs.coerceAtLeast(0L),
        "eventPlace" to c.eventPlace.take(200),
        "incidentDescription" to c.incidentDescription.take(3000),
        "answers" to c.answers,
        "documentStatuses" to c.documentStatuses,
        "deadlineEpochMs" to c.deadlineEpochMs.coerceAtLeast(0L),
        "deadlineLabel" to c.deadlineLabel.take(200),
        "assignedHelper" to c.assignedHelper.take(120),
        "assignedVerifier" to c.assignedVerifier.take(120),
        "submissionChannel" to c.submissionChannel.take(300),
        "insurerReferenceNumber" to c.insurerReferenceNumber.take(100),
        "rejectionReason" to c.rejectionReason.take(1000),
        "settlementAmount" to c.settlementAmount.take(80),
        "helperApproved" to c.helperApproved,
        "consentToStore" to c.consentToStore,
        "consentToShareVerifier" to c.consentToShareVerifier,
        "consentToSubmit" to c.consentToSubmit,
        "unverifiedIntakeFlag" to c.unverifiedIntakeFlag,
        "duplicateWarning" to c.duplicateWarning.take(400),
        "transcript" to c.transcript.take(200),
        "history" to c.history.take(200),
        "language" to AppLanguage.fromCode(c.language).code,
        "createdAt" to FieldValue.serverTimestamp(),
        "updatedAt" to FieldValue.serverTimestamp()
    )

    private fun documentToFirestoreMap(uid: String, d: GeneratedDocumentRecord): Map<String, Any?> = mapOf(
        "userId" to uid,
        "caseId" to d.caseId.take(128),
        "title" to d.title.ifBlank { "Document" }.take(240),
        "subtitle" to d.subtitle.take(300),
        "schemeCode" to d.schemeCode.take(20),
        "filePath" to d.filePath.take(500),
        "createdDateLabel" to d.createdDateLabel.take(40),
        "createdEpochMs" to d.createdEpochMs.coerceAtLeast(0L),
        "helperApproved" to d.helperApproved,
        "mimeType" to d.mimeType.ifBlank { "application/pdf" }.take(100),
        "sourceType" to d.sourceType.ifBlank { "CLAIM_PACKET" }.take(60),
        "sourceEmail" to d.sourceEmail.take(240),
        "extractedSummary" to d.extractedSummary.take(2000),
        "policyNumber" to d.policyNumber.take(100),
        "createdAt" to FieldValue.serverTimestamp(),
        "updatedAt" to FieldValue.serverTimestamp()
    )
}
