package com.marketbrief

import com.marketbrief.adapters.report.JsonReportStore
import com.marketbrief.config.ApplicationConfigLoader
import com.marketbrief.http.ReportDependencies
import com.marketbrief.http.ReportHtml
import com.marketbrief.http.evalRoutes
import com.marketbrief.http.reportRoutes
import com.marketbrief.reportformat.ReportMapper
import io.ktor.client.HttpClient
import io.ktor.client.engine.cio.CIO
import io.ktor.serialization.kotlinx.json.json
import io.ktor.server.application.Application
import io.ktor.server.application.install
import io.ktor.server.engine.embeddedServer
import io.ktor.server.netty.Netty
import io.ktor.server.plugins.contentnegotiation.ContentNegotiation
import io.ktor.server.response.respondText
import io.ktor.server.routing.get
import io.ktor.server.routing.routing
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.cancel
import kotlinx.coroutines.launch
import kotlinx.coroutines.runBlocking
import java.nio.file.Files
import java.nio.file.Path
import java.nio.file.StandardCopyOption
import java.time.Clock
import java.time.LocalDate
import java.time.ZoneId

fun main(args: Array<String>) {
    if (args.isNotEmpty()) {
        require(args.contentEquals(arrayOf("generate-report"))) { "Usage: generate-report" }
        runBlocking { generateAndPublish() }
        return
    }
    val port = resolvePort(System.getenv("PORT"))
    val httpClient = HttpClient(CIO)
    val applicationScope = CoroutineScope(SupervisorJob() + Dispatchers.Default)
    try {
        val dependencies = CompositionRoot.build(httpClient = httpClient)
        applicationScope.launch {
            CompositionRoot.scheduler(dependencies.generateDailyReport).run()
        }
        embeddedServer(Netty, port = port, host = "0.0.0.0") { module(dependencies) }
            .start(wait = true)
    } finally {
        applicationScope.cancel()
        httpClient.close()
    }
}

private suspend fun generateAndPublish() {
    val zone = ZoneId.of("Europe/Berlin")
    val today = LocalDate.now(Clock.system(zone))
    val reportDateOverride = System.getenv("REPORT_DATE")
        ?.takeIf { it.isNotBlank() }
        ?.let(LocalDate::parse)
    if (reportDateOverride == null && !ReportCalendar.isReportDay(today)) {
        println("Skipping report generation for $today")
        return
    }
    val reportDate = reportDateOverride ?: today.minusDays(1)
    val reportsDir = Path.of(ApplicationConfigLoader.load().storage.reportsDir)
    val reports = JsonReportStore(reportsDir)
    val httpClient = HttpClient(CIO)
    try {
        val existing = reports.load(reportDate)
        val report = existing
            ?: CompositionRoot.generateDailyReport(httpClient = httpClient).generate(reportDate)
        StaticReportSite(reportsDir).publish()
        if (existing != null) {
            println("Report $reportDate already exists; published without generating")
        } else {
            println("Generated and published report for ${report.date}")
        }
    } finally {
        httpClient.close()
    }
}

private class StaticReportSite(private val reportsDirectory: Path) {
    fun publish() {
        val reports = JsonReportStore(reportsDirectory)
        val datedFiles = Files.list(reportsDirectory).use { paths ->
            paths.filter { it.fileName.toString().matches(Regex("\\d{4}-\\d{2}-\\d{2}\\.json")) }
                .toList()
        }
        val dates = datedFiles.map { LocalDate.parse(it.fileName.toString().removeSuffix(".json")) }.sortedDescending()
        val latestDate = dates.firstOrNull() ?: return
        val retained = dates.filter { !it.isBefore(latestDate.minusDays(29)) }.toSet()
        dates.filterNot { it in retained }.forEach { Files.deleteIfExists(reportsDirectory.resolve("$it.json")) }
        val siteDirectory = Path.of("site")
        val archiveDirectory = siteDirectory.resolve("reports")
        Files.createDirectories(archiveDirectory)
        Files.list(archiveDirectory).use { paths -> paths.forEach { Files.deleteIfExists(it) } }
        retained.sortedDescending().forEach { date ->
            val report = reports.load(date) ?: return@forEach
            val html = ReportHtml.render(ReportMapper.toDto(report))
            Files.writeString(archiveDirectory.resolve("$date.html"), html)
            Files.copy(
                reportsDirectory.resolve("$date.json"),
                archiveDirectory.resolve("$date.json"),
                StandardCopyOption.REPLACE_EXISTING,
            )
        }
        val retainedDates = retained.sortedDescending().map(LocalDate::toString)
        val manifest = retainedDates.joinToString(separator = ",", prefix = "[", postfix = "]") { "\"$it\"" }
        Files.writeString(archiveDirectory.resolve("index.json"), "{\"reports\":$manifest}\n")
        val latest = retained.maxOrNull()?.let(reports::load) ?: return
        val index = ReportHtml.render(ReportMapper.toDto(latest), retainedDates)
        Files.writeString(siteDirectory.resolve("index.html"), index)
    }
}

internal fun resolvePort(raw: String?): Int {
    if (raw == null) return 8080
    val port = raw.toIntOrNull()
    require(port != null && port in 1..65535) {
        "PORT must be an integer between 1 and 65535, got '$raw'"
    }
    return port
}

fun Application.module(dependencies: ReportDependencies) {
    install(ContentNegotiation) {
        json(ReportMapper.format)
    }
    routing {
        get("/health") {
            call.respondText("ok")
        }
        reportRoutes(dependencies)
        evalRoutes(dependencies)
    }
}
