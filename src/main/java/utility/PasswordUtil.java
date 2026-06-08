package utility;

import java.security.MessageDigest;
import java.security.NoSuchAlgorithmException;
import java.security.SecureRandom;
import java.util.Base64;

/**
 * Utility class for secure password hashing and verification.
 *
 * Security Features:
 * - SHA-256 hashing algorithm (cryptographically secure)
 * - Random salt (16 bytes) per password to prevent rainbow table attacks
 * - Constant-time comparison to prevent timing attacks
 * - Base64 encoding for database storage
 *
 * How It Works:
 * 1. When storing: plaintext → random salt generated → SHA-256(salt + password)
 *    → stored as "base64(salt):base64(hash)"
 * 2. When verifying: extract salt from stored hash → SHA-256(salt + plaintext)
 *    → compare with constant-time function
 *
 * This prevents:
 * - Plain-text password exposure if database is compromised
 * - Rainbow table attacks (each password has unique salt)
 * - Timing attacks (constant-time comparison)
 *
 * Usage:
 *   // Store password:
 *   String hash = PasswordUtil.hashPassword("myPassword123");
 *   // Save hash to database
 *
 *   // Verify password:
 *   boolean matches = PasswordUtil.verifyPassword("myPassword123", storedHash);
 */
public class PasswordUtil {

    /**
     * The hashing algorithm used for password security.
     * SHA-256 provides strong cryptographic hashing.
     */
    private static final String ALGORITHM = "SHA-256";
    
    /**
     * Length of the random salt in bytes.
     * 16 bytes (128 bits) provides strong protection against brute-force attacks.
     */
    private static final int SALT_LENGTH = 16;

    /**
     * Hashes a plaintext password with a randomly generated salt.
     *
     * Security Process:
     * 1. Generates 16 bytes of random salt using SecureRandom
     * 2. Combines salt with password
     * 3. Applies SHA-256 hash function
     * 4. Returns result as "base64(salt):base64(hash)" for storage
     *
     * Each call generates a new random salt, ensuring different hashes
     * even for the same password.
     *
     * @param plainPassword the plaintext password to hash (should not be null)
     * @return salted and hashed password as "base64Salt:base64Hash" suitable for database storage
     * @throws RuntimeException if SHA-256 algorithm is not available (rare/indicates system issue)
     */
    public static String hashPassword(String plainPassword) {
        try {
            // Generate random salt for this password
            byte[] salt = generateSalt();
            
            // Hash the password with the salt
            byte[] hashedPassword = hashWithSalt(plainPassword, salt);
            
            // Encode both salt and hash to Base64 for database storage
            String saltBase64 = Base64.getEncoder().encodeToString(salt);
            String hashBase64 = Base64.getEncoder().encodeToString(hashedPassword);
            
            // Return in format: "base64Salt:base64Hash"
            return saltBase64 + ":" + hashBase64;
        } catch (NoSuchAlgorithmException exception) {
            throw new RuntimeException("SHA-256 algorithm not available", exception);
        }
    }
      
    /**
     * Verifies that a plaintext password matches a previously hashed password.
     *
     * Verification Process:
     * 1. Extracts the salt and hash from the stored string
     * 2. Applies SHA-256 to plaintext with extracted salt
     * 3. Compares computed hash with stored hash using constant-time comparison
     *
     * Uses constantTimeEquals() instead of == to prevent timing attacks
     * (an attacker cannot infer the password by measuring response time).
     *
     * @param plainPassword the plaintext password to verify
     * @param storedHash the stored hash in format "base64Salt:base64Hash" from database
     * @return true if password matches the stored hash, false otherwise
     */
    public static boolean verifyPassword(String plainPassword, String storedHash) {
        try {
            // Split stored hash into salt and hash components
            String[] parts = storedHash.split(":");
            if (parts.length != 2) {
                // Invalid stored hash format
                return false;
            }
            
            // Decode Base64 encoded salt and hash
            byte[] salt = Base64.getDecoder().decode(parts[0]);
            byte[] storedHashBytes = Base64.getDecoder().decode(parts[1]);
            
            // Compute hash of plaintext with the extracted salt
            byte[] computedHashBytes = hashWithSalt(plainPassword, salt);
            
            // Use constant-time comparison to prevent timing attacks
            return constantTimeEquals(storedHashBytes, computedHashBytes);
        } catch (IllegalArgumentException | ArrayIndexOutOfBoundsException exception) {
            // Invalid Base64 encoding or hash format
            return false;
        } catch (NoSuchAlgorithmException exception) {
            // SHA-256 should always be available in Java, but handle it gracefully
            exception.printStackTrace();
            return false;
        }
    }

    /**
     * Generates a random salt for use in password hashing.
     *
     * Uses SecureRandom for cryptographically strong randomness.
     * Each password gets a unique salt, preventing rainbow table attacks.
     *
     * @return array of random bytes (16 bytes = 128 bits)
     */
    private static byte[] generateSalt() {
        SecureRandom random = new SecureRandom();
        byte[] salt = new byte[SALT_LENGTH];
        random.nextBytes(salt);
        return salt;
    }

    /**
     * Applies SHA-256 hash to a password combined with a salt.
     *
     * Process:
     * 1. Creates SHA-256 message digest
     * 2. Updates digest with salt bytes
     * 3. Completes hash with password bytes
     *
     * The order matters: salt is processed first to ensure proper mixing.
     *
     * @param password the plaintext password
     * @param salt the salt bytes to combine with password
     * @return the hashed result (32 bytes for SHA-256)
     * @throws NoSuchAlgorithmException if SHA-256 is not available
     */
    private static byte[] hashWithSalt(String password, byte[] salt) throws NoSuchAlgorithmException {
        MessageDigest digest = MessageDigest.getInstance(ALGORITHM);
        
        // Add salt to the digest
        digest.update(salt);
        
        // Add password and complete the hash
        return digest.digest(password.getBytes());
    }

    /**
     * Compares two byte arrays in constant time to prevent timing attacks.
     *
     * Why Constant Time Matters:
     * If we use normal comparison (a.equals(b)), an attacker could infer
     * how many bytes match by measuring response time. This method always
     * takes the same time regardless of where the difference occurs.
     *
     * @param a first array to compare
     * @param b second array to compare
     * @return true if arrays are equal in content, false otherwise
     */
    private static boolean constantTimeEquals(byte[] a, byte[] b) {
        // First check: lengths must match (revealed in constant time for this reason)
        if (a.length != b.length) {
            return false;
        }
        
        // XOR all bytes and accumulate result
        // This ensures we always check all bytes regardless of earlier differences
        int result = 0;
        for (int i = 0; i < a.length; i++) {
            result |= a[i] ^ b[i];
        }
        
        // Result is zero only if all bytes matched
        return result == 0;
    }
}
