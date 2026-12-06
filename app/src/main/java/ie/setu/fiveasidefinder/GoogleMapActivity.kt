package ie.setu.fiveasidefinder

import androidx.appcompat.app.AppCompatActivity
import android.Manifest
import android.content.pm.PackageManager
import android.os.Bundle
import androidx.activity.result.contract.ActivityResultContracts
import androidx.core.content.ContextCompat
import androidx.activity.enableEdgeToEdge

import com.google.android.gms.maps.CameraUpdateFactory
import com.google.android.gms.maps.GoogleMap
import com.google.android.gms.maps.OnMapReadyCallback
import com.google.android.gms.maps.SupportMapFragment
import com.google.android.gms.maps.model.LatLng
import com.google.android.gms.maps.model.MarkerOptions
import ie.setu.fiveasidefinder.databinding.ActivityGoogleMapBinding
import timber.log.Timber

class GoogleMapActivity : AppCompatActivity(), OnMapReadyCallback {

    private lateinit var mMap: GoogleMap
    private lateinit var binding: ActivityGoogleMapBinding
    // The Application object that holds the shared pitch store.
    private lateinit var app: MainApp

    // Ask for location permission, then show the user's location if it is allowed.
    private val locationPermission =
        registerForActivityResult(ActivityResultContracts.RequestPermission()) { granted ->
            if (granted) {
                showMyLocation()
            }
        }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        app = application as MainApp
        enableEdgeToEdge()

        binding = ActivityGoogleMapBinding.inflate(layoutInflater)
        setContentView(binding.root)

        // Obtain the SupportMapFragment and get notified when the map is ready to be used.
        val mapFragment = supportFragmentManager
            .findFragmentById(R.id.map) as SupportMapFragment
        mapFragment.getMapAsync(this)
    }

    // Called when the map is ready: add the pitch markers and move the camera.
    override fun onMapReady(googleMap: GoogleMap) {
        mMap = googleMap
        mMap.uiSettings.isZoomControlsEnabled = true

        // Add a marker for each pitch, showing its name and description when tapped.
        val pitches = app.pitches.findAll()
        pitches.forEach { pitch ->
            val position = LatLng(pitch.latitude, pitch.longitude)
            mMap.addMarker(
                MarkerOptions().position(position).title(pitch.name).snippet(pitch.description)
            )
        }
        Timber.d("Showing ${pitches.size} pitches on the Google map")

        // Move the camera to the first pitch.
        pitches.firstOrNull()?.let { first ->
            val position = LatLng(first.latitude, first.longitude)
            mMap.moveCamera(CameraUpdateFactory.newLatLngZoom(position, 12f))
        }

        showMyLocation()
    }

    // Show the blue my-location dot, asking for permission first if needed.
    private fun showMyLocation() {
        if (ContextCompat.checkSelfPermission(this, Manifest.permission.ACCESS_FINE_LOCATION)
            == PackageManager.PERMISSION_GRANTED
        ) {
            mMap.isMyLocationEnabled = true
        } else {
            locationPermission.launch(Manifest.permission.ACCESS_FINE_LOCATION)
        }
    }
}