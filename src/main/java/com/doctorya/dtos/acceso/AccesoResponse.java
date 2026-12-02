package com.doctorya.dtos.acceso;

import java.util.List;

// "rol" es null cuando al profesional aun no se le asigna uno.
// "permisos" son los efectivos: vacios si el acceso esta desactivado.
public record AccesoResponse(Long medicoId, String rol, boolean activo, List<String> permisos) {
}
