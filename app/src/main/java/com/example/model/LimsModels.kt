package com.example.model

import com.squareup.moshi.JsonClass

enum class Gender(val label: String) {
    MALE("Male"),
    FEMALE("Female"),
    OTHER("Other")
}

enum class CollectionType(val label: String) {
    WALK_IN("Walk-in"),
    HOME_COLLECTION("Home Collection")
}

enum class TubeType(val label: String, val capColorName: String) {
    EDTA("EDTA", "Purple Top"),
    SERUM("Serum/Plain", "Red/Gold Top"),
    FLUORIDE("Fluoride", "Grey Top"),
    URINE("Urine", "Amber Cup"),
    OTHER("Other", "Special")
}

enum class SampleStatus(val label: String, val stepIndex: Int) {
    REGISTERED("Registered", 0),
    SAMPLE_COLLECTED("Sample Collected", 1),
    IN_PROCESS("In-Process", 2),
    REPORT_READY("Report Ready", 3),
    DELIVERED("Delivered", 4);

    fun nextStatus(): SampleStatus? = when (this) {
        REGISTERED -> SAMPLE_COLLECTED
        SAMPLE_COLLECTED -> IN_PROCESS
        IN_PROCESS -> REPORT_READY
        REPORT_READY -> DELIVERED
        DELIVERED -> null
    }
}

enum class DiscountType(val symbol: String) {
    AMOUNT("₹"),
    PERCENT("%")
}

enum class PaymentMode(val label: String) {
    CASH("Cash"),
    UPI("UPI"),
    CARD("Card")
}

enum class CommissionType(val label: String) {
    PERCENT("% of Bill"),
    FIXED("Fixed ₹/Patient")
}

enum class ParameterInputType {
    NUMERIC,
    TEXT
}

enum class AbnormalFlag(val code: String) {
    NORMAL(""),
    HIGH("H"),
    LOW("L"),
    ABNORMAL_TEXT("*")
}

@JsonClass(generateAdapter = true)
data class TestParameter(
    val id: String,
    val name: String,
    val unit: String,
    val inputType: ParameterInputType = ParameterInputType.NUMERIC,
    val maleMin: Double? = null,
    val maleMax: Double? = null,
    val femaleMin: Double? = null,
    val femaleMax: Double? = null,
    val childMin: Double? = null,
    val childMax: Double? = null,
    val textReference: String = "",
    val autoFormulaHint: String? = null
) {
    fun resolveMinMax(age: Int, gender: Gender): Pair<Double?, Double?> {
        if (age in 0..13 && (childMin != null || childMax != null)) {
            return childMin to childMax
        }
        return when (gender) {
            Gender.FEMALE -> (femaleMin ?: maleMin) to (femaleMax ?: maleMax)
            else -> maleMin to maleMax
        }
    }

    fun formatReferenceInterval(age: Int, gender: Gender): String {
        if (inputType == ParameterInputType.TEXT || textReference.isNotBlank()) {
            return textReference.ifBlank { "-" }
        }
        val (min, max) = resolveMinMax(age, gender)
        return when {
            min != null && max != null -> "${formatNum(min)} - ${formatNum(max)}"
            min != null -> "> ${formatNum(min)}"
            max != null -> "< ${formatNum(max)}"
            else -> "-"
        }
    }

    fun evaluateFlag(rawValue: String, age: Int, gender: Gender): AbnormalFlag {
        val trimmed = rawValue.trim()
        if (trimmed.isEmpty()) return AbnormalFlag.NORMAL
        if (inputType == ParameterInputType.NUMERIC) {
            val numeric = trimmed.toDoubleOrNull() ?: return AbnormalFlag.NORMAL
            val (min, max) = resolveMinMax(age, gender)
            if (max != null && numeric > max) return AbnormalFlag.HIGH
            if (min != null && numeric < min) return AbnormalFlag.LOW
            return AbnormalFlag.NORMAL
        } else {
            val lower = trimmed.lowercase()
            return if (
                lower.contains("positive") ||
                lower.contains("reactive") ||
                lower.contains("+") ||
                lower.contains("1:160") ||
                lower.contains("1:320") ||
                lower.contains("1:640") ||
                lower.contains("turbid") ||
                lower.contains("cloudy")
            ) {
                AbnormalFlag.ABNORMAL_TEXT
            } else {
                AbnormalFlag.NORMAL
            }
        }
    }

    private fun formatNum(value: Double): String {
        return if (value % 1.0 == 0.0) value.toInt().toString() else value.toString()
    }
}

