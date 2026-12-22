package com.legymernok.backend.service.h5p;

import com.legymernok.backend.exception.InvalidRequestException;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;

import java.io.IOException;
import java.io.InputStream;
import java.io.OutputStream;
import java.io.UncheckedIOException;
import java.nio.file.FileAlreadyExistsException;
import java.nio.file.Files;
import java.nio.file.NotDirectoryException;
import java.nio.file.Path;
import java.nio.file.StandardOpenOption;
import java.util.Comparator;
import java.util.List;
import java.util.UUID;
import java.util.stream.Stream;

/**
 * A H5P-tartalmak médiafájljai: {@code <h5p.storage.path>/content/<storageKey>/<relatív útvonal>}.
 *
 * <p>Minden import ÚJ {@code storageKey}-be ír, és csak a DB-commit után törlődik a régi mappa
 * (ld. {@code H5PContentService}) — így egy visszagörgetett tranzakció sosem hagy a DB-hez nem
 * illő fájlokat, és olvasás közben sem tűnnek el a fájlok. A relatív útvonalakat a
 * {@link H5PPackageService} validálja; itt csak a mappán belül maradást ellenőrizzük újra.
 */
@Service
@Slf4j
public class H5PStorageService {

    private final Path root;

    public H5PStorageService(@Value("${h5p.storage.path:/data/h5p}") String rootPath) {
        this.root = Path.of(rootPath).toAbsolutePath().normalize();
    }

    /** Egy (még nem létező) tároló mappába író {@link H5PPackageService.MediaSink}. */
    public H5PPackageService.MediaSink sinkFor(UUID storageKey) {
        Path dir = contentDir(storageKey);
        return (relativePath, in, maxBytes) -> {
            Path dest = resolveInside(dir, relativePath);
            try {
                Files.createDirectories(dest.getParent());
                try (OutputStream out = Files.newOutputStream(dest, StandardOpenOption.CREATE_NEW)) {
                    return copyLimited(in, out, maxBytes);
                }
            } catch (FileAlreadyExistsException | NotDirectoryException e) {
                throw new InvalidRequestException("Ütköző fájlnevek a H5P-csomagban.");
            } catch (IOException e) {
                throw new UncheckedIOException("Failed to store H5P content file", e);
            }
        };
    }

    public List<String> listContentFiles(UUID storageKey) {
        Path dir = contentDir(storageKey);
        if (!Files.isDirectory(dir)) {
            return List.of();
        }
        try (Stream<Path> paths = Files.walk(dir)) {
            return paths.filter(Files::isRegularFile)
                    .map(path -> dir.relativize(path).toString().replace('\\', '/'))
                    .sorted()
                    .toList();
        } catch (IOException e) {
            throw new UncheckedIOException("Failed to list H5P content files", e);
        }
    }

    public InputStream openContentFile(UUID storageKey, String relativePath) throws IOException {
        Path file = resolveInside(contentDir(storageKey), relativePath);
        if (!Files.isRegularFile(file)) {
            throw new java.nio.file.NoSuchFileException(relativePath);
        }
        return Files.newInputStream(file);
    }

    /** Best effort: a hiba csak logolódik. */
    public void deleteContent(UUID storageKey) {
        Path dir = contentDir(storageKey);
        try {
            if (!Files.exists(dir)) {
                return;
            }
            try (Stream<Path> paths = Files.walk(dir)) {
                for (Path path : paths.sorted(Comparator.reverseOrder()).toList()) {
                    Files.delete(path);
                }
            }
        } catch (IOException e) {
            log.warn("Failed to delete H5P content directory {}: {}", dir, e.getMessage());
        }
    }

    Path contentDir(UUID storageKey) {
        return root.resolve("content").resolve(storageKey.toString());
    }

    // ── Telepített hivatalos library-k: <root>/libraries/<Név-fő.mellék>/ (V15, H5PLibraryService) ──

