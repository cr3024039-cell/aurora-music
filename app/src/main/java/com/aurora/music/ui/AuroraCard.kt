package com.aurora.music.ui

import android.content.Context
import android.graphics.BitmapFactory
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.produceState
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.aurora.music.data.cardImageFile
import com.aurora.music.ui.theme.LocalAuroraPalette
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

class CardActions(val pick: (String) -> Unit)

val LocalCardActions = staticCompositionLocalOf { CardActions(pick = {}) }

private suspend fun loadCardImage(context: Context, key: String): ImageBitmap? =
    withContext(Dispatchers.IO) {
        val file = cardImageFile(context.filesDir, key)
        if (!file.exists()) return@withContext null
        try {
            val bounds = BitmapFactory.Options().apply { inJustDecodeBounds = true }
            BitmapFactory.decodeFile(file.path, bounds)
            var sample = 1
            while (bounds.outWidth / sample > 1000 || bounds.outHeight / sample > 1000) {
                sample *= 2
            }
            val options = BitmapFactory.Options().apply { inSampleSize = sample }
            BitmapFactory.decodeFile(file.path, options)?.asImageBitmap()
        } catch (e: Exception) {
            null
        }
    }

@Composable
fun AuroraCard(
    vm: PlayerViewModel,
    key: String,
    shape: Shape,
    modifier: Modifier = Modifier,
    background: Brush? = null,
    bordered: Boolean = true,
    borderWidth: Dp = 1.dp,
    onClick: (() -> Unit)? = null,
    content: @Composable () -> Unit
) {
    val p = LocalAuroraPalette.current
    val context = LocalContext.current
    val actions = LocalCardActions.current
    val version = vm.cardImages[key] ?: 0L
    val image by produceState<ImageBitmap?>(null, version) {
        value = if (version == 0L) null else loadCardImage(context, key)
    }
    var showMenu by remember { mutableStateOf(false) }
    val latestClick by rememberUpdatedState(onClick)
    val borderModifier = if (bordered) Modifier.neonBorder(shape, borderWidth) else Modifier

    Box(
        modifier = modifier
            .clip(shape)
            .background(background ?: SolidColor(p.surface.copy(alpha = 0.9f)))
            .then(borderModifier)
            .pointerInput(Unit) {
                detectTapGestures(
                    onTap = { latestClick?.invoke() },
                    onLongPress = { showMenu = true }
                )
            }
    ) {
        val bitmap = image
        if (bitmap != null) {
            Image(
                bitmap = bitmap,
                contentDescription = null,
                contentScale = ContentScale.Crop,
                modifier = Modifier.matchParentSize()
            )
            Box(
                modifier = Modifier
                    .matchParentSize()
                    .background(Color.Black.copy(alpha = 0.40f))
            )
        }
        content()
    }

    if (showMenu) {
        AlertDialog(
            onDismissRequest = { showMenu = false },
            title = { Text("Personalizar tarjeta") },
            text = {
                Text(
                    if (version != 0L) {
                        "Esta tarjeta tiene una imagen. Puedes cambiarla o quitarla."
                    } else {
                        "Elige una imagen de tu galería para esta tarjeta."
                    }
                )
            },
            confirmButton = {
                TextButton(onClick = {
                    showMenu = false
                    actions.pick(key)
                }) {
                    Text("Elegir imagen")
                }
            },
            dismissButton = {
                Row {
                    if (version != 0L) {
                        TextButton(onClick = {
                            vm.clearCardImage(key)
                            showMenu = false
                        }) {
                            Text("Quitar")
                        }
                    }
                    TextButton(onClick = { showMenu = false }) { Text("Cerrar") }
                }
            }
        )
    }
}
