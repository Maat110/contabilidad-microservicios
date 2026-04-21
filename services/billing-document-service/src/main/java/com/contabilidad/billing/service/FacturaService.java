package com.contabilidad.billing.service;

import com.contabilidad.billing.dto.FacturaRequest;
import com.contabilidad.billing.dto.FacturaResponse;
import org.springframework.core.io.Resource;

public interface FacturaService {
    FacturaResponse guardarFactura(FacturaRequest request) throws Exception;
    Resource descargarFactura(Long id) throws Exception;
}