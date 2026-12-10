package com.example.data.seed

import com.example.data.model.AppLanguage
import com.example.data.model.GeneratedDocumentRecord

object LocalizedCopy {

    // ==================== SINGLE-PAGE HOME & SHELL UI COPY ====================

    fun ngoName(lang: AppLanguage): String = when (lang) {
        AppLanguage.EN -> "Prashanti Balamandira Trust"
        AppLanguage.HI -> "प्रशांति बालमंदिरा ट्रस्ट"
        AppLanguage.TE -> "ప్రశాంతి బాలమందిర ట్రస్ట్"
        AppLanguage.TA -> "பிரசாந்தி பாலமந்திர அறக்கட்டளை"
        AppLanguage.KN -> "ಪ್ರಶಾಂತಿ ಬಾಲಮಂದಿರ ಟ್ರಸ್ಟ್"
        AppLanguage.MR -> "प्रशांती बालमंदिरा ट्रस्ट"
    }

    fun homeTitle(lang: AppLanguage): String = when (lang) {
        AppLanguage.EN -> "Bima Saathi"
        AppLanguage.HI -> "बीमा साथी"
        AppLanguage.TE -> "బీమా సాథీ"
        AppLanguage.TA -> "பீமா சாத்தி"
        AppLanguage.KN -> "ಬೀಮಾ ಸಾಥಿ"
        AppLanguage.MR -> "विमा साथी"
    }

    fun homeSubtitle(lang: AppLanguage): String = when (lang) {
        AppLanguage.EN -> "Rural Insurance Policy & Claims Support"
        AppLanguage.HI -> "ग्रामीण बीमा पॉलिसी और क्लेम सहायता"
        AppLanguage.TE -> "గ్రామీణ బీమా పాలసీ & క్లెయిమ్ సహాయం"
        AppLanguage.TA -> "கிராமப்புற காப்பீடு & கோரிக்கை உதவி"
        AppLanguage.KN -> "ಗ್ರಾಮೀಣ ವಿಮಾ ಪಾಲಿಸಿ ಮತ್ತು ಕ್ಲೈಮ್ ಸಹಾಯ"
        AppLanguage.MR -> "ग्रामीण विमा पॉलिसी आणि दावा मदत"
    }

    fun dialHelplineLabel(lang: AppLanguage): String = when (lang) {
        AppLanguage.EN -> "Dial Helpline"
        AppLanguage.HI -> "हेल्पलाइन डायल करें"
        AppLanguage.TE -> "హెల్ప్‌లైన్ డయల్ చేయండి"
        AppLanguage.TA -> "ஹெல்ப்லைனை அழைக்கவும்"
        AppLanguage.KN -> "ಹೆಲ್ಪ್‌ಲೈನ್ ಡಯಲ್ ಮಾಡಿ"
        AppLanguage.MR -> "हेल्पलाइन डायल करा"
    }

    fun dialHelplineSubLabel(lang: AppLanguage): String = when (lang) {
        AppLanguage.EN -> "Voice AI Agent in English • Free Guidance"
        AppLanguage.HI -> "हिन्दी में AI वॉइस एजेंट • नि:शुल्क सहायता"
        AppLanguage.TE -> "తెలుగులో AI వాయిస్ ఏజెంట్ • ఉచిత సహాయం"
        AppLanguage.TA -> "தமிழில் AI குரல் உதவியாளர் • இலவச வழிகாட்டுதல்"
        AppLanguage.KN -> "ಕನ್ನಡದಲ್ಲಿ AI ಧ್ವನಿ ಸಹಾಯಕ • ಉಚಿತ ಮಾರ್ಗದರ್ಶನ"
        AppLanguage.MR -> "मराठीत AI व्हॉइस एजंट • मोफत मार्गदर्शन"
    }

    fun recentDocumentsTitle(lang: AppLanguage): String = when (lang) {
        AppLanguage.EN -> "Recent Documents"
        AppLanguage.HI -> "हाल के दस्तावेज़"
        AppLanguage.TE -> "ఇటీవలి పత్రాలు"
        AppLanguage.TA -> "சமீபத்திய ஆவணங்கள்"
        AppLanguage.KN -> "ಇತ್ತೀಚಿನ ದಾಖಲೆಗಳು"
        AppLanguage.MR -> "अलीकडील कागदपत्रे"
    }

    fun viewAllLabel(lang: AppLanguage): String = when (lang) {
        AppLanguage.EN -> "View All"
        AppLanguage.HI -> "सभी देखें"
        AppLanguage.TE -> "అన్నీ చూడండి"
        AppLanguage.TA -> "அனைத்தையும் பார்"
        AppLanguage.KN -> "ಎಲ್ಲವನ್ನೂ ನೋಡಿ"
        AppLanguage.MR -> "सर्व पहा"
    }

    fun generatePacketLabel(lang: AppLanguage): String = when (lang) {
        AppLanguage.EN -> "Generate Packet"
        AppLanguage.HI -> "पैकेट बनाएं"
        AppLanguage.TE -> "ప్యాకెట్ తయారు చేయండి"
        AppLanguage.TA -> "ஆவணம் உருவாக்கு"
        AppLanguage.KN -> "ಪ್ಯಾಕೆಟ್ ರಚಿಸಿ"
        AppLanguage.MR -> "पॅकेट तयार करा"
    }

    fun hardRuleBannerShort(lang: AppLanguage): String = when (lang) {
        AppLanguage.EN -> "We never sell or recommend policies, approve claims, or promise payouts. Emergencies: call 112 or 108."
        AppLanguage.HI -> "हम कभी बीमा बेचते, सुझाते, क्लेम पास या रकम तय नहीं करते। आपातकाल में 112 या 108 कॉल करें।"
        AppLanguage.TE -> "మేము బీమా అమ్మము, సిఫార్సు చేయము లేదా క్లెయిమ్ ఆమోదించము. అత్యవసరంలో 112 లేదా 108 కు కాల్ చేయండి."
        AppLanguage.TA -> "நாங்கள் காப்பீடு விற்கவோ, பரிந்துரைக்கவோ அல்லது தொகை உறுதியளிக்கவோ மாட்டோம். அவசரத்திற்கு 112 / 108 அழைக்கவும்."
        AppLanguage.KN -> "ನಾವು ವಿಮೆಯನ್ನು ಮಾರುವುದಿಲ್ಲ, ಶಿಫಾರಸು ಮಾಡುವುದಿಲ್ಲ ಅಥವಾ ಹಣದ ಭರವಸೆ ನೀಡುವುದಿಲ್ಲ. ತುರ್ತು ಪರಿಸ್ಥಿತಿಗೆ 112 / 108 ಕರೆ ಮಾಡಿ."
        AppLanguage.MR -> "आम्ही विमा विकत नाही, सुचवत नाही किंवा दाव्याची रक्कम हमी देत नाही. आपत्कालीन स्थितीत 112 किंवा 108 वर कॉल करा."
    }

    fun profileTitle(lang: AppLanguage): String = when (lang) {
        AppLanguage.EN -> "My Profile & Policy Details"
        AppLanguage.HI -> "मेरी प्रोफ़ाइल व पॉलिसी विवरण"
        AppLanguage.TE -> "నా ప్రొఫైల్ & పాలసీ వివరాలు"
        AppLanguage.TA -> "என் சுயவிவரம் & காப்பீட்டு விவரங்கள்"
        AppLanguage.KN -> "ನನ್ನ ಪ್ರೊಫೈಲ್ ಮತ್ತು ವಿಮಾ ವಿವರಗಳು"
        AppLanguage.MR -> "माझे प्रोफाइल आणि पॉलिसी तपशील"
    }

    fun saveDetailsLabel(lang: AppLanguage): String = when (lang) {
        AppLanguage.EN -> "Save & Update Details"
        AppLanguage.HI -> "विवरण सहेजें और अपडेट करें"
        AppLanguage.TE -> "వివరాలు సేవ్ చేసి అప్‌డేట్ చేయండి"
        AppLanguage.TA -> "விவரங்களைச் சேமி & புதுப்பி"
        AppLanguage.KN -> "ವಿವರಗಳನ್ನು ಉಳಿಸಿ ಮತ್ತು ನವೀಕರಿಸಿ"
        AppLanguage.MR -> "तपशील जतन करा आणि अपडेट करा"
    }

    fun chatbotTitle(lang: AppLanguage): String = when (lang) {
        AppLanguage.EN -> "Bima Saathi Assistant"
        AppLanguage.HI -> "बीमा साथी चैट सहायक"
        AppLanguage.TE -> "బీమా సాథీ సహాయకుడు"
        AppLanguage.TA -> "பீமா சாத்தி உதவியாளர்"
        AppLanguage.KN -> "ಬೀಮಾ ಸಾಥಿ ಸಹಾಯಕ"
        AppLanguage.MR -> "विमा साथी चॅट मदतनीस"
    }

    fun chatbotPlaceholder(lang: AppLanguage): String = when (lang) {
        AppLanguage.EN -> "Message Bima Saathi..."
        AppLanguage.HI -> "बीमा साथी को संदेश लिखें..."
        AppLanguage.TE -> "బీమా సాథీకి సందేశం రాయండి..."
        AppLanguage.TA -> "பீமா சாத்திக்கு செய்தி எழுதுங்கள்..."
        AppLanguage.KN -> "ಬೀಮಾ ಸಾಥಿಗೆ ಸಂದೇಶ ಬರೆಯಿರಿ..."
        AppLanguage.MR -> "विमा साथीला संदेश लिहा..."
    }

    fun chatbotWelcome(lang: AppLanguage): String = when (lang) {
        AppLanguage.EN -> "Namaste! I am Bima Saathi, your personal insurance advisor. Ask me about policies, claim eligibility, required documents, or attach a photo of your policy paper to get started."
        AppLanguage.HI -> "नमस्ते! मैं बीमा साथी हूँ, आपका व्यक्तिगत बीमा सलाहकार। पॉलिसियों, क्लेम पात्रता, आवश्यक कागज़ात के बारे में पूछें या अपनी पॉलिसी की फोटो अपलोड करें।"
        AppLanguage.TE -> "నమస్కారం! నేను బీమా సాథీ, మీ వ్యక్తిగత బీమా సలహాదారుని. పాలసీలు, క్లెయిమ్ అర్హత, అవసరమైన పత్రాల గురించి అడగండి లేదా మీ పాలసీ ఫోటోను అప్‌లోడ్ చేయండి."
        AppLanguage.TA -> "வணக்கம்! நான் பீமா சாத்தி, உங்கள் தனிப்பட்ட காப்பீட்டு ஆலோசகர். பாலிசிகள், கோரிக்கை தகுதி, தேவையான ஆவணங்கள் பற்றி கேளுங்கள் அல்லது உங்கள் பாலிசி புகைப்படத்தைப் பதிவேற்றுங்கள்."
        AppLanguage.KN -> "ನಮಸ್ಕಾರ! ನಾನು ಬೀಮಾ ಸಾಥಿ, ನಿಮ್ಮ ವೈಯಕ್ತಿಕ ವಿಮಾ ಸಲಹೆಗಾರ. ಪಾಲಿಸಿಗಳು, ಕ್ಲೈಮ್ ಅರ್ಹತೆ, ಅಗತ್ಯ ದಾಖಲೆಗಳ ಬಗ್ಗೆ ಕೇಳಿ ಅಥವಾ ನಿಮ್ಮ ಪಾಲಿಸಿ ಫೋಟೋವನ್ನು ಅಪ್‌ಲೋಡ್ ಮಾಡಿ."
        AppLanguage.MR -> "नमस्कार! मी विमा साथी आहे, तुमचा वैयक्तिक विमा सल्लागार. पॉलिसी, क्लेम पात्रता, आवश्यक कागदपत्रांबद्दल विचारा किंवा तुमच्या पॉलिसीचा फोटो अपलोड करा."
    }

    fun chooseLanguageHeader(lang: AppLanguage): String = when (lang) {
        AppLanguage.EN -> "Choose your language"
        AppLanguage.HI -> "अपनी भाषा चुनें"
        AppLanguage.TE -> "మీ భాషను ఎంచుకోండి"
        AppLanguage.TA -> "உங்கள் மொழியைத் தேர்ந்தெடுக்கவும்"
        AppLanguage.KN -> "ನಿಮ್ಮ ಭಾಷೆಯನ್ನು ಆಯ್ಕೆಮಾಡಿ"
        AppLanguage.MR -> "तुमची भाषा निवडा"
    }

    fun continueLabel(lang: AppLanguage): String = when (lang) {
        AppLanguage.EN -> "Continue"
        AppLanguage.HI -> "आगे बढ़ें"
        AppLanguage.TE -> "కొనసాగండి"
        AppLanguage.TA -> "தொடரவும்"
        AppLanguage.KN -> "ಮುಂದುವರಿಸಿ"
        AppLanguage.MR -> "पुढे जा"
    }

    fun languageSwitchedNotice(lang: AppLanguage): String = when (lang) {
        AppLanguage.EN -> "Language switched to English. From now on, I will assist you strictly in English."
        AppLanguage.HI -> "भाषा हिन्दी में बदल दी गई है। अब से मैं केवल सरल हिन्दी में सहायता करूंगा।"
        AppLanguage.TE -> "భాష తెలుగులోకి మార్చబడింది. ఇకపై నేను కేవలం తెలుగులో మాత్రమే సహాయం చేస్తాను."
        AppLanguage.TA -> "மொழி தமிழுக்கு மாற்றப்பட்டது. இனி நான் தமிழில் மட்டுமே உதவுவேன்."
        AppLanguage.KN -> "ಭಾಷೆಯನ್ನು ಕನ್ನಡಕ್ಕೆ ಬದಲಾಯಿಸಲಾಗಿದೆ. ಇನ್ನು ಮುಂದೆ ನಾನು ಕನ್ನಡದಲ್ಲಿಯೇ ಸಹಾಯ ಮಾಡುತ್ತೇನೆ."
        AppLanguage.MR -> "भाषा मराठीत बदलली आहे. आतापासून मी फक्त मराठीतूनच मदत करेन."
    }

    // Home extras
    fun resumeDroppedCallLabel(lang: AppLanguage): String = when (lang) {
        AppLanguage.EN -> "Resume previous dropped call"
        AppLanguage.HI -> "पिछली कटी हुई कॉल जारी रखें"
        AppLanguage.TE -> "మునుపటి ఆగిపోయిన కాల్‌ను కొనసాగించండి"
        AppLanguage.TA -> "முந்தைய துண்டிக்கப்பட்ட அழைப்பைத் தொடரவும்"
        AppLanguage.KN -> "ಹಿಂದಿನ ಕಡಿತಗೊಂಡ ಕರೆಯನ್ನು ಮುಂದುವರಿಸಿ"
        AppLanguage.MR -> "मागील खंडित झालेला कॉल सुरू ठेवा"
    }

    fun noDocsYetLabel(lang: AppLanguage): String = when (lang) {
        AppLanguage.EN -> "No documents generated yet. Tap View All to generate your first claim packet."
        AppLanguage.HI -> "अभी कोई दस्तावेज़ नहीं बना है। पहला क्लेम पैकेट बनाने के लिए 'सभी देखें' दबाएं।"
        AppLanguage.TE -> "ఇంకా పత్రాలు తయారు కాలేదు. మొదటి క్లెయిమ్ ప్యాకెట్ కోసం 'అన్నీ చూడండి' నొక్కండి."
        AppLanguage.TA -> "இதுவரை ஆவணங்கள் இல்லை. 'அனைத்தையும் பார்' அழுத்தி உருவாக்கவும்."
        AppLanguage.KN -> "ಇನ್ನೂ ದಾಖಲೆಗಳನ್ನು ರಚಿಸಲಾಗಿಲ್ಲ. ಮೊದಲ ಪ್ಯಾಕೆಟ್ ರಚಿಸಲು 'ಎಲ್ಲವನ್ನೂ ನೋಡಿ' ಒತ್ತಿರಿ."
        AppLanguage.MR -> "अद्याप कागदपत्रे तयार नाहीत. पहिले पॅकेट तयार करण्यासाठी 'सर्व पहा' दाबा."
    }

    // Profile Sheet
    fun personalAadhaarHeader(lang: AppLanguage): String = when (lang) {
        AppLanguage.EN -> "Policyholder & Aadhaar Details"
        AppLanguage.HI -> "पॉलिसीधारक और आधार विवरण"
        AppLanguage.TE -> "పాలసీదారు & ఆధార్ వివరాలు"
        AppLanguage.TA -> "பாலிசிதாரர் & ஆதார் விவரங்கள்"
        AppLanguage.KN -> "ಪಾಲಿಸಿದಾರ ಮತ್ತು ಆಧಾರ್ ವಿವರಗಳು"
        AppLanguage.MR -> "पॉलिसीधारक आणि आधार तपशील"
    }

    fun fullNameLabel(lang: AppLanguage): String = when (lang) {
        AppLanguage.EN -> "Full Name"
        AppLanguage.HI -> "पूरा नाम"
        AppLanguage.TE -> "పూర్తి పేరు"
        AppLanguage.TA -> "முழு பெயர்"
        AppLanguage.KN -> "ಪೂರ್ಣ ಹೆಸರು"
        AppLanguage.MR -> "पूर्ण नाव"
    }

    fun villageLabel(lang: AppLanguage): String = when (lang) {
        AppLanguage.EN -> "Village"
        AppLanguage.HI -> "गाँव"
        AppLanguage.TE -> "గ్రామం"
        AppLanguage.TA -> "கிராமம்"
        AppLanguage.KN -> "ಗ್ರಾಮ"
        AppLanguage.MR -> "गाव"
    }

    fun districtLabel(lang: AppLanguage): String = when (lang) {
        AppLanguage.EN -> "District"
        AppLanguage.HI -> "ज़िला"
        AppLanguage.TE -> "జిల్లా"
        AppLanguage.TA -> "மாவட்டம்"
        AppLanguage.KN -> "ಜಿಲ್ಲೆ"
        AppLanguage.MR -> "जिल्हा"
    }

