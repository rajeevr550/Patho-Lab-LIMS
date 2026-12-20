package com.example.ui.viewmodel

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.data.remote.FirestoreLimsRepository
import com.example.data.remote.WorkspaceAuthRepository
import com.example.data.repository.RoomLimsRepository
import com.example.model.*
import com.google.firebase.firestore.FirebaseFirestoreException
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.flow.*
import kotlinx.coroutines.launch
import java.util.Calendar

data class DashboardKpis(
    val todayPatientsCount: Int = 0,
    val totalRevenue: Double = 0.0,
    val pendingDues: Double = 0.0,
    val samplesCollectedCount: Int = 0,
    val reportsReadyCount: Int = 0
)

data class DoctorLedgerSummary(
    val doctor: Doctor,
    val totalPatients: Int,
    val totalBilling: Double,
    val commissionEarned: Double,
    val commissionPaid: Double,
    val pendingSettlement: Double
)

data class CashbookSummary(
    val totalCashCollected: Double = 0.0,
    val totalUpiCollected: Double = 0.0,
    val totalCardCollected: Double = 0.0,
    val totalCashExpenses: Double = 0.0,
    val totalAllExpenses: Double = 0.0,
    val netCashInHand: Double = 0.0
)

class LimsViewModel(
    private val repository: FirestoreLimsRepository,
    @Suppress("unused") private val workspaceRepo: WorkspaceAuthRepository,
    val currentUserId: String,
    val currentUserEmail: String
) : ViewModel() {

    private val _syncError = MutableStateFlow<String?>(null)
    val syncError: StateFlow<String?> = _syncError.asStateFlow()

    private val _selectedBranchFilter = MutableStateFlow<String?>(null)
    val selectedBranchFilter: StateFlow<String?> = _selectedBranchFilter.asStateFlow()

    private val _toastMessage = MutableSharedFlow<String>(extraBufferCapacity = 8)
    val toastMessage: SharedFlow<String> = _toastMessage.asSharedFlow()

    private fun <T> Flow<T>.unwrapFirestore(initial: T): StateFlow<T> = this
        .onEach { _syncError.value = null }
        .catch { error ->
            val firestoreError = generateSequence(error) { it.cause }
                .filterIsInstance<FirebaseFirestoreException>()
                .firstOrNull()
            if (firestoreError == null && error is CancellationException) throw error
            _syncError.value = firestoreError?.localizedMessage
                ?: error.localizedMessage
                ?: "Cloud Firestore sync interrupted."
            emit(initial)
        }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), initial)

    val workspace: StateFlow<LabWorkspace?> = repository.workspaceFlow
        .unwrapFirestore(null)

    val staffMembers: StateFlow<List<StaffMember>> = repository.staffFlow
        .unwrapFirestore(emptyList())

    val sentInvites: StateFlow<List<LabInvite>> = repository.sentInvitesFlow
        .unwrapFirestore(emptyList())

    val currentStaffRole: StateFlow<StaffRole> = combine(workspace, staffMembers) { ws, staff ->
        val profile = staff.firstOrNull { it.userId == currentUserId }
        when {
            profile != null -> profile.role
            ws?.ownerUid == currentUserId -> StaffRole.ADMIN
            else -> StaffRole.RECEPTION
        }
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), StaffRole.ADMIN)

    val isCurrentUserActive: StateFlow<Boolean> = staffMembers.map { list ->
        list.firstOrNull { it.userId == currentUserId }?.active ?: true
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), true)

    val settings: StateFlow<LabSettings> = repository.settings
        .unwrapFirestore(LabSettings())

    val doctors: StateFlow<List<Doctor>> = repository.doctors
        .unwrapFirestore(emptyList())

    val settlements: StateFlow<List<DoctorSettlement>> = repository.settlements
        .unwrapFirestore(emptyList())

    val tests: StateFlow<List<TestDefinition>> = repository.tests
        .unwrapFirestore(emptyList())

    val patients: StateFlow<List<PatientRecord>> = repository.patients
        .unwrapFirestore(emptyList())

    val orders: StateFlow<List<LabOrder>> = repository.orders
        .unwrapFirestore(emptyList())

    val results: StateFlow<List<TestResultRecord>> = repository.results
        .unwrapFirestore(emptyList())

    val inventory: StateFlow<List<InventoryItem>> = repository.inventory
        .unwrapFirestore(emptyList())

    val expenses: StateFlow<List<ExpenseRecord>> = repository.expenses
        .unwrapFirestore(emptyList())

    val availableBranches: StateFlow<List<String>> = combine(settings, orders) { s, orderList ->
        (s.effectiveBranches() + orderList.map { it.collectionCenter })
            .map { it.trim() }
            .filter { it.isNotBlank() }
            .distinct()
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), listOf("Main Center"))

    val filteredOrdersByBranch: StateFlow<List<LabOrder>> = combine(
        orders,
        selectedBranchFilter
    ) { list, branch ->
        if (branch.isNullOrBlank()) list
        else list.filter { it.collectionCenter.equals(branch, ignoreCase = true) }
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val dashboardKpis: StateFlow<DashboardKpis> = filteredOrdersByBranch.map { list ->
        val startOfDay = startOfTodayMillis()
        val todayOrders = list.filter { it.createdAt >= startOfDay }
        DashboardKpis(
            todayPatientsCount = todayOrders.size,
            totalRevenue = list.sumOf { it.amountPaid },
            pendingDues = list.sumOf { it.balanceDue },
            samplesCollectedCount = list.count {
                it.status == SampleStatus.SAMPLE_COLLECTED || it.status == SampleStatus.IN_PROCESS
            },
            reportsReadyCount = list.count {
                it.status == SampleStatus.REPORT_READY || it.status == SampleStatus.DELIVERED
            }
        )
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), DashboardKpis())

    val doctorLedgers: StateFlow<List<DoctorLedgerSummary>> = combine(
        doctors, orders, settlements
    ) { docList, orderList, settlementList ->
        docList.map { doc ->
            val docOrders = orderList.filter { it.doctorId == doc.id }
            val totalBilling = docOrders.sumOf { it.netPayable }
            val earned = when (doc.commissionType) {
                CommissionType.PERCENT -> (totalBilling * doc.commissionValue) / 100.0
                CommissionType.FIXED -> docOrders.size * doc.commissionValue
            }
            val paid = settlementList.filter { it.doctorId == doc.id }.sumOf { it.amount }
            DoctorLedgerSummary(
                doctor = doc,
                totalPatients = docOrders.size,
                totalBilling = totalBilling,
                commissionEarned = earned,
                commissionPaid = paid,
                pendingSettlement = (earned - paid).coerceAtLeast(0.0)
            )
        }
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val cashbookSummary: StateFlow<CashbookSummary> = combine(orders, expenses) { orderList, expenseList ->
        val cashCollected = orderList.filter { it.paymentMode == PaymentMode.CASH }.sumOf { it.amountPaid }
        val upiCollected = orderList.filter { it.paymentMode == PaymentMode.UPI }.sumOf { it.amountPaid }
        val cardCollected = orderList.filter { it.paymentMode == PaymentMode.CARD }.sumOf { it.amountPaid }
        val cashExpenses = expenseList.filter { it.paymentMode == PaymentMode.CASH }.sumOf { it.amount }
        val allExpenses = expenseList.sumOf { it.amount }
        CashbookSummary(
            totalCashCollected = cashCollected,
            totalUpiCollected = upiCollected,
            totalCardCollected = cardCollected,
            totalCashExpenses = cashExpenses,
            totalAllExpenses = allExpenses,
            netCashInHand = cashCollected - cashExpenses
        )
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), CashbookSummary())

    init {
        viewModelScope.launch {
            // Whenever Admin sees new members join the workspace, propagate memberUids to existing docs
            workspace
                .filterNotNull()
                .map { it.memberUids.toSet() }
                .distinctUntilChanged()
                .collect { members ->
                    if (members.size > 1 && currentStaffRole.value == StaffRole.ADMIN) {
                        repository.syncMemberUidsAcrossLab()
                    }
                }
        }
    }

    private fun launchSafe(successMsg: String? = null, block: suspend () -> Unit) {
        viewModelScope.launch {
            try {
                block()
                if (successMsg != null) _toastMessage.tryEmit(successMsg)
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                val msg = e.localizedMessage ?: "Operation failed"
                _toastMessage.tryEmit(
                    if (msg.contains("PERMISSION_DENIED", ignoreCase = true)) {
                        "Action restricted for ${currentStaffRole.value.label} role."
                    } else msg
                )
            }
        }
    }

    fun dismissSyncError() {
        _syncError.value = null
    }

    fun selectBranchFilter(branch: String?) {
        _selectedBranchFilter.value = branch
    }

    fun addBranch(branchName: String) {
        val clean = branchName.trim()
        if (clean.isBlank()) return
        val current = settings.value
        val updatedBranches = (current.effectiveBranches() + clean).distinct()
        updateSettings(current.copy(branches = updatedBranches))
    }

    fun lookupPatientByMobile(mobile: String, onFound: (PatientRecord?) -> Unit) {
        val cleaned = mobile.filter { it.isDigit() }.take(10)
        if (cleaned.length != 10) {
            onFound(null)
            return
        }
        viewModelScope.launch {
            try {
                val cached = patients.value.firstOrNull { it.mobile == cleaned }
                    ?: repository.findPatientByMobile(cleaned)
                if (cached != null) {
                    onFound(cached)
                } else {
                    val fromOrder = orders.value.firstOrNull { it.patientMobile == cleaned }
                    onFound(
                        fromOrder?.let {
                            PatientRecord(
                                id = it.patientId,
                                mobile = it.patientMobile,
                                name = it.patientName,
                                age = it.patientAge,
                                gender = it.patientGender,
                                updatedAt = it.createdAt
                            )
                        }
                    )
                }
            } catch (e: CancellationException) {
                throw e
            } catch (_: Exception) {
                onFound(null)
            }
        }
    }

    fun registerOrder(
        patientName: String,
        age: Int,
        gender: Gender,
        mobile: String,
        doctor: Doctor?,
        collectionCenter: String,
        collectionType: CollectionType,
        selectedTestDefs: List<TestDefinition>,
        discountType: DiscountType,
        discountValue: Double,
        amountPaid: Double,
        paymentMode: PaymentMode,
        onCreated: (LabOrder) -> Unit
    ) {
        launchSafe {
            val now = System.currentTimeMillis()
            val cleanMobile = mobile.filter { it.isDigit() }.take(10)
            val existingPatient = patients.value.firstOrNull { it.mobile == cleanMobile }
                ?: repository.findPatientByMobile(cleanMobile)
            val patientId = existingPatient?.id ?: RoomLimsRepository.newId("pat")
            val patient = PatientRecord(
                id = patientId,
                mobile = cleanMobile,
                name = patientName.trim(),
                age = age,
                gender = gender,
                updatedAt = now
            )

            val subtotal = selectedTestDefs.sumOf { it.price }
            val discountAmount = when (discountType) {
                DiscountType.AMOUNT -> discountValue.coerceIn(0.0, subtotal)
                DiscountType.PERCENT -> (subtotal * discountValue.coerceIn(0.0, 100.0)) / 100.0
            }
            val netPayable = (subtotal - discountAmount).coerceAtLeast(0.0)
            val paid = amountPaid.coerceIn(0.0, netPayable)
            val balance = (netPayable - paid).coerceAtLeast(0.0)

            val sampleId = RoomLimsRepository.generateNextSampleId(orders.value)
            val order = LabOrder(
                id = RoomLimsRepository.newId("ord"),
                sampleId = sampleId,
                patientId = patientId,
                patientName = patient.name,
                patientAge = patient.age,
                patientGender = patient.gender,
                patientMobile = cleanMobile,
                doctorId = doctor?.id,
                doctorName = doctor?.name ?: "Self / Direct Walk-in",
                collectionCenter = collectionCenter.ifBlank { settings.value.defaultCollectionCenter },
                collectionType = collectionType,
                status = SampleStatus.REGISTERED,
                statusTimestamps = mapOf(SampleStatus.REGISTERED.name to now),
                selectedTests = selectedTestDefs.map {
                    OrderedTestItem(it.id, it.code, it.name, it.price, it.isPackage)
                },
                subtotal = subtotal,
                discountType = discountType,
                discountValue = discountValue,
                netPayable = netPayable,
                amountPaid = paid,
                balanceDue = balance,
                paymentMode = paymentMode,
                createdAt = now,
                updatedAt = now
            )

            repository.createOrder(order, patient)
            _toastMessage.tryEmit("Synced ${order.sampleId} for ${order.patientName}")
            onCreated(order)
        }
    }

    fun updateOrderStatus(orderId: String, newStatus: SampleStatus) {
        launchSafe("Status updated to ${newStatus.label}") {
            repository.updateOrderStatus(orderId, newStatus)
        }
    }

    fun rejectSample(orderId: String, reason: String) {
        launchSafe("Sample marked Rejected ($reason) — Recollection pending") {
            repository.rejectSample(orderId, reason)
        }
    }

    fun markSampleRecollected(orderId: String) {
        launchSafe("Fresh sample marked Recollected") {
            repository.markSampleRecollected(orderId)
        }
    }

    fun installClinicalTemplates() {
        launchSafe("All 55+ standard pathology tests & health packages synced") {
            val existingIds = tests.value.map { it.id }.toSet()
            com.example.data.DefaultLabCatalog.advancedClinicalTemplates()
                .filter { it.id !in existingIds }
                .forEach { repository.upsertTest(it) }
        }
    }

    fun collectDue(orderId: String, amount: Double, mode: PaymentMode) {
        launchSafe("Payment of ₹${amount.toInt()} synced") {
            repository.collectBalancePayment(orderId, amount, mode)
        }
    }

    fun resolveExpandedTestsForOrder(order: LabOrder): List<TestDefinition> {
        val allTestsMap = tests.value.associateBy { it.id }
        val resolved = linkedMapOf<String, TestDefinition>()
        order.selectedTests.forEach { ordered ->
            val def = allTestsMap[ordered.testId]
            if (def != null) {
                if (def.isPackage && def.includedTestIds.isNotEmpty()) {
                    def.includedTestIds.forEach { childId ->
                        allTestsMap[childId]?.let { resolved[it.id] = it }
                    }
                } else {
                    resolved[def.id] = def
                }
            }
        }
        return resolved.values.toList()
    }

    fun resolveTubesForOrder(order: LabOrder): List<TubeType> {
        return resolveExpandedTestsForOrder(order)
            .map { it.tubeType }
            .distinct()
    }

    fun saveTestResults(
        orderId: String,
        records: List<TestResultRecord>,
        markReportReady: Boolean,
        onSaved: () -> Unit = {}
    ) {
        launchSafe(
            if (markReportReady) "Results synced & Report marked Ready"
            else "Test results draft synced"
        ) {
            repository.saveTestResults(orderId, records, markReportReady)
            onSaved()
        }
    }

    fun upsertDoctor(doctor: Doctor) {
        launchSafe("Saved ${doctor.name}") {
            repository.upsertDoctor(doctor)
        }
    }

    fun deleteDoctor(doctorId: String) {
        launchSafe("Doctor removed") {
            repository.deleteDoctor(doctorId)
        }
    }

    fun recordDoctorSettlement(doctorId: String, amount: Double, note: String) {
        launchSafe("Settlement of ₹${amount.toInt()} synced") {
            repository.recordDoctorSettlement(
                DoctorSettlement(
                    id = RoomLimsRepository.newId("set"),
                    doctorId = doctorId,
                    amount = amount,
                    settledAt = System.currentTimeMillis(),
                    note = note
                )
            )
        }
    }

    fun upsertTest(test: TestDefinition) {
        launchSafe("Test '${test.name}' synced") {
            repository.upsertTest(test)
        }
    }

    fun deleteTest(testId: String) {
        launchSafe("Test removed from master") {
            repository.deleteTest(testId)
        }
    }

    fun upsertInventoryItem(item: InventoryItem) {
        launchSafe("Inventory item synced") {
            repository.upsertInventoryItem(item)
        }
    }

    fun adjustStock(itemId: String, delta: Int) {
        launchSafe {
            repository.adjustInventoryStock(itemId, delta)
        }
    }

    fun deleteInventoryItem(itemId: String) {
        launchSafe("Inventory item deleted") {
            repository.deleteInventoryItem(itemId)
        }
    }

    fun addExpense(title: String, category: String, amount: Double, mode: PaymentMode, notes: String) {
        launchSafe("Expense synced") {
            repository.upsertExpense(
                ExpenseRecord(
                    id = RoomLimsRepository.newId("exp"),
                    title = title.trim(),
                    category = category.trim(),
                    amount = amount,
                    paymentMode = mode,
                    timestamp = System.currentTimeMillis(),
                    notes = notes.trim()
                )
            )
        }
    }

    fun deleteExpense(id: String) {
        launchSafe("Expense removed") {
            repository.deleteExpense(id)
        }
    }

    fun editExpense(oldId: String, title: String, category: String, amount: Double, mode: PaymentMode, notes: String) {
        launchSafe("Expense updated") {
            repository.replaceExpense(
                oldExpenseId = oldId,
                updated = ExpenseRecord(
                    id = RoomLimsRepository.newId("exp"),
                    title = title.trim(),
                    category = category.trim(),
                    amount = amount,
                    paymentMode = mode,
                    timestamp = System.currentTimeMillis(),
                    notes = notes.trim()
                )
            )
        }
    }

    fun updateOrderAsAdmin(order: LabOrder) {
        launchSafe("Order ${order.sampleId} updated") {
            repository.updateOrderAsAdmin(order)
        }
    }

    fun deleteOrder(orderId: String) {
        launchSafe("Order & linked results deleted") {
            repository.deleteOrder(orderId)
        }
    }

    fun upsertPatient(patient: PatientRecord) {
        launchSafe("Patient ${patient.name} updated") {
            repository.upsertPatient(patient)
        }
    }

    fun deletePatient(patientId: String) {
        launchSafe("Patient removed") {
            repository.deletePatient(patientId)
        }
    }

    fun deleteSettlement(settlementId: String) {
        launchSafe("Commission settlement removed") {
            repository.deleteDoctorSettlement(settlementId)
        }
    }

    fun updateSettings(newSettings: LabSettings) {
        launchSafe("Lab settings synced across devices") {
            repository.updateSettings(newSettings)
        }
    }

    fun loadDemoData() {
        launchSafe("Demo patients, orders, results & ledger synced") {
            repository.loadDemoData()
        }
    }

    fun clearTransactionalData() {
        launchSafe("Orders, patients & cashbook cleared") {
            repository.clearAllTransactionalData()
        }
    }

    // Staff & Role Management
    fun inviteStaff(email: String, role: StaffRole) {
        val clean = email.trim().lowercase()
        if (!clean.contains("@") || clean.length < 5) {
            _toastMessage.tryEmit("Enter a valid Google email address.")
            return
        }
        launchSafe {
            val res = repository.inviteStaffMember(clean, role, settings.value.labName)
            if (res.isSuccess) {
                _toastMessage.tryEmit("Invited $clean as ${role.label}")
            } else {
                _toastMessage.tryEmit(res.exceptionOrNull()?.localizedMessage ?: "Failed to send invite")
            }
        }
    }

    fun updateStaffRole(staffUid: String, newRole: StaffRole, active: Boolean) {
        launchSafe {
            val res = repository.updateStaffRole(staffUid, newRole, active)
            if (res.isSuccess) {
                _toastMessage.tryEmit("Staff role updated to ${newRole.label}")
            } else {
                _toastMessage.tryEmit(res.exceptionOrNull()?.localizedMessage ?: "Failed to update role")
            }
        }
    }

    fun revokeInvite(inviteId: String) {
        launchSafe {
            val res = repository.revokeInvite(inviteId)
            if (res.isSuccess) {
                _toastMessage.tryEmit("Invitation revoked")
            } else {
                _toastMessage.tryEmit(res.exceptionOrNull()?.localizedMessage ?: "Failed to revoke invite")
            }
        }
    }

    fun syncStaffPermissions() {
        launchSafe {
            val res = repository.syncMemberUidsAcrossLab()
            if (res.isSuccess) {
                _toastMessage.tryEmit("Synced lab access for all ${staffMembers.value.size} staff members")
            } else {
                _toastMessage.tryEmit(res.exceptionOrNull()?.localizedMessage ?: "Sync failed")
            }
        }
    }

    suspend fun generateBackupJson(): String = repository.exportBackupJson()

    fun restoreBackupJson(json: String) {
        launchSafe {
            val result = repository.importBackupJson(json)
            if (result.isSuccess) {
                _toastMessage.tryEmit("Database restored & synced to Cloud")
            } else {
                _toastMessage.tryEmit("Restore failed: ${result.exceptionOrNull()?.message ?: "Invalid JSON"}")
            }
        }
    }

    private fun startOfTodayMillis(): Long {
        val cal = Calendar.getInstance()
        cal.set(Calendar.HOUR_OF_DAY, 0)
        cal.set(Calendar.MINUTE, 0)
        cal.set(Calendar.SECOND, 0)
        cal.set(Calendar.MILLISECOND, 0)
        return cal.timeInMillis
    }
}
