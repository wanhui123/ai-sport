package com.example.sports.feature.record

import android.app.Application
import android.content.Context
import android.location.Location
import android.location.LocationListener
import android.location.LocationManager
import android.os.Bundle
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.example.sports.core.database.AppDatabase
import com.example.sports.core.database.SportRecord
import com.example.sports.core.database.Waypoint
import com.example.sports.core.repository.SportRepository
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch
import kotlin.math.*

sealed interface RecordState {
    object Idle : RecordState
    object Active : RecordState
    object Paused : RecordState
    data class Saved(val recordId: Int) : RecordState
}

class RecordViewModel(application: Application) : AndroidViewModel(application) {
    private val db = AppDatabase.getDatabase(application)
    private val repo = SportRepository(db.sportRecordDao())
    private val locationManager = application.getSystemService(Context.LOCATION_SERVICE) as LocationManager

    // Record States
    private val _recordState = MutableStateFlow<RecordState>(RecordState.Idle)
    val recordState: StateFlow<RecordState> = _recordState.asStateFlow()

    // Recording Metadata
    private val _waypoints = MutableStateFlow<List<Waypoint>>(emptyList())
    val waypoints: StateFlow<List<Waypoint>> = _waypoints.asStateFlow()

    private val _sportType = MutableStateFlow("Cycling") // "Cycling" or "Running"
    val sportType: StateFlow<String> = _sportType.asStateFlow()

    // Real-Time Metrics
    private val _elapsedSeconds = MutableStateFlow(0L)
    val elapsedSeconds: StateFlow<Long> = _elapsedSeconds.asStateFlow()

    private val _currentSpeed = MutableStateFlow(0.0) // km/h
    val currentSpeed: StateFlow<Double> = _currentSpeed.asStateFlow()

    private val _currentHeartRate = MutableStateFlow(0) // bpm
    val currentHeartRate: StateFlow<Int> = _currentHeartRate.asStateFlow()

    private val _currentCadence = MutableStateFlow(0) // rpm
    val currentCadence: StateFlow<Int> = _currentCadence.asStateFlow()

    private val _currentAltitude = MutableStateFlow(450.0) // meters
    val currentAltitude: StateFlow<Double> = _currentAltitude.asStateFlow()

    private val _currentSlope = MutableStateFlow(0.0) // percent slope

    private val _totalDistance = MutableStateFlow(0.0) // meters
    val totalDistance: StateFlow<Double> = _totalDistance.asStateFlow()

    private val _totalElevationGain = MutableStateFlow(0.0) // meters
    val totalElevationGain: StateFlow<Double> = _totalElevationGain.asStateFlow()

    // Mapbox View Settings
    private val _mapZoom = MutableStateFlow(14.0f)
    val mapZoom: StateFlow<Float> = _mapZoom.asStateFlow()

    private val _mapCenterLat = MutableStateFlow(46.5196) // Centered on Alpine Grimsel Pass
    val mapCenterLat: StateFlow<Double> = _mapCenterLat.asStateFlow()

    private val _mapCenterLng = MutableStateFlow(8.5612)
    val mapCenterLng: StateFlow<Double> = _mapCenterLng.asStateFlow()

    private val _isAutoCentered = MutableStateFlow(true)
    val isAutoCentered: StateFlow<Boolean> = _isAutoCentered.asStateFlow()

    // Hardware simulation or Active Hardware GPS toggle
    private val _useGPSMocks = MutableStateFlow(true)
    val useGPSMocks: StateFlow<Boolean> = _useGPSMocks.asStateFlow()

    private var tickerJob: Job? = null
    private var startTimeMillis = 0L
    private var pausedTimeOffset = 0L

    // For GPX Simulation progression
    private var simulationStepIndex = 0

