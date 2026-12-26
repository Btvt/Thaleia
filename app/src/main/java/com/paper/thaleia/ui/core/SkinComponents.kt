package com.paper.thaleia.ui.core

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
import androidx.compose.foundation.layout.RowScope
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.WindowInsetsSides
import androidx.compose.foundation.layout.defaultMinSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.only
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.paper.thaleia.BuildConfig
import com.paper.thaleia.R
import com.paper.thaleia.data.AppSkin
import com.paper.thaleia.ui.theme.LocalAppSkin
import com.paper.thaleia.ui.theme.LocalSkin

/** Compact icon-only back action shared by every skin top bar. */
@Composable
private fun SkinBackButton(onBack: () -> Unit) {
    IconButton(
        onClick = onBack,
        modifier = Modifier.size(48.dp),
    ) {
        Icon(
            painter = painterResource(R.drawable.ic_arrow_back),
            contentDescription = stringResource(R.string.action_back),
            tint = MaterialTheme.colorScheme.onBackground,
            modifier = Modifier.size(24.dp),
        )
    }
}

val LocalTopInsetConsumed = staticCompositionLocalOf { false }
val LocalBottomInsetConsumed = staticCompositionLocalOf { false }

@Composable
fun SkinPageScaffold(
    title: String,
    modifier: Modifier = Modifier,
    kicker: String? = null,
    subtitle: String? = null,
    titleBadge: (@Composable () -> Unit)? = null,
    titleActions: @Composable RowScope.() -> Unit = {},
    onBack: (() -> Unit)? = null,
    actions: @Composable RowScope.() -> Unit = {},
    snackbarHost: @Composable () -> Unit = {},
    content: @Composable (PaddingValues) -> Unit,
) {
    val bottomConsumed = LocalBottomInsetConsumed.current
    val topConsumed = LocalTopInsetConsumed.current
    Scaffold(
        modifier = modifier,
        containerColor = Color.Transparent,
        contentColor = MaterialTheme.colorScheme.onBackground,
        contentWindowInsets = when {
            bottomConsumed && topConsumed -> WindowInsets(0, 0, 0, 0)
            bottomConsumed -> WindowInsets.safeDrawing.only(WindowInsetsSides.Top + WindowInsetsSides.Horizontal)
            topConsumed -> WindowInsets.safeDrawing.only(WindowInsetsSides.Bottom + WindowInsetsSides.Horizontal)
            else -> WindowInsets.safeDrawing.only(
                WindowInsetsSides.Top + WindowInsetsSides.Bottom + WindowInsetsSides.Horizontal,
            )
        },
        topBar = {
            SkinTopBar(
                title = title,
                kicker = kicker,
                subtitle = subtitle,
                titleBadge = titleBadge,
                titleActions = titleActions,
                onBack = onBack,
                applyStatusBarInset = !topConsumed,
                actions = actions,
            )
        },
        snackbarHost = snackbarHost,
        content = content,
    )
}

