package com.example

import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.statusBars
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.LocalContentColor
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.test.junit4.createComposeRule
import com.example.ui.components.GlassBentoCard
import com.example.ui.components.MonkBackgroundAura
import com.example.ui.components.MonkSectionHeader
import com.example.ui.components.MonkStepProgressHeader
import com.example.ui.theme.LocalMonkGlass
import com.example.ui.theme.PdfMonkTheme
import com.example.ui.theme.ThemeMode
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36])
class ThemeContrastRobolectricTest {

    @get:Rule
    val composeRule = createComposeRule()

    @OptIn(ExperimentalMaterial3Api::class)
    @Test
    fun darkThemeNeverDefaultsToBlackContentColorInsideScaffoldOrAura() {
        var rootContentLuminance = -1f
        var scaffoldContentLuminance = -1f
        var topBarTitleLuminance = -1f
        var cardContentLuminance = -1f
        var backgroundLuminance = -1f
        var successLuminance = -1f

        composeRule.setContent {
            PdfMonkTheme(themeMode = ThemeMode.DARK) {
                backgroundLuminance = MaterialTheme.colorScheme.background.luminance()
                successLuminance = LocalMonkGlass.current.successText.luminance()
                MonkBackgroundAura {
                    rootContentLuminance = LocalContentColor.current.luminance()
                    Scaffold(
                        containerColor = Color.Transparent,
                        contentColor = MaterialTheme.colorScheme.onBackground,
                        contentWindowInsets = WindowInsets.statusBars,
                        topBar = {
                            TopAppBar(
                                title = {
                                    topBarTitleLuminance = LocalContentColor.current.luminance()
                                    Text("Title")
                                },
                                colors = TopAppBarDefaults.topAppBarColors(
                                    containerColor = LocalMonkGlass.current.navIslandSurface,
                                    titleContentColor = MaterialTheme.colorScheme.onSurface,
                                    navigationIconContentColor = MaterialTheme.colorScheme.onSurface,
                                    actionIconContentColor = MaterialTheme.colorScheme.onSurface
                                )
                            )
                        }
                    ) { innerPadding ->
                        Column(modifier = Modifier.padding(innerPadding)) {
                            scaffoldContentLuminance = LocalContentColor.current.luminance()
                            MonkSectionHeader(title = "Section Header")
                            MonkStepProgressHeader(steps = listOf("Input", "Options", "Save"), activeStepIndex = 1)
                            GlassBentoCard {
                                cardContentLuminance = LocalContentColor.current.luminance()
                                Text("Card Body")
                            }
                        }
                    }
                }
            }
        }

        composeRule.waitForIdle()
        assertTrue("Dark background should be dark (<0.1), was $backgroundLuminance", backgroundLuminance < 0.1f)
        assertTrue("Dark theme root LocalContentColor must be light (>0.7), was $rootContentLuminance", rootContentLuminance > 0.7f)
        assertTrue("Dark theme Scaffold LocalContentColor must be light (>0.7), was $scaffoldContentLuminance", scaffoldContentLuminance > 0.7f)
        assertTrue("Dark theme TopAppBar title LocalContentColor must be light (>0.7), was $topBarTitleLuminance", topBarTitleLuminance > 0.7f)
        assertTrue("Dark theme GlassBentoCard LocalContentColor must be light (>0.7), was $cardContentLuminance", cardContentLuminance > 0.7f)
        assertTrue("Dark theme semantic success text must be bright (>0.45), was $successLuminance", successLuminance > 0.45f)
    }

    @OptIn(ExperimentalMaterial3Api::class)
    @Test
    fun lightThemeNeverDefaultsToWhiteContentColorInsideScaffoldOrAura() {
        var rootContentLuminance = -1f
        var scaffoldContentLuminance = -1f
        var topBarTitleLuminance = -1f
        var cardContentLuminance = -1f
        var backgroundLuminance = -1f
        var successLuminance = -1f

        composeRule.setContent {
            PdfMonkTheme(themeMode = ThemeMode.LIGHT) {
                backgroundLuminance = MaterialTheme.colorScheme.background.luminance()
                successLuminance = LocalMonkGlass.current.successText.luminance()
                MonkBackgroundAura {
                    rootContentLuminance = LocalContentColor.current.luminance()
                    Scaffold(
                        containerColor = Color.Transparent,
                        contentColor = MaterialTheme.colorScheme.onBackground,
                        contentWindowInsets = WindowInsets.statusBars,
                        topBar = {
                            TopAppBar(
                                title = {
                                    topBarTitleLuminance = LocalContentColor.current.luminance()
                                    Text("Title")
                                },
                                colors = TopAppBarDefaults.topAppBarColors(
                                    containerColor = LocalMonkGlass.current.navIslandSurface,
                                    titleContentColor = MaterialTheme.colorScheme.onSurface,
                                    navigationIconContentColor = MaterialTheme.colorScheme.onSurface,
                                    actionIconContentColor = MaterialTheme.colorScheme.onSurface
                                )
                            )
                        }
                    ) { innerPadding ->
                        Column(modifier = Modifier.padding(innerPadding)) {
                            scaffoldContentLuminance = LocalContentColor.current.luminance()
                            MonkSectionHeader(title = "Section Header")
                            MonkStepProgressHeader(steps = listOf("Input", "Options", "Save"), activeStepIndex = 1)
                            GlassBentoCard {
                                cardContentLuminance = LocalContentColor.current.luminance()
                                Text("Card Body")
                            }
                        }
                    }
                }
            }
        }

        composeRule.waitForIdle()
        assertTrue("Light background should be bright (>0.85), was $backgroundLuminance", backgroundLuminance > 0.85f)
        assertTrue("Light theme root LocalContentColor must be dark (<0.15), was $rootContentLuminance", rootContentLuminance < 0.15f)
        assertTrue("Light theme Scaffold LocalContentColor must be dark (<0.15), was $scaffoldContentLuminance", scaffoldContentLuminance < 0.15f)
        assertTrue("Light theme TopAppBar title LocalContentColor must be dark (<0.15), was $topBarTitleLuminance", topBarTitleLuminance < 0.15f)
        assertTrue("Light theme GlassBentoCard LocalContentColor must be dark (<0.15), was $cardContentLuminance", cardContentLuminance < 0.15f)
        assertTrue("Light theme semantic success text must have dark enough luminance (<0.4), was $successLuminance", successLuminance < 0.4f)
    }
}
