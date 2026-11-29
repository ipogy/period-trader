package com.periodtrader.app.pdf

import android.graphics.Canvas
import android.graphics.Paint
import android.graphics.Typeface
import java.text.NumberFormat
import java.time.LocalDate
import kotlin.math.abs
import kotlin.math.round

internal object PdfSpec {
    const val PAGE_W = 595
    const val PAGE_H = 842
    const val MARGIN_X = 32f
    const val CONTENT_W = 531f
    const val BANNER_H = 68f
    const val CONT_BANNER_H = 44f
    const val CONT_START_Y = 62f
    const val RANK_BOX_W = 54f
    const val RANK_BOX_TOP = 11f
    const val RANK_BOX_BOTTOM = 57f
    const val RANK_BOX_RADIUS = 6f
    const val PAGE_TOP_Y = 54f
    const val SAFE_BOTTOM_Y = 796f
    const val FOOTER_RULE_Y = 808f
    const val FOOTER_TEXT_Y = 823f

    const val KPI_H = 48f
    const val KPI_GAP = 8f
    const val KPI_COLS = 4
    const val KPI_IDX_PNL = 1
    const val KPI_IDX_DCA = 3
    const val CHART_H = 148f
    const val BAR_H = 16f
    const val ROW_H = 17f
    const val SMALL_ROW_H = 15.5f
    const val SECTION_GAP = 14f
    const val ACCENT_BAR_W = 22f
    const val HEADING_ACCENT_W = 64f
    const val HEADING_DROP = 5f
    const val HEADING_NEXT = 12f
    const val RULE_HEAVY = 1.6f
    const val RULE_BANNER = 2.5f
    const val RULE_MID = 0.75f
    const val RULE_LIGHT = 0.9f
    const val CARD_RADIUS = 4f
    const val HUNDRED_PCT = 100.0
    const val NEUTRAL_PCT_EPS = 0.05
    const val YEN_HALF_EPS = 0.5
    const val YEN_PER_MAN = 10_000.0
    const val HALF_FLOAT = 0.5f

    const val PAD_XS = 4f
    const val PAD_SM = 6f
    const val PAD_MD = 12f
    const val TEXT_ROW_DY = 12f
    const val TEXT_SMALL_DY = 11f
    const val HEADER_LINE_DY = 17f
    const val SMALL_HEADER_LINE_DY = 15.5f
    const val CALLOUT_PAD_X = 24f
    const val CALLOUT_LINE_H = 13.5f
    const val CALLOUT_MIN_H = 30f
    const val CALLOUT_BAR_W = 3.5f

    const val FONT_TITLE = 16f
    const val FONT_H1 = 12f
    const val FONT_SEC = 11.5f
    const val FONT_SUB = 9.2f
    const val FONT_BODY = 8.8f
    const val FONT_TH = 8.2f
    const val FONT_KPI_VAL = 11.5f
    const val FONT_KPI_LBL = 7.6f
    const val FONT_SMALL = 7.8f
    const val FONT_RANK = 21f
    const val FONT_RANK_TAG = 7.5f

    const val NAVY_BG = 0xFF0B1324.toInt()
    const val INK_PRIMARY = 0xFF0F172A.toInt()
    const val INK_BODY = 0xFF334155.toInt()
    const val INK_MUTED = 0xFF64748B.toInt()
    const val SURFACE_LIGHT = 0xFFF8FAFC.toInt()
    const val SURFACE_ALT = 0xFFF1F5F9.toInt()
    const val BORDER_LIGHT = 0xFFCBD5E1.toInt()
    const val GOLD_BANNER = 0xFFF59E0B.toInt()
    const val GOLD_TEXT = 0xFFB45309.toInt()
    const val TEAL_TEXT = 0xFF0F766E.toInt()
    const val INDIGO_LINE = 0xFF4F46E5.toInt()
    const val POSITIVE_GREEN = 0xFF047857.toInt()
    const val NEGATIVE_CRIMSON = 0xFFBE123C.toInt()
    const val WHITE = 0xFFFFFFFF.toInt()
    const val BANNER_SUB_TEXT = 0xFFE2E8F0.toInt()
    const val GOLD_WASH_ALPHA = 28
    const val GOLD_R = 245
    const val GOLD_G = 158
    const val GOLD_B = 11
    const val ALLOC_BAR_SLATE = 0xFF0EA5E9.toInt()
}

internal object PdfTypography {
    fun serifBold(color: Int, size: Float): Paint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        this.color = color
        textSize = size
        typeface = Typeface.create(Typeface.SERIF, Typeface.BOLD)
    }

    fun sans(color: Int, size: Float, bold: Boolean = false): Paint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        this.color = color
        textSize = size
        typeface = if (bold) Typeface.create(Typeface.SANS_SERIF, Typeface.BOLD) else Typeface.SANS_SERIF
    }

    fun mono(color: Int, size: Float, bold: Boolean = false): Paint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        this.color = color
        textSize = size
        typeface = if (bold) Typeface.create(Typeface.MONOSPACE, Typeface.BOLD) else Typeface.MONOSPACE
    }

    fun stroke(color: Int, width: Float): Paint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        this.color = color
        style = Paint.Style.STROKE
        strokeWidth = width
    }

    fun fill(color: Int): Paint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        this.color = color
        style = Paint.Style.FILL
    }
}

