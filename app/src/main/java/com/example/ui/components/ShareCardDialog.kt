package com.example.ui.components

import android.content.ContentValues
import android.content.Context
import android.content.Intent
import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.LinearGradient
import android.graphics.Paint
import android.graphics.Path
import android.graphics.Rect
import android.graphics.RectF
import android.graphics.Shader
import android.graphics.drawable.BitmapDrawable
import android.net.Uri
import android.os.Build
import android.os.Environment
import android.provider.MediaStore
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.defaultMinSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Download
import androidx.compose.material.icons.filled.Share
import androidx.compose.material3.BasicAlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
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
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.core.content.FileProvider
import coil.request.ImageRequest
import coil.request.SuccessResult
import com.example.data.model.Game
import com.example.data.model.RecommendedPresetResult
import com.example.data.model.UserPcConfig
import com.example.engine.RigRank
import com.example.ui.theme.LocalAppColors
import com.example.util.AppLanguage
import com.example.util.ImageLoaderProvider
import com.example.util.Localization
import com.example.util.ResponsiveLayout
import com.example.util.accessibleFocusRing
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.io.File
import java.io.FileOutputStream

object ShareCardHelper {
    /**
     * Generates a clean 720x960 bitmap card with game cover art (if loaded) or
     * a dark gradient + game initials fallback, GPU, rig rank, loadout summary,
     * and the "Tuned with UnLag" watermark with zero personal info.
     */
    fun generateCardBitmap(
        context: Context,
        game: Game,
        pc: UserPcConfig,
        preset: RecommendedPresetResult,
        rank: RigRank,
        coverBitmap: Bitmap? = null
    ): Bitmap {
        val width = 720
        val height = 960
        val bitmap = Bitmap.createBitmap(width, height, Bitmap.Config.ARGB_8888)
        val canvas = Canvas(bitmap)

        // Background dark blue
        val bgPaint = Paint().apply {
            color = android.graphics.Color.parseColor("#040814")
            isAntiAlias = true
        }
        canvas.drawRect(0f, 0f, width.toFloat(), height.toFloat(), bgPaint)

        // Inner Card Container
        val cardPaint = Paint().apply {
            color = android.graphics.Color.parseColor("#091326")
            isAntiAlias = true
        }
        val cardRect = RectF(36f, 36f, (width - 36).toFloat(), (height - 36).toFloat())
        canvas.drawRoundRect(cardRect, 32f, 32f, cardPaint)

        // Border highlight
        val borderPaint = Paint().apply {
            color = android.graphics.Color.parseColor("#1E3A70")
            style = Paint.Style.STROKE
            strokeWidth = 3f
            isAntiAlias = true
        }
        canvas.drawRoundRect(cardRect, 32f, 32f, borderPaint)

        // Top Banner Header (Cover image with scrim, OR gradient + initials fallback)
        val bannerRect = RectF(36f, 36f, (width - 36).toFloat(), 252f)
        val bannerPath = Path().apply {
            addRoundRect(
                bannerRect,
                floatArrayOf(32f, 32f, 32f, 32f, 0f, 0f, 0f, 0f),
                Path.Direction.CW
            )
        }

        canvas.save()
        canvas.clipPath(bannerPath)

        val gradientPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            shader = LinearGradient(
                bannerRect.left,
                bannerRect.top,
                bannerRect.right,
                bannerRect.bottom,
                intArrayOf(
                    android.graphics.Color.parseColor("#10254D"),
                    android.graphics.Color.parseColor("#0B1A38"),
                    android.graphics.Color.parseColor("#163859")
                ),
                null,
                Shader.TileMode.CLAMP
            )
        }
        canvas.drawRect(bannerRect, gradientPaint)

