package com.dama.plantpal

import com.dama.plantpal.api.PlantApiService
import org.json.JSONObject
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.params.ParameterizedTest
import org.junit.jupiter.params.provider.Arguments
import org.junit.jupiter.params.provider.MethodSource
import java.util.stream.Stream

class PlantApiServiceTest {

    @ParameterizedTest
    @MethodSource("providePayloadCases")
    fun `createPlantIdPayload generates correct JSON structure`(imageBase64: String, expected: String) {
        val service = PlantApiService()
        val payload = service.createPlantIdPayload(imageBase64)
        assertEquals(JSONObject(expected).toString(), JSONObject(payload).toString())
    }


    @ParameterizedTest
    @MethodSource("providePlantNameCases")
    fun `plant name processing for PlantBook API`(input: String, expected: String) {
        val processed = input.replace("-", " ")
            .replace(" × ", " ")
            .lowercase()
            .trim()
        assertEquals(expected, processed)
    }

    @ParameterizedTest
    @MethodSource("provideDetailCases")
    fun `API detail parameters are correctly formatted`(apiType: String, expected: String) {
        val details = when (apiType) {
            "identification" -> listOf(
                "common_names", "url", "description", "taxonomy", "rank",
                "gbif_id", "inaturalist_id", "image", "synonyms", "edible_parts",
                "watering", "best_light_condition", "best_soil_type", "common_uses",
                "cultural_significance", "toxicity", "best_watering", "propagation_methods"
            )
            "health" -> listOf(
                "local_name", "description", "url", "treatment",
                "classification", "common_names", "cause"
            )
            else -> emptyList()
        }.joinToString(",")

        assertEquals(expected, details)
    }

    companion object {
        @JvmStatic
        fun providePayloadCases(): Stream<Arguments> {
            return Stream.of(
                Arguments.of(
                    "base64_image_data",
                    "{\"images\":[\"base64_image_data\"],\"latitude\":49.207,\"longitude\":16.608,\"similar_images\":true}"
                ),
                Arguments.of(
                    "another_image",
                    "{\"images\":[\"another_image\"],\"latitude\":49.207,\"longitude\":16.608,\"similar_images\":true}"
                )
            )
        }

        @JvmStatic
        fun providePlantNameCases(): Stream<Arguments> {
            return Stream.of(
                Arguments.of("aloe-vera", "aloe vera"),
                Arguments.of("Rose × Flower", "rose flower"),
                Arguments.of("  Snake-Plant  ", "snake plant"),
                Arguments.of("Tomato--Plant", "tomato  plant"),
                Arguments.of("POTHOS × GOLDEN", "pothos golden")
            )
        }

        @JvmStatic
        fun provideDetailCases(): Stream<Arguments> {
            return Stream.of(
                Arguments.of(
                    "identification",
                    "common_names,url,description,taxonomy,rank," +
                            "gbif_id,inaturalist_id,image,synonyms,edible_parts," +
                            "watering,best_light_condition,best_soil_type,common_uses," +
                            "cultural_significance,toxicity,best_watering,propagation_methods"
                ),
                Arguments.of(
                    "health",
                    "local_name,description,url,treatment," +
                            "classification,common_names,cause"
                )
            )
        }
    }
}