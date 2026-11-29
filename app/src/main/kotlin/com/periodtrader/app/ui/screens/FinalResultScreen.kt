package com.periodtrader.app.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.consumeWindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Description
import androidx.compose.material.icons.filled.Download
import androidx.compose.material.icons.filled.Flag
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material3.Icon
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.periodtrader.app.domain.engine.RankGrade
import com.periodtrader.app.domain.model.SaveSlotState
import com.periodtrader.app.domain.model.TurnSnapshot
import com.periodtrader.app.pdf.PdfExportResult
import com.periodtrader.app.ui.components.BenchmarkLegendRow
import com.periodtrader.app.ui.components.EquityBenchmarkChart
import com.periodtrader.app.ui.components.GamePillBadge
import com.periodtrader.app.ui.components.GameTopAppBar
import com.periodtrader.app.ui.components.PrimaryGoldButton
import com.periodtrader.app.ui.components.PrimaryTealButton
import com.periodtrader.app.ui.components.SelectablePillButton
import com.periodtrader.app.ui.components.StickyFooterContainer
import com.periodtrader.app.ui.state.formatJpy
import com.periodtrader.app.ui.state.formatSignedPct
import com.periodtrader.app.ui.theme.AmberGold
import com.periodtrader.app.ui.theme.BorderMuted
import com.periodtrader.app.ui.theme.CyanAccent
import com.periodtrader.app.ui.theme.CyanBg
import com.periodtrader.app.ui.theme.EmeraldUp
import com.periodtrader.app.ui.theme.GoldSoft
import com.periodtrader.app.ui.theme.LocalMarketColors
import com.periodtrader.app.ui.theme.MonoFontFamily
import com.periodtrader.app.ui.theme.OnGoldDark
import com.periodtrader.app.ui.theme.RoseDown
import com.periodtrader.app.ui.theme.SurfaceAlt
import com.periodtrader.app.ui.theme.SurfaceDark
import com.periodtrader.app.ui.theme.SurfaceDeep
import com.periodtrader.app.ui.theme.TextMuted
import com.periodtrader.app.ui.theme.TextPrimary
import com.periodtrader.app.ui.theme.TextSecondary
import com.periodtrader.app.ui.theme.VoidBg
import java.util.Locale
import kotlin.math.abs
import kotlin.math.max

private object ResultConst {
    const val PERCENT_HUNDRED = 100.0
}

/** Screen 10: Final Completed/Retired Evaluation & PDF Report Export (no return arrow or pause). */
@Composable
fun FinalResultScreen(
    slot: SaveSlotState,
    rank: RankGrade,
    totalEquityJpy: Double,
    pdfResult: PdfExportResult?,
    onDownloadPdf: () -> Unit,
    onReturnToTitle: () -> Unit,
    onReplayNewGame: () -> Unit
) {
    val turnSteps = slot.history.drop(1)
    val winTurns = turnSteps.count { it.pureReturnJpy > 0.0 }
    val winRatePct = if (turnSteps.isNotEmpty()) {
        (winTurns.toDouble() / turnSteps.size) * ResultConst.PERCENT_HUNDRED
    } else {
        0.0
    }
    val maxDrawdownPct = remember(slot.history) { computeMaxDrawdownPct(slot.history) }

    val topTitle = if (slot.retiredEarly) "最終戦績レポート（リタイア終了）" else "最終戦績レポート（完結）"
    val topSub = if (slot.retiredEarly) {
        "TURN ${slot.currentTurn} 時点記録確定・再開不可"
    } else {
        "全${turnSteps.size}ターン記録確定・過去再開不可"
    }

    Scaffold(
        containerColor = VoidBg,
        contentWindowInsets = WindowInsets.safeDrawing,
        topBar = {
            GameTopAppBar(
                title = topTitle,
                subtitle = topSub,
                titleColor = if (slot.retiredEarly) TextSecondary else GoldSoft
            )
        },
        bottomBar = { FinalResultFooter(pdfResult, onDownloadPdf, onReturnToTitle, onReplayNewGame) }
    ) { innerPadding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding)
                .consumeWindowInsets(innerPadding)
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 14.dp, vertical = 10.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            FinalRankHeroCard(slot, rank, totalEquityJpy, turnSteps.size)
            FinalEquityCurveCard(slot, maxDrawdownPct)
            FinalMetricsCard(slot, totalEquityJpy, maxDrawdownPct, winRatePct, winTurns, turnSteps.size)
            FinalPdfContentGuideCard()
        }
    }
}

