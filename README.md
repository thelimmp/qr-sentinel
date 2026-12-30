# QR-Sentinel 🛡️

[![Android CI](https://github.com/thelimmp/qr-sentinel/actions/workflows/ci.yml/badge.svg)](https://github.com/thelimmp/qr-sentinel/actions/workflows/ci.yml)
![Kotlin](https://img.shields.io/badge/Kotlin-Android%20API%2024%2B-7F52FF?style=flat-square&logo=kotlin&logoColor=white)
![CameraX](https://img.shields.io/badge/CameraX-ML%20Kit%20Offline-3DDC84?style=flat-square&logo=android&logoColor=white)
![LiteRT](https://img.shields.io/badge/LiteRT%20%2F%20TFLite-BiLSTM%20647KB-FF6F00?style=flat-square&logo=tensorflow&logoColor=white)
![Licencia: MIT](https://img.shields.io/badge/Licencia-MIT-10B981?style=flat-square)

Aplicación Android en **Kotlin** para la detección de **phishing en códigos QR (*quishing*) 100 % en el dispositivo**, impulsada por una red neuronal **BiLSTM a nivel de carácter (`647 KB`, LiteRT / TensorFlow Lite)** — sin internet, sin APIs externas y sin enviar datos del usuario.

> **📲 Descarga Android APK (`v1.0.0`, 48.5 MB):** [QR-Sentinel-v1.0.0.apk en Releases](https://github.com/thelimmp/qr-sentinel/releases/tag/v1.0.0)

## Capturas de pantalla

| Inicio y paridad Python | Escáner CameraX en vivo | Enlace seguro | Alerta de phishing + reglas |
| :---: | :---: | :---: | :---: |
| <img src="docs/screenshots/01_home.jpg" width="205" alt="Pantalla de inicio"/> | <img src="docs/screenshots/02_scanner.jpg" width="205" alt="Escáner QR en vivo"/> | <img src="docs/screenshots/03_safe_url.jpg" width="205" alt="Enlace seguro"/> | <img src="docs/screenshots/04_phishing_alert.jpg" width="205" alt="Alerta de phishing"/> |

## Características principales

- **Inferencia 100 % offline:** lee códigos QR desde la cámara en vivo (**CameraX + ML Kit offline**) o desde galería, o analiza URLs pegadas manualmente.
- **Modelo BiLSTM compacto (`647 KB`):** entrenado a nivel de carácter (`max_len = 64`, `vocab_size = 62`) y ejecutado localmente con **LiteRT**.
- **Verificación de paridad Python ↔ Kotlin:** `PhishingClassifier.selfCheck()` y `UrlPreprocessorTest` comprueban al arrancar y en CI que la tokenización y probabilidad en Android coinciden con Colab (`6/6 OK`, `Δ ≤ 0.01`).
- **Alertas heurísticas explicables y separadas:** `UrlRules.kt` reporta HTTP no cifrado, uso de `@`, direcciones IPv4, *punycode* (`xn--`), acortadores y exceso de subdominios sin contaminar la probabilidad de la red neuronal.

## Arquitectura *on-device*

```text
Código QR (CameraX / Galería) o URL pegada
                 │
                 ▼
     ML Kit Barcode Scanning (Offline)
                 │
                 ▼
     Filtro UrlRules.isAnalyzable()
        │                        │
        ▼                        ▼
  UrlPreprocessor          UrlRules.warnings()
  (norm, max_len=64)       (HTTP, @, IPv4, xn--,
        │                   acortadores, subdominios)
        ▼                        │
  BiLSTM .tflite (647 KB)        │
  mediante LiteRT                │
        │                        │
        └──────────┬─────────────┘
                   ▼
     Veredicto + Avisos + Acciones
     (Copiar URL / Abrir en navegador)
```

## Resultados y métricas (`bilstm_phishing.tflite` · 647 KB)

Evaluación registrada en `training/QR_Sentinel_BiLSTM_v2.ipynb` (`input_mode = "norm"`, umbral `0.50`):

| Subconjunto de evaluación | `n` | Maliciosas | ROC-AUC | Avg. Precision | Accuracy | Precisión | Recall | F1-Score |
| :--- | :---: | :---: | :---: | :---: | :---: | :---: | :---: | :---: |
| **Todas las URLs** | 15,112 | 9,508 | **0.9993** | **0.9997** | **99.65 %** | 99.80 % | 99.64 % | **0.9972** |
| **Solo dominios** | 7,701 | 2,097 | **0.9970** | **0.9936** | **99.31 %** | 99.09 % | 98.38 % | **0.9873** |

## Inicio rápido

### En Android Studio
1. Abre la carpeta **`android/`** en Android Studio.
2. Espera el *Gradle Sync* (los 4 assets del modelo ya están incluidos en `android/app/src/main/assets/`).
3. Conecta un dispositivo Android (API 24+, recomendado para CameraX) y pulsa **Run**.
4. Verifica en la parte inferior el estado: **`Verificación Python: 6/6 OK ✓`**.

### Desde consola

```bash
cd android
./gradlew testDebugUnitTest assembleDebug
```

## Pruebas y CI

En Windows PowerShell: `.\gradlew.bat testDebugUnitTest assembleDebug`.  
Ejecuta **13 pruebas JUnit 4** (`UrlPreprocessorTest` con paridad Python + `UrlRulesTest`). GitHub Actions (`.github/workflows/ci.yml`) corre los tests y compila el APK debug con **JDK 25**.

## Estructura del proyecto

```text
qr-sentinel/
├── .github/workflows/ci.yml         # Android CI (JUnit + assembleDebug)
├── android/
│   ├── app/src/main/assets/         # bilstm_phishing.tflite, char_index, metadata, test_vectors
│   ├── app/src/main/java/.../       # MainActivity, ScanActivity, ml/ y qr/
│   └── app/src/test/java/.../       # 13 pruebas JUnit (preprocesamiento y reglas)
├── docs/screenshots/                # 4 capturas de la app
├── training/                        # Notebook BiLSTM v2 y exportación TFLite
├── LICENSE
└── README.md
```

> **Alcance:** QR-Sentinel analiza únicamente el texto de la URL y señales léxicas locales sin abrir el enlace. No garantiza detectar dominios legítimos comprometidos.

## Autor y Licencia

Desarrollado por **Andersson C.** ([@thelimmp](https://github.com/thelimmp)).  
Distribuido bajo la licencia [MIT](LICENSE).
