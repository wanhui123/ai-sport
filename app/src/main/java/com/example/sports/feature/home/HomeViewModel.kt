package com.example.sports.feature.home

import android.app.Application
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.example.sports.core.database.AppDatabase
import com.example.sports.core.database.SportRecord
import com.example.sports.core.database.Waypoint
import com.example.sports.core.repository.SportRepository
import kotlinx.coroutines.flow.*
import kotlinx.coroutines.launch
import kotlin.math.sin

data class SportStatsAggregate(
    val totalRides: Int = 0,
    val totalDistanceKm: Double = 0.0,
    val totalHours: Double = 0.0,
    val totalElevationGainMeters: Double = 0.0
)

class HomeViewModel(application: Application) : AndroidViewModel(application) {
    private val db = AppDatabase.getDatabase(application)
    private val repo = SportRepository(db.sportRecordDao())

    val records: StateFlow<List<SportRecord>> = repo.allRecords
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val aggregateStats: StateFlow<SportStatsAggregate> = repo.allRecords
        .map { recordsList ->
            if (recordsList.isEmpty()) {
                SportStatsAggregate()
            } else {
                SportStatsAggregate(
                    totalRides = recordsList.size,
                    totalDistanceKm = recordsList.sumOf { it.totalDistance } / 1000.0,
                    totalHours = recordsList.sumOf { it.totalDuration } / 3600.0,
                    totalElevationGainMeters = recordsList.sumOf { it.totalElevationGain }
                )
            }
        }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), SportStatsAggregate())

    init {
        // Automatically preheat beautiful mock cycling routes if database is empty!
        viewModelScope.launch {
            repo.allRecords.first().let { current ->
                if (current.isEmpty()) {
                    prepopulateDatabase()
                }
            }
        }
    }

    fun deleteRecord(recordId: Int) {
        viewModelScope.launch {
            repo.deleteRecordById(recordId)
        }
    }

    fun clearAllData() {
        viewModelScope.launch {
            repo.clearAll()
            prepopulateDatabase() // Repopulate on reset to avoid blank states
        }
    }

    private suspend fun prepopulateDatabase() {
        val now = System.currentTimeMillis()
        
        // 1. Alpine King Of the Mountain Hill Climb
        val koWaypoints = generateMockRouteWaypoints(
            startLat = 46.5196,
            startLng = 8.5612, // Grimsel Pass Alps
            pointsCount = 60,
            baseElevation = 1200.0,
            elevationGain = 900.0,
            baseSpeed = 16.5,
            baseHeartRate = 145,
            baseCadence = 82
        )
        val koRecord = SportRecord(
            name = "阿尔卑斯 Grimsel Pass 爬坡测试",
            sportType = "Cycling",
            startTime = now - 86400000 * 2, // 2 days ago
            endTime = now - 86400000 * 2 + 5400 * 1000, // 1.5 hr
            totalDistance = 18200.0, // 18.2 km
            totalDuration = 5400, // 1.5 hr
            avgSpeed = 12.13, // 12.13 km/h climb
            maxSpeed = 48.6,
            avgHeartRate = 158,
            maxHeartRate = 182,
            avgCadence = 74,
            maxCadence = 98,
            totalElevationGain = 920.0,
            waypointsJson = SportRecord.serializeWaypoints(koWaypoints)
        )
        repo.insertRecord(koRecord)

        // 2. Pyrenees Lakeside Recovery Ride
        val lakeWaypoints = generateMockRouteWaypoints(
            startLat = 42.8837,
            startLng = -0.4079, // Lac de Gaube Pyrenees
            pointsCount = 45,
            baseElevation = 450.0,
            elevationGain = 120.0,
            baseSpeed = 28.5,
            baseHeartRate = 122,
            baseCadence = 90
        )
        val lakeRecord = SportRecord(
            name = "Lac de Gaube 湖畔恢复性骑行",
            sportType = "Cycling",
            startTime = now - 86400000 * 5, // 5 days ago
            endTime = now - 86400000 * 5 + 3600 * 1000, // 1 hr
            totalDistance = 28500.0, // 28.5 km
            totalDuration = 3600, // 1 hr
            avgSpeed = 28.5,
            maxSpeed = 39.2,
            avgHeartRate = 124,
            maxHeartRate = 142,
            avgCadence = 88,
            maxCadence = 105,
            totalElevationGain = 140.0,
            waypointsJson = SportRecord.serializeWaypoints(lakeWaypoints)
        )
        repo.insertRecord(lakeRecord)

        // 3. Yokohama Portside Running Track
        val runWaypoints = generateMockRouteWaypoints(
            startLat = 35.4542,
            startLng = 139.6414, // Yokohama Minatomirai
            pointsCount = 30,
            baseElevation = 5.0,
            elevationGain = 15.0,
            baseSpeed = 11.2, // 11.2 km/h run speed
            baseHeartRate = 135,
            baseCadence = 168 // Running steps cadence
        )
        val runRecord = SportRecord(
            name = "横滨港湾 Minatomirai 傍晚跑",
            sportType = "Running",
            startTime = now - 86400000 * 7, // 7 days ago
            endTime = now - 86400000 * 7 + 1800 * 1000, // 30 min
            totalDistance = 5600.0, // 5.6 km
            totalDuration = 1800, // 30 min
            avgSpeed = 11.2,
            maxSpeed = 14.8,
            avgHeartRate = 139,
            maxHeartRate = 155,
            avgCadence = 172,
            maxCadence = 185,
            totalElevationGain = 22.0,
            waypointsJson = SportRecord.serializeWaypoints(runWaypoints)
        )
        repo.insertRecord(runRecord)
    }

    private fun generateMockRouteWaypoints(
        startLat: Double,
        startLng: Double,
        pointsCount: Int,
        baseElevation: Double,
        elevationGain: Double,
        baseSpeed: Double,
        baseHeartRate: Int,
        baseCadence: Int
    ): List<Waypoint> {
        val list = mutableListOf<Waypoint>()
        var distanceAccum = 0.0
        
        for (i in 0 until pointsCount) {
            val ratio = i.toDouble() / pointsCount.toDouble()
            
            // Draw a nice scenic circular/s-curve route around coordinates
            val offsetLat = 0.05 * ratio * sin(ratio * Math.PI * 3.0)
            val offsetLng = 0.05 * ratio * sin(ratio * Math.PI * 2.0 + 1.0)
            
            // Simulate changing speed, altitude, heartrate based on slopes
            val slopeIncline = sin(ratio * Math.PI * 6.0) // values -1.0 to 1.0
            val speedDelta = -5.0 * slopeIncline + (sin(ratio * 15) * 1.5)
            val speed = (baseSpeed + speedDelta).coerceAtLeast(6.0)
            
            val hrDelta = 18.0 * slopeIncline + (sin(ratio * 9.0) * 4.0)
            val heartRate = (baseHeartRate + hrDelta).toInt().coerceIn(90, 190)
            
            val cadDelta = -10.0 * slopeIncline + (sin(ratio * 12.0) * 3.0)
            val cadence = if (baseCadence > 130) {
                // Running cadence is higher i.e. steps/min
                (baseCadence + (slopeIncline * 5).toInt()).coerceIn(150, 190)
            } else {
                // Cycling cadence is around 70-100 rpm
                (baseCadence + cadDelta).toInt().coerceIn(50, 110)
            }
            
            val elevation = baseElevation + (elevationGain * ratio) + (slopeIncline * 22.0)
            
            distanceAccum += (speed / 3.6) * 15.0 // Accumulate distance every 15 virtual seconds
            
            list.add(
                Waypoint(
                    latitude = startLat + offsetLat,
                    longitude = startLng + offsetLng,
                    altitude = elevation,
                    speed = speed,
                    heartRate = heartRate,
                    cadence = cadence,
                    timestamp = i * 15000L, // 15 seconds increments
                    distanceDelta = distanceAccum
                )
            )
        }
        return list
    }
}