    fun aadhaarLabel(lang: AppLanguage): String = when (lang) {
        AppLanguage.EN -> "Aadhaar Number (12 digits)"
        AppLanguage.HI -> "आधार नंबर (12 अंक)"
        AppLanguage.TE -> "ఆధార్ నంబర్ (12 అంకెలు)"
        AppLanguage.TA -> "ஆதார் எண் (12 இலக்கங்கள்)"
        AppLanguage.KN -> "ಆಧಾರ್ ಸಂಖ್ಯೆ (12 ಅಂಕಿಗಳು)"
        AppLanguage.MR -> "आधार क्रमांक (12 अंक)"
    }

    fun aadhaarMaskedHint(lang: AppLanguage, masked: String): String = when (lang) {
        AppLanguage.EN -> "Displayed masked as $masked"
        AppLanguage.HI -> "सुरक्षित रूप से $masked दिखेगा"
        AppLanguage.TE -> "సురక్షితంగా $masked గా కనిపిస్తుంది"
        AppLanguage.TA -> "பாதுகாப்பாக $masked எனக் காட்டப்படும்"
        AppLanguage.KN -> "ಸುರಕ್ಷಿತವಾಗಿ $masked ಎಂದು ತೋರಿಸಲಾಗುತ್ತದೆ"
        AppLanguage.MR -> "सुरक्षितपणे $masked असे दिसेल"
    }

    fun aadhaarMobileLabel(lang: AppLanguage): String = when (lang) {
        AppLanguage.EN -> "Aadhaar-linked Mobile Number"
        AppLanguage.HI -> "आधार से जुड़ा मोबाइल नंबर"
        AppLanguage.TE -> "ఆధార్‌తో లింక్ అయిన మొబైల్ నంబర్"
        AppLanguage.TA -> "ஆதாருடன் இணைக்கப்பட்ட மொபைல் எண்"
        AppLanguage.KN -> "ಆಧಾರ್‌ಗೆ ಲಿಂಕ್ ಆದ ಮೊಬೈಲ್ ಸಂಖ್ಯೆ"
        AppLanguage.MR -> "आधारशी जोडलेला मोबाइल नंबर"
    }

    fun insurancePolicyHeader(lang: AppLanguage): String = when (lang) {
        AppLanguage.EN -> "Insurance & Policy Information"
        AppLanguage.HI -> "बीमा कंपनी और पॉलिसी जानकारी"
        AppLanguage.TE -> "బీమా సంస్థ & పాలసీ సమాచారం"
        AppLanguage.TA -> "காப்பீட்டு நிறுவனம் & பாலிசி தகவல்"
        AppLanguage.KN -> "ವಿಮಾ ಸಂಸ್ಥೆ ಮತ್ತು ಪಾಲಿಸಿ ಮಾಹಿತಿ"
        AppLanguage.MR -> "विमा कंपनी आणि पॉलिसी माहिती"
    }

    fun insuranceProviderLabel(lang: AppLanguage): String = when (lang) {
        AppLanguage.EN -> "Insurance Provider Name"
        AppLanguage.HI -> "बीमा कंपनी का नाम"
        AppLanguage.TE -> "బీమా సంస్థ పేరు"
        AppLanguage.TA -> "காப்பீட்டு நிறுவனத்தின் பெயர்"
        AppLanguage.KN -> "ವಿಮಾ ಸಂಸ್ಥೆಯ ಹೆಸರು"
        AppLanguage.MR -> "विमा कंपनीचे नाव"
    }

    fun policyTypeLabel(lang: AppLanguage): String = when (lang) {
        AppLanguage.EN -> "Policy Type (e.g. PMFBY, PMJJBY, Health)"
        AppLanguage.HI -> "पॉलिसी का प्रकार (जैसे PMFBY, PMJJBY, स्वास्थ्य)"
        AppLanguage.TE -> "పాలసీ రకం (ఉదా. PMFBY, PMJJBY, ఆరోగ్య)"
        AppLanguage.TA -> "பாலிசி வகை (எ.கா. PMFBY, PMJJBY, ஆரோக்கியம்)"
        AppLanguage.KN -> "ಪಾಲಿಸಿ ಪ್ರಕಾರ (ಉದಾ. PMFBY, PMJJBY, ಆರೋಗ್ಯ)"
        AppLanguage.MR -> "पॉलिसी प्रकार (उदा. PMFBY, PMJJBY, आरोग्य)"
    }

    fun policyNumberLabel(lang: AppLanguage): String = when (lang) {
        AppLanguage.EN -> "Policy Number"
        AppLanguage.HI -> "पॉलिसी नंबर"
        AppLanguage.TE -> "పాలసీ నంబర్"
        AppLanguage.TA -> "பாலிசி எண்"
        AppLanguage.KN -> "ಪಾಲಿಸಿ ಸಂಖ್ಯೆ"
        AppLanguage.MR -> "पॉलिसी क्रमांक"
    }

    fun firebaseSyncHeader(lang: AppLanguage): String = when (lang) {
        AppLanguage.EN -> "Firebase Cloud Sync (Optional)"
        AppLanguage.HI -> "Firebase क्लाउड सिंक (वैकल्पिक)"
        AppLanguage.TE -> "Firebase క్లౌడ్ సింక్ (ఐచ్ఛికం)"
        AppLanguage.TA -> "Firebase கிளவுட் ஒத்திசைவு (விருப்பம்)"
        AppLanguage.KN -> "Firebase ಕ್ಲೌಡ್ ಸಿಂಕ್ (ಐಚ್ಛಿಕ)"
        AppLanguage.MR -> "Firebase क्लाउड सिंक (ऐच्छिक)"
    }

    fun firebaseOfflineDesc(lang: AppLanguage): String = when (lang) {
        AppLanguage.EN -> "Your details stay saved offline on this device with zero login needed. Sign in here anytime to back up & sync everything to Firebase Cloud Firestore."
        AppLanguage.HI -> "आपकी जानकारी बिना लॉगिन के इस फ़ोन में सुरक्षित रहती है। बैकअप और क्लाउड सिंक के लिए कभी भी यहाँ साइन इन करें।"
        AppLanguage.TE -> "లాగిన్ లేకుండానే మీ వివరాలు ఈ ఫోన్‌లో సురక్షితంగా ఉంటాయి. క్లౌడ్ బ్యాకప్ కోసం ఎప్పుడైనా ఇక్కడ సైన్ ఇన్ చేయండి."
        AppLanguage.TA -> "உள்நுழைவு இல்லாமல் உங்கள் விவரங்கள் இந்த சாதனத்தில் சேமிக்கப்படும். கிளவுட் காப்புப்பிரதிக்கு இங்கே உள்நுழையலாம்."
        AppLanguage.KN -> "ಲಾಗಿನ್ ಇಲ್ಲದೆಯೇ ನಿಮ್ಮ ವಿವರಗಳು ಈ ಸಾಧನದಲ್ಲಿ ಸುರಕ್ಷಿತವಾಗಿರುತ್ತವೆ. ಕ್ಲೌಡ್ ಬ್ಯಾಕಪ್‌ಗಾಗಿ ಯಾವಾಗ ಬೇಕಾದರೂ ಸೈನ್ ಇನ್ ಮಾಡಿ."
        AppLanguage.MR -> "लॉगिनशिवाय तुमची माहिती या फोनवर सुरक्षित राहते. क्लाउड बॅकअपसाठी तुम्ही कधीही येथे साइन इन करू शकता."
    }

    fun connectFirebaseButtonLabel(lang: AppLanguage, isConnected: Boolean): String = if (isConnected) {
        when (lang) {
            AppLanguage.EN -> "Sync Now to Firebase"
            AppLanguage.HI -> "अभी Firebase सिंक करें"
            AppLanguage.TE -> "ఇప్పుడే Firebase కు సింಕ್ చేయండి"
            AppLanguage.TA -> "இப்போது Firebase-இல் ஒத்திசை"
            AppLanguage.KN -> "ಈಗ Firebase ಗೆ ಸಿಂಕ್ ಮಾಡಿ"
            AppLanguage.MR -> "आता Firebase वर सिंक करा"
        }
    } else {
        when (lang) {
            AppLanguage.EN -> "Connect & Sync to Firebase"
            AppLanguage.HI -> "Firebase से जोड़ें और सिंक करें"
            AppLanguage.TE -> "Firebase కు కనెక్ట్ చేసి సింక్ చేయండి"
            AppLanguage.TA -> "Firebase உடன் இணை & ஒத்திசை"
            AppLanguage.KN -> "Firebase ಗೆ ಸಂಪರ್ಕಿಸಿ ಮತ್ತು ಸಿಂಕ್ ಮಾಡಿ"
            AppLanguage.MR -> "Firebase शी जोडा आणि सिंक करा"
        }
    }

    fun disconnectLabel(lang: AppLanguage): String = when (lang) {
        AppLanguage.EN -> "Disconnect"
        AppLanguage.HI -> "हटाएं"
        AppLanguage.TE -> "డిస్‌కనెక్ట్"
        AppLanguage.TA -> "துண்டி"
        AppLanguage.KN -> "ಸಂಪರ್ಕ ಕಡಿತ"
        AppLanguage.MR -> "डिस्कनेक्ट"
    }

    // Chatbot Sheet
    fun chatbotSubtitle(lang: AppLanguage): String = when (lang) {
        AppLanguage.EN -> "Gemini Live + Gov Portal Web Scraper • English"
        AppLanguage.HI -> "Gemini और सरकारी पोर्टल लाइव खोज • हिन्दी"
        AppLanguage.TE -> "Gemini & ప్రభుత్వ పోర్టల్ లైవ్ శోధన • తెలుగు"
        AppLanguage.TA -> "Gemini & அரசு இணையதள நேரடித் தேடல் • தமிழ்"
        AppLanguage.KN -> "Gemini ಮತ್ತು ಸರ್ಕಾರಿ ಪೋರ್ಟಲ್ ಲೈವ್ ಹುಡುಕಾಟ • ಕನ್ನಡ"
        AppLanguage.MR -> "Gemini आणि सरकारी पोर्टल थेट शोध • मराठी"
    }

    fun chatbotQuickPrompts(lang: AppLanguage): List<String> = when (lang) {
        AppLanguage.EN -> listOf(
            "PMFBY crop 72-hour loss documents",
            "PMJJBY death claim rules",
            "Ayushman PM-JAY cashless hospital",
            "Livestock claim & post-mortem",
            "Lost insurance policy duplicate copy"
        )
        AppLanguage.HI -> listOf(
            "PMFBY फसल नुकसान 72 घंटे के कागज़",
            "PMJJBY जीवन बीमा क्लेम नियम",
            "आयुष्मान PM-JAY कैशलेस इलाज",
            "पशु बीमा क्लेम और पोस्टमार्टम",
            "खोई हुई पॉलिसी की दूसरी कॉपी"
        )
        AppLanguage.TE -> listOf(
            "PMFBY పంట నష్టం 72 గంటల పత్రాలు",
            "PMJJBY మరణ క్లెయిమ్ నియమాలు",
            "ఆయుష్మాన్ PM-JAY క్యాష్‌లెస్ ఆసుపత్రి",
            "పశు బీమా క్లెయిమ్ & పోస్ట్‌మార్టం",
            "పోయిన పాలసీ డూప్లికేట్ కాపీ"
        )
        AppLanguage.TA -> listOf(
            "PMFBY பயிர் இழப்பு 72 மணி ஆவணங்கள்",
            "PMJJBY ஆயுள் காப்பீடு கோரிக்கை",
            "ஆயுஷ்மான் PM-JAY பணமில்லா சிகிச்சை",
            "கால்நடை காப்பீடு & பிரேத பரிசோதனை",
            "தொலைந்த பாலிசி நகல் பெறுவது"
        )
        AppLanguage.KN -> listOf(
            "PMFBY ಬೆಳೆ ನಷ್ಟ 72 ಗಂಟೆ ದಾಖಲೆಗಳು",
            "PMJJBY ಜೀವ ವಿಮೆ ಕ್ಲೈಮ್ ನಿಯಮ",
            "ಆಯುಷ್ಮಾನ್ PM-JAY ನಗದು ರಹಿತ ಚಿಕಿತ್ಸೆ",
            "ಜಾನುವಾರು ವಿಮೆ ಮತ್ತು ಮರಣೋತ್ತರ ವರದಿ",
            "ಕಳೆದುಹೋದ ಪಾಲಿಸಿ ನಕಲು ಪ್ರತಿ"
        )
        AppLanguage.MR -> listOf(
            "PMFBY पीक नुकसान 72 तास कागदपत्रे",
            "PMJJBY मृत्यू दावा नियम",
            "आयुष्मान PM-JAY कॅशलेस उपचार",
            "पशु विमा दावा व शवविच्छेदन",
            "हरवलेल्या पॉलिसीची दुसरी प्रत"
        )
    }

    fun liveSourcesLabel(lang: AppLanguage): String = when (lang) {
        AppLanguage.EN -> "Live Sources Verified:"
        AppLanguage.HI -> "सत्यापित सरकारी स्रोत:"
        AppLanguage.TE -> "ధృవీకరించిన ప్రభుత్వ వనరులు:"
        AppLanguage.TA -> "சரிபார்க்கப்பட்ட அரசு ஆதாரங்கள்:"
        AppLanguage.KN -> "ಪರಿಶೀಲಿಸಿದ ಸರ್ಕಾರಿ ಮೂಲಗಳು:"
        AppLanguage.MR -> "पडताळलेले सरकारी स्रोत:"
    }

    // Documents Vault & Actions
    fun documentsAndSupportTitle(lang: AppLanguage): String = when (lang) {
        AppLanguage.EN -> "Documents & Support"
        AppLanguage.HI -> "दस्तावेज़ और सहायता केंद्र"
        AppLanguage.TE -> "పత్రాలు & సహాయ కేంద్రం"
        AppLanguage.TA -> "ஆவணங்கள் & உதவி மையம்"
        AppLanguage.KN -> "ದಾಖಲೆಗಳು ಮತ್ತು ಸಹಾಯ ಕೇಂದ್ರ"
        AppLanguage.MR -> "कागदपत्रे आणि मदत केंद्र"
    }

    fun allGeneratedDocsHeader(lang: AppLanguage, count: Int): String = when (lang) {
        AppLanguage.EN -> "All Generated Documents ($count)"
        AppLanguage.HI -> "सभी तैयार दस्तावेज़ ($count)"
        AppLanguage.TE -> "తయారు చేసిన అన్ని పత్రాలు ($count)"
        AppLanguage.TA -> "உருவாக்கப்பட்ட ஆவணங்கள் ($count)"
        AppLanguage.KN -> "ಎಲ್ಲಾ ರಚಿಸಿದ ದಾಖಲೆಗಳು ($count)"
        AppLanguage.MR -> "सर्व तयार केलेली कागदपत्रे ($count)"
    }

    fun filterAllLabel(lang: AppLanguage): String = when (lang) {
        AppLanguage.EN -> "All"
        AppLanguage.HI -> "सभी"
        AppLanguage.TE -> "అన్నీ"
        AppLanguage.TA -> "அனைத்தும்"
        AppLanguage.KN -> "ಎಲ್ಲಾ"
        AppLanguage.MR -> "सर्व"
    }

    fun filterApprovedLabel(lang: AppLanguage): String = when (lang) {
        AppLanguage.EN -> "Helper Approved"
        AppLanguage.HI -> "सहायक स्वीकृत"
        AppLanguage.TE -> "సహాయకుల ఆమోదం"
        AppLanguage.TA -> "உதவியாளர் ஒப்புதல்"
        AppLanguage.KN -> "ಸಹಾಯಕರ ಅನುಮೋದನೆ"
        AppLanguage.MR -> "मदतनीस मंजूर"
    }

    fun filterDraftLabel(lang: AppLanguage): String = when (lang) {
        AppLanguage.EN -> "Draft"
        AppLanguage.HI -> "ड्राफ्ट"
        AppLanguage.TE -> "డ్రాఫ్ట్"
        AppLanguage.TA -> "வரைவு"
        AppLanguage.KN -> "ಕರಡು"
        AppLanguage.MR -> "मसुदा"
    }

    fun helperModulesHeader(lang: AppLanguage): String = when (lang) {
        AppLanguage.EN -> "Helper & Claim Support Modules"
        AppLanguage.HI -> "सहायक और क्लेम सहायता अनुभाग"
        AppLanguage.TE -> "సహాయకుడు & క్లెయిమ్ సహాయ విభాగాలు"
        AppLanguage.TA -> "உதவியாளர் & கோரிக்கை பிரிவுகள்"
        AppLanguage.KN -> "ಸಹಾಯಕ ಮತ್ತು ಕ್ಲೈಮ್ ವಿಭಾಗಗಳು"
        AppLanguage.MR -> "मदतनीस आणि दावा मदत विभाग"
    }

