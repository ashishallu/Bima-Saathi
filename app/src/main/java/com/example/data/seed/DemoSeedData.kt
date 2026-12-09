package com.example.data.seed

import com.example.data.model.AuditLogEntry
import com.example.data.model.CaseStatus
import com.example.data.model.ChecklistRecord
import com.example.data.model.ClaimCase
import com.example.data.model.DemoSmsMessage
import com.example.data.model.FamilyRecord
import com.example.data.model.PolicyRecord
import com.example.data.model.TaskStatus
import com.example.data.model.VerificationStatus
import com.example.data.model.WorkflowTask
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

object DemoSeedData {

    private val isoDateFormat = SimpleDateFormat("yyyy-MM-dd", Locale.US)

    fun formatIsoDate(epochMs: Long): String = isoDateFormat.format(Date(epochMs))

    fun seedChecklists(userId: String): List<ChecklistRecord> = listOf(
        ChecklistRecord(
            id = "chk_A",
            userId = userId,
            schemeCode = "A",
            schemeName = "PMJJBY (Pradhan Mantri Jeevan Jyoti Bima Yojana)",
            claimType = "Death Claim",
            category = "LIFE",
            questions = listOf(
                "What was the full name of the deceased policyholder?",
                "What was the date and cause of death?",
                "Was death within 30 days of joining/rejoining? (If yes, only accidental death is covered)",
                "Who is the nominee on the bank/post office passbook?"
            ),
            mandatoryDocs = listOf(
                "Claim-cum-discharge form",
                "Proof of death (registrar's death certificate, or scheme-accepted alternative)",
                "KYC of nominee/claimant",
                "Nominee's passbook first two pages, statement, or cancelled cheque",
                "Discharge receipt"
            ),
            conditionalDocs = listOf(
                "Proof of nominee's death (if nominee has passed away)",
                "Legal heir or succession certificate (if claimant is not nominee/appointee)",
                "FIR or panchnama and post-mortem or scheme alternative (if accidental death in first 30 days)"
            ),
            optionalDocs = listOf("Aadhaar and PAN (desirable, not mandatory)"),
            deadlineRule = "Report immediately; submit claim form preferably within 30 days of death to the bank or post office branch. Death in first 30 days of joining/rejoining is not payable unless accidental.",
            deadlineHours = 30L * 24L,
            verifierRole = "Bank / Post Office Branch & NGO Helper",
            submissionChannel = "Bank or Post Office branch where PMJJBY is linked",
            sourceName = "LIC / JanSuraksha PMJJBY Claim Process",
            sourceUrl = "https://licindia.in/documents/d/guest/6-claim-settlement-process-1",
            lastCheckedDate = "2026-11-15",
            verificationStatus = VerificationStatus.NEEDS_CONFIRMATION.name,
            guidanceEn = "Report the death right away. Keep the bank passbook, death certificate, and nominee ID ready. Death within the first 30 days of joining is only paid if accidental.",
            guidanceHi = "मृत्यु की सूचना तुरंत दें। बैंक पासबुक, मृत्यु प्रमाणपत्र और नॉमिनी की पहचान तैयार रखें। जुड़ने के पहले 30 दिनों में केवल दुर्घटना से मृत्यु पर ही क्लेम मिलता है।",
            guidanceTe = "మరణ సమాచారాన్ని వెంటనే తెలియజేయండి. బ్యాంక్ పాస్‌బుక్, మరణ ధృవీకరణ పత్రం మరియు నామినీ గుర్తింపు కార్డు సిద్ధంగా ఉంచండి. చేరిన మొదటి 30 రోజుల్లో ప్రమాదవశాత్తు మరణం మాత్రమే వర్తిస్తుంది."
        ),
        ChecklistRecord(
            id = "chk_B",
            userId = userId,
            schemeCode = "B",
            schemeName = "PMSBY (Pradhan Mantri Suraksha Bima Yojana)",
            claimType = "Accidental Death or Permanent Disability",
            category = "ACCIDENT",
            questions = listOf(
                "Did the accident result in death or permanent disability?",
                "When and how did the accident happen?",
                "Was there a police report (FIR/panchnama), hospital treatment, or magistrate certificate?"
            ),
            mandatoryDocs = listOf(
                "PMSBY Claim form",
                "KYC of claimant",
                "Passbook first two pages or bank statement"
            ),
            conditionalDocs = listOf(
                "For death: Proof of death with FIR/panchnama and post-mortem, OR District/Executive Magistrate certificate in prescribed form",
                "For snake bite / fall from tree: Hospital treatment record",
                "For disability: Disability certificate from Civil Surgeon and supporting hospital record"
            ),
            optionalDocs = listOf("Aadhaar and PAN (optional)"),
            deadlineRule = "Preferably within 30 days of the accident, submitted through the bank or post office.",
            deadlineHours = 30L * 24L,
            verifierRole = "Civil Surgeon / Police / Bank Branch",
            submissionChannel = "Bank or Post Office branch",
            sourceName = "JanSuraksha PMSBY Claim Form",
            sourceUrl = "https://jansuraksha.gov.in/files/PMSBY/ENGLISH/CLAIMFORM.pdf",
            lastCheckedDate = "2026-11-15",
            verificationStatus = VerificationStatus.NEEDS_CONFIRMATION.name,
            guidanceEn = "Submit within 30 days at your bank/post office. For snake bite or tree fall, keep hospital records; for disability, get a Civil Surgeon disability certificate.",
            guidanceHi = "दुर्घटना के 30 दिनों के भीतर बैंक या डाकघर में जमा करें। सांप काटने या पेड़ से गिरने पर अस्पताल के कागज़ रखें; दिव्यांगता पर सिविल सर्जन का प्रमाणपत्र लें।",
            guidanceTe = "ప్రమాదం జరిగిన 30 రోజుల్లో బ్యాంక్ లేదా పోస్ట్ ఆఫీస్‌లో దరఖాస్తు చేయండి. పాముకాటు లేదా చెట్టు పైనుండి పడిన కేసుల్లో ఆసుపత్రి రికార్డులు ఉంచండి; వైకల్యానికి సివిల్ సర్జన్ సర్టిఫికేట్ అవసరం."
        ),
        ChecklistRecord(
            id = "chk_C",
            userId = userId,
            schemeCode = "C",
            schemeName = "PMFBY (Pradhan Mantri Fasal Bima Yojana)",
            claimType = "Crop Localised Calamity & Post-Harvest Loss",
            category = "CROP",
            questions = listOf(
                "Which crop was damaged and what is the survey number and area?",
                "What was the sowing date?",
                "What caused the damage (hail, landslide, inundation, cyclone, unseasonal rain) and exact date/time of loss?",
                "Which bank branch holds your crop loan / KCC account?"
            ),
            mandatoryDocs = listOf(
                "PMFBY Claim intimation / form",
                "Land record (RoR/Khatauni) or tenancy proof",
                "Crop sowing certificate",
                "Bank passbook",
                "Photos of damaged crop",
                "Identity proof"
            ),
            conditionalDocs = listOf(
                "Post-harvest loss: proof crop was cut and spread in field for drying within 2 weeks after harvest"
            ),
            optionalDocs = listOf("Weather advisory or local panchayat note"),
            deadlineRule = "URGENT: Intimate within 72 hours of the event via helpline 14447, insurer, bank, agriculture department, district officials, or Crop Insurance app. Post-harvest cover is limited to 2 weeks after harvest for specified perils.",
            deadlineHours = 72L,
            verifierRole = "Insurer's Surveyor",
            submissionChannel = "Crop Insurance Helpline 14447, Crop Insurance App, Insurer, Bank, or Agriculture Dept",
            sourceName = "PMFBY Official Portal",
            sourceUrl = "https://pmfby.gov.in",
            lastCheckedDate = "2026-11-15",
            verificationStatus = VerificationStatus.NEEDS_CONFIRMATION.name,
            guidanceEn = "URGENT 72-HOUR RULE: Report crop damage within 72 hours on helpline 14447 or Crop Insurance app. Take clear photos of the damaged field.",
            guidanceHi = "अत्यावश्यक 72 घंटे नियम: फसल नुकसान की सूचना 72 घंटे के भीतर 14447 हेल्पलाइन या क्रॉप इंश्योरेंस ऐप पर दें। खराब फसल की फोटो जरूर लें।",
            guidanceTe = "అత్యవసర 72 గంటల నియమం: పంట నష్టం జరిగిన 72 గంటల్లోపు 14447 హెల్ప్‌లైన్ లేదా క్రాప్ ఇన్సూరెన్స్ యాప్‌లో తెలియజేయండి. నష్టపోయిన పంట ఫోటోలు తీయండి."
        ),
        ChecklistRecord(
            id = "chk_D",
            userId = userId,
            schemeCode = "D",
            schemeName = "PMFBY (Pradhan Mantri Fasal Bima Yojana)",
            claimType = "Crop Widespread Yield Loss",
            category = "CROP",
            questions = listOf(
                "Is the crop loss affecting the whole village or area?",
                "Have you confirmed your crop insurance enrolment/receipt for this season?",
                "What crop and survey number were insured?"
            ),
            mandatoryDocs = listOf(
                "Enrolment receipt / bank premium deduction proof",
                "Land record / tenancy proof",
                "Bank passbook"
            ),
            conditionalDocs = listOf(
                "If unsure whether loss is localised or widespread, also file a 72-hour intimation right away"
            ),
            optionalDocs = listOf("Photos of crop condition"),
            deadlineRule = "Assessed automatically for the notified area from Crop Cutting Experiment (CCE) yield data. Still record the loss and report immediately if unsure whether localised calamity applies.",
            deadlineHours = -1L,
            verifierRole = "District Agriculture & CCE Yield Team",
            submissionChannel = "Automatic area yield assessment; check enrolment with Bank / CSC / 14447",
            sourceName = "PMFBY Official Portal",
            sourceUrl = "https://pmfby.gov.in",
            lastCheckedDate = "2026-11-15",
            verificationStatus = VerificationStatus.NEEDS_CONFIRMATION.name,
            guidanceEn = "Widespread yield loss is measured for your whole village area from yield data. Check your enrolment and still report the loss immediately if unsure which type applies.",
            guidanceHi = "व्यापक उपज हानि पूरे क्षेत्र के उपज आंकड़ों से तय होती है। अपना पंजीकरण जांचें और संदेह होने पर भी नुकसान की सूचना तुरंत दर्ज करें।",
            guidanceTe = "విస్తృత దిగుబడి నష్టాన్ని గ్రామ స్థాయి పంట దిగుబడి డేటా ఆధారంగా లెక్కిస్తారు. మీ నమోదును తనిఖీ చేసి, సందేహం ఉన్నా వెంటనే నష్టాన్ని నమోదు చేయండి."
        ),
        ChecklistRecord(
            id = "chk_E",
            userId = userId,
            schemeCode = "E",
            schemeName = "Livestock Insurance (National Livestock Mission / Private Cattle Policy)",
            claimType = "Animal Death",
            category = "LIVESTOCK",
            questions = listOf(
                "What animal died (cow, buffalo, goat) and what is the ear tag number?",
                "When and where did the animal die, and what happened?",
                "Is the animal body still in place? (Do NOT move or dispose of the body before vet and insurer say so)"
            ),
            mandatoryDocs = listOf(
                "Claim intimation",
                "Insurance policy",
                "Livestock claim form",
                "Veterinary post-mortem report"
            ),
            conditionalDocs = listOf(
                "Ear tag (number and surrender) as per policy",
                "Photos showing the animal and ear tag as per policy",
                "Owner identity proof as per policy",
                "Bank passbook as per policy"
            ),
            optionalDocs = listOf("Treatment papers before death"),
            deadlineRule = "URGENT: Inform the insurer immediately. Time limit depends on the specific policy or state scheme — never assume a fixed number of hours unless stated in the saved policy. Do NOT move or dispose of the body before the vet and insurer say so.",
            deadlineHours = -1L,
            verifierRole = "Veterinary Doctor",
            submissionChannel = "Insurer Livestock Desk / State Animal Husbandry Dept / NGO Helper",
            sourceName = "National Livestock Mission Portal Guidance",
            sourceUrl = "https://www.business-standard.com/industry/news/centre-launches-livestock-insurance-portal-to-address-gaps-what-changes-126093000751_1.html",
            lastCheckedDate = "2026-11-15",
            verificationStatus = VerificationStatus.NEEDS_CONFIRMATION.name,
            guidanceEn = "URGENT: Inform the insurer immediately. Do NOT move or bury the animal before the veterinary doctor and insurer inspect it and take ear-tag photos.",
            guidanceHi = "अत्यावश्यक: बीमा कंपनी को तुरंत बताएं। पशु चिकित्सक और बीमा अधिकारी के देखने से पहले पशु के शरीर को न हटाएं और न दफनाएं।",
            guidanceTe = "అత్యవసరము: బీమా సంస్థకు వెంటనే తెలియజేయండి. పశువైద్యుడు మరియు బీమా అధికారి అనుమతి లేకుండా జంతువు మృతదేహాన్ని కదపవద్దు లేదా ఖననం చేయవద్దు."
        ),
        ChecklistRecord(
            id = "chk_F",
            userId = userId,
            schemeCode = "F",
            schemeName = "Health Insurance (Cashless)",
            claimType = "Cashless Hospitalisation",
            category = "HEALTH",
            questions = listOf(
                "Which hospital is the patient admitted to, and is it a network hospital?",
                "Has the hospital insurance desk been informed at admission?"
            ),
            mandatoryDocs = listOf(
                "Health card or policy number",
                "Photo ID of patient",
                "Hospital's pre-authorisation form"
            ),
            conditionalDocs = listOf("Doctor's admission advice and initial investigation notes"),
            optionalDocs = listOf("Previous prescriptions"),
            deadlineRule = "Inform the hospital insurance desk immediately at admission (for planned admission, check policy pre-auth hours).",
            deadlineHours = -1L,
            verifierRole = "Hospital TPA / Insurance Desk",
            submissionChannel = "Hospital Insurance / TPA Desk",
            sourceName = "Standard Health Policy Terms",
            sourceUrl = "https://irdai.gov.in",
            lastCheckedDate = "2026-11-15",
            verificationStatus = VerificationStatus.NEEDS_CONFIRMATION.name,
            guidanceEn = "Tell the hospital's insurance desk as soon as the patient is admitted. Show your health card, photo ID, and ask them to send the pre-authorisation form.",
            guidanceHi = "भर्ती होते ही अस्पताल के बीमा डेस्क को बताएं। हेल्थ कार्ड और फोटो आईडी दिखाकर प्री-ऑथराइजेशन फॉर्म भेजने को कहें।",
            guidanceTe = "ఆసుపత్రిలో చేరిన వెంటనే ఇన్సూరెన్స్ డెస్క్‌కు తెలియజేయండి. హెల్త్ కార్డ్, ఫోటో ఐడీ చూపించి ప్రీ-ఆథరైజేషన్ ఫారం పంపమని అడగండి."
        ),
        ChecklistRecord(
            id = "chk_G",
            userId = userId,
            schemeCode = "G",
            schemeName = "Health Insurance (Reimbursement)",
            claimType = "Medical Reimbursement",
            category = "HEALTH",
            questions = listOf(
                "What were the admission and discharge dates?",
                "Was the hospitalisation due to illness or accident?",
                "Do you have all original hospital bills, receipts, and discharge summary?"
            ),
            mandatoryDocs = listOf(
                "Health claim form",
                "Discharge summary",
                "Original hospital bills and payment receipts",
                "Doctor prescriptions",
                "Diagnostic test reports",
                "Identity proof",
                "Bank proof (passbook / cancelled cheque)"
            ),
            conditionalDocs = listOf(
                "FIR or medico-legal certificate (MLC) if hospitalisation was due to an accident"
            ),
            optionalDocs = listOf("Pharmacy GST invoices and break-up bills"),
            deadlineRule = "Intimation and submission deadlines come strictly from your saved policy terms.",
            deadlineHours = -1L,
            verifierRole = "Treating Doctor / NGO Helper",
            submissionChannel = "Insurer TPA Portal or Branch Office",
            sourceName = "Standard Health Policy Terms",
            sourceUrl = "https://irdai.gov.in",
            lastCheckedDate = "2026-11-15",
            verificationStatus = VerificationStatus.NEEDS_CONFIRMATION.name,
            guidanceEn = "Keep all ORIGINAL bills, receipts, prescriptions, lab reports, and discharge summary safely. Deadlines come from your saved policy.",
            guidanceHi = "अस्पताल के सभी मूल (Original) बिल, रसीदें, पर्चे, जांच रिपोर्ट और डिस्चार्ज समरी संभाल कर रखें। समय-सीमा आपकी पॉलिसी के अनुसार होती है।",
            guidanceTe = "అసలు (Original) ఆసుపత్రి బిల్లులు, రసీదులు, మందుల చీటీలు, పరీక్ష రిపోర్టులు మరియు డిశ్చార్జ్ సమ్మరీ భద్రంగా ఉంచండి. గడువు మీ పాలసీపై ఆధారపడి ఉంటుంది."
        ),
        ChecklistRecord(
            id = "chk_H",
            userId = userId,
            schemeCode = "H",
            schemeName = "Ayushman Bharat PM-JAY",
            claimType = "Cashless Empanelled Hospital Treatment",
            category = "HEALTH",
            questions = listOf(
                "Is the family visiting an empanelled Ayushman hospital?",
                "Do you have your Ayushman card or family ID / ration card?"
            ),
            mandatoryDocs = listOf(
                "Identity proof (ID card)",
                "Ayushman card or family ID proof"
            ),
            conditionalDocs = listOf("Referral slip if required for specific package"),
            optionalDocs = listOf("Previous medical records"),
            deadlineRule = "Cashless ONLY at empanelled hospitals via the Ayushman Mitra desk and helpline 14555. Do NOT create a reimbursement claim.",
            deadlineHours = -1L,
            verifierRole = "Hospital Ayushman Mitra Desk",
            submissionChannel = "Hospital Ayushman Desk & Helpline 14555 (Cashless only)",
            sourceName = "National Health Authority PM-JAY",
            sourceUrl = "https://pmjay.gov.in",
            lastCheckedDate = "2026-11-15",
            verificationStatus = VerificationStatus.NEEDS_CONFIRMATION.name,
            guidanceEn = "Ayushman Bharat PM-JAY gives cashless treatment ONLY at empanelled hospitals. Go to the hospital's Ayushman desk or call 14555. Do not file a reimbursement claim.",
            guidanceHi = "आयुष्मान भारत PM-JAY केवल सूचीबद्ध अस्पतालों में कैशलेस इलाज देता है। अस्पताल के आयुष्मान डेस्क पर जाएं या 14555 पर कॉल करें। इसमें रीइंबर्समेंट क्लेम नहीं बनता।",
            guidanceTe = "ఆయుష్మాన్ భారత్ PM-JAY ఎంప్యానెల్ చేసిన ఆసుపత్రులలో మాత్రమే క్యాష్‌లెస్ చికిత్స అందిస్తుంది. ఆసుపత్రి ఆయుష్మాన్ డెస్క్ వద్దకు వెళ్లండి లేదా 14555 కు కాల్ చేయండి. రీయింబర్స్‌మెంట్ క్లెయిమ్ వేయకూడదు."
        ),
        ChecklistRecord(
            id = "chk_I",
            userId = userId,
            schemeCode = "I",
            schemeName = "Private Life Insurance",
            claimType = "Death Claim",
            category = "LIFE",
            questions = listOf(
                "What was the date, place, and cause of death?",
                "Do you have the original policy bond or has it been lost?",
                "Who is the named nominee?"
            ),
            mandatoryDocs = listOf(
                "Claim form",
                "Death certificate",
                "Policy document or lost-policy declaration",
                "Nominee KYC",
                "Bank proof"
            ),
            conditionalDocs = listOf(
                "Medical records / hospital treatment papers (if illness death)",
                "FIR and post-mortem report (if unnatural or accidental death)",
                "Legal heir proof (if nominee is deceased or not listed)"
            ),
            optionalDocs = listOf("Employer / village certificate if requested"),
            deadlineRule = "Intimate the insurer promptly as per policy terms.",
            deadlineHours = -1L,
            verifierRole = "NGO Helper / Branch Verification",
            submissionChannel = "Private Life Insurer Branch or Claims Portal",
            sourceName = "Policy Terms & IRDAI Guidelines",
            sourceUrl = "https://irdai.gov.in",
            lastCheckedDate = "2026-11-15",
            verificationStatus = VerificationStatus.NEEDS_CONFIRMATION.name,
            guidanceEn = "Collect the death certificate, nominee ID, bank proof, and policy bond (or ask our helper for a lost-policy declaration).",
            guidanceHi = "मृत्यु प्रमाणपत्र, नॉमिनी के पहचान पत्र, बैंक प्रमाण और पॉलिसी कागज़ (या खो जाने पर डुप्लीकेट घोषणा पत्र) इकट्ठा करें।",
            guidanceTe = "మరణ ధృవీకరణ పత్రం, నామినీ గుర్తింపు, బ్యాంక్ వివరాలు మరియు పాలసీ పత్రం (లేదా పోయినట్లయితే డిక్లరేషన్) సేకరించండి."
        ),
        ChecklistRecord(
            id = "chk_J",
            userId = userId,
            schemeCode = "J",
            schemeName = "Private Personal Accident Policy",
            claimType = "Accidental Death or Disability",
            category = "ACCIDENT",
            questions = listOf(
                "Is this claim for accidental death or permanent/partial disability?",
                "What is the date, time, and location of the accident?",
                "Was an FIR/MLC registered and post-mortem or disability certificate issued?"
            ),
            mandatoryDocs = listOf(
                "Accident claim form",
                "FIR or medico-legal record (MLC)",
                "Bank proof"
            ),
            conditionalDocs = listOf(
                "For death: Death certificate, post-mortem or doctor's cause-of-death certificate, nominee KYC",
                "For disability: Government hospital disability certificate, treatment papers and test reports"
            ),
            optionalDocs = listOf("Photos or witness statement if available"),
            deadlineRule = "Intimation limit comes strictly from the saved private policy terms.",
            deadlineHours = -1L,
            verifierRole = "Doctor / Police / Insurer Investigator",
            submissionChannel = "Private Insurer Claims Desk",
            sourceName = "Private Accident Policy Terms",
            sourceUrl = "https://irdai.gov.in",
            lastCheckedDate = "2026-11-15",
            verificationStatus = VerificationStatus.NEEDS_CONFIRMATION.name,
            guidanceEn = "Keep the FIR or hospital MLC record ready. Check your saved policy for the exact intimation days.",
            guidanceHi = "FIR या अस्पताल की MLC रिपोर्ट तैयार रखें। सूचना देने के दिनों के लिए अपनी सहेजी गई पॉलिसी देखें।",
            guidanceTe = "FIR లేదా ఆసుపత్రి MLC రికార్డు సిద్ధంగా ఉంచండి. తెలియజేయాల్సిన గడువు కోసం మీ సేవ్ చేసిన పాలసీని చూడండి."
        ),
        ChecklistRecord(
            id = "chk_K",
            userId = userId,
            schemeCode = "K",
            schemeName = "Other Government-Supported Scheme",
            claimType = "Generic Scheme Intake",
            category = "OTHER",
            questions = listOf(
                "What is the name of the government or state scheme?",
                "What happened and when did the event take place?",
                "Which department, bank, or village office enrolled your family?"
            ),
            mandatoryDocs = listOf(
                "Scheme enrolment card or receipt (to be confirmed by helper)"
            ),
            conditionalDocs = listOf(
                "Supporting event proof — helper will add the exact checklist after verifying official rules"
            ),
            optionalDocs = listOf(),
            deadlineRule = "I need to confirm the exact deadline with our NGO helper; creating a helper task right away.",
            deadlineHours = -1L,
            verifierRole = "NGO Helper (Checklist Verification)",
            submissionChannel = "Confirmed by NGO Helper after checking official scheme rules",
            sourceName = "Pending Helper Verification",
            sourceUrl = "",
            lastCheckedDate = "2026-11-15",
            verificationStatus = VerificationStatus.NEEDS_CONFIRMATION.name,
            guidanceEn = "We do not have a verified checklist for this scheme yet. I will record your details now and create a task for the NGO helper to confirm the exact papers.",
            guidanceHi = "इस योजना की पक्की सूची अभी सिस्टम में नहीं है। मैं आपकी जानकारी दर्ज कर रहा हूँ और NGO मददगार के लिए जांच कार्य बना रहा हूँ।",
            guidanceTe = "ఈ పథకానికి సంబంధించిన ధృవీకరించిన జాబితా ఇంకా లేదు. నేను మీ వివరాలను నమోదు చేసి, సరైన పత్రాలను నిర్ధారించడానికి NGO సహాయకుడికి టాస్క్ సృష్టిస్తాను."
        )
    )

