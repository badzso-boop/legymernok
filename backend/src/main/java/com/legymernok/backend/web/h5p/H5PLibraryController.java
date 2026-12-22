package com.legymernok.backend.web.h5p;

import com.legymernok.backend.dto.h5p.H5PLibraryResponse;
import com.legymernok.backend.dto.h5p.UpdateH5PLibraryRequest;
import com.legymernok.backend.exception.InvalidRequestException;
import com.legymernok.backend.model.h5p.H5PLibrary;
import com.legymernok.backend.service.h5p.H5PLibraryService;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.multipart.MultipartFile;

import java.io.IOException;
import java.io.InputStream;
import java.util.List;
import java.util.UUID;

/**
 * Hivatalos H5P-library-k kezelése (plans/h5p_fejlesztesi_terv.md PR 6). A telepítés futtatható kódot hoz be,
 * ezért minden végpont {@code h5p:manage_libraries} jogot kér; a {@code /api/h5p/**} a {@code h5p_missions}
 * feature flag mögött van.
 */
@RestController
@RequestMapping("/api/h5p/libraries")
@RequiredArgsConstructor
public class H5PLibraryController {

    private final H5PLibraryService libraryService;

    @GetMapping
    @PreAuthorize("hasAuthority('h5p:manage_libraries')")
    public ResponseEntity<List<H5PLibraryResponse>> list() {
        return ResponseEntity.ok(libraryService.list().stream().map(l -> toResponse(l, null)).toList());
    }

    /** Egy {@code .h5p} csomag library-mappáinak telepítése (a tartalma nem kerül sehova). */
    @PostMapping(consumes = MediaType.MULTIPART_FORM_DATA_VALUE)
    @PreAuthorize("hasAuthority('h5p:manage_libraries')")
    public ResponseEntity<List<H5PLibraryResponse>> install(@RequestParam("file") MultipartFile file) {
        if (file.isEmpty()) {
            throw new InvalidRequestException("Üres fájl.");
        }
        try (InputStream in = file.getInputStream()) {
            return ResponseEntity.ok(libraryService.install(in).stream()
                    .map(r -> toResponse(r.library(), r.action().name())).toList());
        } catch (IOException e) {
            throw new InvalidRequestException("A feltöltött fájl nem olvasható.");
        }
    }

    @PatchMapping("/{id}")
    @PreAuthorize("hasAuthority('h5p:manage_libraries')")
    public ResponseEntity<H5PLibraryResponse> update(@PathVariable UUID id, @Valid @RequestBody UpdateH5PLibraryRequest request) {
        return ResponseEntity.ok(toResponse(libraryService.setEnabled(id, request.getEnabled()), null));
    }

    private static H5PLibraryResponse toResponse(H5PLibrary l, String action) {
        return H5PLibraryResponse.builder()
                .id(l.getId())
                .machineName(l.getMachineName())
                .majorVersion(l.getMajorVersion())
                .minorVersion(l.getMinorVersion())
                .patchVersion(l.getPatchVersion())
                .title(l.getTitle())
                .runnable(l.isRunnable())
                .enabled(l.isEnabled())
                .updatedAt(l.getUpdatedAt())
                .action(action)
                .build();
    }
}
