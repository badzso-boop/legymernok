package com.legymernok.backend.service.mission;

import javax.crypto.Mac;
import javax.crypto.spec.SecretKeySpec;
import java.nio.charset.StandardCharsets;
import java.security.GeneralSecurityException;
import java.security.MessageDigest;
import java.util.HexFormat;

/**
 * A CI-verifikációs callback titkai (#65). Egyetlen Gitea-repó sem kapja a globális {@code MISSION_VERIFICATION_SECRET}-et,
 * csak egy repónévből származtatott titkot ({@code HMAC-SHA256(globális, repónév)}): a misszió template repója a
 * misszió UUID-jából, egy kadét munkarepója a {@code cadet-<user>-<missionId>} névből. Aki egy repó workflowját
 * szerkesztheti, az ki tudja nyerni a repó titkát — de azzal csak a SAJÁT repója nevében jelenthet eredményt.
 * A globális titok így csak HMAC-kulcs a backendben; rotálása után a repókat újra kell kulcsolni
 * ({@link VerificationSecretRekeyService}).
 */
public final class VerificationSecrets {

    private VerificationSecrets() {
    }

    /** Egy repó (template vagy kadét) titka. */
    public static String forRepository(String globalSecret, String repositoryName) {
        try {
            Mac mac = Mac.getInstance("HmacSHA256");
            mac.init(new SecretKeySpec(globalSecret.getBytes(StandardCharsets.UTF_8), "HmacSHA256"));
            return HexFormat.of().formatHex(mac.doFinal(repositoryName.getBytes(StandardCharsets.UTF_8)));
        } catch (GeneralSecurityException e) {
            throw new IllegalStateException("HmacSHA256 not available", e);
        }
    }

    /** Időzítés-független összehasonlítás. */
    public static boolean matches(String expected, String given) {
        return given != null && MessageDigest.isEqual(
                expected.getBytes(StandardCharsets.UTF_8), given.getBytes(StandardCharsets.UTF_8));
    }
}
