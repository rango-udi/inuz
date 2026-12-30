plugins { id("inuz.java-conventions") }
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
