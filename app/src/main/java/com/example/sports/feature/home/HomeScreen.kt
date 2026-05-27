package com.example.sports.feature.home

import androidx.compose.animation.*
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowRight
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.sports.core.database.SportRecord
import com.example.sports.feature.auth.AuthViewModel
import com.example.ui.theme.*
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun HomeScreen(
    homeViewModel: HomeViewModel,
    authViewModel: AuthViewModel,
    onStartRecording: (String) -> Unit,
    onViewDetail: (Int) -> Unit,
    onNavigateToProfile: () -> Unit,
    modifier: Modifier = Modifier
) {
    val records by homeViewModel.records.collectAsState()
    val stats by homeViewModel.aggregateStats.collectAsState()
    val isHrConnected by authViewModel.sensorHeartRateConnected.collectAsState()
    val isCadConnected by authViewModel.sensorCadenceConnected.collectAsState()
    val isPowerConnected by authViewModel.sensorPowerConnected.collectAsState()
    val useMetric by authViewModel.useMetric.collectAsState()

    val currentSessionUser = when (val state = authViewModel.uiState.collectAsState().value) {
        is com.example.sports.feature.auth.AuthUiState.Authenticated -> state.nickname
        else -> "骑行智友"
    }

    Scaffold(
        modifier = modifier.fillMaxSize(),
        containerColor = SportDarkBg
    ) { innerPadding ->
        LazyColumn(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding)
                .padding(horizontal = 16.dp),
            verticalArrangement = Arrangement.spacedBy(20.dp)
        ) {
            // 1. Header Greeting Panel
            item {
                Spacer(modifier = Modifier.height(12.dp))
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Column {
                        Text(
                            text = "你好, $currentSessionUser",
                            fontSize = 20.sp,
                            fontWeight = FontWeight.Bold,
                            color = SportTextBright
                        )
                        Text(
                            text = "码表设备就绪 • 点击开启户外骑行",
                            fontSize = 12.sp,
                            color = SportTextSub,
                            fontFamily = FontFamily.Monospace
                        )
                    }
                    
                    // Small user statistics badge / profile icon
                    Box(
                        modifier = Modifier
                            .size(44.dp)
                            .clip(CircleShape)
                            .background(SportCardBg)
                            .clickable { onNavigateToProfile() }
                            .testTag("avatar_btn"),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            Icons.Default.AccountCircle,
                            contentDescription = "User Avatar",
                            tint = SportPrimary,
                            modifier = Modifier.size(32.dp)
                        )
                    }
                }
            }

            // 2. Hardware Accessories Sensor Connection Box
            item {
                Card(
                    modifier = Modifier.fillMaxWidth(),
                    colors = CardDefaults.cardColors(containerColor = SportCardBg),
                    shape = RoundedCornerShape(12.dp)
                ) {
                    Column(modifier = Modifier.padding(14.dp)) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Text(
                                text = "ANT+ / BLE 传感器状态",
                                fontSize = 11.sp,
                                fontWeight = FontWeight.Bold,
                                color = SportTextSub,
                                fontFamily = FontFamily.Monospace,
                                letterSpacing = 1.sp
                            )
                            Icon(
                                Icons.Default.BluetoothConnected,
                                contentDescription = "BLE",
                                tint = SportAccentBlue,
                                modifier = Modifier.size(15.dp)
                            )
                        }
                        
                        Spacer(modifier = Modifier.height(10.dp))
                        
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            SensorIndicator(
                                title = "心率带",
                                isConnected = isHrConnected,
                                onToggle = { authViewModel.toggleSensorHr() },
                                modifier = Modifier.weight(1f)
                            )
                            SensorIndicator(
                                title = "踏频器",
                                isConnected = isCadConnected,
                                onToggle = { authViewModel.toggleSensorCad() },
                                modifier = Modifier.weight(1f)
                            )
                            SensorIndicator(
                                title = "功率计",
                                isConnected = isPowerConnected,
                                onToggle = { authViewModel.toggleSensorPower() },
                                modifier = Modifier.weight(1f)
                            )
                        }
                    }
                }
            }

            // 3. Overall HUD Aggregate stats Grid
            item {
                Text(
                    text = "骑行仪表汇总",
                    fontSize = 14.sp,
                    fontWeight = FontWeight.Bold,
                    color = SportTextBright,
                    modifier = Modifier.padding(bottom = 2.dp)
                )
                
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    // Left large HUD metric
                    val mainDistance = if (useMetric) stats.totalDistanceKm else stats.totalDistanceKm * 0.621371
                    val mainUnitStr = if (useMetric) "KM" else "MILES"
                    Card(
                        modifier = Modifier
                            .weight(1.2f)
                            .height(140.dp),
                        colors = CardDefaults.cardColors(containerColor = SportCardBg)
                    ) {
                        Column(
                            modifier = Modifier
                                .fillMaxSize()
                                .padding(16.dp),
                            verticalArrangement = Arrangement.SpaceBetween
                        ) {
                            Icon(
                                Icons.Default.DirectionsBike,
                                contentDescription = "Distance",
                                tint = SportPrimary,
                                modifier = Modifier.size(24.dp)
                            )
                            Column {
                                Text(
                                    text = String.format(Locale.getDefault(), "%.1f", mainDistance),
                                    fontSize = 32.sp,
                                    fontWeight = FontWeight.Black,
                                    color = SportTextBright,
                                    fontFamily = FontFamily.Monospace
                                )
                                Text(
                                    text = "累计里程 ($mainUnitStr)",
                                    fontSize = 11.sp,
                                    color = SportTextSub,
                                    fontWeight = FontWeight.Bold
                                )
                            }
                        }
                    }

                    // Right column containing remaining details in smaller grids
                    Column(
                        modifier = Modifier
                            .weight(1f)
                            .height(140.dp),
                        verticalArrangement = Arrangement.SpaceBetween
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth().height(64.dp),
                            horizontalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            MiniAggregateCard(
                                title = "骑行次数",
                                value = stats.totalRides.toString(),
                                iconColor = SportAccentBlue,
                                modifier = Modifier.weight(1f)
                            )
                            val hourStr = String.format(Locale.getDefault(), "%.1f", stats.totalHours)
                            MiniAggregateCard(
                                title = "运动时间 (H)",
                                value = hourStr,
                                iconColor = SportAccentGreen,
                                modifier = Modifier.weight(1f)
                            )
                        }
                        
                        val climbVal = if (useMetric) stats.totalElevationGainMeters else stats.totalElevationGainMeters * 3.28084
                        val climbUnit = if (useMetric) "M" else "FT"
                        Card(
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(64.dp),
                            colors = CardDefaults.cardColors(containerColor = SportCardBg)
                        ) {
                            Row(
                                modifier = Modifier
                                    .fillMaxSize()
                                    .padding(horizontal = 12.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.SpaceBetween
                            ) {
                                Row(verticalAlignment = Alignment.CenterVertically) {
                                    Icon(
                                        Icons.Default.TrendingUp,
                                        contentDescription = "Climb",
                                        tint = SportAccentGreen,
                                        modifier = Modifier.size(18.dp)
                                    )
                                    Spacer(modifier = Modifier.width(8.dp))
                                    Column {
                                        Text(
                                            text = "累计爬升 ($climbUnit)",
                                            fontSize = 9.sp,
                                            color = SportTextSub
                                        )
                                        Text(
                                            text = String.format(Locale.getDefault(), "%.0f", climbVal),
                                            fontSize = 16.sp,
                                            fontWeight = FontWeight.Bold,
                                            color = SportTextBright,
                                            fontFamily = FontFamily.Monospace
                                        )
                                    }
                                }
                            }
                        }
                    }
                }
            }

            // 4. One-Click Outdoor Start Record Buttons
            item {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    LaunchSportButton(
                        title = "户外骑行",
                        description = "实时轨迹 & GPS记录",
                        icon = Icons.Default.DirectionsBike,
                        tint = SportPrimary,
                        modifier = Modifier.weight(1f),
                        onClick = { onStartRecording("Cycling") }
                    )
                    LaunchSportButton(
                        title = "户外跑步",
                        description = "步伐检测 & GPS配速",
                        icon = Icons.Default.DirectionsRun,
                        tint = SportAccentBlue,
                        modifier = Modifier.weight(1f),
                        onClick = { onStartRecording("Running") }
                    )
                }
            }

            // 5. Recent Activity List Title & Clear button
            item {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Text(
                        text = "近期的运动轨迹",
                        fontSize = 14.sp,
                        fontWeight = FontWeight.Bold,
                        color = SportTextBright
                    )
                    if (records.isNotEmpty() && records.size > 3) {
                        Text(
                            text = "清空重置",
                            fontSize = 11.sp,
                            color = SportPrimary,
                            modifier = Modifier
                                .clickable { homeViewModel.clearAllData() }
                                .padding(4.dp)
                        )
                    }
                }
            }

            // Empty state placeholder
            if (records.isEmpty()) {
                item {
                    Card(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(vertical = 12.dp),
                        colors = CardDefaults.cardColors(containerColor = SportCardBg)
                    ) {
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(32.dp),
                            horizontalAlignment = Alignment.CenterHorizontally
                        ) {
                            Icon(
                                Icons.Default.Timeline,
                                contentDescription = "Empty",
                                tint = SportTextSub,
                                modifier = Modifier.size(48.dp)
                            )
                            Spacer(modifier = Modifier.height(8.dp))
                            Text(
                                text = "暂无运动数据",
                                fontSize = 14.sp,
                                color = SportTextSub,
                                fontWeight = FontWeight.Bold
                            )
                            Text(
                                text = "点击上方按钮开始记录你的第一次骑行吧！",
                                fontSize = 12.sp,
                                color = SportTextSub.copy(alpha = 0.7f),
                                modifier = Modifier.padding(top = 4.dp),
                                textAlign = androidx.compose.ui.text.style.TextAlign.Center
                            )
                        }
                    }
                }
            }

            // Historic records items list
            items(records) { record ->
                SportRecordItem(
                    record = record,
                    useMetric = useMetric,
                    onClick = { onViewDetail(record.id) },
                    onDelete = { homeViewModel.deleteRecord(record.id) }
                )
            }
            
            item {
                Spacer(modifier = Modifier.height(40.dp))
            }
        }
    }
}

