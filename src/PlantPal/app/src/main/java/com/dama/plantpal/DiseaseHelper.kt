package com.dama.plantpal

import android.app.Activity
import android.view.View
import android.widget.ImageView
import android.widget.LinearLayout
import android.widget.TextView
import androidx.cardview.widget.CardView
import com.google.firebase.database.DataSnapshot
import com.google.firebase.database.GenericTypeIndicator

class DiseaseHelper(private val activity: Activity) {
    private val diseaseExpandableCard: CardView by lazy { activity.findViewById(R.id.diseaseExpandableCard) }
    private val diseaseArrowIcon: ImageView by lazy { activity.findViewById(R.id.diseaseArrowIcon) }
    private val diseaseDescription: TextView by lazy { activity.findViewById(R.id.diseaseDescription) }
    private val preventionTreatment: TextView by lazy { activity.findViewById(R.id.diseasePrevention) }
    private val biologicalTreatment: TextView by lazy { activity.findViewById(R.id.biologicalTreatment) }
    private val chemicalTreatment: TextView by lazy { activity.findViewById(R.id.chemicalTreatment) }
    private val diseaseHeaderLayout: LinearLayout = activity.findViewById<LinearLayout>(R.id.diseaseHeaderLayout).apply {
        setOnClickListener {
            toggleExpandable(diseaseExpandableCard, diseaseArrowIcon)
        }
    }

    fun checkAndDisplayDiseaseInfo(snapshot: DataSnapshot) {
        val diagnosisSnapshot = snapshot.child("diagnosis")
        if (diagnosisSnapshot.exists()) {
            showDiseaseInfo(diagnosisSnapshot)
            diseaseHeaderLayout.visibility = View.VISIBLE
            diseaseExpandableCard.visibility = View.GONE
        } else {
            diseaseHeaderLayout.visibility = View.GONE
            diseaseExpandableCard.visibility = View.GONE
        }
    }

    private fun showDiseaseInfo(diagnosisSnapshot: DataSnapshot) {
        diseaseDescription.text = getStringOrJoinList(diagnosisSnapshot, "description", "Not available")
        chemicalTreatment.text = getStringOrJoinList(diagnosisSnapshot, "treatment/chemical", "Not available")
        biologicalTreatment.text = getStringOrJoinList(diagnosisSnapshot, "treatment/biological", "Not available")
        preventionTreatment.text = getStringOrJoinList(diagnosisSnapshot, "treatment/prevention", "Not available")
    }



    private fun toggleExpandable(card: CardView, arrow: ImageView) {
        val isExpanded = card.visibility == View.VISIBLE
        card.visibility = if (isExpanded) View.GONE else View.VISIBLE
        arrow.rotation = if (isExpanded) 0f else 180f
    }
}