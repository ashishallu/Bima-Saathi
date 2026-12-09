package com.example.data.model

/**
 * Structured, jargon-free policy option shown visually to the claimant during a live voice call
 * while Bima Saathi explains every option, its benefits, which one is best for them, and simple steps.
 */
data class PolicyOptionCard(
    val name: String,
    val provider: String,
    val badge: String,
    val costAndCover: String,
    val benefits: String,
    val bestFor: String,
    val howToApply: String,
    val isBestPick: Boolean = false
)

data class LivePolicyShowcase(
    val queryTopic: String = "",
    val title: String = "",
    val plainSummary: String = "",
    val bestRecommendation: String = "",
    val options: List<PolicyOptionCard> = emptyList(),
    val isLoading: Boolean = false,
    val isLiveWebFetched: Boolean = false,
    val sources: List<String> = emptyList()
)

/**
 * Fully localized (EN, HI, TE, TA, KN, MR) Indian rural insurance knowledge catalog written in
 * simple, everyday language with zero jargon. Guarantees instant native-script cards on screen
 * from the first millisecond while live Google Search results refresh.
 */
object RuralPolicyCatalog {

    fun fallbackShowcaseForQuery(query: String, language: AppLanguage): LivePolicyShowcase {
        val q = query.lowercase()
        return when {
            isCropQuery(q) -> cropShowcase(query, language)
            isLivestockQuery(q) -> livestockShowcase(query, language)
            isHealthQuery(q) -> healthShowcase(query, language)
            isLifeAccidentQuery(q) -> lifeAccidentShowcase(query, language)
            else -> generalOverviewShowcase(query, language)
        }
    }

    fun isCropQuery(q: String): Boolean = listOf(
        "crop", "farm", "kisan", "pmfby", "rwbcis", "harvest", "paddy", "wheat", "cotton", "hail", "drought", "flood", "rain",
        "फसल", "खेती", "किसान", "పంట", "వ్యవసాయం", "రైతు", "பயிர்", "விவசாய", "ಬೆಳೆ", "ರೈತ", "पीक", "शेतकरी"
    ).any { it in q }

    fun isLivestockQuery(q: String): Boolean = listOf(
        "buffalo", "cow", "cattle", "livestock", "animal", "goat", "sheep", "dairy", "milk", "pashu", "nlm",
        "भैंस", "गाय", "पशु", "బర్రె", "గేదె", "ఆవు", "పశు", "எருமை", "மாடு", "கால்நடை", "ಎಮ್ಮೆ", "ಹಸು", "ಜಾನುವಾರು", "म्हैस", "गाय", "पशुधन"
    ).any { it in q }

    fun isHealthQuery(q: String): Boolean = listOf(
        "health", "hospital", "medical", "surgery", "operation", "doctor", "illness", "ayushman", "pm-jay", "pmjay", "treatment", "aarogyasri",
        "स्वास्थ्य", "अस्पताल", "इलाज", "आयुष्मान", "ఆరోగ్య", "ఆసుపత్రి", "చికిత్స", "மருத்துவ", "ஆயுஷ்மான்", "ಆರೋಗ್ಯ", "ಆಸ್ಪತ್ರೆ", "आरोग्य", "रुग्णालय"
    ).any { it in q }

    fun isLifeAccidentQuery(q: String): Boolean = listOf(
        "life", "accident", "death", "pmjjby", "pmsby", "lic", "family protection", "term",
        "जीवन", "दुर्घटना", "मृत्यु", "జీవిత", "ప్రమాద", "ஆயுள்", "விபத்து", "ಜೀವ", "ಅಪಘಾತ", "जीवन", "अपघात"
    ).any { it in q }

    fun detectPolicyTopicOrNull(text: String): String? {
        val q = text.lowercase()
        val hasPolicyIntent = listOf(
            "insurance", "policy", "scheme", "bima", "plan", "cover", "want", "buy", "take", "options", "best",
            "बीमा", "योजना", "पॉलिसी", "బీమా", "పాలసీ", "పథకం", "காப்பீடு", "திட்டம்", "ವಿಮೆ", "ಯೋಜನೆ", "विमा", "योजना"
        ).any { it in q }
        return when {
            isCropQuery(q) && (hasPolicyIntent || q.length > 6) -> "crop"
            isLivestockQuery(q) && (hasPolicyIntent || q.length > 6) -> "livestock"
            isHealthQuery(q) && hasPolicyIntent -> "health"
            isLifeAccidentQuery(q) && hasPolicyIntent -> "life"
            else -> null
        }
    }

    fun statusBadgeLabel(lang: AppLanguage, isLoading: Boolean, isLiveWeb: Boolean): String = when {
        isLoading -> when (lang) {
            AppLanguage.TE -> "లైవ్…"
            AppLanguage.HI -> "लाइव…"
            AppLanguage.TA -> "நேரலை…"
            AppLanguage.KN -> "ಲೈವ್…"
            AppLanguage.MR -> "लाइव्ह…"
            AppLanguage.EN -> "LIVE…"
        }
        isLiveWeb -> when (lang) {
            AppLanguage.TE -> "లైవ్"
            AppLanguage.HI -> "लाइव"
            AppLanguage.TA -> "நேரலை"
            AppLanguage.KN -> "ಲೈವ್"
            AppLanguage.MR -> "लाइव्ह"
            AppLanguage.EN -> "LIVE"
        }
        else -> when (lang) {
            AppLanguage.TE -> "ధృవీకరించబడింది"
            AppLanguage.HI -> "सत्यापित"
            AppLanguage.TA -> "சரிபார்க்கப்பட்டது"
            AppLanguage.KN -> "ದೃಢೀಕೃತ"
            AppLanguage.MR -> "सत्यापित"
            AppLanguage.EN -> "VERIFIED"
        }
    }

    fun formatForVoiceAgent(showcase: LivePolicyShowcase, language: AppLanguage): String = buildString {
        appendLine("LIVE POLICY DATA DISPLAYED ON CALLER SCREEN (${showcase.title}):")
        appendLine("Summary: ${showcase.plainSummary}")
        appendLine("Best Pick: ${showcase.bestRecommendation}")
        showcase.options.forEachIndexed { idx, opt ->
            appendLine("${idx + 1}. ${opt.name} (${opt.provider}) [${opt.badge}]")
            appendLine("   Cost & Cover: ${opt.costAndCover}")
            appendLine("   Simple Benefits: ${opt.benefits}")
            appendLine("   Best For: ${opt.bestFor}")
            appendLine("   How to Apply: ${opt.howToApply}")
        }
        appendLine("Explain these options warmly in simple, everyday ${language.displayName} (${language.nativeName}) without complicated insurance words. Tell the caller they can see these cards right on their screen, explain which option is best for them and why, and ask if they want step-by-step help applying.")
    }

    // ==================== CROP INSURANCE (ALL 6 LANGUAGES) ====================

