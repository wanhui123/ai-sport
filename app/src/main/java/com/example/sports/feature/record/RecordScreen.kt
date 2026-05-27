package com.example.sports.feature.record

import androidx.compose.animation.*
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectDragGestures
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.*
import androidx.compose.ui.graphics.*
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import com.example.sports.core.database.SportRecord
import com.example.sports.feature.auth.AuthViewModel
import com.example.ui.theme.*
import java.util.Locale
import kotlin.math.*

@OptIn(ExperimentalAnimationApi::class)
@Composable
fun RecordScreen(
    recordViewModel: RecordViewModel,
    authViewModel: AuthViewModel,
    onNavigateBackToHome: () -> Unit,
    modifier: Modifier = Modifier
) {
    val recordState by recordViewModel.recordState.collectAsState()
    val waypoints by recordViewModel.waypoints.collectAsState()
    val sportType by recordViewModel.sportType.collectAsState()
    val elapsedSec by recordViewModel.elapsedSeconds.collectAsState()
    val speed by recordViewModel.currentSpeed.collectAsState()
    val hr by recordViewModel.currentHeartRate.collectAsState()
    val cadence by recordViewModel.currentCadence.collectAsState()
    val altitude by recordViewModel.currentAltitude.collectAsState()
    val distance by recordViewModel.totalDistance.collectAsState()
    val climbs by recordViewModel.totalElevationGain.collectAsState()
    
    val mapZoom by recordViewModel.mapZoom.collectAsState()
    val mapLat by recordViewModel.mapCenterLat.collectAsState()
    val mapLng by recordViewModel.mapCenterLng.collectAsState()
    val isAutoCentered by recordViewModel.isAutoCentered.collectAsState()
    val useMocks by recordViewModel.useGPSMocks.collectAsState()
    val useMetric by authViewModel.useMetric.collectAsState()

    var showSaveDialog by remember { mutableStateOf(false) }
    var inputSessionName by remember { mutableStateOf("") }

    // Navigation back triggers on success save
    LaunchedEffect(recordState) {
        if (recordState is RecordState.Saved) {
            recordViewModel.resetStateToIdle()
            onNavigateBackToHome()
        }
    }

    Box(
        modifier = modifier
            .fillMaxSize()
            .background(SportDarkBg)
    ) {
        // ----------------------------------------------------
        // 1. Interactive Vector GIS Map Canvas (Mock Mapbox Pro)
        // ----------------------------------------------------
        InteractiveMapboxCanvas(
            waypoints = waypoints,
            zoom = mapZoom,
            centerLat = mapLat,
            centerLng = mapLng,
            sportType = sportType,
            modifier = Modifier.fillMaxSize()
        )

        // ----------------------------------------------------
        // 2. Map Controls (Zoom In/Out, Center, Simulation toggler)
        // ----------------------------------------------------
        Column(
            modifier = Modifier
                .align(Alignment.CenterEnd)
                .padding(end = 16.dp, top = 80.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            MapCircularButton(
                icon = Icons.Default.Add,
                description = "Zoom In",
                onClick = { recordViewModel.zoomIn() },
                modifier = Modifier.testTag("zoom_in")
            )
            MapCircularButton(
                icon = Icons.Default.Remove,
                description = "Zoom Out",
                onClick = { recordViewModel.zoomOut() },
                modifier = Modifier.testTag("zoom_out")
            )
            MapCircularButton(
                icon = Icons.Default.MyLocation,
                description = "Auto Center",
                tint = if (isAutoCentered) SportPrimary else SportTextSub,
                onClick = { recordViewModel.toggleAutoCenter() },
                modifier = Modifier.testTag("auto_center")
            )
            MapCircularButton(
                icon = if (useMocks) Icons.Default.DirectionsBike else Icons.Default.GpsFixed,
                description = "GPS Input Mode",
                tint = if (useMocks) SportAccentGreen else SportAccentBlue,
                onClick = { recordViewModel.toggleMockGPS() },
                modifier = Modifier.testTag("toggle_input")
            )
        }

        // Title and Back button overlay
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .statusBarsPadding()
                .padding(horizontal = 16.dp, vertical = 8.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Box(
                modifier = Modifier
                    .size(40.dp)
                    .clip(CircleShape)
                    .background(SportCardBg.copy(alpha = 0.85f))
                    .clickable { onNavigateBackToHome() },
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    Icons.Default.ArrowBack,
                    contentDescription = "Back",
                    tint = SportTextBright
                )
            }

            Card(
                colors = CardDefaults.cardColors(containerColor = SportCardBg.copy(alpha = 0.85f)),
                shape = RoundedCornerShape(20.dp),
                modifier = Modifier.height(36.dp)
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxHeight()
                        .padding(horizontal = 14.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.Center
                ) {
                    Box(
                        modifier = Modifier
                            .size(8.dp)
                            .clip(CircleShape)
                            .background(if (recordState is RecordState.Active) SportPrimary else SportTextSub)
                    )
                    Spacer(modifier = Modifier.width(6.dp))
                    Text(
                        text = if (recordState is RecordState.Active) "正在记录: ${if (sportType == "Cycling") "骑行" else "跑"}" else "排好队列",
                        fontSize = 12.sp,
                        fontWeight = FontWeight.Bold,
                        color = SportTextBright
                    )
                }
            }
            
            // Dummy decorative placeholder for layout balance
            Spacer(modifier = Modifier.width(40.dp))
        }

        // ----------------------------------------------------
        // 3. Top Metrics Dashboard Panel (Digital Telemetry computer overlay)
        // ----------------------------------------------------
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .align(Alignment.TopCenter)
                .padding(top = 110.dp)
                .padding(horizontal = 16.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            // Main Huge Speed/Duration metric
            Card(
                colors = CardDefaults.cardColors(containerColor = SportCardBg.copy(alpha = 0.9f)),
                shape = RoundedCornerShape(16.dp),
                border = BorderStroke(1.dp, SportDivider.copy(alpha = 0.5f))
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(20.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    // Speed field
                    Column {
                        val dispSpeed = if (useMetric) speed else speed * 0.621371
                        Text(
                            text = String.format(Locale.getDefault(), "%.1f", dispSpeed),
                            fontSize = 44.sp,
                            fontWeight = FontWeight.Black,
                            fontFamily = FontFamily.Monospace,
                            color = if (sportType == "Cycling") SportPrimary else SportAccentBlue
                        )
                        Text(
                            text = "当前时速 (${if (useMetric) "km/h" else "mph"})",
                            fontSize = 10.sp,
                            color = SportTextSub,
                            fontWeight = FontWeight.Bold
                        )
                    }

                    // Divider
                    Box(modifier = Modifier.width(1.dp).height(50.dp).background(SportDivider))

                    // Distance field
                    Column {
                        val dispDist = if (useMetric) distance / 1000.0 else (distance / 1000.0) * 0.621371
                        Text(
                            text = String.format(Locale.getDefault(), "%.2f", dispDist),
                            fontSize = 32.sp,
                            fontWeight = FontWeight.Bold,
                            fontFamily = FontFamily.Monospace,
                            color = SportTextBright
                        )
                        Text(
                            text = "骑行里程 (${if (useMetric) "km" else "mi"})",
                            fontSize = 10.sp,
                            color = SportTextSub,
                            fontWeight = FontWeight.Bold
                        )
                    }

                    // Divider
                    Box(modifier = Modifier.width(1.dp).height(50.dp).background(SportDivider))

                    // Elapsed Time field
                    Column {
                        Text(
                            text = formatDuration(elapsedSec),
                            fontSize = 32.sp,
                            fontWeight = FontWeight.Bold,
                            fontFamily = FontFamily.Monospace,
                            color = SportAccentGreen
                        )
                        Text(
                            text = "运动耗时 (S)",
                            fontSize = 10.sp,
                            color = SportTextSub,
                            fontWeight = FontWeight.Bold
                        )
                    }
                }
            }

            // Secondary metrics panel (Heart Rate, Cadence, Elevation)
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                SensorMetricCard(
                    title = "心率",
                    value = if (hr > 0) "$hr bpm" else "-- bpm",
                    icon = Icons.Default.Favorite,
                    tint = Color.Red,
                    modifier = Modifier.weight(1f)
                )
                SensorMetricCard(
                    title = "踏频",
                    value = if (cadence > 0) "$cadence rpm" else "-- rpm",
                    icon = Icons.Default.DirectionsRun,
                    tint = SportAccentGreen,
                    modifier = Modifier.weight(1f)
                )
                val displayAlt = if (useMetric) altitude else altitude * 3.28084
                SensorMetricCard(
                    title = "当前海拔",
                    value = String.format(Locale.getDefault(), "%.0f %s", displayAlt, if (useMetric) "m" else "ft"),
                    icon = Icons.Default.FilterHdr,
                    tint = SportAccentBlue,
                    modifier = Modifier.weight(1f)
                )
            }
        }

        // ----------------------------------------------------
        // 4. Bottom Active Controller Buttons (Tactile FAB panel)
        // ----------------------------------------------------
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .navigationBarsPadding()
                .align(Alignment.BottomCenter)
                .padding(bottom = 24.dp, start = 24.dp, end = 24.dp),
            contentAlignment = Alignment.Center
        ) {
            when (recordState) {
                is RecordState.Idle -> {
                    // Big Start Button
                    FloatingActionButton(
                        onClick = { recordViewModel.startSession(sportType) },
                        containerColor = SportPrimary,
                        modifier = Modifier
                            .size(72.dp)
                            .testTag("start_record_btn"),
                        shape = CircleShape
                    ) {
                        Icon(
                            Icons.Default.PlayArrow,
                            contentDescription = "Start Ride",
                            tint = Color.White,
                            modifier = Modifier.size(36.dp)
                        )
                    }
                }

                is RecordState.Active -> {
                    // Active recording: provides PAUSE button
                    FloatingActionButton(
                        onClick = { recordViewModel.pauseSession() },
                        containerColor = Color.Yellow,
                        modifier = Modifier
                            .size(72.dp)
                            .testTag("pause_record_btn"),
                        shape = CircleShape
                    ) {
                        Icon(
                            Icons.Default.Pause,
                            contentDescription = "Pause Ride",
                            tint = Color.Black,
                            modifier = Modifier.size(36.dp)
                        )
                    }
                }

                is RecordState.Paused -> {
                    // Paused recording: provides RESUME & STOP buttons split
                    Row(
                        modifier = Modifier.wrapContentSize(),
                        horizontalArrangement = Arrangement.spacedBy(32.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        // Stop & save button (Orange highlight)
                        FloatingActionButton(
                            onClick = {
                                inputSessionName = if (sportType == "Cycling") "瑞士格里姆瑟尔爬坡" else "清晨户外跑"
                                showSaveDialog = true
                            },
                            containerColor = Color.Red,
                            modifier = Modifier
                                .size(64.dp)
                                .testTag("stop_record_btn"),
                            shape = CircleShape
                        ) {
                            Icon(
                                Icons.Default.Stop,
                                contentDescription = "Stop & Save Ride",
                                tint = Color.White,
                                modifier = Modifier.size(30.dp)
                            )
                        }

                        // Play/Resume button (Orange highlights)
                        FloatingActionButton(
                            onClick = { recordViewModel.resumeSession() },
                            containerColor = SportAccentGreen,
                            modifier = Modifier
                                .size(72.dp)
                                .testTag("resume_record_btn"),
                            shape = CircleShape
                        ) {
                            Icon(
                                Icons.Default.PlayArrow,
                                contentDescription = "Resume Ride",
                                tint = Color.Black,
                                modifier = Modifier.size(36.dp)
                            )
                        }
                    }
                }
                else -> {}
            }
        }

        // ----------------------------------------------------
        // 5. Save Modal Prompt Box
        // ----------------------------------------------------
        if (showSaveDialog) {
            Dialog(onDismissRequest = { showSaveDialog = false }) {
                Card(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(16.dp),
                    colors = CardDefaults.cardColors(containerColor = SportCardBg),
                    shape = RoundedCornerShape(16.dp)
                ) {
                    Column(
                        modifier = Modifier.padding(20.dp),
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.spacedBy(16.dp)
                    ) {
                        Text(
                            text = "保存本次运动",
                            fontSize = 18.sp,
                            fontWeight = FontWeight.Bold,
                            color = SportTextBright
                        )
                        
                        Text(
                            text = "恭喜你完成骑行！累计里程为 ${String.format(Locale.getDefault(), "%.2f km", distance/1000.0)}。请为本运动命名。",
                            fontSize = 12.sp,
                            color = SportTextSub,
                            textAlign = TextAlign.Center
                        )

                        OutlinedTextField(
                            value = inputSessionName,
                            onValueChange = { inputSessionName = it },
                            label = { Text("运动名称") },
                            modifier = Modifier.fillMaxWidth().testTag("session_name_input"),
                            colors = transparentFieldColors()
                        )

                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(12.dp)
                        ) {
                            OutlinedButton(
                                onClick = { showSaveDialog = false },
                                modifier = Modifier.weight(1f),
                                colors = ButtonDefaults.outlinedButtonColors(contentColor = SportPrimary)
                            ) {
                                Text("取消")
                            }

                            Button(
                                onClick = {
                                    showSaveDialog = false
                                    recordViewModel.stopAndPersistSession(inputSessionName)
                                },
                                modifier = Modifier.weight(1.5f),
                                colors = ButtonDefaults.buttonColors(containerColor = SportPrimary)
                            ) {
                                Text("保存并存入Room")
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
fun InteractiveMapboxCanvas(
    waypoints: List<com.example.sports.core.database.Waypoint>,
    zoom: Float,
    centerLat: Double,
    centerLng: Double,
    sportType: String,
    modifier: Modifier = Modifier
) {
    // Dynamic offsets for interactive dragging of the simulated Mapbox vector graphics
    var dragOffsetX by remember { mutableStateOf(0f) }
    var dragOffsetY by remember { mutableStateOf(0f) }

    // When GPS tracking centers, release manual drag offsets
    LaunchedEffect(centerLat, centerLng) {
        dragOffsetX = 0f
        dragOffsetY = 0f
    }

    Box(
        modifier = modifier
            .background(Color(0xFFF2F2F2)) // Soft Light Grayish-White Map base
            .pointerInput(centerLat, centerLng) {
                detectDragGestures { change, dragAmount ->
                    change.consume()
                    dragOffsetX += dragAmount.x
                    dragOffsetY += dragAmount.y
                }
            }
    ) {
        Canvas(modifier = Modifier.fillMaxSize()) {
            val scaleFactor = (2.0.pow((zoom - 12.0).toDouble()) * 300.0).toFloat()
            val cx = size.width / 2 + dragOffsetX
            val cy = size.height / 2 + dragOffsetY

            // ----------------------------------------------------
            // A. Draw Geographical Grid lines / Graticules
            // ----------------------------------------------------
            val gridSpacing = 80.dp.toPx()
            val gridColor = Color(0xFFE2E8F0)
            for (x in -2000 until 2000 step gridSpacing.toInt()) {
                val gridX = cx + x
                if (gridX in 0f..size.width) {
                    drawLine(gridColor, Offset(gridX, 0f), Offset(gridX, size.height), strokeWidth = 1f)
                }
            }
            for (y in -2000 until 2000 step gridSpacing.toInt()) {
                val gridY = cy + y
                if (gridY in 0f..size.height) {
                    drawLine(gridColor, Offset(0f, gridY), Offset(size.width, gridY), strokeWidth = 1f)
                }
            }

            // ----------------------------------------------------
            // B. Draw Topographical Hill contours or Forests
            // ----------------------------------------------------
            drawCircle(
                color = Color(0xFFC0F2C0).copy(alpha = 0.3f), // Soft forest polygon
                center = Offset(cx - 300f, cy + 400f),
                radius = 350f
            )
            drawCircle(
                color = Color(0xFFDBEAFE).copy(alpha = 0.4f), // Soft scenic lake body
                center = Offset(cx + 400f, cy - 300f),
                radius = 280f
            )

            // Contours of altitude climbs
            drawCircle(
                color = Color(0xFFE2E8F0).copy(alpha = 0.5f),
                center = Offset(cx, cy),
                style = Stroke(width = 1.dp.toPx(), pathEffect = PathEffect.dashPathEffect(floatArrayOf(10f, 10f), 0f)),
                radius = 400f
            )

            // ----------------------------------------------------
            // C. Draw Vector Scenic Trails and Highways
            // ----------------------------------------------------
            val highwayPaint = Color(0xFFCBD5E1)
            // Highway 1
            drawLine(
                color = highwayPaint,
                start = Offset(cx - 1000f, cy - 400f),
                end = Offset(cx + 1000f, cy + 800f),
                strokeWidth = 12f
            )
            // Mountain trail curvy path
            val scenicPath = Path().apply {
                moveTo(cx - 800f, cy + 800f)
                quadraticTo(cx - 300f, cy - 100f, cx + 200f, cy + 500f)
                quadraticTo(cx + 600f, cy + 1000f, cx + 1000f, cy - 600f)
            }
            drawPath(
                path = scenicPath,
                color = Color(0xFF94A3B8),
                style = Stroke(width = 6f)
            )

            // ----------------------------------------------------
            // D. Draw Active GPS Trail Track
            // ----------------------------------------------------
            if (waypoints.isNotEmpty()) {
                val path = Path()
                
                // Track plotting relative to current centered location
                for ((index, wp) in waypoints.withIndex()) {
                    // Scale lat/lng offsets to pixels
                    val dLng = (wp.longitude - centerLng).toFloat()
                    val dLat = (wp.latitude - centerLat).toFloat()

                    val targetX = cx + dLng * scaleFactor
                    val targetY = cy - dLat * scaleFactor // Invert Latitude direction

                    if (index == 0) {
                        path.moveTo(targetX, targetY)
                    } else {
                        path.lineTo(targetX, targetY)
                    }
                }

                // Neon glow outline and secondary shadows represent map tracing
                drawPath(
                    path = path,
                    color = (if (sportType == "Cycling") SportPrimary else SportAccentBlue).copy(alpha = 0.3f),
                    style = Stroke(width = 10.dp.toPx(), cap = StrokeCap.Round, join = StrokeJoin.Round)
                )
                drawPath(
                    path = path,
                    color = if (sportType == "Cycling") SportPrimary else SportAccentBlue,
                    style = Stroke(width = 4.dp.toPx(), cap = StrokeCap.Round, join = StrokeJoin.Round)
                )

                // ----------------------------------------------------
                // E. Pulsating Active location indicator with radar
                // ----------------------------------------------------
                waypoints.lastOrNull()?.let { lastWp ->
                    val dLng = (lastWp.longitude - centerLng).toFloat()
                    val dLat = (lastWp.latitude - centerLat).toFloat()
                    val activePtX = cx + dLng * scaleFactor
                    val activePtY = cy - dLat * scaleFactor

                    // Soft radar radius
                    val pulseRadius = 32.dp.toPx()
                    drawCircle(
                        color = (if (sportType == "Cycling") SportPrimary else SportAccentBlue).copy(alpha = 0.15f),
                        center = Offset(activePtX, activePtY),
                        radius = pulseRadius
                    )
                    
                    // Dark rim
                    drawCircle(
                        color = Color.White,
                        center = Offset(activePtX, activePtY),
                        radius = 8.dp.toPx()
                    )
                    drawCircle(
                        color = if (sportType == "Cycling") SportPrimary else SportAccentBlue,
                        center = Offset(activePtX, activePtY),
                        radius = 5.dp.toPx()
                    )
                }
            } else {
                // Draw map default center positioning when session hasn't started yet
                drawCircle(
                    color = SportPrimary,
                    center = Offset(cx, cy),
                    radius = 6.dp.toPx()
                )
            }
        }

        // Compass / GPS scale bar indicators
        Column(
            modifier = Modifier
                .align(Alignment.BottomStart)
                .padding(start = 16.dp, bottom = 110.dp),
            verticalArrangement = Arrangement.spacedBy(4.dp)
        ) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Icon(
                    Icons.Default.Navigation,
                    contentDescription = "Compass",
                    tint = SportPrimary,
                    modifier = Modifier.size(14.dp)
                )
                Spacer(modifier = Modifier.width(4.dp))
                Text(
                    text = "GPS 模拟罗盘 N 360°",
                    color = SportTextBright,
                    fontSize = 10.sp,
                    fontFamily = FontFamily.Monospace,
                    fontWeight = FontWeight.Medium
                )
            }
            Text(
                text = "Map Scale • 50m / 格 | Zoom ${String.format(Locale.getDefault(), "%.1f", zoom)}",
                color = SportTextSub,
                fontSize = 9.sp,
                fontFamily = FontFamily.Monospace
            )
        }
    }
}

@Composable
fun MapCircularButton(
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    description: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    tint: Color = SportTextSub
) {
    Box(
        modifier = modifier
            .size(46.dp)
            .clip(CircleShape)
            .background(SportCardBg.copy(alpha = 0.85f))
            .border(1.dp, SportDivider.copy(alpha = 0.4f), CircleShape)
            .clickable { onClick() },
        contentAlignment = Alignment.Center
    ) {
        Icon(
            imageVector = icon,
            contentDescription = description,
            tint = tint,
            modifier = Modifier.size(22.dp)
        )
    }
}

@Composable
fun SensorMetricCard(
    title: String,
    value: String,
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    tint: Color,
    modifier: Modifier = Modifier
) {
    Card(
        colors = CardDefaults.cardColors(containerColor = SportCardBg.copy(alpha = 0.9f)),
        shape = RoundedCornerShape(10.dp),
        border = BorderStroke(0.5.dp, SportDivider.copy(alpha = 0.3f)),
        modifier = modifier
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(vertical = 10.dp, horizontal = 12.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Icon(
                imageVector = icon,
                contentDescription = title,
                tint = tint,
                modifier = Modifier.size(16.dp)
            )
            Column {
                Text(
                    text = title,
                    fontSize = 9.sp,
                    color = SportTextSub
                )
                Text(
                    text = value,
                    fontSize = 13.sp,
                    fontWeight = FontWeight.Bold,
                    color = SportTextBright,
                    fontFamily = FontFamily.Monospace
                )
            }
        }
    }
}

// Converts seconds to format HH:MM:SS
fun formatDuration(seconds: Long): String {
    val h = seconds / 3600
    val m = (seconds % 3600) / 60
    val s = seconds % 60
    return String.format(Locale.getDefault(), "%02d:%02d:%02d", h, m, s)
}

@Composable
fun transparentFieldColors() = OutlinedTextFieldDefaults.colors(
    focusedBorderColor = SportAccentBlue,
    unfocusedBorderColor = SportDivider,
    focusedLabelColor = SportAccentBlue,
    unfocusedLabelColor = SportTextSub,
    focusedTextColor = SportTextBright,
    unfocusedTextColor = SportTextBright,
    cursorColor = SportAccentBlue
)

