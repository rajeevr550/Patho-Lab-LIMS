package com.example.util

import android.content.Context
import android.content.Intent
import android.net.Uri
import android.print.PrintAttributes
import android.print.PrintManager
import android.webkit.WebResourceRequest
import android.webkit.WebView
import android.webkit.WebViewClient
import android.widget.Toast
import com.example.model.*
import java.net.URLEncoder
import java.text.SimpleDateFormat
import java.util.*

object PrintAndShareHelper {

    private var activeWebView: WebView? = null

    fun openWhatsAppReceipt(context: Context, order: LabOrder, settings: LabSettings) {
        val testsList = order.selectedTests.joinToString("\n") { "• ${it.name} — ₹${it.price.toInt()}" }
        val statusText = if (order.balanceDue <= 0.0) "PAID" else "PARTIAL (Due: ₹${order.balanceDue.toInt()})"
        val msg = buildString {
            appendLine("*${settings.labName}*")
            appendLine("${settings.address}")
            appendLine("Ph: ${settings.phone}")
            appendLine("-------------------------")
            appendLine("*BILLING RECEIPT*")
            appendLine("Sample ID: *${order.sampleId}*")
            appendLine("Patient: ${order.patientName} (${order.patientAge}Y / ${order.patientGender.label})")
            appendLine("Ref. By: ${order.doctorName}")
            appendLine("Date: ${formatDateTime(order.createdAt)}")
            appendLine("")
            appendLine("*Tests Booked:*")
            appendLine(testsList)
            appendLine("")
            appendLine("Subtotal: ₹${order.subtotal.toInt()}")
            if (order.discountValue > 0) {
                val discStr = if (order.discountType == DiscountType.PERCENT) "${order.discountValue.toInt()}%" else "₹${order.discountValue.toInt()}"
                appendLine("Discount: $discStr")
            }
            appendLine("Net Payable: *₹${order.netPayable.toInt()}*")
            appendLine("Paid (${order.paymentMode.label}): ₹${order.amountPaid.toInt()}")
            appendLine("Payment Status: *$statusText*")
            appendLine("-------------------------")
            appendLine("Thank you for choosing ${settings.labName}!")
        }
        launchWhatsApp(context, order.patientMobile, msg)
    }

    fun openWhatsAppReport(
        context: Context,
        order: LabOrder,
        settings: LabSettings,
        resolvedTests: List<TestDefinition>,
        resultsMap: Map<String, TestResultRecord>
    ) {
        val abnormalHighlights = mutableListOf<String>()
        resolvedTests.forEach { test ->
            val res = resultsMap[test.id] ?: return@forEach
            test.parameters.forEach { p ->
                val v = res.parameterValues[p.id].orEmpty()
                if (v.isNotBlank()) {
                    val flag = p.evaluateFlag(v, order.patientAge, order.patientGender)
                    if (flag != AbnormalFlag.NORMAL) {
                        abnormalHighlights.add("• ${p.name}: *$v ${p.unit}* [${flag.code}] (Ref: ${p.formatReferenceInterval(order.patientAge, order.patientGender)})")
                    }
                }
            }
        }

        val msg = buildString {
            appendLine("*${settings.labName}*")
            appendLine("Reg No: ${settings.registrationNo}")
            appendLine("-------------------------")
            appendLine("*PATHOLOGY LAB REPORT READY*")
            appendLine("Patient: *${order.patientName}* (${order.patientAge}Y / ${order.patientGender.label})")
            appendLine("Sample ID: *${order.sampleId}*")
            appendLine("Ref. By: ${order.doctorName}")
            appendLine("Tests: ${order.selectedTests.joinToString(", ") { it.code }}")
            if (abnormalHighlights.isNotEmpty()) {
                appendLine("")
                appendLine("*Flagged Parameters:*")
                abnormalHighlights.take(6).forEach { appendLine(it) }
            } else {
                appendLine("")
                appendLine("All entered parameters are within reference intervals.")
            }
            appendLine("")
            appendLine("Please save/print your official A4 PDF report attached or collect the signed copy from ${order.collectionCenter}.")
            appendLine("Lab Contact: ${settings.phone}")
        }
        launchWhatsApp(context, order.patientMobile, msg)
    }

