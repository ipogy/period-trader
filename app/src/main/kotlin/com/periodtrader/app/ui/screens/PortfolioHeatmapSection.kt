package com.periodtrader.app.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.lerp
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.periodtrader.app.data.MarketDataRepository
import com.periodtrader.app.domain.model.SaveSlotState
import com.periodtrader.app.ui.components.SelectablePillButton
import com.periodtrader.app.ui.state.formatJpy
import com.periodtrader.app.ui.state.formatSignedPct
import com.periodtrader.app.ui.theme.AmberGold
import com.periodtrader.app.ui.theme.BorderBright
import com.periodtrader.app.ui.theme.BorderMuted
import com.periodtrader.app.ui.theme.CyanAccent
import com.periodtrader.app.ui.theme.CyanBg
import com.periodtrader.app.ui.theme.GoldSoft
import com.periodtrader.app.ui.theme.LocalMarketColors
import com.periodtrader.app.ui.theme.MarketColorPalette
import com.periodtrader.app.ui.theme.MonoFontFamily
import com.periodtrader.app.ui.theme.OnGoldDark
import com.periodtrader.app.ui.theme.SurfaceAlt
import com.periodtrader.app.ui.theme.SurfaceDark
import com.periodtrader.app.ui.theme.SurfaceDeep
import com.periodtrader.app.ui.theme.TextMuted
import com.periodtrader.app.ui.theme.TextPrimary
import com.periodtrader.app.ui.theme.TextSecondary
import com.periodtrader.app.ui.theme.VioletSoft
import java.time.LocalDate
import java.util.Locale
import kotlin.math.abs

private object HeatmapUiSize {
    val TREEMAP_HEIGHT = 260.dp
    val MIN_LABEL_W = 42.dp
    val MIN_LABEL_H = 22.dp
    val FULL_DETAIL_W = 80.dp
    val FULL_DETAIL_H = 72.dp
    val MEDIUM_DETAIL_W = 48.dp
    val MEDIUM_DETAIL_H = 40.dp
    val LARGE_VALUE_W = 136.dp
    val LARGE_VALUE_H = 112.dp
    val NARROW_TILE_W = 74.dp
}

/** Switches between the card list and the proportional asset heatmap in Tab 1 ("保有銘柄別"). */
@Composable
fun HoldingsViewSwitchContainer(
    slot: SaveSlotState,
    totalEquityJpy: Double,
    curDate: LocalDate,
    marketRepo: MarketDataRepository,
    listContent: @Composable () -> Unit
) {
    var isHeatmapMode by rememberSaveable { mutableStateOf(false) }

    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        SelectablePillButton(
            text = "リスト表示",
            selected = !isHeatmapMode,
            onClick = { isHeatmapMode = false },
            modifier = Modifier.weight(1f),
            selectedBg = AmberGold,
            selectedFg = OnGoldDark,
            selectedBorder = AmberGold
        )
        SelectablePillButton(
            text = "ヒートマップ",
            selected = isHeatmapMode,
            onClick = { isHeatmapMode = true },
            modifier = Modifier.weight(1f),
            selectedBg = AmberGold,
            selectedFg = OnGoldDark,
            selectedBorder = AmberGold
        )
    }

    if (isHeatmapMode) {
        PortfolioHeatmapSection(
            slot = slot,
            totalEquityJpy = totalEquityJpy,
            curDate = curDate,
            marketRepo = marketRepo
        )
    } else {
        listContent()
    }
}

/** Proportional 2D asset treemap colored by return % and weighted by JPY market value. */
@Composable
private fun PortfolioHeatmapSection(
    slot: SaveSlotState,
    totalEquityJpy: Double,
    curDate: LocalDate,
    marketRepo: MarketDataRepository
) {
    var includeCash by rememberSaveable { mutableStateOf(true) }
    val palette = LocalMarketColors.current
    val entries = remember(slot.positions, slot.cashJpy, totalEquityJpy, curDate, includeCash) {
        buildHeatmapEntries(slot, totalEquityJpy, curDate, marketRepo, includeCash)
    }
    var selectedId by rememberSaveable { mutableStateOf<String?>(null) }
    val selectedEntry = entries.firstOrNull { it.id == selectedId } ?: entries.firstOrNull()

    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
        HeatmapControlsRow(
            hasPositions = slot.positions.isNotEmpty(),
            includeCash = includeCash,
            onToggleCash = { includeCash = !includeCash },
            palette = palette
        )
        Surface(
            shape = RoundedCornerShape(14.dp),
            color = SurfaceDeep,
            border = BorderStroke(1.2.dp, BorderBright),
            modifier = Modifier.fillMaxWidth()
        ) {
            if (entries.isEmpty()) {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(160.dp)
                        .padding(16.dp),
                    contentAlignment = Alignment.Center
                ) {
                    Text("表示できる資産残高がありません。", color = TextMuted, fontSize = 13.sp)
                }
            } else {
                BoxWithConstraints(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(HeatmapUiSize.TREEMAP_HEIGHT)
                        .padding(4.dp)
                        .semantics { contentDescription = "資産配分ヒートマップ" }
                ) {
                    val tiles = remember(entries, maxWidth, maxHeight) {
                        computeHeatmapTiles(entries, maxWidth.value, maxHeight.value)
                    }
                    tiles.forEach { tile ->
                        HeatmapTileView(
                            tile = tile,
                            canvasWidth = maxWidth,
                            canvasHeight = maxHeight,
                            selected = tile.entry.id == selectedEntry?.id,
                            palette = palette,
                            onSelect = { selectedId = tile.entry.id }
                        )
                    }
                }
            }
        }
        selectedEntry?.let { entry ->
            HeatmapSelectedDetailCard(entry = entry, palette = palette)
        }
    }
}

