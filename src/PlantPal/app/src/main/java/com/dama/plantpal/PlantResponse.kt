package com.dama.plantpal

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
    val description: Description,
)

data class Description(
    val value: String
)