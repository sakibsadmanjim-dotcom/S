package com.example.ui.components

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.ArrowBack
import androidx.compose.material.icons.outlined.TrendingDown
import androidx.compose.material.icons.outlined.TrendingUp
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.example.core.model.DateFormatOption
import com.example.core.model.RecordType
import com.example.core.model.TradeResult
import com.example.core.util.DateUtils
import com.example.core.util.FormatUtils
import com.example.data.local.TradeWithScreenshots
import com.example.ui.theme.JetBrainsMono
import com.example.ui.theme.MoneyMediumStyle
import com.example.ui.theme.TradifyTheme

/** Clean delegation to AppCard so existing screens inherit the refined charcoal aesthetic */
@Composable
fun GlassCard(
    modifier: Modifier = Modifier,
    cornerRadius: Dp = 14.dp,
    borderColor: Color = TradifyTheme.colors.cardBorder,
    contentPadding: PaddingValues = PaddingValues(16.dp),
    onClick: (() -> Unit)? = null,
    content: @Composable ColumnScope.() -> Unit
) {
    AppCard(
        modifier = modifier,
        cornerRadius = cornerRadius,
        borderColor = borderColor,
        contentPadding = contentPadding,
        onClick = onClick,
        content = content
    )
}

@Composable
fun pnlColor(cents: Long): Color {
    return when {
        cents > 0L -> TradifyTheme.colors.profit
        cents < 0L -> TradifyTheme.colors.loss
        else -> TradifyTheme.colors.mutedText
    }
}

@Composable
fun StatusPill(
    text: String,
    textColor: Color,
    backgroundColor: Color,
    modifier: Modifier = Modifier
) {
    Surface(
        modifier = modifier,
        shape = RoundedCornerShape(6.dp),
        color = backgroundColor
    ) {
        Text(
            text = text,
            color = textColor,
            style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Medium),
            maxLines = 1,
            modifier = Modifier.padding(horizontal = 7.dp, vertical = 3.dp)
        )
    }
}

@Composable
fun ResultBadge(recordType: RecordType, result: TradeResult) {
    val ext = TradifyTheme.colors
    val (label, fg, bg) = if (recordType == RecordType.ANALYSIS_ONLY) {
        Triple("Analysis", ext.info, ext.infoContainer)
    } else {
        when (result) {
            TradeResult.WIN -> Triple("Win", ext.profit, ext.profitContainer)
            TradeResult.LOSS -> Triple("Loss", ext.loss, ext.lossContainer)
            TradeResult.BREAKEVEN -> Triple("Breakeven", ext.warning, ext.warningContainer)
            TradeResult.PENDING -> Triple("Pending", ext.info, ext.infoContainer)
        }
    }
    StatusPill(text = label, textColor = fg, backgroundColor = bg)
}

@Composable
fun SectionHeader(
    title: String,
    subtitle: String? = null,
    actionLabel: String? = null,
    onActionClick: (() -> Unit)? = null,
    modifier: Modifier = Modifier
) {
    Row(
        modifier = modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
    ) {
        Column(modifier = Modifier.weight(1f)) {
            Text(
                text = title,
                style = MaterialTheme.typography.titleMedium,
                color = MaterialTheme.colorScheme.onBackground,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
            if (!subtitle.isNullOrBlank()) {
                Text(
                    text = subtitle,
                    style = MaterialTheme.typography.labelSmall,
                    color = TradifyTheme.colors.mutedText,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
        }
        if (actionLabel != null && onActionClick != null) {
            Surface(
                modifier = Modifier
                    .clip(RoundedCornerShape(8.dp))
                    .clickable(onClick = onActionClick),
                color = Color.Transparent
            ) {
                Text(
                    text = actionLabel,
                    style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.SemiBold),
                    color = TradifyTheme.colors.profit,
                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 10.dp)
                )
            }
        }
    }
}

@Composable
fun SubScreenTopBar(
    title: String,
    subtitle: String? = null,
    onBack: (() -> Unit)? = null,
    actions: @Composable () -> Unit = {}
) {
    Column(modifier = Modifier.fillMaxWidth()) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 8.dp, vertical = 8.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            if (onBack != null) {
                IconButton(
                    onClick = onBack,
                    modifier = Modifier.testTag("top_bar_back_button")
                ) {
                    Icon(
                        imageVector = Icons.AutoMirrored.Outlined.ArrowBack,
                        contentDescription = "Back",
                        tint = MaterialTheme.colorScheme.onBackground,
                        modifier = Modifier.size(TradifyIconSize.TopBar)
                    )
                }
            } else {
                Spacer(modifier = Modifier.width(12.dp))
            }
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = title,
                    style = MaterialTheme.typography.titleLarge,
                    color = MaterialTheme.colorScheme.onBackground,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                if (!subtitle.isNullOrBlank()) {
                    Text(
                        text = subtitle,
                        style = MaterialTheme.typography.labelSmall,
                        color = TradifyTheme.colors.mutedText,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
            }
            Row(verticalAlignment = Alignment.CenterVertically) {
                actions()
            }
        }
        HorizontalDivider(thickness = 1.dp, color = TradifyTheme.colors.divider)
    }
}

