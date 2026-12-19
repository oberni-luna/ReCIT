package studio.lunabee.nouveaurecit.data.lists

/**
 * `ListModel.creatorsPerRequest`: how « Dans mon réseau » asks `/api/lists/by-creators` for every reader's
 * lists — one request per batch of readers rather than one per profile. Ids are 32 characters: fifty of
 * them keep the address well under any server's limit. No reader, no request.
 */
object ListCreatorBatches {
    const val PER_REQUEST: Int = 50

    fun of(creatorIds: List<String>): List<Set<String>> = creatorIds.distinct().chunked(PER_REQUEST).map { it.toSet() }
}
