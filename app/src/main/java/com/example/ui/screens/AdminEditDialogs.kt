package com.example.ui.screens

import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import com.example.data.repository.RoomLimsRepository
import com.example.model.*
import com.example.ui.theme.FlagHighRed

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun AdminOrderEditDialog(
    order: LabOrder,
    branches: List<String>,
    doctors: List<Doctor>,
    onDismiss: () -> Unit,
    onSave: (LabOrder) -> Unit
) {
    var patientName by remember(order.id) { mutableStateOf(order.patientName) }
    var ageText by remember(order.id) { mutableStateOf(order.patientAge.toString()) }
    var gender by remember(order.id) { mutableStateOf(order.patientGender) }
    var mobile by remember(order.id) { mutableStateOf(order.patientMobile) }
    var selectedCenter by remember(order.id) { mutableStateOf(order.collectionCenter) }
    var collectionType by remember(order.id) { mutableStateOf(order.collectionType) }
    var selectedDoctorId by remember(order.id) { mutableStateOf(order.doctorId) }
    var status by remember(order.id) { mutableStateOf(order.status) }
    var discountType by remember(order.id) { mutableStateOf(order.discountType) }
    var discountText by remember(order.id) { mutableStateOf(order.discountValue.toString()) }
    var paidText by remember(order.id) { mutableStateOf(order.amountPaid.toString()) }
    var paymentMode by remember(order.id) { mutableStateOf(order.paymentMode) }

    val dVal = discountText.toDoubleOrNull()?.coerceAtLeast(0.0) ?: 0.0
    val discountAmount = when (discountType) {
        DiscountType.AMOUNT -> dVal.coerceAtMost(order.subtotal)
        DiscountType.PERCENT -> (order.subtotal * dVal.coerceIn(0.0, 100.0)) / 100.0
    }
    val netPayable = (order.subtotal - discountAmount).coerceAtLeast(0.0)
    val paidVal = (paidText.toDoubleOrNull() ?: 0.0).coerceIn(0.0, netPayable)
    val balanceVal = (netPayable - paidVal).coerceAtLeast(0.0)

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Edit Order ${order.sampleId}", fontWeight = FontWeight.Bold) },
        text = {
            Column(
                modifier = Modifier.verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                OutlinedTextField(
                    value = patientName,
                    onValueChange = { patientName = it },
                    label = { Text("Patient Name") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(
                        value = ageText,
                        onValueChange = { ageText = it.filter(Char::isDigit).take(3) },
                        label = { Text("Age") },
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                        singleLine = true,
                        modifier = Modifier.weight(1f)
                    )
                    OutlinedTextField(
                        value = mobile,
                        onValueChange = { mobile = it.filter(Char::isDigit).take(10) },
                        label = { Text("Mobile") },
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Phone),
                        singleLine = true,
                        modifier = Modifier.weight(1.4f)
                    )
                }

                Text("Gender", style = MaterialTheme.typography.labelMedium, fontWeight = FontWeight.SemiBold)
                FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    Gender.entries.forEach { g ->
                        FilterChip(
                            selected = gender == g,
                            onClick = { gender = g },
                            label = { Text(g.label) }
                        )
                    }
                }

                Text("Collection Branch", style = MaterialTheme.typography.labelMedium, fontWeight = FontWeight.SemiBold)
                FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    branches.forEach { b ->
                        FilterChip(
                            selected = selectedCenter == b,
                            onClick = { selectedCenter = b },
                            label = { Text(b) }
                        )
                    }
                }

                Text("Collection Type", style = MaterialTheme.typography.labelMedium, fontWeight = FontWeight.SemiBold)
                FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    CollectionType.entries.forEach { ct ->
                        FilterChip(
                            selected = collectionType == ct,
                            onClick = { collectionType = ct },
                            label = { Text(ct.label) }
                        )
                    }
                }

                Text("Referring Doctor", style = MaterialTheme.typography.labelMedium, fontWeight = FontWeight.SemiBold)
                FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    FilterChip(
                        selected = selectedDoctorId == null,
                        onClick = { selectedDoctorId = null },
                        label = { Text("Self / Walk-in") }
                    )
                    doctors.forEach { doc ->
                        FilterChip(
                            selected = selectedDoctorId == doc.id,
                            onClick = { selectedDoctorId = doc.id },
                            label = { Text(doc.name) }
                        )
                    }
                }

                Text("Sample Status", style = MaterialTheme.typography.labelMedium, fontWeight = FontWeight.SemiBold)
                FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    SampleStatus.entries.forEach { st ->
                        FilterChip(
                            selected = status == st,
                            onClick = { status = st },
                            label = { Text(st.label) }
                        )
                    }
                }

                HorizontalDivider()
                Text(
                    "Billing (Subtotal ₹${order.subtotal.toInt()} • Net ₹${netPayable.toInt()} • Due ₹${balanceVal.toInt()})",
                    style = MaterialTheme.typography.labelMedium,
                    fontWeight = FontWeight.Bold,
                    color = MaterialTheme.colorScheme.primary
                )
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(
                        value = discountText,
                        onValueChange = { discountText = it },
                        label = { Text("Discount (${discountType.symbol})") },
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                        singleLine = true,
                        modifier = Modifier.weight(1f)
                    )
                    OutlinedTextField(
                        value = paidText,
                        onValueChange = { paidText = it },
                        label = { Text("Paid (₹)") },
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                        singleLine = true,
                        modifier = Modifier.weight(1f)
                    )
                }
                Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    DiscountType.entries.forEach { dt ->
                        FilterChip(
                            selected = discountType == dt,
                            onClick = { discountType = dt },
                            label = { Text("Disc ${dt.symbol}") }
                        )
                    }
                }
                Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    PaymentMode.entries.forEach { pm ->
                        FilterChip(
                            selected = paymentMode == pm,
                            onClick = { paymentMode = pm },
                            label = { Text(pm.label) }
                        )
                    }
                }
            }
        },
        confirmButton = {
            Button(
                onClick = {
                    val doc = doctors.firstOrNull { it.id == selectedDoctorId }
                    val updatedTs = order.statusTimestamps.toMutableMap()
                    if (status != order.status) {
                        updatedTs[status.name] = System.currentTimeMillis()
                    }
                    onSave(
                        order.copy(
                            patientName = patientName.trim().ifBlank { order.patientName },
                            patientAge = ageText.toIntOrNull()?.coerceIn(0, 130) ?: order.patientAge,
                            patientGender = gender,
                            patientMobile = if (mobile.length >= 10) mobile else order.patientMobile,
                            doctorId = doc?.id,
                            doctorName = doc?.name ?: "Self / Direct Walk-in",
                            collectionCenter = selectedCenter.ifBlank { order.collectionCenter },
                            collectionType = collectionType,
                            status = status,
                            statusTimestamps = updatedTs,
                            discountType = discountType,
                            discountValue = dVal,
                            netPayable = netPayable,
                            amountPaid = paidVal,
                            balanceDue = balanceVal,
                            paymentMode = paymentMode,
                            updatedAt = System.currentTimeMillis()
                        )
                    )
                }
            ) { Text("Save Order") }
        },
        dismissButton = { TextButton(onClick = onDismiss) { Text("Cancel") } }
    )
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun AdminPatientEditDialog(
    existing: PatientRecord?,
    onDismiss: () -> Unit,
    onSave: (PatientRecord) -> Unit
) {
    var name by remember(existing?.id) { mutableStateOf(existing?.name ?: "") }
    var mobile by remember(existing?.id) { mutableStateOf(existing?.mobile ?: "") }
    var ageText by remember(existing?.id) { mutableStateOf(existing?.age?.toString() ?: "") }
    var gender by remember(existing?.id) { mutableStateOf(existing?.gender ?: Gender.MALE) }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(if (existing == null) "Add Patient" else "Edit Patient", fontWeight = FontWeight.Bold) },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                OutlinedTextField(
                    value = name,
                    onValueChange = { name = it },
                    label = { Text("Full Name *") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
                OutlinedTextField(
                    value = mobile,
                    onValueChange = { mobile = it.filter(Char::isDigit).take(10) },
                    label = { Text("10-Digit Mobile *") },
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Phone),
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
                OutlinedTextField(
                    value = ageText,
                    onValueChange = { ageText = it.filter(Char::isDigit).take(3) },
                    label = { Text("Age (Years) *") },
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
                FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    Gender.entries.forEach { g ->
                        FilterChip(selected = gender == g, onClick = { gender = g }, label = { Text(g.label) })
                    }
                }
            }
        },
        confirmButton = {
            Button(
                enabled = name.isNotBlank() && mobile.length == 10 && ageText.toIntOrNull() != null,
                onClick = {
                    onSave(
                        PatientRecord(
                            id = existing?.id ?: RoomLimsRepository.newId("pat"),
                            mobile = mobile,
                            name = name.trim(),
                            age = (ageText.toIntOrNull() ?: 0).coerceIn(0, 130),
                            gender = gender,
                            updatedAt = System.currentTimeMillis()
                        )
                    )
                }
            ) { Text("Save") }
        },
        dismissButton = { TextButton(onClick = onDismiss) { Text("Cancel") } }
    )
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun AdminTestEditDialog(
    existing: TestDefinition?,
    onDismiss: () -> Unit,
    onSave: (TestDefinition) -> Unit
) {
    var code by remember(existing?.id) { mutableStateOf(existing?.code ?: "") }
    var name by remember(existing?.id) { mutableStateOf(existing?.name ?: "") }
    var category by remember(existing?.id) { mutableStateOf(existing?.category ?: "Biochemistry") }
    var priceText by remember(existing?.id) { mutableStateOf(existing?.price?.toString() ?: "400") }
    var tubeType by remember(existing?.id) { mutableStateOf(existing?.tubeType ?: TubeType.SERUM) }
    var params by remember(existing?.id) { mutableStateOf(existing?.parameters ?: emptyList()) }

    var newParamName by remember { mutableStateOf("") }
    var newParamUnit by remember { mutableStateOf("") }
    var newMaleMin by remember { mutableStateOf("") }
    var newMaleMax by remember { mutableStateOf("") }
    var newFemaleMin by remember { mutableStateOf("") }
    var newFemaleMax by remember { mutableStateOf("") }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(if (existing == null) "Create Test" else "Edit Test & Parameters", fontWeight = FontWeight.Bold) },
        text = {
            Column(
                modifier = Modifier.verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(
                        value = code,
                        onValueChange = { code = it.uppercase().take(20) },
                        label = { Text("Code *") },
                        singleLine = true,
                        modifier = Modifier.weight(1f)
                    )
                    OutlinedTextField(
                        value = priceText,
                        onValueChange = { priceText = it },
                        label = { Text("Price ₹ *") },
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                        singleLine = true,
                        modifier = Modifier.weight(1f)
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
                    label = { Text("Department / Category") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
                FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    TubeType.entries.forEach { t ->
                        FilterChip(selected = tubeType == t, onClick = { tubeType = t }, label = { Text(t.label) })
                    }
                }

                HorizontalDivider()
                Text(
                    "Parameters & Normal Ranges (${params.size})",
                    style = MaterialTheme.typography.titleSmall,
                    fontWeight = FontWeight.Bold
                )
                params.forEachIndexed { idx, p ->
                    Surface(
                        shape = RoundedCornerShape(10.dp),
                        color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.5f),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text("${p.name} (${p.unit.ifBlank { "-" }})", style = MaterialTheme.typography.bodySmall, fontWeight = FontWeight.SemiBold)
                                Text(
                                    "M: ${p.formatReferenceInterval(30, Gender.MALE)} | F: ${p.formatReferenceInterval(30, Gender.FEMALE)}",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                            IconButton(onClick = { params = params.filterIndexed { i, _ -> i != idx } }) {
                                Icon(Icons.Default.Delete, contentDescription = "Remove parameter", tint = FlagHighRed)
                            }
                        }
                    }
                }

                OutlinedTextField(
                    value = newParamName,
                    onValueChange = { newParamName = it },
                    label = { Text("Add Parameter Name") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
                Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    OutlinedTextField(
                        value = newParamUnit,
                        onValueChange = { newParamUnit = it },
                        label = { Text("Unit") },
                        singleLine = true,
                        modifier = Modifier.weight(1f)
                    )
                    OutlinedTextField(
                        value = newMaleMin,
                        onValueChange = { newMaleMin = it },
                        label = { Text("M Min") },
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                        singleLine = true,
                        modifier = Modifier.weight(0.8f)
                    )
                    OutlinedTextField(
                        value = newMaleMax,
                        onValueChange = { newMaleMax = it },
                        label = { Text("M Max") },
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                        singleLine = true,
                        modifier = Modifier.weight(0.8f)
                    )
                }
                Row(
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    OutlinedTextField(
                        value = newFemaleMin,
                        onValueChange = { newFemaleMin = it },
                        label = { Text("F Min") },
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                        singleLine = true,
                        modifier = Modifier.weight(1f)
                    )
                    OutlinedTextField(
                        value = newFemaleMax,
                        onValueChange = { newFemaleMax = it },
                        label = { Text("F Max") },
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                        singleLine = true,
                        modifier = Modifier.weight(1f)
                    )
                    FilledTonalButton(
                        enabled = newParamName.isNotBlank(),
                        onClick = {
                            val mMin = newMaleMin.toDoubleOrNull()
                            val mMax = newMaleMax.toDoubleOrNull()
                            val fMin = newFemaleMin.toDoubleOrNull() ?: mMin
                            val fMax = newFemaleMax.toDoubleOrNull() ?: mMax
                            params = params + TestParameter(
                                id = RoomLimsRepository.newId("p"),
                                name = newParamName.trim(),
                                unit = newParamUnit.trim(),
                                inputType = if (mMin == null && mMax == null) ParameterInputType.TEXT else ParameterInputType.NUMERIC,
                                maleMin = mMin,
                                maleMax = mMax,
                                femaleMin = fMin,
                                femaleMax = fMax,
                                textReference = if (mMin == null && mMax == null) "Normal" else ""
                            )
                            newParamName = ""
                            newParamUnit = ""
                            newMaleMin = ""
                            newMaleMax = ""
                            newFemaleMin = ""
                            newFemaleMax = ""
                        }
                    ) {
                        Icon(Icons.Default.Add, contentDescription = null, modifier = Modifier.size(16.dp))
                        Text("Add")
                    }
                }
            }
        },
        confirmButton = {
            Button(
                enabled = code.isNotBlank() && name.isNotBlank(),
                onClick = {
                    onSave(
                        TestDefinition(
                            id = existing?.id ?: RoomLimsRepository.newId("tst"),
                            code = code.trim(),
                            name = name.trim(),
                            category = category.trim().ifBlank { "General" },
                            tubeType = tubeType,
                            price = (priceText.toDoubleOrNull() ?: 0.0).coerceAtLeast(0.0),
                            isPackage = existing?.isPackage ?: false,
                            includedTestIds = existing?.includedTestIds ?: emptyList(),
                            parameters = params
                        )
                    )
                }
            ) { Text("Save Test") }
        },
        dismissButton = { TextButton(onClick = onDismiss) { Text("Cancel") } }
    )
}

