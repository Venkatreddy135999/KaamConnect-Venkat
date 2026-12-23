package com.kaamconnect.crypto;

import org.junit.jupiter.api.Test;

import java.util.Base64;

import static org.junit.jupiter.api.Assertions.*;

class BookingCryptoServiceTest {

    private final BookingCryptoService crypto = new BookingCryptoService(
            Base64.getEncoder().encodeToString(new byte[32]));

    @Test
    void encryptAndDecryptRoundTripWorks() {
        String address = "Flat 402, Silver Oak Residency, Indiranagar, Bengaluru 560038";
        EncryptedPayload payload = crypto.encrypt("KC-TEST0001", 10L, 20L, "service_address", address);

        assertNotNull(payload);
        assertTrue(crypto.isEncrypted(payload.envelope()));
        assertFalse(payload.envelope().contains("Silver Oak"));
        assertTrue(payload.fingerprint().startsWith("KC-"));

        String decrypted = crypto.decrypt("KC-TEST0001", 10L, 20L, "service_address", payload.envelope());
        assertEquals(address, decrypted);
    }

    @Test
    void differentBookingContextCannotDecrypt() {
        EncryptedPayload payload = crypto.encrypt("KC-TEST0001", 10L, 20L, "service_address", "Secret address");
        assertThrows(SecurityException.class,
                () -> crypto.decrypt("KC-OTHER999", 10L, 20L, "service_address", payload.envelope()));
    }

    @Test
    void tamperedCiphertextFailsGcmAuthentication() {
        EncryptedPayload payload = crypto.encrypt("KC-TEST0001", 10L, 20L, "message", "Gate PIN is 4829");
        char[] chars = payload.envelope().toCharArray();
        int idx = chars.length - 3;
        chars[idx] = chars[idx] == 'A' ? 'B' : 'A';
        String tampered = new String(chars);

        assertThrows(SecurityException.class,
                () -> crypto.decrypt("KC-TEST0001", 10L, 20L, "message", tampered));
    }

    @Test
    void crossFieldReplayFailsAadVerification() {
        EncryptedPayload payload = crypto.encrypt("KC-TEST0001", 10L, 20L, "service_address", "Private flat");
        assertThrows(SecurityException.class,
                () -> crypto.decrypt("KC-TEST0001", 10L, 20L, "work_description", payload.envelope()));
    }
}
