package com.periodtrader.app.ui.components

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.RowScope
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.WindowInsetsSides
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.only
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.Pause
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.IconButtonDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.periodtrader.app.domain.model.GameSetupConfig
import com.periodtrader.app.domain.model.TradingRuleMode
import com.periodtrader.app.ui.state.formatJpy
import com.periodtrader.app.ui.theme.AmberGold
import com.periodtrader.app.ui.theme.BorderBright
import com.periodtrader.app.ui.theme.BorderMuted
import com.periodtrader.app.ui.theme.CyanAccent
import com.periodtrader.app.ui.theme.GoldSoft
import com.periodtrader.app.ui.theme.OnGoldDark
import com.periodtrader.app.ui.theme.RoseDown
import com.periodtrader.app.ui.theme.SurfaceDark
import com.periodtrader.app.ui.theme.SurfaceDeep
import com.periodtrader.app.ui.theme.TealButton
import com.periodtrader.app.ui.theme.TextMuted
import com.periodtrader.app.ui.theme.TextPrimary
import com.periodtrader.app.ui.theme.TextSecondary
import com.periodtrader.app.ui.theme.VioletBorder
import com.periodtrader.app.ui.theme.VioletDeep
import com.periodtrader.app.ui.theme.VioletTop
import com.periodtrader.app.ui.theme.VoidBg

@Composable
fun GameTopAppBar(
    title: String,
    subtitle: String? = null,
    onBack: (() -> Unit)? = null,
    onPause: (() -> Unit)? = null,
    rightBadge: (@Composable RowScope.() -> Unit)? = null,
    titleColor: Color = TextPrimary
) {
    val widthDp = LocalConfiguration.current.screenWidthDp
    val isNarrow = widthDp <= 345
    val isCompact = widthDp <= 380
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .background(VoidBg)
            .windowInsetsPadding(WindowInsets.safeDrawing.only(WindowInsetsSides.Top + WindowInsetsSides.Horizontal))
            .padding(horizontal = if (isCompact) 8.dp else 12.dp, vertical = 6.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(if (isNarrow) 6.dp else 8.dp)
    ) {
        if (onBack != null) BackNavIconButton(onClick = onBack)
        Column(modifier = Modifier.weight(1f)) {
            Text(
                text = title,
                color = titleColor,
                fontSize = if (isNarrow) {
                    15.sp
                } else if (isCompact) {
                    16.sp
                } else {
                    17.sp
                },
                fontWeight = FontWeight.Bold,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
            if (subtitle != null) {
                Text(
                    text = subtitle,
                    color = TextMuted,
                    fontSize = 12.sp,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
        }
        if (rightBadge != null) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(6.dp),
                content = rightBadge
            )
        }
        if (onPause != null) PauseMenuIconButton(onClick = onPause)
    }
}

@Composable
private fun BackNavIconButton(onClick: () -> Unit) {
    IconButton(
        onClick = onClick,
        modifier = Modifier
            .size(48.dp)
            .border(1.dp, BorderMuted, RoundedCornerShape(12.dp)),
        colors = IconButtonDefaults.iconButtonColors(
            containerColor = SurfaceDark,
            contentColor = TextPrimary
        )
    ) {
        Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "戻る")
    }
}

@Composable
private fun PauseMenuIconButton(onClick: () -> Unit) {
    IconButton(
        onClick = onClick,
        modifier = Modifier
            .size(48.dp)
            .border(1.dp, BorderBright, RoundedCornerShape(12.dp)),
        colors = IconButtonDefaults.iconButtonColors(
            containerColor = SurfaceDark,
            contentColor = GoldSoft
        )
    ) {
        Icon(Icons.Filled.Pause, contentDescription = "ポーズメニュー")
    }
}

@Composable
fun StickyFooterContainer(modifier: Modifier = Modifier, content: @Composable () -> Unit) {
    Column(
        modifier = modifier
            .fillMaxWidth()
            .background(SurfaceDeep)
    ) {
        HorizontalDivider(color = BorderMuted, thickness = 1.dp)
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .windowInsetsPadding(
                    WindowInsets.safeDrawing.only(WindowInsetsSides.Bottom + WindowInsetsSides.Horizontal)
                )
                .padding(horizontal = 16.dp, vertical = 8.dp)
        ) {
            content()
        }
    }
}

