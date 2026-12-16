package com.marketbrief.adapters.news

import com.marketbrief.domain.DayWindow
import io.ktor.client.HttpClient
import io.ktor.client.engine.mock.MockEngine
import io.ktor.client.engine.mock.MockRequestHandleScope
import io.ktor.client.engine.mock.respond
import io.ktor.client.request.HttpRequestData
import io.ktor.client.request.HttpResponseData
import io.ktor.http.HttpHeaders
import io.ktor.http.HttpStatusCode
import io.ktor.http.headersOf
import io.ktor.utils.io.ByteChannel
import kotlinx.coroutines.delay
import java.time.LocalDate
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFailsWith
import kotlin.test.assertTrue
import kotlin.time.Duration.Companion.milliseconds
import kotlin.time.Duration.Companion.seconds

class PublisherArticleTextFetcherTest {
    @Test
    fun `fetches publisher article text before returning an Article`() {
        val articleText = List(12) { "The publisher reported a new market development with details for investors." }
            .joinToString(" ")
        val client = mockClient { request ->
            when (request.url.encodedPath) {
                "/feed" -> respond(
                    rss("https://93.184.216.34/article"),
                    headers = headersOf(HttpHeaders.ContentType, "application/rss+xml"),
                )

                "/article" -> respond(
                    "<html><main><article>${paragraphs(articleText)}</article></main></html>",
                    headers = headersOf(HttpHeaders.ContentType, "text/html"),
                )

                else -> respond("", HttpStatusCode.NotFound)
            }
        }

        val articles = RssNewsSource(client, listOf("https://feed.example/feed"))
            .fetch(DayWindow(LocalDate.of(2026, 11, 3)))

        assertEquals(1, articles.size)
        assertEquals("Example Publisher", articles.single().outlet)
        assertTrue(articles.single().body.contains("new market development"))
        assertTrue(articles.single().body.split(Regex("\\s+")).size >= 80)
    }

    @Test
    fun `does not return a headline or short teaser when publisher text is unavailable`() {
        val client = mockClient { request ->
            when (request.url.encodedPath) {
                "/feed" -> respond(rss("https://93.184.216.34/article"))

                "/article" -> respond(
                    "<html><article><h1>Headline only</h1><p>A short RSS-style teaser.</p></article></html>",
                    headers = headersOf(HttpHeaders.ContentType, "text/html"),
                )

                else -> respond("", HttpStatusCode.NotFound)
            }
        }

        val articles = RssNewsSource(client, listOf("https://feed.example/feed"))
            .fetch(DayWindow(LocalDate.of(2026, 11, 3)))

        assertTrue(articles.isEmpty())
    }

    @Test
    fun `extracts text from publisher article body data element`() {
        val articleText = List(12) { "The publisher reported a new market development with details for investors." }
            .joinToString(" ")
        val client = mockClient { request ->
            when (request.url.encodedPath) {
                "/feed" -> respond(rss("https://93.184.216.34/article"))

                "/article" -> respond(
                    "<html><div data-test=\"articleBody\">${paragraphs(articleText)}</div></html>",
                    headers = headersOf(HttpHeaders.ContentType, "text/html"),
                )

                else -> respond("", HttpStatusCode.NotFound)
            }
        }

        val articles = RssNewsSource(client, listOf("https://feed.example/feed"))
            .fetch(DayWindow(LocalDate.of(2026, 11, 3)))

        assertEquals(1, articles.size)
        assertTrue(articles.single().body.contains("new market development"))
    }

    @Test
    fun `extracts text from publisher content page section`() {
        val articleText = List(12) { "The publisher reported a new market development with details for investors." }
            .joinToString(" ")
        val client = mockClient { request ->
            when (request.url.encodedPath) {
                "/feed" -> respond(rss("https://93.184.216.34/article"))

                "/article" -> respond(
                    "<html><section class=\"content-page\"><p>$articleText</p></section></html>",
                    headers = headersOf(HttpHeaders.ContentType, "text/html"),
                )

                else -> respond("", HttpStatusCode.NotFound)
            }
        }

        val articles = RssNewsSource(client, listOf("https://feed.example/feed"))
            .fetch(DayWindow(LocalDate.of(2026, 11, 3)))

        assertEquals(1, articles.size)
        assertTrue(articles.single().body.contains("new market development"))
    }

    @Test
    fun `does not fetch loopback publisher URLs`() {
        val requestedPaths = mutableListOf<String>()
        val client = mockClient { request ->
            requestedPaths += request.url.encodedPath
            if (request.url.encodedPath == "/feed") {
                respond(rss("http://127.0.0.1/admin"))
            } else {
                respond("", HttpStatusCode.NotFound)
            }
        }

        val articles = RssNewsSource(client, listOf("https://feed.example/feed"))
            .fetch(DayWindow(LocalDate.of(2026, 11, 3)))

        assertTrue(articles.isEmpty())
        assertEquals(listOf("/feed"), requestedPaths)
    }

