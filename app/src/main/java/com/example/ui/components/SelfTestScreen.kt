package com.example.ui.components

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.defaultMinSize
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.BugReport
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.ContentCopy
import androidx.compose.material.icons.filled.Error
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.Verified
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.selftest.SelfTestCheckResult
import com.example.selftest.SelfTestRunner
import com.example.selftest.SelfTestSuiteReport
import com.example.ui.theme.LocalAppColors
import com.example.util.AppLanguage
import com.example.util.Localization
import com.example.util.ResponsiveLayout
import com.example.util.accessibleFocusRing

/**
 * Hidden #selftest page reachable exclusively by typing `#selftest` in the Search bar
 * or launching via the `unlag://selftest` deep link.
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun SelfTestScreen(
    diagnosticsCount: Int,
    appLanguage: AppLanguage = AppLanguage.ENGLISH,
    onCopyReport: (String) -> Unit,
    onOpenDiagnostics: () -> Unit,
    onBack: () -> Unit,
    modifier: Modifier = Modifier
) {
    BackHandler(onBack = onBack)

    val colors = LocalAppColors.current
    val context = LocalContext.current
    var runTrigger by remember { mutableIntStateOf(0) }
    var isRunning by remember { mutableStateOf(true) }
    var report by remember { mutableStateOf<SelfTestSuiteReport?>(null) }

    LaunchedEffect(runTrigger) {
        isRunning = true
        report = SelfTestRunner.runAll(context)
        isRunning = false
    }

    Scaffold(
        modifier = modifier
            .testTag("selftest_screen")
            .fillMaxSize(),
        contentWindowInsets = WindowInsets.safeDrawing,
        containerColor = colors.bg,
        topBar = {
            TopAppBar(
                title = {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Default.Verified,
                            contentDescription = null,
                            tint = colors.accentLime,
                            modifier = Modifier.size(20.dp)
                        )
                        Text(
                            text = Localization.t("selftest_title", appLanguage),
                            style = MaterialTheme.typography.titleMedium,
                            color = colors.text,
                            fontWeight = FontWeight.Bold
                        )
                    }
                },
                navigationIcon = {
                    IconButton(
                        onClick = onBack,
                        modifier = Modifier
                            .testTag("selftest_back_button")
                            .defaultMinSize(minWidth = 48.dp, minHeight = 48.dp)
                            .accessibleFocusRing(colors.focusRing, CircleShape)
                    ) {
                        Icon(
                            imageVector = Icons.AutoMirrored.Filled.ArrowBack,
                            contentDescription = Localization.t("back_to_games", appLanguage),
                            tint = colors.accentCyan
                        )
                    }
                },
                colors = TopAppBarDefaults.topAppBarColors(containerColor = colors.bg)
            )
        }
    ) { innerPadding ->
        Box(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding),
            contentAlignment = Alignment.TopCenter
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .widthIn(max = ResponsiveLayout.MaxDetailWidth)
                    .verticalScroll(rememberScrollState())
                    .padding(horizontal = 16.dp, vertical = 12.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                val activeReport = report

                // Summary Banner
                Box(
                    modifier = Modifier
                        .testTag("selftest_summary_card")
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(14.dp))
                        .background(colors.surface)
                        .border(
                            1.2.dp,
                            when {
                                isRunning -> colors.accentCyan.copy(alpha = 0.6f)
                                activeReport?.allPassed == true -> colors.accentLime
                                else -> colors.dangerCoral
                            },
                            RoundedCornerShape(14.dp)
                        )
                        .padding(14.dp)
                ) {
                    if (isRunning) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(12.dp)
                        ) {
                            CircularProgressIndicator(
                                color = colors.accentLime,
                                strokeWidth = 2.5.dp,
                                modifier = Modifier.size(20.dp)
                            )
                            Text(
                                text = Localization.t("selftest_running", appLanguage),
                                style = MaterialTheme.typography.bodyMedium,
                                color = colors.text,
                                fontWeight = FontWeight.SemiBold
                            )
                        }
                    } else if (activeReport != null) {
                        Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                            Text(
                                text = if (activeReport.allPassed) {
                                    Localization.t("selftest_all_passed", appLanguage, activeReport.passedCount, activeReport.checks.size)
                                } else {
                                    Localization.t("selftest_some_failed", appLanguage, activeReport.passedCount, activeReport.checks.size)
                                },
                                style = MaterialTheme.typography.titleMedium,
                                color = if (activeReport.allPassed) colors.accentLime else colors.dangerCoral,
                                fontWeight = FontWeight.Black
                            )
                            Text(
                                text = Localization.t("selftest_duration_fmt", appLanguage, activeReport.totalDurationMs),
                                style = MaterialTheme.typography.bodySmall,
                                color = colors.textMuted,
                                fontSize = 12.sp
                            )
                        }
                    }
                }

                // Action Row: Re-run + Copy + Open Diagnostics
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Button(
                        onClick = { runTrigger += 1 },
                        enabled = !isRunning,
                        modifier = Modifier
                            .testTag("selftest_rerun_button")
                            .weight(1f)
                            .defaultMinSize(minHeight = 48.dp)
                            .accessibleFocusRing(colors.focusRing, RoundedCornerShape(10.dp)),
                        colors = ButtonDefaults.buttonColors(
                            containerColor = colors.accentLime,
                            contentColor = colors.onAccent
                        ),
                        shape = RoundedCornerShape(10.dp)
                    ) {
                        Icon(Icons.Default.Refresh, contentDescription = null, modifier = Modifier.size(16.dp))
                        Spacer(modifier = Modifier.width(6.dp))
                        Text(
                            text = Localization.t("selftest_rerun_btn", appLanguage),
                            fontWeight = FontWeight.Bold,
                            fontSize = 12.sp
                        )
                    }

                    OutlinedButton(
                        onClick = { activeReport?.let { onCopyReport(it.toCopyableText()) } },
                        enabled = !isRunning && activeReport != null,
                        modifier = Modifier
                            .testTag("selftest_copy_button")
                            .defaultMinSize(minHeight = 48.dp)
                            .accessibleFocusRing(colors.focusRing, RoundedCornerShape(10.dp)),
                        border = ButtonDefaults.outlinedButtonBorder(enabled = true).copy(
                            brush = SolidColor(colors.accentCyan)
                        ),
                        shape = RoundedCornerShape(10.dp)
                    ) {
                        Icon(Icons.Default.ContentCopy, contentDescription = null, tint = colors.accentCyan, modifier = Modifier.size(16.dp))
                        Spacer(modifier = Modifier.width(4.dp))
                        Text(
                            text = Localization.t("copy_short_btn", appLanguage),
                            color = colors.accentCyan,
                            fontWeight = FontWeight.Bold,
                            fontSize = 12.sp
                        )
                    }
                }

                // Shortcut to Local Diagnostics Sheet
                OutlinedButton(
                    onClick = onOpenDiagnostics,
                    modifier = Modifier
                        .testTag("selftest_open_diagnostics_button")
                        .fillMaxWidth()
                        .defaultMinSize(minHeight = 48.dp)
                        .accessibleFocusRing(colors.focusRing, RoundedCornerShape(10.dp)),
                    border = ButtonDefaults.outlinedButtonBorder(enabled = true).copy(
                        brush = SolidColor(colors.border)
                    ),
                    shape = RoundedCornerShape(10.dp)
                ) {
                    Icon(Icons.Default.BugReport, contentDescription = null, tint = colors.accentCyan, modifier = Modifier.size(16.dp))
                    Spacer(modifier = Modifier.width(6.dp))
                    Text(
                        text = Localization.t("selftest_open_diagnostics_btn", appLanguage, diagnosticsCount),
                        color = colors.text,
                        fontWeight = FontWeight.SemiBold,
                        fontSize = 12.sp
                    )
                }

                // Individual Check Cards
                activeReport?.checks?.forEach { check ->
                    SelfTestCheckCard(check = check)
                }
            }
        }
    }
}

@Composable
private fun SelfTestCheckCard(check: SelfTestCheckResult) {
    val colors = LocalAppColors.current
    val statusColor = if (check.passed) colors.accentLime else colors.dangerCoral

    Column(
        modifier = Modifier
            .testTag("selftest_check_${check.id}")
            .fillMaxWidth()
            .clip(RoundedCornerShape(12.dp))
            .background(colors.surface)
            .border(1.dp, statusColor.copy(alpha = 0.55f), RoundedCornerShape(12.dp))
            .padding(14.dp),
        verticalArrangement = Arrangement.spacedBy(6.dp)
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Row(
                modifier = Modifier
                    .weight(1f)
                    .padding(end = 8.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Icon(
                    imageVector = if (check.passed) Icons.Default.CheckCircle else Icons.Default.Error,
                    contentDescription = if (check.passed) "Pass" else "Fail",
                    tint = statusColor,
                    modifier = Modifier.size(18.dp)
                )
                Text(
                    text = check.title,
                    style = MaterialTheme.typography.labelLarge,
                    color = colors.text,
                    fontWeight = FontWeight.Bold
                )
            }

            Box(
                modifier = Modifier
                    .clip(RoundedCornerShape(6.dp))
                    .background(statusColor.copy(alpha = 0.16f))
                    .border(0.8.dp, statusColor, RoundedCornerShape(6.dp))
                    .padding(horizontal = 8.dp, vertical = 3.dp)
            ) {
                Text(
                    text = if (check.passed) "PASS · ${check.durationMs}ms" else "FAIL · ${check.durationMs}ms",
                    style = MaterialTheme.typography.labelSmall,
                    color = statusColor,
                    fontWeight = FontWeight.Black,
                    fontSize = 10.sp
                )
            }
        }

        Text(
            text = check.summary,
            style = MaterialTheme.typography.bodySmall,
            color = colors.textSecondary,
            fontSize = 12.sp,
            lineHeight = 17.sp
        )

        if (check.details.isNotEmpty()) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(8.dp))
                    .background(colors.surfaceElevated)
                    .padding(8.dp),
                verticalArrangement = Arrangement.spacedBy(4.dp)
            ) {
                check.details.forEach { detail ->
                    Text(
                        text = "• $detail",
                        style = MaterialTheme.typography.bodySmall,
                        color = colors.dangerCoral,
                        fontSize = 11.sp
                    )
                }
            }
        }
    }
}