    private fun cropShowcase(query: String, lang: AppLanguage): LivePolicyShowcase = when (lang) {
        AppLanguage.TE -> LivePolicyShowcase(
            queryTopic = query,
            title = "పంట బీమా ఎంపికలు",
            plainSummary = "ప్రభుత్వ పంట బీమా పథకాల్లో ఎక్కువ ఖర్చును ప్రభుత్వమే భరిస్తుంది. మీరు చాలా తక్కువ మొత్తం చెల్లించి వరదలు, కరువు, వడగండ్లు లేదా పురుగుల నష్టం నుండి మీ పంటను కాపాడుకోవచ్చు.",
            bestRecommendation = "చాలా మంది రైతులకు ఉత్తమం: PMFBY — ఖరీఫ్ పంటకు కేవలం 2%, రబీ పంటకు 1.5% మాత్రమే చెల్లిస్తే చాలు, మిగిలినది ప్రభుత్వమే చెల్లిస్తుంది.",
            options = listOf(
                PolicyOptionCard(
                    name = "PMFBY (ప్రధాన మంత్రి ఫసల్ బీమా యోజన)",
                    provider = "భారత ప్రభుత్వం + AIC / బీమా సంస్థలు",
                    badge = "ఉత్తమ ఎంపిక • ప్రభుత్వ సబ్సిడీ",
                    costAndCover = "రైతు చెల్లించేది ఖరీఫ్‌కు 2%, రబీకి 1.5%, వాణిజ్య పంటలకు 5% మాత్రమే. మిగిలినది ప్రభుత్వమే కడుతుంది.",
                    benefits = "వరదలు, కరువు, వడగండ్లు, తుఫాను, పురుగుల నష్టం మరియు కోత తర్వాత 14 రోజుల వరకు పొలంలో ఆరబెట్టిన పంటకు కూడా రక్షణ ఇస్తుంది.",
                    bestFor = "అతి తక్కువ ఖర్చుతో పూర్తి పంట రక్షణ కోరుకునే భూమి ఉన్న రైతులు మరియు కౌలు రైతులకు ఉత్తమం.",
                    howToApply = "గడువు తేదీలోపు మీ బ్యాంక్, CSC కేంద్రం లేదా pmfby.gov.in లో ఆధార్, పట్టాదార్ పాస్‌బుక్, బ్యాంక్ పాస్‌బుక్‌తో దరఖాస్తు చేయండి.",
                    isBestPick = true
                ),
                PolicyOptionCard(
                    name = "RWBCIS (వాతావరణ ఆధారిత పంట బీమా)",
                    provider = "భారత ప్రభుత్వం + రాష్ట్ర బీమా సంస్థలు",
                    badge = "వేగవంతమైన వాతావరణ చెల్లింపు",
                    costAndCover = "రైతు వాటా చాలా తక్కువ (1.5%–5%); మిగిలినది ప్రభుత్వమే చెల్లిస్తుంది.",
                    benefits = "అధిక వర్షం, ఎండ, పొడి వాతావరణం లేదా చలి వంటి స్థానిక వాతావరణ కేంద్రం రికార్డుల ఆధారంగా నేరుగా వేగంగా డబ్బు చెల్లిస్తుంది.",
                    bestFor = "వాతావరణ మార్పులతో త్వరగా దెబ్బతినే పంటలు, పండ్లు, కూరగాయలు పండించే రైతులకు మంచిది.",
                    howToApply = "సీజన్ గడువుకు ముందే మీ బ్యాంక్, CSC కేంద్రం లేదా వ్యవసాయ అధికారి ద్వారా నమోదు చేసుకోండి."
                ),
                PolicyOptionCard(
                    name = "అదనపు ప్రైవేట్ / ప్రభుత్వ పంట రక్షణ",
                    provider = "AIC, HDFC ERGO, IFFCO Tokio, SBI General",
                    badge = "అదనపు పంట రక్షణ",
                    costAndCover = "పంట విలువ మరియు ఎకరాల ఆధారంగా ప్రీమియం ఉంటుంది.",
                    benefits = "ప్రభుత్వ జాబితాలో లేని పంటలు, పాలీహౌస్, తోట పంటలు లేదా నిల్వ ఉంచిన పంటలకు అదనపు రక్షణ ఇస్తుంది.",
                    bestFor = "మీ గ్రామం లేదా పంట PMFBY జాబితాలో లేనప్పుడు ఇది ఉపయోగపడుతుంది.",
                    howToApply = "ఆధార్ మరియు భూమి వివరాలతో దగ్గరలోని బీమా కార్యాలయం లేదా CSC కేంద్రాన్ని సంప్రదించండి."
                )
            ),
            sources = listOf("pmfby.gov.in", "agriwelfare.gov.in")
        )
        AppLanguage.HI -> LivePolicyShowcase(
            queryTopic = query,
            title = "फ़सल बीमा विकल्प",
            plainSummary = "सरकारी फ़सल बीमा योजनाओं में ज़्यादातर खर्च सरकार उठाती है। आप बहुत कम शुल्क देकर बाढ़, सूखा, ओलावृष्टि और कीटों से फ़सल को सुरक्षित रख सकते हैं।",
            bestRecommendation = "ज़्यादातर किसानों के लिए सबसे अच्छा: PMFBY — खरीफ पर केवल 2% और रबी पर 1.5% देना होता है, बाकी सरकार भरती है।",
            options = listOf(
                PolicyOptionCard(
                    name = "PMFBY (प्रधानमंत्री फ़सल बीमा योजना)",
                    provider = "भारत सरकार + AIC / बीमा कंपनियाँ",
                    badge = "सबसे अच्छा • सरकारी सब्सिडी",
                    costAndCover = "किसान का हिस्सा केवल खरीफ 2%, रबी 1.5%, बागवानी 5%। बाकी पूरा प्रीमियम सरकार देती है।",
                    benefits = "बाढ़, सूखा, ओलावृष्टि, तूफ़ान, कीट और कटाई के बाद 14 दिन तक खेत में रखी फ़सल के नुकसान की भरपाई मिलती है।",
                    bestFor = "कम खर्च में पूरी सुरक्षा चाहने वाले सभी भू-स्वामी और बटाईदार किसानों के लिए सबसे बेहतर।",
                    howToApply = "अंतिम तिथि से पहले बैंक, CSC केंद्र या pmfby.gov.in पर आधार, खतौनी और बैंक पासबुक से आवेदन करें।",
                    isBestPick = true
                ),
                PolicyOptionCard(
                    name = "RWBCIS (मौसम आधारित फ़सल बीमा)",
                    provider = "भारत सरकार + राज्य बीमा कंपनियाँ",
                    badge = "तेज़ मौसम भुगतान",
                    costAndCover = "वही कम किसान हिस्सा (1.5%–5%); बाकी सरकार भरती है।",
                    benefits = "अधिक बारिश, सूखा, तेज़ गर्मी या पाले की स्थानीय मौसम केंद्र की रिपोर्ट से सीधा और तेज़ भुगतान मिलता है।",
                    bestFor = "मौसम से जल्दी प्रभावित होने वाली फ़सलों, फलों और सब्ज़ियों के किसानों के लिए उपयोगी।",
                    howToApply = "सीज़न की समय-सीमा से पहले बैंक, CSC या कृषि कार्यालय में पंजीकरण कराएं।"
                ),
                PolicyOptionCard(
                    name = "अतिरिक्त फ़सल व फार्म बीमा",
                    provider = "AIC, HDFC ERGO, IFFCO Tokio, SBI General",
                    badge = "अतिरिक्त सुरक्षा",
                    costAndCover = "फ़सल के मूल्य और रकबे के अनुसार शुल्क।",
                    benefits = "गैर-अधिसूचित फ़सलों, पॉलीहाउस, बागान या भंडारित अनाज के लिए अतिरिक्त सुरक्षा।",
                    bestFor = "जब आपकी विशेष फ़सल राज्य की PMFBY सूची में न हो।",
                    howToApply = "आधार और भूमि कागज़ात के साथ नज़दीकी शाखा या CSC केंद्र जाएं।"
                )
            ),
            sources = listOf("pmfby.gov.in", "agriwelfare.gov.in")
        )
        AppLanguage.TA -> LivePolicyShowcase(
            queryTopic = query,
            title = "பயிர் காப்பீட்டுத் திட்டங்கள்",
            plainSummary = "அரசு பயிர் காப்பீட்டில் பெரும்பாலான கட்டணத்தை அரசே செலுத்துகிறது. மிகக் குறைந்த கட்டணத்தில் வெள்ளம், வறட்சி, புயல் மற்றும் பூச்சி சேதத்திலிருந்து பயிரைப் பாதுகாக்கலாம்.",
            bestRecommendation = "பெரும்பாலான விவசாயிகளுக்கு சிறந்தது: PMFBY — காரீஃப் பயிருக்கு 2%, ரபி பயிருக்கு 1.5% மட்டும் கட்டினால் போதும்.",
            options = listOf(
                PolicyOptionCard(
                    name = "PMFBY (பிரதம மந்திரி பயிர் காப்பீட்டுத் திட்டம்)",
                    provider = "இந்திய அரசு + AIC / காப்பீட்டு நிறுவனங்கள்",
                    badge = "சிறந்த தேர்வு • அரசு மானியம்",
                    costAndCover = "விவசாயி கட்டணம்: காரீஃப் 2%, ரபி 1.5%, வணிகப் பயிர் 5% மட்டுமே. மீதியை அரசே செலுத்தும்.",
                    benefits = "வெள்ளம், வறட்சி, புயல், பூச்சி சேதம் மற்றும் அறுவடைக்குப் பின் 14 நாட்கள் வரை வயலில் உள்ள பயிருக்கும் பாதுகாப்பு.",
                    bestFor = "குறைந்த செலவில் முழு பயிர் பாதுகாப்பு விரும்பும் அனைத்து விவசாயிகளுக்கும் சிறந்தது.",
                    howToApply = "கடைசி தேதிக்குள் வங்கி, இ-சேவை (CSC) மையம் அல்லது pmfby.gov.in இல் ஆதார், பட்டா, வங்கி பாஸ்புக் உடன் விண்ணப்பிக்கவும்.",
                    isBestPick = true
                ),
                PolicyOptionCard(
                    name = "RWBCIS (வானிலை அடிப்படையிலான பயிர் காப்பீடு)",
                    provider = "இந்திய அரசு + மாநில காப்பீட்டு நிறுவனங்கள்",
                    badge = "விரைவான வானிலை இழப்பீடு",
                    costAndCover = "அதே குறைந்த விவசாயி கட்டணம் (1.5%–5%); மீதியை அரசு செலுத்தும்.",
                    benefits = "அதிக மழை, வறட்சி அல்லது வெப்ப அலை வானிலை நிலையப் பதிவின் அடிப்படையில் விரைவாக இழப்பீடு கிடைக்கும்.",
                    bestFor = "வானிலை மாற்றத்தால் எளிதில் பாதிக்கும் பயிர்கள், பழங்கள், காய்கறிகளுக்கு சிறந்தது.",
                    howToApply = "பருவ காலக் கெடுவுக்கு முன் வங்கி அல்லது இ-சேவை மையத்தில் பதிவு செய்யவும்."
                )
            ),
            sources = listOf("pmfby.gov.in")
        )
        AppLanguage.KN -> LivePolicyShowcase(
            queryTopic = query,
            title = "ಬೆಳೆ ವಿಮೆ ಆಯ್ಕೆಗಳು",
            plainSummary = "ಸರ್ಕಾರಿ ಬೆಳೆ ವಿಮೆಯಲ್ಲಿ ಹೆಚ್ಚಿನ ಪ್ರೀಮಿಯಂ ಅನ್ನು ಸರ್ಕಾರವೇ ಭರಿಸುತ್ತದೆ. ಅತಿ ಕಡಿಮೆ ಶುಲ್ಕದಲ್ಲಿ ಪ್ರವಾಹ, ಬರ, ಆಲಿಕಲ್ಲು ಮತ್ತು ಕೀಟ ನಷ್ಟದಿಂದ ಬೆಳೆ ರಕ್ಷಿಸಬಹುದು.",
            bestRecommendation = "ಹೆಚ್ಚಿನ ರೈತರಿಗೆ ಉತ್ತಮ: PMFBY — ಖಾರಿಫ್ ಬೆಳೆಗೆ 2%, ರಬಿ ಬೆಳೆಗೆ 1.5% ಮಾತ್ರ ಪಾವತಿಸಿದರೆ ಸಾಕು.",
            options = listOf(
                PolicyOptionCard(
                    name = "PMFBY (ಪ್ರಧಾನ ಮಂತ್ರಿ ಫಸಲ್ ಬೀಮಾ ಯೋಜನೆ)",
                    provider = "ಭಾರತ ಸರ್ಕಾರ + AIC / ವಿಮಾ ಸಂಸ್ಥೆಗಳು",
                    badge = "ಉತ್ತಮ ಆಯ್ಕೆ • ಸರ್ಕಾರಿ ಸಬ್ಸಿಡಿ",
                    costAndCover = "ರೈತರ ಪಾಲು: ಖಾರಿಫ್ 2%, ರಬಿ 1.5%, ವಾಣಿಜ್ಯ ಬೆಳೆ 5% ಮಾತ್ರ. ಉಳಿದದ್ದನ್ನು ಸರ್ಕಾರ ಭರಿಸುತ್ತದೆ.",
                    benefits = "ಪ್ರವಾಹ, ಬರ, ಆಲಿಕಲ್ಲು, ಕೀಟ ನಷ್ಟ ಮತ್ತು ಕೊಯ್ಲಿನ ನಂತರ 14 ದಿನಗಳವರೆಗೆ ಹೊಲದಲ್ಲಿದ್ದ ಬೆಳೆಗೂ ರಕ್ಷಣೆ.",
                    bestFor = "ಕಡಿಮೆ ವೆಚ್ಚದಲ್ಲಿ ಸಂಪೂರ್ಣ ಬೆಳೆ ರಕ್ಷಣೆ ಬಯಸುವ ಎಲ್ಲಾ ರೈತರಿಗೆ ಅತ್ಯುತ್ತಮ.",
                    howToApply = "ಕೊನೆಯ ದಿನಾಂಕದೊಳಗೆ ಬ್ಯಾಂಕ್, CSC ಕೇಂದ್ರ ಅಥವಾ pmfby.gov.in ನಲ್ಲಿ ಆಧಾರ್, ಪಹಣಿ, ಬ್ಯಾಂಕ್ ಪಾಸ್‌ಬುಕ್‌ನೊಂದಿಗೆ ಅರ್ಜಿ ಸಲ್ಲಿಸಿ.",
                    isBestPick = true
                ),
                PolicyOptionCard(
                    name = "RWBCIS (ಹವಾಮಾನ ಆಧಾರಿತ ಬೆಳೆ ವಿಮೆ)",
                    provider = "ಭಾರತ ಸರ್ಕಾರ + ರಾಜ್ಯ ವಿಮಾ ಸಂಸ್ಥೆಗಳು",
                    badge = "ತ್ವರಿತ ಹವಾಮಾನ ಪರಿಹಾರ",
                    costAndCover = "ಅದೇ ಕಡಿಮೆ ರೈತರ ಪಾಲು (1.5%–5%); ಉಳಿದದ್ದನ್ನು ಸರ್ಕಾರ ಪಾವತಿಸುತ್ತದೆ.",
                    benefits = "ಅತಿಯಾದ ಮಳೆ, ಬರ ಅಥವಾ ಉಷ್ಣ ಅಲೆಯ ಸ್ಥಳೀಯ ಹವಾಮಾನ ಕೇಂದ್ರದ ದಾಖಲೆಯಿಂದ ವೇಗವಾಗಿ ಪರಿಹಾರ ಸಿಗುತ್ತದೆ.",
                    bestFor = "ಹವಾಮಾನ ಬದಲಾವಣೆಗೆ ಸೂಕ್ಷ್ಮವಾದ ತೋಟಗಾರಿಕೆ, ಹಣ್ಣು ಮತ್ತು ತರಕಾರಿ ಬೆಳೆಗಳಿಗೆ ಉತ್ತಮ.",
                    howToApply = "ಋತುವಿನ ಕೊನೆಯ ದಿನಾಂಕದ ಮೊದಲು ಬ್ಯಾಂಕ್ ಅಥವಾ CSC ಕೇಂದ್ರದಲ್ಲಿ ನೋಂದಾಯಿಸಿ."
                )
            ),
            sources = listOf("pmfby.gov.in")
        )
        AppLanguage.MR -> LivePolicyShowcase(
            queryTopic = query,
            title = "पीक विमा पर्याय",
            plainSummary = "सरकारी पीक विम्यात बहुतांश खर्च सरकार भरते. खूप कमी शुल्कात पूर, दुष्काळ, गारपीट आणि कीड यांपासून तुमचे पीक सुरक्षित राहते.",
            bestRecommendation = "बहुतांश शेतकऱ्यांसाठी सर्वोत्तम: PMFBY — खरीप पिकासाठी फक्त 2% आणि रब्बीसाठी 1.5% भरावे लागतात, उर्वरित सरकार भरते.",
            options = listOf(
                PolicyOptionCard(
                    name = "PMFBY (प्रधानमंत्री पीक विमा योजना)",
                    provider = "भारत सरकार + AIC / विमा कंपन्या",
                    badge = "सर्वोत्तम निवड • सरकारी अनुदान",
                    costAndCover = "शेतकरी हिस्सा फक्त खरीप 2%, रब्बी 1.5%, नगदी पीक 5%. उर्वरित हप्ता सरकार भरते.",
                    benefits = "पूर, दुष्काळ, गारपीट, वादळ, कीड आणि काढणीनंतर 14 दिवसांपर्यंत शेतात वाळत असलेल्या पिकालाही संरक्षण.",
                    bestFor = "कमी खर्चात संपूर्ण पीक संरक्षण हवे असलेल्या सर्व शेतकऱ्यांसाठी सर्वोत्तम.",
                    howToApply = "अंतिम तारखेपूर्वी बँक, CSC केंद्र किंवा pmfby.gov.in वर आधार, 7/12 उतारा आणि बँक पासबुकसह अर्ज करा.",
                    isBestPick = true
                ),
                PolicyOptionCard(
                    name = "RWBCIS (हवामान आधारित पीक विमा)",
                    provider = "भारत सरकार + राज्य विमा कंपन्या",
                    badge = "जलद हवामान भरपाई",
                    costAndCover = "तसाच कमी शेतकरी हिस्सा (1.5%–5%); उर्वरित सरकार भरते.",
                    benefits = "अतिवृष्टी, कोरडा दुष्काळ किंवा उष्णतेच्या लाटेच्या हवामान केंद्र नोंदीनुसार थेट व जलद भरपाई मिळते.",
                    bestFor = "फळबागा, भाजीपाला आणि हवामानास संवेदनशील पिकांसाठी अत्यंत उपयुक्त.",
                    howToApply = "हंगामाच्या अंतिम तारखेपूर्वी बँक किंवा CSC केंद्रात नोंदणी करा."
                )
            ),
            sources = listOf("pmfby.gov.in")
        )
        AppLanguage.EN -> LivePolicyShowcase(
            queryTopic = query,
            title = "Crop Insurance Options",
            plainSummary = "Government crop schemes pay most of your insurance fee so you only pay a tiny share to protect your harvest from bad weather, floods, pests, or drought.",
            bestRecommendation = "Best for most farmers: PMFBY — you pay only 2% for Kharif or 1.5% for Rabi crops, and the government pays the rest.",
            options = listOf(
                PolicyOptionCard(
                    name = "PMFBY (Pradhan Mantri Fasal Bima Yojana)",
                    provider = "Government of India + AIC / Insurers",
                    badge = "Best Pick • Govt Subsidized",
                    costAndCover = "Farmer pays only 2% (Kharif), 1.5% (Rabi), or 5% (Commercial crops). Govt pays the rest.",
                    benefits = "Covers crop loss from flood, drought, hailstorm, cyclone, pests, and even 14 days after harvest if crop is drying in the field.",
                    bestFor = "Best for almost all farmers (landowners and tenant farmers) wanting the lowest cost and widest crop protection.",
                    howToApply = "Visit your bank, CSC center, or pmfby.gov.in before the season cut-off with Aadhaar, land record (or lease paper), bank passbook, and sowing proof.",
                    isBestPick = true
                ),
                PolicyOptionCard(
                    name = "RWBCIS (Weather-Based Crop Insurance)",
                    provider = "Government of India + State Nodal Insurers",
                    badge = "Fast Weather Payout",
                    costAndCover = "Same low farmer share (1.5%–5% depending on crop); Govt pays the rest.",
                    benefits = "Pays automatically based on local weather station readings (too much rain, dry spell, heatwave, frost) without waiting for field-by-field crop cutting.",
                    bestFor = "Best for farmers growing weather-sensitive crops, fruits, or vegetables in notified RWBCIS districts.",
                    howToApply = "Enroll through your bank, CSC center, or state agriculture office before the notified crop season deadline."
                ),
                PolicyOptionCard(
                    name = "Private / PSU Add-on Crop & Farm Cover",
                    provider = "AIC, HDFC ERGO, IFFCO Tokio, SBI General",
                    badge = "Extra Farm Cover",
                    costAndCover = "Flexible premium based on crop value and acreage.",
                    benefits = "Useful in non-notified areas or for extra protection on polyhouses, plantation crops, or stored produce.",
                    bestFor = "Best if your specific crop or village is not covered under the state's PMFBY list.",
                    howToApply = "Contact the insurer branch, CSC center, or Krishi Vigyan Kendra with Aadhaar and land/crop details."
                )
            ),
            sources = listOf("pmfby.gov.in", "agriwelfare.gov.in")
        )
    }

