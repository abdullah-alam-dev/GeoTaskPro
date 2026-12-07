package com.example.geotaskpro

import android.Manifest
import android.content.Intent
import android.content.pm.PackageManager
import android.graphics.Color
import android.location.Geocoder
import android.os.Build
import android.os.Bundle
import android.view.View
import android.widget.CheckBox
import android.widget.EditText
import android.widget.SearchView
import android.widget.TextView
import android.widget.Toast
import androidx.activity.viewModels
import androidx.appcompat.app.AppCompatActivity
import androidx.core.app.ActivityCompat
import androidx.core.content.ContextCompat
import androidx.lifecycle.lifecycleScope
import com.example.geotaskpro.data.Task
import com.example.geotaskpro.service.LocationReminderService
import com.example.geotaskpro.ui.TaskListActivity
import com.example.geotaskpro.utils.NotificationHelper
import com.example.geotaskpro.viewmodel.TaskViewModel
import com.google.android.gms.maps.CameraUpdateFactory
import com.google.android.gms.maps.GoogleMap
import com.google.android.gms.maps.OnMapReadyCallback
import com.google.android.gms.maps.SupportMapFragment
import com.google.android.gms.maps.model.BitmapDescriptorFactory
import com.google.android.gms.maps.model.Circle
import com.google.android.gms.maps.model.CircleOptions
import com.google.android.gms.maps.model.LatLng
import com.google.android.gms.maps.model.Marker
import com.google.android.gms.maps.model.MarkerOptions
import com.google.android.material.dialog.MaterialAlertDialogBuilder
import com.google.android.material.floatingactionbutton.ExtendedFloatingActionButton
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.util.Locale
import kotlin.math.abs

class MainActivity : AppCompatActivity(), OnMapReadyCallback {

    private lateinit var googleMap: GoogleMap
    private lateinit var searchView: SearchView
    private lateinit var btnTasks: ExtendedFloatingActionButton
    private lateinit var tvInstruction: TextView

    private val taskViewModel: TaskViewModel by viewModels()

