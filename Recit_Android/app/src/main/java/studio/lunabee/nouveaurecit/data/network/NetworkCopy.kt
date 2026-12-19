package studio.lunabee.nouveaurecit.data.network

/**
 * `NetworkCopy`: a copy of a work in a friend's inventory, as the score reads it. An edition of several works
 * makes one per work. [created] is in epoch milliseconds, as the store keeps it.
 */
data class NetworkCopy(val workUri: String, val ownerId: String, val created: Double)
