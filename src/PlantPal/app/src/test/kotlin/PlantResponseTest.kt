package com.dama.plantpal

import com.google.gson.Gson
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.params.ParameterizedTest
import org.junit.jupiter.params.provider.Arguments
import org.junit.jupiter.params.provider.MethodSource
import java.util.stream.Stream

class PlantResponseTest {

    private val gson = Gson()

    @ParameterizedTest
    @MethodSource("provideSuggestionJsonCases")
    fun `Suggestion toMap converts correctly with JSON input`(jsonString: String, expectedMap: Map<String, Any>) {
        val plantResponse = gson.fromJson(jsonString, PlantResponse::class.java)
        val suggestion = plantResponse.result.classification.suggestions.first()
        val actualMap = suggestion.toMap()

        val expectedTaxonomy = expectedMap["taxonomy"] as Taxonomy
        val actualTaxonomy = actualMap["taxonomy"] as Taxonomy
        assertEquals(expectedTaxonomy, actualTaxonomy)
        assertEquals(expectedMap.minus("taxonomy"), actualMap.minus("taxonomy"))
    }

    @ParameterizedTest
    @MethodSource("provideSensorDetailsCases")
    fun `PlantSensorDetails toMap converts correctly`(sensorDetails: PlantSensorDetails, expectedMap: Map<String, Any>) {
        assertEquals(expectedMap, sensorDetails.toMap())
    }

    companion object {
        @JvmStatic
        fun provideSuggestionJsonCases(): Stream<Arguments> {
            val completeJson = """
            {
                "result": {
                    "classification": {
                        "suggestions": [
                            {
                                "name": "Rose",
                                "probability": 0.9,
                                "similar_images": [{"url": "url1"}, {"url": "url2"}],
                                "details": {
                                    "common_names": ["Rose", "Gulab"],
                                    "synonyms": ["Rosa"],
                                    "description": {"value": "A beautiful flower"},
                                    "edible_parts": ["petals"],
                                    "taxonomy": {
                                        "class": "Magnoliopsida",
                                        "genus": "Rosa",
                                        "family": "Rosaceae",
                                        "order": "Rosales",
                                        "phylum": "Angiospermae",
                                        "kingdom": "Plantae"
                                    },
                                    "propagation_methods": ["cuttings"],
                                    "best_light_condition": "Full sun",
                                    "best_soil_type": "Loamy",
                                    "common_uses": "Ornamental",
                                    "cultural_significance": "Love symbol",
                                    "toxicity": "Non-toxic",
                                    "best_watering": "Moderate"
                                }
                            }
                        ]
                    }
                }
            }
            """.trimIndent()

            val incompleteJson = """
            {
                "result": {
                    "classification": {
                        "suggestions": [
                            {
                                "name": "Unknown",
                                "probability": 0.3,
                                "similar_images": [],
                                "details": {
                                    "taxonomy": {}
                                }
                            }
                        ]
                    }
                }
            }
            """.trimIndent()

            return Stream.of(
                Arguments.of(
                    completeJson,
                    mapOf(
                        "species" to "Rose",
                        "probability" to 0.9,
                        "similarImages" to listOf("url1", "url2"),
                        "commonNames" to listOf("Rose", "Gulab"),
                        "description" to "A beautiful flower",
                        "edible_parts" to listOf("petals"),
                        "propagation_methods" to listOf("cuttings"),
                        "best_light_condition" to "Full sun",
                        "best_soil_type" to "Loamy",
                        "common_uses" to "Ornamental",
                        "cultural_significance" to "Love symbol",
                        "toxicity" to "Non-toxic",
                        "best_watering" to "Moderate",
                        "synonyms" to listOf("Rosa"),
                        "taxonomy" to Taxonomy(
                            className = "Magnoliopsida",
                            genus = "Rosa",
                            family = "Rosaceae",
                            order = "Rosales",
                            phylum = "Angiospermae",
                            kingdom = "Plantae"
                        )
                    )
                ),
                Arguments.of(
                    incompleteJson,
                    mapOf(
                        "species" to "Unknown",
                        "probability" to 0.3,
                        "similarImages" to emptyList<String>(),
                        "commonNames" to emptyList<String>(),
                        "description" to "Not available",
                        "edible_parts" to emptyList<String>(),
                        "propagation_methods" to emptyList<String>(),
                        "best_light_condition" to "Not specified",
                        "best_soil_type" to "Not specified",
                        "common_uses" to "Not specified",
                        "cultural_significance" to "Not specified",
                        "toxicity" to "Not specified",
                        "best_watering" to "Not specified",
                        "synonyms" to emptyList<String>(),
                        "taxonomy" to Taxonomy()
                    )
                )
            )
        }

        @JvmStatic
        fun provideSensorDetailsCases(): Stream<Arguments> {
            return Stream.of(
                Arguments.of(
                    PlantSensorDetails(),
                    mapOf(
                        "max_temp" to Config.UNACHIEVEABLE_DEFAULT_VALUE,
                        "min_temp" to Config.UNACHIEVEABLE_DEFAULT_VALUE,
                        "max_env_humid" to Config.UNACHIEVEABLE_DEFAULT_VALUE,
                        "min_env_humid" to Config.UNACHIEVEABLE_DEFAULT_VALUE,
                        "max_light_lux" to Config.UNACHIEVEABLE_DEFAULT_VALUE,
                        "min_light_lux" to Config.UNACHIEVEABLE_DEFAULT_VALUE,
                        "max_soil_moist" to Config.UNACHIEVEABLE_DEFAULT_VALUE,
                        "min_soil_moist" to Config.UNACHIEVEABLE_DEFAULT_VALUE
                    )
                ),
                Arguments.of(
                    PlantSensorDetails(
                        max_light_lux = 5000,
                        min_light_lux = 1000,
                        max_temp = 30,
                        min_temp = 10,
                        max_env_humid = 80,
                        min_env_humid = 40,
                        max_soil_moist = 70,
                        min_soil_moist = 30
                    ),
                    mapOf(
                        "max_temp" to 30,
                        "min_temp" to 10,
                        "max_env_humid" to 80,
                        "min_env_humid" to 40,
                        "max_light_lux" to 5000,
                        "min_light_lux" to 1000,
                        "max_soil_moist" to 70,
                        "min_soil_moist" to 30
                    )
                )
            )
        }
    }
}