package com.dama.plantpal.utils;

import android.app.Activity
import android.util.Log
import android.view.View
import android.widget.ImageView
import android.widget.LinearLayout
import androidx.cardview.widget.CardView
import android.widget.TextView
import com.dama.plantpal.R
import com.google.firebase.database.DataSnapshot

class CareHelper(private val activity: Activity) {
    private val arrowIcon: ImageView by lazy { activity.findViewById(R.id.careArrowIcon) }
    private val careExpandableCard: CardView by lazy { activity.findViewById(R.id.careExpandableCard) }
    private val wateringInstruction: TextView by lazy { activity.findViewById(R.id.wateringInstruction) }
    private val propInstruction: TextView by lazy { activity.findViewById(R.id.propInstruction) }
    private val lightInstruction: TextView by lazy { activity.findViewById(R.id.lightInstruction) }
    private val soilInstruction: TextView by lazy { activity.findViewById(R.id.soilInstruction) }

    private val careHeaderLayout: LinearLayout  =
        activity.findViewById<LinearLayout>(R.id.careHeaderLayout).apply {
            setOnClickListener {
                Log.d("CareHelper", "Care header clicked!")
                toggleExpandable(careExpandableCard, arrowIcon)
            }

    }

    private fun toggleExpandable(card: CardView, arrow: ImageView) {
        val isExpanded = card.visibility == View.VISIBLE
        card.visibility = if (isExpanded) View.GONE else View.VISIBLE
        arrow.rotation = if (isExpanded) 0f else 180f
    }

    fun updateCareInstructions(snapshot: DataSnapshot) {
        wateringInstruction.text = getStringOrJoinList(snapshot, "best_watering", "Not available")
        soilInstruction.text = getStringOrJoinList(snapshot, "best_soil_type", "Not available")
        lightInstruction.text = getStringOrJoinList(snapshot, "best_light_condition", "Not available")
        propInstruction.text = getStringOrJoinList(snapshot, "propagation_methods", "Not available")
            .capitalizeEachWord()
    }
}