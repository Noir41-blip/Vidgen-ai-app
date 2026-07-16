package com.example.ui

import androidx.compose.animation.*
import androidx.compose.animation.core.*
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import androidx.compose.material.icons.outlined.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.withTransform
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.IntSize
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.R
import com.example.data.GeneratedVideo
import kotlin.math.cos
import kotlin.math.sin

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun VideoGeneratorScreen(
    viewModel: VideoViewModel,
    modifier: Modifier = Modifier
) {
    val state by viewModel.uiState.collectAsStateWithLifecycle()
    val historyList by viewModel.history.collectAsStateWithLifecycle()

    val configuration = LocalConfiguration.current
    val isTablet = configuration.screenWidthDp >= 600

    val drawerState = rememberDrawerState(initialValue = DrawerValue.Closed)

    // Sync state.isSidebarOpen with DrawerState
    LaunchedEffect(state.isSidebarOpen) {
        if (state.isSidebarOpen) {
            drawerState.open()
        } else {
            drawerState.close()
        }
    }

    // Handle drawer closure swipe/click back
    LaunchedEffect(drawerState.currentValue) {
        val isOpen = drawerState.currentValue == DrawerValue.Open
        if (isOpen != state.isSidebarOpen) {
            viewModel.setSidebarOpen(isOpen)
        }
    }

    val appLayout = @Composable {
        Row(
            modifier = Modifier
                .fillMaxSize()
                .background(MaterialTheme.colorScheme.background)
        ) {
            // Adaptive Wide Sidebar
            if (isTablet) {
                SidebarContent(
                    history = historyList,
                    playingVideo = state.playingVideo,
                    onSelectVideo = { viewModel.selectVideo(it) },
                    onDeleteVideo = { viewModel.deleteVideo(it) },
                    onClearAll = { viewModel.clearAllHistory() },
                    modifier = Modifier
                        .width(300.dp)
                        .fillMaxHeight()
                        .background(MaterialTheme.colorScheme.surface)
                        .border(1.dp, MaterialTheme.colorScheme.surfaceVariant, RoundedCornerShape(0.dp))
                )
            }

            // Main Generator Area
            Column(
                modifier = Modifier
                    .weight(1f)
                    .fillMaxHeight()
                    .padding(horizontal = 20.dp, vertical = 12.dp)
            ) {
                // Top Header Controls
                HeaderBar(
                    historyCount = historyList.size,
                    showSidebarToggle = !isTablet,
                    onToggleSidebar = { viewModel.toggleSidebar() }
                )

                Spacer(modifier = Modifier.height(12.dp))

                // Scrollable workspace content
                LazyColumn(
                    modifier = Modifier.weight(1f),
                    verticalArrangement = Arrangement.spacedBy(16.dp),
                    contentPadding = PaddingValues(bottom = 24.dp)
                ) {
                    item {
                        // 1. Prominent Video Player Area
                        VideoPlayerArea(
                            video = state.playingVideo ?: viewModel.sampleVideo,
                            isPlaying = state.isPlaying,
                            currentPlayTime = state.currentPlayTimeSeconds,
                            isGenerating = state.isGenerating,
                            generationCountdown = state.generationCountdown,
                            activeStep = state.activeStep,
                            onTogglePlay = { viewModel.togglePlayPause() },
                            onSeek = { viewModel.seekTo(it) }
                        )
                    }

                    item {
                        // 2. Preset Style selector
                        StyleSelectorArea(
                            selectedPreset = state.selectedPreset,
                            presets = viewModel.presetImages.keys.toList(),
                            onSelectPreset = { viewModel.selectPreset(it) }
                        )
                    }

                    item {
                        // 3. Duration Selector with Max 20 Mins limit
                        DurationSelectorArea(
                            durationSeconds = state.selectedDurationSeconds,
                            onDurationChanged = { viewModel.setDuration(it) }
                        )
                    }

                    item {
                        // 4. Prominent Text Input & Generate Controls
                        PromptAndGenerateSection(
                            prompt = state.promptText,
                            onPromptChanged = { viewModel.setPrompt(it) },
                            isGenerating = state.isGenerating,
                            generationCountdown = state.generationCountdown,
                            onGenerate = { viewModel.triggerGeneration() }
                        )
                    }
                }
            }
        }
    }

    if (isTablet) {
        appLayout()
    } else {
        ModalNavigationDrawer(
            drawerState = drawerState,
            drawerContent = {
                ModalDrawerSheet(
                    drawerContainerColor = MaterialTheme.colorScheme.surface,
                    modifier = Modifier.width(310.dp)
                ) {
                    SidebarContent(
                        history = historyList,
                        playingVideo = state.playingVideo,
                        onSelectVideo = {
                            viewModel.selectVideo(it)
                            viewModel.setSidebarOpen(false)
                        },
                        onDeleteVideo = { viewModel.deleteVideo(it) },
                        onClearAll = { viewModel.clearAllHistory() },
                        modifier = Modifier.fillMaxSize()
                    )
                }
            },
            content = appLayout
        )
    }
}

