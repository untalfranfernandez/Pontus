package io.github.untalfranfernandez.pontus.vendor.opensea

import java.io.File
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertTrue

private val publicDeclaration = Regex("""^(@\S+\s+)*public\s""")

class PublicApiTest {
    @Test
    fun onlyOpenSeaModuleIsPublic() {
        // explicitApi() makes every other top-level declaration carry `internal`/`private`, so a public one
        // opens a line, at most after its annotations; modifiers like `suspend`/`inline` come after `public`.
        val publicDeclarations =
            File("src/commonMain/kotlin")
                .walk()
                .filter { it.extension == "kt" }
                .flatMap { file -> file.readLines().filter(publicDeclaration::containsMatchIn) }
                .toList()

        assertEquals(1, publicDeclarations.size, publicDeclarations.toString())
        assertTrue(publicDeclarations.single().startsWith("public fun openSeaModule("), publicDeclarations.toString())
    }
}