    // ==================== BUFFALO & LIVESTOCK INSURANCE (ALL 6 LANGUAGES) ====================

    private fun livestockShowcase(query: String, lang: AppLanguage): LivePolicyShowcase = when (lang) {
        AppLanguage.TE -> LivePolicyShowcase(
            queryTopic = query,
            title = "గేదె & పశువుల బీమా",
            plainSummary = "కొత్త గేదె లేదా ఆవుకు దాని పూర్తి మార్కెట్ విలువకు బీమా చేయించుకోవచ్చు. నేషనల్ లైవ్‌స్టాక్ మిషన్ ద్వారా ప్రభుత్వం 50% నుండి 85% వరకు సబ్సిడీ ఇస్తుంది.",
            bestRecommendation = "కొత్త గేదె కొనే రైతులకు ఉత్తమం: NLM ప్రభుత్వ పశు బీమా — 50%–85% వరకు సబ్సిడీ మరియు పశువు మరణిస్తే పూర్తి విలువ చెల్లింపు.",
            options = listOf(
                PolicyOptionCard(
                    name = "NLM పశు బీమా పథకం (ప్రభుత్వ సబ్సిడీ)",
                    provider = "పశుసంవర్ధక శాఖ & రాష్ట్ర పశు బోర్డు",
                    badge = "ఉత్తమ ఎంపిక • 50%–85% సబ్సిడీ",
                    costAndCover = "గేదె విలువలో ఏడాదికి సుమారు 3%–4.5% ఫీజు; అందులో 50% (జనరల్) నుండి 70%–85% (SC/ST/BPL) ప్రభుత్వమే భరిస్తుంది!",
                    benefits = "అనారోగ్యం, ప్రమాదం, పాముకాటు లేదా ప్రకృతి విపత్తు వల్ల గేదె చనిపోతే 100% మార్కెట్ విలువ ఇస్తుంది.",
                    bestFor = "కొత్త గేదె లేదా ఆవు కొనే ప్రతి పాడి రైతుకు అతి తక్కువ ఖర్చుతో పూర్తి రక్షణ.",
                    howToApply = "దగ్గరలోని ప్రభుత్వ పశు వైద్యుడి దగ్గర ఆరోగ్య ధృవీకరణ, చెవి ట్యాగ్ వేయించి ఫోటోలు, ఆధార్, బ్యాంక్ పాస్‌బుక్‌తో దరఖాస్తు చేయండి.",
                    isBestPick = true
                ),
                PolicyOptionCard(
                    name = "ప్రభుత్వ కంపెనీల పశు బీమా (New India / Oriental / National)",
                    provider = "ప్రభుత్వ రంగ బీమా సంస్థలు",
                    badge = "నమ్మకమైన ప్రభుత్వ కంపెనీలు",
                    costAndCover = "గేదె విలువలో ఏడాదికి సుమారు 3.5%–5% (3 ఏళ్ల ప్లాన్ తీసుకుంటే తక్కువ ఖర్చు).",
                    benefits = "అనారోగ్యం లేదా ప్రమాద మరణానికి పూర్తి కవరేజ్; చిన్న అదనపు ఫీజుతో పాల దిగుబడి శాశ్వత నష్టానికి కూడా రక్షణ.",
                    bestFor = "బ్యాంక్ డెయిరీ లోన్ తీసుకునే వారికి లేదా 5 కంటే ఎక్కువ పశువులు ఉన్న వారికి ఉత్తమం.",
                    howToApply = "పశు వైద్యుడి సర్టిఫికేట్, చెవి ట్యాగ్‌తో బీమా కార్యాలయం, బ్యాంక్ లేదా డెయిరీ సొసైటీలో దరఖాస్తు చేయండి."
                ),
                PolicyOptionCard(
                    name = "ప్రైవేట్ పశు బీమా (HDFC ERGO / IFFCO Tokio)",
                    provider = "ప్రైవేట్ గ్రామీణ బీమా సంస్థలు",
                    badge = "వేగవంతమైన డిజిటల్ ట్యాగ్",
                    costAndCover = "గేదె వయస్సు & జాతి ప్రకారం 1 లేదా 3 ఏళ్ల ప్లాన్.",
                    benefits = "త్వరిత డిజిటల్ ట్యాగింగ్ మరియు మొబైల్ ద్వారా వేగంగా క్లెయిమ్ నమోదు సదుపాయం.",
                    bestFor = "పెద్ద డెయిరీ ఫారమ్‌లు మరియు త్వరగా పాలసీ కావలసిన వారికి మంచిది.",
                    howToApply = "పశు వైద్య సర్టిఫికేట్, చెవి ట్యాగ్ ఫోటోలతో CSC లేదా బీమా ఏజెంట్ ద్వారా దరఖాస్తు చేయండి."
                )
            ),
            sources = listOf("dahd.nic.in", "nlm.udyamimitra.in")
        )
        AppLanguage.HI -> LivePolicyShowcase(
            queryTopic = query,
            title = "भैंस और पशु बीमा विकल्प",
            plainSummary = "आप नई भैंस या गाय का पूरा बाज़ार मूल्य बीमा करवा सकते हैं। राष्ट्रीय पशुधन मिशन (NLM) में सरकार प्रीमियम पर 50% से 85% तक सब्सिडी देती है।",
            bestRecommendation = "नई भैंस खरीदने वालों के लिए सबसे अच्छा: NLM सरकारी पशु बीमा — 50%–85% छूट और पशु की मृत्यु पर पूरा मूल्य मिलता है।",
            options = listOf(
                PolicyOptionCard(
                    name = "NLM पशुधन बीमा योजना (सरकारी सब्सिडी)",
                    provider = "पशुपालन विभाग और राज्य पशु बोर्ड",
                    badge = "सबसे अच्छा • 50%–85% सब्सिडी",
                    costAndCover = "भैंस की कीमत का लगभग 3%–4.5% सालाना शुल्क, जिसमें 50% (सामान्य) से 70%–85% (SC/ST/BPL) सरकार देती है।",
                    benefits = "बीमारी, दुर्घटना, सर्पदंश या आपदा से भैंस की मृत्यु होने पर 100% बाज़ार मूल्य का भुगतान मिलता है।",
                    bestFor = "नई भैंस या गाय खरीदने वाले हर किसान के लिए सबसे सस्ता और सुरक्षित विकल्प।",
                    howToApply = "सरकारी पशु चिकित्सक से स्वास्थ्य प्रमाणपत्र व कान का टैग (Ear Tag) लगवाएं, फोटो खींचें और आधार व बैंक पासबुक के साथ जमा करें।",
                    isBestPick = true
                ),
                PolicyOptionCard(
                    name = "सरकारी कंपनी पशु बीमा (New India / Oriental / National)",
                    provider = "सार्वजनिक क्षेत्र की बीमा कंपनियाँ",
                    badge = "भरोसेमंद सरकारी कंपनियाँ",
                    costAndCover = "भैंस के मूल्य का 3.5%–5% प्रति वर्ष (3 साल के प्लान में बचत)।",
                    benefits = "बीमारी या दुर्घटना मृत्यु कवर; थोड़े अतिरिक्त शुल्क पर दूध उत्पादन बंद होने का कवर भी मिलता है।",
                    bestFor = "डेयरी लोन लेने वालों या 5 से ज़्यादा पशुओं का बीमा कराने वालों के लिए बेहतर।",
                    howToApply = "पशु चिकित्सक के प्रमाणपत्र व टैग के साथ बैंक, डेयरी समिति या बीमा कार्यालय में आवेदन करें।"
                )
            ),
            sources = listOf("dahd.nic.in", "nlm.udyamimitra.in")
        )
        AppLanguage.TA -> LivePolicyShowcase(
            queryTopic = query,
            title = "எருமை & கால்நடை காப்பீடு",
            plainSummary = "புதிய எருமை அல்லது மாட்டிற்கு அதன் முழு சந்தை மதிப்பிற்கு காப்பீடு எடுக்கலாம். அரசு 50% முதல் 85% வரை மானியம் வழங்குகிறது.",
            bestRecommendation = "புதிய எருமை வாங்குவோருக்கு சிறந்தது: NLM அரசு கால்நடை காப்பீடு — 50%–85% மானியம் மற்றும் முழு மதிப்பு பாதுகாப்பு.",
            options = listOf(
                PolicyOptionCard(
                    name = "NLM கால்நடை காப்பீட்டுத் திட்டம் (அரசு மானியம்)",
                    provider = "கால்நடை பராமரிப்புத் துறை",
                    badge = "சிறந்த தேர்வு • 50%–85% மானியம்",
                    costAndCover = "விலங்கின் மதிப்பில் 3%–4.5% கட்டணம்; இதில் 50%–85% அரசே செலுத்தும்.",
                    benefits = "நோய், விபத்து அல்லது பாம்பு கடியால் விலங்கு இறந்தால் 100% சந்தை மதிப்பு கிடைக்கும்.",
                    bestFor = "புதிய எருமை அல்லது பசு வாங்கும் அனைத்து பால் விவசாயிகளுக்கும் சிறந்தது.",
                    howToApply = "அரசு கால்நடை மருத்துவரிடம் சுகாதாரச் சான்றிதழ், காது டேக் மற்றும் புகைப்படம் எடுத்து ஆதார், வங்கி பாஸ்புக்குடன் விண்ணப்பிக்கவும்.",
                    isBestPick = true
                ),
                PolicyOptionCard(
                    name = "அரசு நிறுவன கால்நடை காப்பீடு (New India / Oriental / National)",
                    provider = "பொதுத்துறை காப்பீட்டு நிறுவனங்கள்",
                    badge = "நம்பகமான அரசு நிறுவனங்கள்",
                    costAndCover = "ஆண்டுக்கு 3.5%–5% கட்டணம் (3 ஆண்டு திட்டத்தில் சேமிப்பு).",
                    benefits = "நோய் மற்றும் விபத்து இறப்புக்கு முழு பாதுகாப்பு; பால் இழப்பு பாதுகாப்பும் சேர்க்கலாம்.",
                    bestFor = "வங்கி கடன் பெறுபவர்கள் அல்லது 5க்கு மேற்பட்ட கால்நடைகள் உள்ளவர்களுக்கு சிறந்தது.",
                    howToApply = "மருத்துவர் சான்றிதழ் & காது டேக்குடன் வங்கி அல்லது காப்பீட்டு அலுவலகத்தில் விண்ணப்பிக்கவும்."
                )
            ),
            sources = listOf("dahd.nic.in")
        )
        AppLanguage.KN -> LivePolicyShowcase(
            queryTopic = query,
            title = "ಎಮ್ಮೆ ಮತ್ತು ಜಾನುವಾರು ವಿಮೆ",
            plainSummary = "ಹೊಸ ಎಮ್ಮೆ ಅಥವಾ ಹಸುವಿಗೆ ಅದರ ಪೂರ್ಣ ಮಾರುಕಟ್ಟೆ ಬೆಲೆಗೆ ವಿಮೆ ಮಾಡಿಸಬಹುದು. ಸರ್ಕಾರ 50% ರಿಂದ 85% ರವರೆಗೆ ಸಬ್ಸಿಡಿ ನೀಡುತ್ತದೆ.",
            bestRecommendation = "ಹೊಸ ಎಮ್ಮೆ ಖರೀದಿಸುವವರಿಗೆ ಉತ್ತಮ: NLM ಸರ್ಕಾರಿ ಜಾನುವಾರು ವಿಮೆ — 50%–85% ಸಬ್ಸಿಡಿ ಮತ್ತು ಪೂರ್ಣ ಮೌಲ್ಯ ಪರಿಹಾರ.",
            options = listOf(
                PolicyOptionCard(
                    name = "NLM ಜಾನುವಾರು ವಿಮಾ ಯೋಜನೆ (ಸರ್ಕಾರಿ ಸಬ್ಸಿಡಿ)",
                    provider = "ಪಶುಸಂಗೋಪನಾ ಇಲಾಖೆ",
                    badge = "ಉತ್ತಮ ಆಯ್ಕೆ • 50%–85% ಸಬ್ಸಿಡಿ",
                    costAndCover = "ಎಮ್ಮೆಯ ಬೆಲೆಯ 3%–4.5% ವಾರ್ಷಿಕ ಶುಲ್ಕ; ಇದರಲ್ಲಿ 50%–85% ಸರ್ಕಾರವೇ ಭರಿಸುತ್ತದೆ.",
                    benefits = "ಕಾಯಿಲೆ, ಅಪಘಾತ ಅಥವಾ ಹಾವು ಕಡಿತದಿಂದ ಮೃತಪಟ್ಟರೆ 100% ಮಾರುಕಟ್ಟೆ ಬೆಲೆ ಸಿಗುತ್ತದೆ.",
                    bestFor = "ಹೊಸ ಎಮ್ಮೆ ಅಥವಾ ಹಸು ಕೊಳ್ಳುವ ಎಲ್ಲಾ ಹೈನುಗಾರರಿಗೆ ಅತ್ಯುತ್ತಮ.",
                    howToApply = "ಸರ್ಕಾರಿ ಪಶು ವೈದ್ಯರಿಂದ ಆರೋಗ್ಯ ಪತ್ರ, ಕಿವಿ ಟ್ಯಾಗ್ ಹಾಕಿಸಿ ಫೋಟೋ, ಆಧಾರ್, ಬ್ಯಾಂಕ್ ಪಾಸ್‌ಬುಕ್‌ನೊಂದಿಗೆ ಅರ್ಜಿ ಸಲ್ಲಿಸಿ.",
                    isBestPick = true
                ),
                PolicyOptionCard(
                    name = "ಸರ್ಕಾರಿ ಕಂಪನಿ ಪಶು ವಿಮೆ (New India / Oriental / National)",
                    provider = "ಸಾರ್ವಜನಿಕ ವಲಯದ ವಿಮಾ ಸಂಸ್ಥೆಗಳು",
                    badge = "ನಂಬಿಕಸ್ಥ ಸರ್ಕಾರಿ ಕಂಪನಿಗಳು",
                    costAndCover = "ವರ್ಷಕ್ಕೆ 3.5%–5% ಶುಲ್ಕ (3 ವರ್ಷದ ಪ್ಲಾನ್ ಉಳಿತಾಯಕರ).",
                    benefits = "ಕಾಯಿಲೆ ಹಾಗೂ ಅಪಘಾತ ಮರಣಕ್ಕೆ ಸಂಪೂರ್ಣ ರಕ್ಷಣೆ; ಹಾಲು ನಷ್ಟದ ಕವರ್ ಸಹ ಸೇರಿಸಬಹುದು.",
                    bestFor = "ಬ್ಯಾಂಕ್ ಸಾಲ ಪಡೆದವರಿಗೆ ಅಥವಾ 5 ಕ್ಕಿಂತ ಹೆಚ್ಚು ಜಾನುವಾರು ಹೊಂದಿರುವವರಿಗೆ ಉತ್ತಮ.",
                    howToApply = "ಪಶು ವೈದ್ಯರ ಪ್ರಮಾಣಪತ್ರ ಮತ್ತು ಕಿವಿ ಟ್ಯಾಗ್‌ನೊಂದಿಗೆ ಬ್ಯಾಂಕ್ ಅಥವಾ ವಿಮಾ ಕಚೇರಿಯಲ್ಲಿ ಅರ್ಜಿ ಸಲ್ಲಿಸಿ."
                )
            ),
            sources = listOf("dahd.nic.in")
        )
        AppLanguage.MR -> LivePolicyShowcase(
            queryTopic = query,
            title = "म्हैस व पशुधन विमा",
            plainSummary = "नवीन म्हैस किंवा गायीसाठी पूर्ण बाजारमूल्याचा विमा काढता येतो. राष्ट्रीय पशुधन अभियानांतर्गत सरकार 50% ते 85% अनुदान देते.",
            bestRecommendation = "नवीन म्हैस घेणाऱ्यांसाठी सर्वोत्तम: NLM सरकारी पशुधन विमा — 50%–85% सवलत आणि पूर्ण बाजारमूल्याची भरपाई.",
            options = listOf(
                PolicyOptionCard(
                    name = "NLM पशुधन विमा योजना (सरकारी अनुदान)",
                    provider = "पशुसंवर्धन विभाग व राज्य मंडळ",
                    badge = "सर्वोत्तम निवड • 50%–85% अनुदान",
                    costAndCover = "म्हशीच्या किमतीच्या 3%–4.5% वार्षिक शुल्क; यातील 50%–85% सरकार भरते.",
                    benefits = "आजारपण, अपघात किंवा सर्पदंशाने मृत्यू झाल्यास 100% बाजारमूल्याची भरपाई मिळते.",
                    bestFor = "नवीन म्हैस किंवा गाय खरेदी करणाऱ्या प्रत्येक दूध उत्पादकासाठी सर्वोत्तम.",
                    howToApply = "सरकारी पशुवैद्यकीय डॉक्टरांकडून आरोग्य प्रमाणपत्र व कानाचा टॅग लावून फोटो, आधार व बँक पासबुकसह अर्ज करा.",
                    isBestPick = true
                ),
                PolicyOptionCard(
                    name = "सरकारी कंपनी पशु विमा (New India / Oriental / National)",
                    provider = "सार्वजनिक क्षेत्रातील विमा कंपन्या",
                    badge = "विश्वासार्ह सरकारी कंपन्या",
                    costAndCover = "वर्षाकाठी 3.5%–5% शुल्क (3 वर्षांच्या प्लॅनमध्ये बचत).",
                    benefits = "आजारपण व अपघाती मृत्यूला संरक्षण; कायमस्वरूपी दूध उत्पादनाच्या नुकसानाचे कव्हरही घेता येते.",
                    bestFor = "बँक कर्ज घेतलेल्या किंवा 5 पेक्षा जास्त जनावरे असलेल्या शेतकऱ्यांसाठी उपयुक्त.",
                    howToApply = "डॉक्टरांचे प्रमाणपत्र व कानाच्या टॅगसह बँक किंवा विमा कार्यालयात अर्ज करा."
                )
            ),
            sources = listOf("dahd.nic.in")
        )
        AppLanguage.EN -> LivePolicyShowcase(
            queryTopic = query,
            title = "Buffalo & Livestock Insurance",
            plainSummary = "You can insure a new buffalo for its full market value. The government pays 50% to 85% of the fee under the National Livestock Mission so it is very affordable.",
            bestRecommendation = "Best for farmers buying a new buffalo: NLM Government Livestock Insurance Scheme — highest subsidy (50%–85% off the fee) and full value payout if the animal dies.",
            options = listOf(
                PolicyOptionCard(
                    name = "NLM Livestock Insurance Scheme (Govt Subsidized)",
                    provider = "Dept. of Animal Husbandry & State Livestock Board",
                    badge = "Best Pick • 50%–85% Subsidy",
                    costAndCover = "Fee is about 3%–4.5% of buffalo's price per year, and Govt pays 50% (General) to 70%–85% (SC/ST/BPL) of that fee!",
                    benefits = "Pays 100% of the insured buffalo's market value if it dies from illness, accident, snakebite, or natural disaster. Covers up to 5 cattle units per family.",
                    bestFor = "Best for every dairy farmer buying a new buffalo or cow who wants full protection at the lowest possible cost.",
                    howToApply = "Take the buffalo to the nearest Government Veterinary Doctor for a health certificate and ear tag (or RFID tag), click photos with the tag, and submit with Aadhaar & bank passbook.",
                    isBestPick = true
                ),
                PolicyOptionCard(
                    name = "PSU Cattle Insurance (New India / Oriental / National / United India)",
                    provider = "Public Sector Insurance Companies",
                    badge = "Trusted Govt Companies",
                    costAndCover = "About 3.5%–5% of buffalo value per year (1-year or 3-year plan; 3-year plans save money).",
                    benefits = "Covers death from disease or accident, and you can add Permanent Total Disability (loss of milk yield) for a small extra fee.",
                    bestFor = "Best if state subsidy quota is full or if you are insuring more than 5 animals or taking a bank dairy loan.",
                    howToApply = "Get vet health & valuation certificate + ear tag, then apply at the company office, dairy cooperative, or bank."
                ),
                PolicyOptionCard(
                    name = "Private Cattle Insurance (HDFC ERGO / IFFCO Tokio / Reliance)",
                    provider = "Private Rural Insurers",
                    badge = "Fast Digital Tagging",
                    costAndCover = "Market-based yearly or multi-year premium depending on buffalo age & breed.",
                    benefits = "Offers quick digital ear-tag registration, optional milk-loss cover, and fast mobile claim reporting.",
                    bestFor = "Best for commercial dairy farms wanting quick online policy issuance and extra add-ons.",
                    howToApply = "Apply via agent, CSC center, or insurer helpline with buffalo photos, ear tag, and vet health certificate."
                )
            ),
            sources = listOf("dahd.nic.in", "nlm.udyamimitra.in")
        )
    }

