package com.contabilidad.billing.dto;


import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;
import java.time.LocalDate;

@Data
@NoArgsConstructor
@AllArgsConstructor
public class FacturaResponse {
    private Long id;
    private Long deudaId;
    private String numeroFactura;
    private LocalDate fechaEmision;
    private Double monto;
    private String rutaArchivo;
}