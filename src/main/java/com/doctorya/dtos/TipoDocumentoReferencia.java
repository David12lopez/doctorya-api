package com.doctorya.dtos;

import lombok.Data;
import lombok.NoArgsConstructor;

// Tipo de documento elegido al crear o editar un paciente: basta con su id ({"id": 1}).
@Data
@NoArgsConstructor
public class TipoDocumentoReferencia {

    private Integer id;
}
