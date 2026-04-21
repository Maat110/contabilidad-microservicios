package com.contabilidad.billing.entity;



import jakarta.persistence.*;
import lombok.Data;
import lombok.NoArgsConstructor;
import lombok.AllArgsConstructor;
import java.time.LocalDate;

@Entity
@Table(name = "facturas")
@Data
@NoArgsConstructor
@AllArgsConstructor
public class Factura {
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;
    private Long deudaId;
    private String rutaArchivo;     // ruta en MinIO (bucket/nombre)
    private String numeroFactura;
    private LocalDate fechaEmision;
    private Double monto;
}