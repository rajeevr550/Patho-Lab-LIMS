package com.example.data

import com.example.model.*
import java.util.UUID

object DefaultLabCatalog {

    fun defaultSettings(): LabSettings = LabSettings()

    fun defaultTests(): List<TestDefinition> = listOf(
        TestDefinition(
            id = "test_cbc",
            code = "CBC",
            name = "Complete Blood Count (CBC)",
            category = "Hematology",
            tubeType = TubeType.EDTA,
            price = 350.0,
            parameters = listOf(
                TestParameter("cbc_hb", "Hemoglobin (Hb)", "g/dL", ParameterInputType.NUMERIC, 13.0, 17.0, 12.0, 15.5, 11.0, 14.5),
                TestParameter("cbc_wbc", "Total WBC Count (TLC)", "cells/µL", ParameterInputType.NUMERIC, 4000.0, 11000.0, 4000.0, 11000.0, 5000.0, 13500.0),
                TestParameter("cbc_rbc", "RBC Count", "million/µL", ParameterInputType.NUMERIC, 4.5, 5.9, 3.8, 5.2, 4.0, 5.2),
                TestParameter("cbc_plt", "Platelet Count", "lakhs/µL", ParameterInputType.NUMERIC, 1.5, 4.5, 1.5, 4.5, 1.5, 4.5),
                TestParameter("cbc_pcv", "PCV / Hematocrit", "%", ParameterInputType.NUMERIC, 40.0, 50.0, 36.0, 46.0, 34.0, 42.0),
                TestParameter("cbc_mcv", "MCV", "fL", ParameterInputType.NUMERIC, 80.0, 100.0, 80.0, 100.0, 75.0, 95.0, autoFormulaHint = "(PCV × 10) / RBC"),
                TestParameter("cbc_mch", "MCH", "pg", ParameterInputType.NUMERIC, 27.0, 32.0, 27.0, 32.0, 25.0, 31.0, autoFormulaHint = "(Hb × 10) / RBC"),
                TestParameter("cbc_mchc", "MCHC", "g/dL", ParameterInputType.NUMERIC, 32.0, 36.0, 32.0, 36.0, 31.0, 35.5, autoFormulaHint = "(Hb × 100) / PCV"),
                TestParameter("cbc_neut", "Neutrophils", "%", ParameterInputType.NUMERIC, 40.0, 75.0, 40.0, 75.0, 35.0, 65.0),
                TestParameter("cbc_lymph", "Lymphocytes", "%", ParameterInputType.NUMERIC, 20.0, 45.0, 20.0, 45.0, 25.0, 55.0),
                TestParameter("cbc_mono", "Monocytes", "%", ParameterInputType.NUMERIC, 2.0, 10.0, 2.0, 10.0, 2.0, 10.0),
                TestParameter("cbc_eos", "Eosinophils", "%", ParameterInputType.NUMERIC, 1.0, 6.0, 1.0, 6.0, 1.0, 6.0),
                TestParameter("cbc_baso", "Basophils", "%", ParameterInputType.NUMERIC, 0.0, 2.0, 0.0, 2.0, 0.0, 2.0)
            )
        ),
        TestDefinition(
            id = "test_lft",
            code = "LFT",
            name = "Liver Function Test (LFT)",
            category = "Biochemistry",
            tubeType = TubeType.SERUM,
            price = 650.0,
            parameters = listOf(
                TestParameter("lft_bili_total", "Total Bilirubin", "mg/dL", ParameterInputType.NUMERIC, 0.2, 1.2, 0.2, 1.2, 0.2, 1.0),
                TestParameter("lft_bili_direct", "Direct Bilirubin", "mg/dL", ParameterInputType.NUMERIC, 0.0, 0.3, 0.0, 0.3, 0.0, 0.3),
                TestParameter("lft_bili_indirect", "Indirect Bilirubin", "mg/dL", ParameterInputType.NUMERIC, 0.1, 0.9, 0.1, 0.9, 0.1, 0.8, autoFormulaHint = "Total - Direct"),
                TestParameter("lft_sgot", "SGOT (AST)", "U/L", ParameterInputType.NUMERIC, 5.0, 40.0, 5.0, 35.0, 10.0, 45.0),
                TestParameter("lft_sgpt", "SGPT (ALT)", "U/L", ParameterInputType.NUMERIC, 5.0, 41.0, 5.0, 33.0, 5.0, 35.0),
                TestParameter("lft_alp", "Alkaline Phosphatase (ALP)", "U/L", ParameterInputType.NUMERIC, 40.0, 130.0, 35.0, 120.0, 60.0, 300.0),
                TestParameter("lft_ggt", "Gamma GT (GGT)", "U/L", ParameterInputType.NUMERIC, 8.0, 61.0, 5.0, 36.0, 5.0, 32.0),
                TestParameter("lft_total_protein", "Total Protein", "g/dL", ParameterInputType.NUMERIC, 6.4, 8.3, 6.4, 8.3, 6.0, 8.0),
                TestParameter("lft_albumin", "Serum Albumin", "g/dL", ParameterInputType.NUMERIC, 3.5, 5.2, 3.5, 5.2, 3.4, 5.0),
                TestParameter("lft_globulin", "Serum Globulin", "g/dL", ParameterInputType.NUMERIC, 2.0, 3.5, 2.0, 3.5, 2.0, 3.5, autoFormulaHint = "Total Protein - Albumin"),
                TestParameter("lft_ag_ratio", "A/G Ratio", "Ratio", ParameterInputType.NUMERIC, 1.1, 2.2, 1.1, 2.2, 1.1, 2.2, autoFormulaHint = "Albumin / Globulin")
            )
        ),
        TestDefinition(
            id = "test_kft",
            code = "KFT",
            name = "Kidney Function Test (KFT / RFT)",
            category = "Biochemistry",
            tubeType = TubeType.SERUM,
            price = 600.0,
            parameters = listOf(
                TestParameter("kft_urea", "Blood Urea", "mg/dL", ParameterInputType.NUMERIC, 15.0, 40.0, 15.0, 40.0, 10.0, 35.0),
                TestParameter("kft_bun", "Blood Urea Nitrogen (BUN)", "mg/dL", ParameterInputType.NUMERIC, 7.0, 20.0, 7.0, 20.0, 5.0, 18.0, autoFormulaHint = "Urea × 0.467"),
                TestParameter("kft_creat", "Serum Creatinine", "mg/dL", ParameterInputType.NUMERIC, 0.7, 1.3, 0.6, 1.1, 0.3, 0.7),
                TestParameter("kft_uric", "Serum Uric Acid", "mg/dL", ParameterInputType.NUMERIC, 3.5, 7.2, 2.6, 6.0, 2.5, 5.5),
                TestParameter("kft_na", "Serum Sodium (Na+)", "mEq/L", ParameterInputType.NUMERIC, 135.0, 145.0, 135.0, 145.0, 135.0, 145.0),
                TestParameter("kft_k", "Serum Potassium (K+)", "mEq/L", ParameterInputType.NUMERIC, 3.5, 5.1, 3.5, 5.1, 3.5, 5.1),
                TestParameter("kft_cl", "Serum Chloride (Cl-)", "mEq/L", ParameterInputType.NUMERIC, 98.0, 107.0, 98.0, 107.0, 98.0, 107.0)
            )
        ),
        TestDefinition(
            id = "test_lipid",
            code = "LIPID",
            name = "Lipid Profile",
            category = "Biochemistry",
            tubeType = TubeType.SERUM,
            price = 550.0,
            parameters = listOf(
                TestParameter("lip_total_chol", "Total Cholesterol", "mg/dL", ParameterInputType.NUMERIC, 100.0, 200.0, 100.0, 200.0, 100.0, 170.0),
                TestParameter("lip_tg", "Triglycerides", "mg/dL", ParameterInputType.NUMERIC, 30.0, 150.0, 30.0, 150.0, 30.0, 125.0),
                TestParameter("lip_hdl", "HDL Cholesterol", "mg/dL", ParameterInputType.NUMERIC, 40.0, 60.0, 50.0, 65.0, 40.0, 65.0),
                TestParameter("lip_vldl", "VLDL Cholesterol", "mg/dL", ParameterInputType.NUMERIC, 5.0, 30.0, 5.0, 30.0, 5.0, 25.0, autoFormulaHint = "Triglycerides / 5"),
                TestParameter("lip_ldl", "LDL Cholesterol", "mg/dL", ParameterInputType.NUMERIC, 0.0, 100.0, 0.0, 100.0, 0.0, 100.0, autoFormulaHint = "Total Chol - HDL - VLDL"),
                TestParameter("lip_non_hdl", "Non-HDL Cholesterol", "mg/dL", ParameterInputType.NUMERIC, 0.0, 130.0, 0.0, 130.0, 0.0, 120.0, autoFormulaHint = "Total Chol - HDL"),
                TestParameter("lip_ratio", "Total Chol / HDL Ratio", "Ratio", ParameterInputType.NUMERIC, 0.0, 4.5, 0.0, 4.0, 0.0, 4.0, autoFormulaHint = "Total Chol / HDL")
            )
        ),
        TestDefinition(
            id = "test_tft",
            code = "TFT",
            name = "Thyroid Profile (T3, T4, TSH)",
            category = "Endocrinology",
            tubeType = TubeType.SERUM,
            price = 550.0,
            parameters = listOf(
                TestParameter("tft_t3", "Total T3", "ng/dL", ParameterInputType.NUMERIC, 80.0, 200.0, 80.0, 200.0, 90.0, 240.0),
                TestParameter("tft_t4", "Total T4", "µg/dL", ParameterInputType.NUMERIC, 4.5, 12.0, 4.5, 12.0, 5.0, 13.5),
                TestParameter("tft_tsh", "TSH (Ultra-sensitive)", "µIU/mL", ParameterInputType.NUMERIC, 0.35, 4.94, 0.35, 4.94, 0.5, 5.5)
            )
        ),
        TestDefinition(
            id = "test_sugar",
            code = "SUGAR",
            name = "Blood Sugar (Fasting & PP)",
            category = "Biochemistry",
            tubeType = TubeType.FLUORIDE,
            price = 180.0,
            parameters = listOf(
                TestParameter("sug_fbs", "Fasting Blood Glucose (FBS)", "mg/dL", ParameterInputType.NUMERIC, 70.0, 100.0, 70.0, 100.0, 70.0, 100.0),
                TestParameter("sug_ppbs", "Post Prandial Glucose (PPBS)", "mg/dL", ParameterInputType.NUMERIC, 70.0, 140.0, 70.0, 140.0, 70.0, 140.0)
            )
        ),
        TestDefinition(
            id = "test_widal",
            code = "WIDAL",
            name = "Widal Test (Typhoid)",
            category = "Serology",
            tubeType = TubeType.SERUM,
            price = 250.0,
            parameters = listOf(
                TestParameter("wid_o", "S. Typhi 'O' Antigen", "Titre", ParameterInputType.TEXT, textReference = "< 1:80 (Non-Reactive)"),
                TestParameter("wid_h", "S. Typhi 'H' Antigen", "Titre", ParameterInputType.TEXT, textReference = "< 1:80 (Non-Reactive)"),
                TestParameter("wid_ah", "S. Paratyphi 'AH'", "Titre", ParameterInputType.TEXT, textReference = "< 1:80 (Non-Reactive)"),
                TestParameter("wid_bh", "S. Paratyphi 'BH'", "Titre", ParameterInputType.TEXT, textReference = "< 1:80 (Non-Reactive)")
            )
        ),
        TestDefinition(
            id = "test_urine",
            code = "URINE",
            name = "Urine Routine & Microscopy",
            category = "Clinical Pathology",
            tubeType = TubeType.URINE,
            price = 200.0,
            parameters = listOf(
                TestParameter("uri_color", "Color & Appearance", "-", ParameterInputType.TEXT, textReference = "Pale Yellow / Clear"),
                TestParameter("uri_sg", "Specific Gravity", "-", ParameterInputType.NUMERIC, 1.005, 1.030, 1.005, 1.030, 1.005, 1.030),
                TestParameter("uri_ph", "Reaction (pH)", "-", ParameterInputType.NUMERIC, 5.0, 7.5, 5.0, 7.5, 5.0, 7.5),
                TestParameter("uri_prot", "Urine Protein / Albumin", "-", ParameterInputType.TEXT, textReference = "Absent"),
                TestParameter("uri_sug", "Urine Glucose", "-", ParameterInputType.TEXT, textReference = "Absent"),
                TestParameter("uri_ket", "Urine Ketones", "-", ParameterInputType.TEXT, textReference = "Absent"),
                TestParameter("uri_pus", "Pus Cells", "/HPF", ParameterInputType.NUMERIC, 0.0, 5.0, 0.0, 5.0, 0.0, 5.0),
                TestParameter("uri_rbc", "RBCs", "/HPF", ParameterInputType.NUMERIC, 0.0, 2.0, 0.0, 2.0, 0.0, 2.0),
                TestParameter("uri_epi", "Epithelial Cells", "/HPF", ParameterInputType.NUMERIC, 0.0, 5.0, 0.0, 8.0, 0.0, 5.0)
            )
        ),
        TestDefinition(
            id = "test_hba1c",
            code = "HBA1C",
            name = "Glycosylated Hemoglobin (HbA1c)",
            category = "Biochemistry",
            tubeType = TubeType.EDTA,
            price = 480.0,
            parameters = listOf(
                TestParameter("hba1c_val", "HbA1c (NGSP)", "%", ParameterInputType.NUMERIC, 4.0, 5.6, 4.0, 5.6, 4.0, 5.6),
                TestParameter("hba1c_eag", "Estimated Avg. Glucose (eAG)", "mg/dL", ParameterInputType.NUMERIC, 70.0, 126.0, 70.0, 126.0, 70.0, 126.0, autoFormulaHint = "28.7 × HbA1c - 46.7")
            )
        ),
        TestDefinition(
            id = "pkg_full_body",
            code = "FULL_BODY",
            name = "Full Body Checkup Package",
            category = "Health Packages",
            tubeType = TubeType.EDTA,
            price = 1799.0,
            isPackage = true,
            includedTestIds = listOf("test_cbc", "test_lft", "test_kft", "test_lipid", "test_tft", "test_sugar", "test_hba1c", "test_urine")
        )
    ) + advancedClinicalTemplates()

