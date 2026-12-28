import java.io.*;
import java.net.*;
import java.nio.file.*;
import java.util.*;

import javax.tools.*;

/** JDK-only source launcher; compilation stays in memory, including during --dry-run. */
class Launch {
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
