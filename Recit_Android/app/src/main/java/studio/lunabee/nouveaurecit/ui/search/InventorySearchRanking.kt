package studio.lunabee.nouveaurecit.ui.search

import studio.lunabee.nouveaurecit.data.db.ItemRow

/**
 * `Model/SearchResult/InventorySearchRanking.swift`: the local matches of the unified search, over
 * my copies and my friends', mine first and newest first within each group. The `searchIndex` is
 * already folded at sync; the query is folded here, so « emile zola » finds « Émile Zola ».
 */
object InventorySearchRanking {
    data class Candidate(val id: String, val searchIndex: String, val isMine: Boolean, val created: Double)

    /** How many matches the section shows before « Tout voir ». */
    const val DISPLAY_LIMIT: Int = 3

    /** No cap — what « Tout voir » asks for, from this same function so both orders agree. */
    const val NO_LIMIT: Int = Int.MAX_VALUE

    /** An empty query matches nothing rather than everything. */
    fun rank(candidates: List<Candidate>, query: String, limit: Int = DISPLAY_LIMIT): LocalSearchMatches<Candidate> =
        LocalSearchMatches.matching(query, limit) { folded ->
            candidates
                .filter { it.searchIndex.contains(folded) }
                .sortedWith(compareByDescending<Candidate> { it.isMine }.thenByDescending { it.created })
        }

    fun rankItems(items: List<ItemRow>, query: String, ownerId: String, limit: Int = DISPLAY_LIMIT): LocalSearchMatches<ItemRow> {
        val byId: Map<String, ItemRow> = items.associateBy { it.item.id }
        return rank(
            candidates = byId.values.map { Candidate(it.item.id, it.item.searchIndex, it.item.ownerId == ownerId, it.item.created) },
            query = query,
            limit = limit,
        ).map { byId.getValue(it.id) }
    }
}
