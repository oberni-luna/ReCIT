package studio.lunabee.nouveaurecit.data.duplicates

/** A merge inventaire.io refused; the snackbar says [failure]. */
class MergeRefusedException(val failure: MergeFailure) : Exception(failure.name)