@Composable
fun AdminDoctorEditDialog(
    existing: Doctor?,
    onDismiss: () -> Unit,
    onSave: (Doctor) -> Unit
) {
    var name by remember(existing?.id) { mutableStateOf(existing?.name ?: "") }
    var degree by remember(existing?.id) { mutableStateOf(existing?.degree ?: "") }
    var clinic by remember(existing?.id) { mutableStateOf(existing?.clinicOrHospital ?: "") }
    var phone by remember(existing?.id) { mutableStateOf(existing?.phone ?: "") }
    var commType by remember(existing?.id) { mutableStateOf(existing?.commissionType ?: CommissionType.PERCENT) }
    var commVal by remember(existing?.id) { mutableStateOf(existing?.commissionValue?.toString() ?: "15") }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(if (existing == null) "Add Doctor" else "Edit Doctor & Commission", fontWeight = FontWeight.Bold) },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                OutlinedTextField(value = name, onValueChange = { name = it }, label = { Text("Doctor Name *") }, singleLine = true, modifier = Modifier.fillMaxWidth())
                OutlinedTextField(value = degree, onValueChange = { degree = it }, label = { Text("Degree") }, singleLine = true, modifier = Modifier.fillMaxWidth())
                OutlinedTextField(value = clinic, onValueChange = { clinic = it }, label = { Text("Clinic / Hospital") }, singleLine = true, modifier = Modifier.fillMaxWidth())
                OutlinedTextField(value = phone, onValueChange = { phone = it }, label = { Text("Phone") }, singleLine = true, modifier = Modifier.fillMaxWidth())
                Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    CommissionType.entries.forEach { ct ->
                        FilterChip(selected = commType == ct, onClick = { commType = ct }, label = { Text(ct.label) })
                    }
                }
                OutlinedTextField(
                    value = commVal,
                    onValueChange = { commVal = it },
                    label = { Text("Commission Value") },
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
            }
        },
        confirmButton = {
            Button(
                enabled = name.isNotBlank(),
                onClick = {
                    onSave(
                        Doctor(
                            id = existing?.id ?: RoomLimsRepository.newId("doc"),
                            name = name.trim(),
                            degree = degree.trim(),
                            clinicOrHospital = clinic.trim(),
                            phone = phone.trim(),
                            commissionType = commType,
                            commissionValue = (commVal.toDoubleOrNull() ?: 0.0).coerceAtLeast(0.0)
                        )
                    )
                }
            ) { Text("Save Doctor") }
        },
        dismissButton = { TextButton(onClick = onDismiss) { Text("Cancel") } }
    )
}

