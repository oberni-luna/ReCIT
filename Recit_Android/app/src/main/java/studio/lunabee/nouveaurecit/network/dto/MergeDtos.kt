package studio.lunabee.nouveaurecit.network.dto

import kotlinx.serialization.Serializable

/** The body of `PUT /api/entities/merge`: [from], the `inv:` edition that becomes a redirection, and [to], the one kept. */
@Serializable
data class EditionMergeRequest(val from: String, val to: String)

/** Its answer: `{ ok: true }`, with a [taskId] when the server filed a task for its team instead of merging. */
@Serializable
data class MergeResponseDto(val ok: Boolean, val taskId: String? = null)

/**
 * `GET /api/tasks/by-uris`: the tasks inventaire.io's team has on each uri asked, the entity that would disappear.
 * Every uri asked comes back, with an empty list when nothing waits on it.
 */
@Serializable
data class MergeTasksDto(val tasks: Map<String, List<MergeTaskDto>>)

/** A task with a [state] is closed. */
@Serializable
data class MergeTaskDto(
    val suggestionUri: String,
    val type: String? = null,
    val state: String? = null,
)

/** `GET /api/items/by-entities`, read for its count alone: the copies this account can see. */
@Serializable
data class ItemsTotalDto(val total: Int)
