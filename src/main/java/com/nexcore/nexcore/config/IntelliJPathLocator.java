package com.nexcore.nexcore.config;
import com.intellij.openapi.application.PathManager;

import java.io.IOException;
import java.nio.file.*;
import java.util.Comparator;

public final class IntelliJPathLocator {
    private IntelliJPathLocator() {
    }

    public static class PathsBundle {
        public final Path baseDir;       // <ConfigDir>/nexcore
        public final Path metadataDir;   // <ConfigDir>/nexcore/metadata/.nexcore_j2ee
        public final Path templateDir;   // .../template
        public final Path schemaDir;     // .../schema
        public final Path databasesJson; // .../databases.json

        public PathsBundle(Path baseDir) throws IOException {
            this.baseDir = baseDir;
            this.metadataDir = baseDir.resolve("metadata").resolve(".nexcore_j2ee");
            this.templateDir = metadataDir.resolve("template");
            this.schemaDir = metadataDir.resolve("schema");
            Files.createDirectories(templateDir);
            Files.createDirectories(schemaDir);
            this.databasesJson = metadataDir.resolve("databases.json");
        }
    }

    public static IntelliJPathLocator.PathsBundle resolve() throws IOException {
        Path base = com.intellij.openapi.application.PathManager.getConfigDir().resolve("nexcore");
        Files.createDirectories(base);
        return new PathsBundle(base);
    }


    public static void cleanDir(Path dir) throws IOException {
        if (Files.exists(dir)) {
            try (var walk = Files.walk(dir)) {
                walk.sorted(Comparator.reverseOrder())
                        .filter(p -> !p.equals(dir))
                        .forEach(p -> {
                            try {
                                Files.deleteIfExists(p);
                            } catch (Exception ignore) {
                            }
                        });
            }
        }
        Files.createDirectories(dir);

    }
}