@Composable
fun AdminInventoryEditDialog(
    existing: InventoryItem?,
    onDismiss: () -> Unit,
    onSave: (InventoryItem) -> Unit
) {
    var name by remember(existing?.id) { mutableStateOf(existing?.name ?: "") }
    var category by remember(existing?.id) { mutableStateOf(existing?.category ?: "Consumables") }
    var unit by remember(existing?.id) { mutableStateOf(existing?.unit ?: "Pcs") }
    var stock by remember(existing?.id) { mutableStateOf(existing?.currentStock?.toString() ?: "50") }
    var threshold by remember(existing?.id) { mutableStateOf(existing?.minThreshold?.toString() ?: "10") }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(if (existing == null) "Add Stock Item" else "Edit Stock Item", fontWeight = FontWeight.Bold) },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                OutlinedTextField(value = name, onValueChange = { name = it }, label = { Text("Item Name *") }, singleLine = true, modifier = Modifier.fillMaxWidth())
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(value = category, onValueChange = { category = it }, label = { Text("Category") }, singleLine = true, modifier = Modifier.weight(1f))
                    OutlinedTextField(value = unit, onValueChange = { unit = it }, label = { Text("Unit") }, singleLine = true, modifier = Modifier.weight(0.7f))
                }
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(
                        value = stock,
                        onValueChange = { stock = it.filter(Char::isDigit) },
                        label = { Text("Current Stock") },
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                        singleLine = true,
                        modifier = Modifier.weight(1f)
                    )
                    OutlinedTextField(
                        value = threshold,
                        onValueChange = { threshold = it.filter(Char::isDigit) },
                        label = { Text("Low Stock Min") },
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                        singleLine = true,
                        modifier = Modifier.weight(1f)
                    )
                }
            }
        },
        confirmButton = {
            Button(
                enabled = name.isNotBlank(),
                onClick = {
                    onSave(
                        InventoryItem(
                            id = existing?.id ?: RoomLimsRepository.newId("inv"),
                            name = name.trim(),
                            category = category.trim().ifBlank { "Consumables" },
                            unit = unit.trim().ifBlank { "Units" },
                            currentStock = stock.toIntOrNull() ?: 0,
                            minThreshold = threshold.toIntOrNull() ?: 0,
                            lastUpdated = System.currentTimeMillis()
                        )
                    )
                }
            ) { Text("Save Stock") }
        },
        dismissButton = { TextButton(onClick = onDismiss) { Text("Cancel") } }
    )
}

