data class DiseaseResponse(
    val result: DiseaseResult = DiseaseResult()
)

data class DiseaseResult(
    val disease: DiseaseClassification = DiseaseClassification()
)

data class DiseaseClassification(
    val suggestions: List<DiseaseSuggestion> = emptyList()
)

data class DiseaseSuggestion(
    val name: String = "Unknown Disease",
    val probability: Double = 0.0,
    val similar_images: List<SimilarImage> = emptyList(),
    val details: DiseaseDetails = DiseaseDetails()
)

data class DiseaseDetails(
    val description: String = "Not available",
    val treatment: Treatment = Treatment(),
    val local_name: String = "Not available",
    val url: String = "Not available"
)

data class Treatment(
    val chemical: List<String> = emptyList(),
    val biological: List<String> = emptyList(),
    val prevention: List<String> = emptyList()
)

data class SimilarImage(
    val url: String = "",
    val url_small: String = "",
    val similarity: Double = 0.0
)

fun DiseaseSuggestion.toMap(): Map<String, Any?> {
    return mapOf(
        "name" to name,
        "probability" to probability,
        "similarImages" to similar_images.map { it.url },
        "description" to details.description,
        "treatment" to mapOf(
            "chemical" to details.treatment.chemical,
            "biological" to details.treatment.biological,
            "prevention" to details.treatment.prevention
        ),
        "localName" to details.local_name,
        "url" to details.url
    )
}