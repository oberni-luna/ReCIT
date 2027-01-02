package studio.lunabee.nouveaurecit.ui.book

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.flowOn
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import studio.lunabee.nouveaurecit.AppContainer
import studio.lunabee.nouveaurecit.data.ContentLanguage
import studio.lunabee.nouveaurecit.data.book.EditionLanguageFilter
import studio.lunabee.nouveaurecit.data.db.AuthorEntity
import studio.lunabee.nouveaurecit.data.db.WorkEntity
import studio.lunabee.nouveaurecit.data.db.WorkWithAuthors
import studio.lunabee.nouveaurecit.data.duplicates.EditionDuplicates
import studio.lunabee.nouveaurecit.data.model.EntityListType
import studio.lunabee.nouveaurecit.ui.navigation.DeepLink

/** `WorkEditionGatewayView.ViewState`, reduced to what decides the frame. */
sealed interface WorkPhase {
    data object LoadingWork : WorkPhase

    /**
     * The work is known; [editionsSynced] says whether its editions have been asked for yet. [singleEditionUri] is the
     * one edition it had when they came, to open inline: decided once, so a merge that leaves a single edition does
     * not turn the list into a book. [readsReports] while the open merge tasks are asked for.
     */
    data class Loaded(
        val editionsSynced: Boolean,
        val singleEditionUri: String? = null,
        val readsReports: Boolean = false,
    ) : WorkPhase

    data class Error(val message: String?) : WorkPhase
}

data class WorkUiState(
    val phase: WorkPhase = WorkPhase.LoadingWork,
    val work: WorkEntity? = null,
    val authors: List<AuthorEntity> = emptyList(),
    /** The editions of the language shown, oldest first. */
    val editions: List<EditionListing.Row> = emptyList(),
    /** Every edition of the work, whatever the language. */
    val editionCount: Int = 0,
    val language: EditionLanguageFilter = EditionLanguageFilter.All,
    val languageOptions: List<EditionLanguageFilter.Option> = emptyList(),
    val duplicates: EditionDuplicates = EditionDuplicates.None,
    val summary: SummaryState = SummaryState.Loading,
    val myLists: List<MembershipEntry> = emptyList(),
    val myUsername: String? = null,
) {
    /** The work's link, which says it comes from me. */
    val link: DeepLink? get() = work?.let { DeepLink.entity(it.uri, sender = myUsername) }

    /**
     * The one edition to open inline — only once the editions were synced, so a work the inventory
     * sync knows through a single copy does not open that copy and then jump to the picker.
     */
    val singleEditionUri: String?
        get() = (phase as? WorkPhase.Loaded)?.singleEditionUri

    /** Whether the work, its editions or their merge tasks are still being asked of inventaire.io. */
    val isRefreshing: Boolean
        get() = when (phase) {
            WorkPhase.LoadingWork -> true
            is WorkPhase.Loaded -> !phase.editionsSynced || phase.readsReports
            is WorkPhase.Error -> false
        }

    /** The banner, closed, stays so for this work until the pairs change. */
    val showsDuplicates: Boolean
        get() = duplicates.pairs.isNotEmpty() && work?.dismissedDuplicatesSignature != duplicates.signature
}

/**
 * `WorkEditionGatewayView.load()`: the cached work at once, then `refreshWork`, then
 * `syncWorkEditions`. Everything drawn comes from Room.
 */