@Composable
fun HeaderBar(
    historyCount: Int,
    showSidebarToggle: Boolean,
    onToggleSidebar: () -> Unit
) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Box(
                modifier = Modifier
                    .size(42.dp)
                    .clip(RoundedCornerShape(10.dp))
                    .background(
                        Brush.linearGradient(
                            listOf(
                                MaterialTheme.colorScheme.primary,
                                MaterialTheme.colorScheme.secondary
                            )
                        )
                    ),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = Icons.Filled.Movie,
                    contentDescription = "Studio Icon",
                    tint = Color.Black,
                    modifier = Modifier.size(24.dp)
                )
            }
            Column {
                Text(
                    text = "LUMINA AI",
                    fontWeight = FontWeight.Bold,
                    fontSize = 18.sp,
                    letterSpacing = 2.sp,
                    color = MaterialTheme.colorScheme.primary
                )
                Text(
                    text = "Professional Video Generator",
                    fontSize = 11.sp,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        }

        if (showSidebarToggle) {
            BadgedBox(
                badge = {
                    if (historyCount > 0) {
                        Badge(
                            containerColor = MaterialTheme.colorScheme.primary,
                            contentColor = Color.Black
                        ) {
                            Text(text = historyCount.toString())
                        }
                    }
                }
            ) {
                IconButton(
                    onClick = onToggleSidebar,
                    modifier = Modifier.testTag("sidebar_toggle_button")
                ) {
                    Icon(
                        imageVector = Icons.Outlined.History,
                        contentDescription = "Open History",
                        tint = MaterialTheme.colorScheme.onSurface
                    )
                }
            }
        }
    }
}

