package br.com.guilhermequeiroz.despesaspessoais.models

data class Expense(
    var id: String = "",
    var title: String = "",
    var value: Double = 0.0,
    var date: Long = System.currentTimeMillis(),
    var description: String? = "",
    var imageUrl: String? = "",
    var latitude: Double? = 0.0,
    var longitude: Double? = 0.0,
    var sync: Boolean = false
) {
    fun toMap(): Map<String, Any?> = mapOf(
        "title" to title,
        "value" to value,
        "date" to date,
        "description" to description,
        "imageUrl" to imageUrl,
        "latitude" to latitude,
        "longitude" to longitude,
        "sync" to true
    )
}