    private fun launchWhatsApp(context: Context, rawMobile: String, message: String) {
        val digits = rawMobile.filter { it.isDigit() }
        val phoneWithCountry = when {
            digits.length == 10 -> "91$digits"
            digits.length > 10 -> digits
            else -> ""
        }
        val encoded = URLEncoder.encode(message, "UTF-8")
        val uri = if (phoneWithCountry.isNotEmpty()) {
            Uri.parse("https://wa.me/$phoneWithCountry?text=$encoded")
        } else {
            Uri.parse("https://wa.me/?text=$encoded")
        }
        try {
            val intent = Intent(Intent.ACTION_VIEW, uri)
            context.startActivity(intent)
        } catch (_: Exception) {
            // Fallback to Android share sheet if no browser/WhatsApp handles wa.me
            val share = Intent(Intent.ACTION_SEND).apply {
                type = "text/plain"
                putExtra(Intent.EXTRA_TEXT, message)
            }
            context.startActivity(Intent.createChooser(share, "Share via"))
        }
    }

    fun printReceiptHtml(
        context: Context,
        order: LabOrder,
        settings: LabSettings,
        thermalMode: Boolean
    ) {
        val pageCss = if (thermalMode) {
            "@page { size: 80mm auto; margin: 4mm; } body { width: 72mm; font-size: 11px; }"
        } else {
            "@page { size: A4; margin: 14mm; } body { font-size: 13px; }"
        }
        val rows = order.selectedTests.joinToString("") { item ->
            "<tr><td>${escapeHtml(item.name)}<br><small>${escapeHtml(item.code)}</small></td><td style='text-align:right'>₹${item.price.toInt()}</td></tr>"
        }
        val barcodeSvg = buildBarcodeSvg(order.sampleId)
        val paymentBadge = if (order.balanceDue <= 0.0) "PAID" else "BALANCE DUE: ₹${order.balanceDue.toInt()}"
        val html = """
            <!DOCTYPE html>
            <html>
            <head>
            <meta charset="utf-8"/>
            <style>
                $pageCss
                body { font-family: Arial, Helvetica, sans-serif; color: #0F172A; margin: 0 auto; }
                .header { text-align: center; border-bottom: 2px solid #0B6E7E; padding-bottom: 8px; margin-bottom: 10px; }
                .lab-name { font-size: 16px; font-weight: bold; color: #0B6E7E; }
                .meta { font-size: 11px; color: #475569; }
                .barcode { text-align: center; margin: 8px 0; }
                table { width: 100%; border-collapse: collapse; margin: 8px 0; }
                th, td { padding: 5px 4px; border-bottom: 1px dashed #CBD5E1; text-align: left; }
                .totals td { border-bottom: none; padding: 3px 4px; }
                .badge { display: inline-block; padding: 4px 8px; border: 1px solid #0B6E7E; font-weight: bold; border-radius: 4px; margin-top: 6px; }
            </style>
            </head>
            <body>
                <div class="header">
                    <div class="lab-name">${escapeHtml(settings.labName)}</div>
                    <div class="meta">${escapeHtml(settings.address)}</div>
                    <div class="meta">Ph: ${escapeHtml(settings.phone)} | Reg: ${escapeHtml(settings.registrationNo)}</div>
                </div>
                <div style="display:flex;justify-content:space-between;margin-bottom:6px;">
                    <div><strong>Bill / Sample:</strong> ${escapeHtml(order.sampleId)}<br/>
                    <strong>Patient:</strong> ${escapeHtml(order.patientName)} (${order.patientAge}Y/${order.patientGender.label})<br/>
                    <strong>Mobile:</strong> ${escapeHtml(order.patientMobile)}</div>
                    <div style="text-align:right;"><strong>Date:</strong> ${formatDateTime(order.createdAt)}<br/>
                    <strong>Ref. By:</strong> ${escapeHtml(order.doctorName)}<br/>
                    <strong>Type:</strong> ${escapeHtml(order.collectionType.label)}</div>
                </div>
                <div class="barcode">$barcodeSvg<div style="font-family:monospace;font-size:11px;letter-spacing:2px;">${escapeHtml(order.sampleId)}</div></div>
                <table>
                    <thead><tr><th>Test / Package</th><th style="text-align:right">Amount</th></tr></thead>
                    <tbody>$rows</tbody>
                </table>
                <table class="totals">
                    <tr><td>Subtotal</td><td style="text-align:right">₹${order.subtotal.toInt()}</td></tr>
                    <tr><td>Discount</td><td style="text-align:right">- ₹${(order.subtotal - order.netPayable).toInt()}</td></tr>
                    <tr><td><strong>Net Payable</strong></td><td style="text-align:right"><strong>₹${order.netPayable.toInt()}</strong></td></tr>
                    <tr><td>Paid (${escapeHtml(order.paymentMode.label)})</td><td style="text-align:right">₹${order.amountPaid.toInt()}</td></tr>
                    <tr><td><strong>Balance Due</strong></td><td style="text-align:right"><strong>₹${order.balanceDue.toInt()}</strong></td></tr>
                </table>
                <div style="text-align:center;"><span class="badge">$paymentBadge</span></div>
                <p style="text-align:center;font-size:10px;color:#64748B;margin-top:12px;">Thank you for trusting ${escapeHtml(settings.labName)}</p>
            </body>
            </html>
        """.trimIndent()

        triggerWebPrint(context, "Receipt_${order.sampleId}", html)
    }

