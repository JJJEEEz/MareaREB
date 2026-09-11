package com.example.reb.ui.common

import android.graphics.RenderEffect
import android.graphics.Shader
import android.os.Build
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.*
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.*
import androidx.compose.material3.pulltorefresh.PullToRefreshBox
import androidx.compose.material3.pulltorefresh.rememberPullToRefreshState
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clipToBounds
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.asComposeRenderEffect
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import com.airbnb.lottie.compose.*
import com.example.reb.R

@Composable
fun GlowingFishLoader(
    modifier: Modifier = Modifier,
    size: Dp = 150.dp,
    showNativeGlow: Boolean = true
) {
    val composition by rememberLottieComposition(LottieCompositionSpec.RawRes(R.raw.glowing_fish_loader))
    val animProgress by animateLottieCompositionAsState(
        composition = composition,
        iterations = LottieConstants.IterateForever,
        isPlaying = true
    )

    val infiniteTransition = rememberInfiniteTransition(label = "bioluminescentGlow")
    
    // Bioluminescent pulsing glow transition
    val glowPulse by infiniteTransition.animateFloat(
        initialValue = 0.55f,
        targetValue = 0.95f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 1800, easing = FastOutSlowInEasing),
            repeatMode = RepeatMode.Reverse
        ),
        label = "glowPulse"
    )

    Box(
        modifier = modifier.size(size),
        contentAlignment = Alignment.Center
    ) {
        if (showNativeGlow && Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
            // Layer 1: Broad soft glow aura cast by the silhouette
            LottieAnimation(
                composition = composition,
                progress = { animProgress },
                contentScale = ContentScale.Fit,
                modifier = Modifier
                    .fillMaxSize()
                    .graphicsLayer {
                        renderEffect = RenderEffect.createBlurEffect(
                            38f, 38f, Shader.TileMode.CLAMP
                        ).asComposeRenderEffect()
                        alpha = 0.70f * glowPulse
                        scaleX = 1.10f
                        scaleY = 1.10f
                    }
            )

            // Layer 2: Focused bright neon glow rimming the body
            LottieAnimation(
                composition = composition,
                progress = { animProgress },
                contentScale = ContentScale.Fit,
                modifier = Modifier
                    .fillMaxSize()
                    .graphicsLayer {
                        renderEffect = RenderEffect.createBlurEffect(
                            16f, 16f, Shader.TileMode.CLAMP
                        ).asComposeRenderEffect()
                        alpha = 0.90f * glowPulse
                        scaleX = 1.04f
                        scaleY = 1.04f
                    }
            )
        }

        // Layer 3: Crisp primary foreground animation
        LottieAnimation(
            composition = composition,
            progress = { animProgress },
            contentScale = ContentScale.Fit,
            modifier = Modifier.fillMaxSize()
        )
    }
}

@Composable
fun GlowingFishLoadingOverlay(
    visible: Boolean,
    text: String? = "Cargando..."
) {
    AnimatedVisibility(
        visible = visible,
        enter = fadeIn(),
        exit = fadeOut()
    ) {
        Dialog(
            onDismissRequest = { /* Non-dismissible while loading */ },
            properties = DialogProperties(
                usePlatformDefaultWidth = false,
                dismissOnBackPress = false,
                dismissOnClickOutside = false
            )
        ) {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .background(MaterialTheme.colorScheme.background),
                contentAlignment = Alignment.Center
            ) {
                Column(
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.Center,
                    modifier = Modifier.padding(24.dp)
                ) {
                    GlowingFishLoader(size = 170.dp, showNativeGlow = true)
                    if (!text.isNullOrBlank()) {
                        Spacer(modifier = Modifier.height(16.dp))
                        Text(
                            text = text,
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.Bold,
                            color = MaterialTheme.colorScheme.primary
                        )
                    }
                }
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun PullToRefreshFishBox(
    isRefreshing: Boolean,
    onRefresh: () -> Unit,
    modifier: Modifier = Modifier,
    content: @Composable () -> Unit
) {
    val state = rememberPullToRefreshState()
    
    PullToRefreshBox(
        isRefreshing = isRefreshing,
        onRefresh = onRefresh,
        state = state,
        modifier = modifier,
        indicator = {}
    ) {
        val pullFraction = if (isRefreshing) 1f else state.distanceFraction.coerceIn(0f, 1.2f)
        val targetHeight = if (isRefreshing) {
            105.dp
        } else if (pullFraction > 0.05f) {
            (pullFraction * 90).dp
        } else {
            0.dp
        }

        val animatedHeight by animateDpAsState(
            targetValue = targetHeight,
            animationSpec = spring(dampingRatio = Spring.DampingRatioMediumBouncy),
            label = "pullToRefreshHeight"
        )

        Column(modifier = Modifier.fillMaxSize()) {
            if (animatedHeight > 0.dp) {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(animatedHeight)
                        .clipToBounds(),
                    contentAlignment = Alignment.Center
                ) {
                    val fishSize = (60 + (pullFraction.coerceIn(0f, 1f) * 20)).dp
                    GlowingFishLoader(size = fishSize, showNativeGlow = true)
                }
            }
            Box(
                modifier = Modifier
                    .weight(1f)
                    .fillMaxWidth()
            ) {
                content()
            }
        }
    }
}
