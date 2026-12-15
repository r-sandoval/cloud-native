package com.example.idasss3.messaging;

import com.example.idasss3.entity.TicketEventoQueueEntity;
import com.example.idasss3.repository.TicketEventoQueueRepository;
import org.springframework.amqp.AmqpRejectAndDontRequeueException;
import org.springframework.amqp.core.Message;
import org.springframework.amqp.rabbit.core.RabbitTemplate;
import org.springframework.amqp.support.converter.MessageConverter;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Component;

import java.time.Instant;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;

@Component
public class TicketQueueConsumer {

    private final RabbitTemplate rabbitTemplate;
    private final MessageConverter messageConverter;
    private final TicketEventoQueueRepository repository;

    @Value("${app.rabbitmq.queue-tickets:cola.tickets.procesamiento}")
    private String queueTickets;

    public TicketQueueConsumer(RabbitTemplate rabbitTemplate,
                               MessageConverter messageConverter,
                               TicketEventoQueueRepository repository) {
        this.rabbitTemplate = rabbitTemplate;
        this.messageConverter = messageConverter;
        this.repository = repository;
    }

    @SuppressWarnings("unchecked")
    public List<TicketEventoQueueEntity> consumirCola1YGuardarEnOracle(int maxMensajes) {
        List<TicketEventoQueueEntity> guardados = new ArrayList<>();

        for (int i = 0; i < maxMensajes; i++) {
            Message msg = rabbitTemplate.receive(queueTickets, 500);
            if (msg == null) {
                break;
            }

            try {
                Object payload = messageConverter.fromMessage(msg);
                if (!(payload instanceof Map<?, ?> rawMap)) {
                    throw new IllegalArgumentException("Formato de mensaje inválido en Cola 1");
                }

                Map<String, Object> data = (Map<String, Object>) rawMap;
                boolean forzarError = Boolean.TRUE.equals(data.get("forzarError"));
                double precio = data.get("precio") instanceof Number n ? n.doubleValue() : -1.0;
                String ticketId = String.valueOf(data.getOrDefault("ticketId", ""));
                String eventoId = String.valueOf(data.getOrDefault("eventoId", ""));
                String usuarioId = String.valueOf(data.getOrDefault("usuarioId", ""));

                if (forzarError || precio <= 0 || ticketId.isBlank() || eventoId.isBlank() || usuarioId.isBlank()) {
                    throw new IllegalArgumentException("Datos de ticket inválidos o error forzado (precio=" + precio + ")");
                }

                TicketEventoQueueEntity entity = new TicketEventoQueueEntity(
                        ticketId,
                        eventoId,
                        usuarioId,
                        String.valueOf(data.getOrDefault("asiento", "GENERAL")),
                        precio,
                        String.valueOf(data.getOrDefault("estado", "RESERVADO")),
                        Instant.now()
                );

                guardados.add(repository.save(entity));

            } catch (Exception ex) {
                // Rechaza el mensaje SIN reencolar -> RabbitMQ lo mueve a la Cola 2 vía DLX
                throw new AmqpRejectAndDontRequeueException(
                        "Mensaje rechazado, enviado a Cola de errores vía DLX: " + ex.getMessage(), ex);
            }
        }

        return guardados;
    }
}
