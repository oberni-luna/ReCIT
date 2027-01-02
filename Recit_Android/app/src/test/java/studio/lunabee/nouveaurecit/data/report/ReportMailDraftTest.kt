package studio.lunabee.nouveaurecit.data.report

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import org.w3c.dom.Element
import studio.lunabee.nouveaurecit.R
import java.io.File
import java.net.URI
import javax.xml.parsers.DocumentBuilderFactory

/** iOS `ReportMailDraftTests`: the mail says who and what, and its address survives what a username may hold. */
class ReportMailDraftTest {
    /** `strings_report.xml`, read as the French a reader sees. The tests run from the module. */
    private val french: ReportText by lazy {
        val nodes = DocumentBuilderFactory.newInstance().newDocumentBuilder()
            .parse(File("src/main/res/values/strings_report.xml"))
            .getElementsByTagName("string")
        val strings: Map<String, String> = (0 until nodes.length).associate { index ->
            val element = nodes.item(index) as Element
            element.getAttribute("name") to element.textContent.replace("\\'", "'")
        }
        val names: Map<Int, String> = R.string::class.java.fields.associate { it.getInt(null) to it.name }
        ReportText { id, args -> strings.getValue(names.getValue(id)).format(*args) }
    }

    private fun draft(username: String = "alice", transactionId: String? = null, reporter: String? = "bob") = ReportMailDraft(
        reportedUsername = username,
        reportedUserId = "usr_1",
        transactionId = transactionId,
        reporterUsername = reporter,
        appVersion = "1.4 (23)",
    )

    @Test
    fun theMailGoesToTheModerationMailbox() {
        assertTrue(draft().mailtoUrl(french).startsWith("mailto:ex-libris@lunabee.com?subject="))
    }

    @Test
    fun theSubjectNamesTheReader() {
        assertEquals("Signalement : alice", draft().subject(french))
    }

    @Test
    fun theSubjectNamesTheExchangeWhenThereIsOne() {
        assertEquals("Signalement : alice — tx_9", draft(transactionId = "tx_9").subject(french))
    }

    @Test
    fun theBodyOnAReaderLeavesOutTheExchange() {
        assertEquals(
            """
            Décris ci-dessous ce que tu signales. Nous lisons chaque signalement et répondons dès que possible.


            —
            Membre signalé·e : alice (usr_1)
            Signalé par : bob
            Version de l'app : 1.4 (23)
            """.trimIndent(),
            draft().body(french),
        )
    }

    @Test
    fun theBodyOnAnExchangeCarriesItsId() {
        assertTrue(draft(transactionId = "tx_9").body(french).contains("\nÉchange : tx_9\n"))
    }

    @Test
    fun theBodyLeavesOutAnUnknownReporter() {
        assertFalse(draft(reporter = null).body(french).contains("Signalé par"))
    }

    @Test
    fun whatSeparatesAQueryIsEscapedInsideAName() {
        val draft: ReportMailDraft = draft(username = "a&b=c+d?e#f", transactionId = "tx_9")
        val url: String = draft.mailtoUrl(french)

        assertTrue(url.contains("a%26b%3Dc%2Bd%3Fe%23f"))
        assertEquals(1, url.count { it == '&' })
        assertFalse(url.contains('+'))
        assertEquals(
            "${ReportMailDraft.RECIPIENT}?subject=${draft.subject(french)}&body=${draft.body(french)}",
            URI(url).schemeSpecificPart,
        )
    }

    @Test
    fun aLineBreakSurvivesAsAnEscape() {
        assertTrue(draft().mailtoUrl(french).contains("%0A"))
    }
}
