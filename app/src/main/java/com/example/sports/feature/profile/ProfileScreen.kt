package com.example.sports.feature.profile

import androidx.compose.animation.*
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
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
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.sports.feature.auth.AuthUiState
import com.example.sports.feature.auth.AuthViewModel
import com.example.sports.feature.home.HomeViewModel
import com.example.ui.theme.*
import java.util.Locale

@Composable
fun ProfileScreen(
    authViewModel: AuthViewModel,
    homeViewModel: HomeViewModel,
    modifier: Modifier = Modifier
) {
    val uiState by authViewModel.uiState.collectAsState()
    val useMetric by authViewModel.useMetric.collectAsState()
    val stats by homeViewModel.aggregateStats.collectAsState()

    val isHrConnected by authViewModel.sensorHeartRateConnected.collectAsState()
    val isCadConnected by authViewModel.sensorCadenceConnected.collectAsState()
    val isPowerConnected by authViewModel.sensorPowerConnected.collectAsState()

    val nickname = (uiState as? AuthUiState.Authenticated)?.nickname ?: "骑行家"
    val email = (uiState as? AuthUiState.Authenticated)?.email ?: "igpsport@example.com"

    Column(
        modifier = modifier
            .fillMaxSize()
            .background(SportDarkBg)
            .statusBarsPadding()
            .navigationBarsPadding()
            .padding(horizontal = 16.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        Spacer(modifier = Modifier.height(12.dp))

        // 1. Profile Header information card
        Card(
            modifier = Modifier.fillMaxWidth(),
            colors = CardDefaults.cardColors(containerColor = SportCardBg)
        ) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(20.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                // Carbon Badge Avatar
                Box(
                    modifier = Modifier
                        .size(64.dp)
                        .clip(CircleShape)
                        .background(SportPrimary.copy(alpha = 0.15f))
                        .border(1.dp, SportPrimary, CircleShape),
                    contentAlignment = Alignment.Center
                ) {
                    Text(
                        text = nickname.take(1).uppercase(Locale.getDefault()),
                        color = SportPrimary,
                        fontSize = 24.sp,
                        fontWeight = FontWeight.Black,
                        fontFamily = FontFamily.Monospace
                    )
                }

                Spacer(modifier = Modifier.width(16.dp))

                Column {
                    Text(
                        text = nickname,
                        fontSize = 18.sp,
                        color = SportTextBright,
                        fontWeight = FontWeight.Bold
                    )
                    Text(
                        text = email,
                        fontSize = 12.sp,
                        color = SportTextSub,
                        modifier = Modifier.padding(top = 2.dp)
                    )
                    Box(
                        modifier = Modifier
                            .padding(top = 6.dp)
                            .clip(RoundedCornerShape(4.dp))
                            .background(SportAccentBlue.copy(alpha = 0.15f))
                            .padding(horizontal = 8.dp, vertical = 2.dp)
                    ) {
                        Text(
                            text = "PRO 骑行学者",
                            color = SportAccentBlue,
                            fontSize = 9.sp,
                            fontWeight = FontWeight.Bold
                        )
                    }
                }
            }
        }

        // 2. Personal Lifetime sport metric dashboard
        Text(
            text = "我的运动记录累计",
            fontSize = 14.sp,
            fontWeight = FontWeight.Bold,
            color = SportTextBright,
            modifier = Modifier.padding(top = 4.dp)
        )

        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            val totalDistance = if (useMetric) stats.totalDistanceKm else stats.totalDistanceKm * 0.621371
            val dUnit = if (useMetric) "km" else "mi"
            ProfileCumulativeItem(
                label = "累计距离",
                value = String.format(Locale.getDefault(), "%.1f %s", totalDistance, dUnit),
                modifier = Modifier.weight(1.5f)
            )
            ProfileCumulativeItem(
                label = "总运动时间",
                value = String.format(Locale.getDefault(), "%.1f 小时", stats.totalHours),
                modifier = Modifier.weight(1f)
            )
            ProfileCumulativeItem(
                label = "骑行次数",
                value = "${stats.totalRides} 次",
                modifier = Modifier.weight(1f)
            )
        }

        // 3. App Settings List panel
        Text(
            text = "系统与外设配置",
            fontSize = 14.sp,
            fontWeight = FontWeight.Bold,
            color = SportTextBright,
            modifier = Modifier.padding(top = 8.dp)
        )

        Card(
            modifier = Modifier.fillMaxWidth(),
            colors = CardDefaults.cardColors(containerColor = SportCardBg)
        ) {
            Column {
                // Metric vs Imperial measurement system toggle
                SettingsRow(
                    title = "计量单位系统 (公制 / 英制)",
                    subTitle = if (useMetric) "当前：公里/公制 (Metric)" else "当前：英里/英制 (Imperial)",
                    icon = Icons.Default.Settings,
                    actionElement = {
                        Switch(
                            checked = useMetric,
                            onCheckedChange = { authViewModel.toggleUnit() },
                            colors = SwitchDefaults.colors(
                                checkedThumbColor = Color.White,
                                checkedTrackColor = SportPrimary,
                                uncheckedThumbColor = SportTextSub,
                                uncheckedTrackColor = SportDivider
                            ),
                            modifier = Modifier.testTag("metric_switch")
                        )
                    }
                )

                Divider(color = SportDivider, thickness = 0.5.dp, modifier = Modifier.padding(horizontal = 16.dp))

                // Pair Mock Heart Rate chest strapping
                SettingsRow(
                    title = "心率监控传感器 Pairing",
                    subTitle = if (isHrConnected) "iGPSPORT HR-M60 [已连接]" else "[未配对传感器]",
                    icon = Icons.Default.Favorite,
                    modifier = Modifier.clickable { authViewModel.toggleSensorHr() }
                )

                Divider(color = SportDivider, thickness = 0.5.dp, modifier = Modifier.padding(horizontal = 16.dp))

                // Pair Cadence Pod
                SettingsRow(
                    title = "曲柄踏频传感器 Setting",
                    subTitle = if (isCadConnected) "iGPSPORT Cadence-C30 [已连接]" else "[未配对传感器]",
                    icon = Icons.Default.Loop,
                    modifier = Modifier.clickable { authViewModel.toggleSensorCad() }
                )

                Divider(color = SportDivider, thickness = 0.5.dp, modifier = Modifier.padding(horizontal = 16.dp))

                // Pair Power Meter hub
                SettingsRow(
                    title = "功率计/传力中心",
                    subTitle = if (isPowerConnected) "Rotor Dual Power [已连接]" else "[未配对传感器]",
                    icon = Icons.Default.ElectricBolt,
                    modifier = Modifier.clickable { authViewModel.toggleSensorPower() }
                )
            }
        }

        Spacer(modifier = Modifier.weight(1f))

        // 4. Reset & Diagnostics
        Card(
            modifier = Modifier
                .fillMaxWidth()
                .clickable { homeViewModel.clearAllData() }
                .testTag("reset_data_btn"),
            colors = CardDefaults.cardColors(containerColor = Color(0xFFFF3B30).copy(alpha = 0.10f)),
            border = BorderStroke(0.5.dp, Color(0xFFFF3B30).copy(alpha = 0.3f))
        ) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(14.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.Center
            ) {
                Icon(Icons.Default.Refresh, contentDescription = "Reset", tint = Color(0xFFFF4D4D))
                Spacer(modifier = Modifier.width(8.dp))
                Text(
                    text = "重置骑行历史 (重新生成示范路线)",
                    color = Color(0xFFFF4D4D),
                    fontSize = 13.sp,
                    fontWeight = FontWeight.Bold
                )
            }
        }

        // 5. Sign out button
        Button(
            onClick = { authViewModel.logout() },
            modifier = Modifier
                .fillMaxWidth()
                .height(48.dp)
                .testTag("logout_button"),
            colors = ButtonDefaults.buttonColors(containerColor = Color(0xFF1F2937)),
            shape = RoundedCornerShape(10.dp)
        ) {
            Icon(Icons.Default.ExitToApp, contentDescription = "Log Out", tint = Color.White)
            Spacer(modifier = Modifier.width(8.dp))
            Text(
                text = "退 出 当 前 账 户",
                color = Color.White,
                fontSize = 14.sp,
                fontWeight = FontWeight.Bold,
                fontFamily = FontFamily.Monospace,
                letterSpacing = 2.sp
            )
        }

        Spacer(modifier = Modifier.height(24.dp))
    }
}

