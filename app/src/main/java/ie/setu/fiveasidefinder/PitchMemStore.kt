package ie.setu.fiveasidefinder

import com.google.firebase.firestore.FirebaseFirestore
import com.google.gson.GsonBuilder
import com.google.gson.reflect.TypeToken
import java.io.File
import java.util.concurrent.atomic.AtomicLong

// Keep the pitches in memory and in a JSON file so they survive a restart.
class PitchMemStore(private val file: File) {
    // val keeps the list reference and ID generator from being reassigned.
    private val pitches = ArrayList<Pitch>()
    private val lastId = AtomicLong(0L)

    // Write the JSON with line breaks so the file is easy to read.
    private val gson = GsonBuilder()
        .setPrettyPrinting()
        .create()

    // Load any pitches saved last time when the store is made.
    init {
        load()
    }

    // Read the saved pitches and carry on numbering after the highest ID.
    private fun load() {
        if (!file.exists()) return

        val type = object : TypeToken<ArrayList<Pitch>>() {}.type

        val loaded: ArrayList<Pitch> =
            gson.fromJson(file.readText(), type) ?: arrayListOf()

        pitches.clear()
        pitches.addAll(loaded)

        lastId.set(pitches.maxOfOrNull { it.id } ?: 0L)
    }

    // Write every pitch to the JSON file.
    private fun save() {
        file.parentFile?.mkdirs()
        file.writeText(gson.toJson(pitches))
    }

    // declare the type this function returns with List<Pitch>
    fun findAll(): List<Pitch> {
        return pitches
    }
    // declare a param and give it an id before storing it
    fun create(pitch: Pitch) {
        pitch.validate()
        pitch.id = lastId.incrementAndGet()
        pitches.add(pitch)
        save()
        saveToCloud(pitch)
    }
    // boolean tells if a pitch with this id was updated
    fun update(pitch: Pitch): Boolean {
        pitch.validate()

        // Find the pitch stored in mem by ID and then change its details.
        val foundPitch = findOne(pitch.id)
        return if (foundPitch != null) {
            foundPitch.name = pitch.name
            foundPitch.description = pitch.description
            foundPitch.latitude = pitch.latitude
            foundPitch.longitude = pitch.longitude
            // Save surface changes when an existing pitch is edited.
            foundPitch.surface = pitch.surface
            // Save changes made to the floodlights checkbox.
            foundPitch.floodlights = pitch.floodlights
            // Save the chosen photo when an existing pitch is edited.
            foundPitch.imageUri = pitch.imageUri
            save()
            saveToCloud(foundPitch)
            true
        } else {
            false
        }
    }

    // Long is the id type
    // the result is false if that ID does not exist
    fun delete(id: Long): Boolean {
        val foundPitch = findOne(id)
        return if (foundPitch != null) {
            pitches.remove(foundPitch)
            save()
            deleteFromCloud(id)
            true
        } else {
            false
        }
    }

    // A missing ID returns null, which the caller must handle.
    // ? means can return null
    fun findOne(id: Long): Pitch? {
        return pitches.find { pitch -> pitch.id == id }
    }

    // Copy one pitch to the Firestore "pitches" collection, using its id as the document name.
    private fun saveToCloud(pitch: Pitch) {
        FirebaseFirestore.getInstance().collection("pitches")
            .document(pitch.id.toString())
            .set(pitch)
    }

    // Load the pitches back from Firestore, for when the phone has none saved yet.
    fun loadFromCloud() {
        FirebaseFirestore.getInstance().collection("pitches")
            .get()
            .addOnSuccessListener { result ->
                pitches.clear()
                pitches.addAll(result.toObjects(Pitch::class.java))
                lastId.set(pitches.maxOfOrNull { it.id } ?: 0L)
                save()
            }
    }

    // Remove a deleted pitch from the Firestore "pitches" collection.
    private fun deleteFromCloud(id: Long) {
        FirebaseFirestore.getInstance().collection("pitches")
            .document(id.toString())
            .delete()
    }
}