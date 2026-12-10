package com.aurora.music.ui.navigation

enum class Screen(val route: String, val title: String) {
    Home("home", "Inicio"),
    Library("library", "Biblioteca"),
    Player("player", "Reproductor"),
    Equalizer("equalizer", "Ecualizador"),
    Visualizer("visualizer", "Visualizador"),
    Lyrics("lyrics", "Letras"),
    AuroraAi("aurora_ai", "Aurora AI"),
    Playlists("playlists", "Listas de reproducción"),
    Settings("settings", "Ajustes"),
    Themes("themes", "Temas")
}
