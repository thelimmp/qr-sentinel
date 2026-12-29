package com.qrsentinel.app.ml

import org.json.JSONArray
import org.junit.Assert.assertArrayEquals
import org.junit.Assert.assertEquals
import org.junit.Assume.assumeTrue
import org.junit.Test
import java.io.File

class UrlPreprocessorTest {

    @Test
    fun normalize_quitaEsquemaWwwYBarraFinal() {
        assertEquals("google.com", UrlPreprocessor.normalize("https://www.google.com/"))
        assertEquals("ejemplo.com/menu/mesa-12?lang=es", UrlPreprocessor.normalize("HTTPS://WWW.Ejemplo.com/Menu/Mesa-12?lang=es"))
        assertEquals("185.244.219.199:8080/x/bin.sh", UrlPreprocessor.normalize("http://185.244.219.199:8080/x/bin.sh"))
        assertEquals("es.wikipedia.org/wiki/phishing?x=1", UrlPreprocessor.normalize("https://es.wikipedia.org/wiki/Phishing?x=1"))
    }

    @Test
    fun hostOnly_cortaEnLaRuta() {
        assertEquals("google.com", UrlPreprocessor.hostOnly("https://www.google.com/a/b?x=1"))
        assertEquals("185.244.219.199:8080", UrlPreprocessor.hostOnly("http://185.244.219.199:8080/x/bin.sh"))
    }

    @Test
    fun encode_rellenaYTrunca() {
        val map = mapOf('a'.code to 2, 'b'.code to 3)
        val p = UrlPreprocessor("raw", map, oovIndex = 1, padIndex = 0, maxLen = 5)
        assertArrayEquals(intArrayOf(2, 3, 1, 0, 0), p.encode("abz"))
        assertArrayEquals(intArrayOf(2, 3, 2, 3, 2), p.encode("ababab"))
    }

    /** Compara con los vectores generados en Colab (se omite si aún no copiaste los assets). */
    @Test
    fun coincideConPython() {
        val dir = File("src/main/assets")
        val meta = File(dir, "model_metadata.json")
        val chars = File(dir, "char_index.json")
        val vectors = File(dir, "test_vectors.json")
        assumeTrue("Faltan archivos en assets", meta.exists() && chars.exists() && vectors.exists())

        val pre = UrlPreprocessor.fromJson(meta.readText(), chars.readText())
        val arr = JSONArray(vectors.readText())
        for (i in 0 until arr.length()) {
            val v = arr.getJSONObject(i)
            val url = v.getString("url")
            assertEquals("texto preparado de $url", v.getString("prepared"), pre.prepare(url))
            val expected = IntArray(pre.maxLen) { v.getJSONArray("ids").getInt(it) }
            assertArrayEquals("índices de $url", expected, pre.encode(url))
        }
    }
}