    // ==================== HEALTH & HOSPITAL INSURANCE (ALL 6 LANGUAGES) ====================

    private fun healthShowcase(query: String, lang: AppLanguage): LivePolicyShowcase = when (lang) {
        AppLanguage.TE -> LivePolicyShowcase(
            queryTopic = query,
            title = "ఆరోగ్య & ఆసుపత్రి బీమా",
            plainSummary = "అర్హత ఉన్న కుటుంబాలకు ఆయుష్మాన్ భారత్ ద్వారా ఏడాదికి రూ. 5 లక్షల వరకు ఉచిత ఆసుపత్రి శస్త్రచికిత్స మరియు వైద్యం అందుతుంది.",
            bestRecommendation = "ముందుగా చూడాల్సిన ఉత్తమ పథకం: ఆయుష్మాన్ భారత్ (PM-JAY) — రూపాయి ఖర్చు లేకుండా ఏడాదికి రూ. 5 లక్షల నగదు రహిత వైద్యం.",
            options = listOf(
                PolicyOptionCard(
                    name = "ఆయుష్మాన్ భారత్ (PM-JAY)",
                    provider = "భారత ప్రభుత్వం (జాతీయ ఆరోగ్య సంస్థ)",
                    badge = "ఉత్తమ ఎంపిక • రూ. 5 లక్షలు ఉచితం",
                    costAndCover = "రూ. 0 ఫీజు — ప్రతి కుటుంబానికి ఏడాదికి రూ. 5,00,000 వరకు పూర్తిగా ఉచితం.",
                    benefits = "ప్రభుత్వ మరియు నెట్‌వర్క్ ప్రైవేట్ ఆసుపత్రుల్లో నగదు రహిత ఆపరేషన్లు, మందులు, పరీక్షలు. పాత వ్యాధులకు కూడా మొదటి రోజు నుండే కవరేజ్.",
                    bestFor = "గ్రామీణ కుటుంబాలు మరియు 70 ఏళ్లు పైబడిన సీనియర్ సిటిజన్లందరికీ ఉత్తమం.",
                    howToApply = "14555 కు కాల్ చేయండి లేదా ఆధార్ & రేషన్ కార్డుతో CSC కేంద్రం / ఆసుపత్రి ఆయుష్మాన్ మిత్ర వద్ద తనిఖీ చేయండి.",
                    isBestPick = true
                ),
                PolicyOptionCard(
                    name = "రాష్ట్ర ఆరోగ్య పథకం (ఆరోగ్యశ్రీ / MJPJAY / CMCHIS)",
                    provider = "మీ రాష్ట్ర ప్రభుత్వం",
                    badge = "రాష్ట్ర ఉచిత వైద్యం",
                    costAndCover = "తెల్ల రేషన్ కార్డు కుటుంబాలకు రూ. 5 లక్షల నుండి రూ. 10 లక్షల వరకు ఉచితం.",
                    benefits = "పెద్ద ఆపరేషన్లు, ఆసుపత్రి ఖర్చులు మరియు తదుపరి మందులను కవర్ చేస్తుంది.",
                    bestFor = "రాష్ట్ర రేషన్ కార్డు ఉన్న ప్రతి కుటుంబానికి ఎంతో ఉపయోగకరం.",
                    howToApply = "నెట్‌వర్క్ ఆసుపత్రిలోని ఆరోగ్యమిత్ర డెస్క్ వద్ద రేషన్ కార్డు & ఆధార్ చూపించండి."
                ),
                PolicyOptionCard(
                    name = "కుటుంబ ఆరోగ్య బీమా (New India / Star / Care)",
                    provider = "ప్రభుత్వ & ప్రైవేట్ ఆరోగ్య బీమా సంస్థలు",
                    badge = "ప్రైవేట్ ఆసుపత్రి ఎంపిక",
                    costAndCover = "రూ. 5 లక్షల నుండి రూ. 10 లక్షల కవర్; అందుబాటులో ఉన్న వార్షిక ఫీజు.",
                    benefits = "ప్రైవేట్ ఆసుపత్రుల్లో క్యాష్‌లెస్ చికిత్స మరియు ఆసుపత్రికి ముందు/తర్వాత ఖర్చులకు రక్షణ.",
                    bestFor = "ఉచిత ప్రభుత్వ పథకాలకు అర్హత లేని కుటుంబాలకు ఉత్తమం.",
                    howToApply = "మీ పట్టణంలోని క్యాష్‌లెస్ ఆసుపత్రుల జాబితా చూసి ఆధార్, బ్యాంక్ వివరాలతో నమోదు చేయండి."
                )
            ),
            sources = listOf("pmjay.gov.in", "beneficiary.nha.gov.in")
        )
        AppLanguage.HI -> LivePolicyShowcase(
            queryTopic = query,
            title = "स्वास्थ्य और अस्पताल बीमा",
            plainSummary = "पात्र परिवारों को आयुष्मान भारत के तहत हर साल ₹5 लाख तक का मुफ़्त कैशलेस ऑपरेशन और अस्पताल इलाज मिलता है।",
            bestRecommendation = "सबसे पहले जांचें: आयुष्मान भारत (PM-JAY) — बिना किसी प्रीमियम के हर साल ₹5 लाख तक मुफ़्त अस्पताल इलाज।",
            options = listOf(
                PolicyOptionCard(
                    name = "आयुष्मान भारत (PM-JAY)",
                    provider = "भारत सरकार (राष्ट्रीय स्वास्थ्य प्राधिकरण)",
                    badge = "सबसे अच्छा • ₹5 लाख मुफ़्त",
                    costAndCover = "₹0 सालाना शुल्क — प्रति परिवार प्रति वर्ष ₹5,00,000 तक मुफ़्त।",
                    benefits = "सरकारी व सूचीबद्ध निजी अस्पतालों में कैशलेस ऑपरेशन, दवाएं और जांच। पुरानी बीमारियाँ भी पहले दिन से कवर।",
                    bestFor = "ग्रामीण पात्र परिवारों और 70+ वर्ष के सभी वरिष्ठ नागरिकों के लिए सबसे बेहतर।",
                    howToApply = "14555 पर कॉल करें या आधार व राशन कार्ड लेकर CSC केंद्र / अस्पताल के आयुष्मान मित्र से मिलें।",
                    isBestPick = true
                ),
                PolicyOptionCard(
                    name = "राज्य स्वास्थ्य योजना और पारिवारिक हेल्थ प्लान",
                    provider = "राज्य सरकार / New India / Star / Care",
                    badge = "अतिरिक्त अस्पताल सुरक्षा",
                    costAndCover = "राज्य योजना मुफ़्त; निजी पारिवारिक प्लान ₹5–10 लाख कवर।",
                    benefits = "प्रमुख सर्जरी, अस्पताल भर्ती और दवा खर्च में सीधी आर्थिक सुरक्षा।",
                    bestFor = "जो परिवार निजी अस्पतालों का विकल्प या अतिरिक्त सुरक्षा चाहते हैं।",
                    howToApply = "आधार, राशन कार्ड और नज़दीकी कैशलेस अस्पताल सूची जांचकर आवेदन करें।"
                )
            ),
            sources = listOf("pmjay.gov.in")
        )
        AppLanguage.TA -> LivePolicyShowcase(
            queryTopic = query,
            title = "மருத்துவ & மருத்துவமனை காப்பீடு",
            plainSummary = "தகுதியுள்ள குடும்பங்களுக்கு ஆயுஷ்மான் பாரத் மூலம் ஆண்டுக்கு ₹5 லட்சம் வரை இலவச பணமில்லா அறுவை சிகிச்சை கிடைக்கும்.",
            bestRecommendation = "முதலில் சரிபார்க்க வேண்டியது: ஆயுஷ்மான் பாரத் (PM-JAY) — கட்டணமில்லாமல் ஆண்டுக்கு ₹5 லட்சம் இலவச சிகிச்சை.",
            options = listOf(
                PolicyOptionCard(
                    name = "ஆயுஷ்மான் பாரத் (PM-JAY) & முதலமைச்சர் காப்பீடு (CMCHIS)",
                    provider = "இந்திய அரசு & மாநில அரசு",
                    badge = "சிறந்த தேர்வு • ₹5 லட்சம் இலவசம்",
                    costAndCover = "₹0 கட்டணம் — ஆண்டுக்கு ₹5,00,000 வரை இலவச மருத்துவம்.",
                    benefits = "அறுவை சிகிச்சை, மருத்துவமனை கட்டணம், மருந்துகள் மற்றும் பரிசோதனைகள் அனைத்தும் பணமில்லாமல் கிடைக்கும்.",
                    bestFor = "கிராமப்புற குடும்பங்கள் மற்றும் 70+ வயது மூத்த குடிமக்களுக்கு மிகச் சிறந்தது.",
                    howToApply = "14555 அழைக்கவும் அல்லது ஆதார் & ரேஷன் கார்டுடன் இ-சேவை மையம் / மருத்துவமனை உதவி மையத்தை அணுகவும்.",
                    isBestPick = true
                )
            ),
            sources = listOf("pmjay.gov.in")
        )
        AppLanguage.KN -> LivePolicyShowcase(
            queryTopic = query,
            title = "ಆರೋಗ್ಯ ಮತ್ತು ಆಸ್ಪತ್ರೆ ವಿಮೆ",
            plainSummary = "ಅರ್ಹ ಕುಟುಂಬಗಳಿಗೆ ಆಯುಷ್ಮಾನ್ ಭಾರತ್ ಮೂಲಕ ವರ್ಷಕ್ಕೆ ₹5 ಲಕ್ಷದವರೆಗೆ ಉಚಿತ ನಗದು ರಹಿತ ಶಸ್ತ್ರಚಿಕಿತ್ಸೆ ಮತ್ತು ಚಿಕಿತ್ಸೆ ದೊರೆಯುತ್ತದೆ.",
            bestRecommendation = "ಮೊದಲು ಪರಿಶೀಲಿಸಿ: ಆಯುಷ್ಮಾನ್ ಭಾರತ್ (PM-JAY) — ಶೂನ್ಯ ಶುಲ್ಕದಲ್ಲಿ ವರ್ಷಕ್ಕೆ ₹5 ಲಕ್ಷ ಉಚಿತ ಆಸ್ಪತ್ರೆ ರಕ್ಷಣೆ.",
            options = listOf(
                PolicyOptionCard(
                    name = "ಆಯುಷ್ಮಾನ್ ಭಾರತ್ (PM-JAY / ಆರೋಗ್ಯ ಕರ್ನಾಟಕ)",
                    provider = "ಭಾರತ ಸರ್ಕಾರ ಮತ್ತು ರಾಜ್ಯ ಸರ್ಕಾರ",
                    badge = "ಉತ್ತಮ ಆಯ್ಕೆ • ₹5 ಲಕ್ಷ ಉಚಿತ",
                    costAndCover = "₹0 ಶುಲ್ಕ — ಕುಟುಂಬಕ್ಕೆ ವರ್ಷಕ್ಕೆ ₹5,00,000 ವರೆಗೆ ಉಚಿತ.",
                    benefits = "ಸರ್ಕಾರಿ ಮತ್ತು ನೆಟ್‌ವರ್ಕ್ ಖಾಸಗಿ ಆಸ್ಪತ್ರೆಗಳಲ್ಲಿ ನಗದು ರಹಿತ ಶಸ್ತ್ರಚಿಕಿತ್ಸೆ, ಔಷಧಿ ಮತ್ತು ಪರೀಕ್ಷೆಗಳು.",
                    bestFor = "ಗ್ರಾಮೀಣ ಕುಟುಂಬಗಳು ಮತ್ತು 70+ ವಯಸ್ಸಿನ ಹಿರಿಯ ನಾಗರಿಕರಿಗೆ ಅತ್ಯುತ್ತಮ.",
                    howToApply = "14555 ಗೆ ಕರೆ ಮಾಡಿ ಅಥವಾ ಆಧಾರ್ ಮತ್ತು ರೇಷನ್ ಕಾರ್ಡ್‌ನೊಂದಿಗೆ CSC / ಆಸ್ಪತ್ರೆಯ ಆರೋಗ್ಯ ಮಿತ್ರರನ್ನು ಸಂಪರ್ಕಿಸಿ.",
                    isBestPick = true
                )
            ),
            sources = listOf("pmjay.gov.in")
        )
        AppLanguage.MR -> LivePolicyShowcase(
            queryTopic = query,
            title = "आरोग्य व रुग्णालय विमा",
            plainSummary = "पात्र कुटुंबांना आयुष्मान भारत व महात्मा फुले जन आरोग्य योजनेतून वर्षाला ₹5 लाखांपर्यंत मोफत कॅशलेस उपचार मिळतात.",
            bestRecommendation = "सर्वात आधी तपासा: आयुष्मान भारत (PM-JAY) व MJPJAY — शून्य शुल्कात वर्षाला ₹5 लाखांपर्यंत मोफत रुग्णालय उपचार.",
            options = listOf(
                PolicyOptionCard(
                    name = "आयुष्मान भारत (PM-JAY) व MJPJAY",
                    provider = "भारत सरकार व महाराष्ट्र शासन",
                    badge = "सर्वोत्तम निवड • ₹5 लाख मोफत",
                    costAndCover = "₹0 शुल्क — प्रति कुटुंब दरवर्षी ₹5,00,000 पर्यंत मोफत.",
                    benefits = "सरकारी व संलग्न खाजगी रुग्णालयांत कॅशलेस शस्त्रक्रिया, औषधे व तपासण्या मोफत.",
                    bestFor = "ग्रामीण कुटुंबे व 70+ ज्येष्ठ नागरिकांसाठी सर्वोत्तम.",
                    howToApply = "14555 वर कॉल करा किंवा आधार व रेशन कार्डसह CSC केंद्र किंवा रुग्णालयातील आरोग्य मित्राकडे जा.",
                    isBestPick = true
                )
            ),
            sources = listOf("pmjay.gov.in")
        )
        AppLanguage.EN -> LivePolicyShowcase(
            queryTopic = query,
            title = "Health & Hospital Insurance",
            plainSummary = "Eligible families can get free hospital surgery and treatment up to Rs 5 Lakh every year under Ayushman Bharat, or add an affordable family health plan.",
            bestRecommendation = "Best first check: Ayushman Bharat (PM-JAY) — completely free Rs 5 Lakh cashless hospital cover every year with zero premium.",
            options = listOf(
                PolicyOptionCard(
                    name = "Ayushman Bharat (PM-JAY)",
                    provider = "Government of India (National Health Authority)",
                    badge = "Best Pick • Rs 5 Lakh Free",
                    costAndCover = "Rs 0 yearly fee — covers up to Rs 5,00,000 per family per year.",
                    benefits = "Cashless hospital admission, surgeries, medicines, and tests at govt and empaneled private hospitals. Even old illnesses are covered from Day 1.",
                    bestFor = "Best for eligible rural & low-income families and all senior citizens aged 70+.",
                    howToApply = "Check eligibility at beneficiary.nha.gov.in, call 14555, or visit any CSC center/hospital Ayushman Mitra with Aadhaar & Ration Card.",
                    isBestPick = true
                ),
                PolicyOptionCard(
                    name = "State Health Scheme (Aarogyasri / MJPJAY / CMCHIS)",
                    provider = "Your State Government",
                    badge = "State Free Cashless",
                    costAndCover = "Free for eligible state ration card holders (Rs 5L–Rs 10L cover depending on state).",
                    benefits = "Covers major surgeries, hospital stays, and follow-up medicines at network hospitals across your state.",
                    bestFor = "Best if your family holds a white/priority state ration card.",
                    howToApply = "Show your Ration Card and Aadhaar at the Aarogyamitra desk inside any network hospital."
                ),
                PolicyOptionCard(
                    name = "Family Health Plan (New India / Star / Care / Niva Bupa)",
                    provider = "PSU & Private Health Insurers",
                    badge = "For Non-PMJAY Families",
                    costAndCover = "Rs 5 Lakh to Rs 10 Lakh cover; affordable yearly family fee.",
                    benefits = "Gives cashless treatment at private hospitals everywhere and covers bills before and after hospital stay.",
                    bestFor = "Best for families not eligible for free government schemes who want private hospital choice.",
                    howToApply = "Compare waiting periods and cashless hospitals near your town before enrolling with Aadhaar & bank details."
                )
            ),
            sources = listOf("pmjay.gov.in", "beneficiary.nha.gov.in")
        )
    }

