package com.legymernok.backend.service.h5p;

import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;

import java.io.IOException;
import java.io.UncheckedIOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.StandardCopyOption;
import java.util.Comparator;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import java.util.stream.Stream;

/**
 * A H5P-tartalmak médiafájljai a {@code h5p.storage.path} alatt, tartalmanként külön mappában:
 * {@code <root>/content/<contentId>/<relatív útvonal>}. A relatív útvonalakat a hívó
 * ({@link H5PPackageService}) már validálta; itt csak azt ellenőrizzük még egyszer, hogy a
 * feloldott útvonal a tartalom mappáján belül marad.
 */
@Service
@Slf4j
public class H5PStorageService {

    private final Path root;

    public H5PStorageService(@Value("${h5p.storage.path:/data/h5p}") String rootPath) {
        this.root = Path.of(rootPath).toAbsolutePath().normalize();
    }

    /**
     * A tartalom összes médiafájlját lecseréli: előbb egy ideiglenes mappába ír, és csak
     * siker esetén cseréli le a régit — így egy félbeszakadt import nem hagy félkész tartalmat.
     */
    public void replaceContentFiles(UUID contentId, Map<String, byte[]> files) {
        Path target = contentDir(contentId);
        Path tmp = root.resolve("tmp").resolve(contentId + "-" + UUID.randomUUID());
        try {
            Files.createDirectories(tmp);
            for (Map.Entry<String, byte[]> file : files.entrySet()) {
                Path dest = resolveInside(tmp, file.getKey());
                Files.createDirectories(dest.getParent());
                Files.write(dest, file.getValue());
            }
            deleteRecursively(target);
            Files.createDirectories(target.getParent());
            Files.move(tmp, target, StandardCopyOption.ATOMIC_MOVE);
        } catch (IOException e) {
            deleteQuietly(tmp);
            throw new UncheckedIOException("Failed to store H5P content files", e);
        } catch (RuntimeException e) {
            deleteQuietly(tmp);
            throw e;
        }
    }

    /** Relatív útvonal → tartalom, a tartalom mappájából (export). */
    public Map<String, byte[]> readContentFiles(UUID contentId) {
        Path dir = contentDir(contentId);
        Map<String, byte[]> files = new LinkedHashMap<>();
        if (!Files.isDirectory(dir)) {
            return files;
        }
        try (Stream<Path> paths = Files.walk(dir)) {
            for (Path path : paths.filter(Files::isRegularFile).sorted().toList()) {
                files.put(dir.relativize(path).toString().replace('\\', '/'), Files.readAllBytes(path));
            }
        } catch (IOException e) {
            throw new UncheckedIOException("Failed to read H5P content files", e);
        }
        return files;
    }

    public List<String> listContentFiles(UUID contentId) {
        Path dir = contentDir(contentId);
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

    /** Best effort: a hiba csak logolódik, a hívó (pl. misszió-törlés) ettől még lefut. */
    public void deleteContent(UUID contentId) {
        deleteQuietly(contentDir(contentId));
    }

    Path contentDir(UUID contentId) {
        return root.resolve("content").resolve(contentId.toString());
    }

    private static Path resolveInside(Path base, String relativePath) {
        Path resolved = base.resolve(relativePath).normalize();
        if (!resolved.startsWith(base)) {
            throw new IllegalArgumentException("Path escapes content directory");
        }
        return resolved;
    }

    private void deleteQuietly(Path dir) {
        try {
            deleteRecursively(dir);
        } catch (IOException e) {
            log.warn("Failed to delete H5P directory {}: {}", dir, e.getMessage());
        }
    }

    private static void deleteRecursively(Path dir) throws IOException {
        if (!Files.exists(dir)) {
            return;
        }
        try (Stream<Path> paths = Files.walk(dir)) {
            for (Path path : paths.sorted(Comparator.reverseOrder()).toList()) {
                Files.delete(path);
            }
        }
    }
}
