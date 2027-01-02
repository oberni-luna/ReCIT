package studio.lunabee.nouveaurecit.data

import kotlinx.coroutines.test.runTest
import mockwebserver3.MockResponse
import mockwebserver3.MockWebServer
import okhttp3.HttpUrl
import okhttp3.OkHttpClient
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Before
import org.junit.Rule
import org.junit.Test
import studio.lunabee.nouveaurecit.data.db.EntityDao
import studio.lunabee.nouveaurecit.data.db.WpExtractEntity
import studio.lunabee.nouveaurecit.network.ApiService
import java.lang.reflect.Proxy
import java.util.Locale

/** What goes on the wire from a phone in English: every request in its language, a summary in French when it has none. */
class ContentLanguageRequestsTest {
    @get:Rule
    val phone: PhoneLocaleRule = PhoneLocaleRule(Locale.UK)

    private lateinit var server: MockWebServer
    private lateinit var api: ApiService
    private var stored: WpExtractEntity? = null

    /** An empty store that keeps the extract written into it. */
    private val dao: EntityDao = Proxy.newProxyInstance(EntityDao::class.java.classLoader, arrayOf(EntityDao::class.java)) { _, method, arguments ->
        if (method.name == "upsertExtract") stored = arguments.first() as WpExtractEntity
        if (method.name == "extract") null else Unit
    } as EntityDao

    @Before
    fun setUp() {
        server = MockWebServer()
        server.start()
        val client: OkHttpClient = OkHttpClient.Builder()
            .addInterceptor { chain ->
                val redirected: HttpUrl = chain.request().url.newBuilder().scheme("http").host(server.hostName).port(server.port).build()
                chain.proceed(chain.request().newBuilder().url(redirected).build())
            }
            .build()
        api = ApiService(client)
    }

    @After
    fun tearDown() = server.close()

    private fun answer(body: String) = server.enqueue(MockResponse.Builder().body(body).build())

    private fun sent(): HttpUrl = server.takeRequest().url

    @Test
    fun entitiesAndSearchesAreAskedForInThePhonesLanguage() = runTest {
        answer("""{"entities":{}}""")
        EntityRepository(api, dao).fetchEntities(listOf("wd:Q535"))
        assertEquals("en", sent().queryParameter("lang"))

        answer("""{"entities":{}}""")
        EntityRepository(api, dao).fetchEditionCandidates(listOf("inv:1"))
        assertEquals("en", sent().queryParameter("lang"))

        answer("""{"results":[]}""")
        SearchRepository(api).search("hugo")
        assertEquals("en", sent().queryParameter("lang"))
    }

    @Test
    fun theSummaryInThePhonesLanguageIsPreferredToTheFrenchOne() = runTest {
        answer(
            """{"summaries":[{"key":"frwiki","sitelink":{"title":"Victor Hugo"}},""" +
                """{"key":"enwiki","sitelink":{"title":"Victor Hugo (en)"}}]}""",
        )
        answer("""{"extract":"A French writer.","url":"https://en.wikipedia.org"}""")

        EntityRepository(api, dao).syncExtract("wd:Q535")

        assertEquals("en|fr", sent().queryParameter("langs"))
        val article: HttpUrl = sent()
        assertEquals("en", article.queryParameter("lang"))
        assertEquals("Victor Hugo (en)", article.queryParameter("title"))
        assertEquals("A French writer.", stored?.content)
    }

    @Test
    fun withoutOneInThePhonesLanguageTheFrenchSummaryIsRead() = runTest {
        answer("""{"summaries":[{"key":"frwiki","sitelink":{"title":"Victor Hugo"}}]}""")
        answer("""{"extract":"Un écrivain.","url":"https://fr.wikipedia.org"}""")

        EntityRepository(api, dao).syncExtract("wd:Q535")

        sent()
        assertEquals("fr", sent().queryParameter("lang"))
        assertEquals("Un écrivain.", stored?.content)
    }
}