    fun seedFamilies(userId: String): List<FamilyRecord> = listOf(
        FamilyRecord(
            id = "fam_en_anand",
            userId = userId,
            headName = "Anand Rao",
            village = "Suryapet Palli",
            district = "Suryapet",
            language = "EN",
            registeredMobile = "9876543210",
            dob = "1978-05-14",
            panMasked = "ABCPK****Z",
            deceasedFlag = false,
            incapacitatedFlag = false,
            nomineeName = "Kavitha Rao",
            nomineeMobile = "9876543211",
            nomineeMinorFlag = false,
            appointeeName = "",
            legalHeirName = "Kavitha Rao",
            members = listOf(
                mapOf("name" to "Anand Rao", "relation" to "Head", "dob" to "1978-05-14"),
                mapOf("name" to "Kavitha Rao", "relation" to "Spouse / Nominee", "dob" to "1982-08-22")
            ),
            failedOtpAttempts = 0L,
            lockedUntilEpochMs = 0L,
            consentRecorded = true
        ),
        FamilyRecord(
            id = "fam_hi_rameshwar",
            userId = userId,
            headName = "Rameshwar Yadav",
            village = "Rampur Kalan",
            district = "Varanasi",
            language = "HI",
            registeredMobile = "9811223344",
            dob = "1972-09-20",
            panMasked = "DFGPY****L",
            deceasedFlag = false,
            incapacitatedFlag = false,
            nomineeName = "Sunita Devi",
            nomineeMobile = "9811223355",
            nomineeMinorFlag = false,
            appointeeName = "",
            legalHeirName = "Sunita Devi",
            members = listOf(
                mapOf("name" to "Rameshwar Yadav", "relation" to "Head", "dob" to "1972-09-20"),
                mapOf("name" to "Sunita Devi", "relation" to "Spouse / Nominee", "dob" to "1976-03-11")
            ),
            failedOtpAttempts = 0L,
            lockedUntilEpochMs = 0L,
            consentRecorded = true
        ),
        FamilyRecord(
            id = "fam_te_lakshmi",
            userId = userId,
            headName = "Lakshmi Narasamma",
            village = "Chintapalli",
            district = "Nalgonda",
            language = "TE",
            registeredMobile = "9848012345",
            dob = "1980-11-02",
            panMasked = "MNQPL****R",
            deceasedFlag = false,
            incapacitatedFlag = false,
            nomineeName = "Srinivasulu",
            nomineeMobile = "9848012346",
            nomineeMinorFlag = false,
            appointeeName = "",
            legalHeirName = "Srinivasulu",
            members = listOf(
                mapOf("name" to "Lakshmi Narasamma", "relation" to "Head", "dob" to "1980-11-02"),
                mapOf("name" to "Srinivasulu", "relation" to "Son / Nominee", "dob" to "2001-04-17")
            ),
            failedOtpAttempts = 0L,
            lockedUntilEpochMs = 0L,
            consentRecorded = true
        )
    )

