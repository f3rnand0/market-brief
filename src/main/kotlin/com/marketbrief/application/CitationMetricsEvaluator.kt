package com.marketbrief.application

import com.marketbrief.domain.Article
import com.marketbrief.domain.ClaimCompleteness
import com.marketbrief.domain.ClaimRelevance
import com.marketbrief.domain.ClaimSupport
import com.marketbrief.domain.ClaimSupportContext
import com.marketbrief.domain.ClaimSupportJudge
import com.marketbrief.domain.ExtractionUsage
import com.marketbrief.domain.NewsItemExtraction
import org.slf4j.LoggerFactory

internal class CitationMetricsEvaluator(private val claimSupportJudge: ClaimSupportJudge) {
    suspend fun evaluate(results: List<Pair<Article, NewsItemExtraction>>): CitationMetrics {
        var quotePresent = 0
        var unsupported = 0
        var supported = 0
        var indeterminate = 0
        var supportedRelevant = 0
        var incomplete = 0
        var lowRelevance = 0
        val judgeUsages = mutableListOf<ExtractionUsage?>()
        val reviewSamples = mutableListOf<CitationReviewSample>()
        val totalItems = results.sumOf { it.second.items.size }
        var itemIndex = 0
        results.forEach { (article, extraction) ->
            extraction.items.forEach { item ->
                itemIndex++
                val quotesPresent = item.source.quotes.all(article::containsQuote)
                if (!quotesPresent) {
                    log.info("Citation check {}/{}: {} quote missing", itemIndex, totalItems, article.id)
                    unsupported++
                    reviewSamples += CitationReviewSample(
                        article.id,
                        item.assertion,
                        item.source.quotes,
                        ClaimSupport.UNSUPPORTED,
                        article.headline,
                        relevantContext(article, item.source.quotes),
                        false,
                        ClaimRelevance.INDETERMINATE,
                        ClaimCompleteness.INDETERMINATE,
                    )
                } else {
                    quotePresent++
                    log.info("Judging citation {}/{} for Article {}", itemIndex, totalItems, article.id)
                    val startedAt = System.nanoTime()
                    val judgment = claimSupportJudge.judge(
                        item,
                        ClaimSupportContext(article.headline, relevantContext(article, item.source.quotes)),
                    )
                    log.info(
                        "Judged citation {}/{} for Article {}: {} elapsedMs={}",
                        itemIndex,
                        totalItems,
                        article.id,
                        judgment.support,
                        (System.nanoTime() - startedAt) / NANOS_PER_MILLI,
                    )
                    judgeUsages += judgment.usage
                    reviewSamples += CitationReviewSample(
                        article.id,
                        item.assertion,
                        item.source.quotes,
                        judgment.support,
                        article.headline,
                        relevantContext(article, item.source.quotes),
                        true,
                        judgment.relevance,
                        judgment.completeness,
                    )
                    if (judgment.support == ClaimSupport.SUPPORTED && judgment.relevance == ClaimRelevance.RELEVANT) {
                        supportedRelevant++
                    }
                    if (judgment.completeness == ClaimCompleteness.INCOMPLETE) incomplete++
                    if (
                        judgment.support == ClaimSupport.SUPPORTED &&
                        judgment.relevance == ClaimRelevance.LOW_RELEVANCE
                    ) {
                        lowRelevance++
                    }
                    when (judgment.support) {
                        ClaimSupport.SUPPORTED -> supported++
                        ClaimSupport.UNSUPPORTED -> unsupported++
                        ClaimSupport.INDETERMINATE -> indeterminate++
                    }
                }
            }
        }
        val manualSample = ClaimSupport.entries.flatMap { outcome ->
            reviewSamples.filter { it.support == outcome }.sortedWith(compareBy({ it.articleId }, { it.assertion }))
                .take(MANUAL_REVIEW_PER_OUTCOME)
        } + reviewSamples.filter { sample ->
            sample.quotes.any { quote ->
                results.first { it.first.id == sample.articleId }.first.containsQuote(quote).not()
            }
        }.sortedWith(compareBy({ it.articleId }, { it.assertion })).take(MANUAL_REVIEW_PER_OUTCOME) +
            reviewSamples.filter {
                it.relevance == ClaimRelevance.LOW_RELEVANCE || it.completeness == ClaimCompleteness.INCOMPLETE
            }.sortedWith(compareBy({ it.articleId }, { it.assertion })).take(MANUAL_REVIEW_PER_OUTCOME)
        return CitationMetrics(
            metrics = mapOf(
                "citationQuotePresence" to ratio(quotePresent, results.sumOf { it.second.items.size }),
                "unsupportedClaims" to ratio(unsupported, results.sumOf { it.second.items.size }),
                "supportedClaims" to ratio(supported, results.sumOf { it.second.items.size }),
                "indeterminateClaims" to ratio(indeterminate, results.sumOf { it.second.items.size }),
                "supportedRelevantPrecision" to ratio(supportedRelevant, totalItems),
                "unsupportedOrContradictedClaimRate" to ratio(unsupported, totalItems),
                "incompleteClaimRate" to ratio(incomplete, totalItems),
                "lowRelevanceOutputRate" to ratio(lowRelevance, totalItems),
                "unsupportedCount" to unsupported.toDouble(),
            ),
            judgeUsages = judgeUsages,
            reviewSamples = manualSample,
        )
    }

    private fun ratio(numerator: Int, denominator: Int): Double =
        if (denominator == 0) 0.0 else numerator.toDouble() / denominator

    private companion object {
        const val MANUAL_REVIEW_PER_OUTCOME = 2
        const val CONTEXT_CHARS = 350
        const val MAX_CONTEXT_CHARS = 1_200
        const val NANOS_PER_MILLI = 1_000_000
        val log = LoggerFactory.getLogger(CitationMetricsEvaluator::class.java)
    }

    private fun relevantContext(article: Article, quotes: List<String>): String {
        val text = article.body
        val windows = quotes.mapNotNull { quote ->
            val index = text.indexOf(quote, ignoreCase = true)
            if (index < 0) {
                null
            } else {
                text.substring(
                    (index - CONTEXT_CHARS).coerceAtLeast(0),
                    (index + quote.length + CONTEXT_CHARS).coerceAtMost(text.length),
                )
            }
        }
        return windows.distinct().joinToString("\n…\n").ifBlank { text.take(MAX_CONTEXT_CHARS) }
            .take(MAX_CONTEXT_CHARS)
    }
}

internal data class CitationMetrics(
    val metrics: Map<String, Double>,
    val judgeUsages: List<ExtractionUsage?>,
    val reviewSamples: List<CitationReviewSample>,
)

internal data class CitationReviewSample(
    val articleId: String,
    val assertion: String,
    val quotes: List<String>,
    val support: ClaimSupport,
    val headline: String = "",
    val context: String = "",
    val quotesPresent: Boolean = true,
    val relevance: ClaimRelevance = ClaimRelevance.INDETERMINATE,
    val completeness: ClaimCompleteness = ClaimCompleteness.INDETERMINATE,
)