    fun printA4ReportHtml(
        context: Context,
        order: LabOrder,
        settings: LabSettings,
        resolvedTests: List<TestDefinition>,
        resultsMap: Map<String, TestResultRecord>,
        includeLetterhead: Boolean
    ) {
        val collectedTime = order.statusTimestamps[SampleStatus.SAMPLE_COLLECTED.name] ?: order.createdAt
        val reportedTime = order.statusTimestamps[SampleStatus.REPORT_READY.name] ?: System.currentTimeMillis()

        val headerHtml = if (includeLetterhead) {
            """
            <div class="letterhead">
                <div>
                    <div class="lab-title">${escapeHtml(settings.labName)}</div>
                    <div class="lab-sub">${escapeHtml(settings.address)}</div>
                    <div class="lab-sub">Phone: ${escapeHtml(settings.phone)} | Reg. No: ${escapeHtml(settings.registrationNo)}</div>
                </div>
                <div class="report-tag">PATHOLOGY REPORT</div>
            </div>
            """
        } else {
            "<div style='height: 36mm;'></div>"
        }

        val footerHtml = if (includeLetterhead) {
            """
            <div class="footer-bar">
                <span>${escapeHtml(settings.labName)} • Computerized Lab Report</span>
                <span>Verified Sample: ${escapeHtml(order.sampleId)}</span>
            </div>
            """
        } else {
            "<div style='height: 18mm;'></div>"
        }

        val testSections = resolvedTests.joinToString("") { test ->
            val result = resultsMap[test.id]
            val rows = test.parameters.joinToString("") { param ->
                val raw = result?.parameterValues?.get(param.id).orEmpty()
                val displayVal = raw.ifBlank { "Pending" }
                val flag = param.evaluateFlag(raw, order.patientAge, order.patientGender)
                val valStyle = when (flag) {
                    AbnormalFlag.HIGH -> "color:#C81E1E;font-weight:bold;"
                    AbnormalFlag.LOW -> "color:#1D4ED8;font-weight:bold;"
                    AbnormalFlag.ABNORMAL_TEXT -> "color:#C81E1E;font-weight:bold;"
                    AbnormalFlag.NORMAL -> ""
                }
                val flagBadge = if (flag != AbnormalFlag.NORMAL) " <span style='font-size:10px;padding:1px 4px;border-radius:3px;border:1px solid currentColor;'>${flag.code}</span>" else ""
                val ref = param.formatReferenceInterval(order.patientAge, order.patientGender)
                """
                <tr>
                    <td>${escapeHtml(param.name)}</td>
                    <td style="$valStyle">${escapeHtml(displayVal)}$flagBadge</td>
                    <td>${escapeHtml(param.unit)}</td>
                    <td>${escapeHtml(ref)}</td>
                </tr>
                """.trimIndent()
            }
            val notesHtml = if (!result?.notes.isNullOrBlank()) {
                "<div class='notes'><strong>Clinical Note:</strong> ${escapeHtml(result!!.notes)}</div>"
            } else ""

            """
            <div class="test-block">
                <div class="test-header">${escapeHtml(test.name)} <span style="font-weight:normal;font-size:11px;color:#475569;">(${escapeHtml(test.category)} • ${escapeHtml(test.tubeType.label)})</span></div>
                <table>
                    <thead>
                        <tr>
                            <th style="width:38%;">Investigation / Parameter</th>
                            <th style="width:22%;">Observed Value</th>
                            <th style="width:15%;">Unit</th>
                            <th style="width:25%;">Reference Interval</th>
                        </tr>
                    </thead>
                    <tbody>$rows</tbody>
                </table>
                $notesHtml
            </div>
            """.trimIndent()
        }

        val qrSvg = buildQrSvg("${order.sampleId}|${order.patientName}|${settings.registrationNo}")

        val html = """
            <!DOCTYPE html>
            <html>
            <head>
            <meta charset="utf-8"/>
            <style>
                @media print {
                    @page { size: A4; margin: 12mm; }
                }
                body { font-family: Arial, Helvetica, sans-serif; color: #0F172A; font-size: 12px; margin: 0; }
                .letterhead { display:flex; justify-content:space-between; align-items:center; border-bottom: 3px solid #0B6E7E; padding-bottom: 10px; margin-bottom: 12px; }
                .lab-title { font-size: 20px; font-weight: bold; color: #0B6E7E; }
                .lab-sub { font-size: 11px; color: #475569; margin-top: 2px; }
                .report-tag { background:#0B6E7E; color:#fff; padding:6px 12px; font-weight:bold; border-radius:4px; font-size:12px; }
                .demo-box { display:grid; grid-template-columns: 1fr 1fr; gap: 8px; background:#F8FAFC; border:1px solid #CBD5E1; border-radius:6px; padding:10px; margin-bottom:14px; font-size:11.5px; }
                .test-block { margin-bottom: 14px; page-break-inside: avoid; }
                .test-header { background:#E6EDF2; color:#0F172A; font-weight:bold; padding:6px 8px; border-left:4px solid #0B6E7E; font-size:13px; }
                table { width:100%; border-collapse:collapse; margin-top:4px; }
                th { text-align:left; background:#F1F5F9; padding:6px 8px; font-size:11px; color:#334155; border-bottom:1px solid #CBD5E1; }
                td { padding:6px 8px; border-bottom:1px solid #E2E8F0; }
                .notes { font-size:11px; color:#334155; background:#F8FAFC; padding:5px 8px; border-left:2px solid #94A3B8; margin-top:4px; }
                .sig-row { display:flex; justify-content:space-between; align-items:flex-end; margin-top:26px; padding-top:12px; border-top:1px solid #CBD5E1; page-break-inside: avoid; }
                .sig-box { text-align:center; width:34%; }
                .sig-line { border-top:1px solid #334155; margin-top:28px; padding-top:4px; font-weight:bold; font-size:11.5px; }
                .footer-bar { display:flex; justify-content:space-between; margin-top:16px; font-size:10px; color:#64748B; border-top:1px dashed #CBD5E1; padding-top:6px; }
            </style>
            </head>
            <body>
                $headerHtml
                <div class="demo-box">
                    <div>
                        <div><strong>Patient Name:</strong> ${escapeHtml(order.patientName)}</div>
                        <div><strong>Age / Gender:</strong> ${order.patientAge} Years / ${order.patientGender.label}</div>
                        <div><strong>Mobile:</strong> ${escapeHtml(order.patientMobile)}</div>
                        <div><strong>Ref. By:</strong> ${escapeHtml(order.doctorName)}</div>
                    </div>
                    <div>
                        <div><strong>Sample ID:</strong> ${escapeHtml(order.sampleId)}</div>
                        <div><strong>Collection Center:</strong> ${escapeHtml(order.collectionCenter)} (${order.collectionType.label})</div>
                        <div><strong>Sample Collected:</strong> ${formatDateTime(collectedTime)}</div>
                        <div><strong>Reported On:</strong> ${formatDateTime(reportedTime)}</div>
                    </div>
                </div>
                $testSections
                <div class="sig-row">
                    <div style="display:flex;align-items:center;gap:8px;">
                        $qrSvg
                        <div style="font-size:10px;color:#475569;"><strong>Scan to Verify</strong><br/>${escapeHtml(order.sampleId)}<br/>End of Report</div>
                    </div>
                    <div class="sig-box">
                        <div class="sig-line">${escapeHtml(settings.technicianName)}</div>
                        <div style="font-size:10.5px;color:#475569;">Lab Technician</div>
                    </div>
                    <div class="sig-box">
                        <div class="sig-line">${escapeHtml(settings.pathologistName)}</div>
                        <div style="font-size:10.5px;color:#475569;">${escapeHtml(settings.pathologistDegree)}</div>
                    </div>
                </div>
                $footerHtml
            </body>
            </html>
        """.trimIndent()

        triggerWebPrint(context, "Report_${order.sampleId}", html)
    }

