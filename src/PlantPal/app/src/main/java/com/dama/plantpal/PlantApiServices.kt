package com.dama.plantpal

import android.content.ContentResolver
import android.net.Uri
import android.util.Log
import com.amazonaws.auth.BasicAWSCredentials
import com.amazonaws.regions.Regions
import com.amazonaws.services.s3.AmazonS3Client
import com.amazonaws.services.s3.model.PutObjectRequest
import org.json.JSONArray
import org.json.JSONObject
import java.io.File
import java.io.InputStream
import java.net.HttpURLConnection
import java.net.URL
import java.net.URLEncoder

object PlantApiService {
    private const val TAG = "PlantApiService"
    private const val DEFAULT_LAT = 49.207
    private const val DEFAULT_LON = 16.608

    fun callPlantIdentificationAPI(imageBase64: String?): String? {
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

    fun callPlantHealthAPI(imageBase64: String?): String? {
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

    private fun createPlantIdPayload(imageBase64: String): String {
        return JSONObject().apply {
            put("images", JSONArray().apply { put(imageBase64) })
            put("latitude", DEFAULT_LAT)
            put("longitude", DEFAULT_LON)
            put("similar_images", true)
        }.toString()
    }

    private fun makePlantIdPostRequest(url: String, payload: String): String? {
        return makePostRequest(
            url = url,
            headers = mapOf(
                "Api-Key" to BuildConfig.PLANT_ID_API_KEY,
                "Content-Type" to "application/json"
            ),
            payload = payload
        ).also { response ->
            if (response != null) {
                Log.d(TAG, "API response: $response")
            } else {
                Log.e(TAG, "API request failed for URL: $url")
            }
        }
    }

    fun callPlantBookAPI(plantName: String): String? {
        val accessToken = getPlantBookAccessToken() ?: run {
            Log.e(TAG, "Failed to get PlantBook access token")
            return null
        }

        val scientificName = plantName.replace("-", " ").replace(" × ", " ").lowercase()
        Log.d(TAG, "Searching PlantBook for: $scientificName")

        val pid = searchPlantBook(scientificName, accessToken) ?: run {
            Log.e(TAG, "No results found for: $scientificName")
            return null
        }

        Log.d(TAG, "Found PlantBook PID: $pid")
        return getPlantDetails(pid, accessToken)
    }

    private fun getPlantBookAccessToken(): String? {
        val postData = "grant_type=client_credentials" +
                "&client_id=${BuildConfig.PLANT_BOOK_CLIENT_ID}" +
                "&client_secret=${BuildConfig.PLANT_BOOK_CLIENT_SECRET}"

        return makeFormUrlEncodedPostRequest(
            url = "https://open.plantbook.io/api/v1/token/",
            postData = postData
        )?.let {
            JSONObject(it).getString("access_token").also {
                Log.d(TAG, "Successfully obtained PlantBook access token")
            }
        }
    }

    private fun searchPlantBook(query: String, token: String): String? {
        val encodedQuery = URLEncoder.encode(query, "UTF-8")
        val response = makeGetRequest(
            url = "https://open.plantbook.io/api/v1/plant/search?alias=$encodedQuery",
            headers = mapOf("Authorization" to "Bearer $token")
        ) ?: return null

        return try {
            val results = JSONObject(response).getJSONArray("results")
            if (results.length() > 0) {
                results.getJSONObject(0).getString("pid").also {
                    Log.d(TAG, "PlantBook search successful for: $query")
                }
            } else {
                null
            }
        } catch (e: Exception) {
            Log.e(TAG, "Error parsing search response: ${e.message}")
            null
        }
    }

    private fun getPlantDetails(pid: String, token: String): String? {
        val encodedPid = URLEncoder.encode(pid, "UTF-8").replace("+", "%20")
        return makeGetRequest(
            url = "https://open.plantbook.io/api/v1/plant/detail/$encodedPid/",
            headers = mapOf("Authorization" to "Bearer $token")
        )?.also {
            Log.d(TAG, "Successfully retrieved details for PID: $pid")
        }
    }

    fun uploadImageToS3(contentResolver: ContentResolver, uri: Uri, userId: String, nickname: String): String? {
        return try {
            contentResolver.openInputStream(uri)?.use { inputStream ->
                val tempFile = createTempImageFile(inputStream).also {
                    Log.d(TAG, "Created temp file: ${it.absolutePath} (${it.length()} bytes)")
                }

                val key = "DEVELOPMENT/$userId/$nickname/${System.currentTimeMillis()}.jpg"
                uploadToS3(tempFile, key).also {
                    Log.d(TAG, if (it != null) "S3 upload successful" else "S3 upload failed")
                    tempFile.delete()
                }
            }
        } catch (e: Exception) {
            Log.e(TAG, "S3 upload failed: ${e.message}")
            null
        }
    }

    private fun createTempImageFile(inputStream: InputStream): File {
        return File.createTempFile("temp_image", ".jpg").apply {
            outputStream().use { inputStream.copyTo(it) }
        }
    }

    private fun uploadToS3(file: File, key: String): String? {
        return try {
            AmazonS3Client(
                BasicAWSCredentials(
                    BuildConfig.S3_ACCESS_KEY,
                    BuildConfig.S3_SECRET_KEY
                )
            ).apply {
                setRegion(com.amazonaws.regions.Region.getRegion(Regions.EU_NORTH_1))
            }.run {
                putObject(PutObjectRequest("plantpal-2", key, file))
                getUrl("plantpal-2", key).toString()
            }
        } catch (e: Exception) {
            Log.e(TAG, "S3 upload error: ${e.message}")
            null
        }
    }

    private fun makePostRequest(url: String, headers: Map<String, String>, payload: String): String? {
        return try {
            (URL(url).openConnection() as HttpURLConnection).run {
                requestMethod = "POST"
                headers.forEach { (key, value) -> setRequestProperty(key, value) }
                doOutput = true
                outputStream.use { it.write(payload.toByteArray()) }
                handleHttpResponse()
            }
        } catch (e: Exception) {
            Log.e(TAG, "POST request failed to $url: ${e.message}")
            null
        }
    }

    private fun makeGetRequest(url: String, headers: Map<String, String>): String? {
        return try {
            (URL(url).openConnection() as HttpURLConnection).run {
                requestMethod = "GET"
                headers.forEach { (key, value) -> setRequestProperty(key, value) }
                handleHttpResponse()
            }
        } catch (e: Exception) {
            Log.e(TAG, "GET request failed to $url: ${e.message}")
            null
        }
    }

    private fun makeFormUrlEncodedPostRequest(url: String, postData: String): String? {
        return makePostRequest(url, mapOf("Content-Type" to "application/x-www-form-urlencoded"), postData)
    }

    private fun HttpURLConnection.handleHttpResponse(): String? {
        return try {
            when (responseCode) {
                HttpURLConnection.HTTP_OK, HttpURLConnection.HTTP_CREATED ->
                    inputStream.readStream()?.also {
                        Log.d(TAG, "HTTP success (${responseCode})")
                    }

                else -> errorStream.readStream()?.let {
                    Log.e(TAG, "HTTP error ${responseCode}: $it")
                    null
                }
            }
        } finally {
            disconnect()
        }
    }

    private fun InputStream?.readStream(): String? = this?.bufferedReader()?.readText()
}