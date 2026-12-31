plugins { id("inuz.java-conventions") }
// Publish core contracts; tenant transactions, identity and GraphQL remain implementation details.
dependencies {
    api(project(":platform:core"))
    implementation(project(":platform:tenancy"))
    implementation(project(":platform:iam"))
    implementation(project(":platform:graphql"))
    implementation(libs.jpa)
    implementation(libs.graphql)
    compileOnly(libs.modulith.core)
    testImplementation(libs.boot.test)
}