    // Alpine Pass GPX Route definition points for real-time tracking simulation
    private val swissAlpsRoute = listOf(
        Pair(46.5196, 8.5612), Pair(46.5204, 8.5623), Pair(46.5211, 8.5638),
        Pair(46.5209, 8.5651), Pair(46.5201, 8.5668), Pair(46.5191, 8.5684),
        Pair(46.5184, 8.5702), Pair(46.5181, 8.5719), Pair(46.5186, 8.5738),
        Pair(46.5193, 8.5752), Pair(46.5201, 8.5765), Pair(46.5212, 8.5781),
        Pair(46.5225, 8.5794), Pair(46.5238, 8.5802), Pair(46.5251, 8.5796),
        Pair(46.5262, 8.5781), Pair(46.5273, 8.5760), Pair(46.5284, 8.5739),
        Pair(46.5292, 8.5718), Pair(46.5297, 8.5694), Pair(46.5294, 8.5668),
        Pair(46.5286, 8.5645), Pair(46.5275, 8.5624), Pair(46.5263, 8.5606),
        Pair(46.5249, 8.5592), Pair(46.5233, 8.5583), Pair(46.5217, 8.5581),
        Pair(46.5201, 8.5590), Pair(46.5191, 8.5605), Pair(46.5185, 8.5624)
    )

    fun startSession(type: String) {
        _sportType.value = type
        if (_recordState.value is RecordState.Idle) {
            _waypoints.value = emptyList()
            _elapsedSeconds.value = 0
            _totalDistance.value = 0.0
            _totalElevationGain.value = 0.0
            startTimeMillis = System.currentTimeMillis()
            pausedTimeOffset = 0L
            simulationStepIndex = 0
            
            // Set map starting coordinates derived from scenic routes
            _mapCenterLat.value = swissAlpsRoute[0].first
            _mapCenterLng.value = swissAlpsRoute[0].second
        }
        _recordState.value = RecordState.Active
        startTicker()
        if (!_useGPSMocks.value) {
            startHardwareLocationPolling()
        }
    }

    fun pauseSession() {
        _recordState.value = RecordState.Paused
        tickerJob?.cancel()
        pausedTimeOffset += System.currentTimeMillis() - startTimeMillis
    }

    fun resumeSession() {
        _recordState.value = RecordState.Active
        startTimeMillis = System.currentTimeMillis()
        startTicker()
    }

    fun stopAndPersistSession(customName: String? = null) {
        tickerJob?.cancel()
        val endState = _recordState.value
        _recordState.value = RecordState.Idle
        
        val list = _waypoints.value
        if (list.isEmpty()) return

        viewModelScope.launch {
            val totalSec = _elapsedSeconds.value
            val maxSpd = if (list.isEmpty()) 0.0 else list.maxOf { it.speed }
            val avgSpd = if (list.isEmpty()) 0.0 else list.map { it.speed }.average()
            val avgHr = if (list.isEmpty()) 0 else list.map { it.heartRate }.average().toInt()
            val maxHr = if (list.isEmpty()) 0 else list.maxOf { it.heartRate }
            val avgCad = if (list.isEmpty()) 0 else list.map { it.cadence }.average().toInt()
            val maxCad = if (list.isEmpty()) 0 else list.maxOf { it.cadence }

            val sessionName = customName ?: if (_sportType.value == "Cycling") "瑞士格里姆瑟尔 pass 骑行" else "自主户外晨跑"
            
            val record = SportRecord(
                name = sessionName,
                sportType = _sportType.value,
                startTime = System.currentTimeMillis() - (totalSec * 1000),
                endTime = System.currentTimeMillis(),
                totalDistance = _totalDistance.value,
                totalDuration = totalSec,
                avgSpeed = avgSpd,
                maxSpeed = maxSpd,
                avgHeartRate = avgHr,
                maxHeartRate = maxHr,
                avgCadence = avgCad,
                maxCadence = maxCad,
                totalElevationGain = _totalElevationGain.value,
                waypointsJson = SportRecord.serializeWaypoints(list)
            )
            
            val newId = repo.insertRecord(record)
            _recordState.value = RecordState.Saved(newId.toInt())
        }
    }

