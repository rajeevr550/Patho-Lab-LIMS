package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import com.example.data.repository.RoomLimsRepository
import com.example.model.*
import com.example.ui.components.KpiMetricCard
import com.example.ui.components.TubeTypeBadge
import com.example.ui.components.formatRupee
import com.example.ui.theme.*
import com.example.ui.viewmodel.CashbookSummary
import com.example.util.PrintAndShareHelper

enum class LabOpsTab(val label: String) {
    TEST_MASTER("Test Master"),
    INVENTORY("Inventory"),
    CASHBOOK("Cashbook")
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun LabOpsScreen(
    tests: List<TestDefinition>,
    inventory: List<InventoryItem>,
    expenses: List<ExpenseRecord>,
    cashbookSummary: CashbookSummary,
    onUpsertTest: (TestDefinition) -> Unit,
    onDeleteTest: (String) -> Unit,
    onUpsertInventory: (InventoryItem) -> Unit,
    onAdjustStock: (String, Int) -> Unit,
    onDeleteInventory: (String) -> Unit,
    onAddExpense: (String, String, Double, PaymentMode, String) -> Unit,
    onDeleteExpense: (String) -> Unit,
    onOpenSettings: () -> Unit,
    onOpenStaffRoles: () -> Unit = {},
    onInstallClinicalTemplates: () -> Unit = {},
    currentRole: StaffRole = StaffRole.ADMIN,
    modifier: Modifier = Modifier
) {
    var activeTab by remember { mutableStateOf(LabOpsTab.TEST_MASTER) }

    Column(modifier = modifier.fillMaxSize()) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp, vertical = 12.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text("Lab Operations", style = MaterialTheme.typography.headlineMedium)
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                FilledTonalButton(
                    onClick = onOpenStaffRoles,
                    contentPadding = PaddingValues(horizontal = 10.dp, vertical = 6.dp),
                    modifier = Modifier.testTag("ops_open_team_button")
                ) {
                    Icon(Icons.Default.Group, contentDescription = null, modifier = Modifier.size(16.dp))
                    Spacer(Modifier.width(4.dp))
                    Text("Team")
                }
                FilledTonalButton(
                    onClick = onOpenSettings,
                    contentPadding = PaddingValues(horizontal = 10.dp, vertical = 6.dp),
                    modifier = Modifier.testTag("ops_open_settings_button")
                ) {
                    Icon(Icons.Default.Settings, contentDescription = null, modifier = Modifier.size(16.dp))
                    Spacer(Modifier.width(4.dp))
                    Text("Settings")
                }
            }
        }

        PrimaryTabRow(selectedTabIndex = activeTab.ordinal) {
            LabOpsTab.entries.forEach { tab ->
                Tab(
                    selected = activeTab == tab,
                    onClick = { activeTab = tab },
                    text = {
                        val badgeCount = if (tab == LabOpsTab.INVENTORY) inventory.count { it.isLowStock } else 0
                        if (badgeCount > 0) {
                            Text("${tab.label} ($badgeCount low)")
                        } else {
                            Text(tab.label)
                        }
                    },
                    modifier = Modifier.testTag("ops_tab_${tab.name.lowercase()}")
                )
            }
        }

        when (activeTab) {
            LabOpsTab.TEST_MASTER -> TestMasterSection(
                tests = tests,
                canEdit = currentRole.canEditTestMaster,
                canDelete = currentRole.canDeleteMasterRecords,
                onUpsertTest = onUpsertTest,
                onDeleteTest = onDeleteTest,
                onInstallClinicalTemplates = onInstallClinicalTemplates
            )
            LabOpsTab.INVENTORY -> InventorySection(
                inventory = inventory,
                canManage = currentRole.canManageInventory,
                canDelete = currentRole.canDeleteMasterRecords,
                onUpsertInventory = onUpsertInventory,
                onAdjustStock = onAdjustStock,
                onDeleteInventory = onDeleteInventory
            )
            LabOpsTab.CASHBOOK -> CashbookSection(
                expenses = expenses,
                summary = cashbookSummary,
                canManage = currentRole.canManageCashbook,
                canDelete = currentRole.canDeleteMasterRecords,
                onAddExpense = onAddExpense,
                onDeleteExpense = onDeleteExpense
            )
        }
    }
}

