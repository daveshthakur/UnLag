package com.example.ui.components

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.defaultMinSize
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowForward
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import coil.compose.AsyncImage
import coil.request.ImageRequest
import com.example.data.model.Game
import com.example.ui.theme.LocalAppColors
import com.example.util.AppLanguage
import com.example.util.ImageLoaderProvider
import com.example.util.Localization
import com.example.util.accessibleFocusRing
import com.example.util.rememberIsReducedMotion
import com.example.util.rememberSkeletonAlpha
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch

@Composable
fun GameCard(
    game: Game,
    index: Int = 0,
    onClick: () -> Unit,
    appLanguage: AppLanguage = AppLanguage.ENGLISH,
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    val imageLoader = remember(context) { ImageLoaderProvider.get(context) }
    val colors = LocalAppColors.current
    val isReducedMotion = rememberIsReducedMotion()
    val interactionSource = remember { MutableInteractionSource() }
    val isPressed by interactionSource.collectIsPressedAsState()
    var imageLoaded by remember(game.id) { mutableStateOf(false) }
    var imageFailed by remember(game.id) { mutableStateOf(false) }

    val steamHeaderRatio = 460f / 215f

    val cardAlpha = remember(game.id) { Animatable(if (isReducedMotion) 1f else 0f) }
    val cardSlide = remember(game.id) { Animatable(if (isReducedMotion) 0f else 14f) }

    LaunchedEffect(game.id, isReducedMotion) {
        if (!isReducedMotion) {
            val staggerDelay = if (index < 8) (index * 18L) else 0L
            if (staggerDelay > 0L) delay(staggerDelay)
            launch { cardAlpha.animateTo(1f, animationSpec = tween(durationMillis = 170, easing = FastOutSlowInEasing)) }
            launch { cardSlide.animateTo(0f, animationSpec = tween(durationMillis = 170, easing = FastOutSlowInEasing)) }
        } else {
            cardAlpha.snapTo(1f)
            cardSlide.snapTo(0f)
        }
    }

    val scale by animateFloatAsState(
        targetValue = if (isPressed && !isReducedMotion) 0.97f else 1.0f,
        animationSpec = tween(durationMillis = 110, easing = FastOutSlowInEasing),
        label = "card_scale"
    )

    val initials = remember(game.name) {
        game.name.split(" ")
            .filter { it.isNotBlank() }
            .take(2)
            .map { it.first().uppercase() }
            .joinToString("")
    }

    val (badgeText, badgeColor) = remember(game.patchAlert, game.trending, game.presets, appLanguage, colors) {
        if (game.patchAlert != null) {
            Localization.t("card_patch", appLanguage) to colors.accentLime
        } else if (game.trending) {
            Localization.t("card_trending", appLanguage) to colors.accentCyan
        } else {
            val conf = game.presets.firstOrNull()?.confidence?.lowercase() ?: "estimated"
            when (conf) {
                "community" -> Localization.t("card_community", appLanguage) to colors.confCommunity
                "tested" -> Localization.t("card_tested", appLanguage) to colors.confTested
                else -> Localization.t("card_estimated", appLanguage) to colors.confEstimated
            }
        }
    }

    Box(
        modifier = modifier
            .testTag("game_card_${game.id}")
            .graphicsLayer {
                scaleX = scale
                scaleY = scale
                alpha = cardAlpha.value
                translationY = cardSlide.value
            }
            .clip(RoundedCornerShape(14.dp))
            .background(
                Brush.verticalGradient(
                    listOf(colors.surfaceElevated, colors.surface)
                )
            )
            .border(
                1.2.dp,
                if (isPressed) colors.accentLime else colors.border,
                RoundedCornerShape(14.dp)
            )
            .accessibleFocusRing(colors.focusRing, RoundedCornerShape(14.dp))
            .clickable(
                interactionSource = interactionSource,
                indication = null,
                onClick = onClick
            )
    ) {
        Column(modifier = Modifier.fillMaxWidth()) {
            // Artwork with cleanly overlaid HUD status pill
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .aspectRatio(steamHeaderRatio)
                    .clip(RoundedCornerShape(topStart = 13.dp, topEnd = 13.dp))
                    .background(colors.surfaceElevated)
            ) {
                if (!imageLoaded && !imageFailed) {
                    val skeletonAlpha = rememberSkeletonAlpha(isReducedMotion)
                    Box(
                        modifier = Modifier
                            .fillMaxSize()
                            .background(colors.surfaceElevated.copy(alpha = skeletonAlpha))
                    )
                }

                if (!imageFailed && game.imageUrl.isNotBlank()) {
                    AsyncImage(
                        model = ImageRequest.Builder(context)
                            .data(game.imageUrl)
                            .crossfade(!isReducedMotion)
                            .build(),
                        imageLoader = imageLoader,
                        contentDescription = "${game.name} cover",
                        contentScale = ContentScale.Crop,
                        modifier = Modifier.fillMaxSize(),
                        onSuccess = { imageLoaded = true },
                        onError = { imageFailed = true }
                    )

                    Box(
                        modifier = Modifier
                            .fillMaxSize()
                            .background(
                                Brush.verticalGradient(
                                    colors = listOf(
                                        Color.Transparent,
                                        Color.Transparent,
                                        colors.surface.copy(alpha = 0.72f),
                                        colors.surface
                                    )
                                )
                            )
                    )
                }

                if (imageFailed || game.imageUrl.isBlank()) {
                    Box(
                        modifier = Modifier
                            .fillMaxSize()
                            .background(
                                Brush.radialGradient(
                                    colors = listOf(colors.surfaceElevated, colors.surface)
                                )
                            ),
                        contentAlignment = Alignment.Center
                    ) {
                        Column(
                            horizontalAlignment = Alignment.CenterHorizontally,
                            verticalArrangement = Arrangement.Center
                        ) {
                            Text(
                                text = initials,
                                style = MaterialTheme.typography.titleLarge,
                                color = colors.accentLime,
                                fontWeight = FontWeight.Black,
                                fontSize = 22.sp
                            )
                            Text(
                                text = Localization.t("card_loadout_tag", appLanguage),
                                style = MaterialTheme.typography.labelSmall,
                                color = colors.accentCyan.copy(alpha = 0.8f),
                                fontSize = 8.sp,
                                fontWeight = FontWeight.Bold,
                                letterSpacing = 1.sp
                            )
                        }
                    }
                }

                // Floating HUD status pill on top-right of banner
                Box(
                    modifier = Modifier
                        .align(Alignment.TopEnd)
                        .padding(7.dp)
                        .clip(RoundedCornerShape(5.dp))
                        .background(colors.bg.copy(alpha = 0.85f))
                        .border(0.9.dp, badgeColor.copy(alpha = 0.85f), RoundedCornerShape(5.dp))
                        .padding(horizontal = 6.dp, vertical = 2.dp)
                ) {
                    Text(
                        text = badgeText,
                        style = MaterialTheme.typography.labelSmall,
                        color = badgeColor,
                        fontSize = 8.5.sp,
                        fontWeight = FontWeight.Black,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
            }

            // Spacious, clean card footer (grows cleanly on large font scale while keeping grid rows uniform)
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .defaultMinSize(minHeight = 76.dp)
                    .padding(horizontal = 11.dp, vertical = 8.dp),
                verticalArrangement = Arrangement.SpaceBetween
            ) {
                Text(
                    text = game.name,
                    style = MaterialTheme.typography.bodyMedium,
                    color = colors.text,
                    fontWeight = FontWeight.Bold,
                    fontSize = 13.5.sp,
                    minLines = 2,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis,
                    lineHeight = 17.sp
                )

                Spacer(modifier = Modifier.height(6.dp))

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = "${game.genre} · PC",
                        style = MaterialTheme.typography.labelSmall,
                        color = colors.textMuted,
                        fontSize = 10.sp,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.weight(1f)
                    )

                    Spacer(modifier = Modifier.width(6.dp))

                    Icon(
                        imageVector = Icons.AutoMirrored.Filled.ArrowForward,
                        contentDescription = "Tune ${game.name}",
                        tint = colors.accentLime,
                        modifier = Modifier.size(13.dp)
                    )
                }
            }
        }
    }
}

