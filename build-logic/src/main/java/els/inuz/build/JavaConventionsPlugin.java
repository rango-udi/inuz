package els.inuz.build;

import org.gradle.api.Plugin;
import org.gradle.api.Project;
import org.gradle.api.artifacts.VersionCatalogsExtension;
import org.gradle.api.plugins.BasePluginExtension;
import org.gradle.api.plugins.JavaPluginExtension;
import org.gradle.api.tasks.compile.JavaCompile;
import org.gradle.api.tasks.javadoc.Javadoc;
import org.gradle.api.tasks.testing.Test;
import org.gradle.external.javadoc.JavadocMemberLevel;
import org.gradle.external.javadoc.StandardJavadocDocletOptions;
import org.gradle.jvm.toolchain.JavaLanguageVersion;

/**
 * Shared Java 21, test, artifact, BOM and strict dependency-lock conventions for selected Gradle
 * projects.
 *
 * <p>Apply {@code id("inuz.java-conventions")} in a project build file. The plugin adds the
 * reviewed BOMs and JUnit setup; it does not resolve/refresh dependency locks during a normal
 * build. Use the explicit resolveAllDependencies maintenance task only when reviewing dependency
 * changes.
 */
public final class JavaConventionsPlugin implements Plugin<Project> {
    /**
     * Configures the consuming project's Java toolchain, dependency constraints, tests, Javadoc
     * validation and dependency maintenance task.
     *
     * @param project the selected Gradle project applying this convention
     */
    @Override
    public void apply(Project project) {
        project.getPluginManager().apply("java-library");
        project.getPluginManager().apply("jacoco");
        project.getExtensions()
                .getByType(JavaPluginExtension.class)
                .getToolchain()
                .getLanguageVersion()
                .set(JavaLanguageVersion.of(21));
        project.getExtensions()
                .getByType(BasePluginExtension.class)
                .getArchivesName()
                .set("inuz" + project.getPath().replace(':', '-'));
        var libs = project.getExtensions().getByType(VersionCatalogsExtension.class).named("libs");
        for (String configuration :
                new String[] {"api", "annotationProcessor", "testImplementation"}) {
            for (String bom : new String[] {"boot-bom", "modulith-bom"}) {
                project.getDependencies()
                        .add(
                                configuration,
                                project.getDependencies()
                                        .platform(libs.findLibrary(bom).orElseThrow()));
            }
        }
        project.getDependencies()
                .add("testImplementation", libs.findLibrary("junit").orElseThrow());
        project.getDependencies()
                .add("testRuntimeOnly", libs.findLibrary("junit-launcher").orElseThrow());
        project.getDependencyLocking().lockAllConfigurations();
        project.getDependencyLocking()
                .getLockMode()
                .set(org.gradle.api.artifacts.dsl.LockMode.STRICT);
        project.getExtensions()
                .getByType(org.gradle.testing.jacoco.plugins.JacocoPluginExtension.class)
                .setToolVersion(libs.findVersion("jacoco").orElseThrow().getRequiredVersion());
        project.getTasks()
                .register(
                        "resolveAllDependencies",
                        task -> {
                            task.notCompatibleWithConfigurationCache(
                                    "Explicit maintenance task resolves every configuration owned"
                                            + " by this project.");
                            task.doLast(
                                    ignored ->
                                            project.getConfigurations().stream()
                                                    .filter(
                                                            org.gradle.api.artifacts.Configuration
                                                                    ::isCanBeResolved)
                                                    .forEach(
                                                            org.gradle.api.artifacts.Configuration
                                                                    ::resolve));
                        });
        project.getTasks()
                .withType(JavaCompile.class)
                .configureEach(
                        task -> {
                            task.getOptions().setEncoding("UTF-8");
                            task.getOptions().getRelease().set(21);
                            task.getOptions().getCompilerArgs().add("-parameters");
                        });
        project.getTasks()
                .withType(Javadoc.class)
                .configureEach(
                        task -> {
                            var options = (StandardJavadocDocletOptions) task.getOptions();
                            options.setEncoding("UTF-8");
                            options.setMemberLevel(JavadocMemberLevel.PRIVATE);
                            // Check authored markup and references; completeness still needs
                            // review.
                            options.addBooleanOption("Xdoclint:all,-missing", true);
                            options.addBooleanOption("Werror", true);
                        });
        project.getTasks()
                .withType(Test.class)
                .configureEach(
                        task -> {
                            task.useJUnitPlatform();
                            task.systemProperty(
                                    "inuz.test.root", project.getRootDir().getAbsolutePath());
                            task.getTestLogging().events("failed", "skipped");
                        });
    }
}
