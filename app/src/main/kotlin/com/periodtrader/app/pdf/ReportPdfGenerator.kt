package com.periodtrader.app.pdf

import android.content.ContentValues
import android.content.Context
import android.graphics.Canvas
import android.graphics.pdf.PdfDocument
import android.net.Uri
import android.os.Build
import android.os.Environment
import android.provider.MediaStore
import androidx.core.content.FileProvider
import com.periodtrader.app.domain.engine.MarketDataLookup
import com.periodtrader.app.domain.engine.TradingSimulationEngine
import com.periodtrader.app.domain.model.SaveSlotState
import java.io.File
import java.io.FileOutputStream
import java.text.NumberFormat
import java.time.LocalDate
import java.time.format.DateTimeFormatter
import java.util.Locale

data class PdfExportResult(
    val displayPath: String,
    val fileName: String,
    val pageCount: Int,
    val contentUri: String? = null
)

internal interface PdfDocumentSink {
    fun beginPage(width: Int, height: Int, pageNum: Int): Canvas
    fun endPage()
}

private class AndroidPdfDocumentSink(private val doc: PdfDocument) : PdfDocumentSink {
    private var openPage: PdfDocument.Page? = null

    override fun beginPage(width: Int, height: Int, pageNum: Int): Canvas {
        val page = doc.startPage(PdfDocument.PageInfo.Builder(width, height, pageNum).create())
        openPage = page
        return page.canvas
    }

    override fun endPage() {
        openPage?.let { doc.finishPage(it) }
        openPage = null
    }
}

internal class PdfPageCursor(private val sink: PdfDocumentSink, private val slot: SaveSlotState) {
    var pageNumber: Int = 1
        private set
    var canvas: Canvas = sink.beginPage(PdfSpec.PAGE_W, PdfSpec.PAGE_H, 1)
        private set
    var y: Float = PdfSpec.PAGE_TOP_Y

    fun ensureSpace(neededHeight: Float, onNewPageHeader: ((Canvas) -> Float)? = null) {
        if (y + neededHeight > PdfSpec.SAFE_BOTTOM_Y) {
            PdfPrimitives.drawPageFooter(canvas, slot.title, pageNumber)
            sink.endPage()
            pageNumber++
            canvas = sink.beginPage(PdfSpec.PAGE_W, PdfSpec.PAGE_H, pageNumber)
            y = PdfSpec.CONT_START_Y
            drawContinuationBanner(canvas, slot, pageNumber)
            if (onNewPageHeader != null) {
                y = onNewPageHeader(canvas)
            }
        }
    }

    fun finishAll() {
        PdfPrimitives.drawPageFooter(canvas, slot.title, pageNumber)
        sink.endPage()
    }

    private fun drawContinuationBanner(canvas: Canvas, state: SaveSlotState, page: Int) {
        canvas.drawRect(
            0f,
            0f,
            PdfSpec.PAGE_W.toFloat(),
            PdfSpec.CONT_BANNER_H,
            PdfTypography.fill(PdfSpec.NAVY_BG)
        )
        canvas.drawLine(
            0f,
            PdfSpec.CONT_BANNER_H,
            PdfSpec.PAGE_W.toFloat(),
            PdfSpec.CONT_BANNER_H,
            PdfTypography.stroke(PdfSpec.GOLD_BANNER, PdfSpec.RULE_BANNER)
        )
        canvas.drawText(
            "PERIOD TRADER ｜ ポートフォリオ明細・約定履歴",
            PdfSpec.MARGIN_X,
            PdfSpec.CONT_BANNER_H * PdfSpec.HALF_FLOAT + PdfSpec.PAD_XS,
            PdfTypography.serifBold(PdfSpec.WHITE, PdfSpec.FONT_H1)
        )
        PdfPrimitives.drawRightText(
            canvas,
            "${state.title} (P.$page)",
            PdfSpec.MARGIN_X + PdfSpec.CONTENT_W,
            PdfSpec.CONT_BANNER_H * PdfSpec.HALF_FLOAT + PdfSpec.PAD_XS,
            PdfTypography.sans(PdfSpec.BANNER_SUB_TEXT, PdfSpec.FONT_SUB)
        )
    }
}

