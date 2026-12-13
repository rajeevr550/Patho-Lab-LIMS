package com.example.data.local

import androidx.room.Entity
import androidx.room.PrimaryKey
import com.example.model.*
import com.squareup.moshi.Moshi
import com.squareup.moshi.Types
import com.squareup.moshi.kotlin.reflect.KotlinJsonAdapterFactory

object LimsJson {
    val moshi: Moshi = Moshi.Builder()
        .addLast(KotlinJsonAdapterFactory())
        .build()

    val stringListAdapter = moshi.adapter<List<String>>(
        Types.newParameterizedType(List::class.java, String::class.java)
    )
    val paramListAdapter = moshi.adapter<List<TestParameter>>(
        Types.newParameterizedType(List::class.java, TestParameter::class.java)
    )
    val orderedTestsAdapter = moshi.adapter<List<OrderedTestItem>>(
        Types.newParameterizedType(List::class.java, OrderedTestItem::class.java)
    )
    val timestampMapAdapter = moshi.adapter<Map<String, Long>>(
        Types.newParameterizedType(Map::class.java, String::class.java, java.lang.Long::class.java)
    )
    val paramValuesAdapter = moshi.adapter<Map<String, String>>(
        Types.newParameterizedType(Map::class.java, String::class.java, String::class.java)
    )
    val backupAdapter = moshi.adapter(LimsBackupPayload::class.java).indent("  ")
}

@Entity(tableName = "lab_settings")
data class LabSettingsEntity(
    @PrimaryKey val id: Int = 1,
    val labName: String,
    val address: String,
    val phone: String,
    val registrationNo: String,
    val defaultCollectionCenter: String,
    val pathologistName: String,
    val pathologistDegree: String,
    val technicianName: String
) {
    fun toDomain() = LabSettings(
        id = id,
        labName = labName,
        address = address,
        phone = phone,
        registrationNo = registrationNo,
        defaultCollectionCenter = defaultCollectionCenter,
        pathologistName = pathologistName,
        pathologistDegree = pathologistDegree,
        technicianName = technicianName
    )

    companion object {
        fun fromDomain(s: LabSettings) = LabSettingsEntity(
            id = s.id,
            labName = s.labName,
            address = s.address,
            phone = s.phone,
            registrationNo = s.registrationNo,
            defaultCollectionCenter = s.defaultCollectionCenter,
            pathologistName = s.pathologistName,
            pathologistDegree = s.pathologistDegree,
            technicianName = s.technicianName
        )
    }
}

@Entity(tableName = "doctors")
data class DoctorEntity(
    @PrimaryKey val id: String,
    val name: String,
    val degree: String,
    val clinicOrHospital: String,
    val phone: String,
    val commissionType: String,
    val commissionValue: Double
) {
    fun toDomain() = Doctor(
        id = id,
        name = name,
        degree = degree,
        clinicOrHospital = clinicOrHospital,
        phone = phone,
        commissionType = CommissionType.valueOf(commissionType),
        commissionValue = commissionValue
    )

    companion object {
        fun fromDomain(d: Doctor) = DoctorEntity(
            id = d.id,
            name = d.name,
            degree = d.degree,
            clinicOrHospital = d.clinicOrHospital,
            phone = d.phone,
            commissionType = d.commissionType.name,
            commissionValue = d.commissionValue
        )
    }
}

@Entity(tableName = "doctor_settlements")
data class DoctorSettlementEntity(
    @PrimaryKey val id: String,
    val doctorId: String,
    val amount: Double,
    val settledAt: Long,
    val note: String
) {
    fun toDomain() = DoctorSettlement(id, doctorId, amount, settledAt, note)

    companion object {
        fun fromDomain(s: DoctorSettlement) = DoctorSettlementEntity(
            s.id, s.doctorId, s.amount, s.settledAt, s.note
        )
    }
}

@Entity(tableName = "test_definitions")
data class TestDefinitionEntity(
    @PrimaryKey val id: String,
    val code: String,
    val name: String,
    val category: String,
    val tubeType: String,
    val price: Double,
    val isPackage: Boolean,
    val includedTestIdsJson: String,
    val parametersJson: String
) {
    fun toDomain() = TestDefinition(
        id = id,
        code = code,
        name = name,
        category = category,
        tubeType = TubeType.valueOf(tubeType),
        price = price,
        isPackage = isPackage,
        includedTestIds = LimsJson.stringListAdapter.fromJson(includedTestIdsJson) ?: emptyList(),
        parameters = LimsJson.paramListAdapter.fromJson(parametersJson) ?: emptyList()
    )

    companion object {
        fun fromDomain(t: TestDefinition) = TestDefinitionEntity(
            id = t.id,
            code = t.code,
            name = t.name,
            category = t.category,
            tubeType = t.tubeType.name,
            price = t.price,
            isPackage = t.isPackage,
            includedTestIdsJson = LimsJson.stringListAdapter.toJson(t.includedTestIds),
            parametersJson = LimsJson.paramListAdapter.toJson(t.parameters)
        )
    }
}

@Entity(tableName = "patients")
data class PatientEntity(
    @PrimaryKey val id: String,
    val mobile: String,
    val name: String,
    val age: Int,
    val gender: String,
    val updatedAt: Long
) {
    fun toDomain() = PatientRecord(
        id = id,
        mobile = mobile,
        name = name,
        age = age,
        gender = Gender.valueOf(gender),
        updatedAt = updatedAt
    )

    companion object {
        fun fromDomain(p: PatientRecord) = PatientEntity(
            id = p.id,
            mobile = p.mobile,
            name = p.name,
            age = p.age,
            gender = p.gender.name,
            updatedAt = p.updatedAt
        )
    }
}

