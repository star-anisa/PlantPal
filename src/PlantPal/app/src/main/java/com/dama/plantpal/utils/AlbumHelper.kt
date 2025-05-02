package com.dama.plantpal.utils

import android.app.Activity
import android.view.View
import android.widget.ImageView
import android.widget.LinearLayout
import androidx.cardview.widget.CardView
import androidx.constraintlayout.widget.ConstraintLayout
import androidx.recyclerview.widget.GridLayoutManager
import androidx.recyclerview.widget.RecyclerView
import com.dama.plantpal.R
import com.google.firebase.database.DataSnapshot
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

class AlbumHelper(private val activity: Activity) {
    private val albumRecyclerView: RecyclerView by lazy {
        activity.findViewById<RecyclerView>(R.id.rvPlantAlbum).apply {
            layoutManager = GridLayoutManager(activity, 2)
            adapter = albumAdapter
        }
    }
    fun getCurrentImageEntries(): List<Pair<String, String>> {
        return albumAdapter.getImageEntries()
    }
    private val albumHeaderLayout: LinearLayout by lazy {
        activity.findViewById<LinearLayout>(R.id.albumHeaderLayout).apply {
            setOnClickListener { toggleExpandable(albumExpandableCard, albumArrowIcon) }
        }
    }

    private val albumExpandableCard: CardView by lazy {
        activity.findViewById(R.id.albumExpandableCard)
    }

    private val albumArrowIcon: ImageView by lazy {
        activity.findViewById(R.id.albumArrowIcon)
    }

    private val albumContainer: ConstraintLayout by lazy {
        activity.findViewById(R.id.albumContainer)
    }

    private val diseaseHeaderLayout: LinearLayout by lazy {
        activity.findViewById(R.id.diseaseHeaderLayout)
    }

    private var isExpanded = false
    private var albumAdapter: PlantAlbumAdapter = PlantAlbumAdapter(emptyList())

    private fun toggleExpandable(card: CardView, arrow: ImageView) {
        isExpanded = !isExpanded
        card.visibility = if (isExpanded) View.VISIBLE else View.GONE
        arrow.rotation = if (isExpanded) 180f else 0f
    }

    fun updateAlbumData(snapshot: DataSnapshot) {
        adjustContainerMargin()
        val albumEntries = processSnapshot(snapshot)
        updateAdapter(albumEntries)
        handleVisibility(albumEntries)
    }

    private fun adjustContainerMargin() {
        val params = albumContainer.layoutParams as ConstraintLayout.LayoutParams
        params.topMargin = activity.resources.getDimensionPixelSize(
            if (diseaseHeaderLayout.visibility == View.GONE) R.dimen.activity_vertical_margin_neg
            else R.dimen.activity_vertical_margin_pos
        )
        albumContainer.layoutParams = params
    }

    private fun processSnapshot(snapshot: DataSnapshot): List<Pair<String, String>> {
        return snapshot.child("imageGallery").children
            .mapNotNull { albumSnapshot ->
                val url = albumSnapshot.child("url").getValue(String::class.java)
                val timestamp = albumSnapshot.child("timestamp").getValue(String::class.java)
                if (url != null && timestamp != null) Pair(url, timestamp) else null
            }
            .sortedByDescending { parseDate(it.second) }
    }

    private fun parseDate(timestamp: String): Date {
        return SimpleDateFormat("dd-MM-yyyy HH:mm:ss", Locale.getDefault()).parse(timestamp) ?: Date(0)
    }

    private fun updateAdapter(entries: List<Pair<String, String>>) {
        albumAdapter = PlantAlbumAdapter(entries)
        albumRecyclerView.adapter = albumAdapter
    }

    private fun handleVisibility(entries: List<Pair<String, String>>) {
        when {
            entries.isEmpty() -> {
                albumHeaderLayout.visibility = View.GONE
                albumExpandableCard.visibility = View.GONE
            }
            else -> {
                albumHeaderLayout.visibility = View.VISIBLE
                albumExpandableCard.visibility = if (isExpanded) View.VISIBLE else View.GONE
            }
        }
    }
}