package com.doctorya.services;

import com.doctorya.dtos.ProcesarRecordatoriosResponse;
import com.doctorya.dtos.RecordatorioCitaResponse;

import java.util.List;

// HU04 - Recibir recordatorios de citas medicas.
public interface IRecordatorioCitaService {

    // Envia los recordatorios pendientes de las citas activas que empiezan dentro de la ventana
    // de anticipacion. La ejecuta la tarea programada y tambien se puede lanzar a mano.
    ProcesarRecordatoriosResponse procesarPendientes();

    // Recordatorios registrados para una cita (para revisar envios y fallos).
    List<RecordatorioCitaResponse> consultarPorCita(Long citaId);
}