@Composable
private fun SkinTopBar(
    title: String,
    kicker: String?,
    subtitle: String?,
    titleBadge: (@Composable () -> Unit)?,
    titleActions: @Composable RowScope.() -> Unit,
    onBack: (() -> Unit)?,
    applyStatusBarInset: Boolean,
    actions: @Composable RowScope.() -> Unit,
) {
    val skin = LocalAppSkin.current
    val insetModifier = if (applyStatusBarInset) Modifier.statusBarsPadding() else Modifier
    when (skin) {
        AppSkin.EDITORIAL -> Column(
            modifier = Modifier
                .fillMaxWidth()
                .then(insetModifier)
                .padding(horizontal = 24.dp, vertical = 10.dp),
        ) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                if (onBack != null) {
                    SkinBackButton(onBack)
                }
                if (kicker != null) {
                    Text(
                        text = kicker.uppercase(),
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.tertiary,
                        modifier = Modifier.padding(start = 4.dp),
                    )
                }
                Spacer(Modifier.weight(1f))
                actions()
            }
            Row(verticalAlignment = Alignment.CenterVertically) {
                Text(
                    text = title,
                    style = MaterialTheme.typography.headlineLarge.copy(fontSize = 36.sp, lineHeight = 40.sp),
                    color = MaterialTheme.colorScheme.onBackground,
                    modifier = Modifier.semantics { heading() },
                )
                titleBadge?.invoke()
                Spacer(Modifier.weight(1f))
                titleActions()
            }
            if (subtitle != null) {
                Text(
                    text = subtitle,
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.padding(top = 2.dp),
                )
            }
            HorizontalDivider(
                modifier = Modifier.padding(top = 10.dp),
                thickness = 1.dp,
                color = MaterialTheme.colorScheme.onBackground.copy(alpha = 0.6f),
            )
            HorizontalDivider(
                modifier = Modifier.padding(top = 3.dp),
                thickness = 1.dp,
                color = MaterialTheme.colorScheme.outlineVariant,
            )
        }

        AppSkin.BOTANICAL -> Surface(
            modifier = Modifier.fillMaxWidth(),
            color = MaterialTheme.colorScheme.surface.copy(alpha = 0.94f),
            shape = RoundedCornerShape(bottomStart = 28.dp, bottomEnd = 28.dp),
            shadowElevation = 1.dp,
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .then(insetModifier)
                    .padding(horizontal = 20.dp, vertical = 12.dp),
                verticalArrangement = Arrangement.spacedBy(2.dp),
            ) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    if (onBack != null) {
                        SkinBackButton(onBack)
                    }
                    if (kicker != null) {
                        Text(
                            text = kicker,
                            style = MaterialTheme.typography.labelMedium,
                            color = MaterialTheme.colorScheme.primary,
                        )
                    }
                    Spacer(Modifier.weight(1f))
                    actions()
                }
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Box(
                        modifier = Modifier
                            .size(10.dp)
                            .clip(CircleShape)
                            .background(MaterialTheme.colorScheme.secondary),
                    )
                    Spacer(Modifier.width(10.dp))
                    Row(
                        modifier = Modifier.weight(1f),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Text(
                            text = title,
                            style = MaterialTheme.typography.headlineMedium,
                            color = MaterialTheme.colorScheme.onBackground,
                            modifier = Modifier.semantics { heading() },
                        )
                        titleBadge?.invoke()
                        Spacer(Modifier.weight(1f))
                        titleActions()
                    }
                }
                if (subtitle != null) {
                    Text(
                        text = subtitle,
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.padding(start = 20.dp),
                    )
                }
            }
        }

        AppSkin.MINIMALIST -> Column(
            modifier = Modifier
                .fillMaxWidth()
                .then(insetModifier)
                .padding(start = 20.dp, end = 20.dp, top = 10.dp, bottom = 4.dp),
        ) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .heightIn(min = 52.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                if (onBack != null) {
                    SkinBackButton(onBack)
                }
                Column(modifier = Modifier.weight(1f)) {
                    if (kicker != null) {
                        Text(
                            text = kicker,
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.tertiary,
                        )
                    }
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Text(
                            text = title,
                            style = MaterialTheme.typography.headlineSmall,
                            fontWeight = FontWeight.SemiBold,
                            color = MaterialTheme.colorScheme.onBackground,
                            modifier = Modifier.semantics { heading() },
                        )
                        titleBadge?.invoke()
                        Spacer(Modifier.weight(1f))
                        titleActions()
                    }
                }
                actions()
            }
            if (subtitle != null) {
                Text(
                    text = subtitle,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.padding(bottom = 8.dp),
                )
            }
        }

        AppSkin.ROSEWATER -> Column(
            modifier = Modifier
                .fillMaxWidth()
                .then(insetModifier)
                .padding(horizontal = 20.dp, vertical = 10.dp),
            verticalArrangement = Arrangement.spacedBy(3.dp),
        ) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                if (onBack != null) {
                    SkinBackButton(onBack)
                }
                if (kicker != null) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                        modifier = Modifier.padding(start = 4.dp),
                    ) {
                        Box(
                            modifier = Modifier
                                .size(8.dp)
                                .clip(CircleShape)
                                .background(MaterialTheme.colorScheme.secondary),
                        )
                        Text(
                            text = kicker,
                            style = MaterialTheme.typography.labelMedium,
                            color = MaterialTheme.colorScheme.primary,
                        )
                    }
                }
                Spacer(Modifier.weight(1f))
                actions()
            }
            Row(verticalAlignment = Alignment.CenterVertically) {
                Text(
                    text = title,
                    style = MaterialTheme.typography.headlineMedium,
                    fontWeight = FontWeight.Bold,
                    color = MaterialTheme.colorScheme.onBackground,
                    modifier = Modifier.semantics { heading() },
                )
                titleBadge?.invoke()
                Spacer(Modifier.weight(1f))
                titleActions()
            }
            if (subtitle != null) {
                Text(
                    text = subtitle,
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
        }

        AppSkin.AETHER -> Column(
            modifier = Modifier
                .fillMaxWidth()
                .then(insetModifier)
                .padding(horizontal = 24.dp, vertical = 12.dp),
        ) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                if (onBack != null) {
                    SkinBackButton(onBack)
                }
                if (kicker != null) {
                    Text(
                        text = kicker.uppercase(),
                        style = MaterialTheme.typography.labelSmall,
                        letterSpacing = 1.8.sp,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.padding(start = 4.dp),
                    )
                }
                Spacer(Modifier.weight(1f))
                actions()
            }
            Row(verticalAlignment = Alignment.CenterVertically) {
                Text(
                    text = title,
                    style = MaterialTheme.typography.headlineLarge,
                    color = MaterialTheme.colorScheme.onBackground,
                    modifier = Modifier
                        .padding(top = 2.dp)
                        .semantics { heading() },
                )
                titleBadge?.invoke()
                Spacer(Modifier.weight(1f))
                titleActions()
            }
            if (subtitle != null) {
                Text(
                    text = subtitle,
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.padding(top = 2.dp),
                )
            }
            Box(
                modifier = Modifier
                    .padding(top = 8.dp)
                    .fillMaxWidth()
                    .height(1.dp)
                    .background(
                        Brush.horizontalGradient(
                            listOf(
                                MaterialTheme.colorScheme.primary.copy(alpha = 0.45f),
                                MaterialTheme.colorScheme.tertiary.copy(alpha = 0.6f),
                                Color.Transparent,
                            ),
                        ),
                    ),
            )
        }

        AppSkin.SOLSTICE -> Column(
            modifier = Modifier
                .fillMaxWidth()
                .then(insetModifier)
                .padding(horizontal = 20.dp, vertical = 10.dp),
            verticalArrangement = Arrangement.spacedBy(3.dp),
        ) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                if (onBack != null) {
                    SkinBackButton(onBack)
                }
                if (kicker != null) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                        modifier = Modifier.padding(start = 4.dp),
                    ) {
                        Box(
                            modifier = Modifier
                                .size(8.dp)
                                .clip(CircleShape)
                                .background(MaterialTheme.colorScheme.secondary),
                        )
                        Text(
                            text = kicker.uppercase(),
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    }
                }
                Spacer(Modifier.weight(1f))
                actions()
            }
            Row(verticalAlignment = Alignment.CenterVertically) {
                Text(
                    text = title,
                    style = MaterialTheme.typography.headlineLarge,
                    color = MaterialTheme.colorScheme.onBackground,
                    modifier = Modifier.semantics { heading() },
                )
                titleBadge?.invoke()
                Spacer(Modifier.weight(1f))
                titleActions()
            }
            if (subtitle != null) {
                Text(
                    text = subtitle,
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
        }
    }
}