@Composable
private fun FinalResultFooter(
    pdfResult: PdfExportResult?,
    onDownloadPdf: () -> Unit,
    onReturnToTitle: () -> Unit,
    onReplayNewGame: () -> Unit
) {
    StickyFooterContainer {
        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
            pdfResult?.let { res ->
                Text(
                    "PDF保存完了: ${res.displayPath} (${res.pageCount}ページ)",
                    color = EmeraldUp,
                    fontSize = 12.sp,
                    fontWeight = FontWeight.Bold
                )
            }
            PrimaryGoldButton("最終戦績レポート（PDF）を保存", Icons.Filled.Download, onClick = onDownloadPdf)
            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                SelectablePillButton("タイトルへ", false, onReturnToTitle, Modifier.weight(0.85f))
                PrimaryTealButton(
                    "新データで再挑戦",
                    Icons.Filled.PlayArrow,
                    onClick = onReplayNewGame,
                    modifier = Modifier.weight(1.35f)
                )
            }
        }
    }
}

@Composable
private fun FinalRankHeroCard(slot: SaveSlotState, rank: RankGrade, totalEquityJpy: Double, turnCount: Int) {
    val palette = LocalMarketColors.current
    val latest = slot.history.lastOrNull()
    val principal = max(1.0, slot.cumulativePrincipalJpy)
    val roiPct = ((totalEquityJpy - principal) / principal) * ResultConst.PERCENT_HUNDRED
    val vsLump = totalEquityJpy - (latest?.lumpSumBenchmarkEquityJpy ?: totalEquityJpy)
    val vsDca = totalEquityJpy - (latest?.dcaBenchmarkEquityJpy ?: totalEquityJpy)

    Surface(
        shape = RoundedCornerShape(18.dp),
        color = Color.Transparent,
        border = BorderStroke(2.dp, AmberGold),
        modifier = Modifier.fillMaxWidth().clip(RoundedCornerShape(18.dp)).background(
            Brush.linearGradient(listOf(Color(0xFF1E293B), SurfaceDeep, Color(0xFF2D1E07)))
        )
    ) {
        Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
            FinalRankHeaderRow(slot, rank, turnCount)
            Text(
                "${slot.config.startDateIso} 〜 ${slot.currentDateIso}（${slot.config.interval.labelJa}）",
                color = TextSecondary,
                fontSize = 12.sp,
                fontFamily = MonoFontFamily,
                maxLines = 1
            )
            val roiColor = when {
                abs(roiPct) < 0.05 -> TextSecondary
                roiPct > 0.0 -> palette.upColor
                else -> palette.downColor
            }
            FinalEquitySummaryBox(totalEquityJpy, principal, roiPct, roiColor)
            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                BenchmarkDuelChip("対 一括投資", vsLump, Modifier.weight(1f))
                BenchmarkDuelChip("対 定額積立", vsDca, Modifier.weight(1f))
            }
        }
    }
}

