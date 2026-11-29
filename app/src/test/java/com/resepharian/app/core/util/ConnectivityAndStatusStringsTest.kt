package com.resepharian.app.core.util

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import java.io.File
import javax.xml.parsers.DocumentBuilderFactory

class ConnectivityAndStatusStringsTest {

    @Test
    fun `semua kunci string T-020 tersedia di strings xml dan tidak kosong`() {
        val stringsFile = locateStringsFile()
        val document = DocumentBuilderFactory.newInstance()
            .newDocumentBuilder()
            .parse(stringsFile)
        val nodeList = document.getElementsByTagName("string")

        val strings = mutableMapOf<String, String>()
        for (i in 0 until nodeList.length) {
            val node = nodeList.item(i)
            val key = node.attributes.getNamedItem("name").nodeValue
            strings[key] = node.textContent.trim()
        }

        val requiredKeys = listOf(
            "common_loading_message",
            "common_empty_title",
            "common_empty_icon_description",
            "common_error_title",
            "common_retry_button",
            "common_error_icon_description",
            "status_offline_banner",
            "status_offline_icon_description"
        )

        for (key in requiredKeys) {
            assertTrue("Kunci string '$key' harus ada di strings.xml", strings.containsKey(key))
            assertTrue(
                "Nilai string '$key' tidak boleh kosong",
                !strings[key].isNullOrBlank()
            )
        }

        assertEquals("Anda sedang offline", strings["status_offline_banner"])
        assertEquals("Coba lagi", strings["common_retry_button"])
    }

    @Test
    fun `logika murni computeOnlineState menentukan status koneksi dengan benar`() {
        assertTrue(
            computeOnlineState(
                activeHasInternet = true,
                activeIsValidated = true,
                trackedValidNetworkCount = 0
            )
        )
        assertFalse(
            computeOnlineState(
                activeHasInternet = true,
                activeIsValidated = false,
                trackedValidNetworkCount = 0
            )
        )
        assertFalse(
            computeOnlineState(
                activeHasInternet = false,
                activeIsValidated = false,
                trackedValidNetworkCount = 0
            )
        )
        assertTrue(
            computeOnlineState(
                activeHasInternet = false,
                activeIsValidated = false,
                trackedValidNetworkCount = 1
            )
        )
    }

    private fun locateStringsFile(): File {
        val candidates = listOf(
            File("src/main/res/values/strings.xml"),
            File("app/src/main/res/values/strings.xml")
        )
        return candidates.firstOrNull { it.isFile }
            ?: error("File strings.xml tidak ditemukan di jalur relatif proyek")
    }
}
