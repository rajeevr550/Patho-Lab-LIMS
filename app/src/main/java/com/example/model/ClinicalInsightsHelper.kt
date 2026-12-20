package com.example.model

import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import kotlin.math.abs

enum class CriticalLevel(val label: String) {
    NONE(""),
    CRITICAL_LOW("CRITICAL LOW"),
    CRITICAL_HIGH("CRITICAL HIGH")
}

data class CriticalFinding(
    val testCode: String,
    val paramId: String,
    val paramName: String,
    val value: String,
    val unit: String,
    val level: CriticalLevel
)

data class ParameterDelta(
    val previousValue: String,
    val previousDateMillis: Long,
    val numericDiff: Double?,
    val percentChange: Double?
) {
    fun formatSummary(): String {
        val dateStr = SimpleDateFormat("dd MMM", Locale.getDefault()).format(Date(previousDateMillis))
        val diffStr = numericDiff?.let { d ->
            when {
                d > 0.001 -> " • ↑ +${formatCompact(d)}"
                d < -0.001 -> " • ↓ ${formatCompact(d)}"
                else -> " • → 0"
            }
        } ?: ""
        return "Prev ($dateStr): $previousValue$diffStr"
    }

    private fun formatCompact(v: Double): String {
        val rounded = (v * 100.0).toLong() / 100.0
        return if (rounded % 1.0 == 0.0) rounded.toInt().toString() else String.format(Locale.US, "%.1f", rounded)
    }
}

data class TrendPoint(
    val orderId: String,
    val sampleId: String,
    val timestamp: Long,
    val numericValue: Double,
    val rawValue: String
)

enum class TatSeverity {
    COMPLETED,
    ON_TRACK,
    WARNING,
    BREACHED
}

data class TatInfo(
    val elapsedMinutes: Long,
    val label: String,
    val severity: TatSeverity
)

object ClinicalInsightsHelper {

    private data class PanicRange(val low: Double?, val high: Double?)

    private fun resolvePanicRange(param: TestParameter): PanicRange? {
        val key = "${param.id} ${param.name}".lowercase(Locale.US)
        return when {
            key.contains("hb") && !key.contains("hba1c") && !key.contains("mch") -> PanicRange(low = 7.0, high = 20.0)
            key.contains("platelet") || key.contains("plt") -> PanicRange(low = 50000.0, high = 1000000.0)
            key.contains("wbc") || key.contains("tlc") || key.contains("total leucocyte") -> PanicRange(low = 2000.0, high = 30000.0)
            key.contains("glucose") || key.contains("fbs") || key.contains("ppbs") || key.contains("rbs") || key.contains("blood sugar") -> PanicRange(low = 50.0, high = 400.0)
            key.contains("hba1c") -> PanicRange(low = null, high = 11.0)
            key.contains("potassium") || key == "k" || key == "elec_k" || key == "kft_k" -> PanicRange(low = 2.8, high = 6.2)
            key.contains("sodium") || key == "na" || key == "elec_na" || key == "kft_na" -> PanicRange(low = 120.0, high = 160.0)
            key.contains("creatinine") && !key.contains("urine") -> PanicRange(low = null, high = 5.0)
            key.contains("bilirubin total") || key.contains("tbil") || key.contains("bili_total") -> PanicRange(low = null, high = 12.0)
            key.contains("sgot") || key.contains("sgpt") || key.contains("ast") || key.contains("alt") -> PanicRange(low = null, high = 500.0)
            key.contains("tsh") -> PanicRange(low = 0.05, high = 40.0)
            key.contains("urea") && !key.contains("bun") -> PanicRange(low = null, high = 120.0)
            key.contains("calcium") -> PanicRange(low = 6.5, high = 13.0)
            key.contains("troponin") || key.contains("tropi") -> PanicRange(low = null, high = 0.4)
            key.contains("d-dimer") || key.contains("ddimer") -> PanicRange(low = null, high = 1000.0)
            key.contains("inr") && key.contains("pt") -> PanicRange(low = null, high = 4.5)
            key.contains("amylase") || key.contains("lipase") -> PanicRange(low = null, high = 400.0)
            else -> null
        }
    }

