package com.example.sports.feature.details

import androidx.compose.animation.*
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.*
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.sports.core.database.SportRecord
import com.example.sports.core.database.Waypoint
import com.example.sports.feature.auth.AuthViewModel
import com.example.ui.theme.*
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

@OptIn(ExperimentalAnimationApi::class, ExperimentalMaterial3Api::class)
@Composable
fun SportDetailsScreen(
    recordId: Int,
    detailsViewModel: SportDetailsViewModel,
    authViewModel: AuthViewModel,
    onNavigateBack: () -> Unit,
    modifier: Modifier = Modifier
) {
    val record by detailsViewModel.selectedRecord.collectAsState()
    val waypoints by detailsViewModel.waypointsList.collectAsState()
    val isLoading by detailsViewModel.isLoading.collectAsState()
    val useMetric by authViewModel.useMetric.collectAsState()

    val scrollState = rememberScrollState()

    // Trigger loading on active record ID changes
    LaunchedEffect(recordId) {
        detailsViewModel.loadSelectedRecord(recordId)
    }

    Scaffold(
        modifier = modifier.fillMaxSize(),
        containerColor = SportDarkBg,
        topBar = {
            TopAppBar(
                title = {
                    Text(
                        text = record?.name ?: "运动详情分析",
                        fontSize = 16.sp,
                        fontWeight = FontWeight.Bold,
                        color = SportTextBright
                    )
                },
                navigationIcon = {
                    IconButton(
                        onClick = onNavigateBack,
                        modifier = Modifier.testTag("details_back")
                    ) {
                        Icon(Icons.Default.ArrowBack, contentDescription = "Back", tint = SportTextBright)
                    }
                },
                colors = TopAppBarDefaults.topAppBarColors(containerColor = SportDarkBg)
            )
        }
    ) { innerPadding ->
        if (isLoading) {
            Box(
                modifier = Modifier.fillMaxSize().padding(innerPadding),
                contentAlignment = Alignment.Center
            ) {
                CircularProgressIndicator(color = SportPrimary)
            }
        } else if (record == null) {
            Box(
                modifier = Modifier.fillMaxSize().padding(innerPadding),
                contentAlignment = Alignment.Center
            ) {
                Text(text = "未找到记录或已被删除", color = SportTextSub, fontSize = 14.sp)
            }
        } else {
            val validRecord = record!!
            
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(innerPadding)
                    .verticalScroll(scrollState)
                    .padding(horizontal = 16.dp),
                verticalArrangement = Arrangement.spacedBy(20.dp)
            ) {
                // 1. Interactive Core Track Bounds preview
                Text(
                    text = "轨迹缩略地图",
                    fontSize = 14.sp,
                    fontWeight = FontWeight.Bold,
                    color = SportTextBright
                )

                Card(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(200.dp)
                        .clip(RoundedCornerShape(14.dp)),
                    colors = CardDefaults.cardColors(containerColor = SportCardBg)
                ) {
                    Box(modifier = Modifier.fillMaxSize()) {
                        // Drawing overall bounds of GPS waypoint lists
                        Canvas(modifier = Modifier.fillMaxSize().padding(16.dp)) {
                            if (waypoints.isNotEmpty()) {
                                val minLat = waypoints.minOf { it.latitude }
                                val maxLat = waypoints.maxOf { it.latitude }
                                val minLng = waypoints.minOf { it.longitude }
                                val maxLng = waypoints.maxOf { it.longitude }

                                val dLat = maxLat - minLat
                                val dLng = maxLng - minLng

                                // Establish scale multipliers to fit canvas sizes safely
                                val scaleX = size.width / (if (dLng == 0.0) 1.0 else dLng).toFloat()
                                val scaleY = size.height / (if (dLat == 0.0) 1.0 else dLat).toFloat()
                                val fitScale = (if (scaleX < scaleY) scaleX else scaleY) * 0.85f

                                // Compensate centering offsets
                                val mapCenterX = size.width / 2
                                val mapCenterY = size.height / 2
                                val geoCenterX = (minLng + maxLng) / 2
                                val geoCenterY = (minLat + maxLat) / 2

                                val path = Path()
                                for ((index, wp) in waypoints.withIndex()) {
                                    val x = (mapCenterX + (wp.longitude - geoCenterX) * fitScale).toFloat()
                                    // Invert as Y goes downwards in canvas coordinate spaces
                                    val y = (mapCenterY - (wp.latitude - geoCenterY) * fitScale).toFloat()

                                    if (index == 0) {
                                        path.moveTo(x, y)
                                    } else {
                                        path.lineTo(x, y)
                                    }
                                }

                                // Glowing sport routes lines
                                drawPath(
                                    path = path,
                                    color = (if (validRecord.sportType == "Cycling") SportPrimary else SportAccentBlue).copy(alpha = 0.25f),
                                    style = Stroke(width = 8.dp.toPx(), cap = StrokeCap.Round, join = StrokeJoin.Round)
                                )
                                drawPath(
                                    path = path,
                                    color = if (validRecord.sportType == "Cycling") SportPrimary else SportAccentBlue,
                                    style = Stroke(width = 3.dp.toPx(), cap = StrokeCap.Round, join = StrokeJoin.Round)
                                )

                                // Highlight start (green) & end (red) waypoints
                                val startWp = waypoints.first()
                                val startX = (mapCenterX + (startWp.longitude - geoCenterX) * fitScale).toFloat()
                                val startY = (mapCenterY - (startWp.latitude - geoCenterY) * fitScale).toFloat()
                                drawCircle(Color.Green, radius = 6.dp.toPx(), center = Offset(startX, startY))
                                drawCircle(Color.White, radius = 2.dp.toPx(), center = Offset(startX, startY))

                                val endWp = waypoints.last()
                                val endX = (mapCenterX + (endWp.longitude - geoCenterX) * fitScale).toFloat()
                                val endY = (mapCenterY - (endWp.latitude - geoCenterY) * fitScale).toFloat()
                                drawCircle(Color.Red, radius = 6.dp.toPx(), center = Offset(endX, endY))
                                drawCircle(Color.White, radius = 2.dp.toPx(), center = Offset(endX, endY))
                            } else {
                                drawLine(
                                    color = SportDivider,
                                    start = Offset(0f, 0f),
                                    end = Offset(size.width, size.height),
                                    strokeWidth = 2f
                                )
                            }
                        }
                        
                        // Small indicator tags
                        Row(
                            modifier = Modifier
                                .align(Alignment.BottomStart)
                                .padding(12.dp),
                            horizontalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            MapMarkerTag(color = Color.Green, label = "起点")
                            MapMarkerTag(color = Color.Red, label = "终点")
                        }
                        
                        Text(
                            text = "Mapbox Trace Outline V2.4",
                            fontSize = 8.sp,
                            fontFamily = FontFamily.Monospace,
                            color = SportTextSub,
                            modifier = Modifier.align(Alignment.BottomEnd).padding(12.dp)
                        )
                    }
                }

                // 2. Metrics Statistics Columns Overlay grid
                Text(
                    text = "专业运动数据",
                    fontSize = 14.sp,
                    fontWeight = FontWeight.Bold,
                    color = SportTextBright
                )

                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        val distKm = validRecord.totalDistance / 1000.0
                        val dispDist = if (useMetric) distKm else distKm * 0.621371
                        DetailMetricGridItem(
                            label = "运动距离",
                            value = String.format(Locale.getDefault(), "%.2f km", dispDist),
                            icon = Icons.Default.TrendingFlat,
                            modifier = Modifier.weight(1f)
                        )
                        DetailMetricGridItem(
                            label = "耗时",
                            value = formatDuration(validRecord.totalDuration),
                            icon = Icons.Default.Timer,
                            modifier = Modifier.weight(1f)
                        )
                    }
                    
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        val dispAvgSpeed = if (useMetric) validRecord.avgSpeed else validRecord.avgSpeed * 0.621371
                        val dispMaxSpeed = if (useMetric) validRecord.maxSpeed else validRecord.maxSpeed * 0.621371
                        val sUnit = if (useMetric) "km/h" else "mph"
                        DetailMetricGridItem(
                            label = "平均 / 最高时速",
                            value = String.format(Locale.getDefault(), "%.1f / %.1f %s", dispAvgSpeed, dispMaxSpeed, sUnit),
                            icon = Icons.Default.Speed,
                            modifier = Modifier.weight(1f)
                        )
                        DetailMetricGridItem(
                            label = "平均 / 最高心率",
                            value = "${validRecord.avgHeartRate} / ${validRecord.maxHeartRate} bpm",
                            icon = Icons.Default.Favorite,
                            modifier = Modifier.weight(1f)
                        )
                    }

                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        DetailMetricGridItem(
                            label = "平均 / 最高踏频",
                            value = "${validRecord.avgCadence} / ${validRecord.maxCadence} rpm",
                            icon = Icons.Default.Refresh,
                            modifier = Modifier.weight(1f)
                        )
                        val dispClimb = if (useMetric) validRecord.totalElevationGain else validRecord.totalElevationGain * 3.28084
                        DetailMetricGridItem(
                            label = "累计爬升记录",
                            value = String.format(Locale.getDefault(), "%.0f %s", dispClimb, if (useMetric) "m" else "ft"),
                            icon = Icons.Default.TrendingUp,
                            modifier = Modifier.weight(1f)
                        )
                    }
                }

                // ----------------------------------------------------
                // 3. Dynamic Visual Charts Canvas (Professional telemetry plotting)
                // ----------------------------------------------------
                Text(
                    text = "时速与爬高趋势图",
                    fontSize = 14.sp,
                    fontWeight = FontWeight.Bold,
                    color = SportTextBright
                )

                // A. Interactive Speed Telemetry Chart
                Card(
                    modifier = Modifier.fillMaxWidth(),
                    colors = CardDefaults.cardColors(containerColor = SportCardBg)
                ) {
                    Column(modifier = Modifier.padding(16.dp)) {
                        Text(
                            text = "速度曲线图 (Speed, km/h)",
                            fontSize = 11.sp,
                            fontWeight = FontWeight.Bold,
                            color = SportAccentBlue,
                            fontFamily = FontFamily.Monospace
                        )
                        Spacer(modifier = Modifier.height(12.dp))
                        
                        Box(
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(120.dp)
                        ) {
                            Canvas(modifier = Modifier.fillMaxSize()) {
                                val chartPoints = waypoints.map { it.speed.toFloat() }
                                if (chartPoints.isNotEmpty()) {
                                    val maxVal = chartPoints.maxOrNull() ?: 40f
                                    val safeMax = if (maxVal == 0f) 40f else maxVal * 1.15f
                                    val path = Path()

                                    val scaleX = size.width / (chartPoints.size - 1).toFloat()
                                    val scaleY = size.height / safeMax

                                    for ((index, value) in chartPoints.withIndex()) {
                                        val x = index * scaleX
                                        val y = size.height - (value * scaleY)

                                        if (index == 0) {
                                            path.moveTo(x, y)
                                        } else {
                                            path.lineTo(x, y)
                                        }
                                    }

                                    // Drawing chart grid lines
                                    val dottedGrid = 30.dp.toPx()
                                    for (yGrid in 0..size.height.toInt() step dottedGrid.toInt()) {
                                        drawLine(
                                            color = SportDivider.copy(alpha = 0.5f),
                                            start = Offset(0f, yGrid.toFloat()),
                                            end = Offset(size.width, yGrid.toFloat()),
                                            strokeWidth = 1f
                                        )
                                    }

                                    // Render line shadow gradient
                                    val shadowPath = Path().apply {
                                        addPath(path)
                                        lineTo(size.width, size.height)
                                        lineTo(0f, size.height)
                                        close()
                                    }
                                    drawPath(
                                        path = shadowPath,
                                        brush = Brush.verticalGradient(
                                            colors = listOf(SportAccentBlue.copy(alpha = 0.25f), Color.Transparent)
                                        )
                                    )

                                    // Draw path line
                                    drawPath(
                                        path = path,
                                        color = SportAccentBlue,
                                        style = Stroke(width = 2.dp.toPx(), cap = StrokeCap.Round)
                                    )
                                }
                            }
                        }
                    }
                }

                // B. Elegant Mountain Elevation Climb Profile Chart
                Card(
                    modifier = Modifier.fillMaxWidth(),
                    colors = CardDefaults.cardColors(containerColor = SportCardBg)
                ) {
                    Column(modifier = Modifier.padding(16.dp)) {
                        Text(
                            text = "高度剖面图 (Elevation, meters)",
                            fontSize = 11.sp,
                            fontWeight = FontWeight.Bold,
                            color = SportAccentGreen,
                            fontFamily = FontFamily.Monospace
                        )
                        Spacer(modifier = Modifier.height(12.dp))

                        Box(
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(120.dp)
                        ) {
                            Canvas(modifier = Modifier.fillMaxSize()) {
                                val altPoints = waypoints.map { it.altitude.toFloat() }
                                if (altPoints.isNotEmpty()) {
                                    val minVal = altPoints.minOrNull() ?: 0f
                                    val maxVal = altPoints.maxOrNull() ?: 1200f
                                    val altDiff = maxVal - minVal
                                    val safeDiff = if (altDiff == 0f) 100f else altDiff * 1.2f
                                    
                                    val path = Path()
                                    val scaleX = size.width / (altPoints.size - 1).toFloat()
                                    val scaleY = size.height / safeDiff

                                    for ((index, value) in altPoints.withIndex()) {
                                        val x = index * scaleX
                                        // Render base offsets
                                        val relativeVal = value - minVal + (safeDiff * 0.1f)
                                        val y = size.height - (relativeVal * scaleY)

                                        if (index == 0) {
                                            path.moveTo(x, y)
                                        } else {
                                            path.lineTo(x, y)
                                        }
                                    }

                                    // Gridlines
                                    val dottedGrid = 30.dp.toPx()
                                    for (yGrid in 0..size.height.toInt() step dottedGrid.toInt()) {
                                        drawLine(
                                            color = SportDivider.copy(alpha = 0.5f),
                                            start = Offset(0f, yGrid.toFloat()),
                                            end = Offset(size.width, yGrid.toFloat()),
                                            strokeWidth = 1f
                                        )
                                    }

                                    // Dynamic filled linear slope profiles
                                    val shadowPath = Path().apply {
                                        addPath(path)
                                        lineTo(size.width, size.height)
                                        lineTo(0f, size.height)
                                        close()
                                    }
                                    drawPath(
                                        path = shadowPath,
                                        brush = Brush.verticalGradient(
                                            colors = listOf(SportAccentGreen.copy(alpha = 0.3f), Color.Transparent)
                                        )
                                    )

                                    drawPath(
                                        path = path,
                                        color = SportAccentGreen,
                                        style = Stroke(width = 2.5.dp.toPx(), cap = StrokeCap.Round)
                                    )
                                }
                            }
                        }
                    }
                }

                // 4. Simulated AI Workout Coach Analytics advice (Sport metrics analysis)
                Text(
                    text = "iGPSPORT AI 骑行教练建议",
                    fontSize = 14.sp,
                    fontWeight = FontWeight.Bold,
                    color = SportTextBright
                )

                Card(
                    modifier = Modifier.fillMaxWidth(),
                    colors = CardDefaults.cardColors(containerColor = SportCardBg),
                    shape = RoundedCornerShape(12.dp)
                ) {
                    Column(modifier = Modifier.padding(16.dp)) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Box(
                                modifier = Modifier
                                    .size(28.dp)
                                    .clip(CircleShape)
                                    .background(SportPrimary.copy(alpha = 0.15f)),
                                contentAlignment = Alignment.Center
                            ) {
                                Icon(
                                    Icons.Default.Sports,
                                    contentDescription = "Coach AI",
                                    tint = SportPrimary,
                                    modifier = Modifier.size(16.dp)
                                )
                            }
                            Spacer(modifier = Modifier.width(10.dp))
                            Text(
                                text = "智能骑行教练 • 数据报告反馈",
                                fontSize = 12.sp,
                                fontWeight = FontWeight.Bold,
                                color = SportTextBright
                            )
                        }

                        Spacer(modifier = Modifier.height(12.dp))

                        val coachAdvice = remember(validRecord) { getSimulatedCoachRecommendation(validRecord) }
                        Text(
                            text = coachAdvice,
                            fontSize = 12.sp,
                            color = SportTextSub,
                            lineHeight = 18.sp
                        )
                    }
                }
                
                Spacer(modifier = Modifier.height(30.dp))
            }
        }
    }
}

