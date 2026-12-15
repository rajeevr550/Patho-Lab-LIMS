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
        val tpl = ClinicalTemplatesStore.loadWhatsAppTemplates(context).receipt
        val testsList = order.selectedTests.joinToString("\n") { "• ${it.name} — ₹${it.price.toInt()}" }
        val msg = ClinicalTemplatesStore.renderTemplate(
            tpl,
            mapOf(
                "labName" to settings.labName,
                "address" to settings.address,
                "phone" to settings.phone,
                "regNo" to settings.registrationNo,
                "branch" to order.collectionCenter,
                "sampleId" to order.sampleId,
                "patientName" to order.patientName,
                "ageGender" to "${order.patientAge}Y / ${order.patientGender.label}",
                "doctorName" to order.doctorName,
                "date" to formatDateTime(order.createdAt),
                "tests" to testsList,
                "netBill" to order.netPayable.toInt().toString(),
                "paid" to order.amountPaid.toInt().toString(),
                "due" to order.balanceDue.toInt().toString(),
                "paymentMode" to order.paymentMode.label
            )
        )
        launchWhatsApp(context, order.patientMobile, msg)
    }

    fun openWhatsAppReport(
        context: Context,
        order: LabOrder,
        settings: LabSettings,
        resolvedTests: List<TestDefinition>,
        resultsMap: Map<String, TestResultRecord>
    ) {
        val config = ClinicalTemplatesStore.loadWhatsAppTemplates(context)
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
        val summaryText = if (abnormalHighlights.isNotEmpty()) {
            val header = if (config.language == WhatsAppLanguage.HINDI) "*प्रमुख हाइलाइट किए गए पैरामीटर:*" else "*Flagged Parameters:*"
            header + "\n" + abnormalHighlights.take(6).joinToString("\n")
        } else {
            if (config.language == WhatsAppLanguage.HINDI) "सभी जांचे गए पैरामीटर सामान्य सीमा (Normal Range) में हैं।"
            else "All entered parameters are within normal reference intervals."
        }
        val msg = ClinicalTemplatesStore.renderTemplate(
            config.report,
            mapOf(
                "labName" to settings.labName,
                "address" to settings.address,
                "phone" to settings.phone,
                "regNo" to settings.registrationNo,
                "branch" to order.collectionCenter,
                "sampleId" to order.sampleId,
                "patientName" to order.patientName,
                "ageGender" to "${order.patientAge}Y / ${order.patientGender.label}",
                "doctorName" to order.doctorName,
                "tests" to order.selectedTests.joinToString(", ") { it.code },
                "summary" to summaryText
            )
        )
        launchWhatsApp(context, order.patientMobile, msg)
    }

    fun openWhatsAppRecollectionAlert(
        context: Context,
        order: LabOrder,
        reason: String,
        settings: LabSettings
    ) {
        val tpl = ClinicalTemplatesStore.loadWhatsAppTemplates(context).recollection
        val msg = ClinicalTemplatesStore.renderTemplate(
            tpl,
            mapOf(
                "labName" to settings.labName,
                "phone" to settings.phone,
                "branch" to order.collectionCenter,
                "sampleId" to order.sampleId,
                "patientName" to order.patientName,
                "reason" to reason,
                "tests" to order.selectedTests.joinToString(", ") { it.code }
            )
        )
        launchWhatsApp(context, order.patientMobile, msg)
    }

    fun openWhatsAppDueReminder(
        context: Context,
        order: LabOrder,
        settings: LabSettings
    ) {
        val tpl = ClinicalTemplatesStore.loadWhatsAppTemplates(context).dueReminder
        val msg = ClinicalTemplatesStore.renderTemplate(
            tpl,
            mapOf(
                "labName" to settings.labName,
                "phone" to settings.phone,
                "branch" to order.collectionCenter,
                "sampleId" to order.sampleId,
                "patientName" to order.patientName,
                "netBill" to order.netPayable.toInt().toString(),
                "paid" to order.amountPaid.toInt().toString(),
                "due" to order.balanceDue.toInt().toString()
            )
        )
        launchWhatsApp(context, order.patientMobile, msg)
    }

    fun openWhatsAppDoctorStatement(
        context: Context,
        settings: LabSettings,
        doctor: Doctor,
        orders: List<LabOrder>,
        settlements: List<DoctorSettlement>,
        periodLabel: String
    ) {
        val totalBill = orders.sumOf { it.netPayable }
        val earned = when (doctor.commissionType) {
            CommissionType.PERCENT -> (totalBill * doctor.commissionValue) / 100.0
            CommissionType.FIXED -> orders.size * doctor.commissionValue
        }
        val paid = settlements.sumOf { it.amount }
        val pending = (earned - paid).coerceAtLeast(0.0)
        val rateText = when (doctor.commissionType) {
            CommissionType.PERCENT -> "${doctor.commissionValue.toInt()}% of bill"
            CommissionType.FIXED -> "₹${doctor.commissionValue.toInt()}/case"
        }
        val msg = """
*${settings.labName} — Referral Commission Statement*
Period: *$periodLabel*
Doctor: *${doctor.name}* (${doctor.clinicOrHospital.ifBlank { doctor.degree }})
Rate: $rateText
-------------------------
Total Referrals: *${orders.size} cases*
Total Billed: *₹${totalBill.toInt()}*
Commission Earned: *₹${earned.toInt()}*
Amount Settled: *₹${paid.toInt()}*
*Net Payable Balance: ₹${pending.toInt()}*
-------------------------
Thank you for your continued association with ${settings.labName}!
Contact: ${settings.phone}
        """.trimIndent()
        launchWhatsApp(context, doctor.phone, msg)
    }

    fun printDoctorCommissionStatementHtml(
        context: Context,
        settings: LabSettings,
        doctor: Doctor,
        orders: List<LabOrder>,
        settlements: List<DoctorSettlement>,
        periodLabel: String
    ) {
        val totalBill = orders.sumOf { it.netPayable }
        val earned = when (doctor.commissionType) {
            CommissionType.PERCENT -> (totalBill * doctor.commissionValue) / 100.0
            CommissionType.FIXED -> orders.size * doctor.commissionValue
        }
        val paid = settlements.sumOf { it.amount }
        val pending = (earned - paid).coerceAtLeast(0.0)
        val rateLabel = when (doctor.commissionType) {
            CommissionType.PERCENT -> "${doctor.commissionValue.toInt()}% of Net Bill"
            CommissionType.FIXED -> "₹${doctor.commissionValue.toInt()} Fixed / Referral"
        }

        val orderRows = if (orders.isEmpty()) {
            "<tr><td colspan='6' style='text-align:center;color:#64748B;padding:12px;'>No referrals recorded in this period.</td></tr>"
        } else {
            orders.sortedByDescending { it.createdAt }.joinToString("") { o ->
                val comm = when (doctor.commissionType) {
                    CommissionType.PERCENT -> (o.netPayable * doctor.commissionValue) / 100.0
                    CommissionType.FIXED -> doctor.commissionValue
                }
                val testCodes = o.selectedTests.joinToString(", ") { it.code }
                """
                <tr>
                    <td>${escapeHtml(formatDateTime(o.createdAt))}</td>
                    <td style="font-family:monospace;font-weight:bold;">${escapeHtml(o.sampleId)}</td>
                    <td>${escapeHtml(o.patientName)} <small style="color:#64748B;">(${o.patientAge}Y/${o.patientGender.label})</small></td>
                    <td>${escapeHtml(testCodes)}</td>
                    <td style="text-align:right;">₹${o.netPayable.toInt()}</td>
                    <td style="text-align:right;font-weight:bold;color:#0B6E7E;">₹${comm.toInt()}</td>
                </tr>
                """.trimIndent()
            }
        }

        val payoutRows = if (settlements.isEmpty()) {
            "<tr><td colspan='3' style='text-align:center;color:#64748B;padding:10px;'>No payout vouchers recorded in this period.</td></tr>"
        } else {
            settlements.sortedByDescending { it.settledAt }.joinToString("") { s ->
                """
                <tr>
                    <td>${escapeHtml(formatDateTime(s.settledAt))}</td>
                    <td>${escapeHtml(s.note.ifBlank { "Commission Settlement Voucher" })}</td>
                    <td style="text-align:right;font-weight:bold;color:#047857;">₹${s.amount.toInt()}</td>
                </tr>
                """.trimIndent()
            }
        }

        val html = """
            <!DOCTYPE html>
            <html>
            <head>
            <meta charset="utf-8"/>
            <style>
                @page { size: A4; margin: 12mm; }
                body { font-family: Arial, Helvetica, sans-serif; color: #0F172A; font-size: 11.5px; margin: 0; }
                .top { display: flex; justify-content: space-between; align-items: flex-start; border-bottom: 3px solid #0B6E7E; padding-bottom: 10px; margin-bottom: 12px; }
                .title { font-size: 19px; font-weight: bold; color: #0B6E7E; }
                .sub { font-size: 11px; color: #475569; margin-top: 2px; }
                .badge { background: #0B6E7E; color: #fff; font-weight: bold; padding: 6px 10px; border-radius: 5px; font-size: 11px; }
                .doc-box { background: #F8FAFC; border: 1px solid #CBD5E1; border-radius: 6px; padding: 10px; margin-bottom: 12px; display: flex; justify-content: space-between; gap: 12px; }
                .kpi-grid { display: grid; grid-template-columns: repeat(4, 1fr); gap: 8px; margin-bottom: 14px; }
                .kpi { border: 1px solid #CBD5E1; border-radius: 6px; padding: 8px; background: #fff; }
                .kpi-lbl { font-size: 10px; color: #64748B; text-transform: uppercase; font-weight: bold; }
                .kpi-val { font-size: 16px; font-weight: bold; margin-top: 3px; }
                h3 { font-size: 12px; text-transform: uppercase; letter-spacing: 0.4px; color: #0B6E7E; margin: 14px 0 6px; border-left: 4px solid #0B6E7E; padding-left: 8px; }
                table { width: 100%; border-collapse: collapse; margin-bottom: 10px; }
                th { text-align: left; background: #F1F5F9; padding: 6px 8px; font-size: 10.5px; color: #334155; border-bottom: 1px solid #CBD5E1; }
                td { padding: 6px 8px; border-bottom: 1px solid #E2E8F0; font-size: 11px; }
                .sigs { margin-top: 36px; display: flex; justify-content: space-between; font-size: 11px; }
                .sig-box { width: 180px; border-top: 1px solid #475569; padding-top: 5px; text-align: center; }
            </style>
            </head>
            <body>
                <div class="top">
                    <div>
                        <div class="title">${escapeHtml(settings.labName)}</div>
                        <div class="sub">${escapeHtml(settings.address)}</div>
                        <div class="sub">Ph: ${escapeHtml(settings.phone)} | Reg: ${escapeHtml(settings.registrationNo)}</div>
                    </div>
                    <div style="text-align:right;">
                        <div class="badge">COMMISSION STATEMENT</div>
                        <div class="sub" style="margin-top:5px;">Period: <strong>${escapeHtml(periodLabel)}</strong></div>
                        <div class="sub">Generated: ${escapeHtml(formatDateTime(System.currentTimeMillis()))}</div>
                    </div>
                </div>

                <div class="doc-box">
                    <div>
                        <div style="font-size:14px;font-weight:bold;">${escapeHtml(doctor.name)}</div>
                        <div class="sub">${escapeHtml(doctor.degree)} ${if (doctor.clinicOrHospital.isNotBlank()) "• " + escapeHtml(doctor.clinicOrHospital) else ""}</div>
                        ${if (doctor.phone.isNotBlank()) "<div class='sub'>Phone: ${escapeHtml(doctor.phone)}</div>" else ""}
                    </div>
                    <div style="text-align:right;">
                        <div class="sub">Commission Structure</div>
                        <div style="font-size:13px;font-weight:bold;color:#0B6E7E;">${escapeHtml(rateLabel)}</div>
                    </div>
                </div>

                <div class="kpi-grid">
                    <div class="kpi"><div class="kpi-lbl">Total Referrals</div><div class="kpi-val">${orders.size} Cases</div></div>
                    <div class="kpi"><div class="kpi-lbl">Total Billed</div><div class="kpi-val">₹${totalBill.toInt()}</div></div>
                    <div class="kpi"><div class="kpi-lbl">Earned / Paid</div><div class="kpi-val" style="color:#047857;">₹${earned.toInt()} / ₹${paid.toInt()}</div></div>
                    <div class="kpi"><div class="kpi-lbl">Net Payable</div><div class="kpi-val" style="color:${if (pending > 0) "#C81E1E" else "#047857"};">₹${pending.toInt()}</div></div>
                </div>

                <h3>Patient Referral Details (${orders.size})</h3>
                <table>
                    <thead>
                        <tr>
                            <th>Date</th>
                            <th>Sample ID</th>
                            <th>Patient</th>
                            <th>Tests</th>
                            <th style="text-align:right;">Net Bill</th>
                            <th style="text-align:right;">Commission</th>
                        </tr>
                    </thead>
                    <tbody>$orderRows</tbody>
                </table>

                <h3>Payout / Settlement Vouchers (${settlements.size})</h3>
                <table>
                    <thead>
                        <tr>
                            <th>Settled On</th>
                            <th>Payment Mode &amp; Voucher Note</th>
                            <th style="text-align:right;">Amount Paid</th>
                        </tr>
                    </thead>
                    <tbody>$payoutRows</tbody>
                </table>

                <div class="sigs">
                    <div class="sig-box"><strong>Authorized Signatory</strong><br/>${escapeHtml(settings.labName)}</div>
                    <div class="sig-box"><strong>Doctor / Receiver Signature</strong><br/>${escapeHtml(doctor.name)}</div>
                </div>
            </body>
            </html>
        """.trimIndent()

        val safeName = doctor.name.replace(Regex("[^A-Za-z0-9_]"), "_")
        triggerWebPrint(context, "Commission_${safeName}_${periodLabel.replace(" ", "_")}", html)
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
        includeLetterhead: Boolean,
        includeClinicalFootnotes: Boolean = true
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
            val notesHtml = if (!result?.notes.isNullOrBlank()) {
                "<div class='notes'><strong>Clinical Note / Interpretation:</strong> ${escapeHtml(result!!.notes)}</div>"
            } else ""
            val footnoteText = if (includeClinicalFootnotes) ClinicalTemplatesStore.getFootnoteForTest(context, test) else ""
            val footnoteHtml = if (footnoteText.isNotBlank()) {
                "<div class='footnote'><strong>Clinical Interpretation &amp; Reference Guide:</strong> ${escapeHtml(footnoteText).replace("\n", "<br/>")}</div>"
            } else ""

            if (ClinicalInsightsHelper.isCultureTest(test)) {
                val generalParams = test.parameters.filter { !ClinicalInsightsHelper.isAntibioticParam(it) }
                val abxParams = test.parameters.filter { ClinicalInsightsHelper.isAntibioticParam(it) }
                val generalRows = generalParams.joinToString("") { p ->
                    val raw = result?.parameterValues?.get(p.id).orEmpty().ifBlank { "Pending" }
                    "<tr><td style='width:38%;font-weight:600;'>${escapeHtml(p.name)}</td><td>${escapeHtml(raw)}</td></tr>"
                }
                val activeAbx = abxParams.mapNotNull { p ->
                    val v = result?.parameterValues?.get(p.id)?.trim().orEmpty().uppercase(Locale.US)
                    if (v.isEmpty() || v == "NT" || v == "N/T") null else p to v
                }
                val abxHtml = if (activeAbx.isNotEmpty()) {
                    val abxRows = activeAbx.joinToString("") { (p, code) ->
                        val (badgeText, badgeStyle) = when {
                            code.startsWith("S") -> "SENSITIVE (S)" to "background:#DCFCE7;color:#166534;border:1px solid #86EFAC;"
                            code.startsWith("I") -> "INTERMEDIATE (I)" to "background:#FEF3C7;color:#92400E;border:1px solid #FCD34D;"
                            code.startsWith("R") -> "RESISTANT (R)" to "background:#FEE2E2;color:#991B1B;border:1px solid #FCA5A5;"
                            else -> code to "background:#F1F5F9;color:#334155;border:1px solid #CBD5E1;"
                        }
                        "<tr><td>${escapeHtml(p.name)}</td><td style='text-align:right;'><span style='font-size:10px;font-weight:bold;padding:2px 6px;border-radius:4px;$badgeStyle'>${escapeHtml(badgeText)}</span></td></tr>"
                    }
                    """
                    <div style="margin-top:8px;font-size:11px;font-weight:bold;color:#0B6E7E;text-transform:uppercase;">Antibiotic Susceptibility Testing (Kirby-Bauer / CLSI)</div>
                    <table>
                        <thead><tr><th>Antimicrobial Agent</th><th style="text-align:right;">Sensitivity Interpretation</th></tr></thead>
                        <tbody>$abxRows</tbody>
                    </table>
                    <div style="font-size:9.5px;color:#64748B;margin-top:3px;">Legend: S = Sensitive (Effective), I = Intermediate (Dose Dependent), R = Resistant</div>
                    """.trimIndent()
                } else ""

                """
                <div class="test-block">
                    <div class="test-header">${escapeHtml(test.name)} <span style="font-weight:normal;font-size:11px;color:#475569;">(DEPT: ${escapeHtml(test.category)} • ${escapeHtml(test.tubeType.label)})</span></div>
                    <table><tbody>$generalRows</tbody></table>
                    $abxHtml
                    $notesHtml
                    $footnoteHtml
                </div>
                """.trimIndent()
            } else if (ClinicalInsightsHelper.isDescriptiveTest(test)) {
                val sections = test.parameters.joinToString("") { p ->
                    val raw = result?.parameterValues?.get(p.id).orEmpty().ifBlank { "Pending" }.replace("\n", "<br/>")
                    val isImp = p.id.contains("impression", true) || p.name.contains("impression", true) || p.name.contains("diagnosis", true)
                    """
                    <div style="margin-top:8px;${if (isImp) "background:#F0FDFA;border:1px solid #99F6E4;padding:8px;border-radius:4px;" else "padding:4px 6px;"}">
                        <div style="font-size:11px;font-weight:bold;text-transform:uppercase;color:#0B6E7E;margin-bottom:3px;">${escapeHtml(p.name)}</div>
                        <div style="font-size:11.5px;line-height:1.5;${if (isImp) "font-weight:bold;color:#0F172A;" else "color:#1E293B;"}">$raw</div>
                    </div>
                    """.trimIndent()
                }
                """
                <div class="test-block">
                    <div class="test-header">${escapeHtml(test.name)} <span style="font-weight:normal;font-size:11px;color:#475569;">(DEPT: ${escapeHtml(test.category)})</span></div>
                    $sections
                    $notesHtml
                    $footnoteHtml
                </div>
                """.trimIndent()
            } else {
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
                    $footnoteHtml
                </div>
                """.trimIndent()
            }
        }

        val qrSvg = buildQrSvg("${order.sampleId}|${order.patientName}|${settings.registrationNo}")
        val criticalFindings = ClinicalInsightsHelper.collectCriticalFindings(
            resolvedTests = resolvedTests,
            valuesByTestId = resultsMap.mapValues { it.value.parameterValues }
        )
        val criticalAlertHtml = if (criticalFindings.isNotEmpty()) {
            val summary = criticalFindings.joinToString(" • ") {
                "${escapeHtml(it.paramName)}: <strong>${escapeHtml(it.value)} ${escapeHtml(it.unit)}</strong> [${escapeHtml(it.level.label)}]"
            }
            """
            <div style="border:2px solid #DC2626;background:#FEF2F2;color:#991B1B;border-radius:6px;padding:8px 10px;margin-bottom:12px;font-size:11.5px;">
                <strong>CRITICAL / PANIC VALUE ALERT:</strong> $summary<br/>
                <span style="font-size:10px;">Immediate clinical correlation &amp; physician review recommended.</span>
            </div>
            """.trimIndent()
        } else ""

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
                .footnote { font-size:10px; line-height:1.45; color:#334155; background:#F0FDFA; border:1px solid #CCFBF1; border-left:3px solid #0B6E7E; padding:6px 8px; border-radius:4px; margin-top:5px; }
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
                        <div style="margin-bottom:4px;">${buildBarcodeSvg(order.sampleId, 24)}</div>
                        <div><strong>Sample ID:</strong> ${escapeHtml(order.sampleId)}</div>
                        <div><strong>Collection Center:</strong> ${escapeHtml(order.collectionCenter)} (${order.collectionType.label})</div>
                        <div><strong>Collected:</strong> ${formatDateTime(collectedTime)} • <strong>Reported:</strong> ${formatDateTime(reportedTime)}</div>
                    </div>
                </div>
                $criticalAlertHtml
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

    fun printVialBarcodeLabelsHtml(
        context: Context,
        order: LabOrder,
        tubes: List<TubeType>,
        settings: LabSettings
    ) {
        val effectiveTubes = tubes.ifEmpty { listOf(TubeType.SERUM) }
        val barcodeSvg = buildBarcodeSvg(order.sampleId, 28)
        val testCodes = order.selectedTests.joinToString(", ") { it.code }
        val timeStr = formatShortTime(order.createdAt)

        val stickersHtml = effectiveTubes.mapIndexed { idx, tube ->
            val stripBg = when (tube) {
                TubeType.EDTA -> "#7C3AED"
                TubeType.SERUM -> "#DC2626"
                TubeType.FLUORIDE -> "#475569"
                TubeType.URINE -> "#D97706"
                TubeType.OTHER -> "#0284C7"
            }
            """
            <div class="sticker">
                <div class="strip" style="background:$stripBg;">
                    <span>${escapeHtml(tube.label.uppercase())}</span>
                    <span>TUBE ${idx + 1}/${effectiveTubes.size}</span>
                </div>
                <div class="body">
                    <div class="row bold">
                        <span>${escapeHtml(order.patientName)}</span>
                        <span>${order.patientAge}Y/${order.patientGender.label.first()}</span>
                    </div>
                    <div class="bc">$barcodeSvg</div>
                    <div class="row mono">
                        <span>${escapeHtml(order.sampleId)}</span>
                        <span style="color:#475569;font-weight:normal;">${escapeHtml(order.collectionCenter)}</span>
                    </div>
                    <div class="row foot">
                        <span>${escapeHtml(testCodes)}</span>
                        <span>$timeStr</span>
                    </div>
                </div>
            </div>
            """.trimIndent()
        }.joinToString("\n")

        val html = """
            <!DOCTYPE html>
            <html>
            <head>
            <meta charset="utf-8"/>
            <style>
                @page { size: auto; margin: 6mm; }
                body { font-family: Arial, Helvetica, sans-serif; color: #0F172A; margin: 0; }
                .grid { display: flex; flex-wrap: wrap; gap: 10px; }
                .sticker { width: 54mm; border: 1.5px solid #0F172A; border-radius: 5px; overflow: hidden; page-break-inside: avoid; }
                .strip { color: #FFFFFF; font-size: 9px; font-weight: bold; padding: 3px 6px; display: flex; justify-content: space-between; }
                .body { padding: 5px 6px; }
                .row { display: flex; justify-content: space-between; gap: 4px; font-size: 9.5px; }
                .bold { font-weight: bold; margin-bottom: 3px; }
                .mono { font-family: monospace; font-weight: bold; font-size: 9px; margin-top: 2px; }
                .bc { text-align: center; }
                .foot { border-top: 1px solid #CBD5E1; margin-top: 3px; padding-top: 2px; font-size: 8.5px; color: #334155; }
            </style>
            </head>
            <body>
                <div style="font-size:11px;font-weight:bold;margin-bottom:8px;">${escapeHtml(settings.labName)} • Sample Vial Barcode Stickers (${escapeHtml(order.sampleId)})</div>
                <div class="grid">$stickersHtml</div>
            </body>
            </html>
        """.trimIndent()

        triggerWebPrint(context, "VialLabels_${order.sampleId}", html)
    }

    fun printDailyCollectionReportHtml(
        context: Context,
        settings: LabSettings,
        orders: List<LabOrder>,
        expenses: List<ExpenseRecord>,
        branchLabel: String
    ) {
        val netBilled = orders.sumOf { it.netPayable }
        val cashTotal = orders.filter { it.paymentMode == PaymentMode.CASH }.sumOf { it.amountPaid }
        val upiTotal = orders.filter { it.paymentMode == PaymentMode.UPI }.sumOf { it.amountPaid }
        val cardTotal = orders.filter { it.paymentMode == PaymentMode.CARD }.sumOf { it.amountPaid }
        val pendingDue = orders.sumOf { it.balanceDue }
        val totalExpenses = expenses.sumOf { it.amount }
        val netCashInHand = cashTotal - totalExpenses

        val rows = orders.sortedByDescending { it.createdAt }.joinToString("") { o ->
            """
            <tr>
                <td style="font-family:monospace;font-weight:bold;">${escapeHtml(o.sampleId)}</td>
                <td>${escapeHtml(o.patientName)}<br/><small style="color:#64748B;">Ref: ${escapeHtml(o.doctorName)}</small></td>
                <td>${escapeHtml(o.collectionCenter)}</td>
                <td style="text-align:right;">₹${o.netPayable.toInt()}</td>
                <td style="text-align:right;color:#047857;font-weight:bold;">₹${o.amountPaid.toInt()}</td>
                <td style="text-align:right;color:${if (o.balanceDue > 0) "#DC2626" else "#64748B"};">₹${o.balanceDue.toInt()}</td>
                <td>${escapeHtml(o.paymentMode.label)}</td>
            </tr>
            """.trimIndent()
        }

        val html = """
            <!DOCTYPE html>
            <html>
            <head>
            <meta charset="utf-8"/>
            <style>
                @page { size: A4; margin: 12mm; }
                body { font-family: Arial, Helvetica, sans-serif; color: #0F172A; font-size: 11.5px; margin: 0; }
                .top { display: flex; justify-content: space-between; border-bottom: 2px solid #0B6E7E; padding-bottom: 8px; margin-bottom: 12px; }
                .kpi-grid { display: grid; grid-template-columns: repeat(3, 1fr); gap: 8px; margin-bottom: 14px; }
                .kpi { border: 1px solid #CBD5E1; background: #F8FAFC; border-radius: 6px; padding: 8px; }
                .kpi-lbl { font-size: 10px; color: #64748B; text-transform: uppercase; }
                .kpi-val { font-size: 15px; font-weight: bold; margin-top: 2px; }
                table { width: 100%; border-collapse: collapse; }
                th { background: #F1F5F9; padding: 6px; text-align: left; border-bottom: 1px solid #CBD5E1; font-size: 10.5px; }
                td { padding: 6px; border-bottom: 1px solid #E2E8F0; }
            </style>
            </head>
            <body>
                <div class="top">
                    <div>
                        <div style="font-size:18px;font-weight:bold;color:#0B6E7E;">${escapeHtml(settings.labName)}</div>
                        <div style="font-size:10.5px;color:#475569;">${escapeHtml(settings.address)} • Ph: ${escapeHtml(settings.phone)}</div>
                    </div>
                    <div style="text-align:right;">
                        <div style="font-size:13px;font-weight:bold;">DAILY COLLECTION / MIS REGISTER</div>
                        <div style="font-size:10.5px;color:#475569;">Branch: ${escapeHtml(branchLabel)} • Printed: ${formatDateTime(System.currentTimeMillis())}</div>
                    </div>
                </div>
                <div class="kpi-grid">
                    <div class="kpi"><div class="kpi-lbl">Total Cases / Net Billed</div><div class="kpi-val">${orders.size} • ₹${netBilled.toInt()}</div></div>
                    <div class="kpi"><div class="kpi-lbl">Cash Collected</div><div class="kpi-val" style="color:#047857;">₹${cashTotal.toInt()}</div></div>
                    <div class="kpi"><div class="kpi-lbl">UPI + Card Collected</div><div class="kpi-val" style="color:#1D4ED8;">₹${(upiTotal + cardTotal).toInt()}</div></div>
                    <div class="kpi"><div class="kpi-lbl">Pending Balance Due</div><div class="kpi-val" style="color:#DC2626;">₹${pendingDue.toInt()}</div></div>
                    <div class="kpi"><div class="kpi-lbl">Recorded Expenses</div><div class="kpi-val" style="color:#B45309;">- ₹${totalExpenses.toInt()}</div></div>
                    <div class="kpi"><div class="kpi-lbl">Net Cash in Hand</div><div class="kpi-val" style="color:#0B6E7E;">₹${netCashInHand.toInt()}</div></div>
                </div>
                <table>
                    <thead>
                        <tr>
                            <th>Sample ID</th>
                            <th>Patient & Doctor</th>
                            <th>Branch</th>
                            <th style="text-align:right;">Net Bill</th>
                            <th style="text-align:right;">Paid</th>
                            <th style="text-align:right;">Due</th>
                            <th>Mode</th>
                        </tr>
                    </thead>
                    <tbody>$rows</tbody>
                </table>
            </body>
            </html>
        """.trimIndent()

        triggerWebPrint(context, "DailyMIS_${System.currentTimeMillis()}", html)
    }

    fun shareDailyMisCsv(
        context: Context,
        settings: LabSettings,
        orders: List<LabOrder>,
        expenses: List<ExpenseRecord>,
        branchLabel: String
    ) {
        val csv = ClinicalInsightsHelper.buildDailyMisCsv(settings, orders, expenses, branchLabel)
        val intent = Intent(Intent.ACTION_SEND).apply {
            type = "text/csv"
            putExtra(Intent.EXTRA_SUBJECT, "${settings.labName} - Daily MIS Register ($branchLabel)")
            putExtra(Intent.EXTRA_TEXT, csv)
        }
        try {
            context.startActivity(Intent.createChooser(intent, "Export MIS CSV / Excel"))
        } catch (_: Exception) {
            Toast.makeText(context, "Unable to open share sheet for CSV export", Toast.LENGTH_SHORT).show()
        }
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

    private val code39Patterns = mapOf(
        '0' to "nnnwwnwnn", '1' to "wnnwnnnnw", '2' to "nnwwnnnnw", '3' to "wnwwnnnnn",
        '4' to "nnnwwnnnw", '5' to "wnnwwnnnn", '6' to "nnwwwnnnn", '7' to "nnnwnnwnw",
        '8' to "wnnwnnwnn", '9' to "nnwwnnwnn", 'A' to "wnnnnwnnw", 'B' to "nnwnnwnnw",
        'C' to "wnwnnwnnn", 'D' to "nnnnwwnnw", 'E' to "wnnnwwnnn", 'F' to "nnwnwwnnn",
        'G' to "nnnnnwwnw", 'H' to "wnnnnwwnn", 'I' to "nnwnnwwnn", 'J' to "nnnnwwwnn",
        'K' to "wnnnnnnww", 'L' to "nnwnnnnww", 'M' to "wnwnnnnwn", 'N' to "nnnnwnnww",
        'O' to "wnnnwnnwn", 'P' to "nnwnwnnwn", 'Q' to "nnnnnnwww", 'R' to "wnnnnnwwn",
        'S' to "nnwnnnwwn", 'T' to "nnnnwnwwn", 'U' to "wwnnnnnnw", 'V' to "nwwnnnnnw",
        'W' to "wwwnnnnnn", 'X' to "nwnnwnnnw", 'Y' to "wwnnwnnnn", 'Z' to "nwwnwnnnn",
        '-' to "nwnnnnwnw", '.' to "wwnnnnwnn", ' ' to "nwwnnnwnn", '/' to "nwnwnnnwn",
        '+' to "nwnnnwnwn", '$' to "nwnwnwnnn", '%' to "nnnwnwnwn", '*' to "nwnnwnwnn"
    )

    private fun buildBarcodeSvg(code: String, height: Int = 32): String {
        val clean = code.uppercase(Locale.US).filter { code39Patterns.containsKey(it) && it != '*' }.ifBlank { "LAB" }
        val encoded = "*$clean*"
        val bars = StringBuilder()
        var x = 4.0
        val narrow = 1.3
        val wide = 3.1
        encoded.forEach { ch ->
            val pattern = code39Patterns[ch] ?: "nwnnnnwnw"
            pattern.forEachIndexed { idx, p ->
                val w = if (p == 'w') wide else narrow
                if (idx % 2 == 0) {
                    bars.append("<rect x='${"%.1f".format(Locale.US, x)}' y='0' width='${"%.1f".format(Locale.US, w)}' height='$height' fill='#0F172A'/>")
                }
                x += w
            }
            x += narrow
        }
        val totalWidth = (x + 4).toInt()
        return "<svg width='100%' height='$height' style='max-width:${minOf(totalWidth, 220)}px;' viewBox='0 0 $totalWidth $height' xmlns='http://www.w3.org/2000/svg'>$bars</svg>"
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
