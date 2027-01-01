package com.example.ui.components

import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.scaleOut
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.ArrowDownward
import androidx.compose.material.icons.outlined.ArrowUpward
import androidx.compose.material.icons.outlined.Check
import androidx.compose.material.icons.outlined.Close
import androidx.compose.material.icons.outlined.Remove
import androidx.compose.material.icons.outlined.Search
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.ExposedDropdownMenuBox
import androidx.compose.material3.ExposedDropdownMenuDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.MenuAnchorType
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.material3.ripple
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.focus.onFocusChanged
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.example.core.model.MarketType
import com.example.core.util.FormatUtils
import com.example.data.local.StrategyEntity
import com.example.ui.motion.TradifyMotion
import com.example.ui.motion.pressScale
import com.example.ui.theme.MoneyMediumStyle
import com.example.ui.theme.TradifyTheme
import kotlin.math.roundToLong

object TradifyIconSize {
    val Indicator = 14.dp
    val Button = 18.dp
    val Standard = 20.dp
    val TopBar = 22.dp
    val Empty = 24.dp
}

data class NavTabItem(
    val route: String,
    val label: String,
    val selectedIcon: ImageVector,
    val unselectedIcon: ImageVector,
    val testTag: String
)

/**
 * 1. AppCard — Matte charcoal container with 1dp hairline border and subtle press feedback.
 * No excessive gradients or glassmorphism.
 */
@Composable
fun AppCard(
    modifier: Modifier = Modifier,
    cornerRadius: Dp = 14.dp,
    borderColor: Color = TradifyTheme.colors.cardBorder,
    backgroundColor: Color = MaterialTheme.colorScheme.surface,
    contentPadding: PaddingValues = PaddingValues(16.dp),
    onClick: (() -> Unit)? = null,
    content: @Composable ColumnScope.() -> Unit
) {
    val shape = RoundedCornerShape(cornerRadius)
    val interactionSource = remember { MutableInteractionSource() }
    val scaleModifier = if (onClick != null) Modifier.pressScale(interactionSource, 0.986f) else Modifier
    val clickModifier = if (onClick != null) {
        Modifier.clickable(
            interactionSource = interactionSource,
            indication = ripple(bounded = true),
            onClick = onClick
        )
    } else Modifier

    Surface(
        modifier = modifier
            .then(scaleModifier)
            .clip(shape)
            .then(clickModifier),
        shape = shape,
        color = backgroundColor,
        border = BorderStroke(1.dp, borderColor),
        tonalElevation = 0.dp
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(contentPadding),
            content = content
        )
    }
}

/**
 * 2. PrimaryButton — Sophisticated emerald CTA with subtle press scale and haptic tick.
 */
@Composable
fun PrimaryButton(
    text: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    enabled: Boolean = true,
    loading: Boolean = false,
    leadingIcon: ImageVector? = null,
    contentPadding: PaddingValues = PaddingValues(horizontal = 18.dp, vertical = 13.dp)
) {
    val haptics = LocalHapticFeedback.current
    val interactionSource = remember { MutableInteractionSource() }
    val containerColor by animateColorAsState(
        targetValue = if (enabled) MaterialTheme.colorScheme.primary else TradifyTheme.colors.cardElevated,
        animationSpec = tween(TradifyMotion.SHORT_MS),
        label = "primaryBtnBg"
    )
    Button(
        onClick = {
            haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
            onClick()
        },
        enabled = enabled && !loading,
        interactionSource = interactionSource,
        shape = RoundedCornerShape(10.dp),
        contentPadding = contentPadding,
        colors = ButtonDefaults.buttonColors(
            containerColor = containerColor,
            contentColor = MaterialTheme.colorScheme.onPrimary,
            disabledContainerColor = TradifyTheme.colors.cardElevated,
            disabledContentColor = TradifyTheme.colors.dimText
        ),
        modifier = modifier.pressScale(interactionSource, 0.97f)
    ) {
        if (loading) {
            CircularProgressIndicator(
                modifier = Modifier.size(16.dp),
                strokeWidth = 2.dp,
                color = MaterialTheme.colorScheme.onPrimary
            )
            Spacer(modifier = Modifier.width(8.dp))
        } else if (leadingIcon != null) {
            Icon(
                imageVector = leadingIcon,
                contentDescription = null,
                modifier = Modifier.size(TradifyIconSize.Button)
            )
            Spacer(modifier = Modifier.width(6.dp))
        }
        Text(
            text = text,
            style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.SemiBold),
            maxLines = 1
        )
    }
}

