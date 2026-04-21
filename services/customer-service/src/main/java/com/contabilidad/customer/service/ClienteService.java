package com.contabilidad.customer.service;

import com.contabilidad.customer.entity.Cliente;
import java.util.List;
import java.util.Optional;

public interface ClienteService {
    Cliente createCliente(Cliente cliente);
    List<Cliente> getAllClientes();
    Optional<Cliente> getClienteById(Long id);
}