@Composable
fun skinCardShape(skin: AppSkin, cornerRadius: Dp): Shape = when (skin) {
    AppSkin.EDITORIAL -> RoundedCornerShape(2.dp)
    AppSkin.BOTANICAL -> RoundedCornerShape(cornerRadius.coerceAtLeast(22.dp))
    AppSkin.MINIMALIST -> RoundedCornerShape(20.dp)
    AppSkin.ROSEWATER -> RoundedCornerShape(26.dp)
    AppSkin.AETHER -> RoundedCornerShape(28.dp)
    AppSkin.SOLSTICE -> RoundedCornerShape(26.dp)
}

@Composable
fun SkinCard(
    modifier: Modifier = Modifier,
    onClick: (() -> Unit)? = null,
    containerColor: Color? = null,
    borderColor: Color? = null,
    contentPadding: PaddingValues? = null,
    content: @Composable ColumnScope.() -> Unit,
) {
    val skin = LocalAppSkin.current
    val definition = LocalSkin.current
    val shape = skinCardShape(skin, definition.cornerRadius)
    val color = containerColor ?: when (skin) {
        AppSkin.EDITORIAL -> MaterialTheme.colorScheme.surface
        AppSkin.BOTANICAL -> MaterialTheme.colorScheme.surfaceContainerLow
        AppSkin.MINIMALIST -> MaterialTheme.colorScheme.surface
        AppSkin.ROSEWATER -> MaterialTheme.colorScheme.surfaceContainerLowest
        AppSkin.AETHER -> MaterialTheme.colorScheme.surface.copy(alpha = 0.86f)
        AppSkin.SOLSTICE -> MaterialTheme.colorScheme.surfaceContainerLow
    }
    val padding = contentPadding ?: when (skin) {
        AppSkin.EDITORIAL -> PaddingValues(horizontal = 20.dp, vertical = 18.dp)
        AppSkin.BOTANICAL -> PaddingValues(20.dp)
        AppSkin.MINIMALIST -> PaddingValues(18.dp)
        AppSkin.ROSEWATER -> PaddingValues(20.dp)
        AppSkin.AETHER -> PaddingValues(20.dp)
        AppSkin.SOLSTICE -> PaddingValues(20.dp)
    }
    val clickModifier = if (onClick != null) {
        Modifier.clickable(role = Role.Button, onClick = onClick)
    } else {
        Modifier
    }
    val base = modifier
        .clip(shape)
        .background(color)
        .then(clickModifier)
    val framed = when (skin) {
        AppSkin.EDITORIAL -> base.border(
            BorderStroke(1.dp, borderColor ?: MaterialTheme.colorScheme.outlineVariant),
            shape,
        )
        AppSkin.BOTANICAL -> base.border(
            BorderStroke(1.dp, borderColor ?: MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.65f)),
            shape,
        )
        AppSkin.MINIMALIST -> if (borderColor != null) base.border(BorderStroke(1.dp, borderColor), shape) else base
        AppSkin.ROSEWATER -> base.border(
            BorderStroke(1.dp, borderColor ?: MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.8f)),
            shape,
        )
        AppSkin.AETHER -> base.border(
            BorderStroke(1.dp, borderColor ?: MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.6f)),
            shape,
        )
        AppSkin.SOLSTICE -> base.border(
            BorderStroke(1.dp, borderColor ?: MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.55f)),
            shape,
        )
    }
    Column(
        modifier = framed.padding(padding),
        verticalArrangement = Arrangement.spacedBy(
            when (skin) {
                AppSkin.ROSEWATER, AppSkin.AETHER, AppSkin.SOLSTICE -> 12.dp
                else -> 10.dp
            },
        ),
        content = content,
    )
}

