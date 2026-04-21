package com.contabilidad.notification.config;

import com.contabilidad.accounting.event.DebtCreatedEvent;
import com.contabilidad.accounting.event.PaymentRegisteredEvent;
import com.contabilidad.notification.dto.DebtCreatedEventDTO;
import com.contabilidad.notification.dto.PaymentRegisteredEventDTO;
import com.contabilidad.notification.service.NotificationAuditService;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.amqp.rabbit.connection.ConnectionFactory;
import org.springframework.amqp.rabbit.core.RabbitTemplate;
import org.springframework.amqp.support.converter.Jackson2JsonMessageConverter;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.amqp.rabbit.annotation.RabbitListener;

@Configuration
public class RabbitMQConfig {

    private static final Logger log = LoggerFactory.getLogger(RabbitMQConfig.class);

    @Autowired
    private NotificationAuditService notificationAuditService;

    @Bean
    public Jackson2JsonMessageConverter jackson2JsonMessageConverter() {
        return new Jackson2JsonMessageConverter();
    }

    @Bean
    public RabbitTemplate rabbitTemplate(ConnectionFactory connectionFactory,
                                         Jackson2JsonMessageConverter jackson2JsonMessageConverter) {
        RabbitTemplate template = new RabbitTemplate(connectionFactory);
        template.setMessageConverter(jackson2JsonMessageConverter);
        return template;
    }

    @RabbitListener(queues = "${rabbitmq.queue.notifications}")
    public void listenDebtCreated(DebtCreatedEvent event) {
        log.info("Evento DebtCreated recibido: {}", event);
        DebtCreatedEventDTO dto = new DebtCreatedEventDTO(
                event.getDeudaId(),
                event.getClienteId(),
                event.getMonto(),
                event.getFechaVencimiento(),
                event.getDescripcion()
        );
        notificationAuditService.procesarDeudaCreada(dto);
    }

    @RabbitListener(queues = "${rabbitmq.queue.notifications}")
    public void listenPaymentRegistered(PaymentRegisteredEvent event) {
        log.info("Evento PaymentRegistered recibido: {}", event);
        PaymentRegisteredEventDTO dto = new PaymentRegisteredEventDTO(
                event.getPagoId(),
                event.getClienteId(),
                event.getMonto(),
                event.getFechaPago(),
                event.getMetodo()
        );
        notificationAuditService.procesarPagoRegistrado(dto);
    }
}