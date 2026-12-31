package com.example.data

import android.annotation.SuppressLint
import android.content.Context
import android.content.Intent
import android.location.Location
import android.net.Uri
import com.google.android.gms.location.LocationServices
import com.google.android.gms.location.Priority
import com.google.android.gms.tasks.CancellationTokenSource
import kotlinx.coroutines.tasks.await

object LocationHelper {
    /**
     * Fetches the device's real GPS location only after runtime permission has been granted.
     * Never returns fake/mock coordinates.
     */
    @SuppressLint("MissingPermission")
    suspend fun getCurrentLocation(context: Context): Result<Pair<Double, Double>> {
        return try {
            val client = LocationServices.getFusedLocationProviderClient(context)
            val cts = CancellationTokenSource()
            val location: Location? = client.getCurrentLocation(Priority.PRIORITY_BALANCED_POWER_ACCURACY, cts.token).await()
                ?: client.lastLocation.await()
            if (location != null) {
                Result.success(location.latitude to location.longitude)
            } else {
                Result.failure(IllegalStateException("تعذر تحديد موقعك الحالي. تأكد من تفعيل خدمة الموقع (GPS)."))
            }
        } catch (e: Exception) {
            Result.failure(IllegalStateException(e.localizedMessage ?: "تعذر الوصول للموقع"))
        }
    }

    /**
     * Launches external maps turn-by-turn navigation without requiring any paid Maps SDK key.
     */
    fun openExternalNavigation(context: Context, lat: Double, lng: Double, label: String): Boolean {
        return try {
            val encodedLabel = Uri.encode(label)
            val uri = if (lat != 0.0 || lng != 0.0) {
                Uri.parse("geo:$lat,$lng?q=$lat,$lng($encodedLabel)")
            } else {
                Uri.parse("geo:0,0?q=$encodedLabel")
            }
            val intent = Intent(Intent.ACTION_VIEW, uri).apply {
                addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            }
            context.startActivity(intent)
            true
        } catch (_: Exception) {
            false
        }
    }
}
