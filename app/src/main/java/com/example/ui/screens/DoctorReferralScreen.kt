package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import com.example.data.repository.RoomLimsRepository
import com.example.model.*
import com.example.ui.components.KpiMetricCard
import com.example.ui.components.formatRupee
import com.example.ui.theme.*
import com.example.ui.viewmodel.DoctorLedgerSummary
import com.example.util.PrintAndShareHelper

@Composable
fun DoctorReferralScreen(
    ledgers: List<DoctorLedgerSummary>,
    settlements: List<DoctorSettlement>,
    onUpsertDoctor: (Doctor) -> Unit,
    onDeleteDoctor: (String) -> Unit,
    onRecordSettlement: (String, Double, String) -> Unit,
    currentRole: StaffRole = StaffRole.ADMIN,
    modifier: Modifier = Modifier
) {
    var editingDoctor by remember { mutableStateOf<Doctor?>(null) }
    var showDoctorDialog by remember { mutableStateOf(false) }
    var settlingLedger by remember { mutableStateOf<DoctorLedgerSummary?>(null) }

    val totalCommissionEarned = remember(ledgers) { ledgers.sumOf { it.commissionEarned } }
    val totalPendingPayout = remember(ledgers) { ledgers.sumOf { it.pendingSettlement } }

    LazyColumn(
        modifier = modifier.fillMaxSize(),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        item {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text("Doctor Referral & Ledger", style = MaterialTheme.typography.headlineMedium)
                    Text(
                        "Track referrals, commission % / fixed rates & settlements",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
                if (currentRole.canManageDoctors) {
                    Button(
                        onClick = {
                            editingDoctor = null
                            showDoctorDialog = true
                        },
                        modifier = Modifier.testTag("doctors_add_button")
                    ) {
                        Icon(Icons.Default.Add, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(Modifier.width(4.dp))
                        Text("Add Doctor")
                    }
                }
            }
        }

        item {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                KpiMetricCard(
                    title = "Commission Earned",
                    value = formatRupee(totalCommissionEarned),
                    subtitle = "${ledgers.count { it.totalPatients > 0 }} active doctors",
                    icon = Icons.Default.MedicalServices,
                    accentColor = ClinicalBlueSecondary,
                    modifier = Modifier.weight(1f)
                )
                KpiMetricCard(
                    title = "Pending Payout",
                    value = formatRupee(totalPendingPayout),
                    subtitle = "Unsettled commission",
                    icon = Icons.Default.Payments,
                    accentColor = if (totalPendingPayout > 0) WarningAmber else FlagNormalGreen,
                    modifier = Modifier.weight(1f)
                )
            }
        }

        items(ledgers, key = { it.doctor.id }) { item ->
            val doc = item.doctor
            val isSettled = item.pendingSettlement <= 0.0
            Surface(
                shape = RoundedCornerShape(16.dp),
                color = MaterialTheme.colorScheme.surface,
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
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
                            Text(doc.name, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                            Text(
                                "${doc.degree} • ${doc.clinicOrHospital}",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                            Text(
                                text = when (doc.commissionType) {
                                    CommissionType.PERCENT -> "Rate: ${doc.commissionValue.toInt()}% of bill"
                                    CommissionType.FIXED -> "Rate: ₹${doc.commissionValue.toInt()} fixed/patient"
                                },
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.primary
                            )
                        }
                        Surface(
                            shape = RoundedCornerShape(999.dp),
                            color = if (isSettled) FlagNormalBg else WarningAmberBg
                        ) {
                            Text(
                                text = if (isSettled) "SETTLED" else "UNPAID: ${formatRupee(item.pendingSettlement)}",
                                color = if (isSettled) FlagNormalGreen else WarningAmber,
                                style = MaterialTheme.typography.labelSmall,
                                fontWeight = FontWeight.Bold,
                                modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp)
                            )
                        }
                    }

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        LedgerStat("Referrals", "${item.totalPatients} pts")
                        LedgerStat("Billing", formatRupee(item.totalBilling))
                        LedgerStat("Earned", formatRupee(item.commissionEarned))
                        LedgerStat("Paid", formatRupee(item.commissionPaid))
                    }

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        if (item.pendingSettlement > 0 && currentRole.canSettleCommissions) {
                            Button(
                                onClick = { settlingLedger = item },
                                contentPadding = PaddingValues(horizontal = 12.dp, vertical = 6.dp),
                                modifier = Modifier.testTag("settle_doctor_${doc.id}")
                            ) {
                                Icon(Icons.Default.Payments, contentDescription = null, modifier = Modifier.size(16.dp))
                                Spacer(Modifier.width(4.dp))
                                Text("Settle Payout", style = MaterialTheme.typography.labelMedium)
                            }
                        }
                        if (currentRole.canManageDoctors) {
                            OutlinedButton(
                                onClick = {
                                    editingDoctor = doc
                                    showDoctorDialog = true
                                },
                                contentPadding = PaddingValues(horizontal = 12.dp, vertical = 6.dp)
                            ) {
                                Text("Edit", style = MaterialTheme.typography.labelMedium)
                            }
                        }
                        if (doc.id != "doc_self" && currentRole.canDeleteMasterRecords) {
                            TextButton(
                                onClick = { onDeleteDoctor(doc.id) },
                                colors = ButtonDefaults.textButtonColors(contentColor = FlagHighRed),
                                contentPadding = PaddingValues(horizontal = 10.dp, vertical = 6.dp)
                            ) {
                                Text("Remove", style = MaterialTheme.typography.labelMedium)
                            }
                        }
                    }
                }
            }
        }

        if (settlements.isNotEmpty()) {
            item {
                Text("Recent Commission Settlements", style = MaterialTheme.typography.titleMedium)
            }
            items(settlements.take(8), key = { it.id }) { s ->
                val docName = ledgers.firstOrNull { it.doctor.id == s.doctorId }?.doctor?.name ?: "Doctor"
                Surface(
                    shape = RoundedCornerShape(12.dp),
                    color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.45f),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Row(
                        modifier = Modifier.padding(12.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(docName, style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.SemiBold)
                            Text(
                                "${PrintAndShareHelper.formatDateTime(s.settledAt)} • ${s.note.ifBlank { "Commission payout" }}",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                        Text(
                            formatRupee(s.amount),
                            style = MaterialTheme.typography.titleSmall.copy(fontFamily = JetBrainsMonoFamily),
                            color = FlagNormalGreen,
                            fontWeight = FontWeight.Bold
                        )
                    }
                }
            }
        }
    }

    if (showDoctorDialog) {
        DoctorFormDialog(
            initial = editingDoctor,
            onDismiss = { showDoctorDialog = false },
            onSave = { doc ->
                onUpsertDoctor(doc)
                showDoctorDialog = false
            }
        )
    }

    settlingLedger?.let { ledger ->
        SettlementDialog(
            ledger = ledger,
            onDismiss = { settlingLedger = null },
            onConfirm = { amt, note ->
                onRecordSettlement(ledger.doctor.id, amt, note)
                settlingLedger = null
            }
        )
    }
}

