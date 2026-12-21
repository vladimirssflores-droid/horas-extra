package cl.horasextra.core

import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import java.io.ByteArrayInputStream
import java.io.ByteArrayOutputStream
import java.util.zip.ZipInputStream

class XlsxWriterTest {

    @Test
    fun `nombres de columna`() {
        assertEquals("A", XlsxWriter.columnName(0))
        assertEquals("G", XlsxWriter.columnName(6))
        assertEquals("Z", XlsxWriter.columnName(25))
        assertEquals("AA", XlsxWriter.columnName(26))
    }

    @Test
    fun `escapa caracteres especiales`() {
        assertEquals("a &amp; b &lt;c&gt; &quot;d&quot;", XlsxWriter.escapeXml("a & b <c> \"d\""))
        assertEquals("ab", XlsxWriter.escapeXml("a\u0001b"))
    }

    @Test
    fun `genera un zip con las partes del xlsx`() {
        val out = ByteArrayOutputStream()
        XlsxWriter.write(out, "Horas extra", listOf(listOf("Día", "Entrada"), listOf("x & y", "")), listOf(20.0, 9.0))

        val files = mutableMapOf<String, String>()
        ZipInputStream(ByteArrayInputStream(out.toByteArray())).use { zip ->
            while (true) {
                val e = zip.nextEntry ?: break
                files[e.name] = zip.readBytes().toString(Charsets.UTF_8)
            }
        }
        assertTrue(files.keys.containsAll(listOf("[Content_Types].xml", "xl/workbook.xml", "xl/worksheets/sheet1.xml")))
        val sheet = files.getValue("xl/worksheets/sheet1.xml")
        assertTrue(sheet.contains("<c r=\"A1\" t=\"inlineStr\"><is><t xml:space=\"preserve\">Día</t></is></c>"))
        assertTrue(sheet.contains("x &amp; y"))
        assertTrue(!sheet.contains("r=\"B2\"")) // celdas vacías no se escriben
        assertTrue(files.getValue("xl/workbook.xml").contains("name=\"Horas extra\""))
    }
}
