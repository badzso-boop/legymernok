package com.legymernok.backend.service.h5p;

import org.springframework.stereotype.Component;

import java.util.Map;
import java.util.Optional;

/**
 * A natívan (saját lejátszóval és szerkesztővel) támogatott H5P-típusok listája.
 * Gépnév → az a library-verzió, amire a saját megvalósítás készül (ezt írjuk a generált
 * {@code h5p.json}-ba). Importnál a fő verziónak kell egyeznie; a minor verzió eltérhet,
 * mert a H5P a fő verzión belül visszafelé kompatibilis tartalmat ígér.
 *
 * <p>Forrás: {@code docs/reference/h5p/content-types/<repo>/library.json}
 * (plans/h5p_fejlesztesi_terv.md, D-28). A lejátszók a PR 2–5-ben készülnek.
 */
@Component
public class H5PNativeTypeRegistry {

    public record LibraryVersion(int major, int minor) {}

    private static final Map<String, LibraryVersion> NATIVE_TYPES = Map.of(
            "H5P.MultiChoice", new LibraryVersion(1, 16),
            "H5P.TrueFalse", new LibraryVersion(1, 8),
            "H5P.SingleChoiceSet", new LibraryVersion(1, 11),
            "H5P.Blanks", new LibraryVersion(1, 14),
            "H5P.DragText", new LibraryVersion(1, 10),
            "H5P.QuestionSet", new LibraryVersion(1, 21),
            "H5P.BranchingScenario", new LibraryVersion(1, 11)
    );

    public boolean isSupported(String machineName, int majorVersion) {
        LibraryVersion version = NATIVE_TYPES.get(machineName);
        return version != null && version.major() == majorVersion;
    }

    public Optional<LibraryVersion> getVersion(String machineName) {
        return Optional.ofNullable(NATIVE_TYPES.get(machineName));
    }
}
