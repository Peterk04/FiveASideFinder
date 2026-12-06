package ie.setu.fiveasidefinder

import android.net.Uri
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.widget.ImageView
import android.widget.TextView
import androidx.recyclerview.widget.RecyclerView
import timber.log.Timber

// Connect the pitch data to the row layout used by RecyclerView.
class PitchAdapter(
    private var pitches: List<Pitch>,
    private val listener: OnPitchListener
) : RecyclerView.Adapter<PitchAdapter.PitchViewHolder>() {

    // Keep references to the views inside one pitch row.
    class PitchViewHolder(itemView: View) : RecyclerView.ViewHolder(itemView) {
        // Find the view that will show the pitch ID and name.
        val titleText: TextView = itemView.findViewById(R.id.titleText)

        // Find the view that will show the description.
        val descriptionText: TextView = itemView.findViewById(R.id.descriptionText)

        // Find the view that will show the coordinates.
        val coordinatesText: TextView = itemView.findViewById(R.id.coordinatesText)

        // Find the view that will show the pitch's photo.
        val markImage: ImageView = itemView.findViewById(R.id.markImage)
    }

    // Create a new row from item_pitch.xml when RecyclerView needs one.
    override fun onCreateViewHolder(parent: ViewGroup, viewType: Int): PitchViewHolder {
        // Turn the XML row layout into a View.
        val view = LayoutInflater.from(parent.context)
            .inflate(R.layout.item_pitch, parent, false)

        // Store the row's child views in a ViewHolder.
        return PitchViewHolder(view)
    }

    // Put one pitch's details and the tap and hold actions into a row.
    override fun onBindViewHolder(holder: PitchViewHolder, position: Int) {
        // Get the pitch that belongs at this position.
        val pitch = pitches[position]

        // Read the text templates from strings.xml.
        val context = holder.itemView.context

        // Show the pitch's ID and name.
        holder.titleText.text = context.getString(R.string.row_title, pitch.id, pitch.name)

        // Turn the Boolean into a readable answer.
        val lights = context.getString(if (pitch.floodlights) R.string.yes else R.string.no)

        // Show the details using the existing TextView.
        holder.descriptionText.text =
            context.getString(R.string.row_details, pitch.description, pitch.surface, lights)

        // Show the pitch's latitude and longitude.
        holder.coordinatesText.text =
            context.getString(R.string.row_coordinates, pitch.latitude, pitch.longitude)

        // Show this pitch's photo, or the gallery icon when there is none.
        val imageUri = pitch.imageUri?.let { Uri.parse(it) }

        if (imageUri != null) {
            holder.markImage.setImageURI(imageUri)
        } else {
            holder.markImage.setImageResource(
                android.R.drawable.ic_menu_gallery
            )
        }

        // Tap the row to edit this pitch.
        holder.itemView.setOnClickListener {
            listener.onPitchClick(pitch)
        }

        // Hold the row to delete this pitch.
        holder.itemView.setOnLongClickListener {
            listener.onPitchLongClick(pitch)
        }
    }

    // Tell RecyclerView how many pitch rows it needs.
    override fun getItemCount(): Int {
        return pitches.size
    }

    // Replace the displayed data and ask RecyclerView to redraw its rows.
    fun updatePitches(newPitches: List<Pitch>) {
        pitches = newPitches
        Timber.d("Showing ${newPitches.size} pitches")
        notifyDataSetChanged()
    }
}