@Composable
private fun FinalRankHeaderRow(slot: SaveSlotState, rank: RankGrade, turnCount: Int) {
    val achTxt = slot.unlockedAchievements.take(2).joinToString("・").ifBlank { "相場の旅人" }
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
    ) {
        Column(modifier = Modifier.weight(1f).padding(end = 8.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
            if (slot.retiredEarly) {
                GamePillBadge(
                    "TURN ${slot.currentTurn} 途中終了",
                    SurfaceAlt,
                    TextSecondary,
                    BorderMuted,
                    Icons.Filled.Flag
                )
            } else {
                GamePillBadge(
                    "全${turnCount}ターン完走",
                    CyanBg,
                    CyanAccent,
                    CyanAccent,
                    Icons.Filled.CheckCircle
                )
            }
            Text("称号：$achTxt", color = GoldSoft, fontSize = 13.sp, fontWeight = FontWeight.Bold)
        }
        Surface(shape = RoundedCornerShape(16.dp), color = AmberGold, modifier = Modifier.size(84.dp)) {
            Column(
                modifier = Modifier.fillMaxSize(),
                verticalArrangement = Arrangement.Center,
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                Text("RANK", color = OnGoldDark, fontSize = 12.sp, fontWeight = FontWeight.ExtraBold)
                Text(
                    rank.label,
                    color = OnGoldDark,
                    fontSize = 32.sp,
                    fontWeight = FontWeight.ExtraBold,
                    fontFamily = MonoFontFamily
                )
            }
        }
    }
}

@Composable
private fun FinalEquitySummaryBox(totalEquityJpy: Double, principal: Double, roiPct: Double, roiColor: Color) {
    Row(
        modifier = Modifier.fillMaxWidth().clip(RoundedCornerShape(12.dp)).background(SurfaceDeep).padding(12.dp),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.Bottom
    ) {
        Column {
            Text("最終総資産評価額", color = TextMuted, fontSize = 12.sp)
            Text(
                formatJpy(totalEquityJpy),
                color = TextPrimary,
                fontSize = 26.sp,
                fontWeight = FontWeight.ExtraBold,
                fontFamily = MonoFontFamily
            )
        }
        Column(horizontalAlignment = Alignment.End) {
            Text("元本 ${formatJpy(principal)}", color = TextMuted, fontSize = 12.sp)
            Text(
                "純益 ${formatSignedPct(roiPct)}",
                color = roiColor,
                fontSize = 15.sp,
                fontWeight = FontWeight.ExtraBold,
                fontFamily = MonoFontFamily
            )
        }
    }
}

@Composable
private fun FinalEquityCurveCard(slot: SaveSlotState, maxDrawdownPct: Double) {
    Surface(
        shape = RoundedCornerShape(14.dp),
        color = SurfaceDark,
        border = BorderStroke(1.2.dp, BorderMuted),
        modifier = Modifier.fillMaxWidth()
    ) {
        Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                Text("全期間資産推移・対ベンチマーク", color = TextPrimary, fontSize = 13.sp, fontWeight = FontWeight.Bold)
                Text(
                    "最大DD ${formatSignedPct(maxDrawdownPct)}",
                    color = RoseDown,
                    fontSize = 12.sp,
                    fontWeight = FontWeight.Bold,
                    fontFamily = MonoFontFamily
                )
            }
            BenchmarkLegendRow()
            EquityBenchmarkChart(history = slot.history)
        }
    }
}

@Composable
private fun FinalMetricsCard(
    slot: SaveSlotState,
    totalEquityJpy: Double,
    maxDrawdownPct: Double,
    winRatePct: Double,
    winTurns: Int,
    turnCount: Int
) {
    val palette = LocalMarketColors.current
    val pureProfit = totalEquityJpy - max(1.0, slot.cumulativePrincipalJpy)
    Surface(
        shape = RoundedCornerShape(16.dp),
        color = SurfaceDark,
        border = BorderStroke(1.2.dp, BorderMuted),
        modifier = Modifier.fillMaxWidth()
    ) {
        Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
            Text(
                "通算運用パフォーマンス・税引後サマリー",
                color = TextPrimary,
                fontSize = 14.sp,
                fontWeight = FontWeight.Bold
            )
            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                StatMetricBox(
                    "純運用利益",
                    formatJpy(pureProfit, true),
                    if (pureProfit >=
                        0
                    ) {
                        palette.upColor
                    } else {
                        palette.downColor
                    },
                    Modifier.weight(1f)
                )
                StatMetricBox("最大ドローダウン", formatSignedPct(maxDrawdownPct), RoseDown, Modifier.weight(1f))
            }
            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                StatMetricBox(
                    "ターン勝率",
                    "${winTurns}勝/${turnCount}T (${String.format(Locale.US, "%.1f", winRatePct)}%)",
                    GoldSoft,
                    Modifier.weight(1f)
                )
                StatMetricBox(
                    "手数料 / 税20.315%",
                    "-${formatJpy(slot.totalFeeJpy)} / -${formatJpy(slot.totalTaxJpy)}",
                    RoseDown,
                    Modifier.weight(1f)
                )
            }
        }
    }
}