    fun seedPolicies(userId: String, nowEpochMs: Long): List<PolicyRecord> {
        val dayMs = 86_400_000L
        return listOf(
            PolicyRecord(
                id = "pol_pmfby_101",
                userId = userId,
                familyId = "fam_en_anand",
                memberName = "Anand Rao",
                insurer = "Agriculture Insurance Company (PMFBY)",
                schemeCode = "C",
                schemeName = "PMFBY Kharif Paddy Cover",
                policyNumber = "PMFBY-2026-88412",
                nomineeName = "Kavitha Rao",
                sumInsured = "Rs 1,20,000 (3 acres Paddy)",
                premium = "Rs 2,400",
                startDate = formatIsoDate(nowEpochMs - 90 * dayMs),
                endDate = formatIsoDate(nowEpochMs + 120 * dayMs),
                exclusions = listOf(
                    "Loss caused by war or nuclear perils",
                    "Preventable damage due to negligence after harvest past 14 days"
                ),
                coverageDetails = "Covers localised calamities (hailstorm, landslide, inundation, cloudburst) and post-harvest loss up to 14 days for Paddy in Survey No. 42, Suryapet Palli. Intimation within 72 hours.",
                intimationHours = 72L,
                humanConfirmed = true,
                lostPolicyFlag = false
            ),
            PolicyRecord(
                id = "pol_hlt_102",
                userId = userId,
                familyId = "fam_en_anand",
                memberName = "Anand Rao & Kavitha Rao",
                insurer = "Gramin Suraksha Health",
                schemeCode = "G",
                schemeName = "Family Floater Health Reimbursement",
                policyNumber = "GSH-2025-44109",
                nomineeName = "Kavitha Rao",
                sumInsured = "Rs 2,00,000",
                premium = "Rs 4,200 / year",
                startDate = formatIsoDate(nowEpochMs - 359 * dayMs),
                endDate = formatIsoDate(nowEpochMs + 6 * dayMs), // Expiring in 6 days -> triggers 7-day renewal alert!
                exclusions = listOf(
                    "First 30-day waiting period except accidents",
                    "Pre-existing illnesses during first 24 months",
                    "Cosmetic or non-medical consumables"
                ),
                coverageDetails = "In-patient hospitalisation reimbursement up to Rs 2,00,000. Claim intimation within 7 days of admission and submission within 15 days of discharge.",
                intimationHours = 168L,
                humanConfirmed = true,
                lostPolicyFlag = false
            ),
            PolicyRecord(
                id = "pol_liv_201",
                userId = userId,
                familyId = "fam_hi_rameshwar",
                memberName = "Rameshwar Yadav",
                insurer = "NLM Pashudhan Bima / United Rural Cattle",
                schemeCode = "E",
                schemeName = "Livestock Cattle Cover (Murrah Buffalo Tag #NL-4421)",
                policyNumber = "NLM-CAT-2026-3109",
                nomineeName = "Sunita Devi",
                sumInsured = "Rs 65,000",
                premium = "Rs 1,950",
                startDate = formatIsoDate(nowEpochMs - 140 * dayMs),
                endDate = formatIsoDate(nowEpochMs + 225 * dayMs),
                exclusions = listOf(
                    "Missing ear tag without prior replacement notice",
                    "Disposal of carcass before vet post-mortem and insurer inspection"
                ),
                coverageDetails = "Covers death of insured Murrah Buffalo (Ear Tag #NL-4421) due to disease or accident. Inform insurer immediately; do not move carcass before vet visit.",
                intimationHours = 0L, // Policy does not state fixed hours -> never guess!
                humanConfirmed = true,
                lostPolicyFlag = false
            ),
            PolicyRecord(
                id = "pol_pmjjby_202",
                userId = userId,
                familyId = "fam_hi_rameshwar",
                memberName = "Rameshwar Yadav",
                insurer = "LIC / State Rural Bank (PMJJBY)",
                schemeCode = "A",
                schemeName = "PMJJBY Life Cover",
                policyNumber = "PMJJBY-RMP-7741",
                nomineeName = "Sunita Devi",
                sumInsured = "Rs 2,00,000",
                premium = "Rs 436 / year",
                startDate = formatIsoDate(nowEpochMs - 180 * dayMs),
                endDate = formatIsoDate(nowEpochMs + 185 * dayMs),
                exclusions = listOf(
                    "Non-accidental death within first 30 days of joining or rejoining"
                ),
                coverageDetails = "Term life cover of Rs 2,00,000 linked to savings bank account. Nominee: Sunita Devi (9811223355).",
                intimationHours = 720L,
                humanConfirmed = true,
                lostPolicyFlag = false
            ),
            PolicyRecord(
                id = "pol_pmsby_301",
                userId = userId,
                familyId = "fam_te_lakshmi",
                memberName = "Lakshmi Narasamma",
                insurer = "State Cooperative Bank (PMSBY)",
                schemeCode = "B",
                schemeName = "PMSBY Personal Accident",
                policyNumber = "PMSBY-CHT-5502",
                nomineeName = "Srinivasulu",
                sumInsured = "Rs 2,00,000 (Death/Total Disability), Rs 1,00,000 (Partial)",
                premium = "Rs 20 / year",
                startDate = formatIsoDate(nowEpochMs - 200 * dayMs),
                endDate = formatIsoDate(nowEpochMs + 165 * dayMs),
                exclusions = listOf(
                    "Self-inflicted injury or suicide",
                    "Natural death unrelated to accident"
                ),
                coverageDetails = "Covers accidental death and permanent disability including snake bite or fall from tree with hospital/magistrate documentation.",
                intimationHours = 720L,
                humanConfirmed = true,
                lostPolicyFlag = false
            ),
            PolicyRecord(
                id = "pol_pmjay_302",
                userId = userId,
                familyId = "fam_te_lakshmi",
                memberName = "Lakshmi Narasamma Household",
                insurer = "National Health Authority (PM-JAY)",
                schemeCode = "H",
                schemeName = "Ayushman Bharat PM-JAY",
                policyNumber = "PMJAY-TG-993012",
                nomineeName = "Srinivasulu",
                sumInsured = "Rs 5,00,000 / family / year (Cashless)",
                premium = "Government-supported",
                startDate = formatIsoDate(nowEpochMs - 300 * dayMs),
                endDate = formatIsoDate(nowEpochMs + 365 * dayMs),
                exclusions = listOf(
                    "Outpatient (OPD) expenses not linked to listed hospital package",
                    "Non-empanelled private hospitals (cashless only at empanelled hospitals)"
                ),
                coverageDetails = "Cashless secondary and tertiary hospital care at empanelled hospitals. Helpline 14555. Do not file reimbursement claims.",
                intimationHours = 0L,
                humanConfirmed = true,
                lostPolicyFlag = false
            )
        )
    }

