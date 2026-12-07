package com.example.geotaskpro.service

import android.Manifest
import android.app.Notification
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.app.Service
import android.content.Intent
import android.content.pm.PackageManager
import android.content.pm.ServiceInfo
import android.location.Location
import android.os.Build
import android.os.IBinder
import android.os.Looper
import android.util.Log
import androidx.core.app.ActivityCompat
import androidx.core.app.NotificationCompat
import com.example.geotaskpro.MainActivity
import com.example.geotaskpro.R
import com.example.geotaskpro.data.TaskDatabase
import com.example.geotaskpro.utils.NotificationHelper
import com.google.android.gms.location.FusedLocationProviderClient
import com.google.android.gms.location.LocationCallback
import com.google.android.gms.location.LocationRequest
import com.google.android.gms.location.LocationResult
import com.google.android.gms.location.LocationServices
import com.google.android.gms.location.Priority
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.cancel
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.util.concurrent.ConcurrentHashMap

class LocationReminderService : Service() {

    private lateinit var fusedLocationClient: FusedLocationProviderClient
    private lateinit var locationCallback: LocationCallback
    private val serviceScope = CoroutineScope(Dispatchers.IO + SupervisorJob())

    private val CHANNEL_ID = "TASK_CHANNEL_SERVICE"
    private val NOTIFICATION_ID = 888

    // Tasks already notified; re-armed once the user moves far away again.
    // Thread-safe because location checks run concurrently on Dispatchers.IO.
    private val notifiedTaskIds: MutableSet<Int> = ConcurrentHashMap.newKeySet()

    override fun onCreate() {
        super.onCreate()
        fusedLocationClient = LocationServices.getFusedLocationProviderClient(this)
    }

    override fun onStartCommand(intent: Intent?, flags: Int, startId: Int): Int {
        // A location foreground service must not start without location permission
        // (e.g. if the user revoked it and the system restarts this sticky service).
        if (!hasLocationPermission()) {
            stopSelf()
            return START_NOT_STICKY
        }
        createNotificationChannel()
        try {
            startForegroundServiceNotification()
        } catch (e: Exception) {
            Log.e("LocationService", "Unable to start foreground service: ${e.message}")
            stopSelf()
            return START_NOT_STICKY
        }
        startLocationUpdates()
        return START_STICKY
    }

    private fun hasLocationPermission(): Boolean =
        ActivityCompat.checkSelfPermission(this, Manifest.permission.ACCESS_FINE_LOCATION) ==
                PackageManager.PERMISSION_GRANTED ||
                ActivityCompat.checkSelfPermission(this, Manifest.permission.ACCESS_COARSE_LOCATION) ==
                PackageManager.PERMISSION_GRANTED

    private fun createNotificationChannel() {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            val channel = NotificationChannel(
                CHANNEL_ID,
                "GeoTaskPro Active Service",
                NotificationManager.IMPORTANCE_LOW
            )
            val manager = getSystemService(NOTIFICATION_SERVICE) as NotificationManager
            manager.createNotificationChannel(channel)
        }
    }

    private fun startForegroundServiceNotification() {
        val intent = Intent(this, MainActivity::class.java)
        val pendingIntent = PendingIntent.getActivity(
            this,
            0,
            intent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )

        val notification: Notification = NotificationCompat.Builder(this, CHANNEL_ID)
            .setContentTitle("GeoTaskPro is Active")
            .setContentText("Scanning for nearby tasks...")
            .setSmallIcon(R.drawable.ic_launcher_foreground)
            .setContentIntent(pendingIntent)
            .setOngoing(true)
            .build()

        if (Build.VERSION.SDK_INT >= 34) {
            startForeground(NOTIFICATION_ID, notification, ServiceInfo.FOREGROUND_SERVICE_TYPE_LOCATION)
        } else {
            startForeground(NOTIFICATION_ID, notification)
        }
    }

    private fun startLocationUpdates() {
        if (!hasLocationPermission()) return
        // Avoid registering duplicate callbacks if the service is started again
        if (::locationCallback.isInitialized) return

        val request = LocationRequest.Builder(Priority.PRIORITY_HIGH_ACCURACY, 10000L)
            .setMinUpdateDistanceMeters(5f)
            .build()

        locationCallback = object : LocationCallback() {
            override fun onLocationResult(result: LocationResult) {
                result.lastLocation?.let { checkNearbyTasks(it) }
            }
        }

        try {
            fusedLocationClient.requestLocationUpdates(request, locationCallback, Looper.getMainLooper())
        } catch (e: SecurityException) {
            Log.e("LocationService", "Location permission missing: ${e.message}")
            stopSelf()
        }
    }

    private fun checkNearbyTasks(currentLocation: Location) {
        serviceScope.launch {
            try {
                val tasks = TaskDatabase.getDatabase(applicationContext).taskDao().getAllTasksSync()
                for (task in tasks) {
                    if (task.isCompleted) continue

                    val taskLocation = Location("").apply {
                        latitude = task.latitude
                        longitude = task.longitude
                    }
                    val distance = currentLocation.distanceTo(taskLocation).toInt()

                    when (ReminderPolicy.evaluate(distance, task.id in notifiedTaskIds)) {
                        ReminderPolicy.Action.NOTIFY -> {
                            // add() returns false if another check already claimed this task
                            if (!notifiedTaskIds.add(task.id)) continue
                            withContext(Dispatchers.Main) {
                                NotificationHelper.showNotification(
                                    applicationContext,
                                    "Task Reminder",
                                    "Your pending task is about ${distance}m away",
                                    task.latitude,
                                    task.longitude,
                                    task.title,
                                    task.description
                                )
                            }
                        }
                        ReminderPolicy.Action.RESET -> notifiedTaskIds.remove(task.id)
                        ReminderPolicy.Action.NONE -> Unit
                    }
                }
            } catch (e: Exception) {
                Log.e("LocationService", "Error: ${e.message}")
            }
        }
    }

    override fun onDestroy() {
        super.onDestroy()
        serviceScope.cancel()
        if (::locationCallback.isInitialized) {
            fusedLocationClient.removeLocationUpdates(locationCallback)
        }
    }

    override fun onBind(intent: Intent?): IBinder? = null
}
