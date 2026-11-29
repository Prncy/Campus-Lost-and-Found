
package com.group10.lostandfound;

import javax.crypto.SecretKeyFactory;
import javax.crypto.spec.PBEKeySpec;
import java.security.GeneralSecurityException;
import java.security.MessageDigest;
import java.security.SecureRandom;
import java.util.Base64;

/**
 * Provides secure password hashing and verification.
 */
public final class PasswordUtil {

    private static final String ALGORITHM = "PBKDF2WithHmacSHA256";
    private static final int ITERATIONS = 210_000;
    private static final int KEY_LENGTH = 256;
    private static final int SALT_LENGTH = 16;

    private PasswordUtil() {
        // Prevents creation of PasswordUtil objects.
    }

    /**
     * Generates a cryptographically secure random salt.
     *
     * @return Base64-encoded salt
     */
    public static String generateSalt() {
        byte[] salt = new byte[SALT_LENGTH];
        new SecureRandom().nextBytes(salt);

        return Base64.getEncoder().encodeToString(salt);
    }

    /**
     * Hashes a password using the supplied salt.
     *
     * @param password plain-text password
     * @param encodedSalt Base64-encoded salt
     * @return Base64-encoded password hash
     */
    public static String hashPassword(char[] password, String encodedSalt) {

        if (password == null || password.length == 0) {
            throw new IllegalArgumentException("Password cannot be empty.");
        }

        byte[] salt = decodeSalt(encodedSalt);

        byte[] hash = deriveHash(password, salt);

        return Base64.getEncoder().encodeToString(hash);
    }

    /**
     * Checks whether a password matches its stored salt and hash.
     *
     * @param password password entered during login
     * @param encodedSalt stored Base64-encoded salt
     * @param storedHash stored Base64-encoded password hash
     * @return true if the password matches
     */
    public static boolean verifyPassword(
            char[] password, String encodedSalt, String storedHash) {

        if (password == null || encodedSalt == null || storedHash == null) {
            return false;
        }

        try {
            byte[] salt = decodeSalt(encodedSalt);
            byte[] expectedHash = Base64.getDecoder().decode(storedHash);

            if (expectedHash.length != KEY_LENGTH / 8) {
                return false;
            }

            byte[] actualHash = deriveHash(password, salt);

            return MessageDigest.isEqual(expectedHash, actualHash);

        } catch (IllegalArgumentException e) {
            return false;
        }
    }

    private static byte[] decodeSalt(String encodedSalt) {

        if (encodedSalt == null) {
            throw new IllegalArgumentException("Salt cannot be null.");
        }

        byte[] salt = Base64.getDecoder().decode(encodedSalt);

        if (salt.length != SALT_LENGTH) {
            throw new IllegalArgumentException("Invalid salt length.");
        }

        return salt;
    }

    private static byte[] deriveHash(char[] password, byte[] salt) {

        PBEKeySpec specification =
                new PBEKeySpec(password, salt, ITERATIONS, KEY_LENGTH);

        try {
            SecretKeyFactory factory =
                    SecretKeyFactory.getInstance(ALGORITHM);

            return factory.generateSecret(specification).getEncoded();

        } catch (GeneralSecurityException e) {
            throw new IllegalStateException(
                    "Password hashing is unavailable.", e);

        } finally {
            specification.clearPassword();
        }
    }
}
