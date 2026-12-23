package com.kaamconnect.crypto;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;

import javax.crypto.Cipher;
import javax.crypto.Mac;
import javax.crypto.SecretKey;
import javax.crypto.spec.GCMParameterSpec;
import javax.crypto.spec.SecretKeySpec;
import java.nio.charset.StandardCharsets;
import java.security.GeneralSecurityException;
import java.security.MessageDigest;
import java.security.SecureRandom;
import java.util.Base64;
import java.util.HexFormat;

/**
 * Post-booking end-to-end encryption service using AES-256-GCM with per-booking
 * derived keys (HKDF-SHA256, RFC 5869).
 *
 * <p>Each booking gets its own 256-bit key derived from the configured master key,
 * the booking's unique code (salt), and the customer+worker participant binding (info).
 * Every encrypted field uses a fresh 96-bit random IV and Associated Authenticated Data
 * (AAD) tied to the booking code and field name, preventing ciphertext tampering or
 * cross-booking replay attacks.
 */
@Service
public class BookingCryptoService {

    private static final Logger log = LoggerFactory.getLogger(BookingCryptoService.class);
    private static final String CIPHER_TRANSFORMATION = "AES/GCM/NoPadding";
    private static final String HMAC_ALGORITHM = "HmacSHA256";
    private static final int GCM_TAG_BITS = 128;
    private static final int IV_BYTES = 12;
    private static final int KEY_BYTES = 32;
    public static final String KEY_VERSION = "v1";
    private static final String ENVELOPE_PREFIX = "enc:v1:";

    private final byte[] masterKeyBytes;
    private final SecureRandom secureRandom = new SecureRandom();

    public BookingCryptoService(@Value("${kaamconnect.crypto.master-key:}") String configuredMasterKey) {
        this.masterKeyBytes = resolveMasterKey(configuredMasterKey);
    }

    private byte[] resolveMasterKey(String configured) {
        if (configured == null || configured.isBlank()) {
            log.warn("KAAMCONNECT_MASTER_KEY is not set; using derived local development key. " +
                    "Set a 32-byte Base64 key via KAAMCONNECT_MASTER_KEY in production.");
            return sha256("kaamconnect-local-dev-key-change-in-production-v1".getBytes(StandardCharsets.UTF_8));
        }
        try {
            byte[] decoded = Base64.getDecoder().decode(configured.trim());
            if (decoded.length == KEY_BYTES) {
                return decoded;
            }
            log.info("Configured KAAMCONNECT_MASTER_KEY decoded to {} bytes; normalizing to 256-bit via SHA-256.", decoded.length);
            return sha256(configured.trim().getBytes(StandardCharsets.UTF_8));
        } catch (IllegalArgumentException ex) {
            log.info("Configured KAAMCONNECT_MASTER_KEY is a passphrase; deriving 256-bit key via SHA-256.");
            return sha256(configured.trim().getBytes(StandardCharsets.UTF_8));
        }
    }

    /**
     * Encrypts sensitive post-booking text using a per-booking HKDF-derived AES-256-GCM key.
     */
    public EncryptedPayload encrypt(String bookingCode, Long customerId, Long workerId, String fieldName, String plaintext) {
        if (plaintext == null) {
            return null;
        }
        try {
            SecretKey key = deriveBookingKey(bookingCode, customerId, workerId);
            byte[] iv = new byte[IV_BYTES];
            secureRandom.nextBytes(iv);

            Cipher cipher = Cipher.getInstance(CIPHER_TRANSFORMATION);
            cipher.init(Cipher.ENCRYPT_MODE, key, new GCMParameterSpec(GCM_TAG_BITS, iv));
            cipher.updateAAD(buildAad(bookingCode, customerId, workerId, fieldName));

            byte[] cipherBytes = cipher.doFinal(plaintext.getBytes(StandardCharsets.UTF_8));
            String ivB64 = Base64.getEncoder().encodeToString(iv);
            String cipherB64 = Base64.getEncoder().encodeToString(cipherBytes);
            String envelope = ENVELOPE_PREFIX + ivB64 + ":" + cipherB64;
            String fingerprint = computeFingerprint(bookingCode, customerId, workerId);
            return new EncryptedPayload(envelope, ivB64, fingerprint, KEY_VERSION);
        } catch (GeneralSecurityException ex) {
            throw new IllegalStateException("Failed to encrypt booking payload", ex);
        }
    }

