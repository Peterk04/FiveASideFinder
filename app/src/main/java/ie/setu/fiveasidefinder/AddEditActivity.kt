package ie.setu.fiveasidefinder

// Use Android's checkbox control.
import android.widget.CheckBox
// Use Android's dropdown control.
import android.widget.Spinner
import android.content.Intent
import android.os.Bundle
import android.view.Menu
import android.view.MenuItem
import androidx.appcompat.widget.Toolbar
import android.net.Uri
import android.widget.Button
import android.widget.ImageView
import androidx.activity.result.contract.ActivityResultContracts
import android.widget.EditText
import android.widget.Toast
import androidx.appcompat.app.AppCompatActivity
import timber.log.Timber

class AddEditActivity : AppCompatActivity() {

    // The Application object that holds the shared pitch store.
    private lateinit var app: MainApp

    // Keep the dropdown available when loading and saving pitches.
    private lateinit var surfaceInput: Spinner
    private lateinit var nameInput: EditText
    private lateinit var descriptionInput: EditText
    private lateinit var latitudeInput: EditText
    private lateinit var longitudeInput: EditText
    // Keep the checkbox available for loading and saving.
    private lateinit var floodlightsInput: CheckBox
    // Show the chosen photo and remember where it is stored.
    private lateinit var imagePreview: ImageView
    private var selectedImageUri: Uri? = null

    // Hold the selected pitch ID, or null when adding a new pitch.
    private var editingId: Long? = null

    // Show the XML form and load an existing pitch when an ID was passed in.
    override fun onCreate(savedInstanceState: Bundle?) {
        // Run the normal Activity setup.
        super.onCreate(savedInstanceState)
        app = application as MainApp

        // Show the form made in the visual Layout Editor.
        setContentView(R.layout.activity_add_edit)

        // Use the layout's toolbar as the app bar, titled for adding a pitch.
        val toolbar = findViewById<Toolbar>(R.id.toolbarAdd)
        toolbar.title = getString(R.string.title_add_pitch)
        setSupportActionBar(toolbar)

        // Connect each Kotlin property to its EditText in the XML.
        nameInput = findViewById(R.id.nameInput)
        descriptionInput = findViewById(R.id.descriptionInput)
        latitudeInput = findViewById(R.id.latitudeInput)
        longitudeInput = findViewById(R.id.longitudeInput)
        // Connect to the dropdown in the form layout.
        surfaceInput = findViewById(R.id.surfaceInput)
        // Connect to the checkbox in the form layout.
        floodlightsInput = findViewById(R.id.floodlightsInput)
        // Connect to the image preview in the form layout.
        imagePreview = findViewById(R.id.imageViewAdd)

        // Open the system picker and show the chosen photo.
        val imagePicker =
            registerForActivityResult(ActivityResultContracts.OpenDocument()) { uri: Uri? ->
                if (uri != null) {
                    // Keep access to the document URI for later use, when supported.
                    try {
                        contentResolver.takePersistableUriPermission(
                            uri,
                            android.content.Intent.FLAG_GRANT_READ_URI_PERMISSION
                        )
                    } catch (_: SecurityException) {
                        // Some providers may not grant persistable access.
                    }

                    selectedImageUri = uri
                    imagePreview.setImageURI(uri)
                    Timber.d("Picked image $uri")
                }
            }
        findViewById<Button>(R.id.imagePickButton).setOnClickListener {
            imagePicker.launch(arrayOf("image/*"))
        }

        // Fill the coordinates with the point chosen on the map.
        val mapPicker =
            registerForActivityResult(
                ActivityResultContracts.StartActivityForResult()
            ) { result ->
                if (result.resultCode == RESULT_OK) {
                    val data = result.data ?: return@registerForActivityResult
                    val selectedLatitude = data.getDoubleExtra("latitude", 0.0)
                    val selectedLongitude = data.getDoubleExtra("longitude", 0.0)

                    latitudeInput.setText(selectedLatitude.toString())
                    longitudeInput.setText(selectedLongitude.toString())
                }
            }

        // Open the map when Set location is tapped.
        findViewById<Button>(R.id.buttonLoc).setOnClickListener {
            val intent = Intent(this, MapPickerActivity::class.java)

            // Start the map at the coordinates already in the form, if there are any.
            val latitude = latitudeInput.text.toString().toDoubleOrNull()
            val longitude = longitudeInput.text.toString().toDoubleOrNull()
            if (latitude != null && longitude != null) {
                intent.putExtra("latitude", latitude)
                intent.putExtra("longitude", longitude)
            }

            // Pass the pitch's name and ID so the map can label it.
            intent.putExtra("name", nameInput.text.toString().trim())
            intent.putExtra("id", editingId ?: -1L)

            mapPicker.launch(intent)
        }

        // Find the form's Save and Cancel buttons.
        val saveButton = findViewById<Button>(R.id.saveButton)
        val cancelButton = findViewById<Button>(R.id.cancelButton)

        // Read the ID sent by the list; treat -1 as "adding a new pitch".
        editingId = intent.getLongExtra("id", -1L).takeIf { it != -1L }

        // When editing, change the heading and fill the fields.
        if (editingId != null) {
            toolbar.title = getString(R.string.title_edit_pitch)
            loadExistingPitch(editingId!!)
        }

        // Save the entered details when Save is tapped.
        saveButton.setOnClickListener {
            savePitch()
        }

        // Close the form without changing a pitch when Cancel is tapped.
        cancelButton.setOnClickListener {
            finish()
        }
    }

