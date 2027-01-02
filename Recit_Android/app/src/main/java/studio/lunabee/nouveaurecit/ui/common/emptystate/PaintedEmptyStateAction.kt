package studio.lunabee.nouveaurecit.ui.common.emptystate

/** One way out of a painted empty state: its button's [title], what it does, and its tag for the end-to-end scenario. */
data class PaintedEmptyStateAction(val title: String, val testTag: String, val onClick: () -> Unit)
