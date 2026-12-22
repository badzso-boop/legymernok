package com.legymernok.backend.service.h5p;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.legymernok.backend.exception.InvalidRequestException;
import com.legymernok.backend.exception.ResourceNotFoundException;
import com.legymernok.backend.model.cadet.Cadet;
import com.legymernok.backend.model.h5p.H5PLibrary;
import com.legymernok.backend.repository.cadet.CadetRepository;
import com.legymernok.backend.repository.h5p.H5PLibraryRepository;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.io.IOException;
import java.io.InputStream;
import java.nio.file.Path;
import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.Deque;
import java.util.HashSet;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Locale;
import java.util.Optional;
import java.util.Set;
import java.util.UUID;
import java.util.regex.Matcher;
import java.util.regex.Pattern;
import java.util.zip.ZipEntry;
import java.util.zip.ZipInputStream;

/**
 * Hivatalos H5P-library-k telepítése (plans/h5p_fejlesztesi_terv.md PR 6). Egy {@code .h5p} csomag
 * library-mappáit csomagolja ki a {@code <h5p.storage.path>/libraries/} alá — ez FUTTATHATÓ KÓD, amit a kadétok
 * böngészője (sandboxolt iframe-ben) futtat, ezért csak {@code h5p:manage_libraries} joggal hívható (controller).
 * <ul>
 *   <li>csak {@code Név-fő.mellék} nevű mappák, a {@code library.json}-nak egyeznie kell a mappanévvel;</li>
 *   <li>a szerkesztő-library-k ({@code H5PEditor.*}) kimaradnak — lejátszáshoz nem kellenek;</li>
 *   <li>csak engedélyezett kiterjesztésű fájlok (js, css, json, képek, betűk, média), útvonal-ellenőrzéssel;</li>
 *   <li>újabb patch-verzió felülírja a régit, régebbi vagy azonos nem;</li>
 *   <li>új futtatható (fő) library alapból KIKAPCSOLT: engedélyezni külön kell.</li>
 * </ul>
 */
@Slf4j
@Service
@RequiredArgsConstructor
public class H5PLibraryService {

    static final int MAX_ENTRIES = 5000;
    static final long MAX_TOTAL_UNCOMPRESSED = 200L * 1024 * 1024;
    private static final long MAX_LIBRARY_JSON = 512 * 1024;
    private static final Pattern FOLDER = Pattern.compile("^([A-Za-z0-9_.]{1,100})-(\\d{1,4})\\.(\\d{1,4})$");
    private static final Pattern SAFE_SEGMENT = Pattern.compile("^[A-Za-z0-9_.\\- ]{1,120}$");
    private static final Set<String> ALLOWED_EXTENSIONS = Set.of(
            "js", "css", "json", "png", "jpg", "jpeg", "gif", "svg", "webp", "bmp",
            "eot", "ttf", "woff", "woff2", "otf",
            "mp3", "m4a", "wav", "ogg", "oga", "webm", "mp4", "vtt", "txt", "md");

    private final H5PLibraryRepository libraryRepository;
    private final H5PStorageService storageService;
    private final CadetRepository cadetRepository;
    private final ObjectMapper objectMapper;

    public enum InstallAction { INSTALLED, UPDATED, UNCHANGED }

    /**
     * Pont nélküli (bemutató) típusok: náluk a teljesítés a megtekintés ({@code maxScore = 0}). Minden más hivatalos
     * típusnál pontszám kell — a lejátszó (meta.nonScored) és a beküldés-ellenőrzés is ezt használja.
     */
    public static final Set<String> NON_SCORED_LIBRARIES = Set.of(
            "H5P.Accordion", "H5P.Dialogcards", "H5P.ImageHotspots", "H5P.Timeline", "H5P.Agamotto",
            "H5P.ImageJuxtaposition", "H5P.ImageSlider", "H5P.Chart", "H5P.Collage", "H5P.AdvancedText");

    public record InstallResult(H5PLibrary library, InstallAction action) {}

    private record StagedLibrary(String folder, String machineName, int major, int minor, int patch, String title,
                                 boolean runnable) {}

    @Transactional(readOnly = true)
    public List<H5PLibrary> list() {
        return libraryRepository.findAllByOrderByMachineNameAscMajorVersionAscMinorVersionAsc();
    }

