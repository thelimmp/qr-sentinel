package com.qrsentinel.app.ml

import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class UrlRulesTest {

    @Test
    fun isAnalyzable_aceptaUrlsValidas() {
        assertTrue(UrlRules.isAnalyzable("https://qrcode-monkey.com"))
        assertTrue(UrlRules.isAnalyzable("http://example.com/login?id=1"))
        assertTrue(UrlRules.isAnalyzable("example.com/menu/mesa-12"))
        assertTrue(UrlRules.isAnalyzable("  https://www.wikipedia.org  "))
    }

    @Test
    fun isAnalyzable_rechazaContenidoNoUrl() {
        assertFalse(UrlRules.isAnalyzable(""))
        assertFalse(UrlRules.isAnalyzable("   "))
        assertFalse(UrlRules.isAnalyzable("hola mundo"))
        assertFalse(UrlRules.isAnalyzable("WIFI:S:MiRed;T:WPA;P:1234;;"))
        assertFalse(UrlRules.isAnalyzable("mailto:user@example.com"))
        assertFalse(UrlRules.isAnalyzable("tel:+51999999999"))
    }

    @Test
    fun warnings_urlHttpsLimpiaSinAlertas() {
        assertTrue(UrlRules.warnings("https://qrcode-monkey.com").isEmpty())
    }

    @Test
    fun warnings_detectaHttpNoCifrado() {
        val alerts = UrlRules.warnings("http://example.com/login")
        assertTrue(alerts.any { it.contains("HTTPS") })
    }

    @Test
    fun warnings_detectaArrobaEnAutoridad() {
        val alerts = UrlRules.warnings("https://google.com@evil.xyz/login")
        assertTrue(alerts.any { it.contains("@") })
    }

    @Test
    fun warnings_detectaIpDirectaYHttp() {
        val alerts = UrlRules.warnings("http://185.244.219.199:8080/x")
        assertTrue(alerts.any { it.contains("HTTPS") })
        assertTrue(alerts.any { it.contains("IP") })
    }

    @Test
    fun warnings_detectaPunycode() {
        val alerts = UrlRules.warnings("https://xn--pypal-4ve.com")
        assertTrue(alerts.any { it.contains("internacionales") })
    }

    @Test
    fun warnings_detectaAcortadores() {
        assertTrue(UrlRules.warnings("https://bit.ly/3xAbc").any { it.contains("acortado") })
        assertTrue(UrlRules.warnings("https://www.tinyurl.com/abc").any { it.contains("acortado") })
    }

    @Test
    fun warnings_detectaExcesoDeSubdominios() {
        val alerts = UrlRules.warnings("https://a.b.c.d.evil.com/verify")
        assertTrue(alerts.any { it.contains("subdominios") })
    }
}
