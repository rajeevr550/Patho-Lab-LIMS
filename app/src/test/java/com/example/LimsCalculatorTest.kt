package com.example

import com.example.data.DefaultLabCatalog
import com.example.model.AbnormalFlag
import com.example.model.Gender
import com.example.model.LabAutoCalculator
import org.junit.Assert.assertEquals
import org.junit.Test

class LimsCalculatorTest {

    @Test
    fun lftAutoCalculationsComputeIndirectGlobulinAndAgRatio() {
        val inputs = mapOf(
            "lft_bili_total" to "2.4",
            "lft_bili_direct" to "0.6",
            "lft_total_protein" to "7.5",
            "lft_albumin" to "4.2"
        )
        val result = LabAutoCalculator.applyAutoCalculations("LFT", inputs, emptySet())
        assertEquals("1.80", result["lft_bili_indirect"])
        assertEquals("3.30", result["lft_globulin"])
        assertEquals("1.27", result["lft_ag_ratio"])
    }

    @Test
    fun lipidAutoCalculationsComputeVldlAndLdl() {
        val inputs = mapOf(
            "lip_total_chol" to "238",
            "lip_tg" to "195",
            "lip_hdl" to "38"
        )
        val result = LabAutoCalculator.applyAutoCalculations("LIPID", inputs, emptySet())
        assertEquals("39.0", result["lip_vldl"])
        assertEquals("161.0", result["lip_ldl"])
    }

    @Test
    fun cbcAutoCalculationsComputeMcvMchMchcAndRespectOverride() {
        val inputs = mapOf(
            "cbc_hb" to "15.0",
            "cbc_rbc" to "5.0",
            "cbc_pcv" to "45.0",
            "cbc_mcv" to "92.5"
        )
        val result = LabAutoCalculator.applyAutoCalculations("CBC", inputs, setOf("cbc_mcv"))
        assertEquals("92.5", result["cbc_mcv"]) // overridden preserved
        assertEquals("30.0", result["cbc_mch"]) // (15*10)/5 = 30.0
        assertEquals("33.3", result["cbc_mchc"]) // (15*100)/45 = 33.3
    }

    @Test
    fun hemoglobinFlagsRespectGenderAndAgeRanges() {
        val cbc = DefaultLabCatalog.defaultTests().first { it.code == "CBC" }
        val hbParam = cbc.parameters.first { it.id == "cbc_hb" }

        // 12.5 is LOW for adult male (13.0-17.0), NORMAL for adult female (12.0-15.5)
        assertEquals(AbnormalFlag.LOW, hbParam.evaluateFlag("12.5", 30, Gender.MALE))
        assertEquals(AbnormalFlag.NORMAL, hbParam.evaluateFlag("12.5", 30, Gender.FEMALE))
        assertEquals(AbnormalFlag.HIGH, hbParam.evaluateFlag("16.0", 30, Gender.FEMALE))
    }
}