    @Test
    fun `does not follow publisher redirects`() {
        val requestedPaths = mutableListOf<String>()
        val client = mockClient { request ->
            requestedPaths += request.url.encodedPath
            if (request.url.encodedPath == "/feed") {
                respond(rss("https://93.184.216.34/article"))
            } else {
                respond("", HttpStatusCode.Found, headers = headersOf(HttpHeaders.Location, "http://127.0.0.1/admin"))
            }
        }

        val articles = RssNewsSource(client, listOf("https://feed.example/feed"))
            .fetch(DayWindow(LocalDate.of(2026, 11, 3)))

        assertTrue(articles.isEmpty())
        assertEquals(listOf("/feed", "/article"), requestedPaths)
    }

    @Test
    fun `rejects RSS documents with a doctype`() {
        val maliciousRss = """
            <!DOCTYPE rss [<!ENTITY secret SYSTEM "file:///etc/passwd">]>
            <rss><channel><item><title>&secret;</title><link>https://publisher.example/article</link>
            <pubDate>Tue, 03 Nov 2026 09:00:00 GMT</pubDate></item></channel></rss>
        """.trimIndent()
        val client = mockClient { respond(maliciousRss) }

        assertFailsWith<NewsFeedUnavailableException> {
            RssNewsSource(client, listOf("https://feed.example/feed"))
                .fetch(DayWindow(LocalDate.of(2026, 11, 3)))
        }
    }

    @Test
    fun `skips a publisher article that exceeds the request timeout`() {
        val articleText = List(12) { "The publisher reported a new market development with details for investors." }
            .joinToString(" ")
        val client = mockClient { request ->
            when (request.url.encodedPath) {
                "/feed" -> respond(rss("https://93.184.216.34/slow", "https://93.184.216.34/article"))

                "/slow" -> {
                    delay(10.seconds)
                    respond("", HttpStatusCode.NotFound)
                }

                "/article" -> respond(
                    "<html><main><article>${paragraphs(articleText)}</article></main></html>",
                    headers = headersOf(HttpHeaders.ContentType, "text/html"),
                )

                else -> respond("", HttpStatusCode.NotFound)
            }
        }

        val articles = RssNewsSource(
            client,
            listOf("https://feed.example/feed"),
            articleRequestTimeout = 100.milliseconds,
        ).fetch(DayWindow(LocalDate.of(2026, 11, 3)))

        assertEquals(1, articles.size)
        assertTrue(articles.single().body.contains("new market development"))
    }

    @Test
    fun `skips a publisher article whose body stalls after the headers arrive`() {
        val articleText = List(12) { "The publisher reported a new market development with details for investors." }
            .joinToString(" ")
        val client = mockClient { request ->
            when (request.url.encodedPath) {
                "/feed" -> respond(rss("https://93.184.216.34/stalled", "https://93.184.216.34/article"))

                "/stalled" -> respond(
                    content = ByteChannel(),
                    headers = headersOf(HttpHeaders.ContentType, "text/html"),
                )

                "/article" -> respond(
                    "<html><main><article>${paragraphs(articleText)}</article></main></html>",
                    headers = headersOf(HttpHeaders.ContentType, "text/html"),
                )

                else -> respond("", HttpStatusCode.NotFound)
            }
        }

        val articles = RssNewsSource(
            client,
            listOf("https://feed.example/feed"),
            articleRequestTimeout = 100.milliseconds,
        ).fetch(DayWindow(LocalDate.of(2026, 11, 3)))

        assertEquals(1, articles.size)
        assertTrue(articles.single().body.contains("new market development"))
    }

    @Test
    fun `fails the feed when every publisher article times out`() {
        val client = mockClient { request ->
            when (request.url.encodedPath) {
                "/feed" -> respond(rss("https://93.184.216.34/slow"))

                else -> {
                    delay(10.seconds)
                    respond("", HttpStatusCode.NotFound)
                }
            }
        }

        assertFailsWith<NewsFeedUnavailableException> {
            RssNewsSource(
                client,
                listOf("https://feed.example/feed"),
                articleRequestTimeout = 100.milliseconds,
            ).fetch(DayWindow(LocalDate.of(2026, 11, 3)))
        }
    }

    private fun mockClient(handler: suspend MockRequestHandleScope.(HttpRequestData) -> HttpResponseData) =
        HttpClient(MockEngine) {
            engine {
                addHandler { handler(it) }
            }
        }

    private fun rss(vararg articleUrls: String): String {
        val items = articleUrls.joinToString("") { articleUrl ->
            """<item><title>Market headline</title><link>$articleUrl</link>""" +
                """<pubDate>Tue, 03 Nov 2026 09:00:00 GMT</pubDate>""" +
                """<source url="https://93.184.216.34">Example Publisher</source>""" +
                """<description>Headline-only teaser.</description></item>"""
        }
        return "<rss version=\"2.0\"><channel>$items</channel></rss>"
    }

    private fun paragraphs(text: String) = "<p>$text</p><p>$text</p><p>$text</p>"
}
