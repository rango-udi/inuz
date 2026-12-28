plugins { id("inuz.java-conventions"); alias(libs.plugins.spring.boot) }
dependencies {
    implementation(project(":tools:runtime"))
    implementation(project(":platform:graphql"))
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
tasks.bootJar { archiveFileName.set("inuz-app-sample.jar") }
tasks.jar { enabled = false }
