package com.marketbrief

import com.marketbrief.adapters.llm.LangChain4jClaimSupportJudge
import com.marketbrief.adapters.llm.LangChain4jNewsItemExtractor
import com.marketbrief.adapters.llm.OpenAiCompatibleConfig
import com.marketbrief.adapters.marketdata.CnbcQuoteFetcher
import com.marketbrief.adapters.marketdata.CompositeMarketDataFetcher
import com.marketbrief.adapters.marketdata.YahooQuoteFetcher
import com.marketbrief.adapters.news.CompositeNewsSource
import com.marketbrief.adapters.news.GdeltNewsSource
import com.marketbrief.adapters.news.JsonCorpusNewsSource
import com.marketbrief.adapters.news.JsonGoldSet
import com.marketbrief.adapters.news.RssNewsSource
import com.marketbrief.adapters.report.JsonEvalCheckpointStore
import com.marketbrief.adapters.report.JsonEvalStore
import com.marketbrief.adapters.report.JsonReportStore
import com.marketbrief.adapters.report.MarkdownEvalHistoryStore
import com.marketbrief.application.GenerateDailyReport
import com.marketbrief.application.RunEval
import com.marketbrief.config.ApplicationConfig
import com.marketbrief.config.ApplicationConfigLoader
import com.marketbrief.domain.AssetClass
import com.marketbrief.domain.ReportInstruments
import com.marketbrief.http.ReportDependencies
import com.marketbrief.scheduling.DailyReportScheduler
import io.ktor.client.HttpClient
import io.ktor.client.engine.cio.CIO
import java.nio.file.Path
import java.time.Clock
import java.time.LocalDate

object CompositionRoot {

    fun generateDailyReport(
        config: ApplicationConfig = ApplicationConfigLoader.load(),
        env: Map<String, String> = System.getenv(),
        httpClient: HttpClient = HttpClient(CIO),
    ): GenerateDailyReport {
        val dependencies = build(config, env, httpClient)
        return dependencies.generateDailyReport
    }

    fun build(
        config: ApplicationConfig = ApplicationConfigLoader.load(),
        env: Map<String, String> = System.getenv(),
        httpClient: HttpClient = HttpClient(CIO),
    ): ReportDependencies {
        val marketDataFetcher = CompositeMarketDataFetcher(
            primary = YahooQuoteFetcher(httpClient),
            fallbacks = mapOf(AssetClass.FIXED_INCOME to listOf(CnbcQuoteFetcher(httpClient))),
        )
        val reportStore = JsonReportStore(Path.of(config.storage.reportsDir))
        val evalStore = JsonEvalStore(
            Path.of(config.storage.evalsDir),
            latestDirectory = Path.of(config.storage.latestEvalsDir),
        )
        val newsSource = CompositeNewsSource(listOf(RssNewsSource(httpClient), GdeltNewsSource(httpClient)))
        val evalNewsSource = JsonCorpusNewsSource.fromResource()
        val llmConfig = config.toOpenAiCompatibleConfig(env)
        val extractor = LangChain4jNewsItemExtractor.fromConfig(llmConfig)
        val claimSupportJudge = LangChain4jClaimSupportJudge.fromConfig(
            config.toClaimSupportJudgeConfig(env),
        )
        val generateDailyReport = GenerateDailyReport(
            marketDataFetcher = marketDataFetcher,
            newsSource = newsSource,
            extractor = extractor,
            reportStore = reportStore,
            instruments = ReportInstruments.all,
        )
        return ReportDependencies(
            generateDailyReport,
            reportStore,
            RunEval(
                evalNewsSource,
                extractor,
                evalStore,
                JsonGoldSet.fromResource(),
                claimSupportJudge,
                checkpointStore = JsonEvalCheckpointStore(Path.of(config.storage.evalsDir)),
                evalHistoryStore = MarkdownEvalHistoryStore(
                    Path.of(config.storage.evalHistoryFile),
                    extractionModel = llmConfig.model,
                    claimSupportJudgeModel = config.llm.claimSupportJudgeModel ?: llmConfig.model,
                ),
            ),
            evalStore,
        )
    }

    fun scheduler(generateDailyReport: GenerateDailyReport, clock: Clock = Clock.systemUTC()): DailyReportScheduler {
        val zone = DailyReportScheduler.REPORT_ZONE
        return DailyReportScheduler(
            clock = clock,
            zone = zone,
            triggerTime = DailyReportScheduler.REPORT_TIME,
            action = {
                if (ReportCalendar.isReportDay(LocalDate.now(clock.withZone(zone)))) {
                    generateDailyReport.generate()
                }
            },
        )
    }
}

fun ApplicationConfig.toOpenAiCompatibleConfig(env: Map<String, String> = System.getenv()): OpenAiCompatibleConfig {
    val apiKey = env[llm.apiKeyEnv]?.takeIf { it.isNotBlank() }
        ?: throw IllegalStateException(
            "Missing LLM API key: environment variable ${llm.apiKeyEnv} is not set. " +
                "Inject it with 1Password: op run --env-file=config/secrets.env -- <command>",
        )
    return OpenAiCompatibleConfig(
        baseUrl = llm.baseUrl,
        model = llm.model,
        apiKey = apiKey,
        requestTimeoutSeconds = llm.requestTimeoutSeconds,
        maxRetries = llm.maxRetries,
        inputCostPerMillionUsd = llm.inputCostPerMillionUsd,
        outputCostPerMillionUsd = llm.outputCostPerMillionUsd,
    )
}

fun ApplicationConfig.toClaimSupportJudgeConfig(env: Map<String, String> = System.getenv()): OpenAiCompatibleConfig {
    val extractionConfig = toOpenAiCompatibleConfig(env)
    return extractionConfig.copy(
        model = llm.claimSupportJudgeModel ?: extractionConfig.model,
        inputCostPerMillionUsd = llm.claimSupportJudgeInputCostPerMillionUsd
            ?: extractionConfig.inputCostPerMillionUsd,
        outputCostPerMillionUsd = llm.claimSupportJudgeOutputCostPerMillionUsd
            ?: extractionConfig.outputCostPerMillionUsd,
    )
}
