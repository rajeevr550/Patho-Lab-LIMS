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
    var selectedCategory by remember { mutableStateOf("All") }
    var editingTest by remember { mutableStateOf<TestDefinition?>(null) }
    var showTestDialog by remember { mutableStateOf(false) }
    var editingPackage by remember { mutableStateOf<TestDefinition?>(null) }
    var showPackageDialog by remember { mutableStateOf(false) }

    val individualTests = remember(tests) { tests.filter { !it.isPackage } }
    val categories = remember(tests) { listOf("All") + tests.map { it.category }.distinct() }

    val filtered = remember(tests, search, selectedCategory) {
        val q = search.trim().lowercase()
        tests.filter { t ->
            val catOk = selectedCategory == "All" || t.category == selectedCategory
            val qOk = q.isEmpty() ||
                t.name.lowercase().contains(q) ||
                t.code.lowercase().contains(q) ||
                t.category.lowercase().contains(q)
            catOk && qOk
        }
    }
    val missingCatalogCount = remember(tests) {
        val ids = tests.map { it.id }.toSet()
        com.example.data.DefaultLabCatalog.advancedClinicalTemplates().count { it.id !in ids }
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
                    placeholder = { Text("Search tests (${tests.size} active)...") },
                    leadingIcon = { Icon(Icons.Default.Search, contentDescription = null) },
                    singleLine = true,
                    modifier = Modifier.weight(1f)
                )
                if (canEdit) {
                    FilledTonalButton(
                        onClick = {
                            editingPackage = null
                            showPackageDialog = true
                        },
                        contentPadding = PaddingValues(horizontal = 10.dp, vertical = 8.dp),
                        modifier = Modifier.testTag("test_master_add_package_button")
                    ) {
                        Icon(Icons.Default.Inventory2, contentDescription = null, modifier = Modifier.size(16.dp))
                        Spacer(Modifier.width(4.dp))
                        Text("Package")
                    }
                    Button(
                        onClick = {
                            editingTest = null
                            showTestDialog = true
                        },
                        contentPadding = PaddingValues(horizontal = 10.dp, vertical = 8.dp),
                        modifier = Modifier.testTag("test_master_add_button")
                    ) {
                        Icon(Icons.Default.Add, contentDescription = null, modifier = Modifier.size(16.dp))
                        Spacer(Modifier.width(4.dp))
                        Text("Test")
                    }
                }
            }
        }

        item {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                categories.forEach { cat ->
                    val count = if (cat == "All") tests.size else tests.count { it.category == cat }
                    FilterChip(
                        selected = selectedCategory == cat,
                        onClick = { selectedCategory = cat },
                        label = { Text("$cat ($count)") },
                        modifier = Modifier.testTag("ops_cat_chip_${cat.lowercase().replace(" ", "_")}")
                    )
                }
            }
        }

        if (canEdit && missingCatalogCount > 0) {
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
                                "Full 55+ Pathology Catalog Ready ($missingCatalogCount New)",
                                style = MaterialTheme.typography.titleSmall,
                                fontWeight = FontWeight.Bold,
                                color = TealOnPrimaryContainer
                            )
                            Text(
                                "Sync Cardiac, Coagulation, Hormones, Tumor Markers, Serology, Cultures, FNAC/Pap & 5 Health Packages.",
                                style = MaterialTheme.typography.bodySmall,
                                color = TealOnPrimaryContainer
                            )
                        }
                        Button(
                            onClick = onInstallClinicalTemplates,
                            modifier = Modifier.testTag("install_clinical_templates_button")
                        ) {
                            Text("Install All")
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
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(6.dp)
                            ) {
                                Text(test.name, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                                if (test.isPackage) {
                                    Surface(color = EmeraldContainer, shape = RoundedCornerShape(6.dp)) {
                                        Text(
                                            "PACKAGE",
                                            style = MaterialTheme.typography.labelSmall,
                                            fontWeight = FontWeight.Bold,
                                            color = EmeraldOnTertiaryContainer,
                                            modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp)
                                        )
                                    }
                                }
                            }
                            Text(
                                "${test.code} • ${test.category} • ${if (test.isPackage) "${test.includedTestIds.size} tests bundled" else "${test.parameters.size} parameters"}",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                            if (test.isPackage && test.includedTestIds.isNotEmpty()) {
                                val bundledCodes = test.includedTestIds.mapNotNull { cid ->
                                    tests.firstOrNull { it.id == cid }?.code
                                }
                                val regularSum = test.includedTestIds.sumOf { cid ->
                                    tests.firstOrNull { it.id == cid }?.price ?: 0.0
                                }
                                val savings = (regularSum - test.price).coerceAtLeast(0.0)
                                Text(
                                    text = buildString {
                                        append("Includes: ${bundledCodes.joinToString(" + ")}")
                                        if (savings > 0) append(" • Save ${formatRupee(savings)}")
                                    },
                                    style = MaterialTheme.typography.labelSmall,
                                    color = FlagNormalGreen
                                )
                            }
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
                                        if (test.isPackage) {
                                            editingPackage = test
                                            showPackageDialog = true
                                        } else {
                                            editingTest = test
                                            showTestDialog = true
                                        }
                                    },
                                    contentPadding = PaddingValues(horizontal = 12.dp, vertical = 4.dp)
                                ) {
                                    Text("Edit", style = MaterialTheme.typography.labelMedium)
                                }
                            }
                            if (canDelete) {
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

    if (showPackageDialog) {
        HealthPackageBuilderDialog(
            initial = editingPackage,
            availableTests = individualTests,
            onDismiss = { showPackageDialog = false },
            onSave = { pkg ->
                onUpsertTest(pkg)
                showPackageDialog = false
            }
        )
    }
}

