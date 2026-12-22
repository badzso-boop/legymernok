package com.legymernok.backend.service.h5p;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.legymernok.backend.exception.InvalidRequestException;
import com.legymernok.backend.model.h5p.H5PLibrary;
import com.legymernok.backend.repository.cadet.CadetRepository;
import com.legymernok.backend.repository.h5p.H5PLibraryRepository;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.junit.jupiter.api.io.TempDir;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.security.core.context.SecurityContextImpl;

import java.io.ByteArrayInputStream;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.UUID;
import java.util.stream.Stream;

import static com.legymernok.backend.service.h5p.H5PTestPackages.zip;
import static org.assertj.core.api.Assertions.assertThat;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class H5PLibraryServiceTest {

    @Mock private H5PLibraryRepository libraryRepository;
    @Mock private CadetRepository cadetRepository;
    @TempDir Path root;

    private final ObjectMapper om = new ObjectMapper();
    private H5PLibraryService service;

    @BeforeEach
    void setUp() {
        service = new H5PLibraryService(libraryRepository, new H5PStorageService(root.toString()), cadetRepository, om);
        SecurityContextHolder.setContext(new SecurityContextImpl(new UsernamePasswordAuthenticationToken("admin", null, List.of())));
        lenient().when(cadetRepository.findByUsername("admin")).thenReturn(Optional.empty());
        lenient().when(libraryRepository.findByMachineNameAndMajorVersionAndMinorVersion(any(), anyInt(), anyInt())).thenReturn(Optional.empty());
        lenient().when(libraryRepository.save(any(H5PLibrary.class))).thenAnswer(i -> i.getArgument(0));
    }

    @AfterEach
    void tearDown() {
        SecurityContextHolder.clearContext();
    }

    private static byte[] libraryJson(String name, int major, int minor, int patch, boolean runnable, String deps) {
        return ("{\"title\":\"" + name + "\",\"machineName\":\"" + name + "\",\"majorVersion\":" + major + ",\"minorVersion\":" + minor
                + ",\"patchVersion\":" + patch + ",\"runnable\":" + (runnable ? 1 : 0)
                + (deps == null ? "" : ",\"preloadedDependencies\":" + deps) + "}").getBytes(StandardCharsets.UTF_8);
    }

    private static Map<String, byte[]> memoryGamePackage(int patch) {
        Map<String, byte[]> e = new LinkedHashMap<>();
        e.put("h5p.json", "{\"title\":\"x\",\"mainLibrary\":\"H5P.MemoryGame\"}".getBytes(StandardCharsets.UTF_8));
        e.put("content/content.json", "{}".getBytes(StandardCharsets.UTF_8));
        e.put("H5P.MemoryGame-1.3/library.json", libraryJson("H5P.MemoryGame", 1, 3, patch, true,
                "[{\"machineName\":\"H5P.Timer\",\"majorVersion\":0,\"minorVersion\":4}]"));
        e.put("H5P.MemoryGame-1.3/memory-game.js", "/* game */".getBytes(StandardCharsets.UTF_8));
        e.put("H5P.MemoryGame-1.3/styles/memory-game.css", ".x{}".getBytes(StandardCharsets.UTF_8));
        e.put("H5P.MemoryGame-1.3/evil.html", "<script>".getBytes(StandardCharsets.UTF_8));
        e.put("H5P.Timer-0.4/library.json", libraryJson("H5P.Timer", 0, 4, 2, false, null));
        e.put("H5P.Timer-0.4/scripts/timer.js", "/* timer */".getBytes(StandardCharsets.UTF_8));
        e.put("H5PEditor.ColorSelector-1.3/library.json", libraryJson("H5PEditor.ColorSelector", 1, 3, 0, false, null));
        return e;
    }

    private List<String> files() throws Exception {
        try (Stream<Path> s = Files.walk(root.resolve("libraries"))) {
            return s.filter(Files::isRegularFile).map(p -> root.resolve("libraries").relativize(p).toString().replace('\\', '/')).sorted().toList();
        }
    }

    @Test
    void install_extractsPlayerLibraries_skipsEditorLibrariesAndDisallowedFiles() throws Exception {
        List<H5PLibraryService.InstallResult> results = service.install(new ByteArrayInputStream(zip(memoryGamePackage(5))));

        assertThat(results).extracting(r -> r.library().folderName()).containsExactly("H5P.MemoryGame-1.3", "H5P.Timer-0.4");
        assertThat(results).allMatch(r -> r.action() == H5PLibraryService.InstallAction.INSTALLED);
        assertThat(files()).containsExactly("H5P.MemoryGame-1.3/library.json", "H5P.MemoryGame-1.3/memory-game.js",
                "H5P.MemoryGame-1.3/styles/memory-game.css", "H5P.Timer-0.4/library.json", "H5P.Timer-0.4/scripts/timer.js");
        H5PLibrary game = results.get(0).library();
        assertThat(game.isRunnable()).isTrue();
        assertThat(game.isEnabled()).isFalse(); // új fő library alapból kikapcsolva
        assertThat(results.get(1).library().isRunnable()).isFalse();
        assertThat(Files.exists(root.resolve("libraries-staging")) && Files.list(root.resolve("libraries-staging")).findAny().isPresent()).isFalse();
    }

    @Test
    void install_samePatchIsUnchanged_newerPatchReplacesTheFolder() throws Exception {
        service.install(new ByteArrayInputStream(zip(memoryGamePackage(5))));
        H5PLibrary existing = H5PLibrary.builder().id(UUID.randomUUID()).machineName("H5P.MemoryGame").majorVersion(1).minorVersion(3)
                .patchVersion(5).title("old").runnable(true).enabled(true).build();
        when(libraryRepository.findByMachineNameAndMajorVersionAndMinorVersion("H5P.MemoryGame", 1, 3)).thenReturn(Optional.of(existing));

        assertThat(service.install(new ByteArrayInputStream(zip(memoryGamePackage(5)))).get(0).action())
                .isEqualTo(H5PLibraryService.InstallAction.UNCHANGED);

        H5PLibraryService.InstallResult updated = service.install(new ByteArrayInputStream(zip(memoryGamePackage(6)))).get(0);
        assertThat(updated.action()).isEqualTo(H5PLibraryService.InstallAction.UPDATED);
        assertThat(updated.library().getPatchVersion()).isEqualTo(6);
        assertThat(updated.library().isEnabled()).isTrue(); // frissítés nem kapcsolja ki
        assertThat(files()).contains("H5P.MemoryGame-1.3/memory-game.js");
    }

    @Test
    void install_samePatchWithMissingFiles_isWrittenAgain() throws Exception {
        // pl. visszaállított volume: a DB-sor megvan, a mappa nincs
        H5PLibrary existing = H5PLibrary.builder().id(UUID.randomUUID()).machineName("H5P.MemoryGame").majorVersion(1).minorVersion(3)
                .patchVersion(5).title("old").runnable(true).enabled(true).build();
        when(libraryRepository.findByMachineNameAndMajorVersionAndMinorVersion("H5P.MemoryGame", 1, 3)).thenReturn(Optional.of(existing));

        assertThat(service.install(new ByteArrayInputStream(zip(memoryGamePackage(5)))).get(0).action())
                .isEqualTo(H5PLibraryService.InstallAction.UPDATED);
        assertThat(files()).contains("H5P.MemoryGame-1.3/library.json");
    }

    @Test
    void install_fileAndFolderWithTheSameName_isABadRequest() {
        Map<String, byte[]> e = memoryGamePackage(1);
        e.put("H5P.Timer-0.4/library.json/x.js", "x".getBytes(StandardCharsets.UTF_8)); // a library.json fájl, nem mappa
        assertThrows(InvalidRequestException.class, () -> service.install(new ByteArrayInputStream(zip(e))));
    }

    @Test
    void install_libraryJsonMustMatchTheFolderName() {
        Map<String, byte[]> e = memoryGamePackage(1);
        e.put("H5P.MemoryGame-1.3/library.json", libraryJson("H5P.Evil", 1, 3, 0, true, null));
        assertThrows(InvalidRequestException.class, () -> service.install(new ByteArrayInputStream(zip(e))));
    }

    @Test
    void install_pathTraversalAndOddNamesAreNeverWritten() throws Exception {
        Map<String, byte[]> e = memoryGamePackage(1);
        e.put("H5P.MemoryGame-1.3/../../escape.js", "x".getBytes(StandardCharsets.UTF_8));
        e.put("../outside-1.0/x.js", "x".getBytes(StandardCharsets.UTF_8));
        service.install(new ByteArrayInputStream(zip(e)));
        assertThat(files()).noneMatch(f -> f.contains("escape") || f.contains("outside"));
        assertThat(Files.exists(root.resolve("escape.js"))).isFalse();
        assertThat(H5PLibraryService.isSafeLibraryFile("a/../b.js")).isFalse();
        assertThat(H5PLibraryService.isSafeLibraryFile("styles/x.css")).isTrue();
        assertThat(H5PLibraryService.isSafeLibraryFile("x.php")).isFalse();
    }

    @Test
    void install_packageWithoutLibraries_isRejected() {
        Map<String, byte[]> e = new LinkedHashMap<>();
        e.put("h5p.json", "{}".getBytes(StandardCharsets.UTF_8));
        e.put("content/content.json", "{}".getBytes(StandardCharsets.UTF_8));
        assertThrows(InvalidRequestException.class, () -> service.install(new ByteArrayInputStream(zip(e))));
    }

    @Test
    void requirePlayable_needsEnabledRunnableMainLibrary_andAllTransitiveDependencies() throws Exception {
        service.install(new ByteArrayInputStream(zip(memoryGamePackage(1))));
        H5PLibrary game = H5PLibrary.builder().machineName("H5P.MemoryGame").majorVersion(1).minorVersion(3).runnable(true).enabled(false).build();
        when(libraryRepository.findByMachineNameAndMajorVersionAndMinorVersion("H5P.MemoryGame", 1, 3)).thenReturn(Optional.of(game));
        var h5pJson = om.readTree("{\"preloadedDependencies\":[{\"machineName\":\"H5P.MemoryGame\",\"majorVersion\":1,\"minorVersion\":3},"
                + "{\"machineName\":\"H5PEditor.ColorSelector\",\"majorVersion\":1,\"minorVersion\":3}]}");

        // kikapcsolva
        assertThrows(InvalidRequestException.class, () -> service.requirePlayable("H5P.MemoryGame", 1, 3, h5pJson));
        game.setEnabled(true);
        service.requirePlayable("H5P.MemoryGame", 1, 3, h5pJson);

        // a fő library függősége (Timer) hiányzik
        Files.walk(root.resolve("libraries/H5P.Timer-0.4")).sorted(java.util.Comparator.reverseOrder()).forEach(p -> p.toFile().delete());
        InvalidRequestException missing = assertThrows(InvalidRequestException.class, () -> service.requirePlayable("H5P.MemoryGame", 1, 3, h5pJson));
        assertThat(missing.getMessage()).contains("H5P.Timer-0.4");

        // nem telepített fő library
        assertThrows(InvalidRequestException.class, () -> service.requirePlayable("H5P.Other", 1, 0, h5pJson));
    }

    @Test
    void setEnabled_onlyForRunnableLibraries() {
        H5PLibrary timer = H5PLibrary.builder().id(UUID.randomUUID()).machineName("H5P.Timer").runnable(false).build();
        when(libraryRepository.findById(timer.getId())).thenReturn(Optional.of(timer));
        assertThrows(InvalidRequestException.class, () -> service.setEnabled(timer.getId(), true));
    }
}
