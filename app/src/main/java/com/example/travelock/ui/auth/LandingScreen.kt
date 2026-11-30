package com.example.travelock.ui.auth

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Explore
import androidx.compose.material3.*
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import coil.compose.AsyncImage
import com.example.travelock.ui.components.ThemeModeToggle
import com.example.travelock.ui.theme.LocalOnThemeModeChange
import com.example.travelock.ui.theme.LocalThemeMode
import com.example.travelock.ui.theme.ThemeMode
import com.example.travelock.ui.theme.TravelockTheme
import com.example.travelock.ui.theme.TravelockTealDark

// The Oodi photo also appears in the destination catalogue.
private const val WELCOME_PHOTO_URL =
    "https://oodihelsinki.fi/wp-content/uploads/2018/12/Oodi_verkkosivut_hero-kuvat_1920x1080_TuomasUusheimo_07.jpg"

@Composable
fun LandingScreen(
    onNavigateToLogin: () -> Unit = {},
    onNavigateToRegister: () -> Unit = {},
) {
    val entrance = remember { Animatable(0f) }
    LaunchedEffect(Unit) { entrance.animateTo(1f, animationSpec = tween(360)) }

    Surface(Modifier.fillMaxSize(), color = MaterialTheme.colorScheme.background) {
        BoxWithConstraints(
            Modifier.fillMaxSize().statusBarsPadding().navigationBarsPadding().padding(horizontal = 12.dp, vertical = 10.dp),
            contentAlignment = Alignment.Center,
        ) {
            val headerHeight = (maxHeight * 0.4f).coerceIn(160.dp, 304.dp)
            Surface(
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(28.dp),
                color = TravelockTealDark,
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
            ) {
                Column(Modifier.fillMaxWidth().verticalScroll(rememberScrollState())) {
                    Box(Modifier.fillMaxWidth().height(headerHeight)) {
                        AsyncImage(
                            model = WELCOME_PHOTO_URL,
                            contentDescription = null,
                            contentScale = ContentScale.Crop,
                            modifier = Modifier.matchParentSize(),
                        )
                        Box(
                            Modifier.matchParentSize().background(
                                Brush.verticalGradient(listOf(Color.Black.copy(alpha = 0.25f), TravelockTealDark.copy(alpha = 0.9f))),
                            ),
                        )
                        Row(
                            modifier = Modifier.align(Alignment.BottomCenter).padding(horizontal = 16.dp, vertical = 30.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                        ) {
                            Icon(Icons.Default.Explore, contentDescription = null, modifier = Modifier.size(28.dp), tint = Color.White)
                            Text("Travelock", color = Color.White, style = MaterialTheme.typography.headlineMedium,
                                fontWeight = FontWeight.Bold)
                        }
                        Surface(
                            modifier = Modifier.align(Alignment.TopEnd).padding(16.dp),
                            shape = CircleShape,
                            color = MaterialTheme.colorScheme.surface,
                        ) {
                            ThemeModeToggle(LocalThemeMode.current, LocalOnThemeModeChange.current)
                        }
                    }
                    Surface(
                        modifier = Modifier.fillMaxWidth(),
                        shape = RoundedCornerShape(topStart = 24.dp, topEnd = 24.dp),
                        color = MaterialTheme.colorScheme.surface,
                    ) {
                        Column(Modifier.padding(24.dp), verticalArrangement = Arrangement.spacedBy(20.dp)) {
                            Column(
                                modifier = Modifier.graphicsLayer {
                                    alpha = 0.7f + 0.3f * entrance.value
                                    translationY = (1f - entrance.value) * 12.dp.toPx()
                                },
                                verticalArrangement = Arrangement.spacedBy(12.dp),
                            ) {
                                Text(
                                    "Discover Helsinki, one place at a time",
                                    style = MaterialTheme.typography.headlineSmall,
                                    fontWeight = FontWeight.SemiBold,
                                )
                                Text(
                                    "Find somewhere new to go in Helsinki, from well-known landmarks to places you might have walked past. " +
                                        "Keep track of where you’ve been, and share a photo with friends when you find a spot worth remembering.",
                                    style = MaterialTheme.typography.bodyLarge,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                )
                            }
                            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                                AccountPrimaryButton("Log in", onNavigateToLogin)
                                AccountSecondaryButton(onClick = onNavigateToRegister) { Text("Create an account") }
                            }
                        }
                    }
                }
            }
        }
    }
}

@Preview(showBackground = true)
@Composable
fun LandingScreenPreview() {
    TravelockTheme(themeMode = ThemeMode.LIGHT) { LandingScreen() }
}

@Preview(showBackground = true)
@Composable
fun LandingScreenDarkPreview() {
    TravelockTheme(themeMode = ThemeMode.DARK) { LandingScreen() }
}
