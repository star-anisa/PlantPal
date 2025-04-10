package com.dama.plantpal

import android.app.Activity
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.widget.ImageView
import androidx.recyclerview.widget.RecyclerView
import com.bumptech.glide.Glide
import com.bumptech.glide.load.resource.bitmap.RoundedCorners
import com.bumptech.glide.request.RequestOptions


class AlbumAdapter(
    private val activity: Activity,
    private val imageUrls: List<String>
) : RecyclerView.Adapter<AlbumAdapter.ViewHolder>() {

    private var selectedPosition = -1

    inner class ViewHolder(view: View) : RecyclerView.ViewHolder(view) {
        val ivImage: ImageView = view.findViewById(R.id.ivGridImage)
        val selectionOverlay: View = view.findViewById(R.id.selectionOverlay)
    }

    override fun onCreateViewHolder(parent: ViewGroup, viewType: Int): ViewHolder {
        val view = LayoutInflater.from(parent.context)
            .inflate(R.layout.grid_item_image, parent, false)
        return ViewHolder(view)
    }

    override fun onBindViewHolder(holder: ViewHolder, position: Int) {
        val cornerRadius = activity.resources.getDimensionPixelSize(R.dimen.activity_vertical_margin_pos)

        Glide.with(activity)
            .load(imageUrls[position])
            .apply(
                RequestOptions()
                    .transform(RoundedCorners(cornerRadius))
                    .override(500, 500)
            )
            .into(holder.ivImage)

        holder.selectionOverlay.visibility =
            if (position == selectedPosition) View.VISIBLE else View.GONE

        holder.itemView.setOnClickListener {
            selectedPosition = holder.adapterPosition
            notifyDataSetChanged()
        }
    }

    override fun getItemCount() = imageUrls.size

    fun getSelectedImage() = imageUrls.getOrNull(selectedPosition)
}