    fun evaluateCritical(param: TestParameter, rawValue: String): CriticalLevel {
        if (param.inputType != ParameterInputType.NUMERIC) return CriticalLevel.NONE
        val num = rawValue.trim().toDoubleOrNull() ?: return CriticalLevel.NONE
        val panic = resolvePanicRange(param) ?: return CriticalLevel.NONE
        if (panic.low != null && num <= panic.low) return CriticalLevel.CRITICAL_LOW
        if (panic.high != null && num >= panic.high) return CriticalLevel.CRITICAL_HIGH
        return CriticalLevel.NONE
    }

    fun collectCriticalFindings(
        resolvedTests: List<TestDefinition>,
        valuesByTestId: Map<String, Map<String, String>>
    ): List<CriticalFinding> {
        val findings = mutableListOf<CriticalFinding>()
        resolvedTests.forEach { test ->
            val values = valuesByTestId[test.id].orEmpty()
            test.parameters.forEach { param ->
                val raw = values[param.id].orEmpty().trim()
                if (raw.isNotEmpty()) {
                    val lvl = evaluateCritical(param, raw)
                    if (lvl != CriticalLevel.NONE) {
                        findings.add(
                            CriticalFinding(
                                testCode = test.code,
                                paramId = param.id,
                                paramName = param.name,
                                value = raw,
                                unit = param.unit,
                                level = lvl
                            )
                        )
                    }
                }
            }
        }
        return findings
    }

    fun findOrderCriticalCount(
        order: LabOrder,
        allTests: List<TestDefinition>,
        allResults: List<TestResultRecord>
    ): Int {
        val orderResults = allResults.filter { it.orderId == order.id }.associateBy { it.testId }
        if (orderResults.isEmpty()) return 0
        val testsById = allTests.associateBy { it.id }
        var count = 0
        orderResults.forEach { (testId, record) ->
            val def = testsById[testId] ?: return@forEach
            def.parameters.forEach { p ->
                val raw = record.parameterValues[p.id].orEmpty()
                if (raw.isNotBlank() && evaluateCritical(p, raw) != CriticalLevel.NONE) {
                    count++
                }
            }
        }
        return count
    }

    fun isSamePatient(a: LabOrder, b: LabOrder): Boolean {
        val mobA = a.patientMobile.filter { it.isDigit() }.takeLast(10)
        val mobB = b.patientMobile.filter { it.isDigit() }.takeLast(10)
        if (mobA.length >= 8 && mobA == mobB) return true
        return a.patientName.trim().equals(b.patientName.trim(), ignoreCase = true) &&
            a.patientGender == b.patientGender &&
            abs(a.patientAge - b.patientAge) <= 2
    }

    fun findPatientOrders(targetOrder: LabOrder, allOrders: List<LabOrder>): List<LabOrder> {
        return allOrders
            .filter { isSamePatient(targetOrder, it) }
            .sortedByDescending { it.createdAt }
    }

