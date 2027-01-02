package studio.lunabee.nouveaurecit.ui.common

/**
 * One word of [CapsuleTabs]: what it shows, and what a screen reader says instead (« Inventaire, 540 éléments »).
 * With [hasDot], an [UnreadDot] follows the word, and [description] says it.
 */
data class CapsuleTab(val label: String, val description: String = label, val hasDot: Boolean = false)
