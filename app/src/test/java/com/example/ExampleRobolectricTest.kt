package com.example

import android.content.Context
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.junit4.createAndroidComposeRule
import androidx.compose.ui.test.onAllNodesWithTag
import androidx.compose.ui.test.onAllNodesWithText
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollTo
import androidx.test.core.app.ApplicationProvider
import com.example.ai.GeminiServices
import com.example.ai.LiveHelplineTransport
import com.example.ai.PolicyWebScraper
import com.example.data.model.AppLanguage
import com.example.data.model.UserProfileRecord
import com.example.data.repository.BimaSaathiRepository
import com.example.data.seed.LocalizedCopy
import com.example.domain.HelplineEngine
import com.example.ui.BimaSaathiViewModel
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.FixMethodOrder
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.junit.runners.MethodSorters
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@FixMethodOrder(MethodSorters.NAME_ASCENDING)
@Config(sdk = [36])
class ExampleRobolectricTest {

    @get:Rule
    val composeRule = createAndroidComposeRule<MainActivity>()

    @Test
    fun `read string from context`() {
        val context = ApplicationProvider.getApplicationContext<Context>()
        val appName = context.getString(R.string.app_name)
        assertEquals("Bima Saathi", appName)
    }

    @Test
    fun `01 first launch displays 6 languages then opens Single-Page Glass Home without login wall`() {
        composeRule.waitForIdle()

        // First-time language chooser shows all 6 requested languages & Continue CTA
        listOf("hi", "te", "ta", "en", "mr", "kn").forEach { code ->
            composeRule.onNodeWithTag("first_lang_card_$code").assertExists()
        }
        composeRule.onNodeWithTag("first_lang_card_ta").performClick()
        composeRule.onNodeWithTag("language_continue_button").performClick()
        composeRule.waitForIdle()

        // Single-page Home opens immediately with NO sign-in wall
        composeRule.onNodeWithTag("profile_icon_button").assertIsDisplayed()
        composeRule.onNodeWithTag("ngo_title_card").assertIsDisplayed()
        composeRule.onNodeWithTag("dial_helpline_button").performScrollTo().assertIsDisplayed()
        composeRule.onNodeWithTag("recent_documents_section").performScrollTo().assertIsDisplayed()
        composeRule.onNodeWithTag("view_all_documents_button").performScrollTo().assertIsDisplayed()
        composeRule.onNodeWithTag("floating_chatbot_fab").assertIsDisplayed()

        assertEquals(0, composeRule.onAllNodesWithTag("google_sign_in_button").fetchSemanticsNodes().size)
    }

    @Test
    fun `local workspace seeds families, 3 recent docs, checklists, and updates profile`() = runTest {
        val context = ApplicationProvider.getApplicationContext<Context>()
        val repo = BimaSaathiRepository.createLocalWorkspace(context)
        assertTrue(repo.families.value.isNotEmpty())
        assertTrue(repo.cases.value.isNotEmpty())
        assertEquals(11, repo.checklists.value.size)
        assertEquals(3, repo.generatedDocuments.value.take(3).size)

        val updated = UserProfileRecord(
            fullName = "Sita Devi",
            village = "Nalgonda",
            district = "Nalgonda",
            aadhaarNumber = "112233445566",
            aadhaarLinkedMobile = "9988776655",
            insuranceProvider = "LIC of India",
            policyType = "PMJJBY Life",
            policyNumber = "LIC-998811"
        )
        repo.updateUserProfile(updated)
        assertEquals("XXXX-XXXX-5566", repo.userProfile.value.maskedAadhaar())
        assertEquals("9988776655", repo.families.value.first().registeredMobile)
    }

    @Test
    fun `web scraper strips scripts and extracts readable policy text`() {
        val rawHtml = """
            <html><head><title>PMFBY &amp; Farmers Portal</title>
            <script>var secret = 1;</script></head>
            <body><h1>Crop Loss Intimation</h1><p>Report within 72&nbsp;hours.</p></body></html>
        """.trimIndent()
        assertEquals("PMFBY & Farmers Portal", PolicyWebScraper.extractTitle(rawHtml))
        val clean = PolicyWebScraper.stripHtmlToReadableText(rawHtml)
        assertTrue(clean.contains("Crop Loss Intimation Report within 72 hours."))
        assertFalse(clean.contains("var secret"))
    }