@Composable
private fun TestMasterSection(
    tests: List<TestDefinition>,
    canEdit: Boolean,
    canDelete: Boolean,
    onUpsertTest: (TestDefinition) -> Unit,
    onDeleteTest: (String) -> Unit,
    onInstallClinicalTemplates: () -> Unit = {}
) {
    var search by remember { mutableStateOf("") }
    var editingTest by remember { mutableStateOf<TestDefinition?>(null) }
    var showTestDialog by remember { mutableStateOf(false) }

    val filtered = remember(tests, search) {
        val q = search.trim().lowercase()
        if (q.isEmpty()) tests
        else tests.filter { it.name.lowercase().contains(q) || it.code.lowercase().contains(q) }
    }
    val hasAllAdvanced = remember(tests) {
        val ids = tests.map { it.id }.toSet()
        listOf("test_culture_urine", "test_culture_blood", "test_semen", "test_histo").all { it in ids }
    }

    LazyColumn(
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        item {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                OutlinedTextField(
                    value = search,
                    onValueChange = { search = it },
                    placeholder = { Text("Search tests...") },
                    leadingIcon = { Icon(Icons.Default.Search, contentDescription = null) },
                    singleLine = true,
                    modifier = Modifier.weight(1f)
                )
                if (canEdit) {
                    Button(
                        onClick = {
                            editingTest = null
                            showTestDialog = true
                        },
                        modifier = Modifier.testTag("test_master_add_button")
                    ) {
                        Icon(Icons.Default.Add, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(Modifier.width(4.dp))
                        Text("Add Test")
                    }
                }
            }
        }

        if (canEdit && !hasAllAdvanced) {
            item {
                Surface(
                    shape = RoundedCornerShape(14.dp),
                    color = TealPrimaryContainer.copy(alpha = 0.55f),
                    border = BorderStroke(1.dp, TealPrimary.copy(alpha = 0.5f)),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Row(
                        modifier = Modifier.padding(12.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column(modifier = Modifier.weight(1f).padding(end = 8.dp)) {
                            Text(
                                "Clinical Report Templates Ready",
                                style = MaterialTheme.typography.titleSmall,
                                fontWeight = FontWeight.Bold,
                                color = TealOnPrimaryContainer
                            )
                            Text(
                                "Add Urine & Blood Culture (Antibiogram S/I/R), Semen Analysis (WHO), and Biopsy Histopathology.",
                                style = MaterialTheme.typography.bodySmall,
                                color = TealOnPrimaryContainer
                            )
                        }
                        Button(
                            onClick = onInstallClinicalTemplates,
                            modifier = Modifier.testTag("install_clinical_templates_button")
                        ) {
                            Text("Install")
                        }
                    }
                }
            }
        }

        items(filtered, key = { it.id }) { test ->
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
                        verticalAlignment = Alignment.Top
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(test.name, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                            Text(
                                "${test.code} • ${test.category} • ${if (test.isPackage) "${test.includedTestIds.size} tests bundled" else "${test.parameters.size} parameters"}",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                        Text(
                            formatRupee(test.price),
                            style = MaterialTheme.typography.titleMedium.copy(fontFamily = JetBrainsMonoFamily),
                            color = MaterialTheme.colorScheme.primary,
                            fontWeight = FontWeight.Bold
                        )
                    }
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        TubeTypeBadge(tubeType = test.tubeType)
                        Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                            if (canEdit) {
                                OutlinedButton(
                                    onClick = {
                                        editingTest = test
                                        showTestDialog = true
                                    },
                                    contentPadding = PaddingValues(horizontal = 12.dp, vertical = 4.dp)
                                ) {
                                    Text("Edit", style = MaterialTheme.typography.labelMedium)
                                }
                            }
                            if (!test.isPackage && canDelete) {
                                TextButton(
                                    onClick = { onDeleteTest(test.id) },
                                    colors = ButtonDefaults.textButtonColors(contentColor = FlagHighRed),
                                    contentPadding = PaddingValues(horizontal = 8.dp, vertical = 4.dp)
                                ) {
                                    Text("Delete", style = MaterialTheme.typography.labelMedium)
                                }
                            }
                        }
                    }
                }
            }
        }
    }

    if (showTestDialog) {
        TestMasterEditDialog(
            initial = editingTest,
            onDismiss = { showTestDialog = false },
            onSave = { updated ->
                onUpsertTest(updated)
                showTestDialog = false
            }
        )
    }
}

