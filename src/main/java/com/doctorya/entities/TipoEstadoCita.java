package com.doctorya.entities;

// Estados de una cita. Es la unica referencia a los ids del catalogo estados_cita (migraciones V7, V9 y V12):
// el resto del codigo usa este enum en lugar de numeros o textos sueltos.
public enum TipoEstadoCita {
    AGENDADA(1),
    CANCELADA(2),
    ASISTIDA(3),
    NO_ASISTIO(4);

    private final int id;

    TipoEstadoCita(int id) {
        this.id = id;
    }

    // Id de la fila en la tabla estados_cita.
    public int getId() {
        return id;
    }

    // Nombre guardado en estados_cita.nombre (coincide con el del enum).
    public String getNombre() {
        return name();
    }

    // true si el estado de la cita es este.
    public boolean es(EstadoCita estado) {
        return estado != null && getNombre().equals(estado.getNombre());
    }
}
