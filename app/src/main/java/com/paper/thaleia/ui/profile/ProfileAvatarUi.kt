package com.paper.thaleia.ui.profile

import android.content.Context
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.graphics.Matrix
import android.net.Uri
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
import androidx.compose.foundation.gestures.detectTransformGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.graphics.drawscope.clipRect
import androidx.compose.ui.graphics.drawscope.scale
import androidx.compose.ui.graphics.drawscope.translate
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import com.paper.thaleia.R
import com.paper.thaleia.data.ProfileAvatarStore
import com.paper.thaleia.domain.MAX_PROFILE_NAME_LENGTH
import com.paper.thaleia.domain.Profile
import com.paper.thaleia.domain.randomAvatarSeed
import kotlin.math.abs
import kotlin.math.max

private val identiconPalettes = listOf(
    Color(0xFFFDE7EF) to Color(0xFFD65A85),
    Color(0xFFE3F2FD) to Color(0xFF3778B5),
    Color(0xFFE8F5E9) to Color(0xFF3E8E5A),
    Color(0xFFFFF3E0) to Color(0xFFC97A2B),
    Color(0xFFF3E5F5) to Color(0xFF8A55A8),
    Color(0xFFE0F7FA) to Color(0xFF2C8C99),
    Color(0xFFFFEBEE) to Color(0xFFC24C55),
    Color(0xFFEDE7F6) to Color(0xFF6250A8),
)

/** GitHub-style symmetric pixel avatar, generated from a seed. */
@Composable
fun PixelIdenticon(seed: Int, modifier: Modifier = Modifier) {
    val palette = identiconPalettes[abs(seed) % identiconPalettes.size]
    val pattern = remember(seed) {
        val random = kotlin.random.Random(seed)
        val cells = Array(5) { BooleanArray(3) { random.nextBoolean() } }
        if (cells.all { row -> row.none { it } }) cells[0][0] = true
        cells
    }
    Canvas(modifier = modifier) {
        drawRect(palette.first)
        val cell = size.minDimension / 5f
        val offsetX = (size.width - size.minDimension) / 2f
        val offsetY = (size.height - size.minDimension) / 2f
        for (row in 0 until 5) {
            for (col in 0 until 5) {
                val sourceCol = if (col < 3) col else 4 - col
                if (pattern[row][sourceCol]) {
                    drawRect(
                        color = palette.second,
                        topLeft = Offset(offsetX + col * cell, offsetY + row * cell),
                        size = Size(cell, cell),
                    )
                }
            }
        }
    }
}

@Composable
fun ProfileAvatar(
    profile: Profile?,
    size: Dp,
    modifier: Modifier = Modifier,
    seedOverride: Int? = null,
    photoOverride: Bitmap? = null,
) {
    val context = LocalContext.current
    val store = remember(context) { ProfileAvatarStore(context) }
    val photo = remember(profile?.photoFileName, profile?.id, photoOverride) {
        photoOverride ?: store.load(profile?.photoFileName)
    }
    Box(
        modifier = modifier
            .size(size)
            .clip(CircleShape),
        contentAlignment = Alignment.Center,
    ) {
        if (photo != null) {
            Image(
                bitmap = photo.asImageBitmap(),
                contentDescription = null,
                contentScale = ContentScale.Crop,
                modifier = Modifier.fillMaxSize(),
            )
        } else {
            PixelIdenticon(
                seed = seedOverride ?: profile?.avatarSeed ?: 0,
                modifier = Modifier.fillMaxSize(),
            )
        }
    }
}

/** Result of the profile setup dialog. [photo] is a newly cropped image, if any. */
data class ProfileDraft(
    val name: String,
    val avatarSeed: Int,
    val photo: Bitmap?,
    val removePhoto: Boolean,
)

