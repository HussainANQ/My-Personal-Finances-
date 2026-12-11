package com.example

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.unit.LayoutDirection
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.core.data.local.entity.AppLanguage
import com.example.core.designsystem.LocalNeumorphicColors
import com.example.core.designsystem.ShounyFinanceTheme
import com.example.core.i18n.LocalAppStrings
import com.example.core.i18n.stringsFor
import com.example.feature.settings.AppShellViewModel
import com.example.navigation.FinanceAppShell
import dagger.hilt.android.AndroidEntryPoint
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.launch

/**
 * Single-activity Compose host wiring edge-to-edge rendering, smoothly animated RTL/LTR layout
 * mirroring, localized strings, and animated Cool Slate Neumorphic Theme.
 */
@AndroidEntryPoint
class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        setContent {
            val shellViewModel: AppShellViewModel = hiltViewModel()
            val preferences by shellViewModel.preferences.collectAsStateWithLifecycle()
            val trashedExpenses by shellViewModel.trashedExpenses.collectAsStateWithLifecycle()

            var renderedLanguage by remember { mutableStateOf(preferences.language) }
            val contentAlpha = remember { Animatable(1f) }
            val contentScale = remember { Animatable(1f) }

            LaunchedEffect(preferences.language, preferences.isLoaded) {
                if (!preferences.isLoaded) {
                    renderedLanguage = preferences.language
                    return@LaunchedEffect
                }
                if (preferences.language != renderedLanguage) {
                    coroutineScope {
                        launch {
                            contentAlpha.animateTo(
                                targetValue = 0.08f,
                                animationSpec = tween(durationMillis = 135, easing = FastOutSlowInEasing)
                            )
                        }
                        launch {
                            contentScale.animateTo(
                                targetValue = 0.975f,
                                animationSpec = tween(durationMillis = 135, easing = FastOutSlowInEasing)
                            )
                        }
                    }
                    renderedLanguage = preferences.language
                    coroutineScope {
                        launch {
                            contentAlpha.animateTo(
                                targetValue = 1f,
                                animationSpec = tween(durationMillis = 250, easing = FastOutSlowInEasing)
                            )
                        }
                        launch {
                            contentScale.animateTo(
                                targetValue = 1f,
                                animationSpec = spring(dampingRatio = 0.84f, stiffness = 420f)
                            )
                        }
                    }
                }
            }

            val layoutDirection = if (renderedLanguage == AppLanguage.ARABIC) {
                LayoutDirection.Rtl
            } else {
                LayoutDirection.Ltr
            }
            val localizedStrings = stringsFor(renderedLanguage)

            ShounyFinanceTheme(themePreference = preferences.themePreference) {
                val neuColors = LocalNeumorphicColors.current
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .background(neuColors.background)
                ) {
                    CompositionLocalProvider(
                        LocalLayoutDirection provides layoutDirection,
                        LocalAppStrings provides localizedStrings
                    ) {
                        Box(
                            modifier = Modifier
                                .fillMaxSize()
                                .graphicsLayer {
                                    alpha = contentAlpha.value
                                    scaleX = contentScale.value
                                    scaleY = contentScale.value
                                }
                        ) {
                            FinanceAppShell(
                                preferences = preferences,
                                trashedExpenses = trashedExpenses,
                                shellViewModel = shellViewModel
                            )
                        }
                    }
                }
            }
        }
    }
}
