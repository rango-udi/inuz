plugins { id("inuz.java-conventions") }
// Export shared core contracts while keeping tenant persistence implementation dependencies internal.
dependencies {
    api(project(":platform:core"))
    implementation(libs.jpa)
    compileOnly(libs.modulith.core)
}
