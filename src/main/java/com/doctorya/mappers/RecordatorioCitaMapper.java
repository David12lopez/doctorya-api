package com.doctorya.mappers;

import com.doctorya.dtos.RecordatorioCitaResponse;
import com.doctorya.entities.RecordatorioCita;
import org.springframework.stereotype.Component;

// Convierte los recordatorios de cita (HU04) en la respuesta del API.
@Component
public class RecordatorioCitaMapper {

    public RecordatorioCitaResponse aRespuesta(RecordatorioCita r) {
        RecordatorioCitaResponse respuesta = new RecordatorioCitaResponse();
        respuesta.setId(r.getId());
        respuesta.setCitaId(r.getCita().getCitaId());
        respuesta.setTipo(r.getTipo().name());
        respuesta.setCanal(r.getCanal().name());
        respuesta.setEstado(r.getEstado().name());
        respuesta.setDestino(r.getDestino());
        respuesta.setContenido(r.getContenido());
        respuesta.setDetalleError(r.getDetalleError());
        respuesta.setIntentos(r.getIntentos());
        respuesta.setFechaRegistro(r.getFechaRegistro());
        return respuesta;
    }
}
