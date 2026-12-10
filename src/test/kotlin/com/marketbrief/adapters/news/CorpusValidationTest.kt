package com.marketbrief.adapters.news

import com.marketbrief.domain.Article
import com.marketbrief.domain.NewsItem
import com.marketbrief.domain.NewsItemType
import com.marketbrief.domain.Region
import com.marketbrief.domain.ReportAssembler
import com.marketbrief.domain.Snapshot
import kotlinx.serialization.Serializable
import kotlinx.serialization.json.Json
import java.time.LocalDate
import java.util.Locale
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertTrue

class CorpusValidationTest {
    @Test
    fun `Gold set covers all full-text Articles and domain types and regions`() {
        val articles = loadArticles()
        val goldSet = JsonGoldSet.fromResource()
        val items = goldSet.cases.flatMap { it.expectedItems }
        val combinations = items.map { it.type to it.region }.toSet()

        assertEquals(32, articles.size)
        assertEquals(32, goldSet.cases.size)
        assertTrue(items.size > 32)
        assertTrue(NewsItemType.entries.all { type -> combinations.any { it.first == type } })
        assertTrue(Region.entries.all { region -> combinations.any { it.second == region } })
    }

    @Test
    fun `32-Article corpus produces deduplicated bounded sections`() {
        val articles = loadArticles()
        val goldItems = JsonGoldSet.fromResource().cases.flatMap { it.expectedItems }
        assertEquals(32, articles.size)
        assertTrue(goldItems.size > 32)
        val report = ReportAssembler.assemble(
            LocalDate.of(2026, 11, 6),
            Snapshot(emptyList()),
            articles,
            goldItems,
        )
        val articleById = articles.associateBy(Article::id)

        val visibleItems = report.regionalNews.values.flatten() + report.companySectorNews + report.otherNews
        report.regionalNews.forEach { (_, items) ->
            assertTrue(items.size <= 4)
            assertTrue(
                items.groupingBy { articleById.getValue(it.source.articleId).outlet }
                    .eachCount().values.all { it <= 2 },
            )
        }
        assertTrue(report.otherNews.size <= 4)
        assertTrue(report.companySectorNews.size <= 4)
        assertEquals(visibleItems.map { it.eventKey() }.size, visibleItems.map { it.eventKey() }.toSet().size)
        val companyNames = report.companySectorNews
            .filter { it.type == NewsItemType.COMPANY }
            .map {
                it.subjects.first().name.lowercase(Locale.ROOT)
                    .replace(Regex("[^\\p{L}\\p{N}]+"), " ").trim()
            }
        assertEquals(companyNames.size, companyNames.toSet().size)
        assertTrue(report.companySectorNews.isNotEmpty())
        assertTrue(report.regionalNews.values.flatten().none { it.region == Region.GLOBAL })
        assertTrue(
            NewsItemType.entries.all { type ->
                report.regionalNews.values.flatten().any { it.type == type } ||
                    type in setOf(NewsItemType.COMPANY, NewsItemType.SECTOR)
            },
        )
    }

    @Test
    fun `Gold labels have priorities and report loaded corpus counts`() {
        val goldSet = JsonGoldSet.fromResource()
        val claims = goldSet.cases.flatMap { it.claims }
        val byType = claims.groupingBy { it.item.type }.eachCount().toSortedMap()
        val byRegion = claims.groupingBy { it.item.region }.eachCount().toSortedMap()
        val byPriority = claims.groupingBy { it.priority }.eachCount().toSortedMap()

        println("Gold ${goldSet.version}: ${claims.size} claims across ${goldSet.cases.size} Articles")
        println("By type: $byType")
        println("By region: $byRegion")
        println("By priority: $byPriority")
        println("By Article: ${goldSet.cases.associate { it.articleId to it.claims.size }}")

        assertEquals(32, goldSet.cases.size)
        assertTrue(
            goldSet.cases.all { goldCase ->
                goldCase.claims.all { it.item.source.articleId == goldCase.articleId }
            },
        )
        assertTrue(goldSet.cases.any { it.claims.isEmpty() }, "Articles with no relevant claims are allowed")
    }

    @Test
    fun `corpus ids are unique and every gold case has an article`() {
        val articles = loadArticles()
        val ids = articles.map(Article::id)
        assertEquals(ids.size, ids.toSet().size, "corpus article ids must be unique")
        assertTrue(articles.all { it.body != it.headline }, "corpus Articles must have text beyond the headline")
        assertTrue(articles.none { it.body.contains("<a href=", ignoreCase = true) })

        val goldIds = JsonGoldSet.fromResource().cases.map { it.articleId }
        assertTrue(ids.toSet().containsAll(goldIds), "every gold case must have a corpus article")
        assertTrue(goldIds.toSet().containsAll(ids), "every corpus article must have a gold case")
    }

    @Test
    fun `gold citations occur in their source article`() {
        val articles = loadArticles().associateBy(Article::id)
        JsonGoldSet.fromResource().cases.forEach { goldCase ->
            val article = articles[goldCase.articleId]
                ?: error("Gold case has no corpus article: ${goldCase.articleId}")
            goldCase.expectedItems.flatMap { it.source.quotes }.forEach { quote ->
                assertTrue(
                    article.body.contains(quote) || article.headline.contains(quote),
                    "Citation for ${goldCase.articleId} is not present in the Article: $quote",
                )
            }
        }
    }

    private fun loadArticles(): List<Article> {
        val resource = javaClass.classLoader.getResourceAsStream("corpus/articles.json")
            ?: error("Corpus resource not found")
        return resource.bufferedReader().use { reader ->
            Json.decodeFromString<List<CorpusArticle>>(reader.readText()).map { article ->
                Article(
                    id = article.id,
                    headline = article.headline,
                    body = article.body,
                    outlet = article.outlet,
                    url = article.url,
                    publishedAt = LocalDate.parse(article.publishedAt),
                )
            }
        }
    }

    private fun NewsItem.eventKey(): String = listOf(
        type.name,
        subjects.map { it.name.trim().lowercase(Locale.ROOT).replace(Regex("[^\\p{L}\\p{N}]+"), " ").trim() }
            .distinct()
            .sorted()
            .joinToString("|"),
        assertion.trim().lowercase(Locale.ROOT).replace(Regex("\\s+"), " "),
    ).joinToString(":")
}

@Serializable
private data class CorpusArticle(
    val id: String,
    val headline: String,
    val body: String,
    val outlet: String,
    val url: String,
    val publishedAt: String,
)
