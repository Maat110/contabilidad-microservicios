package com.contabilidad.customer.repository;

import com.contabilidad.customer.entity.Cliente;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;

public interface ClienteRepository extends JpaRepository<Cliente, Long> {
    List<Cliente> findByContadorId(Long contadorId);
}