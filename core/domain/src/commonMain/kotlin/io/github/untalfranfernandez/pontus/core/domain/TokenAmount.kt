package io.github.untalfranfernandez.pontus.core.domain

/**
 * An amount of a token, kept exact as its integer [raw] value and its [decimals].
 * No floating point or 64-bit arithmetic is involved; formatting is pure string arithmetic.
 */
data class TokenAmount(val raw: String, val decimals: Int) {

    init {
        require(raw.isNotEmpty()) { "raw must not be empty" }
        require(raw.all { it in '0'..'9' }) { "raw must be digits only: $raw" }
        // ERC-20 decimals is a uint8; the bound also keeps `decimals + 1` from overflowing
        require(decimals in 0..255) { "decimals must be in 0..255: $decimals" }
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
    if (exact == "0") return "0"
    val integer = exact.substringBefore('.')
    val fraction = exact.substringAfter('.', "")

    if (integer == "0") {
        val fourDecimals = fraction.take(4).padEnd(4, '0')
        return if (fourDecimals == "0000") "<0.0001" else "0.$fourDecimals"
    }
    if (integer.length < 4) return "$integer.${fraction.take(4).padEnd(4, '0')}"

    val scale = minOf((integer.length - 1) / 3, 4) * 3
    // shortcut: no unit above T, so 1e15 and beyond stay in T (e.g. 9223372.0T); add P/E when needed
    val suffix = "KMBT"[scale / 3 - 1]
    val whole = integer.dropLast(scale)
    val tenth = integer[integer.length - scale]
    return "$whole.$tenth$suffix"
}
