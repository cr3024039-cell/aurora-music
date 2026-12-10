package com.aurora.music.ui

import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Check
import androidx.compose.material3.Button
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.aurora.music.ui.theme.AuroraPalette
import com.aurora.music.ui.theme.AuroraPalettes
import com.aurora.music.ui.theme.LocalAuroraPalette

private const val DIM_MIN = 0.2f
private const val DIM_RANGE = 0.7f

@Composable
fun ThemesScreen(
    vm: PlayerViewModel,
    dim: Float,
    onDimChange: (Float) -> Unit,
    onDimSaved: () -> Unit,
    onBack: () -> Unit
) {
    val p = LocalAuroraPalette.current
    val picker = rememberLauncherForActivityResult(
        ActivityResultContracts.PickVisualMedia()
    ) { uri ->
        if (uri != null) vm.setBackground(uri)
    }

    Column(modifier = Modifier.fillMaxSize()) {
        ScreenHeader("Temas", onBack)

        Column(
            modifier = Modifier
                .weight(1f)
                .verticalScroll(rememberScrollState())
                .padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Text(
                text = "Temas oficiales",
                color = p.onBackground,
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.Bold
            )

            AuroraPalettes.chunked(3).forEach { rowItems ->
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    rowItems.forEach { palette ->
                        ThemeTile(
                            palette = palette,
                            selected = palette.id == vm.themeId,
                            modifier = Modifier.weight(1f)
                        ) { vm.setTheme(palette.id) }
                    }
                }
            }

            Text(
                text = "Fondo personalizado",
                color = p.onBackground,
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.Bold,
                modifier = Modifier.padding(top = 12.dp)
            )
            Text(
                text = "Elige una imagen de tu galería (por ejemplo, de anime) para usarla de fondo en toda la app.",
                color = p.onBackground.copy(alpha = 0.8f),
                fontSize = 13.sp
            )
            Button(
                onClick = {
                    picker.launch(
                        PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly)
                    )
                },
                modifier = Modifier.fillMaxWidth()
            ) {
                Text("Elegir imagen")
            }

            if (vm.backgroundVersion != 0L) {
                OutlinedButton(
                    onClick = { vm.clearBackground() },
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Text("Quitar fondo")
                }

                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(top = 8.dp),
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Text(
                        text = "Oscurecer fondo",
                        color = p.onBackground,
                        fontWeight = FontWeight.Bold
                    )
                    Text(
                        text = "${(dim * 100).toInt()}%",
                        color = p.onBackground.copy(alpha = 0.8f)
                    )
                }
                SeekBar(
                    fraction = (dim - DIM_MIN) / DIM_RANGE,
                    onChange = { onDimChange(DIM_MIN + it * DIM_RANGE) },
                    onFinished = onDimSaved
                )
            }
        }
    }
}

@Composable
private fun ThemeTile(
    palette: AuroraPalette,
    selected: Boolean,
    modifier: Modifier,
    onClick: () -> Unit
) {
    val shape = RoundedCornerShape(16.dp)
    Box(
        modifier = modifier
            .aspectRatio(0.8f)
            .clip(shape)
            .background(
                Brush.verticalGradient(
                    listOf(palette.gradientTop, palette.primary.copy(alpha = 0.55f), palette.background)
                )
            )
            .border(
                if (selected) 3.dp else 1.dp,
                if (selected) palette.primary else palette.secondary.copy(alpha = 0.5f),
                shape
            )
            .clickable(onClick = onClick)
    ) {
        Text(
            text = palette.name,
            color = Color.White,
            fontSize = 12.sp,
            fontWeight = FontWeight.Bold,
            modifier = Modifier
                .align(Alignment.BottomCenter)
                .padding(8.dp)
        )
        if (selected) {
            Icon(
                Icons.Filled.Check,
                contentDescription = null,
                tint = Color.White,
                modifier = Modifier
                    .align(Alignment.TopEnd)
                    .padding(6.dp)
                    .size(18.dp)
            )
        }
    }
}
