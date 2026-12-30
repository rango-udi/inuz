import java.io.*;
import java.net.*;
import java.nio.file.*;
import java.util.*;

import javax.tools.*;

/**
 * JDK 21 source launcher compiling every runtime source into memory before invoking InuzCli.
 *
 * <p>The shell entry point supplies the repository root followed by CLI arguments. Only JDK APIs
 * are used, and class bytes are not published into the project during help or dry-run. The resource
 * loader adds the runtime resource directory for messages/help; it does not require a prebuilt CLI
 * JAR.
 */
class Launch {
    /**
     * Compiles runtime sources recursively with release 21, installs their resource-aware loader
     * and invokes the unchanged CLI entry class.
     *
     * @param args the repository root followed by CLI arguments
     * @throws Exception if source traversal, compilation setup or invocation fails
     */
    public static void main(String[] args) throws Exception {
        if (Runtime.version().feature() != 21 || ToolProvider.getSystemJavaCompiler() == null) {
            System.err.println("[GRADLE-ERR] INUZ-GRADLE-E0002 A complete JDK 21 is required.");
            System.exit(3);
        }
        Path root = Path.of(args[0]);
        JavaCompiler compiler = ToolProvider.getSystemJavaCompiler();
        Map<String, ByteArrayOutputStream> classes = new HashMap<>();
        try (var standard =
                        compiler.getStandardFileManager(
                                null, Locale.ROOT, java.nio.charset.StandardCharsets.UTF_8);
                var files = Files.walk(root.resolve("tools/runtime/src/main/java"))) {
            var manager =
                    new ForwardingJavaFileManager<StandardJavaFileManager>(standard) {
                        /**
                         * Supplies an in-memory class output object backed by the compilation byte
                         * map; no class file is created on disk.
                         *
                         * @param location the compiler output location, unused by this in-memory
                         *     store
                         * @param name the binary class name used as the byte-map key
                         * @param kind the output kind providing the virtual filename extension
                         * @param sibling the compiler sibling hint, unused by this store
                         * @return the output object whose stream registers the compiled bytes
                         */
                        @Override
                        public JavaFileObject getJavaFileForOutput(
                                Location location,
                                String name,
                                JavaFileObject.Kind kind,
                                FileObject sibling) {
                            return new SimpleJavaFileObject(
                                    URI.create(
                                            "memory:///" + name.replace('.', '/') + kind.extension),
                                    kind) {
                                /**
                                 * Allocates the byte buffer registered under this compiled class
                                 * name and returns it to the JDK compiler.
                                 *
                                 * @return a fresh byte buffer retained in the compilation map
                                 */
                                @Override
                                public OutputStream openOutputStream() {
                                    var bytes = new ByteArrayOutputStream();
                                    classes.put(name, bytes);
                                    return bytes;
                                }
                            };
                        }
                    };
            var units =
                    standard.getJavaFileObjectsFromPaths(
                            files.filter(p -> p.toString().endsWith(".java")).toList());
            boolean success =
                    compiler.getTask(
                                    null,
                                    manager,
                                    null,
                                    List.of("--release", "21", "-proc:none"),
                                    null,
                                    units)
                            .call();
            if (!success) System.exit(1);
            var resources = root.resolve("tools/runtime/src/main/resources").toUri().toURL();
            try (var loader =
                    new URLClassLoader(
                            new URL[] {resources}, ClassLoader.getPlatformClassLoader()) {
                        /**
                         * Loads an in-memory compiled class first, then falls back to the resource
                         * URL loader for unresolved names.
                         */
                        @Override
                        protected Class<?> findClass(String name) throws ClassNotFoundException {
                            var bytes = classes.get(name);
                            if (bytes == null) return super.findClass(name);
                            return defineClass(name, bytes.toByteArray(), 0, bytes.size());
                        }
                    }) {
                Thread.currentThread().setContextClassLoader(loader);
                try {
                    loader.loadClass("els.inuz.tools.runtime.InuzCli")
                            .getMethod("main", String[].class)
                            .invoke(null, (Object) args);
                } catch (java.lang.reflect.InvocationTargetException e) {
                    throw new RuntimeException(e.getCause());
                }
            }
        }
    }
}