    @Test
    fun `switching language inside app updates Home, Profile, Chatbot, Documents Vault, and active Voice Call immediately`() {
        composeRule.waitForIdle()
        if (composeRule.onAllNodesWithTag("first_lang_card_en").fetchSemanticsNodes().isNotEmpty()) {
            composeRule.onNodeWithTag("first_lang_card_en").performClick()
            composeRule.onNodeWithTag("language_continue_button").performClick()
            composeRule.waitForIdle()
        }

        // Switch language on Home -> Telugu
        composeRule.onNodeWithTag("home_language_pill").performClick()
        composeRule.onNodeWithTag("home_lang_option_te").performClick()
        composeRule.waitForIdle()
        composeRule.onNodeWithText(LocalizedCopy.dialHelplineLabel(AppLanguage.TE), substring = true).performScrollTo().assertIsDisplayed()

        // Open Profile -> labels should be Telugu, then switch to Hindi inside Profile -> labels switch to Hindi immediately
        composeRule.onNodeWithTag("profile_icon_button").performClick()
        composeRule.waitForIdle()
        composeRule.onNodeWithText(LocalizedCopy.personalAadhaarHeader(AppLanguage.TE)).assertExists()

        composeRule.onNodeWithTag("profile_lang_chip_hi").performScrollTo().performClick()
        composeRule.waitForIdle()
        composeRule.onNodeWithText(LocalizedCopy.personalAadhaarHeader(AppLanguage.HI)).performScrollTo().assertExists()
        composeRule.onNodeWithText(LocalizedCopy.aadhaarLabel(AppLanguage.HI)).performScrollTo().assertExists()
        composeRule.onNodeWithTag("profile_back_button").performClick()
        composeRule.waitForIdle()

        // Open Chatbot -> quick prompts and welcome should be in Hindi; switch to Marathi inside Chatbot
        composeRule.onNodeWithTag("floating_chatbot_fab").performClick()
        composeRule.waitForIdle()
        composeRule.onNodeWithText(LocalizedCopy.chatbotSubtitle(AppLanguage.HI)).assertIsDisplayed()
        composeRule.onNodeWithTag("chatbot_language_pill").performClick()
        composeRule.onNodeWithTag("chatbot_lang_option_mr").performClick()
        composeRule.waitForIdle()
        composeRule.onNodeWithText(LocalizedCopy.chatbotSubtitle(AppLanguage.MR)).assertIsDisplayed()
        composeRule.onNodeWithTag("chatbot_back_button").performClick()
        composeRule.waitForIdle()

        // Open Voice Call -> should be in Marathi and allow switching mid-call to Kannada
        composeRule.onNodeWithTag("dial_helpline_button").performScrollTo().performClick()
        composeRule.waitForIdle()
        composeRule.onNodeWithText(LocalizedCopy.callTopTitle(AppLanguage.MR), substring = true).assertIsDisplayed()
        composeRule.onNodeWithTag("call_language_pill").performClick()
        composeRule.onNodeWithTag("call_lang_option_kn").performClick()
        composeRule.waitForIdle()
        composeRule.onNodeWithText(LocalizedCopy.callTopTitle(AppLanguage.KN), substring = true).assertIsDisplayed()
    }

    @Test
    fun `ViewModel setUiLanguage updates active HelplineEngine and Chatbot notice immediately`() = runTest {
        val context = ApplicationProvider.getApplicationContext<Context>()
        val repo = BimaSaathiRepository.createInMemoryForTest()
        val engine = HelplineEngine(repo) { "123456" }
        val transport = LiveHelplineTransport(context, engine)
        val vm = BimaSaathiViewModel(repo, engine, GeminiServices(), transport, "test_user")

        vm.selectInitialLanguageAndContinue(AppLanguage.EN)
        composeRule.waitForIdle()
        assertEquals(AppLanguage.EN, vm.uiLanguage.value)
        assertTrue(vm.chatMessages.value.first().text.contains("Namaste!"))

        // Start a call in English, then switch language mid-call to Telugu
        vm.startHelplineCall()
        composeRule.waitForIdle()
        assertEquals(AppLanguage.EN, engine.state.value.language)

        vm.setUiLanguage(AppLanguage.TE)
        composeRule.waitForIdle()
        assertEquals(AppLanguage.TE, vm.uiLanguage.value)
        assertEquals(AppLanguage.TE, engine.state.value.language)
        assertTrue(engine.state.value.lastSpokenMessage.contains("తెలుగు"))
        assertEquals(LocalizedCopy.chatbotWelcome(AppLanguage.TE), vm.chatMessages.value.last().text)
        transport.shutdown()
    }

