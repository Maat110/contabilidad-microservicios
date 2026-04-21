package com.contabilidad.notification.service;

import com.contabilidad.notification.dto.DebtCreatedEventDTO;
import com.contabilidad.notification.dto.PaymentRegisteredEventDTO;

public interface NotificationAuditService {
    void procesarDeudaCreada(DebtCreatedEventDTO event);
    void procesarPagoRegistrado(PaymentRegisteredEventDTO event);
}