package com.doctorya.services.impl;

import com.doctorya.dtos.ProcesarRecordatoriosResponse;
import com.doctorya.dtos.RecordatorioCitaResponse;
import com.doctorya.entities.*;
import com.doctorya.mappers.RecordatorioCitaMapper;
import com.doctorya.repositories.ICitaRepository;
import com.doctorya.repositories.IRecordatorioCitaRepository;
import com.doctorya.services.DatosRecordatorio;
import com.doctorya.services.IEnvioSms;
import com.doctorya.services.IRecordatorioCitaService;
import com.doctorya.services.PlantillaRecordatorio;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.ObjectProvider;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.HttpStatus;
import org.springframework.mail.SimpleMailMessage;
import org.springframework.mail.javamail.JavaMailSender;
import org.springframework.stereotype.Service;
import org.springframework.web.server.ResponseStatusException;

import java.time.Clock;
import java.time.LocalDateTime;
import java.util.List;

// HU04 - Recordatorios de citas medicas por correo y SMS.
// Cada cita activa que empieza dentro de las proximas N horas (24 por defecto) recibe un
// recordatorio por canal. Lo enviado queda en recordatorios_cita, asi una cita no recibe el
// mismo recordatorio dos veces y los fallos quedan disponibles para revisarlos.
@Slf4j
@Service
public class RecordatorioCitaServiceImpl implements IRecordatorioCitaService {

    static final String ESTADO_ACTIVA = "AGENDADA";
    private static final int MAX_DETALLE = 500;

    private final ICitaRepository citaRepository;
    private final IRecordatorioCitaRepository recordatorioRepository;
    private final PlantillaRecordatorio plantilla;
    private final ObjectProvider<JavaMailSender> mailSender;
    private final IEnvioSms envioSms;
    private final RecordatorioCitaMapper mapper;
    private final Clock reloj;
    private final int horasAnticipacion;
    private final int maxIntentos;
    private final String remitente;

    public RecordatorioCitaServiceImpl(ICitaRepository citaRepository,
                                       IRecordatorioCitaRepository recordatorioRepository,
                                       PlantillaRecordatorio plantilla,
                                       ObjectProvider<JavaMailSender> mailSender,
                                       IEnvioSms envioSms,
                                       RecordatorioCitaMapper mapper,
                                       Clock reloj,
                                       @Value("${recordatorios.horas-anticipacion:24}") int horasAnticipacion,
                                       @Value("${recordatorios.max-intentos:3}") int maxIntentos,
                                       @Value("${recordatorios.correo-remitente:no-responder@doctorya.com}") String remitente) {
        this.citaRepository = citaRepository;
        this.recordatorioRepository = recordatorioRepository;
        this.plantilla = plantilla;
        this.mailSender = mailSender;
        this.envioSms = envioSms;
        this.mapper = mapper;
        this.reloj = reloj;
        this.horasAnticipacion = horasAnticipacion;
        this.maxIntentos = maxIntentos;
        this.remitente = remitente;
    }

    // synchronized: la tarea programada y la ejecucion manual no deben enviar a la vez el mismo
    // recordatorio. Los envios no van dentro de una transaccion para no bloquear la base mientras
    // responde el servidor de correo.
    @Override
    public synchronized ProcesarRecordatoriosResponse procesarPendientes() {
        LocalDateTime ahora = LocalDateTime.now(reloj);
        List<Long> citas = recordatorioRepository.idsDeCitasEnVentana(
                ESTADO_ACTIVA, ahora, ahora.plusHours(horasAnticipacion));
        Conteo conteo = new Conteo();
        for (Long citaId : citas) {
            try {
                procesarCita(citaId, conteo);
            } catch (RuntimeException e) {
                // Un error con una cita no detiene los recordatorios de las demas (criterio 7).
                log.error("Error inesperado al procesar los recordatorios de la cita {}", citaId, e);
                conteo.fallidos++;
            }
        }
        String mensaje = citas.isEmpty()
                ? "No hay citas próximas pendientes de recordatorio"
                : "Revisión de recordatorios completada";
        return new ProcesarRecordatoriosResponse(mensaje, citas.size(),
                conteo.enviados, conteo.fallidos, conteo.sinContacto);
    }

    @Override
    public List<RecordatorioCitaResponse> consultarPorCita(Long citaId) {
        if (!citaRepository.existsById(citaId)) {
            throw new ResponseStatusException(HttpStatus.NOT_FOUND, "Cita no encontrada");
        }
        return recordatorioRepository.findByCita_CitaIdOrderByIdAsc(citaId).stream()
                .map(mapper::aRespuesta)
                .toList();
    }

    private void procesarCita(Long citaId, Conteo conteo) {
        // Criterios 5 y 6: se vuelve a leer la cita justo antes de enviar. Si la cancelaron o
        // ya empezo, no se envia nada.
        Cita cita = citaRepository.findById(citaId).orElse(null);
        if (cita == null
                || !ESTADO_ACTIVA.equals(cita.getEstado().getNombre())
                || !cita.getFechaHoraInicio().isAfter(LocalDateTime.now(reloj))
                || !cita.getPaciente().isActivo()) {
            return;
        }
        Paciente paciente = cita.getPaciente();
        Medico medico = cita.getMedico();
        DatosRecordatorio datos = new DatosRecordatorio(
                paciente.getNombres() + " " + paciente.getApellidos(),
                paciente.getEmail(),
                paciente.getTelefono(),
                cita.getEspecialidad().getNombre(),
                medico.getNombres() + " " + medico.getApellidos(),
                cita.getFechaHoraInicio());

        for (CanalRecordatorio canal : CanalRecordatorio.values()) {
            enviarSiCorresponde(cita, canal, datos, conteo);
        }
    }

