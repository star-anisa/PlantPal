package com.dama.plantpal

import com.google.gson.annotations.SerializedName

data class PlantResponse(
    val result: Result
)

data class Result(
    val classification: Classification
)

data class Classification(
    val suggestions: List<Suggestion>
)

data class Suggestion(
    val name: String,
    val probability: Double,
    val similar_images: List<SimilarImage>,
    val details: Details
)

data class SimilarImage(
    val url: String
)

data class Details(
    val common_names: List<String>,
    val synonyms: List<String>,
    val description: Description,
    val edible_parts: List<String>,
    val taxonomy: Taxonomy,
    val propagation_methods: List<String>,
    val best_light_condition: String,
    val best_soil_type: String,
    val common_uses: String,
    val cultural_significance: String,
    val toxicity: String,
    val best_watering: String
)

data class Taxonomy(
    @SerializedName("class")
    val className: String = "No class name",
    val genus: String = "No genus name",
    val family: String = "No family name",
    val order: String = "No order name",
    val phylum: String = "No phylum name",
    val kingdom: String = "No kingdom name"
)

data class Description(
    val value: String
)

fun Suggestion.toMap(): Map<String, Any> {
    return mapOf(
        "plantName" to name,
        "probability" to probability,
        "similarImages" to similar_images.map { it.url },
        "commonNames" to details.common_names,
        "description" to details.description.value,
        "edible_parts" to details.edible_parts,
        "propagation_methods" to details.propagation_methods,
        "best_light_condition" to details.best_light_condition,
        "best_soil_type" to details.best_soil_type,
        "common_uses" to details.common_uses,
        "cultural_significance" to details.cultural_significance,
        "toxicity" to details.toxicity,
        "best_watering" to details.best_watering,
        "synonyms" to details.synonyms,
        "taxonomy" to details.taxonomy
    )
}

data class PlantSensorDetails(
    val max_light_lux: String = "There is no light sensor values currently available for this plant",
    val min_light_lux: String = "There is no light sensor values currently available for this plant",
    val max_temp: String = "There is no temperature sensor values currently available for this plant",
    val min_temp: String = "There is no temperature sensor values currently available for this plant",
    val max_env_humid: String = "There is no humidity sensor values currently available for this plant",
    val min_env_humid: String = "There is no humidity sensor values currently available for this plant",
    val max_soil_moist: String = "There is no soil moisture sensor values currently available for this plant",
    val min_soil_moist: String = "There is no soil moisture sensor values currently available for this plant",
)

fun PlantSensorDetails.toMap(): Map<String, Any> {
    return mapOf(
        "max_temp" to max_temp,
        "min_temp" to min_temp,
        "max_env_humid" to max_env_humid,
        "min_env_humid" to min_env_humid,
        "max_light_lux" to max_light_lux,
        "min_light_lux" to min_light_lux,
        "max_soil_moist" to max_soil_moist,
        "min_soil_moist" to min_soil_moist
    )
}