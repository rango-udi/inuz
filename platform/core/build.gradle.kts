plugins { id("inuz.java-conventions") }
// Export JPA types used in base entities; Modulith annotations are compile-time metadata.
dependencies {
    compileOnly(libs.modulith.core)
    api(libs.jpa)
}