    private fun triggerWebPrint(context: Context, jobName: String, html: String) {
        try {
            val webView = WebView(context)
            activeWebView = webView
            webView.webViewClient = object : WebViewClient() {
                override fun shouldOverrideUrlLoading(view: WebView?, request: WebResourceRequest?) = false
                override fun onPageFinished(view: WebView, url: String) {
                    val printManager = context.getSystemService(Context.PRINT_SERVICE) as? PrintManager
                    if (printManager != null) {
                        val adapter = view.createPrintDocumentAdapter(jobName)
                        printManager.print(
                            jobName,
                            adapter,
                            PrintAttributes.Builder().build()
                        )
                    } else {
                        Toast.makeText(context, "Print service unavailable on device", Toast.LENGTH_SHORT).show()
                    }
                }
            }
            webView.loadDataWithBaseURL(null, html, "text/HTML", "UTF-8", null)
        } catch (e: Exception) {
            Toast.makeText(context, "Unable to open print preview: ${e.message}", Toast.LENGTH_SHORT).show()
        }
    }

    private fun buildBarcodeSvg(code: String): String {
        val bars = StringBuilder()
        var x = 2
        code.forEachIndexed { idx, ch ->
            val v = ch.code
            val w1 = (v % 3) + 1
            val w2 = ((v + idx) % 2) + 1
            bars.append("<rect x='$x' y='0' width='$w1' height='32' fill='#0F172A'/>")
            x += w1 + w2
            bars.append("<rect x='$x' y='0' width='1' height='32' fill='#0F172A'/>")
            x += 2 + (idx % 2)
        }
        return "<svg width='$x' height='34' viewBox='0 0 $x 34' xmlns='http://www.w3.org/2000/svg'>$bars</svg>"
    }

