package io.github.untalfranfernandez.pontus.vendor.opensea

import java.io.File
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertTrue

private val publicDeclaration = Regex("""^(@\S+\s+)*public\s""")

class PublicApiTest {
    @Test
    fun onlyModulesAndFixtureEngineArePublic() {
        // explicitApi() makes every other top-level declaration carry `internal`/`private`, so a public one
        // opens a line, at most after its annotations; modifiers like `suspend`/`inline` come after `public`.
        val publicDeclarations =
            File("src/commonMain/kotlin")
                .walk()
                .filter { it.extension == "kt" }
                .flatMap { file -> file.readLines().filter(publicDeclaration::containsMatchIn) }
                .toList()

        val expected =
            listOf(
                "public fun openSeaModule(",
                "public fun fixtureEngine(",
                "public fun openSeaFixtureModule(",
                "public object FixtureWallets",
            )
        assertEquals(expected.size, publicDeclarations.size, publicDeclarations.toString())
        expected.forEach { prefix ->
            assertTrue(publicDeclarations.any { it.startsWith(prefix) }, "$prefix in $publicDeclarations")
        }
    }
}
