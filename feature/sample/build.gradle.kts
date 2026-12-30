plugins { id("inuz.java-conventions") }
dependencies {
    implementation(project(":platform:core"))
    implementation(project(":platform:tenancy"))
    implementation(project(":platform:iam"))
    implementation(project(":platform:graphql"))
    implementation(libs.jpa)
    implementation(libs.graphql)
    implementation(libs.modulith.core)
}
