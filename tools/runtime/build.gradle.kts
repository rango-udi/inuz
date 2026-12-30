plugins { id("inuz.java-conventions"); application }
// ./gradlew :tools:runtime:run --args="help" enters the same CLI used by the root launcher.
application { mainClass = "els.inuz.tools.runtime.InuzCli" }
