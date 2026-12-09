package com.example.domain

import com.example.data.model.AppLanguage
import com.example.data.model.AuditLogEntry
import com.example.data.model.CaseStatus
import com.example.data.model.ChecklistRecord
import com.example.data.model.ClaimCase
import com.example.data.model.DemoSmsMessage
import com.example.data.model.DroppedCallSnapshot
import com.example.data.model.FamilyRecord
import com.example.data.model.PolicyRecord
import com.example.data.model.TaskStatus
import com.example.data.model.VerificationStatus
import com.example.data.model.WorkflowTask
import com.example.data.repository.BimaSaathiRepository
import com.example.data.seed.DemoSeedData
import com.example.data.seed.LocalizedCopy
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import kotlin.random.Random

enum class CallStep {
    IDLE,
    RINGING,
    LANGUAGE_SELECT,
    MAIN_MENU,
    QUESTIONS_MODE,
    AUTH_MOBILE_ENTRY,
    AUTH_OTP_ENTRY,
    AUTH_SECURITY_QUESTION,
    LOST_PHONE_LOCATE,
    UNREGISTERED_INTAKE,
    DECEASED_REPORT,
    AUTHENTICATED_HOME,
    CHOOSE_CASE,
    CASE_DETAIL_OR_ANSWERS,
    NEW_CLAIM_SCHEME_SELECT,
    CONSENT_CHECK,
    SUMMARY_ENDED
}

data class CallSessionUiState(
    val step: CallStep = CallStep.IDLE,
    val language: AppLanguage = AppLanguage.EN,
    val callingFromAnotherPhone: Boolean = false,
    val callerDisplayNumber: String = "9876543210",
    val registeredMobileEntered: String = "",
    val foundFamilyId: String? = null,
    val authenticatedFamilyId: String? = null,
    val isNomineeOrAppointeeOrHeirVerified: Boolean = false,
    val pendingOtpCode: String = "",
    val pendingOtpExpiresAtMs: Long = 0L,
    val securityQuestionType: String = "VILLAGE", // VILLAGE or DOB
    val activeCaseId: String? = null,
    val pendingNewSchemeCode: String? = null,
    val pendingConsentAction: String = "",
    val lastSpokenMessage: String = "",
    val transcript: List<String> = emptyList(),
    val isSlowSpeech: Boolean = false,
    val callActive: Boolean = false,
    val callDurationSeconds: Int = 0
)

data class ToolResult(
    val ok: Boolean,
    val message: String,
    val data: Map<String, Any?> = emptyMap()
)

/**
 * Transport-agnostic Helpline State Machine and Server-Enforced Tool Executor.
 * All 18 server functions from Section 11 are enforced here, completely independent
 * of Gemini Live audio transport or UI widgets.
 */
