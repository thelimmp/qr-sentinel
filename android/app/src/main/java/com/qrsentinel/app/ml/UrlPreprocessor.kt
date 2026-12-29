package com.qrsentinel.app.ml

import org.json.JSONObject
import java.util.Locale

/**
 * Prepara una URL exactamente igual que el notebook de Colab (v2):
 *  1. normaliza el texto según `input_mode` (raw | norm | host)
 *  2. convierte cada carácter a su índice (char_index.json)
 *  3. recorta/rellena a `max_len` (padding y truncado al final, "post")
 *
 * No depende de Android (solo org.json), para poder probarla con tests unitarios.
 */
class UrlPreprocessor(
    val inputMode: String,
    private val charIndex: Map<Int, Int>,
    val oovIndex: Int,
    val padIndex: Int,
    val maxLen: Int,
) {

    fun prepare(url: String): String = when (inputMode) {
        "raw" -> url.trim()
        "norm" -> normalize(url)
        "host" -> hostOnly(url)
        else -> throw IllegalArgumentException("input_mode desconocido: $inputMode")
    }

    fun encode(url: String): IntArray {
        val out = IntArray(maxLen) { padIndex }
        val text = prepare(url)
        var pos = 0
        var i = 0
        while (pos < text.length && i < maxLen) {
            val cp = text.codePointAt(pos)
            out[i++] = charIndex[cp] ?: oovIndex
            pos += Character.charCount(cp)
        }
        return out
    }

    companion object {
        private val SCHEME = Regex("^[a-z][a-z0-9+.\\-]*://")
        private val WWW = Regex("^www\\d*\\.")

        fun normalize(url: String): String {
            var s = url.trim().lowercase(Locale.ROOT)
            s = SCHEME.replace(s, "")
            s = WWW.replace(s, "")
            return s.trimEnd('/')
        }

        fun hostOnly(url: String): String =
            normalize(url).split('/', '?', '#', limit = 2)[0]

        fun fromJson(metadataJson: String, charIndexJson: String): UrlPreprocessor {
            val pre = JSONObject(metadataJson).getJSONObject("preprocessing")
            val chars = JSONObject(charIndexJson)
            val map = HashMap<Int, Int>()
            val keys = chars.keys()
            while (keys.hasNext()) {
                val key = keys.next()
                // "<OOV>" no es un carácter: su índice viene en los metadatos
                if (key.codePointCount(0, key.length) == 1) {
                    map[key.codePointAt(0)] = chars.getInt(key)
                }
            }
            return UrlPreprocessor(
                inputMode = pre.optString("input_mode", "raw"),
                charIndex = map,
                oovIndex = pre.optInt("oov_index", 1),
                padIndex = pre.optInt("pad_index", 0),
                maxLen = pre.getInt("max_len"),
            )
        }
    }
}
