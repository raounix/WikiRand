package app.wikirand.ui

import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsFocusedAsState
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.RowScope
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.selection.toggleable
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.material3.ripple
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp

// ---------- elevation ----------

/** Fluent shadows pair a soft ambient shadow with a sharper key shadow. */
@Composable
fun Modifier.fluentShadow(elevation: Dp, shape: Shape): Modifier {
    val c = Fluent.colors
    return shadow(elevation, shape, clip = false, ambientColor = c.shadowAmbient, spotColor = c.shadowKey)
}

@Composable
fun FluentCard(
    modifier: Modifier = Modifier,
    shape: Shape = FluentShape.xLarge,
    elevation: Dp = 2.dp,
    color: Color = Fluent.colors.bg1,
    content: @Composable ColumnScope.() -> Unit,
) {
    Column(
        modifier
            .fluentShadow(elevation, shape)
            .clip(shape)
            .background(color)
            // Dark surfaces get a faint stroke instead of relying on shadows, as in Fluent's dark theme.
            .then(if (Fluent.colors.dark) Modifier.border(1.dp, Fluent.colors.stroke2.copy(alpha = 0.6f), shape) else Modifier),
        content = content,
    )
}

// ---------- buttons ----------

enum class Appearance { PRIMARY, SECONDARY, SUBTLE, OUTLINE, TINT }

@Composable
fun FluentButton(
    text: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    appearance: Appearance = Appearance.SECONDARY,
    icon: ImageVector? = null,
    iconAtEnd: Boolean = false,
    enabled: Boolean = true,
    large: Boolean = false,
) {
    val c = Fluent.colors
    val source = remember { MutableInteractionSource() }
    val pressed by source.collectIsPressedAsState()
    val (bg, fg, border) = when (appearance) {
        Appearance.PRIMARY -> Triple(if (pressed) c.brandBgPressed else c.brandBg, c.onBrand, Color.Transparent)
        Appearance.SECONDARY -> Triple(if (pressed) c.bg1Pressed else c.bg1, c.fg1, c.stroke1)
        Appearance.OUTLINE -> Triple(if (pressed) c.subtlePressed else Color.Transparent, c.fg1, c.stroke1)
        Appearance.SUBTLE -> Triple(if (pressed) c.subtlePressed else Color.Transparent, c.fg2, Color.Transparent)
        Appearance.TINT -> Triple(if (pressed) c.brandBg2.copy(alpha = 0.7f) else c.brandBg2, c.brandFg2, Color.Transparent)
    }
    val bgA by animateColorAsState(if (enabled) bg else c.bgDisabled, tween(FluentMotion.FASTER), label = "bg")
    val scale by animateFloatAsState(if (pressed) 0.97f else 1f, tween(FluentMotion.FAST, easing = FluentMotion.easyEase), label = "s")
    val shape = if (large) FluentShape.xLarge else FluentShape.large
    val brush = if (appearance == Appearance.PRIMARY && enabled && !pressed) Brush.linearGradient(c.brandGradient) else SolidColor(bgA)
    Row(
        modifier
            .graphicsLayer { scaleX = scale; scaleY = scale }
            .heightIn(min = if (large) 48.dp else 40.dp)
            .clip(shape)
            .background(brush)
            .border(1.dp, if (enabled) border else Color.Transparent, shape)
            .clickable(source, ripple(), enabled = enabled, role = Role.Button, onClick = onClick)
            .padding(horizontal = if (large) 20.dp else 14.dp),
        horizontalArrangement = Arrangement.Center,
        verticalAlignment = Alignment.CenterVertically,
    ) {
        val tint = if (enabled) fg else c.fgDisabled
        if (icon != null && !iconAtEnd) {
            Icon(icon, null, Modifier.size(20.dp), tint = tint)
            Spacer(Modifier.width(8.dp))
        }
        Text(text, style = if (large) FluentType.subtitle2 else FluentType.body1Strong, color = tint, maxLines = 1, overflow = TextOverflow.Ellipsis)
        if (icon != null && iconAtEnd) {
            Spacer(Modifier.width(8.dp))
            Icon(icon, null, Modifier.size(18.dp), tint = tint)
        }
    }
}

