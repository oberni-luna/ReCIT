package studio.lunabee.nouveaurecit.ui.common.emptystate

import java.io.File
import javax.xml.parsers.DocumentBuilderFactory
import org.w3c.dom.Element
import studio.lunabee.nouveaurecit.R

/** `strings_empty_state.xml` as the app ships it, in one language, read by resource id. */
class EmptyStateStrings private constructor(folder: String) {
    private val byName: Map<String, String> = DocumentBuilderFactory.newInstance().newDocumentBuilder()
        .parse(File("src/main/res/$folder/strings_empty_state.xml"))
        .getElementsByTagName("string")
        .let { nodes -> (0 until nodes.length).map { nodes.item(it) as Element } }
        .associate { it.getAttribute("name") to it.textContent.replace("\\u202f", "\u202F") }

    val names: Set<String> get() = byName.keys

    /** The string [id] names, its arguments in place. */
    fun get(id: Int, vararg arguments: String): String = byName.getValue(nameOf(R.string::class.java, id)).format(*arguments)

    companion object {
        val French: EmptyStateStrings = EmptyStateStrings("values")
        val English: EmptyStateStrings = EmptyStateStrings("values-en")

        /** The name [id] has in [resources], `R.string` or `R.drawable`. */
        fun nameOf(resources: Class<*>, id: Int): String = resources.fields.first { it.getInt(null) == id }.name
    }
}
