package com.dama.plantpal

import android.util.Log
import org.json.JSONArray
import org.json.JSONObject
import java.net.HttpURLConnection
import java.net.URL

//class PlantApiService {
//
//    companion object {

        fun callPlantIdentificationAPI(imageBase64: String?): String? {
            if (imageBase64 == null) return null
            val apiKey = BuildConfig.PLANT_ID_API_KEY;
            val url = URL("https://plant.id/api/v3/identification?details=common_names,url,description,taxonomy,rank,gbif_id,inaturalist_id,image,synonyms,edible_parts,watering,best_light_condition,best_soil_type,common_uses,cultural_significance,toxicity,best_watering&language=en")

            val jsonPayload = JSONObject().apply {
                put("images", JSONArray().apply {
                    put(imageBase64)
                })
                put("latitude", 49.207)
                put("longitude", 16.608)
                put("similar_images", true)
            }.toString()

            return try {
                val connection = url.openConnection() as HttpURLConnection
                connection.requestMethod = "POST"
                connection.setRequestProperty("Api-Key", apiKey)
                connection.setRequestProperty("Content-Type", "application/json")
                connection.doOutput = true

                Log.d("API_DEBUG", "Payload: $jsonPayload")

                connection.outputStream.use { outputStream ->
                    outputStream.write(jsonPayload.toByteArray())
                    outputStream.flush()
                }

                // Check the response code
                val responseCode = connection.responseCode
                if (responseCode == HttpURLConnection.HTTP_OK || responseCode == HttpURLConnection.HTTP_CREATED) {
                    val responseBody = connection.inputStream.bufferedReader().use { it.readText() }
                    Log.d("API_SUCCESS", "Response Body: $responseBody")
                    responseBody
                } else {
                    val errorResponse = connection.errorStream?.bufferedReader()?.use { it.readText() }
                    Log.e("API_ERROR", "Response Code: $responseCode\nError: $errorResponse")
                    null
                }
            } catch (e: Exception) {
                e.printStackTrace()
                Log.e("API_ERROR", "Exception occurred: ${e.message}")
                null
            }
        }

        fun callPlantBookAPI(apiResponse: String): String? {
            val apiKey = BuildConfig.PLANT_BOOK_API_KEY;
            val jsonResponse = JSONObject(apiResponse)
            val firstPlantName = jsonResponse.getJSONObject("result")
                .getJSONObject("classification")
                .getJSONArray("suggestions")
                .getJSONObject(0)
                .getString("name").lowercase().replace("-", " ") // plantID has a "-" in some plant names, where plant book always uses spaces
            Log.d("first plant name", firstPlantName)

            val url = URL("https://open.plantbook.io/api/v1/plant/detail/$firstPlantName/")

            return try {
                val connection = url.openConnection() as HttpURLConnection
                connection.requestMethod = "GET"
                connection.setRequestProperty("Authorization", "Token $apiKey")

                // Check the response code
                val responseCode = connection.responseCode
                if (responseCode == HttpURLConnection.HTTP_OK || responseCode == HttpURLConnection.HTTP_CREATED) {
                    val responseBody = connection.inputStream.bufferedReader().use { it.readText() }
                    Log.d("API_SUCCESS", "Response Body: $responseBody")
                    responseBody
                } else {
                    val errorResponse = connection.errorStream?.bufferedReader()?.use { it.readText() }
                    Log.e("API_ERROR", "Response Code: $responseCode\nError: $errorResponse")
                    null
                }
            } catch (e: Exception) {
                e.printStackTrace()
                Log.e("API_ERROR", "Exception occurred: ${e.message}")
                null
            }
        }
//    }
//}