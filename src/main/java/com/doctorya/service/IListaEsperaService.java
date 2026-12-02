package com.doctorya.service;

import com.doctorya.dto.EspecialidadResponse;
import com.doctorya.dto.HorarioLiberadoRequest;
import com.doctorya.dto.HorarioLiberadoResponse;
import com.doctorya.dto.InscribirListaEsperaRequest;
import com.doctorya.dto.InscribirListaEsperaResponse;
import com.doctorya.dto.OfertaResponse;
import com.doctorya.dto.SolicitudListaEsperaResponse;
import java.util.List;

public interface IListaEsperaService {

    List<EspecialidadResponse> listarEspecialidades();

    InscribirListaEsperaResponse inscribir(InscribirListaEsperaRequest request);

    // Lista ordenada por fecha de inscripcion; filtros opcionales.
    List<SolicitudListaEsperaResponse> listar(Integer especialidadId, Long medicoId);

    SolicitudListaEsperaResponse consultar(Long id);

    // El paciente sale voluntariamente de la lista.
    void cancelar(Long id);

    // Lo llama quien cancela una cita (modulo de citas) o un administrador.
    HorarioLiberadoResponse registrarHorarioLiberado(HorarioLiberadoRequest request);

    OfertaResponse consultarOferta(Long id);

    OfertaResponse aceptar(Long ofertaId);

    // Devuelve la nueva oferta enviada al siguiente paciente, o null si no hay mas.
    OfertaResponse rechazar(Long ofertaId);

    // Un paciente sigue en la lista mientras espera o tiene un horario ofrecido pendiente de respuesta.
    boolean estaActivoEnListaDeEspera(Integer pacienteId);

    // Ofertas sin respuesta a tiempo: se vencen y el horario pasa al siguiente.
    // La ejecuta automaticamente VencimientoOfertasJob.
    int procesarOfertasVencidas();
}
