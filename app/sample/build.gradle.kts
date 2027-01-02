plugins { id("inuz.java-conventions"); alias(libs.plugins.spring.boot) }
// Compose the executable application, its platform modules and runtime database integrations.
dependencies {
    implementation(project(":tools:runtime"))
    implementation(project(":platform:graphql"))
    implementation(project(":platform:tenancy"))
    implementation(project(":platform:iam"))
    implementation(project(":platform:settings"))
    implementation(project(":platform:notification"))
    implementation(project(":feature:sample"))
    implementation(libs.resource.server)
    implementation(libs.modulith.jpa)
    implementation(libs.webmvc)
    implementation(libs.graphql)
    implementation(libs.jpa)
    implementation(libs.security)
    implementation(libs.actuator)
    implementation(libs.flyway)
    implementation(libs.modulith.core)
    runtimeOnly(libs.postgresql)
    runtimeOnly(libs.flyway.postgresql)
    testImplementation(libs.boot.test)
    testImplementation(libs.graphql.test)
    testImplementation(libs.modulith.test)
    testImplementation(libs.archunit)
}
// Native settings and the launcher expect this stable executable filename; omit the plain JAR.
tasks.bootJar { archiveFileName.set("inuz-app-sample.jar") }
tasks.jar { enabled = false }

// Deliberate architecture violations are compiled outside production and ordinary test directories.
// Modulith excludes ordinary test classes from its model, so these fixtures have their own output.
val architectureFixtures = sourceSets.create("architectureFixtures") {
    compileClasspath += sourceSets.main.get().output + configurations.compileClasspath.get()
}
dependencies { testImplementation(architectureFixtures.output) }
