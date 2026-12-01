package com.vetSystem.turno.adapter.out.feign;

import org.springframework.cloud.openfeign.FeignClient;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;

@FeignClient(name = "ms-duenio")
public interface DuenioFeignClient {

    @GetMapping(value = "/api/duenios/{id}", produces = "application/json")
    DuenioResponse findById(@PathVariable("id") Long id);
}