@Composable
fun SkinSectionTitle(
    title: String,
    modifier: Modifier = Modifier,
    trailing: (@Composable () -> Unit)? = null,
    titleBadge: (@Composable () -> Unit)? = null,
) {
    val skin = LocalAppSkin.current
    when (skin) {
        AppSkin.EDITORIAL -> Column(modifier.fillMaxWidth()) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Row(
                    modifier = Modifier.weight(1f),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Text(
                        text = title,
                        style = MaterialTheme.typography.titleLarge,
                        modifier = Modifier.weight(1f, fill = false).semantics { heading() },
                    )
                    titleBadge?.invoke()
                }
                trailing?.invoke()
            }
            HorizontalDivider(
                modifier = Modifier.padding(top = 4.dp),
                color = MaterialTheme.colorScheme.outlineVariant,
            )
        }

        AppSkin.BOTANICAL -> Row(
            modifier = modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Box(
                modifier = Modifier
                    .size(8.dp)
                    .clip(CircleShape)
                    .background(MaterialTheme.colorScheme.secondary),
            )
            Spacer(Modifier.width(10.dp))
            Row(
                modifier = Modifier.weight(1f),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Text(
                    text = title,
                    style = MaterialTheme.typography.titleLarge,
                    modifier = Modifier.weight(1f, fill = false).semantics { heading() },
                )
                titleBadge?.invoke()
            }
            trailing?.invoke()
        }

        AppSkin.MINIMALIST -> Row(
            modifier = modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Row(
                modifier = Modifier.weight(1f),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Text(
                    text = title,
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.SemiBold,
                    color = MaterialTheme.colorScheme.onBackground,
                    modifier = Modifier.weight(1f, fill = false).semantics { heading() },
                )
                titleBadge?.invoke()
            }
            trailing?.invoke()
        }

        AppSkin.ROSEWATER -> Row(
            modifier = modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            Box(
                modifier = Modifier
                    .size(8.dp)
                    .clip(CircleShape)
                    .background(MaterialTheme.colorScheme.secondary),
            )
            Row(
                modifier = Modifier.weight(1f),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Text(
                    text = title,
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.Bold,
                    color = MaterialTheme.colorScheme.onBackground,
                    modifier = Modifier.weight(1f, fill = false).semantics { heading() },
                )
                titleBadge?.invoke()
            }
            trailing?.invoke()
        }

        AppSkin.AETHER -> Row(
            modifier = modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Row(
                modifier = Modifier.weight(1f),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Text(
                    text = title,
                    style = MaterialTheme.typography.titleLarge,
                    color = MaterialTheme.colorScheme.onBackground,
                    modifier = Modifier.weight(1f, fill = false).semantics { heading() },
                )
                titleBadge?.invoke()
            }
            trailing?.invoke()
        }

        AppSkin.SOLSTICE -> Column(modifier.fillMaxWidth()) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Row(
                    modifier = Modifier.weight(1f),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Text(
                        text = title,
                        style = MaterialTheme.typography.titleLarge,
                        color = MaterialTheme.colorScheme.onBackground,
                        modifier = Modifier.weight(1f, fill = false).semantics { heading() },
                    )
                    titleBadge?.invoke()
                }
                trailing?.invoke()
            }
            Box(
                modifier = Modifier
                    .padding(top = 4.dp)
                    .width(28.dp)
                    .height(2.dp)
                    .clip(RoundedCornerShape(50))
                    .background(MaterialTheme.colorScheme.primary),
            )
        }
    }
}

