package com.paper.thaleia.ui.core

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.selection.selectableGroup
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.paper.thaleia.R
import com.paper.thaleia.data.AppSkin
import com.paper.thaleia.ui.theme.LocalDarkTheme
import com.paper.thaleia.ui.theme.LocalSkin

@Composable
private fun iconFor(destination: SkinDestination): Int {
    val icons = LocalSkin.current.icons
    return when (destination) {
        SkinDestination.HOME -> icons.today
        SkinDestination.CALENDAR -> icons.calendar
        SkinDestination.STATISTICS -> icons.graph
        SkinDestination.SETTINGS -> icons.settings
        SkinDestination.APPEARANCE -> icons.appearance
        SkinDestination.NOTIFICATIONS -> icons.notifications
        SkinDestination.HELP -> icons.help
        SkinDestination.CYCLE_PHASES -> icons.info
        SkinDestination.DAY_EDIT -> icons.add
    }
}

@Composable
fun SkinNavigationShell(
    skin: AppSkin,
    current: SkinDestination?,
    onNavigate: (SkinDestination) -> Unit,
    onQuickLog: () -> Unit,
    modifier: Modifier = Modifier,
    content: @Composable () -> Unit,
) {
    if (current == null || !current.isPrimary) {
        Box(modifier = modifier.fillMaxSize()) {
            SkinBackdrop()
            content()
        }
        return
    }
    when (skin) {
        AppSkin.EDITORIAL -> EditorialShell(current, onNavigate, modifier, content)
        AppSkin.BOTANICAL -> BotanicalShell(current, onNavigate, onQuickLog, modifier, content)
        AppSkin.MINIMALIST -> MinimalistShell(current, onNavigate, modifier, content)
        AppSkin.ROSEWATER -> RosewaterShell(current, onNavigate, modifier, content)
        AppSkin.AETHER -> AetherShell(current, onNavigate, modifier, content)
        AppSkin.SOLSTICE -> SolsticeShell(current, onNavigate, onQuickLog, modifier, content)
    }
}

@Composable
private fun EditorialShell(
    current: SkinDestination,
    onNavigate: (SkinDestination) -> Unit,
    modifier: Modifier,
    content: @Composable () -> Unit,
) {
    Scaffold(
        modifier = modifier.fillMaxSize(),
        containerColor = Color.Transparent,
        contentWindowInsets = WindowInsets(0, 0, 0, 0),
        bottomBar = {
            Surface(
                color = MaterialTheme.colorScheme.surface,
                contentColor = MaterialTheme.colorScheme.onSurface,
                shadowElevation = 0.dp,
            ) {
                Column(modifier = Modifier.navigationBarsPadding()) {
                    HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .selectableGroup()
                            .padding(horizontal = 8.dp),
                        horizontalArrangement = Arrangement.SpaceEvenly,
                    ) {
                        SkinDestinationMapper.primaryDestinations.forEachIndexed { index, destination ->
                            val selected = current == destination
                            Column(
                                modifier = Modifier
                                    .weight(1f)
                                    .heightIn(min = 72.dp)
                                    .selectable(
                                        selected = selected,
                                        onClick = { onNavigate(destination) },
                                        role = Role.Tab,
                                    )
                                    .padding(top = 10.dp, bottom = 8.dp),
                                horizontalAlignment = Alignment.CenterHorizontally,
                                verticalArrangement = Arrangement.spacedBy(2.dp),
                            ) {
                                Text(
                                    text = "0${index + 1}",
                                    style = MaterialTheme.typography.labelSmall.copy(
                                        fontSize = 9.sp,
                                        letterSpacing = 1.2.sp,
                                    ),
                                    color = if (selected) {
                                        MaterialTheme.colorScheme.primary
                                    } else {
                                        MaterialTheme.colorScheme.tertiary
                                    },
                                )
                                Text(
                                    text = stringResource(SkinDestinationMapper.labelRes(destination)),
                                    style = MaterialTheme.typography.titleSmall,
                                    fontWeight = if (selected) FontWeight.SemiBold else FontWeight.Normal,
                                    color = if (selected) {
                                        MaterialTheme.colorScheme.primary
                                    } else {
                                        MaterialTheme.colorScheme.onSurfaceVariant
                                    },
                                    maxLines = 1,
                                )
                                Box(
                                    modifier = Modifier
                                        .padding(top = 3.dp)
                                        .width(22.dp)
                                        .height(2.dp)
                                        .background(
                                            if (selected) MaterialTheme.colorScheme.primary else Color.Transparent,
                                        ),
                                )
                            }
                        }
                    }
                }
            }
        },
    ) { padding ->
        Box(
            modifier = Modifier
                .fillMaxSize()
                .padding(padding),
        ) {
            SkinBackdrop()
            CompositionLocalProvider(LocalBottomInsetConsumed provides true) {
                content()
            }
        }
    }
}

