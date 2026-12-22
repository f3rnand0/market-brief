package com.marketbrief.domain

import java.math.BigDecimal

/**
 * Chooses the items for the transition banner from the summary's other news.
 *
 * Eligible items carry a `%` metric whose absolute value is at least [MIN_MOVE_PERCENT]; up to
 * [MAX_ITEMS] are returned, largest move first. When none is eligible, the first [MAX_ITEMS]
 * summary items are returned in summary order, whether or not they carry a metric.
 */
object TopNewsSelector {
    const val MAX_ITEMS = 3
    val MIN_MOVE_PERCENT: BigDecimal = BigDecimal("1.0")

    fun select(summaryNews: List<NewsItem>): List<NewsItem> {
        val ranked = summaryNews.mapIndexedNotNull { position, item ->
            percentMove(item)?.let { Ranked(item, it, position) }
        }.sortedWith(compareByDescending<Ranked> { it.move }.thenBy { it.position })

        val eligible = ranked.filter { it.move >= MIN_MOVE_PERCENT }.take(MAX_ITEMS)
        return if (eligible.isNotEmpty()) eligible.map { it.item } else summaryNews.take(MAX_ITEMS)
    }

    private fun percentMove(item: NewsItem): BigDecimal? = item.metrics
        .filter { it.unit.trim() == "%" }
        .mapNotNull { it.value.trim().toBigDecimalOrNull()?.abs() }
        .maxOrNull()

    private data class Ranked(val item: NewsItem, val move: BigDecimal, val position: Int)
}
