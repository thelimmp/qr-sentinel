package com.qrsentinel.app

import android.content.ClipData
import android.content.ClipboardManager
import android.content.Context
import android.content.Intent
import android.content.res.ColorStateList
import android.net.Uri
import android.os.Bundle
import android.os.Handler
import android.os.Looper
import android.view.View
import android.view.inputmethod.InputMethodManager
import android.widget.Toast
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.appcompat.app.AppCompatActivity
import androidx.core.content.ContextCompat
import com.qrsentinel.app.databinding.ActivityMainBinding
import com.qrsentinel.app.ml.PhishingClassifier
import com.qrsentinel.app.ml.UrlRules
import com.qrsentinel.app.qr.QrReader
import java.util.Locale
import java.util.concurrent.Executors

class MainActivity : AppCompatActivity() {

    private lateinit var binding: ActivityMainBinding
    private val background = Executors.newSingleThreadExecutor()
    private val ui = Handler(Looper.getMainLooper())
    private val qrReader = QrReader()
    private var classifier: PhishingClassifier? = null
    private var lastUrl: String? = null

    private val scanLauncher =
        registerForActivityResult(ActivityResultContracts.StartActivityForResult()) { res ->
            if (res.resultCode == RESULT_OK) {
                res.data?.getStringExtra(ScanActivity.EXTRA_QR_TEXT)?.let(::handleQrContent)
            }
        }

    private val pickLauncher =
        registerForActivityResult(ActivityResultContracts.PickVisualMedia()) { uri ->
            if (uri != null) readQrFromImage(uri)
        }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        binding = ActivityMainBinding.inflate(layoutInflater)
        setContentView(binding.root)