@Composable
fun PrimaryGoldButton(
    text: String,
    icon: ImageVector? = null,
    enabled: Boolean = true,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val widthDp = LocalConfiguration.current.screenWidthDp
    val isNarrow = widthDp <= 345
    val isCompact = widthDp <= 380
    Button(
        onClick = onClick,
        enabled = enabled,
        modifier = modifier
            .fillMaxWidth()
            .heightIn(min = 50.dp),
        shape = RoundedCornerShape(14.dp),
        contentPadding = PaddingValues(horizontal = if (isCompact) 8.dp else 12.dp, vertical = 8.dp),
        colors = ButtonDefaults.buttonColors(
            containerColor = AmberGold,
            contentColor = OnGoldDark,
            disabledContainerColor = SurfaceDark,
            disabledContentColor = TextMuted
        )
    ) {
        if (icon != null) {
            Icon(icon, contentDescription = null, modifier = Modifier.size(18.dp))
            Spacer(Modifier.width(if (isNarrow) 4.dp else 6.dp))
        }
        Text(
            text = text,
            fontSize = if (isNarrow) 12.5.sp else 14.sp,
            fontWeight = FontWeight.ExtraBold,
            textAlign = TextAlign.Center,
            maxLines = 2,
            overflow = TextOverflow.Ellipsis
        )
    }
}

@Composable
fun PrimaryTealButton(
    text: String,
    icon: ImageVector? = null,
    enabled: Boolean = true,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val widthDp = LocalConfiguration.current.screenWidthDp
    val isNarrow = widthDp <= 345
    val isCompact = widthDp <= 380
    Button(
        onClick = onClick,
        enabled = enabled,
        modifier = modifier
            .fillMaxWidth()
            .heightIn(min = 50.dp),
        shape = RoundedCornerShape(14.dp),
        contentPadding = PaddingValues(horizontal = if (isCompact) 8.dp else 12.dp, vertical = 8.dp),
        colors = ButtonDefaults.buttonColors(
            containerColor = TealButton,
            contentColor = TextPrimary,
            disabledContainerColor = SurfaceDark,
            disabledContentColor = TextMuted
        )
    ) {
        if (icon != null) {
            Icon(icon, contentDescription = null, modifier = Modifier.size(18.dp))
            Spacer(Modifier.width(if (isNarrow) 4.dp else 6.dp))
        }
        Text(
            text = text,
            fontSize = if (isNarrow) 12.5.sp else 14.sp,
            fontWeight = FontWeight.Bold,
            textAlign = TextAlign.Center,
            maxLines = 2,
            overflow = TextOverflow.Ellipsis
        )
    }
}

@Composable
fun GamePillBadge(text: String, bgColor: Color, fgColor: Color, borderColor: Color? = null, icon: ImageVector? = null) {
    val isNarrow = LocalConfiguration.current.screenWidthDp <= 345
    Surface(
        shape = RoundedCornerShape(999.dp),
        color = bgColor,
        border = borderColor?.let { BorderStroke(1.dp, it) }
    ) {
        Row(
            modifier = Modifier.padding(horizontal = if (isNarrow) 7.dp else 9.dp, vertical = 4.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(3.dp)
        ) {
            if (icon != null) {
                Icon(icon, contentDescription = null, tint = fgColor, modifier = Modifier.size(13.dp))
            }
            Text(
                text = text,
                color = fgColor,
                fontSize = if (isNarrow) 11.sp else 12.sp,
                fontWeight = FontWeight.Bold,
                maxLines = 1,
                softWrap = false,
                overflow = TextOverflow.Ellipsis
            )
        }
    }
}

@Composable
fun SelectablePillButton(
    text: String,
    selected: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    selectedBg: Color = AmberGold,
    selectedFg: Color = OnGoldDark,
    selectedBorder: Color = AmberGold
) {
    val widthDp = LocalConfiguration.current.screenWidthDp
    val isNarrow = widthDp <= 345
    val isCompact = widthDp <= 380
    val bg = if (selected) selectedBg else SurfaceDark
    val fg = if (selected) selectedFg else TextPrimary
    val brd = if (selected) selectedBorder else BorderMuted
    Box(
        modifier = modifier
            .heightIn(min = 48.dp)
            .clip(RoundedCornerShape(12.dp))
            .background(bg)
            .border(1.2.dp, brd, RoundedCornerShape(12.dp))
            .clickable(onClick = onClick)
            .padding(
                horizontal = if (isNarrow) {
                    4.dp
                } else if (isCompact) {
                    6.dp
                } else {
                    10.dp
                },
                vertical = 8.dp
            ),
        contentAlignment = Alignment.Center
    ) {
        Text(
            text = text,
            color = fg,
            fontSize = if (isNarrow) {
                11.sp
            } else if (isCompact) {
                12.sp
            } else {
                13.sp
            },
            fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium,
            textAlign = TextAlign.Center,
            maxLines = 1,
            softWrap = false,
            overflow = TextOverflow.Ellipsis
        )
    }
}

/** Subtle Royal Violet gradient surface used whenever an order/holding enters leverage territory. */
@Composable
fun LeverageSurfaceCard(modifier: Modifier = Modifier, content: @Composable () -> Unit) {
    Box(
        modifier = modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(14.dp))
            .background(Brush.linearGradient(listOf(VioletTop, VioletDeep)))
            .border(1.5.dp, VioletBorder, RoundedCornerShape(14.dp))
    ) {
        content()
    }
}

