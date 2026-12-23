package com.kaamconnect.crypto;

/**
 * Result of encrypting a booking field with AES-256-GCM.
 */
public record EncryptedPayload(
        String envelope,
        String ivBase64,
        String fingerprint,
        String keyVersion
) {}
