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
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.paper.thaleia.R
import com.paper.thaleia.data.AppSkin
import com.paper.thaleia.ui.theme.LocalAppSkin
import com.paper.thaleia.ui.theme.LocalSkin

val LocalTopInsetConsumed = staticCompositionLocalOf { false }
val LocalBottomInsetConsumed = staticCompositionLocalOf { false }

@Composable
fun SkinPageScaffold(
    title: String,
    modifier: Modifier = Modifier,
    kicker: String? = null,
    subtitle: String? = null,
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
            verticalArrangement = Arrangement.spacedBy(4.dp),
        ) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                if (onBack != null) {
                    TextButton(onClick = onBack, contentPadding = PaddingValues(horizontal = 4.dp)) {
                        Text(stringResource(R.string.action_back), style = MaterialTheme.typography.labelLarge)
                    }
                }
                if (kicker != null) {
                    Text(
                        text = kicker,
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.tertiary,
                        modifier = Modifier.padding(start = 4.dp),
                    )
                }
                Spacer(Modifier.weight(1f))
                actions()
            }
            Text(
                text = title,
                style = MaterialTheme.typography.headlineLarge,
                color = MaterialTheme.colorScheme.onBackground,
                modifier = Modifier.semantics { heading() },
            )
            if (subtitle != null) {
                Text(
                    text = subtitle,
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
            HorizontalDivider(
                modifier = Modifier.padding(top = 8.dp),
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
                        TextButton(onClick = onBack, contentPadding = PaddingValues(horizontal = 4.dp)) {
                            Text(stringResource(R.string.action_back))
                        }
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
                    Text(
                        text = title,
                        style = MaterialTheme.typography.headlineMedium,
                        color = MaterialTheme.colorScheme.onBackground,
                        modifier = Modifier.semantics { heading() },
                    )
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
                .background(MaterialTheme.colorScheme.background.copy(alpha = 0.96f)),
        ) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .heightIn(min = 56.dp)
                    .padding(horizontal = 16.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                if (onBack != null) {
                    TextButton(onClick = onBack, contentPadding = PaddingValues(horizontal = 4.dp)) {
                        Text(stringResource(R.string.action_back), style = MaterialTheme.typography.labelLarge)
                    }
                }
                Column(modifier = Modifier.weight(1f)) {
                    if (kicker != null) {
                        Text(
                            text = kicker.uppercase(),
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.tertiary,
                        )
                    }
                    Text(
                        text = title,
                        style = MaterialTheme.typography.titleLarge,
                        fontWeight = FontWeight.Bold,
                        modifier = Modifier.semantics { heading() },
                    )
                }
                actions()
            }
            if (subtitle != null) {
                Text(
                    text = subtitle,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.padding(start = 16.dp, end = 16.dp, bottom = 8.dp),
                )
            }
            HorizontalDivider(color = MaterialTheme.colorScheme.outline)
        }

        AppSkin.CONTEMPORARY -> Column(
            modifier = Modifier
                .fillMaxWidth()
                .then(insetModifier)
                .padding(start = 16.dp, end = 16.dp, top = 8.dp),
        ) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .border(2.dp, MaterialTheme.colorScheme.onBackground)
                    .background(MaterialTheme.colorScheme.primaryContainer),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                if (onBack != null) {
                    TextButton(onClick = onBack, contentPadding = PaddingValues(horizontal = 10.dp)) {
                        Text(
                            stringResource(R.string.action_back),
                            style = MaterialTheme.typography.labelLarge,
                            fontWeight = FontWeight.Black,
                        )
                    }
                }
                Column(
                    modifier = Modifier
                        .weight(1f)
                        .padding(horizontal = 8.dp, vertical = 10.dp),
                ) {
                    if (kicker != null) {
                        Text(
                            text = kicker.uppercase(),
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onPrimaryContainer,
                        )
                    }
                    Text(
                        text = title,
                        style = MaterialTheme.typography.headlineSmall,
                        fontWeight = FontWeight.Black,
                        color = MaterialTheme.colorScheme.onPrimaryContainer,
                        maxLines = 2,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.semantics { heading() },
                    )
                }
                Row(
                    modifier = Modifier
                        .background(MaterialTheme.colorScheme.tertiary)
                        .padding(horizontal = 2.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    actions()
                }
            }
            if (subtitle != null) {
                Text(
                    text = subtitle,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.padding(top = 8.dp, bottom = 4.dp),
                )
            } else {
                Spacer(Modifier.height(8.dp))
            }
        }
    }
}