@Composable
fun ProfileCumulativeItem(
    label: String,
    value: String,
    modifier: Modifier = Modifier
) {
    Card(
        modifier = modifier.height(64.dp),
        colors = CardDefaults.cardColors(containerColor = SportCardBg)
    ) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(10.dp),
            verticalArrangement = Arrangement.SpaceBetween,
            horizontalAlignment = Alignment.Start
        ) {
            Text(text = label, fontSize = 9.sp, color = SportTextSub, fontWeight = FontWeight.Bold)
            Text(
                text = value,
                fontSize = 13.sp,
                color = SportTextBright,
                fontWeight = FontWeight.Bold,
                fontFamily = FontFamily.Monospace
            )
        }
    }
}

@Composable
fun SettingsRow(
    title: String,
    subTitle: String,
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    modifier: Modifier = Modifier,
    actionElement: @Composable (() -> Unit)? = null
) {
    Row(
        modifier = modifier
            .fillMaxWidth()
            .padding(vertical = 12.dp, horizontal = 16.dp),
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
                    .clip(CircleShape)
                    .background(SportDarkBg),
                contentAlignment = Alignment.Center
            ) {
                Icon(icon, contentDescription = title, tint = SportPrimary, modifier = Modifier.size(16.dp))
            }
            Spacer(modifier = Modifier.width(12.dp))
            Column {
                Text(text = title, color = SportTextBright, fontSize = 12.sp, fontWeight = FontWeight.Bold)
                Text(text = subTitle, color = SportTextSub, fontSize = 10.sp, modifier = Modifier.padding(top = 1.dp))
            }
        }
        
        if (actionElement != null) {
            actionElement()
        } else {
            Icon(Icons.Default.ChevronRight, contentDescription = "Chevron", tint = SportTextSub, modifier = Modifier.size(16.dp))
        }
    }
}
