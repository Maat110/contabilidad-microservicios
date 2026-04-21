package com.contabilidad.accounting.service.impl;


import com.contabilidad.accounting.client.CustomerClient;
import com.contabilidad.accounting.dto.*;
import com.contabilidad.accounting.entity.*;
import com.contabilidad.accounting.event.DebtCreatedEvent;
import com.contabilidad.accounting.event.PaymentRegisteredEvent;
import com.contabilidad.accounting.repository.*;
import com.contabilidad.accounting.service.DeudaService;
import lombok.RequiredArgsConstructor;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.amqp.rabbit.core.RabbitTemplate;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.ResponseEntity;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import java.util.stream.Collectors;

@Service
@RequiredArgsConstructor
public class DeudaServiceImpl implements DeudaService {

    private final DeudaRepository deudaRepository;
    private final PagoRepository pagoRepository;
    private final PagoDeudaRepository pagoDeudaRepository;
    private final MovimientoContableRepository movimientoRepository;
    private final CustomerClient customerClient;
    private final RabbitTemplate rabbitTemplate;
    private static final Logger log = LoggerFactory.getLogger(DeudaServiceImpl.class);

    @Value("${rabbitmq.exchange.accounting}")
    private String exchange;

    @Override
    @Transactional
    public DeudaResponse registrarDeuda(DeudaRequest request) {
        // Validar que el cliente existe en customer-service
        ResponseEntity<?> response = customerClient.getCliente(request.getClienteId());
        if (!response.getStatusCode().is2xxSuccessful()) {
            throw new RuntimeException("Cliente no encontrado");
        }

        Deuda deuda = new Deuda();
        deuda.setClienteId(request.getClienteId());
        deuda.setMontoOriginal(request.getMontoOriginal());
        deuda.setSaldoPendiente(request.getMontoOriginal());
        deuda.setFechaEmision(request.getFechaEmision());
        deuda.setFechaVencimiento(request.getFechaVencimiento());
        deuda.setDescripcion(request.getDescripcion());
        deuda.setEstado("PENDIENTE");
        deuda = deudaRepository.save(deuda);

        // Registrar movimiento contable (ledger)
        MovimientoContable movimiento = new MovimientoContable();
        movimiento.setTipo("DEUDA");
        movimiento.setEntidadId(deuda.getId());
        movimiento.setMonto(deuda.getMontoOriginal());
        movimiento.setFecha(LocalDateTime.now());
        movimiento.setDescripcion("Registro de deuda #" + deuda.getId());
        movimientoRepository.save(movimiento);

        // Publicar evento
        DebtCreatedEvent event = new DebtCreatedEvent(
                deuda.getId(),
                deuda.getClienteId(),
                deuda.getMontoOriginal(),
                deuda.getFechaVencimiento(),
                deuda.getDescripcion()
        );
        rabbitTemplate.convertAndSend("notifications.queue", event);
        log.info("Evento debt.created enviado a la cola notifications.queue para deuda id: {}", deuda.getId());

        return new DeudaResponse(
                deuda.getId(),
                deuda.getClienteId(),
                deuda.getMontoOriginal(),
                deuda.getSaldoPendiente(),
                deuda.getFechaEmision(),
                deuda.getFechaVencimiento(),
                deuda.getDescripcion(),
                deuda.getEstado()
        );
    }