@Composable
private fun TestMasterEditDialog(
    initial: TestDefinition?,
    onDismiss: () -> Unit,
    onSave: (TestDefinition) -> Unit
) {
    val context = LocalContext.current
    var code by remember { mutableStateOf(initial?.code ?: "") }
    var name by remember { mutableStateOf(initial?.name ?: "") }
    var category by remember { mutableStateOf(initial?.category ?: "Biochemistry") }
    var priceText by remember { mutableStateOf((initial?.price ?: 300.0).toInt().toString()) }
    var tubeType by remember { mutableStateOf(initial?.tubeType ?: TubeType.SERUM) }
    var clinicalFootnote by remember(initial) {
        mutableStateOf(
            if (initial != null) ClinicalTemplatesStore.getFootnoteForTest(context, initial) else ""
        )
    }
    var params by remember {
        mutableStateOf(
            initial?.parameters ?: listOf(
                TestParameter(
                    id = RoomLimsRepository.newId("prm"),
                    name = "Result Value",
                    unit = "mg/dL",
                    inputType = ParameterInputType.NUMERIC,
                    maleMin = 0.0,
                    maleMax = 100.0,
                    femaleMin = 0.0,
                    femaleMax = 100.0
                )
            )
        )
    }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(if (initial == null) "Add New Lab Test" else "Edit Test: ${initial.code}") },
        text = {
            Column(
                modifier = Modifier.verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(
                        value = code,
                        onValueChange = { code = it.uppercase() },
                        label = { Text("Code *") },
                        singleLine = true,
                        modifier = Modifier.weight(0.4f)
                    )
                    OutlinedTextField(
                        value = priceText,
                        onValueChange = { priceText = it.filter { ch -> ch.isDigit() || ch == '.' } },
                        label = { Text("Price (₹) *") },
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                        singleLine = true,
                        modifier = Modifier.weight(0.6f)
                    )
                }
                OutlinedTextField(
                    value = name,
                    onValueChange = { name = it },
                    label = { Text("Test Name *") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
                OutlinedTextField(
                    value = category,
                    onValueChange = { category = it },
                    label = { Text("Category") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
                Text("Sample Tube Type", style = MaterialTheme.typography.labelMedium)
                Row(
                    modifier = Modifier.horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    TubeType.entries.forEach { t ->
                        FilterChip(
                            selected = tubeType == t,
                            onClick = { tubeType = t },
                            label = { Text(t.label) }
                        )
                    }
                }

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text("Clinical Report Footnote", style = MaterialTheme.typography.labelMedium)
                    TextButton(
                        onClick = {
                            val std = ClinicalInterpretationLibrary.defaultFootnoteForTest(code, name, category)
                            if (std.isNotBlank()) clinicalFootnote = std
                        }
                    ) { Text("Load Standard Note") }
                }
                OutlinedTextField(
                    value = clinicalFootnote,
                    onValueChange = { clinicalFootnote = it },
                    placeholder = { Text("Auto-printed medical interpretation note below this test on A4 report...") },
                    minLines = 2,
                    maxLines = 5,
                    modifier = Modifier.fillMaxWidth()
                )

                if (initial?.isPackage != true) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text("Parameters (${params.size})", style = MaterialTheme.typography.titleSmall)
                        TextButton(
                            onClick = {
                                params = params + TestParameter(
                                    id = RoomLimsRepository.newId("prm"),
                                    name = "New Parameter",
                                    unit = "mg/dL",
                                    maleMin = 0.0,
                                    maleMax = 100.0,
                                    femaleMin = 0.0,
                                    femaleMax = 100.0
                                )
                            }
                        ) { Text("+ Add Param") }
                    }

                    params.forEachIndexed { idx, p ->
                        Surface(
                            shape = RoundedCornerShape(10.dp),
                            color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.4f),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Column(
                                modifier = Modifier.padding(8.dp),
                                verticalArrangement = Arrangement.spacedBy(6.dp)
                            ) {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    OutlinedTextField(
                                        value = p.name,
                                        onValueChange = { v ->
                                            params = params.toMutableList().apply { set(idx, p.copy(name = v)) }
                                        },
                                        label = { Text("Param Name") },
                                        singleLine = true,
                                        modifier = Modifier.weight(1.4f)
                                    )
                                    OutlinedTextField(
                                        value = p.unit,
                                        onValueChange = { v ->
                                            params = params.toMutableList().apply { set(idx, p.copy(unit = v)) }
                                        },
                                        label = { Text("Unit") },
                                        singleLine = true,
                                        modifier = Modifier.weight(0.7f)
                                    )
                                }
                                Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                    OutlinedTextField(
                                        value = p.maleMin?.toString() ?: "",
                                        onValueChange = { v ->
                                            params = params.toMutableList().apply {
                                                set(idx, p.copy(maleMin = v.toDoubleOrNull(), femaleMin = v.toDoubleOrNull()))
                                            }
                                        },
                                        label = { Text("Min") },
                                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                                        singleLine = true,
                                        modifier = Modifier.weight(1f)
                                    )
                                    OutlinedTextField(
                                        value = p.maleMax?.toString() ?: "",
                                        onValueChange = { v ->
                                            params = params.toMutableList().apply {
                                                set(idx, p.copy(maleMax = v.toDoubleOrNull(), femaleMax = v.toDoubleOrNull()))
                                            }
                                        },
                                        label = { Text("Max") },
                                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                                        singleLine = true,
                                        modifier = Modifier.weight(1f)
                                    )
                                }
                            }
                        }
                    }
                }
            }
        },
        confirmButton = {
            Button(
                onClick = {
                    val price = priceText.toDoubleOrNull() ?: 0.0
                    if (code.isNotBlank() && name.isNotBlank()) {
                        ClinicalTemplatesStore.saveCustomFootnote(context, code.trim(), clinicalFootnote)
                        onSave(
                            TestDefinition(
                                id = initial?.id ?: RoomLimsRepository.newId("test"),
                                code = code.trim(),
                                name = name.trim(),
                                category = category.trim().ifBlank { "General" },
                                tubeType = tubeType,
                                price = price,
                                isPackage = initial?.isPackage ?: false,
                                includedTestIds = initial?.includedTestIds ?: emptyList(),
                                parameters = params
                            )
                        )
                    }
                }
            ) { Text("Save Test") }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text("Cancel") }
        }
    )
}

