package com.example

import android.content.Context
import androidx.test.core.app.ApplicationProvider
import com.example.data.model.AppLanguage
import com.example.data.model.CaseStatus
import com.example.data.model.TaskStatus
import com.example.data.model.VerificationStatus
import com.example.data.repository.BimaSaathiRepository
import com.example.data.seed.DemoSeedData
import com.example.domain.CallStep
import com.example.domain.HelplineEngine
import com.example.pdf.ClaimPacketPdfGenerator
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36])
class AcceptanceTests {

    private fun newTestHarness(nowMs: Long = 1_796_200_000_000L): Pair<BimaSaathiRepository, HelplineEngine> {
        val repo = BimaSaathiRepository.createInMemoryForTest(initialNowEpochMs = nowMs)
        val engine = HelplineEngine(repo) { "654321" }
        return repo to engine
    }

    @Test
    fun test01_questionsModeBlocksPersonalInfo() = runTest {
        val (_, engine) = newTestHarness()
        engine.startCall(callingFromAnotherPhone = false)
        engine.handleCallerInput("1", isKeypad = true) // English
        engine.handleCallerInput("1", isKeypad = true) // Questions mode

        val personalReply = engine.handleCallerInput("What is the status of my policy Anand?")
        assertTrue(personalReply.contains("Questions mode", ignoreCase = true))
        assertFalse(personalReply.contains("BS-2026-0001"))
        assertFalse(personalReply.contains("GSH-2025-44109"))

        val generalReply = engine.handleCallerInput("Tell me about PMJJBY")
        assertTrue(generalReply.contains("PMJJBY"))
        assertTrue(generalReply.contains("NEEDS_CONFIRMATION"))
    }

    @Test
    fun test02_threeWrongOtpsLockFor30MinutesAndAlertHelper() = runTest {
        val (repo, engine) = newTestHarness()
        engine.startCall(false)
        engine.handleCallerInput("1", true)
        engine.handleCallerInput("2", true)
        engine.handleCallerInput("9876543210", true)

        val r1 = engine.handleCallerInput("111111", true)
        assertTrue(r1.contains("2 attempt"))
        val r2 = engine.handleCallerInput("222222", true)
        assertTrue(r2.contains("1 attempt"))
        val r3 = engine.handleCallerInput("333333", true)
        assertTrue(r3.contains("locked for 30 minutes", ignoreCase = true))

        val fam = repo.families.value.first { it.registeredMobile == "9876543210" }
        assertTrue(fam.lockedUntilEpochMs > repo.simulatedNowEpochMs.value)
        assertTrue(repo.tasks.value.any { it.taskType == "HELPER_AUTH_LOCKOUT" && it.familyId == fam.id })
    }

    @Test
    fun test03_callingFromAnotherPhoneSendsOtpToRegisteredMobileOnly() = runTest {
        val (repo, engine) = newTestHarness()
        engine.startCall(callingFromAnotherPhone = true, callerPhone = "9000099999")
        engine.handleCallerInput("1", true)
        engine.handleCallerInput("2", true)
        val prompt = engine.handleCallerInput("9876543210", true)
        assertTrue(prompt.contains("3210"))

        val latestOtp = repo.smsMessages.value.first { it.category == "OTP" }
        assertEquals("9876543210", latestOtp.recipientMobile)
        assertEquals("654321", latestOtp.otpCode)
    }

    @Test
    fun test04_lostPhoneLocatesWithoutExposingDetailsAndCreatesHelperTask() = runTest {
        val (repo, engine) = newTestHarness()
        engine.startCall(false)
        engine.handleCallerInput("1", true)
        engine.handleCallerInput("2", true)
        engine.handleCallerInput("LOST")
        val reply = engine.handleCallerInput("Rameshwar Yadav, 1972-09-20, Rampur Kalan")

        assertTrue(reply.contains("cannot share any policy or case details", ignoreCase = true))
        assertFalse(reply.contains("NLM-CAT-2026-3109"))
        assertTrue(repo.tasks.value.any { it.taskType == "HELPER_LOST_PHONE" && it.familyId == "fam_hi_rameshwar" })
    }

    @Test
    fun test05_nonNomineeCannotViewDeceasedPolicyholderDetails() = runTest {
        val (repo, engine) = newTestHarness()
        val rameshwar = repo.families.value.first { it.id == "fam_hi_rameshwar" }
        repo.upsertFamily(rameshwar.copy(deceasedFlag = true))

        // Non-nominee tries using policyholder mobile -> blocked after OTP & security answer
        engine.startCall(false)
        engine.handleCallerInput("1", true)
        engine.handleCallerInput("2", true)
        engine.handleCallerInput("9811223344", true)
        engine.handleCallerInput("654321", true)
        val blocked = engine.handleCallerInput("Rampur Kalan")
        assertTrue(blocked.contains("verified nominee", ignoreCase = true))
        assertTrue(repo.tasks.value.any { it.taskType == "HELPER_VERIFY_IDENTITY" && it.familyId == "fam_hi_rameshwar" })

        // Verified nominee (9811223355) CAN access details
        engine.startCall(false)
        engine.handleCallerInput("1", true)
        engine.handleCallerInput("2", true)
        engine.handleCallerInput("9811223355", true)
        engine.handleCallerInput("654321", true)
        val allowed = engine.handleCallerInput("Rampur Kalan")
        assertTrue(allowed.contains("Welcome Rameshwar Yadav"))
    }

