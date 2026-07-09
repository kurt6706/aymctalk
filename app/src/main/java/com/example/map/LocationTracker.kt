package com.example.map

import android.annotation.SuppressLint
import android.content.Context
import android.location.Location
import android.location.LocationListener
import android.location.LocationManager
import android.os.Bundle
import android.util.Log
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlin.math.*

class LocationTracker(private val context: Context) {
    private val TAG = "LocationTracker"
    private val locationManager = context.getSystemService(Context.LOCATION_SERVICE) as LocationManager

    private val _currentLocation = MutableStateFlow<Location?>(null)
    val currentLocation: StateFlow<Location?> = _currentLocation

    private val _speedKmh = MutableStateFlow(0f)
    val speedKmh: StateFlow<Float> = _speedKmh

    private val _distanceToRun = MutableStateFlow(12.4) // km
    val distanceToRun: StateFlow<Double> = _distanceToRun

    private val _etaMinutes = MutableStateFlow(15) // Minutes
    val etaMinutes: StateFlow<Int> = _etaMinutes

    // Standard club run endpoint: Ankara/Turkey center as base (39.9334, 32.8597)
    private val destinationLat = 39.9534
    private val destinationLng = 32.8797

    private val locationListener = object : LocationListener {
        override fun onLocationChanged(location: Location) {
            _currentLocation.value = location
            val speed = if (location.hasSpeed()) location.speed * 3.6f else 0.0f
            _speedKmh.value = speed

            val dist = calculateHaversineDistance(
                location.latitude, location.longitude,
                destinationLat, destinationLng
            )
            _distanceToRun.value = dist

            val speedVal = if (speed > 5) speed else 60.0f // standard cruising fallback
            val eta = (dist / speedVal) * 60
            _etaMinutes.value = eta.toInt().coerceIn(1, 180)
        }

        override fun onStatusChanged(provider: String?, status: Int, extras: Bundle?) {}
        override fun onProviderEnabled(provider: String) {}
        override fun onProviderDisabled(provider: String) {}
    }

    @SuppressLint("MissingPermission")
    fun startTracking() {
        try {
            val isGpsEnabled = locationManager.isProviderEnabled(LocationManager.GPS_PROVIDER)
            val isNetworkEnabled = locationManager.isProviderEnabled(LocationManager.NETWORK_PROVIDER)

            if (isGpsEnabled) {
                locationManager.requestLocationUpdates(
                    LocationManager.GPS_PROVIDER,
                    2000L,
                    1.0f,
                    locationListener
                )
                _currentLocation.value = locationManager.getLastKnownLocation(LocationManager.GPS_PROVIDER)
            } else if (isNetworkEnabled) {
                locationManager.requestLocationUpdates(
                    LocationManager.NETWORK_PROVIDER,
                    2000L,
                    1.0f,
                    locationListener
                )
                _currentLocation.value = locationManager.getLastKnownLocation(LocationManager.NETWORK_PROVIDER)
            } else {
                simulateMockMovement()
            }
        } catch (e: Exception) {
            Log.e(TAG, "Error starting location tracking", e)
            simulateMockMovement()
        }
    }

    fun stopTracking() {
        try {
            locationManager.removeUpdates(locationListener)
        } catch (e: Exception) {
            Log.e(TAG, "Error stopping location tracking", e)
        }
    }

    private fun simulateMockMovement() {
        val mockLocation = Location("MockProvider").apply {
            latitude = 39.9250
            longitude = 32.8540
            speed = 22.2f // ~80 km/h
            bearing = 45f
            time = System.currentTimeMillis()
        }
        _currentLocation.value = mockLocation
        _speedKmh.value = 80f
        _distanceToRun.value = 8.4
        _etaMinutes.value = 10
    }

    private fun calculateHaversineDistance(lat1: Double, lon1: Double, lat2: Double, lon2: Double): Double {
        val R = 6371.0 // Earth radius in km
        val dLat = Math.toRadians(lat2 - lat1)
        val dLon = Math.toRadians(lon2 - lon1)
        val a = sin(dLat / 2) * sin(dLat / 2) +
                cos(Math.toRadians(lat1)) * cos(Math.toRadians(lat2)) *
                sin(dLon / 2) * sin(dLon / 2)
        val c = 2 * atan2(sqrt(a), sqrt(1 - a))
        return R * c
    }
}