    fun advancedClinicalTemplates(): List<TestDefinition> = listOf(
        // Hematology & Coagulation
        TestDefinition(
            id = "test_esr",
            code = "ESR",
            name = "Erythrocyte Sedimentation Rate (ESR)",
            category = "Hematology",
            tubeType = TubeType.EDTA,
            price = 150.0,
            parameters = listOf(
                TestParameter("esr_val", "ESR (Westergren - 1st Hour)", "mm/hr", ParameterInputType.NUMERIC, 0.0, 15.0, 0.0, 20.0, 0.0, 10.0)
            )
        ),
        TestDefinition(
            id = "test_blood_group",
            code = "BLOOD_GROUP",
            name = "Blood Grouping & Rh Typing (ABO/Rh)",
            category = "Hematology",
            tubeType = TubeType.EDTA,
            price = 150.0,
            parameters = listOf(
                TestParameter("bg_abo", "ABO Blood Group", "-", ParameterInputType.TEXT, textReference = "A / B / AB / O"),
                TestParameter("bg_rh", "Rh (D) Typing", "-", ParameterInputType.TEXT, textReference = "Positive / Negative")
            )
        ),
        TestDefinition(
            id = "test_retic",
            code = "RETIC",
            name = "Reticulocyte Count",
            category = "Hematology",
            tubeType = TubeType.EDTA,
            price = 300.0,
            parameters = listOf(
                TestParameter("retic_pct", "Reticulocyte Percentage", "%", ParameterInputType.NUMERIC, 0.5, 2.5, 0.5, 2.5, 0.5, 2.5)
            )
        ),
        TestDefinition(
            id = "test_pbs",
            code = "PBS",
            name = "Peripheral Blood Smear (PBS)",
            category = "Hematology",
            tubeType = TubeType.EDTA,
            price = 300.0,
            parameters = listOf(
                TestParameter("pbs_rbc", "RBC Morphology", "-", ParameterInputType.TEXT, textReference = "Normocytic Normochromic"),
                TestParameter("pbs_wbc", "WBC Morphology", "-", ParameterInputType.TEXT, textReference = "Normal Distribution & Maturation"),
                TestParameter("pbs_plt", "Platelets on Smear", "-", ParameterInputType.TEXT, textReference = "Adequate"),
                TestParameter("pbs_parasite", "Hemoparasites (Malaria/MF)", "-", ParameterInputType.TEXT, textReference = "None Seen"),
                TestParameter("pbs_imp", "Smear Impression", "-", ParameterInputType.TEXT, textReference = "Normal Peripheral Smear")
            )
        ),
        TestDefinition(
            id = "test_pt_inr",
            code = "PT_INR",
            name = "Prothrombin Time (PT / INR)",
            category = "Hematology",
            tubeType = TubeType.OTHER,
            price = 350.0,
            parameters = listOf(
                TestParameter("pt_patient", "Patient Prothrombin Time", "sec", ParameterInputType.NUMERIC, 11.0, 14.5, 11.0, 14.5, 11.0, 14.5),
                TestParameter("pt_control", "Mean Normal PT Control (MNPT)", "sec", ParameterInputType.NUMERIC, 11.0, 13.5, 11.0, 13.5, 11.0, 13.5),
                TestParameter("pt_inr", "INR (International Normalized Ratio)", "Ratio", ParameterInputType.NUMERIC, 0.8, 1.2, 0.8, 1.2, 0.8, 1.2, autoFormulaHint = "(PT / Control)^1.1")
            )
        ),
        TestDefinition(
            id = "test_aptt",
            code = "APTT",
            name = "Activated Partial Thromboplastin Time (APTT)",
            category = "Hematology",
            tubeType = TubeType.OTHER,
            price = 450.0,
            parameters = listOf(
                TestParameter("aptt_val", "APTT Patient Value", "sec", ParameterInputType.NUMERIC, 24.0, 36.0, 24.0, 36.0, 24.0, 38.0),
                TestParameter("aptt_ctrl", "APTT Control Value", "sec", ParameterInputType.NUMERIC, 25.0, 35.0, 25.0, 35.0, 25.0, 35.0)
            )
        ),
        TestDefinition(
            id = "test_d_dimer",
            code = "D_DIMER",
            name = "D-Dimer (Quantitative)",
            category = "Hematology",
            tubeType = TubeType.OTHER,
            price = 1100.0,
            parameters = listOf(
                TestParameter("ddimer_val", "D-Dimer", "ng/mL FEU", ParameterInputType.NUMERIC, 0.0, 500.0, 0.0, 500.0, 0.0, 500.0)
            )
        ),

        // Additional Biochemistry & Cardiac
        TestDefinition(
            id = "test_rbs",
            code = "RBS",
            name = "Random Blood Sugar (RBS)",
            category = "Biochemistry",
            tubeType = TubeType.FLUORIDE,
            price = 100.0,
            parameters = listOf(
                TestParameter("sug_rbs", "Random Blood Glucose", "mg/dL", ParameterInputType.NUMERIC, 70.0, 140.0, 70.0, 140.0, 70.0, 140.0)
            )
        ),
        TestDefinition(
            id = "test_ogtt",
            code = "OGTT",
            name = "Oral Glucose Tolerance Test (75g OGTT)",
            category = "Biochemistry",
            tubeType = TubeType.FLUORIDE,
            price = 380.0,
            parameters = listOf(
                TestParameter("ogtt_0", "Fasting Glucose (0 Hr)", "mg/dL", ParameterInputType.NUMERIC, 70.0, 99.0, 70.0, 92.0, 70.0, 99.0),
                TestParameter("ogtt_1", "1-Hour Glucose", "mg/dL", ParameterInputType.NUMERIC, 70.0, 180.0, 70.0, 180.0, 70.0, 180.0),
                TestParameter("ogtt_2", "2-Hour Glucose", "mg/dL", ParameterInputType.NUMERIC, 70.0, 140.0, 70.0, 153.0, 70.0, 140.0)
            )
        ),
        TestDefinition(
            id = "test_elec",
            code = "ELEC",
            name = "Serum Electrolytes (Na+, K+, Cl-, HCO3-)",
            category = "Biochemistry",
            tubeType = TubeType.SERUM,
            price = 450.0,
            parameters = listOf(
                TestParameter("elec_na", "Sodium (Na+)", "mEq/L", ParameterInputType.NUMERIC, 135.0, 145.0, 135.0, 145.0, 135.0, 145.0),
                TestParameter("elec_k", "Potassium (K+)", "mEq/L", ParameterInputType.NUMERIC, 3.5, 5.1, 3.5, 5.1, 3.5, 5.1),
                TestParameter("elec_cl", "Chloride (Cl-)", "mEq/L", ParameterInputType.NUMERIC, 98.0, 107.0, 98.0, 107.0, 98.0, 107.0),
                TestParameter("elec_hco3", "Bicarbonate (HCO3-)", "mEq/L", ParameterInputType.NUMERIC, 22.0, 29.0, 22.0, 29.0, 20.0, 28.0)
            )
        ),
        TestDefinition(
            id = "test_ca_phos",
            code = "CA_PHOS",
            name = "Calcium & Bone Mineral Profile",
            category = "Biochemistry",
            tubeType = TubeType.SERUM,
            price = 550.0,
            parameters = listOf(
                TestParameter("bone_ca", "Serum Calcium (Total)", "mg/dL", ParameterInputType.NUMERIC, 8.6, 10.2, 8.6, 10.2, 8.8, 10.8),
                TestParameter("bone_phos", "Serum Phosphorus", "mg/dL", ParameterInputType.NUMERIC, 2.5, 4.5, 2.5, 4.5, 4.0, 7.0),
                TestParameter("bone_alp", "Alkaline Phosphatase (ALP)", "U/L", ParameterInputType.NUMERIC, 40.0, 130.0, 35.0, 120.0, 60.0, 300.0)
            )
        ),
        TestDefinition(
            id = "test_iron",
            code = "IRON",
            name = "Iron Studies Profile (Iron, TIBC, TSAT%)",
            category = "Biochemistry",
            tubeType = TubeType.SERUM,
            price = 750.0,
            parameters = listOf(
                TestParameter("iron_serum", "Serum Iron", "µg/dL", ParameterInputType.NUMERIC, 65.0, 175.0, 50.0, 170.0, 50.0, 120.0),
                TestParameter("iron_tibc", "TIBC", "µg/dL", ParameterInputType.NUMERIC, 250.0, 450.0, 250.0, 450.0, 250.0, 400.0),
                TestParameter("iron_uibc", "UIBC (Auto)", "µg/dL", ParameterInputType.NUMERIC, 110.0, 370.0, 110.0, 370.0, 110.0, 350.0, autoFormulaHint = "TIBC - Serum Iron"),
                TestParameter("iron_tsat", "Transferrin Saturation (Auto)", "%", ParameterInputType.NUMERIC, 20.0, 50.0, 15.0, 50.0, 15.0, 45.0, autoFormulaHint = "(Iron / TIBC) × 100")
            )
        ),
        TestDefinition(
            id = "test_ferritin",
            code = "FERRITIN",
            name = "Serum Ferritin",
            category = "Biochemistry",
            tubeType = TubeType.SERUM,
            price = 650.0,
            parameters = listOf(
                TestParameter("ferr_val", "Serum Ferritin", "ng/mL", ParameterInputType.NUMERIC, 30.0, 400.0, 13.0, 150.0, 7.0, 140.0)
            )
        ),
        TestDefinition(
            id = "test_crp",
            code = "CRP",
            name = "C-Reactive Protein (Quantitative hs-CRP)",
            category = "Biochemistry",
            tubeType = TubeType.SERUM,
            price = 450.0,
            parameters = listOf(
                TestParameter("crp_val", "Serum CRP (Quantitative)", "mg/L", ParameterInputType.NUMERIC, 0.0, 5.0, 0.0, 5.0, 0.0, 5.0)
            )
        ),
        TestDefinition(
            id = "test_amy_lip",
            code = "PANCREAS",
            name = "Pancreatic Profile (Amylase & Lipase)",
            category = "Biochemistry",
            tubeType = TubeType.SERUM,
            price = 850.0,
            parameters = listOf(
                TestParameter("panc_amy", "Serum Amylase", "U/L", ParameterInputType.NUMERIC, 28.0, 100.0, 28.0, 100.0, 25.0, 100.0),
                TestParameter("panc_lip", "Serum Lipase", "U/L", ParameterInputType.NUMERIC, 13.0, 60.0, 13.0, 60.0, 10.0, 55.0)
            )
        ),
        TestDefinition(
            id = "test_cardiac",
            code = "CARDIAC",
            name = "Cardiac Injury Panel (Troponin-I, CK-MB, LDH)",
            category = "Biochemistry",
            tubeType = TubeType.SERUM,
            price = 1450.0,
            parameters = listOf(
                TestParameter("card_tropi", "Troponin-I (hs-TnI)", "ng/mL", ParameterInputType.NUMERIC, 0.0, 0.04, 0.0, 0.04, 0.0, 0.04),
                TestParameter("card_ckmb", "CK-MB Mass", "U/L", ParameterInputType.NUMERIC, 0.0, 25.0, 0.0, 25.0, 0.0, 25.0),
                TestParameter("card_cpk", "CPK Total", "U/L", ParameterInputType.NUMERIC, 39.0, 308.0, 26.0, 192.0, 30.0, 250.0),
                TestParameter("card_ldh", "LDH (Lactate Dehydrogenase)", "U/L", ParameterInputType.NUMERIC, 135.0, 225.0, 135.0, 214.0, 120.0, 300.0)
            )
        ),
        TestDefinition(
            id = "test_bnp",
            code = "NTPROBNP",
            name = "NT-proBNP (Heart Failure Marker)",
            category = "Biochemistry",
            tubeType = TubeType.EDTA,
            price = 1800.0,
            parameters = listOf(
                TestParameter("bnp_val", "NT-proBNP", "pg/mL", ParameterInputType.NUMERIC, 0.0, 125.0, 0.0, 125.0, 0.0, 125.0)
            )
        ),

        // Endocrinology, Vitamins & Hormones
        TestDefinition(
            id = "test_ftft",
            code = "FTFT",
            name = "Free Thyroid Profile (FT3, FT4, Ultra-TSH)",
            category = "Endocrinology",
            tubeType = TubeType.SERUM,
            price = 850.0,
            parameters = listOf(
                TestParameter("ftft_ft3", "Free T3 (FT3)", "pg/mL", ParameterInputType.NUMERIC, 2.3, 4.2, 2.3, 4.2, 2.4, 4.6),
                TestParameter("ftft_ft4", "Free T4 (FT4)", "ng/dL", ParameterInputType.NUMERIC, 0.89, 1.76, 0.89, 1.76, 0.9, 1.8),
                TestParameter("ftft_tsh", "Ultra-TSH", "µIU/mL", ParameterInputType.NUMERIC, 0.35, 4.94, 0.35, 4.94, 0.5, 5.5)
            )
        ),
        TestDefinition(
            id = "test_vit_d",
            code = "VIT_D",
            name = "Vitamin D (25-Hydroxy Total)",
            category = "Endocrinology",
            tubeType = TubeType.SERUM,
            price = 1100.0,
            parameters = listOf(
                TestParameter("vitd_val", "25-OH Vitamin D", "ng/mL", ParameterInputType.NUMERIC, 30.0, 100.0, 30.0, 100.0, 30.0, 100.0)
            )
        ),
        TestDefinition(
            id = "test_vit_b12",
            code = "VIT_B12",
            name = "Vitamin B12 (Cyanocobalamin)",
            category = "Endocrinology",
            tubeType = TubeType.SERUM,
            price = 850.0,
            parameters = listOf(
                TestParameter("vitb12_val", "Serum Vitamin B12", "pg/mL", ParameterInputType.NUMERIC, 211.0, 911.0, 211.0, 911.0, 211.0, 911.0)
            )
        ),
        TestDefinition(
            id = "test_folate",
            code = "FOLATE",
            name = "Serum Folate (Folic Acid)",
            category = "Endocrinology",
            tubeType = TubeType.SERUM,
            price = 750.0,
            parameters = listOf(
                TestParameter("folate_val", "Serum Folic Acid", "ng/mL", ParameterInputType.NUMERIC, 4.6, 18.7, 4.6, 18.7, 4.6, 18.7)
            )
        ),
        TestDefinition(
            id = "test_prolactin",
            code = "PROLACTIN",
            name = "Serum Prolactin (PRL)",
            category = "Endocrinology",
            tubeType = TubeType.SERUM,
            price = 550.0,
            parameters = listOf(
                TestParameter("prl_val", "Serum Prolactin", "ng/mL", ParameterInputType.NUMERIC, 2.1, 17.7, 2.8, 29.2, 2.0, 20.0)
            )
        ),
        TestDefinition(
            id = "test_fsh_lh",
            code = "FSH_LH",
            name = "Reproductive Hormone Panel (FSH, LH, E2, Testo)",
            category = "Endocrinology",
            tubeType = TubeType.SERUM,
            price = 1650.0,
            parameters = listOf(
                TestParameter("rep_fsh", "FSH", "mIU/mL", ParameterInputType.NUMERIC, 1.4, 18.1, 2.5, 10.2, 0.5, 5.0),
                TestParameter("rep_lh", "LH", "mIU/mL", ParameterInputType.NUMERIC, 1.5, 9.3, 1.9, 12.5, 0.5, 5.0),
                TestParameter("rep_e2", "Estradiol (E2)", "pg/mL", ParameterInputType.NUMERIC, 11.0, 44.0, 19.5, 144.2, 5.0, 30.0),
                TestParameter("rep_testo", "Total Testosterone", "ng/dL", ParameterInputType.NUMERIC, 240.0, 950.0, 8.0, 60.0, 5.0, 30.0)
            )
        ),
        TestDefinition(
            id = "test_beta_hcg",
            code = "BETA_HCG",
            name = "Beta-hCG Quantitative",
            category = "Endocrinology",
            tubeType = TubeType.SERUM,
            price = 650.0,
            parameters = listOf(
                TestParameter("bhcg_val", "Serum Beta-hCG", "mIU/mL", ParameterInputType.NUMERIC, 0.0, 5.0, 0.0, 5.0, 0.0, 5.0)
            )
        ),
        TestDefinition(
            id = "test_amh",
            code = "AMH",
            name = "Anti-Mullerian Hormone (AMH)",
            category = "Endocrinology",
            tubeType = TubeType.SERUM,
            price = 1600.0,
            parameters = listOf(
                TestParameter("amh_val", "Serum AMH", "ng/mL", ParameterInputType.NUMERIC, 0.0, 10.0, 1.0, 4.5, 0.0, 10.0)
            )
        ),
        TestDefinition(
            id = "test_insulin",
            code = "INSULIN",
            name = "Fasting Serum Insulin",
            category = "Endocrinology",
            tubeType = TubeType.SERUM,
            price = 750.0,
            parameters = listOf(
                TestParameter("ins_val", "Fasting Insulin", "µIU/mL", ParameterInputType.NUMERIC, 2.6, 24.9, 2.6, 24.9, 2.6, 24.9)
            )
        ),
        TestDefinition(
            id = "test_cortisol",
            code = "CORTISOL",
            name = "Serum Cortisol (Morning 8 AM)",
            category = "Endocrinology",
            tubeType = TubeType.SERUM,
            price = 650.0,
            parameters = listOf(
                TestParameter("cort_val", "Serum Cortisol (AM)", "µg/dL", ParameterInputType.NUMERIC, 6.2, 19.4, 6.2, 19.4, 6.0, 19.0)
            )
        ),
        TestDefinition(
            id = "test_pth",
            code = "PTH",
            name = "Intact Parathyroid Hormone (iPTH)",
            category = "Endocrinology",
            tubeType = TubeType.EDTA,
            price = 1200.0,
            parameters = listOf(
                TestParameter("pth_val", "Intact PTH", "pg/mL", ParameterInputType.NUMERIC, 15.0, 65.0, 15.0, 65.0, 15.0, 65.0)
            )
        ),

        // Serology & Infectious Diseases
        TestDefinition(
            id = "test_typhidot",
            code = "TYPHIDOT",
            name = "Typhidot IgM / IgG Rapid",
            category = "Serology",
            tubeType = TubeType.SERUM,
            price = 450.0,
            parameters = listOf(
                TestParameter("typh_igm", "Salmonella Typhi IgM", "-", ParameterInputType.TEXT, textReference = "Non-Reactive"),
                TestParameter("typh_igg", "Salmonella Typhi IgG", "-", ParameterInputType.TEXT, textReference = "Non-Reactive")
            )
        ),
        TestDefinition(
            id = "test_dengue",
            code = "DENGUE",
            name = "Dengue Fever Profile (NS1, IgM, IgG)",
            category = "Serology",
            tubeType = TubeType.SERUM,
            price = 1100.0,
            parameters = listOf(
                TestParameter("deng_ns1", "Dengue NS1 Antigen", "-", ParameterInputType.TEXT, textReference = "Non-Reactive / Negative"),
                TestParameter("deng_igm", "Dengue IgM Antibody", "-", ParameterInputType.TEXT, textReference = "Non-Reactive / Negative"),
                TestParameter("deng_igg", "Dengue IgG Antibody", "-", ParameterInputType.TEXT, textReference = "Non-Reactive / Negative")
            )
        ),
        TestDefinition(
            id = "test_malaria",
            code = "MALARIA",
            name = "Malaria Antigen (Pf/Pv) & Slide",
            category = "Serology",
            tubeType = TubeType.EDTA,
            price = 350.0,
            parameters = listOf(
                TestParameter("mal_pf", "Plasmodium falciparum (Pf) Ag", "-", ParameterInputType.TEXT, textReference = "Negative"),
                TestParameter("mal_pv", "Plasmodium vivax (Pv) Ag", "-", ParameterInputType.TEXT, textReference = "Negative"),
                TestParameter("mal_smear", "Thick/Thin Smear Microscopy", "-", ParameterInputType.TEXT, textReference = "No Malarial Parasite Seen")
            )
        ),
        TestDefinition(
            id = "test_chikun",
            code = "CHIKUN",
            name = "Chikungunya IgM Antibody",
            category = "Serology",
            tubeType = TubeType.SERUM,
            price = 600.0,
            parameters = listOf(
                TestParameter("chik_igm", "Chikungunya IgM", "-", ParameterInputType.TEXT, textReference = "Non-Reactive")
            )
        ),
        TestDefinition(
            id = "test_hbsag",
            code = "HBSAG",
            name = "Hepatitis B Surface Antigen (HBsAg)",
            category = "Serology",
            tubeType = TubeType.SERUM,
            price = 350.0,
            parameters = listOf(
                TestParameter("hbsag_val", "HBsAg (Chemiluminescence / Rapid)", "-", ParameterInputType.TEXT, textReference = "Non-Reactive")
            )
        ),
        TestDefinition(
            id = "test_hcv",
            code = "HCV",
            name = "Anti-HCV (Hepatitis C Screening)",
            category = "Serology",
            tubeType = TubeType.SERUM,
            price = 500.0,
            parameters = listOf(
                TestParameter("hcv_val", "Anti-HCV Antibody", "-", ParameterInputType.TEXT, textReference = "Non-Reactive")
            )
        ),
        TestDefinition(
            id = "test_hiv",
            code = "HIV",
            name = "HIV 1 & 2 Antibody + p24 Ag (4th Gen)",
            category = "Serology",
            tubeType = TubeType.SERUM,
            price = 450.0,
            parameters = listOf(
                TestParameter("hiv_val", "HIV 1 & 2 Screening", "-", ParameterInputType.TEXT, textReference = "Non-Reactive")
            )
        ),
        TestDefinition(
            id = "test_vdrl",
            code = "VDRL",
            name = "VDRL / RPR (Syphilis Screen)",
            category = "Serology",
            tubeType = TubeType.SERUM,
            price = 250.0,
            parameters = listOf(
                TestParameter("vdrl_val", "VDRL / RPR Titre", "-", ParameterInputType.TEXT, textReference = "Non-Reactive")
            )
        ),
        TestDefinition(
            id = "test_ra_aso",
            code = "RA_ASO",
            name = "Arthritis Panel (RA Factor, ASO, Anti-CCP)",
            category = "Serology",
            tubeType = TubeType.SERUM,
            price = 1250.0,
            parameters = listOf(
                TestParameter("arth_ra", "Rheumatoid Factor (RA)", "IU/mL", ParameterInputType.NUMERIC, 0.0, 14.0, 0.0, 14.0, 0.0, 14.0),
                TestParameter("arth_aso", "ASO Titre", "IU/mL", ParameterInputType.NUMERIC, 0.0, 200.0, 0.0, 200.0, 0.0, 150.0),
                TestParameter("arth_ccp", "Anti-CCP Antibody", "U/mL", ParameterInputType.NUMERIC, 0.0, 17.0, 0.0, 17.0, 0.0, 17.0)
            )
        ),
        TestDefinition(
            id = "test_ana",
            code = "ANA",
            name = "Antinuclear Antibody (ANA) Screen",
            category = "Serology",
            tubeType = TubeType.SERUM,
            price = 950.0,
            parameters = listOf(
                TestParameter("ana_res", "ANA Screen (IFA/ELISA)", "-", ParameterInputType.TEXT, textReference = "Negative (< 1:80)"),
                TestParameter("ana_pat", "Fluorescence Pattern", "-", ParameterInputType.TEXT, textReference = "None / Not Applicable")
            )
        ),
        TestDefinition(
            id = "test_torch",
            code = "TORCH",
            name = "TORCH Complete Profile (IgG & IgM)",
            category = "Serology",
            tubeType = TubeType.SERUM,
            price = 2200.0,
            parameters = listOf(
                TestParameter("trch_toxo_g", "Toxoplasma IgG", "-", ParameterInputType.TEXT, textReference = "Non-Reactive"),
                TestParameter("trch_toxo_m", "Toxoplasma IgM", "-", ParameterInputType.TEXT, textReference = "Non-Reactive"),
                TestParameter("trch_rub_g", "Rubella IgG", "-", ParameterInputType.TEXT, textReference = "Immune / Reactive"),
                TestParameter("trch_rub_m", "Rubella IgM", "-", ParameterInputType.TEXT, textReference = "Non-Reactive"),
                TestParameter("trch_cmv_g", "CMV IgG", "-", ParameterInputType.TEXT, textReference = "Non-Reactive"),
                TestParameter("trch_cmv_m", "CMV IgM", "-", ParameterInputType.TEXT, textReference = "Non-Reactive"),
                TestParameter("trch_hsv_g", "HSV 1 & 2 IgG", "-", ParameterInputType.TEXT, textReference = "Non-Reactive"),
                TestParameter("trch_hsv_m", "HSV 1 & 2 IgM", "-", ParameterInputType.TEXT, textReference = "Non-Reactive")
            )
        ),

        // Tumor Markers
        TestDefinition(
            id = "test_psa",
            code = "PSA",
            name = "Prostate Specific Antigen (Total PSA)",
            category = "Tumor Markers",
            tubeType = TubeType.SERUM,
            price = 750.0,
            parameters = listOf(
                TestParameter("psa_total", "Total PSA", "ng/mL", ParameterInputType.NUMERIC, 0.0, 4.0, 0.0, 4.0, 0.0, 4.0)
            )
        ),
        TestDefinition(
            id = "test_ca125",
            code = "CA125",
            name = "CA-125 (Ovarian Tumor Marker)",
            category = "Tumor Markers",
            tubeType = TubeType.SERUM,
            price = 1100.0,
            parameters = listOf(
                TestParameter("ca125_val", "Serum CA-125", "U/mL", ParameterInputType.NUMERIC, 0.0, 35.0, 0.0, 35.0, 0.0, 35.0)
            )
        ),
        TestDefinition(
            id = "test_cea_afp",
            code = "CEA_AFP",
            name = "GI & Hepatic Markers (CEA, AFP, CA 19-9)",
            category = "Tumor Markers",
            tubeType = TubeType.SERUM,
            price = 2100.0,
            parameters = listOf(
                TestParameter("tm_cea", "CEA (Carcinoembryonic Ag)", "ng/mL", ParameterInputType.NUMERIC, 0.0, 5.0, 0.0, 5.0, 0.0, 5.0),
                TestParameter("tm_afp", "Alpha-Fetoprotein (AFP)", "ng/mL", ParameterInputType.NUMERIC, 0.0, 10.0, 0.0, 10.0, 0.0, 10.0),
                TestParameter("tm_ca199", "CA 19-9", "U/mL", ParameterInputType.NUMERIC, 0.0, 37.0, 0.0, 37.0, 0.0, 37.0)
            )
        ),

        // Clinical Pathology
        TestDefinition(
            id = "test_upcr",
            code = "MICROALB",
            name = "Urine Microalbumin & ACR Ratio",
            category = "Clinical Pathology",
            tubeType = TubeType.URINE,
            price = 550.0,
            parameters = listOf(
                TestParameter("ua_micro", "Urine Microalbumin", "mg/L", ParameterInputType.NUMERIC, 0.0, 20.0, 0.0, 20.0, 0.0, 20.0),
                TestParameter("ua_creat", "Urine Creatinine", "mg/dL", ParameterInputType.NUMERIC, 20.0, 320.0, 20.0, 275.0, 20.0, 250.0),
                TestParameter("ua_acr", "Albumin / Creatinine Ratio (ACR)", "mg/g", ParameterInputType.NUMERIC, 0.0, 30.0, 0.0, 30.0, 0.0, 30.0, autoFormulaHint = "(Microalb × 100) / Urine Creat")
            )
        ),
        TestDefinition(
            id = "test_stool",
            code = "STOOL",
            name = "Stool Routine, Microscopy & Occult Blood",
            category = "Clinical Pathology",
            tubeType = TubeType.OTHER,
            price = 200.0,
            parameters = listOf(
                TestParameter("stl_color", "Color & Consistency", "-", ParameterInputType.TEXT, textReference = "Brown / Semi-formed"),
                TestParameter("stl_mucus", "Mucus / Blood", "-", ParameterInputType.TEXT, textReference = "Absent"),
                TestParameter("stl_ob", "Occult Blood (Guaiac)", "-", ParameterInputType.TEXT, textReference = "Negative"),
                TestParameter("stl_ova", "Ova / Cysts / Trophozoites", "-", ParameterInputType.TEXT, textReference = "None Seen"),
                TestParameter("stl_pus", "Pus Cells", "/HPF", ParameterInputType.NUMERIC, 0.0, 3.0, 0.0, 3.0, 0.0, 3.0),
                TestParameter("stl_rbc", "RBCs", "/HPF", ParameterInputType.NUMERIC, 0.0, 1.0, 0.0, 1.0, 0.0, 1.0)
            )
        ),
        TestDefinition(
            id = "test_semen",
            code = "SEMEN",
            name = "Semen Analysis (WHO 2021)",
            category = "Clinical Pathology",
            tubeType = TubeType.OTHER,
            price = 500.0,
            parameters = listOf(
                TestParameter("sem_abstain", "Abstinence Period", "Days", ParameterInputType.NUMERIC, 2.0, 7.0, 2.0, 7.0),
                TestParameter("sem_vol", "Ejaculate Volume", "mL", ParameterInputType.NUMERIC, 1.4, 6.0, 1.4, 6.0),
                TestParameter("sem_liq", "Liquefaction Time", "min", ParameterInputType.NUMERIC, 15.0, 60.0, 15.0, 60.0),
                TestParameter("sem_ph", "Reaction (pH)", "-", ParameterInputType.NUMERIC, 7.2, 8.0, 7.2, 8.0),
                TestParameter("sem_count", "Sperm Concentration", "million/mL", ParameterInputType.NUMERIC, 16.0, 200.0, 16.0, 200.0),
                TestParameter("sem_prog", "Progressive Motility (PR)", "%", ParameterInputType.NUMERIC, 30.0, 100.0, 30.0, 100.0),
                TestParameter("sem_total_mot", "Total Motility (PR + NP)", "%", ParameterInputType.NUMERIC, 42.0, 100.0, 42.0, 100.0),
                TestParameter("sem_morph", "Normal Morphology", "%", ParameterInputType.NUMERIC, 4.0, 100.0, 4.0, 100.0),
                TestParameter("sem_pus", "Pus Cells / Round Cells", "/HPF", ParameterInputType.NUMERIC, 0.0, 5.0, 0.0, 5.0),
                TestParameter("sem_imp", "Clinical Impression", "-", ParameterInputType.TEXT, textReference = "Normozoospermia")
            )
        ),

        // Microbiology & Antibiograms
        TestDefinition(
            id = "test_culture_urine",
            code = "CULTURE_URINE",
            name = "Urine Culture & Sensitivity (C/S)",
            category = "Microbiology",
            tubeType = TubeType.URINE,
            price = 650.0,
            parameters = listOf(
                TestParameter("cul_specimen", "Specimen Type", "-", ParameterInputType.TEXT, textReference = "Mid-Stream Urine"),
                TestParameter("cul_incubation", "Incubation & Method", "-", ParameterInputType.TEXT, textReference = "Aerobic 37°C / 48 hrs"),
                TestParameter("cul_growth", "Culture Growth Result", "-", ParameterInputType.TEXT, textReference = "No Significant Growth"),
                TestParameter("cul_organism", "Organism Isolated", "-", ParameterInputType.TEXT, textReference = "Nil (Sterile)"),
                TestParameter("cul_colony", "Colony Count", "CFU/mL", ParameterInputType.TEXT, textReference = "< 10,000 CFU/mL"),
                TestParameter("abx_amoxclav", "Amoxicillin + Clavulanic Acid", "CLSI", ParameterInputType.TEXT, textReference = "S / I / R"),
                TestParameter("abx_cipro", "Ciprofloxacin", "CLSI", ParameterInputType.TEXT, textReference = "S / I / R"),
                TestParameter("abx_nitro", "Nitrofurantoin", "CLSI", ParameterInputType.TEXT, textReference = "S / I / R"),
                TestParameter("abx_cefixime", "Cefixime", "CLSI", ParameterInputType.TEXT, textReference = "S / I / R"),
                TestParameter("abx_amikacin", "Amikacin", "CLSI", ParameterInputType.TEXT, textReference = "S / I / R"),
                TestParameter("abx_gentamicin", "Gentamicin", "CLSI", ParameterInputType.TEXT, textReference = "S / I / R"),
                TestParameter("abx_norflox", "Norfloxacin", "CLSI", ParameterInputType.TEXT, textReference = "S / I / R"),
                TestParameter("abx_piptaz", "Piperacillin + Tazobactam", "CLSI", ParameterInputType.TEXT, textReference = "S / I / R"),
                TestParameter("abx_meropenem", "Meropenem", "CLSI", ParameterInputType.TEXT, textReference = "S / I / R"),
                TestParameter("abx_doxy", "Doxycycline", "CLSI", ParameterInputType.TEXT, textReference = "S / I / R")
            )
        ),
        TestDefinition(
            id = "test_culture_blood",
            code = "CULTURE_BLOOD",
            name = "Blood Culture & Sensitivity (Aerobic)",
            category = "Microbiology",
            tubeType = TubeType.OTHER,
            price = 950.0,
            parameters = listOf(
                TestParameter("bcul_specimen", "Specimen Type", "-", ParameterInputType.TEXT, textReference = "Venous Blood Bottle"),
                TestParameter("bcul_incubation", "Incubation Period", "-", ParameterInputType.TEXT, textReference = "Automated 5 Days"),
                TestParameter("bcul_gram", "Gram Stain Finding", "-", ParameterInputType.TEXT, textReference = "No Bacteria Seen"),
                TestParameter("bcul_growth", "Culture Growth Result", "-", ParameterInputType.TEXT, textReference = "Sterile / No Growth"),
                TestParameter("bcul_organism", "Organism Isolated", "-", ParameterInputType.TEXT, textReference = "Nil"),
                TestParameter("abx_amoxclav", "Amoxicillin + Clavulanic Acid", "CLSI", ParameterInputType.TEXT, textReference = "S / I / R"),
                TestParameter("abx_cipro", "Ciprofloxacin", "CLSI", ParameterInputType.TEXT, textReference = "S / I / R"),
                TestParameter("abx_cefixime", "Cefixime / Ceftriaxone", "CLSI", ParameterInputType.TEXT, textReference = "S / I / R"),
                TestParameter("abx_amikacin", "Amikacin", "CLSI", ParameterInputType.TEXT, textReference = "S / I / R"),
                TestParameter("abx_gentamicin", "Gentamicin", "CLSI", ParameterInputType.TEXT, textReference = "S / I / R"),
                TestParameter("abx_piptaz", "Piperacillin + Tazobactam", "CLSI", ParameterInputType.TEXT, textReference = "S / I / R"),
                TestParameter("abx_meropenem", "Meropenem", "CLSI", ParameterInputType.TEXT, textReference = "S / I / R"),
                TestParameter("abx_doxy", "Doxycycline", "CLSI", ParameterInputType.TEXT, textReference = "S / I / R")
            )
        ),
        TestDefinition(
            id = "test_sputum_afb",
            code = "SPUTUM_AFB",
            name = "Sputum AFB (ZN Stain) & Gram Stain",
            category = "Microbiology",
            tubeType = TubeType.OTHER,
            price = 350.0,
            parameters = listOf(
                TestParameter("afb_spec", "Specimen Appearance", "-", ParameterInputType.TEXT, textReference = "Mucopurulent Sputum"),
                TestParameter("afb_zn", "Ziehl-Neelsen (ZN) Stain for AFB", "-", ParameterInputType.TEXT, textReference = "No Acid Fast Bacilli Seen"),
                TestParameter("afb_gram", "Gram Stain Finding", "-", ParameterInputType.TEXT, textReference = "Mixed normal flora, few pus cells")
            )
        ),

        // Histopathology & Cytology
        TestDefinition(
            id = "test_histo",
            code = "HISTO",
            name = "Histopathology / Biopsy Descriptive Report",
            category = "Histopathology",
            tubeType = TubeType.OTHER,
            price = 1200.0,
            parameters = listOf(
                TestParameter("desc_specimen", "Specimen / Biopsy Site", "-", ParameterInputType.TEXT, textReference = "Descriptive"),
                TestParameter("desc_gross", "Gross Examination", "-", ParameterInputType.TEXT, textReference = "Descriptive"),
                TestParameter("desc_micro", "Microscopic Examination", "-", ParameterInputType.TEXT, textReference = "Descriptive"),
                TestParameter("desc_stain", "Staining / IHC Performed", "-", ParameterInputType.TEXT, textReference = "H&E Routine"),
                TestParameter("desc_impression", "Final Pathological Diagnosis / Impression", "-", ParameterInputType.TEXT, textReference = "Descriptive")
            )
        ),
        TestDefinition(
            id = "test_fnac",
            code = "FNAC",
            name = "FNAC Cytology Descriptive Report",
            category = "Histopathology",
            tubeType = TubeType.OTHER,
            price = 850.0,
            parameters = listOf(
                TestParameter("desc_specimen", "Aspiration Site & Clinical Swelling", "-", ParameterInputType.TEXT, textReference = "Descriptive"),
                TestParameter("desc_gross", "Aspirate Nature & Yield", "-", ParameterInputType.TEXT, textReference = "Hemorrhagic / Cellular"),
                TestParameter("desc_micro", "Cytomorphology Findings", "-", ParameterInputType.TEXT, textReference = "Descriptive"),
                TestParameter("desc_stain", "Stains Used (MGG / PAP / H&E)", "-", ParameterInputType.TEXT, textReference = "MGG & PAP Stain"),
                TestParameter("desc_impression", "Cytological Impression", "-", ParameterInputType.TEXT, textReference = "Descriptive")
            )
        ),
        TestDefinition(
            id = "test_pap_smear",
            code = "PAP_SMEAR",
            name = "Cervical Pap Smear (LBC - Bethesda)",
            category = "Histopathology",
            tubeType = TubeType.OTHER,
            price = 900.0,
            parameters = listOf(
                TestParameter("desc_specimen", "Specimen Adequacy (Bethesda 2014)", "-", ParameterInputType.TEXT, textReference = "Satisfactory for evaluation"),
                TestParameter("desc_micro", "Microscopic Epithelial & Endocervical Findings", "-", ParameterInputType.TEXT, textReference = "Descriptive"),
                TestParameter("desc_stain", "Organisms / Reactive Changes", "-", ParameterInputType.TEXT, textReference = "No pathogenic organism seen"),
                TestParameter("desc_impression", "Interpretation / Bethesda Category", "-", ParameterInputType.TEXT, textReference = "NILM (Negative for Intraepithelial Lesion)")
            )
        ),

        // Curated Health Packages (5 additional + Full Body = 6 total)
        TestDefinition(
            id = "pkg_fever",
            code = "PKG_FEVER",
            name = "Comprehensive Fever Panel",
            category = "Health Packages",
            tubeType = TubeType.EDTA,
            price = 1699.0,
            isPackage = true,
            includedTestIds = listOf("test_cbc", "test_widal", "test_dengue", "test_malaria", "test_crp", "test_urine")
        ),
        TestDefinition(
            id = "pkg_diab",
            code = "PKG_DIAB",
            name = "Diabetes Care & Organ Profile",
            category = "Health Packages",
            tubeType = TubeType.FLUORIDE,
            price = 1499.0,
            isPackage = true,
            includedTestIds = listOf("test_sugar", "test_hba1c", "test_kft", "test_lipid", "test_upcr")
        ),
        TestDefinition(
            id = "pkg_anc",
            code = "PKG_ANC",
            name = "Antenatal (ANC) Motherhood Profile",
            category = "Health Packages",
            tubeType = TubeType.EDTA,
            price = 1599.0,
            isPackage = true,
            includedTestIds = listOf("test_cbc", "test_blood_group", "test_rbs", "test_tft", "test_hbsag", "test_hiv", "test_vdrl", "test_urine")
        ),
        TestDefinition(
            id = "pkg_cardiac",
            code = "PKG_CARDIAC",
            name = "Executive Cardiac Risk Check",
            category = "Health Packages",
            tubeType = TubeType.SERUM,
            price = 2199.0,
            isPackage = true,
            includedTestIds = listOf("test_cbc", "test_lipid", "test_hba1c", "test_crp", "test_cardiac", "test_kft")
        ),
        TestDefinition(
            id = "pkg_anemia",
            code = "PKG_ANEMIA",
            name = "Complete Anemia & Vitamin Panel",
            category = "Health Packages",
            tubeType = TubeType.EDTA,
            price = 2299.0,
            isPackage = true,
            includedTestIds = listOf("test_cbc", "test_pbs", "test_retic", "test_iron", "test_ferritin", "test_vit_b12", "test_folate", "test_vit_d")
        )
    )

