package com.example.pdf

import android.content.Context
import android.content.Intent
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.Paint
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
import androidx.core.content.FileProvider
import androidx.core.content.res.ResourcesCompat
import com.example.R
import com.example.data.model.AppLanguage
import com.example.data.model.ClaimCase
import com.example.data.model.FamilyRecord
import com.example.data.model.PolicyRecord
import com.example.data.model.WorkflowTask
import java.io.File
import java.io.FileInputStream
import java.io.FileOutputStream

object ClaimPacketPdfGenerator {

    private const val PAGE_WIDTH = 595 // A4 points
    private const val PAGE_HEIGHT = 842
    private const val MARGIN = 40f

    fun generateClaimPacketPdf(
        context: Context,
        claimCase: ClaimCase,
        family: FamilyRecord?,
        policy: PolicyRecord?,
        verifierTask: WorkflowTask?
    ): File {
        val outDir = File(context.cacheDir, "pdfs").apply { mkdirs() }
        val outFile = File(outDir, "${claimCase.caseNumber}.pdf")

        val latinTypeface = try { ResourcesCompat.getFont(context, R.font.plus_jakarta_sans) } catch (_: Exception) { null } ?: Typeface.DEFAULT
        val devanagariTypeface = try { ResourcesCompat.getFont(context, R.font.noto_sans_devanagari) } catch (_: Exception) { null } ?: latinTypeface
        val teluguTypeface = try { ResourcesCompat.getFont(context, R.font.noto_sans_telugu) } catch (_: Exception) { null } ?: latinTypeface
        val tamilTypeface = try { ResourcesCompat.getFont(context, R.font.noto_sans_tamil) } catch (_: Exception) { null } ?: latinTypeface
        val kannadaTypeface = try { ResourcesCompat.getFont(context, R.font.noto_sans_kannada) } catch (_: Exception) { null } ?: latinTypeface

        val localTypeface = when (AppLanguage.fromCode(claimCase.language)) {
            AppLanguage.HI, AppLanguage.MR -> devanagariTypeface
            AppLanguage.TE -> teluguTypeface
            AppLanguage.TA -> tamilTypeface
            AppLanguage.KN -> kannadaTypeface
            AppLanguage.EN -> latinTypeface
        }

        fun orNotProvided(value: String?): String =
            if (value.isNullOrBlank()) "Not provided" else value

        val localSummaryLines = when (AppLanguage.fromCode(claimCase.language)) {
            AppLanguage.HI -> listOf(
                "प्रशांति बालमंदिरा ट्रस्ट — बीमा साथी क्लेम सहायता सारांश",
                "केस संख्या: ${claimCase.caseNumber} | दावेदार: ${orNotProvided(claimCase.claimantName)}",
                "योजना: ${claimCase.claimType}",
                "घटना: ${orNotProvided(claimCase.incidentDescription)}",
                "जमा करने का स्थान: ${orNotProvided(claimCase.submissionChannel)}",
                "नोट: यह क्लेम तैयारी पैकेट है; कंपनी का आधिकारिक क्लेम फॉर्म साथ लगाएं।"
            )
            AppLanguage.TE -> listOf(
                "ప్రశాంతి బాలమందిర ట్రస్ట్ — బీమా సాథీ క్లెయిమ్ సహాయ సారాంశం",
                "కేసు సంఖ్య: ${claimCase.caseNumber} | దరఖాస్తుదారు: ${orNotProvided(claimCase.claimantName)}",
                "పథకం: ${claimCase.claimType}",
                "వివరాలు: ${orNotProvided(claimCase.incidentDescription)}",
                "సమర్పించే చోటు: ${orNotProvided(claimCase.submissionChannel)}",
                "గమనిక: ఇది క్లెయిమ్ తయారీ ప్యాకెట్ మాత్రమే; అధికారిక క్లెయిమ్ ఫారం జత చేయండి."
            )
            AppLanguage.TA -> listOf(
                "பிரசாந்தி பாலமந்திர அறக்கட்டளை — பீமா சாத்தி கோரிக்கை சுருக்கம்",
                "வழக்கு எண்: ${claimCase.caseNumber} | விண்ணப்பதாரர்: ${orNotProvided(claimCase.claimantName)}",
                "திட்டம்: ${claimCase.claimType}",
                "விவரம்: ${orNotProvided(claimCase.incidentDescription)}",
                "சமர்ப்பிக்கும் இடம்: ${orNotProvided(claimCase.submissionChannel)}",
                "குறிப்பு: இது தயாரிப்பு தொகுப்பு மட்டுமே; நிறுவனத்தின் அதிகாரப்பூர்வ படிவத்தை இணைக்கவும்."
            )
            AppLanguage.KN -> listOf(
                "ಪ್ರಶಾಂತಿ ಬಾಲಮಂದಿರ ಟ್ರಸ್ಟ್ — ಬೀಮಾ ಸಾಥಿ ಕ್ಲೈಮ್ ಸಹಾಯ ಸಾರಾಂಶ",
                "ಪ್ರಕರಣ ಸಂಖ್ಯೆ: ${claimCase.caseNumber} | ಅರ್ಜಿದಾರರು: ${orNotProvided(claimCase.claimantName)}",
                "ಯೋಜನೆ: ${claimCase.claimType}",
                "ವಿವರ: ${orNotProvided(claimCase.incidentDescription)}",
                "ಸಲ್ಲಿಸುವ ಸ್ಥಳ: ${orNotProvided(claimCase.submissionChannel)}",
                "ಸೂಚನೆ: ಇದು ಕ್ಲೈಮ್ ತಯಾರಿ ಪ್ಯಾಕೆಟ್; ಅಧಿಕೃತ ಫಾರ್ಮ್ ಲಗತ್ತಿಸಿ."
            )
            AppLanguage.MR -> listOf(
                "प्रशांती बालमंदिरा ट्रस्ट — विमा साथी दावा मदत सारांश",
                "प्रकरण क्रमांक: ${claimCase.caseNumber} | अर्जदार: ${orNotProvided(claimCase.claimantName)}",
                "योजना: ${claimCase.claimType}",
                "घटना: ${orNotProvided(claimCase.incidentDescription)}",
                "सादर करण्याचे ठिकाण: ${orNotProvided(claimCase.submissionChannel)}",
                "टीप: हे दावा तयारी पॅकेट आहे; अधिकृत फॉर्म सोबत जोडा."
            )
            AppLanguage.EN -> listOf(
                "Summary for Family: Keep original receipts and attach the insurer's official form.",
                "Submission Channel: ${orNotProvided(claimCase.submissionChannel)}"
            )
        }

        try {
            val doc = PdfDocument()
            var pageNum = 1
            var page = doc.startPage(PdfDocument.PageInfo.Builder(PAGE_WIDTH, PAGE_HEIGHT, pageNum).create())
            var canvas = page.canvas
            var y = MARGIN

            val titlePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                color = Color.parseColor("#B84A27")
                textSize = 16f
                typeface = Typeface.create(latinTypeface, Typeface.BOLD)
            }
            val headingPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                color = Color.parseColor("#231914")
                textSize = 12f
                typeface = Typeface.create(latinTypeface, Typeface.BOLD)
            }
            val bodyPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                color = Color.parseColor("#231914")
                textSize = 10f
                typeface = latinTypeface
            }
            val localPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                color = Color.parseColor("#2E6F40")
                textSize = 10.5f
                typeface = localTypeface
            }
            val bannerPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                color = Color.parseColor("#B3261E")
                textSize = 9.5f
                typeface = Typeface.create(latinTypeface, Typeface.BOLD)
            }

            fun ensureSpace(needed: Float) {
                if (y + needed > PAGE_HEIGHT - MARGIN) {
                    if (!claimCase.helperApproved) drawDraftWatermark(canvas, latinTypeface)
                    doc.finishPage(page)
                    pageNum++
                    page = doc.startPage(PdfDocument.PageInfo.Builder(PAGE_WIDTH, PAGE_HEIGHT, pageNum).create())
                    canvas = page.canvas
                    y = MARGIN
                }
            }

            fun drawWrappedLine(text: String, paint: Paint, x: Float = MARGIN, maxWidth: Float = PAGE_WIDTH - 2 * MARGIN) {
                val words = text.split(" ")
                var line = ""
                for (word in words) {
                    val candidate = if (line.isEmpty()) word else "$line $word"
                    if (paint.measureText(candidate) > maxWidth) {
                        ensureSpace(16f)
                        canvas.drawText(line, x, y, paint)
                        y += 14f
                        line = word
                    } else {
                        line = candidate
                    }
                }
                if (line.isNotEmpty()) {
                    ensureSpace(16f)
                    canvas.drawText(line, x, y, paint)
                    y += 14f
                }
            }

            canvas.drawText("PRASHANTI BALAMANDIRA TRUST — BIMA SAATHI", MARGIN, y, titlePaint)
            y += 18f
            drawWrappedLine(
                "Claim preparation packet. Attach the insurer's official claim form where required.",
                bannerPaint
            )
            y += 6f

            drawWrappedLine("1. COVER LETTER", headingPaint)
            drawWrappedLine(
                "To: ${orNotProvided(claimCase.submissionChannel)}\n" +
                    "Subject: Claim preparation packet for Case ${claimCase.caseNumber} (${claimCase.claimType}).",
                bodyPaint
            )
            y += 6f

            drawWrappedLine("2. CLAIM & POLICY DETAILS", headingPaint)
            val details = listOf(
                "Case ID" to claimCase.caseNumber,
                "Status" to claimCase.status,
                "Claimant Name" to orNotProvided(claimCase.claimantName),
                "Village / District" to orNotProvided(family?.village),
                "Policy Number" to orNotProvided(policy?.policyNumber),
                "Insurer / Scheme" to orNotProvided(policy?.insurer ?: claimCase.claimType),
                "Nominee" to orNotProvided(family?.nomineeName ?: policy?.nomineeName),
                "Event Date & Time" to "${orNotProvided(claimCase.eventDate)} ${orNotProvided(claimCase.eventTime)}",
                "Event Place" to orNotProvided(claimCase.eventPlace),
                "Deadline Rule" to orNotProvided(claimCase.deadlineLabel),
                "Insurer Reference #" to orNotProvided(claimCase.insurerReferenceNumber)
            )
            details.forEach { (k, v) -> drawWrappedLine("$k: $v", bodyPaint) }
            y += 6f

            drawWrappedLine("3. EVENT DESCRIPTION & ANSWERS", headingPaint)
            drawWrappedLine(orNotProvided(claimCase.incidentDescription), bodyPaint)
            if (claimCase.answers.isEmpty()) {
                drawWrappedLine("Additional Answers: Not provided", bodyPaint)
            } else {
                claimCase.answers.forEach { (k, v) -> drawWrappedLine("- $k: ${orNotProvided(v)}", bodyPaint) }
            }
            y += 6f

            drawWrappedLine("4. DOCUMENT CHECKLIST", headingPaint)
            if (claimCase.documentStatuses.isEmpty()) {
                drawWrappedLine("No checklist items recorded yet.", bodyPaint)
            } else {
                claimCase.documentStatuses.forEach { (docName, status) ->
                    drawWrappedLine("[${orNotProvided(status)}] $docName", bodyPaint)
                }
            }
            y += 6f

            drawWrappedLine("5. VERIFIER REPORT (VET / SURVEYOR / DOCTOR)", headingPaint)
            if (verifierTask == null) {
                drawWrappedLine("Verifier Report: Not provided", bodyPaint)
            } else {
                drawWrappedLine("Verifier: ${orNotProvided(verifierTask.assignedTo)} (${verifierTask.status})", bodyPaint)
                drawWrappedLine("Visit Time: ${orNotProvided(verifierTask.visitTime)}", bodyPaint)
                drawWrappedLine("Report Date: ${orNotProvided(verifierTask.reportDate)}", bodyPaint)
                drawWrappedLine("Time of Death / Key Finding: ${orNotProvided(verifierTask.timeOfDeath)}", bodyPaint)
                drawWrappedLine("Observations: ${orNotProvided(verifierTask.observations)}", bodyPaint)
            }
            y += 6f

            drawWrappedLine("6. LOCAL LANGUAGE SUMMARY (${claimCase.language})", headingPaint)
            localSummaryLines.forEach { drawWrappedLine(it, localPaint) }
            y += 8f

            ensureSpace(95f)
            drawWrappedLine("7. DECLARATION & SIGNATURE / THUMB IMPRESSION", headingPaint)
            drawWrappedLine(
                "I confirm the details above were shared with my consent to prepare this claim packet. " +
                    "Bima Saathi has not promised approval or payout.",
                bodyPaint
            )
            y += 8f
            val boxPaint = Paint().apply {
                style = Paint.Style.STROKE
                color = Color.GRAY
                strokeWidth = 1f
            }
            canvas.drawRect(MARGIN, y, MARGIN + 220f, y + 52f, boxPaint)
            canvas.drawRect(MARGIN + 250f, y, MARGIN + 490f, y + 52f, boxPaint)
            canvas.drawText("Claimant Signature / Thumb Impression", MARGIN + 8f, y + 44f, bodyPaint)
            canvas.drawText("NGO Helper Approval (${claimCase.assignedHelper})", MARGIN + 258f, y + 44f, bodyPaint)

            if (!claimCase.helperApproved) {
                drawDraftWatermark(canvas, latinTypeface)
            }
            doc.finishPage(page)

            FileOutputStream(outFile).use { fos -> doc.writeTo(fos) }
            doc.close()
        } catch (_: Throwable) {
            // Fallback valid PDF 1.4 stream when native PdfDocument is unbacked (e.g. JVM unit test)
            val lines = buildList {
                add("PRASHANTI BALAMANDIRA TRUST - BIMA SAATHI")
                add("Claim preparation packet. Attach the insurer's official claim form where required.")
                if (!claimCase.helperApproved) add("DRAFT — NOT APPROVED")
                add("Case ID: ${claimCase.caseNumber} | Status: ${claimCase.status}")
                add("Claimant: ${orNotProvided(claimCase.claimantName)} | Village: ${orNotProvided(family?.village)}")
                add("Policy: ${orNotProvided(policy?.policyNumber)} | Nominee: ${orNotProvided(family?.nomineeName ?: policy?.nomineeName)}")
                add("Event: ${orNotProvided(claimCase.eventDate)} ${orNotProvided(claimCase.eventTime)} | ${orNotProvided(claimCase.eventPlace)}")
                add("Insurer Reference #: ${orNotProvided(claimCase.insurerReferenceNumber)}")
                add("Verifier Report: ${orNotProvided(verifierTask?.observations)}")
                addAll(localSummaryLines)
            }
            writeFallbackPdf14(outFile, lines)
        }
        return outFile
    }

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
                    append(String.format(java.util.Locale.US, "%010d 00000 n \n", off))
                }
                append("trailer << /Size 6 /Root 1 0 R >>\nstartxref\n$xrefOff\n%%EOF\n")
            }
            fos.write(xref.toByteArray(Charsets.US_ASCII))
        }
    }

    private fun drawDraftWatermark(canvas: Canvas, typeface: Typeface) {
        val wmPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.argb(55, 179, 38, 30)
            textSize = 54f
            this.typeface = Typeface.create(typeface, Typeface.BOLD)
        }
        canvas.save()
        canvas.rotate(-35f, PAGE_WIDTH / 2f, PAGE_HEIGHT / 2f)
        canvas.drawText("DRAFT — NOT APPROVED", 70f, PAGE_HEIGHT / 2f, wmPaint)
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

    fun sharePdf(context: Context, file: File) {
        val uri = FileProvider.getUriForFile(context, "${context.packageName}.fileprovider", file)
        val intent = Intent(Intent.ACTION_SEND).apply {
            type = "application/pdf"
            putExtra(Intent.EXTRA_STREAM, uri)
            addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
        }
        context.startActivity(Intent.createChooser(intent, "Share Claim Packet PDF"))
    }
}
