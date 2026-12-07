package com.marketbrief.domain

enum class ClaimSupport { SUPPORTED, UNSUPPORTED, INDETERMINATE }
enum class ClaimRelevance { RELEVANT, LOW_RELEVANCE, INDETERMINATE }
enum class ClaimCompleteness { COMPLETE, INCOMPLETE, INDETERMINATE }

data class ClaimSupportContext(val headline: String, val articleText: String)

data class ClaimSupportJudgment(
    val support: ClaimSupport,
    val usage: ExtractionUsage? = null,
    val relevance: ClaimRelevance = ClaimRelevance.INDETERMINATE,
    val completeness: ClaimCompleteness = ClaimCompleteness.INDETERMINATE,
)