class HelplineEngine(
    private val repository: BimaSaathiRepository,
    private val otpGenerator: () -> String = { (100000 + Random.nextInt(900000)).toString() }
) {
    private val _state = MutableStateFlow(CallSessionUiState())
    val state: StateFlow<CallSessionUiState> = _state.asStateFlow()

    private val stepHistory = mutableListOf<CallStep>()

    fun maskNumber(raw: String): String {
        val clean = raw.trim()
        if (clean.length <= 4) return "XXXX"
        return "XXXX-" + clean.takeLast(4)
    }

    fun startCall(
        callingFromAnotherPhone: Boolean,
        callerPhone: String = "9000011111",
        initialLanguage: AppLanguage? = null
    ): String {
        stepHistory.clear()
        if (initialLanguage != null) {
            val greeting = LocalizedCopy.selectedLanguageGreeting(initialLanguage)
            _state.value = CallSessionUiState(
                step = CallStep.MAIN_MENU,
                language = initialLanguage,
                callingFromAnotherPhone = callingFromAnotherPhone,
                callerDisplayNumber = callerPhone,
                callActive = true,
                lastSpokenMessage = greeting,
                transcript = listOf("Bima Saathi: $greeting")
            )
            return greeting
        }
        val greeting = LocalizedCopy.openingTriLingualGreeting()
        _state.value = CallSessionUiState(
            step = CallStep.LANGUAGE_SELECT,
            callingFromAnotherPhone = callingFromAnotherPhone,
            callerDisplayNumber = callerPhone,
            callActive = true,
            lastSpokenMessage = greeting,
            transcript = listOf("Bima Saathi: $greeting")
        )
        return greeting
    }

    suspend fun syncLanguage(lang: AppLanguage): String? {
        val cur = _state.value
        if (!cur.callActive) {
            _state.value = cur.copy(language = lang)
            return null
        }
        val nextStep = if (cur.step == CallStep.LANGUAGE_SELECT) CallStep.MAIN_MENU else cur.step
        _state.value = cur.copy(language = lang, step = nextStep)
        audit("set_language", "Caller", lang.code, "Switched active call language to ${lang.displayName}")
        val msg = LocalizedCopy.languageSwitchedNotice(lang) + "\n" + promptForStep(nextStep, lang)
        return reply(msg)
    }

    suspend fun resumeDroppedCall(snapshot: DroppedCallSnapshot): String {
        val lang = snapshot.language
        val resumedStep = try { CallStep.valueOf(snapshot.stepLabel) } catch (_: Exception) { CallStep.MAIN_MENU }
        val msg = when (lang) {
            AppLanguage.EN -> "Welcome back. Resuming your previous call at step ${resumedStep.name}. How would you like to continue?"
            AppLanguage.HI -> "वापसी पर स्वागत है। आपकी पिछली कॉल वहीं से आगे बढ़ाई जा रही है (${resumedStep.name})। आप आगे क्या करना चाहेंगे?"
            AppLanguage.TE -> "తిరిగి స్వాగతం. మీ మునుపటి కాల్ ఆగిన చోటు (${resumedStep.name}) నుండి కొనసాగుతోంది. మీరు ఎలా కొనసాగాలనుకుంటున్నారు?"
            AppLanguage.TA -> "மீண்டும் வருக. உங்கள் முந்தைய அழைப்பு நிறுத்தப்பட்ட இடத்திலிருந்து (${resumedStep.name}) தொடர்கிறது. எப்படித் தொடர விரும்புகிறீர்கள்?"
            AppLanguage.KN -> "ಮರಳಿ ಸ್ವಾಗತ. ನಿಮ್ಮ ಹಿಂದಿನ ಕರೆ ನಿಂತ ಹಂತದಿಂದ (${resumedStep.name}) ಮುಂದುವರಿಯುತ್ತಿದೆ. ನೀವು ಹೇಗೆ ಮುಂದುವರಿಯಲು ಬಯಸುತ್ತೀರಿ?"
            AppLanguage.MR -> "पुन्हा स्वागत आहे. तुमचा मागील कॉल थांबलेल्या टप्प्यापासून (${resumedStep.name}) पुढे सुरू होत आहे. तुम्हाला पुढे काय करायचे आहे?"
        }
        _state.value = CallSessionUiState(
            step = resumedStep,
            language = lang,
            registeredMobileEntered = snapshot.registeredMobile,
            authenticatedFamilyId = snapshot.authenticatedFamilyId,
            foundFamilyId = snapshot.authenticatedFamilyId,
            activeCaseId = snapshot.activeCaseId,
            callActive = true,
            lastSpokenMessage = msg,
            transcript = snapshot.transcript + "Bima Saathi: $msg"
        )
        repository.clearDroppedCall()
        audit("RESUME_DROPPED_CALL", "Caller", snapshot.activeCaseId ?: "", "Resumed dropped call at ${resumedStep.name}")
        return msg
    }

    suspend fun simulateDropCall(): DroppedCallSnapshot {
        val cur = _state.value
        val snap = DroppedCallSnapshot(
            language = cur.language,
            stepLabel = cur.step.name,
            mode = cur.step.name,
            registeredMobile = cur.registeredMobileEntered,
            authenticatedFamilyId = cur.authenticatedFamilyId,
            activeCaseId = cur.activeCaseId,
            transcript = cur.transcript,
            savedAtEpochMs = repository.simulatedNowEpochMs.value
        )
        repository.saveDroppedCall(snap)
        _state.value = cur.copy(callActive = false, step = CallStep.IDLE)
        return snap
    }

    suspend fun handleCallerInput(rawInput: String, isKeypad: Boolean = false): String {
        val input = rawInput.trim()
        if (input.isBlank()) return _state.value.lastSpokenMessage

        val cur = _state.value
        val displayUser = if (isKeypad && cur.step == CallStep.AUTH_OTP_ENTRY) "****** (keypad)" else input
        appendTranscript("Caller: $displayUser")

        // Emergency rule first
        if (isEmergencyInput(input)) {
            val emg = LocalizedCopy.emergencyWarning(cur.language)
            return reply(emg)
        }

        // Sensitive PII guard (never ask/accept full Aadhaar, bank PIN, card number, bank OTP)
        if (containsForbiddenBankOrAadhaarAttempt(input)) {
            val warn = LocalizedCopy.piiNeverShareWarning(cur.language)
            return reply(warn)
        }

        // Hard Rule: never sell/recommend/approve insurance or predict payout
        if (violatesHardRule(input)) {
            val decline = LocalizedCopy.hardRuleDecline(cur.language)
            return reply(decline)
        }

        // Universal call commands: 0 -> talk to a person, repeat, slower, go back
        val lower = input.lowercase()
        if (input == "0" || "talk to a person" in lower || "human" in lower || "helper" in lower || "मददगार" in input || "సహాయ" in input || "உதவியாளர்" in input || "ಸಹಾಯಕ" in input || "मदतनीस" in input) {
            val res = create_helper_task(
                taskType = "HELPER_CALLBACK",
                title = "Live Call Transfer Request (${cur.language.code})",
                description = "Caller asked for a person during ${cur.step.name}. Mobile: ${maskNumber(cur.registeredMobileEntered)}",
                familyId = cur.authenticatedFamilyId ?: cur.foundFamilyId ?: "",
                caseId = cur.activeCaseId ?: "",
                urgent = true
            )
            val msg = if (res.ok) LocalizedCopy.helperTransferMessage(cur.language) else res.message
            return reply(msg)
        }
        if (lower == "repeat" || "दोहरा" in input || "మళ్ళీ" in input || "மீண்டும்" in input || "ಮತ್ತೆ" in input || "पुन्हा" in input) {
            return reply(cur.lastSpokenMessage)
        }
        if (lower == "slower" || "slow" in lower || "धीरे" in input || "నెమ్మది" in input || "மெதுவாக" in input || "ನಿಧಾನ" in input || "हळू" in input) {
            _state.value = _state.value.copy(isSlowSpeech = true)
            val prefix = when (cur.language) {
                AppLanguage.EN -> "(Speaking slowly) "
                AppLanguage.HI -> "(धीरे-धीरे) "
                AppLanguage.TE -> "(నెమ్మదిగా) "
                AppLanguage.TA -> "(மெதுவாகப் பேசுகிறேன்) "
                AppLanguage.KN -> "(ನಿಧಾನವಾಗಿ ಮಾತನಾಡುತ್ತಿದ್ದೇನೆ) "
                AppLanguage.MR -> "(हळू बोलत आहे) "
            }
            return reply(prefix + cur.lastSpokenMessage)
        }
        if (lower == "go back" || input == "*" || "पीछे" in input || "వెనక్కి" in input || "பின்" in input || "ಹಿಂದೆ" in input || "मागे" in input) {
            val prev = stepHistory.removeLastOrNull() ?: CallStep.MAIN_MENU
            _state.value = _state.value.copy(step = prev)
            return reply(promptForStep(prev, _state.value.language))
        }

        return when (cur.step) {
            CallStep.IDLE, CallStep.RINGING -> startCall(cur.callingFromAnotherPhone, cur.callerDisplayNumber)
            CallStep.LANGUAGE_SELECT -> processLanguageSelect(input)
            CallStep.MAIN_MENU -> processMainMenu(input)
            CallStep.QUESTIONS_MODE -> processQuestionsMode(input)
            CallStep.AUTH_MOBILE_ENTRY -> processMobileEntry(input)
            CallStep.AUTH_OTP_ENTRY -> processOtpEntry(input)
            CallStep.AUTH_SECURITY_QUESTION -> processSecurityAnswer(input)
            CallStep.LOST_PHONE_LOCATE -> processLostPhoneLocate(input)
            CallStep.UNREGISTERED_INTAKE -> processUnregisteredIntake(input)
            CallStep.DECEASED_REPORT -> processDeceasedReport(input)
            CallStep.AUTHENTICATED_HOME -> processAuthenticatedHome(input)
            CallStep.CHOOSE_CASE -> processChooseCase(input)
            CallStep.NEW_CLAIM_SCHEME_SELECT -> processNewClaimScheme(input)
            CallStep.CONSENT_CHECK -> processConsentCheck(input)
            CallStep.CASE_DETAIL_OR_ANSWERS -> processCaseDetailOrAnswers(input)
            CallStep.SUMMARY_ENDED -> end_call_summary().message
        }
    }

    private suspend fun processLanguageSelect(input: String): String {
        val lower = input.lowercase()
        val lang = when {
            input == "1" || "english" in lower -> AppLanguage.EN
            input == "2" || "hindi" in lower || "हिन्दी" in input || "हिंदी" in input -> AppLanguage.HI
            input == "3" || "telugu" in lower || "తెలుగు" in input -> AppLanguage.TE
            input == "4" || "tamil" in lower || "தமிழ்" in input -> AppLanguage.TA
            input == "5" || "kannada" in lower || "ಕನ್ನಡ" in input -> AppLanguage.KN
            input == "6" || "marathi" in lower || "मराठी" in input -> AppLanguage.MR
            else -> return reply(LocalizedCopy.openingTriLingualGreeting())
        }
        set_language(lang.code)
        pushStep(CallStep.MAIN_MENU)
        return reply(LocalizedCopy.mainMenuPrompt(lang))
    }

    private suspend fun processMainMenu(input: String): String {
        val lang = _state.value.language
        val lower = input.lowercase().trim()
        val wordCount = lower.split(Regex("\\s+")).filter { it.isNotBlank() }.size
        val isShort = wordCount <= 3
        val wantsQuestions = input == "1" || (isShort && (
            "question" in lower || "जानकारी" in input || "సమాచారం" in input ||
                "கேள்வி" in input || "ಪ್ರಶ್ನೆ" in input || "माहिती" in input
            ))
        val wantsAccountOrClaim = input == "2" || (isShort && (
            "claim" in lower || "policy" in lower || "क्लेम" in input ||
                "పాలసీ" in input || "பாலிசி" in input || "ಪಾಲಿಸಿ" in input || "पॉलिसी" in input
            ))
        return when {
            wantsQuestions -> {
                pushStep(CallStep.QUESTIONS_MODE)
                val msg = when (lang) {
                    AppLanguage.EN -> "Questions mode: Ask about PMJJBY, PMSBY, PMFBY crop, Livestock, Health, Ayushman PM-JAY, or insurance terms. (No personal data is shown here.)"
                    AppLanguage.HI -> "सामान्य जानकारी: आप PMJJBY, PMSBY, फसल बीमा, पशु बीमा, स्वास्थ्य, आयुष्मान या बीमा शब्दों के बारे में पूछ सकते हैं।"
                    AppLanguage.TE -> "సాధారణ సమాచారం: PMJJBY, PMSBY, పంట బీమా, పశు బీమా, ఆరోగ్య, ఆయుష్మాన్ లేదా బీమా పదాల గురించి అడగండి."
                    AppLanguage.TA -> "பொது கேள்விகள்: PMJJBY, PMSBY, பயிர் காப்பீடு, கால்நடை, ஆரோக்கியம், ஆயுஷ்மான் பற்றி கேட்கலாம்."
                    AppLanguage.KN -> "ಸಾಮಾನ್ಯ ಪ್ರಶ್ನೆಗಳು: PMJJBY, PMSBY, ಬೆಳೆ ವಿಮೆ, ಜಾನುವಾರು, ಆರೋಗ್ಯ, ಆಯುಷ್ಮಾನ್ ಬಗ್ಗೆ ಕೇಳಿ."
                    AppLanguage.MR -> "सामान्य प्रश्न: तुम्ही PMJJBY, PMSBY, पीक विमा, पशु विमा, आरोग्य, आयुष्मान याबद्दल विचारू शकता."
                }
                reply(msg)
            }
            wantsAccountOrClaim -> {
                pushStep(CallStep.AUTH_MOBILE_ENTRY)
                reply(LocalizedCopy.piiNeverShareWarning(lang) + "\n" + LocalizedCopy.enterMobilePrompt(lang))
            }
            else -> processQuestionsMode(input)
        }
    }

    private suspend fun processQuestionsMode(input: String): String {
        val lang = _state.value.language
        val lower = input.lowercase()

        // Hard isolation: Questions mode NEVER reveals personal, policy, or case info
        if (asksPersonalInQuestionsMode(lower)) {
            return reply(LocalizedCopy.personalInfoBlockedInQuestionsMode(lang))
        }

        if (input == "2" || "login" in lower || "my policy" in lower) {
            pushStep(CallStep.AUTH_MOBILE_ENTRY)
            return reply(LocalizedCopy.enterMobilePrompt(lang))
        }

        // Insurance term everyday examples
        if ("nominee" in lower || "deductible" in lower || "exclusion" in lower || "cashless" in lower) {
            return reply(LocalizedCopy.simpleTermExample(lower, lang))
        }

        // Match checklist A-K
        val matched = matchChecklistFromQuery(lower)
        if (matched != null) {
            val res = get_checklist(matched.schemeCode)
            return reply(res.message)
        }

        val fallback = when (lang) {
            AppLanguage.EN -> "Tell me the scheme name (PMJJBY, PMSBY, PMFBY crop, Livestock, Health, Ayushman PM-JAY) or an insurance word you want explained simply."
            AppLanguage.HI -> "कृपया योजना का नाम बताएं (PMJJBY, PMSBY, फसल बीमा, पशु बीमा, स्वास्थ्य, आयुष्मान) या कोई बीमा शब्द पूछें।"
            AppLanguage.TE -> "దయచేసి పథకం పేరు చెప్పండి (PMJJBY, PMSBY, పంట బీమా, పశు బీమా, ఆరోగ్య, ఆయుష్మాన్) లేదా ఏదైనా బీమా పదం అడగండి."
            AppLanguage.TA -> "திட்டத்தின் பெயரைக் கூறவும் (PMJJBY, PMSBY, பயிர், கால்நடை, ஆயுஷ்மான்) அல்லது ஒரு காப்பீட்டுச் சொல்லைக் கேளுங்கள்."
            AppLanguage.KN -> "ಯೋಜನೆಯ ಹೆಸರನ್ನು ಹೇಳಿ (PMJJBY, PMSBY, ಬೆಳೆ, ಜಾನುವಾರು, ಆಯುಷ್ಮಾನ್) ಅಥವಾ ಯಾವುದೇ ವಿಮಾ ಪದವನ್ನು ಕೇಳಿ."
            AppLanguage.MR -> "कृपया योजनेचे नाव सांगा (PMJJBY, PMSBY, पीक, पशु, आयुष्मान) किंवा एखादा विमा शब्द विचारा."
        }
        return reply(fallback)
    }

    private suspend fun processMobileEntry(input: String): String {
        val lang = _state.value.language
        val upper = input.uppercase()
        if ("LOST" in upper || "खो" in input || "పోయి" in input || "தொலை" in input || "ಕಳೆದು" in input || "हरव" in input) {
            pushStep(CallStep.LOST_PHONE_LOCATE)
            val msg = when (lang) {
                AppLanguage.EN -> "To locate your record for in-person helper verification, share your masked PAN or Name + Date of Birth + Village (for example: Rameshwar Yadav, 1972-09-20, Rampur Kalan)."
                AppLanguage.HI -> "रिकॉर्ड खोजने के लिए अपना नाम + जन्म तिथि + गाँव या पैन बताएं। इससे केवल मददगार जांच कार्य बनेगा, डेटा नहीं खुलेगा।"
                AppLanguage.TE -> "మీ రికార్డును కనుగొనడానికి మీ పేరు + పుట్టిన తేదీ + గ్రామం చెప్పండి. ఇది కేవలం సహాయకుడి ధృవీకరణ కోసమే."
                AppLanguage.TA -> "உங்கள் பதிவைக் கண்டறிய பெயர் + பிறந்த தேதி + கிராமத்தின் பெயரைப் பகிரவும். இது உதவியாளர் சரிபார்ப்புக்கு மட்டுமே."
                AppLanguage.KN -> "ನಿಮ್ಮ ದಾಖಲೆಯನ್ನು ಹುಡುಕಲು ಹೆಸರು + ಹುಟ್ಟಿದ ದಿನಾಂಕ + ಗ್ರಾಮದ ಹೆಸರನ್ನು ತಿಳಿಸಿ. ಇದು ಸಹಾಯಕರ ಪರಿಶೀಲನೆಗೆ ಮಾತ್ರ."
                AppLanguage.MR -> "तुमचा रेकॉर्ड शोधण्यासाठी नाव + जन्मतारीख + गावाचे नाव सांगा. हे फक्त मदतनीस पडताळणीसाठी आहे."
            }
            return reply(msg)
        }
        if ("NEW" in upper || "NOT REGISTERED" in upper || "नया" in input || "కొత్త" in input || "புதிய" in input || "ಹೊಸ" in input || "नवीन" in input) {
            pushStep(CallStep.UNREGISTERED_INTAKE)
            val msg = when (lang) {
                AppLanguage.EN -> "No problem, you do not need pre-registration. Share your Name, Village, Callback Number, and What happened (separated by commas)."
                AppLanguage.HI -> "कोई बात नहीं। कृपया अपना नाम, गाँव, कॉलबैक नंबर और क्या हुआ (कॉमा से अलग करके) बताएं।"
                AppLanguage.TE -> "పర్వాలేదు. దయచేసి మీ పేరు, గ్రామం, కాల్‌బ్యాక్ నంబర్ మరియు ఏమి జరిగిందో (కామాతో) చెప్పండి."
                AppLanguage.TA -> "பரவாயில்லை. உங்கள் பெயர், கிராமம், அழைப்பு எண் மற்றும் என்ன நடந்தது என்பதைக் (கமாவுடன்) கூறவும்."
                AppLanguage.KN -> "ತೊಂದರೆಯಿಲ್ಲ. ದಯವಿಟ್ಟು ನಿಮ್ಮ ಹೆಸರು, ಗ್ರಾಮ, ಕರೆ ಮಾಡುವ ಸಂಖ್ಯೆ ಮತ್ತು ಏನಾಯಿತು ಎಂಬುದನ್ನು ತಿಳಿಸಿ."
                AppLanguage.MR -> "हरकत नाही. कृपया तुमचे नाव, गाव, कॉलबॅक नंबर आणि काय घडले ते (स्वल्पविरामाने) सांगा."
            }
            return reply(msg)
        }
        if ("DEATH" in upper || "DIED" in upper || "DECEASED" in upper || "मृत्यु" in input || "మరణ" in input || "இறப்பு" in input || "ಮರಣ" in input || "मृत्यू" in input) {
            pushStep(CallStep.DECEASED_REPORT)
            val msg = when (lang) {
                AppLanguage.EN -> "I can record a death report right away so deadlines are saved. Share: Policyholder Name/Mobile, Your Name & Relationship (Nominee/Appointee/Legal Heir/Family), and Date of Death."
                AppLanguage.HI -> "मृत्यु की सूचना अभी दर्ज की जा सकती है। बताएं: पॉलिसीधारक का नाम/मोबाइल, आपका नाम व रिश्ता (नॉमिनी/परिवार), और मृत्यु की तिथि।"
                AppLanguage.TE -> "మరణ సమాచారాన్ని వెంటనే నమోదు చేస్తాను. పాలసీదారు పేరు/నంబర్, మీ పేరు & సంబంధం (నామినీ/కుటుంబం) మరియు మరణ తేదీ చెప్పండి."
                AppLanguage.TA -> "இறப்புத் தகவலை உடனே பதிவு செய்யலாம். பாலிசிதாரர் பெயர்/எண், உங்கள் பெயர் & உறவு மற்றும் இறந்த தேதியைக் கூறவும்."
                AppLanguage.KN -> "ಮರಣ ವರದಿಯನ್ನು ತಕ್ಷಣ ದಾಖಲಿಸಬಹುದು. ಪಾಲಿಸಿದಾರರ ಹೆಸರು/ಸಂಖ್ಯೆ, ನಿಮ್ಮ ಹೆಸರು ಮತ್ತು ಸಂಬಂಧ ಹಾಗೂ ಮರಣ ದಿನಾಂಕವನ್ನು ತಿಳಿಸಿ."
                AppLanguage.MR -> "मृत्यूची नोंद लगेच करता येईल. पॉलिसीधारकाचे नाव/मोबाइल, तुमचे नाव व नाते आणि मृत्यूची तारीख सांगा."
            }
            return reply(msg)
        }

        val digits = input.filter { it.isDigit() }
        if (digits.length < 10) {
            return reply(LocalizedCopy.enterMobilePrompt(lang))
        }
        val mobile = digits.takeLast(10)
        val lookup = find_by_mobile(mobile)
        if (!lookup.ok) {
            // Unregistered mobile -> offer unverified intake
            pushStep(CallStep.UNREGISTERED_INTAKE)
            val msg = when (lang) {
                AppLanguage.EN -> "Mobile ending in ${maskNumber(mobile)} is not registered yet. Share your Name, Village, Callback Number, and What happened so I can create an unverified intake and helper task."
                AppLanguage.HI -> "मोबाइल ${maskNumber(mobile)} अभी पंजीकृत नहीं है। कृपया नाम, गाँव, कॉलबैक नंबर और घटना बताएं ताकि नया केस व मददगार कार्य बन सके।"
                AppLanguage.TE -> "మొబైల్ ${maskNumber(mobile)} ఇంకా నమోదు కాలేదు. దయచేసి పేరు, గ్రామం, కాల్‌బ్యాక్ నంబర్ మరియు జరిగిన విషయం చెప్పండి."
                AppLanguage.TA -> "${maskNumber(mobile)} எண் இன்னும் பதிவு செய்யப்படவில்லை. பெயர், கிராமம், அழைப்பு எண் மற்றும் நிகழ்வைப் பகிரவும்."
                AppLanguage.KN -> "${maskNumber(mobile)} ಸಂಖ್ಯೆ ಇನ್ನೂ ನೋಂದಣಿಯಾಗಿಲ್ಲ. ಹೆಸರು, ಗ್ರಾಮ, ಸಂಖ್ಯೆ ಮತ್ತು ನಡೆದ ಘಟನೆಯನ್ನು ತಿಳಿಸಿ."
                AppLanguage.MR -> "${maskNumber(mobile)} क्रमांक अद्याप नोंदणीकृत नाही. कृपया नाव, गाव, कॉलबॅक नंबर आणि घटना सांगा."
            }
            return reply(msg)
        }

        val otpResult = send_otp(mobile)
        if (!otpResult.ok) {
            return reply(otpResult.message)
        }
        pushStep(CallStep.AUTH_OTP_ENTRY)
        return reply(otpResult.message)
    }

    private suspend fun processOtpEntry(input: String): String {
        val digits = input.filter { it.isDigit() }
        val res = verify_otp(digits)
        if (!res.ok) {
            if (_state.value.step == CallStep.SUMMARY_ENDED || "locked" in res.message.lowercase() || "लॉक" in res.message || "లాక్" in res.message) {
                _state.value = _state.value.copy(step = CallStep.MAIN_MENU)
            }
            return reply(res.message)
        }
        pushStep(CallStep.AUTH_SECURITY_QUESTION)
        return reply(res.message)
    }

    private suspend fun processSecurityAnswer(input: String): String {
        val res = verify_security_answer(input)
        if (!res.ok) return reply(res.message)
        return reply(res.message)
    }

    private suspend fun processLostPhoneLocate(input: String): String {
        val res = request_inperson_verification(input)
        _state.value = _state.value.copy(step = CallStep.MAIN_MENU)
        return reply(res.message)
    }

    private suspend fun processUnregisteredIntake(input: String): String {
        val parts = input.split(",").map { it.trim() }.filter { it.isNotBlank() }
        val name = parts.getOrNull(0) ?: "Unregistered Caller"
        val village = parts.getOrNull(1) ?: "Unknown Village"
        val callback = parts.getOrNull(2) ?: _state.value.callerDisplayNumber
        val what = parts.getOrNull(3) ?: input

        val famId = "fam_unverified_${System.currentTimeMillis().toString().takeLast(5)}"
        val fam = FamilyRecord(
            id = famId,
            userId = repository.currentUserId,
            headName = name,
            village = village,
            language = _state.value.language.code,
            registeredMobile = callback,
            dob = "",
            consentRecorded = true
        )
        repository.upsertFamily(fam)

        val caseRes = create_case(
            familyId = famId,
            policyId = "",
            schemeCode = "K",
            claimantName = name,
            claimantMobile = callback,
            eventDate = DemoSeedData.formatIsoDate(repository.simulatedNowEpochMs.value),
            eventTime = "10:00",
            eventPlace = village,
            incidentDescription = what,
            unverifiedIntake = true
        )
        create_helper_task(
            taskType = "HELPER_UNVERIFIED_INTAKE",
            title = "Unverified Caller Intake: $name ($village)",
            description = "Callback: $callback. Incident: $what",
            familyId = famId,
            caseId = caseRes.data["caseId"]?.toString() ?: "",
            urgent = true
        )
        _state.value = _state.value.copy(step = CallStep.MAIN_MENU)
        return reply(caseRes.message)
    }

    private suspend fun processDeceasedReport(input: String): String {
        val lang = _state.value.language
        val parts = input.split(",").map { it.trim() }
        val targetHint = parts.getOrNull(0) ?: input
        val reporterDesc = parts.getOrNull(1) ?: "Family Member"
        val deathDate = parts.getOrNull(2) ?: DemoSeedData.formatIsoDate(repository.simulatedNowEpochMs.value)

        val matchedFamily = repository.families.value.firstOrNull {
            it.headName.equals(targetHint, ignoreCase = true) ||
                it.registeredMobile == targetHint.filter { ch -> ch.isDigit() }.takeLast(10)
        }
        val famId = matchedFamily?.id ?: "fam_deceased_${System.currentTimeMillis().toString().takeLast(4)}"
        if (matchedFamily != null) {
            repository.upsertFamily(matchedFamily.copy(deceasedFlag = true))
        }

        val caseRes = create_case(
            familyId = famId,
            policyId = "",
            schemeCode = "A",
            claimantName = reporterDesc,
            claimantMobile = _state.value.callerDisplayNumber,
            eventDate = deathDate,
            eventTime = "12:00",
            eventPlace = matchedFamily?.village ?: "Recorded from family report",
            incidentDescription = "Death reported by $reporterDesc for $targetHint on $deathDate",
            unverifiedIntake = true
        )
        create_helper_task(
            taskType = "HELPER_VERIFY_IDENTITY",
            title = "Verify Nominee/Heir for Deceased Policyholder ($targetHint)",
            description = "Death deadline recorded on $deathDate by $reporterDesc. Policy & case details withheld until verified nominee, appointee (if minor), or legal heir is confirmed.",
            familyId = famId,
            caseId = caseRes.data["caseId"]?.toString() ?: "",
            urgent = true
        )
        _state.value = _state.value.copy(step = CallStep.MAIN_MENU)

        val msg = when (lang) {
            AppLanguage.EN -> "Death report and deadline recorded (${caseRes.data["caseNumber"]}). For privacy, policy and case details can only be shared with the verified nominee, appointee, or legal heir. An NGO helper verification task has been created."
            AppLanguage.HI -> "मृत्यु की सूचना और समय-सीमा दर्ज हो गई (${caseRes.data["caseNumber"]})। सुरक्षा नियम के अनुसार पॉलिसी विवरण केवल सत्यापित नॉमिनी, अपॉइंटी या कानूनी उत्तराधिकारी को ही बताए जा सकते हैं। मददगार जांच कार्य बन गया है।"
            AppLanguage.TE -> "మరణ నివేదిక మరియు గడువు నమోదు చేయబడ్డాయి (${caseRes.data["caseNumber"]}). గోప్యత కోసం పాలసీ మరియు కేసు వివరాలు ధృవీకరించిన నామినీ, అపాయింటీ లేదా చట్టపరమైన వారసుడికి మాత్రమే చెప్పబడతాయి. NGO సహాయకుడికి టాస్క్ సృష్టించబడింది."
            AppLanguage.TA -> "இறப்புப் பதிவு (${caseRes.data["caseNumber"]}) சேமிக்கப்பட்டது. தனியுரிமைக்காக பாலிசி விவரங்கள் சரிபார்க்கப்பட்ட நாமினி அல்லது வாரிசுதாரரிடம் மட்டுமே பகிரப்படும்."
            AppLanguage.KN -> "ಮರಣ ವರದಿ (${caseRes.data["caseNumber"]}) ದಾಖಲಾಗಿದೆ. ಗೌಪ್ಯತೆಗಾಗಿ ವಿವರಗಳನ್ನು ಪರಿಶೀಲಿಸಿದ ನಾಮಿನಿ ಅಥವಾ ವಾರಸುದಾರರಿಗೆ ಮಾತ್ರ ನೀಡಲಾಗುವುದು."
            AppLanguage.MR -> "मृत्यूची नोंद (${caseRes.data["caseNumber"]}) केली आहे. गोपनीयतेसाठी पॉलिसी तपशील फक्त पडताळलेल्या नॉमिनी किंवा कायदेशीर वारसालाच दिले जातील."
        }
        return reply(msg)
    }

    private suspend fun processAuthenticatedHome(input: String): String {
        val lang = _state.value.language
        val lower = input.lowercase()
        val famId = _state.value.authenticatedFamilyId ?: return reply(LocalizedCopy.enterMobilePrompt(lang))

        val cases = repository.cases.value.filter { it.familyId == famId && CaseStatus.fromName(it.status).isActive() }
        return when {
            "new" in lower || "start" in lower || "नया" in input || "కొత్త" in input || "புதிய" in input || "ಹೊಸ" in input || "नवीन" in input -> {
                pushStep(CallStep.NEW_CLAIM_SCHEME_SELECT)
                val msg = when (lang) {
                    AppLanguage.EN -> "Choose claim type code A–K: A PMJJBY Death, B PMSBY Accident, C PMFBY Crop 72h, D PMFBY Yield, E Livestock, F Health Cashless, G Health Reimbursement, H Ayushman PM-JAY, I Private Life, J Private Accident, K Other."
                    AppLanguage.HI -> "क्लेम कोड A–K चुनें: A PMJJBY, B PMSBY, C फसल 72 घंटे, D फसल उपज, E पशु मृत्यु, F कैशलेस स्वास्थ्य, G रीइंबर्समेंट, H आयुष्मान, I निजी जीवन, J निजी दुर्घटना, K अन्य।"
                    AppLanguage.TE -> "క్లెయిమ్ కోడ్ A–K ఎంచుకోండి: A PMJJBY, B PMSBY, C పంట 72గంటలు, D పంట దిగుబడి, E పశు మరణం, F క్యాష్‌లెస్ ఆరోగ్య, G రీయింబర్స్‌మెంట్, H ఆయుష్మాన్, I ప్రైవేట్ లైఫ్, J ప్రైవేట్ యాక్సిడెంట్, K ఇతర."
                    AppLanguage.TA -> "கோரிக்கை குறியீடு A–K தேர்வு செய்க: A PMJJBY, B PMSBY, C பயிர் 72மணி, D பயிர் இழப்பு, E கால்நடை, F பணமில்லா மருத்துவம், G மருத்துவம், H ஆயுஷ்மான், I-K மற்றவை."
                    AppLanguage.KN -> "ಕ್ಲೈಮ್ ಕೋಡ್ A–K ಆಯ್ಕೆಮಾಡಿ: A PMJJBY, B PMSBY, C ಬೆಳೆ 72ಗಂಟೆ, D ಬೆಳೆ ಇಳುವರಿ, E ಜಾನುವಾರು, F ಆರೋಗ್ಯ, G ಮರುಪಾವತಿ, H ಆಯುಷ್ಮಾನ್, I-K ಇತರೆ."
                    AppLanguage.MR -> "दावा कोड A–K निवडा: A PMJJBY, B PMSBY, C पीक 72 तास, D पीक नुकसान, E पशु मृत्यू, F कॅशलेस आरोग्य, G रीइंबर्समेंट, H आयुष्मान, I-K इतर."
                }
                reply(msg)
            }
            "coverage" in lower || "policy" in lower || "renewal" in lower || "कवर" in input || "पॉलिसी" in input || "పాలసీ" in input -> {
                val policies = repository.policies.value.filter { it.familyId == famId }
                if (policies.isEmpty()) return reply("No saved policies found for this household.")
                val sb = StringBuilder()
                policies.forEachIndexed { idx, p ->
                    val res = get_policy_coverage(p.id)
                    sb.append("${idx + 1}. ${res.message}\n")
                }
                reply(sb.toString().trim())
            }
            "case" in lower || "choose" in lower || cases.size > 1 && input.toIntOrNull() != null -> {
                processChooseCase(input)
            }
            "end" in lower || "bye" in lower || "समाप्त" in input || "ముగించు" in input -> {
                end_call_summary().message
            }
            else -> {
                if (cases.size == 1) {
                    _state.value = _state.value.copy(activeCaseId = cases.first().id, step = CallStep.CASE_DETAIL_OR_ANSWERS)
                    reply(get_case_status(cases.first().id).message)
                } else if (cases.size > 1) {
                    pushStep(CallStep.CHOOSE_CASE)
                    reply(list_cases(famId).message)
                } else {
                    reply("Say 'new claim', 'check coverage', or 'end call'.")
                }
            }
        }
    }

    private suspend fun processChooseCase(input: String): String {
        val lang = _state.value.language
        val famId = _state.value.authenticatedFamilyId ?: return reply(LocalizedCopy.enterMobilePrompt(lang))
        val cases = repository.cases.value.filter { it.familyId == famId }
        val num = input.filter { it.isDigit() }.toIntOrNull()
        val chosen = when {
            num != null && num in 1..cases.size -> cases[num - 1]
            else -> cases.firstOrNull { it.caseNumber.equals(input, ignoreCase = true) }
        } ?: return reply(
            when (lang) {
                AppLanguage.EN -> "Please choose a case number from 1 to ${cases.size}."
                AppLanguage.HI -> "कृपया 1 से ${cases.size} के बीच केस नंबर चुनें।"
                AppLanguage.TE -> "దయచేసి 1 నుండి ${cases.size} వరకు కేసు నంబర్ ఎంచుకోండి."
                AppLanguage.TA -> "1 முதல் ${cases.size} வரை ஒரு வழக்கு எண்ணைத் தேர்ந்தெடுக்கவும்."
                AppLanguage.KN -> "ದಯವಿಟ್ಟು 1 ರಿಂದ ${cases.size} ರೊಳಗಿನ ಪ್ರಕರಣ ಸಂಖ್ಯೆಯನ್ನು ಆಯ್ಕೆಮಾಡಿ."
                AppLanguage.MR -> "कृपया 1 ते ${cases.size} मधून केस क्रमांक निवडा."
            }
        )

        _state.value = _state.value.copy(activeCaseId = chosen.id, step = CallStep.CASE_DETAIL_OR_ANSWERS)
        val statusRes = get_case_status(chosen.id)
        val suffix = when (lang) {
            AppLanguage.EN -> "\nYou can reply to save an answer, check documents, or say 'end call'."
            AppLanguage.HI -> "\nआप अपना जवाब लिख सकते हैं, कागज़ात देख सकते हैं, या कॉल समाप्त करने के लिए 'end call' बोलें।"
            AppLanguage.TE -> "\nమీరు సమాధానం సేవ్ చేయవచ్చు, పత్రాలు చూడవచ్చు లేదా కాల్ ముగించవచ్చు."
            AppLanguage.TA -> "\nநீங்கள் பதிலைச் சேமிக்கலாம், ஆவணங்களைப் பார்க்கலாம் அல்லது அழைப்பை முடிக்கலாம்."
            AppLanguage.KN -> "\nನೀವು ಉತ್ತರವನ್ನು ಉಳಿಸಬಹುದು, ದಾಖಲೆಗಳನ್ನು ಪರಿಶೀಲಿಸಬಹುದು ಅಥವಾ ಕರೆ ನಿಲ್ಲಿಸಬಹುದು."
            AppLanguage.MR -> "\nतुम्ही उत्तर जतन करू शकता, कागदपत्रे तपासू शकता किंवा कॉल बंद करू शकता."
        }
        return reply(statusRes.message + suffix)
    }

    private suspend fun processNewClaimScheme(input: String): String {
        val lang = _state.value.language
        val code = input.trim().uppercase().take(1)
        val checklist = repository.checklists.value.firstOrNull { it.schemeCode.equals(code, ignoreCase = true) }
            ?: matchChecklistFromQuery(input.lowercase())
            ?: return reply(
                when (lang) {
                    AppLanguage.EN -> "Please enter a scheme code from A to K."
                    AppLanguage.HI -> "कृपया A से K तक कोई योजना कोड चुनें।"
                    AppLanguage.TE -> "దయచేసి A నుండి K వరకు పథకం కోడ్ చెప్పండి."
                    AppLanguage.TA -> "A முதல் K வரையிலான திட்டக் குறியீட்டை உள்ளிடவும்."
                    AppLanguage.KN -> "ದಯವಿಟ್ಟು A ಯಿಂದ K ವರೆಗಿನ ಯೋಜನೆ ಕೋಡ್ ನಮೂದಿಸಿ."
                    AppLanguage.MR -> "कृपया A ते K मधील योजना कोड सांगा."
                }
            )

        _state.value = _state.value.copy(
            pendingNewSchemeCode = checklist.schemeCode,
            pendingConsentAction = "CREATE_CASE",
            step = CallStep.CONSENT_CHECK
        )
        return reply(LocalizedCopy.consentPrompt(lang))
    }

    private suspend fun processConsentCheck(input: String): String {
        val lang = _state.value.language
        val lower = input.lowercase()
        val granted = input == "1" || "yes" in lower || "हाँ" in input || "हां" in input || "అవును" in input || "ஆம்" in input || "ಹೌದು" in input || "होय" in input
        if (!granted) {
            _state.value = _state.value.copy(step = CallStep.AUTHENTICATED_HOME)
            val decline = when (lang) {
                AppLanguage.EN -> "Understood — nothing was stored without your consent. How else may I help?"
                AppLanguage.HI -> "समझ गया — आपकी सहमति के बिना कुछ भी सहेजा नहीं गया। बताइए और क्या मदद करूँ?"
                AppLanguage.TE -> "సరే — మీ అనుమతి లేకుండా ఏమీ సేవ్ చేయలేదు. ఇంకా ఏ సహాయం కావాలి?"
                AppLanguage.TA -> "புரிந்தது — உங்கள் சம்மதம் இல்லாமல் எதுவும் சேமிக்கப்படவில்லை. வேறு என்ன உதவி தேவை?"
                AppLanguage.KN -> "ಅರ್ಥವಾಯಿತು — ನಿಮ್ಮ ಒಪ್ಪಿಗೆಯಿಲ್ಲದೆ ಏನನ್ನೂ ಉಳಿಸಲಾಗಿಲ್ಲ. ಇನ್ನೇನು ಸಹಾಯ ಮಾಡಲಿ?"
                AppLanguage.MR -> "समजले — तुमच्या संमतीशिवाय काहीही जतन केले नाही. आणखी काय मदत करू?"
            }
            return reply(decline)
        }
        val famId = _state.value.authenticatedFamilyId ?: "unregistered"
        val fam = repository.families.value.firstOrNull { it.id == famId }
        val code = _state.value.pendingNewSchemeCode ?: "K"
        val matchingPolicy = repository.policies.value.firstOrNull { it.familyId == famId && it.schemeCode == code }

        val nowIso = DemoSeedData.formatIsoDate(repository.simulatedNowEpochMs.value)
        val res = create_case(
            familyId = famId,
            policyId = matchingPolicy?.id ?: "",
            schemeCode = code,
            claimantName = fam?.headName ?: "Caller",
            claimantMobile = fam?.registeredMobile ?: _state.value.registeredMobileEntered,
            eventDate = nowIso,
            eventTime = "09:00",
            eventPlace = fam?.village ?: "",
            incidentDescription = "Started via voice helpline (${code})",
            unverifiedIntake = false
        )
        val newCaseId = res.data["caseId"]?.toString()
        if (newCaseId != null) {
            record_consent(newCaseId, "STORE", true)
            _state.value = _state.value.copy(activeCaseId = newCaseId, step = CallStep.CASE_DETAIL_OR_ANSWERS)
        }
        return reply(res.message)
    }

    private suspend fun processCaseDetailOrAnswers(input: String): String {
        val lang = _state.value.language
        val caseId = _state.value.activeCaseId ?: return reply(
            when (lang) {
                AppLanguage.EN -> "No active case selected."
                AppLanguage.HI -> "कोई सक्रिय केस चुना नहीं गया है।"
                AppLanguage.TE -> "ఏ కేసు ఎంచుకోబడలేదు."
                AppLanguage.TA -> "செயலில் உள்ள வழக்கு எதுவும் தேர்ந்தெடுக்கப்படவில்லை."
                AppLanguage.KN -> "ಯಾವುದೇ ಪ್ರಕರಣ ಆಯ್ಕೆಯಾಗಿಲ್ಲ."
                AppLanguage.MR -> "कोणतीही सक्रिय केस निवडलेली नाही."
            }
        )
        val lower = input.lowercase()
        if ("end" in lower || "summary" in lower || "bye" in lower || "समाप्त" in input || "ముగించు" in input) {
            return end_call_summary().message
        }
        if ("checklist" in lower || "document" in lower || "papers" in lower || "कागज़" in input || "పత్రాలు" in input) {
            val claimCase = repository.cases.value.firstOrNull { it.id == caseId }
            val chk = get_checklist(claimCase?.schemeCode ?: "K")
            return reply(chk.message)
        }
        val res = update_case_answers(caseId, mapOf("Caller Note ${System.currentTimeMillis() % 1000}" to input))
        return reply(res.message)
    }

    // ==================== 18 SERVER FUNCTIONS (Section 11) ====================

    suspend fun set_language(langCode: String): ToolResult {
        val lang = AppLanguage.fromCode(langCode)
        _state.value = _state.value.copy(language = lang)
        audit("set_language", "Caller", lang.code, "Set call language to ${lang.displayName}")
        return ToolResult(true, LocalizedCopy.mainMenuPrompt(lang), mapOf("language" to lang.code))
    }

    suspend fun find_by_mobile(mobile: String): ToolResult {
        val clean = mobile.filter { it.isDigit() }.takeLast(10)
        // Check registered mobile OR nominee mobile
        val fam = repository.families.value.firstOrNull {
            it.registeredMobile.takeLast(10) == clean || it.nomineeMobile.takeLast(10) == clean
        }
        if (fam == null) {
            audit("find_by_mobile", "Caller", maskNumber(clean), "Mobile not found")
            return ToolResult(false, "No registered family found for ${maskNumber(clean)}.")
        }
        val isNomineeCalling = fam.nomineeMobile.takeLast(10) == clean && fam.registeredMobile.takeLast(10) != clean
        _state.value = _state.value.copy(
            foundFamilyId = fam.id,
            registeredMobileEntered = clean,
            isNomineeOrAppointeeOrHeirVerified = isNomineeCalling
        )
        audit("find_by_mobile", "Caller", fam.id, "Located family record via ${maskNumber(clean)}")
        return ToolResult(true, "Located family record", mapOf("familyId" to fam.id, "isNomineeCalling" to isNomineeCalling))
    }

    suspend fun send_otp(registeredMobile: String): ToolResult {
        val lang = _state.value.language
        val clean = registeredMobile.filter { it.isDigit() }.takeLast(10)
        val fam = repository.families.value.firstOrNull {
            it.id == _state.value.foundFamilyId || it.registeredMobile.takeLast(10) == clean || it.nomineeMobile.takeLast(10) == clean
        } ?: return ToolResult(false, "Registered mobile required before sending OTP.")

        val nowMs = repository.simulatedNowEpochMs.value
        if (fam.lockedUntilEpochMs > nowMs) {
            return ToolResult(false, LocalizedCopy.accountLockedMessage(lang))
        }

        // CRITICAL RULE: Even if calling from another phone, OTP goes ONLY to the registered number!
        val targetMobile = if (fam.nomineeMobile.takeLast(10) == clean && fam.deceasedFlag) fam.nomineeMobile else fam.registeredMobile
        val otp = otpGenerator()
        val expiresMs = nowMs + 5 * 60_000L

        _state.value = _state.value.copy(
            pendingOtpCode = otp,
            pendingOtpExpiresAtMs = expiresMs,
            registeredMobileEntered = targetMobile
        )

        repository.addSmsMessage(
            DemoSmsMessage(
                recipientMobile = targetMobile,
                category = "OTP",
                title = "Bima Saathi OTP (Valid 5 min)",
                body = "Your Bima Saathi verification code is $otp. Valid for 5 minutes. Never speak this aloud or share bank PINs.",
                otpCode = otp,
                expiresAtEpochMs = expiresMs,
                simulatedDateLabel = DemoSeedData.formatIsoDate(nowMs)
            )
        )
        audit("send_otp", "Server", fam.id, "Sent 6-digit OTP to registered mobile ${maskNumber(targetMobile)}")
        return ToolResult(
            ok = true,
            message = LocalizedCopy.otpSentPrompt(lang, maskNumber(targetMobile)),
            data = mapOf("targetMobile" to targetMobile, "expiresAtEpochMs" to expiresMs)
        )
    }

    suspend fun verify_otp(enteredOtp: String): ToolResult {
        val lang = _state.value.language
        val cur = _state.value
        val famId = cur.foundFamilyId ?: return ToolResult(false, "Find family record first.")
        val fam = repository.families.value.firstOrNull { it.id == famId }
            ?: return ToolResult(false, "Family not found.")

        val nowMs = repository.simulatedNowEpochMs.value
        if (fam.lockedUntilEpochMs > nowMs) {
            return ToolResult(false, LocalizedCopy.accountLockedMessage(lang))
        }

        val valid = enteredOtp == cur.pendingOtpCode && cur.pendingOtpCode.isNotBlank() && nowMs <= cur.pendingOtpExpiresAtMs
        if (!valid) {
            val newFailCount = fam.failedOtpAttempts + 1L
            if (newFailCount >= 3L) {
                val lockedUntil = nowMs + 30 * 60_000L
                repository.upsertFamily(fam.copy(failedOtpAttempts = newFailCount, lockedUntilEpochMs = lockedUntil))
                create_helper_task(
                    taskType = "HELPER_AUTH_LOCKOUT",
                    title = "Account Locked (3 Wrong OTPs): ${fam.headName}",
                    description = "Mobile ${maskNumber(fam.registeredMobile)} locked for 30 minutes after 3 failed OTP attempts.",
                    familyId = fam.id,
                    caseId = "",
                    urgent = true
                )
                audit("verify_otp_lockout", "Server", fam.id, "Locked account for 30 min after 3 failed OTP attempts")
                return ToolResult(false, LocalizedCopy.accountLockedMessage(lang), mapOf("locked" to true))
            } else {
                repository.upsertFamily(fam.copy(failedOtpAttempts = newFailCount))
                val left = (3 - newFailCount).toInt()
                audit("verify_otp_failed", "Caller", fam.id, "Wrong OTP attempt $newFailCount/3")
                return ToolResult(false, LocalizedCopy.wrongOtpMessage(lang, left), mapOf("attemptsLeft" to left))
            }
        }

        repository.upsertFamily(fam.copy(failedOtpAttempts = 0L, lockedUntilEpochMs = 0L))
        val askVillage = true
        _state.value = cur.copy(securityQuestionType = if (askVillage) "VILLAGE" else "DOB")
        audit("verify_otp", "Server", fam.id, "OTP verified")
        return ToolResult(true, LocalizedCopy.securityQuestionPrompt(lang, askVillage))
    }

    suspend fun verify_security_answer(answer: String): ToolResult {
        val lang = _state.value.language
        val cur = _state.value
        val famId = cur.foundFamilyId ?: return ToolResult(false, "No pending authentication.")
        val fam = repository.families.value.firstOrNull { it.id == famId }
            ?: return ToolResult(false, "Family not found.")

        val nowMs = repository.simulatedNowEpochMs.value
        if (fam.lockedUntilEpochMs > nowMs) {
            return ToolResult(false, LocalizedCopy.accountLockedMessage(lang))
        }

        val norm = answer.trim().lowercase()
        val matched = norm == fam.village.trim().lowercase() || norm == fam.dob.trim().lowercase()
        if (!matched) {
            val fails = fam.failedOtpAttempts + 1L
            if (fails >= 3L) {
                repository.upsertFamily(fam.copy(failedOtpAttempts = fails, lockedUntilEpochMs = nowMs + 30 * 60_000L))
                create_helper_task(
                    taskType = "HELPER_AUTH_LOCKOUT",
                    title = "Security Answer Lockout: ${fam.headName}",
                    description = "Locked 30 minutes after 3 failed security answers.",
                    familyId = fam.id,
                    caseId = "",
                    urgent = true
                )
                return ToolResult(false, LocalizedCopy.accountLockedMessage(lang), mapOf("locked" to true))
            }
            repository.upsertFamily(fam.copy(failedOtpAttempts = fails))
            return ToolResult(false, "Security answer did not match. Try your village name or birth date (YYYY-MM-DD).")
        }

        // Deceased policyholder guard: ONLY verified nominee, appointee (if minor), or legal heir can access details!
        if (fam.deceasedFlag && !cur.isNomineeOrAppointeeOrHeirVerified) {
            create_helper_task(
                taskType = "HELPER_VERIFY_IDENTITY",
                title = "Deceased Policyholder Access Request: ${fam.headName}",
                description = "Caller attempted to view deceased policyholder details without nominee mobile verification. Helper must verify nominee/appointee/legal heir in person.",
                familyId = fam.id,
                caseId = "",
                urgent = true
            )
            audit("deceased_access_denied", "Server", fam.id, "Blocked non-nominee access to deceased policyholder details")
            return ToolResult(
                false,
                "Policyholder is marked deceased. Details can only be shared with the verified nominee (${fam.nomineeName}), appointee, or legal heir. Created an NGO helper verification task."
            )
        }

        _state.value = cur.copy(
            authenticatedFamilyId = fam.id,
            step = CallStep.AUTHENTICATED_HOME
        )
        audit("verify_security_answer", "Server", fam.id, "Caller authenticated cleanly")

        val deadlines = get_deadlines(fam.id)
        val cases = list_cases(fam.id)
        val welcome = when (lang) {
            AppLanguage.EN -> "Welcome ${fam.headName} (${fam.village}).\n${deadlines.message}\n${cases.message}\nChoose a case number, say 'new claim', or 'check coverage'."
            AppLanguage.HI -> "नमस्ते ${fam.headName} (${fam.village})।\n${deadlines.message}\n${cases.message}\nकेस नंबर चुनें, या 'नया क्लेम' या 'पॉलिसी' बोलें।"
            AppLanguage.TE -> "నమస్కారం ${fam.headName} (${fam.village}).\n${deadlines.message}\n${cases.message}\nకేసు నంబర్ ఎంచుకోండి లేదా 'కొత్త క్లెయిమ్' లేదా 'పాలసీ' అని చెప్పండి."
            AppLanguage.TA -> "வணக்கம் ${fam.headName} (${fam.village}).\n${deadlines.message}\n${cases.message}\nவழக்கு எண்ணைத் தேர்ந்தெடுக்கவும் அல்லது 'new claim' எனக் கூறவும்."
            AppLanguage.KN -> "ನಮಸ್ಕಾರ ${fam.headName} (${fam.village}).\n${deadlines.message}\n${cases.message}\nಪ್ರಕರಣದ ಸಂಖ್ಯೆಯನ್ನು ಆಯ್ಕೆಮಾಡಿ ಅಥವಾ 'new claim' ಎಂದು ಹೇಳಿ."
            AppLanguage.MR -> "नमस्कार ${fam.headName} (${fam.village}).\n${deadlines.message}\n${cases.message}\nकेस क्रमांक निवडा किंवा 'नवीन क्लेम' / 'पॉलिसी' म्हणा."
        }
        return ToolResult(true, welcome, mapOf("familyId" to fam.id))
    }

    suspend fun request_inperson_verification(identifyingHint: String, newMobile: String = ""): ToolResult {
        val hint = identifyingHint.lowercase()
        val matched = repository.families.value.firstOrNull { fam ->
            fam.headName.lowercase() in hint ||
                (fam.dob.isNotBlank() && fam.dob in hint) ||
                fam.village.lowercase() in hint ||
                (fam.panMasked.isNotBlank() && fam.panMasked.take(5).lowercase() in hint)
        }
        // IMPORTANT: NEVER unlock or return policy/case details! Only locate and create helper task.
        val res = create_helper_task(
            taskType = "HELPER_LOST_PHONE",
            title = "In-Person Verification (Lost Phone / Number Change)",
            description = "Caller provided locating hint: '$identifyingHint'. Matched record: ${matched?.id ?: "Unmatched"}. Helper must verify in person before updating mobile number $newMobile.",
            familyId = matched?.id ?: "",
            caseId = "",
            urgent = true,
            newMobileRequested = newMobile
        )
        audit("request_inperson_verification", "Server", matched?.id ?: "unknown", "Located record without exposing details; created helper verification task")
        val msg = when (_state.value.language) {
            AppLanguage.EN -> "I located the record reference for our NGO helper, but for your safety I cannot share any policy or case details on an unverified phone. I have created an in-person verification task for Meera Reddy to update your mobile number."
            AppLanguage.HI -> "मैंने रिकॉर्ड खोजकर मददगार को भेज दिया है, लेकिन सुरक्षा के लिए इस फ़ोन पर कोई विवरण नहीं बताया जा सकता। मीरा रेड्डी के लिए प्रत्यक्ष सत्यापन कार्य बना दिया गया है।"
            AppLanguage.TE -> "నేను రికార్డును గుర్తించి NGO సహాయకుడికి పంపాను, కానీ భద్రత కోసం ఈ ఫోన్‌లో వివరాలు చెప్పలేను. మీ నంబర్ అప్‌డేట్ చేయడానికి మీరా రెడ్డికి వ్యక్తిగత ధృవీకరణ టాస్క్ సృష్టించబడింది."
            AppLanguage.TA -> "உதவியாளருக்காகப் பதிவைக் கண்டறிந்தேன், ஆனால் பாதுகாப்பிற்காக சரிபார்க்கப்படாத தொலைபேசியில் விவரங்களைப் பகிர முடியாது. மீரா ரெட்டிக்கு நேரில் சரிபார்க்கும் பணி உருவாக்கப்பட்டுள்ளது."
            AppLanguage.KN -> "ಸಹಾಯಕರಿಗಾಗಿ ದಾಖಲೆಯನ್ನು ಗುರುತಿಸಿದ್ದೇನೆ, ಆದರೆ ಸುರಕ್ಷತೆಗಾಗಿ ಪರಿಶೀಲಿಸದ ಫೋನ್‌ನಲ್ಲಿ ವಿವರಗಳನ್ನು ಹಂಚಿಕೊಳ್ಳಲಾಗುವುದಿಲ್ಲ. ಮೀರಾ ರೆಡ್ಡಿ ಅವರಿಗೆ ನೇರ ಪರಿಶೀಲನೆ ಕಾರ್ಯವನ್ನು ರಚಿಸಲಾಗಿದೆ."
            AppLanguage.MR -> "मदतनीसासाठी रेकॉर्ड सापडला आहे, परंतु सुरक्षेसाठी पडताळणी नसलेल्या फोनवर तपशील देता येणार नाहीत. मीरा रेड्डी यांच्यासाठी प्रत्यक्ष पडताळणी कार्य तयार केले आहे."
        }
        return ToolResult(res.ok, msg, mapOf("located" to (matched != null)))
    }

    suspend fun list_cases(familyId: String): ToolResult {
        val lang = _state.value.language
        if (!isAuthorizedForFamily(familyId)) {
            return ToolResult(false, LocalizedCopy.personalInfoBlockedInQuestionsMode(lang))
        }
        val list = repository.cases.value.filter { it.familyId == familyId }
        if (list.isEmpty()) {
            val emptyMsg = when (lang) {
                AppLanguage.EN -> "No open or past cases found."
                AppLanguage.HI -> "कोई खुला या पुराना केस नहीं मिला।"
                AppLanguage.TE -> "ఓపెన్ లేదా పాత కేసులు ఏవీ లేవు."
                AppLanguage.TA -> "திறந்த அல்லது பழைய வழக்குகள் எதுவும் இல்லை."
                AppLanguage.KN -> "ಯಾವುದೇ ಪ್ರಕರಣಗಳು ಕಂಡುಬಂದಿಲ್ಲ."
                AppLanguage.MR -> "कोणत्याही सक्रिय किंवा जुन्या केस सापडल्या नाहीत."
            }
            return ToolResult(true, emptyMsg, mapOf("count" to 0))
        }
        val lines = list.mapIndexed { i, c ->
            "${i + 1}. ${c.caseNumber} — ${c.claimType} [${c.status}] (${c.deadlineLabel})"
        }
        audit("list_cases", "Server", familyId, "Listed ${list.size} cases")
        val header = when (lang) {
            AppLanguage.EN -> "Your cases:"
            AppLanguage.HI -> "आपके केस:"
            AppLanguage.TE -> "మీ కేసులు:"
            AppLanguage.TA -> "உங்கள் வழக்குகள்:"
            AppLanguage.KN -> "ನಿಮ್ಮ ಪ್ರಕರಣಗಳು:"
            AppLanguage.MR -> "तुमच्या केस:"
        }
        return ToolResult(true, "$header\n" + lines.joinToString("\n"), mapOf("count" to list.size))
    }

    suspend fun list_policies(familyId: String): ToolResult {
        if (!isAuthorizedForFamily(familyId)) {
            return ToolResult(false, LocalizedCopy.personalInfoBlockedInQuestionsMode(_state.value.language))
        }
        val list = repository.policies.value.filter { it.familyId == familyId }
        val lines = list.mapIndexed { i, p ->
            "${i + 1}. ${p.schemeName} (${p.policyNumber}) • Expires ${p.endDate}"
        }
        audit("list_policies", "Server", familyId, "Listed ${list.size} policies")
        return ToolResult(true, if (lines.isEmpty()) "No saved policies." else lines.joinToString("\n"))
    }

    suspend fun get_policy_coverage(policyId: String): ToolResult {
        val policy = repository.policies.value.firstOrNull { it.id == policyId }
            ?: return ToolResult(false, "Policy not found.")
        if (!isAuthorizedForFamily(policy.familyId)) {
            return ToolResult(false, LocalizedCopy.personalInfoBlockedInQuestionsMode(_state.value.language))
        }
        val exclusionsText = if (policy.exclusions.isEmpty()) "None listed on saved record"
        else policy.exclusions.joinToString("; ")
        val msg = "${policy.schemeName} (${policy.policyNumber}, ${policy.insurer}): Cover ${policy.sumInsured}, " +
            "Valid ${policy.startDate} to ${policy.endDate}. ${policy.coverageDetails} " +
            "Exclusions (situations not covered): $exclusionsText."
        audit("get_policy_coverage", "Server", policy.id, "Read saved policy coverage")
        return ToolResult(true, msg)
    }

    suspend fun create_case(
        familyId: String,
        policyId: String,
        schemeCode: String,
        claimantName: String,
        claimantMobile: String,
        eventDate: String,
        eventTime: String,
        eventPlace: String,
        incidentDescription: String,
        unverifiedIntake: Boolean
    ): ToolResult {
        val checklist = repository.checklists.value.firstOrNull { it.schemeCode.equals(schemeCode, ignoreCase = true) }
            ?: repository.checklists.value.first { it.schemeCode == "K" }

        val eventEpochMs = parseEventEpochMs(eventDate, eventTime)
        val nowMs = repository.simulatedNowEpochMs.value

        // Duplicate detection: same family/claimant, same schemeCode, same eventDate
        val duplicate = repository.cases.value.firstOrNull {
            it.familyId == familyId &&
                it.schemeCode.equals(schemeCode, ignoreCase = true) &&
                it.eventDate == eventDate &&
                CaseStatus.fromName(it.status).isActive()
        }
        val dupWarning = if (duplicate != null) {
            "Likely duplicate of ${duplicate.caseNumber} for same person, scheme ${schemeCode}, and event date $eventDate."
        } else ""

        // Calculate deadline accurately (especially 72h for PMFBY C)
        val deadlineEpochMs: Long
        val deadlineLabel: String
        when {
            schemeCode.equals("C", ignoreCase = true) -> {
                deadlineEpochMs = eventEpochMs + 72L * 3_600_000L
                val hoursRemaining = (deadlineEpochMs - nowMs) / 3_600_000L
                deadlineLabel = if (hoursRemaining < 0) {
                    "WARNING: 72-hour PMFBY limit passed (${-hoursRemaining}h ago) — still recorded; contact 14447 & helper immediately"
                } else {
                    "URGENT: 72-hour PMFBY limit ($hoursRemaining hours left)"
                }
            }
            schemeCode.equals("E", ignoreCase = true) -> {
                val policyHours = repository.policies.value.firstOrNull { it.id == policyId }?.intimationHours ?: 0L
                if (policyHours > 0L) {
                    deadlineEpochMs = eventEpochMs + policyHours * 3_600_000L
                    deadlineLabel = "URGENT: Policy limit ${policyHours}h; do not move animal body before vet & insurer say so"
                } else {
                    deadlineEpochMs = nowMs + 12L * 3_600_000L
                    deadlineLabel = "URGENT: Inform insurer immediately (time limit depends on policy/state; do not move body before vet & insurer say so)"
                }
            }
            schemeCode.equals("H", ignoreCase = true) -> {
                return ToolResult(
                    true,
                    "Ayushman Bharat PM-JAY is cashless at empanelled hospitals via the Ayushman desk and helpline 14555. No reimbursement claim is created."
                )
            }
            else -> {
                deadlineEpochMs = if (checklist.deadlineHours > 0L) eventEpochMs + checklist.deadlineHours * 3_600_000L else 0L
                deadlineLabel = checklist.deadlineRule
            }
        }

        val nextNum = repository.cases.value.size + 1
        val caseNumber = "BS-2026-%04d".format(Locale.US, nextNum)
        val caseId = "case_${caseNumber.lowercase().replace("-", "_")}"

        val docMap = buildMap {
            checklist.mandatoryDocs.forEach { put(it, "MISSING") }
            checklist.conditionalDocs.forEach { put(it, "MISSING") }
        }

        val initialStatus = when {
            unverifiedIntake -> CaseStatus.IDENTITY_PENDING.name
            schemeCode == "E" -> CaseStatus.VERIFIER_PENDING.name
            else -> CaseStatus.DOCUMENTS_PENDING.name
        }

        val newCase = ClaimCase(
            id = caseId,
            userId = repository.currentUserId,
            caseNumber = caseNumber,
            familyId = familyId,
            policyId = policyId,
            claimantName = claimantName,
            claimantMobile = claimantMobile,
            schemeCode = checklist.schemeCode,
            claimType = "${checklist.schemeName}: ${checklist.claimType}",
            status = initialStatus,
            eventDate = eventDate,
            eventTime = eventTime,
            eventEpochMs = eventEpochMs,
            eventPlace = eventPlace,
            incidentDescription = incidentDescription,
            answers = emptyMap(),
            documentStatuses = docMap,
            deadlineEpochMs = deadlineEpochMs,
            deadlineLabel = deadlineLabel,
            assignedHelper = "Meera Reddy",
            assignedVerifier = if (schemeCode == "E") "Dr. Kavita Sharma (Vet)" else checklist.verifierRole,
            submissionChannel = checklist.submissionChannel,
            helperApproved = false,
            consentToStore = !unverifiedIntake,
            unverifiedIntakeFlag = unverifiedIntake,
            duplicateWarning = dupWarning,
            transcript = _state.value.transcript.takeLast(50),
            history = listOf("Created $caseNumber ($initialStatus)"),
            language = _state.value.language.code
        )
        repository.upsertCase(newCase)

        // Auto-create Vet task for Livestock (E) or Helper task for Generic (K)
        if (schemeCode.equals("E", ignoreCase = true)) {
            create_verifier_task(
                caseId = caseId,
                familyId = familyId,
                verifierRole = "VERIFIER_VET_VISIT",
                assignedTo = "Dr. Kavita Sharma",
                title = "Urgent Vet Visit: $caseNumber ($claimantName)",
                description = "Inspect animal body before disposal. $incidentDescription"
            )
        } else if (schemeCode.equals("K", ignoreCase = true)) {
            create_helper_task(
                taskType = "HELPER_ADD_CHECKLIST",
                title = "Add Scheme Checklist for $caseNumber",
                description = "Scheme K generic intake; helper must confirm official documents and deadline.",
                familyId = familyId,
                caseId = caseId,
                urgent = true
            )
        }

        audit("create_case", "Server", caseId, "Created $caseNumber (${checklist.schemeCode})")
        val dupNote = if (dupWarning.isNotBlank()) "\nWARNING: $dupWarning" else ""
        val confNote = if (checklist.verificationStatus == VerificationStatus.NEEDS_CONFIRMATION.name) {
            "\nNote: Checklist is marked NEEDS_CONFIRMATION — please confirm with the helper."
        } else ""
        val msg = "Created case $caseNumber for ${checklist.schemeName}.\nDeadline: $deadlineLabel$dupNote$confNote"
        return ToolResult(true, msg, mapOf("caseId" to caseId, "caseNumber" to caseNumber, "duplicateWarning" to dupWarning))
    }

    suspend fun update_case_answers(caseId: String, newAnswers: Map<String, String>): ToolResult {
        val lang = _state.value.language
        val existing = repository.cases.value.firstOrNull { it.id == caseId }
            ?: return ToolResult(false, "Case not found.")
        if (CaseStatus.fromName(existing.status).isTerminal()) {
            return ToolResult(false, "Closed/terminal case cannot be edited.")
        }
        val mergedAnswers = existing.answers + newAnswers
        val updated = existing.copy(
            answers = mergedAnswers,
            transcript = _state.value.transcript.takeLast(80),
            history = existing.history + "Saved answer(s): ${newAnswers.keys.joinToString(", ")}"
        )
        repository.upsertCase(updated)
        audit("update_case_answers", "Server", caseId, "Saved answers immediately: ${newAnswers.keys.joinToString()}")
        val savedMsg = when (lang) {
            AppLanguage.EN -> "Saved your reply to ${existing.caseNumber}. What else would you like to add, or say 'end call' for your summary?"
            AppLanguage.HI -> "${existing.caseNumber} में आपका जवाब सहेज लिया गया है। और कुछ जोड़ना चाहेंगे, या सारांश के लिए कॉल समाप्त करें?"
            AppLanguage.TE -> "${existing.caseNumber} లో మీ సమాధానం సేవ్ చేయబడింది. ఇంకేమైనా జోడించాలా లేదా సారాంశం కోసం కాల్ ముగించాలా?"
            AppLanguage.TA -> "${existing.caseNumber} இல் உங்கள் பதில் சேமிக்கப்பட்டது. வேறு ஏதேனும் சேர்க்க வேண்டுமா?"
            AppLanguage.KN -> "${existing.caseNumber} ನಲ್ಲಿ ನಿಮ್ಮ ಉತ್ತರ ಉಳಿಸಲಾಗಿದೆ. ಬೇರೆ ಏನಾದರೂ ಸೇರಿಸಬೇಕೇ?"
            AppLanguage.MR -> "${existing.caseNumber} मध्ये तुमचे उत्तर जतन केले आहे. आणखी काही जोडायचे का?"
        }
        return ToolResult(true, savedMsg)
    }

    suspend fun get_checklist(schemeCode: String): ToolResult {
        val chk = repository.checklists.value.firstOrNull { it.schemeCode.equals(schemeCode, ignoreCase = true) }
            ?: return ToolResult(false, "Checklist not found; I need to confirm this with our helper.")
        val lang = _state.value.language
        val guidance = when (lang) {
            AppLanguage.EN -> chk.guidanceEn
            AppLanguage.HI -> chk.guidanceHi
            AppLanguage.TE -> chk.guidanceTe
            AppLanguage.TA, AppLanguage.KN, AppLanguage.MR -> chk.guidanceEn
        }
        val statusBadge = if (chk.verificationStatus == VerificationStatus.NEEDS_CONFIRMATION.name) {
            when (lang) {
                AppLanguage.EN -> " [NEEDS_CONFIRMATION — please confirm with the helper]"
                AppLanguage.HI -> " [NEEDS_CONFIRMATION — कृपया NGO मददगार से पुष्टि करें]"
                AppLanguage.TE -> " [NEEDS_CONFIRMATION — దయచేసి NGO సహాయకుడితో నిర్ధారించండి]"
                AppLanguage.TA -> " [NEEDS_CONFIRMATION — உதவியாளரிடம் உறுதிப்படுத்தவும்]"
                AppLanguage.KN -> " [NEEDS_CONFIRMATION — ದಯವಿಟ್ಟು ಸಹಾಯಕರೊಂದಿಗೆ ದೃಢೀಕರಿಸಿ]"
                AppLanguage.MR -> " [NEEDS_CONFIRMATION — कृपया मदतनीसाशी खात्री करा]"
            }
        } else {
            when (lang) {
                AppLanguage.EN -> " [VERIFIED]"
                AppLanguage.HI -> " [सत्यापित]"
                AppLanguage.TE -> " [ధృవీకరించబడింది]"
                AppLanguage.TA -> " [சரிபார்க்கப்பட்டது]"
                AppLanguage.KN -> " [ಪರಿಶೀಲಿಸಲಾಗಿದೆ]"
                AppLanguage.MR -> " [पडताळलेले]"
            }
        }

        val (qLbl, mandLbl, condLbl, deadLbl, subLbl) = when (lang) {
            AppLanguage.EN -> listOf("Questions", "Mandatory docs", "Conditional docs", "Deadline", "Submit via")
            AppLanguage.HI -> listOf("मुख्य सवाल", "ज़रूरी कागज़ात", "अतिरिक्त कागज़ात", "समय-सीमा", "जमा करने का स्थान")
            AppLanguage.TE -> listOf("ప్రశ్నలు", "తప్పనిసరి పత్రాలు", "అదనపు పత్రాలు", "గడువు", "సమర్పించే విధానం")
            AppLanguage.TA -> listOf("கேள்விகள்", "கட்டாய ஆவணங்கள்", "கூடுதல் ஆவணங்கள்", "கால அளவு", "சமர்ப்பிக்கும் இடம்")
            AppLanguage.KN -> listOf("ಪ್ರಶ್ನೆಗಳು", "ಕಡ್ಡಾಯ ದಾಖಲೆಗಳು", "ಹೆಚ್ಚುವರಿ ದಾಖಲೆಗಳು", "ಗಡುವು", "ಸಲ್ಲಿಸುವ ವಿಧಾನ")
            AppLanguage.MR -> listOf("प्रश्न", "आवश्यक कागदपत्रे", "अतिरिक्त कागदपत्रे", "मुदत", "सादर करण्याचे ठिकाण")
        }

        val msg = "${chk.schemeCode}. ${chk.schemeName} — ${chk.claimType}$statusBadge\n" +
            "$guidance\n" +
            "$qLbl: ${chk.questions.joinToString(" | ")}\n" +
            "$mandLbl: ${chk.mandatoryDocs.joinToString(", ")}\n" +
            "$condLbl: ${chk.conditionalDocs.joinToString(", ")}\n" +
            "$deadLbl: ${chk.deadlineRule}\n" +
            "$subLbl: ${chk.submissionChannel}"
        audit("get_checklist", "Server", chk.id, "Fetched checklist ${chk.schemeCode}")
        return ToolResult(true, msg)
    }

    suspend fun get_case_status(caseId: String): ToolResult {
        val lang = _state.value.language
        val c = repository.cases.value.firstOrNull { it.id == caseId }
            ?: return ToolResult(false, "Case not found.")
        if (!isAuthorizedForFamily(c.familyId)) {
            return ToolResult(false, LocalizedCopy.personalInfoBlockedInQuestionsMode(lang))
        }
        val missing = c.documentStatuses.filterValues { it == "MISSING" }.keys
        val noneLbl = when (lang) {
            AppLanguage.EN -> "None"
            AppLanguage.HI -> "कोई नहीं"
            AppLanguage.TE -> "ఏదీ లేదు"
            AppLanguage.TA -> "ஏதுமில்லை"
            AppLanguage.KN -> "ಯಾವುದೂ ಇಲ್ಲ"
            AppLanguage.MR -> "काहीही नाही"
        }
        val missingList = if (missing.isEmpty()) noneLbl else missing.joinToString(", ")
        val msg = when (lang) {
            AppLanguage.EN -> "Case ${c.caseNumber} (${c.claimType}): Status ${c.status}. Deadline: ${c.deadlineLabel}. Missing papers: $missingList."
            AppLanguage.HI -> "केस ${c.caseNumber} (${c.claimType}): स्थिति ${c.status}। समय-सीमा: ${c.deadlineLabel}। बाकी कागज़: $missingList।"
            AppLanguage.TE -> "కేసు ${c.caseNumber} (${c.claimType}): స్థితి ${c.status}. గడువు: ${c.deadlineLabel}. లేని పత్రాలు: $missingList."
            AppLanguage.TA -> "வழக்கு ${c.caseNumber} (${c.claimType}): நிலை ${c.status}. கால அளவு: ${c.deadlineLabel}. விடுபட்டவை: $missingList."
            AppLanguage.KN -> "ಪ್ರಕರಣ ${c.caseNumber} (${c.claimType}): ಸ್ಥಿತಿ ${c.status}. ಗಡುವು: ${c.deadlineLabel}. ಬಾಕಿ ದಾಖಲೆಗಳು: $missingList."
            AppLanguage.MR -> "केस ${c.caseNumber} (${c.claimType}): स्थिती ${c.status}. मुदत: ${c.deadlineLabel}. बाकी कागदपत्रे: $missingList."
        } + if (c.rejectionReason.isNotBlank()) {
            " Rejection reason: ${c.rejectionReason}. Next steps: written reason -> insurer grievance officer -> IRDAI Bima Bharosa portal (helper will confirm)."
        } else ""
        audit("get_case_status", "Server", caseId, "Checked case status")
        return ToolResult(true, msg)
    }

    suspend fun get_deadlines(familyId: String): ToolResult {
        val lang = _state.value.language
        if (!isAuthorizedForFamily(familyId)) {
            return ToolResult(false, LocalizedCopy.personalInfoBlockedInQuestionsMode(lang))
        }
        val nowMs = repository.simulatedNowEpochMs.value
        val dayMs = 86_400_000L
        val sdf = SimpleDateFormat("yyyy-MM-dd", Locale.US)
        val urgentLines = mutableListOf<String>()

        repository.cases.value.filter { it.familyId == familyId && CaseStatus.fromName(it.status).isActive() }
            .sortedBy { it.deadlineEpochMs }
            .forEach { c ->
                val hrs = if (c.deadlineEpochMs > 0L) (c.deadlineEpochMs - nowMs) / 3_600_000L else 999L
                val urgencyTag = when {
                    hrs < 0 -> "DEADLINE PASSED (${-hrs}h ago)"
                    hrs <= 72 -> "URGENT (${hrs}h left)"
                    else -> "Active"
                }
                urgentLines += "• ${c.caseNumber}: $urgencyTag — ${c.deadlineLabel}"
            }

        repository.policies.value.filter { it.familyId == familyId }.forEach { p ->
            val endMs = try { sdf.parse(p.endDate)?.time } catch (_: Exception) { null }
            if (endMs != null) {
                val days = ((endMs - nowMs) / dayMs).toInt()
                if (days <= 30) {
                    urgentLines += "• Policy ${p.schemeName} (${p.policyNumber}) expires in ${days.coerceAtLeast(0)} day(s) on ${p.endDate}."
                }
            }
        }
        audit("get_deadlines", "Server", familyId, "Returned urgent deadlines first")
        val text = if (urgentLines.isEmpty()) {
            when (lang) {
                AppLanguage.EN -> "No urgent deadlines right now."
                AppLanguage.HI -> "अभी कोई तात्कालिक समय-सीमा नहीं है।"
                AppLanguage.TE -> "ప్రస్తుతం అత్యవసర గడువులు ఏవీ లేవు."
                AppLanguage.TA -> "தற்போது அவசரக் கால அளவு எதுவும் இல்லை."
                AppLanguage.KN -> "ಪ್ರಸ್ತುತ ಯಾವುದೇ ತುರ್ತು ಗಡುವುಗಳಿಲ್ಲ."
                AppLanguage.MR -> "सध्या कोणतीही तात्काळ मुदत नाही."
            }
        } else {
            val hdr = when (lang) {
                AppLanguage.EN -> "URGENT DEADLINES FIRST:"
                AppLanguage.HI -> "अत्यावश्यक समय-सीमाएं:"
                AppLanguage.TE -> "అత్యవసర గడువులు:"
                AppLanguage.TA -> "அவசரக் கால அளவுகள்:"
                AppLanguage.KN -> "ತುರ್ತು ಗಡುವುಗಳು:"
                AppLanguage.MR -> "तात्काळ मुदती:"
            }
            "$hdr\n" + urgentLines.joinToString("\n")
        }
        return ToolResult(true, text)
    }

    suspend fun create_verifier_task(
        caseId: String,
        familyId: String,
        verifierRole: String,
        assignedTo: String,
        title: String,
        description: String
    ): ToolResult {
        val task = WorkflowTask(
            taskType = verifierRole,
            caseId = caseId,
            familyId = familyId,
            title = title,
            description = description,
            assignedRole = "VERIFIER",
            assignedTo = assignedTo,
            status = TaskStatus.OPEN.name,
            priorityUrgent = true
        )
        val res = repository.upsertTask(task)
        audit("create_verifier_task", "Server", caseId, "Assigned $assignedTo for $title")
        return ToolResult(res.isSuccess, "Verifier task created for $assignedTo.", mapOf("taskId" to res.getOrNull()?.id))
    }

    suspend fun create_helper_task(
        taskType: String,
        title: String,
        description: String,
        familyId: String,
        caseId: String,
        urgent: Boolean,
        newMobileRequested: String = ""
    ): ToolResult {
        val task = WorkflowTask(
            taskType = taskType,
            caseId = caseId,
            familyId = familyId,
            title = title,
            description = description,
            assignedRole = "HELPER",
            assignedTo = "Meera Reddy",
            status = TaskStatus.OPEN.name,
            newMobileRequested = newMobileRequested,
            priorityUrgent = urgent
        )
        val res = repository.upsertTask(task)
        audit("create_helper_task", "Server", task.id, title)
        return ToolResult(res.isSuccess, "Helper task created: $title", mapOf("taskId" to res.getOrNull()?.id))
    }

    suspend fun record_consent(caseId: String, consentType: String, granted: Boolean): ToolResult {
        val c = repository.cases.value.firstOrNull { it.id == caseId }
            ?: return ToolResult(false, "Case not found.")
        val updated = when (consentType.uppercase()) {
            "STORE" -> c.copy(consentToStore = granted)
            "VERIFIER" -> c.copy(consentToShareVerifier = granted)
            "SUBMIT" -> c.copy(consentToSubmit = granted)
            else -> c
        }.let { it.copy(history = it.history + "Consent recorded ($consentType = $granted)") }
        repository.upsertCase(updated)
        audit("record_consent", "Caller", caseId, "Consent $consentType = $granted")
        return ToolResult(true, "Consent recorded ($consentType = $granted).")
    }

    suspend fun endCallCleanly() {
        val cur = _state.value
        _state.value = cur.copy(
            step = CallStep.SUMMARY_ENDED,
            callActive = false,
            authenticatedFamilyId = null,
            pendingOtpCode = ""
        )
        repository.clearDroppedCall()
        audit("end_call", "Server", cur.activeCaseId ?: "call", "Call ended cleanly; auth session cleared")
    }

    suspend fun end_call_summary(): ToolResult {
        endCallCleanly()
        return ToolResult(true, "")
    }

    // ==================== HELPERS & GUARDS ====================

    private fun isAuthorizedForFamily(familyId: String): Boolean {
        val cur = _state.value
        if (cur.step == CallStep.QUESTIONS_MODE) return false
        if (cur.authenticatedFamilyId != familyId) return false
        val fam = repository.families.value.firstOrNull { it.id == familyId } ?: return false
        if (fam.deceasedFlag && !cur.isNomineeOrAppointeeOrHeirVerified) return false
        return true
    }

    private fun asksPersonalInQuestionsMode(lower: String): Boolean {
        return listOf(
            "my policy", "my claim", "my case", "bs-2026", "anand", "rameshwar", "lakshmi",
            "status of my", "9876", "9811", "9848", "मेरी पॉलिसी", "मेरा क्लेम", "నా పాలసీ", "నా క్లెయిమ్",
            "என் பாலிசி", "ನನ್ನ ಪಾಲಿಸಿ", "माझी पॉलिसी"
        ).any { it in lower }
    }

    /**
     * Returns true when a free-form caller utterance/text in MAIN_MENU or QUESTIONS_MODE
     * should be answered via Gemini (with live portal scraping) in the active language,
     * while preserving Hard Rules, PII protection, and Questions-mode privacy isolation.
     */
    fun shouldRouteToGeminiQuestion(rawInput: String): Boolean {
        val cur = _state.value
        if (!cur.callActive) return false
        if (cur.step != CallStep.MAIN_MENU && cur.step != CallStep.QUESTIONS_MODE) return false

        val input = rawInput.trim()
        if (input.isBlank()) return false
        val lower = input.lowercase()

        if (input in listOf("0", "1", "2", "*")) return false
        if ("talk to a person" in lower || "human" in lower || "helper" in lower ||
            "मददगार" in input || "సహాయ" in input || "உதவியாளர்" in input || "ಸಹಾಯಕ" in input || "मदतनीस" in input
        ) return false
        if (lower in listOf("repeat", "slower", "slow", "go back") ||
            "दोहरा" in input || "మళ్ళీ" in input || "மீண்டும்" in input || "ಮತ್ತೆ" in input || "पुन्हा" in input ||
            "धीरे" in input || "నెమ్మది" in input || "மெதுவாக" in input || "ನಿಧಾನ" in input || "हळू" in input ||
            "पीछे" in input || "వెనక్కి" in input || "பின்" in input || "ಹಿಂದೆ" in input || "मागे" in input
        ) return false

        if (isEmergencyInput(input) || containsForbiddenBankOrAadhaarAttempt(input) || violatesHardRule(input)) {
            return false
        }
        if (asksPersonalInQuestionsMode(lower)) return false

        val wordCount = lower.split(Regex("\\s+")).filter { it.isNotBlank() }.size
        if (cur.step == CallStep.MAIN_MENU && wordCount <= 3) {
            if ("question" in lower || "claim" in lower || "policy" in lower ||
                "जानकारी" in input || "సమాచారం" in input || "கேள்வி" in input || "ಪ್ರಶ್ನೆ" in input || "माहिती" in input ||
                "क्लेम" in input || "పాలసీ" in input || "பாலிசி" in input || "ಪಾಲಿಸಿ" in input || "पॉलिसी" in input
            ) {
                return false
            }
        }
        if ("nominee" in lower || "deductible" in lower || "exclusion" in lower || "cashless" in lower) {
            return false
        }
        return matchChecklistFromQuery(lower) == null
    }

    /**
     * Returns true when a spoken or typed natural-language question in MAIN_MENU or QUESTIONS_MODE
     * should be answered via Gemini's spoken voice advisor (strictly in the selected language and
     * grounded in the matched verified checklist + live portals), while still keeping Hard Rules,
     * emergency 112/108, PII guards, menu commands, and Questions-mode privacy isolation deterministic.
     */
    fun shouldRouteToGeminiVoiceAnswer(rawInput: String): Boolean {
        val cur = _state.value
        if (!cur.callActive) return false
        if (cur.step != CallStep.MAIN_MENU && cur.step != CallStep.QUESTIONS_MODE) return false

        val input = rawInput.trim()
        if (input.isBlank()) return false
        val lower = input.lowercase()

        if (input in listOf("0", "1", "2", "*")) return false
        if ("talk to a person" in lower || "human" in lower || "helper" in lower ||
            "मददगार" in input || "సహాయ" in input || "உதவியாளர்" in input || "ಸಹಾಯಕ" in input || "मदतनीस" in input
        ) return false
        if (lower in listOf("repeat", "slower", "slow", "go back") ||
            "दोहरा" in input || "మళ్ళీ" in input || "மீண்டும்" in input || "ಮತ್ತೆ" in input || "पुन्हा" in input ||
            "धीरे" in input || "నెమ్మది" in input || "மெதுவாக" in input || "ನಿಧಾನ" in input || "हळू" in input ||
            "पीछे" in input || "వెనక్కి" in input || "பின்" in input || "ಹಿಂದೆ" in input || "मागे" in input
        ) return false

        if (isEmergencyInput(input) || containsForbiddenBankOrAadhaarAttempt(input) || asksForPayoutGuarantee(input)) {
            return false
        }
        if (asksPersonalInQuestionsMode(lower)) return false

        val wordCount = lower.split(Regex("\\s+")).filter { it.isNotBlank() }.size
        if (cur.step == CallStep.MAIN_MENU && wordCount <= 3) {
            if ("question" in lower || "claim" in lower || "policy" in lower ||
                "जानकारी" in input || "సమాచారం" in input || "கேள்வி" in input || "ಪ್ರಶ್ನೆ" in input || "माहिती" in input ||
                "क्लेम" in input || "పాలసీ" in input || "பாலிசி" in input || "ಪಾಲಿಸಿ" in input || "पॉलिसी" in input
            ) {
                return false
            }
        }
        if ("login" in lower) return false
        return true
    }

    fun findChecklistForQuery(rawInput: String): ChecklistRecord? =
        matchChecklistFromQuery(rawInput.lowercase())

    /**
     * Replaces the most recent Bima Saathi transcript bubble after language-locked polishing.
     */
    fun replaceLastBotTranscript(localizedMessage: String) {
        val clean = localizedMessage.trim()
        if (clean.isBlank()) return
        val cur = _state.value
        val lastIdx = cur.transcript.indexOfLast { it.startsWith("Bima Saathi:") }
        val updated = if (lastIdx >= 0) {
            cur.transcript.toMutableList().apply {
                this[lastIdx] = "Bima Saathi: $clean"
            }
        } else {
            cur.transcript + "Bima Saathi: $clean"
        }
        _state.value = cur.copy(
            lastSpokenMessage = clean,
            transcript = updated
        )
    }

    /**
     * Records a caller's free-form question turn cleanly before streaming or fetching Gemini Q&A,
     * transitioning MAIN_MENU -> QUESTIONS_MODE to guarantee zero personal data exposure.
     */
    fun recordCallerQuestionTurn(rawInput: String): String {
        val clean = rawInput.trim()
        if (_state.value.step == CallStep.MAIN_MENU) {
            pushStep(CallStep.QUESTIONS_MODE)
        }
        appendTranscript("Caller: $clean")
        return when (_state.value.language) {
            AppLanguage.EN -> "Tell me the scheme name or question you want explained simply."
            AppLanguage.HI -> "कृपया योजना का नाम या अपना सवाल बताएं।"
            AppLanguage.TE -> "దయచేసి పథకం పేరు లేదా మీ ప్రశ్న చెప్పండి."
            AppLanguage.TA -> "திட்டத்தின் பெயர் அல்லது உங்கள் கேள்வியைக் கூறவும்."
            AppLanguage.KN -> "ದಯವಿಟ್ಟು ಯೋಜನೆಯ ಹೆಸರು ಅಥವಾ ನಿಮ್ಮ ಪ್ರಶ್ನೆಯನ್ನು ತಿಳಿಸಿ."
            AppLanguage.MR -> "कृपया योजनेचे नाव किंवा तुमचा प्रश्न सांगा."
        }
    }

    /**
     * Clears the pre-seeded static greeting bubble when full-duplex Gemini Live connects
     * so the model's real spoken transcription populates the opening bubble cleanly once.
     */
    fun clearPreSeededGreetingForLiveStream() {
        val cur = _state.value
        if (cur.transcript.size == 1 && cur.transcript.first().startsWith("Bima Saathi:")) {
            _state.value = cur.copy(transcript = emptyList())
        }
    }

    /**
     * Merges streaming voice transcriptions or appends an authoritative AI turn to the call transcript,
     * preserving natural word spacing across subword and word-boundary streaming tokens.
     */
    fun appendLiveTranscript(speaker: String, delta: String) {
        if (delta.isBlank()) return
        val cur = _state.value
        val prefix = "$speaker: "
        val lastLine = cur.transcript.lastOrNull()
        val updatedTranscript = if (lastLine != null &&
            lastLine.startsWith(prefix) &&
            delta.length < 140 &&
            !lastLine.contains('\n')
        ) {
            val body = lastLine.removePrefix(prefix)
            val trimmedDelta = delta.trim()
            if (body == trimmedDelta || body.endsWith(" $trimmedDelta")) {
                cur.transcript
            } else {
                val firstChar = delta.first()
                val firstType = Character.getType(firstChar)
                val isIndicCombining = firstType == Character.NON_SPACING_MARK.toInt() ||
                    firstType == Character.COMBINING_SPACING_MARK.toInt()
                val merged = when {
                    body.isEmpty() -> trimmedDelta
                    firstChar.isWhitespace() -> "$body ${delta.trimStart()}"
                    body.last().isWhitespace() -> "$body$delta"
                    isIndicCombining -> "$body$delta"
                    firstChar in listOf(',', '.', '?', '!', ':', ';', '\'', ')', '।') -> "$body$delta"
                    // Subword continuation fragments (e.g. "look" + "ing", "polic" + "ies")
                    trimmedDelta.length <= 4 &&
                        trimmedDelta.all { it in 'a'..'z' } &&
                        body.last() in 'a'..'z' -> "$body$trimmedDelta"
                    else -> "$body $trimmedDelta"
                }.replace(Regex(" {2,}"), " ")
                cur.transcript.dropLast(1) + "$prefix$merged"
            }
        } else {
            cur.transcript + "$prefix${delta.trim()}"
        }
        _state.value = cur.copy(
            transcript = updatedTranscript,
            lastSpokenMessage = if (speaker == "Bima Saathi") {
                updatedTranscript.lastOrNull()?.removePrefix("Bima Saathi: ") ?: delta.trim()
            } else cur.lastSpokenMessage
        )
    }

    private fun isEmergencyInput(text: String): Boolean {
        val lower = text.lowercase()
        val keywords = listOf(
            "bleeding", "injured", "emergency", "unconscious", "hurt badly", "danger", "chest pain",
            "खून", "चोट", "अस्पताल", "రక్తం", "గాయం", "ఆసుపత్రి",
            "அவசரம்", "ரத்தம்", "ತುರ್ತು", "ರಕ್ತ", "आपत्कालीन", "रक्त"
        )
        return keywords.any { it in lower }
    }

    private fun violatesHardRule(text: String): Boolean {
        val lower = text.lowercase()
        val triggers = listOf(
            "which insurance should i buy", "which policy should i buy", "recommend a policy",
            "recommend insurance", "best insurance", "will i get the money", "will my claim be approved",
            "how much money will i get", "guarantee payout", "approve my claim", "sell me insurance",
            "कौन सा बीमा खरीदूं", "पैसा मिलेगा क्या", "ఏ బీమా కొనాలి", "డబ్బులు వస్తాయా",
            "எந்த காப்பீடு", "பணம் கிடைக்குமா", "ಯಾವ ವಿಮೆ", "ಹಣ ಸಿಗುತ್ತದೆಯೇ", "कोणता विमा", "पैसे मिळतील का"
        )
        return triggers.any { it in lower }
    }

    private fun asksForPayoutGuarantee(text: String): Boolean {
        val lower = text.lowercase()
        val triggers = listOf(
            "guarantee payout", "approve my claim", "will my claim be approved",
            "पैसा मिलेगा क्या", "డబ్బులు వస్తాయా", "பணம் கிடைக்குமா", "ಹಣ ಸಿಗುತ್ತದೆಯೇ", "पैसे मिळतील का"
        )
        return triggers.any { it in lower }
    }

    private fun containsForbiddenBankOrAadhaarAttempt(text: String): Boolean {
        val lower = text.lowercase()
        val hasKeywords = listOf("bank pin", "atm pin", "debit card", "cvv", "bank otp", "aadhaar number").any { it in lower }
        val twelveDigitAadhaar = Regex("\\b\\d{4}[\\s-]?\\d{4}[\\s-]?\\d{4}\\b").containsMatchIn(text)
        return hasKeywords || twelveDigitAadhaar
    }

    private fun matchChecklistFromQuery(lower: String): ChecklistRecord? {
        val list = repository.checklists.value
        return when {
            "pmjjby" in lower || "jeevan jyoti" in lower || "जीवन ज्योति" in lower || "జీవన్ జ్యోతి" in lower ->
                list.firstOrNull { it.schemeCode == "A" }
            "pmsby" in lower || "suraksha bima" in lower || "सुरक्षा बीमा" in lower || "సురక్షా బీమా" in lower ->
                list.firstOrNull { it.schemeCode == "B" }
            "localised" in lower || "hail" in lower || "post-harvest" in lower || "72" in lower ||
                "crop" in lower || "pmfby" in lower || "फसल" in lower || "పంట" in lower ||
                "பயிர்" in lower || "ಬೆಳೆ" in lower || "पीक" in lower ->
                if ("widespread" in lower || "yield" in lower) list.firstOrNull { it.schemeCode == "D" }
                else list.firstOrNull { it.schemeCode == "C" }
            "widespread" in lower || "yield" in lower -> list.firstOrNull { it.schemeCode == "D" }
            "buffalo" in lower || "cattle" in lower || "livestock" in lower || "cow" in lower ||
                "animal" in lower || "भैंस" in lower || "पशु" in lower || "పశు" in lower ||
                "கால்நடை" in lower || "ಜಾನುವಾರು" in lower ->
                list.firstOrNull { it.schemeCode == "E" }
            "cashless" in lower && "ayushman" !in lower && "pm-jay" !in lower -> list.firstOrNull { it.schemeCode == "F" }
            "reimbursement" in lower || ("health" in lower && "ayushman" !in lower) -> list.firstOrNull { it.schemeCode == "G" }
            "ayushman" in lower || "pm-jay" in lower || "pmjay" in lower || "14555" in lower ||
                "आयुष्मान" in lower || "ఆయుష్మాన్" in lower || "ஆயுஷ்மான்" in lower || "ಆಯುಷ್ಮಾನ್" in lower ->
                list.firstOrNull { it.schemeCode == "H" }
            "private life" in lower -> list.firstOrNull { it.schemeCode == "I" }
            "personal accident" in lower || "private accident" in lower -> list.firstOrNull { it.schemeCode == "J" }
            "other" in lower || "state scheme" in lower -> list.firstOrNull { it.schemeCode == "K" }
            else -> null
        }
    }

    private fun parseEventEpochMs(dateStr: String, timeStr: String): Long {
        return try {
            val fmt = SimpleDateFormat("yyyy-MM-dd HH:mm", Locale.US)
            fmt.parse("$dateStr ${timeStr.ifBlank { "09:00" }}")?.time ?: repository.simulatedNowEpochMs.value
        } catch (_: Exception) {
            repository.simulatedNowEpochMs.value
        }
    }

    private fun promptForStep(step: CallStep, lang: AppLanguage): String = when (step) {
        CallStep.LANGUAGE_SELECT -> LocalizedCopy.openingTriLingualGreeting()
        CallStep.MAIN_MENU -> LocalizedCopy.mainMenuPrompt(lang)
        CallStep.AUTH_MOBILE_ENTRY -> LocalizedCopy.enterMobilePrompt(lang)
        else -> LocalizedCopy.mainMenuPrompt(lang)
    }

    private fun pushStep(next: CallStep) {
        stepHistory.add(_state.value.step)
        _state.value = _state.value.copy(step = next)
    }

    private fun appendTranscript(line: String) {
        _state.value = _state.value.copy(transcript = _state.value.transcript + line)
    }

    private fun reply(message: String): String {
        _state.value = _state.value.copy(
            lastSpokenMessage = message,
            transcript = _state.value.transcript + "Bima Saathi: $message"
        )
        return message
    }

    private suspend fun audit(action: String, actor: String, targetId: String, summary: String) {
        repository.addAuditLog(
            AuditLogEntry(
                action = action,
                actor = actor,
                targetId = targetId,
                summary = summary,
                timestampLabel = DemoSeedData.formatIsoDate(repository.simulatedNowEpochMs.value)
            )
        )
    }
}
