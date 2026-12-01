package io.github.untalfranfernandez.pontus.core.domain

/**
 * An amount of a token, kept exact as its integer [raw] value and its [decimals].
 * No floating point or 64-bit arithmetic is involved; formatting is pure string arithmetic.
 */
data class TokenAmount(
    val raw: String,
    val decimals: Int,
) {
    init {
        require(raw.isNotEmpty()) { "raw must not be empty" }
        require(raw.all { it in '0'..'9' }) { "raw must be digits only: $raw" }
        // ERC-20 decimals is a uint8; the bound also keeps `decimals + 1` from overflowing
        require(decimals in 0..MAX_DECIMALS) { "decimals must be in 0..$MAX_DECIMALS: $decimals" }
    }
}

/** Full precision, no grouping: `0.934048806455946449`. */
fun TokenAmount.toExactString(): String {
    if (decimals == 0) return raw.trimStart('0').ifEmpty { "0" }
    val padded = raw.padStart(decimals + 1, '0')
    val integer = padded.dropLast(decimals).trimStart('0').ifEmpty { "0" }
    val fraction = padded.takeLast(decimals).trimEnd('0')
    return if (fraction.isEmpty()) integer else "$integer.$fraction"
}

/**
 * Truncated, fixed-width display form: `0.9340`, `<0.0001`, `123.0000`, `30.0B`.
 * Truncation is toward zero, so 999,999,999 renders as `999.9M`.
 */
fun TokenAmount.toCompactString(): String {
    val exact = toExactString()
    val integer = exact.substringBefore('.')
    val fourDecimals = exact.substringAfter('.', "").take(COMPACT_DECIMALS).padEnd(COMPACT_DECIMALS, '0')
    return when {
        exact == "0" -> "0"
        integer == "0" -> if (fourDecimals == "0".repeat(COMPACT_DECIMALS)) "<0.0001" else "0.$fourDecimals"
        integer.length <= GROUP_DIGITS -> "$integer.$fourDecimals"
        else -> integer.toUnitString()
    }
}

private fun String.toUnitString(): String {
    val scale = minOf((length - 1) / GROUP_DIGITS, MAX_UNIT_GROUPS) * GROUP_DIGITS
    // shortcut: no unit above T, so 1e15 and beyond stay in T (e.g. 9223372.0T); add P/E when needed
    val suffix = "KMBT"[scale / GROUP_DIGITS - 1]
    return "${dropLast(scale)}.${this[length - scale]}$suffix"
}

private const val COMPACT_DECIMALS = 4
private const val GROUP_DIGITS = 3
private const val MAX_UNIT_GROUPS = 4
private const val MAX_DECIMALS = 255
