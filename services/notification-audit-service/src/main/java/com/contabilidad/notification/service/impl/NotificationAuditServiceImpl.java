package com.contabilidad.notification.service.impl;

import com.contabilidad.notification.client.CustomerClient;
import com.contabilidad.notification.dto.DebtCreatedEventDTO;
import com.contabilidad.notification.dto.PaymentRegisteredEventDTO;
import com.contabilidad.notification.entity.Auditoria;
import com.contabilidad.notification.repository.AuditoriaRepository;
import com.contabilidad.notification.service.NotificationAuditService;
import lombok.RequiredArgsConstructor;
import org.springframework.mail.SimpleMailMessage;
import org.springframework.mail.javamail.JavaMailSender;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import java.time.LocalDateTime;

@Service
@RequiredArgsConstructor
public class NotificationAuditServiceImpl implements NotificationAuditService {

    private final AuditoriaRepository auditoriaRepository;
    private final JavaMailSender mailSender;
    private final CustomerClient customerClient;

    @Override
    @Transactional
    public void procesarDeudaCreada(DebtCreatedEventDTO event) {
        // 1. Registrar auditoría
        Auditoria auditoria = new Auditoria();
        auditoria.setAccion("DEUDA_CREADA");
        auditoria.setEntidad("DEUDA");
        auditoria.setEntidadId(event.getDeudaId());
        auditoria.setUsuario("SISTEMA"); // idealmente obtener del token
        auditoria.setFecha(LocalDateTime.now());
        auditoria.setDetalles(String.format("Monto: %.2f, Vencimiento: %s", event.getMonto(), event.getFechaVencimiento()));
        auditoriaRepository.save(auditoria);

        // 2. Enviar notificación al cliente (obtener email desde customer-service)
        try {
            var response = customerClient.getCliente(event.getClienteId());
            if (response.getStatusCode().is2xxSuccessful() && response.getBody() != null) {
                // Suponiendo que el body es un Map o un DTO con email
                // Aquí simplificamos; en realidad deberías tener un DTO para cliente.
                // Ejemplo: Map<String, Object> cliente = (Map) response.getBody();
                // String email = (String) cliente.get("email");
                String email = "cliente@example.com"; // Placeholder
                SimpleMailMessage message = new SimpleMailMessage();
                message.setTo(email);
                message.setSubject("Nueva deuda registrada");
                message.setText("Se ha registrado una deuda por $" + event.getMonto() + " con vencimiento el " + event.getFechaVencimiento());
                mailSender.send(message);
            }
        } catch (Exception e) {
            e.printStackTrace();
        }
    }

    @Override
    @Transactional
    public void procesarPagoRegistrado(PaymentRegisteredEventDTO event) {
        Auditoria auditoria = new Auditoria();
        auditoria.setAccion("PAGO_REGISTRADO");
        auditoria.setEntidad("PAGO");
        auditoria.setEntidadId(event.getPagoId());
        auditoria.setUsuario("SISTEMA");
        auditoria.setFecha(LocalDateTime.now());
        auditoria.setDetalles(String.format("Monto: %.2f, Método: %s", event.getMonto(), event.getMetodo()));
        auditoriaRepository.save(auditoria);

        // Enviar notificación al cliente
        try {
            var response = customerClient.getCliente(event.getClienteId());
            if (response.getStatusCode().is2xxSuccessful() && response.getBody() != null) {
                String email = "cliente@example.com";
                SimpleMailMessage message = new SimpleMailMessage();
                message.setTo(email);
                message.setSubject("Pago registrado");
                message.setText("Se ha registrado un pago de $" + event.getMonto() + ".");
                mailSender.send(message);
            }
        } catch (Exception e) {
            e.printStackTrace();
        }
    }
}