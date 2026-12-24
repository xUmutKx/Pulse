package com.umutk.pulse.duck

import android.content.Context
import com.eltavine.duckdetector.core.evidence.DetectionSeverity
import com.eltavine.duckdetector.core.evidence.InfoKind
import com.eltavine.duckdetector.core.report.DetectorResult
import com.eltavine.duckdetector.core.report.ReportBlock
import com.eltavine.duckdetector.sdk.DuckDetector

/** Found by name from [duckEngine] (kept in proguard-rules.pro). */
class DuckEngineImpl : DuckEngine {
    override val total: Int get() = DuckDetector.detectors.size

    override suspend fun scan(c: Context, onEach: (DuckItem) -> Unit) {
        DuckDetector.results(c.applicationContext).collect { onEach(item(it)) }
    }

    private fun item(r: DetectorResult): DuckItem {
        val level = when (r.status.severity) {
            DetectionSeverity.DANGER -> DuckLevel.DANGER
            DetectionSeverity.WARNING -> DuckLevel.WARNING
            DetectionSeverity.ALL_CLEAR -> DuckLevel.CLEAR
            DetectionSeverity.INFO -> if (r.status.infoKind == InfoKind.ERROR) DuckLevel.ERROR else DuckLevel.SUPPORT
        }
        val blocks = r.report.blocks.map { b ->
            b.title to when (b) {
                is ReportBlock.Rows -> b.rows.map { row -> "${row.label}: ${row.value}" + (row.detail?.let { "\n$it" } ?: "") }
                is ReportBlock.Bullets -> b.items
                is ReportBlock.Verbatim -> b.lines
            }
        }
        return DuckItem(r.id.value, r.report.title, level, r.report.verdict, r.report.quickFacts.map { it.label to it.value }, blocks)
    }
}
