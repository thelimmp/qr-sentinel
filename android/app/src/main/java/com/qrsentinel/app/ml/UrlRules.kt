package com.qrsentinel.app.ml

import java.util.Locale

/**
 * Avisos sencillos basados en reglas. NO son parte del modelo de Deep Learning:
 * se muestran aparte como información adicional.
 */
object UrlRules {

    private val SHORTENERS = setOf(
        "bit.ly", "tinyurl.com", "t.co", "goo.gl", "is.gd", "cutt.ly", "rb.gy",
        "ow.ly", "buff.ly", "shorturl.at", "tiny.cc", "rebrand.ly",
    )
    private val IPV4 = Regex("^\\d{1,3}(\\.\\d{1,3}){3}$")
    private val HAS_SCHEME = Regex("^[a-zA-Z][a-zA-Z0-9+.\\-]*://")
    private val HTTP_SCHEME = Regex("^https?://", RegexOption.IGNORE_CASE)
    private val DOMAIN_LIKE = Regex("^[\\w\\-.]+\\.[a-zA-Z]{2,}(:\\d+)?([/?#].*)?$")

    /** ¿El contenido del QR es una URL que podemos analizar? */
    fun isAnalyzable(content: String): Boolean {
        val s = content.trim()
        if (s.isEmpty() || s.any { it.isWhitespace() }) return false
        if (HAS_SCHEME.containsMatchIn(s)) return HTTP_SCHEME.containsMatchIn(s)
        return DOMAIN_LIKE.matches(s)
    }

    fun warnings(url: String): List<String> {
        val s = url.trim()
        val out = mutableListOf<String>()
        val hasScheme = HAS_SCHEME.containsMatchIn(s)
        if (hasScheme && s.lowercase(Locale.ROOT).startsWith("http://")) {
            out += "No usa HTTPS (la conexión no está cifrada)."
        }
        val afterScheme = s.replace(HAS_SCHEME, "")
        val authority = afterScheme.split('/', '?', '#', limit = 2)[0]
        if (authority.contains('@')) {
            out += "La dirección contiene \"@\": lo que va antes no es el sitio real."
        }
        val hostPort = authority.substringAfterLast('@').lowercase(Locale.ROOT)
        val host = hostPort.substringBefore(':')
        if (IPV4.matches(host)) {
            out += "Usa una dirección IP en lugar de un nombre de dominio."
        }
        if (host.startsWith("xn--") || host.contains(".xn--")) {
            out += "El dominio usa caracteres internacionales (puede imitar a otro sitio)."
        }
        if (SHORTENERS.contains(host.removePrefix("www."))) {
            out += "Es un enlace acortado: no se ve el destino real."
        }
        if (host.split('.').size >= 5) {
            out += "Tiene muchos subdominios."
        }
        return out
    }
}
