package ie.setu.fiveasidefinder

import android.app.Activity
import android.os.Bundle
import android.widget.Button
import androidx.appcompat.app.AppCompatActivity
import androidx.core.content.ContextCompat
import org.osmdroid.config.Configuration
import org.osmdroid.events.MapEventsReceiver
import org.osmdroid.tileprovider.tilesource.TileSourceFactory
import org.osmdroid.util.GeoPoint
import org.osmdroid.views.MapView
import org.osmdroid.views.overlay.MapEventsOverlay
import org.osmdroid.views.overlay.Marker
import timber.log.Timber

// Show an OSM map so the user can tap where the pitch is.
class MapPickerActivity : AppCompatActivity() {

    // The Application object that holds the shared pitch store.
    private lateinit var app: MainApp
    private lateinit var map: MapView
    private var selectedPoint: GeoPoint? = null
    private var marker: Marker? = null
    // The name and ID of the pitch being placed, sent by the form.
    private var pitchName = ""
    private var pitchId = -1L

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        app = application as MainApp

        // osmdroid needs a user agent before it downloads tiles.
        Configuration.getInstance().userAgentValue = packageName
        setContentView(R.layout.activity_map_picker)

        map = findViewById(R.id.map)
        map.setTileSource(TileSourceFactory.MAPNIK)
        map.setMultiTouchControls(true)

        // Start over SETU Waterford unless a location was passed in.
        val lat = intent.getDoubleExtra("latitude", 52.245954)
        val lon = intent.getDoubleExtra("longitude", -7.139539)
        val start = GeoPoint(lat, lon)
        pitchName = intent.getStringExtra("name") ?: ""
        pitchId = intent.getLongExtra("id", -1L)

        map.controller.setZoom(18.0)
        map.controller.setCenter(start)
        setSelectedPoint(start)
        showExistingMarkers()

        // Move the selected marker wherever the map is tapped or held.
        val receiver = object : MapEventsReceiver {
            override fun singleTapConfirmedHelper(point: GeoPoint): Boolean {
                setSelectedPoint(point)
                return true
            }

            override fun longPressHelper(point: GeoPoint): Boolean {
                setSelectedPoint(point)
                return true
            }
        }
        map.overlays.add(MapEventsOverlay(receiver))

        // Send the chosen point back to the form.
        findViewById<Button>(R.id.confirmLocationButton).setOnClickListener {
            val point = selectedPoint ?: return@setOnClickListener
            val result = intent
                .putExtra("latitude", point.latitude)
                .putExtra("longitude", point.longitude)

            Timber.d("Picked location ${point.latitude}, ${point.longitude}")
            setResult(Activity.RESULT_OK, result)
            finish()
        }
    }

    // Put the selected marker on the given point.
    private fun setSelectedPoint(point: GeoPoint) {
        selectedPoint = point

        if (marker == null) {
            marker = Marker(map).apply {
                setAnchor(Marker.ANCHOR_CENTER, Marker.ANCHOR_BOTTOM)
            }
            map.overlays.add(marker)
        }

        marker?.position = point
        marker?.title = pitchName.ifBlank { getString(R.string.map_selected_location) }
        map.invalidate()
    }

    override fun onResume() {
        super.onResume()
        map.onResume()
    }

    override fun onPause() {
        map.onPause()
        super.onPause()
    }

    // Show the pitches that are already saved.
    private fun showExistingMarkers() {
        // Leave out the pitch being edited, since the selected marker shows it.
        val pitches = app.pitches.findAll().filter { it.id != pitchId }

        pitches.forEach { pitch ->
            val point = GeoPoint(
                pitch.latitude,
                pitch.longitude
            )

            val marker = Marker(map).apply {
                position = point
                title = pitch.name
                snippet = pitch.description
                // Use a star so saved pitches look different from the selected point.
                icon = ContextCompat.getDrawable(
                    this@MapPickerActivity,
                    android.R.drawable.star_big_on
                )
                setAnchor(
                    Marker.ANCHOR_CENTER,
                    Marker.ANCHOR_BOTTOM
                )
            }

            map.overlays.add(marker)
        }

        map.invalidate()
    }
}
