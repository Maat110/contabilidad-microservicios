package com.contabilidad.notification.client;

import org.springframework.cloud.openfeign.FeignClient;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.http.ResponseEntity;

@FeignClient(name = "customer-service")
public interface CustomerClient {
    @GetMapping("/api/clientes/{id}")
    ResponseEntity<?> getCliente(@PathVariable("id") Long id);
}