@Composable
fun SensorIndicator(
    title: String,
    isConnected: Boolean,
    onToggle: () -> Unit,
    modifier: Modifier = Modifier
) {
    Box(
        modifier = modifier
            .clip(RoundedCornerShape(8.dp))
            .background(if (isConnected) SportCardBgPressed else SportDarkBg)
            .clickable { onToggle() }
            .padding(vertical = 8.dp, horizontal = 4.dp),
        contentAlignment = Alignment.Center
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.Center
        ) {
            Box(
                modifier = Modifier
                    .size(6.dp)
                    .clip(CircleShape)
                    .background(if (isConnected) SportAccentGreen else SportTextSub)
            )
            Spacer(modifier = Modifier.width(6.dp))
            Text(
                text = "$title: ${if (isConnected) "在线" else "断开"}",
                fontSize = 11.sp,
                fontWeight = FontWeight.Bold,
                color = if (isConnected) SportTextBright else SportTextSub,
                fontFamily = FontFamily.Monospace
            )
        }
    }
}

@Composable
fun MiniAggregateCard(
    title: String,
    value: String,
    iconColor: Color,
    modifier: Modifier = Modifier
) {
    Card(
        modifier = modifier.height(64.dp),
        colors = CardDefaults.cardColors(containerColor = SportCardBg)
    ) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(horizontal = 12.dp, vertical = 6.dp),
            verticalArrangement = Arrangement.SpaceBetween
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Text(
                    text = title,
                    fontSize = 9.sp,
                    color = SportTextSub,
                    fontWeight = FontWeight.Bold
                )
                Box(
                    modifier = Modifier
                        .size(6.dp)
                        .clip(CircleShape)
                        .background(iconColor)
                )
            }
            Text(
                text = value,
                fontSize = 18.sp,
                fontWeight = FontWeight.Bold,
                color = SportTextBright,
                fontFamily = FontFamily.Monospace
            )
        }
    }
}

