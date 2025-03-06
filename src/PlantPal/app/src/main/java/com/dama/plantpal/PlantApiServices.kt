package com.dama.plantpal

import android.util.Log
import org.json.JSONArray
import org.json.JSONObject
import java.net.HttpURLConnection
import java.net.URL
import java.net.URLEncoder

object PlantApiService {

    fun callPlantIdentificationAPI(imageBase64: String?): String? {
        if (imageBase64 == null) return null
        val apiKey = "bmB2Qt48Jz1XES7oZGw1LJZMGSjYK0anYuxPGChqLSVDPTcdKc"
        val url = URL(
            "https://plant.id/api/v3/identification?details=common_names,url,description,taxonomy,rank,gbif_id,inaturalist_id,image,synonyms,edible_parts,watering," +
                    "best_light_condition,best_soil_type,common_uses,cultural_significance,toxicity,best_watering,propagation_methods,taxonomy&language=en"
        )

        val jsonPayload = JSONObject().apply {
            put("images", JSONArray().apply { put(imageBase64) })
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

            val responseCode = connection.responseCode
            if (responseCode == HttpURLConnection.HTTP_OK ||
                responseCode == HttpURLConnection.HTTP_CREATED
            ) {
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

    fun getAccessToken(): String? {
        val apiId = "O6nkNNijqrGBdK86voVEiLDUE90qg7KNA2L4Ruvn"
        val apiSecret =
            "81IJDMYNovVe1Rd2MQ8MQZuHU4eomlAb7FoTTxikSoTQRGLn61B3M4qp0q6qBNEaV9dOwL0gq80roKFO6oPNtkLL5cp0wYOJWvbO0wGah3hTbcGfGAXecP7Vr6Uwrne2"
        val url = URL("https://open.plantbook.io/api/v1/token/")

        return try {
            val connection = url.openConnection() as HttpURLConnection
            connection.requestMethod = "POST"
            connection.setRequestProperty("Content-Type", "application/x-www-form-urlencoded")

            val postData = "grant_type=client_credentials&client_id=$apiId&client_secret=$apiSecret"
            connection.doOutput = true
            connection.outputStream.bufferedWriter().use { it.write(postData) }

            if (connection.responseCode == HttpURLConnection.HTTP_OK) {
                val response = connection.inputStream.bufferedReader().use { it.readText() }
                JSONObject(response).getString("access_token")
            } else {
                Log.e("API_ERROR", "Failed to get access token. Response code: ${connection.responseCode}")
                null
            }
        } catch (e: Exception) {
            e.printStackTrace()
            null
        }
    }

    /**
     * Expects the full identification API response (as a JSON string) and then:
     * 1. Extracts the scientific name from the first suggestion.
     * 2. Searches for the plant by alias using the scientific name.
     * 3. Fetches the plant details using the plant id (pid) from the search results.
    **/
    fun callPlantBookAPI(identificationResponse: String): String? {
        val accessToken = getAccessToken() ?: return null

        // Extract the scientific name from the identification response
        val scientificName = try {
            val identificationJson = JSONObject(identificationResponse)
            val suggestions = identificationJson.getJSONObject("result")
                .getJSONObject("classification")
                .getJSONArray("suggestions")
            if (suggestions.length() == 0) {
                Log.e("API_ERROR", "No suggestions found in identification response")
                return null
            }
            suggestions.getJSONObject(0).getString("name")
        } catch (e: Exception) {
            Log.e("API_ERROR", "Error parsing identification response: ${e.message}", e)
            return null
        }

        // URL-encode the scientific name for safe use in a URL
        val encodedName = URLEncoder.encode(scientificName, "UTF-8")

        // Step 1: Search for the plant using the scientific name
        val searchUrl = URL("https://open.plantbook.io/api/v1/plant/search?alias=$encodedName")
        val searchResponse = try {
            val connection = searchUrl.openConnection() as HttpURLConnection
            connection.requestMethod = "GET"
            connection.setRequestProperty("Authorization", "Bearer $accessToken")

            if (connection.responseCode == HttpURLConnection.HTTP_OK) {
                connection.inputStream.bufferedReader().use { it.readText() }
            } else {
                Log.e("API_ERROR", "Plant search failed. Response code: ${connection.responseCode}")
                return null
            }
        } catch (e: Exception) {
            Log.e("API_ERROR", "Exception during plant search: ${e.message}", e)
            return null
        }

        // Parse search response to get PID
        val pid = try {
            val searchJson = JSONObject(searchResponse)
            val resultsArray = searchJson.getJSONArray("results")
            if (resultsArray.length() == 0) {
                Log.e("API_ERROR", "No search results found for $scientificName")
                return null
            }
            resultsArray.getJSONObject(0).getString("pid")
        } catch (e: Exception) {
            Log.e("API_ERROR", "Error parsing search response: ${e.message}", e)
            return null
        }

        // Step 2: Get plant details using PID
        // Fix: replace '+' with "%20" for URL path encoding
        val encodedPid = URLEncoder.encode(pid, "UTF-8").replace("+", "%20")
        val detailUrl = URL("https://open.plantbook.io/api/v1/plant/detail/$encodedPid/")

        return try {
            val connection = detailUrl.openConnection() as HttpURLConnection
            connection.requestMethod = "GET"
            connection.setRequestProperty("Authorization", "Bearer $accessToken")

            if (connection.responseCode == HttpURLConnection.HTTP_OK) {
                connection.inputStream.bufferedReader().use { it.readText() }
            } else {
                Log.e("API_ERROR", "Plant details failed. Response code: ${connection.responseCode}")
                null
            }
        } catch (e: Exception) {
            Log.e("API_ERROR", "Exception during plant details fetch: ${e.message}", e)
            null
        }
    }

}
