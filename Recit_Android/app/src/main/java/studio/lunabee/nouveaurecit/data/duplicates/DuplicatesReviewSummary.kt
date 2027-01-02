package studio.lunabee.nouveaurecit.data.duplicates

/** What a review did, said once on the way back to « Éditions ». A pair declared different is not counted. */
data class DuplicatesReviewSummary(val merged: Int = 0, val reported: Int = 0) {
    fun recording(outcome: MergeOutcome): DuplicatesReviewSummary = when (outcome) {
        MergeOutcome.Merged -> copy(merged = merged + 1)
        MergeOutcome.Reported -> copy(reported = reported + 1)
    }
}
