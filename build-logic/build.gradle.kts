plugins { `java-gradle-plugin` }
java { toolchain { languageVersion = JavaLanguageVersion.of(21) } }
gradlePlugin {
    plugins {
        create("javaConventions") {
            id = "inuz.java-conventions"
            implementationClass = "els.inuz.build.JavaConventionsPlugin"
        }
    }
}