    // Envia por un canal si aun no se hizo, o si fallo y quedan intentos.
    private void enviarSiCorresponde(Cita cita, CanalRecordatorio canal, DatosRecordatorio datos,
                                     Conteo conteo) {
        RecordatorioCita registro = recordatorioRepository
                .findByCita_CitaIdAndTipoAndCanal(cita.getCitaId(), TipoRecordatorio.ANTICIPACION_24H, canal)
                .orElse(null);
        if (registro != null
                && (registro.getEstado() != EstadoRecordatorio.FALLIDO || registro.getIntentos() >= maxIntentos)) {
            return;
        }
        if (registro == null) {
            registro = new RecordatorioCita();
            registro.setCita(cita);
            registro.setTipo(TipoRecordatorio.ANTICIPACION_24H);
            registro.setCanal(canal);
        }

        Resultado resultado = canal == CanalRecordatorio.EMAIL ? enviarCorreo(datos) : enviarSms(datos);

        registro.setEstado(resultado.estado());
        registro.setDestino(resultado.destino());
        registro.setContenido(resultado.contenido());
        registro.setDetalleError(recortar(resultado.detalle()));
        registro.setIntentos(registro.getIntentos() + 1);
        registro.setFechaRegistro(LocalDateTime.now(reloj));
        recordatorioRepository.save(registro);

        switch (resultado.estado()) {
            case ENVIADO, SIMULADO -> conteo.enviados++;
            case FALLIDO -> conteo.fallidos++;
            case SIN_CONTACTO -> conteo.sinContacto++;
        }
    }

    // Criterio 2: correo al email registrado por el paciente.
    private Resultado enviarCorreo(DatosRecordatorio datos) {
        String destino = datos.correoPaciente();
        String cuerpo = plantilla.cuerpoCorreo(datos);
        if (vacio(destino)) {
            log.warn("Recordatorio por correo no enviado: el paciente {} no tiene correo registrado",
                    datos.nombrePaciente());
            return new Resultado(EstadoRecordatorio.SIN_CONTACTO, null, cuerpo,
                    "El paciente no tiene correo registrado");
        }
        JavaMailSender sender = mailSender.getIfAvailable();
        if (sender == null) {
            log.info("Recordatorio (correo simulado) para {}:\n{}", destino, cuerpo);
            return new Resultado(EstadoRecordatorio.SIMULADO, destino, cuerpo, null);
        }
        try {
            SimpleMailMessage correo = new SimpleMailMessage();
            correo.setFrom(remitente);
            correo.setTo(destino);
            correo.setSubject(plantilla.asuntoCorreo());
            correo.setText(cuerpo);
            sender.send(correo);
            return new Resultado(EstadoRecordatorio.ENVIADO, destino, cuerpo, null);
        } catch (RuntimeException e) {
            // Criterio 7: el fallo queda en el log y en el registro del recordatorio.
            log.error("No se pudo enviar el recordatorio por correo a {}", destino, e);
            return new Resultado(EstadoRecordatorio.FALLIDO, destino, cuerpo, describir(e));
        }
    }

    // Criterio 2: SMS al telefono registrado por el paciente.
    private Resultado enviarSms(DatosRecordatorio datos) {
        String destino = datos.telefonoPaciente();
        String texto = plantilla.textoSms(datos);
        if (vacio(destino)) {
            log.warn("Recordatorio por SMS no enviado: el paciente {} no tiene teléfono registrado",
                    datos.nombrePaciente());
            return new Resultado(EstadoRecordatorio.SIN_CONTACTO, null, texto,
                    "El paciente no tiene teléfono registrado");
        }
        try {
            envioSms.enviar(destino, texto);
            EstadoRecordatorio estado = envioSms.esSimulado()
                    ? EstadoRecordatorio.SIMULADO : EstadoRecordatorio.ENVIADO;
            return new Resultado(estado, destino, texto, null);
        } catch (RuntimeException e) {
            log.error("No se pudo enviar el recordatorio por SMS a {}", destino, e);
            return new Resultado(EstadoRecordatorio.FALLIDO, destino, texto, describir(e));
        }
    }

    private String describir(RuntimeException e) {
        return e.getMessage() == null ? e.getClass().getSimpleName() : e.getMessage();
    }

    private String recortar(String texto) {
        return texto == null || texto.length() <= MAX_DETALLE ? texto : texto.substring(0, MAX_DETALLE);
    }

    private boolean vacio(String valor) {
        return valor == null || valor.isBlank();
    }

    private record Resultado(EstadoRecordatorio estado, String destino, String contenido, String detalle) {
    }

    private static final class Conteo {
        private int enviados;
        private int fallidos;
        private int sinContacto;
    }
}