@Entity(tableName = "lab_orders")
data class LabOrderEntity(
    @PrimaryKey val id: String,
    val sampleId: String,
    val patientId: String,
    val patientName: String,
    val patientAge: Int,
    val patientGender: String,
    val patientMobile: String,
    val doctorId: String?,
    val doctorName: String,
    val collectionCenter: String,
    val collectionType: String,
    val status: String,
    val statusTimestampsJson: String,
    val selectedTestsJson: String,
    val subtotal: Double,
    val discountType: String,
    val discountValue: Double,
    val netPayable: Double,
    val amountPaid: Double,
    val balanceDue: Double,
    val paymentMode: String,
    val createdAt: Long,
    val updatedAt: Long
) {
    fun toDomain() = LabOrder(
        id = id,
        sampleId = sampleId,
        patientId = patientId,
        patientName = patientName,
        patientAge = patientAge,
        patientGender = Gender.valueOf(patientGender),
        patientMobile = patientMobile,
        doctorId = doctorId,
        doctorName = doctorName,
        collectionCenter = collectionCenter,
        collectionType = CollectionType.valueOf(collectionType),
        status = SampleStatus.valueOf(status),
        statusTimestamps = LimsJson.timestampMapAdapter.fromJson(statusTimestampsJson) ?: emptyMap(),
        selectedTests = LimsJson.orderedTestsAdapter.fromJson(selectedTestsJson) ?: emptyList(),
        subtotal = subtotal,
        discountType = DiscountType.valueOf(discountType),
        discountValue = discountValue,
        netPayable = netPayable,
        amountPaid = amountPaid,
        balanceDue = balanceDue,
        paymentMode = PaymentMode.valueOf(paymentMode),
        createdAt = createdAt,
        updatedAt = updatedAt
    )

    companion object {
        fun fromDomain(o: LabOrder) = LabOrderEntity(
            id = o.id,
            sampleId = o.sampleId,
            patientId = o.patientId,
            patientName = o.patientName,
            patientAge = o.patientAge,
            patientGender = o.patientGender.name,
            patientMobile = o.patientMobile,
            doctorId = o.doctorId,
            doctorName = o.doctorName,
            collectionCenter = o.collectionCenter,
            collectionType = o.collectionType.name,
            status = o.status.name,
            statusTimestampsJson = LimsJson.timestampMapAdapter.toJson(o.statusTimestamps),
            selectedTestsJson = LimsJson.orderedTestsAdapter.toJson(o.selectedTests),
            subtotal = o.subtotal,
            discountType = o.discountType.name,
            discountValue = o.discountValue,
            netPayable = o.netPayable,
            amountPaid = o.amountPaid,
            balanceDue = o.balanceDue,
            paymentMode = o.paymentMode.name,
            createdAt = o.createdAt,
            updatedAt = o.updatedAt
        )
    }
}

@Entity(tableName = "test_results", primaryKeys = ["orderId", "testId"])
data class TestResultEntity(
    val orderId: String,
    val testId: String,
    val testCode: String,
    val testName: String,
    val parameterValuesJson: String,
    val overriddenParamsJson: String,
    val notes: String,
    val updatedAt: Long
) {
    fun toDomain() = TestResultRecord(
        orderId = orderId,
        testId = testId,
        testCode = testCode,
        testName = testName,
        parameterValues = LimsJson.paramValuesAdapter.fromJson(parameterValuesJson) ?: emptyMap(),
        overriddenParams = LimsJson.stringListAdapter.fromJson(overriddenParamsJson) ?: emptyList(),
        notes = notes,
        updatedAt = updatedAt
    )

    companion object {
        fun fromDomain(r: TestResultRecord) = TestResultEntity(
            orderId = r.orderId,
            testId = r.testId,
            testCode = r.testCode,
            testName = r.testName,
            parameterValuesJson = LimsJson.paramValuesAdapter.toJson(r.parameterValues),
            overriddenParamsJson = LimsJson.stringListAdapter.toJson(r.overriddenParams),
            notes = r.notes,
            updatedAt = r.updatedAt
        )
    }
}

@Entity(tableName = "inventory_items")
data class InventoryEntity(
    @PrimaryKey val id: String,
    val name: String,
    val category: String,
    val unit: String,
    val currentStock: Int,
    val minThreshold: Int,
    val lastUpdated: Long
) {
    fun toDomain() = InventoryItem(id, name, category, unit, currentStock, minThreshold, lastUpdated)

    companion object {
        fun fromDomain(i: InventoryItem) = InventoryEntity(
            i.id, i.name, i.category, i.unit, i.currentStock, i.minThreshold, i.lastUpdated
        )
    }
}

@Entity(tableName = "expenses")
data class ExpenseEntity(
    @PrimaryKey val id: String,
    val title: String,
    val category: String,
    val amount: Double,
    val paymentMode: String,
    val timestamp: Long,
    val notes: String
) {
    fun toDomain() = ExpenseRecord(
        id = id,
        title = title,
        category = category,
        amount = amount,
        paymentMode = PaymentMode.valueOf(paymentMode),
        timestamp = timestamp,
        notes = notes
    )

    companion object {
        fun fromDomain(e: ExpenseRecord) = ExpenseEntity(
            e.id, e.title, e.category, e.amount, e.paymentMode.name, e.timestamp, e.notes
        )
    }
}