@Composable
fun DebugBadge(modifier: Modifier = Modifier) {
    if (!BuildConfig.DEBUG) return
    Text(
        text = stringResource(R.string.home_debug_badge),
        style = MaterialTheme.typography.labelSmall.copy(fontStyle = FontStyle.Italic),
        fontWeight = FontWeight.Bold,
        color = MaterialTheme.colorScheme.error,
        modifier = modifier.padding(start = 6.dp),
    )
}

@Composable
fun SkinChip(
    label: String,
    selected: Boolean,
    onClick: (() -> Unit)?,
    modifier: Modifier = Modifier,
    enabled: Boolean = true,
    compact: Boolean = false,
    minWidth: Dp? = null,
    horizontalPadding: Dp? = null,
    leadingIcon: (@Composable () -> Unit)? = null,
    trailingIcon: (@Composable () -> Unit)? = null,
    onTrailingClick: (() -> Unit)? = null,
    trailingContentDescription: String? = null,
) {
    val skin = LocalAppSkin.current
    val shape = when (skin) {
        AppSkin.EDITORIAL -> RoundedCornerShape(2.dp)
        else -> RoundedCornerShape(50)
    }
    val container = when {
        !enabled -> MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.5f)
        selected -> MaterialTheme.colorScheme.primary
        else -> MaterialTheme.colorScheme.surface
    }
    val content = when {
        !enabled -> MaterialTheme.colorScheme.onSurface.copy(alpha = 0.38f)
        selected -> MaterialTheme.colorScheme.onPrimary
        else -> MaterialTheme.colorScheme.onSurface
    }
    val borderColor = when {
        !enabled -> MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.5f)
        selected -> container
        skin == AppSkin.MINIMALIST -> Color.Transparent
        skin == AppSkin.AETHER -> MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.7f)
        skin == AppSkin.ROSEWATER -> MaterialTheme.colorScheme.primaryContainer
        else -> MaterialTheme.colorScheme.outlineVariant
    }
    Row(
        modifier = modifier
            .defaultMinSize(
                minWidth = minWidth ?: Dp.Unspecified,
                minHeight = if (compact) 32.dp else 48.dp,
            )
            .clip(shape)
            .background(container)
            .border(1.dp, borderColor, shape)
            .then(
                if (onClick != null) {
                    Modifier.clickable(enabled = enabled, role = Role.Button, onClick = onClick)
                } else {
                    Modifier
                },
            )
            .padding(
                horizontal = horizontalPadding
                    ?: if (compact) 8.dp else if (skin == AppSkin.MINIMALIST) 12.dp else 14.dp,
                vertical = if (compact) 2.dp else 6.dp,
            ),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = if (minWidth != null) {
            Arrangement.spacedBy(6.dp, Alignment.CenterHorizontally)
        } else {
            Arrangement.spacedBy(6.dp)
        },
    ) {
        leadingIcon?.invoke()
        Text(
            text = label,
            style = when {
                compact -> MaterialTheme.typography.labelSmall
                skin == AppSkin.MINIMALIST || skin == AppSkin.AETHER -> MaterialTheme.typography.labelMedium
                else -> MaterialTheme.typography.bodyMedium
            },
            fontWeight = if (selected) FontWeight.SemiBold else FontWeight.Normal,
            color = content,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
        )
        trailingIcon?.let { icon ->
            if (onTrailingClick != null) {
                Box(
                    modifier = Modifier
                        .size(24.dp)
                        .clip(CircleShape)
                        .clickable(role = Role.Button, onClick = onTrailingClick)
                        .then(
                            if (trailingContentDescription != null) {
                                Modifier.semantics { contentDescription = trailingContentDescription }
                            } else {
                                Modifier
                            },
                        ),
                    contentAlignment = Alignment.Center,
                ) {
                    icon()
                }
            } else {
                icon()
            }
        }
    }
}