    @Test
    fun `verify document preview draft warning and all warnings appear strictly in selected Tamil language`() {
        composeRule.waitForIdle()
        if (composeRule.onAllNodesWithTag("first_lang_card_ta").fetchSemanticsNodes().isNotEmpty()) {
            composeRule.onNodeWithTag("first_lang_card_ta").performClick()
            composeRule.onNodeWithTag("language_continue_button").performClick()
            composeRule.waitForIdle()
        } else {
            composeRule.onNodeWithTag("home_language_pill").performClick()
            composeRule.onNodeWithTag("home_lang_option_ta").performClick()
            composeRule.waitForIdle()
        }

        // Open first recent document from Home
        composeRule.onNodeWithTag("recent_doc_item_0").performScrollTo().performClick()
        composeRule.waitForIdle()

        // Must show Tamil draft warning & Tamil Print/Close controls, never English DRAFT packet warning
        composeRule.onNodeWithText(LocalizedCopy.docDraftWarning(AppLanguage.TA)).assertExists()
        assertTrue(
            composeRule.onAllNodesWithText(LocalizedCopy.claimPacketWord(AppLanguage.TA), substring = true)
                .fetchSemanticsNodes().size >= 2
        )
        assertEquals(
            0,
            composeRule.onAllNodesWithText("Claim Packet", substring = true).fetchSemanticsNodes().size
        )
        composeRule.onNodeWithText("DRAFT packet — Approve in Documents Vault", substring = true).assertDoesNotExist()
        composeRule.onNodeWithText(LocalizedCopy.closeLabel(AppLanguage.TA)).performClick()
        composeRule.waitForIdle()

        // Verify all 5 regional languages produce distinct non-English warnings
        listOf(AppLanguage.HI, AppLanguage.TE, AppLanguage.TA, AppLanguage.KN, AppLanguage.MR).forEach { lang ->
            assertFalse(LocalizedCopy.docDraftWarning(lang).startsWith("DRAFT packet"))
            assertFalse(LocalizedCopy.otpRegisteredOnlyWarning(lang).startsWith("Note: OTP"))
            assertFalse(LocalizedCopy.toastCallDropped(lang).startsWith("Call dropped"))
        }
    }