@Composable
fun FluentIconButton(
    icon: ImageVector,
    contentDescription: String?,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    appearance: Appearance = Appearance.SUBTLE,
    checked: Boolean = false,
    enabled: Boolean = true,
    size: Dp = 40.dp,
    tint: Color? = null,
) {
    val c = Fluent.colors
    val source = remember { MutableInteractionSource() }
    val pressed by source.collectIsPressedAsState()
    val bg = when {
        checked -> c.brandBg2
        appearance == Appearance.PRIMARY -> if (pressed) c.brandBgPressed else c.brandBg
        appearance == Appearance.SECONDARY -> if (pressed) c.bg1Pressed else c.bg2
        appearance == Appearance.TINT -> c.brandBg2
        else -> if (pressed) c.subtlePressed else Color.Transparent
    }
    val fg = when {
        !enabled -> c.fgDisabled
        tint != null -> tint
        checked || appearance == Appearance.TINT -> c.brandFg1
        appearance == Appearance.PRIMARY -> c.onBrand
        else -> c.fg2
    }
    val bgA by animateColorAsState(bg, tween(FluentMotion.FAST), label = "bg")
    val scale by animateFloatAsState(if (pressed) 0.9f else 1f, tween(FluentMotion.FAST), label = "s")
    val shape = FluentShape.large
    val brush = if (appearance == Appearance.PRIMARY && enabled && !pressed && !checked) Brush.linearGradient(c.brandGradient) else SolidColor(bgA)
    Box(
        modifier
            .size(size)
            .graphicsLayer { scaleX = scale; scaleY = scale }
            .clip(shape)
            .background(brush)
            .clickable(source, ripple(bounded = true), enabled = enabled, role = Role.Button, onClick = onClick),
        contentAlignment = Alignment.Center,
    ) {
        Icon(icon, contentDescription, Modifier.size(if (size >= 44.dp) 24.dp else 20.dp), tint = fg)
    }
}

// ---------- toggle ----------

/** Fluent toggle switch: a 40×20 track with a sliding 12dp thumb that grows when on. */
@Composable
fun FluentSwitch(checked: Boolean, modifier: Modifier = Modifier) {
    val c = Fluent.colors
    val track by animateColorAsState(if (checked) c.brandBg else Color.Transparent, tween(FluentMotion.FAST), label = "t")
    val thumb by animateColorAsState(if (checked) c.onBrand else c.strokeAccessible, tween(FluentMotion.FAST), label = "th")
    val x by animateDpAsState(if (checked) 22.dp else 4.dp, tween(FluentMotion.NORMAL, easing = FluentMotion.decelerateMid), label = "x")
    Box(
        modifier
            .size(40.dp, 20.dp)
            .clip(FluentShape.circular)
            .background(track)
            .border(1.dp, if (checked) Color.Transparent else c.strokeAccessible, FluentShape.circular),
    ) {
        Box(Modifier.align(Alignment.CenterStart).offset(x = x).size(14.dp).clip(FluentShape.circular).background(thumb))
    }
}

// ---------- list items & sections ----------

@Composable
fun SectionHeader(text: String, modifier: Modifier = Modifier) {
    Text(
        text, style = FluentType.caption1Strong, color = Fluent.colors.fg3,
        modifier = modifier.padding(start = 20.dp, end = 20.dp, top = 20.dp, bottom = 8.dp),
    )
}

@Composable
fun ListGroup(modifier: Modifier = Modifier, content: @Composable ColumnScope.() -> Unit) {
    FluentCard(modifier.padding(horizontal = 16.dp).fillMaxWidth(), elevation = 1.dp, content = content)
}

@Composable
fun ListDivider(inset: Dp = 52.dp) {
    Box(Modifier.padding(start = inset).fillMaxWidth().height(1.dp).background(Fluent.colors.divider))
}

