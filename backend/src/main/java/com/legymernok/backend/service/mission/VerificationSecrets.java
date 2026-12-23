package com.legymernok.backend.service.mission;

import javax.crypto.Mac;
import javax.crypto.spec.SecretKeySpec;
import java.nio.charset.StandardCharsets;
import java.security.GeneralSecurityException;
import java.security.MessageDigest;
import java.util.HexFormat;

/**
 * A CI-verifikációs callback titkai (#65). A misszió saját (admin-owned) template repója a globális
 * {@code MISSION_VERIFICATION_SECRET}-et kapja; egy kadét munkarepója viszont csak egy repónévből származtatott
 * titkot ({@code HMAC-SHA256(globális, repónév)}). A kadét a saját CI-jában látja a repója titkát (a workflowt ő is
 * szerkesztheti) — így azzal sem a misszió template-futásának, sem más kadét nevében nem tud eredményt beküldeni.
 */
public final class VerificationSecrets {

    private VerificationSecrets() {
    }

    /** Egy kadét-repó titka. */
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