@Composable
private fun FinalPdfContentGuideCard() {
    Surface(
        shape = RoundedCornerShape(14.dp),
        color = SurfaceDark,
        border = BorderStroke(1.2.dp, CyanAccent),
        modifier = Modifier.fillMaxWidth()
    ) {
        Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                Icon(
                    Icons.Filled.Description,
                    contentDescription = null,
                    tint = CyanAccent,
                    modifier = Modifier.size(16.dp)
                )
                Text(
                    "出力PDFレポート収録内容（A4全2ページ）",
                    color = CyanAccent,
                    fontSize = 13.sp,
                    fontWeight = FontWeight.Bold
                )
            }
            Text(
                text = "・資産推移グラフ＆ベンチマーク対決\n" +
                    "・全コスト／配当・既発債利払／税額(20.315%)内訳\n" +
                    "・保有ポジション一覧＆直近取引明細・アナリスト総括",
                color = TextSecondary,
                fontSize = 12.sp,
                lineHeight = 18.sp
            )
        }
    }
}

@Composable
private fun BenchmarkDuelChip(label: String, diffJpy: Double, modifier: Modifier = Modifier) {
    val palette = LocalMarketColors.current
    val won = diffJpy >= 0.0
    Column(
        modifier = modifier.clip(
            RoundedCornerShape(10.dp)
        ).background(if (won) palette.upBg else palette.downBg).padding(horizontal = 10.dp, vertical = 8.dp)
    ) {
        Text(label, color = TextSecondary, fontSize = 12.sp)
        Text(
            "${formatJpy(diffJpy, true)} ${if (won) "勝利" else "惜敗"}",
            color = if (won) palette.upColor else palette.downColor,
            fontSize = 13.sp,
            fontWeight = FontWeight.ExtraBold,
            fontFamily = MonoFontFamily
        )
    }
}

@Composable
private fun StatMetricBox(label: String, value: String, valColor: Color, modifier: Modifier = Modifier) {
    Column(
        modifier = modifier.clip(
            RoundedCornerShape(10.dp)
        ).background(SurfaceDeep).padding(horizontal = 10.dp, vertical = 8.dp),
        verticalArrangement = Arrangement.spacedBy(2.dp)
    ) {
        Text(label, color = TextMuted, fontSize = 12.sp)
        Text(value, color = valColor, fontSize = 13.sp, fontWeight = FontWeight.Bold, fontFamily = MonoFontFamily)
    }
}

private fun computeMaxDrawdownPct(history: List<TurnSnapshot>): Double {
    var nav = 1.0
    var peak = 1.0
    var worst = 0.0
    history.drop(1).forEach { snap ->
        if (snap.startingEquityJpy > 0.0) {
            nav = max(0.0, nav * (1.0 + snap.pureReturnJpy / snap.startingEquityJpy))
        }
        peak = max(peak, nav)
        if (peak > 0.0) {
            val dd = ((nav - peak) / peak) * ResultConst.PERCENT_HUNDRED
            if (dd < worst) worst = dd
        }
    }
    return worst
}
