package studio.lunabee.nouveaurecit.data.duplicates

import studio.lunabee.nouveaurecit.network.dto.MergeResponseDto

/** What inventaire.io did with a merge it accepted. */
enum class MergeOutcome {
    /** The edition merged is now a redirection to the one kept. */
    Merged,

    /** inventaire.io's team will decide. */
    Reported,
    ;

    companion object {
        /** `null` for an answer that says neither. */
        fun of(response: MergeResponseDto): MergeOutcome? = when {
            !response.ok -> null
            response.taskId.isNullOrEmpty() -> Merged
            else -> Reported
        }
    }
}