@Composable
fun skinCardShape(skin: AppSkin, cornerRadius: Dp): Shape = when (skin) {
    AppSkin.EDITORIAL -> RoundedCornerShape(3.dp)
    AppSkin.BOTANICAL -> RoundedCornerShape(cornerRadius.coerceAtLeast(22.dp))
    AppSkin.MINIMALIST -> RoundedCornerShape(0.dp)
    AppSkin.CONTEMPORARY -> RoundedCornerShape(topStart = 0.dp, topEnd = 22.dp, bottomEnd = 0.dp, bottomStart = 22.dp)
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
        AppSkin.CONTEMPORARY -> MaterialTheme.colorScheme.surface
    }
    val padding = contentPadding ?: when (skin) {
        AppSkin.EDITORIAL -> PaddingValues(horizontal = 20.dp, vertical = 18.dp)
        AppSkin.BOTANICAL -> PaddingValues(20.dp)
        AppSkin.MINIMALIST -> PaddingValues(14.dp)
        AppSkin.CONTEMPORARY -> PaddingValues(horizontal = 16.dp, vertical = 14.dp)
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
        AppSkin.MINIMALIST -> base.border(
            BorderStroke(1.dp, borderColor ?: MaterialTheme.colorScheme.outline),
            shape,
        )
        AppSkin.CONTEMPORARY -> base.border(
            BorderStroke(2.dp, borderColor ?: MaterialTheme.colorScheme.onBackground),
            shape,
        )
    }
    Column(
        modifier = framed.padding(padding),
        verticalArrangement = Arrangement.spacedBy(if (skin == AppSkin.MINIMALIST) 6.dp else 10.dp),
        content = content,
    )
}

@Composable
fun SkinSectionTitle(
    title: String,
    modifier: Modifier = Modifier,
    trailing: (@Composable () -> Unit)? = null,
) {
    val skin = LocalAppSkin.current
    when (skin) {
        AppSkin.EDITORIAL -> Column(modifier.fillMaxWidth()) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Text(
                    text = title,
                    style = MaterialTheme.typography.titleLarge,
                    modifier = Modifier
                        .weight(1f)
                        .semantics { heading() },
                )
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
            Text(
                text = title,
                style = MaterialTheme.typography.titleLarge,
                modifier = Modifier
                    .weight(1f)
                    .semantics { heading() },
            )
            trailing?.invoke()
        }

        AppSkin.MINIMALIST -> Row(
            modifier = modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Text(
                text = title.uppercase(),
                style = MaterialTheme.typography.labelLarge,
                fontWeight = FontWeight.Bold,
                letterSpacing = 1.sp,
                color = MaterialTheme.colorScheme.onBackground,
                modifier = Modifier
                    .weight(1f)
                    .semantics { heading() },
            )
            trailing?.invoke()
        }

        AppSkin.CONTEMPORARY -> Row(
            modifier = modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = title,
                    style = MaterialTheme.typography.titleLarge,
                    fontWeight = FontWeight.Black,
                    modifier = Modifier.semantics { heading() },
                )
                Box(
                    modifier = Modifier
                        .padding(top = 3.dp)
                        .width(48.dp)
                        .height(5.dp)
                        .background(MaterialTheme.colorScheme.primary),
                )
            }
            trailing?.invoke()
        }
    }
}

