package com.example.naviniti

import android.app.Application
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.launch

/**
 * Tracking ViewModel
 * Sits between LocationRepository and UI
 * Survives screen rotation — repository does not restart
 * UI observes locationState from here
 */
class TrackingViewModel(application: Application) : AndroidViewModel(application) {

    // Repository is created once and lives with ViewModel
    private val repository = LocationRepository(application)

    // Expose state flow directly to UI
    val locationState: StateFlow<LocationState> = repository.locationState

    init {
        // Start tracking as soon as ViewModel is created
        // Permission must already be granted before ViewModel is created
        viewModelScope.launch {
            repository.start()
        }
    }

    /**
     * Call when app goes to background to save battery
     */
    fun pauseTracking() {
        repository.stop()
    }

    /**
     * Call when app comes back to foreground
     */
    fun resumeTracking() {
        repository.start()
    }

    /**
     * Hard reset — clears EKF state and restarts
     * Use if location gets badly stuck
     */
    fun resetTracking() {
        viewModelScope.launch {
            repository.reset()
            repository.start()
        }
    }

    /**
     * Automatically called when ViewModel is destroyed
     * Cleans up GPS and sensors
     */
    override fun onCleared() {
        super.onCleared()
        repository.stop()
    }
}