package com.pisa.app.core.sharedui

import com.mohamedrejeb.richeditor.model.RichTextState
import kotlin.test.Test
import kotlin.test.assertEquals

/** Pins the Markdown the rich text editor reads and writes for the supported formatting. */
class RichTextMarkdownTest {

    @Test
    fun `keeps bold and italic and plain text`() {
        val markdown = "Der **Fliegenpilz** ist *giftig*."

        assertEquals(markdown, normalizeMarkdownText(markdown))
    }

    @Test
    fun `keeps bullet and numbered lists`() {
        assertEquals("- Fliegenpilz\n- Knollenblätterpilz", normalizeMarkdownText("- Fliegenpilz\n- Knollenblätterpilz"))
        assertEquals("1. Teilhülle\n2. Gesamthülle", normalizeMarkdownText("1. Teilhülle\n2. Gesamthülle"))
    }

    @Test
    fun `normalizes alternative emphasis syntax`() {
        assertEquals("*Amanita*", normalizeMarkdownText("_Amanita_"))
        assertEquals("**fett**", normalizeMarkdownText("__fett__"))
    }

    @Test
    fun `normalizing twice changes nothing`() {
        val once = normalizeMarkdownText("Liste:\n- a\n- b\n\nEnde")

        assertEquals(once, normalizeMarkdownText(once))
    }

    @Test
    fun `empty text stays empty`() {
        assertEquals("", normalizeMarkdownText(""))
    }

    @Test
    fun `whitespace at the end of the text is dropped`() {
        assertEquals("Hallo", normalizeMarkdownText("Hallo "))
        assertEquals("Hallo", normalizeMarkdownText("Hallo\n"))
        assertEquals("Hallo", normalizeMarkdownText("Hallo\n\n"))
    }

    @Test
    fun `plain text with Markdown characters is saved escaped`() {
        assertEquals("""2\*3\*4 Sporen""", typed("2*3*4 Sporen").toMarkdownText())
        assertEquals("""\_Amanita\_""", typed("_Amanita_").toMarkdownText())
        assertEquals("""\# Titel""", typed("# Titel").toMarkdownText())
        assertEquals("""C:\\Pilze""", typed("""C:\Pilze""").toMarkdownText())
    }

    @Test
    fun `escaped characters load as plain text without formatting`() {
        listOf("2*3*4 Sporen", "_Amanita_", "# Titel", "> Zitat", "<b>x</b>", "[a](b)", "`c`", "~~d~~", "5 $ und 6 $", """C:\Pilze""")
            .forEach { text ->
                val loaded = RichTextState().apply { setMarkdownText(typed(text).toMarkdownText()) }

                assertEquals(text, loaded.annotatedString.text)
            }
    }

    @Test
    fun `literal characters and formatting survive together`() {
        val markdown = """**2\*3** ist *6\_*"""

        assertEquals(markdown, normalizeMarkdownText(markdown))
    }

    @Test
    fun `literal characters in lists survive`() {
        val markdown = "- 2\\*3\n- 4\\*5"

        assertEquals(markdown, normalizeMarkdownText(markdown))
    }

    @Test
    fun `a literal character starting formatted text only loses its own formatting`() {
        assertEquals("""a \***b** c""", normalizeMarkdownText("""a **\*b** c"""))
    }

    @Test
    fun `exporting leaves the editor untouched`() {
        val editor = typed("2*3")

        editor.toMarkdownText()

        assertEquals("2*3", editor.annotatedString.text)
    }

    /** An editor holding [text] as typed, without any Markdown interpretation. */
    private fun typed(text: String): RichTextState = RichTextState().setText(text)
}
