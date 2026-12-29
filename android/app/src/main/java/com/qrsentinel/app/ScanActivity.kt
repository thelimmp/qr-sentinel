package com.qrsentinel.app

import android.Manifest
import android.content.Intent
import android.content.pm.PackageManager
import android.os.Bundle
import android.widget.Toast
import androidx.activity.result.contract.ActivityResultContracts
import androidx.appcompat.app.AppCompatActivity
import androidx.camera.core.CameraSelector
import androidx.camera.core.ImageAnalysis
import androidx.camera.core.Preview
import androidx.camera.lifecycle.ProcessCameraProvider
import androidx.core.content.ContextCompat
import com.qrsentinel.app.databinding.ActivityScanBinding
import com.qrsentinel.app.qr.QrReader
import java.util.concurrent.ExecutorService
import java.util.concurrent.Executors
import java.util.concurrent.atomic.AtomicBoolean

/** Pantalla de cámara en vivo (tipo Lens): al detectar un QR devuelve su texto y se cierra. */
class ScanActivity : AppCompatActivity() {

    private lateinit var binding: ActivityScanBinding
    private lateinit var cameraExecutor: ExecutorService
    private val reader = QrReader()
    private val delivered = AtomicBoolean(false)

    private val permissionLauncher =
        registerForActivityResult(ActivityResultContracts.RequestPermission()) { granted ->
            if (granted) {
                startCamera()
            } else {
                Toast.makeText(this, "Se necesita permiso de cámara para escanear", Toast.LENGTH_LONG).show()
                finish()
            }
        }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        binding = ActivityScanBinding.inflate(layoutInflater)
        setContentView(binding.root)
        cameraExecutor = Executors.newSingleThreadExecutor()
        binding.btnClose.setOnClickListener { finish() }

        val hasPermission = ContextCompat.checkSelfPermission(
            this, Manifest.permission.CAMERA
        ) == PackageManager.PERMISSION_GRANTED
        if (hasPermission) startCamera() else permissionLauncher.launch(Manifest.permission.CAMERA)
    }

    private var isFlashOn = false
    private var camera: androidx.camera.core.Camera? = null

    private fun startCamera() {
        val providerFuture = ProcessCameraProvider.getInstance(this)
        providerFuture.addListener({
            try {
                val provider = providerFuture.get()
                val preview = Preview.Builder().build().also {
                    it.setSurfaceProvider(binding.previewView.surfaceProvider)
                }
                val analysis = ImageAnalysis.Builder()
                    .setBackpressureStrategy(ImageAnalysis.STRATEGY_KEEP_ONLY_LATEST)
                    .build()
                    .also { it.setAnalyzer(cameraExecutor, reader.analyzer(::onQrFound)) }

                provider.unbindAll()
                val boundCamera = provider.bindToLifecycle(this, CameraSelector.DEFAULT_BACK_CAMERA, preview, analysis)
                camera = boundCamera

                if (boundCamera.cameraInfo.hasFlashUnit()) {
                    binding.btnFlash.isEnabled = true
                    binding.btnFlash.setOnClickListener {
                        isFlashOn = !isFlashOn
                        boundCamera.cameraControl.enableTorch(isFlashOn)
                        binding.btnFlash.setIconResource(
                            if (isFlashOn) R.drawable.ic_flash_on else R.drawable.ic_flash_off
                        )
                    }
                } else {
                    binding.btnFlash.isEnabled = false
                }
            } catch (e: Exception) {
                Toast.makeText(this, "No se pudo iniciar la cámara: ${e.message}", Toast.LENGTH_LONG).show()
                finish()
            }
        }, ContextCompat.getMainExecutor(this))
    }

    private fun onQrFound(text: String) {
        if (!delivered.compareAndSet(false, true)) return
        runOnUiThread {
            setResult(RESULT_OK, Intent().putExtra(EXTRA_QR_TEXT, text))
            finish()
        }
    }

    override fun onDestroy() {
        super.onDestroy()
        cameraExecutor.shutdown()
        reader.close()
    }

    companion object {
        const val EXTRA_QR_TEXT = "qr_text"
    }
}
