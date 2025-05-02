package com.dama.plantpal

import com.dama.plantpal.api.PlantResponse
import com.dama.plantpal.api.PlantSensorDetails
import com.dama.plantpal.api.Taxonomy
import com.dama.plantpal.api.toMap
import com.dama.plantpal.utils.Config
import com.google.gson.Gson
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Test
import org.junit.jupiter.api.TestInstance
import org.junit.jupiter.params.ParameterizedTest
import org.junit.jupiter.params.provider.Arguments
import org.junit.jupiter.params.provider.MethodSource
import java.util.stream.Stream

@TestInstance(TestInstance.Lifecycle.PER_CLASS)
class PlantResponseTest {

    private val gson = Gson()

    @ParameterizedTest
    @MethodSource("provideSuggestionJsonCases")
    fun `Suggestion toMap converts correctly with complete JSON input`(jsonString: String, expectedMap: Map<String, Any>) {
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

    @Test
    fun `suggestion toMap uses provided name and probability`() {
        val map = incompleteSuggestionMap
        assertEquals("Unknown", map["species"])
        assertEquals(0.3, map["probability"])
    }

    @Test
    fun `suggestion toMap converts similar_images to empty similarImages list`() {
        val map = incompleteSuggestionMap
        assertEquals(emptyList<String>(), map["similarImages"])
    }

    @Test
    fun `suggestion toMap uses default commonNames when missing`() {
        val map = incompleteSuggestionMap
        assertEquals(emptyList<String>(), map["commonNames"])
    }

    @Test
    fun `suggestion toMap uses default description when missing`() {
        val map = incompleteSuggestionMap
        assertEquals("Not available", map["description"])
    }

    @Test
    fun `suggestion toMap uses default edible_parts when missing`() {
        val map = incompleteSuggestionMap
        assertEquals(emptyList<String>(), map["edible_parts"])
    }

    @Test
    fun `suggestion toMap uses default propagation_methods when missing`() {
        val map = incompleteSuggestionMap
        assertEquals(emptyList<String>(), map["propagation_methods"])
    }

    @Test
    fun `suggestion toMap uses default best_light_condition when missing`() {
        val map = incompleteSuggestionMap
        assertEquals("Not specified", map["best_light_condition"])
    }

    @Test
    fun `suggestion toMap uses default best_soil_type when missing`() {
        val map = incompleteSuggestionMap
        assertEquals("Not specified", map["best_soil_type"])
    }

    @Test
    fun `suggestion toMap uses default common_uses when missing`() {
        val map = incompleteSuggestionMap
        assertEquals("Not specified", map["common_uses"])
    }

    @Test
    fun `suggestion toMap uses default cultural_significance when missing`() {
        val map = incompleteSuggestionMap
        assertEquals("Not specified", map["cultural_significance"])
    }

    @Test
    fun `suggestion toMap uses default toxicity when missing`() {
        val map = incompleteSuggestionMap
        assertEquals("Not specified", map["toxicity"])
    }

    @Test
    fun `suggestion toMap uses default best_watering when missing`() {
        val map = incompleteSuggestionMap
        assertEquals("Not specified", map["best_watering"])
    }

    @Test
    fun `suggestion toMap uses default synonyms when missing`() {
        val map = incompleteSuggestionMap
        assertEquals(emptyList<String>(), map["synonyms"])
    }

    @Test
    fun `suggestion toMap uses default taxonomy when missing details`() {
        val taxonomy = incompleteSuggestionMap["taxonomy"] as Taxonomy
        assertEquals("No class name", taxonomy.className)
        assertEquals("No genus name", taxonomy.genus)
        assertEquals("No family name", taxonomy.family)
        assertEquals("No order name", taxonomy.order)
        assertEquals("No phylum name", taxonomy.phylum)
        assertEquals("No kingdom name", taxonomy.kingdom)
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

        private val incompleteJson = """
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

        private val gson = Gson()

        val incompleteSuggestionMap by lazy {
            val plantResponse = gson.fromJson(incompleteJson, PlantResponse::class.java)
            val suggestion = plantResponse.result.classification.suggestions.first()
            suggestion.toMap()
        }
    }
}

