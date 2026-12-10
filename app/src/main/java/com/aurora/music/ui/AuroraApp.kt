package com.aurora.music.ui

import android.Manifest
import android.content.pm.PackageManager
import android.os.Build
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.systemBarsPadding
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.AutoAwesome
import androidx.compose.material.icons.filled.Equalizer
import androidx.compose.material.icons.filled.GraphicEq
import androidx.compose.material.icons.filled.MusicNote
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.core.content.ContextCompat
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.currentBackStackEntryAsState
import androidx.navigation.compose.rememberNavController
import com.aurora.music.data.AuroraStore
import com.aurora.music.data.DEFAULT_DIM
import com.aurora.music.ui.navigation.Screen
import com.aurora.music.ui.theme.AuroraTheme
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch

@Composable
fun AuroraApp(vm: PlayerViewModel = viewModel()) {
    AuroraTheme(palette = vm.palette) {
        if (vm.settingsLoaded) {
            AuroraContent(vm)
        } else {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .background(Color.Black)
            )
        }
    }
}

@Composable
private fun AuroraContent(vm: PlayerViewModel) {
    val navController = rememberNavController()
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val store = remember { AuroraStore(context.applicationContext) }

    var dim by remember { mutableFloatStateOf(DEFAULT_DIM) }
    LaunchedEffect(Unit) { dim = store.backgroundDim.first() }

    val audioPermission = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
        Manifest.permission.READ_MEDIA_AUDIO
    } else {
        Manifest.permission.READ_EXTERNAL_STORAGE
    }

    var hasPermission by remember {
        mutableStateOf(
            ContextCompat.checkSelfPermission(context, audioPermission) ==
                PackageManager.PERMISSION_GRANTED
        )
    }

    val permissionLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.RequestMultiplePermissions()
    ) { result ->
        hasPermission = result[audioPermission] == true
    }

    val requestPermission: () -> Unit = {
        val permissions = mutableListOf(audioPermission)
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            permissions.add(Manifest.permission.POST_NOTIFICATIONS)
        }
        permissionLauncher.launch(permissions.toTypedArray())
    }

    LaunchedEffect(Unit) {
        if (!hasPermission) requestPermission()
    }
    LaunchedEffect(hasPermission) {
        if (hasPermission) vm.loadSongs()
    }

    val backStackEntry by navController.currentBackStackEntryAsState()
    val route = backStackEntry?.destination?.route

    val tabRoutes = remember {
        listOf(
            Screen.Home,
            Screen.Library,
            Screen.AuroraAi,
            Screen.Visualizer,
            Screen.Settings
        ).map { it.route }
    }

    val goTab: (Screen) -> Unit = { screen ->
        navController.navigate(screen.route) {
            popUpTo(Screen.Home.route) { saveState = true }
            launchSingleTop = true
            restoreState = true
        }
    }
    val open: (Screen) -> Unit = { screen ->
        if (screen.route in tabRoutes) {
            goTab(screen)
        } else {
            navController.navigate(screen.route) { launchSingleTop = true }
        }
    }
    val back: () -> Unit = { navController.popBackStack() }

    AuroraBackground(vm.backgroundVersion, dim) {
        Surface(
            modifier = Modifier.fillMaxSize(),
            color = Color.Transparent,
            contentColor = MaterialTheme.colorScheme.onBackground
        ) {
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .systemBarsPadding()
            ) {
                NavHost(
                    navController = navController,
                    startDestination = Screen.Home.route,
                    modifier = Modifier.weight(1f)
                ) {
                    composable(Screen.Home.route) { HomeScreen(vm, open) }
                    composable(Screen.Library.route) {
                        LibraryScreen(vm, hasPermission, requestPermission)
                    }
                    composable(Screen.Player.route) { PlayerScreen(vm, back, open) }
                    composable(Screen.Playlists.route) { PlaylistsScreen(vm, back) }
                    composable(Screen.Themes.route) {
                        ThemesScreen(
                            vm = vm,
                            dim = dim,
                            onDimChange = { dim = it },
                            onDimSaved = {
                                val value = dim
                                scope.launch { store.setBackgroundDim(value) }
                            },
                            onBack = back
                        )
                    }
                    composable(Screen.Settings.route) { SettingsScreen(open) }
                    composable(Screen.Equalizer.route) {
                        PlaceholderScreen("Ecualizador", Icons.Filled.Equalizer, back)
                    }
                    composable(Screen.Visualizer.route) {
                        PlaceholderScreen("Visualizador", Icons.Filled.GraphicEq)
                    }
                    composable(Screen.Lyrics.route) {
                        PlaceholderScreen("Letras", Icons.Filled.MusicNote, back)
                    }
                    composable(Screen.AuroraAi.route) {
                        PlaceholderScreen("Aurora AI", Icons.Filled.AutoAwesome)
                    }
                }

                val song = vm.currentSong
                if (song != null && route != Screen.Player.route) {
                    MiniPlayer(
                        song = song,
                        playing = vm.playing,
                        onPrevious = vm::previous,
                        onToggle = vm::togglePlayPause,
                        onClick = { open(Screen.Player) }
                    )
                }
                if (route in tabRoutes) {
                    AuroraBottomBar(currentRoute = route, onSelect = goTab)
                }
            }
        }
    }
}
