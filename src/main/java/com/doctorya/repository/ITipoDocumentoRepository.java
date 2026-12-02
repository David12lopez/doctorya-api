package com.doctorya.repository;

import com.doctorya.entity.TipoDocumento;
import org.springframework.data.jpa.repository.JpaRepository;

// Permite consultar los tipos de documento almacenados.
public interface ITipoDocumentoRepository
        extends JpaRepository<TipoDocumento, Integer> {
}