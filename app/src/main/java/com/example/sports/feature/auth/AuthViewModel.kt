package com.example.sports.feature.auth

import android.app.Application
import android.content.Context
import androidx.lifecycle.AndroidViewModel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow

sealed interface AuthUiState {
    object Unauthenticated : AuthUiState
    object Loading : AuthUiState
    data class Authenticated(val email: String, val nickname: String) : AuthUiState
    data class Error(val message: String) : AuthUiState
}

class AuthViewModel(application: Application) : AndroidViewModel(application) {
    private val prefs = application.getSharedPreferences("igpsport_prefs", Context.MODE_PRIVATE)

    private val _uiState = MutableStateFlow<AuthUiState>(AuthUiState.Unauthenticated)
    val uiState: StateFlow<AuthUiState> = _uiState.asStateFlow()

    // Metric is true, Imperial is false
    private val _useMetric = MutableStateFlow(prefs.getBoolean("use_metric", true))
    val useMetric: StateFlow<Boolean> = _useMetric.asStateFlow()

    // Mock Bluetooth sports computer sensors connected
    private val _sensorHeartRateConnected = MutableStateFlow(prefs.getBoolean("sensor_hr", false))
    val sensorHeartRateConnected: StateFlow<Boolean> = _sensorHeartRateConnected.asStateFlow()

    private val _sensorCadenceConnected = MutableStateFlow(prefs.getBoolean("sensor_cad", false))
    val sensorCadenceConnected: StateFlow<Boolean> = _sensorCadenceConnected.asStateFlow()

    private val _sensorPowerConnected = MutableStateFlow(prefs.getBoolean("sensor_power", false))
    val sensorPowerConnected: StateFlow<Boolean> = _sensorPowerConnected.asStateFlow()

    init {
        checkSession()
    }

    private fun checkSession() {
        val email = prefs.getString("user_email", "")
        val nickname = prefs.getString("user_nickname", "")
        if (!email.isNullOrEmpty() && !nickname.isNullOrEmpty()) {
            _uiState.value = AuthUiState.Authenticated(email, nickname)
        } else {
            _uiState.value = AuthUiState.Unauthenticated
        }
    }

    fun login(email: String, nickname: String) {
        if (email.isBlank() || !email.contains("@")) {
            _uiState.value = AuthUiState.Error("请输入有效的邮箱地址")
            return
        }
        if (nickname.isBlank()) {
            _uiState.value = AuthUiState.Error("昵称不能为空")
            return
        }

        prefs.edit()
            .putString("user_email", email.trim())
            .putString("user_nickname", nickname.trim())
            .apply()

        _uiState.value = AuthUiState.Authenticated(email.trim(), nickname.trim())
    }

    fun register(email: String, nickname: String) {
        login(email, nickname)
    }

    fun logout() {
        prefs.edit()
            .remove("user_email")
            .remove("user_nickname")
            .apply()
        _uiState.value = AuthUiState.Unauthenticated
    }

    fun toggleUnit() {
        val newVal = !_useMetric.value
        _useMetric.value = newVal
        prefs.edit().putBoolean("use_metric", newVal).apply()
    }

    fun toggleSensorHr() {
        val newVal = !_sensorHeartRateConnected.value
        _sensorHeartRateConnected.value = newVal
        prefs.edit().putBoolean("sensor_hr", newVal).apply()
    }

    fun toggleSensorCad() {
        val newVal = !_sensorCadenceConnected.value
        _sensorCadenceConnected.value = newVal
        prefs.edit().putBoolean("sensor_cad", newVal).apply()
    }

    fun toggleSensorPower() {
        val newVal = !_sensorPowerConnected.value
        _sensorPowerConnected.value = newVal
        prefs.edit().putBoolean("sensor_power", newVal).apply()
    }

    fun clearError() {
        if (_uiState.value is AuthUiState.Error) {
            _uiState.value = AuthUiState.Unauthenticated
        }
    }
}
