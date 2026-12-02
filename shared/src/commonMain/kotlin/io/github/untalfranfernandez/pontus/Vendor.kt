package io.github.untalfranfernandez.pontus

/** Where holdings come from: the real OpenSea API, or recorded fixtures on a fake engine (ADR-0003). */
enum class Vendor {
    Live,
    Fixture,
    ;

    companion object {
        /** `null` is [Live], `"fixture"` is [Fixture]; anything else fails fast rather than silently going live. */
        fun parse(value: String?): Vendor =
            when (value) {
                null -> Live
                "fixture" -> Fixture
                else -> throw IllegalArgumentException("Unknown vendor '$value'; expected 'fixture' or nothing")
            }
    }
}