    @Override
    @Transactional
    public PagoResponse registrarPago(PagoRequest request) {
        // Validar cliente
        ResponseEntity<?> response = customerClient.getCliente(request.getClienteId());
        if (!response.getStatusCode().is2xxSuccessful()) {
            throw new RuntimeException("Cliente no encontrado");
        }

        // Obtener deudas pendientes del cliente, ordenadas por fecha de emisión (FIFO)
        List<Deuda> deudasPendientes = deudaRepository.findByClienteIdAndEstado(request.getClienteId(), "PENDIENTE");
        deudasPendientes.sort(Comparator.comparing(Deuda::getFechaEmision));

        List<Long> deudasIds = request.getDeudasIds();
        if (deudasIds == null || deudasIds.isEmpty()) {
            // Aplicar a todas las deudas pendientes por orden (FIFO)
            deudasIds = deudasPendientes.stream().map(Deuda::getId).collect(Collectors.toList());
        }

        BigDecimal montoRestante = request.getMonto();
        List<Long> deudasAfectadas = new ArrayList<>();

        // Aplicar pago a las deudas seleccionadas (parcial/total)
        for (Long deudaId : deudasIds) {
            Deuda deuda = deudaRepository.findById(deudaId)
                    .orElseThrow(() -> new RuntimeException("Deuda no encontrada: " + deudaId));
            if (!deuda.getClienteId().equals(request.getClienteId())) {
                throw new RuntimeException("La deuda no pertenece al cliente");
            }
            if (deuda.getEstado().equals("PAGADA")) continue;

            BigDecimal saldo = deuda.getSaldoPendiente();
            BigDecimal aplicar = montoRestante.min(saldo);
            montoRestante = montoRestante.subtract(aplicar);
            deuda.setSaldoPendiente(saldo.subtract(aplicar));
            if (deuda.getSaldoPendiente().compareTo(BigDecimal.ZERO) == 0) {
                deuda.setEstado("PAGADA");
            }
            deudaRepository.save(deuda);

            // Guardar relación pago-deuda
            PagoDeuda pagoDeuda = new PagoDeuda();
            pagoDeuda.setPagoId(null); // se asignará después de guardar pago
            pagoDeuda.setDeudaId(deudaId);
            pagoDeuda.setMontoAplicado(aplicar);
            // Guardar temporalmente, luego actualizar pagoId
            pagoDeuda = pagoDeudaRepository.save(pagoDeuda);
            deudasAfectadas.add(deudaId);

            // Movimiento contable por aplicación de pago
            MovimientoContable movimiento = new MovimientoContable();
            movimiento.setTipo("PAGO_APLICADO");
            movimiento.setEntidadId(deudaId);
            movimiento.setMonto(aplicar);
            movimiento.setFecha(LocalDateTime.now());
            movimiento.setDescripcion("Aplicación de pago a deuda #" + deudaId);
            movimientoRepository.save(movimiento);

            if (montoRestante.compareTo(BigDecimal.ZERO) == 0) break;
        }

        if (montoRestante.compareTo(BigDecimal.ZERO) > 0) {
            throw new RuntimeException("El monto del pago excede el total de las deudas pendientes");
        }

        // Registrar el pago principal
        Pago pago = new Pago();
        pago.setClienteId(request.getClienteId());
        pago.setMonto(request.getMonto());
        pago.setFechaPago(request.getFechaPago());
        pago.setMetodo(request.getMetodo());
        pago.setReferencia(request.getReferencia());
        pago = pagoRepository.save(pago);

        // Actualizar las relaciones PagoDeuda con el ID del pago
        for (Long deudaId : deudasAfectadas) {
            PagoDeuda pd = pagoDeudaRepository.findByDeudaIdAndPagoIdIsNull(deudaId)
                    .orElseThrow();
            pd.setPagoId(pago.getId());
            pagoDeudaRepository.save(pd);
        }

        // Movimiento contable del pago (ingreso)
        MovimientoContable movimientoPago = new MovimientoContable();
        movimientoPago.setTipo("PAGO_RECIBIDO");
        movimientoPago.setEntidadId(pago.getId());
        movimientoPago.setMonto(pago.getMonto());
        movimientoPago.setFecha(LocalDateTime.now());
        movimientoPago.setDescripcion("Registro de pago #" + pago.getId());
        movimientoRepository.save(movimientoPago);

        // Publicar evento
        PaymentRegisteredEvent event = new PaymentRegisteredEvent(
                pago.getId(),
                pago.getClienteId(),
                pago.getMonto(),
                pago.getFechaPago(),
                pago.getMetodo()
        );
        rabbitTemplate.convertAndSend("notifications.queue", event);
        log.info("Evento payment.registered enviado a la cola notifications.queue para pago id: {}", pago.getId());


        // Calcular saldo restante del cliente después del pago
        BigDecimal nuevoSaldo = calcularSaldoTotalCliente(request.getClienteId());

        return new PagoResponse(pago.getId(), pago.getMonto(), deudasAfectadas, nuevoSaldo);
    }

    @Override
    public SaldoResponse obtenerSaldoCliente(Long clienteId) {
        BigDecimal saldo = calcularSaldoTotalCliente(clienteId);
        return new SaldoResponse(clienteId, saldo);
    }

    @Override
    public List<DeudaResponse> listarDeudasPorCliente(Long clienteId) {
        List<Deuda> deudas = deudaRepository.findByClienteId(clienteId);
        return deudas.stream()
                .map(d -> new DeudaResponse(
                        d.getId(), d.getClienteId(), d.getMontoOriginal(),
                        d.getSaldoPendiente(), d.getFechaEmision(),
                        d.getFechaVencimiento(), d.getDescripcion(), d.getEstado()
                ))
                .collect(Collectors.toList());
    }

    private BigDecimal calcularSaldoTotalCliente(Long clienteId) {
        List<Deuda> deudas = deudaRepository.findByClienteId(clienteId);
        return deudas.stream()
                .map(Deuda::getSaldoPendiente)
                .reduce(BigDecimal.ZERO, BigDecimal::add);
    }
}