/**
 * 3. SecondaryButton — Quiet charcoal hairline button with smooth press feedback.
 */
@Composable
fun SecondaryButton(
    text: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    enabled: Boolean = true,
    leadingIcon: ImageVector? = null,
    contentColor: Color = MaterialTheme.colorScheme.onBackground,
    borderColor: Color = TradifyTheme.colors.cardBorder,
    contentPadding: PaddingValues = PaddingValues(horizontal = 14.dp, vertical = 12.dp)
) {
    val interactionSource = remember { MutableInteractionSource() }
    OutlinedButton(
        onClick = onClick,
        enabled = enabled,
        interactionSource = interactionSource,
        shape = RoundedCornerShape(10.dp),
        contentPadding = contentPadding,
        border = BorderStroke(1.dp, if (enabled) borderColor else TradifyTheme.colors.divider),
        colors = ButtonDefaults.outlinedButtonColors(
            containerColor = MaterialTheme.colorScheme.surface,
            contentColor = contentColor,
            disabledContentColor = TradifyTheme.colors.dimText
        ),
        modifier = modifier.pressScale(interactionSource, 0.975f)
    ) {
        if (leadingIcon != null) {
            Icon(
                imageVector = leadingIcon,
                contentDescription = null,
                modifier = Modifier.size(TradifyIconSize.Button)
            )
            Spacer(modifier = Modifier.width(6.dp))
        }
        Text(
            text = text,
            style = MaterialTheme.typography.labelLarge,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis
        )
    }
}

/**
 * 4. AnimatedNumber — Smooth count-up / transition animation for integer-cent USD values.
 * Respects reduced-motion settings and displays exact tabular USD formatting.
 */
@Composable
fun AnimatedNumber(
    targetCents: Long,
    style: TextStyle,
    color: Color,
    modifier: Modifier = Modifier,
    showSign: Boolean = false,
    maxLines: Int = 1
) {
    val reduced = TradifyTheme.reducedMotion
    var previousCents by remember { mutableLongStateOf(0L) }
    val anim = remember { Animatable(0f) }

    LaunchedEffect(targetCents, reduced) {
        if (reduced) {
            previousCents = targetCents
            anim.snapTo(targetCents.toFloat())
        } else {
            val start = if (previousCents == targetCents) targetCents.toFloat() else previousCents.toFloat()
            anim.snapTo(start)
            anim.animateTo(
                targetValue = targetCents.toFloat(),
                animationSpec = tween(
                    durationMillis = TradifyMotion.NUMBER_ANIM_MS,
                    easing = TradifyMotion.EaseOutExpo
                )
            )
            previousCents = targetCents
        }
    }

    val displayed = if (reduced || !anim.isRunning) targetCents else anim.value.roundToLong()

    Text(
        text = FormatUtils.formatUsd(displayed, showSign = showSign),
        style = style,
        color = color,
        maxLines = maxLines,
        overflow = TextOverflow.Ellipsis,
        modifier = modifier
    )
}

/**
 * 5. FinancialStatCard — Compact aligned tabular stat block for USD figures or counts.
 */