    private val taskMarkers = mutableMapOf<Int, Marker>()
    private var taskHighlightCircle: Circle? = null
    private var pendingTaskLocation: LatLng? = null
    private var isTaskViewActive = false

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_main)

        NotificationHelper.createNotificationChannel(this)

        searchView = findViewById(R.id.searchView)
        searchView.setIconifiedByDefault(false)
        searchView.queryHint = "Search a place"

        btnTasks = findViewById(R.id.btnTasks)
        tvInstruction = findViewById(R.id.tvInstruction)

        handleIntentData(intent)

        btnTasks.setOnClickListener {
            startActivity(Intent(this, TaskListActivity::class.java))
        }

        val mapFragment = supportFragmentManager.findFragmentById(R.id.map) as SupportMapFragment
        mapFragment.getMapAsync(this)

        setupSearch()
        // Task observation starts in onMapReady(), once markers can be drawn.
        checkAndRequestPermissions()
    }

    override fun onNewIntent(intent: Intent) {
        super.onNewIntent(intent)
        setIntent(intent)
        handleIntentData(intent)
    }

    private fun handleIntentData(intent: Intent?) {
        val taskLat = intent?.getDoubleExtra("LAT", 0.0) ?: 0.0
        val taskLon = intent?.getDoubleExtra("LON", 0.0) ?: 0.0

        if (taskLat != 0.0 && taskLon != 0.0) {
            pendingTaskLocation = LatLng(taskLat, taskLon)
            isTaskViewActive = true
            if (::tvInstruction.isInitialized) {
                tvInstruction.visibility = View.GONE
            }
            if (::googleMap.isInitialized) {
                highlightTask(pendingTaskLocation!!)
            }
        }
    }

    private fun highlightTask(location: LatLng) {
        taskHighlightCircle?.remove()

        taskHighlightCircle = googleMap.addCircle(
            CircleOptions()
                .center(location)
                .radius(60.0)
                .strokeColor(Color.RED)
                .fillColor(Color.parseColor("#35FF0000"))
                .strokeWidth(7f)
        )

        val marker = taskMarkers.values.find {
            abs(it.position.latitude - location.latitude) < 0.0001 &&
                    abs(it.position.longitude - location.longitude) < 0.0001
        }

        marker?.let {
            it.showInfoWindow()
            googleMap.animateCamera(CameraUpdateFactory.newLatLngZoom(location, 17f))
        }
    }

    private fun observeTasks() {
        taskViewModel.allTasks.observe(this) { tasks ->
            // Remove markers for tasks that no longer exist
            val iterator = taskMarkers.entries.iterator()
            while (iterator.hasNext()) {
                val entry = iterator.next()
                if (tasks.none { it.id == entry.key }) {
                    entry.value.remove()
                    iterator.remove()
                }
            }

            // Add new markers / update existing ones
            tasks.forEach { task ->
                val position = LatLng(task.latitude, task.longitude)
                val marker = taskMarkers[task.id]
                if (marker == null) {
                    val newMarker = googleMap.addMarker(
                        MarkerOptions()
                            .position(position)
                            .title(task.title)
                            .snippet(task.description)
                            .icon(BitmapDescriptorFactory.defaultMarker(BitmapDescriptorFactory.HUE_RED))
                    )
                    if (newMarker != null) taskMarkers[task.id] = newMarker
                } else {
                    marker.title = task.title
                    marker.snippet = task.description
                    marker.position = position
                }
            }

            pendingTaskLocation?.let { loc ->
                highlightTask(loc)
                pendingTaskLocation = null
            }
        }
    }

    override fun onMapReady(map: GoogleMap) {
        googleMap = map
        googleMap.uiSettings.isZoomControlsEnabled = false
        googleMap.uiSettings.isMapToolbarEnabled = false

        googleMap.setInfoWindowAdapter(object : GoogleMap.InfoWindowAdapter {
            override fun getInfoWindow(marker: Marker): View {
                val view = layoutInflater.inflate(R.layout.custom_info_window, null)
                view.findViewById<TextView>(R.id.infoTitle).text = marker.title
                view.findViewById<TextView>(R.id.infoSnippet).text = marker.snippet
                return view
            }

            override fun getInfoContents(marker: Marker): View? = null
        })

        googleMap.setOnMapClickListener {
            taskHighlightCircle?.remove()
            taskMarkers.values.forEach { it.hideInfoWindow() }
            isTaskViewActive = false
        }

        if (!isTaskViewActive) {
            // Default camera: centre of Pakistan
            googleMap.moveCamera(CameraUpdateFactory.newLatLngZoom(LatLng(30.3753, 69.3451), 5f))
        }

        googleMap.setOnMapLongClickListener { latLng ->
            tvInstruction.visibility = View.GONE
            showTaskDialog(latLng)
        }

        observeTasks()
    }

    private fun checkAndRequestPermissions() {
        val needed = mutableListOf(
            Manifest.permission.ACCESS_FINE_LOCATION,
            Manifest.permission.ACCESS_COARSE_LOCATION
        )
        if (Build.VERSION.SDK_INT >= 33) {
            needed.add(Manifest.permission.POST_NOTIFICATIONS)
        }
        if (Build.VERSION.SDK_INT >= 34) {
            needed.add(Manifest.permission.FOREGROUND_SERVICE_LOCATION)
        }

        val missing = needed.filter {
            ContextCompat.checkSelfPermission(this, it) != PackageManager.PERMISSION_GRANTED
        }

        if (missing.isNotEmpty()) {
            ActivityCompat.requestPermissions(this, missing.toTypedArray(), 101)
        } else {
            startLocationServiceSafely()
        }
    }

    private fun startLocationServiceSafely() {
        val intent = Intent(this, LocationReminderService::class.java)
        try {
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
                startForegroundService(intent)
            } else {
                startService(intent)
            }
        } catch (e: Exception) {
            e.printStackTrace()
        }
    }

    override fun onRequestPermissionsResult(
        requestCode: Int,
        permissions: Array<out String>,
        grantResults: IntArray
    ) {
        super.onRequestPermissionsResult(requestCode, permissions, grantResults)
        if (requestCode != 101) return
        val locationGranted = permissions.indices.any { i ->
            (permissions[i] == Manifest.permission.ACCESS_FINE_LOCATION ||
                    permissions[i] == Manifest.permission.ACCESS_COARSE_LOCATION) &&
                    grantResults[i] == PackageManager.PERMISSION_GRANTED
        }
        if (grantResults.isNotEmpty() && grantResults.all { it == PackageManager.PERMISSION_GRANTED }) {
            startLocationServiceSafely()
        } else if (locationGranted) {
            // Location granted but e.g. notifications denied: reminders still run, just silently
            startLocationServiceSafely()
            Toast.makeText(this, "Enable notifications to receive task reminders", Toast.LENGTH_LONG).show()
        } else {
            Toast.makeText(this, "Location permission is required for nearby task reminders", Toast.LENGTH_LONG).show()
        }
    }

    private fun setupSearch() {
        searchView.setOnQueryTextListener(object : SearchView.OnQueryTextListener {
            override fun onQueryTextSubmit(query: String): Boolean {
                isTaskViewActive = false
                tvInstruction.visibility = View.GONE
                searchLocationInPakistan(query)
                searchView.clearFocus()
                return true
            }

            override fun onQueryTextChange(newText: String): Boolean = false
        })
    }

    private fun searchLocationInPakistan(query: String) {
        lifecycleScope.launch(Dispatchers.IO) {
            try {
                val geocoder = Geocoder(this@MainActivity, Locale.getDefault())
                @Suppress("DEPRECATION")
                val addresses = geocoder.getFromLocationName("$query, Pakistan", 1)
                withContext(Dispatchers.Main) {
                    if (!addresses.isNullOrEmpty() && ::googleMap.isInitialized) {
                        val addr = addresses[0]
                        googleMap.animateCamera(
                            CameraUpdateFactory.newLatLngZoom(LatLng(addr.latitude, addr.longitude), 16f)
                        )
                    } else {
                        Toast.makeText(this@MainActivity, "Location not found", Toast.LENGTH_SHORT).show()
                    }
                }
            } catch (e: Exception) {
                withContext(Dispatchers.Main) {
                    Toast.makeText(this@MainActivity, "Search unavailable. Check your connection.", Toast.LENGTH_SHORT).show()
                }
            }
        }
    }

    private fun showTaskDialog(latLng: LatLng) {
        val view = layoutInflater.inflate(R.layout.dialog_add_task, null)
        val etTitle = view.findViewById<EditText>(R.id.etTitle)
        val etDesc = view.findViewById<EditText>(R.id.etDescription)
        val cbCompleted = view.findViewById<CheckBox>(R.id.cbCompleted)

        MaterialAlertDialogBuilder(this)
            .setView(view)
            .setPositiveButton("Save") { _, _ ->
                val title = etTitle.text.toString()
                if (title.isNotEmpty()) {
                    taskViewModel.insert(
                        Task(
                            title = title,
                            description = etDesc.text.toString(),
                            latitude = latLng.latitude,
                            longitude = latLng.longitude,
                            isCompleted = cbCompleted.isChecked
                        )
                    )
                    Toast.makeText(this, "Task Saved!", Toast.LENGTH_SHORT).show()
                }
            }
            .setNegativeButton("Cancel", null)
            .show()
    }
}
