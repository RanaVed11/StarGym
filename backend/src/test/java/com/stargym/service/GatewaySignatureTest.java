package com.stargym.service;

import com.fasterxml.jackson.databind.ObjectMapper;
import org.junit.jupiter.api.Test;

import javax.crypto.Mac;
import javax.crypto.spec.SecretKeySpec;
import java.nio.charset.StandardCharsets;
import java.util.HexFormat;

import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

/** A webhook is trusted only when its HMAC signature matches. Forged or empty signatures must be rejected. */
class GatewaySignatureTest {
    private final GatewayService gateway =
            new GatewayService(null, null, null, null, null, new ObjectMapper(), "key", "secret", "whsec_test");

    private static String sign(String body, String secret) throws Exception {
        Mac mac = Mac.getInstance("HmacSHA256");
        mac.init(new SecretKeySpec(secret.getBytes(StandardCharsets.UTF_8), "HmacSHA256"));
        return HexFormat.of().formatHex(mac.doFinal(body.getBytes(StandardCharsets.UTF_8)));
    }

    @Test
    void acceptsValidSignature() throws Exception {
        String body = "{\"event\":\"payment.captured\"}";
        assertTrue(gateway.verifySignature(body, sign(body, "whsec_test")));
    }

    @Test
    void rejectsWrongSecretTamperedBodyAndMissingSignature() throws Exception {
        String body = "{\"event\":\"payment.captured\"}";
        assertFalse(gateway.verifySignature(body, sign(body, "other-secret")));
        assertFalse(gateway.verifySignature(body + " ", sign(body, "whsec_test")));
        assertFalse(gateway.verifySignature(body, null));
        assertFalse(gateway.verifySignature(body, ""));
    }
}
