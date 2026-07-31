package com.example.ui.navigation

sealed class Screen(val route: String) {
    object Onboarding : Screen("onboarding")
    object SecuritySetup : Screen("security_setup")
    object LockScreen : Screen("lock_screen")
    object MainContainer : Screen("main_container")
    object Search : Screen("search")
    object RecycleBin : Screen("recycle_bin")
    object AlbumDetail : Screen("album_detail/{albumId}") {
        fun createRoute(albumId: Long) = "album_detail/$albumId"
    }
    object MediaViewer : Screen("media_viewer/{mediaId}") {
        fun createRoute(mediaId: Long) = "media_viewer/$mediaId"
    }
}

enum class BottomTab(val route: String, val title: String) {
    HOME("home_tab", "Home"),
    ALBUMS("albums_tab", "Albums"),
    FAVORITES("favorites_tab", "Favorites"),
    SETTINGS("settings_tab", "Settings")
}
