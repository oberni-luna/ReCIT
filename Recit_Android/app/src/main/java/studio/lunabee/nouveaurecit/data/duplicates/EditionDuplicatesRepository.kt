package studio.lunabee.nouveaurecit.data.duplicates

import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Job
import kotlinx.coroutines.async
import kotlinx.coroutines.launch
import studio.lunabee.nouveaurecit.data.OptimisticRunner
import studio.lunabee.nouveaurecit.data.book.EditionsFreshness
import studio.lunabee.nouveaurecit.data.creation.ClaimLiteral
import studio.lunabee.nouveaurecit.data.creation.EditionClaimUpdate
import studio.lunabee.nouveaurecit.data.db.EditionEntity
import studio.lunabee.nouveaurecit.network.ApiService
import studio.lunabee.nouveaurecit.network.NetworkError
import studio.lunabee.nouveaurecit.network.dto.EditionMergeRequest
import studio.lunabee.nouveaurecit.network.dto.ItemsTotalDto
import studio.lunabee.nouveaurecit.network.dto.MergeResponseDto
import studio.lunabee.nouveaurecit.network.dto.MergeTasksDto
import studio.lunabee.nouveaurecit.network.dto.OkStatusDto
import studio.lunabee.nouveaurecit.network.dto.WikidataProperty

/** `EditionDuplicatesModel.swift` (iOS feature 0051): what « Éditions » asks and tells inventaire.io about its duplicates. */
class EditionDuplicatesRepository(
    private val api: ApiService,
    private val store: EditionDuplicatesStore,
    private val runner: OptimisticRunner,
    private val scope: CoroutineScope,
    private val refreshEdition: suspend (String) -> Unit,
) {
    /**
     * Merges the other edition of [pair] into [kept] on inventaire.io.
     *
     * Not optimistic: this account cannot undo a merge, and it changes the base everybody uses. The server answers
     * first, and the store follows that answer only. Sent once ([ApiService.sendOnce]), and in the application's scope,
     * so a screen that goes away does not leave the store behind a merge already made.
     *
     * Throws [MergeRefusedException] for a refusal, and any other failure as it came; the store is then untouched.
     */
    suspend fun merge(pair: EditionDuplicatePair, kept: EditionFacts): MergeOutcome {
        val request: EditionMergeRequest = MergeChoice.request(kept, pair) ?: throw MergeRefusedException(MergeFailure.Refused)
        return scope.async { send(request, goneUri = pair.other(kept.uri).uri, keptUri = kept.uri) }.await()
    }

    private suspend fun send(request: EditionMergeRequest, goneUri: String, keptUri: String): MergeOutcome {
        val response: MergeResponseDto = try {
            api.sendOnce("/api/entities/merge", method = "PUT", body = request)
        } catch (error: NetworkError) {
            throw MergeFailure.from(error)?.let(::MergeRefusedException) ?: error
        }
        val outcome: MergeOutcome = MergeOutcome.of(response) ?: throw NetworkError.BadResponse()
        when (outcome) {
            MergeOutcome.Merged -> {
                store.fold(goneUri, keptUri)
                // The server may have moved claims onto the one kept. Behind the review, which goes on to the next pair.
                scope.launch { quietly { refreshEdition(keptUri) } }
            }
            MergeOutcome.Reported -> store.update(listOf(goneUri)) {
                it.copy(pendingMergeTargetUris = (it.pendingMergeTargetUris + request.to).distinct())
            }
        }
        return outcome
    }

    /**
     * Declares the two editions of [pair] different (`wdt:P1889`), on the `inv:` one that would have disappeared:
     * nobody is offered the pair again. Optimistic; [onRefused] is called once a refusal has brought the pair back.
     */
    suspend fun markNotTheSame(pair: EditionDuplicatePair, onRefused: () -> Unit = {}): Job? {
        val kept: EditionFacts = MergeChoice.proposedKeep(pair)
        val subject: EditionFacts = pair.other(kept.uri).takeIf { it.mergeUri != null } ?: kept
        val claimUri: String = subject.mergeUri ?: return null
        val other: String = pair.other(subject.uri).uri
        val edition: EditionEntity = store.edition(subject.uri) ?: return null
        if (other in edition.differentFromUris) return null

        return runner.run(
            apply = { store.update(listOf(subject.uri)) { it.copy(differentFromUris = it.differentFromUris + other) } },
            revert = {
                store.update(listOf(subject.uri)) { it.copy(differentFromUris = it.differentFromUris - other) }
                onRefused()
            },
            request = {
                api.send<EditionClaimUpdate, OkStatusDto>(
                    "/api/entities/update-claim",
                    method = "PUT",
                    body = EditionClaimUpdate(uri = claimUri, property = WikidataProperty.DIFFERENT_FROM, newValue = ClaimLiteral.Text(other)),
                )
            },
            stillThere = { store.edition(subject.uri) != null },
        )
    }

    /** How many copies of [uri] this account can see, or `null` when the call fails. */
    suspend fun copyCount(uri: String): Int? =
        quietly { api.get<ItemsTotalDto>("/api/items/by-entities", "uris" to uri, "limit" to "1").total }

    /**
     * Records the open merge tasks on each edition of the work they would take away, whoever reported them. An answer
     * is the whole truth for the uris asked, so a closed task takes its tag away; a failed call changes nothing.
     *
     * Once a day, on a rhythm of its own: a call that failed, or a screen left before the last answer, has the tasks
     * asked for again at the next visit, without the editions.
     */
    suspend fun refreshPendingReports(workUri: String, now: Long = System.currentTimeMillis()) {
        if (!EditionsFreshness.isStale(store.reportsRefreshedAt(workUri), now)) return
        val uriByMergeUri: Map<String, String> = store.editionsOfWork(workUri)
            .mapNotNull { edition -> EditionFacts.of(edition).mergeUri?.let { it to edition.uri } }
            .toMap()
        var allRead: Boolean = true
        for (batch in uriByMergeUri.keys.sorted().chunked(50)) {
            val tasks = quietly {
                api.get<MergeTasksDto>("/api/tasks/by-uris", "uris" to batch.joinToString("|"), "type" to "merge").tasks
            }
            if (tasks == null) {
                allRead = false
                continue
            }
            val targets: Map<String, List<String>> = batch.associate { mergeUri ->
                val open = tasks[mergeUri].orEmpty().filter { it.state == null && (it.type ?: "merge") == "merge" }
                uriByMergeUri.getValue(mergeUri) to open.map { it.suggestionUri }
            }
            val changed: List<String> = targets.keys.filter { store.edition(it)?.pendingMergeTargetUris != targets[it] }
            if (changed.isNotEmpty()) {
                store.update(changed) { it.copy(pendingMergeTargetUris = targets[it.uri].orEmpty()) }
            }
        }
        if (allRead) store.setReportsRefreshedAt(workUri, now)
    }

    private suspend fun <T> quietly(call: suspend () -> T): T? = try {
        call()
    } catch (_: NetworkError) {
        null
    }
}