    // Find the selected pitch and copy its details into the form.
    private fun loadExistingPitch(id: Long) {
        // Look up the pitch that the list screen selected.
        val pitch = app.pitches.findOne(id)

        // Close the form if that pitch no longer exists.
        if (pitch == null) {
            Timber.w("Pitch id=$id not found")
            Toast.makeText(this, R.string.toast_pitch_not_found, Toast.LENGTH_SHORT).show()
            finish()
            return
        }

        // Display the saved values so they can be edited.
        nameInput.setText(pitch.name)
        descriptionInput.setText(pitch.description)
        latitudeInput.setText(pitch.latitude.toString())
        longitudeInput.setText(pitch.longitude.toString())
        // Read the choices in the same order as the dropdown.
        val surfaces = resources.getStringArray(R.array.pitch_surfaces)
        // Select the surface already stored for this pitch.
        surfaceInput.setSelection(surfaces.indexOf(pitch.surface))
        // Restore the saved checked or unchecked state when editing.
        floodlightsInput.isChecked = pitch.floodlights

        // Show the saved photo, or the gallery icon when there is none.
        selectedImageUri = pitch.imageUri?.let { Uri.parse(it) }

        if (selectedImageUri != null) {
            imagePreview.setImageURI(selectedImageUri)
        } else {
            imagePreview.setImageResource(android.R.drawable.ic_menu_gallery)
        }
    }

    // Validate the fields, create or update a pitch, and close the form.
    private fun savePitch() {
        // Read the text fields and remove extra spaces around the text.
        val name = nameInput.text.toString().trim()
        val description = descriptionInput.text.toString().trim()
        // Read the option currently selected in the dropdown.
        val surface = surfaceInput.selectedItem.toString()
        // Read true when the checkbox is checked and false when unchecked.
        val floodlights = floodlightsInput.isChecked

        // Stop and show an error if the pitch has no name.
        if (name.isEmpty()) {
            nameInput.error = getString(R.string.error_name_required)
            return
        }

        // Convert the latitude to a number without crashing on bad input.
        val latitude = latitudeInput.text.toString().toDoubleOrNull()

        // Stop and show an error if the latitude is not a number.
        if (latitude == null) {
            latitudeInput.error = getString(R.string.error_valid_number)
            return
        }

        // Convert the longitude to a number without crashing on bad input.
        val longitude = longitudeInput.text.toString().toDoubleOrNull()

        // Stop and show an error if the longitude is not a number.
        if (longitude == null) {
            longitudeInput.error = getString(R.string.error_valid_number)
            return
        }

        try {
            // An absent ID means this is a new pitch.
            if (editingId == null) {
                // Make a Pitch from the form values.
                val pitch = Pitch(
                    name = name,
                    description = description,
                    latitude = latitude,
                    // Include the coordinates and chosen surface in the pitch being saved.
                    longitude = longitude,
                    // Include the surface and checkbox value when creating or updating.
                    surface = surface,
                    floodlights = floodlights,
                    // Keep the chosen photo, if there is one.
                    imageUri = selectedImageUri?.toString()
                )

                // Check the values, then give the new pitch to the shared store.
                pitch.validate()
                app.pitches.create(pitch)
                Timber.d("Created pitch id=${pitch.id}, name=${pitch.name}")

                // Tell the user that the pitch was added.
                Toast.makeText(this, R.string.toast_pitch_created, Toast.LENGTH_SHORT).show()
            } else {
                // Keep the selected ID while replacing that pitch's details.
                val pitch = Pitch(
                    id = editingId!!,
                    name = name,
                    description = description,
                    latitude = latitude,
                    // Include the coordinates and chosen surface in the pitch being saved.
                    longitude = longitude,
                    // Include the surface and checkbox value when creating or updating.
                    surface = surface,
                    floodlights = floodlights,
                    // Keep the chosen photo, if there is one.
                    imageUri = selectedImageUri?.toString()
                )

                // Check the values, then update the matching pitch in the shared store.
                pitch.validate()
                app.pitches.update(pitch)
                Timber.d("Updated pitch id=${pitch.id}, name=${pitch.name}")

                // Tell the user that the edit was saved.
                Toast.makeText(this, R.string.toast_pitch_updated, Toast.LENGTH_SHORT).show()
            }
        } catch (e: IllegalArgumentException) {
            // Show what is wrong and keep the form open.
            Timber.w("Pitch not saved: ${e.message}")
            Toast.makeText(
                this,
                e.message ?: getString(R.string.error_check_values),
                Toast.LENGTH_LONG
            ).show()
            return
        }

        // Return to the menu or list that opened this form.
        finish()
    }

    // Load the menu resource with the Cancel item.
    override fun onCreateOptionsMenu(menu: Menu): Boolean {
        menuInflater.inflate(R.menu.menu_pitch, menu)
        return super.onCreateOptionsMenu(menu)
    }

    // Close the form without saving when Cancel is tapped.
    override fun onOptionsItemSelected(item: MenuItem): Boolean {
        when (item.itemId) {
            R.id.item_cancel -> {
                Timber.d("Cancel tapped in the toolbar")
                finish()
            }
        }
        return super.onOptionsItemSelected(item)
    }
}
