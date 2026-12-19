package studio.lunabee.nouveaurecit.data.creation

/**
 * The `/api/search` types the pickers of « Modifier l'édition », « Modifier l'œuvre », « Modifier
 * l'auteur·ice » and « Nouveau livre » search (`SearchResultType` on iOS, restricted to what those forms
 * name). Kept apart from `SearchResult.Type`, which is the Recherche tab's — works and people, each with
 * a screen to open. [raw] is the singular `types=` value inventaire.io has asked for since December 2026 —
 * the plurals draw a deprecation warning.
 */
enum class EntitySearchType(val raw: String) {
    Works("work"),
    Humans("human"),
    Publishers("publisher"),
    Collections("collection"),
    Languages("language"),
    Series("serie"),
    Genres("genre"),
    Movements("movement"),
}

/** One entity a picker's search found: what the row draws, and the uri a claim names it by. */
data class EntitySearchHit(
    val uri: String,
    val label: String,
    /** What tells it apart from a namesake. */
    val description: String? = null,
    /** Absolute, ready for Coil. */
    val image: String? = null,
)
