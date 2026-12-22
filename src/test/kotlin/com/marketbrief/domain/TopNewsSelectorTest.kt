package com.marketbrief.domain

import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFailsWith

class TopNewsSelectorTest {

    @Test
    fun `selects up to three eligible items ranked by largest percent move`() {
        val items = listOf(
            news("small", "0.4"),
            news("second", "-2.5"),
            news("third", "1.2"),
            news("largest", "3.0"),
            news("fourth", "1.5"),
        )

        val selected = TopNewsSelector.select(items)

        assertEquals(listOf("largest", "second", "fourth"), selected.map { it.assertion })
    }

    @Test
    fun `ties keep summary order`() {
        val items = listOf(news("first", "2.0"), news("second", "-2.0"))

        assertEquals(listOf("first", "second"), TopNewsSelector.select(items).map { it.assertion })
    }

    @Test
    fun `falls back to the first summary items when none reaches the threshold`() {
        val items = listOf(news("small", "0.4"), news("largest", "0.9"), news("third", "0.2"), news("fourth", "0.1"))

        assertEquals(listOf("small", "largest", "third"), TopNewsSelector.select(items).map { it.assertion })
    }

    @Test
    fun `ignores non-percent metrics when ranking`() {
        val items = listOf(newsWithUnit("dollar value", "5", "trillion USD"), news("moved", "1.0"))

        assertEquals(listOf("moved"), TopNewsSelector.select(items).map { it.assertion })
    }

    @Test
    fun `shows metric-free news in summary order when no item carries a percent metric`() {
        val items = listOf(newsWithUnit("dollar value", "5", "trillion USD"), plain("second"))

        assertEquals(listOf("dollar value", "second"), TopNewsSelector.select(items).map { it.assertion })
    }

    @Test
    fun `headline longer than eight words is rejected`() {
        assertFailsWith<IllegalArgumentException> {
            news("headline", "1.0", headline = "one two three four five six seven eight nine")
        }
    }

    private fun news(assertion: String, percent: String, headline: String? = null) =
        newsWithUnit(assertion, percent, "%", headline)

    private fun plain(assertion: String) = NewsItem(
        type = NewsItemType.MACRO,
        region = Region.GLOBAL,
        subjects = listOf(Subject("Market")),
        assertion = assertion,
        source = Source("article", listOf("quote")),
    )

    private fun newsWithUnit(assertion: String, value: String, unit: String, headline: String? = null) = NewsItem(
        type = NewsItemType.MARKET_MOVE,
        region = Region.GLOBAL,
        subjects = listOf(Subject("Market")),
        assertion = assertion,
        metrics = listOf(Metric(value, unit)),
        source = Source("article", listOf("quote")),
        headline = headline,
    )
}
