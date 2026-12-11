package com.stargym.controller;

import com.stargym.service.GatewayService;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.util.Map;

/** Public URL (no JWT): authenticity comes from the HMAC signature header instead. */
@RestController
@RequestMapping("/api/webhooks")
public class WebhookController {
    private static final Logger log = LoggerFactory.getLogger(WebhookController.class);
    private final GatewayService gateway;

    public WebhookController(GatewayService gateway) { this.gateway = gateway; }

    @PostMapping("/razorpay")
    public ResponseEntity<Map<String, String>> razorpay(@RequestBody String body,
                                                        @RequestHeader(value = "X-Razorpay-Signature", required = false) String signature,
                                                        @RequestHeader(value = "X-Razorpay-Event-Id", required = false) String eventId) {
        if (!gateway.verifySignature(body, signature)) {
            return ResponseEntity.status(400).body(Map.of("result", "INVALID_SIGNATURE"));
        }
        try {
            return ResponseEntity.ok(Map.of("result", gateway.process(eventId, body)));
        } catch (DataIntegrityViolationException dup) {
            return ResponseEntity.ok(Map.of("result", "DUPLICATE"));   // same event delivered twice at the same moment
        } catch (Exception e) {
            log.error("Webhook processing failed", e);
            return ResponseEntity.status(500).body(Map.of("result", "ERROR")); // gateway will retry later
        }
    }
}