    fun moduleLabel(routeName: String, lang: AppLanguage): String = when (routeName) {
        "HOME" -> when (lang) {
            AppLanguage.EN -> "Home"
            AppLanguage.HI -> "होम"
            AppLanguage.TE -> "హోమ్"
            AppLanguage.TA -> "முகப்பு"
            AppLanguage.KN -> "ಹೋಮ್"
            AppLanguage.MR -> "होम"
        }
        "SMS" -> when (lang) {
            AppLanguage.EN -> "Demo SMS"
            AppLanguage.HI -> "डेमो SMS"
            AppLanguage.TE -> "డెమో SMS"
            AppLanguage.TA -> "டெமோ SMS"
            AppLanguage.KN -> "ಡೆಮೊ SMS"
            AppLanguage.MR -> "डेमो SMS"
        }
        "FAMILIES" -> when (lang) {
            AppLanguage.EN -> "Families & Policy Scan"
            AppLanguage.HI -> "परिवार व पॉलिसी स्कैन"
            AppLanguage.TE -> "కుటుంబాలు & పాలసీ స్కాన్"
            AppLanguage.TA -> "குடும்பம் & பாலிசி ஸ்கேன்"
            AppLanguage.KN -> "ಕುಟುಂಬಗಳು & ಪಾಲಿಸಿ ಸ್ಕ್ಯಾನ್"
            AppLanguage.MR -> "कुटुंब व पॉलिसी स्कॅन"
        }
        "HELPER" -> when (lang) {
            AppLanguage.EN -> "NGO Helper"
            AppLanguage.HI -> "NGO मददगार"
            AppLanguage.TE -> "NGO సహాయకుడు"
            AppLanguage.TA -> "NGO உதவியாளர்"
            AppLanguage.KN -> "NGO ಸಹಾಯಕ"
            AppLanguage.MR -> "NGO मदतनीस"
        }
        "VERIFIER" -> when (lang) {
            AppLanguage.EN -> "Vet / Verifier"
            AppLanguage.HI -> "पशु चिकित्सक / जांच"
            AppLanguage.TE -> "పశు వైద్యుడు / తనిఖీ"
            AppLanguage.TA -> "மருத்துவர் / சரிபார்ப்பாளர்"
            AppLanguage.KN -> "ಪಶು ವೈದ್ಯ / ಪರಿಶೀಲಕ"
            AppLanguage.MR -> "पशुवैद्यकीय / तपासणी"
        }
        "CHECKLISTS" -> when (lang) {
            AppLanguage.EN -> "Checklists (A–K)"
            AppLanguage.HI -> "चेकलिस्ट (A–K)"
            AppLanguage.TE -> "చెక్‌లిస్ట్‌లు (A–K)"
            AppLanguage.TA -> "சரிபார்ப்பு பட்டியல் (A–K)"
            AppLanguage.KN -> "ಚೆಕ್‌ಲಿಸ್ಟ್ (A–K)"
            AppLanguage.MR -> "चेकलिस्ट (A–K)"
        }
        "CASE" -> when (lang) {
            AppLanguage.EN -> "Open"
            AppLanguage.HI -> "खोलें"
            AppLanguage.TE -> "తెరవండి"
            AppLanguage.TA -> "திற"
            AppLanguage.KN -> "ತೆರೆಯಿರಿ"
            AppLanguage.MR -> "उघडा"
        }
        else -> when (lang) {
            AppLanguage.EN -> "About"
            AppLanguage.HI -> "हमारे बारे में"
            AppLanguage.TE -> "గురించి"
            AppLanguage.TA -> "பற்றி"
            AppLanguage.KN -> "ಬಗ್ಗೆ"
            AppLanguage.MR -> "माहिती"
        }
    }

    fun printLabel(lang: AppLanguage): String = when (lang) {
        AppLanguage.EN -> "Print"
        AppLanguage.HI -> "प्रिंट"
        AppLanguage.TE -> "ప్రింట్"
        AppLanguage.TA -> "அச்சிடு"
        AppLanguage.KN -> "ಪ್ರಿಂಟ್"
        AppLanguage.MR -> "प्रिंट"
    }

    fun shareLabel(lang: AppLanguage): String = when (lang) {
        AppLanguage.EN -> "Share"
        AppLanguage.HI -> "शेयर"
        AppLanguage.TE -> "షేర్"
        AppLanguage.TA -> "பகிர்"
        AppLanguage.KN -> "ಹಂಚಿಕೊಳ್ಳಿ"
        AppLanguage.MR -> "शेअर"
    }

    fun closeLabel(lang: AppLanguage): String = when (lang) {
        AppLanguage.EN -> "Close"
        AppLanguage.HI -> "बंद करें"
        AppLanguage.TE -> "మూసివేయండి"
        AppLanguage.TA -> "மூடு"
        AppLanguage.KN -> "ಮುಚ್ಚಿ"
        AppLanguage.MR -> "बंद करा"
    }

    // Phone Call Screen
    fun callTopTitle(lang: AppLanguage): String = when (lang) {
        AppLanguage.EN -> "Bima Saathi Voice Helpline"
        AppLanguage.HI -> "बीमा साथी वॉइस हेल्पलाइन"
        AppLanguage.TE -> "బీమా సాథీ వాయిస్ హెల్ప్‌లైన్"
        AppLanguage.TA -> "பீமா சாத்தி குரல் ஹெல்ப்லைன்"
        AppLanguage.KN -> "ಬೀಮಾ ಸಾಥಿ ಧ್ವನಿ ಹೆಲ್ಪ್‌ಲೈನ್"
        AppLanguage.MR -> "विमा साथी व्हॉइस हेल्पलाइन"
    }

    fun demoCallBanner(lang: AppLanguage): String = when (lang) {
        AppLanguage.EN -> "Demo: phone line simulated in app. (State machine & server tools are separated from Gemini Live audio transport.)"
        AppLanguage.HI -> "डेमो: ऐप के अंदर फ़ोन लाइन सिमुलेट की गई है। Gemini Live वॉइस एजेंट हिन्दी में बात करता है।"
        AppLanguage.TE -> "డెమో: యాప్ లోపల ఫోన్ లైన్ సిమ్యులేట్ చేయబడింది. Gemini Live వాయిస్ ఏజెంట్ తెలుగులో మాట్లాడుతుంది."
        AppLanguage.TA -> "டெமோ: ஆப்பில் தொலைபேசி அழைப்பு இணைக்கப்பட்டுள்ளது. Gemini Live குரல் தமிழில் பேசும்."
        AppLanguage.KN -> "ಡೆಮೊ: ಆ್ಯಪ್ ಒಳಗೆ ಫೋನ್ ಕರೆ ಸಿಮ್ಯುಲೇಟ್ ಮಾಡಲಾಗಿದೆ. Gemini Live ಧ್ವನಿ ಕನ್ನಡದಲ್ಲಿ ಮಾತನಾಡುತ್ತದೆ."
        AppLanguage.MR -> "डेमो: अ‍ॅपमध्ये फोन कॉल सिम्युलेट केला आहे. Gemini Live व्हॉइस एजंट मराठीत बोलते."
    }

    fun callConnectedStatus(lang: AppLanguage, active: Boolean): String = if (active) {
        when (lang) {
            AppLanguage.EN -> "Connected • Bima Saathi"
            AppLanguage.HI -> "कनेक्टेड • बीमा साथी"
            AppLanguage.TE -> "కనెక్ట్ అయింది • బీమా సాథీ"
            AppLanguage.TA -> "இணைக்கப்பட்டது • பீமா சாத்தி"
            AppLanguage.KN -> "ಸಂಪರ್ಕಗೊಂಡಿದೆ • ಬೀಮಾ ಸಾಥಿ"
            AppLanguage.MR -> "कनेक्ट केले • विमा साथी"
        }
    } else {
        when (lang) {
            AppLanguage.EN -> "Dialer Ready"
            AppLanguage.HI -> "डायलर तैयार"
            AppLanguage.TE -> "డయలర్ సిద్ధంగా ఉంది"
            AppLanguage.TA -> "அழைக்கத் தயார்"
            AppLanguage.KN -> "ಡಯಲರ್ ಸಿದ್ಧವಾಗಿದೆ"
            AppLanguage.MR -> "डायलर तयार"
        }
    }

    fun callingAnotherPhoneLabel(lang: AppLanguage): String = when (lang) {
        AppLanguage.EN -> "Calling from another phone"
        AppLanguage.HI -> "दूसरे फ़ोन से कॉल कर रहे हैं"
        AppLanguage.TE -> "వేరే ఫోన్ నుండి కాల్ చేస్తున్నారు"
        AppLanguage.TA -> "மற்றொரு போனில் இருந்து அழைப்பு"
        AppLanguage.KN -> "ಬೇರೆ ಫೋನ್‌ನಿಂದ ಕರೆ ಮಾಡಲಾಗುತ್ತಿದೆ"
        AppLanguage.MR -> "दुसऱ्या फोनवरून कॉल करत आहात"
    }

    fun muteButtonLabel(lang: AppLanguage, muted: Boolean): String = if (muted) {
        when (lang) {
            AppLanguage.EN -> "Unmute"
            AppLanguage.HI -> "अनम्यूट"
            AppLanguage.TE -> "అన్‌మ్యూట్"
            AppLanguage.TA -> "ஒலி இயக்கு"
            AppLanguage.KN -> "ಅನ್‌ಮ್ಯೂಟ್"
            AppLanguage.MR -> "अनम्यूट"
        }
    } else {
        when (lang) {
            AppLanguage.EN -> "Mute"
            AppLanguage.HI -> "म्यूट"
            AppLanguage.TE -> "మ్యూట్"
            AppLanguage.TA -> "ஒலி நிறுத்து"
            AppLanguage.KN -> "ಮ್ಯೂಟ್"
            AppLanguage.MR -> "म्यूट"
        }
    }

    fun dropButtonLabel(lang: AppLanguage): String = when (lang) {
        AppLanguage.EN -> "Drop"
        AppLanguage.HI -> "ड्रॉप"
        AppLanguage.TE -> "డ్రాప్"
        AppLanguage.TA -> "துண்டி"
        AppLanguage.KN -> "ಡ್ರಾಪ್"
        AppLanguage.MR -> "ड्रॉप"
    }

    fun hangUpButtonLabel(lang: AppLanguage): String = when (lang) {
        AppLanguage.EN -> "Hang Up"
        AppLanguage.HI -> "कॉल काटें"
        AppLanguage.TE -> "కాల్ ముగించు"
        AppLanguage.TA -> "அழைப்பை முடி"
        AppLanguage.KN -> "ಕರೆ ನಿಲ್ಲಿಸಿ"
        AppLanguage.MR -> "कॉल बंद करा"
    }

    fun liveTranscriptTitle(lang: AppLanguage): String = when (lang) {
        AppLanguage.EN -> "Live Call Transcript"
        AppLanguage.HI -> "लाइव कॉल संवाद"
        AppLanguage.TE -> "లైవ్ కాల్ సంభాషణ"
        AppLanguage.TA -> "நேரலை அழைப்பு உரை"
        AppLanguage.KN -> "ನೇರ ಕರೆ ಸಂಭಾಷಣೆ"
        AppLanguage.MR -> "थेट कॉल संवाद"
    }

    fun quickCommandLabel(cmd: String, lang: AppLanguage): String = when (cmd) {
        "repeat" -> when (lang) {
            AppLanguage.EN -> "Repeat"
            AppLanguage.HI -> "दोहराएं"
            AppLanguage.TE -> "మళ్ళీ చెప్పండి"
            AppLanguage.TA -> "மீண்டும்"
            AppLanguage.KN -> "ಮತ್ತೆ ಹೇಳಿ"
            AppLanguage.MR -> "पुन्हा सांगा"
        }
        "slower" -> when (lang) {
            AppLanguage.EN -> "Slower"
            AppLanguage.HI -> "धीरे बोलें"
            AppLanguage.TE -> "నెమ్మదిగా"
            AppLanguage.TA -> "மெதுவாக"
            AppLanguage.KN -> "ನಿಧಾನವಾಗಿ"
            AppLanguage.MR -> "हळू बोला"
        }
        "go back" -> when (lang) {
            AppLanguage.EN -> "Go Back"
            AppLanguage.HI -> "पीछे जाएं"
            AppLanguage.TE -> "వెనక్కి"
            AppLanguage.TA -> "பின் செல்"
            AppLanguage.KN -> "ಹಿಂದೆ ಹೋಗಿ"
            AppLanguage.MR -> "मागे जा"
        }
        else -> when (lang) {
            AppLanguage.EN -> "0: Person/Helper"
            AppLanguage.HI -> "0: मददगार से बात"
            AppLanguage.TE -> "0: సహాయకుడితో మాట్లాడు"
            AppLanguage.TA -> "0: உதவியாளர்"
            AppLanguage.KN -> "0: ಸಹಾಯಕ"
            AppLanguage.MR -> "0: मदतनीस"
        }
    }

    fun typeReplyHint(lang: AppLanguage): String = when (lang) {
        AppLanguage.EN -> "Type reply / question (Fallback & Sync)"
        AppLanguage.HI -> "अपना जवाब या सवाल लिखें..."
        AppLanguage.TE -> "మీ సమాధానం లేదా ప్రశ్న టైప్ చేయండి..."
        AppLanguage.TA -> "பதில் அல்லது கேள்வியை தட்டச்சு செய்க..."
        AppLanguage.KN -> "ನಿಮ್ಮ ಉತ್ತರ ಅಥವಾ ಪ್ರಶ್ನೆ ಟೈಪ್ ಮಾಡಿ..."
        AppLanguage.MR -> "तुमचे उत्तर किंवा प्रश्न टाइप करा..."
    }

    // ==================== VOICE HELPLINE ENGINE COPY ====================

    fun openingTriLingualGreeting(): String =
        "Namaste, welcome to Bima Saathi by Prashanti Balamandira Trust. " +
            "Press 1 for English. " +
            "हिन्दी के लिए 2 दबाएं। " +
            "తెలుగు కోసం 3 నొక్కండి. " +
            "தமிழ் - 4, ಕನ್ನಡ - 5, मराठी - 6."

    fun selectedLanguageGreeting(lang: AppLanguage): String = when (lang) {
        AppLanguage.EN ->
            "Namaste, welcome to Bima Saathi by Prashanti Balamandira Trust. " +
                "Say 1 or ask any question for insurance policies, benefits, and enrollment process. " +
                "Or say 2 to start an insurance claim."
        AppLanguage.HI ->
            "नमस्ते, प्रशांति बालमंदिरा ट्रस्ट की बीमा साथी वॉइस सेवा में आपका स्वागत है। " +
                "बीमा योजनाओं, फायदों और प्रक्रिया की जानकारी के लिए 1 बोलें या अपना सवाल पूछें। " +
                "या बीमा क्लेम शुरू करने के लिए 2 बोलें।"
        AppLanguage.TE ->
            "నమస్కారం, ప్రశాంతి బాలమందిర ట్రస్ట్ బీమా సాథీ వాయిస్ సహాయానికి స్వాగతం. " +
                "బీమా పాలసీలు, లాభాలు మరియు ప్రక్రియ కోసం 1 చెప్పండి లేదా మీ ప్రశ్న అడగండి. " +
                "లేదా బీమా క్లెయిమ్ ప్రారంభించడానికి 2 చెప్పండి."
        AppLanguage.TA ->
            "வணக்கம், பிரசாந்தி பாலமந்திர அறக்கட்டளையின் பீமா சாத்தி குரல் சேவைக்கு வரவேற்கிறோம். " +
                "காப்பீட்டுத் திட்டங்கள், நன்மைகள் மற்றும் செயல்முறைக்கு 1 என்று சொல்லுங்கள் அல்லது உங்கள் கேள்வியைக் கேளுங்கள். " +
                "அல்லது காப்பீட்டுக் கோரிக்கையைத் தொடங்க 2 என்று சொல்லுங்கள்."
        AppLanguage.KN ->
            "ನಮಸ್ಕಾರ, ಪ್ರಶಾಂತಿ ಬಾಲಮಂದಿರ ಟ್ರಸ್ಟ್‌ನ ಬೀಮಾ ಸಾಥಿ ಧ್ವನಿ ಸೇವೆಗೆ ಸ್ವಾಗತ. " +
                "ವಿಮಾ ಯೋಜನೆಗಳು, ಲಾಭಗಳು ಮತ್ತು ಪ್ರಕ್ರಿಯೆಗಾಗಿ 1 ಎಂದು ಹೇಳಿ ಅಥವಾ ನಿಮ್ಮ ಪ್ರಶ್ನೆ ಕೇಳಿ. " +
                "ಅಥವಾ ವಿಮಾ ಕ್ಲೈಮ್ ಪ್ರಾರಂಭಿಸಲು 2 ಎಂದು ಹೇಳಿ."
        AppLanguage.MR ->
            "नमस्कार, प्रशांती बालमंदिरा ट्रस्टच्या विमा साथी व्हॉइस सेवेत तुमचे स्वागत आहे. " +
                "विमा योजना, फायदे आणि प्रक्रियेसाठी 1 बोला किंवा तुमचा प्रश्न विचारा. " +
                "किंवा विमा दावा सुरू करण्यासाठी 2 बोला."
    }

    fun mainMenuPrompt(lang: AppLanguage): String = when (lang) {
        AppLanguage.EN ->
            "You chose English. Press 1 for general insurance questions. " +
                "Press 2 for claims or your saved policy. Press 0 anytime to talk to an NGO helper."
        AppLanguage.HI ->
            "आपने हिन्दी चुनी है। सामान्य बीमा जानकारी के लिए 1 दबाएं। " +
                "अपने क्लेम या पॉलिसी के लिए 2 दबाएं। मददगार से बात करने के लिए कभी भी 0 दबाएं।"
        AppLanguage.TE ->
            "మీరు తెలుగు ఎంచుకున్నారు. సాధారణ బీమా ప్రశ్నల కోసం 1 నొక్కండి. " +
                "మీ క్లెయిమ్ లేదా పాలసీ కోసం 2 నొక్కండి. NGO సహాయకుడితో మాట్లాడటానికి ఎప్పుడైనా 0 నొక్కండి."
        AppLanguage.TA ->
            "நீங்கள் தமிழைத் தேர்ந்தெடுத்துள்ளீர்கள். பொதுவான காப்பீட்டு கேள்விகளுக்கு 1 அழுத்தவும். " +
                "உங்கள் கோரிக்கை அல்லது பாலிசிக்கு 2 அழுத்தவும். உதவியாளருடன் பேச 0 அழுத்தவும்."
        AppLanguage.KN ->
            "ನೀವು ಕನ್ನಡವನ್ನು ಆಯ್ಕೆ ಮಾಡಿದ್ದೀರಿ. ಸಾಮಾನ್ಯ ವಿಮಾ ಪ್ರಶ್ನೆಗಳಿಗೆ 1 ಒತ್ತಿರಿ. " +
                "ನಿಮ್ಮ ಕ್ಲೈಮ್ ಅಥವಾ ಪಾಲಿಸಿಗಾಗಿ 2 ಒತ್ತಿರಿ. ಸಹಾಯಕರೊಂದಿಗೆ ಮಾತನಾಡಲು 0 ಒತ್ತಿರಿ."
        AppLanguage.MR ->
            "तुम्ही मराठी निवडली आहे. सामान्य विमा प्रश्नांसाठी 1 दाबा. " +
                "तुमच्या दाव्यासाठी किंवा पॉलिसीसाठी 2 दाबा. मदतनीसाशी बोलण्यासाठी 0 दाबा."
    }