@Composable
fun VideoPlayerArea(
    video: GeneratedVideo,
    isPlaying: Boolean,
    currentPlayTime: Float,
    isGenerating: Boolean,
    generationCountdown: Int,
    activeStep: String,
    onTogglePlay: () -> Unit,
    onSeek: (Float) -> Unit,
    modifier: Modifier = Modifier
) {
    Card(
        shape = RoundedCornerShape(20.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceVariant),
        modifier = modifier
            .fillMaxWidth()
            .aspectRatio(16f / 9f)
            .testTag("video_player_area")
    ) {
        Box(modifier = Modifier.fillMaxSize()) {
            if (isGenerating) {
                // Rendering state overlay with custom countdown & spinner
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .background(Color.Black.copy(alpha = 0.85f)),
                    contentAlignment = Alignment.Center
                ) {
                    Column(
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        CircularProgressIndicator(
                            color = MaterialTheme.colorScheme.tertiary,
                            strokeWidth = 4.dp,
                            modifier = Modifier.size(48.dp)
                        )
                        Text(
                            text = "Synthesizing Video... $generationCountdown" + "s",
                            fontWeight = FontWeight.SemiBold,
                            fontSize = 16.sp,
                            color = MaterialTheme.colorScheme.tertiary
                        )
                        Text(
                            text = activeStep,
                            fontSize = 12.sp,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            textAlign = TextAlign.Center,
                            modifier = Modifier.padding(horizontal = 24.dp)
                        )
                    }
                }
            } else {
                // Interactive Generative Video Player
                val painter = painterResource(id = video.imageResId)

                // Render customized animated particle canvases on top of panned base
                Box(modifier = Modifier.fillMaxSize()) {
                    Canvas(
                        modifier = Modifier
                            .fillMaxSize()
                            .clickable { onTogglePlay() }
                    ) {
                        val canvasWidth = size.width
                        val canvasHeight = size.height

                        // 1. Camera pan calculation
                        val clock = currentPlayTime
                        val zoom = 1.05f + 0.04f * sin(clock * 0.4f)
                        val dx = 12f * cos(clock * 0.3f)
                        val dy = 8f * sin(clock * 0.2f)

                        withTransform({
                            scale(zoom, zoom, Offset(canvasWidth / 2, canvasHeight / 2))
                            translate(dx, dy)
                        }) {
                            with(painter) {
                                draw(size = this@Canvas.size)
                            }
                        }

                        // 2. Render particle styles
                        when (video.preset) {
                            "Cinematic" -> drawCinematicOverlay(clock, canvasWidth, canvasHeight)
                            "3D Animation" -> draw3DOverlay(clock, canvasWidth, canvasHeight)
                            "Anime" -> drawAnimeOverlay(clock, canvasWidth, canvasHeight)
                            "Realistic" -> drawRealisticOverlay(clock, canvasWidth, canvasHeight)
                        }
                    }

                    // Top Preset Badge & Info overlay
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(12.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Box(
                            modifier = Modifier
                                .clip(RoundedCornerShape(6.dp))
                                .background(Color.Black.copy(alpha = 0.6f))
                                .padding(horizontal = 10.dp, vertical = 4.dp)
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(4.dp)
                            ) {
                                Icon(
                                    imageVector = Icons.Filled.Palette,
                                    contentDescription = null,
                                    tint = MaterialTheme.colorScheme.primary,
                                    modifier = Modifier.size(12.dp)
                                )
                                Text(
                                    text = video.preset.uppercase(),
                                    color = Color.White,
                                    fontWeight = FontWeight.Bold,
                                    fontSize = 10.sp
                                )
                            }
                        }

                        if (video.id == -1) {
                            Box(
                                modifier = Modifier
                                    .clip(RoundedCornerShape(6.dp))
                                    .background(MaterialTheme.colorScheme.primary.copy(alpha = 0.2f))
                                    .border(0.5.dp, MaterialTheme.colorScheme.primary, RoundedCornerShape(6.dp))
                                    .padding(horizontal = 10.dp, vertical = 4.dp)
                            ) {
                                Text(
                                    text = "SAMPLE LOOP",
                                    color = MaterialTheme.colorScheme.primary,
                                    fontWeight = FontWeight.Bold,
                                    fontSize = 10.sp
                                )
                            }
                        }
                    }

                    // Prompt subtitle overlay
                    Box(
                        modifier = Modifier
                            .align(Alignment.BottomCenter)
                            .fillMaxWidth()
                            .background(
                                Brush.verticalGradient(
                                    listOf(Color.Transparent, Color.Black.copy(alpha = 0.85f))
                                )
                            )
                            .padding(horizontal = 16.dp, vertical = 32.dp)
                    ) {
                        Text(
                            text = "\"${video.prompt}\"",
                            color = Color.White,
                            fontSize = 13.sp,
                            fontWeight = FontWeight.Medium,
                            fontFamily = FontFamily.SansSerif,
                            maxLines = 2,
                            overflow = TextOverflow.Ellipsis,
                            textAlign = TextAlign.Center,
                            modifier = Modifier.fillMaxWidth()
                        )
                    }

                    // Bottom controls & seek bar
                    Box(
                        modifier = Modifier
                            .align(Alignment.BottomCenter)
                            .fillMaxWidth()
                            .padding(horizontal = 8.dp, vertical = 4.dp)
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            // Play/Pause icon button
                            IconButton(
                                onClick = onTogglePlay,
                                modifier = Modifier.size(36.dp)
                            ) {
                                Icon(
                                    imageVector = if (isPlaying) Icons.Filled.Pause else Icons.Filled.PlayArrow,
                                    contentDescription = "Play/Pause",
                                    tint = Color.White,
                                    modifier = Modifier.size(24.dp)
                                )
                            }

                            // Seek bar slider
                            Slider(
                                value = currentPlayTime,
                                onValueChange = onSeek,
                                valueRange = 0f..video.durationSeconds.toFloat(),
                                colors = SliderDefaults.colors(
                                    activeTrackColor = MaterialTheme.colorScheme.primary,
                                    inactiveTrackColor = Color.White.copy(alpha = 0.24f),
                                    thumbColor = MaterialTheme.colorScheme.primary
                                ),
                                modifier = Modifier
                                    .weight(1f)
                                    .height(24.dp)
                            )

                            Spacer(modifier = Modifier.width(6.dp))

                            // Timestamp indicator
                            Text(
                                text = formatDuration(currentPlayTime.toInt()) + " / " + formatDuration(video.durationSeconds),
                                color = Color.White.copy(alpha = 0.85f),
                                fontSize = 11.sp,
                                fontWeight = FontWeight.Bold,
                                modifier = Modifier.padding(end = 6.dp)
                            )
                        }
                    }
                }
            }
        }
    }
}