@Composable
private fun LedgerStat(label: String, value: String) {
    Column {
        Text(label, style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
        Text(value, style = MaterialTheme.typography.titleSmall.copy(fontFamily = JetBrainsMonoFamily), fontWeight = FontWeight.SemiBold)
    }
}

@Composable
private fun DoctorFormDialog(
    initial: Doctor?,
    onDismiss: () -> Unit,
    onSave: (Doctor) -> Unit
) {
    var name by remember { mutableStateOf(initial?.name ?: "") }
    var degree by remember { mutableStateOf(initial?.degree ?: "MBBS, MD") }
    var clinic by remember { mutableStateOf(initial?.clinicOrHospital ?: "") }
    var phone by remember { mutableStateOf(initial?.phone ?: "") }
    var commType by remember { mutableStateOf(initial?.commissionType ?: CommissionType.PERCENT) }
    var commVal by remember { mutableStateOf((initial?.commissionValue ?: 15.0).toInt().toString()) }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(if (initial == null) "Add Referring Doctor" else "Edit Doctor") },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                OutlinedTextField(
                    value = name,
                    onValueChange = { name = it },
                    label = { Text("Doctor Name *") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
                OutlinedTextField(
                    value = degree,
                    onValueChange = { degree = it },
                    label = { Text("Degree") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
                OutlinedTextField(
                    value = clinic,
                    onValueChange = { clinic = it },
                    label = { Text("Clinic / Hospital") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
                OutlinedTextField(
                    value = phone,
                    onValueChange = { phone = it.filter { ch -> ch.isDigit() }.take(10) },
                    label = { Text("Phone") },
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Phone),
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    CommissionType.entries.forEach { ct ->
                        FilterChip(
                            selected = commType == ct,
                            onClick = { commType = ct },
                            label = { Text(ct.label) }
                        )
                    }
                }
                OutlinedTextField(
                    value = commVal,
                    onValueChange = { commVal = it.filter { ch -> ch.isDigit() || ch == '.' } },
                    label = { Text(if (commType == CommissionType.PERCENT) "Commission %" else "Fixed ₹/Patient") },
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
            }
        },
        confirmButton = {
            Button(
                onClick = {
                    if (name.isNotBlank()) {
                        onSave(
                            Doctor(
                                id = initial?.id ?: RoomLimsRepository.newId("doc"),
                                name = name.trim(),
                                degree = degree.trim(),
                                clinicOrHospital = clinic.trim(),
                                phone = phone.trim(),
                                commissionType = commType,
                                commissionValue = commVal.toDoubleOrNull() ?: 0.0
                            )
                        )
                    }
                }
            ) { Text("Save") }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text("Cancel") }
        }
    )
}

@Composable
private fun SettlementDialog(
    ledger: DoctorLedgerSummary,
    onDismiss: () -> Unit,
    onConfirm: (Double, String) -> Unit
) {
    var amountText by remember { mutableStateOf(ledger.pendingSettlement.toInt().toString()) }
    var note by remember { mutableStateOf("Monthly settlement") }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Settle Commission") },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Text(ledger.doctor.name, fontWeight = FontWeight.Bold)
                Text("Pending Commission: ${formatRupee(ledger.pendingSettlement)}", color = WarningAmber)
                OutlinedTextField(
                    value = amountText,
                    onValueChange = { amountText = it.filter { ch -> ch.isDigit() || ch == '.' } },
                    label = { Text("Amount Paid (₹)") },
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
                OutlinedTextField(
                    value = note,
                    onValueChange = { note = it },
                    label = { Text("Payment Note (UPI / Cash)") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
            }
        },
        confirmButton = {
            Button(
                onClick = {
                    val amt = amountText.toDoubleOrNull() ?: 0.0
                    if (amt > 0) onConfirm(amt, note)
                }
            ) { Text("Mark Paid") }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text("Cancel") }
        }
    )
}