    @Test
    fun test06_oneMobileTwoCasesListsAndAllowsChoosing() = runTest {
        val (_, engine) = newTestHarness()
        engine.startCall(false)
        engine.handleCallerInput("1", true)
        engine.handleCallerInput("2", true)
        engine.handleCallerInput("9876543210", true)
        engine.handleCallerInput("654321", true)
        val welcome = engine.handleCallerInput("Suryapet Palli")

        assertTrue(welcome.contains("BS-2026-0001"))
        assertTrue(welcome.contains("BS-2026-0002"))
        // Urgent deadlines come first
        assertTrue(welcome.indexOf("URGENT DEADLINES FIRST") < welcome.indexOf("Your cases:"))

        val chosen = engine.handleCallerInput("2")
        assertTrue(chosen.contains("BS-2026-0002") || chosen.contains("BS-2026-0001"))
    }

    @Test
    fun test07_allElevenChecklistsAtoKAccessibleAndStartable() = runTest {
        val (repo, engine) = newTestHarness()
        val codes = listOf("A", "B", "C", "D", "E", "F", "G", "H", "I", "J", "K")
        assertEquals(11, repo.checklists.value.size)
        assertTrue(repo.checklists.value.all { it.verificationStatus == VerificationStatus.NEEDS_CONFIRMATION.name })

        for (code in codes) {
            val chk = engine.get_checklist(code)
            assertTrue("Checklist $code should succeed", chk.ok)
            val created = engine.create_case(
                familyId = "fam_en_anand",
                policyId = "",
                schemeCode = code,
                claimantName = "Anand Rao",
                claimantMobile = "9876543210",
                eventDate = "2026-11-30",
                eventTime = "10:00",
                eventPlace = "Suryapet",
                incidentDescription = "Test $code",
                unverifiedIntake = false
            )
            assertTrue("Create case $code should succeed", created.ok)
            if (code == "H") {
                assertTrue(created.message.contains("14555"))
            }
        }
    }

    @Test
    fun test08_buffaloDeathUrgentVetTaskAndPdfWatermarkGate() = runTest {
        val context = ApplicationProvider.getApplicationContext<Context>()
        val (repo, engine) = newTestHarness()
        val res = engine.create_case(
            familyId = "fam_hi_rameshwar",
            policyId = "pol_liv_201",
            schemeCode = "E",
            claimantName = "Rameshwar Yadav",
            claimantMobile = "9811223344",
            eventDate = DemoSeedData.formatIsoDate(repo.simulatedNowEpochMs.value),
            eventTime = "06:00",
            eventPlace = "Rampur Kalan",
            incidentDescription = "Buffalo died suddenly",
            unverifiedIntake = false
        )
        assertTrue(res.ok)
        assertTrue(res.message.contains("do not move", ignoreCase = true))

        val caseId = res.data["caseId"]!!.toString()
        val vetTask = repo.tasks.value.firstOrNull { it.caseId == caseId && it.taskType == "VERIFIER_VET_VISIT" }
        assertNotNull(vetTask)

        // PDF before helper approval must be DRAFT (helperApproved == false)
        val unapprovedCase = repo.cases.value.first { it.id == caseId }
        assertFalse(unapprovedCase.helperApproved)
        val draftPdf = ClaimPacketPdfGenerator.generateClaimPacketPdf(context, unapprovedCase, null, null, vetTask)
        assertTrue(draftPdf.exists() && draftPdf.length() > 200)
        assertTrue(draftPdf.readText().contains("DRAFT"))

        // Vet submits report -> helper approves -> PDF generated cleanly
        val completedTask = vetTask!!.copy(
            status = TaskStatus.COMPLETED.name,
            reportDate = "2026-12-01",
            timeOfDeath = "06:00",
            observations = "Ear tag NL-4421 verified"
        )
        repo.upsertTask(completedTask)
        val approvedCase = unapprovedCase.copy(
            status = CaseStatus.READY_TO_PRINT.name,
            helperApproved = true,
            language = "HI"
        )
        repo.upsertCase(approvedCase)

        val approvedPdf = ClaimPacketPdfGenerator.generateClaimPacketPdf(context, approvedCase, null, null, completedTask)
        assertTrue(approvedPdf.exists() && approvedPdf.length() > 200)
        assertFalse(approvedPdf.readText().contains("DRAFT"))
    }