// Draw cinematic overlays: rising glowing stardust sparks and horizontal flares
private fun DrawScope.drawCinematicOverlay(clock: Float, width: Float, height: Float) {
    // sparks
    for (i in 0 until 12) {
        val seedX = (37 * i + 11) % 100 / 100f
        val seedY = (23 * i + 7) % 100 / 100f
        val x = (seedX * width + sin(clock + i) * 15f) % width
        val y = (seedY * height - clock * 35f) % height
        val sizeVal = 3f + (i % 3) * 2f
        val alpha = 0.4f + 0.3f * sin(clock * 1.5f + i)
        drawCircle(
            color = Color(0xFF00E5FF).copy(alpha = alpha.coerceIn(0f, 1f)),
            radius = sizeVal,
            center = Offset(x, y)
        )
    }
    // lens flare horizontal line
    val pulseAlpha = 0.15f + 0.05f * sin(clock * 2.2f)
    drawLine(
        brush = Brush.horizontalGradient(
            listOf(Color.Transparent, Color(0xFF00B0FF).copy(alpha = pulseAlpha), Color.Transparent)
        ),
        start = Offset(0f, height * 0.45f),
        end = Offset(width, height * 0.45f),
        strokeWidth = 4f
    )
}

// Draw playful bouncing spheres
private fun DrawScope.draw3DOverlay(clock: Float, width: Float, height: Float) {
    val bubbleColors = listOf(Color(0xFF00E5FF), Color(0xFFFF4081), Color(0xFFE040FB), Color(0xFF00E676))
    for (i in 0 until 8) {
        val speedX = 40f + (i * 12) % 35
        val speedY = 30f + (i * 9) % 30
        val x = (width * 0.2f + i * 50f + clock * speedX) % width
        val y = (height * 0.15f + i * 40f + clock * speedY) % height
        val radius = 10f + (i % 3) * 6f
        val alpha = 0.3f + 0.15f * sin(clock * 1.2f + i)
        drawCircle(
            color = bubbleColors[i % bubbleColors.size].copy(alpha = alpha.coerceIn(0f, 1f)),
            radius = radius,
            center = Offset(x, y)
        )
    }
}

// Draw anime drifting sakura blossoms
private fun DrawScope.drawAnimeOverlay(clock: Float, width: Float, height: Float) {
    for (i in 0 until 14) {
        val startX = (i * 117 + 55) % 150 / 150f * width
        val startY = (i * 89 + 13) % 150 / 150f * height
        val driftX = clock * 45f
        val driftY = clock * 65f
        val x = (startX + driftX) % width
        val y = (startY + driftY) % height

        // Draw small pink petals
        val scale = 6f + (i % 3) * 3f
        val alpha = 0.5f + 0.3f * sin(clock * 1.8f + i)
        drawCircle(
            color = Color(0xFFFF80AB).copy(alpha = alpha.coerceIn(0f, 1f)),
            radius = scale,
            center = Offset(x, y)
        )
    }
}

