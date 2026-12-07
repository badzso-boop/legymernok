package com.legymernok.backend.web.h5p;

import com.legymernok.backend.dto.h5p.H5PAttemptResponse;
import com.legymernok.backend.dto.h5p.H5PPlayResponse;
import com.legymernok.backend.dto.h5p.SubmitH5PAttemptRequest;
import com.legymernok.backend.dto.h5p.H5PStepRequest;
import com.fasterxml.jackson.databind.JsonNode;
import com.legymernok.backend.service.h5p.H5PPlayService;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.servlet.mvc.method.annotation.StreamingResponseBody;

import java.io.InputStream;
import java.util.UUID;

/** H5P-missziók lejátszása (kadét-oldal). A {@code h5p_missions} flag mögött. */
@RestController
@RequestMapping("/api/h5p/missions/{missionId}")
@RequiredArgsConstructor
public class H5PPlayController {

    private final H5PPlayService playService;

    @GetMapping("/play")
    @PreAuthorize("hasAuthority('mission:read')")
    public ResponseEntity<H5PPlayResponse> getPlay(@PathVariable UUID missionId) {
        return ResponseEntity.ok(playService.getPlay(missionId));
    }

    @PostMapping("/attempts")
    @PreAuthorize("hasAuthority('mission:start')")
    public ResponseEntity<H5PAttemptResponse> submit(@PathVariable UUID missionId,
                                                     @Valid @RequestBody SubmitH5PAttemptRequest request) {
        return ResponseEntity.ok(playService.submit(missionId, request.getAnswers()));
    }

    @PostMapping("/steps")
    @PreAuthorize("hasAuthority('mission:start')")
    public ResponseEntity<JsonNode> step(@PathVariable UUID missionId, @Valid @RequestBody H5PStepRequest request) {
        return ResponseEntity.ok(playService.step(missionId, request.getStep()));
    }

    /**
     * A tartalom médiafájljai (kép, hang, videó). {@code nosniff} + {@code sandbox} CSP: a fájl
     * közvetlenül megnyitva se futtathasson szkriptet a mi originünkön.
     */
    @GetMapping("/media")
    @PreAuthorize("hasAuthority('mission:read')")
    public ResponseEntity<StreamingResponseBody> media(@PathVariable UUID missionId, @RequestParam("path") String path) {
        H5PPlayService.MediaFile media = playService.openMedia(missionId, path);
        StreamingResponseBody body = out -> {
            try (InputStream in = media.stream()) {
                in.transferTo(out);
            }
        };
        return ResponseEntity.ok()
                .contentType(MediaType.parseMediaType(media.contentType()))
                .header("X-Content-Type-Options", "nosniff")
                .header("Content-Security-Policy", "sandbox; default-src 'none'")
                .header("Cache-Control", "private, max-age=3600")
                .body(body);
    }
}