    fun seedCases(userId: String, nowEpochMs: Long): List<ClaimCase> {
        val hourMs = 3_600_000L
        val dayMs = 86_400_000L
        val cropEventMs = nowEpochMs - 66 * hourMs // 66 hours ago -> 6 hours left in 72h limit!
        val cropDeadlineMs = cropEventMs + 72 * hourMs
        val healthEventMs = nowEpochMs - 4 * dayMs
        val buffaloEventMs = nowEpochMs - 5 * hourMs

        return listOf(
            ClaimCase(
                id = "case_bs_2026_0001",
                userId = userId,
                caseNumber = "BS-2026-0001",
                familyId = "fam_en_anand",
                policyId = "pol_pmfby_101",
                claimantName = "Anand Rao",
                claimantMobile = "9876543210",
                schemeCode = "C",
                claimType = "PMFBY Crop: Localised Calamity",
                status = CaseStatus.DOCUMENTS_PENDING.name,
                eventDate = formatIsoDate(cropEventMs),
                eventTime = "06:30",
                eventEpochMs = cropEventMs,
                eventPlace = "Survey No. 42, Suryapet Palli",
                incidentDescription = "Unseasonal hailstorm and heavy rain flattened 3 acres of ripening paddy crop.",
                answers = mapOf(
                    "Crop" to "Paddy",
                    "Survey Number" to "42",
                    "Area" to "3 acres",
                    "Sowing Date" to "2026-07-15",
                    "Cause" to "Hailstorm & waterlogging",
                    "Bank" to "Telangana Grameena Bank, Suryapet"
                ),
                documentStatuses = mapOf(
                    "PMFBY Claim intimation / form" to "RECEIVED",
                    "Land record (RoR/Khatauni) or tenancy proof" to "RECEIVED",
                    "Crop sowing certificate" to "MISSING",
                    "Bank passbook" to "RECEIVED",
                    "Photos of damaged crop" to "MISSING",
                    "Identity proof" to "RECEIVED"
                ),
                deadlineEpochMs = cropDeadlineMs,
                deadlineLabel = "URGENT: 72-hour PMFBY intimation limit (~6h remaining)",
                assignedHelper = "Meera Reddy",
                assignedVerifier = "Insurer's Surveyor",
                submissionChannel = "Crop Insurance Helpline 14447 / Crop Insurance App",
                insurerReferenceNumber = "",
                rejectionReason = "",
                settlementAmount = "",
                helperApproved = false,
                consentToStore = true,
                consentToShareVerifier = true,
                consentToSubmit = false,
                unverifiedIntakeFlag = false,
                duplicateWarning = "",
                transcript = listOf(
                    "Caller: Heavy hailstorm ruined my paddy crop three days ago.",
                    "Bima Saathi: Please note the 72-hour deadline is very close. Let us finish your survey number and damage photos today."
                ),
                history = listOf(
                    "Created intake BS-2026-0001 for PMFBY Localised Calamity",
                    "Consent to store and share with surveyor recorded"
                ),
                language = "EN"
            ),
            ClaimCase(
                id = "case_bs_2026_0002",
                userId = userId,
                caseNumber = "BS-2026-0002",
                familyId = "fam_en_anand",
                policyId = "pol_hlt_102",
                claimantName = "Anand Rao",
                claimantMobile = "9876543210",
                schemeCode = "G",
                claimType = "Health: Reimbursement",
                status = CaseStatus.HELPER_REVIEW.name,
                eventDate = formatIsoDate(healthEventMs),
                eventTime = "14:00",
                eventEpochMs = healthEventMs,
                eventPlace = "Area Hospital, Suryapet",
                incidentDescription = "Kavitha Rao admitted for 3 days with high fever and typhoid treatment.",
                answers = mapOf(
                    "Patient" to "Kavitha Rao",
                    "Hospital" to "Area Hospital, Suryapet",
                    "Admission Date" to formatIsoDate(healthEventMs),
                    "Discharge Date" to formatIsoDate(healthEventMs + 2 * dayMs)
                ),
                documentStatuses = mapOf(
                    "Health claim form" to "RECEIVED",
                    "Discharge summary" to "RECEIVED",
                    "Original hospital bills and payment receipts" to "RECEIVED",
                    "Doctor prescriptions" to "RECEIVED",
                    "Diagnostic test reports" to "MISSING",
                    "Identity proof" to "RECEIVED",
                    "Bank proof (passbook / cancelled cheque)" to "RECEIVED"
                ),
                deadlineEpochMs = healthEventMs + 15 * dayMs,
                deadlineLabel = "Policy rule: submit within 15 days of discharge",
                assignedHelper = "Meera Reddy",
                assignedVerifier = "Dr. Ananya (Medical Review)",
                submissionChannel = "Gramin Suraksha Health TPA Desk",
                insurerReferenceNumber = "",
                rejectionReason = "",
                settlementAmount = "",
                helperApproved = false,
                consentToStore = true,
                consentToShareVerifier = true,
                consentToSubmit = false,
                unverifiedIntakeFlag = false,
                duplicateWarning = "",
                transcript = listOf(
                    "Caller: My wife was discharged from Suryapet hospital and I have the bills.",
                    "Bima Saathi: Keep original bills safe; only the lab test report is still missing."
                ),
                history = listOf(
                    "Created intake BS-2026-0002 for Health Reimbursement",
                    "Moved to HELPER_REVIEW"
                ),
                language = "EN"
            ),
            ClaimCase(
                id = "case_bs_2026_0003",
                userId = userId,
                caseNumber = "BS-2026-0003",
                familyId = "fam_hi_rameshwar",
                policyId = "pol_liv_201",
                claimantName = "Rameshwar Yadav",
                claimantMobile = "9811223344",
                schemeCode = "E",
                claimType = "Livestock: Animal Death (Buffalo)",
                status = CaseStatus.VERIFIER_PENDING.name,
                eventDate = formatIsoDate(buffaloEventMs),
                eventTime = "05:45",
                eventEpochMs = buffaloEventMs,
                eventPlace = "Dairy Shed, Rampur Kalan",
                incidentDescription = "Insured Murrah buffalo (Ear Tag #NL-4421) collapsed and died suddenly this morning.",
                answers = mapOf(
                    "Animal Type" to "Murrah Buffalo",
                    "Ear Tag Number" to "NL-4421",
                    "Carcass Status" to "Kept in place; not moved"
                ),
                documentStatuses = mapOf(
                    "Claim intimation" to "RECEIVED",
                    "Insurance policy" to "RECEIVED",
                    "Livestock claim form" to "RECEIVED",
                    "Veterinary post-mortem report" to "MISSING",
                    "Ear tag (number and surrender) as per policy" to "RECEIVED",
                    "Photos showing the animal and ear tag as per policy" to "RECEIVED",
                    "Owner identity proof as per policy" to "RECEIVED",
                    "Bank passbook as per policy" to "RECEIVED"
                ),
                deadlineEpochMs = nowEpochMs + 12 * hourMs,
                deadlineLabel = "URGENT: Inform insurer immediately; await vet post-mortem before moving body",
                assignedHelper = "Meera Reddy",
                assignedVerifier = "Dr. Kavita Sharma (Vet)",
                submissionChannel = "NLM Livestock Portal / Cattle Insurer Desk",
                insurerReferenceNumber = "",
                rejectionReason = "",
                settlementAmount = "",
                helperApproved = false,
                consentToStore = true,
                consentToShareVerifier = true,
                consentToSubmit = false,
                unverifiedIntakeFlag = false,
                duplicateWarning = "",
                transcript = listOf(
                    "कॉलर: मेरी भैंस आज सुबह मर गई। टैग नंबर NL-4421 है।",
                    "बीमा साथी: कृपया भैंस के शरीर को न हटाएं। पशु चिकित्सक डॉ. कविता शर्मा को तुरंत भेजा जा रहा है।"
                ),
                history = listOf(
                    "Created intake BS-2026-0003 for Buffalo Death",
                    "Auto-created Vet visit task for Dr. Kavita Sharma"
                ),
                language = "HI"
            )
        )
    }

