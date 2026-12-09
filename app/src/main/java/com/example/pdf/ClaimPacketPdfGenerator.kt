package com.example.pdf

import android.content.Context
import android.content.Intent
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.Paint
import android.graphics.RectF
import android.graphics.Typeface
import android.graphics.pdf.PdfDocument
import android.os.Bundle
import android.os.CancellationSignal
import android.os.ParcelFileDescriptor
import android.print.PageRange
import android.print.PrintAttributes
import android.print.PrintDocumentAdapter
import android.print.PrintDocumentInfo
import android.print.PrintManager
import android.text.Layout
import android.text.StaticLayout
import android.text.TextPaint
import androidx.core.content.FileProvider
import androidx.core.content.res.ResourcesCompat
import com.example.R
import com.example.ai.BilingualPdfTranslation
import com.example.data.model.AppLanguage
import com.example.data.model.CaseStatus
import com.example.data.model.ClaimCase
import com.example.data.model.FamilyRecord
import com.example.data.model.PolicyRecord
import com.example.data.model.WorkflowTask
import java.io.File
import java.io.FileInputStream
import java.io.FileOutputStream
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

/**
 * Executive-grade A4 Claim Preparation & Coverage Dossier PDF generator.
 *
 * Design principles:
 * - Crisp forest-emerald & gold institutional header banner (Prashanti Balamandira Trust — Bima Saathi).
 * - 4-column coverage KPI strip highlighting Total, Used, Remaining, and Eligible Claim Amount.
 * - Proper multi-line HarfBuzz Indic & Latin text shaping via StaticLayout (zero broken newlines or glyphs).
 * - Clean structured cards, zebra-striped key-value tables, amber policy rules box, and checkable
 *   color-coded document checklists.
 * - Bilingual logic:
 *     * If language == EN -> crisp English-only PDF.
 *     * If language != EN -> full official English dossier + dedicated native-script chosen-language pages.
 */
object ClaimPacketPdfGenerator {

    private const val PAGE_WIDTH = 595 // A4 width in PostScript points (72 dpi)
    private const val PAGE_HEIGHT = 842 // A4 height in PostScript points
    private const val MARGIN_X = 36f
    private const val MARGIN_TOP = 36f
    private const val MARGIN_BOTTOM = 44f
    private const val CONTENT_WIDTH = PAGE_WIDTH - (MARGIN_X * 2f)

    // Refined editorial color palette
    private val COLOR_PRIMARY_DARK = Color.parseColor("#0D3B2E")      // Deep Forest Emerald
    private val COLOR_PRIMARY_ACCENT = Color.parseColor("#0F6B4E")    // Vivid Emerald
    private val COLOR_GOLD_ACCENT = Color.parseColor("#D97706")       // Warm Gold rule
    private val COLOR_REGIONAL_HEADER = Color.parseColor("#14355B")   // Deep Royal Indigo for Regional Guide
    private val COLOR_TEXT_PRIMARY = Color.parseColor("#0F172A")      // Rich Slate 900
    private val COLOR_TEXT_SECONDARY = Color.parseColor("#475569")    // Slate 600
    private val COLOR_TEXT_MUTED = Color.parseColor("#64748B")        // Slate 500
    private val COLOR_BORDER = Color.parseColor("#CBD5E1")            // Slate 300
    private val COLOR_BORDER_LIGHT = Color.parseColor("#E2E8F0")      // Slate 200
    private val COLOR_BG_SUBTLE = Color.parseColor("#F8FAFC")         // Slate 50
    private val COLOR_BG_EMERALD = Color.parseColor("#ECFDF5")        // Emerald 50
    private val COLOR_BORDER_EMERALD = Color.parseColor("#6EE7B7")    // Emerald 300
    private val COLOR_BG_BLUE = Color.parseColor("#EFF6FF")           // Blue 50
    private val COLOR_BORDER_BLUE = Color.parseColor("#93C5FD")       // Blue 300
    private val COLOR_BG_AMBER = Color.parseColor("#FFFBEB")          // Amber 50
    private val COLOR_BORDER_AMBER = Color.parseColor("#FCD34D")      // Amber 300
    private val COLOR_AMBER_TEXT = Color.parseColor("#92400E")        // Amber 800
    private val COLOR_BG_RED = Color.parseColor("#FEF2F2")            // Red 50
    private val COLOR_RED_TEXT = Color.parseColor("#991B1B")          // Red 800
    private val COLOR_BLUE_TEXT = Color.parseColor("#1D4ED8")         // Blue 700

    private val COVERAGE_KEYS = listOf(
        "Total Coverage",
        "Used Coverage",
        "Remaining Available Coverage",
        "Eligible Claim Amount (You Can Avail)",
        "Procedure / Claim Eligibility",
        "Collected Insurer Attachments",
        "Policy Exclusions / Co-pay Notes",
        "Insurer Email Source"
    )

