package com.example.data.repository

import androidx.room.withTransaction
import com.example.data.DefaultLabCatalog
import com.example.data.local.*
import com.example.model.*
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map
import java.util.Calendar
import java.util.UUID

/**
 * Repository contract cleanly decoupled from Room so Firebase Firestore or REST
 * can be plugged in seamlessly later without touching ViewModels or UI.
 */
interface LimsRepository {
    val settings: Flow<LabSettings>
    val doctors: Flow<List<Doctor>>
    val settlements: Flow<List<DoctorSettlement>>
    val tests: Flow<List<TestDefinition>>
    val patients: Flow<List<PatientRecord>>
    val orders: Flow<List<LabOrder>>
    val results: Flow<List<TestResultRecord>>
    val inventory: Flow<List<InventoryItem>>
    val expenses: Flow<List<ExpenseRecord>>

    suspend fun ensureInitialized()
    suspend fun updateSettings(settings: LabSettings)
    suspend fun findPatientByMobile(mobile: String): PatientRecord?
    suspend fun createOrder(order: LabOrder, patient: PatientRecord)
    suspend fun updateOrderStatus(orderId: String, newStatus: SampleStatus)
    suspend fun collectBalancePayment(orderId: String, additionalAmount: Double, mode: PaymentMode)
    suspend fun saveTestResults(orderId: String, records: List<TestResultRecord>, markReportReady: Boolean)

    suspend fun upsertDoctor(doctor: Doctor)
    suspend fun deleteDoctor(doctorId: String)
    suspend fun recordDoctorSettlement(settlement: DoctorSettlement)

    suspend fun upsertTest(test: TestDefinition)
    suspend fun deleteTest(testId: String)

    suspend fun upsertInventoryItem(item: InventoryItem)
    suspend fun adjustInventoryStock(itemId: String, delta: Int)
    suspend fun deleteInventoryItem(itemId: String)

    suspend fun upsertExpense(expense: ExpenseRecord)
    suspend fun deleteExpense(expenseId: String)

    suspend fun loadDemoData()
    suspend fun clearAllTransactionalData()
    suspend fun exportBackupJson(): String
    suspend fun importBackupJson(json: String): Result<Unit>
}

