plugins { id("inuz.java-conventions") }
dependencies {
    api(project(":platform:core"))
    implementation(libs.jpa)
    compileOnly(libs.modulith.core)
}
