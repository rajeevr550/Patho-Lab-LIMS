package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ReceiptLong
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.model.*
import com.example.ui.components.*
import com.example.ui.theme.*
import com.example.ui.viewmodel.DashboardKpis
import com.example.util.PrintAndShareHelper

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun DashboardScreen(
    settings: LabSettings,
    kpis: DashboardKpis,
    orders: List<LabOrder>,
    onNewRegistration: () -> Unit,
    onCollectSample: (String, SampleStatus) -> Unit,
    onOpenResultEntry: (LabOrder) -> Unit,
    onOpenReceipt: (LabOrder) -> Unit,
    onOpenReport: (LabOrder) -> Unit,
    onCollectDue: (String, Double, PaymentMode) -> Unit,
    onLoadDemoData: () -> Unit,
    expenses: List<ExpenseRecord> = emptyList(),
    allTests: List<TestDefinition> = emptyList(),
    allResults: List<TestResultRecord> = emptyList(),
    onPrintVialLabels: (LabOrder) -> Unit = {},
    onOpenHistory: (LabOrder) -> Unit = {},
    currentRole: StaffRole = StaffRole.ADMIN,
    availableBranches: List<String> = emptyList(),
    selectedBranch: String? = null,
    onSelectBranch: (String?) -> Unit = {},
    onSwitchLab: () -> Unit = {},
    totalLabCount: Int = 1,
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    var searchQuery by remember { mutableStateOf("") }
    var selectedStatusFilter by remember { mutableStateOf("ALL") }
    var dueCollectionOrder by remember { mutableStateOf<LabOrder?>(null) }

    val filteredOrders = remember(orders, searchQuery, selectedStatusFilter) {
        val q = searchQuery.trim().lowercase()
        orders.filter { order ->
            val statusOk = when (selectedStatusFilter) {
                "ALL" -> true
                "REGISTERED" -> order.status == SampleStatus.REGISTERED
                "COLLECTED" -> order.status == SampleStatus.SAMPLE_COLLECTED
                "IN_PROCESS" -> order.status == SampleStatus.IN_PROCESS
                "READY" -> order.status == SampleStatus.REPORT_READY || order.status == SampleStatus.DELIVERED
                "DUE" -> order.balanceDue > 0.0
                else -> true
            }
            val qOk = q.isEmpty() ||
                order.patientName.lowercase().contains(q) ||
                order.patientMobile.contains(q) ||
                order.sampleId.lowercase().contains(q)
            statusOk && qOk
        }
    }

    LazyColumn(
        modifier = modifier.fillMaxSize(),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        // Hero Lab Card
        item {
            Card(
                shape = RoundedCornerShape(20.dp),
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.primaryContainer),
                modifier = Modifier.fillMaxWidth()
            ) {
                Box(modifier = Modifier.fillMaxWidth().heightIn(min = 148.dp)) {
                    Image(
                        painter = painterResource(id = R.drawable.img_lab_banner_1797190290364),
                        contentDescription = "Laboratory diagnostic illustration",
                        contentScale = ContentScale.Crop,
                        modifier = Modifier.matchParentSize()
                    )
                    Box(
                        modifier = Modifier
                            .matchParentSize()
                            .background(
                                Brush.horizontalGradient(
                                    colors = listOf(
                                        Color(0xE6073B47),
                                        Color(0xBB0A5366),
                                        Color(0x550A5366)
                                    )
                                )
                            )
                    )
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(18.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Surface(
                                color = Color.White.copy(alpha = 0.18f),
                                shape = RoundedCornerShape(999.dp),
                                modifier = Modifier.clickable { onSwitchLab() }
                            ) {
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(4.dp),
                                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp)
                                ) {
                                    Icon(Icons.Default.Apartment, contentDescription = null, tint = Color.White, modifier = Modifier.size(14.dp))
                                    Text(
                                        text = if (totalLabCount > 1) "$totalLabCount Labs • ${selectedBranch ?: "All Branches"}" else (selectedBranch ?: settings.defaultCollectionCenter),
                                        color = Color.White,
                                        style = MaterialTheme.typography.labelMedium
                                    )
                                    Icon(Icons.Default.SwapHoriz, contentDescription = "Switch Lab", tint = Color.White, modifier = Modifier.size(14.dp))
                                }
                            }
                            Text(
                                text = settings.registrationNo,
                                color = Color.White.copy(alpha = 0.85f),
                                style = MaterialTheme.typography.labelSmall,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                        Text(
                            text = settings.labName,
                            style = MaterialTheme.typography.headlineSmall,
                            color = Color.White,
                            fontWeight = FontWeight.Bold
                        )
                        Text(
                            text = "${settings.address} • ${settings.phone}",
                            style = MaterialTheme.typography.bodySmall,
                            color = Color.White.copy(alpha = 0.88f),
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                        Spacer(Modifier.height(4.dp))
                        FlowRow(
                            horizontalArrangement = Arrangement.spacedBy(10.dp),
                            verticalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            if (currentRole.canRegisterAndBill) {
                                Button(
                                    onClick = onNewRegistration,
                                    colors = ButtonDefaults.buttonColors(
                                        containerColor = Color.White,
                                        contentColor = TealPrimary
                                    ),
                                    modifier = Modifier.testTag("dashboard_new_patient_button")
                                ) {
                                    Icon(Icons.Default.PersonAdd, contentDescription = null, modifier = Modifier.size(18.dp))
                                    Spacer(Modifier.width(6.dp))
                                    Text("New Patient", fontWeight = FontWeight.Bold)
                                }
                            }
                            OutlinedButton(
                                onClick = {
                                    PrintAndShareHelper.printDailyCollectionReportHtml(
                                        context = context,
                                        settings = settings,
                                        orders = orders,
                                        expenses = expenses,
                                        branchLabel = selectedBranch ?: "All Branches"
                                    )
                                },
                                border = BorderStroke(1.dp, Color.White.copy(alpha = 0.7f)),
                                colors = ButtonDefaults.outlinedButtonColors(contentColor = Color.White),
                                modifier = Modifier.testTag("dashboard_print_mis_button")
                            ) {
                                Icon(Icons.Default.Summarize, contentDescription = null, modifier = Modifier.size(18.dp))
                                Spacer(Modifier.width(6.dp))
                                Text("Daily MIS")
                            }
                            OutlinedButton(
                                onClick = {
                                    PrintAndShareHelper.shareDailyMisCsv(
                                        context = context,
                                        settings = settings,
                                        orders = orders,
                                        expenses = expenses,
                                        branchLabel = selectedBranch ?: "All Branches"
                                    )
                                },
                                border = BorderStroke(1.dp, Color.White.copy(alpha = 0.7f)),
                                colors = ButtonDefaults.outlinedButtonColors(contentColor = Color.White),
                                modifier = Modifier.testTag("dashboard_export_csv_button")
                            ) {
                                Icon(Icons.Default.TableView, contentDescription = null, modifier = Modifier.size(18.dp))
                                Spacer(Modifier.width(6.dp))
                                Text("Export CSV")
                            }
                            if (orders.isEmpty() && currentRole.canManageStaffAndSettings) {
                                OutlinedButton(
                                    onClick = onLoadDemoData,
                                    border = BorderStroke(1.dp, Color.White.copy(alpha = 0.7f)),
                                    colors = ButtonDefaults.outlinedButtonColors(contentColor = Color.White),
                                    modifier = Modifier.testTag("dashboard_load_demo_button")
                                ) {
                                    Icon(Icons.Default.AutoAwesome, contentDescription = null, modifier = Modifier.size(18.dp))
                                    Spacer(Modifier.width(6.dp))
                                    Text("Load Demo Data")
                                }
                            }
                        }
                    }
                }
            }
        }

        // Multi-Branch Filter Bar
        if (availableBranches.size > 1 || selectedBranch != null) {
            item {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    FilterChip(
                        selected = selectedBranch == null,
                        onClick = { onSelectBranch(null) },
                        leadingIcon = { Icon(Icons.Default.AccountTree, contentDescription = null, modifier = Modifier.size(16.dp)) },
                        label = { Text("All Branches") },
                        modifier = Modifier.testTag("branch_filter_all")
                    )
                    availableBranches.forEach { branch ->
                        FilterChip(
                            selected = selectedBranch.equals(branch, ignoreCase = true),
                            onClick = { onSelectBranch(branch) },
                            label = { Text(branch) },
                            modifier = Modifier.testTag("branch_filter_${branch.lowercase().replace(" ", "_")}")
                        )
                    }
                }
            }
        }

        // KPI Metric Grid
        item {
            FlowRow(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp),
                maxItemsInEachRow = 3
            ) {
                KpiMetricCard(
                    title = "Today's Patients",
                    value = kpis.todayPatientsCount.toString(),
                    subtitle = "${orders.size} total orders",
                    icon = Icons.Default.People,
                    accentColor = TealPrimary,
                    modifier = Modifier.weight(1f).widthIn(min = 150.dp)
                )
                KpiMetricCard(
                    title = "Total Revenue",
                    value = formatRupee(kpis.totalRevenue),
                    subtitle = "Collected fees",
                    icon = Icons.Default.AccountBalanceWallet,
                    accentColor = EmeraldTertiary,
                    modifier = Modifier.weight(1f).widthIn(min = 150.dp)
                )
                KpiMetricCard(
                    title = "Pending Dues",
                    value = formatRupee(kpis.pendingDues),
                    subtitle = "${orders.count { it.balanceDue > 0 }} unpaid bills",
                    icon = Icons.Default.PendingActions,
                    accentColor = if (kpis.pendingDues > 0) FlagHighRed else FlagNormalGreen,
                    modifier = Modifier.weight(1f).widthIn(min = 150.dp)
                )
                KpiMetricCard(
                    title = "Samples Active",
                    value = kpis.samplesCollectedCount.toString(),
                    subtitle = "Collected / In-Process",
                    icon = Icons.Default.Biotech,
                    accentColor = ClinicalBlueSecondary,
                    modifier = Modifier.weight(1f).widthIn(min = 150.dp)
                )
                KpiMetricCard(
                    title = "Reports Ready",
                    value = kpis.reportsReadyCount.toString(),
                    subtitle = "Ready or Delivered",
                    icon = Icons.Default.AssignmentTurnedIn,
                    accentColor = FlagNormalGreen,
                    modifier = Modifier.weight(1f).widthIn(min = 150.dp)
                )
            }
        }

        // Quick Search Bar
        item {
            OutlinedTextField(
                value = searchQuery,
                onValueChange = { searchQuery = it },
                placeholder = { Text("Search patient by Name, Mobile, or Sample ID...") },
                leadingIcon = { Icon(Icons.Default.Search, contentDescription = "Search orders") },
                trailingIcon = {
                    if (searchQuery.isNotEmpty()) {
                        IconButton(onClick = { searchQuery = "" }) {
                            Icon(Icons.Default.Close, contentDescription = "Clear search")
                        }
                    }
                },
                singleLine = true,
                shape = RoundedCornerShape(14.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("dashboard_search_input")
            )
        }

        // Quick Status Filter Pills
        item {
            val statusChips = remember(orders) {
                listOf(
                    "ALL" to "All (${orders.size})",
                    "REGISTERED" to "Registered (${orders.count { it.status == SampleStatus.REGISTERED }})",
                    "COLLECTED" to "Collected (${orders.count { it.status == SampleStatus.SAMPLE_COLLECTED }})",
                    "IN_PROCESS" to "In-Process (${orders.count { it.status == SampleStatus.IN_PROCESS }})",
                    "READY" to "Ready (${orders.count { it.status == SampleStatus.REPORT_READY || it.status == SampleStatus.DELIVERED }})",
                    "DUE" to "Pending Due (${orders.count { it.balanceDue > 0.0 }})"
                )
            }
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                statusChips.forEach { (key, label) ->
                    FilterChip(
                        selected = selectedStatusFilter == key,
                        onClick = { selectedStatusFilter = key },
                        label = { Text(label) },
                        modifier = Modifier.testTag("dashboard_status_chip_${key.lowercase()}")
                    )
                }
            }
        }

        // Recent Orders Header
        item {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = "Recent Orders (${filteredOrders.size})",
                    style = MaterialTheme.typography.titleLarge
                )
                Text(
                    text = "Quick Actions",
                    style = MaterialTheme.typography.labelMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        }

        if (filteredOrders.isEmpty()) {
            item {
                Surface(
                    shape = RoundedCornerShape(16.dp),
                    color = MaterialTheme.colorScheme.surface,
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(
                        modifier = Modifier.padding(28.dp),
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Default.Science,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.primary,
                            modifier = Modifier.size(44.dp)
                        )
                        Text(
                            text = if (orders.isEmpty()) "No lab orders yet" else "No matching orders found",
                            style = MaterialTheme.typography.titleMedium
                        )
                        Text(
                            text = if (orders.isEmpty()) {
                                "Register your first walk-in or home-collection patient, or load sample demo data to explore all features."
                            } else {
                                "Try searching by another Sample ID, patient name, or 10-digit mobile number."
                            },
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                        if (orders.isEmpty() && (currentRole.canRegisterAndBill || currentRole.canManageStaffAndSettings)) {
                            Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                                if (currentRole.canRegisterAndBill) {
                                    Button(onClick = onNewRegistration) {
                                        Text("Register Patient")
                                    }
                                }
                                if (currentRole.canManageStaffAndSettings) {
                                    OutlinedButton(onClick = onLoadDemoData) {
                                        Text("Load Demo Data")
                                    }
                                }
                            }
                        }
                    }
                }
            }
        } else {
            items(filteredOrders, key = { it.id }) { order ->
                val nextCollectStatus = when (order.status) {
                    SampleStatus.REGISTERED -> SampleStatus.SAMPLE_COLLECTED
                    SampleStatus.SAMPLE_COLLECTED -> SampleStatus.IN_PROCESS
                    else -> null
                }
                val tat = remember(order) { ClinicalInsightsHelper.computeTat(order) }
                val criticalCount = remember(order, allTests, allResults) {
                    ClinicalInsightsHelper.findOrderCriticalCount(order, allTests, allResults)
                }
                OrderQuickCard(
                    order = order,
                    tat = tat,
                    criticalCount = criticalCount,
                    canCollectSample = nextCollectStatus != null && currentRole.canAdvanceTo(nextCollectStatus),
                    canEnterResults = currentRole.canEnterResults,
                    canCollectDue = currentRole.canRegisterAndBill,
                    onCollectSample = {
                        if (nextCollectStatus != null) onCollectSample(order.id, nextCollectStatus)
                    },
                    onEnterResults = { onOpenResultEntry(order) },
                    onPrintBill = { onOpenReceipt(order) },
                    onPrintVialLabels = { onPrintVialLabels(order) },
                    onOpenHistory = { onOpenHistory(order) },
                    onViewReport = { onOpenReport(order) },
                    onPayDue = { dueCollectionOrder = order },
                    onWhatsAppDue = {
                        PrintAndShareHelper.openWhatsAppDueReminder(context, order, settings)
                    }
                )
            }
        }
    }

    dueCollectionOrder?.let { order ->
        CollectDueDialog(
            order = order,
            onDismiss = { dueCollectionOrder = null },
            onConfirm = { amount, mode ->
                onCollectDue(order.id, amount, mode)
                dueCollectionOrder = null
            }
        )
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun OrderQuickCard(
    order: LabOrder,
    tat: TatInfo,
    criticalCount: Int,
    canCollectSample: Boolean,
    canEnterResults: Boolean,
    canCollectDue: Boolean,
    onCollectSample: () -> Unit,
    onEnterResults: () -> Unit,
    onPrintBill: () -> Unit,
    onPrintVialLabels: () -> Unit,
    onOpenHistory: () -> Unit,
    onViewReport: () -> Unit,
    onPayDue: () -> Unit,
    onWhatsAppDue: () -> Unit = {}
) {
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
                            style = MaterialTheme.typography.labelLarge.copy(fontFamily = JetBrainsMonoFamily),
                            color = MaterialTheme.colorScheme.primary
                        )
                        Text(
                            text = "• ${PrintAndShareHelper.formatShortTime(order.createdAt)}",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                    Spacer(Modifier.height(2.dp))
                    Text(
                        text = "${order.patientName} (${order.patientAge}Y / ${order.patientGender.label})",
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Bold
                    )
                    Text(
                        text = "${order.patientMobile} • Ref: ${order.doctorName}",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
                SampleStatusChip(status = order.status)
            }

            FlowRow(
                horizontalArrangement = Arrangement.spacedBy(6.dp),
                verticalArrangement = Arrangement.spacedBy(4.dp)
            ) {
                val tatBg = when (tat.severity) {
                    TatSeverity.BREACHED -> FlagHighBg
                    TatSeverity.WARNING -> WarningAmberBg
                    TatSeverity.ON_TRACK -> TealPrimaryContainer
                    TatSeverity.COMPLETED -> FlagNormalBg
                }
                val tatFg = when (tat.severity) {
                    TatSeverity.BREACHED -> FlagHighRed
                    TatSeverity.WARNING -> WarningAmber
                    TatSeverity.ON_TRACK -> TealOnPrimaryContainer
                    TatSeverity.COMPLETED -> FlagNormalGreen
                }
                Surface(color = tatBg, shape = RoundedCornerShape(6.dp)) {
                    Text(
                        text = if (tat.severity == TatSeverity.BREACHED) "TAT ${tat.label} • OVERDUE" else "TAT ${tat.label}",
                        color = tatFg,
                        style = MaterialTheme.typography.labelSmall,
                        fontWeight = FontWeight.Bold,
                        modifier = Modifier.padding(horizontal = 7.dp, vertical = 2.dp)
                    )
                }
                if (criticalCount > 0) {
                    Surface(color = FlagHighRed, shape = RoundedCornerShape(6.dp)) {
                        Text(
                            text = "CRITICAL ($criticalCount)",
                            color = Color.White,
                            style = MaterialTheme.typography.labelSmall,
                            fontWeight = FontWeight.Bold,
                            modifier = Modifier.padding(horizontal = 7.dp, vertical = 2.dp)
                        )
                    }
                }
                val rejectionState = remember(order) { ClinicalInsightsHelper.getSampleRejectionState(order) }
                if (rejectionState.isPendingRecollection) {
                    Surface(color = FlagHighBg, shape = RoundedCornerShape(6.dp), border = BorderStroke(1.dp, FlagHighRed)) {
                        Text(
                            text = "REJECTED: ${rejectionState.latestReason ?: "Recollect"}",
                            color = FlagHighRed,
                            style = MaterialTheme.typography.labelSmall,
                            fontWeight = FontWeight.Bold,
                            modifier = Modifier.padding(horizontal = 7.dp, vertical = 2.dp)
                        )
                    }
                }
            }

            Text(
                text = order.selectedTests.joinToString(" • ") { it.code },
                style = MaterialTheme.typography.labelMedium,
                color = MaterialTheme.colorScheme.secondary
            )

            // Billing status row
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(10.dp))
                    .background(MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.55f))
                    .padding(horizontal = 10.dp, vertical = 7.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = "Net: ${formatRupee(order.netPayable)} (${order.paymentMode.label})",
                    style = MaterialTheme.typography.labelMedium.copy(fontFamily = JetBrainsMonoFamily)
                )
                if (order.balanceDue > 0) {
                    if (canCollectDue) {
                        TextButton(
                            onClick = onPayDue,
                            contentPadding = PaddingValues(horizontal = 8.dp, vertical = 0.dp)
                        ) {
                            Text(
                                text = "Due: ${formatRupee(order.balanceDue)} (Pay)",
                                color = FlagHighRed,
                                style = MaterialTheme.typography.labelMedium.copy(
                                    fontFamily = JetBrainsMonoFamily,
                                    fontWeight = FontWeight.Bold
                                )
                            )
                        }
                    } else {
                        Text(
                            text = "Due: ${formatRupee(order.balanceDue)}",
                            color = FlagHighRed,
                            style = MaterialTheme.typography.labelMedium.copy(
                                fontFamily = JetBrainsMonoFamily,
                                fontWeight = FontWeight.Bold
                            )
                        )
                    }
                } else {
                    Text(
                        text = "PAID",
                        color = FlagNormalGreen,
                        style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold)
                    )
                }
            }

            // Quick Action Buttons
            FlowRow(
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp),
                modifier = Modifier.fillMaxWidth()
            ) {
                if (canCollectSample) {
                    FilledTonalButton(
                        onClick = onCollectSample,
                        contentPadding = PaddingValues(horizontal = 12.dp, vertical = 6.dp)
                    ) {
                        Icon(Icons.Default.Colorize, contentDescription = null, modifier = Modifier.size(16.dp))
                        Spacer(Modifier.width(4.dp))
                        Text(
                            if (order.status == SampleStatus.REGISTERED) "Collect Sample" else "Start Process",
                            style = MaterialTheme.typography.labelMedium
                        )
                    }
                }
                if (canEnterResults) {
                    OutlinedButton(
                        onClick = onEnterResults,
                        contentPadding = PaddingValues(horizontal = 12.dp, vertical = 6.dp)
                    ) {
                        Icon(Icons.Default.EditNote, contentDescription = null, modifier = Modifier.size(16.dp))
                        Spacer(Modifier.width(4.dp))
                        Text("Enter Results", style = MaterialTheme.typography.labelMedium)
                    }
                }
                OutlinedButton(
                    onClick = onPrintBill,
                    contentPadding = PaddingValues(horizontal = 12.dp, vertical = 6.dp)
                ) {
                    Icon(Icons.AutoMirrored.Filled.ReceiptLong, contentDescription = null, modifier = Modifier.size(16.dp))
                    Spacer(Modifier.width(4.dp))
                    Text("Print Bill", style = MaterialTheme.typography.labelMedium)
                }
                OutlinedButton(
                    onClick = onPrintVialLabels,
                    contentPadding = PaddingValues(horizontal = 12.dp, vertical = 6.dp)
                ) {
                    Icon(Icons.Default.QrCode2, contentDescription = null, modifier = Modifier.size(16.dp))
                    Spacer(Modifier.width(4.dp))
                    Text("Vial", style = MaterialTheme.typography.labelMedium)
                }
                OutlinedButton(
                    onClick = onOpenHistory,
                    contentPadding = PaddingValues(horizontal = 12.dp, vertical = 6.dp)
                ) {
                    Icon(Icons.Default.ShowChart, contentDescription = null, modifier = Modifier.size(16.dp))
                    Spacer(Modifier.width(4.dp))
                    Text("Trends", style = MaterialTheme.typography.labelMedium)
                }
                if (order.balanceDue > 0) {
                    OutlinedButton(
                        onClick = onWhatsAppDue,
                        contentPadding = PaddingValues(horizontal = 12.dp, vertical = 6.dp),
                        modifier = Modifier.testTag("whatsapp_due_btn_${order.sampleId}")
                    ) {
                        Icon(Icons.Default.Share, contentDescription = null, modifier = Modifier.size(16.dp), tint = FlagNormalGreen)
                        Spacer(Modifier.width(4.dp))
                        Text("WhatsApp Due", style = MaterialTheme.typography.labelMedium, color = FlagNormalGreen)
                    }
                }
                Button(
                    onClick = onViewReport,
                    contentPadding = PaddingValues(horizontal = 12.dp, vertical = 6.dp)
                ) {
                    Icon(Icons.Default.Description, contentDescription = null, modifier = Modifier.size(16.dp))
                    Spacer(Modifier.width(4.dp))
                    Text("View/Print Report", style = MaterialTheme.typography.labelMedium)
                }
            }
        }
    }
}

