package com.marketbrief.http

import com.marketbrief.domain.AssetClass
import com.marketbrief.domain.Instrument
import com.marketbrief.domain.InstrumentQuote
import com.marketbrief.domain.NewsItem
import com.marketbrief.domain.Region
import com.marketbrief.domain.Report
import com.marketbrief.domain.ReportInstruments
import com.marketbrief.domain.TopNewsSelector
import kotlinx.html.FlowContent
import kotlinx.html.a
import kotlinx.html.article
import kotlinx.html.body
import kotlinx.html.details
import kotlinx.html.div
import kotlinx.html.footer
import kotlinx.html.h2
import kotlinx.html.h3
import kotlinx.html.head
import kotlinx.html.header
import kotlinx.html.html
import kotlinx.html.lang
import kotlinx.html.li
import kotlinx.html.main
import kotlinx.html.meta
import kotlinx.html.nav
import kotlinx.html.p
import kotlinx.html.section
import kotlinx.html.span
import kotlinx.html.stream.createHTML
import kotlinx.html.style
import kotlinx.html.summary
import kotlinx.html.time
import kotlinx.html.title
import kotlinx.html.ul
import kotlinx.html.unsafe
import java.math.BigDecimal
import java.math.RoundingMode

object ReportHtml {

    fun render(report: Report, archiveDates: List<String> = emptyList()): String {
        val sourceCount = (report.regionalNews.values.flatten() + report.companySectorNews + report.otherNews)
            .map { it.source.articleId }
            .distinct()
            .size
        val topNews = TopNewsSelector.select(report.otherNews)
        return createHTML().html {
            lang = "en"
            head {
                meta { charset = "utf-8" }
                meta {
                    name = "viewport"
                    content = "width=device-width, initial-scale=1"
                }
                title("Market brief — ${report.date}")
                style { unsafe { +STYLE } }
            }
            body {
                div("page-shell") {
                    header("masthead") {
                        div("brand-lockup") {
                            span("brand-mark") { +"M" }
                            div {
                                span("brand-name") { +"MARKET BRIEF" }
                                span("brand-caption") { +"DAILY EDITION · GLOBAL MARKETS" }
                            }
                        }
                        span("report-date") { +report.date.toString() }
                    }
                    nav("report-nav") {
                        a("#markets") { +"Markets" }
                        a("#other-news") { +"Other news" }
                        a("#regional") { +"Regional desks" }
                        a("#company") { +"Company watch" }
                    }
                    if (archiveDates.isNotEmpty()) {
                        nav("report-nav") {
                            archiveDates.forEach { date -> a("reports/$date.html") { +date } }
                        }
                    }
                    div("report-provenance") {
                        span { +"Generated " }
                        time {
                            if (report.generatedAt != null) attributes["datetime"] = report.generatedAt.toString()
                            +(report.generatedAt?.toString() ?: "Generation time unavailable")
                        }
                        span {
                            +" · Source coverage: $sourceCount cited ${if (sourceCount == 1) "article" else "articles"}"
                        }
                    }
                    if (topNews.isNotEmpty()) {
                        topNewsBanner(topNews)
                    }
                    main {
                        section("report-section") {
                            attributes["id"] = "markets"
                            sectionHeading("Markets", "Latest level and daily move")
                            indexBoard(report.snapshot.quotes)
                            p("summary-line") { +report.summary }
                            crossAsset(report.snapshot.quotes, report.snapshot.missing)
                        }
                        section("report-section") {
                            attributes["id"] = "other-news"
                            sectionHeading("Other important news", "Global macro and market developments")
                            newsList(report.otherNews)
                        }
                        div("two-col") {
                            section("report-section") {
                                attributes["id"] = "regional"
                                sectionHeading("Regional desks", "Max 4 per region")
                                regionalNews(report.regionalNews)
                            }
                            section("report-section") {
                                attributes["id"] = "company"
                                sectionHeading("Company watch", "Distinct companies")
                                newsList(report.companySectorNews)
                            }
                        }
                    }
                    footer("report-footer") { +"Market data desk · Cited reporting · ${report.date}" }
                }
            }
        }
    }

    private fun FlowContent.topNewsBanner(items: List<NewsItem>) {
        section("top-news-banner") {
            ul(if (items.size > 1) "top-news cycling" else "top-news") {
                items.forEachIndexed { index, item ->
                    li {
                        attributes["style"] = "--i: $index"
                        newsContent(item)
                    }
                }
            }
        }
    }

