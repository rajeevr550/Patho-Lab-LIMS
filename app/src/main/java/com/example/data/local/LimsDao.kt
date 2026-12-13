package com.example.data.local

import androidx.room.*
import kotlinx.coroutines.flow.Flow

@Dao
interface LimsDao {
    // Settings
    @Query("SELECT * FROM lab_settings WHERE id = 1")
    fun observeSettings(): Flow<LabSettingsEntity?>

    @Query("SELECT * FROM lab_settings WHERE id = 1")
    suspend fun getSettingsOnce(): LabSettingsEntity?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertSettings(settings: LabSettingsEntity)

    // Doctors
    @Query("SELECT * FROM doctors ORDER BY name ASC")
    fun observeDoctors(): Flow<List<DoctorEntity>>

    @Query("SELECT * FROM doctors ORDER BY name ASC")
    suspend fun getDoctorsOnce(): List<DoctorEntity>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertDoctor(doctor: DoctorEntity)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertDoctors(doctors: List<DoctorEntity>)

    @Query("DELETE FROM doctors WHERE id = :id")
    suspend fun deleteDoctor(id: String)

    // Settlements
    @Query("SELECT * FROM doctor_settlements ORDER BY settledAt DESC")
    fun observeSettlements(): Flow<List<DoctorSettlementEntity>>

    @Query("SELECT * FROM doctor_settlements ORDER BY settledAt DESC")
    suspend fun getSettlementsOnce(): List<DoctorSettlementEntity>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertSettlement(settlement: DoctorSettlementEntity)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertSettlements(settlements: List<DoctorSettlementEntity>)

    // Tests
    @Query("SELECT * FROM test_definitions ORDER BY isPackage DESC, name ASC")
    fun observeTests(): Flow<List<TestDefinitionEntity>>

    @Query("SELECT * FROM test_definitions")
    suspend fun getTestsOnce(): List<TestDefinitionEntity>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertTest(test: TestDefinitionEntity)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertTests(tests: List<TestDefinitionEntity>)

    @Query("DELETE FROM test_definitions WHERE id = :id")
    suspend fun deleteTest(id: String)

    // Patients
    @Query("SELECT * FROM patients ORDER BY updatedAt DESC")
    fun observePatients(): Flow<List<PatientEntity>>

    @Query("SELECT * FROM patients")
    suspend fun getPatientsOnce(): List<PatientEntity>

    @Query("SELECT * FROM patients WHERE mobile = :mobile LIMIT 1")
    suspend fun findPatientByMobile(mobile: String): PatientEntity?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertPatient(patient: PatientEntity)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertPatients(patients: List<PatientEntity>)

    // Orders
    @Query("SELECT * FROM lab_orders ORDER BY createdAt DESC")
    fun observeOrders(): Flow<List<LabOrderEntity>>

    @Query("SELECT * FROM lab_orders ORDER BY createdAt DESC")
    suspend fun getOrdersOnce(): List<LabOrderEntity>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertOrder(order: LabOrderEntity)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertOrders(orders: List<LabOrderEntity>)

    // Results
    @Query("SELECT * FROM test_results ORDER BY updatedAt DESC")
    fun observeResults(): Flow<List<TestResultEntity>>

    @Query("SELECT * FROM test_results")
    suspend fun getResultsOnce(): List<TestResultEntity>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertResult(result: TestResultEntity)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertResults(results: List<TestResultEntity>)

    // Inventory
    @Query("SELECT * FROM inventory_items ORDER BY name ASC")
    fun observeInventory(): Flow<List<InventoryEntity>>

    @Query("SELECT * FROM inventory_items")
    suspend fun getInventoryOnce(): List<InventoryEntity>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertInventoryItem(item: InventoryEntity)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertInventoryItems(items: List<InventoryEntity>)

    @Query("DELETE FROM inventory_items WHERE id = :id")
    suspend fun deleteInventoryItem(id: String)

    // Expenses
    @Query("SELECT * FROM expenses ORDER BY timestamp DESC")
    fun observeExpenses(): Flow<List<ExpenseEntity>>

    @Query("SELECT * FROM expenses")
    suspend fun getExpensesOnce(): List<ExpenseEntity>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertExpense(expense: ExpenseEntity)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertExpenses(expenses: List<ExpenseEntity>)

    @Query("DELETE FROM expenses WHERE id = :id")
    suspend fun deleteExpense(id: String)

    // Clear transactional data (for clean restore or reset)
    @Query("DELETE FROM doctors")
    suspend fun clearDoctors()

    @Query("DELETE FROM doctor_settlements")
    suspend fun clearSettlements()

    @Query("DELETE FROM test_definitions")
    suspend fun clearTests()

    @Query("DELETE FROM patients")
    suspend fun clearPatients()

    @Query("DELETE FROM lab_orders")
    suspend fun clearOrders()

    @Query("DELETE FROM test_results")
    suspend fun clearResults()

    @Query("DELETE FROM inventory_items")
    suspend fun clearInventory()

    @Query("DELETE FROM expenses")
    suspend fun clearExpenses()
}