    // ==================== LIFE & ACCIDENT PROTECTION (ALL 6 LANGUAGES) ====================

    private fun lifeAccidentShowcase(query: String, lang: AppLanguage): LivePolicyShowcase = when (lang) {
        AppLanguage.TE -> LivePolicyShowcase(
            queryTopic = query,
            title = "జీవిత & ప్రమాద బీమా",
            plainSummary = "మీ బ్యాంక్ ఖాతా ద్వారానే ఏడాదికి రూ. 456 లోపు మొత్తం ఖర్చుతో రూ. 4 లక్షల వరకు కుటుంబ రక్షణ పొందవచ్చు.",
            bestRecommendation = "ఉత్తమ జంట ఎంపిక: మీ బ్యాంక్ ఖాతాలో PMJJBY (రూ. 436/ఏడాది) మరియు PMSBY (రూ. 20/ఏడాది) రెండింటినీ యాక్టివేట్ చేసుకోండి.",
            options = listOf(
                PolicyOptionCard(
                    name = "PMSBY (ప్రధాన మంత్రి సురక్షా బీమా యోజన)",
                    provider = "భారత ప్రభుత్వం (మీ బ్యాంక్ ద్వారా)",
                    badge = "ఉత్తమ ఎంపిక • ఏడాదికి రూ. 20 మాత్రమే",
                    costAndCover = "ఏడాదికి కేవలం రూ. 20 — ప్రమాద మరణం లేదా పూర్తి వైకల్యానికి రూ. 2,00,000.",
                    benefits = "మీ బ్యాంక్ ఖాతా నుండి ఆటోమేటిక్‌గా రెన్యూ అవుతుంది; ప్రమాదంలో కుటుంబానికి తక్షణ ఆర్థిక అండ.",
                    bestFor = "బ్యాంక్ ఖాతా ఉన్న 18–70 ఏళ్ల ప్రతి ఒక్కరికీ తప్పనిసరి.",
                    howToApply = "మీ బ్యాంక్ బ్రాంచ్ లేదా మొబైల్ బ్యాంకింగ్‌లో నామినీ పేరుతో PMSBY ఆన్ చేయండి.",
                    isBestPick = true
                ),
                PolicyOptionCard(
                    name = "PMJJBY (ప్రధాన మంత్రి జీవన్ జ్యోతి బీమా)",
                    provider = "భారత ప్రభుత్వం (మీ బ్యాంక్ ద్వారా)",
                    badge = "రూ. 2 లక్షల జీవిత బీమా",
                    costAndCover = "ఏడాదికి రూ. 436 మాత్రమే — ఏ కారణంతో మరణించినా రూ. 2,00,000.",
                    benefits = "అనారోగ్యం లేదా ప్రమాదం వల్ల మరణిస్తే నామినీకి రూ. 2 లక్షలు నేరుగా అందుతాయి.",
                    bestFor = "కుటుంబాన్ని పోషించే 18–50 ఏళ్ల వారికి అతి తక్కువ ఖర్చులో జీవిత రక్షణ.",
                    howToApply = "ఆధార్ మరియు నామినీ పేరుతో బ్యాంక్ బ్రాంచ్‌లో 1 పేజీ ఫారం ఇవ్వండి."
                )
            ),
            sources = listOf("jansuraksha.gov.in")
        )
        AppLanguage.HI -> LivePolicyShowcase(
            queryTopic = query,
            title = "जीवन और दुर्घटना बीमा",
            plainSummary = "सिर्फ़ ₹456 सालाना से कम में दो सरल सरकारी बैंक योजनाएँ आपके परिवार को ₹4 लाख तक की सुरक्षा देती हैं।",
            bestRecommendation = "सबसे किफ़ायती विकल्प: अपने बैंक खाते से PMJJBY (₹436/वर्ष) और PMSBY (₹20/वर्ष) दोनों चालू कराएं।",
            options = listOf(
                PolicyOptionCard(
                    name = "PMSBY (प्रधानमंत्री सुरक्षा बीमा योजना)",
                    provider = "भारत सरकार (आपके बैंक द्वारा)",
                    badge = "सबसे अच्छा • सिर्फ़ ₹20/वर्ष",
                    costAndCover = "केवल ₹20 सालाना में ₹2,00,000 दुर्घटना मृत्यु या पूर्ण विकलांगता कवर।",
                    benefits = "बैंक खाते से अपने आप रिन्यू होता है और दुर्घटना की स्थिति में परिवार को ₹2 लाख की मदद मिलती है।",
                    bestFor = "बैंक खाता रखने वाले 18–70 वर्ष के हर व्यक्ति के लिए ज़रूरी।",
                    howToApply = "अपने बैंक या BC सखी के पास जाकर नॉमिनी के साथ PMSBY चालू कराएं।",
                    isBestPick = true
                ),
                PolicyOptionCard(
                    name = "PMJJBY (प्रधानमंत्री जीवन ज्योति बीमा)",
                    provider = "भारत सरकार (आपके बैंक द्वारा)",
                    badge = "₹2 लाख जीवन बीमा",
                    costAndCover = "केवल ₹436 प्रति वर्ष में ₹2,00,000 जीवन बीमा (किसी भी कारण से मृत्यु)।",
                    benefits = "बीमारी या दुर्घटना से मृत्यु होने पर नॉमिनी को ₹2 लाख मिलते हैं।",
                    bestFor = "18–50 वर्ष के कमाने वाले परिवार के सदस्यों के लिए सबसे सस्ता जीवन बीमा।",
                    howToApply = "आधार और नॉमिनी विवरण के साथ बैंक में 1 पन्ने का फॉर्म भरें।"
                )
            ),
            sources = listOf("jansuraksha.gov.in")
        )
        AppLanguage.TA -> LivePolicyShowcase(
            queryTopic = query,
            title = "ஆயுள் & விபத்துக் காப்பீடு",
            plainSummary = "ஆண்டுக்கு ₹456 மட்டுமே செலுத்தி உங்கள் வங்கிக் கணக்கின் மூலம் ₹4 லட்சம் வரை குடும்பப் பாதுகாப்பு பெறலாம்.",
            bestRecommendation = "சிறந்த தேர்வு: வங்கியில் PMJJBY (₹436/ஆண்டு) மற்றும் PMSBY (₹20/ஆண்டு) இரண்டையும் இணைக்கவும்.",
            options = listOf(
                PolicyOptionCard(
                    name = "PMSBY (₹20/ஆண்டு விபத்துக் காப்பீடு)",
                    provider = "இந்திய அரசு (வங்கி மூலம்)",
                    badge = "சிறந்த தேர்வு • ₹20/ஆண்டு",
                    costAndCover = "ஆண்டுக்கு ₹20 — விபத்து மரணம் / ஊனத்திற்கு ₹2,00,000.",
                    benefits = "வங்கிக் கணக்கிலிருந்து தானாகப் புதுப்பிக்கப்படும்; குடும்பத்திற்கு அவசர பாதுகாப்பு.",
                    bestFor = "வங்கிக் கணக்கு உள்ள 18–70 வயது அனைவருக்கும் சிறந்தது.",
                    howToApply = "வங்கியில் நாமினி பெயருடன் PMSBY படிவம் வழங்கவும்.",
                    isBestPick = true
                ),
                PolicyOptionCard(
                    name = "PMJJBY (₹436/ஆண்டு ஆயுள் காப்பீடு)",
                    provider = "இந்திய அரசு (வங்கி மூலம்)",
                    badge = "₹2 லட்சம் ஆயுள் காப்பீடு",
                    costAndCover = "ஆண்டுக்கு ₹436 — எந்தக் காரணத்தால் மரணமடைந்தாலும் ₹2,00,000.",
                    benefits = "நோய் அல்லது விபத்தால் மரணம் ஏற்பட்டால் நாமினிக்கு ₹2 லட்சம் கிடைக்கும்.",
                    bestFor = "18–50 வயது குடும்பத் தலைவர்களுக்கு மிகக் குறைந்த கட்டணப் பாதுகாப்பு.",
                    howToApply = "ஆதார் & நாமினி பெயருடன் வங்கியில் 1 பக்கப் படிவம் பூர்த்தி செய்யவும்."
                )
            ),
            sources = listOf("jansuraksha.gov.in")
        )
        AppLanguage.KN -> LivePolicyShowcase(
            queryTopic = query,
            title = "ಜೀವ ಮತ್ತು ಅಪಘಾತ ವಿಮೆ",
            plainSummary = "ವರ್ಷಕ್ಕೆ ₹456 ಕ್ಕಿಂತ ಕಡಿಮೆ ವೆಚ್ಚದಲ್ಲಿ ನಿಮ್ಮ ಬ್ಯಾಂಕ್ ಖಾತೆಯಿಂದಲೇ ₹4 ಲಕ್ಷದವರೆಗೆ ಕುಟುಂಬ ರಕ್ಷಣೆ ಪಡೆಯಬಹುದು.",
            bestRecommendation = "ಉತ್ತಮ ಆಯ್ಕೆ: ನಿಮ್ಮ ಬ್ಯಾಂಕ್ ಖಾತೆಯಲ್ಲಿ PMJJBY (₹436/ವರ್ಷ) ಮತ್ತು PMSBY (₹20/ವರ್ಷ) ಎರಡನ್ನೂ ಚಾಲನೆ ಮಾಡಿ.",
            options = listOf(
                PolicyOptionCard(
                    name = "PMSBY (ಪ್ರಧಾನ ಮಂತ್ರಿ ಸುರಕ್ಷಾ ಬೀಮಾ)",
                    provider = "ಭಾರತ ಸರ್ಕಾರ (ನಿಮ್ಮ ಬ್ಯಾಂಕ್ ಮೂಲಕ)",
                    badge = "ಉತ್ತಮ ಆಯ್ಕೆ • ವರ್ಷಕ್ಕೆ ₹20",
                    costAndCover = "ವರ್ಷಕ್ಕೆ ₹20 — ಅಪಘಾತ ಮರಣ / ಅಂಗವೈಕಲ್ಯಕ್ಕೆ ₹2,00,000.",
                    benefits = "ಬ್ಯಾಂಕ್ ಖಾತೆಯಿಂದ ಸ್ವಯಂಚಾಲಿತವಾಗಿ ನವೀಕರಣವಾಗುತ್ತದೆ.",
                    bestFor = "ಬ್ಯಾಂಕ್ ಖಾತೆ ಇರುವ 18–70 ವಯಸ್ಸಿನ ಎಲ್ಲರಿಗೂ ಅಗತ್ಯ.",
                    howToApply = "ನಿಮ್ಮ ಬ್ಯಾಂಕ್ ಶಾಖೆಯಲ್ಲಿ ನಾಮಿನಿ ಹೆಸರಿನೊಂದಿಗೆ PMSBY ಅರ್ಜಿ ಸಲ್ಲಿಸಿ.",
                    isBestPick = true
                ),
                PolicyOptionCard(
                    name = "PMJJBY (ಪ್ರಧಾನ ಮಂತ್ರಿ ಜೀವನ್ ಜ್ಯೋತಿ ಬೀಮಾ)",
                    provider = "ಭಾರತ ಸರ್ಕಾರ (ನಿಮ್ಮ ಬ್ಯಾಂಕ್ ಮೂಲಕ)",
                    badge = "₹2 ಲಕ್ಷ ಜೀವ ವಿಮೆ",
                    costAndCover = "ವರ್ಷಕ್ಕೆ ₹436 — ಯಾವುದೇ ಕಾರಣದಿಂದ ಮರಣವಾದರೂ ₹2,00,000.",
                    benefits = "ಅನಾರೋಗ್ಯ ಅಥವಾ ಅಪಘಾತ ಮರಣಕ್ಕೆ ನಾಮಿನಿಗೆ ₹2 ಲಕ್ಷ ಸಿಗುತ್ತದೆ.",
                    bestFor = "18–50 ವಯಸ್ಸಿನ ಕುಟುಂಬ ಪೋಷಕರಿಗೆ ಅತ್ಯಂತ ಕಡಿಮೆ ವೆಚ್ಚದ ಜೀವ ವಿಮೆ.",
                    howToApply = "ಆಧಾರ್ ಮತ್ತು ನಾಮಿನಿ ವಿವರದೊಂದಿಗೆ ಬ್ಯಾಂಕ್‌ನಲ್ಲಿ ಅರ್ಜಿ ನೀಡಿ."
                )
            ),
            sources = listOf("jansuraksha.gov.in")
        )
        AppLanguage.MR -> LivePolicyShowcase(
            queryTopic = query,
            title = "जीवन व अपघात विमा",
            plainSummary = "वर्षाकाठी ₹456 पेक्षा कमी खर्चात तुमच्या बँक खात्यातून ₹4 लाखांपर्यंत कुटुंब संरक्षण मिळते.",
            bestRecommendation = "सर्वोत्तम जोडी: तुमच्या बँकेतून PMJJBY (₹436/वर्ष) आणि PMSBY (₹20/वर्ष) दोन्ही सुरू करा.",
            options = listOf(
                PolicyOptionCard(
                    name = "PMSBY (प्रधानमंत्री सुरक्षा विमा योजना)",
                    provider = "भारत सरकार (तुमच्या बँकेद्वारे)",
                    badge = "सर्वोत्तम निवड • फक्त ₹20/वर्ष",
                    costAndCover = "वर्षाकाठी ₹20 — अपघाती मृत्यू / अपंगत्वासाठी ₹2,00,000.",
                    benefits = "बँक खात्यातून आपोआप नूतनीकरण होते आणि कुटुंबाला त्वरित आधार मिळतो.",
                    bestFor = "बँक खाते असलेल्या 18–70 वयोगटातील सर्वांसाठी आवश्यक.",
                    howToApply = "बँकेत नॉमिनीच्या नावासह PMSBY फॉर्म भरा.",
                    isBestPick = true
                ),
                PolicyOptionCard(
                    name = "PMJJBY (प्रधानमंत्री जीवन ज्योती विमा)",
                    provider = "भारत सरकार (तुमच्या बँकेद्वारे)",
                    badge = "₹2 लाख जीवन विमा",
                    costAndCover = "वर्षाकाठी ₹436 — कोणत्याही कारणाने मृत्यू झाल्यास ₹2,00,000.",
                    benefits = "आजारपण किंवा अपघाती मृत्यू झाल्यास नॉमिनीला ₹2 लाख मिळतात.",
                    bestFor = "18–50 वयोगटातील कमावत्या व्यक्तींसाठी अत्यंत परवडणारे जीवन संरक्षण.",
                    howToApply = "आधार व नॉमिनी तपशीलासह बँकेत 1 पानाचा अर्ज द्या."
                )
            ),
            sources = listOf("jansuraksha.gov.in")
        )
        AppLanguage.EN -> LivePolicyShowcase(
            queryTopic = query,
            title = "Life & Accident Protection",
            plainSummary = "Two simple government bank schemes protect your family for Rs 4 Lakh combined at less than Rs 460 per year total.",
            bestRecommendation = "Best affordable combo: Take BOTH PMJJBY (Rs 436/year) and PMSBY (Rs 20/year) right from your bank account.",
            options = listOf(
                PolicyOptionCard(
                    name = "PMSBY (Pradhan Mantri Suraksha Bima Yojana)",
                    provider = "Government of India via Your Bank",
                    badge = "Best Pick • Only Rs 20/Year",
                    costAndCover = "Only Rs 20 per year for Rs 2,00,000 accident death or full disability cover.",
                    benefits = "Auto-renews from your savings bank account; pays Rs 2 Lakh for accidental death/total disability and Rs 1 Lakh for partial disability.",
                    bestFor = "Best for every adult aged 18–70 with a savings bank account.",
                    howToApply = "Visit your bank branch, BC sakhi, or mobile banking app and ask to turn on PMSBY auto-debit with a nominee.",
                    isBestPick = true
                ),
                PolicyOptionCard(
                    name = "PMJJBY (Pradhan Mantri Jeevan Jyoti Bima)",
                    provider = "Government of India via Your Bank",
                    badge = "Rs 2 Lakh Life Cover",
                    costAndCover = "Only Rs 436 per year for Rs 2,00,000 life cover (covers death from any cause).",
                    benefits = "Pays Rs 2 Lakh to your family nominee if the insured person passes away due to illness or accident.",
                    bestFor = "Best for earning family members aged 18–50 wanting simple, low-cost life protection.",
                    howToApply = "Fill a 1-page consent form at your bank branch with Aadhaar and nominee name."
                )
            ),
            sources = listOf("jansuraksha.gov.in")
        )
    }