        binding.btnCamera.setOnClickListener {
            scanLauncher.launch(Intent(this, ScanActivity::class.java))
        }
        binding.btnGallery.setOnClickListener {
            pickLauncher.launch(PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly))
        }
        binding.btnAnalyze.setOnClickListener {
            hideKeyboard()
            val text = binding.etUrl.text?.toString().orEmpty().trim()
            if (text.isEmpty()) {
                Toast.makeText(this, "Escribe o pega una URL", Toast.LENGTH_SHORT).show()
            } else {
                handleQrContent(text)
            }
        }
        binding.btnCopy.setOnClickListener {
            lastUrl?.let {
                val cm = getSystemService(Context.CLIPBOARD_SERVICE) as ClipboardManager
                cm.setPrimaryClip(ClipData.newPlainText("URL", it))
                Toast.makeText(this, "URL copiada al portapapeles", Toast.LENGTH_SHORT).show()
            }
        }
        binding.btnOpenBrowser.setOnClickListener {
            lastUrl?.let { url ->
                val formattedUrl = if (!url.startsWith("http://") && !url.startsWith("https://")) {
                    "http://$url"
                } else url
                try {
                    val intent = Intent(Intent.ACTION_VIEW, Uri.parse(formattedUrl))
                    startActivity(intent)
                } catch (e: Exception) {
                    Toast.makeText(this, "No se pudo abrir la URL: ${e.message}", Toast.LENGTH_SHORT).show()
                }
            }
        }

        loadModel()
    }

    private fun loadModel() {
        background.execute {
            try {
                val c = PhishingClassifier.load(this)
                val check = c.selfCheck(this)
                val pre = c.preprocessor
                val status = buildString {
                    append("IA Lista · entrada: ${pre.inputMode} · max_len ${pre.maxLen}")
                    when {
                        check == null -> append("\nSin test_vectors.json.")
                        check.passed -> append("\nVerificación Python: ${check.ok}/${check.total} OK ✓")
                        else -> append("\n⚠ Verificación Python: ${check.ok}/${check.total} OK.")
                    }
                }
                ui.post {
                    classifier = c
                    binding.tvModelStatus.text = status
                }
            } catch (e: Exception) {
                ui.post {
                    binding.tvModelStatus.text =
                        "⚠ No se pudo cargar el modelo (${e.javaClass.simpleName}: ${e.message})."
                }
            }
        }
    }

    private fun readQrFromImage(uri: Uri) {
        qrReader.readFromImage(
            this, uri,
            onResult = { text ->
                if (text == null) {
                    Toast.makeText(this, "No se encontró ningún código QR en la imagen", Toast.LENGTH_LONG).show()
                } else {
                    handleQrContent(text)
                }
            },
            onError = {
                Toast.makeText(this, "No se pudo leer la imagen: ${it.message}", Toast.LENGTH_LONG).show()
            },
        )
    }

    /** Recibe el texto de un QR (o una URL pegada) y decide si se puede analizar. */
    private fun handleQrContent(content: String) {
        val text = content.trim()
        binding.etUrl.setText(text)
        if (!UrlRules.isAnalyzable(text)) {
            showNotUrl(text)
            return
        }
        val c = classifier
        if (c == null) {
            Toast.makeText(this, "El modelo aún está cargando...", Toast.LENGTH_SHORT).show()
            return
        }
        background.execute {
            val result = c.predict(text)
            val warnings = UrlRules.warnings(text)
            ui.post { showResult(result, warnings) }
        }
    }

    private fun showNotUrl(text: String) {
        lastUrl = text
        val warnColor = ContextCompat.getColor(this, R.color.warn)
        val warnText = ContextCompat.getColor(this, R.color.warn_on_container)

        binding.cardResult.alpha = 0f
        binding.cardResult.visibility = View.VISIBLE
        binding.cardResult.animate().alpha(1f).setDuration(250).start()

        binding.cardResult.strokeColor = warnColor
        binding.ivVerdictIcon.setImageResource(R.drawable.ic_shield_alert)
        binding.ivVerdictIcon.imageTintList = ColorStateList.valueOf(warnColor)

        binding.tvVerdict.text = "Texto No Web"
        binding.tvVerdict.setTextColor(warnColor)
        binding.chipRiskLevel.text = "Sin URL"
        binding.chipRiskLevel.setChipBackgroundColorResource(R.color.warn_container)
        binding.chipRiskLevel.setTextColor(warnText)

        binding.tvUrl.text = text
        binding.tvProb.visibility = View.GONE
        binding.progressProb.visibility = View.GONE
        binding.tvWarnings.visibility = View.GONE
    }

    private fun showResult(r: PhishingClassifier.Result, warnings: List<String>) {
        lastUrl = r.url
        val percent = r.probability * 100f

        val (mainColorRes, bgRes, textRes, titleText, chipText, iconRes) = when {
            r.isPhishing -> Tuple6(
                R.color.danger,
                R.color.danger_container,
                R.color.danger_on_container,
                "⚠ POSIBLE PHISHING",
                "Alto Riesgo",
                R.drawable.ic_shield_alert
            )
            warnings.isNotEmpty() -> Tuple6(
                R.color.warn,
                R.color.warn_container,
                R.color.warn_on_container,
                "ADVERTENCIA DE SEGURIDAD",
                "Sospechoso",
                R.drawable.ic_shield_alert
            )
            else -> Tuple6(
                R.color.safe,
                R.color.safe_container,
                R.color.safe_on_container,
                "ENLACE SEGURO",
                "Seguro",
                R.drawable.ic_shield_check
            )
        }

        val mainColor = ContextCompat.getColor(this, mainColorRes)
        val chipTextColor = ContextCompat.getColor(this, textRes)

        binding.cardResult.alpha = 0f
        binding.cardResult.visibility = View.VISIBLE
        binding.cardResult.animate().alpha(1f).setDuration(250).start()

        binding.cardResult.strokeColor = mainColor
        binding.ivVerdictIcon.setImageResource(iconRes)
        binding.ivVerdictIcon.imageTintList = ColorStateList.valueOf(mainColor)

        binding.tvVerdict.text = titleText
        binding.tvVerdict.setTextColor(mainColor)

        binding.chipRiskLevel.text = chipText
        binding.chipRiskLevel.setChipBackgroundColorResource(bgRes)
        binding.chipRiskLevel.setTextColor(chipTextColor)

        binding.tvUrl.text = r.url

        binding.tvProb.visibility = View.VISIBLE
        binding.tvProb.text = String.format(Locale.US, "Probabilidad de phishing: %.1f %%", percent)
        binding.tvProb.setTextColor(mainColor)
        
        binding.progressProb.visibility = View.VISIBLE
        binding.progressProb.setIndicatorColor(mainColor)
        binding.progressProb.setProgressCompat(percent.toInt().coerceIn(0, 100), true)

        if (warnings.isEmpty()) {
            binding.tvWarnings.visibility = View.GONE
        } else {
            binding.tvWarnings.visibility = View.VISIBLE
            binding.tvWarnings.text = "Avisos adicionales de seguridad:\n" +
                warnings.joinToString("\n") { "• $it" }
        }
    }

    private data class Tuple6<A, B, C, D, E, F>(
        val a: A, val b: B, val c: C, val d: D, val e: E, val f: F
    )

    private fun hideKeyboard() {
        val imm = getSystemService(Context.INPUT_METHOD_SERVICE) as InputMethodManager
        imm.hideSoftInputFromWindow(binding.root.windowToken, 0)
    }

    override fun onDestroy() {
        super.onDestroy()
        background.shutdown()
        classifier?.close()
        qrReader.close()
    }
}
