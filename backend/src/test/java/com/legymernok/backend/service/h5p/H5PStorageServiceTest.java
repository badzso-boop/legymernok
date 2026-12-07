package com.legymernok.backend.service.h5p;

import com.legymernok.backend.exception.InvalidRequestException;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

import java.io.ByteArrayInputStream;
import java.io.InputStream;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;
import static org.junit.jupiter.api.Assertions.assertThrows;

class H5PStorageServiceTest {

    @TempDir
    Path root;

    private static InputStream bytes(int... values) {
        byte[] data = new byte[values.length];
        for (int i = 0; i < values.length; i++) data[i] = (byte) values[i];
        return new ByteArrayInputStream(data);
    }

    @Test
    void sink_writesFilesThatCanBeListedAndRead() throws Exception {
        H5PStorageService storage = new H5PStorageService(root.toString());
        UUID key = UUID.randomUUID();
        H5PPackageService.MediaSink sink = storage.sinkFor(key);

        sink.write("images/a.png", bytes(1, 2), 100);
        sink.write("audio/b.mp3", bytes(3), 100);

        assertThat(storage.listContentFiles(key)).containsExactly("audio/b.mp3", "images/a.png");
        try (InputStream in = storage.openContentFile(key, "images/a.png")) {
            assertThat(in.readAllBytes()).containsExactly(1, 2);
        }
    }

    @Test
    void sink_rejectsFileOverLimit() {
        H5PStorageService storage = new H5PStorageService(root.toString());
        H5PPackageService.MediaSink sink = storage.sinkFor(UUID.randomUUID());

        assertThrows(InvalidRequestException.class, () -> sink.write("a.png", bytes(1, 2, 3), 2));
    }

    @Test
    void sink_rejectsFileVsDirectoryNameClash() {
        H5PStorageService storage = new H5PStorageService(root.toString());
        H5PPackageService.MediaSink sink = storage.sinkFor(UUID.randomUUID());
        sink.write("a.png", bytes(1), 10);

        assertThrows(InvalidRequestException.class, () -> sink.write("a.png/b.png", bytes(1), 10));
    }

    @Test
    void sink_rejectsPathEscapingContentDir() {
        H5PStorageService storage = new H5PStorageService(root.toString());
        H5PPackageService.MediaSink sink = storage.sinkFor(UUID.randomUUID());

        assertThrows(IllegalArgumentException.class, () -> sink.write("../../escape.png", bytes(1), 10));
        assertThat(Files.exists(root.resolve("escape.png"))).isFalse();
    }

    @Test
    void deleteContent_removesDirectoryAndIsIdempotent() {
        H5PStorageService storage = new H5PStorageService(root.toString());
        UUID key = UUID.randomUUID();
        storage.sinkFor(key).write("a.png", bytes(1), 10);

        storage.deleteContent(key);
        storage.deleteContent(key);

        assertThat(storage.listContentFiles(key)).isEmpty();
        assertThat(Files.exists(storage.contentDir(key))).isFalse();
    }
}
