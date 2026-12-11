package com.stargym.service;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.stargym.entity.Membership;
import com.stargym.entity.MembershipStatus;
import com.stargym.entity.PaymentOrder;
import com.stargym.entity.PaymentWebhookEvent;
import com.stargym.exception.BusinessException;
import com.stargym.exception.NotFoundException;
import com.stargym.repository.MembershipRepository;
import com.stargym.repository.PaymentOrderRepository;
import com.stargym.repository.PaymentWebhookEventRepository;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import javax.crypto.Mac;
import javax.crypto.spec.SecretKeySpec;
import java.math.BigDecimal;
import java.net.URI;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.time.Duration;
import java.util.Base64;
import java.util.HexFormat;
import java.util.Map;

/**
 * Automatic payment verification with Razorpay.
 *  1) createOrder: the SERVER creates an order for the exact pending amount.
 *  2) The member pays (UPI QR / app) in Razorpay's checkout.
 *  3) Razorpay calls our webhook. We verify: HMAC signature, order id, amount, currency, status, and de-duplicate by event id.
 *  4) Only then is a Payment saved (AUTOMATIC) and the membership activated. The browser's "success" is never trusted.
 * Keys come from environment variables. If they are not set the gateway is simply "not configured".
 */
@Service
public class GatewayService {
    private final PaymentOrderRepository orders;
    private final PaymentWebhookEventRepository events;
    private final MembershipRepository memberships;
    private final PaymentService payments;
    private final AuditService audit;
    private final ObjectMapper mapper;
    private final String keyId;
    private final String keySecret;
    private final String webhookSecret;
    private final HttpClient http = HttpClient.newBuilder().connectTimeout(Duration.ofSeconds(10)).build();

    public GatewayService(PaymentOrderRepository orders, PaymentWebhookEventRepository events,
                          MembershipRepository memberships, PaymentService payments, AuditService audit, ObjectMapper mapper,
                          @Value("${app.razorpay.key-id:}") String keyId,
                          @Value("${app.razorpay.key-secret:}") String keySecret,
                          @Value("${app.razorpay.webhook-secret:}") String webhookSecret) {
        this.orders = orders;
        this.events = events;
        this.memberships = memberships;
        this.payments = payments;
        this.audit = audit;
        this.mapper = mapper;
        this.keyId = keyId;
        this.keySecret = keySecret;
        this.webhookSecret = webhookSecret;
    }

    public boolean configured() { return !keyId.isBlank() && !keySecret.isBlank(); }

    public record OrderResponse(String orderId, long amountPaise, String currency, String keyId) {}

    @Transactional
    public OrderResponse createOrder(Long membershipId, Long memberId) {
        if (!configured()) {
            throw new BusinessException(HttpStatus.SERVICE_UNAVAILABLE,
                    "Online payment is not set up at this gym. Pay by cash or scan the gym QR; the receptionist will confirm it.");
        }
        Membership ms = memberships.findById(membershipId).orElseThrow(() -> new NotFoundException("Membership not found"));
        if (!ms.getMember().getId().equals(memberId)) throw new NotFoundException("Membership not found");
        if (ms.getStatus() == MembershipStatus.CANCELLED) throw new BusinessException(HttpStatus.CONFLICT, "Membership is cancelled");
        BigDecimal pending = ms.getPendingAmount();
        if (pending.signum() <= 0) throw new BusinessException(HttpStatus.CONFLICT, "Nothing is pending on this membership");
        long paise = pending.movePointRight(2).longValueExact();
        try {
            String json = mapper.writeValueAsString(Map.of("amount", paise, "currency", "INR", "receipt", "ms-" + ms.getId()));
            String basic = Base64.getEncoder().encodeToString((keyId + ":" + keySecret).getBytes(StandardCharsets.UTF_8));
            HttpRequest req = HttpRequest.newBuilder(URI.create("https://api.razorpay.com/v1/orders"))
                    .timeout(Duration.ofSeconds(15))
                    .header("Authorization", "Basic " + basic)
                    .header("Content-Type", "application/json")
                    .POST(HttpRequest.BodyPublishers.ofString(json)).build();
            HttpResponse<String> res = http.send(req, HttpResponse.BodyHandlers.ofString());
            if (res.statusCode() / 100 != 2) {
                throw new BusinessException(HttpStatus.BAD_GATEWAY, "The payment gateway rejected the request. Try again later.");
            }
            String orderId = mapper.readTree(res.body()).path("id").asText();
            if (orderId.isBlank()) throw new BusinessException(HttpStatus.BAD_GATEWAY, "Unexpected gateway response");
            PaymentOrder o = new PaymentOrder();
            o.setGatewayOrderId(orderId);
            o.setMembershipId(ms.getId());
            o.setMemberId(memberId);
            o.setAmount(pending);
            orders.save(o);
            return new OrderResponse(orderId, paise, "INR", keyId);
        } catch (BusinessException e) {
            throw e;
        } catch (Exception e) {
            throw new BusinessException(HttpStatus.BAD_GATEWAY, "Could not reach the payment gateway. Try again later.");
        }
    }

