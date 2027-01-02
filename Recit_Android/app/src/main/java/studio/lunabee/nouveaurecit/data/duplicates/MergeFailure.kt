package studio.lunabee.nouveaurecit.data.duplicates

import androidx.annotation.StringRes
import studio.lunabee.nouveaurecit.R
import studio.lunabee.nouveaurecit.network.NetworkError

/** Why inventaire.io refused a merge, one case per message of its `400` (`merge.ts`, `merge_validation.ts`). */
enum class MergeFailure(@StringRes val message: Int) {
    DifferentIsbns(R.string.duplicates_merge_error_different_isbns),
    ConflictingProperties(R.string.duplicates_merge_error_conflicting_properties),

    /** One of the two cites the other, `wdt:P1889` included. */
    RelatedEntities(R.string.duplicates_merge_error_related),
    AlreadyRedirected(R.string.duplicates_merge_error_already_merged),
    Refused(R.string.duplicates_merge_error_refused),
    ;

    companion object {
        /** The refusal [error] stands for, or `null`: a `401` is a session gone, and a dropped network is no answer. */
        fun from(error: Throwable): MergeFailure? {
            val status: NetworkError.BadStatus = (error as? NetworkError.BadStatus)?.takeIf { it.code == 400 } ?: return null
            return when {
                "different ISBNs" in status.body -> DifferentIsbns
                "conflicting properties" in status.body -> ConflictingProperties
                "referring to one an" in status.body -> RelatedEntities
                "already a redirection" in status.body -> AlreadyRedirected
                else -> Refused
            }
        }
    }
}
