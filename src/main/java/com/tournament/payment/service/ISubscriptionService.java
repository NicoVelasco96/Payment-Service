package com.tournament.payment.service;

import com.tournament.payment.dto.PaymentDTO;
import com.tournament.payment.model.SubscriptionPlan;

public interface ISubscriptionService {
    PaymentDTO.SubscriptionResponse getSubscription(Long playerId);
    PaymentDTO.SubscriptionResponse createFreeSubscription(Long playerId);
    PaymentDTO.CheckoutResponse createCheckoutSession(PaymentDTO.CreateCheckoutRequest request);
    PaymentDTO.SubscriptionResponse activateSubscription(String stripeSessionId);
    PaymentDTO.SubscriptionResponse cancelSubscription(Long playerId);
    void blockSubscription(Long playerId);
}