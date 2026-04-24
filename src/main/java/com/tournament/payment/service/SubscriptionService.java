package com.tournament.payment.service;

import com.stripe.Stripe;
import com.stripe.model.checkout.Session;
import com.stripe.param.checkout.SessionCreateParams;
import com.tournament.payment.dto.PaymentDTO;
import com.tournament.payment.messaging.PaymentEventPublisher;
import com.tournament.payment.model.Subscription;
import com.tournament.payment.model.SubscriptionPlan;
import com.tournament.payment.model.SubscriptionStatus;
import com.tournament.payment.repository.ISubscriptionRepository;
import jakarta.annotation.PostConstruct;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDateTime;
import java.util.Map;

@Service
@RequiredArgsConstructor
@Slf4j
public class SubscriptionService implements ISubscriptionService {

    private final ISubscriptionRepository subscriptionRepository;
    private final PaymentEventPublisher eventPublisher;

    @Value("${stripe.secret-key}")
    private String stripeSecretKey;

    @Value("${stripe.price-id-pro}")
    private String priceIdPro;

    @Value("${stripe.price-id-max}")
    private String priceIdMax;

    @Value("${stripe.success-url}")
    private String successUrl;

    @Value("${stripe.cancel-url}")
    private String cancelUrl;

    @PostConstruct
    public void init() {
        Stripe.apiKey = stripeSecretKey;
    }

    @Override
    public PaymentDTO.SubscriptionResponse getSubscription(Long playerId) {
        Subscription subscription = subscriptionRepository.findByPlayerId(playerId)
                .orElseThrow(() -> new IllegalArgumentException("Suscripción no encontrada para player: " + playerId));
        return toResponse(subscription);
    }

    @Override
    @Transactional
    public PaymentDTO.SubscriptionResponse createFreeSubscription(Long playerId) {
        if (subscriptionRepository.existsByPlayerId(playerId)) {
            throw new IllegalArgumentException("El player ya tiene una suscripción");
        }

        Subscription subscription = new Subscription();
        subscription.setPlayerId(playerId);
        subscription.setPlan(SubscriptionPlan.FREE);
        subscription.setStatus(SubscriptionStatus.ACTIVE);

        subscriptionRepository.save(subscription);
        log.info("Suscripción FREE creada para player: {}", playerId);
        return toResponse(subscription);
    }

    @Override
    public PaymentDTO.CheckoutResponse createCheckoutSession(PaymentDTO.CreateCheckoutRequest request) {
        try {
            String priceId = request.getPlan() == SubscriptionPlan.PRO ? priceIdPro : priceIdMax;

            SessionCreateParams params = SessionCreateParams.builder()
                    .setMode(SessionCreateParams.Mode.SUBSCRIPTION)
                    .setSuccessUrl(successUrl + "?session_id={CHECKOUT_SESSION_ID}")
                    .setCancelUrl(cancelUrl)
                    .addLineItem(SessionCreateParams.LineItem.builder()
                            .setPrice(priceId)
                            .setQuantity(1L)
                            .build())
                    .putMetadata("playerId", request.getPlayerId().toString())
                    .putMetadata("plan", request.getPlan().toString())
                    .build();

            Session session = Session.create(params);

            PaymentDTO.CheckoutResponse response = new PaymentDTO.CheckoutResponse();
            response.setCheckoutUrl(session.getUrl());
            response.setSessionId(session.getId());
            return response;

        } catch (Exception e) {
            log.error("Error creando checkout session: {}", e.getMessage());
            throw new RuntimeException("Error procesando el pago: " + e.getMessage());
        }
    }

    @Override
    @Transactional
    public PaymentDTO.SubscriptionResponse activateSubscription(String stripeSessionId) {
        try {
            Session session = Session.retrieve(stripeSessionId);
            Long playerId = Long.valueOf(session.getMetadata().get("playerId"));
            SubscriptionPlan plan = SubscriptionPlan.valueOf(session.getMetadata().get("plan"));

            Subscription subscription = subscriptionRepository.findByPlayerId(playerId)
                    .orElse(new Subscription());

            subscription.setPlayerId(playerId);
            subscription.setPlan(plan);
            subscription.setStatus(SubscriptionStatus.ACTIVE);
            subscription.setStripeCustomerId(session.getCustomer());
            subscription.setStripeSubscriptionId(session.getSubscription());
            subscription.setExpiresAt(LocalDateTime.now().plusMonths(1));

            subscriptionRepository.save(subscription);
            eventPublisher.publishSubscriptionActivated(playerId, plan);
            log.info("Suscripción {} activada para player: {}", plan, playerId);
            return toResponse(subscription);

        } catch (Exception e) {
            log.error("Error activando suscripción: {}", e.getMessage());
            throw new RuntimeException("Error activando suscripción: " + e.getMessage());
        }
    }

    @Override
    @Transactional
    public PaymentDTO.SubscriptionResponse cancelSubscription(Long playerId) {
        Subscription subscription = subscriptionRepository.findByPlayerId(playerId)
                .orElseThrow(() -> new IllegalArgumentException("Suscripción no encontrada"));

        subscription.setStatus(SubscriptionStatus.CANCELLED);
        subscription.setPlan(SubscriptionPlan.FREE);
        subscription.setExpiresAt(null);
        subscriptionRepository.save(subscription);

        eventPublisher.publishSubscriptionCancelled(playerId);
        log.info("Suscripción cancelada para player: {}", playerId);
        return toResponse(subscription);
    }

    @Override
    @Transactional
    public void blockSubscription(Long playerId) {
        Subscription subscription = subscriptionRepository.findByPlayerId(playerId)
                .orElseThrow(() -> new IllegalArgumentException("Suscripción no encontrada"));

        subscription.setStatus(SubscriptionStatus.BLOCKED);
        subscriptionRepository.save(subscription);

        eventPublisher.publishSubscriptionBlocked(playerId);
        log.info("Suscripción bloqueada para player: {}", playerId);
    }

    private PaymentDTO.SubscriptionResponse toResponse(Subscription subscription) {
        PaymentDTO.SubscriptionResponse response = new PaymentDTO.SubscriptionResponse();
        response.setId(subscription.getId());
        response.setPlayerId(subscription.getPlayerId());
        response.setPlan(subscription.getPlan());
        response.setStatus(subscription.getStatus());
        response.setStartedAt(subscription.getStartedAt());
        response.setExpiresAt(subscription.getExpiresAt());
        response.setUpdatedAt(subscription.getUpdatedAt());
        return response;
    }
}