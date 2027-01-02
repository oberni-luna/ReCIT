package studio.lunabee.nouveaurecit.data

import kotlinx.coroutines.test.runTest
import mockwebserver3.Dispatcher
import mockwebserver3.MockResponse
import mockwebserver3.MockWebServer
import mockwebserver3.RecordedRequest
import okhttp3.HttpUrl
import okhttp3.OkHttpClient
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test
import studio.lunabee.nouveaurecit.data.db.EditionEntity
import studio.lunabee.nouveaurecit.data.db.EditionWorkCrossRef
import studio.lunabee.nouveaurecit.data.db.EntityDao
import studio.lunabee.nouveaurecit.data.db.WorkEntity
import studio.lunabee.nouveaurecit.network.ApiService
import java.lang.reflect.Proxy
import java.util.Locale
import java.util.concurrent.CopyOnWriteArrayList

/** `EditionBibliographicClaimsTests/refreshWorkEditions`: what « Éditions » reads again, names and detaches. */
class WorkEditionsSyncTest {
    private val editions: MutableMap<String, EditionEntity> = linkedMapOf()
    private val links: MutableSet<EditionWorkCrossRef> = linkedSetOf()
    private var work: WorkEntity = WorkEntity(uri = WORK, title = "Le Comte de Monte-Cristo")

    /** The part of the store the sync touches, in memory; anything else fails the test. */
    @Suppress("UNCHECKED_CAST")
    private val dao: EntityDao = Proxy.newProxyInstance(EntityDao::class.java.classLoader, arrayOf(EntityDao::class.java)) { _, method, arguments ->
        when (method.name) {
            "work" -> work
            "works" -> listOf(work)
            "edition" -> editions[arguments[0]]
            "editions" -> (arguments[0] as List<String>).mapNotNull { editions[it] }
            "editionsOfWork" -> links.filter { it.workUri == arguments[0] }.mapNotNull { editions[it.editionUri] }
            "upsertEditions" -> (arguments[0] as List<EditionEntity>).forEach { editions[it.uri] = it }
            "linkEditionWorks" -> links += arguments[0] as List<EditionWorkCrossRef>
            "unlinkWorkEditions" -> links.removeAll { it.workUri == arguments[0] && it.editionUri in arguments[1] as List<String> }.let { }
            "setEditionsRefreshedAt" -> work = work.copy(editionsRefreshedAt = arguments[1] as Long)
            else -> error("Unexpected ${method.name}")
        }
    } as EntityDao

    /** What happens while the editions asked for are on their way. */
    private var onEditionsAsked: () -> Unit = {}
    private val languages: MutableList<String?> = CopyOnWriteArrayList()
    private val fetched: MutableList<String> = mutableListOf()
    private lateinit var server: MockWebServer
    private lateinit var repository: EntityRepository

    @Before
    fun setUp() {
        server = MockWebServer()
        server.dispatcher = object : Dispatcher() {
            override fun dispatch(request: RecordedRequest): MockResponse = MockResponse.Builder().body(answer(request.url)).build()
        }
        server.start()
        val client: OkHttpClient = OkHttpClient.Builder()
            .addInterceptor { chain ->
                val redirected: HttpUrl = chain.request().url.newBuilder().scheme("http").host(server.hostName).port(server.port).build()
                chain.proceed(chain.request().newBuilder().url(redirected).build())
            }
            .build()
        repository = EntityRepository(ApiService(client), dao)
    }

    @After
    fun tearDown() = server.close()

    private fun answer(url: HttpUrl): String {
        if (url.encodedPath == "/api/entities/reverse-claims") return """{"uris":["inv:E1","inv:E3"]}"""
        val uris: List<String> = url.queryParameter("uris").orEmpty().split("|")
        languages += url.queryParameter("lang")
        if (uris == listOf("inv:MERGED")) return """{"entities":{"inv:E1":{"uri":"inv:E1","claims":{"wdt:P629":["$WORK"]}}},"redirects":{"inv:MERGED":"inv:E1"}}"""
        if (uris == listOf("wd:G")) return """{"entities":{"wd:G2":{"uri":"wd:G2","labels":{"fr":"Gallimard"}}},"redirects":{"wd:G":"wd:G2"}}"""
        fetched += uris
        onEditionsAsked()
        val entities: String = uris.joinToString(",") { uri ->
            """"$uri":{"uri":"$uri","type":"edition","claims":{"wdt:P123":["wd:G"],"wdt:P212":["978-2-07-036822-8"],"wdt:P629":["$WORK","wd:W2"]}}"""
        }
        return """{"entities":{$entities}}"""
    }

    private fun hold(vararg uris: String) = uris.forEach { uri ->
        editions[uri] = EditionEntity(uri = uri, title = uri)
        links += EditionWorkCrossRef(uri, WORK)
    }

    @Test
    fun everyEditionIsReadAgainNamedAndTheOneNoLongerListedDetached() = runTest {
        hold("inv:E1", "inv:E2")

        repository.syncWorkEditions(WORK, now = NOW)

        assertEquals(listOf("inv:E3", "inv:E1"), fetched)
        assertEquals("978-2-07-036822-8", editions["inv:E1"]?.isbn)
        assertEquals("Gallimard", editions["inv:E1"]?.publisherName)
        assertEquals(setOf("inv:E1", "inv:E3"), links.filter { it.workUri == WORK }.map { it.editionUri }.toSet())
        assertTrue(EditionWorkCrossRef("inv:E1", "wd:W2") in links)
        assertTrue("inv:E2" in editions)
        assertEquals(NOW, work.editionsRefreshedAt)
    }

    @Test
    fun withinADayOnlyTheEditionsNotListedYetAreRead() = runTest {
        hold("inv:E1")
        work = work.copy(editionsRefreshedAt = NOW - 1)

        repository.syncWorkEditions(WORK, now = NOW)

        assertEquals(listOf("inv:E3"), fetched)
        assertEquals(NOW - 1, work.editionsRefreshedAt)
    }

    @Test
    fun anEditionMergedWhileItWasReadAgainStaysGone() = runTest {
        hold("inv:E1", "inv:E3")
        onEditionsAsked = {
            editions -= "inv:E3"
            links.removeAll { it.editionUri == "inv:E3" }
        }

        repository.syncWorkEditions(WORK, now = NOW)

        assertEquals(setOf("inv:E1"), editions.keys)
        assertEquals(setOf("inv:E1"), links.map { it.editionUri }.toSet())
    }

    @Test
    fun aMergedEditionIsReadAsTheOneItWasMergedInto() = runTest {
        assertEquals("inv:E1", repository.refreshEdition("inv:MERGED")?.uri)
        assertEquals(setOf("inv:E1"), editions.keys)
    }

    @Test
    fun publishersAreNamedInThePhonesLanguage() = runTest {
        hold("inv:E1")
        val phone: Locale = Locale.getDefault()
        Locale.setDefault(Locale.ENGLISH)
        try {
            repository.syncWorkEditions(WORK, now = NOW)
        } finally {
            Locale.setDefault(phone)
        }
        // The editions, then the publisher.
        assertEquals(listOf("en", "en"), languages.toList())
    }

    private companion object {
        const val WORK: String = "wd:W1"
        const val NOW: Long = 1_000_000_000_000
    }
}
