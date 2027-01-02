package studio.lunabee.nouveaurecit.ui.lists

import java.io.IOException
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.awaitCancellation
import kotlinx.coroutines.test.TestScope
import kotlinx.coroutines.test.advanceUntilIdle
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import studio.lunabee.nouveaurecit.data.scan.BatchScanState
import studio.lunabee.nouveaurecit.data.scan.ScannedBook

/** `ListScanViewModelTests` (iOS #146): a lookup that did not go through can be asked again, an unknown book cannot. */
@OptIn(ExperimentalCoroutinesApi::class)
class ListScanSessionTest {
    private val code: String = "9791032932025"
    private val found: ListScanFinding.Found = ListScanFinding.Found(
        book = ScannedBook(uri = "inv:aqua", title = "Aqua", authors = emptyList(), coverImageUrl = null, code = code),
        works = listOf(ListWorkOption("inv:work", "Aqua")),
    )
    private val askedCodes: MutableList<String> = mutableListOf()

    /** A session whose successive lookups get [answers], in order. */
    private fun TestScope.session(vararg answers: suspend () -> ListScanFinding): ListScanSession =
        ListScanSession(this) { asked ->
            askedCodes += asked
            answers[askedCodes.size - 1]()
        }

    private fun TestScope.assertScanLandsOn(expected: BatchScanState, answer: suspend () -> ListScanFinding): ListScanSession {
        val session: ListScanSession = session(answer)
        assertTrue(session.codeSeen(code))
        assertEquals(BatchScanState.LookingUp(code), session.state.value)
        advanceUntilIdle()
        assertEquals(expected, session.state.value)
        return session
    }

    @Test
    fun aKnownBookIsOfferedWithItsWorks() = runTest {
        val session: ListScanSession = assertScanLandsOn(BatchScanState.Resolved(found.book)) { found }
        assertEquals(found.works, session.works)
    }

    @Test
    fun aFailedLookupIsNotFoundForNow() = runTest {
        assertScanLandsOn(BatchScanState.NotFound(code, isForNow = true)) { throw IOException() }
    }

    @Test
    fun aLookupThatNeverAnswersIsNotFoundForNow() = runTest {
        assertScanLandsOn(BatchScanState.NotFound(code, isForNow = true)) { awaitCancellation() }
    }

    @Test
    fun anEditionWithoutItsWorksIsNotFoundForNow() = runTest {
        assertScanLandsOn(BatchScanState.NotFound(code, isForNow = true)) { ListScanFinding.MissingWorks }
    }

    @Test
    fun anUnknownEditionStaysUnknownAndOffersNoRetry() = runTest {
        val session: ListScanSession = assertScanLandsOn(BatchScanState.NotFound(code)) { ListScanFinding.UnknownEdition }
        assertFalse(session.retry())
        assertEquals(listOf(code), askedCodes)
    }

    @Test
    fun aRetryLooksTheSameBarcodeUpAgainAndOffersTheBook() = runTest {
        val session: ListScanSession = session({ throw IOException() }, { found })
        session.codeSeen(code)
        advanceUntilIdle()

        assertTrue(session.retry())
        assertEquals(BatchScanState.LookingUp(code), session.state.value)
        advanceUntilIdle()

        assertEquals(BatchScanState.Resolved(found.book), session.state.value)
        assertEquals(found.works, session.works)
        assertEquals(listOf(code, code), askedCodes)
    }

    @Test
    fun aRetryThatFailsAgainCanBeRetried() = runTest {
        val session: ListScanSession = session({ throw IOException() }, { throw IOException() }, { found })
        session.codeSeen(code)
        advanceUntilIdle()
        session.retry()
        advanceUntilIdle()

        assertEquals(BatchScanState.NotFound(code, isForNow = true), session.state.value)
        assertTrue(session.retry())
    }

    @Test
    fun theSameBarcodeHeldInFrameDoesNotRetryByItself() = runTest {
        val session: ListScanSession = session({ throw IOException() })
        session.codeSeen(code)
        advanceUntilIdle()

        assertFalse(session.codeSeen(code))
        assertEquals(listOf(code), askedCodes)
    }
}