@Composable
fun LaunchSportButton(
    title: String,
    description: String,
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    tint: Color,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    Card(
        modifier = modifier
            .height(84.dp)
            .clip(RoundedCornerShape(12.dp))
            .clickable { onClick() }
            .testTag("launch_btn_${title}"),
        colors = CardDefaults.cardColors(containerColor = SportCardBg)
    ) {
        Row(
            modifier = Modifier
                .fillMaxSize()
                .padding(14.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = title,
                    fontSize = 16.sp,
                    fontWeight = FontWeight.ExtraBold,
                    color = SportTextBright
                )
                Text(
                    text = description,
                    fontSize = 10.sp,
                    color = SportTextSub,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
            Box(
                modifier = Modifier
                    .size(44.dp)
                    .clip(CircleShape)
                    .background(tint.copy(alpha = 0.15f)),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = icon,
                    contentDescription = "Play",
                    tint = tint,
                    modifier = Modifier.size(24.dp)
                )
            }
        }
    }
}

@Composable
fun SportRecordItem(
    record: SportRecord,
    useMetric: Boolean,
    onClick: () -> Unit,
    onDelete: () -> Unit,
    modifier: Modifier = Modifier
) {
    Card(
        modifier = modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(14.dp))
            .clickable { onClick() }
            .testTag("record_item_${record.id}"),
        colors = CardDefaults.cardColors(containerColor = SportCardBg)
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(12.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            // 1. Interactive Mini Map Route canvas thumbnail!
            Box(
                modifier = Modifier
                    .size(68.dp)
                    .clip(RoundedCornerShape(10.dp))
                    .background(SportDarkBg),
                contentAlignment = Alignment.Center
            ) {
                // Dynamically drawings the historical route on a tiny Canvas thumbnail
                val waypoints = remember(record) { SportRecord.deserializeWaypoints(record.waypointsJson) }
                Canvas(modifier = Modifier.fillMaxSize().padding(10.dp)) {
                    if (waypoints.isNotEmpty()) {
                        val minLat = waypoints.minOf { it.latitude }
                        val maxLat = waypoints.maxOf { it.latitude }
                        val minLng = waypoints.minOf { it.longitude }
                        val maxLng = waypoints.maxOf { it.longitude }
                        
                        val diffLat = maxLat - minLat
                        val diffLng = maxLng - minLng
                        
                        val path = Path()
                        val scaleX = size.width / (if (diffLng == 0.0) 1.0 else diffLng).toFloat()
                        val scaleY = size.height / (if (diffLat == 0.0) 1.0 else diffLat).toFloat()
                        
                        for ((index, wp) in waypoints.withIndex()) {
                            // Invert latitude as canvas Y goes downward
                            val x = ((wp.longitude - minLng) * scaleX).toFloat()
                            val y = (size.height - ((wp.latitude - minLat) * scaleY)).toFloat()
                            
                            if (index == 0) {
                                path.moveTo(x, y)
                            } else {
                                path.lineTo(x, y)
                            }
                        }
                        
                        drawPath(
                            path = path,
                            color = if (record.sportType == "Cycling") SportPrimary else SportAccentBlue,
                            style = Stroke(width = 3.dp.toPx())
                        )
                    } else {
                        // Decent dummy trail
                        drawLine(
                            color = SportPrimary.copy(alpha = 0.5f),
                            start = Offset(0f, size.height),
                            end = Offset(size.width, 0f),
                            strokeWidth = 3f
                        )
                    }
                }
            }

            Spacer(modifier = Modifier.width(14.dp))

            // 2. Info core fields
            Column(modifier = Modifier.weight(1f)) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    Icon(
                        imageVector = if (record.sportType == "Cycling") Icons.Default.DirectionsBike else Icons.Default.DirectionsRun,
                        contentDescription = "Sport Type",
                        tint = if (record.sportType == "Cycling") SportPrimary else SportAccentBlue,
                        modifier = Modifier.size(14.dp)
                    )
                    Text(
                        text = record.name,
                        fontSize = 14.sp,
                        fontWeight = FontWeight.Bold,
                        color = SportTextBright,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
                
                val dateStr = SimpleDateFormat("MM月dd日 HH:mm", Locale.getDefault()).format(Date(record.startTime))
                Text(
                    text = dateStr,
                    fontSize = 11.sp,
                    color = SportTextSub,
                    modifier = Modifier.padding(top = 2.dp, bottom = 6.dp)
                )
                
                // Telemetry capsules
                Row(
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    // Distance capsule
                    val distKm = record.totalDistance / 1000.0
                    val dispDist = if (useMetric) distKm else distKm * 0.621371
                    val dispUnit = if (useMetric) "km" else "mi"
                    TelemetryCapsule(
                        value = String.format(Locale.getDefault(), "%.1f %s", dispDist, dispUnit),
                        bgColor = Color(0xFF1F2937)
                    )
                    
                    // Duration capsule
                    val min = record.totalDuration / 60
                    TelemetryCapsule(
                        value = String.format(Locale.getDefault(), "%d min", min),
                        bgColor = Color(0xFF1E2922)
                    )
                    
                    // Speed/Pace capsule
                    val dispSpeed = if (useMetric) record.avgSpeed else record.avgSpeed * 0.621371
                    TelemetryCapsule(
                        value = String.format(Locale.getDefault(), "%.1f %s", dispSpeed, if (useMetric) "km/h" else "mph"),
                        bgColor = Color(0xFF111E2E)
                    )
                }
            }

            // 3. Arrow Action
            IconButton(
                onClick = onDelete,
                modifier = Modifier.size(36.dp).testTag("delete_ride_${record.id}")
            ) {
                Icon(
                    imageVector = Icons.Default.DeleteOutline,
                    contentDescription = "Delete",
                    tint = Color.Red.copy(alpha = 0.6f),
                    modifier = Modifier.size(20.dp)
                )
            }
            
            Icon(
                imageVector = Icons.AutoMirrored.Filled.KeyboardArrowRight,
                contentDescription = "Details",
                tint = SportTextSub,
                modifier = Modifier.size(22.dp)
            )
        }
    }
}

@Composable
fun TelemetryCapsule(
    value: String,
    bgColor: Color
) {
    Box(
        modifier = Modifier
            .clip(RoundedCornerShape(6.dp))
            .background(bgColor)
            .padding(horizontal = 8.dp, vertical = 2.dp)
    ) {
        Text(
            text = value,
            fontSize = 10.sp,
            fontWeight = FontWeight.Bold,
            color = Color.White,
            fontFamily = FontFamily.Monospace
        )
    }
}
