package studio.lunabee.nouveaurecit.data

import kotlinx.coroutines.flow.Flow
import studio.lunabee.nouveaurecit.data.book.EditionsFreshness
import studio.lunabee.nouveaurecit.data.creation.EditionEdit
import studio.lunabee.nouveaurecit.data.creation.EditionPropertyCatalogue
import studio.lunabee.nouveaurecit.data.creation.EditionStoreUpdate
import studio.lunabee.nouveaurecit.data.creation.EntityEdit
import studio.lunabee.nouveaurecit.data.creation.WorkProperties
import studio.lunabee.nouveaurecit.data.db.AuthorEntity
import studio.lunabee.nouveaurecit.data.db.EditionEntity
import studio.lunabee.nouveaurecit.data.db.EditionWorkCrossRef
import studio.lunabee.nouveaurecit.data.db.EntityDao
import studio.lunabee.nouveaurecit.data.db.WorkAuthorCrossRef
import studio.lunabee.nouveaurecit.data.db.WorkEntity
import studio.lunabee.nouveaurecit.data.db.WpExtractEntity
import studio.lunabee.nouveaurecit.data.model.Merges
import studio.lunabee.nouveaurecit.data.model.displayName
import studio.lunabee.nouveaurecit.network.ApiService
import studio.lunabee.nouveaurecit.network.NetworkError
import studio.lunabee.nouveaurecit.network.dto.AuthorWorksDto
import studio.lunabee.nouveaurecit.network.dto.EditableEditionsDto
import studio.lunabee.nouveaurecit.network.dto.EntityResultDto
import studio.lunabee.nouveaurecit.network.dto.EntityResultsDto
import studio.lunabee.nouveaurecit.network.dto.ExtractDto
import studio.lunabee.nouveaurecit.network.dto.SummariesDto
import studio.lunabee.nouveaurecit.network.dto.SummaryDto
import studio.lunabee.nouveaurecit.network.dto.WikidataProperty
import studio.lunabee.nouveaurecit.network.dto.WorkEditionsDto

/**
 * `EntityModel` and `ModelContext+Entities` (feature 0030): authors, works and editions enter the
 * store through one place, which looks the uri up, merges in place and unions the relationships —
 * so a work under two authors keeps both, and asking twice adds nothing.
 */
