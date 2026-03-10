package com.nexcore.nexcore.api;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.intellij.openapi.components.Service;
import com.intellij.openapi.progress.ProgressIndicator;
import com.nexcore.nexcore.config.IntelliJPathLocator;
import com.nexcore.nexcore.config.NexcoreFileState;

import java.io.*;
import java.nio.file.*;
import java.util.*;
import java.util.concurrent.*;
import java.util.zip.GZIPInputStream;
import java.util.zip.ZipEntry;
import java.util.zip.ZipInputStream;

@Service(Service.Level.APP)
public final class FileDownloadManager {
    private static final ObjectMapper MAPPER = new ObjectMapper();

    /**
     * 1) GET /v1/templates/zip -> extract to .../template/
     * 2) GET /v1/database       -> save databases.json, parse ids
     * 3) For each id: POST /v1/metadata -> extract to .../schema/<id>/
     * 4) Update NexcoreFileState
     */
    public void runAll(String baseUrl, String userId, ProgressIndicator indicator) throws Exception {
        indicator.setText("Preparing plugin data folders...");
        var paths = IntelliJPathLocator.resolve();

        // Clean fresh folders
        indicator.setText("Cleaning template folder...");
        IntelliJPathLocator.cleanDir(paths.templateDir);
        indicator.setText("Cleaning schema folder...");
        IntelliJPathLocator.cleanDir(paths.schemaDir);

        NexcoreApi api = new NexcoreApi(baseUrl);

        // 1) Templates.zip
        indicator.setText("Downloading templates...");
        byte[] templatesZip = api.getTemplatesZip();
        Path templatesZipPath = paths.metadataDir.resolve("template.zip");
        writeBytes(templatesZipPath, templatesZip);
        indicator.setText("Extracting templates...");
        unzip(templatesZipPath, paths.templateDir);

        // 2) Databases list
        indicator.setText("Fetching database list...");
        String dbJson = api.getDatabasesJson();
        writeString(paths.databasesJson, dbJson);
        List<String> databaseIds = parseDatabaseIds(dbJson);

        // 3) For each databaseId → schema
        indicator.setText("Downloading schemas (" + databaseIds.size() + ")...");
        downloadAndExtractSchemasConcurrently(api, databaseIds, paths.schemaDir, indicator);

        // 4) Update state
        NexcoreFileState.getInstance().setAll(
                paths.metadataDir.toString(),
                paths.templateDir.toString(),
                paths.schemaDir.toString(),
                paths.databasesJson.toString(),
                databaseIds,
                baseUrl,
                userId
        );
    }

    /* ---------- helpers ---------- */

    private static List<String> parseDatabaseIds(String dbJson) throws IOException {
        List<String> ids = new ArrayList<>();
        JsonNode root = MAPPER.readTree(dbJson == null ? "[]" : dbJson);
        JsonNode arr = root.isObject() ? root.path("databases") : root;
        if (arr.isArray()) {
            for (JsonNode n : arr) {
                String id = n.path("id").asText(null);
                if (id != null && !id.isBlank()) ids.add(id);
            }
        }
        return ids;
    }

    private static void downloadAndExtractSchemasConcurrently(
            NexcoreApi api, List<String> databaseIds, Path schemaRoot, ProgressIndicator indicator) throws Exception {

        if (databaseIds.isEmpty()) return;
        int threads = Math.min(4, Math.max(1, Runtime.getRuntime().availableProcessors() / 2));
        ExecutorService pool = Executors.newFixedThreadPool(threads);
        List<Future<?>> futures = new ArrayList<>();
        final int total = databaseIds.size();
        final int[] done = {0};

        for (String dbId : databaseIds) {
            futures.add(pool.submit(() -> {
                try {
                    byte[] bin = api.postMetadataZip(dbId);
                    Path dbDir = schemaRoot.resolve(dbId);
                    Files.createDirectories(dbDir);

                    // Save original (debug)
                    Path rawPath = dbDir.resolve(dbId + ".bin");
                    writeBytes(rawPath, bin);

                    // Extract zip/gz or write decompressed
                    extractUnknownArchive(bin, dbDir);
                } catch (Exception e) {
                    throw new RuntimeException("Schema download/extract failed for dbId=" + dbId + ": " + e.getMessage(), e);
                }
                synchronized (done) {
                    done[0]++;
                    indicator.setText2("Downloaded " + done[0] + " / " + total);
                }
            }));
        }
        pool.shutdown();
        for (Future<?> f : futures) f.get(); // wait all
    }

    private static void extractUnknownArchive(byte[] bin, Path targetDir) throws IOException {
        if (bin == null || bin.length == 0) return;

        if (isZip(bin)) {
            unzip(new ByteArrayInputStream(bin), targetDir);
            return;
        }
        if (isGzip(bin)) {
            byte[] unz = gunzipBytes(bin);
            if (isZip(unz)) {      // gz → zip
                unzip(new ByteArrayInputStream(unz), targetDir);
                return;
            }
            // gz → raw content
            Path out = targetDir.resolve("schema.decompressed");
            writeBytes(out, unz);
            return;
        }
        // unknown → keep raw
        Path out = targetDir.resolve("schema.raw");
        writeBytes(out, bin);
    }

    private static boolean isZip(byte[] b) {
        return b.length >= 4 && b[0] == 0x50 && b[1] == 0x4B && b[2] == 0x03 && b[3] == 0x04;
    }

    private static boolean isGzip(byte[] b) {
        return b.length >= 2 && (b[0] & 0xFF) == 0x1F && (b[1] & 0xFF) == 0x8B;
    }

    private static byte[] gunzipBytes(byte[] gz) throws IOException {
        try (ByteArrayInputStream bais = new ByteArrayInputStream(gz);
             GZIPInputStream gis = new GZIPInputStream(bais);
             ByteArrayOutputStream baos = new ByteArrayOutputStream()) {
            gis.transferTo(baos);
            return baos.toByteArray();
        }
    }

    private static void unzip(Path zipFile, Path targetDir) throws IOException {
        try (InputStream in = Files.newInputStream(zipFile)) {
            unzip(in, targetDir);
        }
    }

    private static void unzip(InputStream in, Path targetDir) throws IOException {
        Files.createDirectories(targetDir);
        try (ZipInputStream zis = new ZipInputStream(in)) {
            ZipEntry e;
            while ((e = zis.getNextEntry()) != null) {
                Path out = targetDir.resolve(e.getName()).normalize();
                if (!out.startsWith(targetDir)) throw new IOException("Zip slip blocked: " + e.getName());
                if (e.isDirectory()) {
                    Files.createDirectories(out);
                } else {
                    Files.createDirectories(out.getParent());
                    try (OutputStream os = Files.newOutputStream(out, StandardOpenOption.CREATE, StandardOpenOption.TRUNCATE_EXISTING)) {
                        zis.transferTo(os);
                    }
                }
                zis.closeEntry();
            }
        }
    }

    private static void writeBytes(Path path, byte[] bytes) throws IOException {
        Files.createDirectories(path.getParent());
        try (OutputStream out = Files.newOutputStream(path, StandardOpenOption.CREATE, StandardOpenOption.TRUNCATE_EXISTING)) {
            out.write(bytes);
        }
    }

    private static void writeString(Path path, String text) throws IOException {
        Files.createDirectories(path.getParent());
        Files.writeString(path, text == null ? "" : text, StandardOpenOption.CREATE, StandardOpenOption.TRUNCATE_EXISTING);
    }
}