    /** HMAC-SHA256 of the RAW body with the webhook secret, compared in constant time. */
    public boolean verifySignature(String rawBody, String signature) {
        if (webhookSecret.isBlank() || signature == null || rawBody == null) return false;
        try {
            Mac mac = Mac.getInstance("HmacSHA256");
            mac.init(new SecretKeySpec(webhookSecret.getBytes(StandardCharsets.UTF_8), "HmacSHA256"));
            String expected = HexFormat.of().formatHex(mac.doFinal(rawBody.getBytes(StandardCharsets.UTF_8)));
            return MessageDigest.isEqual(expected.getBytes(StandardCharsets.UTF_8), signature.trim().toLowerCase().getBytes(StandardCharsets.UTF_8));
        } catch (Exception e) {
            return false;
        }
    }

    /** Returns a short result word. The caller has ALREADY verified the signature. */
    @Transactional
    public String process(String eventIdHeader, String rawBody) throws Exception {
        String eventId = eventIdHeader != null && !eventIdHeader.isBlank() ? eventIdHeader
                : HexFormat.of().formatHex(MessageDigest.getInstance("SHA-256").digest(rawBody.getBytes(StandardCharsets.UTF_8)));
        if (events.existsByEventId(eventId)) return "DUPLICATE";

        JsonNode root = mapper.readTree(rawBody);
        String type = root.path("event").asText("");
        JsonNode pay = root.path("payload").path("payment").path("entity");
        String gwPaymentId = pay.path("id").asText(null);
        String orderId = pay.path("order_id").asText(null);

        String result;
        String detail = null;
        if ("payment.captured".equals(type)) {
            PaymentOrder order = orderId == null ? null : orders.findByGatewayOrderId(orderId).orElse(null);
            if (order == null) {
                result = "UNKNOWN_ORDER";
            } else {
                long paise = pay.path("amount").asLong(-1);
                boolean ok = "captured".equals(pay.path("status").asText())
                        && "INR".equals(pay.path("currency").asText())
                        && paise == order.getAmount().movePointRight(2).longValue()
                        && gwPaymentId != null;
                Membership ms = memberships.findById(order.getMembershipId()).orElse(null);
                if (!ok || ms == null || ms.getPendingAmount().compareTo(order.getAmount()) < 0) {
                    result = "REJECTED_MISMATCH";
                    detail = "amount/currency/status/pending check failed for order " + orderId;
                    audit.log("GATEWAY_PAYMENT_REJECTED", "PaymentOrder", order.getId(), detail);
                } else if ("PAID".equals(order.getStatus())) {
                    result = "IGNORED";
                    detail = "order already paid";
                } else {
                    payments.recordGateway(order.getMembershipId(), order.getAmount(), gwPaymentId, orderId);
                    order.setStatus("PAID");
                    orders.save(order);
                    result = "PROCESSED";
                }
            }
        } else if ("payment.failed".equals(type)) {
            PaymentOrder order = orderId == null ? null : orders.findByGatewayOrderId(orderId).orElse(null);
            if (order != null && "CREATED".equals(order.getStatus())) {
                order.setStatus("FAILED");
                orders.save(order);
                audit.log("GATEWAY_PAYMENT_FAILED", "PaymentOrder", order.getId(), "Gateway reported a failed payment");
            }
            result = "PAYMENT_FAILED";
        } else {
            result = "IGNORED";
        }
        PaymentWebhookEvent ev = new PaymentWebhookEvent();
        ev.setEventId(eventId);
        ev.setEventType(type.length() > 60 ? type.substring(0, 60) : type);
        ev.setGatewayPaymentId(gwPaymentId);
        ev.setResult(result);
        ev.setDetail(detail);
        events.saveAndFlush(ev);
        return result;
    }
}
