package com.example.ui.components

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.VerifiedUser
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.ui.theme.JetBrainsMonoFontFamily
import com.example.ui.theme.LocalAppColors
import com.example.util.AppLanguage
import com.example.util.Localization
import com.example.util.rememberIsReducedMotion
import kotlinx.coroutines.delay

/**
 * Quick ~1-second Pilot Clearance HUD welcome moment played right after Google Sign-In succeeds
 * before unlocking the authenticated UnLag Cockpit. Tap anywhere to skip immediately.
 */
@Composable
fun PilotClearanceHud(
    displayName: String,
    email: String,
    appLanguage: AppLanguage = AppLanguage.ENGLISH,
    onComplete: () -> Unit,
    modifier: Modifier = Modifier
) {
    val colors = LocalAppColors.current
    val isReducedMotion = rememberIsReducedMotion()
    val sweepProgress = remember { Animatable(if (isReducedMotion) 1f else 0f) }

    LaunchedEffect(isReducedMotion) {
        if (isReducedMotion) {
            delay(250L)
        } else {
            sweepProgress.animateTo(
                targetValue = 1f,
                animationSpec = tween(durationMillis = 720, easing = FastOutSlowInEasing)
            )
            delay(280L)
        }
        onComplete()
    }

    val pilotLabel = displayName.ifBlank { email.substringBefore("@") }.ifBlank { "PILOT" }

    Box(
        modifier = modifier
            .testTag("pilot_clearance_hud")
            .fillMaxSize()
            .background(colors.bg)
            .windowInsetsPadding(WindowInsets.safeDrawing)
            .clickable(onClick = onComplete)
            .padding(horizontal = 24.dp),
        contentAlignment = Alignment.Center
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .widthIn(max = 420.dp)
                .graphicsLayer {
                    val p = sweepProgress.value
                    alpha = (0.35f + p * 0.65f).coerceIn(0f, 1f)
                    scaleX = 0.94f + p * 0.06f
                    scaleY = 0.94f + p * 0.06f
                }
                .clip(RoundedCornerShape(20.dp))
                .background(colors.surfaceElevated)
                .border(1.5.dp, colors.accentLime.copy(alpha = 0.85f), RoundedCornerShape(20.dp))
                .padding(horizontal = 22.dp, vertical = 26.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Box(
                modifier = Modifier
                    .size(56.dp)
                    .clip(CircleShape)
                    .background(colors.accentLime.copy(alpha = 0.16f))
                    .border(1.5.dp, colors.accentLime, CircleShape),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = Icons.Default.VerifiedUser,
                    contentDescription = null,
                    tint = colors.accentLime,
                    modifier = Modifier.size(30.dp)
                )
            }

            Text(
                text = Localization.t("clearance_granted_badge", appLanguage),
                fontFamily = JetBrainsMonoFontFamily,
                fontSize = 11.sp,
                fontWeight = FontWeight.Black,
                letterSpacing = 1.6.sp,
                color = colors.accentLime
            )

            Text(
                text = Localization.t("clearance_welcome_fmt", appLanguage, pilotLabel),
                style = MaterialTheme.typography.headlineSmall,
                color = colors.text,
                fontWeight = FontWeight.Black,
                textAlign = TextAlign.Center,
                maxLines = 2,
                overflow = TextOverflow.Ellipsis
            )

            // Progress Bar Sweep
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(5.dp)
                    .clip(RoundedCornerShape(3.dp))
                    .background(colors.border.copy(alpha = 0.6f))
            ) {
                Box(
                    modifier = Modifier
                        .fillMaxWidth(sweepProgress.value.coerceIn(0.05f, 1f))
                        .height(5.dp)
                        .clip(RoundedCornerShape(3.dp))
                        .background(
                            Brush.horizontalGradient(
                                listOf(colors.accentCyan, colors.accentLime)
                            )
                        )
                )
            }

            Spacer(modifier = Modifier.height(2.dp))

            Row(
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = Localization.t("clearance_cloud_linked", appLanguage),
                    fontFamily = JetBrainsMonoFontFamily,
                    fontSize = 10.sp,
                    fontWeight = FontWeight.Bold,
                    color = colors.accentCyan
                )
            }
        }
    }
}