class WorkViewModel(
    private val container: AppContainer,
    private val workUri: String,
) : ViewModel() {
    private val phase: MutableStateFlow<WorkPhase> = MutableStateFlow(WorkPhase.LoadingWork)
    private val summaryLoading: MutableStateFlow<Boolean> = MutableStateFlow(true)

    /** `null` until somebody picks a language: the default then follows the editions as they arrive. */
    private val chosenLanguage: MutableStateFlow<EditionLanguageFilter?> = MutableStateFlow(null)

    private val listing: Flow<EditionListing> = combine(
        container.entities.entities.observeEditionsOfWork(workUri),
        chosenLanguage,
    ) { editions, chosen -> EditionListing.of(editions, chosen, ContentLanguage.preferred) }
        // A work can have thousands of editions to sort and compare.
        .flowOn(Dispatchers.Default)

    private val lists: Flow<List<MembershipEntry>> = container.lists.observeMyLists().map { all ->
        all.filter { it.list.type == EntityListType.Work }
            .sortedBy { it.list.name.lowercase() }
            .map { list -> MembershipEntry(list.list.id, list.list.name, list.elements.any { it.uri == workUri }) }
    }

    private val summary = combine(container.entities.observeExtract(workUri), summaryLoading) { extract, loading ->
        val text: String? = extract?.content?.takeIf { it.isNotBlank() }
        when {
            text != null -> SummaryState.Loaded(text)
            loading -> SummaryState.Loading
            else -> SummaryState.Empty
        }
    }

    private val content: Flow<WorkUiState> = combine(
        phase,
        container.entities.entities.observeWorkWithAuthors(workUri),
        listing,
        summary,
        lists,
    ) { currentPhase, work: WorkWithAuthors?, editions, summaryState, listEntries ->
        WorkUiState(
            phase = currentPhase,
            work = work?.work,
            authors = work?.authors.orEmpty().sortedBy { it.name },
            editions = editions.rows,
            editionCount = editions.total,
            language = editions.language,
            languageOptions = editions.options,
            duplicates = editions.duplicates,
            summary = summaryState,
            myLists = listEntries,
        )
    }

    val state: StateFlow<WorkUiState> = combine(content, container.users.myUsername) { current, username ->
        current.copy(myUsername = username)
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), WorkUiState())

    init {
        load()
    }

    private fun load() {
        viewModelScope.launch {
            val cached: WorkEntity? = container.entities.entities.work(workUri)
            if (cached != null) phase.value = WorkPhase.Loaded(editionsSynced = false)
            launch {
                runCatching { container.entities.syncExtract(workUri) }
                summaryLoading.value = false
            }
            try {
                val work: WorkEntity? = container.entities.refreshWork(workUri)
                if (work == null) {
                    if (cached == null) phase.value = WorkPhase.Error(null)
                    return@launch
                }
                phase.value = WorkPhase.Loaded(editionsSynced = false)
                val readEverything: Boolean = container.entities.syncWorkEditions(workUri)
                val loaded: WorkPhase.Loaded = WorkPhase.Loaded(editionsSynced = true, singleEditionUri = singleEditionUri())
                phase.value = loaded.copy(readsReports = readEverything)
                // The merge tasks follow the editions' rhythm: one call per fifty of them.
                if (readEverything) container.editionDuplicates.refreshPendingReports(workUri)
                phase.value = loaded
            } catch (cancellation: CancellationException) {
                throw cancellation
            } catch (error: Exception) {
                // Whatever the store holds keeps showing; with nothing, the failure is the screen.
                phase.value = if (container.entities.entities.work(workUri) == null) {
                    WorkPhase.Error(error.localizedMessage)
                } else {
                    WorkPhase.Loaded(editionsSynced = true, singleEditionUri = singleEditionUri())
                }
            }
        }
    }

    private suspend fun singleEditionUri(): String? = container.entities.entities.editionsOfWork(workUri).singleOrNull()?.uri

    /** The banner's cross. */
    fun dismissDuplicates() {
        val signature: String = state.value.duplicates.signature
        viewModelScope.launch { container.entities.entities.setDismissedDuplicates(workUri, signature) }
    }

    /** The menu's choice, kept for as long as the screen is. */
    fun chooseLanguage(language: EditionLanguageFilter) {
        chosenLanguage.value = language
    }

    /** Adding is optimistic; removing is server-first, so it answers whether it worked. */
    suspend fun toggleList(entry: MembershipEntry): Boolean = if (entry.isMember) {
        try {
            container.lists.removeEntities(entry.id, listOf(workUri))
            true
        } catch (cancellation: CancellationException) {
            throw cancellation
        } catch (error: Exception) {
            container.errorReporter.report(error)
            false
        }
    } else {
        container.lists.addEntities(entry.id, listOf(workUri))
        true
    }
}
