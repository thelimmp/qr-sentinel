# QR-Sentinel 🛡️

[![Android CI](https://github.com/thelimmp/qr-sentinel/actions/workflows/ci.yml/badge.svg)](https://github.com/thelimmp/qr-sentinel/actions/workflows/ci.yml)
![Kotlin](https://img.shields.io/badge/Kotlin-Android%20API%2024%2B-7F52FF?style=flat-square&logo=kotlin&logoColor=white)
![CameraX](https://img.shields.io/badge/CameraX-ML%20Kit%20Offline-3DDC84?style=flat-square&logo=android&logoColor=white)
![LiteRT](https://img.shields.io/badge/LiteRT%20%2F%20TFLite-BiLSTM%20647KB-FF6F00?style=flat-square&logo=tensorflow&logoColor=white)
![License: MIT](https://img.shields.io/badge/License-MIT-green?style=flat-square)

**On-device Android QR phishing (*quishing*) detector** powered by a character-level **BiLSTM** model running offline via **LiteRT (TensorFlow Lite)** — zero cloud calls, zero user data sent over the internet.

> **📲 Download Android APK (`v1.0.0`, 49.6 MB):** [QR-Sentinel Releases](https://github.com/thelimmp/qr-sentinel/releases/tag/v1.0.0)

**Author:** Andersson C. ([@thelimmp](https://github.com/thelimmp))

---

## Screenshots

| Home & Python Parity Check | Live CameraX QR Scanner | Safe Link Verdict | Phishing Alert + Heuristics |
| :---: | :---: | :---: | :---: |
| <img src="docs/screenshots/01_home.jpg" width="210" alt="Home screen"/> | <img src="docs/screenshots/02_scanner.jpg" width="210" alt="Live QR scanner"/> | <img src="docs/screenshots/03_safe_url.jpg" width="210" alt="Safe URL verdict"/> | <img src="docs/screenshots/04_phishing_alert.jpg" width="210" alt="Phishing alert"/> |

---

## Architecture (100% On-Device)

```text
QR Code (CameraX / Gallery) or Pasted URL
                 │
                 ▼
     ML Kit Barcode Scanning (Offline)
                 │
                 ▼
    UrlRules.isAnalyzable() filter
        │                        │
        ▼                        ▼
  UrlPreprocessor          UrlRules.warnings()
  (norm, max_len=64)       (HTTP, @, IPv4, xn--,
        │                   shorteners, subdomains)
        ▼                        │
  BiLSTM .tflite (647 KB)        │
  via LiteRT Interpreter         │
        │                        │
        └──────────┬─────────────┘
                   ▼
     Risk Verdict + Warnings + Actions
     (Copy URL / Open in Browser)
```

- **Python ↔ Kotlin Parity Verification:** `PhishingClassifier.selfCheck()` and `UrlPreprocessorTest.coincideConPython()` verify at startup and in CI that Kotlin preprocessing and TFLite inference match the Python Colab notebook (`test_vectors.json`, `Δ ≤ 0.01`).
- **Explainable Rules Kept Separate:** Heuristic checks (`UrlRules.kt`) never contaminate the neural network probability — they are displayed transparently as additional advisories.

---

## Model Performance (`bilstm_phishing.tflite` · 647 KB)

Evaluated in `training/QR_Sentinel_BiLSTM_v2.ipynb` (`input_mode = "norm"`, `max_len = 64`, `vocab_size = 62`, threshold `0.50`):

| Evaluation Subset | `n` | Malicious | ROC-AUC | Avg. Precision | Accuracy | Precision | Recall | F1-Score |
| :--- | :---: | :---: | :---: | :---: | :---: | :---: | :---: | :---: |
| **All URLs** | 15,112 | 9,508 | **0.9993** | **0.9997** | **99.65%** | 99.80% | 99.64% | **0.9972** |
| **Domains Only** | 7,701 | 2,097 | **0.9970** | **0.9936** | **99.31%** | 99.09% | 98.38% | **0.9873** |

---

## Build & Run

### 1. Android Studio
1. Open the **`android/`** folder in Android Studio.
2. Wait for Gradle Sync (all 4 model assets are already bundled inside `android/app/src/main/assets/`).
3. Connect an Android device (API 24+, recommended for CameraX) or start an emulator and press **Run**.
4. Confirm the bottom status card displays: **`Verificación Python: 6/6 OK ✓`**.

### 2. Command Line (Unit Tests & Debug Build)

```bash
cd android
./gradlew testDebugUnitTest assembleDebug
```

On Windows PowerShell:

```powershell
cd android
.\gradlew.bat testDebugUnitTest assembleDebug
```

---

## Repository Structure

```text
qr-sentinel/
├── .github/workflows/ci.yml              # GitHub Actions CI (JUnit + assembleDebug)
├── android/
│   ├── app/src/main/
│   │   ├── assets/                       # bilstm_phishing.tflite, char_index.json, metadata, test_vectors.json
│   │   └── java/com/qrsentinel/app/
│   │       ├── MainActivity.kt           # Main UI, verdict card, parity self-check
│   │       ├── ScanActivity.kt           # CameraX live scanner + torch toggle
│   │       ├── ml/                       # PhishingClassifier, UrlPreprocessor, UrlRules
│   │       └── qr/                       # QrReader (ML Kit offline)
│   └── app/src/test/java/com/qrsentinel/app/ml/
│       ├── UrlPreprocessorTest.kt        # Normalization, encoding & Python parity tests
│       └── UrlRulesTest.kt               # Analyzability & heuristic warning tests
├── docs/screenshots/                     # App screenshots
├── training/
│   └── QR_Sentinel_BiLSTM_v2.ipynb       # BiLSTM training & TFLite export notebook
├── LICENSE
└── README.md
```

---

## Scope & Limitations

QR-Sentinel analyzes **only the text of the URL** (plus lightweight lexical warnings) without opening the destination page. It does not guarantee detection of compromised legitimate domains or payload-only attacks hosted on clean URLs.

---

## Resumen en Español

Aplicación Android en **Kotlin** que detecta códigos QR potencialmente maliciosos (*quishing*) **100% en el dispositivo**, sin internet ni envío de datos. Integra **CameraX**, **ML Kit** y un modelo **BiLSTM a nivel de carácter (`647 KB`, LiteRT/TFLite)** con **ROC-AUC = 0.9993**, **F1 = 0.9972**, verificación automática de paridad **Python ↔ Kotlin (`6/6 OK`)**, alertas heurísticas separadas, pruebas JUnit y CI. Descarga el APK listo para instalar desde [**Releases `v1.0.0`**](https://github.com/thelimmp/qr-sentinel/releases/tag/v1.0.0).

---

## License

Released under the [MIT License](LICENSE) by **Andersson C.** (`@thelimmp`).
