package ie.setu.fiveasidefinder

// a data class to represent one pitch and give functions such as toString and copy
data class Pitch(
    var id: Long = 0L, // the store assigns an id when the pitch is added
    var name: String = "",
    var description: String = "",
    var latitude: Double = 0.0,
    // Keep the longitude, with a comma because another field follows.
    var longitude: Double = 0.0,
    // Store the selected surface; existing pitches use this default.
    var surface: String = "Astro turf",
    //add option for floodlights
    var floodlights: Boolean = false,
    // Keep the chosen photo's URI, or null when there is no photo.
    var imageUri: String? = null
) {
    // Check the values before the store saves them.
    fun validate() {
        require(name.isNotBlank()) {
            "Name must not be empty."
        }

        require(latitude.isFinite() && latitude in -90.0..90.0) {
            "Latitude must be between -90 and 90."
        }

        require(longitude.isFinite() && longitude in -180.0..180.0) {
            "Longitude must be between -180 and 180."
        }
    }
}