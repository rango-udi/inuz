// Declare Boot once for application modules without applying it to the repository root.
plugins { base; alias(libs.plugins.spring.boot) apply false }
// version.properties is the software version source used by every published component.
val projectVersion = providers.fileContents(layout.projectDirectory.file("version.properties"))
    .asText.map { text -> java.util.Properties().apply { load(text.reader()) }.getProperty("inuzVersion") }
allprojects {
    // Gradle component identity includes group:name; leaf names repeat across module groups.
    group = if (path.count { it == ':' } >= 2) "els.inuz." + path.split(':')[1] else "els.inuz"
    version = projectVersion.get()
}
// Pin both the wrapper distribution version and its expected download checksum.
tasks.wrapper {
    gradleVersion = libs.versions.gradle.get()
    distributionType = Wrapper.DistributionType.BIN
    distributionSha256Sum = "b2e9488498a2495d12f499d55c9a16fc48b1961ef051d384e13276e333de9f9b"
}
// Run ./gradlew resolveAllDependencies --write-locks only for reviewed dependency updates.
tasks.register("resolveAllDependencies") {
    description = "Resolves project dependencies for reviewed lock and checksum updates."
    dependsOn(":tools:runtime:resolveAllDependencies", ":platform:core:resolveAllDependencies",
        ":platform:graphql:resolveAllDependencies", ":platform:tenancy:resolveAllDependencies",
        ":platform:iam:resolveAllDependencies", ":platform:settings:resolveAllDependencies", ":platform:notification:resolveAllDependencies", ":feature:sample:resolveAllDependencies", ":app:sample:resolveAllDependencies")
}