    fun findPreviousParameterDelta(
        currentOrder: LabOrder,
        testId: String,
        paramId: String,
        currentRawValue: String,
        allOrders: List<LabOrder>,
        allResults: List<TestResultRecord>
    ): ParameterDelta? {
        val priorOrders = allOrders
            .filter { it.id != currentOrder.id && it.createdAt < currentOrder.createdAt && isSamePatient(currentOrder, it) }
            .sortedByDescending { it.createdAt }
        if (priorOrders.isEmpty()) return null

        val resultsByOrderAndTest = allResults.associateBy { "${it.orderId}|${it.testId}" }
        for (prevOrder in priorOrders) {
            val prevRec = resultsByOrderAndTest["${prevOrder.id}|$testId"]
                ?: allResults.firstOrNull { it.orderId == prevOrder.id && it.parameterValues.containsKey(paramId) }
            val prevVal = prevRec?.parameterValues?.get(paramId)?.trim().orEmpty()
            if (prevVal.isNotEmpty()) {
                val curNum = currentRawValue.trim().toDoubleOrNull()
                val prevNum = prevVal.toDoubleOrNull()
                val diff = if (curNum != null && prevNum != null) curNum - prevNum else null
                val pct = if (diff != null && prevNum != null && abs(prevNum) > 0.0001) {
                    (diff / prevNum) * 100.0
                } else null
                return ParameterDelta(
                    previousValue = prevVal,
                    previousDateMillis = prevOrder.createdAt,
                    numericDiff = diff,
                    percentChange = pct
                )
            }
        }
        return null
    }

    fun buildParameterTrend(
        patientOrders: List<LabOrder>,
        paramId: String,
        allResults: List<TestResultRecord>
    ): List<TrendPoint> {
        val ordered = patientOrders.sortedBy { it.createdAt }
        val resultsByOrder = allResults.groupBy { it.orderId }
        val points = mutableListOf<TrendPoint>()
        ordered.forEach { o ->
            val recs = resultsByOrder[o.id].orEmpty()
            val matchVal = recs.firstNotNullOfOrNull { it.parameterValues[paramId]?.takeIf { v -> v.isNotBlank() } }
            val num = matchVal?.trim()?.toDoubleOrNull()
            if (matchVal != null && num != null) {
                points.add(
                    TrendPoint(
                        orderId = o.id,
                        sampleId = o.sampleId,
                        timestamp = o.createdAt,
                        numericValue = num,
                        rawValue = matchVal.trim()
                    )
                )
            }
        }
        return points
    }

    fun computeTat(order: LabOrder, nowMillis: Long = System.currentTimeMillis()): TatInfo {
        val endMillis = when (order.status) {
            SampleStatus.REPORT_READY -> order.statusTimestamps[SampleStatus.REPORT_READY.name] ?: order.updatedAt
            SampleStatus.DELIVERED -> order.statusTimestamps[SampleStatus.REPORT_READY.name]
                ?: order.statusTimestamps[SampleStatus.DELIVERED.name]
                ?: order.updatedAt
            else -> nowMillis
        }
        val mins = ((endMillis - order.createdAt).coerceAtLeast(0L)) / 60_000L
        val label = when {
            mins < 60 -> "${mins}m"
            mins < 24 * 60 -> "${mins / 60}h ${mins % 60}m"
            else -> "${mins / (24 * 60)}d ${(mins % (24 * 60)) / 60}h"
        }
        val severity = when {
            order.status == SampleStatus.REPORT_READY || order.status == SampleStatus.DELIVERED -> TatSeverity.COMPLETED
            mins >= 240 -> TatSeverity.BREACHED
            mins >= 120 -> TatSeverity.WARNING
            else -> TatSeverity.ON_TRACK
        }
        return TatInfo(elapsedMinutes = mins, label = label, severity = severity)
    }