@Composable
fun AdminExpenseEditDialog(
    existing: ExpenseRecord?,
    onDismiss: () -> Unit,
    onSave: (title: String, category: String, amount: Double, mode: PaymentMode, notes: String) -> Unit
) {
    var title by remember(existing?.id) { mutableStateOf(existing?.title ?: "") }
    var category by remember(existing?.id) { mutableStateOf(existing?.category ?: "Reagents") }
    var amount by remember(existing?.id) { mutableStateOf(existing?.amount?.toString() ?: "") }
    var mode by remember(existing?.id) { mutableStateOf(existing?.paymentMode ?: PaymentMode.CASH) }
    var notes by remember(existing?.id) { mutableStateOf(existing?.notes ?: "") }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(if (existing == null) "Add Expense" else "Edit Expense", fontWeight = FontWeight.Bold) },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                OutlinedTextField(value = title, onValueChange = { title = it }, label = { Text("Expense Title *") }, singleLine = true, modifier = Modifier.fillMaxWidth())
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(value = category, onValueChange = { category = it }, label = { Text("Category") }, singleLine = true, modifier = Modifier.weight(1f))
                    OutlinedTextField(
                        value = amount,
                        onValueChange = { amount = it },
                        label = { Text("Amount ₹ *") },
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                        singleLine = true,
                        modifier = Modifier.weight(1f)
                    )
                }
                Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    PaymentMode.entries.forEach { pm ->
                        FilterChip(selected = mode == pm, onClick = { mode = pm }, label = { Text(pm.label) })
                    }
                }
                OutlinedTextField(value = notes, onValueChange = { notes = it }, label = { Text("Notes") }, modifier = Modifier.fillMaxWidth())
            }
        },
        confirmButton = {
            Button(
                enabled = title.isNotBlank() && (amount.toDoubleOrNull() ?: 0.0) > 0.0,
                onClick = {
                    onSave(title.trim(), category.trim().ifBlank { "General" }, amount.toDoubleOrNull() ?: 0.0, mode, notes.trim())
                }
            ) { Text("Save Expense") }
        },
        dismissButton = { TextButton(onClick = onDismiss) { Text("Cancel") } }
    )
}