@Composable
fun ListItem(
    title: String,
    modifier: Modifier = Modifier,
    subtitle: String? = null,
    icon: ImageVector? = null,
    onClick: (() -> Unit)? = null,
    trailing: @Composable RowScope.() -> Unit = {},
) {
    val c = Fluent.colors
    Row(
        modifier
            .fillMaxWidth()
            .then(if (onClick != null) Modifier.clickable(onClick = onClick) else Modifier)
            .heightIn(min = 56.dp)
            .padding(horizontal = 16.dp, vertical = 10.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        if (icon != null) {
            Icon(icon, null, Modifier.size(22.dp), tint = c.fg2)
            Spacer(Modifier.width(14.dp))
        }
        Column(Modifier.weight(1f)) {
            Text(title, style = FluentType.body2, color = c.fg1)
            if (subtitle != null) Text(subtitle, style = FluentType.caption1, color = c.fg3, modifier = Modifier.padding(top = 2.dp))
        }
        trailing()
    }
}

@Composable
fun SwitchItem(title: String, checked: Boolean, onChange: (Boolean) -> Unit, icon: ImageVector? = null, subtitle: String? = null) {
    ListItem(
        title, subtitle = subtitle, icon = icon,
        modifier = Modifier.toggleable(checked, role = Role.Switch, onValueChange = onChange),
    ) {
        Spacer(Modifier.width(12.dp))
        FluentSwitch(checked)
    }
}

// ---------- segmented control ----------

@Composable
fun <T> Segmented(options: List<Pair<T, String>>, selected: T, onSelect: (T) -> Unit, modifier: Modifier = Modifier) {
    val c = Fluent.colors
    Row(
        modifier.clip(FluentShape.large).background(c.bg3).padding(3.dp),
        horizontalArrangement = Arrangement.spacedBy(2.dp),
    ) {
        for ((value, label) in options) {
            val on = value == selected
            val bg by animateColorAsState(if (on) c.bg1 else Color.Transparent, tween(FluentMotion.FAST), label = "seg")
            Box(
                Modifier
                    .weight(1f)
                    .then(if (on) Modifier.fluentShadow(1.dp, FluentShape.medium) else Modifier)
                    .clip(FluentShape.medium)
                    .background(bg)
                    .clickable { onSelect(value) }
                    .padding(vertical = 8.dp),
                contentAlignment = Alignment.Center,
            ) {
                Text(label, style = if (on) FluentType.body1Strong else FluentType.body1, color = if (on) c.fg1 else c.fg3, maxLines = 1)
            }
        }
    }
}

// ---------- chips / tags ----------

@Composable
fun FluentChip(
    text: String,
    modifier: Modifier = Modifier,
    selected: Boolean = false,
    dashed: Boolean = false,
    dimmed: Boolean = false,
    leading: ImageVector? = null,
    onDismiss: (() -> Unit)? = null,
    dismissLabel: String? = null,
    onClick: (() -> Unit)? = null,
) {
    val c = Fluent.colors
    val bg = when { selected -> c.brandBg2; dashed -> Color.Transparent; else -> c.bg2 }
    val fg = when { dimmed -> c.fg4; selected -> c.brandFg2; else -> c.fg2 }
    Row(
        modifier
            .clip(FluentShape.circular)
            .background(bg)
            .border(1.dp, if (selected) c.brandStroke.copy(alpha = 0.35f) else c.stroke2, FluentShape.circular)
            .then(if (onClick != null) Modifier.clickable(onClick = onClick) else Modifier)
            .heightIn(min = 32.dp)
            .padding(start = 12.dp, end = if (onDismiss != null) 4.dp else 12.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        if (leading != null) {
            Icon(leading, null, Modifier.size(16.dp), tint = fg)
            Spacer(Modifier.width(6.dp))
        }
        Text(text, style = FluentType.body1, color = fg, maxLines = 1, overflow = TextOverflow.Ellipsis)
        if (onDismiss != null) {
            Box(
                Modifier.padding(start = 2.dp).size(26.dp).clip(FluentShape.circular).clickable(onClick = onDismiss),
                contentAlignment = Alignment.Center,
            ) { Icon(FluentIcons.Dismiss, dismissLabel, Modifier.size(14.dp), tint = fg) }
        }
    }
}

// ---------- text field ----------

/** Fluent input: a filled field whose bottom stroke turns into a 2dp brand underline on focus. */
@Composable
fun FluentTextField(
    value: String,
    onValueChange: (String) -> Unit,
    placeholder: String,
    modifier: Modifier = Modifier,
    onSubmit: () -> Unit = {},
) {
    val c = Fluent.colors
    val source = remember { MutableInteractionSource() }
    val focused by source.collectIsFocusedAsState()
    val underline by animateDpAsState(if (focused) 2.dp else 1.dp, tween(FluentMotion.FAST), label = "u")
    val lineColor = if (focused) c.brandStroke else c.strokeAccessible
    BasicTextField(
        value = value,
        onValueChange = onValueChange,
        singleLine = true,
        interactionSource = source,
        textStyle = FluentType.body2.copy(color = c.fg1),
        cursorBrush = SolidColor(c.brandFg1),
        keyboardOptions = KeyboardOptions(imeAction = ImeAction.Done),
        keyboardActions = KeyboardActions(onDone = { onSubmit() }),
        modifier = modifier,
        decorationBox = { inner ->
            Box(
                Modifier
                    .clip(FluentShape.large)
                    .background(c.bg2)
                    .border(1.dp, c.stroke2, FluentShape.large)
                    .drawBehind {
                        val w = underline.toPx()
                        drawRect(lineColor, topLeft = Offset(0f, size.height - w), size = size.copy(height = w))
                    }
                    .heightIn(min = 44.dp)
                    .padding(horizontal = 12.dp),
                contentAlignment = Alignment.CenterStart,
            ) {
                if (value.isEmpty()) Text(placeholder, style = FluentType.body2, color = c.fg4, maxLines = 1, overflow = TextOverflow.Ellipsis)
                inner()
            }
        },
    )
}

// ---------- feedback ----------

@Composable
fun FluentProgressBar(fraction: Float, paused: Boolean, modifier: Modifier = Modifier) {
    val c = Fluent.colors
    val color by animateColorAsState(if (paused) c.fg4 else c.brandBg, tween(FluentMotion.NORMAL), label = "pb")
    Box(modifier.height(3.dp).clip(FluentShape.circular).background(c.bg3)) {
        Box(
            Modifier
                .fillMaxWidth(fraction.coerceIn(0f, 1f))
                .height(3.dp)
                .clip(FluentShape.circular)
                .background(if (paused) SolidColor(color) else Brush.horizontalGradient(c.brandGradient)),
        )
    }
}

/** Fluent skeleton with the "wave" shimmer. */
@Composable
fun Skeleton(modifier: Modifier = Modifier, shape: Shape = FluentShape.medium) {
    val c = Fluent.colors
    val t = rememberInfiniteTransition(label = "sk")
    val x by t.animateFloat(-1f, 2f, infiniteRepeatable(tween(1400, easing = LinearEasing), RepeatMode.Restart), label = "x")
    Box(
        modifier.clip(shape).drawBehind {
            drawRect(c.skeleton)
            val w = size.width
            drawRect(
                Brush.linearGradient(
                    listOf(c.skeleton, c.skeletonShine, c.skeleton),
                    start = Offset(w * x - w * 0.5f, 0f), end = Offset(w * x, size.height),
                ),
            )
        },
    )
}

@Composable
fun MessageBar(
    title: String,
    body: String,
    modifier: Modifier = Modifier,
    action: (@Composable () -> Unit)? = null,
) {
    val c = Fluent.colors
    Row(
        modifier
            .clip(FluentShape.large)
            .background(c.dangerBg)
            .border(1.dp, c.danger.copy(alpha = 0.35f), FluentShape.large)
            .padding(14.dp),
        verticalAlignment = Alignment.Top,
    ) {
        Icon(FluentIcons.Warning, null, Modifier.size(20.dp), tint = c.danger)
        Spacer(Modifier.width(12.dp))
        Column(Modifier.weight(1f)) {
            Text(title, style = FluentType.body1Strong, color = c.fg1)
            Text(body, style = FluentType.body1, color = c.fg2, modifier = Modifier.padding(top = 2.dp))
            if (action != null) {
                Spacer(Modifier.height(12.dp))
                action()
            }
        }
    }
}

@Composable
fun FluentToast(text: String, modifier: Modifier = Modifier) {
    val c = Fluent.colors
    // Fluent toasts are inverted surfaces.
    val bg = if (c.dark) Color(0xFFF5F5F5) else Color(0xFF292929)
    val fg = if (c.dark) Color(0xFF242424) else Color.White
    Row(
        modifier
            .fluentShadow(8.dp, FluentShape.large)
            .clip(FluentShape.large)
            .background(bg)
            .padding(horizontal = 16.dp, vertical = 12.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Icon(FluentIcons.Info, null, Modifier.size(18.dp), tint = fg)
        Spacer(Modifier.width(10.dp))
        Text(text, style = FluentType.body1, color = fg)
    }
}

@Composable
fun LogoTile(size: Dp = 32.dp) {
    val c = Fluent.colors
    Box(
        Modifier
            .size(size)
            .clip(RoundedCornerShape(size * 0.28f))
            .background(Brush.linearGradient(c.brandGradient)),
        contentAlignment = Alignment.Center,
    ) {
        Icon(FluentIcons.Logo, null, Modifier.size(size * 0.72f), tint = Color.White)
    }
}

@Composable
fun Pill(text: String, modifier: Modifier = Modifier, brand: Boolean = false) {
    val c = Fluent.colors
    Text(
        text,
        style = FluentType.caption1Strong,
        color = if (brand) c.brandFg2 else c.fg3,
        modifier = modifier
            .clip(FluentShape.circular)
            .background(if (brand) c.brandBg2 else c.bg3)
            .padding(horizontal = 8.dp, vertical = 2.dp),
    )
}

@Composable
fun BoxScope.EmptyState(icon: ImageVector, title: String, body: String) {
    val c = Fluent.colors
    Column(Modifier.align(Alignment.Center).padding(32.dp), horizontalAlignment = Alignment.CenterHorizontally) {
        Box(Modifier.size(72.dp).clip(FluentShape.circular).background(c.brandBg2), contentAlignment = Alignment.Center) {
            Icon(icon, null, Modifier.size(34.dp), tint = c.brandFg1)
        }
        Spacer(Modifier.height(16.dp))
        Text(title, style = FluentType.subtitle1, color = c.fg1)
        Spacer(Modifier.height(6.dp))
        Text(body, style = FluentType.body1.copy(textAlign = androidx.compose.ui.text.style.TextAlign.Center), color = c.fg3)
    }
}
