package studio.lunabee.nouveaurecit.data.duplicates

import studio.lunabee.nouveaurecit.data.db.EditionEntity

/** `EditionDuplicatesStore` in memory: the editions of one work, and the folds asked for. */
class InMemoryEditionDuplicatesStore(vararg initial: EditionEntity) : EditionDuplicatesStore {
    private val editions: MutableMap<String, EditionEntity> = initial.associateBy { it.uri }.toMutableMap()
    private val reportsRefreshed: MutableMap<String, Long> = mutableMapOf()
    val folds: MutableList<Pair<String, String>> = mutableListOf()

    val all: List<EditionEntity> get() = editions.values.toList()

    fun add(added: List<EditionEntity>) = editions.putAll(added.associateBy { it.uri })

    override suspend fun edition(uri: String): EditionEntity? = editions[uri]

    override suspend fun editionsOfWork(workUri: String): List<EditionEntity> = all

    override suspend fun reportsRefreshedAt(workUri: String): Long? = reportsRefreshed[workUri]

    override suspend fun setReportsRefreshedAt(workUri: String, at: Long) {
        reportsRefreshed[workUri] = at
    }

    override suspend fun update(uris: Collection<String>, transform: (EditionEntity) -> EditionEntity) =
        uris.forEach { uri -> editions.computeIfPresent(uri) { _, edition -> transform(edition) } }

    override suspend fun fold(goneUri: String, keptUri: String) {
        folds += goneUri to keptUri
        editions.remove(goneUri)
    }
}
