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
                TestParameter("cbc_wbc", "Total WBC Count", "cells/µL", ParameterInputType.NUMERIC, 4000.0, 11000.0, 4000.0, 11000.0, 5000.0, 13500.0),
                TestParameter("cbc_rbc", "RBC Count", "million/µL", ParameterInputType.NUMERIC, 4.5, 5.9, 3.8, 5.2, 4.0, 5.2),
                TestParameter("cbc_plt", "Platelet Count", "lakhs/µL", ParameterInputType.NUMERIC, 1.5, 4.5, 1.5, 4.5, 1.5, 4.5),
                TestParameter("cbc_pcv", "PCV / Hematocrit", "%", ParameterInputType.NUMERIC, 40.0, 50.0, 36.0, 46.0, 34.0, 42.0),
                TestParameter("cbc_mcv", "MCV", "fL", ParameterInputType.NUMERIC, 80.0, 100.0, 80.0, 100.0, 75.0, 95.0, autoFormulaHint = "(PCV × 10) / RBC"),
                TestParameter("cbc_mch", "MCH", "pg", ParameterInputType.NUMERIC, 27.0, 32.0, 27.0, 32.0, 25.0, 31.0, autoFormulaHint = "(Hb × 10) / RBC"),
                TestParameter("cbc_mchc", "MCHC", "g/dL", ParameterInputType.NUMERIC, 32.0, 36.0, 32.0, 36.0, 31.0, 35.5, autoFormulaHint = "(Hb × 100) / PCV"),
                TestParameter("cbc_neut", "Neutrophils", "%", ParameterInputType.NUMERIC, 40.0, 75.0, 40.0, 75.0, 35.0, 65.0),
                TestParameter("cbc_lymph", "Lymphocytes", "%", ParameterInputType.NUMERIC, 20.0, 45.0, 20.0, 45.0, 25.0, 55.0)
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
                TestParameter("lft_alp", "Alkaline Phosphatase", "U/L", ParameterInputType.NUMERIC, 40.0, 130.0, 35.0, 120.0, 60.0, 300.0),
                TestParameter("lft_total_protein", "Total Protein", "g/dL", ParameterInputType.NUMERIC, 6.4, 8.3, 6.4, 8.3, 6.0, 8.0),
                TestParameter("lft_albumin", "Serum Albumin", "g/dL", ParameterInputType.NUMERIC, 3.5, 5.2, 3.5, 5.2, 3.4, 5.0),
                TestParameter("lft_globulin", "Serum Globulin", "g/dL", ParameterInputType.NUMERIC, 2.0, 3.5, 2.0, 3.5, 2.0, 3.5, autoFormulaHint = "Total Protein - Albumin"),
                TestParameter("lft_ag_ratio", "A/G Ratio", "Ratio", ParameterInputType.NUMERIC, 1.1, 2.2, 1.1, 2.2, 1.1, 2.2, autoFormulaHint = "Albumin / Globulin")
            )
        ),
        TestDefinition(
            id = "test_kft",
            code = "KFT",
            name = "Kidney Function Test (KFT)",
            category = "Biochemistry",
            tubeType = TubeType.SERUM,
            price = 600.0,
            parameters = listOf(
                TestParameter("kft_urea", "Blood Urea", "mg/dL", ParameterInputType.NUMERIC, 15.0, 40.0, 15.0, 40.0, 10.0, 35.0),
                TestParameter("kft_creat", "Serum Creatinine", "mg/dL", ParameterInputType.NUMERIC, 0.7, 1.3, 0.6, 1.1, 0.3, 0.7),
                TestParameter("kft_uric", "Serum Uric Acid", "mg/dL", ParameterInputType.NUMERIC, 3.5, 7.2, 2.6, 6.0, 2.5, 5.5),
                TestParameter("kft_na", "Serum Sodium (Na+)", "mEq/L", ParameterInputType.NUMERIC, 135.0, 145.0, 135.0, 145.0, 135.0, 145.0),
                TestParameter("kft_k", "Serum Potassium (K+)", "mEq/L", ParameterInputType.NUMERIC, 3.5, 5.1, 3.5, 5.1, 3.5, 5.1)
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
                TestParameter("lip_ldl", "LDL Cholesterol", "mg/dL", ParameterInputType.NUMERIC, 0.0, 100.0, 0.0, 100.0, 0.0, 100.0, autoFormulaHint = "Total Chol - HDL - VLDL")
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
                TestParameter("uri_pus", "Pus Cells", "/HPF", ParameterInputType.NUMERIC, 0.0, 5.0, 0.0, 5.0, 0.0, 5.0),
                TestParameter("uri_rbc", "RBCs", "/HPF", ParameterInputType.NUMERIC, 0.0, 2.0, 0.0, 2.0, 0.0, 2.0)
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
                TestParameter("hba1c_eag", "Estimated Avg. Glucose (eAG)", "mg/dL", ParameterInputType.NUMERIC, 70.0, 126.0, 70.0, 126.0, 70.0, 126.0)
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
