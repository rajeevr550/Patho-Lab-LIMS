package com.example.ui.screens

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.AutoFixHigh
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.Save
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import com.example.model.*
import com.example.ui.components.AbnormalFlagBadge
import com.example.ui.components.TubeTypeBadge
import com.example.ui.theme.*

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun TestResultEntryScreen(
    order: LabOrder,
    resolvedTests: List<TestDefinition>,
    existingResults: List<TestResultRecord>,
    onBack: () -> Unit,
    onSaveResults: (List<TestResultRecord>, Boolean) -> Unit,
    onOpenReport: () -> Unit,
    currentRole: StaffRole = StaffRole.ADMIN
) {
    BackHandler { onBack() }
    val canEdit = currentRole.canEnterResults

    val existingByTestId = remember(existingResults, order.id) {
        existingResults.filter { it.orderId == order.id }.associateBy { it.testId }
    }

    // State per testId
    val paramValuesState = remember(order.id, resolvedTests) {
        mutableStateMapOf<String, Map<String, String>>().apply {
            resolvedTests.forEach { test ->
                put(test.id, existingByTestId[test.id]?.parameterValues ?: emptyMap())
            }
        }
    }
    val overriddenState = remember(order.id, resolvedTests) {
        mutableStateMapOf<String, Set<String>>().apply {
            resolvedTests.forEach { test ->
                put(test.id, existingByTestId[test.id]?.overriddenParams?.toSet() ?: emptySet())
            }
        }
    }
    val notesState = remember(order.id, resolvedTests) {
        mutableStateMapOf<String, String>().apply {
            resolvedTests.forEach { test ->
                put(test.id, existingByTestId[test.id]?.notes ?: "")
            }
        }
    }

    fun buildRecords(): List<TestResultRecord> {
        val now = System.currentTimeMillis()
        return resolvedTests.map { test ->
            TestResultRecord(
                orderId = order.id,
                testId = test.id,
                testCode = test.code,
                testName = test.name,
                parameterValues = paramValuesState[test.id] ?: emptyMap(),
                overriddenParams = overriddenState[test.id]?.toList() ?: emptyList(),
                notes = notesState[test.id].orEmpty().trim(),
                updatedAt = now
            )
        }
    }

    Scaffold(
        topBar = {
            TopAppBar(
                title = {
                    Column {
                        Text("Result Entry • ${order.sampleId}", style = MaterialTheme.typography.titleMedium)
                        Text(
                            "${order.patientName} (${order.patientAge}Y / ${order.patientGender.label})",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                },
                navigationIcon = {
                    IconButton(onClick = onBack, modifier = Modifier.testTag("results_back_button")) {
                        Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Back")
                    }
                }
            )
        },
        bottomBar = {
            Surface(tonalElevation = 4.dp, shadowElevation = 8.dp) {
                if (canEdit) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .navigationBarsPadding()
                            .padding(12.dp),
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        OutlinedButton(
                            onClick = { onSaveResults(buildRecords(), false) },
                            modifier = Modifier.weight(1f).testTag("results_save_draft_button")
                        ) {
                            Icon(Icons.Default.Save, contentDescription = null, modifier = Modifier.size(18.dp))
                            Spacer(Modifier.width(6.dp))
                            Text("Save Draft")
                        }
                        Button(
                            onClick = { onSaveResults(buildRecords(), true) },
                            modifier = Modifier.weight(1.3f).testTag("results_mark_ready_button")
                        ) {
                            Icon(Icons.Default.CheckCircle, contentDescription = null, modifier = Modifier.size(18.dp))
                            Spacer(Modifier.width(6.dp))
                            Text("Save & Mark Ready", fontWeight = FontWeight.Bold)
                        }
                    }
                } else {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .navigationBarsPadding()
                            .padding(12.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = "View-only (${currentRole.label}): Pathologist/Admin edits results",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier.weight(1f)
                        )
                        Button(onClick = onOpenReport) {
                            Text("Open Report")
                        }
                    }
                }
            }
        }
    ) { padding ->
        LazyColumn(
            modifier = Modifier
                .fillMaxSize()
                .padding(padding),
            contentPadding = PaddingValues(16.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            item {
                Surface(
                    color = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.55f),
                    shape = RoundedCornerShape(12.dp),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Row(
                        modifier = Modifier.padding(12.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Icon(Icons.Default.AutoFixHigh, contentDescription = null, tint = MaterialTheme.colorScheme.primary)
                        Text(
                            text = "Age & Gender-specific ranges active. LFT, Lipid & CBC derived indices auto-calculate live and abnormal values flag in Red (High) or Blue (Low).",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onPrimaryContainer
                        )
                    }
                }
            }

            items(resolvedTests, key = { it.id }) { test ->
                val currentValues = paramValuesState[test.id] ?: emptyMap()
                val overridden = overriddenState[test.id] ?: emptySet()
                val notes = notesState[test.id].orEmpty()

                Surface(
                    shape = RoundedCornerShape(16.dp),
                    color = MaterialTheme.colorScheme.surface,
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(
                        modifier = Modifier.padding(14.dp),
                        verticalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text(test.name, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                                Text(
                                    "${test.code} • ${test.category}",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                            TubeTypeBadge(tubeType = test.tubeType)
                        }

                        HorizontalDivider()

                        test.parameters.forEach { param ->
                            val rawVal = currentValues[param.id].orEmpty()
                            val flag = param.evaluateFlag(rawVal, order.patientAge, order.patientGender)
                            val isAutoParam = LabAutoCalculator.isAutoCalculatedParam(test.code, param.id)
                            val isOverridden = param.id in overridden
                            val refText = param.formatReferenceInterval(order.patientAge, order.patientGender)

                            val valueColor = when (flag) {
                                AbnormalFlag.HIGH, AbnormalFlag.ABNORMAL_TEXT -> FlagHighRed
                                AbnormalFlag.LOW -> FlagLowBlue
                                AbnormalFlag.NORMAL -> MaterialTheme.colorScheme.onSurface
                            }

                            Column(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .background(
                                        when (flag) {
                                            AbnormalFlag.HIGH, AbnormalFlag.ABNORMAL_TEXT -> FlagHighBg.copy(alpha = 0.45f)
                                            AbnormalFlag.LOW -> FlagLowBg.copy(alpha = 0.45f)
                                            AbnormalFlag.NORMAL -> MaterialTheme.colorScheme.surface
                                        },
                                        shape = RoundedCornerShape(10.dp)
                                    )
                                    .padding(8.dp),
                                verticalArrangement = Arrangement.spacedBy(6.dp)
                            ) {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Column(modifier = Modifier.weight(1f)) {
                                        Row(
                                            verticalAlignment = Alignment.CenterVertically,
                                            horizontalArrangement = Arrangement.spacedBy(6.dp)
                                        ) {
                                            Text(
                                                text = param.name,
                                                style = MaterialTheme.typography.titleSmall,
                                                fontWeight = FontWeight.SemiBold
                                            )
                                            if (isAutoParam) {
                                                Surface(
                                                    color = if (isOverridden) WarningAmberBg else TealPrimaryContainer,
                                                    shape = RoundedCornerShape(6.dp)
                                                ) {
                                                    Text(
                                                        text = if (isOverridden) "MANUAL" else "AUTO",
                                                        style = MaterialTheme.typography.labelSmall,
                                                        color = if (isOverridden) WarningAmber else TealOnPrimaryContainer,
                                                        modifier = Modifier.padding(horizontal = 5.dp, vertical = 1.dp)
                                                    )
                                                }
                                            }
                                        }
                                        Text(
                                            text = "Ref: $refText ${param.unit}".trim(),
                                            style = MaterialTheme.typography.bodySmall,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant
                                        )
                                        if (param.autoFormulaHint != null) {
                                            Text(
                                                text = "Formula: ${param.autoFormulaHint}",
                                                style = MaterialTheme.typography.labelSmall,
                                                color = MaterialTheme.colorScheme.primary
                                            )
                                        }
                                    }
                                    AbnormalFlagBadge(flag = flag)
                                }

                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                                ) {
                                    OutlinedTextField(
                                        value = rawVal,
                                        readOnly = !canEdit,
                                        onValueChange = { newText ->
                                            if (!canEdit) return@OutlinedTextField
                                            val updatedMap = currentValues.toMutableMap().apply {
                                                put(param.id, newText)
                                            }
                                            val updatedOverrides = if (isAutoParam) {
                                                overridden + param.id
                                            } else {
                                                overridden
                                            }
                                            overriddenState[test.id] = updatedOverrides
                                            paramValuesState[test.id] = LabAutoCalculator.applyAutoCalculations(
                                                testCode = test.code,
                                                currentValues = updatedMap,
                                                overriddenParamIds = updatedOverrides
                                            )
                                        },
                                        placeholder = { Text(if (param.inputType == ParameterInputType.NUMERIC) "0.0" else "Enter finding") },
                                        suffix = {
                                            if (param.unit.isNotBlank() && param.unit != "-") {
                                                Text(param.unit, style = MaterialTheme.typography.labelSmall)
                                            }
                                        },
                                        textStyle = MaterialTheme.typography.bodyLarge.copy(
                                            fontFamily = if (param.inputType == ParameterInputType.NUMERIC) JetBrainsMonoFamily else InterFamily,
                                            fontWeight = if (flag != AbnormalFlag.NORMAL) FontWeight.Bold else FontWeight.Medium,
                                            color = valueColor
                                        ),
                                        keyboardOptions = KeyboardOptions(
                                            keyboardType = if (param.inputType == ParameterInputType.NUMERIC) KeyboardType.Decimal else KeyboardType.Text
                                        ),
                                        singleLine = true,
                                        modifier = Modifier
                                            .weight(1f)
                                            .testTag("param_input_${param.id}")
                                    )

                                    if (canEdit && isAutoParam && isOverridden) {
                                        IconButton(
                                            onClick = {
                                                val updatedOverrides = overridden - param.id
                                                overriddenState[test.id] = updatedOverrides
                                                paramValuesState[test.id] = LabAutoCalculator.applyAutoCalculations(
                                                    testCode = test.code,
                                                    currentValues = currentValues,
                                                    overriddenParamIds = updatedOverrides
                                                )
                                            }
                                        ) {
                                            Icon(Icons.Default.Refresh, contentDescription = "Reset to auto-calculated value")
                                        }
                                    }
                                }
                            }
                        }

                        OutlinedTextField(
                            value = notes,
                            readOnly = !canEdit,
                            onValueChange = { if (canEdit) notesState[test.id] = it },
                            label = { Text("Technician / Pathologist Note (${test.code})") },
                            placeholder = { Text("Optional clinical comment or morphology note...") },
                            minLines = 2,
                            modifier = Modifier.fillMaxWidth()
                        )
                    }
                }
            }

            if (order.status == SampleStatus.REPORT_READY || order.status == SampleStatus.DELIVERED) {
                item {
                    OutlinedButton(
                        onClick = onOpenReport,
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Text("Open A4 Report Preview")
                    }
                }
            }
        }
    }
}