/** Asks for the profile name and picture. Defaults to a random pixel avatar. */
@Composable
fun ProfileSetupDialog(
    title: String,
    confirmLabel: String,
    initialName: String,
    initialSeed: Int,
    initialPhoto: Bitmap?,
    onDismiss: () -> Unit,
    onConfirm: (ProfileDraft) -> Unit,
    dismissible: Boolean = true,
) {
    val context = LocalContext.current
    var name by remember { mutableStateOf(initialName) }
    var seed by remember { mutableStateOf(initialSeed) }
    var photo by remember { mutableStateOf(initialPhoto) }
    var removePhoto by remember { mutableStateOf(false) }
    var pickedBitmap by remember { mutableStateOf<Bitmap?>(null) }

    val picker = rememberLauncherForActivityResult(ActivityResultContracts.GetContent()) { uri ->
        if (uri != null) {
            pickedBitmap = decodeProfileImage(context, uri)
        }
    }

    AlertDialog(
        onDismissRequest = { if (dismissible) onDismiss() },
        title = { Text(title) },
        text = {
            Column(
                verticalArrangement = Arrangement.spacedBy(12.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
            ) {
                ProfileAvatar(
                    profile = null,
                    size = 96.dp,
                    seedOverride = seed,
                    photoOverride = if (removePhoto) null else photo,
                )
                OutlinedTextField(
                    value = name,
                    onValueChange = { name = it.take(MAX_PROFILE_NAME_LENGTH) },
                    label = { Text(stringResource(R.string.profile_name_label)) },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth(),
                )
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    OutlinedButton(
                        onClick = {
                            seed = randomAvatarSeed()
                            photo = null
                            removePhoto = true
                        },
                        modifier = Modifier.weight(1f),
                    ) {
                        Text(stringResource(R.string.profile_avatar_random))
                    }
                    OutlinedButton(
                        onClick = { picker.launch("image/*") },
                        modifier = Modifier.weight(1f),
                    ) {
                        Text(stringResource(R.string.profile_avatar_import))
                    }
                }
                if (photo != null && !removePhoto) {
                    TextButton(onClick = {
                        photo = null
                        removePhoto = true
                    }) {
                        Text(stringResource(R.string.profile_avatar_use_pixel))
                    }
                }
            }
        },
        confirmButton = {
            TextButton(
                onClick = {
                    onConfirm(
                        ProfileDraft(
                            name = name.trim(),
                            avatarSeed = seed,
                            photo = if (removePhoto) null else photo,
                            removePhoto = removePhoto,
                        ),
                    )
                },
            ) {
                Text(confirmLabel)
            }
        },
        dismissButton = if (dismissible) {
            {
                TextButton(onClick = onDismiss) {
                    Text(stringResource(R.string.action_cancel))
                }
            }
        } else {
            null
        },
    )

    pickedBitmap?.let { bitmap ->
        ImageCropDialog(
            bitmap = bitmap,
            onDismiss = { pickedBitmap = null },
            onConfirm = { cropped ->
                photo = cropped
                removePhoto = false
                pickedBitmap = null
            },
        )
    }
}

private fun decodeProfileImage(context: Context, uri: Uri): Bitmap? = try {
    val resolver = context.contentResolver
    val bounds = BitmapFactory.Options().apply { inJustDecodeBounds = true }
    resolver.openInputStream(uri)?.use { BitmapFactory.decodeStream(it, null, bounds) }
    val maxSide = max(bounds.outWidth, bounds.outHeight)
    var sample = 1
    while (maxSide / sample > 1600) sample *= 2
    val options = BitmapFactory.Options().apply { inSampleSize = sample }
    val decoded = resolver.openInputStream(uri)?.use {
        BitmapFactory.decodeStream(it, null, options)
    } ?: return null
    // Center-crop to a square before the zoom editor.
    val side = minOf(decoded.width, decoded.height)
    val cropped = Bitmap.createBitmap(
        decoded,
        (decoded.width - side) / 2,
        (decoded.height - side) / 2,
        side,
        side,
    )
    if (cropped != decoded) decoded.recycle()
    cropped
} catch (_: Exception) {
    null
}

