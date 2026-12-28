package els.inuz.app.sample;

import els.inuz.tools.runtime.Settings;

import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;
import org.springframework.core.env.MapPropertySource;
import org.springframework.modulith.Modulithic;

import java.nio.file.Path;

@SpringBootApplication(scanBasePackages = {"els.inuz.app.sample", "els.inuz.platform.graphql"})
@Modulithic(
        systemName = "Inuz Foundation",
        additionalPackages = {"els.inuz.platform"},
        useFullyQualifiedModuleNames = true)
public class SampleApplication {
    public static void main(String[] args) {
        if (args.length != 2 || !args[0].equals("--settings"))
            throw new IllegalArgumentException("Only --settings <path> is supported");
        Path root =
                Path.of(System.getProperty("inuz.projectRoot", ".")).toAbsolutePath().normalize();
        Settings settings =
                Settings.load(
                        Path.of(args[1]), root.resolve("inuz.settings.template"), System.getenv());
        LoggingBridge.configure(settings);
        SpringApplication application = new SpringApplication(SampleApplication.class);
        application.setAddCommandLineProperties(false);
        application.addInitializers(
                context -> {
                    context.getEnvironment()
                            .getPropertySources()
                            .addFirst(
                                    new MapPropertySource(
                                            "inuz.settings",
                                            ApplicationSettings.properties(settings)));
                    context.getBeanFactory().registerSingleton("inuzSettings", settings);
                });
        application.run();
    }
}
