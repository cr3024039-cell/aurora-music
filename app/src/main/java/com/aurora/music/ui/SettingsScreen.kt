package com.aurora.music.ui

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.AutoAwesome
import androidx.compose.material.icons.filled.Equalizer
import androidx.compose.material.icons.filled.Info
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material.icons.filled.MusicNote
import androidx.compose.material.icons.filled.Palette
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.Tune
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.aurora.music.ui.navigation.Screen
import com.aurora.music.ui.theme.LocalAuroraPalette

@Composable
fun SettingsScreen(onOpen: (Screen) -> Unit) {
    val p = LocalAuroraPalette.current
    val shape = RoundedCornerShape(16.dp)

    Column(modifier = Modifier.fillMaxSize()) {
        ScreenHeader("Ajustes")

        Column(
            modifier = Modifier
                .weight(1f)
                .verticalScroll(rememberScrollState())
                .padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(shape)
                    .background(p.surface.copy(alpha = 0.92f))
                    .neonBorder(shape)
                    .padding(16.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Box(
                    modifier = Modifier
                        .size(48.dp)
                        .clip(CircleShape)
                        .background(p.primary.copy(alpha = 0.2f)),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(Icons.Filled.MusicNote, contentDescription = null, tint = p.primary)
                }
                Spacer(Modifier.width(12.dp))
                Column {
                    Text(
                        text = "AURORA MUSIC",
                        color = p.onBackground,
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Bold
                    )
                    Text(
                        text = "Versión 0.4.0 Ultra",
                        color = p.onBackground.copy(alpha = 0.75f),
                        fontSize = 13.sp
                    )
                }
            }

            SettingsItem(
                Icons.Filled.PlayArrow,
                "Reproducción",
                "Aleatorio, repetición, velocidad"
            )
            SettingsItem(
                Icons.Filled.Equalizer,
                "Audio",
                "Ecualizador, efectos, crossfade"
            ) { onOpen(Screen.Equalizer) }
            SettingsItem(
                Icons.Filled.Palette,
                "Apariencia",
                "Temas, colores, fondo"
            ) { onOpen(Screen.Themes) }
            SettingsItem(Icons.Filled.Tune, "Gestos", "Personaliza gestos táctiles")
            SettingsItem(
                Icons.Filled.AutoAwesome,
                "Aurora AI",
                "Modelos y opciones"
            ) { onOpen(Screen.AuroraAi) }
            SettingsItem(Icons.Filled.Lock, "Privacidad", "Permisos y datos")
            SettingsItem(Icons.Filled.Info, "Acerca de", "Información y actualizaciones")
        }
    }
}

@Composable
private fun SettingsItem(
    icon: ImageVector,
    title: String,
    subtitle: String,
    onClick: (() -> Unit)? = null
) {
    val p = LocalAuroraPalette.current
    val shape = RoundedCornerShape(14.dp)
    val enabled = onClick != null
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clip(shape)
            .background(p.surface.copy(alpha = 0.88f))
            .then(if (onClick != null) Modifier.clickable(onClick = onClick) else Modifier)
            .padding(14.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Icon(
            icon,
            contentDescription = null,
            tint = if (enabled) p.primary else p.onBackground.copy(alpha = 0.6f),
            modifier = Modifier.size(26.dp)
        )
        Spacer(Modifier.width(14.dp))
        Column {
            Text(
                text = title,
                color = p.onBackground.copy(alpha = if (enabled) 1f else 0.85f),
                fontWeight = FontWeight.Bold
            )
            Text(
                text = if (enabled) subtitle else "$subtitle · Próximamente",
                color = p.onBackground.copy(alpha = 0.75f),
                fontSize = 12.sp
            )
        }
    }
}
