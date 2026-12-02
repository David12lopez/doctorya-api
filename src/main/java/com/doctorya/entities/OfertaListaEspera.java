package com.doctorya.entities;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.ManyToOne;
import jakarta.persistence.Table;
import jakarta.persistence.UniqueConstraint;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

import java.time.LocalDateTime;

// Ofrecimiento de un horario liberado a un paciente de la lista (HU06).
@Entity
@Table(
        name = "ofertas_lista_espera",
        uniqueConstraints = {
                // Un mismo horario no se ofrece dos veces a la misma solicitud.
                @UniqueConstraint(
                        name = "uk_oferta_horario_solicitud",
                        columnNames = {"horario_id", "solicitud_id"}
                )
        }
)
@Getter
@Setter
@NoArgsConstructor
public class OfertaListaEspera {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @ManyToOne(optional = false)
    @JoinColumn(name = "horario_id", nullable = false)
    private HorarioLiberado horario;

    @ManyToOne(optional = false)
    @JoinColumn(name = "solicitud_id", nullable = false)
    private SolicitudListaEspera solicitud;

    @Column(name = "fecha_envio", nullable = false)
    private LocalDateTime fechaEnvio;

    // Hasta esta fecha el paciente puede aceptar o rechazar.
    @Column(name = "fecha_limite", nullable = false)
    private LocalDateTime fechaLimite;

    @Column(name = "fecha_respuesta")
    private LocalDateTime fechaRespuesta;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 20)
    private EstadoOferta estado;

    // EMAIL cuando se envio correo; SIMULADA cuando no hay servidor de correo configurado.
    @Column(name = "canal_notificacion", nullable = false, length = 20)
    private String canalNotificacion;
}
