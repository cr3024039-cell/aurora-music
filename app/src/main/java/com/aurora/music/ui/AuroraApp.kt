package com.aurora.music.ui

import android.Manifest
import android.content.pm.PackageManager
import android.os.Build
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.systemBarsPadding
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.AutoAwesome
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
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

    var pendingCardKey by remember { mutableStateOf<String?>(null) }
    val cardPicker = rememberLauncherForActivityResult(
        ActivityResultContracts.PickVisualMedia()
    ) { uri ->
        val key = pendingCardKey
        if (uri != null && key != null) vm.setCardImage(key, uri)
        pendingCardKey = null
    }
    val cardActions = remember {
        CardActions(pick = { key ->
            pendingCardKey = key
            cardPicker.launch(
                PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly)
            )
        })
    }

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
            StyledScreen(SCOPE_ALL, vm) {
                CompositionLocalProvider(LocalCardActions provides cardActions) {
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
                            composable(Screen.Home.route) {
                                StyledScreen(Screen.Home.route, vm) { HomeScreen(vm, open) }
                            }
                            composable(Screen.Library.route) {
                                StyledScreen(Screen.Library.route, vm) {
                                    LibraryScreen(vm, hasPermission, requestPermission)
                                }
                            }
                            composable(Screen.Player.route) {
                                StyledScreen(Screen.Player.route, vm) {
                                    PlayerScreen(vm, back, open)
                                }
                            }
                            composable(Screen.Playlists.route) {
                                StyledScreen(Screen.Playlists.route, vm) {
                                    PlaylistsScreen(vm, back)
                                }
                            }
                            composable(Screen.Themes.route) {
                                StyledScreen(Screen.Themes.route, vm) {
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
                            }
                            composable(Screen.Settings.route) {
                                StyledScreen(Screen.Settings.route, vm) {
                                    SettingsScreen(vm, open)
                                }
                            }
                            composable(Screen.Equalizer.route) {
                                StyledScreen(Screen.Equalizer.route, vm) {
                                    EqualizerScreen(vm, back)
                                }
                            }
                            composable(Screen.Visualizer.route) {
                                StyledScreen(Screen.Visualizer.route, vm) {
                                    VisualizerScreen(vm)
                                }
                            }
                            composable(Screen.Lyrics.route) {
                                StyledScreen(Screen.Lyrics.route, vm) {
                                    LyricsScreen(vm, back)
                                }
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
    }
}
