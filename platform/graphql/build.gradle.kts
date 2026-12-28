plugins { id("inuz.java-conventions") }
dependencies {
    api(project(":platform:core"))
    implementation(libs.graphql)
    implementation(libs.validation)
    implementation(libs.scalars)
    implementation(libs.modulith.core)
}
