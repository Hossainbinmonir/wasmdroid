package com.example.ui.screens

import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.outlined.Tune
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.R
import com.example.core.WasmdroidProtocol
import com.example.model.BootStage
import com.example.model.CaptchaStatus
import com.example.model.SnapshotLook
import com.example.model.SnapshotResolution
import com.example.ui.WasmdroidUiState
import com.example.ui.theme.WasmdroidPalette

@OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class)
@Composable
fun GateScreen(
    uiState: WasmdroidUiState,
    onVerifyHuman: () -> Unit,
    onStartPhone: () -> Unit,
    onUpdateProfile: (SnapshotResolution, SnapshotLook) -> Unit,
    onUpdateServerUrl: (String) -> Unit,
    onClearCache: () -> Unit
) {
    var showConfigSheet by remember { mutableStateOf(false) }
    var showTurnstileInfo by remember { mutableStateOf(false) }

    val animatedSweep by animateFloatAsState(
        targetValue = (uiState.downloadProgress.coerceIn(0f, 1f)) * 360f,
        animationSpec = tween(durationMillis = 250),
        label = "download_arc"
    )

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(WasmdroidPalette.GateBackground)
            .windowInsetsPadding(WindowInsets.safeDrawing)
            .padding(horizontal = 24.dp, vertical = 20.dp),
        contentAlignment = Alignment.Center
    ) {
        Column(
            modifier = Modifier
                .widthIn(max = 420.dp)
                .fillMaxSize(),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.SpaceBetween
        ) {
            Spacer(modifier = Modifier.height(12.dp))

            // Top Turnstile-style human verification card (matching 1-captcha.png & 2-start.png)
            TurnstileCard(
                status = uiState.captchaStatus,
                onVerifyClick = onVerifyHuman,
                onInfoClick = { showTurnstileInfo = true }
            )

            // Centerpiece: Circular download ring OR Olive "Start" button
            Column(
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.Center,
                modifier = Modifier.padding(vertical = 16.dp)
            ) {
                AnimatedContent(
                    targetState = uiState.bootStage == BootStage.READY_TO_START,
                    label = "gate_center_stage"
                ) { isReady ->
                    if (isReady) {
                        Box(
                            modifier = Modifier
                                .size(220.dp)
                                .clip(CircleShape)
                                .background(WasmdroidPalette.OlivePrimary)
                                .clickable(onClick = onStartPhone)
                                .testTag("start_button"),
                            contentAlignment = Alignment.Center
                        ) {
                            Text(
                                text = stringResource(R.string.start_button),
                                style = MaterialTheme.typography.headlineMedium.copy(
                                    fontSize = 30.sp,
                                    fontWeight = FontWeight.Bold
                                ),
                                color = WasmdroidPalette.OliveOnLight
                            )
                        }
                    } else {
                        Column(horizontalAlignment = Alignment.CenterHorizontally) {
                            Box(
                                modifier = Modifier.size(220.dp),
                                contentAlignment = Alignment.Center
                            ) {
                                Canvas(modifier = Modifier.fillMaxSize()) {
                                    val strokeWidth = 22.dp.toPx()
                                    val inset = strokeWidth / 2f
                                    val arcSize = Size(size.width - strokeWidth, size.height - strokeWidth)
                                    drawArc(
                                        color = WasmdroidPalette.GateTrack,
                                        startAngle = 0f,
                                        sweepAngle = 360f,
                                        useCenter = false,
                                        topLeft = Offset(inset, inset),
                                        size = arcSize,
                                        style = Stroke(width = strokeWidth)
                                    )
                                    drawArc(
                                        color = WasmdroidPalette.OlivePrimary,
                                        startAngle = -90f,
                                        sweepAngle = animatedSweep.coerceAtLeast(18f),
                                        useCenter = false,
                                        topLeft = Offset(inset, inset),
                                        size = arcSize,
                                        style = Stroke(width = strokeWidth, cap = StrokeCap.Butt)
                                    )
                                }
                                Text(
                                    text = "${(uiState.downloadProgress * 100).toInt()}%",
                                    style = MaterialTheme.typography.titleLarge,
                                    color = WasmdroidPalette.GateMutedText
                                )
                            }
                            Spacer(modifier = Modifier.height(22.dp))
                            Text(
                                text = uiState.activeStatusLine,
                                style = MaterialTheme.typography.bodyLarge,
                                color = WasmdroidPalette.GateMutedText,
                                textAlign = TextAlign.Center
                            )
                        }
                    }
                }
            }

            // Bottom caption + subtle preset/cache bar
            Column(
                horizontalAlignment = Alignment.CenterHorizontally,
                modifier = Modifier.fillMaxWidth()
            ) {
                if (uiState.bootStage == BootStage.READY_TO_START) {
                    Text(
                        text = stringResource(R.string.cached_caption, uiState.totalPreloadMb),
                        style = MaterialTheme.typography.bodyLarge,
                        color = WasmdroidPalette.GateMutedText,
                        textAlign = TextAlign.Center,
                        modifier = Modifier.padding(bottom = 12.dp)
                    )
                }

                OutlinedButton(
                    onClick = { showConfigSheet = true },
                    border = BorderStroke(1.dp, WasmdroidPalette.GateTrack),
                    colors = ButtonDefaults.outlinedButtonColors(contentColor = WasmdroidPalette.GateMutedText),
                    modifier = Modifier
                        .minimumInteractiveComponentSize()
                        .testTag("snapshot_config_button")
                ) {
                    Icon(
                        imageVector = Icons.Outlined.Tune,
                        contentDescription = null,
                        modifier = Modifier.size(18.dp)
                    )
                    Spacer(modifier = Modifier.width(8.dp))
                    Text(
                        text = "${uiState.resolution.label} • ${uiState.look.displayName}",
                        style = MaterialTheme.typography.labelMedium
                    )
                }
            }
        }
    }

    if (showTurnstileInfo) {
        AlertDialog(
            onDismissRequest = { showTurnstileInfo = false },
            title = { Text("Turnstile Session Gate") },
            text = {
                Text(
                    "Wasmdroid verifies a Turnstile token via POST /session before issuing a signed " +
                        "wd HMAC-SHA256 cookie (43200s TTL) for /files/*, /lineage/*, and /wisp/."
                )
            },
            confirmButton = {
                TextButton(onClick = { showTurnstileInfo = false }) {
                    Text("Close")
                }
            }
        )
    }

    if (showConfigSheet) {
        var draftUrl by remember(uiState.serverBaseUrl) { mutableStateOf(uiState.serverBaseUrl) }
        ModalBottomSheet(onDismissRequest = { showConfigSheet = false }) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 24.dp, vertical = 8.dp)
                    .padding(bottom = 28.dp),
                verticalArrangement = Arrangement.spacedBy(14.dp)
            ) {
                Text(
                    text = "Snapshot & Worker Profile",
                    style = MaterialTheme.typography.titleLarge
                )
                Text(
                    text = "Resolution",
                    style = MaterialTheme.typography.labelMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    SnapshotResolution.entries.forEach { res ->
                        FilterChip(
                            selected = uiState.resolution == res,
                            onClick = { onUpdateProfile(res, uiState.look) },
                            label = { Text("${res.label}p") }
                        )
                    }
                }
                Text(
                    text = "Look & CPU Count",
                    style = MaterialTheme.typography.labelMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                FlowRow(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    SnapshotLook.entries.forEach { look ->
                        FilterChip(
                            selected = uiState.look == look,
                            onClick = { onUpdateProfile(uiState.resolution, look) },
                            label = { Text(look.displayName) }
                        )
                    }
                }

                OutlinedTextField(
                    value = draftUrl,
                    onValueChange = { draftUrl = it },
                    label = { Text(stringResource(R.string.endpoint_config_label)) },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    TextButton(onClick = { draftUrl = WasmdroidProtocol.DEFAULT_BASE_URL }) {
                        Text("wasmdroid.dev")
                    }
                    TextButton(onClick = { draftUrl = WasmdroidProtocol.LOCAL_DEV_BASE_URL }) {
                        Text("local:8497")
                    }
                }
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    TextButton(
                        onClick = {
                            onClearCache()
                            showConfigSheet = false
                        }
                    ) {
                        Text("Reset cache (618 MB)")
                    }
                    Button(
                        onClick = {
                            onUpdateServerUrl(draftUrl)
                            showConfigSheet = false
                        }
                    ) {
                        Text("Save")
                    }
                }
            }
        }
    }
}