    fun generateClaimPacketPdf(
        context: Context,
        claimCase: ClaimCase,
        family: FamilyRecord?,
        policy: PolicyRecord?,
        verifierTask: WorkflowTask?,
        bilingualTranslation: BilingualPdfTranslation? = null
    ): File {
        val outDir = File(context.filesDir, "claim_documents").apply { mkdirs() }
        val safeCaseNum = claimCase.caseNumber.replace(Regex("[^A-Za-z0-9_-]"), "_").ifBlank { "claim_packet" }
        val outFile = File(outDir, "$safeCaseNum.pdf")

        val chosenLang = AppLanguage.fromCode(claimCase.language)
        val latinRegular = loadFont(context, R.font.plus_jakarta_sans) ?: Typeface.SANS_SERIF
        val latinBold = Typeface.create(latinRegular, Typeface.BOLD)
        val regionalRegular = when (chosenLang) {
            AppLanguage.HI, AppLanguage.MR -> loadFont(context, R.font.noto_sans_devanagari) ?: latinRegular
            AppLanguage.TE -> loadFont(context, R.font.noto_sans_telugu) ?: latinRegular
            AppLanguage.TA -> loadFont(context, R.font.noto_sans_tamil) ?: latinRegular
            AppLanguage.KN -> loadFont(context, R.font.noto_sans_kannada) ?: latinRegular
            AppLanguage.EN -> latinRegular
        }
        val regionalBold = Typeface.create(regionalRegular, Typeface.BOLD)

        val dateGenerated = SimpleDateFormat("dd MMM yyyy", Locale.US).format(Date())
        val friendlyStatus = CaseStatus.fromName(claimCase.status).label
        val friendlyClaimType = formatClaimType(claimCase.claimType, policy?.schemeName)

        val totalCov = claimCase.answers["Total Coverage"].orEmpty().trim()
        val usedCov = claimCase.answers["Used Coverage"].orEmpty().trim()
        val remainingCov = claimCase.answers["Remaining Available Coverage"].orEmpty().trim()
        val eligibleAmt = claimCase.answers["Eligible Claim Amount (You Can Avail)"].orEmpty().trim()
        val rawEligibility = claimCase.answers["Procedure / Claim Eligibility"].orEmpty().trim()
        val englishEligibility = bilingualTranslation?.englishEligibility?.takeIf { it.isNotBlank() } ?: rawEligibility
        val englishIncident = bilingualTranslation?.englishIncident?.takeIf { it.isNotBlank() }
            ?: claimCase.incidentDescription.trim()
        val attachmentsRaw = claimCase.answers["Collected Insurer Attachments"].orEmpty().trim()
        val exclusionsRaw = claimCase.answers["Policy Exclusions / Co-pay Notes"].orEmpty().trim()
        val exclusionItems = exclusionsRaw.split("|").map { it.trim() }.filter { it.isNotBlank() }
        val emailSource = claimCase.answers["Insurer Email Source"].orEmpty().trim()

        val verifiedDocs = claimCase.documentStatuses.entries
            .filter { it.value.equals("VERIFIED", ignoreCase = true) || it.value.equals("RECEIVED", ignoreCase = true) }
            .map { it.key to it.value.uppercase(Locale.US) }
        val missingDocs = claimCase.documentStatuses.entries
            .filter { !it.value.equals("VERIFIED", ignoreCase = true) && !it.value.equals("RECEIVED", ignoreCase = true) }
            .map { it.key }

        val nonCoverageAnswers = claimCase.answers.entries
            .filter { it.key !in COVERAGE_KEYS && it.value.isNotBlank() }
            .map { it.key to it.value.trim() }

        try {
            val doc = PdfDocument()
            val writer = PdfPageWriter(
                doc = doc,
                caseNumber = claimCase.caseNumber,
                dateLabel = dateGenerated,
                latinRegular = latinRegular,
                latinBold = latinBold,
                isDraft = !claimCase.helperApproved
            )

            // ===================== PART 1: OFFICIAL ENGLISH DOSSIER =====================
            writer.drawBannerHeader(
                bgColor = COLOR_PRIMARY_DARK,
                orgTitle = "PRASHANTI BALAMANDIRA TRUST  •  BIMA SAATHI",
                docTitle = "Insurance Claim & Coverage Dossier",
                docSubtitle = if (chosenLang == AppLanguage.EN) {
                    "Official Claim Preparation & Insurer Coverage Assessment"
                } else {
                    "Official English Dossier  •  Includes ${chosenLang.displayName} (${chosenLang.nativeName}) Guide"
                },
                caseNumber = claimCase.caseNumber,
                statusLabel = friendlyStatus,
                dateLabel = dateGenerated,
                titleTypeface = latinBold,
                bodyTypeface = latinRegular
            )

            // Important notice bar (clean subtle pill, never harsh screaming red)
            writer.drawSubtleNoticeBar(
                text = "Prepared with claimant consent for insurer/hospital submission. Attach the insurer's official claim form & original bills where applicable.",
                typeface = latinRegular
            )

            // 1. COVERAGE & ELIGIBLE CLAIM KPI STRIP (when insurer reply verified)
            if (totalCov.isNotBlank() || remainingCov.isNotBlank() || eligibleAmt.isNotBlank()) {
                writer.drawSectionHeader("1. Verified Coverage & Eligible Claim Assessment", latinBold)
                writer.drawKpiRow(
                    cards = listOf(
                        KpiCell("TOTAL COVERAGE", totalCov.ifBlank { "—" }, COLOR_BG_SUBTLE, COLOR_BORDER_LIGHT, COLOR_TEXT_PRIMARY),
                        KpiCell("USED SO FAR", usedCov.ifBlank { "—" }, COLOR_BG_SUBTLE, COLOR_BORDER_LIGHT, COLOR_TEXT_SECONDARY),
                        KpiCell("REMAINING", remainingCov.ifBlank { "—" }, COLOR_BG_BLUE, COLOR_BORDER_BLUE, COLOR_BLUE_TEXT),
                        KpiCell("YOU CAN AVAIL", eligibleAmt.ifBlank { remainingCov.ifBlank { "—" } }, COLOR_BG_EMERALD, COLOR_BORDER_EMERALD, COLOR_PRIMARY_DARK, highlight = true)
                    ),
                    labelTypeface = latinBold,
                    valueTypeface = latinBold
                )

                if (englishEligibility.isNotBlank()) {
                    writer.drawCalloutCard(
                        title = "Plain-Language Claim Eligibility Summary",
                        body = englishEligibility,
                        bgColor = COLOR_BG_EMERALD,
                        borderColor = COLOR_BORDER_EMERALD,
                        accentColor = COLOR_PRIMARY_ACCENT,
                        titleColor = COLOR_PRIMARY_DARK,
                        titleTypeface = latinBold,
                        bodyTypeface = latinRegular
                    )
                }

                if (emailSource.isNotBlank() || attachmentsRaw.isNotBlank()) {
                    val sourceLines = buildList {
                        if (emailSource.isNotBlank()) add("Verified Insurer Desk Reply: $emailSource")
                        if (attachmentsRaw.isNotBlank()) add("Collected Insurer Files: $attachmentsRaw")
                    }.joinToString("\n")
                    writer.drawMetaStrip(sourceLines, latinRegular)
                }
            }

            // 2. CLAIMANT, POLICY & SUBMISSION OVERVIEW (clean 2-column grid, omit empty fields)
            val section2Num = if (totalCov.isNotBlank() || eligibleAmt.isNotBlank()) "2" else "1"
            writer.drawSectionHeader("$section2Num. Claimant & Policy Overview", latinBold)
            val overviewPairs = buildList {
                add("Case Number" to claimCase.caseNumber)
                add("Claim Category" to friendlyClaimType)
                if (claimCase.claimantName.isNotBlank()) add("Claimant Name" to claimCase.claimantName)
                if (claimCase.claimantMobile.isNotBlank()) add("Registered Mobile" to claimCase.claimantMobile)
                val locationStr = listOfNotNull(
                    family?.village?.takeIf { it.isNotBlank() },
                    family?.district?.takeIf { it.isNotBlank() }
                ).joinToString(", ")
                if (locationStr.isNotBlank()) add("Village / District" to locationStr)
                val polNum = policy?.policyNumber?.takeIf { it.isNotBlank() }
                    ?: claimCase.answers["Policy Number (Profile)"]?.takeIf { it.isNotBlank() }
                if (!polNum.isNullOrBlank()) add("Policy Number" to polNum)
                val insurerStr = policy?.insurer?.takeIf { it.isNotBlank() }
                    ?: claimCase.answers["Insurance Provider (Profile)"]?.takeIf { it.isNotBlank() }
                if (!insurerStr.isNullOrBlank()) add("Insurer / Scheme" to insurerStr)
                val nomineeStr = family?.nomineeName?.takeIf { it.isNotBlank() }
                    ?: policy?.nomineeName?.takeIf { it.isNotBlank() }
                if (!nomineeStr.isNullOrBlank()) add("Nominee" to nomineeStr)
                val eventDateStr = listOf(claimCase.eventDate, claimCase.eventTime)
                    .filter { it.isNotBlank() }
                    .joinToString(" • ")
                if (eventDateStr.isNotBlank()) add("Event / Visit Date" to eventDateStr)
                if (claimCase.eventPlace.isNotBlank()) add("Hospital / Location" to claimCase.eventPlace)
                if (claimCase.submissionChannel.isNotBlank()) add("Submission Desk" to claimCase.submissionChannel)
                if (claimCase.deadlineLabel.isNotBlank()) add("Deadline Rule" to claimCase.deadlineLabel)
                if (claimCase.insurerReferenceNumber.isNotBlank()) add("Insurer Reference #" to claimCase.insurerReferenceNumber)
            }
            writer.drawTwoColumnGridCard(overviewPairs, latinBold, latinRegular)

            // 3. INCIDENT SUMMARY & COLLECTED CLAIM ANSWERS
            val section3Num = if (totalCov.isNotBlank() || eligibleAmt.isNotBlank()) "3" else "2"
            writer.drawSectionHeader("$section3Num. Incident Summary & Claim Details", latinBold)
            if (englishIncident.isNotBlank()) {
                writer.drawSimpleCard(
                    title = "Reported Reason / Incident",
                    body = englishIncident,
                    titleTypeface = latinBold,
                    bodyTypeface = latinRegular
                )
            }
            if (nonCoverageAnswers.isNotEmpty()) {
                writer.drawKeyValueTable(nonCoverageAnswers, latinBold, latinRegular)
            }

            // 4. POLICY RULES, CO-PAY & EXCLUSIONS (clean bulleted amber card)
            var nextSection = if (totalCov.isNotBlank() || eligibleAmt.isNotBlank()) 4 else 3
            if (exclusionItems.isNotEmpty()) {
                writer.drawSectionHeader("$nextSection. Key Policy Rules, Co-Pay & Exclusions", latinBold)
                writer.drawBulletCard(
                    items = exclusionItems,
                    bgColor = COLOR_BG_AMBER,
                    borderColor = COLOR_BORDER_AMBER,
                    bulletColor = COLOR_GOLD_ACCENT,
                    textColor = COLOR_AMBER_TEXT,
                    bodyTypeface = latinRegular
                )
                nextSection++
            }

            // 5. DOCUMENT CHECKLIST (grouped into Verified/Collected vs Remaining Needed)
            writer.drawSectionHeader("$nextSection. Document Verification Checklist", latinBold)
            if (verifiedDocs.isEmpty() && missingDocs.isEmpty()) {
                writer.drawSimpleCard(
                    title = null,
                    body = "No document checklist items recorded yet.",
                    titleTypeface = latinBold,
                    bodyTypeface = latinRegular
                )
            } else {
                if (verifiedDocs.isNotEmpty()) {
                    writer.drawChecklistGroup(
                        groupTitle = "Collected & Verified (${verifiedDocs.size})",
                        items = verifiedDocs,
                        isCompleteGroup = true,
                        headerTypeface = latinBold,
                        bodyTypeface = latinRegular
                    )
                }
                if (missingDocs.isNotEmpty()) {
                    writer.drawChecklistGroup(
                        groupTitle = "Action Needed — Attach These Documents (${missingDocs.size})",
                        items = missingDocs.map { it to "REQUIRED" },
                        isCompleteGroup = false,
                        headerTypeface = latinBold,
                        bodyTypeface = latinRegular
                    )
                }
            }
            nextSection++

            // 6. FIELD VERIFIER REPORT (only render full block if verifier data exists)
            if (verifierTask != null) {
                writer.drawSectionHeader("$nextSection. Field Verifier Report", latinBold)
                val verRows = buildList {
                    if (verifierTask.assignedTo.isNotBlank()) add("Verifier" to "${verifierTask.assignedTo} (${verifierTask.status})")
                    if (verifierTask.visitTime.isNotBlank()) add("Visit Time" to verifierTask.visitTime)
                    if (verifierTask.reportDate.isNotBlank()) add("Report Date" to verifierTask.reportDate)
                    if (verifierTask.timeOfDeath.isNotBlank()) add("Key Finding" to verifierTask.timeOfDeath)
                    if (verifierTask.observations.isNotBlank()) add("Observations" to verifierTask.observations)
                }
                if (verRows.isNotEmpty()) {
                    writer.drawKeyValueTable(verRows, latinBold, latinRegular)
                }
                nextSection++
            }

            // 7. DECLARATION & SIGNATURES
            writer.drawSignatureSection(
                sectionTitle = "$nextSection. Claimant Declaration & NGO Verification",
                declaration = "I confirm that the details above were shared voluntarily with my consent to prepare this insurance claim packet. Bima Saathi assists with paperwork and guidance only and does not guarantee claim approval or payout.",
                leftBoxLabel = "Claimant Signature / Thumb Impression",
                rightBoxLabel = if (claimCase.assignedHelper.isNotBlank()) {
                    "NGO Verification (${claimCase.assignedHelper})"
                } else {
                    "Prashanti Balamandira Trust — NGO Desk"
                },
                titleTypeface = latinBold,
                bodyTypeface = latinRegular
            )

            // ===================== PART 2: DEDICATED CHOSEN-LANGUAGE GUIDE (IF NON-ENGLISH) =====================
            if (chosenLang != AppLanguage.EN) {
                writer.startNewPage()
                val copy = regionalLabels(chosenLang)
                val tr = bilingualTranslation

                writer.drawBannerHeader(
                    bgColor = COLOR_REGIONAL_HEADER,
                    orgTitle = copy.orgBanner,
                    docTitle = copy.guideTitle,
                    docSubtitle = "${copy.caseLabel}: ${claimCase.caseNumber}  •  ${tr?.localizedClaimType?.takeIf { it.isNotBlank() } ?: friendlyClaimType}",
                    caseNumber = claimCase.caseNumber,
                    statusLabel = chosenLang.nativeName,
                    dateLabel = dateGenerated,
                    titleTypeface = regionalBold,
                    bodyTypeface = regionalRegular
                )

                // Regional KPI strip
                if (totalCov.isNotBlank() || remainingCov.isNotBlank() || eligibleAmt.isNotBlank()) {
                    writer.drawSectionHeader(copy.coverageSectionTitle, regionalBold)
                    writer.drawKpiRow(
                        cards = listOf(
                            KpiCell(copy.totalCoverLabel, totalCov.ifBlank { "—" }, COLOR_BG_SUBTLE, COLOR_BORDER_LIGHT, COLOR_TEXT_PRIMARY),
                            KpiCell(copy.usedCoverLabel, usedCov.ifBlank { "—" }, COLOR_BG_SUBTLE, COLOR_BORDER_LIGHT, COLOR_TEXT_SECONDARY),
                            KpiCell(copy.remainingCoverLabel, remainingCov.ifBlank { "—" }, COLOR_BG_BLUE, COLOR_BORDER_BLUE, COLOR_BLUE_TEXT),
                            KpiCell(copy.eligibleClaimLabel, eligibleAmt.ifBlank { remainingCov.ifBlank { "—" } }, COLOR_BG_EMERALD, COLOR_BORDER_EMERALD, COLOR_PRIMARY_DARK, highlight = true)
                        ),
                        labelTypeface = regionalBold,
                        valueTypeface = latinBold
                    )

                    val localizedElig = tr?.localizedEligibility?.takeIf { it.isNotBlank() } ?: rawEligibility
                    if (localizedElig.isNotBlank()) {
                        writer.drawCalloutCard(
                            title = copy.eligibilityCardTitle,
                            body = localizedElig,
                            bgColor = COLOR_BG_EMERALD,
                            borderColor = COLOR_BORDER_EMERALD,
                            accentColor = COLOR_PRIMARY_ACCENT,
                            titleColor = COLOR_PRIMARY_DARK,
                            titleTypeface = regionalBold,
                            bodyTypeface = regionalRegular
                        )
                    }
                }

                // Regional Incident & Claim Details
                writer.drawSectionHeader(copy.detailsSectionTitle, regionalBold)
                val localizedInc = tr?.localizedIncident?.takeIf { it.isNotBlank() } ?: claimCase.incidentDescription
                if (localizedInc.isNotBlank()) {
                    writer.drawSimpleCard(
                        title = copy.reasonLabel,
                        body = localizedInc,
                        titleTypeface = regionalBold,
                        bodyTypeface = regionalRegular
                    )
                }

                val localizedDetailRows = if (!tr?.localizedDetails.isNullOrEmpty()) {
                    tr!!.localizedDetails.map { line ->
                        val sep = line.indexOf(':')
                        if (sep > 0) line.substring(0, sep).trim() to line.substring(sep + 1).trim()
                        else copy.detailFallbackLabel to line
                    }
                } else {
                    buildList {
                        if (claimCase.claimantName.isNotBlank()) add(copy.claimantLabel to claimCase.claimantName)
                        if (claimCase.eventPlace.isNotBlank()) add(copy.placeLabel to claimCase.eventPlace)
                        if (claimCase.eventDate.isNotBlank()) add(copy.dateLabel to claimCase.eventDate)
                        if (claimCase.submissionChannel.isNotBlank()) add(copy.submissionLabel to claimCase.submissionChannel)
                    }
                }
                if (localizedDetailRows.isNotEmpty()) {
                    writer.drawKeyValueTable(localizedDetailRows, regionalBold, regionalRegular)
                }

                // Regional Exclusions / Rules
                val localizedExcl = if (!tr?.localizedExclusions.isNullOrEmpty()) tr!!.localizedExclusions else exclusionItems
                if (localizedExcl.isNotEmpty()) {
                    writer.drawSectionHeader(copy.rulesSectionTitle, regionalBold)
                    writer.drawBulletCard(
                        items = localizedExcl,
                        bgColor = COLOR_BG_AMBER,
                        borderColor = COLOR_BORDER_AMBER,
                        bulletColor = COLOR_GOLD_ACCENT,
                        textColor = COLOR_AMBER_TEXT,
                        bodyTypeface = regionalRegular
                    )
                }

                // Regional Checklist
                val locVerified = if (!tr?.localizedVerifiedDocs.isNullOrEmpty()) {
                    tr!!.localizedVerifiedDocs.map { it to copy.verifiedBadge }
                } else {
                    verifiedDocs.map { it.first to copy.verifiedBadge }
                }
                val locMissing = if (!tr?.localizedMissingDocs.isNullOrEmpty()) {
                    tr!!.localizedMissingDocs.map { it to copy.missingBadge }
                } else {
                    missingDocs.map { it to copy.missingBadge }
                }
                if (locVerified.isNotEmpty() || locMissing.isNotEmpty()) {
                    writer.drawSectionHeader(copy.checklistSectionTitle, regionalBold)
                    if (locVerified.isNotEmpty()) {
                        writer.drawChecklistGroup(
                            groupTitle = "${copy.readyDocsTitle} (${locVerified.size})",
                            items = locVerified,
                            isCompleteGroup = true,
                            headerTypeface = regionalBold,
                            bodyTypeface = regionalRegular
                        )
                    }
                    if (locMissing.isNotEmpty()) {
                        writer.drawChecklistGroup(
                            groupTitle = "${copy.neededDocsTitle} (${locMissing.size})",
                            items = locMissing,
                            isCompleteGroup = false,
                            headerTypeface = regionalBold,
                            bodyTypeface = regionalRegular
                        )
                    }
                }

                // Regional Next Steps & Consent Note
                val nextStepsBody = tr?.localizedNextSteps?.takeIf { it.isNotBlank() } ?: copy.defaultNextSteps
                writer.drawCalloutCard(
                    title = copy.nextStepsTitle,
                    body = nextStepsBody,
                    bgColor = COLOR_BG_BLUE,
                    borderColor = COLOR_BORDER_BLUE,
                    accentColor = COLOR_REGIONAL_HEADER,
                    titleColor = COLOR_REGIONAL_HEADER,
                    titleTypeface = regionalBold,
                    bodyTypeface = regionalRegular
                )

                writer.drawSignatureSection(
                    sectionTitle = copy.declarationTitle,
                    declaration = copy.declarationBody,
                    leftBoxLabel = copy.claimantSignLabel,
                    rightBoxLabel = copy.ngoSignLabel,
                    titleTypeface = regionalBold,
                    bodyTypeface = regionalRegular
                )
            }

            writer.finish()
            FileOutputStream(outFile).use { fos -> doc.writeTo(fos) }
            doc.close()
        } catch (_: Throwable) {
            // Clean fallback valid PDF 1.4 stream when native PdfDocument is unavailable (e.g. JVM unit tests)
            val fallbackLines = buildList {
                add("PRASHANTI BALAMANDIRA TRUST - BIMA SAATHI")
                add("Insurance Claim & Coverage Dossier")
                if (!claimCase.helperApproved) add("DRAFT - PENDING REVIEW")
                add("Case ID: ${claimCase.caseNumber} | Status: $friendlyStatus")
                if (claimCase.claimantName.isNotBlank()) add("Claimant: ${claimCase.claimantName}")
                if (eligibleAmt.isNotBlank()) add("Eligible Claim Amount: $eligibleAmt")
                if (remainingCov.isNotBlank()) add("Remaining Coverage: $remainingCov")
                if (englishIncident.isNotBlank()) add("Incident: $englishIncident")
                if (englishEligibility.isNotBlank()) add("Eligibility: $englishEligibility")
            }
            writeFallbackPdf14(outFile, fallbackLines)
        }
        return outFile
    }