@Composable
fun GameCardSkeleton(modifier: Modifier = Modifier) {
    val colors = LocalAppColors.current
    val skeletonAlpha = rememberSkeletonAlpha()
    val steamHeaderRatio = 460f / 215f

    Box(
        modifier = modifier
            .testTag("game_card_skeleton")
            .clip(RoundedCornerShape(14.dp))
            .background(colors.surface)
            .border(1.dp, colors.border.copy(alpha = 0.7f), RoundedCornerShape(14.dp))
    ) {
        Column(modifier = Modifier.fillMaxWidth()) {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .aspectRatio(steamHeaderRatio)
                    .clip(RoundedCornerShape(topStart = 13.dp, topEnd = 13.dp))
                    .background(colors.surfaceElevated.copy(alpha = skeletonAlpha))
            )
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .defaultMinSize(minHeight = 76.dp)
                    .padding(horizontal = 11.dp, vertical = 10.dp),
                verticalArrangement = Arrangement.SpaceBetween
            ) {
                Box(
                    modifier = Modifier
                        .fillMaxWidth(0.78f)
                        .height(14.dp)
                        .clip(RoundedCornerShape(4.dp))
                        .background(colors.surfaceElevated.copy(alpha = skeletonAlpha))
                )
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Box(
                        modifier = Modifier
                            .width(72.dp)
                            .height(10.dp)
                            .clip(RoundedCornerShape(4.dp))
                            .background(colors.surfaceElevated.copy(alpha = skeletonAlpha))
                    )
                    Spacer(modifier = Modifier.width(8.dp))
                    Box(
                        modifier = Modifier
                            .size(14.dp)
                            .clip(RoundedCornerShape(4.dp))
                            .background(colors.surfaceElevated.copy(alpha = skeletonAlpha))
                    )
                }
            }
        }
    }
}
