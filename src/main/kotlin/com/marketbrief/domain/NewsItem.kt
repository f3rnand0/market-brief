package com.marketbrief.domain

import java.math.BigDecimal

enum class NewsItemType { MARKET_MOVE, COMPANY, SECTOR, MACRO }

enum class Region { US, CHINA, EUROPE, LATAM, ASIA, GLOBAL }

enum class Direction { UP, DOWN, FLAT }

data class Subject(val name: String) {
    init {
        require(name.isNotBlank()) { "Subject name must not be blank" }
    }
}

data class Metric(val value: String, val unit: String) {
    init {
        require(value.isNotBlank()) { "Metric value must not be blank" }
        require(unit.isNotBlank()) { "Metric unit must not be blank" }
    }
}

data class Source(val articleId: String, val quotes: List<String>, val articleUrl: String = "") {
    init {
        require(articleId.isNotBlank()) { "Source articleId must not be blank" }
        require(quotes.isNotEmpty()) { "Source must cite at least one quote span" }
        require(quotes.all { it.isNotBlank() }) { "Source quotes must not be blank" }
    }
}

data class NewsItem(
    val type: NewsItemType,
    val region: Region,
    val subjects: List<Subject>,
    val assertion: String,
    val direction: Direction? = null,
    val cause: String? = null,
    val metrics: List<Metric> = emptyList(),
    val source: Source,
    val headline: String? = null,
) {
    init {
        require(subjects.isNotEmpty()) { "NewsItem must name at least one subject" }
        require(assertion.isNotBlank()) { "Assertion must not be blank" }
        require(cause == null || type == NewsItemType.MARKET_MOVE) {
            "Only MARKET_MOVE items may carry a cause"
        }
        require(cause == null || cause.isNotBlank()) { "Cause must not be blank when present" }
        require(headline == null || headline.isNotBlank()) { "Headline must not be blank when present" }
        require(headline == null || headline.trim().split(WHITESPACE).size <= MAX_HEADLINE_WORDS) {
            "Headline must be at most $MAX_HEADLINE_WORDS words"
        }
    }

    companion object {
        const val MAX_HEADLINE_WORDS = 8
        private val WHITESPACE = Regex("\\s+")
    }
}

data class NewsItemExtraction(val items: List<NewsItem>, val usage: ExtractionUsage? = null)

data class ExtractionUsage(
    val inputTokens: Long? = null,
    val outputTokens: Long? = null,
    val estimatedCostUsd: BigDecimal? = null,
) {
    init {
        require(inputTokens == null || inputTokens >= 0) { "inputTokens must not be negative" }
        require(outputTokens == null || outputTokens >= 0) { "outputTokens must not be negative" }
        require(estimatedCostUsd == null || estimatedCostUsd >= BigDecimal.ZERO) {
            "estimatedCostUsd must not be negative"
        }
    }
}
