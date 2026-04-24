package com.tournament.payment.dto;

import com.tournament.payment.model.SubscriptionPlan;
import com.tournament.payment.model.SubscriptionStatus;
import lombok.Data;

import java.time.LocalDateTime;

public class PaymentDTO {

    @Data
    public static class SubscriptionResponse {
        private Long id;
        private Long playerId;
        private SubscriptionPlan plan;
        private SubscriptionStatus status;
        private LocalDateTime startedAt;
        private LocalDateTime expiresAt;
        private LocalDateTime updatedAt;
    }

    @Data
    public static class CreateCheckoutRequest {
        private Long playerId;
        private SubscriptionPlan plan;
    }

    @Data
    public static class CheckoutResponse {
        private String checkoutUrl;
        private String sessionId;
    }

    @Data
    public static class UpgradeRequest {
        private Long playerId;
        private SubscriptionPlan plan;
    }
}