    fun buildDailyMisCsv(
        settings: LabSettings,
        orders: List<LabOrder>,
        expenses: List<ExpenseRecord>,
        branchLabel: String
    ): String {
        val sdf = SimpleDateFormat("yyyy-MM-dd HH:mm", Locale.US)
        fun csvCell(s: String): String = "\"${s.replace("\"", "\"\"")}\""
        val sb = StringBuilder()
        sb.appendLine("Lab Name,${csvCell(settings.labName)},Branch,${csvCell(branchLabel)}")
        sb.appendLine("Sample ID,Date,Patient,Age/Sex,Mobile,Ref Doctor,Branch,Type,Tests,Status,Subtotal,Net Bill,Paid,Due,Mode")
        orders.sortedByDescending { it.createdAt }.forEach { o ->
            sb.appendLine(
                listOf(
                    csvCell(o.sampleId),
                    csvCell(sdf.format(Date(o.createdAt))),
                    csvCell(o.patientName),
                    csvCell("${o.patientAge}Y/${o.patientGender.label}"),
                    csvCell(o.patientMobile),
                    csvCell(o.doctorName),
                    csvCell(o.collectionCenter),
                    csvCell(o.collectionType.label),
                    csvCell(o.selectedTests.joinToString(" + ") { it.code }),
                    csvCell(o.status.label),
                    o.subtotal.toInt().toString(),
                    o.netPayable.toInt().toString(),
                    o.amountPaid.toInt().toString(),
                    o.balanceDue.toInt().toString(),
                    csvCell(o.paymentMode.label)
                ).joinToString(",")
            )
        }
        val cashTotal = orders.filter { it.paymentMode == PaymentMode.CASH }.sumOf { it.amountPaid }
        val upiTotal = orders.filter { it.paymentMode == PaymentMode.UPI }.sumOf { it.amountPaid }
        val cardTotal = orders.filter { it.paymentMode == PaymentMode.CARD }.sumOf { it.amountPaid }
        val totalExp = expenses.sumOf { it.amount }
        sb.appendLine()
        sb.appendLine("SUMMARY,Total Orders,${orders.size},Net Billed,${orders.sumOf { it.netPayable }.toInt()}")
        sb.appendLine("CASH,${cashTotal.toInt()},UPI,${upiTotal.toInt()},CARD,${cardTotal.toInt()}")
        sb.appendLine("EXPENSES,${totalExp.toInt()},NET CASH IN HAND,${(cashTotal - totalExp).toInt()},PENDING DUES,${orders.sumOf { it.balanceDue }.toInt()}")
        return sb.toString()
    }

    const val REJECT_KEY_PREFIX = "REJECTED_REASON::"
    const val RECOLLECTED_KEY = "RECOLLECTED_AT"

    val SAMPLE_REJECTION_REASONS = listOf(
        "Hemolyzed Sample",
        "Clotted EDTA Vial",
        "Insufficient Quantity (QNS)",
        "Wrong Tube / Anticoagulant",
        "Lipemic / Turbid Sample",
        "Unlabeled / ID Mismatch",
        "Leaked / Damaged Container"
    )

    fun getSampleRejectionState(order: LabOrder): SampleRejectionState {
        val history = order.statusTimestamps.entries
            .filter { it.key.startsWith(REJECT_KEY_PREFIX) }
            .map { (k, ts) ->
                SampleRejectionRecord(
                    reason = k.removePrefix(REJECT_KEY_PREFIX).ifBlank { "Sample Rejected" },
                    rejectedAt = ts
                )
            }
            .sortedByDescending { it.rejectedAt }
        val latest = history.firstOrNull()
        val recollectedAt = order.statusTimestamps[RECOLLECTED_KEY]
        val isPending = latest != null && (recollectedAt == null || recollectedAt < latest.rejectedAt)
        return SampleRejectionState(
            isPendingRecollection = isPending,
            latestReason = latest?.reason,
            latestRejectedAt = latest?.rejectedAt,
            lastRecollectedAt = recollectedAt,
            history = history
        )
    }

    fun isCultureTest(test: TestDefinition): Boolean {
        return test.category.equals("Microbiology", ignoreCase = true) ||
            test.code.contains("CULTURE", ignoreCase = true) ||
            test.parameters.any { it.id.startsWith("abx_") }
    }

    fun isAntibioticParam(param: TestParameter): Boolean = param.id.startsWith("abx_")

    fun isDescriptiveTest(test: TestDefinition): Boolean {
        return test.category.contains("Histopath", ignoreCase = true) ||
            test.code.contains("HISTO", ignoreCase = true) ||
            test.parameters.any { it.id.startsWith("desc_") }
    }

    fun isDescriptiveParam(param: TestParameter): Boolean = param.id.startsWith("desc_")

    fun cultureSterilePreset(test: TestDefinition): Map<String, String> {
        val map = mutableMapOf<String, String>()
        test.parameters.forEach { p ->
            when {
                p.id.endsWith("specimen") -> map[p.id] = if (test.code.contains("BLOOD", true)) "Venous Blood (Aerobic Bottle)" else "Mid-Stream Clean Catch Urine"
                p.id.endsWith("incubation") -> map[p.id] = "Aerobic Incubation at 37°C for 48 Hours"
                p.id.endsWith("growth") -> map[p.id] = "No Significant Bacterial Growth Isolated after 48 hrs of incubation"
                p.id.endsWith("organism") -> map[p.id] = "Nil (Sterile)"
                p.id.endsWith("colony") -> map[p.id] = "Not Applicable"
                p.id.endsWith("gram") -> map[p.id] = "No bacteria / pus cells seen"
                p.id.startsWith("abx_") -> map[p.id] = ""
            }
        }
        return map
    }

    fun cultureEcoliPreset(test: TestDefinition): Map<String, String> {
        val map = mutableMapOf<String, String>()
        test.parameters.forEach { p ->
            when {
                p.id.endsWith("specimen") -> map[p.id] = if (test.code.contains("BLOOD", true)) "Venous Blood (Aerobic Bottle)" else "Mid-Stream Clean Catch Urine"
                p.id.endsWith("incubation") -> map[p.id] = "Aerobic Culture on CLED / MacConkey Agar (37°C, 24–48 hrs)"
                p.id.endsWith("growth") -> map[p.id] = "Significant Pure Bacterial Growth Isolated"
                p.id.endsWith("organism") -> map[p.id] = "Escherichia coli (E. coli)"
                p.id.endsWith("colony") -> map[p.id] = "> 100,000 CFU/mL (Significant Bacteriuria)"
                p.id.endsWith("gram") -> map[p.id] = "Gram-negative bacilli seen"
                p.id == "abx_amoxclav" -> map[p.id] = "I"
                p.id == "abx_cipro" -> map[p.id] = "R"
                p.id == "abx_nitro" -> map[p.id] = "S"
                p.id == "abx_cefixime" -> map[p.id] = "R"
                p.id == "abx_amikacin" -> map[p.id] = "S"
                p.id == "abx_gentamicin" -> map[p.id] = "S"
                p.id == "abx_meropenem" -> map[p.id] = "S"
                p.id == "abx_piptaz" -> map[p.id] = "S"
                p.id == "abx_norflox" -> map[p.id] = "R"
                p.id == "abx_doxy" -> map[p.id] = "I"
            }
        }
        return map
    }

    fun descriptiveBiopsyPreset(): Map<String, String> = mapOf(
        "desc_specimen" to "Excision biopsy specimen received in 10% neutral buffered formalin.",
        "desc_gross" to "Received single greyish-white soft tissue piece measuring 1.4 x 1.0 x 0.6 cm. Cut surface is firm, homogeneous, and grey-white. Entire tissue submitted for processing.",
        "desc_micro" to "H&E stained sections show stratified squamous epithelium with underlying fibrocollagenous stroma showing mild chronic inflammatory cell infiltrate composed of lymphocytes and plasma cells. No cellular atypia, dysplasia, or evidence of malignancy seen.",
        "desc_stain" to "H&E (Routine); Special stains not required.",
        "desc_impression" to "BENIGN CHRONIC NON-SPECIFIC INFLAMMATION. NEGATIVE FOR MALIGNANCY."
    )
}

data class SampleRejectionRecord(
    val reason: String,
    val rejectedAt: Long
)

data class SampleRejectionState(
    val isPendingRecollection: Boolean,
    val latestReason: String?,
    val latestRejectedAt: Long?,
    val lastRecollectedAt: Long?,
    val history: List<SampleRejectionRecord>
)
