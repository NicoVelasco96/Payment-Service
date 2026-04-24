package com.tournament.payment.messaging;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.tournament.payment.service.ISubscriptionService;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.amqp.rabbit.annotation.RabbitListener;
import org.springframework.stereotype.Component;

import java.util.Map;

@Component
@RequiredArgsConstructor
@Slf4j
public class TournamentEventListener {

    private final ISubscriptionService subscriptionService;
    private final ObjectMapper objectMapper;

    @RabbitListener(queues = "payment.tournament.finished.queue")
    public void onTournamentFinished(String message) {
        try {
            Map<String, Object> event = objectMapper.readValue(message, Map.class);
            Long organizerId = Long.valueOf(event.get("organizerId").toString());

            log.info("Evento TOURNAMENT_FINISHED recibido — organizerId: {}", organizerId);
            subscriptionService.blockSubscription(organizerId);

        } catch (Exception e) {
            log.error("Error procesando evento TOURNAMENT_FINISHED: {}", e.getMessage());
        }
    }
}