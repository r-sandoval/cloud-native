package com.example.idasss3.config;

import org.springframework.amqp.core.*;
import org.springframework.amqp.rabbit.connection.ConnectionFactory;
import org.springframework.amqp.rabbit.core.RabbitTemplate;
import org.springframework.amqp.support.converter.Jackson2JsonMessageConverter;
import org.springframework.amqp.support.converter.MessageConverter;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

@Configuration
public class RabbitMQConfig {

    // === Cola 1 (procesamiento) ===
    @Value("${app.rabbitmq.queue-tickets:cola.tickets.procesamiento}")
    private String queueTickets;

    @Value("${app.rabbitmq.exchange-tickets:exchange.tickets.direct}")
    private String exchangeTickets;

    @Value("${app.rabbitmq.routing-key-tickets:tickets.procesar}")
    private String routingKeyTickets;

    // === Cola 2 (errores) + DLX ===
    @Value("${app.rabbitmq.queue-errores:cola.tickets.errores}")
    private String queueErrores;

    @Value("${app.rabbitmq.exchange-errores:exchange.tickets.dlx}")
    private String exchangeErrores;

    @Value("${app.rabbitmq.routing-key-errores:tickets.error}")
    private String routingKeyErrores;

    // ---------- Cola 1 con DLX ----------
    @Bean
    public Queue colaTickets() {
        return QueueBuilder.durable(queueTickets)
                .withArgument("x-dead-letter-exchange", exchangeErrores)
                .withArgument("x-dead-letter-routing-key", routingKeyErrores)
                .build();
    }

    @Bean
    public DirectExchange exchangeTickets() {
        return new DirectExchange(exchangeTickets, true, false);
    }

    @Bean
    public Binding bindingColaTickets(Queue colaTickets, DirectExchange exchangeTickets) {
        return BindingBuilder.bind(colaTickets).to(exchangeTickets).with(routingKeyTickets);
    }

    // ---------- Cola 2 + Dead Letter Exchange ----------
    @Bean
    public Queue colaErrores() {
        return QueueBuilder.durable(queueErrores).build();
    }

    @Bean
    public DirectExchange exchangeErrores() {
        return new DirectExchange(exchangeErrores, true, false);
    }

    @Bean
    public Binding bindingColaErrores(Queue colaErrores, DirectExchange exchangeErrores) {
        return BindingBuilder.bind(colaErrores).to(exchangeErrores).with(routingKeyErrores);
    }

    // ---------- Serialización JSON ----------
    @Bean
    public MessageConverter jsonMessageConverter() {
        return new Jackson2JsonMessageConverter();
    }

    @Bean
    public RabbitTemplate rabbitTemplate(ConnectionFactory connectionFactory,
                                         MessageConverter jsonMessageConverter) {
        RabbitTemplate template = new RabbitTemplate(connectionFactory);
        template.setMessageConverter(jsonMessageConverter);
        return template;
    }
}