@Composable
private fun HealthPackageBuilderDialog(
    initial: TestDefinition?,
    availableTests: List<TestDefinition>,
    onDismiss: () -> Unit,
    onSave: (TestDefinition) -> Unit
) {
    var code by remember { mutableStateOf(initial?.code ?: "PKG_WELLNESS") }
    var name by remember { mutableStateOf(initial?.name ?: "") }
    var priceText by remember { mutableStateOf((initial?.price ?: 999.0).toInt().toString()) }
    var selectedIds by remember { mutableStateOf(initial?.includedTestIds?.toSet() ?: emptySet()) }

    val regularTotal = remember(availableTests, selectedIds) {
        availableTests.filter { it.id in selectedIds }.sumOf { it.price }
    }
    val packagePrice = priceText.toDoubleOrNull() ?: 0.0
    val savings = (regularTotal - packagePrice).coerceAtLeast(0.0)
    val savingsPct = if (regularTotal > 0) ((savings / regularTotal) * 100).toInt() else 0

    fun applyPreset(presetCode: String, presetName: String, keywords: List<String>, suggestedDiscountPct: Double) {
        code = presetCode
        name = presetName
        val matched = availableTests.filter { t ->
            val hay = "${t.code} ${t.name}".lowercase()
            keywords.any { kw -> hay.contains(kw) }
        }.map { it.id }.toSet()
        selectedIds = matched
        val sum = availableTests.filter { it.id in matched }.sumOf { it.price }
        if (sum > 0) {
            val discounted = (sum * (1.0 - suggestedDiscountPct)).toInt()
            priceText = ((discounted / 50) * 50).coerceAtLeast(100).toString()
        }
    }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(if (initial == null) "Build Health Package" else "Edit Package: ${initial.code}") },
        text = {
            Column(
                modifier = Modifier.verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Text("1-Tap Package Presets", style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.primary)
                Row(
                    modifier = Modifier.horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    AssistChip(
                        onClick = { applyPreset("PKG_FEVER", "Comprehensive Fever Panel", listOf("cbc", "widal", "dengue", "malaria", "urine"), 0.20) },
                        label = { Text("Fever Panel") }
                    )
                    AssistChip(
                        onClick = { applyPreset("PKG_DIAB", "Diabetes Care Profile", listOf("fbs", "sugar", "hba1c", "lipid", "kft", "urine"), 0.25) },
                        label = { Text("Diabetes Profile") }
                    )
                    AssistChip(
                        onClick = { applyPreset("PKG_FULL", "Full Body Wellness Checkup", listOf("cbc", "lft", "kft", "lipid", "tft", "fbs", "hba1c", "urine"), 0.30) },
                        label = { Text("Full Body") }
                    )
                    AssistChip(
                        onClick = { applyPreset("PKG_ANC", "Antenatal (ANC) Profile", listOf("cbc", "blood_group", "fbs", "tft", "hbsag", "hiv", "vdrl", "urine"), 0.22) },
                        label = { Text("Antenatal") }
                    )
                    AssistChip(
                        onClick = { applyPreset("PKG_CARDIAC", "Cardiac Care Profile", listOf("cbc", "lipid", "cardiac", "crp", "hba1c", "elec"), 0.22) },
                        label = { Text("Cardiac Panel") }
                    )
                    AssistChip(
                        onClick = { applyPreset("PKG_ANEMIA", "Anemia Evaluation Profile", listOf("cbc", "retic", "iron", "ferritin", "vit_b12", "folate"), 0.22) },
                        label = { Text("Anemia Panel") }
                    )
                }

                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(
                        value = code,
                        onValueChange = { code = it.uppercase() },
                        label = { Text("Pkg Code *") },
                        singleLine = true,
                        modifier = Modifier.weight(0.45f)
                    )
                    OutlinedTextField(
                        value = priceText,
                        onValueChange = { priceText = it.filter { ch -> ch.isDigit() || ch == '.' } },
                        label = { Text("Flat Price (₹) *") },
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                        singleLine = true,
                        modifier = Modifier.weight(0.55f)
                    )
                }
                OutlinedTextField(
                    value = name,
                    onValueChange = { name = it },
                    label = { Text("Package Name *") },
                    placeholder = { Text("e.g. Executive Full Body Checkup") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )

                Surface(
                    shape = RoundedCornerShape(10.dp),
                    color = EmeraldContainer.copy(alpha = 0.5f),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Row(
                        modifier = Modifier.padding(10.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column {
                            Text(
                                "${selectedIds.size} Tests Selected",
                                style = MaterialTheme.typography.labelMedium,
                                fontWeight = FontWeight.Bold,
                                color = EmeraldOnTertiaryContainer
                            )
                            Text(
                                "Regular Total: ${formatRupee(regularTotal)}",
                                style = MaterialTheme.typography.bodySmall,
                                color = EmeraldOnTertiaryContainer
                            )
                        }
                        if (savings > 0) {
                            Text(
                                "Save ${formatRupee(savings)} ($savingsPct%)",
                                style = MaterialTheme.typography.labelLarge,
                                fontWeight = FontWeight.Bold,
                                color = FlagNormalGreen
                            )
                        }
                    }
                }

                Text("Select Bundled Tests", style = MaterialTheme.typography.labelMedium)
                availableTests.forEach { t ->
                    val checked = t.id in selectedIds
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            modifier = Modifier.weight(1f)
                        ) {
                            Checkbox(
                                checked = checked,
                                onCheckedChange = { isChecked ->
                                    selectedIds = if (isChecked) selectedIds + t.id else selectedIds - t.id
                                }
                            )
                            Column {
                                Text(t.name, style = MaterialTheme.typography.bodySmall, fontWeight = FontWeight.SemiBold)
                                Text("${t.code} • ${t.tubeType.label}", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                            }
                        }
                        Text(formatRupee(t.price), style = MaterialTheme.typography.labelMedium.copy(fontFamily = JetBrainsMonoFamily))
                    }
                }
            }
        },
        confirmButton = {
            Button(
                enabled = code.isNotBlank() && name.isNotBlank() && selectedIds.isNotEmpty(),
                onClick = {
                    val price = priceText.toDoubleOrNull() ?: 0.0
                    onSave(
                        TestDefinition(
                            id = initial?.id ?: RoomLimsRepository.newId("pkg"),
                            code = code.trim(),
                            name = name.trim(),
                            category = "Health Package",
                            tubeType = TubeType.SERUM,
                            price = price,
                            isPackage = true,
                            includedTestIds = selectedIds.toList(),
                            parameters = emptyList()
                        )
                    )
                },
                modifier = Modifier.testTag("save_health_package_button")
            ) { Text("Save Package") }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text("Cancel") }
        }
    )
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
