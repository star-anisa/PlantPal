package com.dama.plantpal.utils

import android.app.Activity
import android.graphics.Typeface
import android.text.Spannable
import android.text.SpannableString
import android.text.style.StyleSpan
import android.view.View
import android.view.ViewGroup
import android.widget.HorizontalScrollView
import android.widget.ImageView
import android.widget.LinearLayout
import android.widget.Toast
import androidx.cardview.widget.CardView
import com.bumptech.glide.Glide
import com.dama.plantpal.R
import com.google.firebase.database.DataSnapshot

fun String.capitalizeEachWord(): String {
    return this.split(" ").joinToString(" ") { word ->
        word.replaceFirstChar { if (it.isLowerCase()) it.titlecase() else it.toString() }
    }
}

fun formatTextWithBoldLabels(text: String): SpannableString {
    val spannable = SpannableString(text)
    val labels = listOf("PLANT NAME:",
        "COMMON NAMES:",
        "PROBABILITY:",
        "DESCRIPTION:",
        "DISEASE NAME:",
        "TREATMENT:",
        "CHEMICAL:",
        "BIOLOGICAL:",
        "PREVENTION:",
        "SUGGESTION")

    labels.forEach { label ->
        val startIndex = text.indexOf(label)
        if (startIndex != -1) {
            spannable.setSpan(
                StyleSpan(Typeface.BOLD),
                startIndex,
                startIndex + label.length,
                Spannable.SPAN_EXCLUSIVE_EXCLUSIVE
            )
        }
    }
    return spannable
}

fun initialiseHorizontalScrollView(activity: Activity, imageUrls: List<String>) {
    val root: LinearLayout = activity.findViewById(R.id.horizontal_gallery)
    root.removeAllViews()

    if (imageUrls.isEmpty()) return

    val horizontalScrollView = HorizontalScrollView(activity).apply {
        layoutParams = LinearLayout.LayoutParams(
            ViewGroup.LayoutParams.MATCH_PARENT,
            ViewGroup.LayoutParams.WRAP_CONTENT
        )
    }

    val linearLayout = LinearLayout(activity).apply {
        orientation = LinearLayout.HORIZONTAL
        layoutParams = LinearLayout.LayoutParams(
            ViewGroup.LayoutParams.WRAP_CONTENT,
            ViewGroup.LayoutParams.WRAP_CONTENT
        )
    }

    imageUrls.forEach { url ->
        ImageView(activity).apply {
            layoutParams = LinearLayout.LayoutParams(Config.HORIZONTAL_SCROLL_IMAGE_DIMENSION, Config.HORIZONTAL_SCROLL_IMAGE_DIMENSION).apply {
                setMargins(8, 0, 8, 0)
            }
            scaleType = ImageView.ScaleType.FIT_CENTER

            Glide.with(context)
                .load(url)
                .placeholder(R.drawable.login_page_image)
                .error(R.drawable.login_page_image)
                .override(Config.HORIZONTAL_SCROLL_IMAGE_DIMENSION, Config.HORIZONTAL_SCROLL_IMAGE_DIMENSION)
                .into(this)

            linearLayout.addView(this)
        }
    }

    horizontalScrollView.addView(linearLayout)
    root.addView(horizontalScrollView)
}

fun sanitizePlantName(name: String): String {
    return name.replace("[^a-zA-Z0-9]".toRegex(), "_")
}

fun showToast(activity: Activity, message: String) {
    Toast.makeText(activity, message, Toast.LENGTH_SHORT).show()
}
fun getStringOrJoinList(snapshot: DataSnapshot, field: String, default: String): String {
    val value = snapshot.child(field).value
    return when (value) {
        is String -> value.ifEmpty { default }
        is List<*> -> value.joinToString(", ").ifEmpty { default }
        else -> default
    }
}

fun getStringValue(value: Any?): String {
    return when (value) {
        is String -> value
        is List<*> -> value.joinToString(", ")
        else -> "N/A"
    }
}
fun toggleExpandable(card: CardView, arrow: ImageView) {
    val isExpanded = card.visibility == View.VISIBLE
    card.visibility = if (isExpanded) View.GONE else View.VISIBLE
    arrow.animate().rotation(if (isExpanded) 0f else 180f).start()
}

