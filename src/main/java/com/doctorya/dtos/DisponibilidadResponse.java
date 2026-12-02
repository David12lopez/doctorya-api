package com.doctorya.dtos;

import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.util.List;

@Data
@NoArgsConstructor
@AllArgsConstructor
public class DisponibilidadResponse {

    // Solo trae texto cuando no hay ningun espacio disponible (HU02, criterio 7).
    private String mensaje;
    private List<EspacioDisponibleResponse> espacios;
}
