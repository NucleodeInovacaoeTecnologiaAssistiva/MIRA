package com.project.mapaIMD

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Tab
import androidx.compose.material3.PrimaryTabRow
import androidx.compose.material3.Text
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.runtime.SideEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.core.view.WindowCompat
import com.project.mapaIMD.presentation.accesspoints.KnownAccessPointsScreen
import com.project.mapaIMD.presentation.floorplan.FloorPlanScreen
import com.project.mapaIMD.presentation.logs.LogsScreen
import com.project.mapaIMD.presentation.localization.LocalizationScreen
import com.project.mapaIMD.presentation.scanner.ScannerScreen

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContent {
            val darkTheme = isSystemInDarkTheme()
            SideEffect {
                WindowCompat.getInsetsController(window, window.decorView).apply {
                    isAppearanceLightStatusBars = !darkTheme
                    isAppearanceLightNavigationBars = !darkTheme
                }
            }
            MaterialTheme(colorScheme = if (darkTheme) darkColorScheme() else lightColorScheme()) {
                var selectedTab by rememberSaveable { mutableIntStateOf(0) }
                Surface(Modifier.fillMaxSize(), color = MaterialTheme.colorScheme.background) {
                    Column(Modifier.fillMaxSize().statusBarsPadding().navigationBarsPadding()) {
                        PrimaryTabRow(selectedTabIndex = selectedTab) {
                            listOf(
                                R.string.tab_scanner,
                                R.string.tab_logs,
                                R.string.tab_access_points,
                                R.string.tab_floor_plan,
                                R.string.tab_map,
                            ).forEachIndexed { index, title ->
                                Tab(
                                    selected = selectedTab == index,
                                    onClick = { selectedTab = index },
                                    text = { Text(stringResource(title)) },
                                )
                            }
                        }
                        Box(Modifier.weight(1f)) {
                            when (selectedTab) {
                                0 -> ScannerScreen()
                                1 -> LogsScreen()
                                2 -> KnownAccessPointsScreen()
                                3 -> FloorPlanScreen()
                                else -> LocalizationScreen()
                            }
                        }
                    }
                }
            }
        }
    }
}
