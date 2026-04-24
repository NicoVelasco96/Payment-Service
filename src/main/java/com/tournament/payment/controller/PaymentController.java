package com.tournament.payment.controller;

import com.stripe.model.Event;
import com.stripe.model.checkout.Session;
import com.google.gson.JsonObject;
import com.stripe.net.Webhook;
import com.tournament.payment.dto.PaymentDTO;
import com.tournament.payment.service.ISubscriptionService;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/api/payments")
@RequiredArgsConstructor
@Slf4j
public class PaymentController {

    private final ISubscriptionService subscriptionService;

    @Value("${stripe.webhook-secret}")
    private String webhookSecret;

    @GetMapping("/subscriptions/{playerId}")
    public ResponseEntity<PaymentDTO.SubscriptionResponse> getSubscription(@PathVariable Long playerId) {
        return ResponseEntity.ok(subscriptionService.getSubscription(playerId));
    }

    @PostMapping("/subscriptions/free")
    public ResponseEntity<PaymentDTO.SubscriptionResponse> createFreeSubscription(
            @RequestParam Long playerId) {
        return ResponseEntity.ok(subscriptionService.createFreeSubscription(playerId));
    }

    @PostMapping("/subscriptions/checkout")
    public ResponseEntity<PaymentDTO.CheckoutResponse> createCheckout(
            @RequestBody PaymentDTO.CreateCheckoutRequest request) {
        return ResponseEntity.ok(subscriptionService.createCheckoutSession(request));
    }

    @PostMapping("/subscriptions/{playerId}/cancel")
    public ResponseEntity<PaymentDTO.SubscriptionResponse> cancelSubscription(
            @PathVariable Long playerId) {
        return ResponseEntity.ok(subscriptionService.cancelSubscription(playerId));
    }

    @PostMapping("/webhook")
    public ResponseEntity<String> handleWebhook(
            @RequestBody String payload,
            @RequestHeader("Stripe-Signature") String sigHeader) {
        try {
            Event event = Webhook.constructEvent(payload, sigHeader, webhookSecret);

            if ("checkout.session.completed".equals(event.getType())) {
                com.google.gson.JsonObject dataObject = event.getData()
                        .getObject()
                        .toJson() != null ?
                        new com.google.gson.Gson().fromJson(
                                event.getData().getObject().toJson(),
                                com.google.gson.JsonObject.class) : null;

                if (dataObject != null && dataObject.has("id")) {
                    String sessionId = dataObject.get("id").getAsString();
                    subscriptionService.activateSubscription(sessionId);
                    log.info("Pago completado para session: {}", sessionId);
                }
            }

            return ResponseEntity.ok("OK");
        } catch (Exception e) {
            log.error("Error procesando webhook: {}", e.getMessage());
            return ResponseEntity.badRequest().body("Webhook error: " + e.getMessage());
        }
    }
}