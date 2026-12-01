// Applied to app modules only: fails their build tasks when the key is missing; never prints the key.
val checkOpenSeaApiKey =
    tasks.register("checkOpenSeaApiKey") {
        val localProperties =
            rootProject.layout.projectDirectory
                .file("local.properties")
                .asFile
        doLast {
            val hasKey =
                localProperties.isFile &&
                    java.util
                        .Properties()
                        .apply { localProperties.inputStream().use { load(it) } }
                        .getProperty("opensea.apiKey")
                        .orEmpty()
                        .isNotBlank()
            if (!hasKey) throw GradleException("add opensea.apiKey to local.properties")
        }
    }

// Android: preBuild gates assemble*/bundle*; Apple: every framework link (incl. embedAndSign).
tasks.configureEach {
    if (name == "preBuild" || (name.startsWith("link") && name.contains("Framework"))) {
        dependsOn(checkOpenSeaApiKey)
    }
}
