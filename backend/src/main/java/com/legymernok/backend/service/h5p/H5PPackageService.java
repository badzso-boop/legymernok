package com.legymernok.backend.service.h5p;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.fasterxml.jackson.databind.node.ArrayNode;
import com.fasterxml.jackson.databind.node.ObjectNode;
import com.legymernok.backend.exception.InvalidRequestException;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;

import java.io.ByteArrayOutputStream;
import java.io.IOException;
import java.io.InputStream;
import java.io.OutputStream;
import java.io.UncheckedIOException;
import java.nio.charset.StandardCharsets;
import java.util.LinkedHashMap;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Set;
import java.util.regex.Matcher;
import java.util.regex.Pattern;
import java.util.zip.ZipEntry;
import java.util.zip.ZipInputStream;
import java.util.zip.ZipOutputStream;

/**
 * A {@code .h5p} csomag (zip) beolvasása és összeállítása — a H5P specifikáció szerint
 * ({@code docs/reference/h5p/h5p-org/documentation_developers_h5p-specification.md}):
 * gyökérben {@code h5p.json}, a tartalom a {@code content/} mappában ({@code content.json} + média),
 * a többi gyökér-mappa library.
 *
 * <p>Biztonság: a library-mappákat NEM csomagoljuk ki (futtatható JS — a telepítésük a PR 6-ban,
 * csak {@code h5p:manage_libraries} joggal jön); a tartalomfájlokra méret-, darab-, útvonal- és
 * kiterjesztés-korlát vonatkozik. A méreteket a ténylegesen kicsomagolt bájtokból számoljuk,
 * nem a zip fejlécében deklarált értékből.
 */
@Service
@RequiredArgsConstructor
public class H5PPackageService {

    static final int MAX_ENTRIES = 2_000;
    static final long MAX_TOTAL_UNCOMPRESSED = 100L * 1024 * 1024;
    static final long MAX_CONTENT_JSON = 2L * 1024 * 1024;
    static final int MAX_PATH_LENGTH = 255;

    /**
     * A tartalom-médiafájlok engedélyezett kiterjesztései (a hivatalos H5P-lista szűkítése).
     * SVG és HTML szándékosan nincs benne: ugyanarról az originről kiszolgálva szkriptet futtathatnának.
     */
    static final Set<String> ALLOWED_MEDIA_EXTENSIONS = Set.of(
            "png", "jpg", "jpeg", "gif", "webp", "bmp",
            "mp3", "m4a", "wav", "ogg", "oga",
            "mp4", "webm", "ogv",
            "vtt", "webvtt", "txt", "pdf");

    private static final Pattern SAFE_PATH = Pattern.compile("[A-Za-z0-9._\\- ()/]+");
    private static final Pattern LIBRARY_REF = Pattern.compile("^([A-Za-z0-9_]+\\.[A-Za-z0-9_.]+) (\\d{1,4})\\.(\\d{1,4})$");
    private static final int MAX_ECHOED_NAME = 100;

    private final ObjectMapper objectMapper;

    /** A tartalom-médiafájlok célja beolvasáskor (élesben a {@link H5PStorageService}, tesztben memória). */
    @FunctionalInterface
    public interface MediaSink {
        /** Kiírja a fájlt; legfeljebb {@code maxBytes} bájtot fogad el. @return a kiírt bájtok száma */
        long write(String relativePath, InputStream in, long maxBytes);
    }

    /** Export közben a médiafájlok forrása. */
    @FunctionalInterface
    public interface MediaSource {
        InputStream open(String relativePath) throws IOException;
    }

    public record ParsedPackage(
            String title,
            String mainLibrary,
            int majorVersion,
            int minorVersion,
            String h5pJson,
            String contentJson,
            List<String> mediaFiles) {}

