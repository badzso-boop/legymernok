package com.legymernok.backend.service.h5p;

import java.io.ByteArrayOutputStream;
import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.util.LinkedHashMap;
import java.util.Map;
import java.util.zip.ZipEntry;
import java.util.zip.ZipOutputStream;

/** Teszt-segéd: kis {@code .h5p} zipek összerakása. */
final class H5PTestPackages {

    static final String MC_H5P_JSON = """
            {"title":"Rakéta kvíz","language":"hu","mainLibrary":"H5P.MultiChoice",
             "embedTypes":["div"],"license":"U",
             "preloadedDependencies":[{"machineName":"H5P.MultiChoice","majorVersion":1,"minorVersion":16},
                                      {"machineName":"FontAwesome","majorVersion":4,"minorVersion":5}]}
            """;

    static final String MC_CONTENT_JSON = """
            {"question":"<p>Mi hajtja a rakétát?</p>",
             "answers":[{"text":"Hajtóanyag","correct":true},{"text":"Szél","correct":false}]}
            """;

    private H5PTestPackages() {
    }

    static Map<String, byte[]> validMultiChoiceEntries() {
        Map<String, byte[]> entries = new LinkedHashMap<>();
        entries.put("h5p.json", MC_H5P_JSON.getBytes(StandardCharsets.UTF_8));
        entries.put("content/content.json", MC_CONTENT_JSON.getBytes(StandardCharsets.UTF_8));
        entries.put("content/images/rocket.png", new byte[]{1, 2, 3});
        entries.put("H5P.MultiChoice-1.16/library.json", "{}".getBytes(StandardCharsets.UTF_8));
        entries.put("H5P.MultiChoice-1.16/js/multichoice.js", "alert(1)".getBytes(StandardCharsets.UTF_8));
        return entries;
    }

    /** Memóriába író {@link H5PPackageService.MediaSink} (teszthez). */
    static H5PPackageService.MediaSink memorySink(Map<String, byte[]> into) {
        return (path, in, maxBytes) -> {
            try {
                byte[] data = in.readNBytes((int) Math.min(Integer.MAX_VALUE - 8, maxBytes + 1));
                if (data.length > maxBytes) {
                    throw new com.legymernok.backend.exception.InvalidRequestException("too large");
                }
                into.put(path, data);
                return data.length;
            } catch (IOException e) {
                throw new IllegalStateException(e);
            }
        };
    }

    static byte[] zip(Map<String, byte[]> entries) {
        ByteArrayOutputStream out = new ByteArrayOutputStream();
        try (ZipOutputStream zip = new ZipOutputStream(out)) {
            for (Map.Entry<String, byte[]> e : entries.entrySet()) {
                zip.putNextEntry(new ZipEntry(e.getKey()));
                zip.write(e.getValue());
                zip.closeEntry();
            }
        } catch (IOException e) {
            throw new IllegalStateException(e);
        }
        return out.toByteArray();
    }
}
