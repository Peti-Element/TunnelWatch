package hr.foi.tunnelwatch.core.alarmrules

enum class ComparisonOperator(val symbol: String) {
    GREATER_THAN(">"),
    GREATER_OR_EQUAL("≥"),
    LESS_THAN("<"),
    LESS_OR_EQUAL("≤"),
}