    private fun FlowContent.sectionHeading(title: String, caption: String) {
        div("section-heading") {
            h2 { +title }
            span { +caption }
        }
    }

    private fun FlowContent.indexBoard(quotes: List<InstrumentQuote>) {
        div("index-board") {
            INDEX_BOARD.forEach { instrument ->
                val quote = quotes.firstOrNull { it.instrument == instrument }
                div("index-tile") {
                    span("index-name") { +instrument.name }
                    if (quote == null) {
                        span("index-value unavailable") { +"Data unavailable" }
                    } else {
                        span("index-value") { +formatValue(quote.value) }
                        moveSpan("index-move", quote.changePercent)
                    }
                }
            }
        }
    }

    private fun FlowContent.crossAsset(quotes: List<InstrumentQuote>, missing: Set<Instrument>) {
        val boardNames = INDEX_BOARD.map { it.name }.toSet()
        val groups = AssetClass.entries.mapNotNull { assetClass ->
            val groupQuotes = quotes.filter {
                it.instrument.assetClass == assetClass &&
                    it.instrument.name !in boardNames
            }
            val groupMissing = missing.filter { it.assetClass == assetClass && it.name !in boardNames }
            if (groupQuotes.isEmpty() && groupMissing.isEmpty()) null else Triple(assetClass, groupQuotes, groupMissing)
        }
        if (groups.isEmpty()) {
            p("empty-state") { +"No additional market data available." }
        } else {
            div("asset-grid") {
                groups.forEach { (assetClass, groupQuotes, groupMissing) ->
                    section("asset-class") {
                        h3 { +assetClassLabel(assetClass) }
                        ul("asset-list") {
                            groupQuotes.forEach { quote ->
                                li("asset-row") {
                                    span { +quote.instrument.name }
                                    span("asset-reading") {
                                        span("asset-value") { +formatValue(quote.value) }
                                        moveSpan("move", quote.changePercent)
                                    }
                                }
                            }
                            groupMissing.forEach { instrument ->
                                li("asset-row") {
                                    span { +instrument.name }
                                    span("unavailable") { +"Data unavailable" }
                                }
                            }
                        }
                    }
                }
            }
        }
    }

    private fun FlowContent.regionalNews(regionalNews: Map<Region, List<NewsItem>>) {
        if (regionalNews.values.all { it.isEmpty() }) {
            p("empty-state") { +"No regional news." }
        } else {
            Region.entries.forEach { region ->
                val items = regionalNews[region].orEmpty()
                if (items.isNotEmpty()) {
                    div("regional-group") {
                        h3("group-title") { +"${regionLabel(region)} · ${items.size} stories" }
                        newsList(items)
                    }
                }
            }
        }
    }

    private fun FlowContent.newsList(items: List<NewsItem>) {
        if (items.isEmpty()) {
            p("empty-state") { +"No items selected for this section." }
        } else {
            ul("news-list") {
                items.forEach { item ->
                    li {
                        article("news-card") { newsContent(item) }
                    }
                }
            }
        }
    }

    private fun FlowContent.newsContent(item: NewsItem) {
        val headline = item.headline
        h3 { +(headline ?: item.assertion) }
        if (headline != null) {
            p("news-text") { +item.assertion }
        }
        details("citation") {
            summary {
                if (item.source.articleUrl.isNotBlank()) {
                    a(item.source.articleUrl) {
                        attributes["target"] = "_blank"
                        attributes["rel"] = "noopener noreferrer"
                        +"Source · ${item.source.articleId}"
                    }
                } else {
                    +"Source · ${item.source.articleId}"
                }
            }
        }
    }

    private fun formatValue(value: BigDecimal): String = value.setScale(2, RoundingMode.HALF_UP).toPlainString()

    private fun FlowContent.moveSpan(classes: String, changePercent: BigDecimal) {
        val percent = changePercent.setScale(2, RoundingMode.HALF_UP)
        span("$classes ${moveClass(percent)}") {
            span("arrow") { +arrow(percent) }
            +" ${signed(percent)}%"
        }
    }

    private fun arrow(percent: BigDecimal): String = when (percent.signum()) {
        1 -> "📈"
        -1 -> "📉"
        else -> "➖"
    }

    private fun moveClass(changePercent: BigDecimal): String = when (changePercent.signum()) {
        1 -> "move-up"
        -1 -> "move-down"
        else -> "move-flat"
    }

    private fun signed(percent: BigDecimal): String =
        if (percent.signum() > 0) "+${percent.toPlainString()}" else percent.toPlainString()

