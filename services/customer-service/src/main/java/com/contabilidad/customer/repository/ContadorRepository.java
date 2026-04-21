package com.contabilidad.customer.repository;

import com.contabilidad.customer.entity.Contador;
import org.springframework.data.jpa.repository.JpaRepository;

public interface ContadorRepository extends JpaRepository<Contador, Long> {}
