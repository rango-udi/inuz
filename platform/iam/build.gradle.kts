plugins { id("inuz.java-conventions") }
// Export the core contract; keep HTTP security, persistence and policy libraries internal.
dependencies {
    api(project(":platform:core"))
    implementation(libs.jpa)
    implementation(libs.resource.server)
    implementation(libs.passay)
    implementation(libs.bucket4j)
    implementation(libs.webmvc)
    compileOnly(libs.modulith.core)
    testImplementation(libs.boot.test)
}