@Composable
fun ConfirmDialog(
    title: String,
    message: String,
    confirmText: String,
    isDestructive: Boolean = false,
    onConfirm: () -> Unit,
    onDismiss: () -> Unit
) {
    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = SurfaceDark,
        titleContentColor = TextPrimary,
        textContentColor = TextSecondary,
        title = { Text(title, fontWeight = FontWeight.Bold, fontSize = 17.sp) },
        text = { Text(message, fontSize = 14.sp) },
        confirmButton = {
            Button(
                onClick = onConfirm,
                colors = ButtonDefaults.buttonColors(
                    containerColor = if (isDestructive) RoseDown else AmberGold,
                    contentColor = if (isDestructive) TextPrimary else OnGoldDark
                )
            ) {
                Text(confirmText, fontWeight = FontWeight.Bold)
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text("キャンセル", color = CyanAccent, fontWeight = FontWeight.Bold)
            }
        }
    )
}

@Composable
fun RuleOverviewModal(config: GameSetupConfig, onDismiss: () -> Unit) {
    val levStr = when {
        config.ruleMode != TradingRuleMode.MARGIN_FX_FULL -> "不可 (現物)"
        config.leverageEnabled -> "あり (株3.3x / FX25x)"
        else -> "なし (1x固定)"
    }
    val planText = if (!config.surplusPlanEnabled || config.surplusSteps.isEmpty()) {
        "なし（初期資金のみ）"
    } else {
        config.surplusSteps.joinToString("\n") { "・${it.labelJa}: +${formatJpy(it.monthlyAmountJpy)}" }
    }
    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = SurfaceDark,
        titleContentColor = TextPrimary,
        textContentColor = TextSecondary,
        title = {
            Text(
                "適用ルール・増額（開始後変更不可）",
                fontWeight = FontWeight.Bold,
                fontSize = 15.sp,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Column(
                    modifier = Modifier.fillMaxWidth().clip(RoundedCornerShape(10.dp))
                        .background(SurfaceDeep).padding(10.dp),
                    verticalArrangement = Arrangement.spacedBy(3.dp)
                ) {
                    Text("舞台: ${config.scenarioTitle} (${config.timeMode.labelJa})", fontSize = 12.sp)
                    Text(
                        "期間: ${config.startDateIso} 〜 ${config.endDateIso} (${config.interval.labelJa})",
                        fontSize = 12.sp
                    )
                    Text("ルール: ${config.ruleMode.titleJa}", fontSize = 12.sp)
                    Text("レバレッジ: $levStr", fontSize = 12.sp, color = GoldSoft)
                }
                Column(
                    modifier = Modifier.fillMaxWidth().clip(RoundedCornerShape(10.dp))
                        .background(SurfaceDeep).padding(10.dp),
                    verticalArrangement = Arrangement.spacedBy(3.dp)
                ) {
                    Text("初期軍資金: ${formatJpy(config.initialCapitalJpy)}", fontSize = 12.sp, color = GoldSoft)
                    Text("増額プラン（同月は合算投入）:\n$planText", fontSize = 12.sp)
                }
            }
        },
        confirmButton = {
            TextButton(onClick = onDismiss) {
                Text("閉じる", color = AmberGold, fontWeight = FontWeight.Bold)
            }
        }
    )
}
