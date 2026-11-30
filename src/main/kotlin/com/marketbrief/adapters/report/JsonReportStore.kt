package com.marketbrief.adapters.report

import com.marketbrief.domain.Report
import com.marketbrief.domain.ReportStore
import com.marketbrief.reportformat.ReportMapper
import java.nio.file.Files
import java.nio.file.Path
import java.nio.file.StandardCopyOption
import java.time.LocalDate

class JsonReportStore(private val directory: Path) : ReportStore {

    override fun save(report: Report) {
        Files.createDirectories(directory)
        val target = pathFor(report.date)
        val temporary = Files.createTempFile(directory, "${report.date}-", ".tmp")
        try {
            Files.writeString(temporary, ReportMapper.encode(report))
            Files.move(
                temporary,
                target,
                StandardCopyOption.REPLACE_EXISTING,
                StandardCopyOption.ATOMIC_MOVE,
            )
        } catch (e: Exception) {
            Files.deleteIfExists(temporary)
            throw e
        }
    }

    override fun load(date: LocalDate): Report? {
        val path = pathFor(date)
        return if (Files.exists(path)) ReportMapper.decode(Files.readString(path)) else null
    }

    override fun loadLatest(): Report? {
        if (!Files.isDirectory(directory)) return null
        return Files.list(directory).use { paths ->
            paths.filter { it.fileName.toString().matches(REPORT_FILE_PATTERN) }
                .map { ReportMapper.decode(Files.readString(it)) }
                .max(Comparator.comparing(Report::date))
                .orElse(null)
        }
    }

    private fun pathFor(date: LocalDate): Path = directory.resolve("$date.json")

    private companion object {
        val REPORT_FILE_PATTERN = Regex("\\d{4}-\\d{2}-\\d{2}\\.json")
    }
}