@Composable
fun TradeRecordCard(
    item: TradeWithScreenshots,
    dateFormat: DateFormatOption,
    use24HourTime: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val trade = item.trade
    val ext = TradifyTheme.colors
    val netCents = trade.netPnlCents()
    val accentColor = if (trade.recordType == RecordType.ANALYSIS_ONLY) {
        ext.info
    } else {
        when (trade.result) {
            TradeResult.WIN -> ext.profit
            TradeResult.LOSS -> ext.loss
            TradeResult.BREAKEVEN -> ext.warning
            TradeResult.PENDING -> ext.info
        }
    }

    AppCard(
        modifier = modifier.testTag("trade_item_card_${trade.id}"),
        cornerRadius = 12.dp,
        contentPadding = PaddingValues(horizontal = 14.dp, vertical = 12.dp),
        onClick = onClick
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Box(
                modifier = Modifier
                    .size(38.dp)
                    .clip(RoundedCornerShape(9.dp))
                    .background(ext.cardElevated)
                    .border(1.dp, accentColor.copy(alpha = 0.28f), RoundedCornerShape(9.dp)),
                contentAlignment = Alignment.Center
            ) {
                Text(
                    text = trade.marketType.shortLabel,
                    style = MaterialTheme.typography.labelMedium.copy(
                        fontFamily = JetBrainsMono,
                        fontWeight = FontWeight.SemiBold,
                        color = accentColor
                    )
                )
            }
            Spacer(modifier = Modifier.width(12.dp))
            Column(modifier = Modifier.weight(1f)) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(7.dp)
                ) {
                    Text(
                        text = trade.assetName,
                        style = MaterialTheme.typography.titleMedium,
                        color = MaterialTheme.colorScheme.onBackground,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    ResultBadge(trade.recordType, trade.result)
                }
                Spacer(modifier = Modifier.height(2.dp))
                val meta = buildString {
                    append(DateUtils.formatDate(trade.dateEpochDay, dateFormat))
                    append(" · ")
                    append(DateUtils.formatTime(trade.timeMinutes, use24HourTime))
                    if (trade.strategyNameSnapshot.isNotBlank()) {
                        append(" · ")
                        append(trade.strategyNameSnapshot)
                    }
                }
                Text(
                    text = meta,
                    style = MaterialTheme.typography.labelSmall,
                    color = ext.mutedText,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
            Spacer(modifier = Modifier.width(8.dp))
            Column(horizontalAlignment = Alignment.End) {
                if (trade.recordType == RecordType.ANALYSIS_ONLY) {
                    Text(
                        text = trade.direction.label.uppercase(),
                        style = MaterialTheme.typography.labelMedium.copy(fontFamily = JetBrainsMono),
                        color = ext.info
                    )
                } else {
                    Text(
                        text = FormatUtils.formatUsd(netCents, showSign = true),
                        style = MoneyMediumStyle,
                        color = pnlColor(netCents)
                    )
                }
                if (item.screenshots.isNotEmpty()) {
                    Spacer(modifier = Modifier.height(2.dp))
                    Text(
                        text = "${item.screenshots.size} img",
                        style = MaterialTheme.typography.labelSmall,
                        color = ext.dimText
                    )
                }
            }
        }
    }
}

@Composable
fun EmptyHeroState(
    title: String,
    description: String,
    icon: ImageVector,
    ctaLabel: String? = null,
    onCtaClick: (() -> Unit)? = null,
    modifier: Modifier = Modifier
) {
    EmptyState(
        title = title,
        description = description,
        icon = icon,
        ctaLabel = ctaLabel,
        onCtaClick = onCtaClick,
        modifier = modifier
    )
}

@Composable
fun MiniStatBox(
    label: String,
    value: String,
    valueColor: Color = MaterialTheme.colorScheme.onBackground,
    modifier: Modifier = Modifier
) {
    FinancialStatCard(
        label = label,
        value = value,
        valueColor = valueColor,
        modifier = modifier
    )
}

@Composable
fun TrendIcon(cents: Long, modifier: Modifier = Modifier) {
    val ext = TradifyTheme.colors
    if (cents >= 0L) {
        Icon(
            imageVector = Icons.Outlined.TrendingUp,
            contentDescription = "Positive",
            tint = if (cents > 0L) ext.profit else ext.mutedText,
            modifier = modifier
        )
    } else {
        Icon(
            imageVector = Icons.Outlined.TrendingDown,
            contentDescription = "Negative",
            tint = ext.loss,
            modifier = modifier
        )
    }
}