@Composable
private fun TurnstileCard(
    status: CaptchaStatus,
    onVerifyClick: () -> Unit,
    onInfoClick: () -> Unit
) {
    Surface(
        color = WasmdroidPalette.CaptchaCardBg,
        shape = RoundedCornerShape(4.dp),
        border = BorderStroke(1.dp, WasmdroidPalette.CaptchaCardBorder),
        modifier = Modifier
            .fillMaxWidth()
            .clickable(enabled = status == CaptchaStatus.UNVERIFIED, onClick = onVerifyClick)
            .testTag("captcha_checkbox")
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp, vertical = 14.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                modifier = Modifier.weight(1f)
            ) {
                Box(
                    modifier = Modifier
                        .size(32.dp)
                        .minimumInteractiveComponentSize(),
                    contentAlignment = Alignment.Center
                ) {
                    when (status) {
                        CaptchaStatus.UNVERIFIED, CaptchaStatus.FAILED -> {
                            Box(
                                modifier = Modifier
                                    .size(28.dp)
                                    .border(2.dp, Color(0xFF6B6E75), RoundedCornerShape(3.dp))
                                    .background(Color.White, RoundedCornerShape(3.dp))
                            )
                        }
                        CaptchaStatus.CHECKING -> {
                            CircularProgressIndicator(
                                modifier = Modifier.size(24.dp),
                                strokeWidth = 3.dp,
                                color = WasmdroidPalette.OlivePrimary
                            )
                        }
                        CaptchaStatus.VERIFIED -> {
                            Box(
                                modifier = Modifier
                                    .size(30.dp)
                                    .clip(CircleShape)
                                    .background(WasmdroidPalette.OlivePrimary),
                                contentAlignment = Alignment.Center
                            ) {
                                Icon(
                                    imageVector = Icons.Filled.Check,
                                    contentDescription = stringResource(R.string.verify_success),
                                    tint = Color.White,
                                    modifier = Modifier.size(20.dp)
                                )
                            }
                        }
                    }
                }
                Spacer(modifier = Modifier.width(12.dp))
                Text(
                    text = if (status == CaptchaStatus.VERIFIED) {
                        stringResource(R.string.verify_success)
                    } else {
                        stringResource(R.string.verify_human_prompt)
                    },
                    style = MaterialTheme.typography.bodyLarge.copy(fontSize = 16.sp),
                    color = WasmdroidPalette.CaptchaCardText
                )
            }

            Column(
                horizontalAlignment = Alignment.End,
                modifier = Modifier
                    .clickable(onClick = onInfoClick)
                    .padding(start = 8.dp)
            ) {
                // Stylized Cloudflare-inspired cloud mark
                Canvas(modifier = Modifier.size(width = 48.dp, height = 22.dp)) {
                    val w = size.width
                    val h = size.height
                    drawCircle(
                        color = WasmdroidPalette.CloudflareOrange,
                        radius = h * 0.42f,
                        center = Offset(w * 0.56f, h * 0.52f)
                    )
                    drawCircle(
                        color = WasmdroidPalette.CloudflareOrange,
                        radius = h * 0.30f,
                        center = Offset(w * 0.34f, h * 0.65f)
                    )
                    drawCircle(
                        color = WasmdroidPalette.CloudflareGold,
                        radius = h * 0.28f,
                        center = Offset(w * 0.78f, h * 0.66f)
                    )
                    drawRect(
                        color = WasmdroidPalette.CloudflareOrange,
                        topLeft = Offset(w * 0.25f, h * 0.62f),
                        size = Size(w * 0.56f, h * 0.32f)
                    )
                }
                Text(
                    text = "TURNSTILE",
                    fontSize = 9.sp,
                    fontWeight = FontWeight.Bold,
                    letterSpacing = 1.sp,
                    color = WasmdroidPalette.CaptchaCardText
                )
                Text(
                    text = "Privacy • Help",
                    fontSize = 9.sp,
                    color = Color(0xFF5F6368)
                )
            }
        }
    }
}