// Draw bioluminescent water mist/spores
private fun DrawScope.drawRealisticOverlay(clock: Float, width: Float, height: Float) {
    // water ripples at bottom
    for (i in 0 until 3) {
        val rippleProgress = (clock * 0.2f + i * 0.33f) % 1.0f
        val rippleRadius = rippleProgress * width * 0.4f
        val alpha = (1.0f - rippleProgress) * 0.18f
        drawCircle(
            color = Color(0xFF00E5FF).copy(alpha = alpha.coerceIn(0f, 1f)),
            radius = rippleRadius,
            center = Offset(width * 0.5f, height * 0.85f)
        )
    }
    // rising green spores
    for (i in 0 until 10) {
        val startX = (i * 219 + 71) % 120 / 120f * width
        val startY = (i * 143 + 19) % 120 / 120f * height
        val x = (startX + sin(clock + i) * 12f) % width
        val y = (startY - clock * 25f) % height
        val radius = 2.5f + (i % 3) * 2f
        val alpha = 0.4f + 0.3f * sin(clock * 1.4f + i)
        drawCircle(
            color = Color(0xFF00E676).copy(alpha = alpha.coerceIn(0f, 1f)),
            radius = radius,
            center = Offset(x, y)
        )
    }
}

@Composable
fun StyleSelectorArea(
    selectedPreset: String,
    presets: List<String>,
    onSelectPreset: (String) -> Unit
) {
    Column {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            Icon(
                imageVector = Icons.Filled.Palette,
                contentDescription = null,
                tint = MaterialTheme.colorScheme.primary,
                modifier = Modifier.size(16.dp)
            )
            Text(
                text = "Preset Styles",
                fontWeight = FontWeight.Bold,
                fontSize = 14.sp,
                color = MaterialTheme.colorScheme.onSurface
            )
        }

        Spacer(modifier = Modifier.height(8.dp))

        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            presets.forEach { preset ->
                val isSelected = preset == selectedPreset
                val borderBrush = if (isSelected) {
                    Brush.linearGradient(
                        listOf(MaterialTheme.colorScheme.primary, MaterialTheme.colorScheme.secondary)
                    )
                } else {
                    Brush.linearGradient(
                        listOf(MaterialTheme.colorScheme.surfaceVariant, MaterialTheme.colorScheme.surfaceVariant)
                    )
                }

                Box(
                    modifier = Modifier
                        .weight(1f)
                        .clip(RoundedCornerShape(12.dp))
                        .border(1.5.dp, borderBrush, RoundedCornerShape(12.dp))
                        .background(if (isSelected) MaterialTheme.colorScheme.primary.copy(alpha = 0.12f) else MaterialTheme.colorScheme.surfaceVariant)
                        .clickable { onSelectPreset(preset) }
                        .padding(vertical = 12.dp)
                        .testTag("preset_button_$preset"),
                    contentAlignment = Alignment.Center
                ) {
                    Text(
                        text = preset,
                        color = if (isSelected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant,
                        fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Medium,
                        fontSize = 12.sp,
                        textAlign = TextAlign.Center
                    )
                }
            }
        }
    }
}

@Composable
fun DurationSelectorArea(
    durationSeconds: Int,
    onDurationChanged: (Int) -> Unit
) {
    Column {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween,
            modifier = Modifier.fillMaxWidth()
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                Icon(
                    imageVector = Icons.Filled.Timer,
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.primary,
                    modifier = Modifier.size(16.dp)
                )
                Text(
                    text = "Clip Duration Limit",
                    fontWeight = FontWeight.Bold,
                    fontSize = 14.sp,
                    color = MaterialTheme.colorScheme.onSurface
                )
            }
            Text(
                text = formatDuration(durationSeconds),
                fontWeight = FontWeight.Bold,
                fontSize = 14.sp,
                color = MaterialTheme.colorScheme.primary
            )
        }

        Spacer(modifier = Modifier.height(4.dp))

        Slider(
            value = durationSeconds.toFloat(),
            onValueChange = { onDurationChanged(it.toInt()) },
            valueRange = 5f..1200f,
            colors = SliderDefaults.colors(
                activeTrackColor = MaterialTheme.colorScheme.primary,
                inactiveTrackColor = MaterialTheme.colorScheme.surfaceVariant,
                thumbColor = MaterialTheme.colorScheme.primary
            ),
            modifier = Modifier
                .fillMaxWidth()
                .testTag("duration_slider")
        )

        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Text(
                text = "Min (5s)",
                fontSize = 10.sp,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
            Text(
                text = "Max Limit (20:00)",
                fontSize = 10.sp,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                fontWeight = FontWeight.SemiBold
            )
        }
    }
}

