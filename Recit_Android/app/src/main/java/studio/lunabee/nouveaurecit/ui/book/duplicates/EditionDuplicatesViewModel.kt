package studio.lunabee.nouveaurecit.ui.book.duplicates

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.collectLatest
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.distinctUntilChangedBy
import kotlinx.coroutines.flow.flowOn
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.mapNotNull
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import studio.lunabee.nouveaurecit.AppContainer
import studio.lunabee.nouveaurecit.data.book.EditionLanguageFilter
import studio.lunabee.nouveaurecit.data.db.EditionEntity
import studio.lunabee.nouveaurecit.data.duplicates.DuplicatesReviewProgress
import studio.lunabee.nouveaurecit.data.duplicates.DuplicatesReviewSummary
import studio.lunabee.nouveaurecit.data.duplicates.EditionComparison
import studio.lunabee.nouveaurecit.data.duplicates.EditionDuplicateDetector
import studio.lunabee.nouveaurecit.data.duplicates.EditionDuplicatePair
import studio.lunabee.nouveaurecit.data.duplicates.EditionFacts
import studio.lunabee.nouveaurecit.data.duplicates.MergeChoice
import studio.lunabee.nouveaurecit.data.duplicates.MergeOutcome
import studio.lunabee.nouveaurecit.ui.book.EditionListing

/** The pair under review, as the screen draws it. */
data class EditionDuplicateReview(
    val pair: EditionDuplicatePair,
    val choices: List<Choice>,
    val comparison: EditionComparison,
    /** « Doublon [position] sur [total] ». */
    val position: Int,
    val total: Int,
) {
    data class Choice(
        val facts: EditionFacts,
        val row: EditionListing.Row,
        val isKept: Boolean,
        val canBeKept: Boolean,
        val copyCount: Int?,
    )
}

data class EditionDuplicatesUiState(
    val review: EditionDuplicateReview? = null,
    /** A merge is on its way: nothing else is sent, and the screen stays, until inventaire.io has answered. */
    val isMerging: Boolean = false,
    /** Every pair was answered or put aside. */
    val isFinished: Boolean = false,
    val summary: DuplicatesReviewSummary = DuplicatesReviewSummary(),
)

/**
 * `EditionDuplicatesReview.swift` (iOS feature 0051): the duplicates of « Éditions », one pair at a time. The pairs are
 * found again from the store at every change: once one is decided, the next is the detection's answer about what remains.
 */
class EditionDuplicatesViewModel(
    private val container: AppContainer,
    workUri: String,
    language: EditionLanguageFilter,
) : ViewModel() {
    private data class Detected(val pairs: List<EditionDuplicatePair>, val editions: Map<String, EditionEntity>)

    private data class Session(
        val progress: DuplicatesReviewProgress = DuplicatesReviewProgress(),
        /** The edition the reader chose to keep, by pair; the proposal otherwise. */
        val keptUris: Map<String, String> = emptyMap(),
        val copyCounts: Map<String, Int> = emptyMap(),
        val isMerging: Boolean = false,
        val summary: DuplicatesReviewSummary = DuplicatesReviewSummary(),
    )

    private val session: MutableStateFlow<Session> = MutableStateFlow(Session())

    private val detected: Flow<Detected> = container.entities.entities.observeEditionsOfWork(workUri)
        .map { all ->
            val editions: List<EditionEntity> = all.filter { language.admits(it.lang) }
            Detected(EditionDuplicateDetector.detect(editions.map(EditionFacts::of)).pairs, editions.associateBy { it.uri })
        }
        .flowOn(Dispatchers.Default)

    val state: StateFlow<EditionDuplicatesUiState> = combine(detected, session) { found, current ->
        val pair: EditionDuplicatePair? = current.progress.remaining(found.pairs).firstOrNull()
        EditionDuplicatesUiState(
            review = pair?.let { review(it, found, current) },
            isMerging = current.isMerging,
            isFinished = pair == null,
            summary = current.summary,
        )
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), EditionDuplicatesUiState())

    init {
        viewModelScope.launch {
            state.mapNotNull { it.review?.pair }.distinctUntilChangedBy { it.id }.collectLatest(::loadCopyCounts)
        }
    }

    private suspend fun review(pair: EditionDuplicatePair, found: Detected, current: Session): EditionDuplicateReview {
        val keptUri: String = current.keptUris[pair.id] ?: MergeChoice.proposedKeep(pair, current.copyCounts).uri
        return EditionDuplicateReview(
            pair = pair,
            choices = pair.editions.map { facts ->
                EditionDuplicateReview.Choice(
                    facts = facts,
                    row = EditionListing.Row.of(found.editions.getValue(facts.uri)),
                    isKept = facts.uri == keptUri,
                    canBeKept = MergeChoice.canKeep(facts, pair),
                    copyCount = current.copyCounts[facts.uri],
                )
            },
            comparison = EditionComparison.of(side(pair.first, found), side(pair.second, found)),
            position = current.progress.position,
            total = current.progress.total(found.pairs),
        )
    }

    private suspend fun side(facts: EditionFacts, found: Detected): EditionComparison.Side =
        EditionComparison.Side.of(found.editions.getValue(facts.uri), container.entities.entities.workUris(facts.uri))

    private suspend fun loadCopyCounts(pair: EditionDuplicatePair) {
        for (uri in pair.editions.map { it.uri }.filter { it !in session.value.copyCounts }) {
            val count: Int = container.editionDuplicates.copyCount(uri) ?: continue
            session.update { it.copy(copyCounts = it.copyCounts + (uri to count)) }
        }
    }

    fun keep(pair: EditionDuplicatePair, uri: String) {
        if (session.value.isMerging) return
        session.update { it.copy(keptUris = it.keptUris + (pair.id to uri)) }
    }

    /** « Suivant »: the pair is left for later. */
    fun skip(pair: EditionDuplicatePair) {
        if (session.value.isMerging) return
        session.update { it.copy(progress = it.progress.copy(skipped = it.progress.skipped + pair.id)) }
    }

    /**
     * Merges into [kept], the edition checked on the screen the button was pressed on, and waits for inventaire.io. A
     * refusal is said in the snackbar and leaves the pair where it is.
     */
    fun merge(pair: EditionDuplicatePair, kept: EditionFacts) {
        if (session.value.isMerging || pair.id in session.value.progress.answered) return
        session.update { it.copy(isMerging = true) }
        viewModelScope.launch {
            try {
                val outcome: MergeOutcome = container.editionDuplicates.merge(pair, kept)
                session.update { it.copy(progress = it.progress.answering(pair), summary = it.summary.recording(outcome)) }
            } catch (cancellation: CancellationException) {
                throw cancellation
            } catch (error: Exception) {
                container.errorReporter.report(error)
            } finally {
                session.update { it.copy(isMerging = false) }
            }
        }
    }

    /** « Ce ne sont pas les mêmes »: the pair goes at once, and comes back if inventaire.io refuses. */
    fun markNotTheSame(pair: EditionDuplicatePair) {
        if (session.value.isMerging || pair.id in session.value.progress.answered) return
        session.update { it.copy(progress = it.progress.answering(pair)) }
        container.applicationScope.launch {
            container.editionDuplicates.markNotTheSame(
                pair = pair,
                onRefused = { session.update { it.copy(progress = it.progress.copy(answered = it.progress.answered - pair.id)) } },
            )
        }
    }

    private fun DuplicatesReviewProgress.answering(pair: EditionDuplicatePair): DuplicatesReviewProgress = copy(answered = answered + pair.id)
}