@Composable
fun MapMarkerTag(color: Color, label: String) {
    Row(
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(4.dp),
        modifier = Modifier
            .clip(RoundedCornerShape(4.dp))
            .background(Color.Black.copy(alpha = 0.6f))
            .padding(horizontal = 6.dp, vertical = 2.dp)
    ) {
        Box(
            modifier = Modifier
                .size(6.dp)
                .clip(CircleShape)
                .background(color)
        )
        Text(text = label, color = Color.White, fontSize = 9.sp, fontWeight = FontWeight.Bold)
    }
}

@Composable
fun DetailMetricGridItem(
    label: String,
    value: String,
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    modifier: Modifier = Modifier
) {
    Card(
        modifier = modifier.height(68.dp),
        colors = CardDefaults.cardColors(containerColor = SportCardBg)
    ) {
        Row(
            modifier = Modifier
                .fillMaxSize()
                .padding(12.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Box(
                modifier = Modifier
                    .size(36.dp)
                    .clip(CircleShape)
                    .background(SportDarkBg),
                contentAlignment = Alignment.Center
            ) {
                Icon(icon, contentDescription = label, tint = SportPrimary, modifier = Modifier.size(18.dp))
            }
            Column {
                Text(text = label, color = SportTextSub, fontSize = 9.sp, fontWeight = FontWeight.Bold)
                Text(
                    text = value,
                    color = SportTextBright,
                    fontSize = 13.sp,
                    fontWeight = FontWeight.Bold,
                    fontFamily = FontFamily.Monospace,
                    maxLines = 1
                )
            }
        }
    }
}

fun formatDuration(seconds: Long): String {
    val h = seconds / 3600
    val m = (seconds % 3600) / 60
    val s = seconds % 60
    return String.format(Locale.getDefault(), "%02d:%02d:%02d", h, m, s)
}

fun getSimulatedCoachRecommendation(record: SportRecord): String {
    return if (record.sportType == "Cycling") {
        if (record.totalElevationGain > 300.0) {
            "本次骑行分析：你的有氧区间占比达到 68%，爬坡部分的踏频稳定（均值 ${record.avgCadence} rpm）表现合理。然而在倾角大于 6% 的阶段，你的心率飙升至 ${record.maxHeartRate} bpm 触及无氧耐力极限。建议在极陡坡道调整齿轮比，维持踏频在 80 rpm 以上，能有效延缓大腿乳酸堆积并降低心肺过载负荷。"
        } else {
            "本次骑行分析：本次平面高效率有氧拉练。整体平均速度维持在 ${String.format(Locale.getDefault(), "%.1f km/h", record.avgSpeed)}。由于平原骑行阻力小，踏频稳定性强，在最后冲刺心率维持得非常好，证明你的有氧耐力功底扎实。下阶段练习可以增加 5-10 秒的高速抗阻间歇性冲刺，以此提升肌纤维的无氧爆发能级。"
        }
    } else {
        "本次跑步分析：配速过渡十分顺滑，平均步频达到 ${record.avgCadence} spm 符合竞技跑姿需求。心率基本锁死在混氧耐力区间，这对于提升最大摄氧量支撑极大。后期心率略微上飘通常意味着局部脱水，建议在进行半小时以上的跑步训练前加入含电解质的小量补水方案。"
    }
}
