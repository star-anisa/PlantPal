package com.dama.plantpal.utils

import android.annotation.SuppressLint
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.widget.ImageView
import android.widget.TextView
import androidx.recyclerview.widget.RecyclerView
import com.bumptech.glide.Glide
import com.bumptech.glide.request.RequestOptions
import com.dama.plantpal.R
import java.text.SimpleDateFormat
import java.util.Locale
class PlantAlbumAdapter(private val images: List<Pair<String, String>>) :
    RecyclerView.Adapter<PlantAlbumAdapter.AlbumViewHolder>() {

    private var selectedPosition = -1
    private var isEditMode = false

    fun setEditMode(enable: Boolean) {
        isEditMode = enable
        if (!enable) {
            selectedPosition = -1
        }
        notifyDataSetChanged()
    }
    fun getImageEntries() = images
    class AlbumViewHolder(view: View) : RecyclerView.ViewHolder(view) {
        val ivImage: ImageView = view.findViewById(R.id.ivAlbumImage)
        val tvDate: TextView = view.findViewById(R.id.tvImageDate)
        val selectionOverlay: View = view.findViewById(R.id.selectionOverlay)
    }
    override fun onCreateViewHolder(parent: ViewGroup, viewType: Int): AlbumViewHolder {
        val view = LayoutInflater.from(parent.context)
            .inflate(R.layout.album_image, parent, false)
        return AlbumViewHolder(view)
    }

    override fun onBindViewHolder(holder: AlbumViewHolder, @SuppressLint("RecyclerView") position: Int) {
        val (imageUrl, timestamp) = images[position]

        holder.itemView.isSelected = (position == selectedPosition)
        holder.itemView.setOnClickListener {
            selectedPosition = position
            notifyDataSetChanged()
        }
        holder.selectionOverlay.visibility =
            if (isEditMode && position == selectedPosition) View.VISIBLE else View.GONE

        holder.itemView.setOnClickListener {
            if (isEditMode) {
                selectedPosition = position
                notifyDataSetChanged()
            }
        }
        val formattedDate = try {
            val parser = SimpleDateFormat("dd-MM-yyyy HH:mm:ss", Locale.getDefault())
            val formatter = SimpleDateFormat("MMM dd, yyyy HH:mm:ss", Locale.getDefault())
            formatter.format(parser.parse(timestamp) ?: timestamp)
        } catch (e: Exception) {
            timestamp
        }

        holder.tvDate.text = formattedDate

        Glide.with(holder.itemView.context)
            .load(imageUrl)
            .apply(RequestOptions().centerCrop())
            .into(holder.ivImage)
    }

    override fun getItemCount() = images.size

    fun getSelectedImage(): String? {
        return images.getOrNull(selectedPosition)?.first
    }
}