    /**
     * Beolvassa a csomagot; a médiafájlokat közvetlenül a {@code mediaSink}-be streameli (nem tartja
     * memóriában). Hiba esetén a sink-be már kiírt fájlok eltakarítása a hívó dolga.
     */
    public ParsedPackage parse(InputStream input, MediaSink mediaSink) {
        byte[] h5pJsonBytes = null;
        byte[] contentJsonBytes = null;
        Set<String> media = new LinkedHashSet<>();
        long total = 0;
        int entries = 0;

        try (ZipInputStream zip = new ZipInputStream(input)) {
            ZipEntry entry;
            while ((entry = zip.getNextEntry()) != null) {
                if (++entries > MAX_ENTRIES) {
                    throw new InvalidRequestException("A H5P-csomag túl sok fájlt tartalmaz.");
                }
                String name = entry.getName();
                if (entry.isDirectory()) {
                    continue;
                }
                if (name.equals("h5p.json")) {
                    h5pJsonBytes = readLimited(zip, MAX_CONTENT_JSON);
                    total += h5pJsonBytes.length;
                } else if (name.equals("content/content.json")) {
                    contentJsonBytes = readLimited(zip, MAX_CONTENT_JSON);
                    total += contentJsonBytes.length;
                } else if (name.startsWith("content/")) {
                    String relative = validateMediaPath(name.substring("content/".length()));
                    if (!media.add(relative)) {
                        throw new InvalidRequestException("Ütköző fájlnevek a H5P-csomagban.");
                    }
                    total += mediaSink.write(relative, zip, MAX_TOTAL_UNCOMPRESSED - total);
                } else {
                    // Library-mappa vagy egyéb gyökérfájl: nem csomagoljuk ki, de a méretbe beleszámít.
                    total += skipLimited(zip, MAX_TOTAL_UNCOMPRESSED - total);
                }
                if (total > MAX_TOTAL_UNCOMPRESSED) {
                    throw new InvalidRequestException("A H5P-csomag kicsomagolt mérete túl nagy.");
                }
            }
        } catch (IOException | IllegalArgumentException e) {
            // IllegalArgumentException: a ZipInputStream így jelzi a hibás (nem UTF-8) bejegyzésnevet
            throw new InvalidRequestException("A feltöltött fájl nem érvényes H5P-csomag.");
        }

        if (h5pJsonBytes == null || contentJsonBytes == null) {
            throw new InvalidRequestException("A H5P-csomagból hiányzik a h5p.json vagy a content/content.json.");
        }

        JsonNode h5p = readJsonObject(h5pJsonBytes, "h5p.json");
        JsonNode content = readJsonObject(contentJsonBytes, "content/content.json");

        String title = textOrNull(h5p, "title");
        String mainLibrary = textOrNull(h5p, "mainLibrary");
        if (title == null || title.isBlank() || mainLibrary == null || mainLibrary.isBlank()) {
            throw new InvalidRequestException("A h5p.json-ból hiányzik a title vagy a mainLibrary.");
        }

        JsonNode mainDependency = null;
        for (JsonNode dep : h5p.path("preloadedDependencies")) {
            if (mainLibrary.equals(dep.path("machineName").asText())) {
                mainDependency = dep;
                break;
            }
        }
        int major = mainDependency == null ? -1 : versionNumber(mainDependency.path("majorVersion"));
        int minor = mainDependency == null ? -1 : versionNumber(mainDependency.path("minorVersion"));
        if (major < 0 || minor < 0) {
            throw new InvalidRequestException("A h5p.json nem adja meg a fő library verzióját.");
        }

        // Hogy a típus támogatott-e (natív, vagy telepített hivatalos library), a hívó dönti el
        // (H5PContentService.requireSupported) — itt csak a csomag szerkezetét ellenőrizzük.

        return new ParsedPackage(
                truncate(title, 255), mainLibrary, major, minor,
                writeJson(h5p), writeJson(content), List.copyOf(media));
    }

    /** Verziószám a h5p.json-ból: szám, vagy (a h5p.org exportjaiban) számot tartalmazó string; különben -1. */
    private static int versionNumber(JsonNode node) {
        if (node.canConvertToInt() && node.isIntegralNumber()) {
            return node.asInt();
        }
        if (node.isTextual() && node.asText().matches("\\d{1,4}")) {
            return Integer.parseInt(node.asText());
        }
        return -1;
    }

    /**
     * A {@code .h5p} zipet közvetlenül az {@code out}-ba írja (library-k nélkül: a célrendszerben
     * telepítve kell lenniük). Az {@code out}-ot nem zárja le.
     */
    public void write(OutputStream out, String h5pJson, String contentJson,
                      List<String> mediaFiles, MediaSource mediaSource) throws IOException {
        ZipOutputStream zip = new ZipOutputStream(out);
        putEntry(zip, "h5p.json", h5pJson.getBytes(StandardCharsets.UTF_8));
        putEntry(zip, "content/content.json", contentJson.getBytes(StandardCharsets.UTF_8));
        for (String path : mediaFiles) {
            zip.putNextEntry(new ZipEntry("content/" + path));
            try (InputStream in = mediaSource.open(path)) {
                in.transferTo(zip);
            }
            zip.closeEntry();
        }
        zip.finish();
    }

