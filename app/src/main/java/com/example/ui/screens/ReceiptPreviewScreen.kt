package com.example.ui.screens

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.Print
import androidx.compose.material.icons.filled.QrCode2
import androidx.compose.material.icons.filled.Share
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import com.example.model.DiscountType
import com.example.model.LabOrder
import com.example.model.LabSettings
import com.example.model.TubeType
import com.example.ui.components.SampleBarcodeView
import com.example.ui.components.TubeTypeBadge
import com.example.ui.components.formatRupee
import com.example.ui.theme.*
import com.example.util.PrintAndShareHelper

@OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class)
@Composable
fun ReceiptPreviewScreen(
    order: LabOrder,
    settings: LabSettings,
    tubes: List<TubeType> = emptyList(),
    onBack: () -> Unit,
    onOpenResultEntry: () -> Unit
) {
    BackHandler { onBack() }

    val context = LocalContext.current
    var thermalMode by remember { mutableStateOf(true) }

    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text("Billing Receipt • ${order.sampleId}") },
                navigationIcon = {
                    IconButton(onClick = onBack, modifier = Modifier.testTag("receipt_back_button")) {
                        Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Back")
                    }
                }
            )
        },
        bottomBar = {
            Surface(
                tonalElevation = 3.dp,
                shadowElevation = 6.dp
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .navigationBarsPadding()
                        .padding(14.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Button(
                            onClick = {
                                PrintAndShareHelper.printReceiptHtml(context, order, settings, thermalMode)
                            },
                            modifier = Modifier.weight(1f).testTag("receipt_print_button")
                        ) {
                            Icon(Icons.Default.Print, contentDescription = null, modifier = Modifier.size(18.dp))
                            Spacer(Modifier.width(6.dp))
                            Text(if (thermalMode) "Print Thermal" else "Print A4 Bill")
                        }
                        FilledTonalButton(
                            onClick = { PrintAndShareHelper.openWhatsAppReceipt(context, order, settings) },
                            colors = ButtonDefaults.filledTonalButtonColors(
                                containerColor = EmeraldContainer,
                                contentColor = EmeraldOnTertiaryContainer
                            ),
                            modifier = Modifier.weight(1f).testTag("receipt_whatsapp_button")
                        ) {
                            Icon(Icons.Default.Share, contentDescription = null, modifier = Modifier.size(18.dp))
                            Spacer(Modifier.width(6.dp))
                            Text("WhatsApp Receipt")
                        }
                    }
                    OutlinedButton(
                        onClick = {
                            PrintAndShareHelper.printVialBarcodeLabelsHtml(context, order, tubes, settings)
                        },
                        modifier = Modifier.fillMaxWidth().testTag("receipt_vial_labels_button")
                    ) {
                        Icon(Icons.Default.QrCode2, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(Modifier.width(6.dp))
                        Text("Print Vial Barcode Labels (${tubes.size.coerceAtLeast(1)} Tube${if (tubes.size > 1) "s" else ""})")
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
            // Thermal vs A4 Toggle
            Row(
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                FilterChip(
                    selected = thermalMode,
                    onClick = { thermalMode = true },
                    label = { Text("80mm Thermal View") }
                )
                FilterChip(
                    selected = !thermalMode,
                    onClick = { thermalMode = false },
                    label = { Text("A4 Receipt View") }
                )
            }

            // Visual Receipt Card
            Surface(
                shape = RoundedCornerShape(16.dp),
                color = MaterialTheme.colorScheme.surface,
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline),
                modifier = Modifier.widthIn(max = if (thermalMode) 380.dp else 600.dp).fillMaxWidth()
            ) {
                Column(
                    modifier = Modifier.padding(18.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Text(
                        text = settings.labName,
                        style = MaterialTheme.typography.titleLarge,
                        color = MaterialTheme.colorScheme.primary,
                        textAlign = TextAlign.Center,
                        modifier = Modifier.fillMaxWidth()
                    )
                    Text(
                        text = "${settings.address}\nPh: ${settings.phone} • Reg: ${settings.registrationNo}",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        textAlign = TextAlign.Center,
                        modifier = Modifier.fillMaxWidth()
                    )

                    HorizontalDivider()

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text("Patient: ${order.patientName}", fontWeight = FontWeight.Bold, style = MaterialTheme.typography.bodyMedium)
                            Text("Age/Sex: ${order.patientAge}Y / ${order.patientGender.label}", style = MaterialTheme.typography.bodySmall)
                            Text("Mobile: ${order.patientMobile}", style = MaterialTheme.typography.bodySmall)
                        }
                        Column(horizontalAlignment = Alignment.End) {
                            Text(order.sampleId, fontFamily = JetBrainsMonoFamily, fontWeight = FontWeight.Bold, style = MaterialTheme.typography.bodyMedium)
                            Text(PrintAndShareHelper.formatDateTime(order.createdAt), style = MaterialTheme.typography.bodySmall)
                            Text("Ref: ${order.doctorName}", style = MaterialTheme.typography.bodySmall)
                        }
                    }

                    SampleBarcodeView(
                        sampleId = order.sampleId,
                        modifier = Modifier.align(Alignment.CenterHorizontally)
                    )

                    if (tubes.isNotEmpty()) {
                        FlowRow(
                            horizontalArrangement = Arrangement.spacedBy(6.dp, Alignment.CenterHorizontally),
                            verticalArrangement = Arrangement.spacedBy(6.dp),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            tubes.forEach { tube ->
                                TubeTypeBadge(tubeType = tube)
                            }
                        }
                    }

                    HorizontalDivider()

                    order.selectedTests.forEach { item ->
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text(item.name, style = MaterialTheme.typography.bodyMedium, fontWeight = FontWeight.Medium)
                                Text(item.code, style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                            }
                            Text(
                                formatRupee(item.price),
                                style = MaterialTheme.typography.bodyMedium.copy(fontFamily = JetBrainsMonoFamily)
                            )
                        }
                    }

                    HorizontalDivider()

                    ReceiptAmountRow("Subtotal", formatRupee(order.subtotal))
                    if (order.discountValue > 0) {
                        val discLabel = if (order.discountType == DiscountType.PERCENT) {
                            "Discount (${order.discountValue.toInt()}%)"
                        } else {
                            "Discount"
                        }
                        ReceiptAmountRow(discLabel, "- ${formatRupee(order.subtotal - order.netPayable)}")
                    }
                    ReceiptAmountRow("Net Payable", formatRupee(order.netPayable), bold = true)
                    ReceiptAmountRow("Paid (${order.paymentMode.label})", formatRupee(order.amountPaid))
                    ReceiptAmountRow(
                        label = "Balance Due",
                        value = formatRupee(order.balanceDue),
                        bold = true,
                        highlightColor = if (order.balanceDue > 0) FlagHighRed else FlagNormalGreen
                    )

                    Spacer(Modifier.height(4.dp))
                    Surface(
                        color = if (order.balanceDue <= 0) FlagNormalBg else FlagHighBg,
                        shape = RoundedCornerShape(8.dp),
                        modifier = Modifier.align(Alignment.CenterHorizontally)
                    ) {
                        Text(
                            text = if (order.balanceDue <= 0) "PAYMENT STATUS: PAID" else "PAYMENT STATUS: PARTIAL / DUE",
                            color = if (order.balanceDue <= 0) FlagNormalGreen else FlagHighRed,
                            style = MaterialTheme.typography.labelMedium,
                            fontWeight = FontWeight.Bold,
                            modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp)
                        )
                    }
                }
            }

            OutlinedButton(onClick = onOpenResultEntry) {
                Text("Proceed to Enter Test Results")
            }
        }
    }
}

@Composable
private fun ReceiptAmountRow(
    label: String,
    value: String,
    bold: Boolean = false,
    highlightColor: androidx.compose.ui.graphics.Color? = null
) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween
    ) {
        Text(
            text = label,
            style = MaterialTheme.typography.bodyMedium,
            fontWeight = if (bold) FontWeight.Bold else FontWeight.Normal
        )
        Text(
            text = value,
            style = MaterialTheme.typography.bodyMedium.copy(
                fontFamily = JetBrainsMonoFamily,
                fontWeight = if (bold) FontWeight.Bold else FontWeight.Medium
            ),
            color = highlightColor ?: MaterialTheme.colorScheme.onSurface
        )
    }
}
