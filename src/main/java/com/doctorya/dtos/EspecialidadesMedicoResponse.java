package com.doctorya.dtos;

import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.util.List;

@Data
@NoArgsConstructor
@AllArgsConstructor
public class EspecialidadesMedicoResponse {

    private String mensaje;
    private List<EspecialidadResponse> especialidades;
}
