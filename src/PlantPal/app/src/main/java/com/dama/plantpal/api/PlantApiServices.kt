package com.dama.plantpal.api

import android.content.ContentResolver
import android.net.Uri
import android.util.Log
import com.amazonaws.auth.BasicAWSCredentials
import com.amazonaws.regions.Regions
import com.amazonaws.services.s3.AmazonS3Client
import com.amazonaws.services.s3.model.PutObjectRequest
import com.dama.plantpal.BuildConfig
import org.json.JSONArray
import org.json.JSONObject
import java.io.File
import java.net.HttpURLConnection
import java.net.URL
import java.net.URLEncoder

class PlantApiService: PlantApiServicesInterface {
    private val TAG = "PlantApiService"
    private val DEFAULT_LAT = 49.207
    private val DEFAULT_LON = 16.608

    override fun callPlantIdentificationAPI(imageBase64: String?): String? {
        if (imageBase64 == null) return null
        val details = listOf(
            "common_names", "url", "description", "taxonomy", "rank",
            "gbif_id", "inaturalist_id", "image", "synonyms", "edible_parts",
            "watering", "best_light_condition", "best_soil_type", "common_uses",
            "cultural_significance", "toxicity", "best_watering", "propagation_methods"
        ).joinToString(",")

        val url = "https://plant.id/api/v3/identification?details=$details&language=en"
        val payload = createPlantIdPayload(imageBase64)
        Log.d(TAG, "Identification payload: $payload")
        return makePlantIdPostRequest(url, payload)
    }

    override fun callPlantHealthAPI(imageBase64: String?): String? {
        if (imageBase64 == null) return null
        val details = listOf(
            "local_name", "description", "url", "treatment",
            "classification", "common_names", "cause"
        ).joinToString(",")

        val url = "https://plant.id/api/v3/health_assessment?details=$details"
        val payload = createPlantIdPayload(imageBase64)
        Log.d(TAG, "Health assessment payload: $payload")
        return makePlantIdPostRequest(url, payload)
    }

    fun createPlantIdPayload(imageBase64: String): String {
        return JSONObject().apply {
            put("images", JSONArray().apply { put(imageBase64) })
            put("latitude", DEFAULT_LAT)
            put("longitude", DEFAULT_LON)
            put("similar_images", true)
        }.toString().orEmpty()
    }

    private fun makePlantIdPostRequest(url: String, payload: String): String? {
        return try {
            (URL(url).openConnection() as HttpURLConnection).run {
                requestMethod = "POST"
                setRequestProperty("Api-Key", BuildConfig.PLANT_ID_API_KEY)
                setRequestProperty("Content-Type", "application/json")
                doOutput = true

                Log.d(TAG, "Sending to $url")
                outputStream.use { os ->
                    os.write(payload.toByteArray())
                    os.flush()
                }

                when (responseCode) {
                    HttpURLConnection.HTTP_OK, HttpURLConnection.HTTP_CREATED -> {
                        inputStream.bufferedReader().use { it.readText() }.also {
                            Log.d(TAG, "API response success: ${it.take(200)}...")
                        }
                    }
                    else -> {
                        errorStream?.bufferedReader()?.use { it.readText() }?.also {
                            Log.e(TAG, "API error ${responseCode}: ${it.take(200)}")
                        } ?: run {
                            Log.e(TAG, "API request failed with code $responseCode")
                        }
                        null
                    }
                }
            }
        } catch (e: Exception) {
            Log.e(TAG, "API request failed: ${e.message}")
            null
        }
    }

    override fun callPlantBookAPI(plantName: String): String? {
        val accessToken = getPlantBookAccessToken() ?: run {
            Log.e(TAG, "Failed to get access token")
            return null
        }

        val scientificName = plantName.replace("-", " ")
            .replace(" × ", " ")
            .lowercase()
            .trim()

        Log.d(TAG, "PlantBook search: $scientificName")
        val pid = searchPlantBook(scientificName, accessToken) ?: return null
        Log.d(TAG, "Found PID: $pid")
        return getPlantDetails(pid, accessToken)
    }

