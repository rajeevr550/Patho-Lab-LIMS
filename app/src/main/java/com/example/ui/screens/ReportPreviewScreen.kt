package com.example.ui.screens

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.Print
import androidx.compose.material.icons.filled.Share
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import com.example.model.*
import com.example.ui.components.VerificationQrCodeView
import com.example.ui.theme.*
import com.example.util.PrintAndShareHelper

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ReportPreviewScreen(
    order: LabOrder,
    settings: LabSettings,
    resolvedTests: List<TestDefinition>,
    existingResults: List<TestResultRecord>,
    onBack: () -> Unit,
    onEditResults: () -> Unit,
    canEditResults: Boolean = true
) {
    BackHandler { onBack() }

    val context = LocalContext.current
    var includeLetterhead by remember { mutableStateOf(true) }
    var includeFootnotes by remember { mutableStateOf(ClinicalTemplatesStore.getIncludeFootnotesDefault(context)) }

    val resultsMap = remember(existingResults, order.id) {
        existingResults.filter { it.orderId == order.id }.associateBy { it.testId }
    }
    val collectedTime = order.statusTimestamps[SampleStatus.SAMPLE_COLLECTED.name] ?: order.createdAt
    val reportedTime = order.statusTimestamps[SampleStatus.REPORT_READY.name] ?: order.updatedAt

    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text("A4 Lab Report • ${order.sampleId}") },
                navigationIcon = {
                    IconButton(onClick = onBack, modifier = Modifier.testTag("report_back_button")) {
                        Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Back")
                    }
                },
                actions = {
                    if (canEditResults) {
                        IconButton(onClick = onEditResults) {
                            Icon(Icons.Default.Edit, contentDescription = "Edit test results")
                        }
                    }
                }
            )
        },
        bottomBar = {
            Surface(tonalElevation = 4.dp, shadowElevation = 8.dp) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .navigationBarsPadding()
                        .padding(14.dp),
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Button(
                        onClick = {
                            PrintAndShareHelper.printA4ReportHtml(
                                context = context,
                                order = order,
                                settings = settings,
                                resolvedTests = resolvedTests,
                                resultsMap = resultsMap,
                                includeLetterhead = includeLetterhead,
                                includeClinicalFootnotes = includeFootnotes
                            )
                        },
                        modifier = Modifier.weight(1f).testTag("report_print_a4_button")
                    ) {
                        Icon(Icons.Default.Print, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(Modifier.width(6.dp))
                        Text("Print / A4 PDF")
                    }
                    FilledTonalButton(
                        onClick = {
                            PrintAndShareHelper.openWhatsAppReport(
                                context = context,
                                order = order,
                                settings = settings,
                                resolvedTests = resolvedTests,
                                resultsMap = resultsMap
                            )
                        },
                        colors = ButtonDefaults.filledTonalButtonColors(
                            containerColor = EmeraldContainer,
                            contentColor = EmeraldOnTertiaryContainer
                        ),
                        modifier = Modifier.weight(1f).testTag("report_whatsapp_button")
                    ) {
                        Icon(Icons.Default.Share, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(Modifier.width(6.dp))
                        Text("Share WhatsApp")
                    }
                }
            }
        }
    ) { padding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(padding)
                .verticalScroll(rememberScrollState())
                .padding(16.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            // Report Print Options Card (Letterhead + Clinical Interpretation Footnotes)
            Surface(
                shape = RoundedCornerShape(14.dp),
                color = MaterialTheme.colorScheme.surface,
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                modifier = Modifier.widthIn(max = 700.dp).fillMaxWidth()
            ) {
                Column(modifier = Modifier.padding(horizontal = 14.dp, vertical = 10.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = "Include Letterhead Header/Footer",
                                style = MaterialTheme.typography.titleSmall,
                                fontWeight = FontWeight.SemiBold
                            )
                            Text(
                                text = if (includeLetterhead) "ON — For WhatsApp / plain A4 paper printing"
                                else "OFF — Leaves top/bottom margin for pre-printed lab stationery",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                        Switch(
                            checked = includeLetterhead,
                            onCheckedChange = { includeLetterhead = it },
                            modifier = Modifier.testTag("report_letterhead_switch")
                        )
                    }
                    HorizontalDivider(modifier = Modifier.padding(vertical = 8.dp))
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = "Include Clinical Interpretation Footnotes",
                                style = MaterialTheme.typography.titleSmall,
                                fontWeight = FontWeight.SemiBold
                            )
                            Text(
                                text = "Prints ADA / NCEP / WHO / CLSI reference interpretation beneath tests",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                        Switch(
                            checked = includeFootnotes,
                            onCheckedChange = {
                                includeFootnotes = it
                                ClinicalTemplatesStore.setIncludeFootnotesDefault(context, it)
                            },
                            modifier = Modifier.testTag("report_footnotes_switch")
                        )
                    }
                }
            }

            // A4 Sheet Preview
            Surface(
                shape = RoundedCornerShape(12.dp),
                color = Color.White,
                border = BorderStroke(1.dp, SlateOutline),
                shadowElevation = 2.dp,
                modifier = Modifier.widthIn(max = 700.dp).fillMaxWidth()
            ) {
                Column(
                    modifier = Modifier.padding(18.dp),
                    verticalArrangement = Arrangement.spacedBy(14.dp)
                ) {
                    if (includeLetterhead) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = settings.labName,
                                    style = MaterialTheme.typography.titleLarge,
                                    color = TealPrimary,
                                    fontWeight = FontWeight.Bold
                                )
                                Text(
                                    text = settings.address,
                                    style = MaterialTheme.typography.bodySmall,
                                    color = Color(0xFF475569)
                                )
                                Text(
                                    text = "Ph: ${settings.phone} | Reg: ${settings.registrationNo}",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = Color(0xFF475569)
                                )
                            }
                            Surface(
                                color = TealPrimary,
                                shape = RoundedCornerShape(6.dp)
                            ) {
                                Text(
                                    text = "LAB REPORT",
                                    color = Color.White,
                                    style = MaterialTheme.typography.labelMedium,
                                    fontWeight = FontWeight.Bold,
                                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp)
                                )
                            }
                        }
                        HorizontalDivider(thickness = 2.dp, color = TealPrimary)
                    } else {
                        Box(
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(54.dp)
                                .background(Color(0xFFF8FAFC), RoundedCornerShape(8.dp)),
                            contentAlignment = Alignment.Center
                        ) {
                            Text(
                                text = "[ Pre-Printed Letterhead Top Margin Space ]",
                                style = MaterialTheme.typography.labelSmall,
                                color = Color(0xFF94A3B8)
                            )
                        }
                    }

                    // Demographics Box
                    Surface(
                        shape = RoundedCornerShape(8.dp),
                        color = Color(0xFFF8FAFC),
                        border = BorderStroke(1.dp, Color(0xFFCBD5E1)),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Column(
                            modifier = Modifier.padding(12.dp),
                            verticalArrangement = Arrangement.spacedBy(4.dp)
                        ) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween
                            ) {
                                Text(
                                    "Patient: ${order.patientName}",
                                    style = MaterialTheme.typography.titleSmall,
                                    color = Color(0xFF0F172A),
                                    fontWeight = FontWeight.Bold
                                )
                                Text(
                                    order.sampleId,
                                    style = MaterialTheme.typography.titleSmall.copy(fontFamily = JetBrainsMonoFamily),
                                    color = TealPrimary,
                                    fontWeight = FontWeight.Bold
                                )
                            }
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween
                            ) {
                                Text(
                                    "Age/Gender: ${order.patientAge}Y / ${order.patientGender.label}",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = Color(0xFF334155)
                                )
                                Text(
                                    "Ref. By: ${order.doctorName}",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = Color(0xFF334155)
                                )
                            }
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween
                            ) {
                                Text(
                                    "Collected: ${PrintAndShareHelper.formatDateTime(collectedTime)}",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = Color(0xFF475569)
                                )
                                Text(
                                    "Reported: ${PrintAndShareHelper.formatDateTime(reportedTime)}",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = Color(0xFF475569)
                                )
                            }
                        }
                    }

                    val criticalFindings = remember(resolvedTests, resultsMap) {
                        ClinicalInsightsHelper.collectCriticalFindings(
                            resolvedTests = resolvedTests,
                            valuesByTestId = resultsMap.mapValues { it.value.parameterValues }
                        )
                    }
                    if (criticalFindings.isNotEmpty()) {
                        Surface(
                            shape = RoundedCornerShape(8.dp),
                            color = FlagHighBg,
                            border = BorderStroke(1.5.dp, FlagHighRed),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Column(
                                modifier = Modifier.padding(10.dp),
                                verticalArrangement = Arrangement.spacedBy(2.dp)
                            ) {
                                Text(
                                    text = "CRITICAL / PANIC VALUE ALERT",
                                    style = MaterialTheme.typography.labelMedium,
                                    color = FlagHighRed,
                                    fontWeight = FontWeight.Bold
                                )
                                Text(
                                    text = criticalFindings.joinToString(" • ") {
                                        "${it.paramName}: ${it.value} ${it.unit} [${it.level.label}]"
                                    },
                                    style = MaterialTheme.typography.bodySmall,
                                    color = FlagHighRed,
                                    fontWeight = FontWeight.SemiBold
                                )
                            }
                        }
                    }

                    // Test Result Tables (Standard, Microbiology Antibiogram, or Descriptive Narrative)
                    resolvedTests.forEach { test ->
                        val res = resultsMap[test.id]
                        val isCulture = ClinicalInsightsHelper.isCultureTest(test)
                        val isDescriptive = ClinicalInsightsHelper.isDescriptiveTest(test)

                        Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                            Box(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .background(Color(0xFFE6EDF2), RoundedCornerShape(4.dp))
                                    .padding(horizontal = 10.dp, vertical = 6.dp)
                            ) {
                                Text(
                                    text = "${test.name} (${test.category})",
                                    style = MaterialTheme.typography.titleSmall,
                                    color = Color(0xFF0F172A),
                                    fontWeight = FontWeight.Bold
                                )
                            }

                            if (isDescriptive) {
                                test.parameters.forEach { param ->
                                    val rawVal = res?.parameterValues?.get(param.id).orEmpty().trim()
                                    val isImpression = param.id.contains("impression", ignoreCase = true) ||
                                        param.name.contains("impression", ignoreCase = true)
                                    Surface(
                                        shape = RoundedCornerShape(6.dp),
                                        color = if (isImpression) Color(0xFFF0FDFA) else Color.White,
                                        border = BorderStroke(
                                            1.dp,
                                            if (isImpression) TealPrimary else Color(0xFFE2E8F0)
                                        ),
                                        modifier = Modifier.fillMaxWidth()
                                    ) {
                                        Column(
                                            modifier = Modifier.padding(10.dp),
                                            verticalArrangement = Arrangement.spacedBy(3.dp)
                                        ) {
                                            Text(
                                                text = param.name.uppercase(),
                                                style = MaterialTheme.typography.labelSmall,
                                                color = if (isImpression) TealPrimary else Color(0xFF475569),
                                                fontWeight = FontWeight.Bold
                                            )
                                            Text(
                                                text = rawVal.ifBlank { "Pending" },
                                                style = MaterialTheme.typography.bodySmall,
                                                color = Color(0xFF0F172A),
                                                fontWeight = if (isImpression) FontWeight.Bold else FontWeight.Normal
                                            )
                                        }
                                    }
                                }
                            } else if (isCulture) {
                                val generalParams = test.parameters.filterNot { ClinicalInsightsHelper.isAntibioticParam(it) }
                                val abxParams = test.parameters.filter { ClinicalInsightsHelper.isAntibioticParam(it) }

                                generalParams.forEach { param ->
                                    val rawVal = res?.parameterValues?.get(param.id).orEmpty().trim()
                                    Row(
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .padding(horizontal = 8.dp, vertical = 5.dp),
                                        verticalAlignment = Alignment.Top
                                    ) {
                                        Text(
                                            text = param.name,
                                            style = MaterialTheme.typography.bodySmall,
                                            color = Color(0xFF475569),
                                            fontWeight = FontWeight.SemiBold,
                                            modifier = Modifier.weight(1.1f)
                                        )
                                        Text(
                                            text = rawVal.ifBlank { "Pending" },
                                            style = MaterialTheme.typography.bodySmall,
                                            color = Color(0xFF0F172A),
                                            fontWeight = if (param.id.endsWith("organism") || param.id.endsWith("growth")) FontWeight.Bold else FontWeight.Normal,
                                            modifier = Modifier.weight(1.9f)
                                        )
                                    }
                                    HorizontalDivider(color = Color(0xFFE2E8F0))
                                }

                                val testedAbx = abxParams.mapNotNull { param ->
                                    val v = res?.parameterValues?.get(param.id).orEmpty().trim().uppercase()
                                    if (v.isEmpty() || v == "N/T" || v == "NT") null else param to v
                                }
                                if (testedAbx.isNotEmpty()) {
                                    Box(
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .padding(top = 6.dp)
                                            .background(Color(0xFFF1F5F9), RoundedCornerShape(4.dp))
                                            .padding(horizontal = 8.dp, vertical = 5.dp)
                                    ) {
                                        Row(modifier = Modifier.fillMaxWidth()) {
                                            Text(
                                                "ANTIBIOTIC SENSITIVITY / ANTIBIOGRAM (CLSI)",
                                                style = MaterialTheme.typography.labelSmall,
                                                color = Color(0xFF0F172A),
                                                fontWeight = FontWeight.Bold,
                                                modifier = Modifier.weight(1.5f)
                                            )
                                            Text(
                                                "INTERPRETATION",
                                                style = MaterialTheme.typography.labelSmall,
                                                color = Color(0xFF334155),
                                                fontWeight = FontWeight.Bold,
                                                modifier = Modifier.weight(1f),
                                                textAlign = TextAlign.End
                                            )
                                        }
                                    }
                                    testedAbx.forEach { (param, code) ->
                                        val (label, bg, fg) = when {
                                            code == "S" || code.startsWith("SENS") -> Triple("SENSITIVE (S)", FlagNormalBg, FlagNormalGreen)
                                            code == "I" || code.startsWith("INTER") -> Triple("INTERMEDIATE (I)", WarningAmberBg, WarningAmber)
                                            else -> Triple("RESISTANT (R)", FlagHighBg, FlagHighRed)
                                        }
                                        Row(
                                            modifier = Modifier
                                                .fillMaxWidth()
                                                .padding(horizontal = 8.dp, vertical = 4.dp),
                                            horizontalArrangement = Arrangement.SpaceBetween,
                                            verticalAlignment = Alignment.CenterVertically
                                        ) {
                                            Text(
                                                text = param.name,
                                                style = MaterialTheme.typography.bodySmall,
                                                color = Color(0xFF0F172A),
                                                modifier = Modifier.weight(1.4f)
                                            )
                                            Surface(color = bg, shape = RoundedCornerShape(4.dp)) {
                                                Text(
                                                    text = label,
                                                    style = MaterialTheme.typography.labelSmall,
                                                    color = fg,
                                                    fontWeight = FontWeight.Bold,
                                                    modifier = Modifier.padding(horizontal = 7.dp, vertical = 2.dp)
                                                )
                                            }
                                        }
                                        HorizontalDivider(color = Color(0xFFE2E8F0))
                                    }
                                }
                            } else {
                                // Standard Table Header
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .background(Color(0xFFF1F5F9))
                                        .padding(horizontal = 8.dp, vertical = 5.dp)
                                ) {
                                    Text("Parameter", style = MaterialTheme.typography.labelSmall, color = Color(0xFF334155), modifier = Modifier.weight(1.6f))
                                    Text("Result", style = MaterialTheme.typography.labelSmall, color = Color(0xFF334155), modifier = Modifier.weight(1f))
                                    Text("Unit", style = MaterialTheme.typography.labelSmall, color = Color(0xFF334155), modifier = Modifier.weight(0.75f))
                                    Text("Ref. Interval", style = MaterialTheme.typography.labelSmall, color = Color(0xFF334155), modifier = Modifier.weight(1.1f))
                                }

                                test.parameters.forEach { param ->
                                    val rawVal = res?.parameterValues?.get(param.id).orEmpty()
                                    val flag = param.evaluateFlag(rawVal, order.patientAge, order.patientGender)
                                    val valColor = when (flag) {
                                        AbnormalFlag.HIGH, AbnormalFlag.ABNORMAL_TEXT -> FlagHighRed
                                        AbnormalFlag.LOW -> FlagLowBlue
                                        AbnormalFlag.NORMAL -> Color(0xFF0F172A)
                                    }
                                    val display = if (rawVal.isBlank()) "Pending" else {
                                        if (flag != AbnormalFlag.NORMAL) "$rawVal [${flag.code}]" else rawVal
                                    }
                                    Row(
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .padding(horizontal = 8.dp, vertical = 5.dp),
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        Text(
                                            text = param.name,
                                            style = MaterialTheme.typography.bodySmall,
                                            color = Color(0xFF0F172A),
                                            modifier = Modifier.weight(1.6f)
                                        )
                                        Text(
                                            text = display,
                                            style = MaterialTheme.typography.bodySmall.copy(
                                                fontFamily = JetBrainsMonoFamily,
                                                fontWeight = if (flag != AbnormalFlag.NORMAL) FontWeight.Bold else FontWeight.Medium
                                            ),
                                            color = valColor,
                                            modifier = Modifier.weight(1f)
                                        )
                                        Text(
                                            text = param.unit,
                                            style = MaterialTheme.typography.bodySmall,
                                            color = Color(0xFF475569),
                                            modifier = Modifier.weight(0.75f)
                                        )
                                        Text(
                                            text = param.formatReferenceInterval(order.patientAge, order.patientGender),
                                            style = MaterialTheme.typography.bodySmall,
                                            color = Color(0xFF475569),
                                            modifier = Modifier.weight(1.1f)
                                        )
                                    }
                                    HorizontalDivider(color = Color(0xFFE2E8F0))
                                }
                            }

                            if (!res?.notes.isNullOrBlank()) {
                                Text(
                                    text = "Note: ${res!!.notes}",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = Color(0xFF334155),
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .background(Color(0xFFF8FAFC))
                                        .padding(8.dp)
                                )
                            }
                            if (includeFootnotes) {
                                val footnoteText = remember(test.code, test.name, test.category) {
                                    ClinicalTemplatesStore.getFootnoteForTest(context, test)
                                }
                                if (footnoteText.isNotBlank()) {
                                    Surface(
                                        shape = RoundedCornerShape(6.dp),
                                        color = Color(0xFFF0FDFA),
                                        border = BorderStroke(1.dp, Color(0xFF99F6E4)),
                                        modifier = Modifier.fillMaxWidth().padding(top = 2.dp)
                                    ) {
                                        Column(modifier = Modifier.padding(8.dp)) {
                                            Text(
                                                text = "CLINICAL INTERPRETATION & REFERENCE GUIDE",
                                                style = MaterialTheme.typography.labelSmall,
                                                color = TealPrimary,
                                                fontWeight = FontWeight.Bold
                                            )
                                            Text(
                                                text = footnoteText,
                                                style = MaterialTheme.typography.labelSmall,
                                                color = Color(0xFF334155)
                                            )
                                        }
                                    }
                                }
                            }
                        }
                    }

                    // Signatures + Verification QR Code
                    HorizontalDivider(color = Color(0xFFCBD5E1))
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.Bottom
                    ) {
                        Column(horizontalAlignment = Alignment.CenterHorizontally) {
                            VerificationQrCodeView(
                                payload = "${order.sampleId}|${order.patientName}|${settings.registrationNo}",
                                sizeDp = 64.dp
                            )
                            Spacer(Modifier.height(3.dp))
                            Text("Verify Report", style = MaterialTheme.typography.labelSmall, color = Color(0xFF64748B))
                        }

                        Column(
                            horizontalAlignment = Alignment.CenterHorizontally,
                            modifier = Modifier.weight(1f).padding(horizontal = 8.dp)
                        ) {
                            Spacer(Modifier.height(22.dp))
                            HorizontalDivider(color = Color(0xFF334155))
                            Spacer(Modifier.height(3.dp))
                            Text(
                                settings.technicianName,
                                style = MaterialTheme.typography.labelMedium,
                                color = Color(0xFF0F172A),
                                textAlign = TextAlign.Center
                            )
                            Text("Lab Technician", style = MaterialTheme.typography.labelSmall, color = Color(0xFF64748B))
                        }

                        Column(
                            horizontalAlignment = Alignment.CenterHorizontally,
                            modifier = Modifier.weight(1f).padding(horizontal = 8.dp)
                        ) {
                            Spacer(Modifier.height(22.dp))
                            HorizontalDivider(color = Color(0xFF334155))
                            Spacer(Modifier.height(3.dp))
                            Text(
                                settings.pathologistName,
                                style = MaterialTheme.typography.labelMedium,
                                color = Color(0xFF0F172A),
                                fontWeight = FontWeight.Bold,
                                textAlign = TextAlign.Center
                            )
                            Text(
                                settings.pathologistDegree,
                                style = MaterialTheme.typography.labelSmall,
                                color = Color(0xFF64748B),
                                textAlign = TextAlign.Center
                            )
                        }
                    }

                    if (includeLetterhead) {
                        HorizontalDivider(color = Color(0xFFE2E8F0))
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Text(
                                settings.labName,
                                style = MaterialTheme.typography.labelSmall,
                                color = Color(0xFF64748B)
                            )
                            Text(
                                "End of Report • ${order.sampleId}",
                                style = MaterialTheme.typography.labelSmall,
                                color = Color(0xFF64748B)
                            )
                        }
                    }
                }
            }
        }
    }
}
