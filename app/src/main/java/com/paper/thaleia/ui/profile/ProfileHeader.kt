package com.paper.thaleia.ui.profile

import androidx.compose.foundation.gestures.detectVerticalDragGestures
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.paper.thaleia.R
import com.paper.thaleia.domain.Profile

/** Actions available from the profile chip shown in every page header. */
data class ProfileHeaderState(
    val profile: Profile,
    val profileCount: Int,
    val onOpen: () -> Unit,
    val onNext: () -> Unit,
    val onPrevious: () -> Unit,
)

val LocalProfileHeader = staticCompositionLocalOf<ProfileHeaderState?> { null }

@Composable
fun ProfileChip(
    header: ProfileHeaderState,
    modifier: Modifier = Modifier,
    nameStyle: TextStyle = MaterialTheme.typography.labelLarge,
    nameColor: Color = MaterialTheme.colorScheme.onBackground,
    uppercaseName: Boolean = false,
    showName: Boolean = true,
    avatarSize: androidx.compose.ui.unit.Dp = 30.dp,
) {
    var dragTotal = 0f
    val description = stringResource(R.string.profile_open_description, header.profile.name)
    Row(
        modifier = modifier
            .clip(CircleShape)
            .clickable(onClick = header.onOpen)
            .pointerInput(header.profileCount) {
                detectVerticalDragGestures(
                    onDragStart = { dragTotal = 0f },
                    onDragEnd = {
                        if (dragTotal < -SWIPE_THRESHOLD && header.profileCount > 1) {
                            header.onNext()
                        } else if (dragTotal > SWIPE_THRESHOLD && header.profileCount > 1) {
                            header.onPrevious()
                        }
                        dragTotal = 0f
                    },
                    onDragCancel = { dragTotal = 0f },
                ) { _, dragAmount ->
                    dragTotal += dragAmount
                }
            },
        verticalAlignment = Alignment.CenterVertically,
    ) {
        ProfileAvatar(
            profile = header.profile,
            size = avatarSize,
            modifier = Modifier.clip(CircleShape),
        )
        if (showName) {
            Spacer(Modifier.width(8.dp))
            Text(
                text = if (uppercaseName) header.profile.name.uppercase() else header.profile.name,
                style = nameStyle,
                color = nameColor,
                fontWeight = FontWeight.SemiBold,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
        }
    }
}

/**
 * Replaces the small kicker line in page headers with the active profile name and picture.
 * Falls back to [fallback] when no profile header is provided (for example previews).
 */
@Composable
fun ProfileOrKickerText(
    fallback: String?,
    textStyle: TextStyle,
    color: Color,
    uppercase: Boolean = false,
    modifier: Modifier = Modifier,
) {
    val header = LocalProfileHeader.current
    if (header != null) {
        ProfileChip(
            header = header,
            modifier = modifier,
            nameStyle = textStyle,
            nameColor = color,
            uppercaseName = uppercase,
        )
    } else if (fallback != null) {
        Text(
            text = if (uppercase) fallback.uppercase() else fallback,
            style = textStyle,
            color = color,
            modifier = modifier,
        )
    }
}

private const val SWIPE_THRESHOLD = 48f