    fun seedTasks(userId: String): List<WorkflowTask> = listOf(
        WorkflowTask(
            id = "task_vet_buffalo",
            userId = userId,
            taskType = "VERIFIER_VET_VISIT",
            caseId = "case_bs_2026_0003",
            familyId = "fam_hi_rameshwar",
            title = "Vet Post-Mortem Visit: Buffalo Tag #NL-4421 (BS-2026-0003)",
            description = "Inspect deceased Murrah buffalo at Rameshwar Yadav's dairy shed in Rampur Kalan. Verify ear tag NL-4421, record time of death, and upload post-mortem findings.",
            assignedRole = "VERIFIER",
            assignedTo = "Dr. Kavita Sharma",
            status = TaskStatus.OPEN.name,
            visitTime = "",
            reportDate = "",
            observations = "",
            timeOfDeath = "",
            reportAttachedName = "",
            newMobileRequested = "",
            priorityUrgent = true
        ),
        WorkflowTask(
            id = "task_helper_crop",
            userId = userId,
            taskType = "HELPER_REVIEW_CASE",
            caseId = "case_bs_2026_0001",
            familyId = "fam_en_anand",
            title = "Urgent 72h Crop Claim Check: BS-2026-0001 (Anand Rao)",
            description = "Help Anand Rao upload crop sowing certificate and hail damage photos before the 72-hour PMFBY deadline expires.",
            assignedRole = "HELPER",
            assignedTo = "Meera Reddy",
            status = TaskStatus.OPEN.name,
            priorityUrgent = true
        )
    )