@Composable
fun FinancialStatCard(
    label: String,
    value: String,
    valueColor: Color = MaterialTheme.colorScheme.onBackground,
    modifier: Modifier = Modifier,
    animatedCents: Long? = null,
    showSign: Boolean = false,
    footnote: String? = null
) {
    val ext = TradifyTheme.colors
    Surface(
        modifier = modifier,
        shape = RoundedCornerShape(10.dp),
        color = ext.cardElevated.copy(alpha = 0.65f),
        border = BorderStroke(1.dp, ext.divider)
    ) {
        Column(modifier = Modifier.padding(horizontal = 11.dp, vertical = 10.dp)) {
            Text(
                text = label,
                style = MaterialTheme.typography.labelSmall,
                color = ext.mutedText,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
            Spacer(modifier = Modifier.height(4.dp))
            if (animatedCents != null) {
                AnimatedNumber(
                    targetCents = animatedCents,
                    style = MoneyMediumStyle,
                    color = valueColor,
                    showSign = showSign
                )
            } else {
                Text(
                    text = value,
                    style = MoneyMediumStyle,
                    color = valueColor,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
            if (!footnote.isNullOrBlank()) {
                Spacer(modifier = Modifier.height(2.dp))
                Text(
                    text = footnote,
                    style = MaterialTheme.typography.labelSmall,
                    color = ext.dimText,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
        }
    }
}

/**
 * 6. ProfitLossIndicator — Minimal directional dot/arrow chip for profit, loss, or neutral.
 */
@Composable
fun ProfitLossIndicator(
    cents: Long,
    modifier: Modifier = Modifier,
    showAmount: Boolean = false
) {
    val ext = TradifyTheme.colors
    val (fg, bg, icon) = when {
        cents > 0L -> Triple(ext.profit, ext.profitContainer, Icons.Outlined.ArrowUpward)
        cents < 0L -> Triple(ext.loss, ext.lossContainer, Icons.Outlined.ArrowDownward)
        else -> Triple(ext.mutedText, ext.cardElevated, Icons.Outlined.Remove)
    }
    Surface(
        modifier = modifier,
        shape = RoundedCornerShape(8.dp),
        color = bg
    ) {
        Row(
            modifier = Modifier.padding(horizontal = if (showAmount) 8.dp else 6.dp, vertical = 4.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(3.dp)
        ) {
            Icon(
                imageVector = icon,
                contentDescription = when {
                    cents > 0L -> "Profit"
                    cents < 0L -> "Loss"
                    else -> "Flat"
                },
                tint = fg,
                modifier = Modifier.size(TradifyIconSize.Indicator)
            )
            if (showAmount) {
                Text(
                    text = FormatUtils.formatUsd(cents, showSign = true),
                    style = MaterialTheme.typography.labelSmall.copy(
                        fontFamily = com.example.ui.theme.JetBrainsMono,
                        fontFeatureSettings = "tnum"
                    ),
                    color = fg,
                    maxLines = 1
                )
            }
        }
    }
}

/**
 * 7. MarketSelector — Minimal pill filter row with smooth color transitions & haptic selection.
 */
@Composable
fun MarketSelector(
    selectedMarket: MarketType?,
    onSelect: (MarketType?) -> Unit,
    modifier: Modifier = Modifier,
    includeAll: Boolean = true,
    tagPrefix: String = "market"
) {
    val haptics = LocalHapticFeedback.current
    val ext = TradifyTheme.colors

    Row(
        modifier = modifier
            .fillMaxWidth()
            .horizontalScroll(rememberScrollState()),
        horizontalArrangement = Arrangement.spacedBy(7.dp)
    ) {
        if (includeAll) {
            SegmentedPill(
                label = "All Markets",
                selected = selectedMarket == null,
                onClick = {
                    haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                    onSelect(null)
                },
                modifier = Modifier.testTag("${tagPrefix}_all")
            )
        }
        MarketType.entries.forEach { market ->
            SegmentedPill(
                label = market.label,
                selected = selectedMarket == market,
                onClick = {
                    haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                    onSelect(if (includeAll && selectedMarket == market) null else market)
                },
                accentColor = ext.profit,
                accentBg = ext.profitContainer,
                modifier = Modifier.testTag("${tagPrefix}_${market.name.lowercase()}")
            )
        }
    }
}

@Composable
fun SegmentedPill(
    label: String,
    selected: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    accentColor: Color = TradifyTheme.colors.profit,
    accentBg: Color = TradifyTheme.colors.profitContainer
) {
    val ext = TradifyTheme.colors
    val bg by animateColorAsState(
        targetValue = if (selected) accentBg else MaterialTheme.colorScheme.surface,
        animationSpec = tween(TradifyMotion.SHORT_MS),
        label = "pillBg"
    )
    val fg by animateColorAsState(
        targetValue = if (selected) accentColor else ext.mutedText,
        animationSpec = tween(TradifyMotion.SHORT_MS),
        label = "pillFg"
    )
    val border by animateColorAsState(
        targetValue = if (selected) accentColor.copy(alpha = 0.45f) else ext.cardBorder,
        animationSpec = tween(TradifyMotion.SHORT_MS),
        label = "pillBorder"
    )

    Surface(
        modifier = modifier
            .minimumInteractiveComponentSize()
            .clip(RoundedCornerShape(9.dp))
            .clickable(onClick = onClick),
        shape = RoundedCornerShape(9.dp),
        color = bg,
        border = BorderStroke(1.dp, border)
    ) {
        Text(
            text = label,
            style = MaterialTheme.typography.labelMedium.copy(
                fontWeight = if (selected) FontWeight.SemiBold else FontWeight.Medium
            ),
            color = fg,
            maxLines = 1,
            modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp)
        )
    }
}

/**
 * 8. StrategySelector — Clean exposed dropdown matching the charcoal fintech system.
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun StrategySelector(
    strategies: List<StrategyEntity>,
    selectedStrategyName: String,
    expanded: Boolean,
    onExpandedChange: (Boolean) -> Unit,
    onSelect: (Long?, String) -> Unit,
    modifier: Modifier = Modifier
) {
    val ext = TradifyTheme.colors
    ExposedDropdownMenuBox(
        expanded = expanded,
        onExpandedChange = onExpandedChange,
        modifier = modifier
    ) {
        OutlinedTextField(
            value = selectedStrategyName.ifBlank { "No strategy selected" },
            onValueChange = {},
            readOnly = true,
            shape = RoundedCornerShape(10.dp),
            colors = OutlinedTextFieldDefaults.colors(
                focusedBorderColor = ext.profit,
                unfocusedBorderColor = ext.cardBorder,
                focusedContainerColor = MaterialTheme.colorScheme.background,
                unfocusedContainerColor = MaterialTheme.colorScheme.background
            ),
            trailingIcon = { ExposedDropdownMenuDefaults.TrailingIcon(expanded = expanded) },
            modifier = Modifier
                .fillMaxWidth()
                .menuAnchor(MenuAnchorType.PrimaryNotEditable)
                .testTag("strategy_dropdown")
        )
        ExposedDropdownMenu(
            expanded = expanded,
            onDismissRequest = { onExpandedChange(false) },
            containerColor = ext.cardElevated
        ) {
            DropdownMenuItem(
                text = { Text("None", color = ext.mutedText) },
                onClick = {
                    onSelect(null, "")
                    onExpandedChange(false)
                }
            )
            strategies.forEach { st ->
                DropdownMenuItem(
                    text = { Text(st.name, color = MaterialTheme.colorScheme.onBackground) },
                    onClick = {
                        onSelect(st.id, st.name)
                        onExpandedChange(false)
                    }
                )
            }
        }
    }
}

/**
 * 9. ChartContainer — Editorial chart card header with smooth title/subtitle separation.
 */
@Composable
fun ChartContainer(
    title: String,
    subtitle: String? = null,
    trailing: (@Composable () -> Unit)? = null,
    modifier: Modifier = Modifier,
    content: @Composable ColumnScope.() -> Unit
) {
    AppCard(
        modifier = modifier,
        contentPadding = PaddingValues(16.dp)
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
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
            if (trailing != null) {
                trailing()
            }
        }
        Spacer(modifier = Modifier.height(14.dp))
        content()
    }
}

/**
 * 10. EmptyState — Restrained empty state with clean Material vector icon container and optional CTA.
 */
@Composable
fun EmptyState(
    title: String,
    description: String,
    icon: ImageVector,
    modifier: Modifier = Modifier,
    ctaLabel: String? = null,
    onCtaClick: (() -> Unit)? = null
) {
    val ext = TradifyTheme.colors
    AppCard(
        modifier = modifier.fillMaxWidth(),
        contentPadding = PaddingValues(horizontal = 20.dp, vertical = 24.dp)
    ) {
        Column(
            modifier = Modifier.fillMaxWidth(),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Box(
                modifier = Modifier
                    .size(48.dp)
                    .clip(RoundedCornerShape(12.dp))
                    .background(ext.cardElevated)
                    .border(1.dp, ext.cardBorder, RoundedCornerShape(12.dp)),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = icon,
                    contentDescription = null,
                    tint = ext.mutedText,
                    modifier = Modifier.size(TradifyIconSize.Empty)
                )
            }
            Spacer(modifier = Modifier.height(14.dp))

            Text(
                text = title,
                style = MaterialTheme.typography.titleMedium,
                color = MaterialTheme.colorScheme.onBackground,
                textAlign = TextAlign.Center
            )
            Spacer(modifier = Modifier.height(5.dp))
            Text(
                text = description,
                style = MaterialTheme.typography.bodySmall,
                color = ext.mutedText,
                textAlign = TextAlign.Center
            )
            if (ctaLabel != null && onCtaClick != null) {
                Spacer(modifier = Modifier.height(16.dp))
                PrimaryButton(
                    text = ctaLabel,
                    onClick = onCtaClick,
                    modifier = Modifier.testTag("empty_state_cta_button")
                )
            }
        }
    }
}

/**
 * SearchInputBar — Minimal, matte charcoal fintech search bar with animated focus border
 * and smooth clear button visibility.
 */
@Composable
fun SearchInputBar(
    query: String,
    onQueryChange: (String) -> Unit,
    modifier: Modifier = Modifier,
    placeholder: String = "Search...",
    inputTestTag: String = "search_input",
    clearTestTag: String = "search_clear_button"
) {
    val ext = TradifyTheme.colors
    val focusManager = LocalFocusManager.current
    var isFocused by remember { androidx.compose.runtime.mutableStateOf(false) }

    val borderColor by animateColorAsState(
        targetValue = if (isFocused) ext.profit.copy(alpha = 0.72f) else ext.cardBorder,
        animationSpec = tween(TradifyMotion.SHORT_MS),
        label = "searchBorder"
    )
    val iconTint by animateColorAsState(
        targetValue = if (isFocused) ext.profit else ext.mutedText,
        animationSpec = tween(TradifyMotion.SHORT_MS),
        label = "searchIconTint"
    )
    val containerColor by animateColorAsState(
        targetValue = if (isFocused) ext.cardElevated else MaterialTheme.colorScheme.surface,
        animationSpec = tween(TradifyMotion.SHORT_MS),
        label = "searchContainer"
    )

    Surface(
        modifier = modifier
            .fillMaxWidth()
            .height(48.dp),
        shape = RoundedCornerShape(12.dp),
        color = containerColor,
        border = BorderStroke(1.dp, borderColor)
    ) {
        Row(
            modifier = Modifier
                .fillMaxSize()
                .padding(start = 14.dp, end = 4.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Icon(
                imageVector = Icons.Outlined.Search,
                contentDescription = "Search",
                tint = iconTint,
                modifier = Modifier.size(TradifyIconSize.Standard)
            )
            Spacer(modifier = Modifier.width(10.dp))
            Box(
                modifier = Modifier.weight(1f),
                contentAlignment = Alignment.CenterStart
            ) {
                if (query.isEmpty()) {
                    Text(
                        text = placeholder,
                        style = MaterialTheme.typography.bodyMedium,
                        color = ext.dimText,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
                BasicTextField(
                    value = query,
                    onValueChange = onQueryChange,
                    singleLine = true,
                    textStyle = MaterialTheme.typography.bodyMedium.copy(
                        color = MaterialTheme.colorScheme.onBackground
                    ),
                    cursorBrush = SolidColor(ext.profit),
                    keyboardOptions = KeyboardOptions(imeAction = ImeAction.Search),
                    keyboardActions = KeyboardActions(onSearch = { focusManager.clearFocus() }),
                    modifier = Modifier
                        .fillMaxWidth()
                        .onFocusChanged { isFocused = it.isFocused }
                        .testTag(inputTestTag)
                )
            }
            AnimatedVisibility(
                visible = query.isNotEmpty(),
                enter = fadeIn(tween(120)) + scaleIn(tween(120), initialScale = 0.8f),
                exit = fadeOut(tween(100)) + scaleOut(tween(100), targetScale = 0.8f)
            ) {
                IconButton(
                    onClick = { onQueryChange("") },
                    modifier = Modifier.testTag(clearTestTag)
                ) {
                    Icon(
                        imageVector = Icons.Outlined.Close,
                        contentDescription = "Clear search",
                        tint = ext.mutedText,
                        modifier = Modifier.size(TradifyIconSize.Button)
                    )
                }
            }
        }
    }
}

/**
 * 11. AppBottomNavigation — Minimal charcoal dock with animated sliding emerald indicator bar.
 * Respects system navigation bar insets and 48dp+ touch targets.
 */
@Composable
fun AppBottomNavigation(
    tabs: List<NavTabItem>,
    selectedRoute: String,
    onSelect: (String) -> Unit,
    modifier: Modifier = Modifier
) {
    val ext = TradifyTheme.colors
    val haptics = LocalHapticFeedback.current
    val selectedIndex = tabs.indexOfFirst { it.route == selectedRoute }.coerceAtLeast(0)

    Column(
        modifier = modifier
            .fillMaxWidth()
            .background(MaterialTheme.colorScheme.surface)
    ) {
        HorizontalDivider(thickness = 1.dp, color = ext.cardBorder)
        BoxWithConstraints(
            modifier = Modifier
                .fillMaxWidth()
                .navigationBarsPadding()
                .height(64.dp)
        ) {
            val tabWidth = maxWidth / tabs.size.toFloat()
            val indicatorWidth = 28.dp
            val targetOffset = tabWidth * selectedIndex + (tabWidth - indicatorWidth) / 2f
            val indicatorOffset by animateDpAsState(
                targetValue = targetOffset,
                animationSpec = tween(
                    durationMillis = if (TradifyTheme.reducedMotion) 0 else TradifyMotion.NAV_DURATION_MS,
                    easing = TradifyMotion.EaseOutExpo
                ),
                label = "navIndicator"
            )

            // Sliding top accent indicator
            Box(
                modifier = Modifier
                    .offset(x = indicatorOffset, y = 0.dp)
                    .width(indicatorWidth)
                    .height(2.5.dp)
                    .clip(RoundedCornerShape(bottomStart = 3.dp, bottomEnd = 3.dp))
                    .background(ext.profit)
            )

            Row(
                modifier = Modifier.fillMaxSize(),
                verticalAlignment = Alignment.CenterVertically
            ) {
                tabs.forEach { tab ->
                    val isSelected = tab.route == selectedRoute
                    val tint by animateColorAsState(
                        targetValue = if (isSelected) ext.profit else ext.mutedText,
                        animationSpec = tween(TradifyMotion.SHORT_MS),
                        label = "navTint"
                    )
                    Column(
                        modifier = Modifier
                            .weight(1f)
                            .height(64.dp)
                            .clickable(
                                interactionSource = remember { MutableInteractionSource() },
                                indication = ripple(bounded = false, radius = 32.dp)
                            ) {
                                if (!isSelected) {
                                    haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                }
                                onSelect(tab.route)
                            }
                            .testTag(tab.testTag),
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.Center
                    ) {
                        AnimatedContent(
                            targetState = isSelected,
                            transitionSpec = { fadeIn(tween(120)) togetherWith fadeOut(tween(100)) },
                            label = "navIcon"
                        ) { active ->
                            Icon(
                                imageVector = if (active) tab.selectedIcon else tab.unselectedIcon,
                                contentDescription = tab.label,
                                tint = tint,
                                modifier = Modifier.size(22.dp)
                            )
                        }
                        Spacer(modifier = Modifier.height(3.dp))
                        Text(
                            text = tab.label,
                            style = MaterialTheme.typography.labelSmall.copy(
                                fontWeight = if (isSelected) FontWeight.SemiBold else FontWeight.Medium
                            ),
                            color = tint,
                            maxLines = 1,
                            overflow = TextOverflow.Clip
                        )
                    }
                }
            }
        }
    }
}

/**
 * SaveSuccessOverlay — Brief, tasteful emerald checkmark feedback after saving a record.
 */
@Composable
fun SaveSuccessOverlay(
    visible: Boolean,
    message: String = "Saved",
    modifier: Modifier = Modifier
) {
    val ext = TradifyTheme.colors
    AnimatedVisibility(
        visible = visible,
        enter = fadeIn(tween(140)) + scaleIn(tween(180, easing = TradifyMotion.EaseOutExpo), initialScale = 0.88f),
        exit = fadeOut(tween(160)) + scaleOut(tween(160), targetScale = 0.94f),
        modifier = modifier
    ) {
        Surface(
            shape = RoundedCornerShape(14.dp),
            color = MaterialTheme.colorScheme.surface,
            border = BorderStroke(1.dp, ext.profit.copy(alpha = 0.45f)),
            shadowElevation = 6.dp
        ) {
            Row(
                modifier = Modifier.padding(horizontal = 20.dp, vertical = 14.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Box(
                    modifier = Modifier
                        .size(28.dp)
                        .clip(CircleShape)
                        .background(ext.profitContainer),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = Icons.Outlined.Check,
                        contentDescription = null,
                        tint = ext.profit,
                        modifier = Modifier.size(TradifyIconSize.Button)
                    )
                }
                Text(
                    text = message,
                    style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.SemiBold),
                    color = MaterialTheme.colorScheme.onBackground
                )
            }
        }
    }
}