@Composable
private fun BotanicalShell(
    current: SkinDestination,
    onNavigate: (SkinDestination) -> Unit,
    onQuickLog: () -> Unit,
    modifier: Modifier,
    content: @Composable () -> Unit,
) {
    Scaffold(
        modifier = modifier.fillMaxSize(),
        containerColor = Color.Transparent,
        contentWindowInsets = WindowInsets(0, 0, 0, 0),
        bottomBar = {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .navigationBarsPadding()
                    .padding(start = 16.dp, end = 16.dp, top = 8.dp, bottom = 12.dp),
            ) {
                Surface(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(top = 14.dp),
                    shape = RoundedCornerShape(36.dp),
                    color = MaterialTheme.colorScheme.surface.copy(alpha = 0.96f),
                    shadowElevation = 6.dp,
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.7f)),
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(64.dp)
                            .selectableGroup(),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        val items = SkinDestinationMapper.primaryDestinations
                        items.take(2).forEach { destination ->
                            BotanicalNavItem(destination, current, onNavigate, Modifier.weight(1f))
                        }
                        Box(
                            modifier = Modifier.width(64.dp),
                            contentAlignment = Alignment.Center,
                        ) {
                            Box(
                                modifier = Modifier
                                    .size(56.dp)
                                    .clip(CircleShape)
                                    .background(MaterialTheme.colorScheme.primary)
                                    .clickable(role = Role.Button, onClick = onQuickLog),
                                contentAlignment = Alignment.Center,
                            ) {
                                Icon(
                                    painter = painterResource(LocalSkin.current.icons.add),
                                    contentDescription = stringResource(R.string.home_log_period),
                                    tint = MaterialTheme.colorScheme.onPrimary,
                                    modifier = Modifier.size(26.dp),
                                )
                            }
                        }
                        items.drop(2).forEach { destination ->
                            BotanicalNavItem(destination, current, onNavigate, Modifier.weight(1f))
                        }
                    }
                }
            }
        },
    ) { padding ->
        Box(
            modifier = Modifier
                .fillMaxSize()
                .padding(padding),
        ) {
            SkinBackdrop()
            CompositionLocalProvider(LocalBottomInsetConsumed provides true) {
                content()
            }
        }
    }
}