    fun demoDoctors(): List<Doctor> = listOf(
        Doctor("doc_self", "Self / Direct Walk-in", "N/A", "Direct Patient", "", CommissionType.PERCENT, 0.0),
        Doctor("doc_1", "Dr. Vikram Malhotra", "MD (Medicine)", "City Care Clinic", "9810011223", CommissionType.PERCENT, 20.0),
        Doctor("doc_2", "Dr. Priya Nair", "MBBS, DGO", "Sunrise Maternity & Nursing Home", "9820033445", CommissionType.PERCENT, 15.0),
        Doctor("doc_3", "Dr. Rajesh Kulkarni", "MS (Ortho)", "Metro Bone & Joint Center", "9830055667", CommissionType.FIXED, 150.0),
        Doctor("doc_4", "Dr. Sunita Deshmukh", "MD (Endocrinology)", "Apex Diabetes Care", "9840077889", CommissionType.PERCENT, 18.0)
    )

    fun demoInventory(now: Long): List<InventoryItem> = listOf(
        InventoryItem("inv_1", "EDTA Vacutainer Tubes (2mL Purple)", "Consumables", "Tubes", 340, 100, now),
        InventoryItem("inv_2", "Serum Clot Activator Tubes (Red/Gold)", "Consumables", "Tubes", 65, 100, now),
        InventoryItem("inv_3", "Sodium Fluoride Tubes (Grey)", "Consumables", "Tubes", 180, 60, now),
        InventoryItem("inv_4", "Sterile Urine Containers (50mL)", "Consumables", "Cups", 210, 80, now),
        InventoryItem("inv_5", "5mL Syringes & 22G Needles", "Phlebotomy", "Units", 45, 100, now),
        InventoryItem("inv_6", "CBC Hematology Diluent + Lyse Pack", "Reagents", "Packs", 3, 2, now),
        InventoryItem("inv_7", "Widal Antigen Slide Kit (4x5mL)", "Reagents", "Kits", 1, 2, now)
    )

