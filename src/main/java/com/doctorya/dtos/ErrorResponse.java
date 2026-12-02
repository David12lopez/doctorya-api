package com.doctorya.dtos;

import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;

//Estructura para los mensajes de error
@Data
@NoArgsConstructor
@AllArgsConstructor
public class ErrorResponse {

    private String mensaje;
}