/** Lets the user zoom and move the picture inside a square crop area. */
@Composable
fun ImageCropDialog(
    bitmap: Bitmap,
    onDismiss: () -> Unit,
    onConfirm: (Bitmap) -> Unit,
) {
    val image = remember(bitmap) { bitmap.asImageBitmap() }
    var zoom by remember { mutableFloatStateOf(1f) }
    var offset by remember { mutableStateOf(Offset.Zero) }
    var boxPx by remember { mutableFloatStateOf(0f) }

    fun baseScale(width: Float): Float =
        if (width <= 0f) 1f else max(width / image.width, width / image.height)

    fun clampOffset(candidate: Offset, currentZoom: Float, width: Float): Offset {
        val scale = baseScale(width) * currentZoom
        val maxX = max(0f, (image.width * scale - width) / 2f)
        val maxY = max(0f, (image.height * scale - width) / 2f)
        return Offset(
            candidate.x.coerceIn(-maxX, maxX),
            candidate.y.coerceIn(-maxY, maxY),
        )
    }

    Dialog(
        onDismissRequest = onDismiss,
        properties = DialogProperties(usePlatformDefaultWidth = false),
    ) {
        Surface(
            shape = MaterialTheme.shapes.extraLarge,
            tonalElevation = 4.dp,
            modifier = Modifier.padding(20.dp),
        ) {
            Column(
                modifier = Modifier.padding(20.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
            ) {
                Text(
                    text = stringResource(R.string.profile_avatar_crop_title),
                    style = MaterialTheme.typography.titleMedium,
                )
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .aspectRatio(1f)
                        .clip(MaterialTheme.shapes.medium)
                        .onSizeChanged { boxPx = it.width.toFloat() }
                        .pointerInput(image) {
                            detectTransformGestures { _, pan, gestureZoom, _ ->
                                val newZoom = (zoom * gestureZoom).coerceIn(1f, 5f)
                                zoom = newZoom
                                offset = clampOffset(offset + pan, newZoom, boxPx)
                            }
                        },
                ) {
                    Canvas(modifier = Modifier.fillMaxSize()) {
                        drawRect(Color.Black)
                        clipRect {
                            val width = size.width
                            val scale = baseScale(width) * zoom
                            val cx = width / 2f + offset.x
                            val cy = size.height / 2f + offset.y
                            translate(left = cx, top = cy) {
                                scale(scaleX = scale, scaleY = scale, pivot = Offset.Zero) {
                                    translate(left = -image.width / 2f, top = -image.height / 2f) {
                                        drawImage(image)
                                    }
                                }
                            }
                        }
                    }
                }
                Text(
                    text = stringResource(R.string.profile_avatar_crop_hint),
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    textAlign = TextAlign.Center,
                )
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.End,
                ) {
                    TextButton(onClick = onDismiss) {
                        Text(stringResource(R.string.action_cancel))
                    }
                    TextButton(
                        onClick = {
                            val cropped = cropToSquare(
                                source = bitmap,
                                zoom = zoom,
                                offset = offset,
                                boxWidth = boxPx,
                                baseScale = baseScale(boxPx),
                            )
                            if (cropped != null) onConfirm(cropped) else onDismiss()
                        },
                    ) {
                        Text(stringResource(R.string.profile_avatar_crop_confirm))
                    }
                }
            }
        }
    }
}

private fun cropToSquare(
    source: Bitmap,
    zoom: Float,
    offset: Offset,
    boxWidth: Float,
    baseScale: Float,
    outputSize: Int = 256,
): Bitmap? {
    if (boxWidth <= 0f) return null
    val scale = baseScale * zoom
    val left = source.width / 2f - (boxWidth / 2f + offset.x) / scale
    val top = source.height / 2f - (boxWidth / 2f + offset.y) / scale
    val srcWidth = boxWidth / scale
    val srcHeight = boxWidth / scale
    val result = Bitmap.createBitmap(outputSize, outputSize, Bitmap.Config.ARGB_8888)
    val canvas = android.graphics.Canvas(result)
    val paint = android.graphics.Paint(android.graphics.Paint.ANTI_ALIAS_FLAG or android.graphics.Paint.FILTER_BITMAP_FLAG)
    val matrix = Matrix()
    matrix.setRectToRect(
        android.graphics.RectF(left, top, left + srcWidth, top + srcHeight),
        android.graphics.RectF(0f, 0f, outputSize.toFloat(), outputSize.toFloat()),
        Matrix.ScaleToFit.FILL,
    )
    canvas.drawBitmap(source, matrix, paint)
    return result
}