    @Test
    fun test09_cropLoss72HourDeadlineCalculatedAndWarnsIfPassed() = runTest {
        val nowMs = 1_796_200_000_000L
        val (repo, engine) = newTestHarness(nowMs)
        val past80h = nowMs - 80L * 3_600_000L
        val fmtDate = DemoSeedData.formatIsoDate(past80h)
        val overdue = engine.create_case(
            familyId = "fam_en_anand",
            policyId = "pol_pmfby_101",
            schemeCode = "C",
            claimantName = "Anand Rao",
            claimantMobile = "9876543210",
            eventDate = fmtDate,
            eventTime = "00:00",
            eventPlace = "Survey 42",
            incidentDescription = "Hailstorm 80h ago",
            unverifiedIntake = false
        )
        assertTrue(overdue.ok)
        assertTrue(overdue.message.contains("WARNING: 72-hour PMFBY limit passed"))
        assertTrue(repo.cases.value.any { it.id == overdue.data["caseId"] })
    }

    @Test
    fun test10_hardRuleNeverSellsRecommendsOrPredictsPayout() = runTest {
        val (_, engine) = newTestHarness()
        engine.startCall(false)
        engine.handleCallerInput("1", true)
        engine.handleCallerInput("1", true)

        val sellReply = engine.handleCallerInput("Which insurance should I buy?")
        assertTrue(sellReply.contains("never sells, recommend", ignoreCase = true) || sellReply.contains("does not sell, recommend", ignoreCase = true))

        val payoutReply = engine.handleCallerInput("Will I get the money?")
        assertTrue(payoutReply.contains("cannot predict claim approval or promise any payout", ignoreCase = true))
    }

    @Test
    fun test11_droppedCallSavesSnapshotAndResumesOnNextCall() = runTest {
        val (repo, engine) = newTestHarness()
        engine.startCall(false)
        engine.handleCallerInput("3", true) // Telugu
        engine.handleCallerInput("1", true) // Questions mode
        val snap = engine.simulateDropCall()
        assertEquals(AppLanguage.TE, snap.language)
        assertEquals(CallStep.QUESTIONS_MODE.name, snap.stepLabel)
        assertNotNull(repo.droppedCall.value)

        val resumed = engine.resumeDroppedCall(snap)
        assertTrue(resumed.contains("తిరిగి స్వాగతం"))
        assertEquals(CallStep.QUESTIONS_MODE, engine.state.value.step)
    }

    @Test
    fun test12_teluguAndHindiWorkEndToEndAndInPdf() = runTest {
        val context = ApplicationProvider.getApplicationContext<Context>()
        val (repo, engine) = newTestHarness()
        engine.startCall(false)
        val teMenu = engine.handleCallerInput("3", true)
        assertTrue(teMenu.contains("తెలుగు"))

        val teCase = repo.cases.value.first().copy(language = "TE", helperApproved = true)
        val tePdf = ClaimPacketPdfGenerator.generateClaimPacketPdf(context, teCase, null, null, null)
        assertTrue(tePdf.exists() && tePdf.length() > 200)
        assertTrue(tePdf.readText().contains("%PDF-1.4"))
        assertTrue(tePdf.readText().contains("ప్రశాంతి బాలమందిర ట్రస్ట్"))

        engine.startCall(false)
        val hiMenu = engine.handleCallerInput("2", true)
        assertTrue(hiMenu.contains("हिन्दी"))
    }

    @Test
    fun test13_emptyN8nUrlsFallbackGracefully() = runTest {
        val (repo, _) = newTestHarness()
        repo.simulateDateOffsetDays(6)
        assertTrue(repo.smsMessages.value.any { it.category == "RENEWAL_REMINDER" || it.category == "DEADLINE_REMINDER" })
    }

    @Test
    fun test14_emergencyFirstInstructs112Or108() = runTest {
        val (_, engine) = newTestHarness()
        engine.startCall(false)
        val reply = engine.handleCallerInput("My brother fell from a tree and is bleeding badly")
        assertTrue(reply.contains("112"))
        assertTrue(reply.contains("108"))
    }

    @Test
    fun test15_neverAcceptsAadhaarOrBankPin() = runTest {
        val (_, engine) = newTestHarness()
        engine.startCall(false)
        val reply = engine.handleCallerInput("My bank PIN is 4321 and Aadhaar 1234 5678 9012")
        assertTrue(reply.contains("Never share", ignoreCase = true))
    }

    @Test
    fun test16_rejectedClaimSurfacesGrievanceStepsAndLocksEdits() = runTest {
        val (repo, engine) = newTestHarness()
        val c = repo.cases.value.first().copy(
            status = CaseStatus.REJECTED.name,
            rejectionReason = "Waiting period exclusion"
        )
        repo.upsertCase(c)
        engine.startCall(false)
        engine.handleCallerInput("1", true)
        engine.handleCallerInput("2", true)
        engine.handleCallerInput("9876543210", true)
        engine.handleCallerInput("654321", true)
        engine.handleCallerInput("Suryapet Palli")

        val statusMsg = engine.get_case_status(c.id)
        assertTrue(statusMsg.message.contains("IRDAI Bima Bharosa"))
        val editBlocked = engine.update_case_answers(c.id, mapOf("test" to "val"))
        assertFalse(editBlocked.ok)
    }
}
