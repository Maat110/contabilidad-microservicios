package com.contabilidad.billing.controller;

import com.contabilidad.billing.dto.FacturaRequest;
import com.contabilidad.billing.dto.FacturaResponse;
import com.contabilidad.billing.service.FacturaService;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpHeaders;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.multipart.MultipartFile;

@RestController
@RequestMapping("/api/facturas")
@RequiredArgsConstructor
public class FacturaController {

    private final FacturaService facturaService;

    @PostMapping
    public ResponseEntity<?> subirFactura(
            @RequestParam Long deudaId,
            @RequestPart("archivo") MultipartFile archivo,  // Cambiado a @RequestPart
            @RequestParam String numeroFactura,
            @RequestParam Double monto) {
        try {
            FacturaRequest request = new FacturaRequest();
            request.setDeudaId(deudaId);
            request.setArchivo(archivo);
            request.setNumeroFactura(numeroFactura);
            request.setMonto(monto);
            FacturaResponse response = facturaService.guardarFactura(request);
            return ResponseEntity.ok(response);
        } catch (Exception e) {
            return ResponseEntity.internalServerError().body("Error: " + e.getMessage());
        }
    }

    @GetMapping("/{id}/descargar")
    public ResponseEntity<byte[]> descargarFactura(@PathVariable Long id) {
        try {
            var resource = facturaService.descargarFactura(id);
            byte[] contenido = resource.getContentAsByteArray();
            return ResponseEntity.ok()
                    .header(HttpHeaders.CONTENT_DISPOSITION, "attachment; filename=factura_" + id + ".pdf")
                    .contentType(MediaType.APPLICATION_PDF)
                    .body(contenido);
        } catch (Exception e) {
            return ResponseEntity.internalServerError().build();
        }
    }
}