class RoomLimsRepository(
    private val db: LimsDatabase
) : LimsRepository {

    private val dao = db.limsDao()

    override val settings: Flow<LabSettings> = dao.observeSettings().map {
        it?.toDomain() ?: DefaultLabCatalog.defaultSettings()
    }
    override val doctors: Flow<List<Doctor>> = dao.observeDoctors().map { list ->
        list.map { it.toDomain() }
    }
    override val settlements: Flow<List<DoctorSettlement>> = dao.observeSettlements().map { list ->
        list.map { it.toDomain() }
    }
    override val tests: Flow<List<TestDefinition>> = dao.observeTests().map { list ->
        list.map { it.toDomain() }
    }
    override val patients: Flow<List<PatientRecord>> = dao.observePatients().map { list ->
        list.map { it.toDomain() }
    }
    override val orders: Flow<List<LabOrder>> = dao.observeOrders().map { list ->
        list.map { it.toDomain() }
    }
    override val results: Flow<List<TestResultRecord>> = dao.observeResults().map { list ->
        list.map { it.toDomain() }
    }
    override val inventory: Flow<List<InventoryItem>> = dao.observeInventory().map { list ->
        list.map { it.toDomain() }
    }
    override val expenses: Flow<List<ExpenseRecord>> = dao.observeExpenses().map { list ->
        list.map { it.toDomain() }
    }

    override suspend fun ensureInitialized() {
        if (dao.getSettingsOnce() == null) {
            dao.upsertSettings(LabSettingsEntity.fromDomain(DefaultLabCatalog.defaultSettings()))
        }
        if (dao.getTestsOnce().isEmpty()) {
            dao.upsertTests(DefaultLabCatalog.defaultTests().map { TestDefinitionEntity.fromDomain(it) })
        }
        if (dao.getDoctorsOnce().isEmpty()) {
            dao.upsertDoctors(DefaultLabCatalog.demoDoctors().map { DoctorEntity.fromDomain(it) })
        }
        if (dao.getInventoryOnce().isEmpty()) {
            dao.upsertInventoryItems(
                DefaultLabCatalog.demoInventory(System.currentTimeMillis()).map { InventoryEntity.fromDomain(it) }
            )
        }
    }

    override suspend fun updateSettings(settings: LabSettings) {
        dao.upsertSettings(LabSettingsEntity.fromDomain(settings))
    }

    override suspend fun findPatientByMobile(mobile: String): PatientRecord? {
        return dao.findPatientByMobile(mobile)?.toDomain()
    }

    override suspend fun createOrder(order: LabOrder, patient: PatientRecord) {
        db.withTransaction {
            dao.upsertPatient(PatientEntity.fromDomain(patient))
            dao.upsertOrder(LabOrderEntity.fromDomain(order))
        }
    }

    override suspend fun updateOrderStatus(orderId: String, newStatus: SampleStatus) {
        val current = dao.getOrdersOnce().firstOrNull { it.id == orderId }?.toDomain() ?: return
        val now = System.currentTimeMillis()
        val updatedTimestamps = current.statusTimestamps.toMutableMap().apply {
            put(newStatus.name, now)
        }
        val updated = current.copy(
            status = newStatus,
            statusTimestamps = updatedTimestamps,
            updatedAt = now
        )
        dao.upsertOrder(LabOrderEntity.fromDomain(updated))
    }

    override suspend fun collectBalancePayment(orderId: String, additionalAmount: Double, mode: PaymentMode) {
        val current = dao.getOrdersOnce().firstOrNull { it.id == orderId }?.toDomain() ?: return
        val newPaid = (current.amountPaid + additionalAmount).coerceAtMost(current.netPayable)
        val newBalance = (current.netPayable - newPaid).coerceAtLeast(0.0)
        val updated = current.copy(
            amountPaid = newPaid,
            balanceDue = newBalance,
            paymentMode = mode,
            updatedAt = System.currentTimeMillis()
        )
        dao.upsertOrder(LabOrderEntity.fromDomain(updated))
    }

    override suspend fun saveTestResults(
        orderId: String,
        records: List<TestResultRecord>,
        markReportReady: Boolean
    ) {
        db.withTransaction {
            dao.upsertResults(records.map { TestResultEntity.fromDomain(it) })
            val order = dao.getOrdersOnce().firstOrNull { it.id == orderId }?.toDomain()
            if (order != null) {
                val now = System.currentTimeMillis()
                val targetStatus = if (markReportReady) {
                    SampleStatus.REPORT_READY
                } else if (order.status == SampleStatus.REGISTERED || order.status == SampleStatus.SAMPLE_COLLECTED) {
                    SampleStatus.IN_PROCESS
                } else {
                    order.status
                }
                val timestamps = order.statusTimestamps.toMutableMap().apply {
                    if (targetStatus != order.status) {
                        put(targetStatus.name, now)
                    }
                }
                dao.upsertOrder(
                    LabOrderEntity.fromDomain(
                        order.copy(
                            status = targetStatus,
                            statusTimestamps = timestamps,
                            updatedAt = now
                        )
                    )
                )
            }
        }
    }

    override suspend fun upsertDoctor(doctor: Doctor) {
        dao.upsertDoctor(DoctorEntity.fromDomain(doctor))
    }

    override suspend fun deleteDoctor(doctorId: String) {
        dao.deleteDoctor(doctorId)
    }

    override suspend fun recordDoctorSettlement(settlement: DoctorSettlement) {
        dao.insertSettlement(DoctorSettlementEntity.fromDomain(settlement))
    }

    override suspend fun upsertTest(test: TestDefinition) {
        dao.upsertTest(TestDefinitionEntity.fromDomain(test))
    }

    override suspend fun deleteTest(testId: String) {
        dao.deleteTest(testId)
    }

    override suspend fun upsertInventoryItem(item: InventoryItem) {
        dao.upsertInventoryItem(InventoryEntity.fromDomain(item))
    }

    override suspend fun adjustInventoryStock(itemId: String, delta: Int) {
        val current = dao.getInventoryOnce().firstOrNull { it.id == itemId }?.toDomain() ?: return
        val updated = current.copy(
            currentStock = (current.currentStock + delta).coerceAtLeast(0),
            lastUpdated = System.currentTimeMillis()
        )
        dao.upsertInventoryItem(InventoryEntity.fromDomain(updated))
    }

    override suspend fun deleteInventoryItem(itemId: String) {
        dao.deleteInventoryItem(itemId)
    }

    override suspend fun upsertExpense(expense: ExpenseRecord) {
        dao.upsertExpense(ExpenseEntity.fromDomain(expense))
    }

    override suspend fun deleteExpense(expenseId: String) {
        dao.deleteExpense(expenseId)
    }

    override suspend fun loadDemoData() {
        val bundle = DefaultLabCatalog.buildDemoBundle()
        db.withTransaction {
            if (dao.getSettingsOnce() == null) {
                dao.upsertSettings(LabSettingsEntity.fromDomain(DefaultLabCatalog.defaultSettings()))
            }
            if (dao.getTestsOnce().isEmpty()) {
                dao.upsertTests(DefaultLabCatalog.defaultTests().map { TestDefinitionEntity.fromDomain(it) })
            }
            dao.upsertDoctors(bundle.doctors.map { DoctorEntity.fromDomain(it) })
            dao.insertSettlements(bundle.settlements.map { DoctorSettlementEntity.fromDomain(it) })
            dao.upsertPatients(bundle.patients.map { PatientEntity.fromDomain(it) })
            dao.upsertOrders(bundle.orders.map { LabOrderEntity.fromDomain(it) })
            dao.upsertResults(bundle.results.map { TestResultEntity.fromDomain(it) })
            dao.upsertInventoryItems(bundle.inventory.map { InventoryEntity.fromDomain(it) })
            dao.upsertExpenses(bundle.expenses.map { ExpenseEntity.fromDomain(it) })
        }
    }

    override suspend fun clearAllTransactionalData() {
        db.withTransaction {
            dao.clearResults()
            dao.clearOrders()
            dao.clearPatients()
            dao.clearSettlements()
            dao.clearExpenses()
        }
    }

    override suspend fun exportBackupJson(): String {
        val payload = LimsBackupPayload(
            exportedAt = System.currentTimeMillis(),
            settings = dao.getSettingsOnce()?.toDomain() ?: DefaultLabCatalog.defaultSettings(),
            doctors = dao.getDoctorsOnce().map { it.toDomain() },
            doctorSettlements = dao.getSettlementsOnce().map { it.toDomain() },
            tests = dao.getTestsOnce().map { it.toDomain() },
            patients = dao.getPatientsOnce().map { it.toDomain() },
            orders = dao.getOrdersOnce().map { it.toDomain() },
            results = dao.getResultsOnce().map { it.toDomain() },
            inventory = dao.getInventoryOnce().map { it.toDomain() },
            expenses = dao.getExpensesOnce().map { it.toDomain() }
        )
        return LimsJson.backupAdapter.toJson(payload)
    }

    override suspend fun importBackupJson(json: String): Result<Unit> = runCatching {
        val payload = LimsJson.backupAdapter.fromJson(json)
            ?: throw IllegalArgumentException("Invalid backup JSON format")
        db.withTransaction {
            dao.clearResults()
            dao.clearOrders()
            dao.clearPatients()
            dao.clearSettlements()
            dao.clearDoctors()
            dao.clearTests()
            dao.clearInventory()
            dao.clearExpenses()

            dao.upsertSettings(LabSettingsEntity.fromDomain(payload.settings))
            dao.upsertDoctors(payload.doctors.map { DoctorEntity.fromDomain(it) })
            dao.insertSettlements(payload.doctorSettlements.map { DoctorSettlementEntity.fromDomain(it) })
            dao.upsertTests(payload.tests.map { TestDefinitionEntity.fromDomain(it) })
            dao.upsertPatients(payload.patients.map { PatientEntity.fromDomain(it) })
            dao.upsertOrders(payload.orders.map { LabOrderEntity.fromDomain(it) })
            dao.upsertResults(payload.results.map { TestResultEntity.fromDomain(it) })
            dao.upsertInventoryItems(payload.inventory.map { InventoryEntity.fromDomain(it) })
            dao.upsertExpenses(payload.expenses.map { ExpenseEntity.fromDomain(it) })
        }
    }

    companion object {
        fun generateNextSampleId(existingOrders: List<LabOrder>): String {
            val year = Calendar.getInstance().get(Calendar.YEAR)
            val prefix = "LAB-$year-"
            val maxSeq = existingOrders.mapNotNull { order ->
                if (order.sampleId.startsWith(prefix)) {
                    order.sampleId.removePrefix(prefix).toIntOrNull()
                } else null
            }.maxOrNull() ?: 1000
            return "$prefix${maxSeq + 1}"
        }

        fun newId(prefix: String): String = "${prefix}_${UUID.randomUUID().toString().take(8)}"
    }
}
