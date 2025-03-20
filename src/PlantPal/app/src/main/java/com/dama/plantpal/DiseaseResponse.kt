// DiseaseResponse.kt
data class DiseaseResponse(
    val result: DiseaseResult
)

data class DiseaseResult(
    val disease: DiseaseClassification
)

data class DiseaseClassification(
    val suggestions: List<DiseaseSuggestion>
)

data class DiseaseSuggestion(
    val name: String,
    val probability: Double,
    val similar_images: List<SimilarImage>,
    val details: DiseaseDetails
)

data class DiseaseDetails(
    val description: String,
    val treatment: Treatment,
    val local_name: String?,
    val url: String?
)

data class Treatment(
    val chemical: List<String>,
    val biological: List<String>,
    val prevention: List<String>
)

data class SimilarImage(
    val url: String,
    val url_small: String,
    val similarity: Double
)