package studio.lunabee.nouveaurecit.ui.lists

import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Job
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch
import kotlinx.coroutines.withTimeoutOrNull
import studio.lunabee.nouveaurecit.data.scan.BatchScanEvent
import studio.lunabee.nouveaurecit.data.scan.BatchScanState
import studio.lunabee.nouveaurecit.data.scan.BatchScanStateMachine

/**
 * `ListScanViewModel` (iOS feature 0060): the barcodes the list's scanner sees, turned into the one book
 * it offers to add, and that book into the works a list can hold.
 *
 * The gate is the batch scanner's own [BatchScanStateMachine] — which sightings count, which row a
 * different barcode may replace —, its lookup half only: the list's « + » files nothing into the
 * inventory, it hands the works to the list and the scanner closes.
 *
 * An edition inventaire.io does not have is said to be missing. A lookup that failed, timed out or came
 * back without the works a list needs is only « Introuvable pour l'instant »: [retry] asks again, since
 * the gate keeps the same barcode from doing it.
 *
 * Lives as long as the scanner is on screen, in its [scope].
 */
internal class ListScanSession(
    private val scope: CoroutineScope,
    private val findBook: suspend (String) -> ListScanFinding,
) {
    private val machine: BatchScanStateMachine = BatchScanStateMachine()
    private val _state: MutableStateFlow<BatchScanState> = MutableStateFlow(machine.state)
    val state: StateFlow<BatchScanState> = _state.asStateFlow()

    /** The works of the book the row is offering, in the edition's order. */
    var works: List<ListWorkOption> = emptyList()
        private set

    private var lookupJob: Job? = null

    /** A barcode is in frame; most calls are refused by the gate. Returns whether this one counted. */
    fun codeSeen(code: String): Boolean {
        if (code.length != EAN_13_LENGTH || !code.all(Char::isDigit)) return false
        if (!apply(BatchScanEvent.CodeSeen(code))) return false
        startLookUp(code)
        return true
    }

    /** « Réessayer », on the row not found for now: the same code, looked up again from the start. Returns whether it started. */
    fun retry(): Boolean {
        val code: String = (state.value as? BatchScanState.NotFound)?.code ?: return false
        if (!apply(BatchScanEvent.Retried(code))) return false
        startLookUp(code)
        return true
    }

    /** Gives the screen back to the camera — after « Continuer », when the book was already there. */
    fun clear() {
        lookupJob?.cancel()
        works = emptyList()
        apply(BatchScanEvent.Cleared)
    }

    private fun startLookUp(code: String) {
        works = emptyList()
        lookupJob?.cancel()
        lookupJob = scope.launch { lookUp(code) }
    }

    private suspend fun lookUp(code: String) {
        val finding: ListScanFinding? = try {
            withTimeoutOrNull(LOOKUP_TIMEOUT_MILLIS) { findBook(code) }
        } catch (cancellation: CancellationException) {
            throw cancellation
        } catch (_: Exception) {
            null
        }
        when (finding) {
            is ListScanFinding.Found -> if (apply(BatchScanEvent.LookupResolved(finding.book))) works = finding.works
            ListScanFinding.UnknownEdition -> apply(BatchScanEvent.LookupFailed(code))
            ListScanFinding.MissingWorks, null -> apply(BatchScanEvent.LookupFailed(code, isForNow = true))
        }
    }

    private fun apply(event: BatchScanEvent): Boolean {
        val applied: Boolean = machine.apply(event)
        _state.value = machine.state
        return applied
    }

    private companion object {
        const val EAN_13_LENGTH: Int = 13
        const val LOOKUP_TIMEOUT_MILLIS: Long = 10_000
    }
}
