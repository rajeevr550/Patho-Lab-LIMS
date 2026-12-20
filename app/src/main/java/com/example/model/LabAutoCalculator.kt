package com.example.model

import java.util.Locale
import kotlin.math.pow

object LabAutoCalculator {

    /**
     * Applies auto-calculations for LFT, Lipid Profile, CBC, KFT, HbA1c, PT/INR, Iron Studies, and Microalbumin ACR
     * while respecting manual overrides.
     */
    fun applyAutoCalculations(
        testCode: String,
        currentValues: Map<String, String>,
        overriddenParamIds: Set<String>
    ): Map<String, String> {
        val updated = currentValues.toMutableMap()
        val code = testCode.uppercase(Locale.US)

        when {
            code.contains("LFT") -> {
                val totalBili = updated["lft_bili_total"]?.toDoubleOrNull()
                val directBili = updated["lft_bili_direct"]?.toDoubleOrNull()
                if (!overriddenParamIds.contains("lft_bili_indirect") && totalBili != null && directBili != null) {
                    val indirect = (totalBili - directBili).coerceAtLeast(0.0)
                    updated["lft_bili_indirect"] = formatDecimal(indirect, 2)
                }

                val totalProtein = updated["lft_total_protein"]?.toDoubleOrNull()
                val albumin = updated["lft_albumin"]?.toDoubleOrNull()
                if (!overriddenParamIds.contains("lft_globulin") && totalProtein != null && albumin != null) {
                    val globulin = (totalProtein - albumin).coerceAtLeast(0.0)
                    updated["lft_globulin"] = formatDecimal(globulin, 2)
                }

                val globulinVal = updated["lft_globulin"]?.toDoubleOrNull()
                if (!overriddenParamIds.contains("lft_ag_ratio") && albumin != null && globulinVal != null && globulinVal > 0.0) {
                    val agRatio = albumin / globulinVal
                    updated["lft_ag_ratio"] = formatDecimal(agRatio, 2)
                }
            }

            code.contains("LIPID") -> {
                val tc = updated["lip_total_chol"]?.toDoubleOrNull()
                val tg = updated["lip_tg"]?.toDoubleOrNull()
                val hdl = updated["lip_hdl"]?.toDoubleOrNull()

                if (!overriddenParamIds.contains("lip_vldl") && tg != null) {
                    val vldl = (tg / 5.0).coerceAtLeast(0.0)
                    updated["lip_vldl"] = formatDecimal(vldl, 1)
                }

                val vldlVal = updated["lip_vldl"]?.toDoubleOrNull()
                if (!overriddenParamIds.contains("lip_ldl") && tc != null && hdl != null && vldlVal != null) {
                    val ldl = (tc - hdl - vldlVal).coerceAtLeast(0.0)
                    updated["lip_ldl"] = formatDecimal(ldl, 1)
                }

                if (!overriddenParamIds.contains("lip_non_hdl") && tc != null && hdl != null) {
                    updated["lip_non_hdl"] = formatDecimal((tc - hdl).coerceAtLeast(0.0), 1)
                }
                if (!overriddenParamIds.contains("lip_ratio") && tc != null && hdl != null && hdl > 0.0) {
                    updated["lip_ratio"] = formatDecimal(tc / hdl, 2)
                }
            }

            code.contains("CBC") -> {
                val hb = updated["cbc_hb"]?.toDoubleOrNull()
                val rbc = updated["cbc_rbc"]?.toDoubleOrNull()
                val pcv = updated["cbc_pcv"]?.toDoubleOrNull()

                if (!overriddenParamIds.contains("cbc_mcv") && pcv != null && rbc != null && rbc > 0.0) {
                    updated["cbc_mcv"] = formatDecimal((pcv * 10.0) / rbc, 1)
                }
                if (!overriddenParamIds.contains("cbc_mch") && hb != null && rbc != null && rbc > 0.0) {
                    updated["cbc_mch"] = formatDecimal((hb * 10.0) / rbc, 1)
                }
                if (!overriddenParamIds.contains("cbc_mchc") && hb != null && pcv != null && pcv > 0.0) {
                    updated["cbc_mchc"] = formatDecimal((hb * 100.0) / pcv, 1)
                }
            }

            code.contains("KFT") || code.contains("RFT") -> {
                val urea = updated["kft_urea"]?.toDoubleOrNull()
                if (!overriddenParamIds.contains("kft_bun") && urea != null) {
                    updated["kft_bun"] = formatDecimal(urea * 0.467, 1)
                }
            }

            code.contains("HBA1C") -> {
                val a1c = updated["hba1c_val"]?.toDoubleOrNull()
                if (!overriddenParamIds.contains("hba1c_eag") && a1c != null && a1c > 0.0) {
                    updated["hba1c_eag"] = formatDecimal((28.7 * a1c - 46.7).coerceAtLeast(0.0), 0)
                }
            }

            code.contains("IRON") -> {
                val iron = updated["iron_serum"]?.toDoubleOrNull()
                val tibc = updated["iron_tibc"]?.toDoubleOrNull()
                if (!overriddenParamIds.contains("iron_uibc") && iron != null && tibc != null) {
                    updated["iron_uibc"] = formatDecimal((tibc - iron).coerceAtLeast(0.0), 1)
                }
                if (!overriddenParamIds.contains("iron_tsat") && iron != null && tibc != null && tibc > 0.0) {
                    updated["iron_tsat"] = formatDecimal(((iron / tibc) * 100.0).coerceIn(0.0, 100.0), 1)
                }
            }

            code.contains("PT_INR") || code == "PT" -> {
                val pt = updated["pt_patient"]?.toDoubleOrNull()
                val ctrl = updated["pt_control"]?.toDoubleOrNull()
                if (!overriddenParamIds.contains("pt_inr") && pt != null && ctrl != null && ctrl > 0.0) {
                    val inr = (pt / ctrl).pow(1.1)
                    updated["pt_inr"] = formatDecimal(inr, 2)
                }
            }

            code.contains("MICROALB") || code.contains("UPCR") -> {
                val alb = updated["ua_micro"]?.toDoubleOrNull()
                val creat = updated["ua_creat"]?.toDoubleOrNull()
                if (!overriddenParamIds.contains("ua_acr") && alb != null && creat != null && creat > 0.0) {
                    updated["ua_acr"] = formatDecimal((alb * 100.0) / creat, 1)
                }
            }
        }
        return updated
    }

    fun isAutoCalculatedParam(testCode: String, paramId: String): Boolean {
        val code = testCode.uppercase(Locale.US)
        return when {
            code.contains("LFT") -> paramId in setOf("lft_bili_indirect", "lft_globulin", "lft_ag_ratio")
            code.contains("LIPID") -> paramId in setOf("lip_vldl", "lip_ldl", "lip_non_hdl", "lip_ratio")
            code.contains("CBC") -> paramId in setOf("cbc_mcv", "cbc_mch", "cbc_mchc")
            code.contains("KFT") || code.contains("RFT") -> paramId == "kft_bun"
            code.contains("HBA1C") -> paramId == "hba1c_eag"
            code.contains("IRON") -> paramId in setOf("iron_uibc", "iron_tsat")
            code.contains("PT_INR") || code == "PT" -> paramId == "pt_inr"
            code.contains("MICROALB") || code.contains("UPCR") -> paramId == "ua_acr"
            else -> false
        }
    }

    private fun formatDecimal(value: Double, decimals: Int): String {
        return String.format(Locale.US, "%.${decimals}f", value)
    }
}