@Composable
private fun BotanicalNavItem(
    destination: SkinDestination,
    current: SkinDestination,
    onNavigate: (SkinDestination) -> Unit,
    modifier: Modifier = Modifier,
) {
    val selected = current == destination
    Column(
        modifier = modifier
            .fillMaxHeight()
            .selectable(
                selected = selected,
                onClick = { onNavigate(destination) },
                role = Role.Tab,
            )
            .padding(horizontal = 4.dp, vertical = 8.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center,
    ) {
        Icon(
            painter = painterResource(iconFor(destination)),
            contentDescription = null,
            tint = if (selected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant,
            modifier = Modifier.size(22.dp),
        )
        Spacer(Modifier.height(2.dp))
        Text(
            text = stringResource(SkinDestinationMapper.labelRes(destination)),
            style = MaterialTheme.typography.labelSmall.copy(fontSize = 10.sp, lineHeight = 12.sp),
            color = if (selected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant,
            maxLines = 1,
            textAlign = TextAlign.Center,
        )
        if (selected) {
            Box(
                modifier = Modifier
                    .padding(top = 3.dp)
                    .width(4.dp)
                    .height(4.dp)
                    .clip(CircleShape)
                    .background(MaterialTheme.colorScheme.secondary),
            )
        }
    }
}

@Composable
private fun MinimalistShell(
    current: SkinDestination,
    onNavigate: (SkinDestination) -> Unit,
    modifier: Modifier,
    content: @Composable () -> Unit,
) {
    Column(modifier = modifier.fillMaxSize()) {
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .statusBarsPadding()
                .padding(horizontal = 16.dp, vertical = 8.dp),
        ) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(52.dp)
                    .clip(RoundedCornerShape(26.dp))
                    .background(MaterialTheme.colorScheme.surfaceContainerLow)
                    .padding(4.dp)
                    .selectableGroup(),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                SkinDestinationMapper.primaryDestinations.forEach { destination ->
                    val selected = current == destination
                    Box(
                        modifier = Modifier
                            .weight(1f)
                            .height(44.dp)
                            .clip(RoundedCornerShape(22.dp))
                            .background(
                                if (selected) MaterialTheme.colorScheme.surface else Color.Transparent,
                            )
                            .selectable(
                                selected = selected,
                                onClick = { onNavigate(destination) },
                                role = Role.Tab,
                            )
                            .padding(horizontal = 4.dp),
                        contentAlignment = Alignment.Center,
                    ) {
                        Text(
                            text = stringResource(SkinDestinationMapper.labelRes(destination)),
                            style = MaterialTheme.typography.labelMedium,
                            fontWeight = if (selected) FontWeight.SemiBold else FontWeight.Normal,
                            color = if (selected) {
                                MaterialTheme.colorScheme.onBackground
                            } else {
                                MaterialTheme.colorScheme.onSurfaceVariant
                            },
                            maxLines = 1,
                            overflow = androidx.compose.ui.text.style.TextOverflow.Ellipsis,
                        )
                    }
                }
            }
        }
        Box(modifier = Modifier.weight(1f)) {
            SkinBackdrop()
            CompositionLocalProvider(LocalTopInsetConsumed provides true) {
                content()
            }
        }
    }
}

@Composable
private fun RosewaterShell(
    current: SkinDestination,
    onNavigate: (SkinDestination) -> Unit,
    modifier: Modifier,
    content: @Composable () -> Unit,
) {
    Scaffold(
        modifier = modifier.fillMaxSize(),
        containerColor = Color.Transparent,
        contentWindowInsets = WindowInsets(0, 0, 0, 0),
        bottomBar = {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .navigationBarsPadding()
                    .padding(start = 20.dp, end = 20.dp, top = 6.dp, bottom = 12.dp),
            ) {
                Surface(
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(34.dp),
                    color = MaterialTheme.colorScheme.surface.copy(alpha = 0.97f),
                    shadowElevation = 10.dp,
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.primaryContainer),
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(68.dp)
                            .selectableGroup(),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        SkinDestinationMapper.primaryDestinations.forEach { destination ->
                            val selected = current == destination
                            Column(
                                modifier = Modifier
                                    .weight(1f)
                                    .fillMaxHeight()
                                    .selectable(
                                        selected = selected,
                                        onClick = { onNavigate(destination) },
                                        role = Role.Tab,
                                    )
                                    .padding(vertical = 8.dp),
                                horizontalAlignment = Alignment.CenterHorizontally,
                                verticalArrangement = Arrangement.Center,
                            ) {
                                Box(
                                    modifier = Modifier
                                        .width(52.dp)
                                        .height(30.dp)
                                        .clip(RoundedCornerShape(50))
                                        .background(
                                            if (selected) {
                                                MaterialTheme.colorScheme.primaryContainer
                                            } else {
                                                Color.Transparent
                                            },
                                        ),
                                    contentAlignment = Alignment.Center,
                                ) {
                                    Icon(
                                        painter = painterResource(iconFor(destination)),
                                        contentDescription = null,
                                        tint = if (selected) {
                                            MaterialTheme.colorScheme.primary
                                        } else {
                                            MaterialTheme.colorScheme.onSurfaceVariant
                                        },
                                        modifier = Modifier.size(22.dp),
                                    )
                                }
                                Spacer(Modifier.height(2.dp))
                                Text(
                                    text = stringResource(SkinDestinationMapper.labelRes(destination)),
                                    style = MaterialTheme.typography.labelSmall.copy(fontSize = 10.sp, lineHeight = 12.sp),
                                    fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium,
                                    color = if (selected) {
                                        MaterialTheme.colorScheme.primary
                                    } else {
                                        MaterialTheme.colorScheme.onSurfaceVariant
                                    },
                                    maxLines = 1,
                                )
                            }
                        }
                    }
                }
            }
        },
    ) { padding ->
        Box(
            modifier = Modifier
                .fillMaxSize()
                .padding(padding),
        ) {
            SkinBackdrop()
            CompositionLocalProvider(LocalBottomInsetConsumed provides true) {
                content()
            }
        }
    }
}

