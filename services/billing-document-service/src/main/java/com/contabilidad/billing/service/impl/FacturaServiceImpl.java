package com.contabilidad.billing.service.impl;

import com.contabilidad.billing.dto.FacturaRequest;
import com.contabilidad.billing.dto.FacturaResponse;
import com.contabilidad.billing.entity.Factura;
import com.contabilidad.billing.repository.FacturaRepository;
import com.contabilidad.billing.service.FacturaService;
import com.contabilidad.billing.service.MinioService;
import lombok.RequiredArgsConstructor;
import org.springframework.core.io.ByteArrayResource;
import org.springframework.core.io.Resource;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import java.io.InputStream;
import java.time.LocalDate;

@Service
@RequiredArgsConstructor
public class FacturaServiceImpl implements FacturaService {

    private final FacturaRepository facturaRepository;
    private final MinioService minioService;

    @Override
    @Transactional
    public FacturaResponse guardarFactura(FacturaRequest request) throws Exception {
        // Subir archivo a MinIO
        String rutaArchivo = minioService.uploadFile(request.getArchivo());

        // Guardar metadatos en BD
        Factura factura = new Factura();
        factura.setDeudaId(request.getDeudaId());
        factura.setRutaArchivo(rutaArchivo);
        factura.setNumeroFactura(request.getNumeroFactura());
        factura.setFechaEmision(LocalDate.now());
        factura.setMonto(request.getMonto());
        factura = facturaRepository.save(factura);

        return new FacturaResponse(
                factura.getId(),
                factura.getDeudaId(),
                factura.getNumeroFactura(),
                factura.getFechaEmision(),
                factura.getMonto(),
                factura.getRutaArchivo()
        );
    }

    @Override
    public Resource descargarFactura(Long id) throws Exception {
        Factura factura = facturaRepository.findById(id)
                .orElseThrow(() -> new RuntimeException("Factura no encontrada"));
        InputStream is = minioService.downloadFile(factura.getRutaArchivo());
        byte[] contenido = is.readAllBytes();
        return new ByteArrayResource(contenido);
    }
}