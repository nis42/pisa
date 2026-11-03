package com.pisa.app.feature.question.presentation

import com.mohamedrejeb.richeditor.model.RichTextState
import kotlin.test.Test
import kotlin.test.assertEquals

/** Pins the Markdown the rich text editor reads and writes for the supported answer formatting. */
class AnswerMarkdownTest {

    @Test
    fun `keeps bold and italic and plain text`() {
        val markdown = "Der **Fliegenpilz** ist *giftig*."

        assertEquals(markdown, normalizeAnswerMarkdown(markdown))
    }

    @Test
    fun `keeps bullet and numbered lists`() {
        assertEquals("- Fliegenpilz\n- Knollenblätterpilz", normalizeAnswerMarkdown("- Fliegenpilz\n- Knollenblätterpilz"))
        assertEquals("1. Teilhülle\n2. Gesamthülle", normalizeAnswerMarkdown("1. Teilhülle\n2. Gesamthülle"))
    }

    @Test
    fun `normalizes alternative emphasis syntax`() {
        assertEquals("*Amanita*", normalizeAnswerMarkdown("_Amanita_"))
        assertEquals("**fett**", normalizeAnswerMarkdown("__fett__"))
    }

    @Test
    fun `normalizing twice changes nothing`() {
        val once = normalizeAnswerMarkdown("Liste:\n- a\n- b\n\nEnde")

        assertEquals(once, normalizeAnswerMarkdown(once))
    }

    @Test
    fun `an empty answer stays empty`() {
        assertEquals("", normalizeAnswerMarkdown(""))
    }

    @Test
    fun `whitespace at the end of an answer is dropped`() {
        assertEquals("Hallo", normalizeAnswerMarkdown("Hallo "))
        assertEquals("Hallo", normalizeAnswerMarkdown("Hallo\n"))
        assertEquals("Hallo", normalizeAnswerMarkdown("Hallo\n\n"))
    }

    @Test
    fun `plain text with Markdown characters is saved escaped`() {
        assertEquals("""2\*3\*4 Sporen""", typed("2*3*4 Sporen").toAnswerMarkdown())
        assertEquals("""\_Amanita\_""", typed("_Amanita_").toAnswerMarkdown())
        assertEquals("""\# Titel""", typed("# Titel").toAnswerMarkdown())
        assertEquals("""C:\\Pilze""", typed("""C:\Pilze""").toAnswerMarkdown())
    }

    @Test
    fun `escaped characters load as plain text without formatting`() {
        listOf("2*3*4 Sporen", "_Amanita_", "# Titel", "> Zitat", "<b>x</b>", "[a](b)", "`c`", "~~d~~", "5 $ und 6 $", """C:\Pilze""")
            .forEach { text ->
                val loaded = RichTextState().apply { setAnswerMarkdown(typed(text).toAnswerMarkdown()) }

                assertEquals(text, loaded.annotatedString.text)
            }
    }

    @Test
    fun `literal characters and formatting survive together`() {
        val markdown = """**2\*3** ist *6\_*"""

        assertEquals(markdown, normalizeAnswerMarkdown(markdown))
    }

    @Test
    fun `literal characters in lists survive`() {
        val markdown = "- 2\\*3\n- 4\\*5"

        assertEquals(markdown, normalizeAnswerMarkdown(markdown))
    }

    @Test
    fun `a literal character starting formatted text only loses its own formatting`() {
        assertEquals("""a \***b** c""", normalizeAnswerMarkdown("""a **\*b** c"""))
    }

    @Test
    fun `exporting leaves the editor untouched`() {
        val editor = typed("2*3")

        editor.toAnswerMarkdown()

        assertEquals("2*3", editor.annotatedString.text)
    }

    /** An editor holding [text] as typed, without any Markdown interpretation. */
    private fun typed(text: String): RichTextState = RichTextState().setText(text)
}
