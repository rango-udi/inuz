plugins { `java-gradle-plugin` }
// This included build owns the convention plugin, so it cannot apply that plugin to itself.
java { toolchain { languageVersion = JavaLanguageVersion.of(21) } }
// Include internal members; fail on invalid markup or references, not missing descriptions.
tasks.withType<Javadoc>().configureEach {
    val doclet = options as StandardJavadocDocletOptions
    doclet.encoding = "UTF-8"
    doclet.memberLevel = JavadocMemberLevel.PRIVATE
    doclet.addBooleanOption("Xdoclint:all,-missing", true)
    doclet.addBooleanOption("Werror", true)
}
// Expose the implementation class through the plugin ID used by all Java modules.
gradlePlugin {
    plugins {
        create("javaConventions") {
            id = "inuz.java-conventions"
            implementationClass = "els.inuz.build.JavaConventionsPlugin"
        }
    }
}