    fun seedSmsMessages(userId: String, nowEpochMs: Long): List<DemoSmsMessage> = listOf(
        DemoSmsMessage(
            id = "sms_seed_renewal_7d",
            userId = userId,
            recipientMobile = "9876543210",
            category = "RENEWAL_REMINDER",
            title = "7-Day Policy Renewal Reminder (POL-HLT-102)",
            body = "Namaste Anand Rao, your Family Floater Health policy (GSH-2025-44109) expires in 6 days on ${formatIsoDate(nowEpochMs + 6 * 86_400_000L)}. Contact NGO helper Meera Reddy if you need help renewing.",
            otpCode = "",
            expiresAtEpochMs = 0L,
            simulatedDateLabel = formatIsoDate(nowEpochMs),
            readFlag = false
        ),
        DemoSmsMessage(
            id = "sms_seed_crop_deadline",
            userId = userId,
            recipientMobile = "9876543210",
            category = "DEADLINE_REMINDER",
            title = "URGENT: 6 Hours Left for PMFBY Crop Intimation (BS-2026-0001)",
            body = "Urgent reminder for BS-2026-0001: Only ~6 hours remain in the 72-hour PMFBY reporting window. Call helpline 14447 or Bima Saathi immediately.",
            otpCode = "",
            expiresAtEpochMs = 0L,
            simulatedDateLabel = formatIsoDate(nowEpochMs),
            readFlag = false
        ),
        DemoSmsMessage(
            id = "sms_seed_buffalo_reminder",
            userId = userId,
            recipientMobile = "9811223344",
            category = "REMINDER_CALL",
            title = "बीमा साथी कॉल अनुस्मारक: भैंस मृत्यु क्लेम (BS-2026-0003)",
            body = "रामेश्वर यादव जी, पशु चिकित्सक डॉ. कविता शर्मा का निरीक्षण तय है। कृपया टैग #NL-4421 और शरीर को सुरक्षित रखें।",
            otpCode = "",
            expiresAtEpochMs = 0L,
            simulatedDateLabel = formatIsoDate(nowEpochMs),
            readFlag = false
        )
    )

    fun seedAuditLogs(userId: String, nowEpochMs: Long): List<AuditLogEntry> = listOf(
        AuditLogEntry(
            id = "audit_seed_1",
            userId = userId,
            action = "SEED_DEMO_DATA",
            actor = "System",
            targetId = "workspace",
            summary = "Seeded 3 demo families (EN/HI/TE), 6 policies, 3 open cases, 11 checklists (A-K), helper & vet accounts.",
            timestampLabel = formatIsoDate(nowEpochMs)
        )
    )
}
