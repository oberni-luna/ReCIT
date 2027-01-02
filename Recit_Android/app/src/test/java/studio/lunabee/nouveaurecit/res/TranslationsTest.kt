package studio.lunabee.nouveaurecit.res

import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import org.w3c.dom.Element
import org.w3c.dom.NodeList
import java.io.File
import javax.xml.parsers.DocumentBuilderFactory

/**
 * `res/values` and `res/values-en` say the same things: every strings file of both folders is read, so a feature that
 * adds its own is covered without being named here.
 */
class TranslationsTest {
    private val french: Map<String, Set<String>> = read("values")
    private val english: Map<String, Set<String>> = read("values-en")

    @Test
    fun bothLanguagesHoldTheSameKeys() {
        assertTrue(french.isNotEmpty())
        assertEquals("missing in values-en", emptySet<String>(), french.keys - english.keys)
        assertEquals("missing in values", emptySet<String>(), english.keys - french.keys)
    }

    @Test
    fun aKeyTakesTheSameArgumentsInBothLanguages() {
        val different: List<String> = french.keys.intersect(english.keys).filter { french[it] != english[it] }
        assertEquals(emptyList<String>(), different)
    }

    /** Every string and plural of [folder]'s strings files, with the arguments its texts take: `1:s`, `2:d`. */
    private fun read(folder: String): Map<String, Set<String>> {
        val files: List<File> = File("src/main/res/$folder")
            .listFiles { file -> file.name.startsWith("strings") && file.extension == "xml" }.orEmpty().toList()
        return files.flatMap { file ->
            val root: Element = DocumentBuilderFactory.newInstance().newDocumentBuilder().parse(file).documentElement
            root.childNodes.elements()
                .filter { it.getAttribute("translatable") != "false" }
                .map { "${it.tagName} ${it.getAttribute("name")}" to arguments(it.textContent, it.tagName == "plurals") }
        }.toMap()
    }

    private fun arguments(text: String, isPlural: Boolean): Set<String> {
        val found: List<MatchResult> = ARGUMENT.findAll(text.replace("%%", "")).toList()
        return found.mapIndexed { index, match ->
            // A plural's items are read in a row: an argument without a position is the first of its own item.
            val position: String = match.groupValues[1].ifEmpty { if (isPlural) "1" else "${index + 1}" }
            "$position:${match.groupValues[2]}"
        }.toSet()
    }

    private fun NodeList.elements(): List<Element> = (0 until length).mapNotNull { item(it) as? Element }

    private companion object {
        val ARGUMENT: Regex = Regex("""%(?:(\d+)\$)?([sd])""")
    }
}
