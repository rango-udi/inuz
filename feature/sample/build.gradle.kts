plugins { id("inuz.java-conventions") }
// Demonstrate a feature assembled from platform contracts, ORM, GraphQL and durable events.
dependencies {
    implementation(project(":platform:core"))
    implementation(project(":platform:tenancy"))
    implementation(project(":platform:iam"))
    implementation(project(":platform:settings"))
    implementation(project(":platform:graphql"))
    implementation(libs.jpa)
    implementation(libs.graphql)
    implementation(libs.modulith.core)
}