    fun resetStateToIdle() {
        _recordState.value = RecordState.Idle
        _waypoints.value = emptyList()
        _elapsedSeconds.value = 0
    }

    // Interactive Map controllers
    fun zoomIn() {
        _mapZoom.value = (_mapZoom.value + 0.5f).coerceAtMost(18.0f)
    }

    fun zoomOut() {
        _mapZoom.value = (_mapZoom.value - 0.5f).coerceAtLeast(10.0f)
    }

    fun toggleAutoCenter() {
        _isAutoCentered.value = !_isAutoCentered.value
    }

    fun toggleMockGPS() {
        _useGPSMocks.value = !_useGPSMocks.value
    }

    private fun startTicker() {
        tickerJob?.cancel()
        tickerJob = viewModelScope.launch {
            while (true) {
                delay(1000)
                _elapsedSeconds.value++
                
                if (_useGPSMocks.value) {
                    processSimulationTick()
                }
            }
        }
    }

    private fun processSimulationTick() {
        // Ticks route coordinates
        val sizeRoute = swissAlpsRoute.size
        val pointIndex = simulationStepIndex % sizeRoute
        val nextPointIndex = (simulationStepIndex + 1) % sizeRoute
        
        val currCoords = swissAlpsRoute[pointIndex]
        val nextCoords = swissAlpsRoute[nextPointIndex]
        
        // Progress waypoint positioning within segments
        val tickRatio = (_elapsedSeconds.value % 10).toDouble() / 10.0
        val currLat = currCoords.first + (nextCoords.first - currCoords.first) * tickRatio
        val currLng = currCoords.second + (nextCoords.second - currCoords.second) * tickRatio
        
        if (tickRatio == 0.0) {
            simulationStepIndex++
        }

        // Simulate physical altitude gradients
        val slopeFactor = sin(_elapsedSeconds.value.toDouble() / 12.0) // -1.0 to 1.0 climb/descend
        _currentSlope.value = slopeFactor * 8.5 // up to 8.5% slopes
        
        // Calculate physics formulas for speeds changes on slopes
        val baseSpeed = if (_sportType.value == "Cycling") 25.0 else 10.2
        val simulatedSpeed = baseSpeed - (slopeFactor * 10.0) + (sin(_elapsedSeconds.value.toDouble() / 5.0) * 1.5)
        _currentSpeed.value = simulatedSpeed.coerceAtLeast(5.5)

        // Dynamic HR fluctuations
        val targetHr = if (_sportType.value == "Cycling") {
            135 + (slopeFactor * 25.0).toInt() + (_elapsedSeconds.value % 4).toInt()
        } else {
            145 + (slopeFactor * 15.0).toInt() + (_elapsedSeconds.value % 6).toInt()
        }
        _currentHeartRate.value = targetHr.coerceIn(95, 185)

        // Cadence ranges
        val baseCad = if (_sportType.value == "Cycling") 85 else 168
        val simulatedCad = if (_sportType.value == "Cycling") {
            baseCad - (slopeFactor * 12.0).toInt() + (_elapsedSeconds.value % 3).toInt()
        } else {
            baseCad + (slopeFactor * 4.0).toInt()
        }
        _currentCadence.value = simulatedCad

        // Altitude accumulation
        val climbDelta = (simulatedSpeed / 3.6) * (slopeFactor * 0.04) // meters gained per sec
        val prevAltitude = _currentAltitude.value
        val nextAltitude = prevAltitude + climbDelta
        _currentAltitude.value = nextAltitude
        if (climbDelta > 0.0) {
            _totalElevationGain.value += climbDelta
        }

        // Calculate segment distances using haversine formula
        val lastWaypoint = _waypoints.value.lastOrNull()
        val distDelta = if (lastWaypoint != null) {
            calculateDistance(lastWaypoint.latitude, lastWaypoint.longitude, currLat, currLng)
        } else {
            0.0
        }
        
        _totalDistance.value += distDelta

        val newWp = Waypoint(
            latitude = currLat,
            longitude = currLng,
            altitude = nextAltitude,
            speed = _currentSpeed.value,
            heartRate = _currentHeartRate.value,
            cadence = _currentCadence.value,
            timestamp = System.currentTimeMillis(),
            distanceDelta = _totalDistance.value
        )

        _waypoints.value = _waypoints.value + newWp
        
        if (_isAutoCentered.value) {
            _mapCenterLat.value = currLat
            _mapCenterLng.value = currLng
        }
    }

