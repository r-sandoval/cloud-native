package com.example.idasss3.messaging;

import org.springframework.amqp.rabbit.core.RabbitTemplate;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Component;

import java.time.Instant;
import java.util.LinkedHashMap;
import java.util.Map;

@Component
public class TicketQueueProducer {

    private final RabbitTemplate rabbitTemplate;

    @Value("${app.rabbitmq.exchange-tickets:exchange.tickets.direct}")
    private String exchangeTickets;

    @Value("${app.rabbitmq.routing-key-tickets:tickets.procesar}")
    private String routingKeyTickets;

    @Value("${app.rabbitmq.routing-key-errores:tickets.error}")
    private String routingKeyErrores;

    public TicketQueueProducer(RabbitTemplate rabbitTemplate) {
        this.rabbitTemplate = rabbitTemplate;
    }

    public void enviarACola1(Map<String, Object> mensajeTicket) {
        rabbitTemplate.convertAndSend(exchangeTickets, routingKeyTickets, mensajeTicket);
    }

    public void enviarACola2Error(Object mensajeOriginal, String motivoError) {
        Map<String, Object> payloadError = new LinkedHashMap<>();
        payloadError.put("error", motivoError);
        payloadError.put("ocurridoEn", Instant.now().toString());
        payloadError.put("mensajeOriginal", mensajeOriginal);
        rabbitTemplate.convertAndSend(exchangeTickets, routingKeyErrores, payloadError);
    }
}
