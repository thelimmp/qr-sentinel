package com.qrsentinel.app.qr

import android.content.Context
import android.net.Uri
import androidx.annotation.OptIn
import androidx.camera.core.ExperimentalGetImage
import androidx.camera.core.ImageAnalysis
import androidx.camera.core.ImageProxy
import com.google.mlkit.vision.barcode.BarcodeScannerOptions
import com.google.mlkit.vision.barcode.BarcodeScanning
import com.google.mlkit.vision.barcode.common.Barcode
import com.google.mlkit.vision.common.InputImage

/** Lee códigos QR con ML Kit, desde una foto o desde la cámara en vivo. */
class QrReader {

    private val scanner = BarcodeScanning.getClient(
        BarcodeScannerOptions.Builder()
            .setBarcodeFormats(Barcode.FORMAT_QR_CODE)
            .build()
    )

    /** Lee el primer QR de una imagen. `onResult(null)` significa que no se encontró ninguno. */
    fun readFromImage(
        context: Context,
        uri: Uri,
        onResult: (String?) -> Unit,
        onError: (Exception) -> Unit,
    ) {
        val image = try {
            InputImage.fromFilePath(context, uri)
        } catch (e: Exception) {
            onError(e)
            return
        }
        scanner.process(image)
            .addOnSuccessListener { codes ->
                onResult(codes.firstNotNullOfOrNull { it.rawValue })
            }
            .addOnFailureListener { onError(it) }
    }

    /** Analizador para CameraX: llama a `onFound` cada vez que ve un QR. */
    fun analyzer(onFound: (String) -> Unit): ImageAnalysis.Analyzer =
        ImageAnalysis.Analyzer { imageProxy -> analyze(imageProxy, onFound) }

    @OptIn(ExperimentalGetImage::class)
    private fun analyze(imageProxy: ImageProxy, onFound: (String) -> Unit) {
        val media = imageProxy.image
        if (media == null) {
            imageProxy.close()
            return
        }
        val image = InputImage.fromMediaImage(media, imageProxy.imageInfo.rotationDegrees)
        scanner.process(image)
            .addOnSuccessListener { codes ->
                codes.firstNotNullOfOrNull { it.rawValue }?.let(onFound)
            }
            .addOnCompleteListener { imageProxy.close() }
    }

    fun close() = scanner.close()
}