/** Coordinates multi-page A4 executive, chart, holdings, and trade ledger PDF generation. */
object ReportPdfGenerator {
    fun exportReport(context: Context, saveState: SaveSlotState, lookup: MarketDataLookup): PdfExportResult {
        val doc = PdfDocument()
        val totalPages = renderToSink(saveState, lookup, AndroidPdfDocumentSink(doc))

        val dateStamp = LocalDate.now().format(DateTimeFormatter.BASIC_ISO_DATE)
        val fileName = "PeriodTrader_Report_${saveState.slotIndex + 1}_$dateStamp.pdf"
        val writeOut = writePdfToDownloadsOrAppFiles(context, doc, fileName)
        doc.close()
        return PdfExportResult(
            displayPath = writeOut.first,
            fileName = writeOut.second,
            pageCount = totalPages,
            contentUri = writeOut.third
        )
    }

    internal fun renderToSink(saveState: SaveSlotState, lookup: MarketDataLookup, sink: PdfDocumentSink): Int {
        val numFmt = NumberFormat.getNumberInstance(Locale.JAPAN)
        val curDate = LocalDate.parse(saveState.currentDateIso)
        val totalEq = TradingSimulationEngine.computeTotalEquityJpy(saveState, curDate, lookup)
        val rank = TradingSimulationEngine.computeRank(saveState, curDate, lookup)
        val pureTotal = totalEq - saveState.cumulativePrincipalJpy

        val cursor = PdfPageCursor(sink, saveState)
        PdfCoverPageDrawer.drawSummaryCoverPage(cursor, saveState, totalEq, pureTotal, rank.label, numFmt)
        cursor.ensureSpace(PdfSpec.PAGE_H.toFloat())
        PdfHoldingsAndTradesDrawer.drawHoldingsAndTradesSection(cursor, saveState, totalEq, curDate, lookup, numFmt)
        val totalPages = cursor.pageNumber
        cursor.finishAll()
        return totalPages
    }

    private fun writePdfToDownloadsOrAppFiles(
        context: Context,
        doc: PdfDocument,
        fileName: String
    ): Triple<String, String, String?> {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
            val values = ContentValues().apply {
                put(MediaStore.MediaColumns.DISPLAY_NAME, fileName)
                put(MediaStore.MediaColumns.MIME_TYPE, "application/pdf")
                put(MediaStore.MediaColumns.RELATIVE_PATH, Environment.DIRECTORY_DOWNLOADS)
            }
            val uri = context.contentResolver.insert(MediaStore.Downloads.EXTERNAL_CONTENT_URI, values)
            if (uri != null) {
                context.contentResolver.openOutputStream(uri)?.use { out -> doc.writeTo(out) }
                val actualName = resolveDisplayName(context, uri) ?: fileName
                return Triple("Downloads/$actualName", actualName, uri.toString())
            }
        }
        val dir = File(context.getExternalFilesDir(Environment.DIRECTORY_DOCUMENTS) ?: context.filesDir, "reports")
        dir.mkdirs()
        val outFile = File(dir, fileName)
        FileOutputStream(outFile).use { out -> doc.writeTo(out) }
        val fileUri = runCatching {
            FileProvider.getUriForFile(context, "${context.packageName}.fileprovider", outFile).toString()
        }.getOrNull()
        return Triple(outFile.absolutePath, fileName, fileUri)
    }

    private fun resolveDisplayName(context: Context, uri: Uri): String? =
        context.contentResolver.query(uri, arrayOf(MediaStore.MediaColumns.DISPLAY_NAME), null, null, null)?.use { c ->
            if (c.moveToFirst()) c.getString(0) else null
        }
}
