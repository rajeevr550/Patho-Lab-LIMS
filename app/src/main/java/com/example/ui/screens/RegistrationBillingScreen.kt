package com.example.ui.screens

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.rememberScrollState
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
import com.example.ui.components.TubeTypeBadge
import com.example.ui.components.formatRupee
import com.example.ui.theme.*

@OptIn(ExperimentalLayoutApi::class, ExperimentalMaterial3Api::class)
@Composable
fun RegistrationBillingScreen(
    settings: LabSettings,
    doctors: List<Doctor>,
    tests: List<TestDefinition>,
    onLookupMobile: (String, (PatientRecord?) -> Unit) -> Unit,
    onAddDoctor: (Doctor) -> Unit,
    onSubmitOrder: (
        patientName: String,
        age: Int,
        gender: Gender,
        mobile: String,
        doctor: Doctor?,
        collectionCenter: String,
        collectionType: CollectionType,
        selectedTests: List<TestDefinition>,
        discountType: DiscountType,
        discountValue: Double,
        amountPaid: Double,
        paymentMode: PaymentMode
    ) -> Unit,
    currentRole: StaffRole = StaffRole.ADMIN,
    availableBranches: List<String> = settings.effectiveBranches(),
    selectedBranchFilter: String? = null,
    onSubmitCampOrder: ((
        patientName: String,
        age: Int,
        gender: Gender,
        mobile: String,
        doctor: Doctor?,
        collectionCenter: String,
        collectionType: CollectionType,
        selectedTests: List<TestDefinition>,
        discountType: DiscountType,
        discountValue: Double,
        amountPaid: Double,
        paymentMode: PaymentMode
    ) -> Unit)? = null,
    modifier: Modifier = Modifier
) {
    if (!currentRole.canRegisterAndBill) {
        Box(
            modifier = modifier.fillMaxSize().padding(24.dp),
            contentAlignment = Alignment.Center
        ) {
            Surface(
                shape = RoundedCornerShape(16.dp),
                color = MaterialTheme.colorScheme.surface,
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                modifier = Modifier.widthIn(max = 420.dp).fillMaxWidth()
            ) {
                Column(
                    modifier = Modifier.padding(24.dp),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Icon(Icons.Default.Lock, contentDescription = null, tint = WarningAmber, modifier = Modifier.size(40.dp))
                    Text("Reception / Admin Only", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                    Text(
                        text = "Your active role (${currentRole.label}) does not permit patient registration or billing. Ask a lab Admin to update your role if needed.",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }
        }
        return
    }

    var mobile by remember { mutableStateOf("") }
    var returningFound by remember { mutableStateOf(false) }
    var patientName by remember { mutableStateOf("") }
    var ageText by remember { mutableStateOf("") }
    var gender by remember { mutableStateOf(Gender.MALE) }
    var selectedDoctor by remember(doctors) { mutableStateOf(doctors.firstOrNull()) }
    var doctorExpanded by remember { mutableStateOf(false) }
    var showAddDoctorDialog by remember { mutableStateOf(false) }

    var collectionCenter by remember(settings.defaultCollectionCenter, selectedBranchFilter) {
        mutableStateOf(selectedBranchFilter ?: settings.defaultCollectionCenter)
    }
    var collectionType by remember { mutableStateOf(CollectionType.WALK_IN) }

    var testSearch by remember { mutableStateOf("") }
    var selectedCategory by remember { mutableStateOf("All") }
    var selectedTestIds by remember { mutableStateOf(setOf<String>()) }

    var discountType by remember { mutableStateOf(DiscountType.AMOUNT) }
    var discountText by remember { mutableStateOf("0") }
    var amountPaidText by remember { mutableStateOf("") }
    var userEditedPaid by remember { mutableStateOf(false) }
    var paymentMode by remember { mutableStateOf(PaymentMode.CASH) }
    var validationError by remember { mutableStateOf<String?>(null) }

    // Health Camp Bulk Mode state
    var campModeEnabled by remember { mutableStateOf(false) }
    var campName by remember { mutableStateOf("Community Health Camp") }
    var freeCampMode by remember { mutableStateOf(false) }
    var campCount by remember { mutableIntStateOf(0) }
    var campTotalBilled by remember { mutableDoubleStateOf(0.0) }
    var lastCampSavedName by remember { mutableStateOf<String?>(null) }

    val selectedTestsList = remember(tests, selectedTestIds) {
        tests.filter { it.id in selectedTestIds }
    }
    val subtotal = remember(selectedTestsList) { selectedTestsList.sumOf { it.price } }
    val discountRaw = discountText.toDoubleOrNull() ?: 0.0
    val discountAmount = remember(subtotal, discountType, discountRaw) {
        when (discountType) {
            DiscountType.AMOUNT -> discountRaw.coerceIn(0.0, subtotal)
            DiscountType.PERCENT -> (subtotal * discountRaw.coerceIn(0.0, 100.0)) / 100.0
        }
    }
    val netPayable = (subtotal - discountAmount).coerceAtLeast(0.0)

    LaunchedEffect(netPayable, userEditedPaid) {
        if (!userEditedPaid) {
            amountPaidText = if (netPayable > 0) netPayable.toInt().toString() else ""
        }
    }

    val amountPaid = (amountPaidText.toDoubleOrNull() ?: 0.0).coerceIn(0.0, netPayable)
    val balanceDue = (netPayable - amountPaid).coerceAtLeast(0.0)

    val testCategories = remember(tests) {
        val cats = tests.map { it.category }.distinct()
        listOf("All") + cats
    }

    val filteredTests = remember(tests, testSearch, selectedCategory) {
        val q = testSearch.trim().lowercase()
        tests.filter { test ->
            val catOk = selectedCategory == "All" || test.category == selectedCategory
            val qOk = q.isEmpty() ||
                test.name.lowercase().contains(q) ||
                test.code.lowercase().contains(q) ||
                test.category.lowercase().contains(q)
            catOk && qOk
        }
    }

    LazyColumn(
        modifier = modifier.fillMaxSize(),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        item {
            Text(
                text = "Patient Registration & Billing",
                style = MaterialTheme.typography.headlineMedium
            )
            Text(
                text = "Type a 10-digit mobile number to auto-fill returning patients.",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }

        // Health Camp Fast Bulk Billing Banner
        item {
            Surface(
                shape = RoundedCornerShape(16.dp),
                color = if (campModeEnabled) EmeraldContainer.copy(alpha = 0.65f) else MaterialTheme.colorScheme.surface,
                border = BorderStroke(
                    width = if (campModeEnabled) 1.5.dp else 1.dp,
                    color = if (campModeEnabled) FlagNormalGreen else MaterialTheme.colorScheme.outlineVariant
                ),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(
                    modifier = Modifier.padding(14.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                            modifier = Modifier.weight(1f)
                        ) {
                            Icon(
                                Icons.Default.Campaign,
                                contentDescription = null,
                                tint = if (campModeEnabled) FlagNormalGreen else MaterialTheme.colorScheme.primary
                            )
                            Column {
                                Text(
                                    "Health Camp Mode (Fast Bulk Entry)",
                                    style = MaterialTheme.typography.titleSmall,
                                    fontWeight = FontWeight.Bold
                                )
                                Text(
                                    if (campModeEnabled) "Package/Tests stay locked — save & immediately enter next patient"
                                    else "Turn ON for medical camps, corporate drives & rapid bulk registration",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                        }
                        Switch(
                            checked = campModeEnabled,
                            onCheckedChange = { enabled ->
                                campModeEnabled = enabled
                                if (enabled) {
                                    collectionCenter = "Camp: ${campName.trim().ifBlank { "Health Camp" }}"
                                } else {
                                    collectionCenter = selectedBranchFilter ?: settings.defaultCollectionCenter
                                    freeCampMode = false
                                }
                            },
                            modifier = Modifier.testTag("reg_camp_mode_switch")
                        )
                    }

                    AnimatedVisibility(visible = campModeEnabled) {
                        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                            OutlinedTextField(
                                value = campName,
                                onValueChange = {
                                    campName = it
                                    collectionCenter = "Camp: ${it.trim().ifBlank { "Health Camp" }}"
                                },
                                label = { Text("Camp Name / Venue") },
                                singleLine = true,
                                modifier = Modifier.fillMaxWidth().testTag("reg_camp_name_input")
                            )
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                FilterChip(
                                    selected = freeCampMode,
                                    onClick = {
                                        freeCampMode = !freeCampMode
                                        if (freeCampMode) {
                                            discountType = DiscountType.PERCENT
                                            discountText = "100"
                                            userEditedPaid = false
                                        } else {
                                            discountType = DiscountType.AMOUNT
                                            discountText = "0"
                                            userEditedPaid = false
                                        }
                                    },
                                    leadingIcon = { Icon(Icons.Default.VolunteerActivism, contentDescription = null, modifier = Modifier.size(16.dp)) },
                                    label = { Text("Free / Sponsored Camp (100% Off)") }
                                )
                                Surface(
                                    color = MaterialTheme.colorScheme.surface,
                                    shape = RoundedCornerShape(999.dp),
                                    border = BorderStroke(1.dp, FlagNormalGreen)
                                ) {
                                    Text(
                                        text = "Camp: $campCount pts • ${formatRupee(campTotalBilled)}",
                                        style = MaterialTheme.typography.labelSmall,
                                        fontWeight = FontWeight.Bold,
                                        color = FlagNormalGreen,
                                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp)
                                    )
                                }
                            }
                            if (lastCampSavedName != null) {
                                Text(
                                    text = "✓ Saved: $lastCampSavedName — ready for next patient!",
                                    style = MaterialTheme.typography.labelMedium,
                                    fontWeight = FontWeight.SemiBold,
                                    color = FlagNormalGreen
                                )
                            }
                        }
                    }
                }
            }
        }

        // Patient Demographics Section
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
                    Text("1. Patient Details", style = MaterialTheme.typography.titleMedium, color = MaterialTheme.colorScheme.primary)

                    OutlinedTextField(
                        value = mobile,
                        onValueChange = { input ->
                            val digits = input.filter { it.isDigit() }.take(10)
                            mobile = digits
                            if (digits.length == 10) {
                                onLookupMobile(digits) { found ->
                                    if (found != null) {
                                        returningFound = true
                                        patientName = found.name
                                        ageText = found.age.toString()
                                        gender = found.gender
                                    } else {
                                        returningFound = false
                                    }
                                }
                            } else {
                                returningFound = false
                            }
                        },
                        label = { Text("Mobile Number (10-digit) *") },
                        leadingIcon = { Icon(Icons.Default.PhoneAndroid, contentDescription = null) },
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Phone),
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth().testTag("reg_mobile_input")
                    )

                    AnimatedVisibility(visible = returningFound) {
                        Surface(
                            color = FlagNormalBg,
                            shape = RoundedCornerShape(10.dp),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Row(
                                modifier = Modifier.padding(10.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                Icon(Icons.Default.VerifiedUser, contentDescription = null, tint = FlagNormalGreen, modifier = Modifier.size(18.dp))
                                Text(
                                    text = "Returning patient auto-filled from lab records",
                                    color = FlagNormalGreen,
                                    style = MaterialTheme.typography.labelMedium,
                                    fontWeight = FontWeight.SemiBold
                                )
                            }
                        }
                    }

                    OutlinedTextField(
                        value = patientName,
                        onValueChange = { patientName = it },
                        label = { Text("Patient Full Name *") },
                        leadingIcon = { Icon(Icons.Default.Person, contentDescription = null) },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth().testTag("reg_name_input")
                    )

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(12.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        OutlinedTextField(
                            value = ageText,
                            onValueChange = { ageText = it.filter { ch -> ch.isDigit() }.take(3) },
                            label = { Text("Age (Yrs) *") },
                            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                            singleLine = true,
                            modifier = Modifier.weight(0.38f).testTag("reg_age_input")
                        )
                        Column(modifier = Modifier.weight(0.62f)) {
                            Text("Gender", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                            Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                Gender.entries.forEach { g ->
                                    FilterChip(
                                        selected = gender == g,
                                        onClick = { gender = g },
                                        label = { Text(g.label, style = MaterialTheme.typography.labelMedium) }
                                    )
                                }
                            }
                        }
                    }

                    // Referring Doctor + Add New Doctor
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        ExposedDropdownMenuBox(
                            expanded = doctorExpanded,
                            onExpandedChange = { doctorExpanded = !doctorExpanded },
                            modifier = Modifier.weight(1f)
                        ) {
                            OutlinedTextField(
                                value = selectedDoctor?.name ?: "Select Referring Doctor",
                                onValueChange = {},
                                readOnly = true,
                                label = { Text("Referring Doctor") },
                                trailingIcon = { ExposedDropdownMenuDefaults.TrailingIcon(expanded = doctorExpanded) },
                                modifier = Modifier
                                    .menuAnchor(MenuAnchorType.PrimaryNotEditable)
                                    .fillMaxWidth()
                            )
                            ExposedDropdownMenu(
                                expanded = doctorExpanded,
                                onDismissRequest = { doctorExpanded = false }
                            ) {
                                doctors.forEach { doc ->
                                    DropdownMenuItem(
                                        text = {
                                            Column {
                                                Text(doc.name, fontWeight = FontWeight.Medium)
                                                if (doc.clinicOrHospital.isNotBlank()) {
                                                    Text(doc.clinicOrHospital, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                                                }
                                            }
                                        },
                                        onClick = {
                                            selectedDoctor = doc
                                            doctorExpanded = false
                                        }
                                    )
                                }
                            }
                        }
                        FilledTonalIconButton(
                            onClick = { showAddDoctorDialog = true },
                            modifier = Modifier.size(52.dp).testTag("reg_add_doctor_button")
                        ) {
                            Icon(Icons.Default.PersonAddAlt1, contentDescription = "Add new referring doctor")
                        }
                    }

                    if (availableBranches.isNotEmpty()) {
                        Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                            Text("Select Branch / Collection Center", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                            Row(
                                modifier = Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()),
                                horizontalArrangement = Arrangement.spacedBy(6.dp)
                            ) {
                                availableBranches.forEach { branch ->
                                    FilterChip(
                                        selected = collectionCenter.equals(branch, ignoreCase = true),
                                        onClick = { collectionCenter = branch },
                                        label = { Text(branch, style = MaterialTheme.typography.labelMedium) }
                                    )
                                }
                            }
                        }
                    }

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(12.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        OutlinedTextField(
                            value = collectionCenter,
                            onValueChange = { collectionCenter = it },
                            label = { Text("Collection Center / Branch") },
                            singleLine = true,
                            modifier = Modifier.weight(1f)
                        )
                    }

                    Column {
                        Text("Sample Collection Type", style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
                        Spacer(Modifier.height(4.dp))
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            CollectionType.entries.forEach { ct ->
                                FilterChip(
                                    selected = collectionType == ct,
                                    onClick = { collectionType = ct },
                                    leadingIcon = {
                                        Icon(
                                            if (ct == CollectionType.WALK_IN) Icons.Default.LocalHospital else Icons.Default.Home,
                                            contentDescription = null,
                                            modifier = Modifier.size(16.dp)
                                        )
                                    },
                                    label = { Text(ct.label) }
                                )
                            }
                        }
                    }
                }
            }
        }

        // Test & Health Package Picker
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
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text("2. Select Tests & Packages", style = MaterialTheme.typography.titleMedium, color = MaterialTheme.colorScheme.primary)
                        if (selectedTestIds.isNotEmpty()) {
                            TextButton(onClick = { selectedTestIds = emptySet() }) {
                                Text("Clear (${selectedTestIds.size})")
                            }
                        }
                    }

                    OutlinedTextField(
                        value = testSearch,
                        onValueChange = { testSearch = it },
                        placeholder = { Text("Search CBC, Troponin, AMH, Thyroid, Full Body...") },
                        leadingIcon = { Icon(Icons.Default.Search, contentDescription = null) },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth().testTag("reg_test_search_input")
                    )

                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .horizontalScroll(rememberScrollState()),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        testCategories.forEach { cat ->
                            val count = if (cat == "All") tests.size else tests.count { it.category == cat }
                            FilterChip(
                                selected = selectedCategory == cat,
                                onClick = { selectedCategory = cat },
                                label = { Text("$cat ($count)") },
                                modifier = Modifier.testTag("reg_cat_chip_${cat.lowercase().replace(" ", "_")}")
                            )
                        }
                    }

                    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        filteredTests.forEach { test ->
                            val isSelected = test.id in selectedTestIds
                            Surface(
                                shape = RoundedCornerShape(12.dp),
                                color = if (isSelected) MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.55f)
                                else MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.35f),
                                border = BorderStroke(
                                    width = if (isSelected) 1.5.dp else 1.dp,
                                    color = if (isSelected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.outlineVariant
                                ),
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clickable {
                                        selectedTestIds = if (isSelected) selectedTestIds - test.id else selectedTestIds + test.id
                                    }
                            ) {
                                Row(
                                    modifier = Modifier.padding(12.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                                ) {
                                    Checkbox(
                                        checked = isSelected,
                                        onCheckedChange = { checked ->
                                            selectedTestIds = if (checked) selectedTestIds + test.id else selectedTestIds - test.id
                                        }
                                    )
                                    Column(modifier = Modifier.weight(1f)) {
                                        Row(
                                            verticalAlignment = Alignment.CenterVertically,
                                            horizontalArrangement = Arrangement.spacedBy(6.dp)
                                        ) {
                                            Text(
                                                text = test.name,
                                                style = MaterialTheme.typography.titleSmall,
                                                fontWeight = FontWeight.SemiBold
                                            )
                                            if (test.isPackage) {
                                                Surface(
                                                    color = EmeraldContainer,
                                                    shape = RoundedCornerShape(6.dp)
                                                ) {
                                                    Text(
                                                        "PKG • ${test.includedTestIds.size} TESTS",
                                                        style = MaterialTheme.typography.labelSmall,
                                                        color = EmeraldOnTertiaryContainer,
                                                        modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp)
                                                    )
                                                }
                                            }
                                        }
                                        Spacer(Modifier.height(3.dp))
                                        Row(
                                            verticalAlignment = Alignment.CenterVertically,
                                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                                        ) {
                                            Text(
                                                text = "${test.code} • ${test.category}",
                                                style = MaterialTheme.typography.bodySmall,
                                                color = MaterialTheme.colorScheme.onSurfaceVariant
                                            )
                                            TubeTypeBadge(tubeType = test.tubeType)
                                        }
                                        if (test.isPackage && test.includedTestIds.isNotEmpty()) {
                                            val regularSum = test.includedTestIds.sumOf { cid ->
                                                tests.firstOrNull { it.id == cid }?.price ?: 0.0
                                            }
                                            val savings = (regularSum - test.price).coerceAtLeast(0.0)
                                            if (savings > 0) {
                                                Text(
                                                    text = "Save ${formatRupee(savings)} vs individual MRP",
                                                    style = MaterialTheme.typography.labelSmall,
                                                    color = FlagNormalGreen
                                                )
                                            }
                                        }
                                    }
                                    Text(
                                        text = formatRupee(test.price),
                                        style = MaterialTheme.typography.titleMedium.copy(
                                            fontFamily = JetBrainsMonoFamily,
                                            fontWeight = FontWeight.Bold
                                        ),
                                        color = MaterialTheme.colorScheme.primary
                                    )
                                }
                            }
                        }
                    }
                }
            }
        }

        // Billing Section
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
                    Text("3. Billing & Payment", style = MaterialTheme.typography.titleMedium, color = MaterialTheme.colorScheme.primary)

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Text("Subtotal (${selectedTestsList.size} items)", style = MaterialTheme.typography.bodyMedium)
                        Text(
                            formatRupee(subtotal),
                            style = MaterialTheme.typography.titleMedium.copy(fontFamily = JetBrainsMonoFamily)
                        )
                    }

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(10.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        OutlinedTextField(
                            value = discountText,
                            onValueChange = { discountText = it.filter { ch -> ch.isDigit() || ch == '.' } },
                            label = { Text("Discount (${discountType.symbol})") },
                            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                            singleLine = true,
                            modifier = Modifier.weight(1f)
                        )
                        Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                            DiscountType.entries.forEach { dt ->
                                FilterChip(
                                    selected = discountType == dt,
                                    onClick = { discountType = dt },
                                    label = { Text(dt.symbol) }
                                )
                            }
                        }
                    }

                    HorizontalDivider()

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text("Net Payable", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                        Text(
                            formatRupee(netPayable),
                            style = MaterialTheme.typography.headlineSmall.copy(
                                fontFamily = JetBrainsMonoFamily,
                                fontWeight = FontWeight.Bold
                            ),
                            color = MaterialTheme.colorScheme.primary
                        )
                    }

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(10.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        OutlinedTextField(
                            value = amountPaidText,
                            onValueChange = {
                                userEditedPaid = true
                                amountPaidText = it.filter { ch -> ch.isDigit() || ch == '.' }
                            },
                            label = { Text("Amount Paid (₹)") },
                            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                            singleLine = true,
                            modifier = Modifier.weight(1f)
                        )
                        FilledTonalButton(
                            onClick = {
                                userEditedPaid = false
                                amountPaidText = netPayable.toInt().toString()
                            }
                        ) { Text("Full Paid") }
                    }

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Text("Balance Due", style = MaterialTheme.typography.bodyMedium)
                        Text(
                            formatRupee(balanceDue),
                            style = MaterialTheme.typography.titleMedium.copy(
                                fontFamily = JetBrainsMonoFamily,
                                fontWeight = FontWeight.Bold
                            ),
                            color = if (balanceDue > 0) FlagHighRed else FlagNormalGreen
                        )
                    }

                    Column {
                        Text("Payment Mode", style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
                        Spacer(Modifier.height(4.dp))
                        FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            PaymentMode.entries.forEach { pm ->
                                FilterChip(
                                    selected = paymentMode == pm,
                                    onClick = { paymentMode = pm },
                                    label = { Text(pm.label) }
                                )
                            }
                        }
                    }

                    if (validationError != null) {
                        Text(
                            text = validationError!!,
                            color = FlagHighRed,
                            style = MaterialTheme.typography.bodySmall,
                            fontWeight = FontWeight.SemiBold
                        )
                    }

                    Button(
                        onClick = {
                            val ageInt = ageText.toIntOrNull()
                            when {
                                mobile.length != 10 -> validationError = "Enter a valid 10-digit mobile number."
                                patientName.isBlank() -> validationError = "Enter patient's full name."
                                ageInt == null || ageInt !in 0..120 -> validationError = "Enter valid patient age (0-120)."
                                selectedTestsList.isEmpty() -> validationError = "Select at least one test or package."
                                else -> {
                                    validationError = null
                                    val effectiveCenter = if (campModeEnabled) {
                                        "Camp: ${campName.trim().ifBlank { "Health Camp" }}"
                                    } else collectionCenter
                                    if (campModeEnabled && onSubmitCampOrder != null) {
                                        val savedName = patientName.trim()
                                        onSubmitCampOrder(
                                            savedName,
                                            ageInt,
                                            gender,
                                            mobile,
                                            selectedDoctor,
                                            effectiveCenter,
                                            collectionType,
                                            selectedTestsList,
                                            discountType,
                                            discountRaw,
                                            amountPaid,
                                            paymentMode
                                        )
                                        campCount += 1
                                        campTotalBilled += netPayable
                                        lastCampSavedName = savedName
                                        mobile = ""
                                        patientName = ""
                                        ageText = ""
                                        returningFound = false
                                        userEditedPaid = false
                                    } else {
                                        onSubmitOrder(
                                            patientName.trim(),
                                            ageInt,
                                            gender,
                                            mobile,
                                            selectedDoctor,
                                            effectiveCenter,
                                            collectionType,
                                            selectedTestsList,
                                            discountType,
                                            discountRaw,
                                            amountPaid,
                                            paymentMode
                                        )
                                    }
                                }
                            }
                        },
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(52.dp)
                            .testTag(if (campModeEnabled) "reg_submit_camp_button" else "reg_submit_order_button")
                    ) {
                        Icon(
                            if (campModeEnabled) Icons.Default.FastForward else Icons.Default.CheckCircle,
                            contentDescription = null
                        )
                        Spacer(Modifier.width(8.dp))
                        Text(
                            if (campModeEnabled) "Save & Next Camp Patient (#${campCount + 1})"
                            else "Generate Sample ID & Bill Receipt",
                            fontWeight = FontWeight.Bold
                        )
                    }
                }
            }
        }
    }

    if (showAddDoctorDialog) {
        QuickAddDoctorDialog(
            onDismiss = { showAddDoctorDialog = false },
            onSave = { newDoc ->
                onAddDoctor(newDoc)
                selectedDoctor = newDoc
                showAddDoctorDialog = false
            }
        )
    }
}

@Composable
private fun QuickAddDoctorDialog(
    onDismiss: () -> Unit,
    onSave: (Doctor) -> Unit
) {
    var name by remember { mutableStateOf("") }
    var degree by remember { mutableStateOf("MBBS, MD") }
    var clinic by remember { mutableStateOf("") }
    var phone by remember { mutableStateOf("") }
    var commType by remember { mutableStateOf(CommissionType.PERCENT) }
    var commVal by remember { mutableStateOf("15") }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Add Referring Doctor") },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                OutlinedTextField(
                    value = name,
                    onValueChange = { name = it },
                    label = { Text("Doctor Name *") },
                    placeholder = { Text("Dr. Amit Verma") },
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
                    label = { Text(if (commType == CommissionType.PERCENT) "Commission %" else "Fixed ₹ per patient") },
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
                                id = RoomLimsRepository.newId("doc"),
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
            ) { Text("Add Doctor") }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text("Cancel") }
        }
    )
}