@Composable
private fun CollectDueDialog(
    order: LabOrder,
    onDismiss: () -> Unit,
    onConfirm: (Double, PaymentMode) -> Unit
) {
    var amountText by remember { mutableStateOf(order.balanceDue.toInt().toString()) }
    var mode by remember { mutableStateOf(PaymentMode.CASH) }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Collect Balance Due") },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                Text("${order.patientName} • ${order.sampleId}", style = MaterialTheme.typography.titleSmall)
                Text("Pending Balance: ${formatRupee(order.balanceDue)}", color = FlagHighRed, fontWeight = FontWeight.Bold)
                OutlinedTextField(
                    value = amountText,
                    onValueChange = { amountText = it.filter { ch -> ch.isDigit() || ch == '.' } },
                    label = { Text("Amount Received (₹)") },
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    PaymentMode.entries.forEach { pm ->
                        FilterChip(
                            selected = mode == pm,
                            onClick = { mode = pm },
                            label = { Text(pm.label) }
                        )
                    }
                }
            }
        },
        confirmButton = {
            Button(
                onClick = {
                    val amt = amountText.toDoubleOrNull() ?: 0.0
                    if (amt > 0.0) onConfirm(amt, mode)
                }
            ) { Text("Record Payment") }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text("Cancel") }
        }
    )
}
