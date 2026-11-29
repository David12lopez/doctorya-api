package com.doctorya.repository;

import com.doctorya.entity.TipoDocumento;
import org.springframework.data.jpa.repository.JpaRepository;

// Permite consultar los tipos de documento almacenados.
public interface TipoDocumentoRepository
        extends JpaRepository<TipoDocumento, Integer> {
}