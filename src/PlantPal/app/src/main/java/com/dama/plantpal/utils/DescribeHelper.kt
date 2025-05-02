package com.dama.plantpal.utils

import android.app.Activity
import android.widget.ImageView
import android.widget.LinearLayout
import android.widget.TextView
import androidx.cardview.widget.CardView
import androidx.constraintlayout.widget.ConstraintLayout
import com.dama.plantpal.R
import com.google.firebase.database.DataSnapshot
import com.google.firebase.database.GenericTypeIndicator

class DescribeHelper (private val activity: Activity){
    private val describeContainer: ConstraintLayout by lazy { activity.findViewById(R.id.describeContainer) }
    private val describeHeaderCard: CardView by lazy { activity.findViewById(R.id.describeHeaderCard) }
    private val arrowIcon: ImageView by lazy { activity.findViewById(R.id.describeArrowIcon) }
    private val synonym: TextView by lazy { activity.findViewById(R.id.synonym) }
    private val commonNames: TextView by lazy { activity.findViewById(R.id.commonName) }
    private val taxonomy: TextView by lazy { activity.findViewById(R.id.taxonomy) }
    private val edibleParts: TextView by lazy { activity.findViewById(R.id.edibleParts) }
    private val toxicity: TextView by lazy { activity.findViewById(R.id.toxicity) }
    private val block: TextView by lazy { activity.findViewById(R.id.block) }
    private val commonUses: TextView by lazy { activity.findViewById(R.id.commonUses) }
    private val descriptionExpandableCard: CardView by lazy { activity.findViewById(R.id.descriptionExpandableCard) }
    private val culturalSignificance: TextView by lazy { activity.findViewById(R.id.culture) }

    private val describeHeaderLayout: LinearLayout =
        activity.findViewById<LinearLayout>(R.id.describeHeaderLayout).apply {
            setOnClickListener {
                toggleExpandable(descriptionExpandableCard, arrowIcon)
            }
    }

    fun setDescriptionFields(snapshot: DataSnapshot) {
        block.text = getStringOrJoinList(snapshot, "description", "Description not available")
        commonNames.text = getStringOrJoinList(snapshot, "commonNames", "No common names").capitalizeEachWord()
        synonym.text = getStringOrJoinList(snapshot, "synonyms", "No synonyms")
            .split(", ")
            .take(5)
            .joinToString("\n") { it.capitalizeEachWord() }

        commonNames.text = getStringOrJoinList(snapshot, "commonNames", "No common names")
            .split(", ")
            .joinToString("\n") { it.capitalizeEachWord() }
        culturalSignificance.text = getStringOrJoinList(snapshot, "cultural_significance", "No cultural info")
        toxicity.text = getStringOrJoinList(snapshot, "toxicity", "No toxicity info")
        edibleParts.text = getStringOrJoinList(snapshot, "edible_parts", "No edible parts").capitalizeEachWord()
        commonUses.text = getStringOrJoinList(snapshot, "common_uses", "Uses not svailable")
        setTaxonomy(snapshot)
    }

    private fun setTaxonomy(snapshot: DataSnapshot) {
        val taxonomyData = snapshot.child("taxonomy").getValue(object : GenericTypeIndicator<Map<String, Any>>() {})
        taxonomy.text = taxonomyData?.let {
            """
            Class: ${getStringValue(it["class"])}
            Genus: ${getStringValue(it["genus"])}
            Family: ${getStringValue(it["family"])}
            Order: ${getStringValue(it["order"])}
            Phylum: ${getStringValue(it["phylum"])}
            Kingdom: ${getStringValue(it["kingdom"])}
            """.trimIndent()
        } ?: "Taxonomy data not available"
    }
}