    @Transactional
    public H5PLibrary setEnabled(UUID id, boolean enabled) {
        H5PLibrary library = libraryRepository.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException("H5PLibrary", "id", id));
        if (enabled && !library.isRunnable()) {
            throw new InvalidRequestException("Csak futtatható (fő) library engedélyezhető.");
        }
        library.setEnabled(enabled);
        log.info("H5P library {} {}", library.folderName(), enabled ? "enabled" : "disabled");
        return libraryRepository.save(library);
    }

    /** A csomag library-mappáinak telepítése. */
    @Transactional
    public List<InstallResult> install(InputStream packageStream) {
        Path staging = storageService.createLibraryStaging();
        try {
            List<StagedLibrary> staged = stage(packageStream, staging);
            if (staged.isEmpty()) {
                throw new InvalidRequestException("A csomag nem tartalmaz telepíthető library-t.");
            }
            UUID installer = currentCadetId();
            List<InstallResult> results = new ArrayList<>();
            for (StagedLibrary lib : staged) {
                Optional<H5PLibrary> existing = libraryRepository
                        .findByMachineNameAndMajorVersionAndMinorVersion(lib.machineName(), lib.major(), lib.minor());
                // A fájloknak is meg kell lenniük (pl. egy visszaállított volume után a DB-sor még áll, a mappa nem).
                if (existing.isPresent() && existing.get().getPatchVersion() >= lib.patch()
                        && storageService.readLibraryJson(lib.folder()).isPresent()) {
                    results.add(new InstallResult(existing.get(), InstallAction.UNCHANGED));
                    continue;
                }
                storageService.installLibrary(staging.resolve(lib.folder()), lib.folder());
                H5PLibrary row = existing.orElseGet(() -> H5PLibrary.builder()
                        .machineName(lib.machineName())
                        .majorVersion(lib.major())
                        .minorVersion(lib.minor())
                        .enabled(false)
                        .build());
                row.setPatchVersion(lib.patch());
                row.setTitle(truncate(lib.title(), 255));
                row.setRunnable(lib.runnable());
                row.setInstalledBy(installer);
                results.add(new InstallResult(libraryRepository.save(row),
                        existing.isPresent() ? InstallAction.UPDATED : InstallAction.INSTALLED));
                log.info("H5P library {} {} (patch {})", lib.folder(), existing.isPresent() ? "updated" : "installed", lib.patch());
            }
            return results;
        } finally {
            storageService.deleteRecursively(staging);
        }
    }

    /**
     * Lejátszható-e (importálható-e) a tartalom a hivatalos lejátszóval: a fő library telepített, futtatható és
     * engedélyezett, és minden függősége (a {@code library.json}-ok szerint, tranzitívan) telepítve van.
     * @throws InvalidRequestException ha nem — az üzenet megnevezi a hiányzó library-t
     */
    @Transactional(readOnly = true)
    public void requirePlayable(String mainLibrary, int major, int minor, JsonNode h5pJson) {
        H5PLibrary main = libraryRepository.findByMachineNameAndMajorVersionAndMinorVersion(mainLibrary, major, minor)
                .filter(H5PLibrary::isRunnable)
                .orElseThrow(() -> new InvalidRequestException("Ez a H5P-típus nincs telepítve: "
                        + truncate(mainLibrary, 100) + " " + major + "." + minor));
        if (!main.isEnabled()) {
            throw new InvalidRequestException("Ez a H5P-típus telepítve van, de nincs engedélyezve: " + main.folderName());
        }
        Set<String> seen = new HashSet<>();
        Deque<String> queue = new ArrayDeque<>();
        dependencyFolders(h5pJson.path("preloadedDependencies")).forEach(queue::add);
        while (!queue.isEmpty()) {
            String folder = queue.poll();
            if (!seen.add(folder)) continue;
            byte[] json = storageService.readLibraryJson(folder)
                    .orElseThrow(() -> new InvalidRequestException("Hiányzó H5P-library (előbb telepíteni kell): " + folder));
            dependencyFolders(readJson(json).path("preloadedDependencies")).forEach(queue::add);
        }
    }

    /** Igaz, ha a fő library telepített, futtatható és engedélyezett (lejátszáskor; a függőségeket import nézte). */
    @Transactional(readOnly = true)
    public boolean isEnabled(String mainLibrary, int major, int minor) {
        return libraryRepository.findByMachineNameAndMajorVersionAndMinorVersion(mainLibrary, major, minor)
                .map(l -> l.isRunnable() && l.isEnabled())
                .orElse(false);
    }

    private List<String> dependencyFolders(JsonNode dependencies) {
        List<String> folders = new ArrayList<>();
        for (JsonNode dep : dependencies) {
            String name = dep.path("machineName").asText("");
            if (name.startsWith("H5PEditor.")) continue;
            String folder = name + "-" + dep.path("majorVersion").asInt(-1) + "." + dep.path("minorVersion").asInt(-1);
            if (!FOLDER.matcher(folder).matches()) {
                throw new InvalidRequestException("Érvénytelen H5P-függőség: " + truncate(folder, 100));
            }
            folders.add(folder);
        }
        return folders;
    }

    private List<StagedLibrary> stage(InputStream input, Path staging) {
        Set<String> folders = new LinkedHashSet<>();
        long total = 0;
        int entries = 0;
        try (ZipInputStream zip = new ZipInputStream(input)) {
            ZipEntry entry;
            while ((entry = zip.getNextEntry()) != null) {
                if (++entries > MAX_ENTRIES) {
                    throw new InvalidRequestException("A H5P-csomag túl sok fájlt tartalmaz.");
                }
                if (entry.isDirectory()) continue;
                String name = entry.getName();
                int slash = name.indexOf('/');
                String top = slash == -1 ? name : name.substring(0, slash);
                Matcher folder = FOLDER.matcher(top);
                boolean library = slash != -1 && folder.matches() && !top.startsWith("H5PEditor.")
                        && !top.equals("content");
                if (!library || !isSafeLibraryFile(name.substring(slash + 1))) {
                    // tartalom, szerkesztő-library, nem engedélyezett fájl: nem csomagoljuk ki, de a méretbe beleszámít
                    total += skipLimited(zip, MAX_TOTAL_UNCOMPRESSED - total);
                } else {
                    folders.add(top);
                    total += storageService.writeStaged(staging, name, zip, MAX_TOTAL_UNCOMPRESSED - total);
                }
                if (total > MAX_TOTAL_UNCOMPRESSED) {
                    throw new InvalidRequestException("A H5P-csomag kicsomagolt mérete túl nagy.");
                }
            }
        } catch (IOException | IllegalArgumentException e) {
            throw new InvalidRequestException("A feltöltött fájl nem érvényes H5P-csomag.");
        }

        List<StagedLibrary> result = new ArrayList<>();
        for (String top : folders) {
            Matcher m = FOLDER.matcher(top);
            if (!m.matches()) continue;
            byte[] libraryJson = storageService.readStagedFile(staging, top + "/library.json", MAX_LIBRARY_JSON)
                    .orElseThrow(() -> new InvalidRequestException("Hiányzó library.json: " + truncate(top, 100)));
            JsonNode lib = readJson(libraryJson);
            String machineName = lib.path("machineName").asText("");
            int major = lib.path("majorVersion").asInt(-1);
            int minor = lib.path("minorVersion").asInt(-1);
            if (!machineName.equals(m.group(1)) || major != Integer.parseInt(m.group(2)) || minor != Integer.parseInt(m.group(3))) {
                throw new InvalidRequestException("A library.json nem egyezik a mappanévvel: " + truncate(top, 100));
            }
            result.add(new StagedLibrary(top, machineName, major, minor, Math.max(0, lib.path("patchVersion").asInt(0)),
                    lib.path("title").asText(machineName), lib.path("runnable").asInt(0) == 1));
        }
        return result;
    }

    /** Átugorja a bejegyzést; legfeljebb {@code max}+1 bájtot olvas (a hívó a túllépést hibának veszi). */
    private static long skipLimited(InputStream in, long max) throws IOException {
        byte[] buffer = new byte[8192];
        long read = 0;
        int n;
        while (read <= max && (n = in.read(buffer)) != -1) {
            read += n;
        }
        return read;
    }

    /** A library-mappán belüli útvonal: biztonságos szegmensek, engedélyezett kiterjesztés. */
    static boolean isSafeLibraryFile(String relative) {
        if (relative.isEmpty() || relative.startsWith("/") || relative.contains("\\")) return false;
        for (String segment : relative.split("/", -1)) {
            if (segment.equals(".") || segment.equals("..") || !SAFE_SEGMENT.matcher(segment).matches()) return false;
        }
        int dot = relative.lastIndexOf('.');
        return dot != -1 && ALLOWED_EXTENSIONS.contains(relative.substring(dot + 1).toLowerCase(Locale.ROOT));
    }

    private JsonNode readJson(byte[] bytes) {
        try {
            JsonNode node = objectMapper.readTree(bytes);
            if (node == null || !node.isObject()) throw new InvalidRequestException("Érvénytelen library.json.");
            return node;
        } catch (IOException e) {
            throw new InvalidRequestException("Érvénytelen library.json.");
        }
    }

    private UUID currentCadetId() {
        String username = SecurityContextHolder.getContext().getAuthentication().getName();
        return cadetRepository.findByUsername(username).map(Cadet::getId).orElse(null);
    }

    private static String truncate(String s, int max) {
        return s.length() > max ? s.substring(0, max) : s;
    }
}