@Composable
private fun AetherShell(
    current: SkinDestination,
    onNavigate: (SkinDestination) -> Unit,
    modifier: Modifier,
    content: @Composable () -> Unit,
) {
    val dark = LocalDarkTheme.current
    val art = LocalSkin.current.art
    val heroColors = if (dark) art.darkHero else art.lightHero
    Scaffold(
        modifier = modifier.fillMaxSize(),
        containerColor = Color.Transparent,
        contentWindowInsets = WindowInsets(0, 0, 0, 0),
        bottomBar = {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .navigationBarsPadding()
                    .padding(start = 24.dp, end = 24.dp, top = 6.dp, bottom = 14.dp),
            ) {
                Surface(
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(28.dp),
                    color = MaterialTheme.colorScheme.surface.copy(alpha = 0.82f),
                    shadowElevation = 3.dp,
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.7f)),
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(64.dp)
                            .padding(6.dp)
                            .selectableGroup(),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        SkinDestinationMapper.primaryDestinations.forEach { destination ->
                            val selected = current == destination
                            val shape = RoundedCornerShape(22.dp)
                            Row(
                                modifier = Modifier
                                    .weight(1f)
                                    .fillMaxHeight()
                                    .clip(shape)
                                    .then(
                                        if (selected) {
                                            Modifier.background(Brush.horizontalGradient(heroColors), shape)
                                        } else {
                                            Modifier
                                        },
                                    )
                                    .selectable(
                                        selected = selected,
                                        onClick = { onNavigate(destination) },
                                        role = Role.Tab,
                                    )
                                    .padding(horizontal = 4.dp),
                                horizontalArrangement = Arrangement.Center,
                                verticalAlignment = Alignment.CenterVertically,
                            ) {
                                Icon(
                                    painter = painterResource(iconFor(destination)),
                                    contentDescription = null,
                                    tint = if (selected) {
                                        MaterialTheme.colorScheme.onBackground
                                    } else {
                                        MaterialTheme.colorScheme.onSurfaceVariant
                                    },
                                    modifier = Modifier.size(18.dp),
                                )
                                Spacer(Modifier.width(4.dp))
                                Text(
                                    text = stringResource(SkinDestinationMapper.labelRes(destination)),
                                    style = MaterialTheme.typography.labelSmall.copy(
                                        fontSize = 10.sp,
                                        lineHeight = 12.sp,
                                        letterSpacing = 0.5.sp,
                                    ),
                                    fontWeight = if (selected) FontWeight.SemiBold else FontWeight.Normal,
                                    color = if (selected) {
                                        MaterialTheme.colorScheme.onBackground
                                    } else {
                                        MaterialTheme.colorScheme.onSurfaceVariant
                                    },
                                    maxLines = 1,
                                    overflow = androidx.compose.ui.text.style.TextOverflow.Ellipsis,
                                )
                            }
                        }
                    }
                }
            }
        },
    ) { padding ->
        Box(
            modifier = Modifier
                .fillMaxSize()
                .padding(padding),
        ) {
            SkinBackdrop()
            CompositionLocalProvider(LocalBottomInsetConsumed provides true) {
                content()
            }
        }
    }
}

