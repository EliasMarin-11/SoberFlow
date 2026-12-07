package com.example.soberflow.data.local.preferences

enum class CurrencySymbol(val symbol: String) {
    EUR("€"),
    USD("$"),
    GBP("£");

    companion object {
        fun fromSymbol(symbol: String?): CurrencySymbol {
            if (symbol == null) return EUR
            return entries.find { it.symbol == symbol || it.name == symbol } ?: EUR
        }
    }
}
