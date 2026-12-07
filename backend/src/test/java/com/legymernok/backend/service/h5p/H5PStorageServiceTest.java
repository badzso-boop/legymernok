package com.legymernok.backend.service.h5p;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

import java.nio.file.Files;
import java.nio.file.Path;
import java.util.Map;
import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;
import static org.junit.jupiter.api.Assertions.assertThrows;

class H5PStorageServiceTest {

    @TempDir
    Path root;

    @Test
    void replaceContentFiles_replacesPreviousFilesCompletely() {
        H5PStorageService storage = new H5PStorageService(root.toString());
        UUID id = UUID.randomUUID();

        storage.replaceContentFiles(id, Map.of("images/old.png", new byte[]{1}));
        storage.replaceContentFiles(id, Map.of("images/new.png", new byte[]{2}, "audio/a.mp3", new byte[]{3}));

        assertThat(storage.listContentFiles(id)).containsExactly("audio/a.mp3", "images/new.png");
        assertThat(storage.readContentFiles(id).get("images/new.png")).containsExactly(2);
    }

    @Test
    void replaceContentFiles_pathEscapingContentDir_isRejectedAndLeavesNoTempFiles() throws Exception {
        H5PStorageService storage = new H5PStorageService(root.toString());
        UUID id = UUID.randomUUID();

        assertThrows(IllegalArgumentException.class,
                () -> storage.replaceContentFiles(id, Map.of("../../escape.png", new byte[]{1})));
        assertThat(Files.exists(root.resolve("escape.png"))).isFalse();
        assertThat(Files.exists(root.resolve("tmp")) ? Files.list(root.resolve("tmp")).count() : 0).isZero();
    }

    @Test
    void deleteContent_removesDirectoryAndIsIdempotent() {
        H5PStorageService storage = new H5PStorageService(root.toString());
        UUID id = UUID.randomUUID();
        storage.replaceContentFiles(id, Map.of("a.png", new byte[]{1}));

        storage.deleteContent(id);
        storage.deleteContent(id);

        assertThat(storage.listContentFiles(id)).isEmpty();
        assertThat(Files.exists(storage.contentDir(id))).isFalse();
    }
}