    private fun buildQrSvg(seed: String): String {
        val grid = 15
        val cell = 4
        val size = grid * cell
        val rects = StringBuilder()
        val hash = seed.hashCode()
        for (r in 0 until grid) {
            for (c in 0 until grid) {
                val inTopLeft = r < 4 && c < 4
                val inTopRight = r < 4 && c >= grid - 4
                val inBottomLeft = r >= grid - 4 && c < 4
                val filled = when {
                    inTopLeft || inTopRight || inBottomLeft -> {
                        val lr = if (r >= grid - 4) r - (grid - 4) else r
                        val lc = if (c >= grid - 4) c - (grid - 4) else c
                        lr == 0 || lr == 3 || lc == 0 || lc == 3 || (lr in 1..2 && lc in 1..2 && (lr == 1 || lc == 1))
                    }
                    else -> ((hash xor (r * 31 + c * 17)) and 1) == 0
                }
                if (filled) {
                    rects.append("<rect x='${c * cell}' y='${r * cell}' width='$cell' height='$cell' fill='#0F172A'/>")
                }
            }
        }
        return "<svg width='$size' height='$size' viewBox='0 0 $size $size' xmlns='http://www.w3.org/2000/svg'>$rects</svg>"
    }

    private fun escapeHtml(text: String): String {
        return text
            .replace("&", "&amp;")
            .replace("<", "&lt;")
            .replace(">", "&gt;")
            .replace("\"", "&quot;")
    }

    fun formatDateTime(millis: Long): String {
        val sdf = SimpleDateFormat("dd MMM yyyy, hh:mm a", Locale.getDefault())
        return sdf.format(Date(millis))
    }

    fun formatShortTime(millis: Long): String {
        val sdf = SimpleDateFormat("hh:mm a", Locale.getDefault())
        return sdf.format(Date(millis))
    }
}