@Composable
private fun SolsticeShell(
    current: SkinDestination,
    onNavigate: (SkinDestination) -> Unit,
    onQuickLog: () -> Unit,
    modifier: Modifier,
    content: @Composable () -> Unit,
) {
    val dark = LocalDarkTheme.current
    val art = LocalSkin.current.art
    val heroColors = if (dark) art.darkHero else art.lightHero
    val fabTint = if (dark) MaterialTheme.colorScheme.onBackground else MaterialTheme.colorScheme.onPrimary
    Scaffold(
        modifier = modifier.fillMaxSize(),
        containerColor = Color.Transparent,
        contentWindowInsets = WindowInsets(0, 0, 0, 0),
        bottomBar = {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .navigationBarsPadding(),
            ) {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(end = 22.dp, bottom = 6.dp),
                    contentAlignment = Alignment.CenterEnd,
                ) {
                    Box(
                        modifier = Modifier
                            .size(58.dp)
                            .clip(CircleShape)
                            .background(Brush.linearGradient(heroColors))
                            .clickable(role = Role.Button, onClick = onQuickLog),
                        contentAlignment = Alignment.Center,
                    ) {
                        Icon(
                            painter = painterResource(LocalSkin.current.icons.add),
                            contentDescription = stringResource(R.string.home_log_period),
                            tint = fabTint,
                            modifier = Modifier.size(26.dp),
                        )
                    }
                }
                Surface(
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(topStart = 30.dp, topEnd = 30.dp),
                    color = MaterialTheme.colorScheme.surface,
                    shadowElevation = 8.dp,
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(70.dp)
                            .selectableGroup(),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        SkinDestinationMapper.primaryDestinations.forEach { destination ->
                            val selected = current == destination
                            Column(
                                modifier = Modifier
                                    .weight(1f)
                                    .fillMaxHeight()
                                    .selectable(
                                        selected = selected,
                                        onClick = { onNavigate(destination) },
                                        role = Role.Tab,
                                    )
                                    .padding(vertical = 8.dp),
                                horizontalAlignment = Alignment.CenterHorizontally,
                                verticalArrangement = Arrangement.Center,
                            ) {
                                Box(
                                    modifier = Modifier
                                        .size(40.dp)
                                        .clip(CircleShape)
                                        .then(
                                            if (selected) {
                                                Modifier.background(Brush.linearGradient(heroColors), CircleShape)
                                            } else {
                                                Modifier
                                            },
                                        ),
                                    contentAlignment = Alignment.Center,
                                ) {
                                    Icon(
                                        painter = painterResource(iconFor(destination)),
                                        contentDescription = null,
                                        tint = if (selected) fabTint else MaterialTheme.colorScheme.onSurfaceVariant,
                                        modifier = Modifier.size(22.dp),
                                    )
                                }
                                Spacer(Modifier.height(2.dp))
                                Text(
                                    text = stringResource(SkinDestinationMapper.labelRes(destination)),
                                    style = MaterialTheme.typography.labelSmall.copy(fontSize = 10.sp, lineHeight = 12.sp),
                                    fontWeight = if (selected) FontWeight.SemiBold else FontWeight.Normal,
                                    color = if (selected) {
                                        MaterialTheme.colorScheme.primary
                                    } else {
                                        MaterialTheme.colorScheme.onSurfaceVariant
                                    },
                                    maxLines = 1,
                                )
                            }
                        }
                    }
                }
            }
        },
    ) { padding ->
        Box(
            modifier = Modifier
                .fillMaxSize()
                .padding(padding),
        ) {
            SkinBackdrop()
            CompositionLocalProvider(LocalBottomInsetConsumed provides true) {
                content()
            }
        }
    }
}
