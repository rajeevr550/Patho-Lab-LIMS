package com.example.model

import android.content.Context
import java.util.Locale

enum class WhatsAppLanguage(val code: String, val label: String) {
    ENGLISH("en", "English"),
    HINDI("hi", "हिंदी (Hindi)")
}

enum class WhatsAppTemplateType(val key: String, val label: String) {
    RECEIPT("receipt", "Billing Receipt"),
    REPORT("report", "Report Ready"),
    RECOLLECTION("recollection", "Sample Recollection"),
    DUE_REMINDER("due_reminder", "Due Reminder"),
    FASTING_HOME("fasting_home", "Fasting / Home Visit")
}

data class WhatsAppTemplatesConfig(
    val language: WhatsAppLanguage = WhatsAppLanguage.ENGLISH,
    val receipt: String = defaultTemplate(WhatsAppTemplateType.RECEIPT, WhatsAppLanguage.ENGLISH),
    val report: String = defaultTemplate(WhatsAppTemplateType.REPORT, WhatsAppLanguage.ENGLISH),
    val recollection: String = defaultTemplate(WhatsAppTemplateType.RECOLLECTION, WhatsAppLanguage.ENGLISH),
    val dueReminder: String = defaultTemplate(WhatsAppTemplateType.DUE_REMINDER, WhatsAppLanguage.ENGLISH),
    val fastingHome: String = defaultTemplate(WhatsAppTemplateType.FASTING_HOME, WhatsAppLanguage.ENGLISH)
) {
    fun get(type: WhatsAppTemplateType): String = when (type) {
        WhatsAppTemplateType.RECEIPT -> receipt
        WhatsAppTemplateType.REPORT -> report
        WhatsAppTemplateType.RECOLLECTION -> recollection
        WhatsAppTemplateType.DUE_REMINDER -> dueReminder
        WhatsAppTemplateType.FASTING_HOME -> fastingHome
    }

    fun withTemplate(type: WhatsAppTemplateType, value: String): WhatsAppTemplatesConfig = when (type) {
        WhatsAppTemplateType.RECEIPT -> copy(receipt = value)
        WhatsAppTemplateType.REPORT -> copy(report = value)
        WhatsAppTemplateType.RECOLLECTION -> copy(recollection = value)
        WhatsAppTemplateType.DUE_REMINDER -> copy(dueReminder = value)
        WhatsAppTemplateType.FASTING_HOME -> copy(fastingHome = value)
    }

    companion object {
        fun forLanguage(lang: WhatsAppLanguage): WhatsAppTemplatesConfig = WhatsAppTemplatesConfig(
            language = lang,
            receipt = defaultTemplate(WhatsAppTemplateType.RECEIPT, lang),
            report = defaultTemplate(WhatsAppTemplateType.REPORT, lang),
            recollection = defaultTemplate(WhatsAppTemplateType.RECOLLECTION, lang),
            dueReminder = defaultTemplate(WhatsAppTemplateType.DUE_REMINDER, lang),
            fastingHome = defaultTemplate(WhatsAppTemplateType.FASTING_HOME, lang)
        )

        fun defaultTemplate(type: WhatsAppTemplateType, lang: WhatsAppLanguage): String {
            return when (lang) {
                WhatsAppLanguage.ENGLISH -> when (type) {
                    WhatsAppTemplateType.RECEIPT -> """
*{labName}*
{address} | Ph: {phone}
-------------------------
*BILLING RECEIPT*
Sample ID: *{sampleId}*
Patient: {patientName} ({ageGender})
Ref. By: {doctorName}
Date: {date}

*Tests Booked:*
{tests}

Net Payable: *₹{netBill}*
Paid ({paymentMode}): ₹{paid} | Due: *₹{due}*
Thank you for trusting {labName}!
                    """.trimIndent()

                    WhatsAppTemplateType.REPORT -> """
*{labName}* (Reg: {regNo})
-------------------------
*PATHOLOGY LAB REPORT READY*
Patient: *{patientName}* ({ageGender})
Sample ID: *{sampleId}* ({branch})
Ref. By: {doctorName}
Tests: {tests}

{summary}

Please collect your signed A4 report from {branch} or check the attached PDF.
Lab Contact: {phone}
                    """.trimIndent()

                    WhatsAppTemplateType.RECOLLECTION -> """
*{labName}*
-------------------------
*SAMPLE RECOLLECTION REQUEST*
Dear *{patientName}*,
Your sample (*{sampleId}*) requires a fresh recollection due to: *{reason}*.

For 100% accurate pathology results, we kindly request a *FREE fresh sample recollection* at {branch} (or reply to schedule a free home visit).
Tests: {tests}
Contact: {phone}
                    """.trimIndent()

                    WhatsAppTemplateType.DUE_REMINDER -> """
*{labName}*
Dear *{patientName}*,
This is a gentle reminder for your pending lab bill balance.
Sample ID: *{sampleId}* ({branch})
Net Bill: ₹{netBill} | Paid: ₹{paid} | *Balance Due: ₹{due}*

Kindly clear the balance via Cash/UPI before report collection.
Contact: {phone}
                    """.trimIndent()

                    WhatsAppTemplateType.FASTING_HOME -> """
*{labName} — Home Collection & Fasting Guide*
Dear *{patientName}*,
Your home sample collection (*{sampleId}*) is confirmed.
Slot: *{slot}* | Phlebotomist: *{phlebotomist}*

*Fasting Tip:* For Fasting Sugar / Lipid Profile, please stay 10–12 hours fasting (plain water allowed).
Helpline: {phone}
                    """.trimIndent()
                }

                WhatsAppLanguage.HINDI -> when (type) {
                    WhatsAppTemplateType.RECEIPT -> """
*{labName}*
{address} | फ़ोन: {phone}
-------------------------
*बिल रसीद (BILLING RECEIPT)*
सैंपल आईडी: *{sampleId}*
मरीज़: {patientName} ({ageGender})
रेफरल डॉक्टर: {doctorName}
तारीख: {date}

*बुक किए गए टेस्ट:*
{tests}

कुल बिल: *₹{netBill}*
जमा ({paymentMode}): ₹{paid} | बकाया: *₹{due}*
{labName} पर विश्वास के लिए धन्यवाद!
                    """.trimIndent()

                    WhatsAppTemplateType.REPORT -> """
*{labName}* (Reg: {regNo})
-------------------------
*आपकी लैब रिपोर्ट तैयार है*
मरीज़: *{patientName}* ({ageGender})
सैंपल आईडी: *{sampleId}* ({branch})
डॉक्टर: {doctorName}
टेस्ट: {tests}

{summary}

कृपया अपनी साइन की हुई A4 रिपोर्ट {branch} से प्राप्त करें या PDF देखें।
संपर्क: {phone}
                    """.trimIndent()

                    WhatsAppTemplateType.RECOLLECTION -> """
*{labName}*
-------------------------
*सैंपल री-कलेक्शन अनुरोध*
नमस्ते *{patientName}* जी,
आपका सैंपल (*{sampleId}*) जांच के लिए उपयुक्त नहीं पाया गया। कारण: *{reason}*।

100% सही रिपोर्ट के लिए कृपया {branch} पर *निःशुल्क (FREE) नया सैंपल* दें या फ्री होम कलेक्शन के लिए रिप्लाई करें।
टेस्ट: {tests} | संपर्क: {phone}
                    """.trimIndent()

                    WhatsAppTemplateType.DUE_REMINDER -> """
*{labName}*
नमस्ते *{patientName}* जी,
आपके लैब बिल (*{sampleId}*) में *₹{due}* बकाया है (कुल बिल: ₹{netBill}, जमा: ₹{paid})।

कृपया रिपोर्ट प्राप्त करने से पहले Cash या UPI से बकाया राशि जमा करें।
संपर्क: {phone}
                    """.trimIndent()

                    WhatsAppTemplateType.FASTING_HOME -> """
*{labName} — होम कलेक्शन एवं फास्टिंग निर्देश*
नमस्ते *{patientName}* जी,
आपका होम सैंपल कलेक्शन (*{sampleId}*) बुक हो गया है।
समय: *{slot}* | फ्लेबोटोमिस्ट: *{phlebotomist}*

*फास्टिंग निर्देश:* शुगर / लिपिड टेस्ट के लिए कृपया 10–12 घंटे खाली पेट रहें (सादा पानी पी सकते हैं)।
हेल्पलाइन: {phone}
                    """.trimIndent()
                }
            }
        }
    }
}