    // ==================== GENERAL OVERVIEW (ALL 6 LANGUAGES) ====================

    private fun generalOverviewShowcase(query: String, lang: AppLanguage): LivePolicyShowcase = when (lang) {
        AppLanguage.TE -> LivePolicyShowcase(
            queryTopic = query,
            title = "ముఖ్యమైన గ్రామీణ బీమా పథకాలు",
            plainSummary = "పంటలు, గేదెలు/పశువులు, ఆసుపత్రి ఖర్చులు మరియు కుటుంబ రక్షణ కోసం అత్యంత ఉపయోగకరమైన ప్రభుత్వ బీమా పథకాలు ఇక్కడ ఉన్నాయి.",
            bestRecommendation = "మీకు పంట, గేదె, ఆరోగ్యం లేదా జీవిత బీమా ఏది కావాలో చెప్పండి — మీకు ఏది ఉత్తమమో స్పష్టంగా చూపిస్తాను.",
            options = listOf(
                cropShowcase(query, lang).options.first(),
                livestockShowcase(query, lang).options.first(),
                healthShowcase(query, lang).options.first()
            ),
            sources = listOf("pmfby.gov.in", "pmjay.gov.in")
        )
        AppLanguage.HI -> LivePolicyShowcase(
            queryTopic = query,
            title = "प्रमुख ग्रामीण बीमा योजनाएँ",
            plainSummary = "फ़सल, भैंस/पशु, अस्पताल इलाज और परिवार की सुरक्षा के लिए सबसे उपयोगी सरकारी बीमा योजनाएँ यहाँ दी गई हैं।",
            bestRecommendation = "बताएं कि आपको फ़सल, भैंस, स्वास्थ्य या जीवन बीमा चाहिए — मैं आपके लिए सबसे अच्छा विकल्प दिखाऊँगी।",
            options = listOf(
                cropShowcase(query, lang).options.first(),
                livestockShowcase(query, lang).options.first(),
                healthShowcase(query, lang).options.first()
            ),
            sources = listOf("pmfby.gov.in", "pmjay.gov.in")
        )
        AppLanguage.TA -> LivePolicyShowcase(
            queryTopic = query,
            title = "முக்கிய கிராமப்புற காப்பீட்டுத் திட்டங்கள்",
            plainSummary = "பயிர், எருமை/கால்நடை, மருத்துவம் மற்றும் குடும்பப் பாதுகாப்பிற்கான முக்கிய அரசுத் திட்டங்கள்.",
            bestRecommendation = "பயிர், எருமை, மருத்துவம் அல்லது ஆயுள் காப்பீடு எது வேண்டும் எனச் சொல்லுங்கள்.",
            options = listOf(
                cropShowcase(query, lang).options.first(),
                livestockShowcase(query, lang).options.first(),
                healthShowcase(query, lang).options.first()
            ),
            sources = listOf("pmfby.gov.in", "pmjay.gov.in")
        )
        AppLanguage.KN -> LivePolicyShowcase(
            queryTopic = query,
            title = "ಪ್ರಮುಖ ಗ್ರಾಮೀಣ ವಿಮಾ ಯೋಜನೆಗಳು",
            plainSummary = "ಬೆಳೆ, ಎಮ್ಮೆ/ಜಾನುವಾರು, ಆಸ್ಪತ್ರೆ ಚಿಕಿತ್ಸೆ ಮತ್ತು ಕುಟುಂಬ ರಕ್ಷಣೆಗಾಗಿ ಪ್ರಮುಖ ಸರ್ಕಾರಿ ವಿಮಾ ಯೋಜನೆಗಳು.",
            bestRecommendation = "ನಿಮಗೆ ಬೆಳೆ, ಎಮ್ಮೆ, ಆರೋಗ್ಯ ಅಥವಾ ಜೀವ ವಿಮೆ ಯಾವುದು ಬೇಕು ಎಂದು ತಿಳಿಸಿ.",
            options = listOf(
                cropShowcase(query, lang).options.first(),
                livestockShowcase(query, lang).options.first(),
                healthShowcase(query, lang).options.first()
            ),
            sources = listOf("pmfby.gov.in", "pmjay.gov.in")
        )
        AppLanguage.MR -> LivePolicyShowcase(
            queryTopic = query,
            title = "प्रमुख ग्रामीण विमा योजना",
            plainSummary = "पीक, म्हैस/पशुधन, रुग्णालय उपचार आणि कुटुंब संरक्षणासाठी उपयुक्त सरकारी विमा योजना.",
            bestRecommendation = "तुम्हाला पीक, म्हैस, आरोग्य किंवा जीवन विमा यापैकी काय हवे ते सांगा.",
            options = listOf(
                cropShowcase(query, lang).options.first(),
                livestockShowcase(query, lang).options.first(),
                healthShowcase(query, lang).options.first()
            ),
            sources = listOf("pmfby.gov.in", "pmjay.gov.in")
        )
        AppLanguage.EN -> LivePolicyShowcase(
            queryTopic = query,
            title = "Top Rural Insurance Schemes",
            plainSummary = "Here are the most useful low-cost government insurance schemes for rural families covering crops, buffalo/livestock, hospital care, and family life.",
            bestRecommendation = "Tell me if you need Crop, Buffalo/Livestock, Health, or Life insurance and I will show the exact best policy for you.",
            options = listOf(
                cropShowcase(query, lang).options.first(),
                livestockShowcase(query, lang).options.first(),
                healthShowcase(query, lang).options.first()
            ),
            sources = listOf("pmfby.gov.in", "pmjay.gov.in")
        )
    }
}
