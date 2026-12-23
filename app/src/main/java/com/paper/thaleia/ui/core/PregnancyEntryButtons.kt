package com.paper.thaleia.ui.core

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.defaultMinSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.paper.thaleia.R
import com.paper.thaleia.data.AppSkin
import com.paper.thaleia.ui.theme.LocalAppSkin
import com.paper.thaleia.ui.theme.LocalSkin

/** Labelled pill button for pregnancy mode, with the baby icon and visible text. */
@Composable
fun PregnancyPillButton(onClick: () -> Unit, modifier: Modifier = Modifier) {
    EntryPillButton(
        onClick = onClick,
        iconRes = R.drawable.ic_baby,
        label = stringResource(R.string.home_pregnancy_title),
        container = MaterialTheme.colorScheme.primaryContainer,
        content = MaterialTheme.colorScheme.onPrimaryContainer,
        modifier = modifier,
    )
}

/** Labelled pill button that opens the day-by-day journal. */
@Composable
fun JournalPillButton(onClick: () -> Unit, modifier: Modifier = Modifier) {
    EntryPillButton(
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
    modifier: Modifier = Modifier,
) {
    Row(
        modifier = modifier,
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(6.dp, Alignment.End),
    ) {
        JournalPillButton(onClick = onOpenJournal)
        PregnancyPillButton(onClick = onOpenPregnancy)
    }
}

@Composable
private fun EntryPillButton(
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
        modifier = modifier.defaultMinSize(minHeight = 44.dp),
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(5.dp),
        ) {
            Icon(
                painter = painterResource(iconRes),
                contentDescription = null,
                modifier = Modifier.size(18.dp),
            )
            Text(
                text = label,
                style = MaterialTheme.typography.labelLarge,
                fontWeight = FontWeight.SemiBold,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
        }
    }
}
