package com.doctorya.dtos.acceso;

import java.util.List;

public record RolResponse(Integer id, String nombre, String descripcion, List<String> permisos) {
}
