pluginManagement {
    includeBuild("build-logic")
    repositories { mavenCentral(); gradlePluginPortal() }
    resolutionStrategy {
        eachPlugin {
            if (requested.id.id == "org.springframework.boot") {
                useModule("org.springframework.boot:spring-boot-gradle-plugin:${requested.version}")
            }
        }
    }
}
dependencyResolutionManagement {
    repositoriesMode.set(RepositoriesMode.FAIL_ON_PROJECT_REPOS)
    repositories { mavenCentral() }
}
rootProject.name = "inuz"
listOf("tools/runtime", "platform/core", "platform/graphql", "platform/tenancy", "platform/iam", "feature/sample", "app/sample").forEach { path ->
    check(file("$path/build.gradle.kts").isFile) { "Missing build file: $path" }
    include(":" + path.replace('/', ':'))
}