    /**
     * {@code h5p.json} a szerkesztőben készült (vagy módosított) tartalomhoz. A meglévő
     * {@code h5p.json} egyéb mezőit (szerzők, licenc, nyelv) megtartja; a címet, a fő library-t és a
     * függőségeket újraszámolja: a fő library + minden a tartalomban {@code "library": "X 1.2"}
     * formában hivatkozott al-tartalom (pl. a Question Set kérdései).
     */
    public String buildH5pJson(String existingH5pJson, String title, String mainLibrary,
                               int majorVersion, int minorVersion, String contentJson) {
        ObjectNode h5p;
        try {
            h5p = existingH5pJson != null
                    ? (ObjectNode) objectMapper.readTree(existingH5pJson)
                    : objectMapper.createObjectNode();
        } catch (IOException | ClassCastException e) {
            h5p = objectMapper.createObjectNode();
        }
        h5p.put("title", title);
        h5p.put("mainLibrary", mainLibrary);
        if (!h5p.has("language")) h5p.put("language", "und");
        if (!h5p.has("license")) h5p.put("license", "U");
        if (!h5p.has("embedTypes")) h5p.putArray("embedTypes").add("div");

        Map<String, int[]> dependencies = new LinkedHashMap<>();
        dependencies.put(mainLibrary, new int[]{majorVersion, minorVersion});
        collectLibraryReferences(readJsonObject(contentJson.getBytes(StandardCharsets.UTF_8),
                "content.json"), dependencies);

        ArrayNode deps = h5p.putArray("preloadedDependencies");
        dependencies.forEach((name, version) -> deps.addObject()
                .put("machineName", name)
                .put("majorVersion", version[0])
                .put("minorVersion", version[1]));
        return writeJson(h5p);
    }

    public static String validateMediaPath(String path) {
        if (path.isEmpty() || path.length() > MAX_PATH_LENGTH
                || !SAFE_PATH.matcher(path).matches()
                || path.startsWith("/")) {
            throw new InvalidRequestException("Érvénytelen fájlnév a H5P-csomagban.");
        }
        for (String segment : path.split("/", -1)) {
            if (segment.isEmpty() || segment.equals(".") || segment.equals("..")) {
                throw new InvalidRequestException("Érvénytelen fájlnév a H5P-csomagban.");
            }
        }
        int dot = path.lastIndexOf('.');
        String extension = dot < 0 ? "" : path.substring(dot + 1).toLowerCase(Locale.ROOT);
        if (!ALLOWED_MEDIA_EXTENSIONS.contains(extension)) {
            throw new InvalidRequestException("Nem engedélyezett fájltípus a H5P-csomagban: ." + extension);
        }
        return path;
    }

    private void collectLibraryReferences(JsonNode node, Map<String, int[]> into) {
        if (node.isObject()) {
            JsonNode library = node.get("library");
            if (library != null && library.isTextual()) {
                Matcher m = LIBRARY_REF.matcher(library.asText());
                if (m.matches()) {
                    into.putIfAbsent(m.group(1), new int[]{Integer.parseInt(m.group(2)), Integer.parseInt(m.group(3))});
                }
            }
            node.elements().forEachRemaining(child -> collectLibraryReferences(child, into));
        } else if (node.isArray()) {
            node.elements().forEachRemaining(child -> collectLibraryReferences(child, into));
        }
    }

    private static byte[] readLimited(InputStream in, long limit) throws IOException {
        ByteArrayOutputStream out = new ByteArrayOutputStream();
        byte[] buffer = new byte[8192];
        long read = 0;
        int n;
        while ((n = in.read(buffer)) != -1) {
            read += n;
            if (read > limit) {
                throw new InvalidRequestException("A H5P-csomag egy fájlja túl nagy.");
            }
            out.write(buffer, 0, n);
        }
        return out.toByteArray();
    }

    private static long skipLimited(InputStream in, long limit) throws IOException {
        byte[] buffer = new byte[8192];
        long read = 0;
        int n;
        while ((n = in.read(buffer)) != -1) {
            read += n;
            if (read > limit) {
                throw new InvalidRequestException("A H5P-csomag kicsomagolt mérete túl nagy.");
            }
        }
        return read;
    }

    private JsonNode readJsonObject(byte[] bytes, String name) {
        try {
            JsonNode node = objectMapper.readTree(bytes);
            if (node == null || !node.isObject()) {
                throw new InvalidRequestException("Érvénytelen JSON a H5P-csomagban: " + name);
            }
            return node;
        } catch (IOException e) {
            throw new InvalidRequestException("Érvénytelen JSON a H5P-csomagban: " + name);
        }
    }

    private String writeJson(JsonNode node) {
        try {
            return objectMapper.writeValueAsString(node);
        } catch (IOException e) {
            throw new UncheckedIOException(e);
        }
    }

    private static String textOrNull(JsonNode node, String field) {
        JsonNode value = node.get(field);
        return value != null && value.isTextual() ? value.asText() : null;
    }

    private static String truncate(String value, int max) {
        return value.length() <= max ? value : value.substring(0, max);
    }

    private static void putEntry(ZipOutputStream zip, String name, byte[] data) throws IOException {
        zip.putNextEntry(new ZipEntry(name));
        zip.write(data);
        zip.closeEntry();
    }
}