@Composable
private fun InventorySection(
    inventory: List<InventoryItem>,
    canManage: Boolean,
    canDelete: Boolean,
    onUpsertInventory: (InventoryItem) -> Unit,
    onAdjustStock: (String, Int) -> Unit,
    onDeleteInventory: (String) -> Unit
) {
    var showAddDialog by remember { mutableStateOf(false) }
    val lowCount = inventory.count { it.isLowStock }

    LazyColumn(
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        item {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text("Consumables & Reagents", style = MaterialTheme.typography.titleLarge)
                    Text(
                        if (lowCount > 0) "$lowCount items below minimum stock threshold" else "All stock levels healthy",
                        style = MaterialTheme.typography.bodySmall,
                        color = if (lowCount > 0) FlagHighRed else FlagNormalGreen
                    )
                }
                if (canManage) {
                    Button(
                        onClick = { showAddDialog = true },
                        modifier = Modifier.testTag("inventory_add_button")
                    ) {
                        Icon(Icons.Default.Add, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(Modifier.width(4.dp))
                        Text("Add Item")
                    }
                }
            }
        }

        items(inventory, key = { it.id }) { item ->
            Surface(
                shape = RoundedCornerShape(14.dp),
                color = MaterialTheme.colorScheme.surface,
                border = BorderStroke(
                    width = 1.dp,
                    color = if (item.isLowStock) FlagHighRed.copy(alpha = 0.5f) else MaterialTheme.colorScheme.outlineVariant
                ),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(
                    modifier = Modifier.padding(14.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.Top
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(item.name, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.SemiBold)
                            Text(
                                "${item.category} • Min Alert: ${item.minThreshold} ${item.unit}",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                        if (item.isLowStock) {
                            Surface(color = FlagHighBg, shape = RoundedCornerShape(8.dp)) {
                                Text(
                                    "LOW STOCK",
                                    color = FlagHighRed,
                                    style = MaterialTheme.typography.labelSmall,
                                    fontWeight = FontWeight.Bold,
                                    modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
                                )
                            }
                        } else {
                            Surface(color = FlagNormalBg, shape = RoundedCornerShape(8.dp)) {
                                Text(
                                    "IN STOCK",
                                    color = FlagNormalGreen,
                                    style = MaterialTheme.typography.labelSmall,
                                    fontWeight = FontWeight.Bold,
                                    modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
                                )
                            }
                        }
                    }

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = "${item.currentStock} ${item.unit}",
                            style = MaterialTheme.typography.headlineSmall.copy(fontFamily = JetBrainsMonoFamily),
                            color = if (item.isLowStock) FlagHighRed else MaterialTheme.colorScheme.onSurface
                        )
                        Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                            if (canManage) {
                                FilledTonalButton(
                                    onClick = { onAdjustStock(item.id, -1) },
                                    contentPadding = PaddingValues(horizontal = 10.dp, vertical = 4.dp)
                                ) { Text("-1") }
                                FilledTonalButton(
                                    onClick = { onAdjustStock(item.id, 10) },
                                    contentPadding = PaddingValues(horizontal = 10.dp, vertical = 4.dp)
                                ) { Text("+10") }
                            }
                            if (canDelete) {
                                IconButton(onClick = { onDeleteInventory(item.id) }) {
                                    Icon(Icons.Default.DeleteOutline, contentDescription = "Delete item", tint = FlagHighRed)
                                }
                            }
                        }
                    }
                }
            }
        }
    }

    if (showAddDialog) {
        var name by remember { mutableStateOf("") }
        var category by remember { mutableStateOf("Consumables") }
        var unit by remember { mutableStateOf("Units") }
        var stock by remember { mutableStateOf("50") }
        var min by remember { mutableStateOf("20") }

        AlertDialog(
            onDismissRequest = { showAddDialog = false },
            title = { Text("Add Inventory Item") },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(value = name, onValueChange = { name = it }, label = { Text("Item / Reagent Name *") }, singleLine = true)
                    OutlinedTextField(value = category, onValueChange = { category = it }, label = { Text("Category") }, singleLine = true)
                    OutlinedTextField(value = unit, onValueChange = { unit = it }, label = { Text("Unit (Tubes, Kits, Packs)") }, singleLine = true)
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        OutlinedTextField(
                            value = stock,
                            onValueChange = { stock = it.filter { ch -> ch.isDigit() } },
                            label = { Text("Current Stock") },
                            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                            modifier = Modifier.weight(1f)
                        )
                        OutlinedTextField(
                            value = min,
                            onValueChange = { min = it.filter { ch -> ch.isDigit() } },
                            label = { Text("Min Alert") },
                            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                            modifier = Modifier.weight(1f)
                        )
                    }
                }
            },
            confirmButton = {
                Button(
                    onClick = {
                        if (name.isNotBlank()) {
                            onUpsertInventory(
                                InventoryItem(
                                    id = RoomLimsRepository.newId("inv"),
                                    name = name.trim(),
                                    category = category.trim(),
                                    unit = unit.trim(),
                                    currentStock = stock.toIntOrNull() ?: 0,
                                    minThreshold = min.toIntOrNull() ?: 10,
                                    lastUpdated = System.currentTimeMillis()
                                )
                            )
                            showAddDialog = false
                        }
                    }
                ) { Text("Add") }
            },
            dismissButton = { TextButton(onClick = { showAddDialog = false }) { Text("Cancel") } }
        )
    }
}