object ClinicalInterpretationLibrary {

    fun defaultFootnoteForTest(testCode: String, testName: String, category: String = ""): String {
        val key = "$testCode $testName $category".lowercase(Locale.US)
        return when {
            key.contains("hba1c") || key.contains("glycated") ->
                "ADA 2024 Criteria: Normal < 5.7% • Prediabetes 5.7 – 6.4% • Diabetes ≥ 6.5% • Target for most non-pregnant diabetic adults < 7.0%. Reflects average blood glucose over the past 8–12 weeks."
            key.contains("tft") || key.contains("ftft") || key.contains("thyroid") || key.contains("tsh") ->
                "Clinical Interpretation: Primary Hypothyroidism shows elevated TSH with low T3/T4; Subclinical Hypothyroidism shows mildly raised TSH with normal T3/T4; Hyperthyroidism shows suppressed TSH with high T3/T4. Correlate clinically and with thyroid medication timing."
            key.contains("lipid") || key.contains("cholesterol") ->
                "NCEP ATP III Guidelines: Desirable Total Cholesterol < 200 mg/dL • Optimal LDL < 100 mg/dL • Normal Triglycerides < 150 mg/dL • Protective HDL ≥ 40 mg/dL (M) / ≥ 50 mg/dL (F). 10–12 hrs overnight fasting specimen recommended."
            key.contains("ogtt") || key.contains("sugar") || key.contains("glucose") || key.contains("fbs") || key.contains("ppbs") || key.contains("rbs") || key.contains("bs") ->
                "ADA Glycemic Cutoffs: Fasting Plasma Glucose Normal 70–99 mg/dL • Impaired Fasting 100–125 mg/dL • Diabetes ≥ 126 mg/dL. 2-Hr Post-Prandial Normal < 140 mg/dL • Diabetes ≥ 200 mg/dL."
            key.contains("lft") || key.contains("liver") || key.contains("bilirubin") ->
                "Hepatobiliary Note: Raised SGOT/SGPT indicates hepatocellular injury; elevated ALP/GGT & Direct Bilirubin suggest cholestatic pattern. Low Serum Albumin or reversed A/G ratio may indicate chronic hepatic or nutritional dysfunction."
            key.contains("microalb") || key.contains("upcr") || key.contains("acr") ->
                "KDIGO Albuminuria Categories: Normal to mildly increased < 30 mg/g • Moderately increased (Microalbuminuria) 30–300 mg/g • Severely increased > 300 mg/g. Confirm persistent elevation on 2 of 3 specimens."
            key.contains("kft") || key.contains("rft") || key.contains("kidney") || key.contains("renal") || key.contains("creatinine") ->
                "Renal Assessment: Serum Creatinine & Blood Urea reflect glomerular filtration and hydration status. Interpret alongside eGFR, clinical history, and serum electrolytes."
            key.contains("cbc") || key.contains("hemogram") || key.contains("pbs") || key.contains("retic") ->
                "Hematology Note: Automated cell counter values verified against analyzer flags. Low Hb with low MCV suggests microcytic anemia; raised TLC/Neutrophils may suggest acute infection. Low platelets (< 1.5 Lakh/µL) should be confirmed on peripheral blood smear."
            key.contains("pt_inr") || key.contains("aptt") || key.contains("prothrombin") ->
                "Coagulation Note: Therapeutic INR target for most anticoagulation indications (Warfarin) is 2.0–3.0 (2.5–3.5 for mechanical valves). Prolonged PT/APTT without anticoagulant therapy requires hepatic and factor evaluation."
            key.contains("d_dimer") || key.contains("d-dimer") ->
                "Thrombosis Screen: D-Dimer < 500 ng/mL FEU has high negative predictive value for ruling out acute DVT/PE in low-to-moderate pretest probability patients. Elevated values are non-specific (infection, trauma, malignancy, pregnancy)."
            key.contains("cardiac") || key.contains("troponin") || key.contains("bnp") ->
                "Cardiology Alert: High-sensitivity Troponin-I elevation indicates acute myocardial injury; interpret serial 0h/3h values alongside ECG and chest pain history. NT-proBNP < 125 pg/mL helps exclude heart failure in non-acute settings."
            key.contains("iron") || key.contains("ferritin") ->
                "Anemia Workup: Low Ferritin (< 30 ng/mL) and low Transferrin Saturation (< 16%) indicate Iron Deficiency. Normal/high Ferritin with low Serum Iron & low TIBC suggests Anemia of Chronic Inflammation."
            key.contains("crp") ->
                "Inflammation Note: hs-CRP < 1.0 mg/L low CV risk • 1.0–3.0 mg/L average risk • > 5–10 mg/L suggests acute infection, tissue injury, or systemic inflammation."
            key.contains("pancreas") || key.contains("amylase") || key.contains("lipase") ->
                "Pancreatic Note: Serum Lipase is more specific and remains elevated longer than Amylase; values > 3× Upper Limit of Normal strongly support acute pancreatitis when correlated with abdominal pain/imaging."
            key.contains("dengue") ->
                "Serology Note: NS1 Antigen is detectable from Day 1–5 of fever; IgM antibodies appear after Day 4–5 (acute infection); IgG indicates past/secondary exposure. Correlate with serial Platelet counts & Hematocrit."
            key.contains("widal") || key.contains("typhidot") ->
                "Microbiology Note: Single raised Widal titre ≥ 1:160 for S. Typhi O/H or positive Typhidot IgM is suggestive of acute enteric fever in endemic regions; confirm with Blood Culture."
            key.contains("hiv") || key.contains("hbsag") || key.contains("hcv") || key.contains("vdrl") ->
                "Viral Screening Note: Screening assays must be interpreted per NACO/CDC algorithms. Reactive results require confirmation via supplementary Assay / Viral Load (NAT/PCR) before clinical diagnosis."
            key.contains("torch") ->
                "Antenatal Serology Note: IgG positivity with negative IgM usually indicates past exposure/immunity; IgM positivity requires IgG Avidity testing and clinical correlation to distinguish acute primary infection."
            key.contains("psa") || key.contains("ca125") || key.contains("cea") || key.contains("afp") || key.contains("tumor") ->
                "Oncology Marker Note: Serum tumor markers must be interpreted in conjunction with clinical examination, imaging, and histopathology; benign inflammatory conditions can cause mild elevations."
            key.contains("vit_b12") || key.contains("b12") || key.contains("folate") ->
                "Micronutrient Note: Vitamin B12 < 200 pg/mL indicates deficiency (megaloblastic anemia / neuropathy risk); borderline values (200–300 pg/mL) may warrant homocysteine/MMA correlation."
            key.contains("vitamin d") || key.contains("vit_d") || key.contains("25-oh") ->
                "Vitamin D Status: Deficient < 20 ng/mL • Insufficient 20–29 ng/mL • Sufficient 30–100 ng/mL • Toxicity > 100 ng/mL."
            key.contains("amh") || key.contains("beta_hcg") || key.contains("prolactin") || key.contains("fsh") ->
                "Endocrine Note: Interpret reproductive hormones with menstrual cycle day (follicular/ovulatory/luteal), gestational age, and stress/medication history."
            key.contains("culture") || key.contains("c/s") || key.contains("microbiology") ->
                "CLSI Antibiogram Note: S = Sensitive (effective at standard dosage), I = Intermediate (dose-dependent), R = Resistant. Antibiotic choice must be correlated with patient allergies, clinical site, and renal/hepatic function."
            key.contains("semen") ->
                "WHO 2021 (6th Ed.) Criteria: Lower reference limits — Volume ≥ 1.4 mL, Concentration ≥ 16 Million/mL, Progressive Motility ≥ 30%, Total Motility ≥ 42%, Normal Morphology ≥ 4%. Minimum 2–7 days abstinence recommended."
            key.contains("pap") ->
                "Cytology Note (Bethesda 2014): Reported per The Bethesda System for Reporting Cervical Cytology. Correlate abnormal epithelial findings with HPV DNA testing and colposcopy."
            key.contains("histo") || key.contains("biopsy") || key.contains("fnac") ->
                "Pathology Note: Microscopic impression must be correlated with clinical history, surgical findings, and radiology. Slides and blocks are archived per NABL retention guidelines."
            key.contains("urine") ->
                "Clinical Pathology Note: Presence of > 5 Pus Cells/HPF, bacteria, or nitrites may indicate Urinary Tract Infection (confirm with Urine C/S). Persistent albuminuria or glycosuria requires renal & glycemic evaluation."
            key.contains("stool") ->
                "Clinical Pathology Note: Stool occult blood requires 3-day dietary restriction of red meat/NSAIDs for best specificity; positive ova/cyst findings warrant targeted antiparasitic therapy."
            else -> ""
        }
    }
}