@Composable
fun SkinPrimaryButton(
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    enabled: Boolean = true,
    compact: Boolean = false,
    content: @Composable RowScope.() -> Unit,
) {
    val skin = LocalAppSkin.current
    val shape = when (skin) {
        AppSkin.EDITORIAL -> RoundedCornerShape(2.dp)
        else -> RoundedCornerShape(50)
    }
    Button(
        onClick = onClick,
        enabled = enabled,
        modifier = modifier.heightIn(min = if (compact) 44.dp else 52.dp),
        shape = shape,
        contentPadding = PaddingValues(
            horizontal = 20.dp,
            vertical = if (compact) 6.dp else 12.dp,
        ),
        colors = ButtonDefaults.buttonColors(
            containerColor = MaterialTheme.colorScheme.primary,
        ),
        content = content,
    )
}

@Composable
fun SkinOutlinedButton(
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    enabled: Boolean = true,
    content: @Composable RowScope.() -> Unit,
) {
    val skin = LocalAppSkin.current
    val shape = when (skin) {
        AppSkin.EDITORIAL -> RoundedCornerShape(2.dp)
        else -> RoundedCornerShape(50)
    }
    OutlinedButton(
        onClick = onClick,
        enabled = enabled,
        modifier = modifier.heightIn(min = 52.dp),
        shape = shape,
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline),
        contentPadding = PaddingValues(horizontal = 20.dp, vertical = 12.dp),
        content = content,
    )
}

@Composable
fun SkinActionButton(
    onClick: () -> Unit,
    contentDescription: String,
    modifier: Modifier = Modifier,
    enabled: Boolean = true,
    iconRes: Int,
) {
    IconButton(
        onClick = onClick,
        enabled = enabled,
        modifier = modifier.size(48.dp),
    ) {
        Icon(
            painter = painterResource(iconRes),
            contentDescription = contentDescription,
            tint = if (enabled) MaterialTheme.colorScheme.onBackground else MaterialTheme.colorScheme.onSurface.copy(alpha = 0.38f),
        )
    }
}

@Composable
fun SkinCollapseTriangle(expanded: Boolean, modifier: Modifier = Modifier) {
    Text(
        text = if (expanded) "▾" else "▸",
        style = MaterialTheme.typography.titleMedium,
        color = MaterialTheme.colorScheme.onSurfaceVariant,
        modifier = modifier,
    )
}

@Composable
fun SkinBadge(text: String, modifier: Modifier = Modifier) {
    val skin = LocalAppSkin.current
    val shape = when (skin) {
        AppSkin.EDITORIAL -> RoundedCornerShape(2.dp)
        else -> RoundedCornerShape(50)
    }
    val container = when (skin) {
        AppSkin.MINIMALIST -> MaterialTheme.colorScheme.surfaceContainerHigh
        AppSkin.AETHER -> MaterialTheme.colorScheme.tertiaryContainer
        AppSkin.SOLSTICE -> MaterialTheme.colorScheme.secondaryContainer
        else -> MaterialTheme.colorScheme.primaryContainer
    }
    val content = when (skin) {
        AppSkin.MINIMALIST -> MaterialTheme.colorScheme.onBackground
        AppSkin.AETHER -> MaterialTheme.colorScheme.onTertiaryContainer
        AppSkin.SOLSTICE -> MaterialTheme.colorScheme.onSecondaryContainer
        else -> MaterialTheme.colorScheme.onPrimaryContainer
    }
    Surface(
        modifier = modifier,
        shape = shape,
        color = container,
        contentColor = content,
    ) {
        Text(
            text = if (skin == AppSkin.EDITORIAL || skin == AppSkin.MINIMALIST) text.uppercase() else text,
            style = MaterialTheme.typography.labelSmall,
            fontWeight = FontWeight.Bold,
            modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp),
        )
    }
}
