package com.dama.plantpal.api

import android.content.ContentResolver
import android.net.Uri

interface PlantApiServicesInterface {
    fun callPlantIdentificationAPI(imageBase64: String?): String?
    fun callPlantHealthAPI(imageBase64: String?): String?
    fun callPlantBookAPI(plantName: String): String?
    fun uploadImageToS3(contentResolver: ContentResolver, uri: Uri, userId: String, nickname: String): String?
}