    fun hardRuleDecline(lang: AppLanguage): String = when (lang) {
        AppLanguage.EN ->
            "Bima Saathi does not sell, recommend, or approve insurance, and cannot predict claim approval or promise any payout amount. " +
                "I can explain your existing policy cover or connect you with our NGO helper (press 0)."
        AppLanguage.HI ->
            "बीमा साथी कोई बीमा बेचता, सुझाता या मंज़ूर नहीं करता, और हम क्लेम पास होने या रकम मिलने की गारंटी नहीं दे सकते। " +
                "मैं आपकी मौजूदा पॉलिसी समझा सकता हूँ या NGO मददगार से जोड़ सकता हूँ (0 दबाएं)।"
        AppLanguage.TE ->
            "బీమా సాథీ బీమాను అమ్మదు, సిఫార్సు చేయదు లేదా ఆమోదించదు మరియు క్లెయిమ్ వస్తుందో లేదో చెప్పలేదు. " +
                "మీ ప్రస్తుత పాలసీ వివరాలు వివరించగలను లేదా NGO సహాయకుడిని కనెక్ట్ చేయగలను (0 నొక్కండి)."
        AppLanguage.TA ->
            "பீமா சாத்தி காப்பீட்டை விற்காது, பரிந்துரைக்காது அல்லது அங்கீகரிக்காது; கோரிக்கை ஏற்கப்படுமா அல்லது தொகை எவ்வளவு கிடைக்கும் என்று உறுதியளிக்க முடியாது. " +
                "உங்கள் தற்போதைய பாலிசியை விளக்கவோ NGO உதவியாளரை இணைக்கவோ முடியும் (0 அழுத்தவும்)."
        AppLanguage.KN ->
            "ಬೀಮಾ ಸಾಥಿ ವಿಮೆಯನ್ನು ಮಾರಾಟ ಮಾಡುವುದಿಲ್ಲ, ಶಿಫಾರಸು ಮಾಡುವುದಿಲ್ಲ ಅಥವಾ ಅನುಮೋದಿಸುವುದಿಲ್ಲ ಮತ್ತು ಹಣ ಸಿಗುವ ಭರವಸೆ ನೀಡುವುದಿಲ್ಲ. " +
                "ನಿಮ್ಮ ಪ್ರಸ್ತುತ ಪಾಲಿಸಿಯನ್ನು ವಿವರಿಸಬಹುದು ಅಥವಾ NGO ಸಹಾಯಕರನ್ನು ಸಂಪರ್ಕಿಸಬಹುದು (0 ಒತ್ತಿರಿ)."
        AppLanguage.MR ->
            "विमा साथी कोणताही विमा विकत नाही, सुचवत नाही किंवा मंजूर करत नाही आणि दाव्याची रक्कम मिळेलच असे सांगत नाही. " +
                "मी तुमची सध्याची पॉलिसी समजावून सांगू शकतो किंवा NGO मदतनीसाशी जोडून देऊ शकतो (0 दाबा)."
    }

    fun emergencyWarning(lang: AppLanguage): String = when (lang) {
        AppLanguage.EN ->
            "EMERGENCY FIRST: If anyone is hurt, bleeding, or in immediate danger, please hang up or call 112 or 108 ambulance right now before doing any paperwork."
        AppLanguage.HI ->
            "आपातकालीन सूचना: यदि किसी को चोट लगी है या कोई खतरे में है, तो कागज़ात से पहले तुरंत 112 या 108 एम्बुलेंस पर कॉल करें।"
        AppLanguage.TE ->
            "అత్యవసర హెచ్చరిక: ఎవరికైనా గాయం అయితే లేదా ప్రమాదంలో ఉంటే, ముందుగా వెంటనే 112 లేదా 108 అంబులెన్స్‌కు కాల్ చేయండి."
        AppLanguage.TA ->
            "அவசர எச்சரிக்கை: யாருக்காவது காயம் ஏற்பட்டால் அல்லது ஆபத்தில் இருந்தால், ஆவணங்களுக்கு முன் உடனடியாக 112 அல்லது 108 ஆம்புலன்ஸை அழைக்கவும்."
        AppLanguage.KN ->
            "ತುರ್ತು ಎಚ್ಚರಿಕೆ: ಯಾರಿಗಾದರೂ ಗಾಯವಾಗಿದ್ದರೆ ಅಥವಾ ಅಪಾಯದಲ್ಲಿದ್ದರೆ, ದಾಖಲೆಗಳಿಗಿಂತ ಮೊದಲು ತಕ್ಷಣವೇ 112 ಅಥವಾ 108 ಆಂಬ್ಯುಲೆನ್ಸ್‌ಗೆ ಕರೆ ಮಾಡಿ."
        AppLanguage.MR ->
            "आपत्कालीन इशारा: कोणाला दुखापत झाली असल्यास किंवा कोणी धोक्यात असल्यास, कागदपत्रांपूर्वी लगेच 112 किंवा 108 रुग्णवाहिकेला कॉल करा."
    }

    fun personalInfoBlockedInQuestionsMode(lang: AppLanguage): String = when (lang) {
        AppLanguage.EN ->
            "In Questions mode, I can only share general scheme information and cannot view or confirm personal, policy, or case details. " +
                "To check your own policy or claim, please press 2 or say 'Claims' to log in with your registered mobile number and OTP."
        AppLanguage.HI ->
            "सवाल-जवाब मोड में मैं केवल सामान्य योजना जानकारी दे सकता हूँ, किसी व्यक्ति या पॉलिसी की जानकारी नहीं देख सकता। " +
                "अपनी पॉलिसी या क्लेम देखने के लिए कृपया 2 दबाएं और रजिस्टर्ड मोबाइल नंबर व OTP से लॉगिन करें।"
        AppLanguage.TE ->
            "ప్రశ్నల విభాగంలో నేను సాధారణ పథకం సమాచారం మాత్రమే చెప్పగలను, వ్యక్తిగత పాలసీ వివరాలు చూడలేను. " +
                "మీ పాలసీ లేదా క్లెయిమ్ చూడటానికి 2 నొక్కి రిజిస్టర్డ్ మొబైల్ నంబర్ మరియు OTPతో లాగిన్ చేయండి."
        AppLanguage.TA ->
            "கேள்விகள் பிரிவில் பொதுவான திட்டத் தகவல்களை மட்டுமே கூற முடியும்; தனிப்பட்ட பாலிசி விவரங்களைப் பார்க்க முடியாது. " +
                "உங்கள் பாலிசி அல்லது கோரிக்கையைப் பார்க்க 2 அழுத்தி மொபைல் எண் மற்றும் OTP மூலம் உள்நுழையவும்."
        AppLanguage.KN ->
            "ಪ್ರಶ್ನೆಗಳ ವಿಭಾಗದಲ್ಲಿ ಕೇವಲ ಸಾಮಾನ್ಯ ಯೋಜನೆ ಮಾಹಿತಿಯನ್ನು ಮಾತ್ರ ನೀಡಬಹುದು, ವೈಯಕ್ತಿಕ ಪಾಲಿಸಿ ವಿವರಗಳನ್ನು ನೋಡಲು ಸಾಧ್ಯವಿಲ್ಲ. " +
                "ನಿಮ್ಮ ಪಾಲಿಸಿ ನೋಡಲು ದಯವಿಟ್ಟು 2 ಒತ್ತಿ ಮೊಬೈಲ್ ಸಂಖ್ಯೆ ಮತ್ತು OTP ಮೂಲಕ ಲಾಗಿನ್ ಮಾಡಿ."
        AppLanguage.MR ->
            "प्रश्न विभागात मी फक्त सामान्य योजना माहिती देऊ शकतो, वैयक्तिक पॉलिसी तपशील पाहू शकत नाही. " +
                "तुमची पॉलिसी किंवा दावा पाहण्यासाठी 2 दाबा आणि नोंदणीकृत मोबाइल व OTP ने लॉगिन करा."
    }

    fun piiNeverShareWarning(lang: AppLanguage): String = when (lang) {
        AppLanguage.EN ->
            "Safety reminder: Never share your full Aadhaar number, bank PIN, debit card number, or any bank OTP on this call."
        AppLanguage.HI ->
            "सुरक्षा चेतावनी: कृपया अपना पूरा आधार नंबर, बैंक पिन, कार्ड नंबर या बैंक OTP कभी साझा न करें।"
        AppLanguage.TE ->
            "భద్రతా సూచన: మీ పూర్తి ఆధార్ నంబర్, బ్యాంక్ పిన్, కార్డ్ నంబర్ లేదా బ్యాంక్ OTP ఎప్పుడూ చెప్పకండి."
        AppLanguage.TA ->
            "பாதுகாப்பு எச்சரிக்கை: உங்கள் முழு ஆதார் எண், வங்கி PIN, கார்டு எண் அல்லது வங்கி OTP-ஐ ஒருபோதும் பகிர வேண்டாம்."
        AppLanguage.KN ->
            "ಸುರಕ್ಷತಾ ಸೂಚನೆ: ನಿಮ್ಮ ಸಂಪೂರ್ಣ ಆಧಾರ್ ಸಂಖ್ಯೆ, ಬ್ಯಾಂಕ್ ಪಿನ್, ಕಾರ್ಡ್ ಸಂಖ್ಯೆ ಅಥವಾ ಬ್ಯಾಂಕ್ OTP ಅನ್ನು ಎಂದಿಗೂ ಹಂಚಿಕೊಳ್ಳಬೇಡಿ."
        AppLanguage.MR ->
            "सुरक्षा सूचना: तुमचा पूर्ण आधार क्रमांक, बँक पिन, कार्ड क्रमांक किंवा बँक OTP या कॉलवर कधीही सांगू नका."
    }

    fun enterMobilePrompt(lang: AppLanguage): String = when (lang) {
        AppLanguage.EN ->
            "Please enter your 10-digit REGISTERED mobile number on the keypad (even if calling from another phone). If you lost your phone, type 'LOST'. If not registered, type 'NEW'."
        AppLanguage.HI ->
            "कृपया कीपैड से अपना 10 अंकों का रजिस्टर्ड मोबाइल नंबर दर्ज करें (चाहे आप दूसरे फ़ोन से कॉल कर रहे हों)। फ़ोन खो गया हो तो 'LOST' लिखें, नए हों तो 'NEW' लिखें।"
        AppLanguage.TE ->
            "దయచేసి కీప్యాడ్‌లో మీ 10 అంకెల రిజిస్టర్డ్ మొబైల్ నంబర్ నమోదు చేయండి. ఫోన్ పోయినట్లయితే 'LOST' అని, కొత్తవారైతే 'NEW' అని టైప్ చేయండి."
        AppLanguage.TA ->
            "உங்கள் 10 இலக்க பதிவு செய்யப்பட்ட மொபைல் எண்ணை கீபேடில் உள்ளிடவும். போன் தொலைந்தால் 'LOST', புதியவராக இருந்தால் 'NEW' எனத் தட்டச்சு செய்யவும்."
        AppLanguage.KN ->
            "ದಯವಿಟ್ಟು ಕೀಪ್ಯಾಡ್‌ನಲ್ಲಿ ನಿಮ್ಮ 10 ಅಂಕಿಯ ನೋಂದಾಯಿತ ಮೊಬೈಲ್ ಸಂಖ್ಯೆಯನ್ನು ನಮೂದಿಸಿ. ಫೋನ್ ಕಳೆದುಹೋದರೆ 'LOST' ಎಂದು, ಹೊಸಬರಾಗಿದ್ದರೆ 'NEW' ಎಂದು ಟೈಪ್ ಮಾಡಿ."
        AppLanguage.MR ->
            "कृपया कीपॅडवर तुमचा 10 अंकी नोंदणीकृत मोबाइल नंबर टाका. फोन हरवला असल्यास 'LOST', नवीन असल्यास 'NEW' लिहा."
    }

    fun otpSentPrompt(lang: AppLanguage, maskedMobile: String): String = when (lang) {
        AppLanguage.EN ->
            "A 6-digit OTP has been sent to the registered number ending in $maskedMobile (check Demo SMS Inbox). It expires in 5 minutes. Please type the 6 digits on the keypad — do not speak it aloud."
        AppLanguage.HI ->
            "रजिस्टर्ड नंबर (अंतिम अंक $maskedMobile) पर 6 अंकों का OTP भेजा गया है (डेमो SMS इनबॉक्स देखें)। यह 5 मिनट में समाप्त होगा। कृपया कीपैड से 6 अंक दर्ज करें, बोलकर न बताएं।"
        AppLanguage.TE ->
            "మీ రిజిస్టర్డ్ నంబర్ ($maskedMobile) కు 6 అంకెల OTP పంపబడింది (డెమో SMS ఇన్‌బాక్స్ చూడండి). 5 నిమిషాల్లో గడువు ముగుస్తుంది. కీప్యాడ్‌పై టైప్ చేయండి, బిగ్గరగా చెప్పకండి."
        AppLanguage.TA ->
            "$maskedMobile என்ற பதிவு எண்ணிற்கு 6 இலக்க OTP அனுப்பப்பட்டுள்ளது (Demo SMS Inbox-ஐப் பார்க்கவும்). 5 நிமிடங்களில் காலாவதியாகும். கீபேடில் தட்டச்சு செய்யவும், சத்தமாகச் சொல்ல வேண்டாம்."
        AppLanguage.KN ->
            "$maskedMobile ಕೊನೆಗೊಳ್ಳುವ ನೋಂದಾಯಿತ ಸಂಖ್ಯೆಗೆ 6 ಅಂಕಿಯ OTP ಕಳುಹಿಸಲಾಗಿದೆ (Demo SMS Inbox ನೋಡಿ). 5 ನಿಮಿಷಗಳಲ್ಲಿ ಅವಧಿ ಮುಗಿಯುತ್ತದೆ. ಕೀಪ್ಯಾಡ್‌ನಲ್ಲಿ ಟೈಪ್ ಮಾಡಿ."
        AppLanguage.MR ->
            "$maskedMobile या नोंदणीकृत क्रमांकावर 6 अंकी OTP पाठवला आहे (Demo SMS Inbox पहा). 5 मिनिटांत मुदत संपेल. कृपया कीपॅडवर टाका, मोठ्याने बोलू नका."
    }

    fun wrongOtpMessage(lang: AppLanguage, attemptsLeft: Int): String = when (lang) {
        AppLanguage.EN ->
            "That OTP does not match or has expired. You have $attemptsLeft attempt(s) left. Check Demo SMS Inbox and type the 6 digits on the keypad."
        AppLanguage.HI ->
            "यह OTP गलत है या समय समाप्त हो गया है। आपके पास $attemptsLeft प्रयास बाकी हैं। डेमो SMS इनबॉक्स देखकर कीपैड से 6 अंक दर्ज करें।"
        AppLanguage.TE ->
            "ఆ OTP తప్పుగా ఉంది లేదా గడువు ముగిసింది. ఇంకా $attemptsLeft ప్రయత్నం(లు) ఉన్నాయి. కీప్యాడ్‌పై 6 అంకెలు నమోదు చేయండి."
        AppLanguage.TA ->
            "OTP தவறானது அல்லது காலாவதியாகிவிட்டது. இன்னும் $attemptsLeft வாய்ப்பு(கள்) உள்ளன. Demo SMS Inbox பார்த்து 6 இலக்கங்களை உள்ளிடவும்."
        AppLanguage.KN ->
            "OTP ತಪ್ಪಾಗಿದೆ ಅಥವಾ ಅವಧಿ ಮುಗಿದಿದೆ. ಇನ್ನೂ $attemptsLeft ಪ್ರಯತ್ನ(ಗಳು) ಬಾಕಿ ಇವೆ. Demo SMS Inbox ಪರಿಶೀಲಿಸಿ 6 ಅಂಕಿಗಳನ್ನು ನಮೂದಿಸಿ."
        AppLanguage.MR ->
            "हा OTP चुकीचा आहे किंवा मुदत संपली आहे. तुमचे $attemptsLeft प्रयत्न शिल्लक आहेत. Demo SMS Inbox पाहून 6 अंक टाका."
    }

    fun accountLockedMessage(lang: AppLanguage): String = when (lang) {
        AppLanguage.EN ->
            "For safety, this account is locked for 30 minutes after 3 incorrect attempts. An urgent alert has been sent to our NGO helper to verify and assist you."
        AppLanguage.HI ->
            "सुरक्षा के लिए 3 गलत प्रयासों के बाद खाता 30 मिनट के लिए लॉक कर दिया गया है। मदद के लिए NGO सहायक को तुरंत सूचना भेज दी गई है।"
        AppLanguage.TE ->
            "భద్రత కోసం 3 తప్పు ప్రయత్నాల తర్వాత ఈ ఖాతా 30 నిమిషాలు లాక్ చేయబడింది. సహాయం కోసం NGO సహాయకుడికి తక్షణ అలర్ట్ పంపబడింది."
        AppLanguage.TA ->
            "பாதுகாப்பிற்காக 3 தவறான முயற்சிகளுக்குப் பிறகு இந்தக் கணக்கு 30 நிமிடங்களுக்குப் பூட்டப்பட்டுள்ளது. NGO உதவியாளருக்கு அவசரத் தகவல் அனுப்பப்பட்டுள்ளது."
        AppLanguage.KN ->
            "ಸುರಕ್ಷತೆಗಾಗಿ 3 ತಪ್ಪು ಪ್ರಯತ್ನಗಳ ನಂತರ ಈ ಖಾತೆಯನ್ನು 30 ನಿಮಿಷಗಳ ಕಾಲ ಲಾಕ್ ಮಾಡಲಾಗಿದೆ. NGO ಸಹಾಯಕರಿಗೆ ತುರ್ತು ಎಚ್ಚರಿಕೆ ಕಳುಹಿಸಲಾಗಿದೆ."
        AppLanguage.MR ->
            "सुरक्षेसाठी 3 चुकीच्या प्रयत्नांनंतर खाते 30 मिनिटांसाठी लॉक केले आहे. NGO मदतनीसाला तात्काळ सूचना पाठवली आहे."
    }