object ClinicalTemplatesStore {

    private const val PREFS_NAME = "patholab_clinical_templates_prefs"
    private const val KEY_WA_LANG = "wa_lang"
    private const val KEY_WA_PREFIX = "wa_tpl_"
    private const val KEY_FOOTNOTE_PREFIX = "footnote_code_"
    private const val KEY_INCLUDE_FOOTNOTES = "include_footnotes_default"

    private fun prefs(context: Context) =
        context.applicationContext.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)

    fun loadWhatsAppTemplates(context: Context): WhatsAppTemplatesConfig {
        val p = prefs(context)
        val langCode = p.getString(KEY_WA_LANG, WhatsAppLanguage.ENGLISH.code)
        val lang = WhatsAppLanguage.entries.firstOrNull { it.code == langCode } ?: WhatsAppLanguage.ENGLISH
        return WhatsAppTemplatesConfig(
            language = lang,
            receipt = p.getString(KEY_WA_PREFIX + WhatsAppTemplateType.RECEIPT.key, null)
                ?: WhatsAppTemplatesConfig.defaultTemplate(WhatsAppTemplateType.RECEIPT, lang),
            report = p.getString(KEY_WA_PREFIX + WhatsAppTemplateType.REPORT.key, null)
                ?: WhatsAppTemplatesConfig.defaultTemplate(WhatsAppTemplateType.REPORT, lang),
            recollection = p.getString(KEY_WA_PREFIX + WhatsAppTemplateType.RECOLLECTION.key, null)
                ?: WhatsAppTemplatesConfig.defaultTemplate(WhatsAppTemplateType.RECOLLECTION, lang),
            dueReminder = p.getString(KEY_WA_PREFIX + WhatsAppTemplateType.DUE_REMINDER.key, null)
                ?: WhatsAppTemplatesConfig.defaultTemplate(WhatsAppTemplateType.DUE_REMINDER, lang),
            fastingHome = p.getString(KEY_WA_PREFIX + WhatsAppTemplateType.FASTING_HOME.key, null)
                ?: WhatsAppTemplatesConfig.defaultTemplate(WhatsAppTemplateType.FASTING_HOME, lang)
        )
    }

    fun saveWhatsAppTemplates(context: Context, config: WhatsAppTemplatesConfig) {
        prefs(context).edit()
            .putString(KEY_WA_LANG, config.language.code)
            .putString(KEY_WA_PREFIX + WhatsAppTemplateType.RECEIPT.key, config.receipt)
            .putString(KEY_WA_PREFIX + WhatsAppTemplateType.REPORT.key, config.report)
            .putString(KEY_WA_PREFIX + WhatsAppTemplateType.RECOLLECTION.key, config.recollection)
            .putString(KEY_WA_PREFIX + WhatsAppTemplateType.DUE_REMINDER.key, config.dueReminder)
            .putString(KEY_WA_PREFIX + WhatsAppTemplateType.FASTING_HOME.key, config.fastingHome)
            .apply()
    }

    fun renderTemplate(template: String, variables: Map<String, String>): String {
        var result = template
        variables.forEach { (k, v) ->
            result = result.replace("{$k}", v)
        }
        return result
    }

    fun getFootnoteForTest(context: Context, test: TestDefinition): String {
        val key = KEY_FOOTNOTE_PREFIX + test.code.trim().uppercase(Locale.US)
        val p = prefs(context)
        if (p.contains(key)) {
            return p.getString(key, "").orEmpty().trim()
        }
        return ClinicalInterpretationLibrary.defaultFootnoteForTest(test.code, test.name, test.category)
    }

    fun saveCustomFootnote(context: Context, testCode: String, footnote: String) {
        val key = KEY_FOOTNOTE_PREFIX + testCode.trim().uppercase(Locale.US)
        prefs(context).edit().putString(key, footnote.trim()).apply()
    }

    fun getIncludeFootnotesDefault(context: Context): Boolean =
        prefs(context).getBoolean(KEY_INCLUDE_FOOTNOTES, true)

    fun setIncludeFootnotesDefault(context: Context, enabled: Boolean) {
        prefs(context).edit().putBoolean(KEY_INCLUDE_FOOTNOTES, enabled).apply()
    }
}
