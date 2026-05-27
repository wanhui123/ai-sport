package com.example.sports.core.database

import androidx.room.Entity
import androidx.room.PrimaryKey
import org.json.JSONArray
import org.json.JSONObject

@Entity(tableName = "sport_records")
data class SportRecord(
    @PrimaryKey(autoGenerate = true) val id: Int = 0,
    val name: String,
    val sportType: String, // "Cycling", "Running", "Hiking"
    val startTime: Long,
    val endTime: Long,
    val totalDistance: Double, // in meters
    val totalDuration: Long, // in seconds
    val avgSpeed: Double, // in km/h
    val maxSpeed: Double, // in km/h
    val avgHeartRate: Int,
    val maxHeartRate: Int,
    val avgCadence: Int,
    val maxCadence: Int,
    val totalElevationGain: Double, // in meters
    val waypointsJson: String // Serialized JSON array of coordinates and telemetry
) {
    // Companion helper to convert to/from rich structures safely using native Org.JSON
    companion object {
        fun serializeWaypoints(waypoints: List<Waypoint>): String {
            val array = JSONArray()
            for (wp in waypoints) {
                val obj = JSONObject()
                obj.put("lat", wp.latitude)
                obj.put("lng", wp.longitude)
                obj.put("alt", wp.altitude)
                obj.put("speed", wp.speed)
                obj.put("hr", wp.heartRate)
                obj.put("cad", wp.cadence)
                obj.put("time", wp.timestamp)
                obj.put("dist", wp.distanceDelta)
                array.put(obj)
            }
            return array.toString()
        }

        fun deserializeWaypoints(jsonStr: String): List<Waypoint> {
            val list = mutableListOf<Waypoint>()
            try {
                if (jsonStr.isEmpty()) return list
                val array = JSONArray(jsonStr)
                for (i in 0 until array.length()) {
                    val obj = array.getJSONObject(i)
                    list.add(
                        Waypoint(
                            latitude = obj.optDouble("lat", 0.0),
                            longitude = obj.optDouble("lng", 0.0),
                            altitude = obj.optDouble("alt", 0.0),
                            speed = obj.optDouble("speed", 0.0),
                            heartRate = obj.optInt("hr", 0),
                            cadence = obj.optInt("cad", 0),
                            timestamp = obj.optLong("time", 0L),
                            distanceDelta = obj.optDouble("dist", 0.0)
                        )
                    )
                }
            } catch (e: Exception) {
                e.printStackTrace()
            }
            return list
        }
    }
}

data class Waypoint(
    val latitude: Double,
    val longitude: Double,
    val altitude: Double,
    val speed: Double, // in km/h
    val heartRate: Int,
    val cadence: Int,
    val timestamp: Long,
    val distanceDelta: Double // distance accumulated since start in meters
)
