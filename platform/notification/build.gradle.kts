plugins { id("inuz.java-conventions") }
// Deliver and acknowledge tenant-scoped in-app messages using existing platform integrations.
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