@Composable
private fun HeatmapControlsRow(
    hasPositions: Boolean,
    includeCash: Boolean,
    onToggleCash: () -> Unit,
    palette: MarketColorPalette
) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
    ) {
        Row(
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            listOf(palette.downColor to "含み損", palette.upColor to "含み益", CyanAccent to "現金")
                .forEach { (color, label) ->
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        Box(
                            modifier = Modifier
                                .size(10.dp)
                                .clip(RoundedCornerShape(3.dp))
                                .background(color)
                        )
                        Text(text = label, color = TextSecondary, fontSize = 11.sp, fontWeight = FontWeight.Medium)
                    }
                }
        }
        if (hasPositions) {
            Surface(
                shape = RoundedCornerShape(10.dp),
                color = if (includeCash) CyanBg else SurfaceDark,
                border = BorderStroke(1.dp, if (includeCash) CyanAccent else BorderMuted),
                modifier = Modifier
                    .clip(RoundedCornerShape(10.dp))
                    .clickable(onClick = onToggleCash)
            ) {
                Text(
                    text = if (includeCash) "現金を含む ✓" else "保有銘柄のみ",
                    color = if (includeCash) CyanAccent else TextSecondary,
                    fontSize = 11.sp,
                    fontWeight = FontWeight.Bold,
                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp)
                )
            }
        }
    }
}

@Composable
private fun HeatmapTileView(
    tile: HeatmapTile,
    canvasWidth: Dp,
    canvasHeight: Dp,
    selected: Boolean,
    palette: MarketColorPalette,
    onSelect: () -> Unit
) {
    val tileW = canvasWidth * tile.rect.widthRatio
    val tileH = canvasHeight * tile.rect.heightRatio
    val offsetX = canvasWidth * tile.rect.leftRatio
    val offsetY = canvasHeight * tile.rect.topRatio
    val bgColor = resolveTileColor(tile.entry, palette)
    val borderColor = when {
        selected -> AmberGold
        tile.entry.isCash -> CyanAccent.copy(alpha = HeatmapConst.CASH_BORDER_ALPHA)
        else -> SurfaceDeep
    }
    val borderWidth = if (selected) 2.dp else 1.dp

    Box(
        modifier = Modifier
            .offset(x = offsetX, y = offsetY)
            .width(tileW)
            .height(tileH)
            .padding(1.5.dp)
            .clip(RoundedCornerShape(8.dp))
            .background(bgColor)
            .border(borderWidth, borderColor, RoundedCornerShape(8.dp))
            .clickable(onClick = onSelect)
            .padding(horizontal = 3.dp, vertical = 3.dp),
        contentAlignment = Alignment.Center
    ) {
        HeatmapTileLabels(entry = tile.entry, tileW = tileW, tileH = tileH, palette = palette)
    }
}

@Composable
private fun HeatmapTileLabels(entry: HeatmapEntry, tileW: Dp, tileH: Dp, palette: MarketColorPalette) {
    val showTicker = tileW >= HeatmapUiSize.MIN_LABEL_W && tileH >= HeatmapUiSize.MIN_LABEL_H
    if (!showTicker) return
    val showMedium = tileW >= HeatmapUiSize.MEDIUM_DETAIL_W && tileH >= HeatmapUiSize.MEDIUM_DETAIL_H
    val showFull = tileW >= HeatmapUiSize.FULL_DETAIL_W && tileH >= HeatmapUiSize.FULL_DETAIL_H
    val showValue = tileW >= HeatmapUiSize.LARGE_VALUE_W && tileH >= HeatmapUiSize.LARGE_VALUE_H
    val labelSize = when {
        showFull -> 13.sp
        tileW < HeatmapUiSize.NARROW_TILE_W -> 9.5.sp
        else -> 11.sp
    }

    Column(
        modifier = Modifier.fillMaxSize(),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center
    ) {
        Text(
            text = entry.shortLabel,
            color = TextPrimary,
            fontSize = labelSize,
            fontWeight = FontWeight.ExtraBold,
            maxLines = 1,
            softWrap = false,
            overflow = TextOverflow.Ellipsis,
            textAlign = TextAlign.Center
        )
        if (showMedium) {
            HeatmapExtraMetrics(
                entry = entry,
                accentFg = resolveAccentForeground(entry, palette),
                showFull = showFull,
                showValue = showValue
            )
        }
    }
}

