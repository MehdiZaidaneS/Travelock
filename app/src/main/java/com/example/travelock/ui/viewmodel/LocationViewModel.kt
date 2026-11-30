package com.example.travelock.ui.viewmodel

import android.app.Application
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.example.travelock.data.location.DeviceLocationProvider
import com.example.travelock.data.location.DeviceLocationResult
import kotlinx.coroutines.Job
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch

class LocationViewModel(
    application: Application
) : AndroidViewModel(application) {

    private val locationProvider =
        DeviceLocationProvider(application)

    private val _currentLocation =
        MutableStateFlow<DeviceLocationResult?>(null)

    val currentLocation: StateFlow<DeviceLocationResult?> =
        _currentLocation.asStateFlow()

    private val _isLocating = MutableStateFlow(false)
    val isLocating: StateFlow<Boolean> = _isLocating.asStateFlow()
    private var locationJob: Job? = null

    suspend fun trackMapLocation() {
        locationProvider.watchBrowsingLocation().collect { result ->
            locationJob?.cancel()
            _currentLocation.value = result
        }
    }

    fun refreshLocation(forceRefresh: Boolean = false) {
        if (locationJob?.isActive == true) return
        locationJob = viewModelScope.launch {
            _isLocating.value = true
            try {
                _currentLocation.value = locationProvider.getBrowsingLocation(forceRefresh)
            } finally {
                _isLocating.value = false
            }
        }
    }
}
