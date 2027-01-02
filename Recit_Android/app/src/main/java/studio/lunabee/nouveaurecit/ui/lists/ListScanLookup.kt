package studio.lunabee.nouveaurecit.ui.lists

import kotlinx.coroutines.flow.first
import studio.lunabee.nouveaurecit.AppContainer
import studio.lunabee.nouveaurecit.data.db.EditionEntity
import studio.lunabee.nouveaurecit.data.db.WorkEntity
import studio.lunabee.nouveaurecit.data.scan.ScannedBook

/** What inventaire.io answered about a barcode the list's scanner read. */
internal sealed interface ListScanFinding {
    data class Found(val book: ScannedBook, val works: List<ListWorkOption>) : ListScanFinding

    /** No edition carries this ISBN. */
    data object UnknownEdition : ListScanFinding

    /** The edition is there without its works, which a list needs: most often their fetch failed. */
    data object MissingWorks : ListScanFinding
}

/** Asked with `autocreate`, as the batch scanner does: inventaire.io writes the editions its book-facts service knows. */
internal suspend fun findBookForList(container: AppContainer, code: String): ListScanFinding {
    val edition: EditionEntity = container.entities.refreshEdition("isbn:$code", autocreate = true)
        ?: return ListScanFinding.UnknownEdition
    val works: List<WorkEntity> = worksOf(container, edition.uri)
    if (works.isEmpty()) return ListScanFinding.MissingWorks
    val authors: List<String> = container.entities.entities.observeAuthorsOfWorks(works.map { it.uri }).first().map { it.name }.distinct()
    val book = ScannedBook(
        uri = edition.uri,
        title = edition.title,
        authors = authors.ifEmpty { edition.authorNames },
        coverImageUrl = edition.image,
        code = code,
    )
    return ListScanFinding.Found(book, works.map { ListWorkOption(it.uri, it.title) })
}
