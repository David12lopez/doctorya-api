package com.doctorya.service;

import com.doctorya.dto.CrearMedicoRequest;
import com.doctorya.dto.CrearMedicoResponse;
import com.doctorya.dto.MedicoResponse;
import com.doctorya.entity.Medico;
import com.doctorya.entity.PaisTelefono;
import com.doctorya.entity.TipoDocumento;
import com.doctorya.repository.MedicoRepository;
import com.doctorya.repository.PaisTelefonoRepository;
import com.doctorya.repository.TipoDocumentoRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;

@Service
@RequiredArgsConstructor
public class MedicoService {

    // Repositorios necesarios para acceder a la base de datos.
    private final MedicoRepository medicoRepository;
    private final TipoDocumentoRepository tipoDocumentoRepository;
    private final PaisTelefonoRepository paisTelefonoRepository;

    // Ejecuta el registro dentro de una transaccion.
    @Transactional
    public CrearMedicoResponse crear(CrearMedicoRequest request) {

        // Verifica que el tipo de documento exista en el catalogo.
        TipoDocumento tipoDocumento = tipoDocumentoRepository
                .findById(request.getTipoDocumentoId())
                .orElseThrow(() -> new ResponseStatusException(
                        HttpStatus.BAD_REQUEST,
                        "Datos inválidos"
                ));

        // Verifica que el pais exista en el catalogo.
        PaisTelefono paisTelefono = paisTelefonoRepository
                .findById(request.getPaisTelefonoId())
                .orElseThrow(() -> new ResponseStatusException(
                        HttpStatus.BAD_REQUEST,
                        "Datos inválidos"
                ));

        // Comprueba si el documento ya esta registrado.
        boolean documentoExiste = medicoRepository
                .existsByTipoDocumento_IdAndNumeroDocumento(
                        request.getTipoDocumentoId(),
                        request.getNumeroDocumento()
                );

        // Comprueba si el registro profesional ya esta registrado.
        boolean registroExiste = medicoRepository
                .existsByRegistroMedico(request.getRegistroMedico());

        if (documentoExiste || registroExiste) {
            throw new ResponseStatusException(
                    HttpStatus.CONFLICT,
                    "Médico ya existente"
            );
        }

        // Convierte los datos de entrada en una entidad.
        Medico medico = new Medico();
        medico.setNombres(request.getNombres());
        medico.setApellidos(request.getApellidos());
        medico.setTipoDocumento(tipoDocumento);
        medico.setNumeroDocumento(request.getNumeroDocumento());
        medico.setCorreo(request.getCorreo());
        medico.setPaisTelefono(paisTelefono);
        medico.setTelefono(request.getTelefono());
        medico.setRegistroMedico(request.getRegistroMedico());
        medico.setFormacion(request.getFormacion());

        // Guarda el medico y obtiene el identificador generado.
        Medico guardado = medicoRepository.save(medico);

        // Construye la respuesta acordada para la creacion.
        return new CrearMedicoResponse(
                "Médico creado",
                guardado.getId(),
                guardado.getNombres() + " " + guardado.getApellidos()
        );
    }

    // Consulta sin realizar modificaciones en la base de datos.
    @Transactional(readOnly = true)
    public MedicoResponse consultarPorId(Long id) {

        // Busca el medico e informa que no existe.
        Medico medico = medicoRepository.findById(id)
                .orElseThrow(() -> new ResponseStatusException(
                        HttpStatus.NOT_FOUND,
                        "Médico no encontrado"
                ));

        // Construye la respuesta con los nombres de los catalogos.
        MedicoResponse response = new MedicoResponse();
        response.setId(medico.getId());
        response.setNombres(medico.getNombres());
        response.setApellidos(medico.getApellidos());
        response.setTipoDocumento(medico.getTipoDocumento().getNombre());
        response.setNumeroDocumento(medico.getNumeroDocumento());
        response.setCorreo(medico.getCorreo());
        response.setPaisTelefono(medico.getPaisTelefono().getNombre());
        response.setIndicativoPais(
                medico.getPaisTelefono().getIndicativoPais()
        );
        response.setTelefono(medico.getTelefono());
        response.setRegistroMedico(medico.getRegistroMedico());
        response.setFormacion(medico.getFormacion());

        return response;
    }
}