@Composable
fun SkinChip(
    label: String,
    selected: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    enabled: Boolean = true,
    leadingIcon: (@Composable () -> Unit)? = null,
) {
    val skin = LocalAppSkin.current
    val shape = when (skin) {
        AppSkin.EDITORIAL -> RoundedCornerShape(2.dp)
        AppSkin.BOTANICAL -> RoundedCornerShape(50)
        AppSkin.MINIMALIST -> RoundedCornerShape(0.dp)
        AppSkin.CONTEMPORARY -> RoundedCornerShape(0.dp)
    }
    val container = when {
        !enabled -> MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.5f)
        selected -> when (skin) {
            AppSkin.EDITORIAL -> MaterialTheme.colorScheme.primary
            AppSkin.BOTANICAL -> MaterialTheme.colorScheme.primary
            AppSkin.MINIMALIST -> MaterialTheme.colorScheme.primary
            AppSkin.CONTEMPORARY -> MaterialTheme.colorScheme.tertiary
        }
        else -> MaterialTheme.colorScheme.surface.copy(alpha = 0.75f)
    }
    val content = when {
        !enabled -> MaterialTheme.colorScheme.onSurface.copy(alpha = 0.38f)
        selected -> when (skin) {
            AppSkin.EDITORIAL -> MaterialTheme.colorScheme.onPrimary
            AppSkin.BOTANICAL -> MaterialTheme.colorScheme.onPrimary
            AppSkin.MINIMALIST -> MaterialTheme.colorScheme.onPrimary
            AppSkin.CONTEMPORARY -> MaterialTheme.colorScheme.onTertiary
        }
        else -> MaterialTheme.colorScheme.onSurface
    }
    val borderColor = when {
        !enabled -> MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.5f)
        selected -> container
        skin == AppSkin.CONTEMPORARY -> MaterialTheme.colorScheme.onBackground
        else -> MaterialTheme.colorScheme.outlineVariant
    }
    Row(
        modifier = modifier
            .defaultMinSize(minHeight = 48.dp)
            .clip(shape)
            .background(container)
            .border(if (skin == AppSkin.CONTEMPORARY) 2.dp else 1.dp, borderColor, shape)
            .clickable(enabled = enabled, role = Role.Button, onClick = onClick)
            .padding(horizontal = if (skin == AppSkin.MINIMALIST) 10.dp else 14.dp, vertical = 6.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(6.dp),
    ) {
        leadingIcon?.invoke()
        Text(
            text = label,
            style = when (skin) {
                AppSkin.MINIMALIST -> MaterialTheme.typography.labelMedium
                AppSkin.CONTEMPORARY -> MaterialTheme.typography.labelLarge
                else -> MaterialTheme.typography.bodyMedium
            },
            fontWeight = if (selected || skin == AppSkin.CONTEMPORARY) FontWeight.Bold else FontWeight.Normal,
            color = content,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
        )
    }
}

@Composable
fun SkinPrimaryButton(
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    enabled: Boolean = true,
    content: @Composable RowScope.() -> Unit,
) {
    val skin = LocalAppSkin.current
    val shape = when (skin) {
        AppSkin.EDITORIAL -> RoundedCornerShape(2.dp)
        AppSkin.BOTANICAL -> RoundedCornerShape(50)
        AppSkin.MINIMALIST -> RoundedCornerShape(0.dp)
        AppSkin.CONTEMPORARY -> RoundedCornerShape(topStart = 0.dp, topEnd = 16.dp, bottomEnd = 0.dp, bottomStart = 16.dp)
    }
    Button(
        onClick = onClick,
        enabled = enabled,
        modifier = modifier.heightIn(min = 52.dp),
        shape = shape,
        contentPadding = PaddingValues(horizontal = 20.dp, vertical = 12.dp),
        colors = ButtonDefaults.buttonColors(
            containerColor = if (skin == AppSkin.CONTEMPORARY) {
                MaterialTheme.colorScheme.primary
            } else {
                MaterialTheme.colorScheme.primary
            },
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
        AppSkin.BOTANICAL -> RoundedCornerShape(50)
        AppSkin.MINIMALIST -> RoundedCornerShape(0.dp)
        AppSkin.CONTEMPORARY -> RoundedCornerShape(topStart = 0.dp, topEnd = 16.dp, bottomEnd = 0.dp, bottomStart = 16.dp)
    }
    OutlinedButton(
        onClick = onClick,
        enabled = enabled,
        modifier = modifier.heightIn(min = 52.dp),
        shape = shape,
        border = BorderStroke(if (skin == AppSkin.CONTEMPORARY) 2.dp else 1.dp, MaterialTheme.colorScheme.outline),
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
fun SkinBadge(text: String, modifier: Modifier = Modifier) {
    val skin = LocalAppSkin.current
    val shape = when (skin) {
        AppSkin.BOTANICAL -> RoundedCornerShape(50)
        AppSkin.MINIMALIST -> RoundedCornerShape(0.dp)
        AppSkin.CONTEMPORARY -> RoundedCornerShape(0.dp)
        AppSkin.EDITORIAL -> RoundedCornerShape(2.dp)
    }
    Surface(
        modifier = modifier,
        shape = shape,
        color = if (skin == AppSkin.CONTEMPORARY) MaterialTheme.colorScheme.tertiary else MaterialTheme.colorScheme.primaryContainer,
        contentColor = if (skin == AppSkin.CONTEMPORARY) MaterialTheme.colorScheme.onTertiary else MaterialTheme.colorScheme.onPrimaryContainer,
        border = if (skin == AppSkin.MINIMALIST || skin == AppSkin.CONTEMPORARY) BorderStroke(1.dp, MaterialTheme.colorScheme.onBackground) else null,
    ) {
        Text(
            text = if (skin == AppSkin.MINIMALIST || skin == AppSkin.CONTEMPORARY) text.uppercase() else text,
            style = MaterialTheme.typography.labelSmall,
            fontWeight = FontWeight.Bold,
            modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp),
        )
    }
}
