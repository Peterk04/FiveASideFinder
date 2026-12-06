package ie.setu.fiveasidefinder

import android.content.Intent
import android.net.Uri
import android.os.Bundle
import android.view.View
import android.widget.Button
import android.widget.ImageView
import android.widget.TextView
import androidx.activity.enableEdgeToEdge
import androidx.appcompat.app.AppCompatActivity
import androidx.core.view.ViewCompat
import androidx.core.view.WindowInsetsCompat
import org.osmdroid.config.Configuration
import org.osmdroid.tileprovider.tilesource.TileSourceFactory
import org.osmdroid.util.BoundingBox
import org.osmdroid.util.GeoPoint
import org.osmdroid.views.MapView
import org.osmdroid.views.overlay.CopyrightOverlay
import org.osmdroid.views.overlay.Marker
import timber.log.Timber

// Show every pitch on one map, with the selected pitch's details underneath.
class MapListActivity : AppCompatActivity() {

    // The Application object that holds the shared pitch store.
    private lateinit var app: MainApp
    private lateinit var mapView: MapView

    private lateinit var txtTitle: TextView
    private lateinit var txtDescription: TextView
    private lateinit var imgPlace: ImageView
    private lateinit var txtEmpty: TextView
    private lateinit var editButton: Button

    // The pitch whose marker was tapped last, if any.
    private var selectedPitch: Pitch? = null

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        app = application as MainApp
        enableEdgeToEdge()

        // osmdroid needs a user agent before it downloads tiles.
        Configuration.getInstance().userAgentValue = packageName
        setContentView(R.layout.activity_map_list)

        // Keep the system bars from covering the screen.
        ViewCompat.setOnApplyWindowInsetsListener(findViewById(R.id.main)) { view, insets ->
            val bars = insets.getInsets(WindowInsetsCompat.Type.systemBars())
            view.setPadding(bars.left, bars.top, bars.right, bars.bottom)
            insets
        }

        // Initialise views
        mapView = findViewById(R.id.mapList)
        txtTitle = findViewById(R.id.mapTitleText)
        txtDescription = findViewById(R.id.mapDescText)
        imgPlace = findViewById(R.id.mapImageView)
        txtEmpty = findViewById(R.id.mapEmptyText)
        editButton = findViewById(R.id.mapEditButton)

        // Open the form for the selected pitch.
        editButton.setOnClickListener {
            val pitch = selectedPitch ?: return@setOnClickListener
            Timber.d("Editing pitch id=${pitch.id} from the map")
            val intent = Intent(this, AddEditActivity::class.java)
            intent.putExtra("id", pitch.id)
            startActivity(intent)
        }

        // Go back to the screen that opened the map.
        findViewById<Button>(R.id.mapBackButton).setOnClickListener {
            finish()
        }

        // Configure OpenStreetMap
        mapView.setTileSource(TileSourceFactory.MAPNIK)
        mapView.setMultiTouchControls(true)

        // Show map attribution
        mapView.overlays.add(CopyrightOverlay(this))

        // The markers are loaded in onResume, so edits show when coming back.
    }

    private fun loadMarkers() {

        // Clear the old markers before adding the current pitches.
        mapView.overlays.removeAll { it is Marker }

        val pitches = app.pitches.findAll()
        Timber.d("Showing ${pitches.size} pitches on the map")

        // Show a message instead of an empty map when there are no pitches.
        if (pitches.isEmpty()) {
            txtEmpty.visibility = View.VISIBLE
            txtTitle.text = ""
            mapView.controller.setZoom(12.0)
            mapView.controller.setCenter(GeoPoint(52.245954, -7.139539))
            return
        }
        txtEmpty.visibility = View.GONE

        pitches.forEach { pitch ->

            val position = GeoPoint(
                pitch.latitude,
                pitch.longitude
            )

            val marker = Marker(mapView)

            marker.position = position
            marker.title = pitch.name
            marker.snippet = pitch.description

            marker.setAnchor(
                Marker.ANCHOR_CENTER,
                Marker.ANCHOR_BOTTOM
            )

            // Handle marker selection
            marker.setOnMarkerClickListener { _, _ ->

                displayPlace(pitch)

                // Return true to consume the click
                true
            }

            mapView.overlays.add(marker)
        }

        // Zoom so every pitch fits on the screen.
        if (pitches.size == 1) {
            val only = pitches.first()
            mapView.controller.setZoom(15.0)
            mapView.controller.setCenter(GeoPoint(only.latitude, only.longitude))
        } else {
            val box = BoundingBox.fromGeoPoints(
                pitches.map { GeoPoint(it.latitude, it.longitude) }
            )
            // Wait until the map has its size before fitting the markers.
            mapView.post {
                mapView.zoomToBoundingBox(box, false, 100)
            }
        }

        mapView.invalidate()
    }

    private fun displayPlace(pitch: Pitch) {

        selectedPitch = pitch
        editButton.isEnabled = true

        txtTitle.text = pitch.name

        txtDescription.text = pitch.description

        if (pitch.imageUri != null) {
            imgPlace.setImageURI(
                Uri.parse(pitch.imageUri)
            )
        } else {
            imgPlace.setImageDrawable(null)
        }
    }

    override fun onResume() {
        super.onResume()
        mapView.onResume()
        loadMarkers()

        // Show the latest details of the selected pitch, or clear them if it was deleted.
        val selected = selectedPitch?.let { app.pitches.findOne(it.id) }
        if (selected != null) {
            displayPlace(selected)
        } else {
            selectedPitch = null
            editButton.isEnabled = false
            if (app.pitches.findAll().isNotEmpty()) {
                txtTitle.text = getString(R.string.map_tap_marker)
            }
            txtDescription.text = ""
            imgPlace.setImageDrawable(null)
        }
    }

    override fun onPause() {
        super.onPause()
        mapView.onPause()
    }

    override fun onDestroy() {
        mapView.onDetach()
        super.onDestroy()
    }
}
