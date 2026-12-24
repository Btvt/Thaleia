package com.paper.thaleia.ui.core

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import com.paper.thaleia.R
import com.paper.thaleia.data.AppSkin
import com.paper.thaleia.ui.theme.LocalAppSkin
import com.paper.thaleia.ui.theme.LocalSkin

/** Icon-only button for pregnancy mode, with a pregnant woman icon. */
@Composable
fun PregnancyPillButton(onClick: () -> Unit, modifier: Modifier = Modifier) {
    EntryIconButton(
        onClick = onClick,
        iconRes = R.drawable.ic_pregnant_woman,
        label = stringResource(R.string.home_pregnancy_title),
        container = MaterialTheme.colorScheme.primaryContainer,
        content = MaterialTheme.colorScheme.onPrimaryContainer,
        modifier = modifier,
    )
}

/** Icon-only button that opens the Baby page. */
@Composable
fun BabyPillButton(onClick: () -> Unit, modifier: Modifier = Modifier) {
    EntryIconButton(
        onClick = onClick,
        iconRes = R.drawable.ic_baby,
        label = stringResource(R.string.baby_title),
        container = MaterialTheme.colorScheme.tertiaryContainer,
        content = MaterialTheme.colorScheme.onTertiaryContainer,
        modifier = modifier,
    )
}

/** Icon-only button that opens the day-by-day journal. */
@Composable
fun JournalPillButton(onClick: () -> Unit, modifier: Modifier = Modifier) {
    EntryIconButton(
        onClick = onClick,
        iconRes = LocalSkin.current.icons.note,
        label = stringResource(R.string.journal_title),
        container = MaterialTheme.colorScheme.secondaryContainer,
        content = MaterialTheme.colorScheme.onSecondaryContainer,
        modifier = modifier,
    )
}

@Composable
fun PregnancyHomeActions(
    onOpenPregnancy: () -> Unit,
    onOpenJournal: () -> Unit,
    onOpenBaby: () -> Unit = {},
    modifier: Modifier = Modifier,
) {
    Row(
        modifier = modifier,
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(6.dp, Alignment.End),
    ) {
        JournalPillButton(onClick = onOpenJournal)
        BabyPillButton(onClick = onOpenBaby)
        PregnancyPillButton(onClick = onOpenPregnancy)
    }
}

@Composable
private fun EntryIconButton(
    onClick: () -> Unit,
    iconRes: Int,
    label: String,
    container: androidx.compose.ui.graphics.Color,
    content: androidx.compose.ui.graphics.Color,
    modifier: Modifier = Modifier,
) {
    val shape = if (LocalAppSkin.current == AppSkin.EDITORIAL) {
        RoundedCornerShape(2.dp)
    } else {
        RoundedCornerShape(50)
    }
    Surface(
        onClick = onClick,
        shape = shape,
        color = container,
        contentColor = content,
        border = BorderStroke(1.dp, content.copy(alpha = 0.25f)),
        modifier = modifier.size(44.dp),
    ) {
        Box(contentAlignment = Alignment.Center) {
            Icon(
                painter = painterResource(iconRes),
                contentDescription = label,
                modifier = Modifier.size(20.dp),
            )
        }
    }
}
