package io.github.untalfranfernandez.pontus.vendor.opensea

import java.io.File
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertTrue

class PublicApiTest {
    @Test
    fun onlyOpenSeaModuleIsPublic() {
        // explicitApi() makes every other top-level declaration carry `internal`/`private`, so a public one
        // has to start a line; annotations and modifiers like `suspend`/`inline` come after `public`.
        val publicDeclarations =
            File("src/commonMain/kotlin")
                .walk()
                .filter { it.extension == "kt" }
                .flatMap { file -> file.readLines().filter { it.startsWith("public ") } }
                .toList()

        assertEquals(1, publicDeclarations.size, publicDeclarations.toString())
        assertTrue(publicDeclarations.single().startsWith("public fun openSeaModule("), publicDeclarations.toString())
    }
}