    /** Új, üres staging-mappa a library-telepítéshez (a végleges helyére {@link #installLibrary} viszi). */
    public Path createLibraryStaging() {
        try {
            Path staging = root.resolve("libraries-staging").resolve(UUID.randomUUID().toString());
            Files.createDirectories(staging);
            return staging;
        } catch (IOException e) {
            throw new UncheckedIOException("Failed to create H5P library staging directory", e);
        }
    }

    /** Egy staging-beli fájl írása, a megadott mappán belül maradva; legfeljebb {@code maxBytes}. */
    public long writeStaged(Path staging, String relativePath, InputStream in, long maxBytes) {
        Path dest = resolveInside(staging, relativePath);
        try {
            Files.createDirectories(dest.getParent());
            try (OutputStream out = Files.newOutputStream(dest, StandardOpenOption.CREATE_NEW)) {
                return copyLimited(in, out, maxBytes);
            }
        } catch (FileAlreadyExistsException | NotDirectoryException e) {
            throw new InvalidRequestException("Ütköző fájlnevek a H5P-csomagban.");
        } catch (IOException e) {
            throw new UncheckedIOException("Failed to stage H5P library file", e);
        }
    }

    /** Egy staging-beli fájl beolvasása (pl. {@code library.json}), legfeljebb {@code maxBytes}. */
    public java.util.Optional<byte[]> readStagedFile(Path staging, String relativePath, long maxBytes) {
        Path file = resolveInside(staging, relativePath);
        try {
            if (!Files.isRegularFile(file)) return java.util.Optional.empty();
            if (Files.size(file) > maxBytes) throw new InvalidRequestException("Túl nagy fájl: " + relativePath);
            return java.util.Optional.of(Files.readAllBytes(file));
        } catch (IOException e) {
            throw new UncheckedIOException("Failed to read staged H5P file", e);
        }
    }

    /** A staging egy library-mappáját a végleges helyére teszi (a régi, azonos fő.mellék verziót lecseréli). */
    public void installLibrary(Path stagedFolder, String folderName) {
        Path target = resolveInside(root.resolve("libraries"), folderName);
        try {
            Files.createDirectories(target.getParent());
            Path old = null;
            if (Files.exists(target)) {
                old = target.resolveSibling(folderName + ".old-" + UUID.randomUUID());
                Files.move(target, old);
            }
            Files.move(stagedFolder, target);
            if (old != null) {
                deleteRecursively(old);
            }
        } catch (IOException e) {
            throw new UncheckedIOException("Failed to install H5P library " + folderName, e);
        }
    }

    /** Egy telepített library {@code library.json}-ja (függőség-ellenőrzéshez), ha van. */
    public java.util.Optional<byte[]> readLibraryJson(String folderName) {
        Path file = resolveInside(root.resolve("libraries"), folderName + "/library.json");
        try {
            return Files.isRegularFile(file) ? java.util.Optional.of(Files.readAllBytes(file)) : java.util.Optional.empty();
        } catch (IOException e) {
            throw new UncheckedIOException("Failed to read library.json of " + folderName, e);
        }
    }

    /** Best effort: a hiba csak logolódik. */
    public void deleteRecursively(Path dir) {
        try {
            if (!Files.exists(dir)) {
                return;
            }
            try (Stream<Path> paths = Files.walk(dir)) {
                for (Path path : paths.sorted(Comparator.reverseOrder()).toList()) {
                    Files.delete(path);
                }
            }
        } catch (IOException e) {
            log.warn("Failed to delete H5P directory {}: {}", dir, e.getMessage());
        }
    }

    private static Path resolveInside(Path base, String relativePath) {
        Path resolved = base.resolve(relativePath).normalize();
        if (!resolved.startsWith(base) || resolved.equals(base)) {
            throw new IllegalArgumentException("Path escapes content directory");
        }
        return resolved;
    }

    private static long copyLimited(InputStream in, OutputStream out, long maxBytes) throws IOException {
        byte[] buffer = new byte[8192];
        long written = 0;
        int n;
        while ((n = in.read(buffer)) != -1) {
            written += n;
            if (written > maxBytes) {
                throw new InvalidRequestException("A H5P-csomag kicsomagolt mérete túl nagy.");
            }
            out.write(buffer, 0, n);
        }
        return written;
    }
}
