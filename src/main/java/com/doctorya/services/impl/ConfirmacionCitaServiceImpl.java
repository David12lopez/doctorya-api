package com.doctorya.services.impl;

import com.doctorya.dtos.ConfirmacionCita;
import com.doctorya.services.IConfirmacionCitaService;
import com.doctorya.services.PlantillaConfirmacion;
import lombok.extern.slf4j.Slf4j;
import com.doctorya.services.ICorreoService;
import org.springframework.stereotype.Service;

// Confirma al paciente que su cita fue agendada (HU03).
// Correo: si hay servidor configurado (spring.mail.host) lo envia; si no, queda en el log.
// SMS: simulado, siempre queda en el log.
@Slf4j
@Service
public class ConfirmacionCitaServiceImpl implements IConfirmacionCitaService {

    private final ICorreoService correoService;
    private final PlantillaConfirmacion plantilla;

    public ConfirmacionCitaServiceImpl(ICorreoService correoService, PlantillaConfirmacion plantilla) {
        this.correoService = correoService;
        this.plantilla = plantilla;
    }

    @Override
    public void confirmar(ConfirmacionCita datos) {
        enviarCorreo(datos);
        enviarSms(datos);
    }

    @Override
    public String enviarCorreo(ConfirmacionCita datos) {
        // Criterio 5: solo se envia si el paciente tiene el dato de contacto registrado.
        if (vacio(datos.correoPaciente())) {
            log.warn("Confirmacion por correo no enviada: el paciente no tiene correo registrado");
            return NO_ENVIADO;
        }

        String asunto = plantilla.asuntoCorreo();
        String cuerpo = plantilla.cuerpoCorreo(datos);

        if (!correoService.estaConfigurado()) {
            log.info("Confirmacion (correo simulado) para {}:\n{}", datos.correoPaciente(), cuerpo);
            return SIMULADO;
        }

        try {
            correoService.enviar(datos.correoPaciente(), asunto, cuerpo);
            return ENVIADO;
        } catch (RuntimeException e) {
            // Criterio 6: el fallo queda registrado y se puede volver a llamar para reintentar.
            log.error("No se pudo enviar la confirmacion por correo a {}", datos.correoPaciente(), e);
            return NO_ENVIADO;
        }
    }

    @Override
    public String enviarSms(ConfirmacionCita datos) {
        if (vacio(datos.telefonoPaciente())) {
            log.warn("Confirmacion por SMS no enviada: el paciente no tiene telefono registrado");
            return NO_ENVIADO;
        }
        log.info("Confirmacion (SMS simulado) para {}: {}", datos.telefonoPaciente(), plantilla.textoSms(datos));
        return SIMULADO;
    }

    private boolean vacio(String valor) {
        return valor == null || valor.isBlank();
    }
}
