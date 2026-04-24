package com.tournament.payment.config;

import org.springframework.amqp.core.*;
import org.springframework.amqp.rabbit.connection.ConnectionFactory;
import org.springframework.amqp.rabbit.core.RabbitTemplate;
import org.springframework.amqp.support.converter.JacksonJsonMessageConverter;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

@Configuration
public class RabbitMQConfig {

    // Exchange propio del payment-service
    public static final String PAYMENT_EXCHANGE = "payment.exchange";

    // Queue para escuchar eventos del tournament-service
    public static final String TOURNAMENT_FINISHED_QUEUE = "payment.tournament.finished.queue";

    @Bean
    public TopicExchange paymentExchange() {
        return new TopicExchange(PAYMENT_EXCHANGE, true, false);
    }

    @Bean
    public Queue tournamentFinishedQueue() {
        return new Queue(TOURNAMENT_FINISHED_QUEUE, true);
    }

    @Bean
    public Binding bindingTournamentFinished(Queue tournamentFinishedQueue) {
        // Se bindea al exchange del tournament-service
        TopicExchange tournamentExchange = new TopicExchange("tournament.exchange", true, false);
        return BindingBuilder
                .bind(tournamentFinishedQueue)
                .to(tournamentExchange)
                .with("tournament.finished");
    }

    @Bean
    public JacksonJsonMessageConverter messageConverter() {
        return new JacksonJsonMessageConverter();
    }

    @Bean
    public RabbitTemplate rabbitTemplate(ConnectionFactory connectionFactory,
                                         JacksonJsonMessageConverter messageConverter) {
        RabbitTemplate template = new RabbitTemplate(connectionFactory);
        template.setMessageConverter(messageConverter);
        return template;
    }
}