    fun securityQuestionPrompt(lang: AppLanguage, askVillage: Boolean): String = when (lang) {
        AppLanguage.EN -> if (askVillage)
            "OTP verified. For one quick check, please tell or type your registered village name."
        else
            "OTP verified. For one quick check, please tell or type your date of birth (YYYY-MM-DD)."
        AppLanguage.HI -> if (askVillage)
            "OTP सही है। एक सुरक्षा जांच: कृपया अपने रजिस्टर्ड गाँव का नाम बताएं।"
        else
            "OTP सही है। एक सुरक्षा जांच: कृपया अपनी जन्म तिथि (YYYY-MM-DD) बताएं।"
        AppLanguage.TE -> if (askVillage)
            "OTP సరిపోయింది. ఒక చిన్న భద్రతా ప్రశ్న: దయచేసి మీ రిజిస్టర్డ్ గ్రామం పేరు చెప్పండి."
        else
            "OTP సరిపోయింది. ఒక చిన్న భద్రతా ప్రశ్న: దయచేసి మీ పుట్టిన తేదీ (YYYY-MM-DD) చెప్పండి."
        AppLanguage.TA -> if (askVillage)
            "OTP சரிபார்க்கப்பட்டது. ஒரு சிறிய பாதுகாப்பு கேள்வி: உங்கள் பதிவு செய்த கிராமத்தின் பெயரைக் கூறவும்."
        else
            "OTP சரிபார்க்கப்பட்டது. உங்கள் பிறந்த தேதியை (YYYY-MM-DD) கூறவும்."
        AppLanguage.KN -> if (askVillage)
            "OTP ಪರಿಶೀಲಿಸಲಾಗಿದೆ. ಒಂದು ಭದ್ರತಾ ಪ್ರಶ್ನೆ: ದಯವಿಟ್ಟು ನಿಮ್ಮ ನೋಂದಾಯಿತ ಗ್ರಾಮದ ಹೆಸರನ್ನು ಹೇಳಿ."
        else
            "OTP ಪರಿಶೀಲಿಸಲಾಗಿದೆ. ದಯವಿಟ್ಟು ನಿಮ್ಮ ಹುಟ್ಟಿದ ದಿನಾಂಕವನ್ನು (YYYY-MM-DD) ಹೇಳಿ."
        AppLanguage.MR -> if (askVillage)
            "OTP तपासला गेला. एक सुरक्षा प्रश्न: कृपया तुमच्या नोंदणीकृत गावाचे नाव सांगा."
        else
            "OTP तपासला गेला. कृपया तुमची जन्मतारीख (YYYY-MM-DD) सांगा."
    }

    fun consentPrompt(lang: AppLanguage): String = when (lang) {
        AppLanguage.EN ->
            "Before we save your details for this claim, do you give permission for Bima Saathi and Prashanti Balamandira Trust helpers to store your answers? Say 'Yes' or press 1."
        AppLanguage.HI ->
            "क्लेम की जानकारी सहेजने से पहले, क्या आप बीमा साथी और प्रशांति बालमंदिरा ट्रस्ट के मददगारों को अपनी जानकारी सहेजने की अनुमति देते हैं? 'हाँ' कहें या 1 दबाएं।"
        AppLanguage.TE ->
            "ఈ క్లెయిమ్ వివరాలను భద్రపరిచే ముందు, బీమా సాథీ మరియు ప్రశాంతి బాలమందిర ట్రస్ట్ సహాయకులు మీ సమాచారాన్ని సేవ్ చేయడానికి మీరు అనుమతి ఇస్తున్నారా? 'అవును' అని చెప్పండి లేదా 1 నొక్కండి."
        AppLanguage.TA ->
            "உங்கள் கோரிக்கை விவரங்களைச் சேமிப்பதற்கு முன், பீமா சாத்தி மற்றும் பிரசாந்தி பாலமந்திர அறக்கட்டளை உதவியாளர்கள் உங்கள் பதில்களைச் சேமிக்க அனுமதிக்கிறீர்களா? 'ஆம்' எனக் கூறவும் அல்லது 1 அழுத்தவும்."
        AppLanguage.KN ->
            "ನಿಮ್ಮ ಕ್ಲೈಮ್ ವಿವರಗಳನ್ನು ಉಳಿಸುವ ಮೊದಲು, ಬೀಮಾ ಸಾಥಿ ಮತ್ತು ಪ್ರಶಾಂತಿ ಬಾಲಮಂದಿರ ಟ್ರಸ್ಟ್ ಸಹಾಯಕರು ನಿಮ್ಮ ಉತ್ತರಗಳನ್ನು ಸಂಗ್ರಹಿಸಲು ಅನುಮತಿ ನೀಡುತ್ತೀರಾ? 'ಹೌದು' ಎನ್ನಿ ಅಥವಾ 1 ಒತ್ತಿರಿ."
        AppLanguage.MR ->
            "हा दावा जतन करण्यापूर्वी, विमा साथी आणि प्रशांती बालमंदिरा ट्रस्टच्या मदतनीसांना तुमची उत्तरे साठवण्याची परवानगी देता का? 'होय' म्हणा किंवा 1 दाबा."
    }

    fun helperTransferMessage(lang: AppLanguage): String = when (lang) {
        AppLanguage.EN ->
            "I have created an urgent callback task for NGO helper Meera Reddy. She will call you back shortly in English."
        AppLanguage.HI ->
            "मैंने NGO मददगार मीरा रेड्डी के लिए तुरंत कॉल करने का कार्य बना दिया है। वह जल्द ही आपसे हिन्दी में बात करेंगी।"
        AppLanguage.TE ->
            "నేను NGO సహాయకురాలు మీరా రెడ్డికి తక్షణ కాల్ బ్యాక్ టాస్క్ సృష్టించాను. ఆమె త్వరలో తెలుగులో మీకు కాల్ చేస్తారు."
        AppLanguage.TA ->
            "NGO உதவியாளர் மீரா ரெட்டிக்கு உடனடி அழைப்பு பணியை உருவாக்கியுள்ளேன். அவர் விரைவில் உங்களுடன் தமிழில் பேசுவார்."
        AppLanguage.KN ->
            "NGO ಸಹಾಯಕಿ ಮೀರಾ ರೆಡ್ಡಿ ಅವರಿಗೆ ತುರ್ತು ಕಾಲ್‌ಬ್ಯಾಕ್ ಕಾರ್ಯವನ್ನು ರಚಿಸಿದ್ದೇನೆ. ಅವರು ಶೀಘ್ರದಲ್ಲೇ ಕನ್ನಡದಲ್ಲಿ ಕರೆ ಮಾಡುತ್ತಾರೆ."
        AppLanguage.MR ->
            "मी NGO मदतनीस मीरा रेड्डी यांच्यासाठी तात्काळ कॉलबॅक कार्य तयार केले आहे. त्या लवकरच मराठीत तुम्हाला कॉल करतील."
    }

    fun callButtonLabel(lang: AppLanguage): String = dialHelplineLabel(lang)

    fun simpleTermExample(term: String, lang: AppLanguage): String {
        val t = term.lowercase()
        return when {
            "nominee" in t -> when (lang) {
                AppLanguage.EN -> "Nominee means the family member named on your policy to receive the money if the policyholder passes away — like naming your spouse as the trusted receiver."
                AppLanguage.HI -> "नॉमिनी वह परिवार का सदस्य होता है जिसका नाम पॉलिसी में लिखा होता है, ताकि पॉलिसीधारक के न रहने पर पैसा उसे मिले।"
                AppLanguage.TE -> "నామినీ అంటే పాలసీదారు లేకపోతే పాలసీ డబ్బు అందాల్సిన కుటుంబ సభ్యుడు."
                AppLanguage.TA -> "நாமினி என்பது பாலிசிதாரர் இல்லாத நிலையில் காப்பீட்டுத் தொகையைப் பெற நியமிக்கப்பட்ட குடும்ப உறுப்பினர்."
                AppLanguage.KN -> "ನಾಮಿನಿ ಎಂದರೆ ಪಾಲಿಸಿದಾರರು ನಿಧನರಾದಾಗ ಹಣ ಪಡೆಯಲು ನೇಮಿಸಲಾದ ಕುಟುಂಬದ ಸದಸ್ಯ."
                AppLanguage.MR -> "नॉमिनी म्हणजे पॉलिसीधारक नसल्यास विम्याची रक्कम मिळण्यासाठी नेमलेला कुटुंबातील सदस्य."
            }
            "deductible" in t || "exclusion" in t -> when (lang) {
                AppLanguage.EN -> "Exclusions are situations a policy does not pay for — like a rule saying pre-existing illness needs a waiting time before cover starts."
                AppLanguage.HI -> "अपवाद (Exclusions) वे स्थितियाँ हैं जिनका खर्च पॉलिसी नहीं उठाती, जैसे कुछ बीमारियों के लिए शुरुआती प्रतीक्षा अवधि।"
                AppLanguage.TE -> "మినహాయింపులు (Exclusions) అంటే పాలసీ చెల్లించని పరిస్థితులు — ఉదాహరణకు కొన్ని పాత అనారోగ్యాలకు వెయిటింగ్ పీరియడ్ ఉండటం."
                AppLanguage.TA -> "விலக்குகள் (Exclusions) என்பது பாலிசி ஏற்காத சூழ்நிலைகள்; உதாரணமாக பழைய நோய்களுக்கான காத்திருப்பு காலம்."
                AppLanguage.KN -> "ವಿನಾಯಿತಿಗಳು (Exclusions) ಎಂದರೆ ಪಾಲಿಸಿ ಭರಿಸದ ಸಂದರ್ಭಗಳು; ಉದಾಹರಣೆಗೆ ಹಳೆಯ ಕಾಯಿಲೆಗಳ ಕಾಯುವ ಅವಧಿ."
                AppLanguage.MR -> "वगळलेल्या बाबी (Exclusions) म्हणजे पॉलिसी ज्यांचा खर्च देत नाही अशा अटी, जसे जुन्या आजारांसाठी प्रतीक्षा कालावधी."
            }
            "cashless" in t -> when (lang) {
                AppLanguage.EN -> "Cashless means the hospital settles approved treatment bills directly with the insurer or Ayushman desk so the family does not pay out of pocket first."
                AppLanguage.HI -> "कैशलेस का मतलब है कि अस्पताल सीधे बीमा कंपनी या आयुष्मान डेस्क से बिल लेता है, परिवार को पहले पैसे नहीं देने पड़ते।"
                AppLanguage.TE -> "క్యాష్‌లెస్ అంటే ఆసుపత్రి బిల్లును నేరుగా బీమా సంస్థ లేదా ఆయుష్మాన్ డెస్క్ చెల్లిస్తుంది."
                AppLanguage.TA -> "பணமில்லா சிகிச்சை (Cashless) என்பது மருத்துவமனை கட்டணத்தை நேரடியாகக் காப்பீட்டு நிறுவனம் செலுத்துவது."
                AppLanguage.KN -> "ನಗದು ರಹಿತ (Cashless) ಎಂದರೆ ಆಸ್ಪತ್ರೆಯ ಬಿಲ್ ಅನ್ನು ವಿಮಾ ಸಂಸ್ಥೆಯೇ ನೇರವಾಗಿ ಪಾವತಿಸುವುದು."
                AppLanguage.MR -> "कॅशलेस म्हणजे रुग्णालयाचे बिल विमा कंपनी किंवा आयुष्मान डेस्क थेट भरते, कुटुंबाला आधी पैसे द्यावे लागत नाहीत."
            }
            else -> when (lang) {
                AppLanguage.EN -> "In simple words, this is a step or paper that proves what happened so your claim is not delayed."
                AppLanguage.HI -> "सरल शब्दों में, यह वह ज़रूरी जानकारी या कागज़ है जिससे क्लेम बिना देरी के आगे बढ़ सके।"
                AppLanguage.TE -> "సరళంగా చెప్పాలంటే, మీ క్లెయిమ్ ఆలస్యం కాకుండా జరిగేందుకు ఇది ఒక ముఖ్యమైన ఆధారం."
                AppLanguage.TA -> "எளிய வார்த்தைகளில், உங்கள் கோரிக்கை தாமதமின்றிச் செல்ல இது ஒரு முக்கியமான ஆவணம்."
                AppLanguage.KN -> "ಸರಳವಾಗಿ ಹೇಳುವುದಾದರೆ, ನಿಮ್ಮ ಕ್ಲೈಮ್ ವಿಳಂಬವಾಗದಂತೆ ತಡೆಯಲು ಇದು ಅಗತ್ಯವಾದ ದಾಖಲೆಯಾಗಿದೆ."
                AppLanguage.MR -> "सोप्या शब्दांत, तुमचा दावा वेळेवर पूर्ण होण्यासाठी ही एक आवश्यक पायरी किंवा कागदपत्र आहे."
            }
        }
    }

    // ==================== DOCUMENT CARDS, PDF WARNINGS & TOASTS ====================

    fun claimPacketWord(lang: AppLanguage): String = when (lang) {
        AppLanguage.EN -> "Claim Packet"
        AppLanguage.HI -> "क्लेम पैकेट"
        AppLanguage.TE -> "క్లెయిమ్ ప్యాకెట్"
        AppLanguage.TA -> "கோரிக்கை ஆவணத் தொகுப்பு"
        AppLanguage.KN -> "ಕ್ಲೈಮ್ ಪ್ಯಾಕೆಟ್"
        AppLanguage.MR -> "दावा पॅकेट"
    }

    fun localizedDocTitle(doc: GeneratedDocumentRecord, lang: AppLanguage): String {
        if (lang == AppLanguage.EN) return doc.title
        return doc.title.replace("Claim Packet", claimPacketWord(lang))
    }

    fun localizedDocSubtitle(doc: GeneratedDocumentRecord, lang: AppLanguage): String {
        if (lang == AppLanguage.EN) return doc.subtitle
        // Preserve verified eligible claim amount suffix on email-processed claim documents
        val eligibleSuffix = doc.subtitle.indexOf(" • ").takeIf { it >= 0 }?.let { doc.subtitle.substring(it) }.orEmpty()
        val localizedBase = when (doc.schemeCode.uppercase()) {
            "A" -> when (lang) {
                AppLanguage.HI -> "PMJJBY: जीवन बीमा क्लेम"
                AppLanguage.TE -> "PMJJBY: జీవిత బీమా క్లెయిమ్"
                AppLanguage.TA -> "PMJJBY: ஆயுள் காப்பீட்டு கோரிக்கை"
                AppLanguage.KN -> "PMJJBY: ಜೀವ ವಿಮೆ ಕ್ಲೈಮ್"
                AppLanguage.MR -> "PMJJBY: जीवन विमा दावा"
                AppLanguage.EN -> doc.subtitle
            }
            "B" -> when (lang) {
                AppLanguage.HI -> "PMSBY: दुर्घटना बीमा क्लेम"
                AppLanguage.TE -> "PMSBY: ప్రమాద బీమా క్లెయిమ్"
                AppLanguage.TA -> "PMSBY: விபத்துக் காப்பீட்டு கோரிக்கை"
                AppLanguage.KN -> "PMSBY: ಅಪಘಾತ ವಿಮೆ ಕ್ಲೈಮ್"
                AppLanguage.MR -> "PMSBY: अपघात विमा दावा"
                AppLanguage.EN -> doc.subtitle
            }
            "C" -> when (lang) {
                AppLanguage.HI -> "PMFBY फसल बीमा: स्थानीय आपदा"
                AppLanguage.TE -> "PMFBY పంట బీమా: స్థానిక విపత్తు"
                AppLanguage.TA -> "PMFBY பயிர் காப்பீடு: உள்ளூர் பேரிடர்"
                AppLanguage.KN -> "PMFBY ಬೆಳೆ ವಿಮೆ: ಸ್ಥಳೀಯ ವಿಪತ್ತು"
                AppLanguage.MR -> "PMFBY पीक विमा: स्थानिक आपत्ती"
                AppLanguage.EN -> doc.subtitle
            }
            "D" -> when (lang) {
                AppLanguage.HI -> "PMFBY: व्यापक उपज हानि"
                AppLanguage.TE -> "PMFBY: విస్తృత పంట దిగుబడి నష్టం"
                AppLanguage.TA -> "PMFBY: பரவலான மகசூல் இழப்பு"
                AppLanguage.KN -> "PMFBY: ವ್ಯಾಪಕ ಬೆಳೆ ನಷ್ಟ"
                AppLanguage.MR -> "PMFBY: व्यापक पीक नुकसान"
                AppLanguage.EN -> doc.subtitle
            }
            "E" -> when (lang) {
                AppLanguage.HI -> "पशु बीमा: पशु मृत्यु (भैंस)"
                AppLanguage.TE -> "పశు బీమా: పశు మరణం (గేదె)"
                AppLanguage.TA -> "கால்நடை காப்பீடு: விலங்கு இறப்பு (எருமை)"
                AppLanguage.KN -> "ಜಾನುವಾರು ವಿಮೆ: ಪಶು ಮರಣ (ಎಮ್ಮೆ)"
                AppLanguage.MR -> "पशु विमा: पशु मृत्यू (म्हैस)"
                AppLanguage.EN -> doc.subtitle
            }
            "F", "G" -> when (lang) {
                AppLanguage.HI -> "स्वास्थ्य बीमा: अस्पताल खर्च क्लेम"
                AppLanguage.TE -> "ఆరోగ్య బీమా: ఆసుపత్రి ఖర్చుల క్లెయిమ్"
                AppLanguage.TA -> "மருத்துவக் காப்பீடு: மருத்துவச் செலவுத் தொகுப்பு"
                AppLanguage.KN -> "ಆರೋಗ್ಯ ವಿಮೆ: ಆಸ್ಪತ್ರೆ ವೆಚ್ಚ ಕ್ಲೈಮ್"
                AppLanguage.MR -> "आरोग्य विमा: रुग्णालय खर्च दावा"
                AppLanguage.EN -> doc.subtitle
            }
            "H" -> when (lang) {
                AppLanguage.HI -> "आयुष्मान भारत (PM-JAY): कैशलेस"
                AppLanguage.TE -> "ఆయుష్మాన్ భారత్ (PM-JAY): క్యాష్‌లెస్"
                AppLanguage.TA -> "ஆயுஷ்மான் பாரத் (PM-JAY): பணமில்லா சிகிச்சை"
                AppLanguage.KN -> "ಆಯುಷ್ಮಾನ್ ಭಾರತ್ (PM-JAY): ನಗದು ರಹಿತ"
                AppLanguage.MR -> "आयुष्मान भारत (PM-JAY): कॅशलेस"
                AppLanguage.EN -> doc.subtitle
            }
            else -> doc.subtitle.substringBefore(" • ")
        }
        return if (eligibleSuffix.isNotBlank()) "$localizedBase$eligibleSuffix" else localizedBase
    }