    /**
     * Decrypts a previously encrypted envelope, verifying both GCM tag and AAD context.
     */
    public String decrypt(String bookingCode, Long customerId, Long workerId, String fieldName, String storedValue) {
        if (storedValue == null) {
            return null;
        }
        if (!storedValue.startsWith(ENVELOPE_PREFIX)) {
            // Backwards safety for legacy plaintext rows if any exist
            return storedValue;
        }
        String[] parts = storedValue.split(":", 4);
        if (parts.length != 4) {
            throw new SecurityException("Malformed encrypted booking envelope");
        }
        try {
            byte[] iv = Base64.getDecoder().decode(parts[2]);
            byte[] cipherBytes = Base64.getDecoder().decode(parts[3]);
            SecretKey key = deriveBookingKey(bookingCode, customerId, workerId);

            Cipher cipher = Cipher.getInstance(CIPHER_TRANSFORMATION);
            cipher.init(Cipher.DECRYPT_MODE, key, new GCMParameterSpec(GCM_TAG_BITS, iv));
            cipher.updateAAD(buildAad(bookingCode, customerId, workerId, fieldName));

            byte[] plainBytes = cipher.doFinal(cipherBytes);
            return new String(plainBytes, StandardCharsets.UTF_8);
        } catch (GeneralSecurityException ex) {
            throw new SecurityException("Integrity verification failed while decrypting booking data", ex);
        }
    }

    /**
     * Computes a stable, human-verifiable safety code (e.g. KC-8F2A-41C9-7D0B) for a booking's E2EE channel.
     */
    public String computeFingerprint(String bookingCode, Long customerId, Long workerId) {
        try {
            SecretKey key = deriveBookingKey(bookingCode, customerId, workerId);
            byte[] digest = sha256(("fingerprint:" + bookingCode + ":" + Base64.getEncoder().encodeToString(key.getEncoded()))
                    .getBytes(StandardCharsets.UTF_8));
            String hex = HexFormat.of().withUpperCase().formatHex(digest);
            return "KC-" + hex.substring(0, 4) + "-" + hex.substring(4, 8) + "-" + hex.substring(8, 12);
        } catch (GeneralSecurityException ex) {
            throw new IllegalStateException("Failed to compute booking fingerprint", ex);
        }
    }

    public boolean isEncrypted(String value) {
        return value != null && value.startsWith(ENVELOPE_PREFIX);
    }

    private SecretKey deriveBookingKey(String bookingCode, Long customerId, Long workerId) throws GeneralSecurityException {
        byte[] salt = ("kc-salt:" + bookingCode).getBytes(StandardCharsets.UTF_8);
        byte[] info = ("kaamconnect-booking-e2ee-v1:" + customerId + ":" + workerId).getBytes(StandardCharsets.UTF_8);
        byte[] prk = hmacSha256(salt, masterKeyBytes);
        byte[] input = new byte[info.length + 1];
        System.arraycopy(info, 0, input, 0, info.length);
        input[info.length] = 0x01;
        byte[] okm = hmacSha256(prk, input);
        return new SecretKeySpec(okm, 0, KEY_BYTES, "AES");
    }

    private byte[] buildAad(String bookingCode, Long customerId, Long workerId, String fieldName) {
        return (bookingCode + "|" + customerId + "|" + workerId + "|" + fieldName + "|" + KEY_VERSION)
                .getBytes(StandardCharsets.UTF_8);
    }

    private byte[] hmacSha256(byte[] key, byte[] data) throws GeneralSecurityException {
        Mac mac = Mac.getInstance(HMAC_ALGORITHM);
        mac.init(new SecretKeySpec(key, HMAC_ALGORITHM));
        return mac.doFinal(data);
    }

    private byte[] sha256(byte[] data) {
        try {
            return MessageDigest.getInstance("SHA-256").digest(data);
        } catch (GeneralSecurityException ex) {
            throw new IllegalStateException("SHA-256 unavailable", ex);
        }
    }
}