    private data class KpiCell(
        val label: String,
        val value: String,
        val bgColor: Int,
        val borderColor: Int,
        val valueColor: Int,
        val highlight: Boolean = false
    )

    private class PdfPageWriter(
        private val doc: PdfDocument,
        private val caseNumber: String,
        private val dateLabel: String,
        private val latinRegular: Typeface,
        private val latinBold: Typeface,
        private val isDraft: Boolean
    ) {
        private var pageNum = 0
        private var page: PdfDocument.Page? = null
        private var canvas: Canvas? = null
        private var y = MARGIN_TOP

        init {
            startNewPage()
        }

        fun startNewPage() {
            closeCurrentPage()
            pageNum++
            val p = doc.startPage(PdfDocument.PageInfo.Builder(PAGE_WIDTH, PAGE_HEIGHT, pageNum).create())
            page = p
            canvas = p.canvas
            y = MARGIN_TOP
        }

        private fun closeCurrentPage() {
            val c = canvas ?: return
            val p = page ?: return
            if (isDraft) {
                drawDraftWatermark(c, latinBold)
            }
            drawFooter(c)
            doc.finishPage(p)
            page = null
            canvas = null
        }

        fun finish() {
            closeCurrentPage()
        }

        private fun ensureSpace(neededHeight: Float) {
            if (y + neededHeight > PAGE_HEIGHT - MARGIN_BOTTOM) {
                startNewPage()
            }
        }

        private fun drawFooter(c: Canvas) {
            val linePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                color = COLOR_BORDER_LIGHT
                strokeWidth = 0.8f
            }
            val footerY = PAGE_HEIGHT - 28f
            c.drawLine(MARGIN_X, footerY - 10f, PAGE_WIDTH - MARGIN_X, footerY - 10f, linePaint)

            val textPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                color = COLOR_TEXT_MUTED
                textSize = 8f
                typeface = latinRegular
            }
            c.drawText("Bima Saathi • Prashanti Balamandira Trust  |  Case $caseNumber  |  $dateLabel", MARGIN_X, footerY, textPaint)
            val pageText = "Page $pageNum"
            val tw = textPaint.measureText(pageText)
            c.drawText(pageText, PAGE_WIDTH - MARGIN_X - tw, footerY, textPaint)
        }

        private fun buildLayout(text: String, paint: TextPaint, widthPx: Int, align: Layout.Alignment = Layout.Alignment.ALIGN_NORMAL): StaticLayout {
            val safeWidth = widthPx.coerceAtLeast(24)
            return StaticLayout.Builder.obtain(text, 0, text.length, paint, safeWidth)
                .setAlignment(align)
                .setLineSpacing(2.5f, 1.08f)
                .setIncludePad(false)
                .build()
        }

        private fun drawStaticLayout(layout: StaticLayout, x: Float, topY: Float) {
            val c = canvas ?: return
            c.save()
            c.translate(x, topY)
            layout.draw(c)
            c.restore()
        }

        fun drawBannerHeader(
            bgColor: Int,
            orgTitle: String,
            docTitle: String,
            docSubtitle: String,
            caseNumber: String,
            statusLabel: String,
            dateLabel: String,
            titleTypeface: Typeface,
            bodyTypeface: Typeface
        ) {
            val c = canvas ?: return
            val bannerHeight = 84f
            val bgPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = bgColor }
            val goldPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = COLOR_GOLD_ACCENT }

            // Full-bleed header banner at top of page
            c.drawRect(0f, 0f, PAGE_WIDTH.toFloat(), bannerHeight, bgPaint)
            c.drawRect(0f, bannerHeight, PAGE_WIDTH.toFloat(), bannerHeight + 3.5f, goldPaint)

            // Right pill box for Case Number + Status + Date
            val pillW = 148f
            val pillX = PAGE_WIDTH - MARGIN_X - pillW
            val pillRect = RectF(pillX, 14f, PAGE_WIDTH - MARGIN_X, bannerHeight - 14f)
            val pillBg = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = Color.argb(38, 255, 255, 255) }
            val pillBorder = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                style = Paint.Style.STROKE
                strokeWidth = 1f
                color = Color.argb(90, 255, 255, 255)
            }
            c.drawRoundRect(pillRect, 8f, 8f, pillBg)
            c.drawRoundRect(pillRect, 8f, 8f, pillBorder)

            val pillCasePaint = TextPaint(Paint.ANTI_ALIAS_FLAG).apply {
                color = Color.WHITE
                textSize = 10.5f
                typeface = latinBold
            }
            val pillMetaPaint = TextPaint(Paint.ANTI_ALIAS_FLAG).apply {
                color = Color.argb(225, 255, 255, 255)
                textSize = 8f
                typeface = bodyTypeface
            }
            val pillCaseLayout = buildLayout(caseNumber, pillCasePaint, (pillW - 16).toInt(), Layout.Alignment.ALIGN_CENTER)
            val pillStatusLayout = buildLayout(statusLabel, pillMetaPaint, (pillW - 16).toInt(), Layout.Alignment.ALIGN_CENTER)
            val pillDateLayout = buildLayout(dateLabel, pillMetaPaint, (pillW - 16).toInt(), Layout.Alignment.ALIGN_CENTER)
            drawStaticLayout(pillCaseLayout, pillX + 8f, 20f)
            drawStaticLayout(pillStatusLayout, pillX + 8f, 36f)
            drawStaticLayout(pillDateLayout, pillX + 8f, 51f)

            // Left title block
            val leftW = (CONTENT_WIDTH - pillW - 14f).toInt()
            val orgPaint = TextPaint(Paint.ANTI_ALIAS_FLAG).apply {
                color = Color.parseColor("#FCD34D")
                textSize = 8.2f
                typeface = titleTypeface
                letterSpacing = 0.06f
            }
            val titlePaint = TextPaint(Paint.ANTI_ALIAS_FLAG).apply {
                color = Color.WHITE
                textSize = 15.5f
                typeface = titleTypeface
            }
            val subPaint = TextPaint(Paint.ANTI_ALIAS_FLAG).apply {
                color = Color.argb(215, 255, 255, 255)
                textSize = 8.8f
                typeface = bodyTypeface
            }

            val orgLayout = buildLayout(orgTitle, orgPaint, leftW)
            val titleLayout = buildLayout(docTitle, titlePaint, leftW)
            val subLayout = buildLayout(docSubtitle, subPaint, leftW)

            drawStaticLayout(orgLayout, MARGIN_X, 14f)
            drawStaticLayout(titleLayout, MARGIN_X, 14f + orgLayout.height + 4f)
            drawStaticLayout(subLayout, MARGIN_X, 14f + orgLayout.height + titleLayout.height + 8f)

            y = bannerHeight + 16f
        }

        fun drawSubtleNoticeBar(text: String, typeface: Typeface) {
            val paint = TextPaint(Paint.ANTI_ALIAS_FLAG).apply {
                color = COLOR_TEXT_SECONDARY
                textSize = 8.3f
                this.typeface = typeface
            }
            val layout = buildLayout(text, paint, (CONTENT_WIDTH - 20f).toInt())
            val h = layout.height + 12f
            ensureSpace(h + 8f)
            val c = canvas ?: return
            val rect = RectF(MARGIN_X, y, MARGIN_X + CONTENT_WIDTH, y + h)
            c.drawRoundRect(rect, 6f, 6f, Paint(Paint.ANTI_ALIAS_FLAG).apply { color = COLOR_BG_SUBTLE })
            c.drawRoundRect(rect, 6f, 6f, Paint(Paint.ANTI_ALIAS_FLAG).apply {
                style = Paint.Style.STROKE
                strokeWidth = 0.8f
                color = COLOR_BORDER_LIGHT
            })
            drawStaticLayout(layout, MARGIN_X + 10f, y + 6f)
            y += h + 12f
        }

        fun drawSectionHeader(title: String, typeface: Typeface) {
            ensureSpace(28f)
            val c = canvas ?: return
            // Small emerald accent bar on left
            c.drawRoundRect(
                RectF(MARGIN_X, y + 1f, MARGIN_X + 3.5f, y + 14f),
                2f, 2f,
                Paint(Paint.ANTI_ALIAS_FLAG).apply { color = COLOR_PRIMARY_ACCENT }
            )
            val paint = TextPaint(Paint.ANTI_ALIAS_FLAG).apply {
                color = COLOR_TEXT_PRIMARY
                textSize = 11.2f
                this.typeface = typeface
            }
            val layout = buildLayout(title, paint, (CONTENT_WIDTH - 12f).toInt())
            drawStaticLayout(layout, MARGIN_X + 10f, y)
            val lineY = y + layout.height + 4f
            c.drawLine(MARGIN_X, lineY, MARGIN_X + CONTENT_WIDTH, lineY, Paint(Paint.ANTI_ALIAS_FLAG).apply {
                color = COLOR_BORDER_LIGHT
                strokeWidth = 1f
            })
            y = lineY + 8f
        }

        fun drawKpiRow(cards: List<KpiCell>, labelTypeface: Typeface, valueTypeface: Typeface) {
            val gap = 8f
            val cardW = (CONTENT_WIDTH - gap * (cards.size - 1)) / cards.size
            val labelPaint = TextPaint(Paint.ANTI_ALIAS_FLAG).apply {
                color = COLOR_TEXT_MUTED
                textSize = 7.2f
                typeface = labelTypeface
            }
            val valueLayouts = cards.map { cell ->
                val vp = TextPaint(Paint.ANTI_ALIAS_FLAG).apply {
                    color = cell.valueColor
                    textSize = if (cell.highlight) 12.2f else 11f
                    typeface = valueTypeface
                }
                val lp = TextPaint(labelPaint).apply {
                    color = if (cell.highlight) COLOR_PRIMARY_ACCENT else COLOR_TEXT_MUTED
                }
                buildLayout(cell.label, lp, (cardW - 14f).toInt()) to buildLayout(cell.value, vp, (cardW - 14f).toInt())
            }
            val rowH = valueLayouts.maxOf { (l, v) -> l.height + v.height + 22f }.coerceAtLeast(52f)
            ensureSpace(rowH + 10f)
            val c = canvas ?: return

            cards.forEachIndexed { idx, cell ->
                val x = MARGIN_X + idx * (cardW + gap)
                val rect = RectF(x, y, x + cardW, y + rowH)
                c.drawRoundRect(rect, 8f, 8f, Paint(Paint.ANTI_ALIAS_FLAG).apply { color = cell.bgColor })
                c.drawRoundRect(rect, 8f, 8f, Paint(Paint.ANTI_ALIAS_FLAG).apply {
                    style = Paint.Style.STROKE
                    strokeWidth = if (cell.highlight) 1.5f else 0.9f
                    color = cell.borderColor
                })
                val (lLayout, vLayout) = valueLayouts[idx]
                drawStaticLayout(lLayout, x + 8f, y + 8f)
                drawStaticLayout(vLayout, x + 8f, y + 12f + lLayout.height)
            }
            y += rowH + 10f
        }

        fun drawCalloutCard(
            title: String,
            body: String,
            bgColor: Int,
            borderColor: Int,
            accentColor: Int,
            titleColor: Int,
            titleTypeface: Typeface,
            bodyTypeface: Typeface
        ) {
            val titlePaint = TextPaint(Paint.ANTI_ALIAS_FLAG).apply {
                color = titleColor
                textSize = 9.4f
                typeface = titleTypeface
            }
            val bodyPaint = TextPaint(Paint.ANTI_ALIAS_FLAG).apply {
                color = COLOR_TEXT_PRIMARY
                textSize = 9.2f
                typeface = bodyTypeface
            }
            val innerW = (CONTENT_WIDTH - 24f).toInt()
            val tLayout = buildLayout(title, titlePaint, innerW)
            val bLayout = buildLayout(body, bodyPaint, innerW)
            val cardH = tLayout.height + bLayout.height + 22f
            ensureSpace(cardH + 10f)
            val c = canvas ?: return

            val rect = RectF(MARGIN_X, y, MARGIN_X + CONTENT_WIDTH, y + cardH)
            c.drawRoundRect(rect, 8f, 8f, Paint(Paint.ANTI_ALIAS_FLAG).apply { color = bgColor })
            c.drawRoundRect(rect, 8f, 8f, Paint(Paint.ANTI_ALIAS_FLAG).apply {
                style = Paint.Style.STROKE
                strokeWidth = 0.9f
                color = borderColor
            })
            // Left accent bar
            c.drawRoundRect(
                RectF(MARGIN_X, y, MARGIN_X + 4f, y + cardH),
                4f, 4f,
                Paint(Paint.ANTI_ALIAS_FLAG).apply { color = accentColor }
            )
            drawStaticLayout(tLayout, MARGIN_X + 14f, y + 8f)
            drawStaticLayout(bLayout, MARGIN_X + 14f, y + 12f + tLayout.height)
            y += cardH + 10f
        }

        fun drawMetaStrip(text: String, typeface: Typeface) {
            val paint = TextPaint(Paint.ANTI_ALIAS_FLAG).apply {
                color = COLOR_TEXT_MUTED
                textSize = 8f
                this.typeface = typeface
            }
            val layout = buildLayout(text, paint, (CONTENT_WIDTH - 16f).toInt())
            ensureSpace(layout.height + 10f)
            drawStaticLayout(layout, MARGIN_X + 6f, y)
            y += layout.height + 10f
        }

        fun drawTwoColumnGridCard(
            pairs: List<Pair<String, String>>,
            labelTypeface: Typeface,
            valueTypeface: Typeface
        ) {
            if (pairs.isEmpty()) return
            val rows = pairs.chunked(2)
            val colW = (CONTENT_WIDTH - 28f) / 2f
            val labelPaint = TextPaint(Paint.ANTI_ALIAS_FLAG).apply {
                color = COLOR_TEXT_MUTED
                textSize = 7.6f
                typeface = labelTypeface
            }
            val valuePaint = TextPaint(Paint.ANTI_ALIAS_FLAG).apply {
                color = COLOR_TEXT_PRIMARY
                textSize = 9.2f
                typeface = valueTypeface
            }

            rows.forEachIndexed { rowIdx, pairRow ->
                val left = pairRow[0]
                val right = pairRow.getOrNull(1)
                val lLbl = buildLayout(left.first.uppercase(Locale.US), labelPaint, colW.toInt())
                val lVal = buildLayout(left.second, valuePaint, colW.toInt())
                val rLbl = right?.let { buildLayout(it.first.uppercase(Locale.US), labelPaint, colW.toInt()) }
                val rVal = right?.let { buildLayout(it.second, valuePaint, colW.toInt()) }

                val leftH = lLbl.height + lVal.height + 12f
                val rightH = if (rLbl != null && rVal != null) rLbl.height + rVal.height + 12f else 0f
                val rowH = maxOf(leftH, rightH)
                ensureSpace(rowH + 4f)

                val c = canvas ?: return
                val bg = if (rowIdx % 2 == 0) COLOR_BG_SUBTLE else Color.WHITE
                val rect = RectF(MARGIN_X, y, MARGIN_X + CONTENT_WIDTH, y + rowH)
                c.drawRect(rect, Paint(Paint.ANTI_ALIAS_FLAG).apply { color = bg })
                c.drawRect(rect, Paint(Paint.ANTI_ALIAS_FLAG).apply {
                    style = Paint.Style.STROKE
                    strokeWidth = 0.6f
                    color = COLOR_BORDER_LIGHT
                })
                // Center divider
                c.drawLine(
                    MARGIN_X + CONTENT_WIDTH / 2f, y,
                    MARGIN_X + CONTENT_WIDTH / 2f, y + rowH,
                    Paint(Paint.ANTI_ALIAS_FLAG).apply { color = COLOR_BORDER_LIGHT; strokeWidth = 0.6f }
                )

                drawStaticLayout(lLbl, MARGIN_X + 10f, y + 5f)
                drawStaticLayout(lVal, MARGIN_X + 10f, y + 7f + lLbl.height)
                if (rLbl != null && rVal != null) {
                    val rx = MARGIN_X + CONTENT_WIDTH / 2f + 10f
                    drawStaticLayout(rLbl, rx, y + 5f)
                    drawStaticLayout(rVal, rx, y + 7f + rLbl.height)
                }
                y += rowH
            }
            y += 10f
        }

        fun drawSimpleCard(
            title: String?,
            body: String,
            titleTypeface: Typeface,
            bodyTypeface: Typeface
        ) {
            val titlePaint = TextPaint(Paint.ANTI_ALIAS_FLAG).apply {
                color = COLOR_TEXT_MUTED
                textSize = 8f
                typeface = titleTypeface
            }
            val bodyPaint = TextPaint(Paint.ANTI_ALIAS_FLAG).apply {
                color = COLOR_TEXT_PRIMARY
                textSize = 9.4f
                typeface = bodyTypeface
            }
            val innerW = (CONTENT_WIDTH - 20f).toInt()
            val tLayout = title?.let { buildLayout(it, titlePaint, innerW) }
            val bLayout = buildLayout(body, bodyPaint, innerW)
            val cardH = (tLayout?.height ?: 0) + bLayout.height + if (tLayout != null) 18f else 14f
            ensureSpace(cardH + 8f)
            val c = canvas ?: return
            val rect = RectF(MARGIN_X, y, MARGIN_X + CONTENT_WIDTH, y + cardH)
            c.drawRoundRect(rect, 7f, 7f, Paint(Paint.ANTI_ALIAS_FLAG).apply { color = COLOR_BG_SUBTLE })
            c.drawRoundRect(rect, 7f, 7f, Paint(Paint.ANTI_ALIAS_FLAG).apply {
                style = Paint.Style.STROKE
                strokeWidth = 0.8f
                color = COLOR_BORDER_LIGHT
            })
            var innerY = y + 7f
            if (tLayout != null) {
                drawStaticLayout(tLayout, MARGIN_X + 10f, innerY)
                innerY += tLayout.height + 4f
            }
            drawStaticLayout(bLayout, MARGIN_X + 10f, innerY)
            y += cardH + 8f
        }

        fun drawKeyValueTable(
            rows: List<Pair<String, String>>,
            keyTypeface: Typeface,
            valueTypeface: Typeface
        ) {
            val keyW = (CONTENT_WIDTH * 0.36f).toInt()
            val valW = (CONTENT_WIDTH * 0.64f - 24f).toInt()
            val keyPaint = TextPaint(Paint.ANTI_ALIAS_FLAG).apply {
                color = COLOR_TEXT_SECONDARY
                textSize = 8.6f
                typeface = keyTypeface
            }
            val valPaint = TextPaint(Paint.ANTI_ALIAS_FLAG).apply {
                color = COLOR_TEXT_PRIMARY
                textSize = 9f
                typeface = valueTypeface
            }

            rows.forEachIndexed { idx, (k, v) ->
                val kLayout = buildLayout(k, keyPaint, keyW - 14)
                val vLayout = buildLayout(v, valPaint, valW)
                val rowH = maxOf(kLayout.height, vLayout.height) + 12f
                ensureSpace(rowH + 2f)
                val c = canvas ?: return
                val rect = RectF(MARGIN_X, y, MARGIN_X + CONTENT_WIDTH, y + rowH)
                c.drawRect(rect, Paint(Paint.ANTI_ALIAS_FLAG).apply {
                    color = if (idx % 2 == 0) Color.WHITE else COLOR_BG_SUBTLE
                })
                c.drawRect(rect, Paint(Paint.ANTI_ALIAS_FLAG).apply {
                    style = Paint.Style.STROKE
                    strokeWidth = 0.6f
                    color = COLOR_BORDER_LIGHT
                })
                drawStaticLayout(kLayout, MARGIN_X + 10f, y + 6f)
                drawStaticLayout(vLayout, MARGIN_X + keyW + 8f, y + 6f)
                y += rowH
            }
            y += 10f
        }

        fun drawBulletCard(
            items: List<String>,
            bgColor: Int,
            borderColor: Int,
            bulletColor: Int,
            textColor: Int,
            bodyTypeface: Typeface
        ) {
            val textPaint = TextPaint(Paint.ANTI_ALIAS_FLAG).apply {
                color = textColor
                textSize = 8.9f
                typeface = bodyTypeface
            }
            val innerW = (CONTENT_WIDTH - 30f).toInt()
            items.forEachIndexed { idx, item ->
                val layout = buildLayout(item, textPaint, innerW)
                val rowH = layout.height + 8f
                ensureSpace(rowH + 4f)
                val c = canvas ?: return
                val rect = RectF(MARGIN_X, y, MARGIN_X + CONTENT_WIDTH, y + rowH)
                c.drawRect(rect, Paint(Paint.ANTI_ALIAS_FLAG).apply { color = bgColor })
                // Side borders
                val bp = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = borderColor; strokeWidth = 0.8f }
                c.drawLine(MARGIN_X, y, MARGIN_X, y + rowH, bp)
                c.drawLine(MARGIN_X + CONTENT_WIDTH, y, MARGIN_X + CONTENT_WIDTH, y + rowH, bp)
                if (idx == 0) c.drawLine(MARGIN_X, y, MARGIN_X + CONTENT_WIDTH, y, bp)
                if (idx == items.lastIndex) c.drawLine(MARGIN_X, y + rowH, MARGIN_X + CONTENT_WIDTH, y + rowH, bp)

                // Crisp dot bullet
                c.drawCircle(MARGIN_X + 13f, y + 9f, 2.3f, Paint(Paint.ANTI_ALIAS_FLAG).apply { color = bulletColor })
                drawStaticLayout(layout, MARGIN_X + 22f, y + 4f)
                y += rowH
            }
            y += 10f
        }

        fun drawChecklistGroup(
            groupTitle: String,
            items: List<Pair<String, String>>,
            isCompleteGroup: Boolean,
            headerTypeface: Typeface,
            bodyTypeface: Typeface
        ) {
            ensureSpace(34f)
            val cHeader = canvas ?: return
            val headerPaint = TextPaint(Paint.ANTI_ALIAS_FLAG).apply {
                color = if (isCompleteGroup) COLOR_PRIMARY_DARK else COLOR_RED_TEXT
                textSize = 9.2f
                typeface = headerTypeface
            }
            val hLayout = buildLayout(groupTitle, headerPaint, CONTENT_WIDTH.toInt())
            drawStaticLayout(hLayout, MARGIN_X, y)
            y += hLayout.height + 5f

            val docPaint = TextPaint(Paint.ANTI_ALIAS_FLAG).apply {
                color = COLOR_TEXT_PRIMARY
                textSize = 8.9f
                typeface = bodyTypeface
            }
            val badgeTextPaint = TextPaint(Paint.ANTI_ALIAS_FLAG).apply {
                textSize = 7.2f
                typeface = headerTypeface
            }
            val badgeW = 72f
            val textW = (CONTENT_WIDTH - badgeW - 34f).toInt()

            items.forEachIndexed { idx, (docName, status) ->
                val dLayout = buildLayout(docName, docPaint, textW)
                val rowH = maxOf(dLayout.height.toFloat(), 14f) + 10f
                ensureSpace(rowH + 2f)
                val c = canvas ?: return

                val rect = RectF(MARGIN_X, y, MARGIN_X + CONTENT_WIDTH, y + rowH)
                c.drawRect(rect, Paint(Paint.ANTI_ALIAS_FLAG).apply {
                    color = if (idx % 2 == 0) Color.WHITE else COLOR_BG_SUBTLE
                })
                c.drawRect(rect, Paint(Paint.ANTI_ALIAS_FLAG).apply {
                    style = Paint.Style.STROKE
                    strokeWidth = 0.5f
                    color = COLOR_BORDER_LIGHT
                })

                // Crisp checkbox on left
                val boxTop = y + (rowH - 10f) / 2f
                val boxRect = RectF(MARGIN_X + 9f, boxTop, MARGIN_X + 19f, boxTop + 10f)
                if (isCompleteGroup) {
                    c.drawRoundRect(boxRect, 2.5f, 2.5f, Paint(Paint.ANTI_ALIAS_FLAG).apply { color = COLOR_PRIMARY_ACCENT })
                    val checkPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                        color = Color.WHITE
                        strokeWidth = 1.4f
                        style = Paint.Style.STROKE
                        strokeCap = Paint.Cap.ROUND
                    }
                    c.drawLine(MARGIN_X + 11.2f, boxTop + 5.2f, MARGIN_X + 13.4f, boxTop + 7.5f, checkPaint)
                    c.drawLine(MARGIN_X + 13.4f, boxTop + 7.5f, MARGIN_X + 17.2f, boxTop + 2.8f, checkPaint)
                } else {
                    c.drawRoundRect(boxRect, 2.5f, 2.5f, Paint(Paint.ANTI_ALIAS_FLAG).apply {
                        style = Paint.Style.STROKE
                        strokeWidth = 1.1f
                        color = COLOR_BORDER
                    })
                }

                drawStaticLayout(dLayout, MARGIN_X + 26f, y + (rowH - dLayout.height) / 2f)

                // Status badge pill on right
                val isReceived = status.equals("RECEIVED", ignoreCase = true)
                val pillBgColor = when {
                    isReceived -> COLOR_BG_BLUE
                    isCompleteGroup -> COLOR_BG_EMERALD
                    else -> COLOR_BG_RED
                }
                val pillTxtColor = when {
                    isReceived -> COLOR_BLUE_TEXT
                    isCompleteGroup -> COLOR_PRIMARY_DARK
                    else -> COLOR_RED_TEXT
                }
                val pillRect = RectF(
                    MARGIN_X + CONTENT_WIDTH - badgeW - 6f,
                    y + (rowH - 15f) / 2f,
                    MARGIN_X + CONTENT_WIDTH - 6f,
                    y + (rowH + 15f) / 2f
                )
                c.drawRoundRect(pillRect, 7.5f, 7.5f, Paint(Paint.ANTI_ALIAS_FLAG).apply { color = pillBgColor })
                badgeTextPaint.color = pillTxtColor
                val bLayout = buildLayout(status.take(12), badgeTextPaint, (badgeW - 6f).toInt(), Layout.Alignment.ALIGN_CENTER)
                drawStaticLayout(bLayout, pillRect.left + 3f, pillRect.top + (15f - bLayout.height) / 2f)

                y += rowH
            }
            y += 10f
        }

        fun drawSignatureSection(
            sectionTitle: String,
            declaration: String,
            leftBoxLabel: String,
            rightBoxLabel: String,
            titleTypeface: Typeface,
            bodyTypeface: Typeface
        ) {
            val declPaint = TextPaint(Paint.ANTI_ALIAS_FLAG).apply {
                color = COLOR_TEXT_SECONDARY
                textSize = 8.6f
                typeface = bodyTypeface
            }
            val declLayout = buildLayout(declaration, declPaint, CONTENT_WIDTH.toInt())
            val needed = 28f + declLayout.height + 76f
            ensureSpace(needed)

            drawSectionHeader(sectionTitle, titleTypeface)
            drawStaticLayout(declLayout, MARGIN_X, y)
            y += declLayout.height + 12f

            val c = canvas ?: return
            val gap = 18f
            val boxW = (CONTENT_WIDTH - gap) / 2f
            val boxH = 56f
            val leftRect = RectF(MARGIN_X, y, MARGIN_X + boxW, y + boxH)
            val rightRect = RectF(MARGIN_X + boxW + gap, y, MARGIN_X + CONTENT_WIDTH, y + boxH)

            val fillPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = COLOR_BG_SUBTLE }
            val strokePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                style = Paint.Style.STROKE
                strokeWidth = 0.9f
                color = COLOR_BORDER
            }
            c.drawRoundRect(leftRect, 7f, 7f, fillPaint)
            c.drawRoundRect(leftRect, 7f, 7f, strokePaint)
            c.drawRoundRect(rightRect, 7f, 7f, fillPaint)
            c.drawRoundRect(rightRect, 7f, 7f, strokePaint)

            val sigLinePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = COLOR_BORDER; strokeWidth = 0.7f }
            c.drawLine(leftRect.left + 12f, y + 36f, leftRect.right - 12f, y + 36f, sigLinePaint)
            c.drawLine(rightRect.left + 12f, y + 36f, rightRect.right - 12f, y + 36f, sigLinePaint)

            val labelPaint = TextPaint(Paint.ANTI_ALIAS_FLAG).apply {
                color = COLOR_TEXT_MUTED
                textSize = 8f
                typeface = bodyTypeface
            }
            val lLayout = buildLayout(leftBoxLabel, labelPaint, (boxW - 16f).toInt(), Layout.Alignment.ALIGN_CENTER)
            val rLayout = buildLayout(rightBoxLabel, labelPaint, (boxW - 16f).toInt(), Layout.Alignment.ALIGN_CENTER)
            drawStaticLayout(lLayout, leftRect.left + 8f, y + 40f)
            drawStaticLayout(rLayout, rightRect.left + 8f, y + 40f)

            y += boxH + 12f
        }
    }

    private data class RegionalPdfCopy(
        val orgBanner: String,
        val guideTitle: String,
        val caseLabel: String,
        val coverageSectionTitle: String,
        val totalCoverLabel: String,
        val usedCoverLabel: String,
        val remainingCoverLabel: String,
        val eligibleClaimLabel: String,
        val eligibilityCardTitle: String,
        val detailsSectionTitle: String,
        val reasonLabel: String,
        val detailFallbackLabel: String,
        val claimantLabel: String,
        val placeLabel: String,
        val dateLabel: String,
        val submissionLabel: String,
        val rulesSectionTitle: String,
        val checklistSectionTitle: String,
        val readyDocsTitle: String,
        val neededDocsTitle: String,
        val verifiedBadge: String,
        val missingBadge: String,
        val nextStepsTitle: String,
        val defaultNextSteps: String,
        val declarationTitle: String,
        val declarationBody: String,
        val claimantSignLabel: String,
        val ngoSignLabel: String
    )

    private fun regionalLabels(lang: AppLanguage): RegionalPdfCopy = when (lang) {
        AppLanguage.TE -> RegionalPdfCopy(
            orgBanner = "ప్రశాంతి బాలమందిర ట్రస్ట్  •  బీమా సాథీ",
            guideTitle = "మీ బీమా క్లెయిమ్ & కవరేజ్ వివరాలు (తెలుగు)",
            caseLabel = "కేసు సంఖ్య",
            coverageSectionTitle = "1. పాలసీ కవరేజ్ & మీరు పొందగల క్లెయిమ్ మొత్తం",
            totalCoverLabel = "మొత్తం కవరేజ్",
            usedCoverLabel = "వాడిన మొత్తం",
            remainingCoverLabel = "మిగిలిన బ్యాలెన్స్",
            eligibleClaimLabel = "పొందగల క్లెయిమ్",
            eligibilityCardTitle = "సులభమైన భాషలో మీ క్లెయిమ్ అర్హత వివరణ",
            detailsSectionTitle = "2. సంఘటన & క్లెయిమ్ వివరాలు",
            reasonLabel = "కారణం / సంఘటన వివరణ",
            detailFallbackLabel = "వివరం",
            claimantLabel = "దరఖాస్తుదారు",
            placeLabel = "ఆసుపత్రి / ప్రదేశం",
            dateLabel = "తేదీ",
            submissionLabel = "సమర్పించే చోటు",
            rulesSectionTitle = "3. ముఖ్య పాలసీ నిబంధనలు & మినహాయింపులు",
            checklistSectionTitle = "4. అవసరమైన పత్రాల జాబితా",
            readyDocsTitle = "సిద్ధంగా ఉన్న / ధృవీకరించిన పత్రాలు",
            neededDocsTitle = "జత చేయాల్సిన మిగిలిన పత్రాలు",
            verifiedBadge = "ధృవీకరించబడింది",
            missingBadge = "అవసరం",
            nextStepsTitle = "తదుపరి దశలు (మీరు ఏమి చేయాలి)",
            defaultNextSteps = "అన్ని అసలు ఆసుపత్రి బిల్లులు, రసీదులు మరియు బీమా సంస్థ అధికారిక క్లెయిమ్ ఫారాన్ని జత చేసి త్వరగా సమర్పించండి.",
            declarationTitle = "5. దరఖాస్తుదారు అంగీకారం & సంతకం",
            declarationBody = "పైన ఇచ్చిన వివరాలన్నీ నా అంగీకారంతో సిద్ధం చేయబడ్డాయి. బీమా సాథీ కేవలం పత్రాల తయారీ మరియు మార్గదర్శకత్వం మాత్రమే అందిస్తుంది.",
            claimantSignLabel = "దరఖాస్తుదారు సంతకం / వేలిముద్ర",
            ngoSignLabel = "ప్రశాంతి బాలమందిర ట్రస్ట్ — NGO సహాయ కేంద్రం"
        )
        AppLanguage.HI -> RegionalPdfCopy(
            orgBanner = "प्रशांति बालमंदिरा ट्रस्ट  •  बीमा साथी",
            guideTitle = "आपका बीमा क्लेम और कवरेज विवरण (हिन्दी)",
            caseLabel = "केस संख्या",
            coverageSectionTitle = "1. सत्यापित कवरेज और मिलने योग्य क्लेम राशि",
            totalCoverLabel = "कुल कवरेज",
            usedCoverLabel = "उपयोग की गई राशि",
            remainingCoverLabel = "शेष कवरेज",
            eligibleClaimLabel = "अनुमानित क्लेम",
            eligibilityCardTitle = "आसान भाषा में आपकी क्लेम पात्रता",
            detailsSectionTitle = "2. घटना और क्लेम का विवरण",
            reasonLabel = "घटना / उपचार का कारण",
            detailFallbackLabel = "विवरण",
            claimantLabel = "दावेदार का नाम",
            placeLabel = "अस्पताल / स्थान",
            dateLabel = "तारीख",
            submissionLabel = "जमा करने का माध्यम",
            rulesSectionTitle = "3. मुख्य पॉलिसी नियम, को-पे और अपवाद",
            checklistSectionTitle = "4. दस्तावेज़ जांच सूची",
            readyDocsTitle = "सत्यापित और प्राप्त दस्तावेज़",
            neededDocsTitle = "बाकी ज़रूरी दस्तावेज़ (साथ लगाएं)",
            verifiedBadge = "सत्यापित",
            missingBadge = "ज़रूरी",
            nextStepsTitle = "अगले कदम (क्या करना है)",
            defaultNextSteps = "कृपया सभी मूल बिल, रसीदें और बीमा कंपनी का आधिकारिक क्लेम फॉर्म साथ लगाकर समय पर जमा करें।",
            declarationTitle = "5. घोषणा और हस्ताक्षर / अंगूठे का निशान",
            declarationBody = "मैं पुष्टि करता/करती हूँ कि उपरोक्त विवरण मेरी सहमति से तैयार किए गए हैं। बीमा साथी केवल सहायता और दस्तावेज़ तैयारी करता है।",
            claimantSignLabel = "दावेदार के हस्ताक्षर / अंगूठे का निशान",
            ngoSignLabel = "प्रशांति बालमंदिरा ट्रस्ट — NGO डेस्क"
        )
        AppLanguage.TA -> RegionalPdfCopy(
            orgBanner = "பிரசாந்தி பாலமந்திர அறக்கட்டளை  •  பீமா சாத்தி",
            guideTitle = "உங்கள் காப்பீட்டு கோரிக்கை & கவரேஜ் விவரம் (தமிழ்)",
            caseLabel = "வழக்கு எண்",
            coverageSectionTitle = "1. சரிபார்க்கப்பட்ட கவரேஜ் & பெறக்கூடிய கோரிக்கை தொகை",
            totalCoverLabel = "மொத்த கவரேஜ்",
            usedCoverLabel = "பயன்படுத்தியது",
            remainingCoverLabel = "மீதமுள்ள தொகை",
            eligibleClaimLabel = "பெறக்கூடிய தொகை",
            eligibilityCardTitle = "எளிய தமிழில் உங்கள் கோரிக்கை தகுதி விளக்கம்",
            detailsSectionTitle = "2. நிகழ்வு & கோரிக்கை விவரங்கள்",
            reasonLabel = "காரணம் / நிகழ்வு",
            detailFallbackLabel = "விவரம்",
            claimantLabel = "விண்ணப்பதாரர்",
            placeLabel = "மருத்துவமனை / இடம்",
            dateLabel = "தேதி",
            submissionLabel = "சமர்ப்பிக்கும் இடம்",
            rulesSectionTitle = "3. முக்கிய பாலிசி விதிகள் & விலக்குகள்",
            checklistSectionTitle = "4. ஆவண சரிபார்ப்பு பட்டியல்",
            readyDocsTitle = "சரிபார்க்கப்பட்ட ஆவணங்கள்",
            neededDocsTitle = "இணைக்க வேண்டிய மீதமுள்ள ஆவணங்கள்",
            verifiedBadge = "சரிபார்க்கப்பட்டது",
            missingBadge = "தேவை",
            nextStepsTitle = "அடுத்த படிகள்",
            defaultNextSteps = "அசல் ரசீதுகள் மற்றும் காப்பீட்டு நிறுவனத்தின் அதிகாரப்பூர்வ கோரிக்கை படிவத்தை இணைத்து சமர்ப்பிக்கவும்.",
            declarationTitle = "5. உறுதிமொழி & கையொப்பம்",
            declarationBody = "மேற்கண்ட விவரங்கள் என் சம்மதத்துடன் தயாரிக்கப்பட்டன. பீமா சாத்தி ஆவணத் தயாரிப்பு உதவி மட்டுமே வழங்குகிறது.",
            claimantSignLabel = "விண்ணப்பதாரர் கையொப்பம் / கைரேகை",
            ngoSignLabel = "பிரசாந்தி பாலமந்திர அறக்கட்டளை — NGO உதவி மையம்"
        )
        AppLanguage.KN -> RegionalPdfCopy(
            orgBanner = "ಪ್ರಶಾಂತಿ ಬಾಲಮಂದಿರ ಟ್ರಸ್ಟ್  •  ಬೀಮಾ ಸಾಥಿ",
            guideTitle = "ನಿಮ್ಮ ವಿಮಾ ಕ್ಲೈಮ್ ಮತ್ತು ಕವರೇಜ್ ವಿವರ (ಕನ್ನಡ)",
            caseLabel = "ಪ್ರಕರಣ ಸಂಖ್ಯೆ",
            coverageSectionTitle = "1. ದೃಢೀಕೃತ ಕವರೇಜ್ ಮತ್ತು ಪಡೆಯಬಹುದಾದ ಕ್ಲೈಮ್ ಮೊತ್ತ",
            totalCoverLabel = "ಒಟ್ಟು ಕವರೇಜ್",
            usedCoverLabel = "ಬಳಸಿದ ಮೊತ್ತ",
            remainingCoverLabel = "ಉಳಿದ ಬ್ಯಾಲೆನ್ಸ್",
            eligibleClaimLabel = "ಪಡೆಯಬಹುದಾದ ಮೊತ್ತ",
            eligibilityCardTitle = "ಸರಳ ಕನ್ನಡದಲ್ಲಿ ನಿಮ್ಮ ಕ್ಲೈಮ್ ಅರ್ಹತೆಯ ವಿವರಣೆ",
            detailsSectionTitle = "2. ಘಟನೆ ಮತ್ತು ಕ್ಲೈಮ್ ವಿವರಗಳು",
            reasonLabel = "ಕಾರಣ / ಘಟನೆ",
            detailFallbackLabel = "ವಿವರ",
            claimantLabel = "ಅರ್ಜಿದಾರರು",
            placeLabel = "ಆಸ್ಪತ್ರೆ / ಸ್ಥಳ",
            dateLabel = "ದಿನಾಂಕ",
            submissionLabel = "ಸಲ್ಲಿಸುವ ಸ್ಥಳ",
            rulesSectionTitle = "3. ಪ್ರಮುಖ ಪಾಲಿಸಿ ನಿಯಮಗಳು ಮತ್ತು ವಿನಾಯಿತಿಗಳು",
            checklistSectionTitle = "4. ದಾಖಲೆಗಳ ಪರಿಶೀಲನಾ ಪಟ್ಟಿ",
            readyDocsTitle = "ದೃಢೀಕೃತ ಮತ್ತು ಸಂಗ್ರಹಿಸಿದ ದಾಖಲೆಗಳು",
            neededDocsTitle = "ಲಗತ್ತಿಸಬೇಕಾದ ಉಳಿದ ದಾಖಲೆಗಳು",
            verifiedBadge = "ದೃಢೀಕೃತ",
            missingBadge = "ಅಗತ್ಯ",
            nextStepsTitle = "ಮುಂದಿನ ಹಂತಗಳು",
            defaultNextSteps = "ಮೂಲ ಆಸ್ಪತ್ರೆ ಬಿಲ್‌ಗಳು, ರಸೀದಿಗಳು ಮತ್ತು ವಿಮಾ ಕಂಪನಿಯ ಅಧಿಕೃತ ಫಾರ್ಮ್ ಲಗತ್ತಿಸಿ ಸಮಯಕ್ಕೆ ಸರಿಯಾಗಿ ಸಲ್ಲಿಸಿ.",
            declarationTitle = "5. ಘೋಷಣೆ ಮತ್ತು ಸಹಿ / ಹೆಬ್ಬೆಟ್ಟು ಗುರುತು",
            declarationBody = "ಮೇಲಿನ ವಿವರಗಳನ್ನು ನನ್ನ ಒಪ್ಪಿಗೆಯೊಂದಿಗೆ ಸಿದ್ಧಪಡಿಸಲಾಗಿದೆ. ಬೀಮಾ ಸಾಥಿ ದಾಖಲೆ ತಯಾರಿಕೆಗೆ ಮಾತ್ರ ಸಹಾಯ ಮಾಡುತ್ತದೆ.",
            claimantSignLabel = "ಅರ್ಜಿದಾರರ ಸಹಿ / ಹೆಬ್ಬೆಟ್ಟು ಗುರುತು",
            ngoSignLabel = "ಪ್ರಶಾಂತಿ ಬಾಲಮಂದಿರ ಟ್ರಸ್ಟ್ — NGO ಸಹಾಯ ಕೇಂದ್ರ"
        )
        AppLanguage.MR -> RegionalPdfCopy(
            orgBanner = "प्रशांती बालमंदिरा ट्रस्ट  •  विमा साथी",
            guideTitle = "तुमचा विमा दावा आणि कव्हरेज तपशील (मराठी)",
            caseLabel = "प्रकरण क्रमांक",
            coverageSectionTitle = "1. पडताळलेले कव्हरेज आणि मिळू शकणारी दावा रक्कम",
            totalCoverLabel = "एकूण कव्हरेज",
            usedCoverLabel = "वापरलेली रक्कम",
            remainingCoverLabel = "उर्वरित शिल्लक",
            eligibleClaimLabel = "पात्र दावा रक्कम",
            eligibilityCardTitle = "सोप्या भाषेत तुमच्या दाव्याची पात्रता",
            detailsSectionTitle = "2. घटना आणि दाव्याचा तपशील",
            reasonLabel = "कारण / घटना",
            detailFallbackLabel = "तपशील",
            claimantLabel = "अर्जदार",
            placeLabel = "रुग्णालय / ठिकाण",
            dateLabel = "दिनांक",
            submissionLabel = "सादर करण्याचे ठिकाण",
            rulesSectionTitle = "3. प्रमुख पॉलिसी नियम आणि अपवाद",
            checklistSectionTitle = "4. कागदपत्रांची पडताळणी यादी",
            readyDocsTitle = "पडताळलेली व प्राप्त कागदपत्रे",
            neededDocsTitle = "जोडण्यासाठी आवश्यक उर्वरित कागदपत्रे",
            verifiedBadge = "पडताळलेले",
            missingBadge = "आवश्यक",
            nextStepsTitle = "पुढील पावले",
            defaultNextSteps = "कृपया सर्व मूळ बिले, पावत्या आणि विमा कंपनीचा अधिकृत दावा फॉर्म सोबत जोडून वेळेत सादर करा.",
            declarationTitle = "5. घोषणापत्र आणि स्वाक्षरी / अंगठा",
            declarationBody = "वरील तपशील माझ्या संमतीने तयार केला आहे. विमा साथी फक्त कागदपत्रे तयार करण्यास मदत करते.",
            claimantSignLabel = "अर्जदाराची स्वाक्षरी / अंगठा",
            ngoSignLabel = "प्रशांती बालमंदिरा ट्रस्ट — NGO मदत केंद्र"
        )
        AppLanguage.EN -> RegionalPdfCopy(
            orgBanner = "PRASHANTI BALAMANDIRA TRUST  •  BIMA SAATHI",
            guideTitle = "Claim Summary",
            caseLabel = "Case",
            coverageSectionTitle = "Coverage Summary",
            totalCoverLabel = "Total",
            usedCoverLabel = "Used",
            remainingCoverLabel = "Remaining",
            eligibleClaimLabel = "Eligible Claim",
            eligibilityCardTitle = "Eligibility Summary",
            detailsSectionTitle = "Claim Details",
            reasonLabel = "Incident",
            detailFallbackLabel = "Detail",
            claimantLabel = "Claimant",
            placeLabel = "Location",
            dateLabel = "Date",
            submissionLabel = "Submission Desk",
            rulesSectionTitle = "Policy Rules",
            checklistSectionTitle = "Document Checklist",
            readyDocsTitle = "Verified Documents",
            neededDocsTitle = "Required Documents",
            verifiedBadge = "VERIFIED",
            missingBadge = "REQUIRED",
            nextStepsTitle = "Next Steps",
            defaultNextSteps = "Keep original bills and submit with the insurer's official claim form.",
            declarationTitle = "Declaration",
            declarationBody = "Prepared with claimant consent.",
            claimantSignLabel = "Claimant Signature",
            ngoSignLabel = "NGO Verification"
        )
    }

    private fun formatClaimType(rawClaimType: String, schemeName: String?): String {
        val cleaned = rawClaimType
            .replace("HEALTH_SURGERY", "Health & Surgery Claim")
            .replace("LIVESTOCK_DEATH", "Livestock Claim")
            .replace("CROP", "Crop Insurance Claim")
            .replace("LIFE", "Life Insurance Claim")
            .replace(" — Insurance Claim", "")
            .trim()
        return when {
            !schemeName.isNullOrBlank() && !cleaned.contains(schemeName, ignoreCase = true) -> "$schemeName ($cleaned)"
            cleaned.isNotBlank() -> cleaned
            !schemeName.isNullOrBlank() -> schemeName
            else -> "Insurance Claim"
        }
    }

    private fun loadFont(context: Context, resId: Int): Typeface? =
        try { ResourcesCompat.getFont(context, resId) } catch (_: Exception) { null }

    private fun writeFallbackPdf14(outFile: File, lines: List<String>) {
        val streamContent = buildString {
            appendLine("BT")
            appendLine("/F1 10 Tf")
            var y = 800
            lines.forEach { line ->
                val escaped = line.replace("\\", "\\\\").replace("(", "\\(").replace(")", "\\)")
                appendLine("1 0 0 1 40 $y Tm ($escaped) Tj")
                y -= 16
            }
            appendLine("ET")
        }
        val streamBytes = streamContent.toByteArray(Charsets.UTF_8)
        val obj1 = "1 0 obj << /Type /Catalog /Pages 2 0 R >> endobj\n"
        val obj2 = "2 0 obj << /Type /Pages /Kids [3 0 R] /Count 1 >> endobj\n"
        val obj3 = "3 0 obj << /Type /Page /Parent 2 0 R /MediaBox [0 0 595 842] /Contents 4 0 R /Resources << /Font << /F1 5 0 R >> >> >> endobj\n"
        val obj4Header = "4 0 obj << /Length ${streamBytes.size} >>\nstream\n"
        val obj4Footer = "\nendstream\nendobj\n"
        val obj5 = "5 0 obj << /Type /Font /Subtype /Type1 /BaseFont /Helvetica >> endobj\n"

        FileOutputStream(outFile).use { fos ->
            val header = "%PDF-1.4\n".toByteArray(Charsets.US_ASCII)
            fos.write(header)
            val off1 = header.size
            val b1 = obj1.toByteArray(Charsets.US_ASCII); fos.write(b1)
            val off2 = off1 + b1.size
            val b2 = obj2.toByteArray(Charsets.US_ASCII); fos.write(b2)
            val off3 = off2 + b2.size
            val b3 = obj3.toByteArray(Charsets.US_ASCII); fos.write(b3)
            val off4 = off3 + b3.size
            val b4h = obj4Header.toByteArray(Charsets.US_ASCII); fos.write(b4h)
            fos.write(streamBytes)
            val b4f = obj4Footer.toByteArray(Charsets.US_ASCII); fos.write(b4f)
            val off5 = off4 + b4h.size + streamBytes.size + b4f.size
            val b5 = obj5.toByteArray(Charsets.US_ASCII); fos.write(b5)
            val xrefOff = off5 + b5.size
            val xref = buildString {
                append("xref\n0 6\n0000000000 65535 f \n")
                listOf(off1, off2, off3, off4, off5).forEach { off ->
                    append(String.format(Locale.US, "%010d 00000 n \n", off))
                }
                append("trailer << /Size 6 /Root 1 0 R >>\nstartxref\n$xrefOff\n%%EOF\n")
            }
            fos.write(xref.toByteArray(Charsets.US_ASCII))
        }
    }

    private fun drawDraftWatermark(canvas: Canvas, typeface: Typeface) {
        val wmPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.argb(36, 179, 38, 30)
            textSize = 48f
            this.typeface = Typeface.create(typeface, Typeface.BOLD)
        }
        canvas.save()
        canvas.rotate(-35f, PAGE_WIDTH / 2f, PAGE_HEIGHT / 2f)
        canvas.drawText("DRAFT — FOR REVIEW", 82f, PAGE_HEIGHT / 2f, wmPaint)
        canvas.restore()
    }

    fun printPdf(context: Context, file: File) {
        val printManager = context.getSystemService(Context.PRINT_SERVICE) as PrintManager
        val adapter = object : PrintDocumentAdapter() {
            override fun onLayout(
                oldAttributes: PrintAttributes?,
                newAttributes: PrintAttributes,
                cancellationSignal: CancellationSignal?,
                callback: LayoutResultCallback,
                extras: Bundle?
            ) {
                if (cancellationSignal?.isCanceled == true) {
                    callback.onLayoutCancelled()
                    return
                }
                val info = PrintDocumentInfo.Builder(file.name)
                    .setContentType(PrintDocumentInfo.CONTENT_TYPE_DOCUMENT)
                    .build()
                callback.onLayoutFinished(info, true)
            }

            override fun onWrite(
                pages: Array<out PageRange>?,
                destination: ParcelFileDescriptor,
                cancellationSignal: CancellationSignal?,
                callback: WriteResultCallback
            ) {
                try {
                    FileInputStream(file).use { input ->
                        FileOutputStream(destination.fileDescriptor).use { output ->
                            input.copyTo(output)
                        }
                    }
                    callback.onWriteFinished(arrayOf(PageRange.ALL_PAGES))
                } catch (e: Exception) {
                    callback.onWriteFailed(e.message)
                }
            }
        }
        printManager.print("BimaSaathi_${file.name}", adapter, null)
    }

    fun openDocument(context: Context, file: File, mimeType: String = "application/pdf") {
        val resolvedMime = mimeType.ifBlank { inferMimeType(file.name) }
        try {
            val uri = FileProvider.getUriForFile(context, "${context.packageName}.fileprovider", file)
            val intent = Intent(Intent.ACTION_VIEW).apply {
                setDataAndType(uri, resolvedMime)
                addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
                addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            }
            context.startActivity(Intent.createChooser(intent, "Open Document"))
        } catch (_: Exception) {
            shareDocument(context, file, resolvedMime)
        }
    }

    fun shareDocument(context: Context, file: File, mimeType: String = "application/pdf") {
        val resolvedMime = mimeType.ifBlank { inferMimeType(file.name) }
        val uri = FileProvider.getUriForFile(context, "${context.packageName}.fileprovider", file)
        val intent = Intent(Intent.ACTION_SEND).apply {
            type = resolvedMime
            putExtra(Intent.EXTRA_STREAM, uri)
            addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
        }
        context.startActivity(Intent.createChooser(intent, "Share Document"))
    }

    fun openPdf(context: Context, file: File) = openDocument(context, file, inferMimeType(file.name))

    fun sharePdf(context: Context, file: File) = shareDocument(context, file, inferMimeType(file.name))

    private fun inferMimeType(name: String): String {
        val lower = name.lowercase(Locale.US)
        return when {
            lower.endsWith(".pdf") -> "application/pdf"
            lower.endsWith(".png") -> "image/png"
            lower.endsWith(".jpg") || lower.endsWith(".jpeg") -> "image/jpeg"
            lower.endsWith(".webp") -> "image/webp"
            lower.endsWith(".txt") -> "text/plain"
            else -> "application/pdf"
        }
    }
}
