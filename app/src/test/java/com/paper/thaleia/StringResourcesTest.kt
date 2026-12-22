package com.paper.thaleia

import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import org.w3c.dom.Element
import java.io.File
import javax.xml.parsers.DocumentBuilderFactory

class StringResourcesTest {
    private val resDir: File by lazy {
        listOf(File("src/main/res"), File("app/src/main/res"))
            .firstOrNull { it.isDirectory }
            ?: error("Could not find app resources from ${File("").absolutePath}")
    }

    @Test
    fun `every English string has a French translation`() {
        val english = resourceNames(File(resDir, "values/strings.xml"))
        val french = resourceNames(File(resDir, "values-fr/strings.xml"))
        val missing = english - french
        val extra = french - english

        assertTrue("Missing French translations: ${missing.sorted()}", missing.isEmpty())
        assertTrue("Missing English sources: ${extra.sorted()}", extra.isEmpty())
    }

    @Test
    fun `locales config lists English and French`() {
        val document = document(File(resDir, "xml/locales_config.xml"))
        val localeNodes = document.getElementsByTagName("locale")
        val tags = (0 until localeNodes.length).map { index ->
            (localeNodes.item(index) as Element).getAttributeNS(ANDROID_NAMESPACE, "name")
        }.toSet()

        assertEquals(setOf("en", "fr"), tags)
    }

    private fun resourceNames(file: File): Set<String> {
        val document = document(file)
        val names = mutableSetOf<String>()
        for (tag in listOf("string", "plurals")) {
            val nodes = document.getElementsByTagName(tag)
            for (index in 0 until nodes.length) {
                names += (nodes.item(index) as Element).getAttribute("name")
            }
        }
        return names
    }

    private fun document(file: File) =
        DocumentBuilderFactory.newInstance().apply { isNamespaceAware = true }
            .newDocumentBuilder()
            .parse(file)

    private companion object {
        const val ANDROID_NAMESPACE = "http://schemas.android.com/apk/res/android"
    }
}
