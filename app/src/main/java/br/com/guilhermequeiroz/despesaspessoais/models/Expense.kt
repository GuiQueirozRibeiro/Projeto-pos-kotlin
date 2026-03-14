package br.com.guilhermequeiroz.despesaspessoais.models


data class Expense(
    var id: String = "",
    var title: String = "",
    var value: Double = 0.0,
    var date: Long = System.currentTimeMillis(),
    var sync: Boolean = false
) {
    fun toMap(): Map<String, Any> = mapOf(
        "title" to title,
        "value" to value,
        "date" to date,
        "sync" to true
    )
}