    private fun regionLabel(region: Region): String = when (region) {
        Region.US -> "United States"
        else -> region.name.lowercase().replaceFirstChar { it.uppercase() }
    }

    private fun assetClassLabel(assetClass: AssetClass): String = when (assetClass) {
        AssetClass.EQUITIES -> "Equities"
        AssetClass.FIXED_INCOME -> "Fixed income"
        AssetClass.FX_AND_VOLATILITY -> "FX & volatility"
        AssetClass.COMMODITIES -> "Commodities"
        AssetClass.CRYPTO -> "Crypto"
    }

    private val INDEX_BOARD: List<Instrument> = listOf(
        ReportInstruments.sp500,
        ReportInstruments.nasdaqComposite,
        ReportInstruments.shanghaiComposite,
        ReportInstruments.hangSeng,
        ReportInstruments.stoxxEurope600,
        ReportInstruments.dax40,
        ReportInstruments.nikkei225,
        ReportInstruments.ftse100,
    )

    private const val STYLE = """
        :root {
            color-scheme: light dark;
            --page: light-dark(#edf2f8, #111a26);
            --paper: light-dark(#fff, #1a2838);
            --ink: light-dark(#19283a, #eef3f8);
            --muted: light-dark(#5b6d81, #a9bacb);
            --line: light-dark(#d9e2ec, #35495e);
            --orange: light-dark(#e16d3c, #ff9867);
            --mint: light-dark(#127a6b, #56d0b5);
            --red: light-dark(#b23d3d, #f09b9b);
            --purple: light-dark(#6557b7, #aa9cf5);
            --blue: light-dark(#2769b1, #6aa9eb);
            --banner: linear-gradient(115deg, #1d3b6f 0%, #3f4a8f 30%, #6b4a9c 58%, #a4507a 82%, #c25f57 100%);
        }
        * { box-sizing: border-box; }
        body { margin: 0; color: var(--ink); background: var(--page);
            font: 18px/1.5 Inter, ui-sans-serif, system-ui, -apple-system, sans-serif; }
        .page-shell { max-width: 1160px; margin: 0 auto; padding: 0 28px 40px; }
        .masthead { display: flex; align-items: center; justify-content: space-between; gap: 16px;
            padding: 20px 0 16px; border-bottom: 1px solid var(--line); }
        .brand-lockup { display: flex; align-items: center; gap: 12px; }
        .brand-mark { display: grid; place-items: center; width: 40px; height: 40px; border-radius: 12px;
            color: #fff; background: var(--orange); font-size: 17px; font-weight: 750; }
        .brand-name { display: block; font-size: 13px; font-weight: 750; letter-spacing: .13em; }
        .brand-caption { display: block; color: var(--muted); font-size: 11px; letter-spacing: .06em; }
        .report-date { padding: 6px 12px; border: 1px solid var(--line); border-radius: 999px;
            background: var(--paper); font-size: 13px; font-variant-numeric: tabular-nums; }
        .report-nav { display: flex; flex-wrap: wrap; gap: 22px; padding: 12px 0; border-bottom: 1px solid var(--line); }
        .report-nav a { color: var(--blue); font-size: 14px; font-weight: 600; text-decoration: none; }
        .report-nav a:hover { text-decoration: underline; }
        .report-provenance { display: flex; flex-wrap: wrap; gap: 4px; padding: 9px 0 0; color: var(--muted); font-size: 12px; }
        .report-provenance time { font-variant-numeric: tabular-nums; }

        /* Top news: one item at a time when cycling; the items share one grid cell and never overlap. */
        .top-news-banner { margin-top: 26px; padding: 22px 24px; border-radius: 16px; background: var(--banner); color: #fff; }
        .top-news { display: grid; margin: 0; padding: 0; list-style: none; }
        .top-news li { grid-area: 1 / 1; }
        .top-news h3 { margin: 0 0 6px; font-size: 24px; line-height: 1.3; letter-spacing: -.01em; }
        .top-news .news-text { color: #fff; }
        .top-news .citation summary, .top-news .citation a { color: #fff; }
        .top-news.cycling li { opacity: 0; animation: news-cycle 18s ease-in-out infinite both;
            animation-delay: calc(var(--i, 0) * 6s); }
        /* Each item enters in 0.5s, holds for 5s, then leaves upward in 0.5s before the next one starts (6s apart). */
        @keyframes news-cycle {
            0% { opacity: 0; transform: translateY(14px); }
            2.78% { opacity: 1; transform: none; }
            30.56% { opacity: 1; transform: none; }
            33.33% { opacity: 0; transform: translateY(-14px); }
            100% { opacity: 0; }
        }
        @media (prefers-reduced-motion: reduce) {
            .top-news.cycling li { animation: none; opacity: 1; }
            .top-news.cycling li:not(:first-child) { display: none; }
        }

        .report-section { margin-top: 36px; }
        .section-heading { display: flex; align-items: baseline; justify-content: space-between; gap: 12px;
            margin-bottom: 14px; padding-bottom: 8px; border-bottom: 1px solid var(--line); }
        .section-heading h2 { margin: 0; font-size: 26px; letter-spacing: -.02em; }
        .section-heading span { color: var(--muted); font-size: 14px; }

        .index-board { display: grid; grid-template-columns: repeat(4, minmax(0, 1fr)); gap: 12px; }
        .index-tile { min-width: 0; padding: 18px 18px 16px; background: var(--paper); border-radius: 14px;
            border-top: 3px solid var(--orange); }
        .index-name { display: block; color: var(--muted); font-size: 15px; }
        .index-value { display: block; margin-top: 4px; font-size: 28px; font-weight: 700; font-variant-numeric: tabular-nums; }
        .index-move { display: block; margin-top: 6px; font-size: 19px; font-weight: 650; font-variant-numeric: tabular-nums; }
        .summary-line { margin: 10px 0 0; color: var(--muted); font-size: 14px; }

        .asset-grid { display: grid; grid-template-columns: repeat(auto-fit, minmax(260px, 1fr)); gap: 12px; margin-top: 12px; }
        .asset-class { min-width: 0; padding: 14px 16px; background: var(--paper); border-radius: 12px;
            border-top: 2px solid var(--mint); }
        .asset-class:nth-child(3n + 2) { border-color: var(--orange); }
        .asset-class:nth-child(3n) { border-color: var(--purple); }
        .asset-class h3 { margin: 0 0 6px; color: var(--blue); font-size: 16px; }
        .asset-list { margin: 0; padding: 0; list-style: none; }
        .asset-row { display: flex; justify-content: space-between; align-items: baseline; gap: 10px;
            padding: 8px 0; border-top: 1px solid var(--line); font-size: 16px; }
        .asset-reading { display: flex; align-items: baseline; gap: 10px; text-align: right; }
        .asset-value { font-weight: 650; font-variant-numeric: tabular-nums; }
        .move { font-weight: 650; white-space: nowrap; font-variant-numeric: tabular-nums; }
        .arrow { display: inline-block; font-size: 1.35em; line-height: 1; vertical-align: -.1em; }
        .move-up { color: var(--mint); }
        .move-down { color: var(--red); }
        .move-flat, .unavailable { color: var(--muted); }

        .news-list { display: grid; gap: 14px; margin: 0; padding: 0; list-style: none; }
        .news-card { padding: 18px 20px; background: var(--paper); border-radius: 14px; color: var(--ink); }
        .news-card h3, .top-news h3 { margin: 0 0 6px; }
        .news-card h3 { font-size: 20px; line-height: 1.3; letter-spacing: -.01em; }
        .news-text { margin: 0 0 10px; color: var(--ink); font-size: 17px; line-height: 1.55; }
        .citation { margin-top: 4px; color: var(--muted); font-size: 14px; }
        .citation summary { color: var(--blue); cursor: pointer; }
        .citation summary a { color: inherit; }

        .two-col { display: grid; grid-template-columns: 1.15fr .85fr; gap: 22px; align-items: start; margin-top: 36px; }
        .two-col .report-section { margin-top: 0; }
        .group-title { margin: 0 0 10px; color: var(--blue); font-size: 18px; font-weight: 700; }
        .regional-group + .regional-group { margin-top: 18px; }
        .empty-state { margin: 0; padding: 10px 0; color: var(--muted); font-size: 15px; }

        .report-footer { margin-top: 40px; padding: 14px 0; border-top: 1px solid var(--line);
            color: var(--muted); font-size: 13px; }
        @media (max-width: 860px) {
            .index-board { grid-template-columns: repeat(2, minmax(0, 1fr)); }
            .two-col { grid-template-columns: 1fr; }
        }
        @media (max-width: 560px) {
            .page-shell { padding: 0 16px 28px; }
            .news-card h3 { font-size: 19px; }
            .top-news-banner { padding: 16px; }
        }
    """
}
