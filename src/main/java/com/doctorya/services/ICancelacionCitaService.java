package com.doctorya.services;

import com.doctorya.dtos.CitaCanceladaResponse;

// Cancelacion basica de una cita: la HU04 necesita distinguir las citas canceladas para no
// enviarles recordatorios. La historia de cancelacion de citas puede ampliar estas reglas.
public interface ICancelacionCitaService {

    CitaCanceladaResponse cancelar(Long citaId);
}
