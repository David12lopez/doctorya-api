package com.doctorya.services;

import com.doctorya.entity.Paciente;

import java.util.List;

public interface IPacienteService {

    List<Paciente> findAll();

    Paciente findById(Integer id);

    Paciente save(Paciente paciente);

    Paciente update(Integer id, Paciente paciente);

    Paciente patch(Integer id, Paciente paciente);

    void deleteById(Integer id);
}
