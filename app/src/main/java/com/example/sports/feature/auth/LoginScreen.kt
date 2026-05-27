package com.example.sports.feature.auth

import androidx.compose.animation.*
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Email
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material.icons.filled.Person
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.ui.theme.*

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun LoginScreen(
    viewModel: AuthViewModel,
    modifier: Modifier = Modifier
) {
    val uiState by viewModel.uiState.collectAsState()
    var email by remember { mutableStateOf("") }
    var nickname by remember { mutableStateOf("") }
    var triedSubmit by remember { mutableStateOf(false) }

    // Synchronize inputs with state resets
    LaunchedEffect(uiState) {
        if (uiState is AuthUiState.Unauthenticated) {
            triedSubmit = false
        }
    }

    Box(
        modifier = modifier
            .fillMaxSize()
            .background(SportDarkBg)
    ) {
        // Futuristic background matrix pattern
        Canvas(modifier = Modifier.fillMaxSize()) {
            val gridSpacing = 60.dp.toPx()
            val gridColor = Color(0xFF1E2530).copy(alpha = 0.3f)
            
            // Vertical grid lines
            for (x in 0..size.width.toInt() step gridSpacing.toInt()) {
                drawLine(
                    color = gridColor,
                    start = Offset(x.toFloat(), 0f),
                    end = Offset(x.toFloat(), size.height),
                    strokeWidth = 1f
                )
            }
            // Horizontal grid lines
            for (y in 0..size.height.toInt() step gridSpacing.toInt()) {
                drawLine(
                    color = gridColor,
                    start = Offset(0f, y.toFloat()),
                    end = Offset(size.width, y.toFloat()),
                    strokeWidth = 1f
                )
            }
            
            // Top-right ambient lights
            drawCircle(
                brush = Brush.radialGradient(
                    colors = listOf(SportPrimary.copy(alpha = 0.15f), Color.Transparent),
                    center = Offset(size.width * 0.8f, size.height * 0.2f),
                    radius = size.width * 0.5f
                ),
                radius = size.width * 0.5f,
                center = Offset(size.width * 0.8f, size.height * 0.2f)
            )
        }

        Column(
            modifier = Modifier
                .fillMaxSize()
                .statusBarsPadding()
                .navigationBarsPadding()
                .padding(24.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.Center
        ) {
            // High-tech Brand Logo
            Box(
                modifier = Modifier
                    .size(100.dp)
                    .padding(bottom = 16.dp),
                contentAlignment = Alignment.Center
            ) {
                Canvas(modifier = Modifier.fillMaxSize()) {
                    val path = Path().apply {
                        // Drawing a cycling terminal computer polygon shape
                        moveTo(size.width * 0.5f, 0f)
                        lineTo(size.width, size.height * 0.25f)
                        lineTo(size.width * 0.85f, size.height)
                        lineTo(size.width * 0.15f, size.height)
                        lineTo(0f, size.height * 0.25f)
                        close()
                    }
                    drawPath(
                        path = path,
                        color = SportPrimary,
                        style = Stroke(width = 4.dp.toPx())
                    )
                    
                    // Inside geometric bolt
                    val boltPath = Path().apply {
                        moveTo(size.width * 0.52f, size.height * 0.25f)
                        lineTo(size.width * 0.35f, size.height * 0.55f)
                        lineTo(size.width * 0.50f, size.height * 0.55f)
                        lineTo(size.width * 0.45f, size.height * 0.80f)
                        lineTo(size.width * 0.65f, size.height * 0.45f)
                        lineTo(size.width * 0.50f, size.height * 0.45f)
                        close()
                    }
                    drawPath(
                        path = boltPath,
                        color = SportAccentBlue
                    )
                }
            }

            Text(
                text = "iGPSPORT",
                style = MaterialTheme.typography.headlineLarge.copy(
                    fontFamily = FontFamily.Monospace,
                    fontWeight = FontWeight.ExtraBold,
                    color = SportTextBright,
                    letterSpacing = 4.sp
                ),
                textAlign = TextAlign.Center
            )

            Text(
                text = "GPS CYCLING TERMINAL • PRO",
                style = MaterialTheme.typography.labelMedium.copy(
                    fontFamily = FontFamily.Monospace,
                    fontWeight = FontWeight.Bold,
                    color = SportPrimary,
                    letterSpacing = 2.sp
                ),
                modifier = Modifier.padding(top = 4.dp, bottom = 48.dp)
            )

            // Login Box Frame
            Card(
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("login_card"),
                colors = CardDefaults.cardColors(containerColor = SportCardBg),
                shape = RoundedCornerShape(16.dp),
                elevation = CardDefaults.cardElevation(defaultElevation = 8.dp)
            ) {
                Column(
                    modifier = Modifier.padding(24.dp),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(16.dp)
                ) {
                    Text(
                        text = "开启智能骑行之旅",
                        fontSize = 18.sp,
                        fontWeight = FontWeight.Bold,
                        color = SportTextBright,
                        modifier = Modifier.fillMaxWidth(),
                        textAlign = TextAlign.Start
                    )

                    // Error messages
                    animatedVisibilityError(uiState)

                    // Email Field
                    OutlinedTextField(
                        value = email,
                        onValueChange = { 
                            email = it
                            if (uiState is AuthUiState.Error) viewModel.clearError()
                        },
                        label = { Text("邮箱地址") },
                        leadingIcon = { Icon(Icons.Default.Email, contentDescription = "EmailIcon", tint = SportPrimary) },
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("email_input"),
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Email),
                        colors = transparentFieldColors()
                    )

                    // Nickname Field
                    OutlinedTextField(
                        value = nickname,
                        onValueChange = { 
                            nickname = it
                            if (uiState is AuthUiState.Error) viewModel.clearError()
                        },
                        label = { Text("运动昵称") },
                        leadingIcon = { Icon(Icons.Default.Person, contentDescription = "NicknameIcon", tint = SportPrimary) },
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("nickname_input"),
                        colors = transparentFieldColors()
                    )

                    Spacer(modifier = Modifier.height(8.dp))

                    // Login Button
                    Button(
                        onClick = {
                            triedSubmit = true
                            viewModel.login(email, nickname)
                        },
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(50.dp)
                            .testTag("login_button"),
                        colors = ButtonDefaults.buttonColors(containerColor = SportPrimary),
                        shape = RoundedCornerShape(10.dp)
                    ) {
                        Text(
                            text = "即 刻 连 接",
                            fontSize = 16.sp,
                            fontWeight = FontWeight.Bold,
                            color = Color.White,
                            fontFamily = FontFamily.Monospace,
                            letterSpacing = 2.sp
                        )
                    }
                }
            }
        }
    }
}


@Composable
fun animatedVisibilityError(uiState: AuthUiState) {
    AnimatedVisibility(
        visible = uiState is AuthUiState.Error,
        enter = fadeIn() + expandVertically(),
        exit = fadeOut() + shrinkVertically()
    ) {
        if (uiState is SportUiStateError) { // Safe handle
            // Fallback render
        }
        val errMsg = (uiState as? AuthUiState.Error)?.message ?: ""
        Card(
            modifier = Modifier.fillMaxWidth(),
            colors = CardDefaults.cardColors(containerColor = Color(0xFFFF3B30).copy(alpha = 0.15f))
        ) {
            Text(
                text = errMsg,
                color = Color(0xFFFF4D4D),
                fontSize = 13.sp,
                modifier = Modifier.padding(12.dp),
                fontWeight = FontWeight.Medium
            )
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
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

// Helper typeless error handler safely
typealias SportUiStateError = AuthUiState.Error