@Composable
private fun CashbookSection(
    expenses: List<ExpenseRecord>,
    summary: CashbookSummary,
    canManage: Boolean,
    canDelete: Boolean,
    onAddExpense: (String, String, Double, PaymentMode, String) -> Unit,
    onDeleteExpense: (String) -> Unit
) {
    var showExpenseDialog by remember { mutableStateOf(false) }

    LazyColumn(
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        item {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                KpiMetricCard(
                    title = "Net Cash in Hand",
                    value = formatRupee(summary.netCashInHand),
                    subtitle = "Cash ${formatRupee(summary.totalCashCollected)} - Exp ${formatRupee(summary.totalCashExpenses)}",
                    icon = Icons.Default.AccountBalanceWallet,
                    accentColor = if (summary.netCashInHand >= 0) EmeraldTertiary else FlagHighRed,
                    modifier = Modifier.weight(1f)
                )
                KpiMetricCard(
                    title = "UPI + Card",
                    value = formatRupee(summary.totalUpiCollected + summary.totalCardCollected),
                    subtitle = "UPI ${formatRupee(summary.totalUpiCollected)} • Card ${formatRupee(summary.totalCardCollected)}",
                    icon = Icons.Default.CreditCard,
                    accentColor = ClinicalBlueSecondary,
                    modifier = Modifier.weight(1f)
                )
            }
        }

        item {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column {
                    Text("Daily Expenses (${expenses.size})", style = MaterialTheme.typography.titleLarge)
                    Text(
                        "Total Expenses: ${formatRupee(summary.totalAllExpenses)}",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
                if (canManage) {
                    Button(
                        onClick = { showExpenseDialog = true },
                        modifier = Modifier.testTag("cashbook_add_expense_button")
                    ) {
                        Icon(Icons.Default.Add, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(Modifier.width(4.dp))
                        Text("Log Expense")
                    }
                }
            }
        }

        if (expenses.isEmpty()) {
            item {
                Surface(
                    shape = RoundedCornerShape(14.dp),
                    color = MaterialTheme.colorScheme.surface,
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(
                        modifier = Modifier.padding(24.dp),
                        horizontalAlignment = Alignment.CenterHorizontally
                    ) {
                        Text("No expenses logged yet", style = MaterialTheme.typography.titleMedium)
                        Text(
                            "Log reagents, courier, or pantry expenses to track Net Cash in Hand.",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
            }
        } else {
            items(expenses, key = { it.id }) { exp ->
                Surface(
                    shape = RoundedCornerShape(14.dp),
                    color = MaterialTheme.colorScheme.surface,
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Row(
                        modifier = Modifier.padding(14.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(exp.title, style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold)
                            Text(
                                "${exp.category} • ${exp.paymentMode.label} • ${PrintAndShareHelper.formatDateTime(exp.timestamp)}",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                            if (exp.notes.isNotBlank()) {
                                Text(exp.notes, style = MaterialTheme.typography.bodySmall)
                            }
                        }
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Text(
                                "- ${formatRupee(exp.amount)}",
                                style = MaterialTheme.typography.titleMedium.copy(fontFamily = JetBrainsMonoFamily),
                                color = FlagHighRed,
                                fontWeight = FontWeight.Bold
                            )
                            if (canDelete) {
                                IconButton(onClick = { onDeleteExpense(exp.id) }) {
                                    Icon(Icons.Default.DeleteOutline, contentDescription = "Delete expense", tint = MaterialTheme.colorScheme.onSurfaceVariant)
                                }
                            }
                        }
                    }
                }
            }
        }
    }

    if (showExpenseDialog) {
        var title by remember { mutableStateOf("") }
        var category by remember { mutableStateOf("Reagents") }
        var amountText by remember { mutableStateOf("") }
        var mode by remember { mutableStateOf(PaymentMode.CASH) }
        var notes by remember { mutableStateOf("") }

        AlertDialog(
            onDismissRequest = { showExpenseDialog = false },
            title = { Text("Log Lab Expense") },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(value = title, onValueChange = { title = it }, label = { Text("Expense Title *") }, placeholder = { Text("e.g., Courier / Reagents") }, singleLine = true)
                    Row(
                        modifier = Modifier.horizontalScroll(rememberScrollState()),
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        listOf("Reagents", "Courier", "Tea / Office", "Utilities").forEach { cat ->
                            FilterChip(selected = category == cat, onClick = { category = cat }, label = { Text(cat) })
                        }
                    }
                    OutlinedTextField(
                        value = amountText,
                        onValueChange = { amountText = it.filter { ch -> ch.isDigit() || ch == '.' } },
                        label = { Text("Amount (₹) *") },
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                        singleLine = true
                    )
                    Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        PaymentMode.entries.forEach { pm ->
                            FilterChip(selected = mode == pm, onClick = { mode = pm }, label = { Text(pm.label) })
                        }
                    }
                    OutlinedTextField(value = notes, onValueChange = { notes = it }, label = { Text("Notes (optional)") }, singleLine = true)
                }
            },
            confirmButton = {
                Button(
                    onClick = {
                        val amt = amountText.toDoubleOrNull() ?: 0.0
                        if (title.isNotBlank() && amt > 0) {
                            onAddExpense(title, category, amt, mode, notes)
                            showExpenseDialog = false
                        }
                    }
                ) { Text("Save Expense") }
            },
            dismissButton = { TextButton(onClick = { showExpenseDialog = false }) { Text("Cancel") } }
        )
    }
}