    fun demoExpenses(now: Long): List<ExpenseRecord> = listOf(
        ExpenseRecord("exp_1", "CBC Hematology Lyse Reagent", "Reagents", 1450.0, PaymentMode.CASH, now - 3 * 3600_000L, "Urgent supplier delivery"),
        ExpenseRecord("exp_2", "Home Collection Fuel & Courier", "Courier / Travel", 320.0, PaymentMode.CASH, now - 2 * 3600_000L, "3 home visits"),
        ExpenseRecord("exp_3", "Staff Tea, Water & Stationery", "Office / Pantry", 240.0, PaymentMode.CASH, now - 1 * 3600_000L, "Receipt papers + pantry")
    )

    data class DemoSeedBundle(
        val doctors: List<Doctor>,
        val settlements: List<DoctorSettlement>,
        val patients: List<PatientRecord>,
        val orders: List<LabOrder>,
        val results: List<TestResultRecord>,
        val inventory: List<InventoryItem>,
        val expenses: List<ExpenseRecord>
    )

    fun buildDemoBundle(now: Long = System.currentTimeMillis()): DemoSeedBundle {
        val doctors = demoDoctors()
        val patients = listOf(
            PatientRecord("pat_1", "9876543210", "Aarav Sharma", 38, Gender.MALE, now - 5 * 3600_000L),
            PatientRecord("pat_2", "9811223344", "Meera Iyer", 31, Gender.FEMALE, now - 4 * 3600_000L),
            PatientRecord("pat_3", "9899001122", "Rohan Gupta", 54, Gender.MALE, now - 3 * 3600_000L),
            PatientRecord("pat_4", "9765432109", "Kavita Verma", 26, Gender.FEMALE, now - 2 * 3600_000L),
            PatientRecord("pat_5", "9900112233", "Devansh Kapoor", 9, Gender.MALE, now - 45 * 60_000L)
        )

        val orders = listOf(
            LabOrder(
                id = "ord_1001",
                sampleId = "LAB-2026-1001",
                patientId = "pat_1",
                patientName = "Aarav Sharma",
                patientAge = 38,
                patientGender = Gender.MALE,
                patientMobile = "9876543210",
                doctorId = "doc_1",
                doctorName = "Dr. Vikram Malhotra",
                collectionCenter = "Main Center",
                collectionType = CollectionType.WALK_IN,
                status = SampleStatus.REPORT_READY,
                statusTimestamps = mapOf(
                    SampleStatus.REGISTERED.name to now - 5 * 3600_000L,
                    SampleStatus.SAMPLE_COLLECTED.name to now - 4 * 3600_000L,
                    SampleStatus.IN_PROCESS.name to now - 3 * 3600_000L,
                    SampleStatus.REPORT_READY.name to now - 90 * 60_000L
                ),
                selectedTests = listOf(
                    OrderedTestItem("test_cbc", "CBC", "Complete Blood Count (CBC)", 350.0),
                    OrderedTestItem("test_lipid", "LIPID", "Lipid Profile", 550.0)
                ),
                subtotal = 900.0,
                discountType = DiscountType.AMOUNT,
                discountValue = 50.0,
                netPayable = 850.0,
                amountPaid = 850.0,
                balanceDue = 0.0,
                paymentMode = PaymentMode.UPI,
                createdAt = now - 5 * 3600_000L,
                updatedAt = now - 90 * 60_000L
            ),
            LabOrder(
                id = "ord_1002",
                sampleId = "LAB-2026-1002",
                patientId = "pat_2",
                patientName = "Meera Iyer",
                patientAge = 31,
                patientGender = Gender.FEMALE,
                patientMobile = "9811223344",
                doctorId = "doc_2",
                doctorName = "Dr. Priya Nair",
                collectionCenter = "Main Center",
                collectionType = CollectionType.HOME_COLLECTION,
                status = SampleStatus.DELIVERED,
                statusTimestamps = mapOf(
                    SampleStatus.REGISTERED.name to now - 4 * 3600_000L,
                    SampleStatus.SAMPLE_COLLECTED.name to now - 3 * 3600_000L,
                    SampleStatus.IN_PROCESS.name to now - 2 * 3600_000L,
                    SampleStatus.REPORT_READY.name to now - 75 * 60_000L,
                    SampleStatus.DELIVERED.name to now - 30 * 60_000L
                ),
                selectedTests = listOf(
                    OrderedTestItem("test_cbc", "CBC", "Complete Blood Count (CBC)", 350.0),
                    OrderedTestItem("test_tft", "TFT", "Thyroid Profile (T3, T4, TSH)", 550.0)
                ),
                subtotal = 900.0,
                discountType = DiscountType.AMOUNT,
                discountValue = 0.0,
                netPayable = 900.0,
                amountPaid = 900.0,
                balanceDue = 0.0,
                paymentMode = PaymentMode.CASH,
                createdAt = now - 4 * 3600_000L,
                updatedAt = now - 30 * 60_000L
            ),
            LabOrder(
                id = "ord_1003",
                sampleId = "LAB-2026-1003",
                patientId = "pat_3",
                patientName = "Rohan Gupta",
                patientAge = 54,
                patientGender = Gender.MALE,
                patientMobile = "9899001122",
                doctorId = "doc_4",
                doctorName = "Dr. Sunita Deshmukh",
                collectionCenter = "Main Center",
                collectionType = CollectionType.WALK_IN,
                status = SampleStatus.IN_PROCESS,
                statusTimestamps = mapOf(
                    SampleStatus.REGISTERED.name to now - 3 * 3600_000L,
                    SampleStatus.SAMPLE_COLLECTED.name to now - 150 * 60_000L,
                    SampleStatus.IN_PROCESS.name to now - 80 * 60_000L
                ),
                selectedTests = listOf(
                    OrderedTestItem("pkg_full_body", "FULL_BODY", "Full Body Checkup Package", 1799.0, isPackage = true)
                ),
                subtotal = 1799.0,
                discountType = DiscountType.AMOUNT,
                discountValue = 99.0,
                netPayable = 1700.0,
                amountPaid = 1000.0,
                balanceDue = 700.0,
                paymentMode = PaymentMode.CASH,
                createdAt = now - 3 * 3600_000L,
                updatedAt = now - 80 * 60_000L
            ),
            LabOrder(
                id = "ord_1004",
                sampleId = "LAB-2026-1004",
                patientId = "pat_4",
                patientName = "Kavita Verma",
                patientAge = 26,
                patientGender = Gender.FEMALE,
                patientMobile = "9765432109",
                doctorId = "doc_1",
                doctorName = "Dr. Vikram Malhotra",
                collectionCenter = "South Branch",
                collectionType = CollectionType.WALK_IN,
                status = SampleStatus.SAMPLE_COLLECTED,
                statusTimestamps = mapOf(
                    SampleStatus.REGISTERED.name to now - 2 * 3600_000L,
                    SampleStatus.SAMPLE_COLLECTED.name to now - 60 * 60_000L
                ),
                selectedTests = listOf(
                    OrderedTestItem("test_lft", "LFT", "Liver Function Test (LFT)", 650.0),
                    OrderedTestItem("test_widal", "WIDAL", "Widal Test (Typhoid)", 250.0)
                ),
                subtotal = 900.0,
                discountType = DiscountType.PERCENT,
                discountValue = 10.0,
                netPayable = 810.0,
                amountPaid = 500.0,
                balanceDue = 310.0,
                paymentMode = PaymentMode.CARD,
                createdAt = now - 2 * 3600_000L,
                updatedAt = now - 60 * 60_000L
            ),
            LabOrder(
                id = "ord_1005",
                sampleId = "LAB-2026-1005",
                patientId = "pat_5",
                patientName = "Devansh Kapoor",
                patientAge = 9,
                patientGender = Gender.MALE,
                patientMobile = "9900112233",
                doctorId = "doc_self",
                doctorName = "Self / Direct Walk-in",
                collectionCenter = "Main Center",
                collectionType = CollectionType.HOME_COLLECTION,
                status = SampleStatus.REGISTERED,
                statusTimestamps = mapOf(
                    SampleStatus.REGISTERED.name to now - 45 * 60_000L
                ),
                selectedTests = listOf(
                    OrderedTestItem("test_cbc", "CBC", "Complete Blood Count (CBC)", 350.0),
                    OrderedTestItem("test_urine", "URINE", "Urine Routine & Microscopy", 200.0)
                ),
                subtotal = 550.0,
                discountType = DiscountType.AMOUNT,
                discountValue = 0.0,
                netPayable = 550.0,
                amountPaid = 550.0,
                balanceDue = 0.0,
                paymentMode = PaymentMode.CASH,
                createdAt = now - 45 * 60_000L,
                updatedAt = now - 45 * 60_000L
            )
        )

        val results = listOf(
            TestResultRecord(
                orderId = "ord_1001",
                testId = "test_cbc",
                testCode = "CBC",
                testName = "Complete Blood Count (CBC)",
                parameterValues = mapOf(
                    "cbc_hb" to "14.2",
                    "cbc_wbc" to "12400", // High
                    "cbc_rbc" to "4.9",
                    "cbc_plt" to "2.4",
                    "cbc_pcv" to "43.0",
                    "cbc_mcv" to "87.8",
                    "cbc_mch" to "29.0",
                    "cbc_mchc" to "33.0",
                    "cbc_neut" to "68",
                    "cbc_lymph" to "26"
                ),
                notes = "Mild leukocytosis noted; correlate clinically.",
                updatedAt = now - 95 * 60_000L
            ),
            TestResultRecord(
                orderId = "ord_1001",
                testId = "test_lipid",
                testCode = "LIPID",
                testName = "Lipid Profile",
                parameterValues = mapOf(
                    "lip_total_chol" to "238", // High
                    "lip_tg" to "195",         // High
                    "lip_hdl" to "38",         // Low
                    "lip_vldl" to "39.0",      // High (195/5)
                    "lip_ldl" to "161.0"       // High (238-38-39)
                ),
                notes = "Dyslipidemia pattern; repeat fasting lipid panel after 8 weeks.",
                updatedAt = now - 90 * 60_000L
            ),
            TestResultRecord(
                orderId = "ord_1002",
                testId = "test_cbc",
                testCode = "CBC",
                testName = "Complete Blood Count (CBC)",
                parameterValues = mapOf(
                    "cbc_hb" to "10.8", // Low for female
                    "cbc_wbc" to "7600",
                    "cbc_rbc" to "3.9",
                    "cbc_plt" to "2.9",
                    "cbc_pcv" to "34.5",
                    "cbc_mcv" to "88.5",
                    "cbc_mch" to "27.7",
                    "cbc_mchc" to "31.3",
                    "cbc_neut" to "60",
                    "cbc_lymph" to "34"
                ),
                notes = "Mild anemia; iron profile advised.",
                updatedAt = now - 80 * 60_000L
            ),
            TestResultRecord(
                orderId = "ord_1002",
                testId = "test_tft",
                testCode = "TFT",
                testName = "Thyroid Profile (T3, T4, TSH)",
                parameterValues = mapOf(
                    "tft_t3" to "118",
                    "tft_t4" to "7.8",
                    "tft_tsh" to "6.42" // High
                ),
                notes = "Subclinical hypothyroidism pattern.",
                updatedAt = now - 75 * 60_000L
            )
        )

        val settlements = listOf(
            DoctorSettlement(UUID.randomUUID().toString(), "doc_2", 100.0, now - 1800_000L, "Partial UPI payout")
        )

        return DemoSeedBundle(
            doctors = doctors,
            settlements = settlements,
            patients = patients,
            orders = orders,
            results = results,
            inventory = demoInventory(now),
            expenses = demoExpenses(now)
        )
    }
}
