// Load the shared Java convention plugin from source; keep plugin repositories centralized.
pluginManagement {
    includeBuild("build-logic")
    repositories { mavenCentral(); gradlePluginPortal() }
    resolutionStrategy {
        eachPlugin {
            if (requested.id.id == "org.springframework.boot") {
                // Resolve the implementation directly instead of depending on its plugin marker.
                useModule("org.springframework.boot:spring-boot-gradle-plugin:${requested.version}")
            }
        }
    }
}
// Reject module-local repositories so dependency locks and verification share one source policy.
dependencyResolutionManagement {
    repositoriesMode.set(RepositoriesMode.FAIL_ON_PROJECT_REPOS)
    repositories { mavenCentral() }
}
rootProject.name = "inuz"
// Each listed path is a Gradle project; fail during configuration if its build file is missing.
listOf("tools/runtime", "platform/core", "platform/graphql", "platform/tenancy", "platform/iam", "platform/settings", "platform/notification", "feature/sample", "app/sample").forEach { path ->
    check(file("$path/build.gradle.kts").isFile) { "Missing build file: $path" }
    include(":" + path.replace('/', ':'))
}
