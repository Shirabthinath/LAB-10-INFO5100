package proof.util;

import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.security.NoSuchAlgorithmException;

/**
 * Turns a plain password into the SHA-256 hex string stored in users.password_hash.
 * The database never stores the real password, only this hash.
 */
public final class PasswordHasher {

    private PasswordHasher() {
        // utility class, no instances
    }

    public static String sha256(String plainText) {
        if (plainText == null) {
            throw new IllegalArgumentException("Password must not be null");
        }
        try {
            MessageDigest digest = MessageDigest.getInstance("SHA-256");
            byte[] bytes = digest.digest(plainText.getBytes(StandardCharsets.UTF_8));
            StringBuilder hex = new StringBuilder(bytes.length * 2);
            for (byte b : bytes) {
                hex.append(String.format("%02x", b)); // two hex digits per byte, lower case
            }
            return hex.toString();
        } catch (NoSuchAlgorithmException e) {
            // SHA-256 is required to exist in every Java installation
            throw new IllegalStateException("SHA-256 is not available", e);
        }
    }
}
