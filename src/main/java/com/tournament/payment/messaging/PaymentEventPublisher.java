package com.tournament.payment.messaging;

import com.tournament.payment.model.SubscriptionPlan;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.amqp.rabbit.core.RabbitTemplate;
import org.springframework.stereotype.Component;

import java.util.HashMap;
import java.util.Map;

@Component
@RequiredArgsConstructor
@Slf4j
public class PaymentEventPublisher {

    private final RabbitTemplate rabbitTemplate;

    private static final String EXCHANGE = "payment.exchange";

    public void publishSubscriptionActivated(Long playerId, SubscriptionPlan plan) {
        Map<String, Object> event = new HashMap<>();
        event.put("type", "SUBSCRIPTION_ACTIVATED");
        event.put("playerId", playerId);
        event.put("plan", plan.toString());
        rabbitTemplate.convertAndSend(EXCHANGE, "subscription.activated", event);
        log.info("Evento SUBSCRIPTION_ACTIVATED publicado para player: {}", playerId);
    }

    public void publishSubscriptionCancelled(Long playerId) {
        Map<String, Object> event = new HashMap<>();
        event.put("type", "SUBSCRIPTION_CANCELLED");
        event.put("playerId", playerId);
        rabbitTemplate.convertAndSend(EXCHANGE, "subscription.cancelled", event);
        log.info("Evento SUBSCRIPTION_CANCELLED publicado para player: {}", playerId);
    }

    public void publishSubscriptionBlocked(Long playerId) {
        Map<String, Object> event = new HashMap<>();
        event.put("type", "SUBSCRIPTION_BLOCKED");
        event.put("playerId", playerId);
        rabbitTemplate.convertAndSend(EXCHANGE, "subscription.blocked", event);
        log.info("Evento SUBSCRIPTION_BLOCKED publicado para player: {}", playerId);
    }
}