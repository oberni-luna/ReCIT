package studio.lunabee.nouveaurecit.data.network

/** `NetworkPopularityEntry`: a work or an author as the network scores it. */
data class NetworkPopularityEntry(
    /** The work's or the author's uri. */
    val uri: String,
    /** The friends who hold it, the one who added it last first. */
    val holderIds: List<String>,
    /** One per friend holding the work; summed over their works for an author. */
    val copyCount: Int,
    /** One per network list citing the work; summed over their works for an author. */
    val listCount: Int,
    /** When its last copy or list element was added, in epoch milliseconds. */
    val latest: Double,
) {
    val score: Int get() = copyCount + listCount
}
