# PathoLab LIMS — Complete Pathology Lab & Diagnostic Center Suite

An enterprise-grade **Pathology Laboratory Information Management System (LIMS)** available as both a **Native Android App (Kotlin + Jetpack Compose)** and a **100% Offline-Capable Web App / PWA**.

---

## Direct Download & Live Webpage Links

| Platform | Direct Access | Notes |
| :--- | :--- | :--- |
| **Android App (.apk)** | [**Download PathoLab-LIMS.apk (Direct)**](./docs/PathoLab-LIMS.apk?raw=true) | Pre-built ready-to-install Android APK (`28 MB`, Android 8.0+) |
| **Latest Auto-Built APK (GitHub Releases)** | `https://github.com/<YOUR_USERNAME>/<YOUR_REPO>/releases/latest/download/PathoLab-LIMS.apk` | Automatically updated on every `push` via [GitHub Actions](./.github/workflows/build-apk.yml) |
| **Web LIMS (GitHub Pages Webpage)** | `https://<YOUR_USERNAME>.github.io/<YOUR_REPO>/` | Enable **GitHub Pages** from `/docs` folder (works 100% offline as a PWA) |
| **Offline Web File (Local Browser)** | [**Open `docs/index.html`**](./docs/index.html) | Single-file zero-dependency Web LIMS — open directly in Chrome / Edge / Safari |

> **Setup Webpage Link in 10 Seconds (GitHub Pages):**
> Go to your GitHub Repository **Settings → Pages → Build and deployment → Source: Deploy from a branch → Branch: `main` / Folder: `/docs` → Save**.
> Once saved, both your live webpage (`https://<YOUR_USERNAME>.github.io/<YOUR_REPO>/`) and direct webpage APK download (`https://<YOUR_USERNAME>.github.io/<YOUR_REPO>/PathoLab-LIMS.apk`) work immediately.

---

## Key Capabilities & Modules

- **55+ Pathology Tests & 6 Health Packages:**
  - **Hematology & Coagulation:** CBC (5-Part Diff + Auto Red Cell Indices), ESR, Blood Group, Reticulocyte Count, Peripheral Blood Smear (PBS), PT/INR (Auto-INR), APTT, D-Dimer
  - **Biochemistry & Cardiac:** LFT + GGT (Auto Indirect Bilirubin, Globulin, A/G Ratio), KFT/RFT (Auto BUN), Lipid Profile (Auto VLDL, LDL, Non-HDL, TC/HDL Ratio), FBS/PPBS/RBS/OGTT, HbA1c (Auto eAG), Electrolytes, Calcium/Phosphorus, Iron Studies (Auto UIBC & TSAT%), Ferritin, CRP, Amylase/Lipase, Cardiac Troponin-I/CK-MB, NT-proBNP
  - **Endocrinology & Hormones:** Total & Free Thyroid Profile (TFT / FTFT), Vitamin D (25-OH), Vitamin B12, Folate, Prolactin, FSH/LH, Beta-hCG, AMH, Fasting Insulin, Cortisol, PTH
  - **Serology & Immunology:** Widal, Typhidot, Dengue NS1/IgM/IgG, Malaria, Chikungunya, HBsAg, HCV, HIV I & II, VDRL, RA/ASO, ANA, TORCH Profile
  - **Tumor Markers, Clinical Path, Microbiology & Histopathology:** PSA, CA-125, CEA/AFP, Urine Routine, Urine Microalbumin/ACR, Stool Routine, Semen Analysis (WHO 6th Ed), Urine & Blood Culture with CLSI Antibiogram (`S / I / R`), Sputum AFB, Histopathology Biopsy, FNAC, Pap Smear
  - **Health Packages:** Full Body Wellness, Fever Panel, Diabetes Care, Antenatal (ANC), Cardiac Risk Panel, Complete Anemia Evaluation + Custom Package Builder

- **Lab Floor & Quality Features:**
  - **Barcode Vial Labels & Accessioning:** Color-coded EDTA, Serum, Fluoride, Citrate, and Urine Code-39 barcode stickers
  - **Clinical Intelligence:** Automatic formula calculations, Panic/Critical Value alerts, Longitudinal Delta Check, and Patient SVG Trend Graphs
  - **Daily IQC & Westgard Rules:** NABL ISO-15189 Levey-Jennings (±1SD/±2SD/±3SD) control charts and printable QC logs
  - **Billing, Accounts & Operations:** Multi-branch support, Health Camp fast bulk billing mode, Home Collection dispatch tracker, Doctor Referral Commission Ledger, Pending Dues, Inventory alerts, Daily Cashbook & MIS Analytics, A4 Report Print Themes (Clinical Teal / Royal Navy NABL / Classic Monochrome) + Draft Watermark, and WhatsApp integration.