@JsonClass(generateAdapter = true)
data class TestDefinition(
    val id: String,
    val code: String,
    val name: String,
    val category: String,
    val tubeType: TubeType,
    val price: Double,
    val isPackage: Boolean = false,
    val includedTestIds: List<String> = emptyList(),
    val parameters: List<TestParameter> = emptyList()
)

@JsonClass(generateAdapter = true)
data class LabSettings(
    val id: Int = 1,
    val labName: String = "Diagnostic & Pathology Center",
    val address: String = "124 Medical Plaza, Civil Lines, New Delhi - 110054",
    val phone: String = "+91 98110 45210",
    val registrationNo: String = "REG/PATH/2026/DL-4829",
    val defaultCollectionCenter: String = "Main Center",
    val branches: List<String> = listOf("Main Center"),
    val pathologistName: String = "Dr. Ananya Sharma",
    val pathologistDegree: String = "MD (Pathology), Reg. No. DMC-44912",
    val technicianName: String = "Rajesh Verma (DMLT)"
) {
    fun effectiveBranches(): List<String> =
        (listOf(defaultCollectionCenter) + branches)
            .map { it.trim() }
            .filter { it.isNotBlank() }
            .distinct()
}

@JsonClass(generateAdapter = true)
data class Doctor(
    val id: String,
    val name: String,
    val degree: String,
    val clinicOrHospital: String,
    val phone: String = "",
    val commissionType: CommissionType = CommissionType.PERCENT,
    val commissionValue: Double = 15.0
)

@JsonClass(generateAdapter = true)
data class DoctorSettlement(
    val id: String,
    val doctorId: String,
    val amount: Double,
    val settledAt: Long,
    val note: String = ""
)

@JsonClass(generateAdapter = true)
data class PatientRecord(
    val id: String,
    val mobile: String,
    val name: String,
    val age: Int,
    val gender: Gender,
    val updatedAt: Long
)

@JsonClass(generateAdapter = true)
data class OrderedTestItem(
    val testId: String,
    val code: String,
    val name: String,
    val price: Double,
    val isPackage: Boolean = false
)

@JsonClass(generateAdapter = true)
data class LabOrder(
    val id: String,
    val sampleId: String,
    val patientId: String,
    val patientName: String,
    val patientAge: Int,
    val patientGender: Gender,
    val patientMobile: String,
    val doctorId: String?,
    val doctorName: String,
    val collectionCenter: String,
    val collectionType: CollectionType,
    val status: SampleStatus,
    val statusTimestamps: Map<String, Long>,
    val selectedTests: List<OrderedTestItem>,
    val subtotal: Double,
    val discountType: DiscountType,
    val discountValue: Double,
    val netPayable: Double,
    val amountPaid: Double,
    val balanceDue: Double,
    val paymentMode: PaymentMode,
    val createdAt: Long,
    val updatedAt: Long
)

@JsonClass(generateAdapter = true)
data class TestResultRecord(
    val orderId: String,
    val testId: String,
    val testCode: String,
    val testName: String,
    val parameterValues: Map<String, String>,
    val overriddenParams: List<String> = emptyList(),
    val notes: String = "",
    val updatedAt: Long
)

@JsonClass(generateAdapter = true)
data class InventoryItem(
    val id: String,
    val name: String,
    val category: String,
    val unit: String,
    val currentStock: Int,
    val minThreshold: Int,
    val lastUpdated: Long
) {
    val isLowStock: Boolean get() = currentStock <= minThreshold
}

@JsonClass(generateAdapter = true)
data class ExpenseRecord(
    val id: String,
    val title: String,
    val category: String,
    val amount: Double,
    val paymentMode: PaymentMode,
    val timestamp: Long,
    val notes: String = ""
)

@JsonClass(generateAdapter = true)
data class LimsBackupPayload(
    val version: Int = 1,
    val exportedAt: Long,
    val settings: LabSettings,
    val doctors: List<Doctor>,
    val doctorSettlements: List<DoctorSettlement>,
    val tests: List<TestDefinition>,
    val patients: List<PatientRecord>,
    val orders: List<LabOrder>,
    val results: List<TestResultRecord>,
    val inventory: List<InventoryItem>,
    val expenses: List<ExpenseRecord>
)
