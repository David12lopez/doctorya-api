package com.doctorya.services;

// Se publica cuando una oferta de la lista de espera queda guardada; el aviso al paciente
// se envia despues del commit (EnvioOfertaListaEspera).
public record OfertaListaEsperaCreada(Long ofertaId) {}
