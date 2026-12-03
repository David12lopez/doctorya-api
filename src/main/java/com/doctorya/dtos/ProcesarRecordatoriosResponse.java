package com.doctorya.dtos;

import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;

// Resumen de una revision de recordatorios (HU04).
@Data
@NoArgsConstructor
@AllArgsConstructor
public class ProcesarRecordatoriosResponse {

    private String mensaje;
    // Citas activas que empiezan dentro de la ventana de anticipacion.
    private int citasRevisadas;
    // Recordatorios entregados o simulados en esta revision.
    private int recordatoriosEnviados;
    // Recordatorios que fallaron en esta revision (quedan registrados para revisarlos).
    private int recordatoriosFallidos;
    // Recordatorios no enviados porque el paciente no tiene el dato de contacto.
    private int sinDatoDeContacto;
}
