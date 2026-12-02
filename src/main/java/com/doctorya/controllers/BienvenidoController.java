package com.doctorya.controllers;

import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/bienvenido")
public class BienvenidoController {

    // Permite comprobar que la API responde.
    @GetMapping
    public String bienvenido() {
        return "Bienvenido a doctorya.";
    }
}
