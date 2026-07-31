package com.example.ui.navigation

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Favorite
import androidx.compose.material.icons.filled.FolderSpecial
import androidx.compose.material.icons.filled.Home
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.NavigationBarItemDefaults
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.ui.screens.AlbumsScreen
import com.example.ui.screens.FavoritesScreen
import com.example.ui.screens.HomeScreen
import com.example.ui.screens.SettingsScreen
import com.example.ui.theme.DarkBorderGlass
import com.example.ui.theme.DarkTextSecondary
import com.example.ui.theme.PrimaryBlue
import com.example.ui.viewmodel.VaultViewModel

@Composable
fun MainContainerScreen(
    viewModel: VaultViewModel,
    onNavigateToMediaViewer: (Long) -> Unit,
    onNavigateToSearch: () -> Unit,
    onNavigateToSettings: () -> Unit,
    onNavigateToFavorites: () -> Unit,
    onNavigateToRecycleBin: () -> Unit,
    onNavigateToAlbumDetail: (Long) -> Unit,
    onChangeLockClick: () -> Unit
) {
    var selectedTab by remember { mutableStateOf(BottomTab.HOME) }

    Scaffold(
        bottomBar = {
            Box(
                modifier = Modifier
                    .background(Color(0x1AFFFFFF))
                    .border(1.dp, DarkBorderGlass, RoundedCornerShape(topStart = 24.dp, topEnd = 24.dp))
                    .navigationBarsPadding()
            ) {
                NavigationBar(
                    containerColor = Color(0x260A0C10),
                    tonalElevation = 0.dp
                ) {
                    BottomTab.values().forEach { tab ->
                        val isSelected = selectedTab == tab
                        val icon: ImageVector = when (tab) {
                            BottomTab.HOME -> Icons.Default.Home
                            BottomTab.ALBUMS -> Icons.Default.FolderSpecial
                            BottomTab.FAVORITES -> Icons.Default.Favorite
                            BottomTab.SETTINGS -> Icons.Default.Settings
                        }

                        NavigationBarItem(
                            selected = isSelected,
                            onClick = { selectedTab = tab },
                            icon = { Icon(imageVector = icon, contentDescription = tab.title) },
                            label = {
                                Text(
                                    text = tab.title,
                                    fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Medium
                                )
                            },
                            colors = NavigationBarItemDefaults.colors(
                                selectedIconColor = PrimaryBlue,
                                selectedTextColor = PrimaryBlue,
                                unselectedIconColor = DarkTextSecondary,
                                unselectedTextColor = DarkTextSecondary,
                                indicatorColor = PrimaryBlue.copy(alpha = 0.2f)
                            )
                        )
                    }
                }
            }
        }
    ) { innerPadding ->
        Box(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding)
        ) {
            when (selectedTab) {
                BottomTab.HOME -> {
                    HomeScreen(
                        viewModel = viewModel,
                        onNavigateToMediaViewer = onNavigateToMediaViewer,
                        onNavigateToSearch = onNavigateToSearch,
                        onNavigateToSettings = { selectedTab = BottomTab.SETTINGS },
                        onNavigateToFavorites = { selectedTab = BottomTab.FAVORITES },
                        onNavigateToRecycleBin = onNavigateToRecycleBin,
                        onNavigateToHidden = {}
                    )
                }
                BottomTab.ALBUMS -> {
                    AlbumsScreen(
                        viewModel = viewModel,
                        onNavigateToAlbumDetail = onNavigateToAlbumDetail
                    )
                }
                BottomTab.FAVORITES -> {
                    FavoritesScreen(
                        viewModel = viewModel,
                        onNavigateToMediaViewer = onNavigateToMediaViewer
                    )
                }
                BottomTab.SETTINGS -> {
                    SettingsScreen(
                        viewModel = viewModel,
                        onChangeLockClick = onChangeLockClick
                    )
                }
            }
        }
    }
}