    fun pdfFileReadyLabel(lang: AppLanguage, fileName: String, bytes: Long): String = when (lang) {
        AppLanguage.EN -> "PDF ready: $fileName ($bytes bytes)"
        AppLanguage.HI -> "PDF तैयार: $fileName ($bytes बाइट्स)"
        AppLanguage.TE -> "PDF సిద్ధం: $fileName ($bytes బైట్లు)"
        AppLanguage.TA -> "PDF தயார்: $fileName ($bytes பைட்டுகள்)"
        AppLanguage.KN -> "PDF ಸಿದ್ಧ: $fileName ($bytes ಬೈಟ್‌ಗಳು)"
        AppLanguage.MR -> "PDF तयार: $fileName ($bytes बाइट्स)"
    }

    fun docApprovedStatus(lang: AppLanguage): String = when (lang) {
        AppLanguage.EN -> "Helper APPROVED — Clean claim packet without DRAFT watermark. Ready for print & share."
        AppLanguage.HI -> "सहायक द्वारा स्वीकृत — बिना DRAFT वॉटरमार्क के प्रिंट और शेयर करने के लिए तैयार।"
        AppLanguage.TE -> "సహాయకుల ఆమోదం పూర్తయింది — DRAFT లేకుండా ప్రింట్ & షేర్ చేయడానికి సిద్ధంగా ఉంది."
        AppLanguage.TA -> "உதவியாளர் ஒப்புதல் அளிக்கப்பட்டது — DRAFT முத்திரை இன்றி அச்சிடவும் பகிரவும் தயார்."
        AppLanguage.KN -> "ಸಹಾಯಕರ ಅನುಮೋದನೆ ಸಿಕ್ಕಿದೆ — DRAFT ಇಲ್ಲದೆ ಪ್ರಿಂಟ್ ಮತ್ತು ಶೇರ್ ಮಾಡಲು ಸಿದ್ಧವಾಗಿದೆ."
        AppLanguage.MR -> "मदतनीस मंजूर — DRAFT वॉटरमार्कशिवाय प्रिंट आणि शेअर करण्यासाठी तयार."
    }

    fun docDraftWarning(lang: AppLanguage): String = when (lang) {
        AppLanguage.EN -> "DRAFT packet — Approve in Documents Vault -> NGO Helper before final submission."
        AppLanguage.HI -> "ड्राफ्ट (DRAFT) पैकेट — अंतिम जमा करने से पहले 'दस्तावेज़ केंद्र -> NGO मददगार' में स्वीकृत करें।"
        AppLanguage.TE -> "డ్రాఫ్ట్ (DRAFT) ప్యాకెట్ — తుది సమర్పణకు ముందు 'పత్రాలు -> NGO సహాయకుడు'లో ఆమోదించండి."
        AppLanguage.TA -> "வரைவு (DRAFT) ஆவணம் — இறுதி சமர்ப்பிப்புக்கு முன் 'ஆவணங்கள் -> NGO உதவியாளர்' பிரிவில் ஒப்புதல் பெறவும்."
        AppLanguage.KN -> "ಕರಡು (DRAFT) ಪ್ಯಾಕೆಟ್ — ಅಂತಿಮ ಸಲ್ಲಿಕೆಗೆ ಮೊದಲು 'ದಾಖಲೆಗಳು -> NGO ಸಹಾಯಕ'ದಲ್ಲಿ ಅನುಮೋದಿಸಿ."
        AppLanguage.MR -> "मसुदा (DRAFT) पॅकेट — अंतिम सादरीकरणापूर्वी 'कागदपत्रे -> NGO मदतनीस' मध्ये मंजूर करा."
    }

    fun previousCallDroppedTitle(lang: AppLanguage, droppedLangNative: String, stepLabel: String): String = when (lang) {
        AppLanguage.EN -> "Previous Call Dropped ($droppedLangNative • $stepLabel)"
        AppLanguage.HI -> "पिछली कॉल कट गई थी ($droppedLangNative • $stepLabel)"
        AppLanguage.TE -> "మునుపటి కాల్ కట్ అయింది ($droppedLangNative • $stepLabel)"
        AppLanguage.TA -> "முந்தைய அழைப்பு துண்டிக்கப்பட்டது ($droppedLangNative • $stepLabel)"
        AppLanguage.KN -> "ಹಿಂದಿನ ಕರೆ ಕಡಿತಗೊಂಡಿದೆ ($droppedLangNative • $stepLabel)"
        AppLanguage.MR -> "मागील कॉल खंडित झाला ($droppedLangNative • $stepLabel)"
    }

    fun previousCallDroppedDesc(lang: AppLanguage): String = when (lang) {
        AppLanguage.EN -> "Continue from the last saved step without losing progress."
        AppLanguage.HI -> "बिना जानकारी खोए पिछली जगह से आगे बात जारी रखें।"
        AppLanguage.TE -> "మీ సమాచారం కోల్పోకుండా చివరి దశ నుండి కొనసాగించండి."
        AppLanguage.TA -> "தகவல்களை இழக்காமல் கடைசியாக நிறுத்திய இடத்திலிருந்து தொடரவும்."
        AppLanguage.KN -> "ಯಾವುದೇ ಮಾಹಿತಿ ಕಳೆದುಕೊಳ್ಳದೆ ಕೊನೆಯ ಹಂತದಿಂದ ಮುಂದುವರಿಸಿ."
        AppLanguage.MR -> "माहिती न गमावता मागील टप्प्यापासून पुढे सुरू ठेवा."
    }

    fun discardLabel(lang: AppLanguage): String = when (lang) {
        AppLanguage.EN -> "Discard"
        AppLanguage.HI -> "हटाएं"
        AppLanguage.TE -> "రద్దు చేయి"
        AppLanguage.TA -> "நிராகரி"
        AppLanguage.KN -> "ತಿರಸ್ಕರಿಸು"
        AppLanguage.MR -> "रद्द करा"
    }

    fun callerBorrowedPhoneLabel(lang: AppLanguage): String = when (lang) {
        AppLanguage.EN -> "Caller's Borrowed Phone Number"
        AppLanguage.HI -> "कॉल करने वाले दूसरे फ़ोन का नंबर"
        AppLanguage.TE -> "కాల్ చేస్తున్న ఇతర ఫోన్ నంబర్"
        AppLanguage.TA -> "அழைக்கும் மற்றவரின் தொலைபேசி எண்"
        AppLanguage.KN -> "ಕರೆ ಮಾಡುತ್ತಿರುವ ಇನ್ನೊಂದು ಫೋನ್ ಸಂಖ್ಯೆ"
        AppLanguage.MR -> "कॉल करत असलेल्या दुसऱ्या फोनचा नंबर"
    }

    fun otpRegisteredOnlyWarning(lang: AppLanguage): String = when (lang) {
        AppLanguage.EN -> "Note: OTP still goes ONLY to your registered number in Demo SMS Inbox."
        AppLanguage.HI -> "चेतावनी: OTP हमेशा केवल आपके रजिस्टर्ड मोबाइल नंबर (डेमो SMS इनबॉक्स) पर ही जाएगा।"
        AppLanguage.TE -> "గమనిక: OTP ఎల్లప్పుడూ మీ రిజిస్టర్డ్ నంబర్‌కు మాత్రమే (డెమో SMS ఇన్‌బాక్స్) వస్తుంది."
        AppLanguage.TA -> "எச்சரிக்கை: OTP எப்போதும் உங்கள் பதிவு செய்யப்பட்ட எண்ணுக்கு மட்டுமே (டெமோ SMS) அனுப்பப்படும்."
        AppLanguage.KN -> "ಸೂಚನೆ: OTP ಯಾವಾಗಲೂ ನಿಮ್ಮ ನೋಂದಾಯಿತ ಸಂಖ್ಯೆಗೆ ಮಾತ್ರ (ಡೆಮೊ SMS) ಹೋಗುತ್ತದೆ."
        AppLanguage.MR -> "सूचना: OTP नेहमी फक्त तुमच्या नोंदणीकृत नंबरवरच (डेमो SMS इनबॉक्स) पाठवला जाईल."
    }

    fun keypadTapSendHint(lang: AppLanguage): String = when (lang) {
        AppLanguage.EN -> "Tap digits & press Send"
        AppLanguage.HI -> "अंक दबाएं और भेजें चुनें"
        AppLanguage.TE -> "అంకెలు నొక్కి 'పంపు' ఒత్తండి"
        AppLanguage.TA -> "எண்களை அழுத்தி அனுப்பவும்"
        AppLanguage.KN -> "ಅಂಕಿಗಳನ್ನು ಒತ್ತಿ ಕಳುಹಿಸಿ"
        AppLanguage.MR -> "अंक दाबा आणि पाठवा"
    }

    fun keypadQuickTapHint(lang: AppLanguage): String = when (lang) {
        AppLanguage.EN -> "Keypad (tap 1, 2, 3, 0, *)"
        AppLanguage.HI -> "कीपैड (1, 2, 3, 0, * दबाएं)"
        AppLanguage.TE -> "కీప్యాడ్ (1, 2, 3, 0, * నొక్కండి)"
        AppLanguage.TA -> "விசைப்பலகை (1, 2, 3, 0, * அழுத்தவும்)"
        AppLanguage.KN -> "ಕೀಪ್ಯಾಡ್ (1, 2, 3, 0, * ಒತ್ತಿರಿ)"
        AppLanguage.MR -> "कीपॅड (1, 2, 3, 0, * दाबा)"
    }

    fun sendLabel(lang: AppLanguage): String = when (lang) {
        AppLanguage.EN -> "Send"
        AppLanguage.HI -> "भेजें"
        AppLanguage.TE -> "పంపు"
        AppLanguage.TA -> "அனுப்பு"
        AppLanguage.KN -> "ಕಳುಹಿಸು"
        AppLanguage.MR -> "पाठवा"
    }

    fun transportMicOffNote(lang: AppLanguage): String = when (lang) {
        AppLanguage.EN -> "Mic off — English voice playback + keypad/text active."
        AppLanguage.HI -> "माइक बंद — हिन्दी आवाज़ व कीपैड/टेक्स्ट चालू है।"
        AppLanguage.TE -> "మైక్ ఆఫ్ — తెలుగు వాయిస్ & కీప్యాడ్/టెక్స్ట్ సక్రియంగా ఉంది."
        AppLanguage.TA -> "மைக் ஆஃப் — தமிழ் குரல் மற்றும் கீபேட்/உரை செயல்படுகிறது."
        AppLanguage.KN -> "ಮೈಕ್ ಆಫ್ — ಕನ್ನಡ ಧ್ವನಿ ಮತ್ತು ಕೀಪ್ಯಾಡ್/ಪಠ್ಯ ಸಕ್ರಿಯವಾಗಿದೆ."
        AppLanguage.MR -> "माइक बंद — मराठी आवाज आणि कीपॅड/मजकूर सुरू आहे."
    }

    fun transportLiveActiveNote(lang: AppLanguage): String = when (lang) {
        AppLanguage.EN -> "Gemini Live Voice active in English (interrupt anytime)."
        AppLanguage.HI -> "हिन्दी में Gemini Live वॉइस सक्रिय (आप बीच में बोल सकते हैं)।"
        AppLanguage.TE -> "తెలుగులో Gemini Live వాయిస్ సిద్ధం (ఎప్పుడైనా మాట్లాడవచ్చు)."
        AppLanguage.TA -> "தமிழில் Gemini Live குரல் இணைக்கப்பட்டது (எப்போதும் பேசலாம்)."
        AppLanguage.KN -> "ಕನ್ನಡದಲ್ಲಿ Gemini Live ಧ್ವನಿ ಸಕ್ರಿಯವಾಗಿದೆ (ಯಾವಾಗ ಬೇಕಾದರೂ ಮಾತನಾಡಿ)."
        AppLanguage.MR -> "मराठीत Gemini Live व्हॉइस सुरू आहे (कधीही बोलू शकता)."
    }

    fun transportFallbackNote(lang: AppLanguage): String = when (lang) {
        AppLanguage.EN -> "English voice + typed/keypad fallback active."
        AppLanguage.HI -> "हिन्दी आवाज़ + कीपैड/टाइप सहायता सक्रिय है।"
        AppLanguage.TE -> "తెలుగు వాయిస్ + కీప్యాడ్/టైప్ సహాయం సక్రియంగా ఉంది."
        AppLanguage.TA -> "தமிழ் குரல் + தட்டச்சு/விசைப்பலகை உதவி செயல்படுகிறது."
        AppLanguage.KN -> "ಕನ್ನಡ ಧ್ವನಿ + ಟೈಪಿಂಗ್/ಕೀಪ್ಯಾಡ್ ಸಕ್ರಿಯವಾಗಿದೆ."
        AppLanguage.MR -> "मराठी आवाज + टाइप/कीपॅड मदत सुरू आहे."
    }

    // ViewModel localized toast / warning messages
    fun toastProfileUpdated(lang: AppLanguage): String = when (lang) {
        AppLanguage.EN -> "Profile & policy details updated."
        AppLanguage.HI -> "प्रोफ़ाइल और पॉलिसी विवरण अपडेट हो गए।"
        AppLanguage.TE -> "ప్రొఫైల్ & పాలసీ వివరాలు అప్‌డేట్ అయ్యాయి."
        AppLanguage.TA -> "சுயவிவரம் & காப்பீட்டு விவரங்கள் புதுப்பிக்கப்பட்டன."
        AppLanguage.KN -> "ಪ್ರೊಫೈಲ್ ಮತ್ತು ಪಾಲಿಸಿ ವಿವರಗಳು ನವೀಕರಿಸಲಾಗಿದೆ."
        AppLanguage.MR -> "प्रोफाइल आणि पॉलिसी तपशील अपडेट झाले."
    }

    fun toastCallDropped(lang: AppLanguage): String = when (lang) {
        AppLanguage.EN -> "Call dropped — saved step so next call can resume."
        AppLanguage.HI -> "कॉल कट गई — अगली कॉल वहीं से जारी रखने के लिए चरण सुरक्षित है।"
        AppLanguage.TE -> "కాల్ కట్ అయింది — తదుపరి కాల్‌లో కొనసాగించడానికి దశ సేవ్ చేయబడింది."
        AppLanguage.TA -> "அழைப்பு துண்டிக்கப்பட்டது — அடுத்த அழைப்பில் தொடர நிலை சேமிக்கப்பட்டது."
        AppLanguage.KN -> "ಕರೆ ಕಡಿತಗೊಂಡಿದೆ — ಮುಂದಿನ ಕರೆಯಲ್ಲಿ ಮುಂದುವರಿಸಲು ಹಂತ ಉಳಿಸಲಾಗಿದೆ."
        AppLanguage.MR -> "कॉल खंडित झाला — पुढच्या कॉलमध्ये सुरू ठेवण्यासाठी टप्पा जतन केला आहे."
    }

    fun toastCloudDisconnected(lang: AppLanguage): String = when (lang) {
        AppLanguage.EN -> "Disconnected cloud backup. Local workspace remains active."
        AppLanguage.HI -> "क्लाउड बैकअप हटाया गया। स्थानीय डेटा फ़ोन में सुरक्षित है।"
        AppLanguage.TE -> "క్లౌడ్ బ్యాకప్ డిస్‌కనెక్ట్ చేయబడింది. స్థానిక డేటా ఫోన్‌లోనే ఉంటుంది."
        AppLanguage.TA -> "கிளவுட் காப்புப்பிரதி துண்டிக்கப்பட்டது. உங்கள் தரவு சாதனத்தில் பாதுகாப்பாக உள்ளது."
        AppLanguage.KN -> "ಕ್ಲೌಡ್ ಬ್ಯಾಕಪ್ ಕಡಿತಗೊಂಡಿದೆ. ಸ್ಥಳೀಯ ಡೇಟಾ ಸುರಕ್ಷಿತವಾಗಿದೆ."
        AppLanguage.MR -> "क्लाउड बॅकअप डिस्कनेक्ट झाला. स्थानिक माहिती फोनवर सुरक्षित आहे."
    }

