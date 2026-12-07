package com.elbadaernu.vr.backdesk.i18n

import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import java.io.File
import javax.xml.parsers.DocumentBuilderFactory

/**
 * 校验英文默认 strings.xml 与中文 values-zh/strings.xml 的全部资源键完全对齐，避免遗漏翻译。
 */
class StringResourcesParityTest {

    @Test
    fun `english and chinese string resource keys match identically`() {
        val resDir = listOf(
            File("src/main/res"),
            File("app/src/main/res"),
        ).firstOrNull { it.exists() }
            ?: error("Unable to locate app/src/main/res directory")

        val enFile = File(resDir, "values/strings.xml")
        val zhFile = File(resDir, "values-zh/strings.xml")
        assertTrue("Missing English strings.xml", enFile.exists())
        assertTrue("Missing Chinese strings.xml", zhFile.exists())

        val enKeys = extractStringKeys(enFile)
        val zhKeys = extractStringKeys(zhFile)

        assertTrue("Expected non-empty strings.xml", enKeys.isNotEmpty())
        assertEquals(
            "English and Chinese string keys must match exactly",
            enKeys,
            zhKeys,
        )
    }

    private fun extractStringKeys(xmlFile: File): Set<String> {
        val doc = DocumentBuilderFactory.newInstance().newDocumentBuilder().parse(xmlFile)
        val nodes = doc.getElementsByTagName("string")
        val keys = LinkedHashSet<String>()
        for (i in 0 until nodes.length) {
            val attr = nodes.item(i).attributes?.getNamedItem("name")?.nodeValue
            if (!attr.isNullOrBlank()) {
                keys.add(attr)
            }
        }
        return keys
    }
}
