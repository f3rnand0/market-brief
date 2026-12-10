package com.marketbrief.domain

enum class GoldPriority { CORE, SECONDARY }

data class GoldClaim(val item: NewsItem, val priority: GoldPriority)

data class GoldCase(val articleId: String, val claims: List<GoldClaim>) {
    val expectedItems: List<NewsItem> get() = claims.map(GoldClaim::item)

    init {
        require(articleId.isNotBlank()) { "GoldCase articleId must not be blank" }
    }
}

data class GoldSet(val cases: List<GoldCase>, val version: String = "unversioned") {
    private val byArticleId = cases.associateBy { it.articleId }

    init {
        require(cases.map { it.articleId }.toSet().size == cases.size) { "GoldSet article IDs must be unique" }
    }

    fun expectedFor(articleId: String): List<NewsItem> = byArticleId[articleId]?.expectedItems.orEmpty()

    fun claimsFor(articleId: String): List<GoldClaim> = byArticleId[articleId]?.claims.orEmpty()
}