        if (coverBitmap != null && !coverBitmap.isRecycled) {
            val targetRatio = bannerRect.width() / bannerRect.height()
            val srcWidth = coverBitmap.width
            val srcHeight = coverBitmap.height
            val srcRatio = srcWidth.toFloat() / srcHeight.toFloat()
            val srcRect = if (srcRatio > targetRatio) {
                val cropW = (srcHeight * targetRatio).toInt()
                val left = ((srcWidth - cropW) / 2).coerceAtLeast(0)
                Rect(left, 0, left + cropW, srcHeight)
            } else {
                val cropH = (srcWidth / targetRatio).toInt()
                val top = ((srcHeight - cropH) / 2).coerceAtLeast(0)
                Rect(0, top, srcWidth, top + cropH)
            }
            canvas.drawBitmap(coverBitmap, srcRect, bannerRect, Paint(Paint.FILTER_BITMAP_FLAG))

            // Dark bottom scrim so banner transitions smoothly into card body
            val scrimPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                shader = LinearGradient(
                    0f,
                    bannerRect.top,
                    0f,
                    bannerRect.bottom,
                    android.graphics.Color.parseColor("#1A091326"),
                    android.graphics.Color.parseColor("#CC091326"),
                    Shader.TileMode.CLAMP
                )
            }
            canvas.drawRect(bannerRect, scrimPaint)
        } else {
            val initials = game.name.split(" ")
                .filter { it.isNotBlank() }
                .take(2)
                .map { it.first().uppercase() }
                .joinToString("")
            val initialsPaint = Paint().apply {
                color = android.graphics.Color.parseColor("#B6FF00")
                textSize = 76f
                textAlign = Paint.Align.CENTER
                isFakeBoldText = true
                isAntiAlias = true
            }
            canvas.drawText(initials.ifBlank { "UL" }, (width / 2).toFloat(), 168f, initialsPaint)
        }

        canvas.restore()

        // Game Title
        val titlePaint = Paint().apply {
            color = android.graphics.Color.parseColor("#FFFFFF")
            textSize = 34f
            textAlign = Paint.Align.LEFT
            isFakeBoldText = true
            isAntiAlias = true
        }
        canvas.drawText(game.name.take(30), 64f, 310f, titlePaint)

        // Game Genre & Mode
        val genrePaint = Paint().apply {
            color = android.graphics.Color.parseColor("#CBD5E1")
            textSize = 22f
            textAlign = Paint.Align.LEFT
            isAntiAlias = true
        }
        canvas.drawText("${game.genre} · Tuned Settings", 64f, 344f, genrePaint)

        // Rig Details Box
        val rigBoxPaint = Paint().apply {
            color = android.graphics.Color.parseColor("#102042")
            isAntiAlias = true
        }
        val rigRect = RectF(64f, 378f, (width - 64).toFloat(), 488f)
        canvas.drawRoundRect(rigRect, 18f, 18f, rigBoxPaint)

        val rigTextPaint = Paint().apply {
            color = android.graphics.Color.parseColor("#38BDF8")
            textSize = 24f
            isFakeBoldText = true
            isAntiAlias = true
        }
        canvas.drawText("GPU: ${pc.gpuModel}", 84f, 424f, rigTextPaint)

        val rankBadgePaint = Paint().apply {
            color = rank.hexColor.toInt()
            textSize = 22f
            isFakeBoldText = true
            isAntiAlias = true
        }
        canvas.drawText("RIG RANK: ${rank.title.uppercase()} (${pc.resolution} @ ${pc.targetFps} FPS)", 84f, 462f, rankBadgePaint)

        // Performance & Loadout Summary
        val summaryTitlePaint = Paint().apply {
            color = android.graphics.Color.parseColor("#B6FF00")
            textSize = 22f
            isFakeBoldText = true
            isAntiAlias = true
        }
        canvas.drawText("OPTIMIZED LOADOUT", 64f, 536f, summaryTitlePaint)

        val bodyTextPaint = Paint().apply {
            color = android.graphics.Color.parseColor("#FFFFFF")
            textSize = 22f
            isAntiAlias = true
        }
        canvas.drawText("• Base Preset: ${preset.basePresetTierName.uppercase()}", 64f, 576f, bodyTextPaint)
        canvas.drawText("• Expected FPS: ${preset.expectedFpsRange}", 64f, 616f, bodyTextPaint)
        val upscalerLine = if (preset.hasInGameUpscaler) {
            "• Upscaler: ${preset.upscalerRecommendation}"
        } else {
            "• Rendering: Native (No in-game upscaler)"
        }
        canvas.drawText(upscalerLine, 64f, 656f, bodyTextPaint)
        canvas.drawText("• Est. Gain: ${preset.estimatedTotalFpsBoost}", 64f, 696f, bodyTextPaint)

        // Divider
        val divPaint = Paint().apply {
            color = android.graphics.Color.parseColor("#1E3A70")
            strokeWidth = 2f
        }
        canvas.drawLine(64f, 742f, (width - 64).toFloat(), 742f, divPaint)

        // Honest Note
        val notePaint = Paint().apply {
            color = android.graphics.Color.parseColor("#F1F5F9")
            textSize = 17f
            isAntiAlias = true
        }
        canvas.drawText("Settings are estimates based on PC hardware rule engine.", 64f, 780f, notePaint)
        canvas.drawText("Results vary by system and drivers.", 64f, 808f, notePaint)

        // Watermark with UnLag Logo Mark: "Tuned with UnLag"
        val watermarkPaint = Paint().apply {
            color = android.graphics.Color.parseColor("#B6FF00")
            textSize = 22f
            textAlign = Paint.Align.CENTER
            isFakeBoldText = true
            isAntiAlias = true
        }
        try {
            val rawLogo = android.graphics.BitmapFactory.decodeResource(
                context.resources,
                com.example.R.drawable.unlag_logo_launcher
            )
            if (rawLogo != null) {
                val badgeSize = 44
                val scaledLogo = Bitmap.createScaledBitmap(rawLogo, badgeSize, badgeSize, true)
                val roundedLogo = Bitmap.createBitmap(badgeSize, badgeSize, Bitmap.Config.ARGB_8888)
                val badgeCanvas = Canvas(roundedLogo)
                val clipPath = Path().apply {
                    addRoundRect(
                        RectF(0f, 0f, badgeSize.toFloat(), badgeSize.toFloat()),
                        10f,
                        10f,
                        Path.Direction.CW
                    )
                }
                badgeCanvas.clipPath(clipPath)
                badgeCanvas.drawBitmap(scaledLogo, 0f, 0f, Paint(Paint.ANTI_ALIAS_FLAG))

                val textWidth = watermarkPaint.measureText("Tuned with UnLag")
                val totalWidth = badgeSize + 12f + textWidth
                val startX = (width - totalWidth) / 2f
                val markTop = 877f - (badgeSize * 0.72f)
                canvas.drawBitmap(roundedLogo, startX, markTop, Paint(Paint.ANTI_ALIAS_FLAG))
                watermarkPaint.textAlign = Paint.Align.LEFT
                canvas.drawText("Tuned with UnLag", startX + badgeSize + 12f, 885f, watermarkPaint)
            } else {
                canvas.drawText("Tuned with UnLag", (width / 2).toFloat(), 885f, watermarkPaint)
            }
        } catch (_: Exception) {
            canvas.drawText("Tuned with UnLag", (width / 2).toFloat(), 885f, watermarkPaint)
        }

        return bitmap
    }

    fun shareBitmap(context: Context, bitmap: Bitmap, gameName: String) {
        try {
            val cachePath = File(context.cacheDir, "images")
            cachePath.mkdirs()
            val file = File(cachePath, "unlag_loadout.png")
            FileOutputStream(file).use { stream ->
                bitmap.compress(Bitmap.CompressFormat.PNG, 100, stream)
            }

            val contentUri: Uri = FileProvider.getUriForFile(
                context,
                "${context.packageName}.fileprovider",
                file
            )

            val shareIntent = Intent(Intent.ACTION_SEND).apply {
                type = "image/png"
                putExtra(Intent.EXTRA_STREAM, contentUri)
                putExtra(Intent.EXTRA_SUBJECT, "UnLag Settings for $gameName")
                putExtra(Intent.EXTRA_TEXT, "Optimized my graphics loadout for $gameName with UnLag! #UnLag #PCGaming")
                addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
            }
            context.startActivity(Intent.createChooser(shareIntent, "Share UnLag Loadout"))
        } catch (_: Exception) {
            val plainIntent = Intent(Intent.ACTION_SEND).apply {
                type = "text/plain"
                putExtra(
                    Intent.EXTRA_TEXT,
                    "Optimized my graphics loadout for $gameName with UnLag! Check out UnLag for PC graphics settings."
                )
            }
            context.startActivity(Intent.createChooser(plainIntent, "Share UnLag Loadout"))
        }
    }

    /**
     * Download fallback saving PNG to Pictures/UnLag via MediaStore (zero extra storage permissions needed).
     */
    fun saveBitmapToGallery(context: Context, bitmap: Bitmap, gameName: String): Boolean {
        val safeName = gameName.lowercase().replace(Regex("[^a-z0-9]+"), "_").trim('_').ifBlank { "game" }
        val fileName = "unlag_${safeName}_${System.currentTimeMillis()}.png"
        return try {
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
                val values = ContentValues().apply {
                    put(MediaStore.Images.Media.DISPLAY_NAME, fileName)
                    put(MediaStore.Images.Media.MIME_TYPE, "image/png")
                    put(MediaStore.Images.Media.RELATIVE_PATH, "${Environment.DIRECTORY_PICTURES}/UnLag")
                    put(MediaStore.Images.Media.IS_PENDING, 1)
                }
                val uri = context.contentResolver.insert(MediaStore.Images.Media.EXTERNAL_CONTENT_URI, values)
                    ?: return false
                context.contentResolver.openOutputStream(uri)?.use { out ->
                    bitmap.compress(Bitmap.CompressFormat.PNG, 100, out)
                } ?: return false
                values.clear()
                values.put(MediaStore.Images.Media.IS_PENDING, 0)
                context.contentResolver.update(uri, values, null, null)
                true
            } else {
                val dir = File(context.getExternalFilesDir(Environment.DIRECTORY_PICTURES), "UnLag")
                dir.mkdirs()
                val outFile = File(dir, fileName)
                FileOutputStream(outFile).use { out ->
                    bitmap.compress(Bitmap.CompressFormat.PNG, 100, out)
                }
                true
            }
        } catch (_: Exception) {
            false
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ShareCardDialog(
    game: Game,
    pc: UserPcConfig,
    preset: RecommendedPresetResult,
    rank: RigRank,
    appLanguage: AppLanguage = AppLanguage.ENGLISH,
    onShareOrSaveCompleted: (String?) -> Unit = {},
    onDismiss: () -> Unit
) {
    val context = LocalContext.current
    val colors = LocalAppColors.current
    var coverBitmap by remember(game.imageUrl) { mutableStateOf<Bitmap?>(null) }

    LaunchedEffect(game.imageUrl) {
        if (game.imageUrl.isNotBlank()) {
            coverBitmap = withContext(Dispatchers.IO) {
                try {
                    val loader = ImageLoaderProvider.get(context)
                    val req = ImageRequest.Builder(context)
                        .data(game.imageUrl)
                        .allowHardware(false)
                        .build()
                    val result = loader.execute(req)
                    if (result is SuccessResult) {
                        (result.drawable as? BitmapDrawable)?.bitmap
                    } else {
                        null
                    }
                } catch (_: Exception) {
                    null
                }
            }
        }
    }

    val cardBitmap = remember(game, pc, preset, rank, coverBitmap) {
        ShareCardHelper.generateCardBitmap(context, game, pc, preset, rank, coverBitmap)
    }

    BasicAlertDialog(onDismissRequest = onDismiss) {
        Surface(
            modifier = Modifier
                .fillMaxWidth()
                .widthIn(max = ResponsiveLayout.MaxDialogWidth)
                .clip(RoundedCornerShape(20.dp))
                .border(1.dp, colors.accentCyan.copy(alpha = 0.5f), RoundedCornerShape(20.dp)),
            color = colors.surface
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(20.dp)
                    .verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(14.dp)
            ) {
                // Header
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Default.Share,
                            contentDescription = null,
                            tint = colors.accentCyan,
                            modifier = Modifier.size(20.dp)
                        )
                        Text(
                            text = Localization.t("share_card_title", appLanguage),
                            style = MaterialTheme.typography.titleLarge,
                            color = colors.text,
                            fontWeight = FontWeight.Bold
                        )
                    }

                    IconButton(
                        onClick = onDismiss,
                        modifier = Modifier
                            .size(48.dp)
                            .accessibleFocusRing(colors.focusRing, CircleShape)
                    ) {
                        Icon(
                            imageVector = Icons.Default.Close,
                            contentDescription = Localization.t("close", appLanguage),
                            tint = colors.textMuted
                        )
                    }
                }

                HorizontalDivider(color = colors.border)

                // Bitmap Preview Box
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(12.dp))
                        .border(1.dp, colors.border, RoundedCornerShape(12.dp))
                        .background(colors.surfaceElevated)
                        .padding(8.dp),
                    contentAlignment = Alignment.Center
                ) {
                    Image(
                        bitmap = cardBitmap.asImageBitmap(),
                        contentDescription = "Loadout Card Preview",
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(8.dp))
                    )
                }

                Text(
                    text = Localization.t("share_card_note", appLanguage),
                    style = MaterialTheme.typography.bodySmall,
                    color = colors.textMuted,
                    fontSize = 12.sp,
                    textAlign = TextAlign.Center,
                    modifier = Modifier.fillMaxWidth()
                )

                // Primary Share + Download PNG fallback buttons
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Button(
                        onClick = {
                            ShareCardHelper.shareBitmap(context, cardBitmap, game.name)
                            onShareOrSaveCompleted(null)
                            onDismiss()
                        },
                        modifier = Modifier
                            .testTag("execute_share_card_button")
                            .weight(1.2f)
                            .defaultMinSize(minHeight = 48.dp),
                        colors = ButtonDefaults.buttonColors(
                            containerColor = colors.accentLime,
                            contentColor = colors.onAccent
                        ),
                        shape = RoundedCornerShape(10.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Default.Share,
                            contentDescription = null,
                            modifier = Modifier.size(16.dp)
                        )
                        Spacer(modifier = Modifier.width(6.dp))
                        Text(
                            text = Localization.t("share_card_btn", appLanguage),
                            style = MaterialTheme.typography.bodyMedium,
                            fontWeight = FontWeight.Bold
                        )
                    }

                    OutlinedButton(
                        onClick = {
                            val saved = ShareCardHelper.saveBitmapToGallery(context, cardBitmap, game.name)
                            val msg = if (saved) {
                                Localization.t("saved_png_toast", appLanguage)
                            } else {
                                Localization.t("save_png_error", appLanguage)
                            }
                            onShareOrSaveCompleted(msg)
                            onDismiss()
                        },
                        modifier = Modifier
                            .testTag("save_share_card_button")
                            .weight(1f)
                            .defaultMinSize(minHeight = 48.dp),
                        colors = ButtonDefaults.outlinedButtonColors(
                            containerColor = colors.surfaceElevated,
                            contentColor = colors.accentCyan
                        ),
                        border = ButtonDefaults.outlinedButtonBorder(enabled = true).copy(
                            brush = SolidColor(colors.accentCyan)
                        ),
                        shape = RoundedCornerShape(10.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Default.Download,
                            contentDescription = null,
                            modifier = Modifier.size(16.dp)
                        )
                        Spacer(modifier = Modifier.width(6.dp))
                        Text(
                            text = Localization.t("save_png_btn", appLanguage),
                            style = MaterialTheme.typography.bodyMedium,
                            fontWeight = FontWeight.Bold
                        )
                    }
                }
            }
        }
    }
}