    private fun getPlantBookAccessToken(): String? {
        return try {
            (URL("https://open.plantbook.io/api/v1/token/").openConnection() as HttpURLConnection).run {
                requestMethod = "POST"
                setRequestProperty("Content-Type", "application/x-www-form-urlencoded")
                doOutput = true

                val postData = "grant_type=client_credentials" +
                        "&client_id=${BuildConfig.PLANT_BOOK_CLIENT_ID}" +
                        "&client_secret=${BuildConfig.PLANT_BOOK_CLIENT_SECRET}"

                outputStream.bufferedWriter().use { it.write(postData) }

                if (responseCode == HttpURLConnection.HTTP_OK) {
                    inputStream.bufferedReader().use {
                        JSONObject(it.readText()).getString("access_token")
                    }
                } else {
                    Log.e(TAG, "Token request failed: $responseCode")
                    null
                }
            }
        } catch (e: Exception) {
            Log.e(TAG, "Token request error: ${e.message}")
            null
        }
    }

    private fun searchPlantBook(query: String, token: String): String? {
        return try {
            val encodedQuery = URLEncoder.encode(query, "UTF-8")
            val url = "https://open.plantbook.io/api/v1/plant/search?alias=$encodedQuery"

            (URL(url).openConnection() as HttpURLConnection).run {
                requestMethod = "GET"
                setRequestProperty("Authorization", "Bearer $token")

                if (responseCode == HttpURLConnection.HTTP_OK) {
                    val response = inputStream.bufferedReader().use { it.readText() }
                    JSONObject(response).getJSONArray("results")
                        .takeIf { it.length() > 0 }
                        ?.getJSONObject(0)
                        ?.getString("pid")
                } else {
                    Log.e(TAG, "Search failed: $responseCode")
                    null
                }
            }
        } catch (e: Exception) {
            Log.e(TAG, "Search error: ${e.message}")
            null
        }
    }

    private fun getPlantDetails(pid: String, token: String): String? {
        return try {
            val encodedPid = URLEncoder.encode(pid, "UTF-8").replace("+", "%20")
            val url = "https://open.plantbook.io/api/v1/plant/detail/$encodedPid/"

            (URL(url).openConnection() as HttpURLConnection).run {
                requestMethod = "GET"
                setRequestProperty("Authorization", "Bearer $token")

                if (responseCode == HttpURLConnection.HTTP_OK) {
                    inputStream.bufferedReader().use { it.readText() }
                } else {
                    Log.e(TAG, "Details failed: $responseCode")
                    null
                }
            }
        } catch (e: Exception) {
            Log.e(TAG, "Details error: ${e.message}")
            null
        }
    }

    override fun uploadImageToS3(contentResolver: ContentResolver, uri: Uri, userId: String, nickname: String): String? {
        return contentResolver.openInputStream(uri)?.use { inputStream ->
            val tempFile = File.createTempFile("upload_", ".jpg").apply {
                outputStream().use { inputStream.copyTo(it) }
            }

            try {
                val key = "DEVELOPMENT/$userId/$nickname/${System.currentTimeMillis()}.jpg"
                AmazonS3Client(BasicAWSCredentials(
                    BuildConfig.S3_ACCESS_KEY,
                    BuildConfig.S3_SECRET_KEY
                )).apply {
                    setRegion(com.amazonaws.regions.Region.getRegion(Regions.EU_NORTH_1))
                    putObject(PutObjectRequest("plantpal-2", key, tempFile))
                }.getUrl("plantpal-2", key).toString().also {
                    Log.d(TAG, "Upload success: $it")
                }
            } catch (e: Exception) {
                Log.e(TAG, "Upload failed: ${e.message}")
                null
            } finally {
                tempFile.delete()
            }
        }
    }
}