class EntityRepository(
    private val api: ApiService,
    private val dao: EntityDao,
) {
    fun observeEdition(uri: String): Flow<EditionEntity?> = dao.observeEdition(uri)

    fun observeWork(uri: String): Flow<WorkEntity?> = dao.observeWork(uri)

    fun observeAuthor(uri: String): Flow<AuthorEntity?> = dao.observeAuthor(uri)

    fun observeExtract(uri: String): Flow<WpExtractEntity?> = dao.observeExtract(uri)

    val entities: EntityDao get() = dao

    /** `/api/entities/by-uris`, 50 uris at a time. Keys may be canonical uris — iterate the values. */
    suspend fun fetchEntities(uris: List<String>, autocreate: Boolean = false): List<EntityResultDto> {
        if (uris.isEmpty()) return emptyList()
        return uris.distinct().chunked(50).flatMap { batch ->
            val query: MutableList<Pair<String, String>> = mutableListOf(
                "uris" to batch.joinToString("|"),
                "attributes" to "info|labels|descriptions|claims|image",
                "lang" to ContentLanguage.preferred,
            )
            if (autocreate) query += "autocreate" to "true"
            api.get<EntityResultsDto>("/api/entities/by-uris", *query.toTypedArray()).entities.values
        }
    }

    suspend fun upsertAuthors(dtos: List<EntityResultDto>): List<AuthorEntity> {
        val existing: Map<String, AuthorEntity> = dao.authors(dtos.map { it.uri }).associateBy { it.uri }
        val merged: List<AuthorEntity> = dtos.map { Merges.author(existing[it.uri], it) }
        dao.upsertAuthors(merged)
        return merged
    }

    suspend fun upsertWork(dto: EntityResultDto, authorUris: List<String>): WorkEntity {
        val merged: WorkEntity = Merges.work(dao.work(dto.uri), dto)
        dao.upsertWorks(listOf(merged))
        dao.linkWorkAuthors(authorUris.map { WorkAuthorCrossRef(dto.uri, it) })
        return merged
    }

    suspend fun upsertEdition(dto: EntityResultDto, workUris: List<String>): EditionEntity {
        val merged: EditionEntity = Merges.edition(dao.edition(dto.uri), dto)
        dao.upsertEditions(listOf(merged))
        linkEdition(dto.uri, workUris)
        return merged
    }

    suspend fun linkEdition(editionUri: String, workUris: List<String>) {
        dao.linkEditionWorks(workUris.map { EditionWorkCrossRef(editionUri, it) })
    }

    suspend fun getOrFetchAuthors(uris: List<String>): List<AuthorEntity> {
        // A nameless author is fetched again: the cache alone would keep it nameless for good.
        val local: List<AuthorEntity> = dao.authors(uris).filter { it.name.isNotEmpty() }
        val missing: List<String> = uris - local.map { it.uri }.toSet()
        return local + upsertAuthors(fetchEntities(missing))
    }

    /**
     * Authors fetched again even when cached, 50 at a time. A name stored before `EntityLabel` read
     * the `mul` label is a wrong language rather than an empty one (« Виктор Гюго » for `wd:Q535`),
     * so only a fetch tells it apart.
     */
    suspend fun refreshAuthors(uris: List<String>): List<AuthorEntity> = upsertAuthors(fetchEntities(uris))

    suspend fun getOrFetchWorks(uris: List<String>): List<WorkEntity> {
        val local: List<WorkEntity> = dao.works(uris)
        val missing: List<String> = uris - local.map { it.uri }.toSet()
        val fetched: List<WorkEntity> = fetchEntities(missing).map { dto -> upsertWorkWithAuthors(dto) }
        return local + fetched
    }

    suspend fun getOrFetchEditions(uris: List<String>): List<EditionEntity> {
        val local: List<EditionEntity> = dao.editions(uris)
        val missing: List<String> = uris - local.map { it.uri }.toSet()
        val fetched: List<EditionEntity> = fetchEntities(missing).map { dto ->
            upsertEdition(dto, resolveEditionWorks(dto))
        }
        return local + fetched
    }

    suspend fun refreshAuthor(uri: String): AuthorEntity? =
        fetchEntities(listOf(uri)).firstOrNull()?.let { upsertAuthors(listOf(it)).first() } ?: dao.author(uri)

    suspend fun refreshWork(uri: String): WorkEntity? =
        fetchEntities(listOf(uri)).firstOrNull()?.let { upsertWorkWithAuthors(it) } ?: dao.work(uri)

    suspend fun refreshEdition(uri: String, autocreate: Boolean = false): EditionEntity? =
        fetchEntities(listOf(uri), autocreate).firstOrNull()?.let { upsertEdition(it, resolveEditionWorks(it)) } ?: dao.edition(uri)

    /** `/api/entities/author-works`, then the works themselves, linked to the author. */
    suspend fun syncAuthorWorks(authorUri: String): List<WorkEntity> {
        val response: AuthorWorksDto = api.get("/api/entities/author-works", "uri" to authorUri, "refresh" to "false")
        val works: List<WorkEntity> = getOrFetchWorks(response.works.map { it.uri })
        dao.linkWorkAuthors(works.map { WorkAuthorCrossRef(it.uri, authorUri) })
        return works
    }

    /** `/api/entities/reverse-claims?property=wdt:P629` — the edition uris of a work, without fetching them. */
    suspend fun editionUris(workUri: String): List<String> {
        val response: WorkEditionsDto = api.get(
            "/api/entities/reverse-claims",
            "property" to WikidataProperty.EDITION_OF,
            "value" to workUri,
            "refresh" to "false",
        )
        return response.uris
    }

    /**
     * The editions of a work, 50 at a time, each batch written as it lands — so « Éditions » fills as it goes rather
     * than after the last of 7 742 (iOS feature 0058). Those the work does not list yet come first; those it lists are
     * read again once a day only ([EditionsFreshness]). One inventaire.io no longer names is detached from the work,
     * not deleted: copies and lists may still point at it. A failed call keeps the batches before it.
     *
     * An edition that leaves the store meanwhile, merged into another, is not brought back by an answer asked before.
     */
    suspend fun syncWorkEditions(workUri: String, now: Long = System.currentTimeMillis()) {
        val uris: List<String> = editionUris(workUri)
        val isStale: Boolean = EditionsFreshness.isStale(dao.work(workUri)?.editionsRefreshedAt, now)
        val listedHere: Set<String> = dao.editionsOfWork(workUri).map { it.uri }.toSet()
        val (listed: List<String>, missing: List<String>) = uris.partition { it in listedHere }
        // Held through a copy or another work: shown at once, read again below.
        // Chunked: SQLite before 3.32 takes 999 arguments at most, and a work can have thousands of editions.
        val heldElsewhere: List<String> = missing.chunked(500).flatMap { batch ->
            dao.editions(batch).map { it.uri }.also { linkEditionsTo(workUri, it) }
        }
        val heldAtStart: Set<String> = listedHere + heldElsewhere

        val known: MutableSet<String> = uris.toMutableSet()
        (if (isStale) missing + listed else missing).chunked(50).forEach { batch ->
            val dtos: List<EntityResultDto> = fetchEntities(batch).distinctBy { it.uri }
            upsertEditionsOf(workUri, dtos, heldAtStart)
            known += dtos.map { it.uri }
        }

        (listedHere - known).chunked(500).forEach { batch -> dao.unlinkWorkEditions(workUri, batch) }
        namePublishersAndCollections(workUri)
        if (isStale) dao.setEditionsRefreshedAt(workUri, now)
    }

    /**
     * Every work an edition names is linked, without fetching the ones the store lacks: that would multiply the calls,
     * and the links alone tell an edition of one work from one that gathers several. One of [heldAtStart] the store no
     * longer holds is skipped.
     */
    private suspend fun upsertEditionsOf(workUri: String, dtos: List<EntityResultDto>, heldAtStart: Set<String>) {
        val held: Map<String, EditionEntity> = dao.editions(dtos.map { it.uri }).associateBy { it.uri }
        val current: List<EntityResultDto> = dtos.filter { it.uri in held || it.uri !in heldAtStart }
        dao.upsertEditions(current.map { Merges.edition(held[it.uri], it) })
        dao.linkEditionWorks(
            current.flatMap { dto ->
                (dto.claimStrings(WikidataProperty.EDITION_OF) + workUri).distinct().map { EditionWorkCrossRef(dto.uri, it) }
            },
        )
    }

    /** The publishers' and collections' names the work's editions lack. One that does not come is asked for next time. */
    private suspend fun namePublishersAndCollections(workUri: String) {
        val unnamed: List<String> = dao.editionsOfWork(workUri)
            .flatMap { listOfNotNull(it.publisherUri.takeIf { _ -> it.publisherName == null }, it.collectionUri.takeIf { _ -> it.collectionName == null }) }
            .distinct()
        if (unnamed.isEmpty()) return
        val names: Map<String, String> = unnamed.chunked(50).map { fetchNames(it) }.fold(emptyMap()) { all, batch -> all + batch }
        val named: List<EditionEntity> = dao.editionsOfWork(workUri).mapNotNull { edition ->
            edition.copy(
                publisherName = edition.publisherName ?: names[edition.publisherUri],
                collectionName = edition.collectionName ?: names[edition.collectionUri],
            ).takeIf { it != edition }
        }
        if (named.isNotEmpty()) dao.upsertEditions(named)
    }

    /** By the uri asked, which may redirect to the entity that answers. */
    private suspend fun fetchNames(uris: List<String>): Map<String, String> {
        val response: EditableEditionsDto = try {
            api.get(
                "/api/entities/by-uris",
                "uris" to uris.joinToString("|"),
                "attributes" to "info|labels|claims",
                "lang" to ContentLanguage.preferred,
            )
        } catch (_: NetworkError) {
            return emptyMap()
        }
        val names: Map<String, String> = response.entities.values.mapNotNull { dto -> dto.displayName?.let { dto.uri to it } }.toMap()
        return uris.mapNotNull { uri -> names[response.redirects?.get(uri) ?: uri]?.let { uri to it } }.toMap()
    }

    private suspend fun linkEditionsTo(workUri: String, editionUris: Collection<String>) {
        dao.linkEditionWorks(editionUris.map { EditionWorkCrossRef(it, workUri) })
    }

    /**
     * The Wikipedia extract, in the phone's language, French otherwise (iOS feature 0063). For each language, the
     * summary inventaire.io has first, then the Wikipedia article. One already stored is never fetched again.
     */
    suspend fun syncExtract(uri: String) {
        if (dao.extract(uri)?.content?.isNotEmpty() == true) return
        val extract: ExtractDto = fetchExtract(uri) ?: return
        dao.upsertExtract(WpExtractEntity(uri, extract.extract, extract.url))
    }

    private suspend fun fetchExtract(uri: String): ExtractDto? {
        val languages: List<String> = listOf(ContentLanguage.preferred, "fr").distinct()
        val summaries: List<SummaryDto> = runCatching {
            api.get<SummariesDto>("/api/data/summaries", "uri" to uri, "langs" to languages.joinToString("|"), "refresh" to "false")
        }.getOrNull()?.summaries ?: return null
        return languages.firstNotNullOfOrNull { language ->
            val summary: SummaryDto? = summaries.firstOrNull { it.key == WikidataProperty.SUMMARY && it.lang == language }
            if (summary != null) return@firstNotNullOfOrNull ExtractDto(summary.text.orEmpty(), summary.link.orEmpty())
            val title: String = summaries.firstOrNull { it.key == "${language}wiki" }?.sitelink?.title ?: return@firstNotNullOfOrNull null
            runCatching { api.get<ExtractDto>("/api/data/wp-extract", "lang" to language, "title" to title) }.getOrNull()
        }
    }

    suspend fun setPreferredEdition(workUri: String, editionUri: String) = dao.setPreferredEdition(workUri, editionUri)

    /**
     * `EditEditionFlowView.show(_:since:)` (iOS feature 0049): writes into the store what a save of
     * « Modifier l'édition » landed between [before] and [after], so the book screen shows it at once.
     * [editionUri] is the uri the store keeps the edition under — `isbn:…` for one opened from its ISBN,
     * where the edit holds the canonical `inv:…`.
     *
     * The edition's own claims are written directly ([EditionStoreUpdate]). Its works are read again when
     * they moved: the works an edition points at live in other entities than the one the form changed.
     * Links the save took away are taken away here too — a refresh only ever adds them.
     */
    suspend fun applyEditionEdit(editionUri: String, after: EditionEdit, before: EditionEdit) {
        val existing: EditionEntity? = dao.edition(editionUri)
        existing?.let { EditionStoreUpdate.edition(it, after.original, before.original) }?.let { dao.upsertEditions(listOf(it)) }

        val worksMoved: Boolean = after.original.workUris.toSet() != before.original.workUris.toSet()
        if (!worksMoved) return

        val works: List<WorkEntity> = after.original.workUris.mapNotNull { uri -> runCatching { refreshWork(uri) }.getOrNull() }
        if (existing == null) return
        val detached: List<String> = before.original.workUris.filter { it !in after.original.workUris }
        if (detached.isNotEmpty()) dao.unlinkEditionWorks(editionUri, detached)
        linkEdition(editionUri, works.map { it.uri })
    }

    /**
     * `EditEditionFlowView.show(_:)` (iOS feature 0057): reads again a work or a person « Modifier
     * l'œuvre » or « Modifier l'auteur·ice » saved, so the book screen shows what inventaire.io now holds —
     * a work's title and authors, a person's name. Authors the save took away from a work are unlinked: a
     * refresh only ever adds them.
     */
    suspend fun applyEntityEdit(after: EntityEdit, before: EntityEdit) {
        when (after.catalogue) {
            EditionPropertyCatalogue.Work -> {
                refreshWork(after.uri)
                val kept: Set<String> = after.original.entities(WorkProperties.Author).mapNotNull { it.uri }.toSet()
                val dropped: List<String> = before.original.entities(WorkProperties.Author).mapNotNull { it.uri }.filter { it !in kept }
                if (dropped.isNotEmpty()) dao.unlinkWorkAuthors(after.uri, dropped)
            }
            EditionPropertyCatalogue.Human -> refreshAuthor(after.uri)
            EditionPropertyCatalogue.Edition -> Unit
        }
    }

    private suspend fun upsertWorkWithAuthors(dto: EntityResultDto): WorkEntity {
        val authorUris: List<String> = dto.claimStrings(WikidataProperty.AUTHOR)
        runCatching { getOrFetchAuthors(authorUris) }
        val known: Set<String> = dao.authors(authorUris).map { it.uri }.toSet()
        return upsertWork(dto, authorUris.filter { it in known })
    }

    private suspend fun resolveEditionWorks(dto: EntityResultDto): List<String> {
        val workUris: List<String> = dto.claimStrings(WikidataProperty.EDITION_OF)
        if (workUris.isEmpty()) return emptyList()
        return runCatching { getOrFetchWorks(workUris).map { it.uri } }.getOrDefault(emptyList())
    }

    /**
     * `by-uris` for `WorkEditionResolver`: the raw DTOs of a work's editions, keyed as the server
     * keyed them, with `attributes=info|labels|claims|image` (`info` carries `originalLang`).
     * Nothing is written to the store — ranking 127 editions must not persist 127 editions.
     */
    suspend fun fetchEditionCandidates(uris: List<String>): Map<String, EntityResultDto> {
        if (uris.isEmpty()) return emptyMap()
        val result: MutableMap<String, EntityResultDto> = linkedMapOf()
        uris.distinct().chunked(50).forEach { batch ->
            val response: EntityResultsDto = api.get(
                "/api/entities/by-uris",
                "uris" to batch.joinToString("|"),
                "attributes" to "info|labels|claims|image",
                "lang" to ContentLanguage.preferred,
            )
            response.entities.forEach { (key, value) -> result.putIfAbsent(key, value) }
        }
        return result
    }
}