@Composable
fun PromptAndGenerateSection(
    prompt: String,
    onPromptChanged: (String) -> Unit,
    isGenerating: Boolean,
    generationCountdown: Int,
    onGenerate: () -> Unit
) {
    Column(
        verticalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        OutlinedTextField(
            value = prompt,
            onValueChange = onPromptChanged,
            placeholder = {
                Text(
                    text = "Describe your cinematic masterpiece loop...",
                    color = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.5f)
                )
            },
            modifier = Modifier
                .fillMaxWidth()
                .height(110.dp)
                .testTag("prompt_input"),
            shape = RoundedCornerShape(14.dp),
            colors = OutlinedTextFieldDefaults.colors(
                focusedBorderColor = MaterialTheme.colorScheme.primary,
                unfocusedBorderColor = MaterialTheme.colorScheme.surfaceVariant,
                focusedContainerColor = MaterialTheme.colorScheme.surface,
                unfocusedContainerColor = MaterialTheme.colorScheme.surface
            ),
            maxLines = 4
        )

        // Generate button turns green and shows a countdown during active generation
        val buttonColor = if (isGenerating) {
            ButtonDefaults.buttonColors(
                containerColor = MaterialTheme.colorScheme.tertiary,
                contentColor = Color.Black
            )
        } else {
            ButtonDefaults.buttonColors(
                containerColor = MaterialTheme.colorScheme.primary,
                contentColor = Color.Black
            )
        }

        Button(
            onClick = onGenerate,
            colors = buttonColor,
            shape = RoundedCornerShape(14.dp),
            modifier = Modifier
                .fillMaxWidth()
                .height(54.dp)
                .testTag("generate_button"),
            enabled = !isGenerating
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                if (isGenerating) {
                    CircularProgressIndicator(
                        color = Color.Black,
                        strokeWidth = 2.5.dp,
                        modifier = Modifier.size(20.dp)
                    )
                    Text(
                        text = "COMPILING CLIP IN $generationCountdown" + "s",
                        fontWeight = FontWeight.Bold,
                        fontSize = 14.sp,
                        letterSpacing = 1.sp
                    )
                } else {
                    Icon(
                        imageVector = Icons.Filled.Movie,
                        contentDescription = null,
                        tint = Color.Black,
                        modifier = Modifier.size(20.dp)
                    )
                    Text(
                        text = "GENERATE CINEMATIC LOOP",
                        fontWeight = FontWeight.Bold,
                        fontSize = 14.sp,
                        letterSpacing = 1.sp
                    )
                }
            }
        }
    }
}

