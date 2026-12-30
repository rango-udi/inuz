plugins { id("inuz.java-conventions") }
// Export core error contracts; GraphQL execution, validation and scalar adapters stay internal.
dependencies {
    api(project(":platform:core"))
    implementation(libs.graphql)
    implementation(libs.validation)
    implementation(libs.scalars)
    implementation(libs.modulith.core)
}
