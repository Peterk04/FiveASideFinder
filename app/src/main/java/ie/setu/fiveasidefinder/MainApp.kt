package ie.setu.fiveasidefinder

import android.app.Application
import timber.log.Timber
import java.io.File

// One instance of this class is made for the whole app, so every screen can share the pitches.
class MainApp : Application() {

    lateinit var pitches: PitchMemStore

    override fun onCreate() {
        super.onCreate()

        // Start Timber once for the whole app.
        Timber.plant(Timber.DebugTree())

        // Load the saved pitches from a JSON file in the app's private storage.
        pitches = PitchMemStore(File(filesDir, "pitches.json"))
        Timber.i("FiveASideFinder started with ${pitches.findAll().size} pitches")
    }
}
