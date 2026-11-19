package com.ammarishfaq.wayglance.ui.screens.onboarding

import androidx.compose.animation.core.animateDpAsState
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawingPadding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.pager.HorizontalPager
import androidx.compose.foundation.pager.rememberPagerState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowForward
import androidx.compose.material.icons.filled.TurnRight
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.DeveloperBoard
import androidx.compose.material.icons.filled.Navigation
import androidx.compose.material.icons.filled.PhoneAndroid
import androidx.compose.material.icons.filled.Route
import androidx.compose.material.icons.filled.Wifi
import androidx.compose.material3.Button
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.hilt.navigation.compose.hiltViewModel
import com.ammarishfaq.wayglance.ui.screens.settings.SettingsViewModel
import com.ammarishfaq.wayglance.ui.theme.MonoSmall
import com.ammarishfaq.wayglance.ui.theme.OledBezelShape
import com.ammarishfaq.wayglance.ui.theme.WayglanceTheme
import kotlinx.coroutines.launch

private data class OnboardingPage(
    val title: String,
    val body: String,
    val illustration: @Composable () -> Unit
)

private val pages = listOf(
    OnboardingPage(
        title = "Plan your route",
        body = "Pick a start and a destination on OpenStreetMap. Made for bikes, wrists and dashboards.",
        illustration = { RouteIllustration() }
    ),
    OnboardingPage(
        title = "See it on your OLED",
        body = "A crisp micro-map with turn arrows keeps your eyes on the ride.",
        illustration = { OledIllustration() }
    ),
    OnboardingPage(
        title = "Connect your board",
        body = "Pair your NodeMCU over WiFi with the code on its screen, and route updates stream live.",
        illustration = { BoardIllustration() }
    )
)

@OptIn(ExperimentalFoundationApi::class)
@Composable
fun OnboardingScreen(
    onFinish: () -> Unit,
    viewModel: SettingsViewModel = hiltViewModel()
) {
    val pagerState = rememberPagerState(pageCount = { pages.size })
    val scope = rememberCoroutineScope()
    val isLastPage = pagerState.currentPage == pages.lastIndex

    fun finish() {
        viewModel.setOnboardingCompleted(true)
        onFinish()
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .safeDrawingPadding()
            .padding(horizontal = 24.dp, vertical = 16.dp)
    ) {
        // Brand mark and Skip.
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Surface(shape = CircleShape, color = MaterialTheme.colorScheme.primary, modifier = Modifier.size(32.dp)) {
                Box(contentAlignment = Alignment.Center) {
                    Icon(
                        Icons.Filled.Navigation,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.onPrimary,
                        modifier = Modifier.size(18.dp)
                    )
                }
            }
            Spacer(Modifier.width(8.dp))
            Text("Wayglance", style = MaterialTheme.typography.titleMedium, modifier = Modifier.weight(1f))
            // Hidden (but keeping its space) on the last page, where "Get started" does the same.
            TextButton(
                onClick = { finish() },
                enabled = !isLastPage,
                modifier = Modifier.alpha(if (isLastPage) 0f else 1f)
            ) { Text("Skip", color = MaterialTheme.colorScheme.outline) }
        }

        HorizontalPager(
            state = pagerState,
            modifier = Modifier
                .fillMaxWidth()
                .weight(1f)
        ) { index ->
            val page = pages[index]
            Column(
                modifier = Modifier.fillMaxSize(),
                verticalArrangement = Arrangement.Center,
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                page.illustration()
                Spacer(Modifier.height(32.dp))
                Text(
                    page.title,
                    style = MaterialTheme.typography.headlineMedium,
                    textAlign = TextAlign.Center
                )
                Spacer(Modifier.height(12.dp))
                Text(
                    page.body,
                    style = MaterialTheme.typography.bodyLarge,
                    textAlign = TextAlign.Center,
                    color = MaterialTheme.colorScheme.outline,
                    modifier = Modifier.widthIn(max = 320.dp)
                )
            }
        }

        // Page dots: the current page is a wider pill.
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(vertical = 24.dp),
            horizontalArrangement = Arrangement.Center
        ) {
            pages.indices.forEach { index ->
                val selected = pagerState.currentPage == index
                val width by animateDpAsState(if (selected) 28.dp else 10.dp, label = "dot")
                Box(
                    modifier = Modifier
                        .padding(horizontal = 4.dp)
                        .size(width = width, height = 10.dp)
                        .clip(CircleShape)
                        .background(
                            if (selected) MaterialTheme.colorScheme.primary
                            else MaterialTheme.colorScheme.outlineVariant
                        )
                        .clickable { scope.launch { pagerState.animateScrollToPage(index) } }
                        .semantics { contentDescription = "Page ${index + 1}" }
                )
            }
        }

        Button(
            onClick = {
                if (isLastPage) finish()
                else scope.launch { pagerState.animateScrollToPage(pagerState.currentPage + 1) }
            },
            shape = CircleShape,
            modifier = Modifier
                .fillMaxWidth()
                .heightIn(min = 52.dp)
        ) {
            Text(if (isLastPage) "Get started" else "Next", style = MaterialTheme.typography.labelLarge)
            Spacer(Modifier.width(8.dp))
            Icon(
                if (isLastPage) Icons.Filled.Check else Icons.AutoMirrored.Filled.ArrowForward,
                contentDescription = null,
                modifier = Modifier.size(20.dp)
            )
        }
    }
}

/** Soft tinted disc that every illustration sits on. */
@Composable
private fun IllustrationDisc(content: @Composable () -> Unit) {
    Box(
        modifier = Modifier
            .size(224.dp)
            .clip(CircleShape)
            .background(MaterialTheme.colorScheme.primaryContainer),
        contentAlignment = Alignment.Center
    ) { content() }
}

@Composable
private fun RouteIllustration() = IllustrationDisc {
    Icon(
        Icons.Filled.Route,
        contentDescription = null,
        tint = MaterialTheme.colorScheme.primary,
        modifier = Modifier.size(112.dp)
    )
}

/** A little OLED module showing a turn, in the real panel colours. */
@Composable
private fun OledIllustration() = IllustrationDisc {
    val brand = WayglanceTheme.colors
    Box(
        modifier = Modifier
            .size(width = 152.dp, height = 96.dp)
            .clip(OledBezelShape)
            .background(brand.oledBezel)
            .padding(10.dp)
    ) {
        Row(
            modifier = Modifier
                .fillMaxSize()
                .clip(MaterialTheme.shapes.extraSmall)
                .background(brand.oledScreen)
                .padding(horizontal = 12.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Icon(
                Icons.Filled.TurnRight,
                contentDescription = null,
                tint = brand.oledPixel,
                modifier = Modifier.size(44.dp)
            )
            Text("120 m", style = MonoSmall, color = brand.oledPixel)
        }
    }
}

/** Phone and board linked over WiFi. */
@Composable
private fun BoardIllustration() = IllustrationDisc {
    Row(verticalAlignment = Alignment.CenterVertically) {
        Icon(
            Icons.Filled.PhoneAndroid,
            contentDescription = null,
            tint = MaterialTheme.colorScheme.primary,
            modifier = Modifier.size(56.dp)
        )
        Icon(
            Icons.Filled.Wifi,
            contentDescription = null,
            tint = WayglanceTheme.colors.accent,
            modifier = Modifier
                .padding(horizontal = 8.dp)
                .size(36.dp)
        )
        Icon(
            Icons.Filled.DeveloperBoard,
            contentDescription = null,
            tint = MaterialTheme.colorScheme.primary,
            modifier = Modifier.size(56.dp)
        )
    }
}
