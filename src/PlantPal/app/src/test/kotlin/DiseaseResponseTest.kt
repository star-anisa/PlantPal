package com.dama.plantpal

import DiseaseResponse
import com.google.gson.Gson
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.BeforeAll
import org.junit.jupiter.api.Test
import org.junit.jupiter.api.TestInstance
import org.junit.jupiter.params.ParameterizedTest
import org.junit.jupiter.params.provider.Arguments
import org.junit.jupiter.params.provider.MethodSource
import toMap
import java.util.stream.Stream

@TestInstance(TestInstance.Lifecycle.PER_CLASS)
class DiseaseResponseTest {

    private val gson = Gson()

    @ParameterizedTest
    @MethodSource("provideDiseaseSuggestionCases")
    fun `DiseaseSuggestion toMap converts correctly with complete JSON input`(jsonString: String, expectedMap: Map<String, Any?>) {
        val diseaseResponse = gson.fromJson(jsonString, DiseaseResponse::class.java)
        val suggestion = diseaseResponse.result.disease.suggestions.first()
        val actualMap = suggestion.toMap()

        assertEquals(expectedMap, actualMap)
    }

    @Test
    fun `suggestion toMap handles missing name correctly`() {
        assertEquals("Unknown Disease", incompleteSuggestionMap["name"])
    }

    @Test
    fun `suggestion toMap handles low probability correctly`() {
        assertEquals(0.3, incompleteSuggestionMap["probability"])
    }

    @Test
    fun `suggestion toMap converts empty similar_images correctly`() {
        assertEquals(emptyList<String>(), incompleteSuggestionMap["similarImages"])
    }

    @Test
    fun `suggestion toMap handles default description correctly`() {
        assertEquals("No description available.", incompleteSuggestionMap["description"])
    }

    @Test
    fun `suggestion toMap handles empty chemical treatments`() {
        val treatment = incompleteSuggestionMap["treatment"] as Map<*, *>
        assertEquals(emptyList<String>(), treatment["chemical"])
    }

    @Test
    fun `suggestion toMap handles empty biological treatments`() {
        val treatment = incompleteSuggestionMap["treatment"] as Map<*, *>
        assertEquals(emptyList<String>(), treatment["biological"])
    }

    @Test
    fun `suggestion toMap handles empty prevention methods`() {
        val treatment = incompleteSuggestionMap["treatment"] as Map<*, *>
        assertEquals(emptyList<String>(), treatment["prevention"])
    }

    @Test
    fun `suggestion toMap handles null local name`() {
        assertEquals(null, incompleteSuggestionMap["localName"])
    }

    @Test
    fun `suggestion toMap handles null url`() {
        assertEquals(null, incompleteSuggestionMap["url"])
    }

    companion object {
        @JvmStatic
        fun provideDiseaseSuggestionCases(): Stream<Arguments> {
            val completeJson = """
                {
                    "result": {
                        "disease": {
                            "suggestions": [
                                {
                                    "name": "Tomato Blight",
                                    "probability": 0.85,
                                    "similar_images": [
                                        {"url": "disease_url1", "url_small": "small1", "similarity": 0.95},
                                        {"url": "disease_url2", "url_small": "small2", "similarity": 0.90}
                                    ],
                                    "details": {
                                        "description": "A fungal disease affecting tomatoes.",
                                        "treatment": {
                                            "chemical": ["Chlorothalonil", "Mancozeb"],
                                            "biological": ["Bacillus subtilis"],
                                            "prevention": ["Crop rotation", "Proper spacing"]
                                        },
                                        "local_name": "Late Blight",
                                        "url": "https://example.com/tomato-blight"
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
                        "name" to "Tomato Blight",
                        "probability" to 0.85,
                        "similarImages" to listOf("disease_url1", "disease_url2"),
                        "description" to "A fungal disease affecting tomatoes.",
                        "treatment" to mapOf(
                            "chemical" to listOf("Chlorothalonil", "Mancozeb"),
                            "biological" to listOf("Bacillus subtilis"),
                            "prevention" to listOf("Crop rotation", "Proper spacing")
                        ),
                        "localName" to "Late Blight",
                        "url" to "https://example.com/tomato-blight"
                    )
                )
            )
        }

        private val incompleteJson = """
            {
                "result": {
                    "disease": {
                        "suggestions": [
                            {
                                "name": "Unknown Disease",
                                "probability": 0.3,
                                "similar_images": [],
                                "details": {
                                    "description": "No description available.",
                                    "treatment": {
                                        "chemical": [],
                                        "biological": [],
                                        "prevention": []
                                    },
                                    "local_name": null,
                                    "url": null
                                }
                            }
                        ]
                    }
                }
            }
            """.trimIndent()

        private val gson = Gson()

        val incompleteSuggestionMap by lazy {
            val diseaseResponse = gson.fromJson(incompleteJson, DiseaseResponse::class.java)
            diseaseResponse.result.disease.suggestions.first().toMap()
        }
    }
}