@Composable
fun SidebarContent(
    history: List<GeneratedVideo>,
    playingVideo: GeneratedVideo?,
    onSelectVideo: (GeneratedVideo?) -> Unit,
    onDeleteVideo: (GeneratedVideo) -> Unit,
    onClearAll: () -> Unit,
    modifier: Modifier = Modifier
) {
    Column(modifier = modifier) {
        // Sidebar Header
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(16.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Icon(
                    imageVector = Icons.Outlined.History,
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.primary,
                    modifier = Modifier.size(22.dp)
                )
                Text(
                    text = "History",
                    fontWeight = FontWeight.Bold,
                    fontSize = 18.sp,
                    color = MaterialTheme.colorScheme.onSurface
                )
            }

            if (history.isNotEmpty()) {
                TextButton(
                    onClick = onClearAll,
                    colors = ButtonDefaults.textButtonColors(contentColor = MaterialTheme.colorScheme.error)
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Default.Delete,
                            contentDescription = null,
                            modifier = Modifier.size(14.dp)
                        )
                        Text(text = "Clear All", fontSize = 11.sp)
                    }
                }
            }
        }

        HorizontalDivider(color = MaterialTheme.colorScheme.surfaceVariant, thickness = 1.dp)

        // Sidebar List
        if (history.isEmpty()) {
            Box(
                modifier = Modifier
                    .weight(1f)
                    .fillMaxWidth()
                    .padding(24.dp),
                contentAlignment = Alignment.Center
            ) {
                Column(
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Icon(
                        imageVector = Icons.Outlined.Movie,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.4f),
                        modifier = Modifier.size(44.dp)
                    )
                    Text(
                        text = "No generated videos yet",
                        fontSize = 13.sp,
                        fontWeight = FontWeight.Medium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    Text(
                        text = "Describe a scene and hit generate above to create your first dynamic clip loop.",
                        fontSize = 11.sp,
                        color = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.7f),
                        textAlign = TextAlign.Center
                    )
                }
            }
        } else {
            LazyColumn(
                modifier = Modifier.weight(1f),
                contentPadding = PaddingValues(12.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                items(history) { video ->
                    val isPlayingNow = playingVideo?.id == video.id
                    val cardBorder = if (isPlayingNow) {
                        BorderStroke(1.dp, MaterialTheme.colorScheme.primary)
                    } else {
                        BorderStroke(0.5.dp, MaterialTheme.colorScheme.surfaceVariant)
                    }

                    Card(
                        onClick = { onSelectVideo(video) },
                        shape = RoundedCornerShape(12.dp),
                        colors = CardDefaults.cardColors(
                            containerColor = if (isPlayingNow) {
                                MaterialTheme.colorScheme.primary.copy(alpha = 0.08f)
                            } else {
                                MaterialTheme.colorScheme.surfaceVariant
                            }
                        ),
                        border = cardBorder,
                        modifier = Modifier
                            .fillMaxWidth()
                    ) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(8.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            // Thumbnail representation
                            Box(
                                modifier = Modifier
                                    .size(52.dp)
                                    .clip(RoundedCornerShape(8.dp))
                                    .background(Color.Black)
                            ) {
                                Image(
                                    painter = painterResource(id = video.imageResId),
                                    contentDescription = "Thumbnail",
                                    contentScale = ContentScale.Crop,
                                    modifier = Modifier.fillMaxSize()
                                )
                                Box(
                                    modifier = Modifier
                                        .align(Alignment.BottomEnd)
                                        .background(Color.Black.copy(alpha = 0.75f))
                                        .padding(horizontal = 4.dp, vertical = 1.dp)
                                ) {
                                    Text(
                                        text = formatDuration(video.durationSeconds),
                                        color = Color.White,
                                        fontSize = 8.sp,
                                        fontWeight = FontWeight.Bold
                                    )
                                }
                            }

                            // Meta info
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = video.prompt,
                                    fontSize = 12.sp,
                                    fontWeight = FontWeight.SemiBold,
                                    color = MaterialTheme.colorScheme.onSurface,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                                Spacer(modifier = Modifier.height(2.dp))
                                Row(
                                    horizontalArrangement = Arrangement.spacedBy(4.dp),
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Box(
                                        modifier = Modifier
                                            .clip(RoundedCornerShape(4.dp))
                                            .background(MaterialTheme.colorScheme.surfaceVariant)
                                            .padding(horizontal = 5.dp, vertical = 2.dp)
                                    ) {
                                        Text(
                                            text = video.preset,
                                            color = MaterialTheme.colorScheme.primary,
                                            fontSize = 8.sp,
                                            fontWeight = FontWeight.Bold
                                        )
                                    }
                                }
                            }

                            // Delete action button
                            IconButton(
                                onClick = { onDeleteVideo(video) },
                                modifier = Modifier.size(32.dp)
                            ) {
                                Icon(
                                    imageVector = Icons.Default.Delete,
                                    contentDescription = "Delete record",
                                    tint = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.7f),
                                    modifier = Modifier.size(16.dp)
                                )
                            }
                        }
                    }
                }
            }
        }

        // Sidebar Footer sample loop link
        HorizontalDivider(color = MaterialTheme.colorScheme.surfaceVariant, thickness = 1.dp)
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .clickable { onSelectVideo(null) }
                .padding(16.dp),
            contentAlignment = Alignment.Center
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                Icon(
                    imageVector = Icons.Default.Refresh,
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.primary,
                    modifier = Modifier.size(14.dp)
                )
                Text(
                    text = "REPLAY INTRODUCTORY LOOP",
                    fontWeight = FontWeight.Bold,
                    fontSize = 11.sp,
                    color = MaterialTheme.colorScheme.primary
                )
            }
        }
    }
}

fun formatDuration(seconds: Int): String {
    val m = seconds / 60
    val s = seconds % 60
    return String.format("%02d:%02d", m, s)
}