    fun toastCloudCancelled(lang: AppLanguage): String = when (lang) {
        AppLanguage.EN -> "Firebase cloud sync cancelled."
        AppLanguage.HI -> "Firebase क्लाउड सिंक रद्द किया गया।"
        AppLanguage.TE -> "Firebase క్లౌడ్ సింక్ రద్దు చేయబడింది."
        AppLanguage.TA -> "Firebase கிளவுட் ஒத்திசைவு ரத்து செய்யப்பட்டது."
        AppLanguage.KN -> "Firebase ಕ್ಲೌಡ್ ಸಿಂಕ್ ರದ್ದುಗೊಳಿಸಲಾಗಿದೆ."
        AppLanguage.MR -> "Firebase क्लाउड सिंक रद्द केले."
    }

    fun toastApprovedPdf(lang: AppLanguage, caseNumber: String): String = when (lang) {
        AppLanguage.EN -> "$caseNumber approved — DRAFT watermark removed!"
        AppLanguage.HI -> "$caseNumber स्वीकृत — DRAFT वॉटरमार्क हटाया गया!"
        AppLanguage.TE -> "$caseNumber ఆమోదించబడింది — DRAFT తొలగించబడింది!"
        AppLanguage.TA -> "$caseNumber ஒப்புதல் அளிக்கப்பட்டது — DRAFT முத்திரை நீக்கப்பட்டது!"
        AppLanguage.KN -> "$caseNumber ಅನುಮೋದಿಸಲಾಗಿದೆ — DRAFT ತೆಗೆಯಲಾಗಿದೆ!"
        AppLanguage.MR -> "$caseNumber मंजूर — DRAFT वॉटरमार्क काढला!"
    }

    fun toastConsentRequired(lang: AppLanguage): String = when (lang) {
        AppLanguage.EN -> "Record family submission consent first before submitting."
        AppLanguage.HI -> "जमा करने से पहले कृपया परिवार की सहमति दर्ज करें।"
        AppLanguage.TE -> "సమర్పించే ముందు దయచేసి కుటుంబ అనుమతిని నమోదు చేయండి."
        AppLanguage.TA -> "சமர்ப்பிக்கும் முன் குடும்பத்தின் சம்மதத்தைப் பதிவு செய்யவும்."
        AppLanguage.KN -> "ಸಲ್ಲಿಸುವ ಮೊದಲು ಕುಟುಂಬದ ಒಪ್ಪಿಗೆಯನ್ನು ದಾಖಲಿಸಿ."
        AppLanguage.MR -> "सादर करण्यापूर्वी कुटुंबाची संमती नोंदवा."
    }

    fun toastEnterInsurerRef(lang: AppLanguage): String = when (lang) {
        AppLanguage.EN -> "Enter insurer reference number."
        AppLanguage.HI -> "कृपया बीमा कंपनी का रेफरेंस नंबर दर्ज करें।"
        AppLanguage.TE -> "బీమా సంస్థ రిఫరెన్స్ నంబర్ నమోదు చేయండి."
        AppLanguage.TA -> "காப்பீட்டு நிறுவன குறிப்பு எண்ணை உள்ளிடவும்."
        AppLanguage.KN -> "ವಿಮಾ ಸಂಸ್ಥೆಯ ರೆಫರೆನ್ಸ್ ಸಂಖ್ಯೆ ನಮೂದಿಸಿ."
        AppLanguage.MR -> "कृपया विमा कंपनीचा संदर्भ क्रमांक टाका."
    }

    fun toastDateSimulated(lang: AppLanguage, days: Int): String = if (days == 0) {
        when (lang) {
            AppLanguage.EN -> "Simulated date reset to today."
            AppLanguage.HI -> "तारीख आज पर रीसेट हो गई।"
            AppLanguage.TE -> "తేదీ నేటికి రీసెట్ చేయబడింది."
            AppLanguage.TA -> "தேதி இன்றைய தேதிக்கு மாற்றப்பட்டது."
            AppLanguage.KN -> "ದಿನಾಂಕವನ್ನು ಇಂದಿಗೆ ಮರುಹೊಂದಿಸಲಾಗಿದೆ."
            AppLanguage.MR -> "तारीख आजच्या दिवसावर रीसेट केली."
        }
    } else {
        when (lang) {
            AppLanguage.EN -> "Simulated date advanced by +$days day(s); reminders updated in Demo SMS Inbox."
            AppLanguage.HI -> "तारीख +$days दिन आगे बढ़ाई गई; डेमो SMS इनबॉक्स में रिमाइंडर अपडेट हुए।"
            AppLanguage.TE -> "తేదీ +$days రోజులు ముందుకు జరిగింది; డెమో SMS ఇన్‌బాక్స్‌లో రిమైండర్లు అప్‌డేట్ అయ్యాయి."
            AppLanguage.TA -> "தேதி +$days நாட்கள் நகர்த்தப்பட்டது; டெமோ SMS இன்பாக்ஸில் நினைவூட்டல்கள் புதுப்பிக்கப்பட்டன."
            AppLanguage.KN -> "ದಿನಾಂಕವನ್ನು +$days ದಿನ ಮುಂದೂಡಲಾಗಿದೆ; ಡೆಮೊ SMS ಇನ್‌ಬಾಕ್ಸ್‌ನಲ್ಲಿ ಜ್ಞಾಪನೆಗಳು ನವೀಕರಿಸಲಾಗಿದೆ."
            AppLanguage.MR -> "तारीख +$days दिवसांनी पुढे नेली; डेमो SMS इनबॉक्समध्ये स्मरणपत्रे अपडेट झाली."
        }
    }

    fun toastDemoReset(lang: AppLanguage): String = when (lang) {
        AppLanguage.EN -> "Demo data reset to initial state."
        AppLanguage.HI -> "डेमो डेटा प्रारंभिक स्थिति में रीसेट किया गया।"
        AppLanguage.TE -> "డెమో డేటా ప్రారంభ స్థితికి రీసెట్ చేయబడింది."
        AppLanguage.TA -> "டெமோ தரவு ஆரம்ப நிலைக்கு மீட்டமைக்கப்பட்டது."
        AppLanguage.KN -> "ಡೆಮೊ ಡೇಟಾ ಆರಂಭಿಕ ಸ್ಥಿತಿಗೆ ಮರುಹೊಂದಿಸಲಾಗಿದೆ."
        AppLanguage.MR -> "डेमो डेटा सुरुवातीच्या स्थितीत रीसेट केला."
    }

    // ==================== CHATBOT PHOTO UPLOAD & VOICE SPEAK ====================

    fun uploadPaperLabel(lang: AppLanguage): String = when (lang) {
        AppLanguage.EN -> "Upload Insurance Paper Photo"
        AppLanguage.HI -> "बीमा कागज़ की फोटो अपलोड करें"
        AppLanguage.TE -> "బీమా కాగితం ఫోటో అప్‌లోడ్ చేయండి"
        AppLanguage.TA -> "காப்பீட்டு ஆவணப் புகைப்படம் பதிவேற்றவும்"
        AppLanguage.KN -> "ವಿಮಾ ಪತ್ರದ ಫೋಟೋ ಅಪ್‌ಲೋಡ್ ಮಾಡಿ"
        AppLanguage.MR -> "विमा कागदपत्राचा फोटो अपलोड करा"
    }

    fun uploadedPaperMessage(lang: AppLanguage): String = when (lang) {
        AppLanguage.EN -> "Uploaded insurance paper photo — please extract all details and explain coverage."
        AppLanguage.HI -> "बीमा कागज़ की फोटो भेजी गई है — कृपया पूरी जानकारी निकालकर सरल शब्दों में समझाएं।"
        AppLanguage.TE -> "బీమా కాగితం ఫోటో అప్‌లోడ్ చేయబడింది — దయచేసి వివరాలను తీసి సులభంగా వివరించండి."
        AppLanguage.TA -> "காப்பீட்டு ஆவணப் புகைப்படம் அனுப்பப்பட்டது — விவரங்களை எடுத்து எளிமையாக விளக்கவும்."
        AppLanguage.KN -> "ವಿಮಾ ಪತ್ರದ ಫೋಟೋ ಅಪ್‌ಲೋಡ್ ಮಾಡಲಾಗಿದೆ — ವಿವರಗಳನ್ನು ತೆಗೆದು ಸರಳವಾಗಿ ವಿವರಿಸಿ."
        AppLanguage.MR -> "विमा कागदपत्राचा फोटो पाठवला आहे — कृपया तपशील काढून सोप्या भाषेत समजावून सांगा."
    }

    fun analyzingPaperLabel(lang: AppLanguage): String = when (lang) {
        AppLanguage.EN -> "Reading insurance paper with Gemini..."
        AppLanguage.HI -> "Gemini से बीमा कागज़ पढ़ा जा रहा है..."
        AppLanguage.TE -> "Gemini ద్వారా బీమా కాగితాన్ని చదువుతున్నాము..."
        AppLanguage.TA -> "Gemini மூலம் காப்பீட்டு ஆவணம் படிக்கப்படுகிறது..."
        AppLanguage.KN -> "Gemini ಮೂಲಕ ವಿಮಾ ಪತ್ರವನ್ನು ಓದಲಾಗುತ್ತಿದೆ..."
        AppLanguage.MR -> "Gemini द्वारे विमा कागदपत्र वाचले जात आहे..."
    }

    fun extractedDetailsHeader(lang: AppLanguage): String = when (lang) {
        AppLanguage.EN -> "Extracted Policy Details"
        AppLanguage.HI -> "कागज़ से निकाली गई पॉलिसी जानकारी"
        AppLanguage.TE -> "పత్రం నుండి సేకరించిన పాలసీ వివరాలు"
        AppLanguage.TA -> "ஆவணத்திலிருந்து எடுக்கப்பட்ட பாலிசி விவரங்கள்"
        AppLanguage.KN -> "ಪತ್ರದಿಂದ ಪಡೆಯಲಾದ ಪಾಲಿಸಿ ವಿವರಗಳು"
        AppLanguage.MR -> "कागदपत्रातून काढलेला पॉलिसी तपशील"
    }

    fun saveToProfilePolicyLabel(lang: AppLanguage): String = when (lang) {
        AppLanguage.EN -> "Save to My Profile & Policies"
        AppLanguage.HI -> "मेरी प्रोफ़ाइल व पॉलिसी में सहेजें"
        AppLanguage.TE -> "నా ప్రొఫైల్ & పాలసీలో సేవ్ చేయండి"
        AppLanguage.TA -> "என் சுயவிவரம் & பாலிசியில் சேமிக்கவும்"
        AppLanguage.KN -> "ನನ್ನ ಪ್ರೊಫೈಲ್ ಮತ್ತು ಪಾಲಿಸಿಯಲ್ಲಿ ಉಳಿಸಿ"
        AppLanguage.MR -> "माझ्या प्रोफाइल व पॉलिसीमध्ये जतन करा"
    }

    fun savedToProfilePolicyLabel(lang: AppLanguage): String = when (lang) {
        AppLanguage.EN -> "Saved to Profile & Policies"
        AppLanguage.HI -> "प्रोफ़ाइल व पॉलिसी में सहेजा गया"
        AppLanguage.TE -> "ప్రొఫైల్ & పాలసీలో సేవ్ అయింది"
        AppLanguage.TA -> "சுயவிவரம் & பாலிசியில் சேமிக்கப்பட்டது"
        AppLanguage.KN -> "ಪ್ರೊಫೈಲ್ ಮತ್ತು ಪಾಲಿಸಿಯಲ್ಲಿ ಉಳಿಸಲಾಗಿದೆ"
        AppLanguage.MR -> "प्रोफाइल व पॉलिसीमध्ये जतन झाले"
    }

    fun toastExtractedPolicySaved(lang: AppLanguage, policyNumber: String): String = when (lang) {
        AppLanguage.EN -> "Saved extracted policy ($policyNumber) to Profile & Policies."
        AppLanguage.HI -> "निकाली गई पॉलिसी ($policyNumber) प्रोफ़ाइल व पॉलिसी में सहेजी गई।"
        AppLanguage.TE -> "పాలసీ ($policyNumber) మీ ప్రొఫైల్ & పాలసీలో సేవ్ చేయబడింది."
        AppLanguage.TA -> "எடுக்கப்பட்ட பாலிசி ($policyNumber) சுயவிவரத்தில் சேமிக்கப்பட்டது."
        AppLanguage.KN -> "ಪಡೆಯಲಾದ ಪಾಲಿಸಿ ($policyNumber) ಪ್ರೊಫೈಲ್‌ನಲ್ಲಿ ಉಳಿಸಲಾಗಿದೆ."
        AppLanguage.MR -> "काढलेली पॉलिसी ($policyNumber) प्रोफाइलमध्ये जतन केली."
    }

    fun memberLabel(lang: AppLanguage): String = when (lang) {
        AppLanguage.EN -> "Member"
        AppLanguage.HI -> "बीमित व्यक्ति"
        AppLanguage.TE -> "బీమా సభ్యుడు"
        AppLanguage.TA -> "காப்பீட்டு உறுப்பினர்"
        AppLanguage.KN -> "ವಿಮಾ ಸದಸ್ಯರು"
        AppLanguage.MR -> "विमा सदस्य"
    }

    fun nomineeLabel(lang: AppLanguage): String = when (lang) {
        AppLanguage.EN -> "Nominee"
        AppLanguage.HI -> "नॉमिनी"
        AppLanguage.TE -> "నామినీ"
        AppLanguage.TA -> "நியமனதாரர்"
        AppLanguage.KN -> "ನಾಮಿನಿ"
        AppLanguage.MR -> "नामनिर्देशित (नॉमिनी)"
    }

    fun sumInsuredLabel(lang: AppLanguage): String = when (lang) {
        AppLanguage.EN -> "Sum Insured"
        AppLanguage.HI -> "बीमा राशि"
        AppLanguage.TE -> "బీమా మొత్తం"
        AppLanguage.TA -> "காப்பீட்டுத் தொகை"
        AppLanguage.KN -> "ವಿಮಾ ಮೊತ್ತ"
        AppLanguage.MR -> "विमा रक्कम"
    }

    fun premiumLabel(lang: AppLanguage): String = when (lang) {
        AppLanguage.EN -> "Premium"
        AppLanguage.HI -> "प्रीमियम"
        AppLanguage.TE -> "ప్రీమియం"
        AppLanguage.TA -> "பிரீமியம்"
        AppLanguage.KN -> "ಪ್ರೀಮಿಯಂ"
        AppLanguage.MR -> "हप्ता (प्रीमियम)"
    }

    fun validityLabel(lang: AppLanguage): String = when (lang) {
        AppLanguage.EN -> "Validity"
        AppLanguage.HI -> "वैधता अवधि"
        AppLanguage.TE -> "చెల్లుబాటు తేదీలు"
        AppLanguage.TA -> "செல்லுபடியாகும் காலம்"
        AppLanguage.KN -> "ಮಾನ್ಯತಾ ಅವಧಿ"
        AppLanguage.MR -> "वैधता कालावधी"
    }

    fun exclusionsLabel(lang: AppLanguage): String = when (lang) {
        AppLanguage.EN -> "Exclusions (Not Covered)"
        AppLanguage.HI -> "क्या कवर नहीं है (Exclusions)"
        AppLanguage.TE -> "కవర్ కానివి (మినహాయింపులు)"
        AppLanguage.TA -> "உள்ளடங்காதவை (விலக்குகள்)"
        AppLanguage.KN -> "ಒಳಗೊಳ್ಳದವುಗಳು (ವಿನಾಯಿತಿಗಳು)"
        AppLanguage.MR -> "समाविष्ट नसलेले (अपवाद)"
    }

    fun tapToSpeakLabel(lang: AppLanguage): String = when (lang) {
        AppLanguage.EN -> "Tap to Speak"
        AppLanguage.HI -> "बोलने के लिए दबाएं"
        AppLanguage.TE -> "మాట్లాడటానికి నొక్కండి"
        AppLanguage.TA -> "பேச அழுத்தவும்"
        AppLanguage.KN -> "ಮಾತನಾಡಲು ಒತ್ತಿರಿ"
        AppLanguage.MR -> "बोलण्यासाठी दाबा"
    }

    fun listeningStopLabel(lang: AppLanguage): String = when (lang) {
        AppLanguage.EN -> "Listening… Tap to Send"
        AppLanguage.HI -> "सुन रहे हैं… भेजने के लिए दबाएं"
        AppLanguage.TE -> "వింటున్నాము… పంపడానికి నొక్కండి"
        AppLanguage.TA -> "கேட்கிறது… அனுப்ப அழுத்தவும்"
        AppLanguage.KN -> "ಕೇಳುತ್ತಿದೆ… ಕಳುಹಿಸಲು ಒತ್ತಿರಿ"
        AppLanguage.MR -> "ऐकत आहे… पाठवण्यासाठी दाबा"
    }

    fun processingVoiceLabel(lang: AppLanguage): String = when (lang) {
        AppLanguage.EN -> "Understanding your voice…"
        AppLanguage.HI -> "आपकी आवाज़ समझ रहे हैं…"
        AppLanguage.TE -> "మీ మాటలను అర్థం చేసుకుంటున్నాము…"
        AppLanguage.TA -> "உங்கள் குரலைப் புரிந்துகொள்கிறது…"
        AppLanguage.KN -> "ನಿಮ್ಮ ಧ್ವನಿಯನ್ನು ಅರ್ಥಮಾಡಿಕೊಳ್ಳುತ್ತಿದೆ…"
        AppLanguage.MR -> "तुमचा आवाज समजून घेत आहे…"
    }

