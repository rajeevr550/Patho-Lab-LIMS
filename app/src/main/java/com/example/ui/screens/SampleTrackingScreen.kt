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
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.model.*
import com.example.ui.components.SampleStatusChip
import com.example.ui.components.TubeTypeBadge
import com.example.ui.theme.JetBrainsMonoFamily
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
    currentRole: StaffRole = StaffRole.ADMIN,
    modifier: Modifier = Modifier
) {
    var selectedTab by remember { mutableStateOf<SampleStatus?>(null) }
    var searchQuery by remember { mutableStateOf("") }

    val filteredOrders = remember(orders, selectedTab, searchQuery) {
        val q = searchQuery.trim().lowercase()
        orders.filter { order ->
            val matchesTab = selectedTab == null || order.status == selectedTab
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
                    selected = selectedTab == null,
                    onClick = { selectedTab = null },
                    label = { Text("All (${orders.size})") }
                )
                SampleStatus.entries.forEach { status ->
                    val count = orders.count { it.status == status }
                    FilterChip(
                        selected = selectedTab == status,
                        onClick = { selectedTab = status },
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
                        text = "No samples in this stage",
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
                        onPrintVialLabels = { onPrintVialLabels(order) }
                    )
                }
            }
        }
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
    onPrintVialLabels: () -> Unit
) {
    var showTimeline by remember { mutableStateOf(false) }
    val nextStatus = order.status.nextStatus()

    Surface(
        shape = RoundedCornerShape(16.dp),
        color = MaterialTheme.colorScheme.surface,
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
        tonalElevation = 1.dp,
        modifier = Modifier.fillMaxWidth()
    ) {
        Column(
            modifier = Modifier.padding(14.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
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
                                TatSeverity.BREACHED -> com.example.ui.theme.FlagHighBg
                                TatSeverity.WARNING -> com.example.ui.theme.WarningAmberBg
                                else -> com.example.ui.theme.TealPrimaryContainer
                            }
                        ) {
                            Text(
                                text = "TAT ${tat.label}",
                                style = MaterialTheme.typography.labelSmall,
                                fontWeight = FontWeight.Bold,
                                color = when (tat.severity) {
                                    TatSeverity.BREACHED -> com.example.ui.theme.FlagHighRed
                                    TatSeverity.WARNING -> com.example.ui.theme.WarningAmber
                                    else -> com.example.ui.theme.TealOnPrimaryContainer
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
                    }
                }
            }
        }
    }
}