    private fun calculateDistance(lat1: Double, lon1: Double, lat2: Double, lon2: Double): Double {
        val r = 6371e3 // Earth's radius in meters
        val phi1 = Math.toRadians(lat1)
        val phi2 = Math.toRadians(lat2)
        val deltaPhi = Math.toRadians(lat2 - lat1)
        val deltaLambda = Math.toRadians(lon2 - lon1)
        
        val a = sin(deltaPhi / 2).pow(2.0) +
                cos(phi1) * cos(phi2) *
                sin(deltaLambda / 2).pow(2.0)
        val c = 2 * atan2(sqrt(a), sqrt(1 - a))
        return r * c
    }

    // Hardware GPS Location Listener
    @Suppress("MissingPermission")
    private fun startHardwareLocationPolling() {
        try {
            val provider = if (locationManager.isProviderEnabled(LocationManager.GPS_PROVIDER)) {
                LocationManager.GPS_PROVIDER
            } else {
                LocationManager.NETWORK_PROVIDER
            }
            
            locationManager.requestLocationUpdates(
                provider,
                2000L,
                2.0f,
                hardwareLocationListener
            )
        } catch (e: Exception) {
            e.printStackTrace()
        }
    }

    private val hardwareLocationListener = object : LocationListener {
        override fun onLocationChanged(location: Location) {
            if (_recordState.value !is RecordState.Active || _useGPSMocks.value) return
            
            val liveLat = location.latitude
            val liveLng = location.longitude
            val liveAlt = location.altitude
            val liveSpeedKmH = location.speed * 3.6

            val lastWp = _waypoints.value.lastOrNull()
            val dDistance = if (lastWp != null) {
                calculateDistance(lastWp.latitude, lastWp.longitude, liveLat, liveLng)
            } else {
                0.0
            }

            _totalDistance.value += dDistance
            _currentSpeed.value = if (liveSpeedKmH > 0.0) liveSpeedKmH else 0.0
            _currentAltitude.value = liveAlt

            val elevationDelta = if (lastWp != null) liveAlt - lastWp.altitude else 0.0
            if (elevationDelta > 0.0) {
                _totalElevationGain.value += elevationDelta
            }

            // Fallback sensors
            val simHr = 130 + (RandomSinVal(_elapsedSeconds.value) * 15).toInt()
            val simCad = 80 + (RandomSinVal(_elapsedSeconds.value + 10) * 8).toInt()
            _currentHeartRate.value = simHr
            _currentCadence.value = simCad

            val wp = Waypoint(
                latitude = liveLat,
                longitude = liveLng,
                altitude = liveAlt,
                speed = _currentSpeed.value,
                heartRate = simHr,
                cadence = simCad,
                timestamp = System.currentTimeMillis(),
                distanceDelta = _totalDistance.value
            )

            _waypoints.value = _waypoints.value + wp
            
            if (_isAutoCentered.value) {
                _mapCenterLat.value = liveLat
                _mapCenterLng.value = liveLng
            }
        }
        override fun onStatusChanged(provider: String?, status: Int, extras: Bundle?) {}
        override fun onProviderEnabled(provider: String) {}
        override fun onProviderDisabled(provider: String) {}
    }

    private fun RandomSinVal(sec: Long): Double {
        return sin(sec.toDouble() / 15.0)
    }

    override fun onCleared() {
        super.onCleared()
        tickerJob?.cancel()
        try {
            locationManager.removeUpdates(hardwareLocationListener)
        } catch (e: Exception) {}
    }
}