    fun agentSpeakingLabel(lang: AppLanguage): String = when (lang) {
        AppLanguage.EN -> "Bima Saathi is speaking in English…"
        AppLanguage.HI -> "बीमा साथी हिन्दी में बोल रहे हैं…"
        AppLanguage.TE -> "బీమా సాథీ తెలుగులో మాట్లాడుతున్నారు…"
        AppLanguage.TA -> "பீமா சாத்தி தமிழில் பேசுகிறது…"
        AppLanguage.KN -> "ಬೀಮಾ ಸಾಥಿ ಕನ್ನಡದಲ್ಲಿ ಮಾತನಾಡುತ್ತಿದ್ದಾರೆ…"
        AppLanguage.MR -> "विमा साथी मराठीत बोलत आहेत…"
    }

    fun replayVoiceLabel(lang: AppLanguage): String = when (lang) {
        AppLanguage.EN -> "Replay Voice"
        AppLanguage.HI -> "फिर से सुनें"
        AppLanguage.TE -> "మళ్ళీ వినండి"
        AppLanguage.TA -> "மீண்டும் கேள்"
        AppLanguage.KN -> "ಮತ್ತೆ ಕೇಳಿ"
        AppLanguage.MR -> "पुन्हा ऐका"
    }

    fun voiceNotHeardNotice(lang: AppLanguage): String = when (lang) {
        AppLanguage.EN -> "I could not hear clearly. Please tap Speak again or type your reply."
        AppLanguage.HI -> "आवाज़ साफ़ नहीं सुनाई दी। कृपया दोबारा बोलने के लिए दबाएं या टाइप करें।"
        AppLanguage.TE -> "మాట స్పష్టంగా వినిపించలేదు. దయచేసి మళ్ళీ మాట్లాడండి లేదా టైప్ చేయండి."
        AppLanguage.TA -> "குரல் தெளிவாகக் கேட்கவில்லை. மீண்டும் பேச அழுத்தவும் அல்லது தட்டச்சு செய்யவும்."
        AppLanguage.KN -> "ಧ್ವನಿ ಸ್ಪಷ್ಟವಾಗಿ ಕೇಳಿಸಲಿಲ್ಲ. ದಯವಿಟ್ಟು ಮತ್ತೆ ಮಾತನಾಡಿ ಅಥವಾ ಟೈಪ್ ಮಾಡಿ."
        AppLanguage.MR -> "आवाज स्पष्ट ऐकू आला नाही. कृपया पुन्हा बोलण्यासाठी दाबा किंवा टाइप करा."
    }

    fun micUnavailableNotice(lang: AppLanguage): String = when (lang) {
        AppLanguage.EN -> "Microphone unavailable on this device — tap the keyboard icon below to type and still hear voice replies."
        AppLanguage.HI -> "इस डिवाइस पर माइक्रोफ़ोन उपलब्ध नहीं है — नीचे कीबोर्ड आइकन से संदेश भेजें और हिन्दी में आवाज़ सुनें।"
        AppLanguage.TE -> "ఈ పరికరంలో మైక్రోఫోన్ అందుబాటులో లేదు — క్రింది కీబోర్డ్ ఐకాన్‌తో సందేశం పంపి తెలుగులో వాయిస్ సమాధానాలు వినండి."
        AppLanguage.TA -> "இந்த சாதனத்தில் மைக்ரோஃபோன் இல்லை — கீழே உள்ள விசைப்பலகை மூலம் தமிழில் உரையாடலாம்."
        AppLanguage.KN -> "ಈ ಸಾಧನದಲ್ಲಿ ಮೈಕ್ರೊಫೋನ್ ಲಭ್ಯವಿಲ್ಲ — ಕೆಳಗಿನ ಕೀಬೋರ್ಡ್ ಐಕಾನ್ ಬಳಸಿ ಕನ್ನಡದಲ್ಲಿ ಮಾತನಾಡಿ."
        AppLanguage.MR -> "या डिव्हाइसवर मायक्रोफोन उपलब्ध नाही — खालील कीबोर्ड चिन्हाद्वारे मराठीत संवाद साधा."
    }

    fun startingConversationLabel(lang: AppLanguage): String = when (lang) {
        AppLanguage.EN -> "Starting Conversation"
        AppLanguage.HI -> "बातचीत शुरू हो रही है"
        AppLanguage.TE -> "సంభాషణ ప్రారంభమవుతోంది"
        AppLanguage.TA -> "உரையாடல் தொடங்குகிறது"
        AppLanguage.KN -> "ಸಂಭಾಷಣೆ ಪ್ರಾರಂಭವಾಗುತ್ತಿದೆ"
        AppLanguage.MR -> "संभाषण सुरू होत आहे"
    }

    fun preparingVoiceAgentLabel(lang: AppLanguage): String = when (lang) {
        AppLanguage.EN -> "Connecting live voice agent & loading your policies…"
        AppLanguage.HI -> "लाइव वॉइस एजेंट जुड़ रहा है और आपकी पॉलिसी तैयार हो रही है…"
        AppLanguage.TE -> "లైవ్ వాయిస్ ఏజెంట్ కనెక్ట్ అవుతోంది & మీ పాలసీలు లోడ్ అవుతున్నాయి…"
        AppLanguage.TA -> "நேரலை குரல் முகவர் இணைகிறது & உங்கள் பாலிசிகள் தயாராகின்றன…"
        AppLanguage.KN -> "ಲೈವ್ ಧ್ವನಿ ಏಜೆಂಟ್ ಸಂಪರ್ಕಿಸಲಾಗುತ್ತಿದೆ & ನಿಮ್ಮ ಪಾಲಿಸಿಗಳು ಸಿದ್ಧವಾಗುತ್ತಿವೆ…"
        AppLanguage.MR -> "लाइव्ह व्हॉइस एजंट जोडला जात आहे आणि तुमच्या पॉलिसी लोड होत आहेत…"
    }

    fun handsFreeListeningLabel(lang: AppLanguage): String = when (lang) {
        AppLanguage.EN -> "Listening… Speak naturally anytime"
        AppLanguage.HI -> "सुन रहे हैं… जब चाहें सीधे बोलें"
        AppLanguage.TE -> "వింటున్నాము… ఎప్పుడైనా సహజంగా మాట్లాడండి"
        AppLanguage.TA -> "கேட்கிறது… எப்போது வேண்டுமானாலும் இயல்பாகப் பேசுங்கள்"
        AppLanguage.KN -> "ಕೇಳುತ್ತಿದೆ… ಯಾವಾಗ ಬೇಕಾದರೂ ಸಹಜವಾಗಿ ಮಾತನಾಡಿ"
        AppLanguage.MR -> "ऐकत आहे… कधीही नैसर्गिकपणे बोला"
    }

    fun claimEmailCardTitle(lang: AppLanguage): String = when (lang) {
        AppLanguage.EN -> "Insurer Policy Request Email"
        AppLanguage.HI -> "बीमा कंपनी को पॉलिसी अनुरोध ईमेल"
        AppLanguage.TE -> "బీమా సంస్థకు పాలసీ అభ్యర్థన ఇమెయిల్"
        AppLanguage.TA -> "காப்பீட்டு நிறுவன மின்னஞ்சல் கோரிக்கை"
        AppLanguage.KN -> "ವಿಮಾ ಕಂಪನಿಗೆ ಪಾಲಿಸಿ ವಿನಂತಿ ಇಮೇಲ್"
        AppLanguage.MR -> "विमा कंपनीला पॉलिसी विनंती ईमेल"
    }

    fun authorizeAndSendEmailLabel(lang: AppLanguage): String = when (lang) {
        AppLanguage.EN -> "Approve NGO Desk (alluashish04@gmail.com) & Send"
        AppLanguage.HI -> "NGO डेस्क (alluashish04@gmail.com) की अनुमति दें और भेजें"
        AppLanguage.TE -> "NGO డెస్క్ (alluashish04@gmail.com) అనుమతించి పంపండి"
        AppLanguage.TA -> "NGO மின்னஞ்சல் (alluashish04@gmail.com) அனுமதித்து அனுப்பு"
        AppLanguage.KN -> "NGO ಡೆಸ್ಕ್ (alluashish04@gmail.com) ಅನುಮತಿಸಿ ಕಳುಹಿಸಿ"
        AppLanguage.MR -> "NGO डेस्क (alluashish04@gmail.com) ला परवानगी द्या आणि पाठवा"
    }

    fun checkInsurerReplyLabel(lang: AppLanguage): String = when (lang) {
        AppLanguage.EN -> "Check Reply & Fetch Docs"
        AppLanguage.HI -> "जवाब जांचें और दस्तावेज़ लाएं"
        AppLanguage.TE -> "సమాధానం తనిఖీ చేసి పత్రాలు పొందండి"
        AppLanguage.TA -> "பதிலைச் சரிபார்த்து ஆவணங்களைப் பெறுக"
        AppLanguage.KN -> "ಉತ್ತರ ಪರಿಶೀಲಿಸಿ ಮತ್ತು ದಾಖಲೆ ಪಡೆಯಿರಿ"
        AppLanguage.MR -> "उत्तर तपासा आणि कागदपत्रे मिळवा"
    }

    fun waitingForReplyLabel(lang: AppLanguage): String = when (lang) {
        AppLanguage.EN -> "Sent to ashishallu4@gmail.com • Checking for reply…"
        AppLanguage.HI -> "ashishallu4@gmail.com पर भेजा गया • जवाब की जांच हो रही है…"
        AppLanguage.TE -> "ashishallu4@gmail.com కు పంపబడింది • సమాధానం కోసం చూస్తున్నాము…"
        AppLanguage.TA -> "ashishallu4@gmail.com க்கு அனுப்பப்பட்டது • பதிலைச் சரிபார்க்கிறது…"
        AppLanguage.KN -> "ashishallu4@gmail.com ಗೆ ಕಳುಹಿಸಲಾಗಿದೆ • ಉತ್ತರಕ್ಕಾಗಿ ಪರಿಶೀಲಿಸಲಾಗುತ್ತಿದೆ…"
        AppLanguage.MR -> "ashishallu4@gmail.com वर पाठवले • उत्तराची तपासणी सुरू…"
    }

    fun coverageVerifiedTitle(lang: AppLanguage): String = when (lang) {
        AppLanguage.EN -> "Insurer Docs Fetched • Coverage Verified"
        AppLanguage.HI -> "दस्तावेज़ मिल गए • कवरेज सत्यापित"
        AppLanguage.TE -> "పత్రాలు అందాయి • కవరేజ్ ధృవీకరించబడింది"
        AppLanguage.TA -> "ஆவணங்கள் பெறப்பட்டன • காப்பீடு சரிபார்க்கப்பட்டது"
        AppLanguage.KN -> "ದಾಖಲೆಗಳು ಲಭ್ಯ • ವಿಮಾ ಕವರೇಜ್ ದೃಢೀಕರಿಸಲಾಗಿದೆ"
        AppLanguage.MR -> "कागदपत्रे मिळाली • कव्हरेज सत्यापित"
    }

    fun openClaimPacketLabel(lang: AppLanguage): String = when (lang) {
        AppLanguage.EN -> "Open Claim Document PDF"
        AppLanguage.HI -> "क्लेम दस्तावेज़ PDF खोलें"
        AppLanguage.TE -> "క్లెయిమ్ డాక్యుమెంట్ PDF తెరవండి"
        AppLanguage.TA -> "கோரிக்கை ஆவண PDF திறக்கவும்"
        AppLanguage.KN -> "ಕ್ಲೈಮ್ ದಾಖಲೆ PDF ತೆರೆಯಿರಿ"
        AppLanguage.MR -> "दावा दस्तऐवज PDF उघडा"
    }

    fun totalCoverageLabel(lang: AppLanguage): String = when (lang) {
        AppLanguage.EN -> "Total Coverage"
        AppLanguage.HI -> "कुल कवरेज"
        AppLanguage.TE -> "మొత్తం కవరేజ్"
        AppLanguage.TA -> "மொத்த காப்பீடு"
        AppLanguage.KN -> "ಒಟ್ಟು ಕವರೇಜ್"
        AppLanguage.MR -> "एकूण कव्हरेज"
    }

    fun usedCoverageLabel(lang: AppLanguage): String = when (lang) {
        AppLanguage.EN -> "Used Coverage"
        AppLanguage.HI -> "उपयोग किया गया"
        AppLanguage.TE -> "వాడిన కవరేజ్"
        AppLanguage.TA -> "பயன்படுத்தியது"
        AppLanguage.KN -> "ಬಳಸಿದ ಕವರೇಜ್"
        AppLanguage.MR -> "वापरलेले कव्हरेज"
    }

    fun availableCoverageLabel(lang: AppLanguage): String = when (lang) {
        AppLanguage.EN -> "Available Now"
        AppLanguage.HI -> "बचा हुआ कवरेज"
        AppLanguage.TE -> "అందుబాటులో ఉన్నది"
        AppLanguage.TA -> "மீதமுள்ளது"
        AppLanguage.KN -> "ಲಭ್ಯವಿರುವ ಕವರೇಜ್"
        AppLanguage.MR -> "उपलब्ध कव्हरेज"
    }

    fun typeInsteadHint(lang: AppLanguage): String = when (lang) {
        AppLanguage.EN -> "Type a message…"
        AppLanguage.HI -> "संदेश लिखें…"
        AppLanguage.TE -> "సందేశం టైప్ చేయండి…"
        AppLanguage.TA -> "செய்தியைத் தட்டச்சு செய்க…"
        AppLanguage.KN -> "ಸಂದೇಶ ಟೈಪ್ ಮಾಡಿ…"
        AppLanguage.MR -> "संदेश टाइप करा…"
    }

    fun keyboardToggleLabel(lang: AppLanguage): String = when (lang) {
        AppLanguage.EN -> "Type"
        AppLanguage.HI -> "लिखें"
        AppLanguage.TE -> "టైప్"
        AppLanguage.TA -> "தட்டச்சு"
        AppLanguage.KN -> "ಟೈಪ್"
        AppLanguage.MR -> "टाइप"
    }

    fun eligibleClaimShortLabel(lang: AppLanguage): String = when (lang) {
        AppLanguage.EN -> "Eligible Claim"
        AppLanguage.HI -> "पात्र क्लेम"
        AppLanguage.TE -> "అర్హమైన క్లెయిమ్"
        AppLanguage.TA -> "பெறக்கூடிய தொகை"
        AppLanguage.KN -> "ಅರ್ಹ ಕ್ಲೈಮ್"
        AppLanguage.MR -> "पात्र दावा"
    }

    fun eligibleClaimBannerTitle(lang: AppLanguage): String = when (lang) {
        AppLanguage.EN -> "Claim Amount You Can Avail"
        AppLanguage.HI -> "आप जितनी क्लेम राशि प्राप्त कर सकते हैं"
        AppLanguage.TE -> "మీరు పొందగల క్లెయిమ్ మొత్తం"
        AppLanguage.TA -> "நீங்கள் பெறக்கூடிய காப்பீட்டு தொகை"
        AppLanguage.KN -> "ನೀವು ಪಡೆಯಬಹುದಾದ ಕ್ಲೈಮ್ ಮೊತ್ತ"
        AppLanguage.MR -> "तुम्हाला मिळू शकणारी दावा रक्कम"
    }

    fun savedInRecentDocsBadge(lang: AppLanguage): String = when (lang) {
        AppLanguage.EN -> "Saved in Recent Documents"
        AppLanguage.HI -> "'हाल के दस्तावेज़' में सहेजा गया"
        AppLanguage.TE -> "'ఇటీవలి పత్రాలు'లో సేవ్ చేయబడింది"
        AppLanguage.TA -> "'சமீபத்திய ஆவணங்கள்' பகுதியில் சேமிக்கப்பட்டது"
        AppLanguage.KN -> "'ಇತ್ತೀಚಿನ ದಾಖಲೆಗಳು' ನಲ್ಲಿ ಉಳಿಸಲಾಗಿದೆ"
        AppLanguage.MR -> "'अलीकडील कागदपत्रे' मध्ये जतन केले"
    }

    fun claimPaperworkSavedToRecentToast(lang: AppLanguage, eligibleAmount: String): String = when (lang) {
        AppLanguage.EN -> "Insurer docs verified ($eligibleAmount eligible). Claim paperwork saved in Recent Documents!"
        AppLanguage.HI -> "दस्तावेज़ सत्यापित ($eligibleAmount पात्र)। क्लेम पैकेट 'हाल के दस्तावेज़' में सहेजा गया!"
        AppLanguage.TE -> "పత్రాలు ధృవీకరించబడ్డాయి ($eligibleAmount అర్హం). క్లెయిమ్ పత్రం 'ఇటీవలి పత్రాలు'లో సేవ్ చేయబడింది!"
        AppLanguage.TA -> "ஆவணங்கள் சரிபார்க்கப்பட்டன ($eligibleAmount தகுதி). கோரிக்கை ஆவணம் 'சமீபத்திய ஆவணங்கள்' இல் சேமிக்கப்பட்டது!"
        AppLanguage.KN -> "ದಾಖಲೆಗಳು ಪರಿಶೀಲಿಸಲಾಗಿದೆ ($eligibleAmount ಅರ್ಹ). ಕ್ಲೈಮ್ ದಾಖಲೆ 'ಇತ್ತೀಚಿನ ದಾಖಲೆಗಳು' ನಲ್ಲಿ ಉಳಿಸಲಾಗಿದೆ!"
        AppLanguage.MR -> "कागदपत्रे सत्यापित ($eligibleAmount पात्र). दावा दस्तऐवज 'अलीकडील कागदपत्रे' मध्ये जतन केले!"
    }

    fun openPdfLabel(lang: AppLanguage): String = when (lang) {
        AppLanguage.EN -> "Open PDF"
        AppLanguage.HI -> "PDF खोलें"
        AppLanguage.TE -> "PDF తెరవండి"
        AppLanguage.TA -> "PDF திற"
        AppLanguage.KN -> "PDF ತೆರೆಯಿರಿ"
        AppLanguage.MR -> "PDF उघडा"
    }
}
