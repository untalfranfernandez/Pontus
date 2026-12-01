package io.github.untalfranfernandez.pontus.vendor.opensea

import java.io.File
import kotlin.test.Test
import kotlin.test.assertEquals

class PublicApiTest {
    @Test
    fun onlyOpenSeaModuleIsPublic() {
        val topLevel = Regex("""^(?!internal |private |import |package |//|/?\*|@)(\S.*)""", RegexOption.MULTILINE)
        val declaration = Regex("""^(?:fun|class|object|interface|val|var|data|enum|sealed|typealias|const)\b.*""")
        val publicDeclarations =
            File("src/commonMain/kotlin")
                .walk()
                .filter { it.extension == "kt" }
                .flatMap { file -> topLevel.findAll(file.readText()).map { it.value } }
                .filter { declaration.matches(it) }
                .toList()

        assertEquals(1, publicDeclarations.size, publicDeclarations.toString())
        assertEquals(true, publicDeclarations.single().startsWith("fun openSeaModule("))
    }
}
