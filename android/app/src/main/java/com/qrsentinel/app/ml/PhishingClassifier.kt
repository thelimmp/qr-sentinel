package com.qrsentinel.app.ml

import android.content.Context
import org.json.JSONArray
import org.json.JSONObject
import org.tensorflow.lite.Interpreter
import java.io.FileNotFoundException
import java.nio.ByteBuffer
import java.nio.ByteOrder
import kotlin.math.abs

/** Carga el modelo BiLSTM (.tflite) desde assets y clasifica URLs. */
class PhishingClassifier private constructor(
    private val interpreter: Interpreter,
    val preprocessor: UrlPreprocessor,
    val threshold: Float,
) : AutoCloseable {

    data class Result(
        val url: String,
        val prepared: String,
        val probability: Float,
        val isPhishing: Boolean,
    )

    /** Resultado de comparar la preparación de URLs en Kotlin con los vectores generados en Python. */
    data class SelfCheck(val total: Int, val ok: Int, val firstProblem: String?) {
        val passed get() = total > 0 && ok == total
    }

    @Synchronized
    fun predict(url: String): Result {
        val ids = preprocessor.encode(url)
        val p = run(ids)
        return Result(url, preprocessor.prepare(url), p, p >= threshold)
    }

    @Synchronized
    private fun run(ids: IntArray): Float {
        val input = arrayOf(ids)            // [1, max_len] int32
        val output = arrayOf(FloatArray(1)) // [1, 1] float32
        interpreter.run(input, output)
        return output[0][0]
    }

    /** Devuelve null si el archivo test_vectors.json no está en assets. */
    @Synchronized
    fun selfCheck(context: Context): SelfCheck? {
        val text = try {
            context.assets.open("test_vectors.json").bufferedReader().use { it.readText() }
        } catch (e: FileNotFoundException) {
            return null
        }
        val arr = JSONArray(text)
        var ok = 0
        var problem: String? = null
        for (i in 0 until arr.length()) {
            val v: JSONObject = arr.getJSONObject(i)
            val url = v.getString("url")
            val expectedIds = v.getJSONArray("ids")
            val got = preprocessor.encode(url)
            var same = got.size == expectedIds.length()
            if (same) {
                for (j in got.indices) {
                    if (got[j] != expectedIds.getInt(j)) { same = false; break }
                }
            }
            if (!same) {
                if (problem == null) {
                    problem = "Índices distintos para: $url (preparada: \"${preprocessor.prepare(url)}\", " +
                        "esperada: \"${v.optString("prepared")}\")"
                }
                continue
            }
            val expectedP = v.getDouble("prob_phishing").toFloat()
            val gotP = run(got)
            if (abs(gotP - expectedP) > 0.01f) {
                if (problem == null) problem = "Probabilidad distinta para: $url (app $gotP, Python $expectedP)"
                continue
            }
            ok++
        }
        return SelfCheck(arr.length(), ok, problem)
    }

    override fun close() = interpreter.close()

    companion object {
        val REQUIRED_ASSETS = listOf(
            "bilstm_phishing.tflite", "char_index.json", "model_metadata.json",
        )

        fun load(context: Context): PhishingClassifier {
            val am = context.assets
            val metadata = am.open("model_metadata.json").bufferedReader().use { it.readText() }
            val charIndex = am.open("char_index.json").bufferedReader().use { it.readText() }
            val modelBytes = am.open("bilstm_phishing.tflite").use { it.readBytes() }

            val buffer = ByteBuffer.allocateDirect(modelBytes.size).order(ByteOrder.nativeOrder())
            buffer.put(modelBytes)
            buffer.rewind()

            val threshold = JSONObject(metadata)
                .optJSONObject("output")?.optDouble("threshold", 0.5)?.toFloat() ?: 0.5f

            return PhishingClassifier(
                Interpreter(buffer),
                UrlPreprocessor.fromJson(metadata, charIndex),
                threshold,
            )
        }
    }
}
