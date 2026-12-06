package ie.setu.fiveasidefinder

// Let the list screen react when a pitch row is tapped or held.
interface OnPitchListener {
    fun onPitchClick(pitch: Pitch)
    fun onPitchLongClick(pitch: Pitch): Boolean
}
