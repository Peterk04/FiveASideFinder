package ie.setu.fiveasidefinder

// Use the search control added to the XML.
import androidx.appcompat.widget.SearchView
import android.content.Intent
import android.os.Bundle
import android.view.Menu
import android.view.MenuItem
import androidx.appcompat.app.AppCompatDelegate
import androidx.appcompat.widget.Toolbar
import android.widget.Button
import androidx.activity.enableEdgeToEdge
import androidx.appcompat.app.AppCompatActivity
import androidx.core.view.ViewCompat
import androidx.core.view.WindowInsetsCompat
import androidx.recyclerview.widget.LinearLayoutManager
import androidx.recyclerview.widget.RecyclerView
import androidx.appcompat.app.AlertDialog
import timber.log.Timber

class MarkListActivity : AppCompatActivity() {

    // The Application object that holds the shared pitch store.
    private lateinit var app: MainApp

    // Keep the list and its adapter available to the other functions.
    private lateinit var recyclerView: RecyclerView
    private lateinit var adapter: PitchAdapter
    // Keep the search box available when refreshing the list.
    private lateinit var searchInput: SearchView

    // Show the list layout and connect it to the shared pitch store.
    override fun onCreate(savedInstanceState: Bundle?) {
        // Perform the normal Activity setup.
        super.onCreate(savedInstanceState)
        app = application as MainApp

        // Let the app draw behind the system bars.
        enableEdgeToEdge()

        // Show the list screen designed in XML.
        setContentView(R.layout.activity_mark_list)

        // Use the layout's toolbar as the app bar and set its title.
        val toolbar = findViewById<Toolbar>(R.id.toolbar)
        toolbar.title = getString(R.string.title_pitches)
        setSupportActionBar(toolbar)

        // Add padding so the system bars do not cover the screen.
        ViewCompat.setOnApplyWindowInsetsListener(findViewById(R.id.main)) { view, insets ->
            // Measure the status and navigation bars.
            val bars = insets.getInsets(WindowInsetsCompat.Type.systemBars())

            // Apply that space around the list screen.
            view.setPadding(bars.left, bars.top, bars.right, bars.bottom)

            // Return the insets after handling them.
            insets
        }

        // Find the RecyclerView in the list layout.
        recyclerView = findViewById(R.id.pitchesRecyclerView)

        // Give the adapter the pitches and a listener for taps and long presses.
        adapter = PitchAdapter(
            pitches = app.pitches.findAll(),
            listener = object : OnPitchListener {

                // Tap a row to edit that pitch.
                override fun onPitchClick(pitch: Pitch) {
                    editPitch(pitch)
                }

                // Hold a row to delete that pitch.
                override fun onPitchLongClick(pitch: Pitch): Boolean {
                    deletePitch(pitch)
                    return true
                }
            }
        )

        // Arrange pitch rows in a vertical scrolling list.
        recyclerView.layoutManager = LinearLayoutManager(this)

        // Connect the adapter to the RecyclerView.
        recyclerView.adapter = adapter

        // Connect to the search box in the layout.
        searchInput = findViewById(R.id.pitchSearch)

// Update the list when the user changes the search.
        searchInput.setOnQueryTextListener(object : SearchView.OnQueryTextListener {

            // Results already update while typing, so handle Search without extra work.
            override fun onQueryTextSubmit(query: String?): Boolean {
                return true
            }

            // Show the matching pitches whenever the text changes.
            override fun onQueryTextChange(newText: String?): Boolean {
                refreshPitches()
                return true
            }
        })

        // Find the button below the list.
        val returnButton = findViewById<Button>(R.id.returnButton)

        // Return to the main menu when the button is tapped.
        returnButton.setOnClickListener {
            startActivity(Intent(this, MainActivity::class.java))
        }
    }

    // Show pitches matching the search text.
    private fun refreshPitches() {
        // Read the search text and remove spaces around it.
        val query = searchInput.query.toString().trim()

        // Keep pitches whose name or description contains the text.
        val matches = app.pitches.findAll().filter { pitch ->
            pitch.name.contains(query, ignoreCase = true) ||
                    pitch.description.contains(query, ignoreCase = true)
        }

        // Display the matches using the adapter from Lab 5.
        adapter.updatePitches(matches)
    }

    // Refresh the rows after returning from the edit screen.
    override fun onResume() {
        // Let Android resume the Activity first.
        super.onResume()

        // Only refresh after onCreate has made the adapter.
        if (::adapter.isInitialized) {
            // Refresh the list while keeping the current search applied.
            refreshPitches()
        }
    }

    // Open the form with the selected pitch's ID so it can be edited.
    private fun editPitch(pitch: Pitch) {
        Timber.d("Editing pitch id=${pitch.id}, name=${pitch.name}")

        // Prepare an Intent for the existing add/edit screen.
        val intent = Intent(this, AddEditActivity::class.java)

        // Pass the selected ID to tell the form which pitch to load.
        intent.putExtra("id", pitch.id)

        // Open the form.
        startActivity(intent)
    }

    // Ask first, then remove the selected pitch and refresh the visible list.
    private fun deletePitch(pitch: Pitch) {
        AlertDialog.Builder(this)
            .setTitle(R.string.dialog_delete_title)
            .setMessage(R.string.dialog_delete_message)
            .setPositiveButton(R.string.button_delete) { _, _ ->
                // Delete the pitch with this ID from the shared store.
                app.pitches.delete(pitch.id)
                Timber.d("Deleted pitch id=${pitch.id}")

                // Refresh the list while keeping the current search applied.
                refreshPitches()
            }
            .setNegativeButton(R.string.button_cancel, null)
            .show()
    }

    // Load the menu resource and show its items on the toolbar.
    override fun onCreateOptionsMenu(menu: Menu): Boolean {
        menuInflater.inflate(R.menu.menu_pitch_list, menu)
        return super.onCreateOptionsMenu(menu)
    }

    // Open the screen that matches the tapped menu item.
    override fun onOptionsItemSelected(item: MenuItem): Boolean {
        when (item.itemId) {
            R.id.item_add -> {
                Timber.d("Add tapped in the toolbar")
                startActivity(Intent(this, AddEditActivity::class.java))
            }
            R.id.item_map -> {
                Timber.d("Map tapped in the toolbar")
                startActivity(Intent(this, MapListActivity::class.java))
            }
            R.id.item_night -> {
                // Switch between night mode and day mode.
                if (AppCompatDelegate.getDefaultNightMode() == AppCompatDelegate.MODE_NIGHT_YES) {
                    AppCompatDelegate.setDefaultNightMode(AppCompatDelegate.MODE_NIGHT_NO)
                } else {
                    AppCompatDelegate.setDefaultNightMode(AppCompatDelegate.MODE_NIGHT_YES)
                }
            }
        }
        return super.onOptionsItemSelected(item)
    }
}