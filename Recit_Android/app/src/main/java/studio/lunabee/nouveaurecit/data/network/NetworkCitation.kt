package studio.lunabee.nouveaurecit.data.network

/**
 * `NetworkCitation`: a work in a list of my network, as the score reads it — the list, who made it, and when the
 * work was added to it, in epoch milliseconds.
 */
data class NetworkCitation(val workUri: String, val listId: String, val creatorId: String, val created: Double)
