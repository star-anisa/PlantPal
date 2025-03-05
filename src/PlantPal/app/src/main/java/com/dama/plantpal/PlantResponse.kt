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
    val description: Description,
    val synonyms: List<String>
)

data class Description(
    val value: String
)