@Composable
private fun HeatmapExtraMetrics(entry: HeatmapEntry, accentFg: Color, showFull: Boolean, showValue: Boolean) {
    val metricText = if (entry.isCash) {
        String.format(Locale.US, "%.1f%%", entry.weightPct)
    } else {
        formatSignedPct(entry.returnPct)
    }
    Text(
        text = metricText,
        color = accentFg,
        fontSize = if (showFull) 12.sp else 10.sp,
        fontWeight = FontWeight.Bold,
        fontFamily = MonoFontFamily,
        maxLines = 1,
        softWrap = false
    )
    if (showFull && !entry.isCash) {
        Text(
            text = String.format(Locale.US, "構成 %.1f%%", entry.weightPct),
            color = TextSecondary,
            fontSize = 10.sp,
            fontFamily = MonoFontFamily,
            maxLines = 1,
            softWrap = false
        )
    }
    if (showValue) {
        Spacer(Modifier.height(2.dp))
        Text(
            text = formatJpy(entry.marketValueJpy),
            color = if (entry.isCash) GoldSoft else TextPrimary,
            fontSize = 11.sp,
            fontWeight = FontWeight.SemiBold,
            fontFamily = MonoFontFamily,
            maxLines = 1,
            softWrap = false
        )
    }
}

private fun resolveAccentForeground(entry: HeatmapEntry, palette: MarketColorPalette): Color = when {
    entry.isCash -> CyanAccent
    abs(entry.returnPct) < HeatmapConst.NEUTRAL_PCT -> TextSecondary
    entry.returnPct > 0.0 -> lerp(palette.upColor, TextPrimary, HeatmapConst.ACCENT_LIGHT_BLEND)
    else -> lerp(palette.downColor, TextPrimary, HeatmapConst.ACCENT_LIGHT_BLEND)
}

@Composable
private fun HeatmapSelectedDetailCard(entry: HeatmapEntry, palette: MarketColorPalette) {
    val pnlColor = when {
        entry.isCash -> CyanAccent
        entry.pnlJpy >= 0.0 -> palette.upColor
        else -> palette.downColor
    }
    Surface(
        shape = RoundedCornerShape(12.dp),
        color = SurfaceDark,
        border = BorderStroke(1.dp, if (entry.isLeveraged) VioletSoft else BorderMuted),
        modifier = Modifier.fillMaxWidth()
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 12.dp, vertical = 10.dp),
            verticalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.Top
            ) {
                Text(
                    text = "${entry.shortLabel} · ${entry.fullNameJa}",
                    color = TextPrimary,
                    fontSize = 13.sp,
                    fontWeight = FontWeight.Bold,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.weight(1f)
                )
                Spacer(Modifier.width(8.dp))
                Text(
                    text = String.format(Locale.US, "構成 %.1f%%", entry.weightPct),
                    color = GoldSoft,
                    fontSize = 12.sp,
                    fontWeight = FontWeight.ExtraBold,
                    fontFamily = MonoFontFamily
                )
            }
            HeatmapDetailBottomRow(entry = entry, pnlColor = pnlColor)
        }
    }
}

@Composable
private fun HeatmapDetailBottomRow(entry: HeatmapEntry, pnlColor: Color) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.Bottom
    ) {
        Text(
            text = entry.subDetail,
            color = if (entry.isLeveraged) VioletSoft else TextSecondary,
            fontSize = 11.sp,
            lineHeight = 15.sp,
            modifier = Modifier.weight(1f)
        )
        Spacer(Modifier.width(8.dp))
        Column(horizontalAlignment = Alignment.End, verticalArrangement = Arrangement.spacedBy(2.dp)) {
            Text(
                text = formatJpy(entry.marketValueJpy),
                color = GoldSoft,
                fontSize = 14.sp,
                fontWeight = FontWeight.ExtraBold,
                fontFamily = MonoFontFamily
            )
            val subLine = if (entry.isCash) {
                "投資待機資金"
            } else {
                "評価損益 ${formatJpy(entry.pnlJpy, showSign = true)} (${formatSignedPct(entry.returnPct)})"
            }
            Text(
                text = subLine,
                color = pnlColor,
                fontSize = 11.sp,
                fontWeight = FontWeight.SemiBold,
                fontFamily = MonoFontFamily
            )
        }
    }
}

private fun resolveTileColor(entry: HeatmapEntry, palette: MarketColorPalette): Color {
    val resolved = when {
        entry.isCash -> CyanBg
        abs(entry.returnPct) < HeatmapConst.NEUTRAL_PCT -> SurfaceAlt
        else -> {
            val baseTone = if (entry.returnPct > 0.0) palette.upColor else palette.downColor
            val bgTone = if (entry.returnPct > 0.0) palette.upBg else palette.downBg
            val ratio = (abs(entry.returnPct) / HeatmapConst.MAX_RETURN_PCT)
                .toFloat()
                .coerceIn(HeatmapConst.MIN_COLOR_STRENGTH, 1f)
            lerp(bgTone, baseTone.copy(alpha = HeatmapConst.TILE_STRONG_ALPHA), ratio)
        }
    }
    return resolved
}
