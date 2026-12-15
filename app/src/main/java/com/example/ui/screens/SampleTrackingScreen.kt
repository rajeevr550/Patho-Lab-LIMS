package com.example.ui.screens

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.model.*
import com.example.ui.components.SampleStatusChip
import com.example.ui.components.TubeTypeBadge
import com.example.ui.theme.*
import com.example.util.PrintAndShareHelper

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun SampleTrackingScreen(
    orders: List<LabOrder>,
    resolveTubes: (LabOrder) -> List<TubeType>,
    onUpdateStatus: (String, SampleStatus) -> Unit,
    onOpenResultEntry: (LabOrder) -> Unit,
    onOpenReport: (LabOrder) -> Unit,
    onPrintVialLabels: (LabOrder) -> Unit = {},
    settings: LabSettings = LabSettings(),
    onRejectSample: (String, String) -> Unit = { _, _ -> },
    onMarkRecollected: (String) -> Unit = {},
    currentRole: StaffRole = StaffRole.ADMIN,
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    var selectedTab by remember { mutableStateOf<SampleStatus?>(null) }
    var showRejectedOnly by remember { mutableStateOf(false) }
    var searchQuery by remember { mutableStateOf("") }
    var rejectTargetOrder by remember { mutableStateOf<LabOrder?>(null) }

    val pendingRecollectionCount = remember(orders) {
        orders.count { ClinicalInsightsHelper.getSampleRejectionState(it).isPendingRecollection }
    }

    val filteredOrders = remember(orders, selectedTab, showRejectedOnly, searchQuery) {
        val q = searchQuery.trim().lowercase()
        orders.filter { order ->
            val matchesTab = if (showRejectedOnly) {
                ClinicalInsightsHelper.getSampleRejectionState(order).isPendingRecollection
            } else {
                selectedTab == null || order.status == selectedTab
            }
            val matchesSearch = q.isEmpty() ||
                order.sampleId.lowercase().contains(q) ||
                order.patientName.lowercase().contains(q) ||
                order.patientMobile.contains(q)
            matchesTab && matchesSearch
        }
    }

    Column(modifier = modifier.fillMaxSize()) {
        Column(
            modifier = Modifier.padding(horizontal = 16.dp, vertical = 12.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Text(
                text = "Sample Tracking & Phlebotomy Queue",
                style = MaterialTheme.typography.headlineMedium
            )
            OutlinedTextField(
                value = searchQuery,
                onValueChange = { searchQuery = it },
                placeholder = { Text("Filter by Sample ID, Name, or Mobile...") },
                leadingIcon = { Icon(Icons.Default.Search, contentDescription = null) },
                singleLine = true,
                shape = RoundedCornerShape(12.dp),
                modifier = Modifier.fillMaxWidth()
            )
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                FilterChip(
                    selected = !showRejectedOnly && selectedTab == null,
                    onClick = {
                        showRejectedOnly = false
                        selectedTab = null
                    },
                    label = { Text("All (${orders.size})") }
                )
                FilterChip(
                    selected = showRejectedOnly,
                    onClick = {
                        showRejectedOnly = true
                        selectedTab = null
                    },
                    colors = FilterChipDefaults.filterChipColors(
                        selectedContainerColor = FlagHighBg,
                        selectedLabelColor = FlagHighRed
                    ),
                    label = { Text("Rejected ($pendingRecollectionCount)", fontWeight = if (pendingRecollectionCount > 0) FontWeight.Bold else FontWeight.Normal) },
                    modifier = Modifier.testTag("queue_tab_rejected")
                )
                SampleStatus.entries.forEach { status ->
                    val count = orders.count { it.status == status }
                    FilterChip(
                        selected = !showRejectedOnly && selectedTab == status,
                        onClick = {
                            showRejectedOnly = false
                            selectedTab = status
                        },
                        label = { Text("${status.label} ($count)") },
                        modifier = Modifier.testTag("queue_tab_${status.name.lowercase()}")
                    )
                }
            }
        }

        if (filteredOrders.isEmpty()) {
            Box(
                modifier = Modifier.fillMaxSize().padding(24.dp),
                contentAlignment = Alignment.Center
            ) {
                Column(
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Icon(
                        Icons.Default.Biotech,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.primary,
                        modifier = Modifier.size(44.dp)
                    )
                    Text(
                        text = if (showRejectedOnly) "No rejected samples pending recollection" else "No samples in this stage",
                        style = MaterialTheme.typography.titleMedium
                    )
                    Text(
                        text = "Switch tabs or register a new patient order.",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }
        } else {
            LazyColumn(
                contentPadding = PaddingValues(16.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                items(filteredOrders, key = { it.id }) { order ->
                    SampleQueueCard(
                        order = order,
                        tubes = resolveTubes(order),
                        currentRole = currentRole,
                        onAdvanceStatus = { next -> onUpdateStatus(order.id, next) },
                        onEnterResults = { onOpenResultEntry(order) },
                        onOpenReport = { onOpenReport(order) },
                        onPrintVialLabels = { onPrintVialLabels(order) },
                        onOpenRejectDialog = { rejectTargetOrder = order },
                        onMarkRecollected = { onMarkRecollected(order.id) },
                        onWhatsAppRecollect = { reason ->
                            PrintAndShareHelper.openWhatsAppRecollectionAlert(
                                context = context,
                                order = order,
                                reason = reason,
                                settings = settings
                            )
                        }
                    )
                }
            }
        }
    }

    rejectTargetOrder?.let { target ->
        RejectSampleDialog(
            order = target,
            onDismiss = { rejectTargetOrder = null },
            onConfirm = { reason ->
                onRejectSample(target.id, reason)
                rejectTargetOrder = null
            }
        )
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun SampleQueueCard(
    order: LabOrder,
    tubes: List<TubeType>,
    currentRole: StaffRole,
    onAdvanceStatus: (SampleStatus) -> Unit,
    onEnterResults: () -> Unit,
    onOpenReport: () -> Unit,
    onPrintVialLabels: () -> Unit,
    onOpenRejectDialog: () -> Unit,
    onMarkRecollected: () -> Unit,
    onWhatsAppRecollect: (String) -> Unit
) {
    var showTimeline by remember { mutableStateOf(false) }
    val nextStatus = order.status.nextStatus()
    val rejectionState = remember(order) { ClinicalInsightsHelper.getSampleRejectionState(order) }

    Surface(
        shape = RoundedCornerShape(16.dp),
        color = MaterialTheme.colorScheme.surface,
        border = BorderStroke(
            width = if (rejectionState.isPendingRecollection) 1.5.dp else 1.dp,
            color = if (rejectionState.isPendingRecollection) FlagHighRed else MaterialTheme.colorScheme.outlineVariant
        ),
        tonalElevation = 1.dp,
        modifier = Modifier.fillMaxWidth()
    ) {
        Column(
            modifier = Modifier.padding(14.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            if (rejectionState.isPendingRecollection) {
                Surface(
                    shape = RoundedCornerShape(12.dp),
                    color = FlagHighBg,
                    border = BorderStroke(1.dp, FlagHighRed),
                    modifier = Modifier.fillMaxWidth().testTag("sample_rejected_banner_${order.sampleId}")
                ) {
                    Column(
                        modifier = Modifier.padding(10.dp),
                        verticalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            Icon(Icons.Default.ReportProblem, contentDescription = null, tint = FlagHighRed, modifier = Modifier.size(18.dp))
                            Text(
                                text = "SAMPLE REJECTED — RECOLLECTION PENDING",
                                style = MaterialTheme.typography.labelMedium,
                                color = FlagHighRed,
                                fontWeight = FontWeight.Bold
                            )
                        }
                        Text(
                            text = "Reason: ${rejectionState.latestReason ?: "Quality Issue"}" +
                                (rejectionState.latestRejectedAt?.let { " • ${PrintAndShareHelper.formatDateTime(it)}" } ?: ""),
                            style = MaterialTheme.typography.bodySmall,
                            color = FlagHighRed,
                            fontWeight = FontWeight.SemiBold
                        )
                        FlowRow(
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                            verticalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            FilledTonalButton(
                                onClick = { onWhatsAppRecollect(rejectionState.latestReason ?: "Sample Quality Issue") },
                                colors = ButtonDefaults.filledTonalButtonColors(
                                    containerColor = EmeraldContainer,
                                    contentColor = EmeraldOnTertiaryContainer
                                ),
                                contentPadding = PaddingValues(horizontal = 10.dp, vertical = 4.dp),
                                modifier = Modifier.testTag("whatsapp_recollect_${order.sampleId}")
                            ) {
                                Icon(Icons.Default.Share, contentDescription = null, modifier = Modifier.size(15.dp))
                                Spacer(Modifier.width(4.dp))
                                Text("WhatsApp Recollect", style = MaterialTheme.typography.labelMedium)
                            }
                            if (currentRole.canAdvanceTo(SampleStatus.SAMPLE_COLLECTED)) {
                                Button(
                                    onClick = onMarkRecollected,
                                    colors = ButtonDefaults.buttonColors(containerColor = TealPrimary),
                                    contentPadding = PaddingValues(horizontal = 10.dp, vertical = 4.dp),
                                    modifier = Modifier.testTag("mark_recollected_${order.sampleId}")
                                ) {
                                    Icon(Icons.Default.CheckCircle, contentDescription = null, modifier = Modifier.size(15.dp))
                                    Spacer(Modifier.width(4.dp))
                                    Text("Mark Recollected", style = MaterialTheme.typography.labelMedium)
                                }
                            }
                        }
                    }
                }
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.Top
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Text(
                            text = order.sampleId,
                            style = MaterialTheme.typography.titleSmall.copy(
                                fontFamily = JetBrainsMonoFamily,
                                fontWeight = FontWeight.Bold
                            ),
                            color = MaterialTheme.colorScheme.primary
                        )
                        val tat = remember(order) { ClinicalInsightsHelper.computeTat(order) }
                        Surface(
                            shape = RoundedCornerShape(6.dp),
                            color = MaterialTheme.colorScheme.surfaceVariant
                        ) {
                            Text(
                                text = order.collectionType.label,
                                style = MaterialTheme.typography.labelSmall,
                                modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp)
                            )
                        }
                        Surface(
                            shape = RoundedCornerShape(6.dp),
                            color = when (tat.severity) {
                                TatSeverity.BREACHED -> FlagHighBg
                                TatSeverity.WARNING -> WarningAmberBg
                                else -> TealPrimaryContainer
                            }
                        ) {
                            Text(
                                text = "TAT ${tat.label}",
                                style = MaterialTheme.typography.labelSmall,
                                fontWeight = FontWeight.Bold,
                                color = when (tat.severity) {
                                    TatSeverity.BREACHED -> FlagHighRed
                                    TatSeverity.WARNING -> WarningAmber
                                    else -> TealOnPrimaryContainer
                                },
                                modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp)
                            )
                        }
                    }
                    Spacer(Modifier.height(2.dp))
                    Text(
                        text = "${order.patientName} (${order.patientAge}Y / ${order.patientGender.label})",
                        style = MaterialTheme.typography.titleMedium
                    )
                    Text(
                        text = "Center: ${order.collectionCenter} • Tests: ${order.selectedTests.joinToString(", ") { it.code }}",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
                SampleStatusChip(status = order.status)
            }

            // Tube Requirements
            FlowRow(
                horizontalArrangement = Arrangement.spacedBy(6.dp),
                verticalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                tubes.forEach { tube ->
                    TubeTypeBadge(tubeType = tube)
                }
            }

            // Action Buttons + Timeline toggle
            FlowRow(
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp),
                modifier = Modifier.fillMaxWidth()
            ) {
                if (nextStatus != null && currentRole.canAdvanceTo(nextStatus)) {
                    Button(
                        onClick = { onAdvanceStatus(nextStatus) },
                        contentPadding = PaddingValues(horizontal = 12.dp, vertical = 6.dp),
                        modifier = Modifier.testTag("advance_status_${order.sampleId}")
                    ) {
                        Icon(Icons.Default.FastForward, contentDescription = null, modifier = Modifier.size(16.dp))
                        Spacer(Modifier.width(5.dp))
                        Text("Move to ${nextStatus.label}", style = MaterialTheme.typography.labelMedium)
                    }
                }
                if (currentRole.canEnterResults) {
                    OutlinedButton(
                        onClick = onEnterResults,
                        contentPadding = PaddingValues(horizontal = 12.dp, vertical = 6.dp)
                    ) {
                        Text("Results", style = MaterialTheme.typography.labelMedium)
                    }
                }
                OutlinedButton(
                    onClick = onPrintVialLabels,
                    contentPadding = PaddingValues(horizontal = 12.dp, vertical = 6.dp)
                ) {
                    Icon(Icons.Default.QrCode2, contentDescription = null, modifier = Modifier.size(16.dp))
                    Spacer(Modifier.width(4.dp))
                    Text("Vial Barcode", style = MaterialTheme.typography.labelMedium)
                }
                if (order.status != SampleStatus.DELIVERED && currentRole.canAdvanceTo(SampleStatus.SAMPLE_COLLECTED)) {
                    OutlinedButton(
                        onClick = onOpenRejectDialog,
                        colors = ButtonDefaults.outlinedButtonColors(contentColor = FlagHighRed),
                        border = BorderStroke(1.dp, FlagHighRed.copy(alpha = 0.6f)),
                        contentPadding = PaddingValues(horizontal = 10.dp, vertical = 6.dp),
                        modifier = Modifier.testTag("reject_sample_${order.sampleId}")
                    ) {
                        Icon(Icons.Default.Cancel, contentDescription = null, modifier = Modifier.size(15.dp))
                        Spacer(Modifier.width(4.dp))
                        Text("Reject", style = MaterialTheme.typography.labelMedium)
                    }
                }
                if (order.status == SampleStatus.REPORT_READY || order.status == SampleStatus.DELIVERED) {
                    OutlinedButton(
                        onClick = onOpenReport,
                        contentPadding = PaddingValues(horizontal = 12.dp, vertical = 6.dp)
                    ) {
                        Text("Report", style = MaterialTheme.typography.labelMedium)
                    }
                }
                TextButton(
                    onClick = { showTimeline = !showTimeline },
                    contentPadding = PaddingValues(horizontal = 8.dp, vertical = 6.dp)
                ) {
                    Icon(
                        if (showTimeline) Icons.Default.ExpandLess else Icons.Default.Schedule,
                        contentDescription = "Timestamp log",
                        modifier = Modifier.size(16.dp)
                    )
                    Spacer(Modifier.width(4.dp))
                    Text("Log", style = MaterialTheme.typography.labelMedium)
                }
            }

            AnimatedVisibility(visible = showTimeline) {
                Surface(
                    shape = RoundedCornerShape(10.dp),
                    color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.45f),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(
                        modifier = Modifier.padding(10.dp),
                        verticalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        Text("Status Timestamp Audit Trail", style = MaterialTheme.typography.labelMedium, fontWeight = FontWeight.Bold)
                        SampleStatus.entries.forEach { st ->
                            val ts = order.statusTimestamps[st.name]
                            Row(
                                modifier = Modifier.fillMaxWidth().clickable(
                                    enabled = ts == null && currentRole.canAdvanceTo(st)
                                ) {
                                    onAdvanceStatus(st)
                                },
                                horizontalArrangement = Arrangement.SpaceBetween
                            ) {
                                Text(
                                    text = st.label,
                                    style = MaterialTheme.typography.bodySmall,
                                    fontWeight = if (ts != null) FontWeight.SemiBold else FontWeight.Normal,
                                    color = if (ts != null) MaterialTheme.colorScheme.onSurface else MaterialTheme.colorScheme.onSurfaceVariant
                                )
                                Text(
                                    text = if (ts != null) PrintAndShareHelper.formatDateTime(ts) else "Pending",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                        }

                        if (rejectionState.history.isNotEmpty() || rejectionState.lastRecollectedAt != null) {
                            HorizontalDivider(modifier = Modifier.padding(vertical = 4.dp))
                            Text(
                                "Sample Rejection & Recollection Log",
                                style = MaterialTheme.typography.labelMedium,
                                fontWeight = FontWeight.Bold,
                                color = FlagHighRed
                            )
                            rejectionState.history.forEach { rec ->
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween
                                ) {
                                    Text(
                                        text = "Rejected: ${rec.reason}",
                                        style = MaterialTheme.typography.bodySmall,
                                        color = FlagHighRed,
                                        fontWeight = FontWeight.SemiBold,
                                        modifier = Modifier.weight(1f)
                                    )
                                    Text(
                                        text = PrintAndShareHelper.formatDateTime(rec.rejectedAt),
                                        style = MaterialTheme.typography.labelSmall,
                                        color = FlagHighRed
                                    )
                                }
                            }
                            rejectionState.lastRecollectedAt?.let { ts ->
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween
                                ) {
                                    Text(
                                        text = "Fresh Sample Recollected",
                                        style = MaterialTheme.typography.bodySmall,
                                        color = FlagNormalGreen,
                                        fontWeight = FontWeight.SemiBold
                                    )
                                    Text(
                                        text = PrintAndShareHelper.formatDateTime(ts),
                                        style = MaterialTheme.typography.labelSmall,
                                        color = FlagNormalGreen
                                    )
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun RejectSampleDialog(
    order: LabOrder,
    onDismiss: () -> Unit,
    onConfirm: (String) -> Unit
) {
    var selectedReason by remember { mutableStateOf(ClinicalInsightsHelper.SAMPLE_REJECTION_REASONS.first()) }
    var customReason by remember { mutableStateOf("") }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = {
            Text(
                text = "Reject Sample • ${order.sampleId}",
                color = FlagHighRed,
                fontWeight = FontWeight.Bold
            )
        },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Text(
                    text = "Select rejection reason for ${order.patientName}. A recollection alert will be logged for Phlebotomy & WhatsApp.",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                FlowRow(
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                    verticalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    ClinicalInsightsHelper.SAMPLE_REJECTION_REASONS.forEach { reason ->
                        FilterChip(
                            selected = customReason.isBlank() && selectedReason == reason,
                            onClick = {
                                selectedReason = reason
                                customReason = ""
                            },
                            colors = FilterChipDefaults.filterChipColors(
                                selectedContainerColor = FlagHighBg,
                                selectedLabelColor = FlagHighRed
                            ),
                            label = { Text(reason, style = MaterialTheme.typography.labelSmall) }
                        )
                    }
                }
                OutlinedTextField(
                    value = customReason,
                    onValueChange = { customReason = it },
                    label = { Text("Or enter custom reason (optional)") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
            }
        },
        confirmButton = {
            Button(
                onClick = {
                    val finalReason = customReason.trim().ifBlank { selectedReason }
                    onConfirm(finalReason)
                },
                colors = ButtonDefaults.buttonColors(containerColor = FlagHighRed, contentColor = Color.White),
                modifier = Modifier.testTag("confirm_reject_sample_button")
            ) {
                Text("Confirm Reject")
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text("Cancel") }
        }
    )
}
