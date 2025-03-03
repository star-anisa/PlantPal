package com.dama.plantpal

import android.util.Log
import org.json.JSONObject

class PlantDataUtils {
    fun extractNames(plantIdJsonString: String, fallbackName: String): Pair<String, String> {
        return try {
            val json = JSONObject(plantIdJsonString)
            val suggestion = json.getJSONObject("result")
                .getJSONObject("classification")
                .getJSONArray("suggestions")
                .getJSONObject(0)

            val commonName = suggestion.getJSONObject("details")
                .optJSONArray("common_names")
                ?.takeIf { it.length() > 0 }
                ?.getString(0)
                ?: fallbackName  // Use provided fallback name

            val scientificName = suggestion.getString("name")

            Pair(commonName, scientificName)
        } catch (e: Exception) {
            Log.e("PlantDataUtils", "Error parsing plant data", e)
            Pair(fallbackName, "Unknown Species")
        }
    }
}