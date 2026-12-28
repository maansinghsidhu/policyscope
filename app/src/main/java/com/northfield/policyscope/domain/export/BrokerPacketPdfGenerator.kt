package com.northfield.policyscope.domain.export

import android.content.Context
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.Paint
import android.graphics.Typeface
import android.graphics.pdf.PdfDocument
import com.northfield.policyscope.domain.engine.PolicyComparisonEngine
import com.northfield.policyscope.domain.model.ClaimScenarioType
import com.northfield.policyscope.domain.model.CoverageGapFlag
import com.northfield.policyscope.domain.model.CoverageMatrixRow
import com.northfield.policyscope.domain.model.PolicyProfile
import java.io.File
import java.io.FileOutputStream

data class BrokerPacketRequest(
    val policyA: PolicyProfile,
    val policyB: PolicyProfile,
    val policyC: PolicyProfile?,
    val rows: List<CoverageMatrixRow>,
    val gaps: List<CoverageGapFlag>,
    val scenario: ClaimScenarioType,
    val grossLossUsd: Double,
)

private class PdfPaintSet(
    val header: Paint,
    val subHeader: Paint,
    val body: Paint,
    val alert: Paint,
    val line: Paint,
)

object BrokerPacketPdfGenerator {

    private const val PAGE_WIDTH = 612
    private const val PAGE_HEIGHT = 792
    private const val MARGIN_X = 36f
    private const val MAX_ROWS_PER_PAGE = 22

    fun generatePacketPdf(
        context: Context,
        request: BrokerPacketRequest,
    ): File {
        val outDir = File(context.cacheDir, "exports").apply { mkdirs() }
        val outFile = File(outDir, "PolicyScope_Broker_Comparison_Packet.pdf")
        val document = PdfDocument()
        val pageInfo = PdfDocument.PageInfo.Builder(PAGE_WIDTH, PAGE_HEIGHT, 1).create()
        val page = document.startPage(pageInfo)

        renderPacketContent(page.canvas, request)

        document.finishPage(page)
        FileOutputStream(outFile).use { stream -> document.writeTo(stream) }
        document.close()
        return outFile
    }

    private fun renderPacketContent(
        canvas: Canvas,
        request: BrokerPacketRequest,
    ) {
        val paints = PdfPaintSet(
            header = createPaint("#0F172A", 18f, Typeface.SANS_SERIF, Typeface.BOLD),
            subHeader = createPaint("#0369A1", 11f, Typeface.SANS_SERIF, Typeface.BOLD),
            body = createPaint("#1E293B", 9.5f, Typeface.MONOSPACE, Typeface.NORMAL),
            alert = createPaint("#DC2626", 9.5f, Typeface.SANS_SERIF, Typeface.BOLD),
            line = Paint().apply {
                color = Color.parseColor("#CBD5E1")
                strokeWidth = 1f
            },
        )

        var y = 44f
        canvas.drawText("PolicyScope — Coverage & Renewal Negotiation Packet", MARGIN_X, y, paints.header)
        y += 18f
        val simLoss = PolicyComparisonEngine.formatCurrency(request.grossLossUsd)
        val sub = "Scenario: ${request.scenario.name} ($simLoss) | " +
            "${request.policyA.carrierName} vs ${request.policyB.carrierName}"
        canvas.drawText(sub, MARGIN_X, y, paints.subHeader)
        y += 12f
        canvas.drawLine(MARGIN_X, y, PAGE_WIDTH - MARGIN_X, y, paints.line)
        y += 20f

        y = drawMatrixSection(canvas, request, y, paints)
        drawGapsSection(canvas, request.gaps, y, paints)
    }

    private fun drawMatrixSection(
        canvas: Canvas,
        request: BrokerPacketRequest,
        startY: Float,
        paints: PdfPaintSet,
    ): Float {
        var y = startY
        canvas.drawText("COVERAGE MATRIX", MARGIN_X, y, paints.subHeader)
        y += 14f
        canvas.drawText("Metric", MARGIN_X, y, paints.body)
        canvas.drawText(request.policyA.carrierName.take(18), 205f, y, paints.body)
        canvas.drawText(request.policyB.carrierName.take(18), 340f, y, paints.body)
        canvas.drawText("Delta", 485f, y, paints.body)
        y += 6f
        canvas.drawLine(MARGIN_X, y, PAGE_WIDTH - MARGIN_X, y, paints.line)
        y += 14f

        for (row in request.rows.take(MAX_ROWS_PER_PAGE)) {
            canvas.drawText(row.rowType.name.replace('_', ' ').take(24), MARGIN_X, y, paints.body)
            canvas.drawText(row.policyAValue.take(18), 205f, y, paints.body)
            canvas.drawText(row.policyBValue.take(18), 340f, y, paints.body)
            canvas.drawText(row.deltaBadge.take(12), 485f, y, paints.body)
            y += 15f
        }
        val cPolicy = request.policyC
        if (cPolicy != null) {
            y += 8f
            val cLabel = "3rd Carrier Benchmark: ${cPolicy.carrierName} (${cPolicy.policyNumber})"
            canvas.drawText(cLabel, MARGIN_X, y, paints.body)
            y += 16f
        }
        return y
    }

    private fun drawGapsSection(
        canvas: Canvas,
        gaps: List<CoverageGapFlag>,
        startY: Float,
        paints: PdfPaintSet,
    ) {
        var y = startY + 10f
        canvas.drawLine(MARGIN_X, y, PAGE_WIDTH - MARGIN_X, y, paints.line)
        y += 18f
        canvas.drawText("BROKER / AGENT ACTION ITEMS", MARGIN_X, y, paints.subHeader)
        y += 16f
        for (gap in gaps.take(8)) {
            val riskText = PolicyComparisonEngine.formatCurrency(gap.estimatedRiskUsd)
            val line = "[${gap.severity.name}] ${gap.carrierName}: " +
                "${gap.code.name.replace('_', ' ')} (Est. $riskText)"
            canvas.drawText(line, MARGIN_X, y, paints.alert)
            y += 15f
            if (y > PAGE_HEIGHT - 36f) break
        }
    }

    private fun createPaint(
        hex: String,
        size: Float,
        family: Typeface,
        style: Int,
    ): Paint =
        Paint().apply {
            color = Color.parseColor(hex)
            textSize = size
            typeface = Typeface.create(family, style)
            isAntiAlias = true
        }
}
