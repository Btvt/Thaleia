package com.paper.thaleia.ui.core

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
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
import com.paper.thaleia.ui.theme.LocalSkin
import com.paper.thaleia.ui.theme.ThaleiaSkin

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
        AppSkin.CONTEMPORARY -> ContemporaryShell(current, onNavigate, onQuickLog, modifier, content)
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
                shadowElevation = 4.dp,
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .navigationBarsPadding()
                        .selectableGroup(),
                    horizontalArrangement = Arrangement.SpaceEvenly,
                ) {
                    SkinDestinationMapper.primaryDestinations.forEach { destination ->
                        val selected = current == destination
                        Column(
                            modifier = Modifier
                                .weight(1f)
                                .heightIn(min = 64.dp)
                                .selectable(
                                    selected = selected,
                                    onClick = { onNavigate(destination) },
                                    role = Role.Tab,
                                )
                                .padding(top = 10.dp, bottom = 8.dp),
                            horizontalAlignment = Alignment.CenterHorizontally,
                            verticalArrangement = Arrangement.spacedBy(4.dp),
                        ) {
                            Box(
                                modifier = Modifier
                                    .width(26.dp)
                                    .height(2.dp)
                                    .background(
                                        if (selected) MaterialTheme.colorScheme.primary else Color.Transparent,
                                    ),
                            )
                            Icon(
                                painter = painterResource(iconFor(destination)),
                                contentDescription = null,
                                tint = if (selected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant,
                                modifier = Modifier.size(22.dp),
                            )
                            Text(
                                text = stringResource(SkinDestinationMapper.labelRes(destination)),
                                style = MaterialTheme.typography.labelSmall,
                                color = if (selected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant,
                                maxLines = 1,
                            )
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
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .statusBarsPadding()
                .background(MaterialTheme.colorScheme.background.copy(alpha = 0.97f))
                .border(1.dp, MaterialTheme.colorScheme.outline)
                .heightIn(min = 48.dp)
                .selectableGroup(),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            SkinDestinationMapper.primaryDestinations.forEach { destination ->
                val selected = current == destination
                Box(
                    modifier = Modifier
                        .weight(1f)
                        .heightIn(min = 48.dp)
                        .background(
                            if (selected) MaterialTheme.colorScheme.primary else Color.Transparent,
                        )
                        .selectable(
                            selected = selected,
                            onClick = { onNavigate(destination) },
                            role = Role.Tab,
                        )
                        .padding(horizontal = 4.dp, vertical = 8.dp),
                    contentAlignment = Alignment.Center,
                ) {
                    Text(
                        text = stringResource(SkinDestinationMapper.labelRes(destination)).uppercase(),
                        style = MaterialTheme.typography.labelSmall,
                        fontWeight = FontWeight.Bold,
                        letterSpacing = 0.8.sp,
                        color = if (selected) {
                            MaterialTheme.colorScheme.onPrimary
                        } else {
                            MaterialTheme.colorScheme.onBackground
                        },
                        maxLines = 1,
                        overflow = androidx.compose.ui.text.style.TextOverflow.Ellipsis,
                    )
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
private fun ContemporaryShell(
    current: SkinDestination,
    onNavigate: (SkinDestination) -> Unit,
    onQuickLog: () -> Unit,
    modifier: Modifier,
    content: @Composable () -> Unit,
) {
    Row(modifier = modifier.fillMaxSize()) {
        Column(
            modifier = Modifier
                .width(78.dp)
                .fillMaxHeight()
                .background(MaterialTheme.colorScheme.onBackground)
                .statusBarsPadding()
                .navigationBarsPadding()
                .padding(vertical = 10.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            Box(
                modifier = Modifier
                    .size(44.dp)
                    .background(MaterialTheme.colorScheme.tertiary),
                contentAlignment = Alignment.Center,
            ) {
                Text(
                    text = "T",
                    style = MaterialTheme.typography.headlineSmall,
                    fontWeight = FontWeight.Black,
                    color = MaterialTheme.colorScheme.onTertiary,
                )
            }
            Spacer(Modifier.height(4.dp))
            Column(
                modifier = Modifier
                    .weight(1f)
                    .selectableGroup(),
                verticalArrangement = Arrangement.spacedBy(8.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
            ) {
                SkinDestinationMapper.primaryDestinations.forEach { destination ->
                    val selected = current == destination
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 8.dp)
                            .selectable(
                                selected = selected,
                                onClick = { onNavigate(destination) },
                                role = Role.Tab,
                            )
                            .background(
                                color = if (selected) MaterialTheme.colorScheme.tertiary else Color.Transparent,
                                shape = RoundedCornerShape(topStart = 0.dp, topEnd = 18.dp, bottomEnd = 0.dp, bottomStart = 18.dp),
                            )
                            .padding(vertical = 8.dp, horizontal = 4.dp),
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.spacedBy(3.dp),
                    ) {
                        Icon(
                            painter = painterResource(iconFor(destination)),
                            contentDescription = null,
                            tint = if (selected) MaterialTheme.colorScheme.onTertiary else MaterialTheme.colorScheme.background,
                            modifier = Modifier.size(22.dp),
                        )
                        Text(
                            text = stringResource(SkinDestinationMapper.labelRes(destination)).uppercase(),
                            style = MaterialTheme.typography.labelSmall.copy(fontSize = 8.sp, lineHeight = 10.sp),
                            fontWeight = FontWeight.Bold,
                            color = if (selected) MaterialTheme.colorScheme.onTertiary else MaterialTheme.colorScheme.background,
                            maxLines = 1,
                            textAlign = TextAlign.Center,
                        )
                    }
                }
            }
            Box(
                modifier = Modifier
                    .size(52.dp)
                    .clip(RoundedCornerShape(topStart = 0.dp, topEnd = 18.dp, bottomEnd = 0.dp, bottomStart = 18.dp))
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
        Box(modifier = Modifier.weight(1f)) {
            SkinBackdrop()
            content()
        }
    }
}
