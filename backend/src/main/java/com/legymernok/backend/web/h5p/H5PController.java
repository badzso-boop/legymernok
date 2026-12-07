package com.legymernok.backend.web.h5p;

import com.legymernok.backend.dto.h5p.H5PContentResponse;
import com.legymernok.backend.dto.h5p.SaveH5PContentRequest;
import com.legymernok.backend.exception.InvalidRequestException;
import com.legymernok.backend.service.h5p.H5PContentService;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.http.ContentDisposition;
import org.springframework.http.HttpHeaders;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.multipart.MultipartFile;
import org.springframework.web.servlet.mvc.method.annotation.StreamingResponseBody;

import java.io.IOException;
import java.io.InputStream;
import java.util.UUID;

/**
 * H5P-missziók tartalma. Az egész {@code /api/h5p/**} a {@code h5p_missions} feature flag mögött van
 * ({@code H5PFeatureGateConfig}); az owner/any ellenőrzést a service végzi.
 */
@RestController
@RequestMapping("/api/h5p/missions/{missionId}")
@RequiredArgsConstructor
public class H5PController {

    private final H5PContentService contentService;

    @PostMapping(value = "/import", consumes = MediaType.MULTIPART_FORM_DATA_VALUE)
    @PreAuthorize("hasAuthority('h5p:import')")
    public ResponseEntity<H5PContentResponse> importPackage(@PathVariable UUID missionId,
                                                            @RequestParam("file") MultipartFile file) {
        if (file.isEmpty()) {
            throw new InvalidRequestException("Üres fájl.");
        }
        try (InputStream in = file.getInputStream()) {
            return ResponseEntity.ok(contentService.importPackage(missionId, in));
        } catch (IOException e) {
            throw new InvalidRequestException("A feltöltött fájl nem olvasható.");
        }
    }

    @GetMapping("/export")
    @PreAuthorize("hasAuthority('h5p:export')")
    public ResponseEntity<StreamingResponseBody> exportPackage(@PathVariable UUID missionId) {
        H5PContentService.ExportedPackage exported = contentService.exportPackage(missionId);
        StreamingResponseBody body = out -> exported.writer().writeTo(out);
        return ResponseEntity.ok()
                .contentType(MediaType.parseMediaType("application/zip"))
                .header(HttpHeaders.CONTENT_DISPOSITION,
                        ContentDisposition.attachment().filename(exported.filename()).build().toString())
                .body(body);
    }

    @GetMapping("/content")
    @PreAuthorize("hasAnyAuthority('h5p:edit', 'h5p:edit_any')")
    public ResponseEntity<H5PContentResponse> getForEditor(@PathVariable UUID missionId) {
        return ResponseEntity.ok(contentService.getForEditor(missionId));
    }

    @PutMapping("/content")
    @PreAuthorize("hasAnyAuthority('h5p:edit', 'h5p:edit_any')")
    public ResponseEntity<H5PContentResponse> saveContent(@PathVariable UUID missionId,
                                                          @Valid @RequestBody SaveH5PContentRequest request) {
        return ResponseEntity.ok(contentService.saveContent(missionId, request));
    }
}
