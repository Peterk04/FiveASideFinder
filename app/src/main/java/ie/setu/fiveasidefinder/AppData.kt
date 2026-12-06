package ie.setu.fiveasidefinder

import android.content.Context
import java.io.File

// Let every screen use the same collection of pitches, saved in a JSON file.
object AppData {

    lateinit var pitches: PitchMemStore
        private set

    // Open the store using a JSON file in the app's private storage.
    fun initialize(context: Context) {
        val file = File(
            context.filesDir,
            "pitches.json"
        )

        pitches = PitchMemStore(file)
    }
}