internal object PdfPrimitives {
    fun formatJpy(amount: Double, numFmt: NumberFormat, showSign: Boolean = false): String {
        val rounded = round(amount).toLong()
        val absStr = numFmt.format(abs(rounded))
        return when {
            rounded < 0L -> "-¥$absStr"
            showSign && rounded > 0L -> "+¥$absStr"
            else -> "¥$absStr"
        }
    }

    fun drawRightText(canvas: Canvas, text: String, rightX: Float, y: Float, paint: Paint) {
        val w = paint.measureText(text)
        canvas.drawText(text, rightX - w, y, paint)
    }

    fun drawBooktabsRule(canvas: Canvas, y: Float, heavy: Boolean = true) {
        val p = PdfTypography.stroke(PdfSpec.INK_PRIMARY, if (heavy) PdfSpec.RULE_HEAVY else PdfSpec.RULE_MID)
        canvas.drawLine(PdfSpec.MARGIN_X, y, PdfSpec.MARGIN_X + PdfSpec.CONTENT_W, y, p)
    }

    fun drawSectionHeading(canvas: Canvas, y: Float, numTag: String, title: String): Float {
        val tagPaint = PdfTypography.mono(PdfSpec.GOLD_TEXT, PdfSpec.FONT_H1, bold = true)
        val titlePaint = PdfTypography.serifBold(PdfSpec.INK_PRIMARY, PdfSpec.FONT_SEC)
        canvas.drawText(numTag, PdfSpec.MARGIN_X, y, tagPaint)
        canvas.drawText(title, PdfSpec.MARGIN_X + PdfSpec.ACCENT_BAR_W, y, titlePaint)
        val ruleY = y + PdfSpec.HEADING_DROP
        canvas.drawLine(
            PdfSpec.MARGIN_X,
            ruleY,
            PdfSpec.MARGIN_X + PdfSpec.CONTENT_W,
            ruleY,
            PdfTypography.stroke(PdfSpec.BORDER_LIGHT, PdfSpec.RULE_LIGHT)
        )
        canvas.drawLine(
            PdfSpec.MARGIN_X,
            ruleY,
            PdfSpec.MARGIN_X + PdfSpec.HEADING_ACCENT_W,
            ruleY,
            PdfTypography.stroke(PdfSpec.GOLD_BANNER, PdfSpec.RULE_HEAVY)
        )
        return ruleY + PdfSpec.HEADING_NEXT
    }

    fun drawPageFooter(canvas: Canvas, scenarioTitle: String, pageNum: Int) {
        canvas.drawLine(
            PdfSpec.MARGIN_X,
            PdfSpec.FOOTER_RULE_Y,
            PdfSpec.MARGIN_X + PdfSpec.CONTENT_W,
            PdfSpec.FOOTER_RULE_Y,
            PdfTypography.stroke(PdfSpec.BORDER_LIGHT, PdfSpec.RULE_MID)
        )
        val footerPaint = PdfTypography.sans(PdfSpec.INK_MUTED, PdfSpec.FONT_SMALL)
        val issueDate = LocalDate.now().toString().replace('-', '/')
        canvas.drawText(
            "時限トレード (PeriodTrader) 公式戦績報告書 ｜ $scenarioTitle ｜ 発行 $issueDate",
            PdfSpec.MARGIN_X,
            PdfSpec.FOOTER_TEXT_Y,
            footerPaint
        )
        drawRightText(
            canvas,
            "Page $pageNum",
            PdfSpec.MARGIN_X + PdfSpec.CONTENT_W,
            PdfSpec.FOOTER_TEXT_Y,
            PdfTypography.mono(PdfSpec.INK_MUTED, PdfSpec.FONT_SMALL, bold = true)
        )
    }

    fun wrapText(text: String, paint: Paint, maxWidth: Float): List<String> {
        if (text.isBlank()) return emptyList()
        val lines = mutableListOf<String>()
        var start = 0
        while (start < text.length) {
            val count = paint.breakText(text, start, text.length, true, maxWidth, null).coerceAtLeast(1)
            lines += text.substring(start, start + count)
            start += count
        }
        return lines
    }

    fun clipToWidth(text: String, paint: Paint, maxWidth: Float): String {
        if (paint.measureText(text) <= maxWidth) return text
        val ellipW = paint.measureText("...")
        val count = paint.breakText(text, true, (maxWidth - ellipW).coerceAtLeast(PdfSpec.PAD_XS), null)
        return text.take(count) + "..."
    }
}
