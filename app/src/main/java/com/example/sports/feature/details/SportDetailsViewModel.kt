package com.example.sports.feature.details

import android.app.Application
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.example.sports.core.database.AppDatabase
import com.example.sports.core.database.SportRecord
import com.example.sports.core.database.Waypoint
import com.example.sports.core.repository.SportRepository
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch

class SportDetailsViewModel(application: Application) : AndroidViewModel(application) {
    private val db = AppDatabase.getDatabase(application)
    private val repo = SportRepository(db.sportRecordDao())

    private val _selectedRecord = MutableStateFlow<SportRecord?>(null)
    val selectedRecord: StateFlow<SportRecord?> = _selectedRecord.asStateFlow()

    private val _waypointsList = MutableStateFlow<List<Waypoint>>(emptyList())
    val waypointsList: StateFlow<List<Waypoint>> = _waypointsList.asStateFlow()

    private val _isLoading = MutableStateFlow(false)
    val isLoading: StateFlow<Boolean> = _isLoading.asStateFlow()

    fun loadSelectedRecord(id: Int) {
        _isLoading.value = true
        viewModelScope.launch {
            try {
                val record = repo.getRecordById(id)
                _selectedRecord.value = record
                if (record != null) {
                    _waypointsList.value = SportRecord.deserializeWaypoints(record.waypointsJson)
                } else {
                    _waypointsList.value = emptyList()
                }
            } catch (e: Exception) {
                e.printStackTrace()
            } finally {
                _isLoading.value = false
            }
        }
    }
}
