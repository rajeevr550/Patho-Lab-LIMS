package com.example.ui.screens

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.model.*
import com.example.ui.theme.*

private enum class AdminSection(val label: String) {
    LAB_BRANCHES("Lab & Branches"),
    ORDERS("Orders & Billing"),
    PATIENTS("Patients"),
    TESTS("Tests & Ranges"),
    DOCTORS("Doctors & Payouts"),
    STOCK_CASH("Stock & Expenses"),
    TEAM_BACKUP("Staff & System")
}

@OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class)
@Composable
fun AdminPanelScreen(
    settings: LabSettings,
    currentRole: StaffRole,
    orders: List<LabOrder>,
    patients: List<PatientRecord>,
    tests: List<TestDefinition>,
    doctors: List<Doctor>,
    settlements: List<DoctorSettlement>,
    inventory: List<InventoryItem>,
    expenses: List<ExpenseRecord>,
    staffMembers: List<StaffMember>,
    sentInvites: List<LabInvite>,
    onBack: () -> Unit,
    onSaveSettings: (LabSettings) -> Unit,
    onUpdateOrder: (LabOrder) -> Unit,
    onDeleteOrder: (String) -> Unit,
    onOpenOrderResults: (LabOrder) -> Unit,
    onOpenOrderReport: (LabOrder) -> Unit,
    onUpsertPatient: (PatientRecord) -> Unit,
    onDeletePatient: (String) -> Unit,
    onUpsertTest: (TestDefinition) -> Unit,
    onDeleteTest: (String) -> Unit,
    onUpsertDoctor: (Doctor) -> Unit,
    onDeleteDoctor: (String) -> Unit,
    onDeleteSettlement: (String) -> Unit,
    onUpsertInventory: (InventoryItem) -> Unit,
    onDeleteInventory: (String) -> Unit,
    onAddExpense: (String, String, Double, PaymentMode, String) -> Unit,
    onEditExpense: (String, String, String, Double, PaymentMode, String) -> Unit,
    onDeleteExpense: (String) -> Unit,
    onOpenStaffRoles: () -> Unit,
    onOpenSettingsBackup: () -> Unit,
    onSwitchWorkspace: () -> Unit,
    onSyncPermissions: () -> Unit
) {
    BackHandler(onBack = onBack)

    var selectedSection by remember { mutableStateOf(AdminSection.LAB_BRANCHES) }
    var searchQuery by remember { mutableStateOf("") }

    var editingOrder by remember { mutableStateOf<LabOrder?>(null) }
    var editingPatient by remember { mutableStateOf<PatientRecord?>(null) }
    var showAddPatient by remember { mutableStateOf(false) }
    var editingTest by remember { mutableStateOf<TestDefinition?>(null) }
    var showAddTest by remember { mutableStateOf(false) }
    var editingDoctor by remember { mutableStateOf<Doctor?>(null) }
    var showAddDoctor by remember { mutableStateOf(false) }
    var editingInventory by remember { mutableStateOf<InventoryItem?>(null) }
    var showAddInventory by remember { mutableStateOf(false) }
    var editingExpense by remember { mutableStateOf<ExpenseRecord?>(null) }
    var showAddExpense by remember { mutableStateOf(false) }

    val isAdmin = currentRole == StaffRole.ADMIN

    Scaffold(
        topBar = {
            TopAppBar(
                title = {
                    Column {
                        Text("Admin Control Panel", fontWeight = FontWeight.Bold)
                        Text(
                            "Edit all features • ${settings.labName}",
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                },
                navigationIcon = {
                    IconButton(onClick = onBack, modifier = Modifier.testTag("admin_back_button")) {
                        Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Back")
                    }
                },
                actions = {
                    StaffRoleBadge(role = currentRole)
                    Spacer(Modifier.width(10.dp))
                }
            )
        }
    ) { padding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(padding)
        ) {
            if (!isAdmin) {
                Surface(
                    color = FlagHighBg,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Row(
                        modifier = Modifier.padding(14.dp),
                        horizontalArrangement = Arrangement.spacedBy(10.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Icon(Icons.Default.Lock, contentDescription = null, tint = FlagHighRed)
                        Text(
                            text = "Admin Panel is locked for ${currentRole.label} role. Only Lab Admins can edit master configurations and delete records.",
                            style = MaterialTheme.typography.bodySmall,
                            color = FlagHighRed,
                            fontWeight = FontWeight.Medium
                        )
                    }
                }
            }

            // Section selector chips
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .horizontalScroll(rememberScrollState())
                    .padding(horizontal = 16.dp, vertical = 10.dp),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                AdminSection.entries.forEach { sec ->
                    FilterChip(
                        selected = selectedSection == sec,
                        onClick = {
                            selectedSection = sec
                            searchQuery = ""
                        },
                        label = { Text(sec.label) },
                        modifier = Modifier.testTag("admin_tab_${sec.name.lowercase()}")
                    )
                }
            }

            if (selectedSection in setOf(
                    AdminSection.ORDERS,
                    AdminSection.PATIENTS,
                    AdminSection.TESTS,
                    AdminSection.DOCTORS,
                    AdminSection.STOCK_CASH
                )
            ) {
                OutlinedTextField(
                    value = searchQuery,
                    onValueChange = { searchQuery = it },
                    placeholder = { Text("Search ${selectedSection.label}...") },
                    leadingIcon = { Icon(Icons.Default.Search, contentDescription = null) },
                    singleLine = true,
                    shape = RoundedCornerShape(12.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 16.dp, vertical = 4.dp)
                        .testTag("admin_search_input")
                )
            }

            LazyColumn(
                modifier = Modifier.fillMaxSize(),
                contentPadding = PaddingValues(16.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                when (selectedSection) {
                    AdminSection.LAB_BRANCHES -> {
                        item {
                            AdminLabBrandingCard(
                                settings = settings,
                                enabled = isAdmin,
                                onSave = onSaveSettings
                            )
                        }
                    }

                    AdminSection.ORDERS -> {
                        val filtered = orders.filter {
                            searchQuery.isBlank() ||
                                it.sampleId.contains(searchQuery, true) ||
                                it.patientName.contains(searchQuery, true) ||
                                it.patientMobile.contains(searchQuery, true) ||
                                it.collectionCenter.contains(searchQuery, true)
                        }
                        item {
                            AdminSectionHeader(
                                title = "All Orders (${filtered.size})",
                                subtitle = "Edit patient details, status, branch, doctor, discount, payments or delete"
                            )
                        }
                        items(filtered, key = { it.id }) { order ->
                            Surface(
                                shape = RoundedCornerShape(14.dp),
                                color = MaterialTheme.colorScheme.surface,
                                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Column(
                                    modifier = Modifier.padding(14.dp),
                                    verticalArrangement = Arrangement.spacedBy(8.dp)
                                ) {
                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        horizontalArrangement = Arrangement.SpaceBetween,
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        Column(modifier = Modifier.weight(1f)) {
                                            Text("${order.sampleId} • ${order.patientName}", fontWeight = FontWeight.Bold)
                                            Text(
                                                "${order.patientAge}Y/${order.patientGender.label} • ${order.patientMobile} • ${order.collectionCenter}",
                                                style = MaterialTheme.typography.bodySmall,
                                                color = MaterialTheme.colorScheme.onSurfaceVariant
                                            )
                                        }
                                        AssistChip(onClick = {}, label = { Text(order.status.label) })
                                    }
                                    Text(
                                        "Net ₹${order.netPayable.toInt()} | Paid ₹${order.amountPaid.toInt()} | Due ₹${order.balanceDue.toInt()} (${order.paymentMode.label})",
                                        style = MaterialTheme.typography.labelMedium,
                                        color = if (order.balanceDue > 0) FlagHighRed else FlagNormalGreen
                                    )
                                    FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                        FilledTonalButton(
                                            enabled = isAdmin,
                                            onClick = { editingOrder = order }
                                        ) {
                                            Icon(Icons.Default.Edit, contentDescription = null, modifier = Modifier.size(16.dp))
                                            Spacer(Modifier.width(4.dp))
                                            Text("Edit Order")
                                        }
                                        OutlinedButton(onClick = { onOpenOrderResults(order) }) {
                                            Text("Results")
                                        }
                                        OutlinedButton(onClick = { onOpenOrderReport(order) }) {
                                            Text("Report")
                                        }
                                        if (isAdmin) {
                                            IconButton(onClick = { onDeleteOrder(order.id) }) {
                                                Icon(Icons.Default.Delete, contentDescription = "Delete order", tint = FlagHighRed)
                                            }
                                        }
                                    }
                                }
                            }
                        }
                    }

                    AdminSection.PATIENTS -> {
                        val filtered = patients.filter {
                            searchQuery.isBlank() ||
                                it.name.contains(searchQuery, true) ||
                                it.mobile.contains(searchQuery, true)
                        }
                        item {
                            AdminSectionHeader(
                                title = "Patients Directory (${filtered.size})",
                                subtitle = "Edit saved patient profiles used for 10-digit mobile auto-fill",
                                actionLabel = if (isAdmin) "+ Add Patient" else null,
                                onAction = { showAddPatient = true }
                            )
                        }
                        items(filtered, key = { it.id }) { p ->
                            AdminSimpleRowCard(
                                title = p.name,
                                subtitle = "${p.age}Y / ${p.gender.label} • Mobile: ${p.mobile}",
                                canEdit = isAdmin,
                                onEdit = { editingPatient = p },
                                onDelete = { onDeletePatient(p.id) }
                            )
                        }
                    }

                    AdminSection.TESTS -> {
                        val filtered = tests.filter {
                            searchQuery.isBlank() ||
                                it.name.contains(searchQuery, true) ||
                                it.code.contains(searchQuery, true) ||
                                it.category.contains(searchQuery, true)
                        }
                        item {
                            AdminSectionHeader(
                                title = "Test Master & Normal Ranges (${filtered.size})",
                                subtitle = "Edit test pricing, tubes, and individual parameter reference intervals",
                                actionLabel = if (isAdmin) "+ New Test" else null,
                                onAction = { showAddTest = true }
                            )
                        }
                        items(filtered, key = { it.id }) { t ->
                            AdminSimpleRowCard(
                                title = "${t.code} — ${t.name}",
                                subtitle = "₹${t.price.toInt()} • ${t.tubeType.label} • ${t.category} • ${t.parameters.size} parameter(s)",
                                canEdit = isAdmin,
                                onEdit = { editingTest = t },
                                onDelete = { onDeleteTest(t.id) }
                            )
                        }
                    }

                    AdminSection.DOCTORS -> {
                        val filtered = doctors.filter {
                            searchQuery.isBlank() ||
                                it.name.contains(searchQuery, true) ||
                                it.clinicOrHospital.contains(searchQuery, true)
                        }
                        item {
                            AdminSectionHeader(
                                title = "Referring Doctors (${filtered.size})",
                                subtitle = "Edit doctor profile, hospital, and % or fixed commission rates",
                                actionLabel = if (isAdmin) "+ Add Doctor" else null,
                                onAction = { showAddDoctor = true }
                            )
                        }
                        items(filtered, key = { it.id }) { d ->
                            val rate = if (d.commissionType == CommissionType.PERCENT) "${d.commissionValue}%" else "₹${d.commissionValue.toInt()}/case"
                            AdminSimpleRowCard(
                                title = d.name,
                                subtitle = "${d.degree} • ${d.clinicOrHospital} • Comm: $rate",
                                canEdit = isAdmin,
                                onEdit = { editingDoctor = d },
                                onDelete = { onDeleteDoctor(d.id) }
                            )
                        }
                        if (settlements.isNotEmpty()) {
                            item {
                                Text(
                                    "Commission Settlements (${settlements.size})",
                                    style = MaterialTheme.typography.titleMedium,
                                    fontWeight = FontWeight.Bold,
                                    modifier = Modifier.padding(top = 8.dp)
                                )
                            }
                            items(settlements, key = { it.id }) { s ->
                                val docName = doctors.firstOrNull { it.id == s.doctorId }?.name ?: s.doctorId
                                Surface(
                                    shape = RoundedCornerShape(12.dp),
                                    color = MaterialTheme.colorScheme.surface,
                                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                                    modifier = Modifier.fillMaxWidth()
                                ) {
                                    Row(
                                        modifier = Modifier.padding(12.dp),
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.SpaceBetween
                                    ) {
                                        Column(modifier = Modifier.weight(1f)) {
                                            Text("$docName • ₹${s.amount.toInt()}", fontWeight = FontWeight.SemiBold)
                                            if (s.note.isNotBlank()) {
                                                Text(s.note, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                                            }
                                        }
                                        if (isAdmin) {
                                            IconButton(onClick = { onDeleteSettlement(s.id) }) {
                                                Icon(Icons.Default.Delete, contentDescription = "Delete settlement", tint = FlagHighRed)
                                            }
                                        }
                                    }
                                }
                            }
                        }
                    }

                    AdminSection.STOCK_CASH -> {
                        val filteredInv = inventory.filter {
                            searchQuery.isBlank() || it.name.contains(searchQuery, true)
                        }
                        val filteredExp = expenses.filter {
                            searchQuery.isBlank() || it.title.contains(searchQuery, true) || it.category.contains(searchQuery, true)
                        }
                        item {
                            AdminSectionHeader(
                                title = "Inventory & Reagents (${filteredInv.size})",
                                subtitle = "Edit current stock counts and low-stock alert thresholds",
                                actionLabel = if (isAdmin) "+ Stock Item" else null,
                                onAction = { showAddInventory = true }
                            )
                        }
                        items(filteredInv, key = { it.id }) { item ->
                            AdminSimpleRowCard(
                                title = item.name,
                                subtitle = "Stock: ${item.currentStock} ${item.unit} (Min: ${item.minThreshold})${if (item.isLowStock) " • LOW" else ""}",
                                canEdit = isAdmin,
                                onEdit = { editingInventory = item },
                                onDelete = { onDeleteInventory(item.id) }
                            )
                        }
                        item {
                            AdminSectionHeader(
                                title = "Daily Cashbook Expenses (${filteredExp.size})",
                                subtitle = "Edit or remove logged cash, UPI, and card expenses",
                                actionLabel = if (isAdmin) "+ Expense" else null,
                                onAction = { showAddExpense = true }
                            )
                        }
                        items(filteredExp, key = { it.id }) { exp ->
                            AdminSimpleRowCard(
                                title = "${exp.title} — ₹${exp.amount.toInt()}",
                                subtitle = "${exp.category} • ${exp.paymentMode.label}${if (exp.notes.isNotBlank()) " • ${exp.notes}" else ""}",
                                canEdit = isAdmin,
                                onEdit = { editingExpense = exp },
                                onDelete = { onDeleteExpense(exp.id) }
                            )
                        }
                    }

                    AdminSection.TEAM_BACKUP -> {
                        item {
                            Surface(
                                shape = RoundedCornerShape(16.dp),
                                color = MaterialTheme.colorScheme.surface,
                                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Column(
                                    modifier = Modifier.padding(16.dp),
                                    verticalArrangement = Arrangement.spacedBy(12.dp)
                                ) {
                                    Text("Staff, Roles & Cloud Workspaces", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                                    Text(
                                        "${staffMembers.size} active staff • ${sentInvites.count { it.status == "PENDING" }} pending invite(s) • ${settings.effectiveBranches().size} branch(es)",
                                        style = MaterialTheme.typography.bodySmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                    Button(onClick = onOpenStaffRoles, modifier = Modifier.fillMaxWidth()) {
                                        Icon(Icons.Default.AdminPanelSettings, contentDescription = null)
                                        Spacer(Modifier.width(8.dp))
                                        Text("Manage Staff Roles & Invites")
                                    }
                                    OutlinedButton(onClick = onSyncPermissions, enabled = isAdmin, modifier = Modifier.fillMaxWidth()) {
                                        Icon(Icons.Default.Sync, contentDescription = null)
                                        Spacer(Modifier.width(8.dp))
                                        Text("Sync Staff Cloud Permissions")
                                    }
                                    OutlinedButton(onClick = onSwitchWorkspace, modifier = Modifier.fillMaxWidth()) {
                                        Icon(Icons.Default.SwapHoriz, contentDescription = null)
                                        Spacer(Modifier.width(8.dp))
                                        Text("Multi-Lab Workspace Switcher / Create Lab")
                                    }
                                    OutlinedButton(onClick = onOpenSettingsBackup, modifier = Modifier.fillMaxWidth()) {
                                        Icon(Icons.Default.Backup, contentDescription = null)
                                        Spacer(Modifier.width(8.dp))
                                        Text("JSON Backup, Import, Demo Data & Reset")
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }
    }

    editingOrder?.let { ord ->
        AdminOrderEditDialog(
            order = ord,
            branches = settings.effectiveBranches(),
            doctors = doctors,
            onDismiss = { editingOrder = null },
            onSave = { updated ->
                onUpdateOrder(updated)
                editingOrder = null
            }
        )
    }

    if (showAddPatient || editingPatient != null) {
        AdminPatientEditDialog(
            existing = editingPatient,
            onDismiss = {
                showAddPatient = false
                editingPatient = null
            },
            onSave = { p ->
                onUpsertPatient(p)
                showAddPatient = false
                editingPatient = null
            }
        )
    }

    if (showAddTest || editingTest != null) {
        AdminTestEditDialog(
            existing = editingTest,
            onDismiss = {
                showAddTest = false
                editingTest = null
            },
            onSave = { t ->
                onUpsertTest(t)
                showAddTest = false
                editingTest = null
            }
        )
    }

    if (showAddDoctor || editingDoctor != null) {
        AdminDoctorEditDialog(
            existing = editingDoctor,
            onDismiss = {
                showAddDoctor = false
                editingDoctor = null
            },
            onSave = { d ->
                onUpsertDoctor(d)
                showAddDoctor = false
                editingDoctor = null
            }
        )
    }

    if (showAddInventory || editingInventory != null) {
        AdminInventoryEditDialog(
            existing = editingInventory,
            onDismiss = {
                showAddInventory = false
                editingInventory = null
            },
            onSave = { item ->
                onUpsertInventory(item)
                showAddInventory = false
                editingInventory = null
            }
        )
    }

    if (showAddExpense || editingExpense != null) {
        AdminExpenseEditDialog(
            existing = editingExpense,
            onDismiss = {
                showAddExpense = false
                editingExpense = null
            },
            onSave = { title, cat, amt, mode, notes ->
                val old = editingExpense
                if (old == null) {
                    onAddExpense(title, cat, amt, mode, notes)
                } else {
                    onEditExpense(old.id, title, cat, amt, mode, notes)
                }
                showAddExpense = false
                editingExpense = null
            }
        )
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun AdminLabBrandingCard(
    settings: LabSettings,
    enabled: Boolean,
    onSave: (LabSettings) -> Unit
) {
    var labName by remember(settings) { mutableStateOf(settings.labName) }
    var address by remember(settings) { mutableStateOf(settings.address) }
    var phone by remember(settings) { mutableStateOf(settings.phone) }
    var regNo by remember(settings) { mutableStateOf(settings.registrationNo) }
    var defaultCenter by remember(settings) { mutableStateOf(settings.defaultCollectionCenter) }
    var branches by remember(settings) { mutableStateOf(settings.effectiveBranches()) }
    var newBranch by remember { mutableStateOf("") }
    var pathName by remember(settings) { mutableStateOf(settings.pathologistName) }
    var pathDegree by remember(settings) { mutableStateOf(settings.pathologistDegree) }
    var techName by remember(settings) { mutableStateOf(settings.technicianName) }

    Surface(
        shape = RoundedCornerShape(16.dp),
        color = MaterialTheme.colorScheme.surface,
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
        modifier = Modifier.fillMaxWidth()
    ) {
        Column(
            modifier = Modifier.padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Text("Lab Branding, Letterhead & Branches", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
            OutlinedTextField(value = labName, onValueChange = { labName = it }, enabled = enabled, label = { Text("Lab Name") }, singleLine = true, modifier = Modifier.fillMaxWidth())
            OutlinedTextField(value = address, onValueChange = { address = it }, enabled = enabled, label = { Text("Lab Address") }, modifier = Modifier.fillMaxWidth())
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                OutlinedTextField(value = phone, onValueChange = { phone = it }, enabled = enabled, label = { Text("Phone") }, singleLine = true, modifier = Modifier.weight(1f))
                OutlinedTextField(value = regNo, onValueChange = { regNo = it }, enabled = enabled, label = { Text("Reg. No.") }, singleLine = true, modifier = Modifier.weight(1f))
            }
            OutlinedTextField(value = defaultCenter, onValueChange = { defaultCenter = it }, enabled = enabled, label = { Text("Default Collection Center") }, singleLine = true, modifier = Modifier.fillMaxWidth())
            OutlinedTextField(value = pathName, onValueChange = { pathName = it }, enabled = enabled, label = { Text("MD Pathologist Name") }, singleLine = true, modifier = Modifier.fillMaxWidth())
            OutlinedTextField(value = pathDegree, onValueChange = { pathDegree = it }, enabled = enabled, label = { Text("Pathologist Qualification") }, singleLine = true, modifier = Modifier.fillMaxWidth())
            OutlinedTextField(value = techName, onValueChange = { techName = it }, enabled = enabled, label = { Text("Lab Technician Signatory") }, singleLine = true, modifier = Modifier.fillMaxWidth())

            HorizontalDivider()
            Text("Collection Branches (${branches.size})", style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold)
            FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                branches.forEach { b ->
                    InputChip(
                        selected = b == defaultCenter,
                        onClick = { if (enabled) defaultCenter = b },
                        label = { Text(b) },
                        trailingIcon = if (enabled && branches.size > 1) {
                            {
                                IconButton(
                                    onClick = { branches = branches.filterNot { it == b } },
                                    modifier = Modifier.size(18.dp)
                                ) {
                                    Icon(Icons.Default.Close, contentDescription = "Remove branch", modifier = Modifier.size(14.dp))
                                }
                            }
                        } else null
                    )
                }
            }
            if (enabled) {
                Row(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    OutlinedTextField(
                        value = newBranch,
                        onValueChange = { newBranch = it },
                        label = { Text("New Branch Name") },
                        singleLine = true,
                        modifier = Modifier.weight(1f)
                    )
                    FilledTonalButton(
                        enabled = newBranch.isNotBlank(),
                        onClick = {
                            branches = (branches + newBranch.trim()).distinct()
                            newBranch = ""
                        }
                    ) { Text("Add") }
                }
            }

            Button(
                enabled = enabled && labName.isNotBlank(),
                onClick = {
                    val cleanCenter = defaultCenter.trim().ifBlank { "Main Center" }
                    onSave(
                        settings.copy(
                            labName = labName.trim(),
                            address = address.trim(),
                            phone = phone.trim(),
                            registrationNo = regNo.trim(),
                            defaultCollectionCenter = cleanCenter,
                            branches = (listOf(cleanCenter) + branches).distinct(),
                            pathologistName = pathName.trim(),
                            pathologistDegree = pathDegree.trim(),
                            technicianName = techName.trim()
                        )
                    )
                },
                modifier = Modifier
                    .fillMaxWidth()
                    .height(48.dp)
                    .testTag("admin_save_lab_settings")
            ) {
                Icon(Icons.Default.Save, contentDescription = null)
                Spacer(Modifier.width(8.dp))
                Text("Save Lab & Branch Configuration", fontWeight = FontWeight.Bold)
            }
        }
    }
}

@Composable
private fun AdminSectionHeader(
    title: String,
    subtitle: String,
    actionLabel: String? = null,
    onAction: (() -> Unit)? = null
) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
    ) {
        Column(modifier = Modifier.weight(1f)) {
            Text(title, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
            Text(subtitle, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
        }
        if (actionLabel != null && onAction != null) {
            FilledTonalButton(onClick = onAction) {
                Text(actionLabel)
            }
        }
    }
}

@Composable
private fun AdminSimpleRowCard(
    title: String,
    subtitle: String,
    canEdit: Boolean,
    onEdit: () -> Unit,
    onDelete: () -> Unit
) {
    Surface(
        shape = RoundedCornerShape(14.dp),
        color = MaterialTheme.colorScheme.surface,
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
        modifier = Modifier.fillMaxWidth()
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 14.dp, vertical = 10.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Column(modifier = Modifier.weight(1f)) {
                Text(title, style = MaterialTheme.typography.bodyMedium, fontWeight = FontWeight.SemiBold)
                Text(subtitle, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
            }
            if (canEdit) {
                Row {
                    IconButton(onClick = onEdit) {
                        Icon(Icons.Default.Edit, contentDescription = "Edit item", tint = MaterialTheme.colorScheme.primary)
                    }
                    IconButton(onClick = onDelete) {
                        Icon(Icons.Default.Delete, contentDescription = "Delete item", tint = FlagHighRed)
                    }
                }
            }
        }
    }
}
