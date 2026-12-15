package com.example.ui.screens

import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import android.widget.Toast
import androidx.compose.foundation.horizontalScroll
import androidx.compose.material.icons.automirrored.filled.Logout
import androidx.compose.ui.Alignment
import com.example.model.ClinicalTemplatesStore
import com.example.model.LabSettings
import com.example.model.StaffRole
import com.example.model.WhatsAppLanguage
import com.example.model.WhatsAppTemplateType
import com.example.model.WhatsAppTemplatesConfig
import com.example.ui.theme.EmeraldContainer
import com.example.ui.theme.EmeraldOnTertiaryContainer
import com.example.ui.theme.FlagHighRed
import com.example.ui.theme.TealPrimary
import kotlinx.coroutines.launch

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun SettingsBackupScreen(
    settings: LabSettings,
    currentRole: StaffRole = StaffRole.ADMIN,
    currentUserEmail: String = "",
    onBack: () -> Unit,
    onSaveSettings: (LabSettings) -> Unit,
    onLoadDemoData: () -> Unit,
    onClearData: () -> Unit,
    onExportJson: suspend () -> String,
    onImportJson: (String) -> Unit,
    onOpenStaffRoles: () -> Unit = {},
    onSwitchWorkspace: () -> Unit = {},
    onSignOut: () -> Unit = {}
) {
    BackHandler { onBack() }
    val isAdmin = currentRole.canManageStaffAndSettings

    val context = LocalContext.current
    val scope = rememberCoroutineScope()

    var labName by remember(settings) { mutableStateOf(settings.labName) }
    var address by remember(settings) { mutableStateOf(settings.address) }
    var phone by remember(settings) { mutableStateOf(settings.phone) }
    var regNo by remember(settings) { mutableStateOf(settings.registrationNo) }
    var center by remember(settings) { mutableStateOf(settings.defaultCollectionCenter) }
    var branchesList by remember(settings) { mutableStateOf(settings.effectiveBranches()) }
    var newBranchText by remember { mutableStateOf("") }
    var pathologistName by remember(settings) { mutableStateOf(settings.pathologistName) }
    var pathologistDegree by remember(settings) { mutableStateOf(settings.pathologistDegree) }
    var technicianName by remember(settings) { mutableStateOf(settings.technicianName) }
    var showClearConfirm by remember { mutableStateOf(false) }

    var waConfig by remember { mutableStateOf(ClinicalTemplatesStore.loadWhatsAppTemplates(context)) }
    var selectedWaType by remember { mutableStateOf(WhatsAppTemplateType.RECEIPT) }

    val exportLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.CreateDocument("application/json")
    ) { uri ->
        if (uri != null) {
            scope.launch {
                val json = onExportJson()
                context.contentResolver.openOutputStream(uri)?.use { out ->
                    out.write(json.toByteArray(Charsets.UTF_8))
                }
            }
        }
    }

    val importLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.OpenDocument()
    ) { uri ->
        if (uri != null) {
            scope.launch {
                val json = context.contentResolver.openInputStream(uri)?.bufferedReader()?.use { it.readText() }
                if (!json.isNullOrBlank()) {
                    onImportJson(json)
                }
            }
        }
    }

    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text("Lab Branding, Settings & Backup") },
                navigationIcon = {
                    IconButton(onClick = onBack, modifier = Modifier.testTag("settings_back_button")) {
                        Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Back")
                    }
                }
            )
        }
    ) { padding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(padding)
                .verticalScroll(rememberScrollState())
                .padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            // Cloud Workspace & Staff Roles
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
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text("Cloud Workspace & Staff Roles", style = MaterialTheme.typography.titleMedium, color = MaterialTheme.colorScheme.primary)
                            if (currentUserEmail.isNotBlank()) {
                                Text(currentUserEmail, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                            }
                        }
                        StaffRoleBadge(role = currentRole)
                    }
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        Button(
                            onClick = onOpenStaffRoles,
                            modifier = Modifier.weight(1f).testTag("settings_open_team_button")
                        ) {
                            Icon(Icons.Default.Group, contentDescription = null, modifier = Modifier.size(18.dp))
                            Spacer(Modifier.width(6.dp))
                            Text("Team & Roles")
                        }
                        OutlinedButton(
                            onClick = onSwitchWorkspace,
                            modifier = Modifier.weight(1f).testTag("settings_switch_lab_button")
                        ) {
                            Icon(Icons.Default.SwapHoriz, contentDescription = null, modifier = Modifier.size(18.dp))
                            Spacer(Modifier.width(6.dp))
                            Text("Switch Lab")
                        }
                    }
                    OutlinedButton(
                        onClick = onSignOut,
                        colors = ButtonDefaults.outlinedButtonColors(contentColor = FlagHighRed),
                        border = BorderStroke(1.dp, FlagHighRed.copy(alpha = 0.5f)),
                        modifier = Modifier.fillMaxWidth().testTag("settings_sign_out_button")
                    ) {
                        Icon(Icons.AutoMirrored.Filled.Logout, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(Modifier.width(6.dp))
                        Text("Sign Out")
                    }
                }
            }

            // Lab Branding & Signatories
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
                    Text("Lab Profile & Report Letterhead", style = MaterialTheme.typography.titleMedium, color = MaterialTheme.colorScheme.primary)
                    if (!isAdmin) {
                        Text(
                            text = "View-only (${currentRole.label}): Only Lab Admin can edit letterhead & signatories.",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                    OutlinedTextField(value = labName, readOnly = !isAdmin, onValueChange = { if (isAdmin) labName = it }, label = { Text("Lab Name") }, singleLine = true, modifier = Modifier.fillMaxWidth().testTag("settings_lab_name"))
                    OutlinedTextField(value = address, readOnly = !isAdmin, onValueChange = { if (isAdmin) address = it }, label = { Text("Address") }, modifier = Modifier.fillMaxWidth())
                    OutlinedTextField(value = phone, readOnly = !isAdmin, onValueChange = { if (isAdmin) phone = it }, label = { Text("Phone Number") }, singleLine = true, modifier = Modifier.fillMaxWidth())
                    OutlinedTextField(value = regNo, readOnly = !isAdmin, onValueChange = { if (isAdmin) regNo = it }, label = { Text("Registration / NABL No.") }, singleLine = true, modifier = Modifier.fillMaxWidth())
                    OutlinedTextField(value = center, readOnly = !isAdmin, onValueChange = { if (isAdmin) center = it }, label = { Text("Default Collection Center / Branch") }, singleLine = true, modifier = Modifier.fillMaxWidth())

                    Text("Multi-Branch Collection Centers (${branchesList.size})", style = MaterialTheme.typography.titleSmall)
                    Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                        branchesList.forEach { branch ->
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                                    modifier = Modifier.weight(1f)
                                ) {
                                    Icon(Icons.Default.Apartment, contentDescription = null, tint = TealPrimary, modifier = Modifier.size(16.dp))
                                    Text(branch, style = MaterialTheme.typography.bodyMedium)
                                }
                                if (isAdmin && !branch.equals(center.trim(), ignoreCase = true) && branchesList.size > 1) {
                                    IconButton(
                                        onClick = { branchesList = branchesList.filterNot { it == branch } },
                                        modifier = Modifier.size(32.dp)
                                    ) {
                                        Icon(Icons.Default.Close, contentDescription = "Remove branch", tint = FlagHighRed, modifier = Modifier.size(16.dp))
                                    }
                                }
                            }
                        }
                        if (isAdmin) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(8.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                OutlinedTextField(
                                    value = newBranchText,
                                    onValueChange = { newBranchText = it },
                                    label = { Text("Add Branch / Collection Point") },
                                    placeholder = { Text("e.g. City Hospital Counter") },
                                    singleLine = true,
                                    modifier = Modifier.weight(1f).testTag("settings_new_branch_input")
                                )
                                FilledTonalButton(
                                    onClick = {
                                        val clean = newBranchText.trim()
                                        if (clean.isNotBlank()) {
                                            branchesList = (branchesList + clean).distinct()
                                            newBranchText = ""
                                        }
                                    },
                                    enabled = newBranchText.isNotBlank(),
                                    modifier = Modifier.testTag("settings_add_branch_button")
                                ) {
                                    Text("Add")
                                }
                            }
                        }
                    }

                    HorizontalDivider(modifier = Modifier.padding(vertical = 4.dp))
                    Text("Report Signatories", style = MaterialTheme.typography.titleSmall)
                    OutlinedTextField(value = pathologistName, readOnly = !isAdmin, onValueChange = { if (isAdmin) pathologistName = it }, label = { Text("MD Pathologist Name") }, singleLine = true, modifier = Modifier.fillMaxWidth())
                    OutlinedTextField(value = pathologistDegree, readOnly = !isAdmin, onValueChange = { if (isAdmin) pathologistDegree = it }, label = { Text("Pathologist Qualification & Reg.") }, singleLine = true, modifier = Modifier.fillMaxWidth())
                    OutlinedTextField(value = technicianName, readOnly = !isAdmin, onValueChange = { if (isAdmin) technicianName = it }, label = { Text("Lab Technician Name") }, singleLine = true, modifier = Modifier.fillMaxWidth())

                    if (isAdmin) {
                        Button(
                            onClick = {
                                val cleanCenter = center.trim().ifBlank { "Main Center" }
                                val mergedBranches = (listOf(cleanCenter) + branchesList).map { it.trim() }.filter { it.isNotBlank() }.distinct()
                                onSaveSettings(
                                    LabSettings(
                                        id = 1,
                                        labName = labName.trim().ifBlank { "Diagnostic & Pathology Center" },
                                        address = address.trim(),
                                        phone = phone.trim(),
                                        registrationNo = regNo.trim(),
                                        defaultCollectionCenter = cleanCenter,
                                        branches = mergedBranches,
                                        pathologistName = pathologistName.trim(),
                                        pathologistDegree = pathologistDegree.trim(),
                                        technicianName = technicianName.trim()
                                    )
                                )
                            },
                            modifier = Modifier.fillMaxWidth().testTag("settings_save_button")
                        ) {
                            Icon(Icons.Default.Save, contentDescription = null, modifier = Modifier.size(18.dp))
                            Spacer(Modifier.width(6.dp))
                            Text("Save Lab Settings", fontWeight = FontWeight.Bold)
                        }
                    }
                }
            }

            // Customizable WhatsApp Templates (Hindi / English)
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
                    Text(
                        text = "WhatsApp Templates (Hindi / English)",
                        style = MaterialTheme.typography.titleMedium,
                        color = MaterialTheme.colorScheme.primary
                    )
                    Text(
                        text = "Customize Receipt, Report Ready, Sample Recollection, Due Reminder & Fasting messages in Hindi or English.",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        WhatsAppLanguage.entries.forEach { lang ->
                            val isSelected = waConfig.language == lang
                            FilledTonalButton(
                                onClick = {
                                    waConfig = WhatsAppTemplatesConfig.forLanguage(lang)
                                    ClinicalTemplatesStore.saveWhatsAppTemplates(context, waConfig)
                                    Toast.makeText(context, "Loaded ${lang.label} WhatsApp templates", Toast.LENGTH_SHORT).show()
                                },
                                colors = if (isSelected) ButtonDefaults.filledTonalButtonColors(
                                    containerColor = EmeraldContainer,
                                    contentColor = EmeraldOnTertiaryContainer
                                ) else ButtonDefaults.filledTonalButtonColors(),
                                modifier = Modifier.weight(1f).testTag("wa_lang_${lang.code}")
                            ) {
                                Text(
                                    text = if (isSelected) "✓ ${lang.label}" else lang.label,
                                    fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Medium
                                )
                            }
                        }
                    }

                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .horizontalScroll(rememberScrollState()),
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        WhatsAppTemplateType.entries.forEach { type ->
                            FilterChip(
                                selected = selectedWaType == type,
                                onClick = { selectedWaType = type },
                                label = { Text(type.label) },
                                modifier = Modifier.testTag("wa_tpl_tab_${type.key}")
                            )
                        }
                    }

                    OutlinedTextField(
                        value = waConfig.get(selectedWaType),
                        onValueChange = { updated ->
                            waConfig = waConfig.withTemplate(selectedWaType, updated)
                        },
                        label = { Text("Template: ${selectedWaType.label}") },
                        minLines = 5,
                        maxLines = 10,
                        modifier = Modifier.fillMaxWidth().testTag("wa_template_editor")
                    )

                    Text(
                        text = "Variables: {labName}, {patientName}, {sampleId}, {branch}, {tests}, {netBill}, {paid}, {due}, {summary}, {reason}, {phone}",
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )

                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        OutlinedButton(
                            onClick = {
                                val defVal = WhatsAppTemplatesConfig.defaultTemplate(selectedWaType, waConfig.language)
                                waConfig = waConfig.withTemplate(selectedWaType, defVal)
                                ClinicalTemplatesStore.saveWhatsAppTemplates(context, waConfig)
                                Toast.makeText(context, "Reset ${selectedWaType.label} template", Toast.LENGTH_SHORT).show()
                            },
                            modifier = Modifier.weight(1f)
                        ) {
                            Text("Reset")
                        }
                        Button(
                            onClick = {
                                ClinicalTemplatesStore.saveWhatsAppTemplates(context, waConfig)
                                Toast.makeText(context, "WhatsApp templates saved!", Toast.LENGTH_SHORT).show()
                            },
                            modifier = Modifier.weight(1.4f).testTag("wa_templates_save_button")
                        ) {
                            Icon(Icons.Default.Save, contentDescription = null, modifier = Modifier.size(18.dp))
                            Spacer(Modifier.width(6.dp))
                            Text("Save Templates", fontWeight = FontWeight.Bold)
                        }
                    }
                }
            }

            // Data Backup & Demo Data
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
                    Text("Database Backup & Demo Tools", style = MaterialTheme.typography.titleMedium, color = MaterialTheme.colorScheme.primary)
                    Text(
                        "Export your full database (patients, orders, test results, doctors, inventory & expenses) as a JSON file, or restore anytime.",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Button(
                            onClick = { exportLauncher.launch("patholab_lims_backup.json") },
                            modifier = Modifier.weight(1f).testTag("backup_export_button")
                        ) {
                            Icon(Icons.Default.FileUpload, contentDescription = null, modifier = Modifier.size(18.dp))
                            Spacer(Modifier.width(6.dp))
                            Text("Export JSON")
                        }
                        if (isAdmin) {
                            OutlinedButton(
                                onClick = { importLauncher.launch(arrayOf("application/json", "*/*")) },
                                modifier = Modifier.weight(1f).testTag("backup_import_button")
                            ) {
                                Icon(Icons.Default.FileDownload, contentDescription = null, modifier = Modifier.size(18.dp))
                                Spacer(Modifier.width(6.dp))
                                Text("Import JSON")
                            }
                        }
                    }

                    if (isAdmin) {
                        HorizontalDivider(modifier = Modifier.padding(vertical = 4.dp))

                        FilledTonalButton(
                            onClick = onLoadDemoData,
                            modifier = Modifier.fillMaxWidth().testTag("settings_load_demo_button")
                        ) {
                            Icon(Icons.Default.AutoAwesome, contentDescription = null, modifier = Modifier.size(18.dp))
                            Spacer(Modifier.width(6.dp))
                            Text("Load Demo Data (Test All Modules)")
                        }

                        OutlinedButton(
                            onClick = { showClearConfirm = true },
                            colors = ButtonDefaults.outlinedButtonColors(contentColor = FlagHighRed),
                            border = BorderStroke(1.dp, FlagHighRed.copy(alpha = 0.5f)),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Icon(Icons.Default.DeleteSweep, contentDescription = null, modifier = Modifier.size(18.dp))
                            Spacer(Modifier.width(6.dp))
                            Text("Clear Orders & Transactions")
                        }
                    }
                }
            }
        }
    }

    if (showClearConfirm) {
        AlertDialog(
            onDismissRequest = { showClearConfirm = false },
            title = { Text("Clear Transactional Data?") },
            text = { Text("This deletes all registered patients, orders, test results, and expenses. Your Test Master & Lab Settings will remain intact.") },
            confirmButton = {
                Button(
                    onClick = {
                        onClearData()
                        showClearConfirm = false
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = FlagHighRed)
                ) { Text("Clear All") }
            },
            dismissButton = {
                TextButton(onClick = { showClearConfirm = false }) { Text("Cancel") }
            }
        )
    }
}