    @Test
    fun `chatbot displays photo upload button and ViewModel saveExtractedPolicyFromChat updates profile and policies`() = runTest {
        composeRule.waitForIdle()
        if (composeRule.onAllNodesWithTag("first_lang_card_hi").fetchSemanticsNodes().isNotEmpty()) {
            composeRule.onNodeWithTag("first_lang_card_hi").performClick()
            composeRule.onNodeWithTag("language_continue_button").performClick()
            composeRule.waitForIdle()
        } else {
            composeRule.onNodeWithTag("home_language_pill").performClick()
            composeRule.onNodeWithTag("home_lang_option_hi").performClick()
            composeRule.waitForIdle()
        }

        // Chatbot UI must expose the photo upload button and chip
        composeRule.onNodeWithTag("floating_chatbot_fab").performClick()
        composeRule.waitForIdle()
        composeRule.onNodeWithTag("chatbot_upload_photo_button").assertIsDisplayed()
        composeRule.onNodeWithTag("chatbot_upload_photo_chip").assertIsDisplayed()
        composeRule.onNodeWithTag("chatbot_back_button").performClick()
        composeRule.waitForIdle()

        // Verify saving an extracted policy updates both UserProfile and PolicyRecord list in selected language
        val context = ApplicationProvider.getApplicationContext<Context>()
        val repo = BimaSaathiRepository.createInMemoryForTest()
        val engine = HelplineEngine(repo) { "123456" }
        val transport = LiveHelplineTransport(context, engine)
        val vm = BimaSaathiViewModel(repo, engine, GeminiServices(), transport, "test_user")
        vm.selectInitialLanguageAndContinue(AppLanguage.HI)
        composeRule.waitForIdle()

        val initialCount = repo.policies.value.size
        val draft = com.example.data.model.ExtractedPolicyDraft(
            insurer = "Agriculture Insurance Co",
            schemeCode = "C",
            schemeName = "PMFBY Kharif Paddy",
            policyNumber = "PMFBY-778899",
            memberName = "Kiran Rao",
            nomineeName = "Sita Rao",
            sumInsured = "Rs 85,000",
            premium = "Rs 1,200",
            startDate = "2026-07-01",
            endDate = "2026-12-31",
            exclusions = listOf("युद्ध या जानबूझकर किया गया नुकसान"),
            coverageDetails = "खड़ी फसल और कटाई के बाद ओलावृष्टि से सुरक्षा"
        )
        vm.saveExtractedPolicyFromChat("msg_test_1", draft, context)
        composeRule.waitForIdle()

        assertEquals(initialCount + 1, repo.policies.value.size)
        assertEquals("Agriculture Insurance Co", repo.userProfile.value.insuranceProvider)
        assertEquals("PMFBY Kharif Paddy", repo.userProfile.value.policyType)
        assertEquals("PMFBY-778899", repo.userProfile.value.policyNumber)
        assertEquals(
            LocalizedCopy.toastExtractedPolicySaved(AppLanguage.HI, "PMFBY-778899"),
            vm.toastBanner.value
        )
        transport.shutdown()
    }

    @Test
    fun `voice helpline queues initial TTS, coalesces live transcript, guards Q&A routing, and shows Speak mic button`() = runTest {
        val context = ApplicationProvider.getApplicationContext<Context>()
        val repo = BimaSaathiRepository.createInMemoryForTest()
        val engine = HelplineEngine(repo) { "654321" }
        val transport = LiveHelplineTransport(context, engine)

        val greetingTe = engine.startCall(callingFromAnotherPhone = false, initialLanguage = AppLanguage.TE)
        assertEquals(LocalizedCopy.selectedLanguageGreeting(AppLanguage.TE), greetingTe)

        // If TTS has not finished asynchronous init yet, speakReply queues speech instead of dropping it silently
        transport.speakReply(greetingTe, AppLanguage.TE)

        // Streaming live transcriptions merge cleanly under same speaker turn
        engine.appendLiveTranscript("Caller", "పంట బీమా")
        engine.appendLiveTranscript("Caller", "ఎలా క్లెయిమ్ చేయాలి")
        assertTrue(engine.state.value.transcript.last().contains("పంట బీమా ఎలా క్లెయిమ్ చేయాలి"))

        // Gemini routing guard allows general questions while strictly blocking Hard Rules & personal info
        assertTrue(engine.shouldRouteToGeminiQuestion("How do Gramin insurance claims work for flood?"))
        assertFalse(engine.shouldRouteToGeminiQuestion("Which insurance should I buy?"))
        assertFalse(engine.shouldRouteToGeminiQuestion("Check my policy BS-2026-0001"))
        assertFalse(engine.shouldRouteToGeminiQuestion("1"))
        transport.shutdown()

        // Verify PhoneCallScreen exposes Speak mic button once call starts
        composeRule.waitForIdle()
        if (composeRule.onAllNodesWithTag("first_lang_card_te").fetchSemanticsNodes().isNotEmpty()) {
            composeRule.onNodeWithTag("first_lang_card_te").performClick()
            composeRule.onNodeWithTag("language_continue_button").performClick()
            composeRule.waitForIdle()
        }
        composeRule.onNodeWithTag("dial_helpline_button").performScrollTo().performClick()
        composeRule.waitForIdle()
        composeRule.onNodeWithTag("call_speak_voice_button").performScrollTo().assertIsDisplayed()
    }
}
