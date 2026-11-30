package com.doctorya.controller;

import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/bienvenido")
public class BienvenidoController {

    // Permite comprobar que la API responde.
    @GetMapping
    public String bienvenido() {
        return "Bienvenido a doctorya.";
    }
}
