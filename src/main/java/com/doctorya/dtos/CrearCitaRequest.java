package com.doctorya.dtos;

import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Positive;
import lombok.Data;
import tools.jackson.core.JsonParser;
import tools.jackson.core.JsonToken;
import tools.jackson.databind.DeserializationContext;
import tools.jackson.databind.ValueDeserializer;
import tools.jackson.databind.annotation.JsonDeserialize;
import java.time.LocalDateTime;
import java.time.format.DateTimeParseException;

@Data
public class CrearCitaRequest {
    @NotNull(message="El paciente es obligatorio") @Positive(message="El paciente no es válido")
    private Integer pacienteId;
    @NotNull(message="El médico es obligatorio") @Positive(message="El médico no es válido")
    private Long medicoId;
    @NotNull(message="La especialidad es obligatoria") @Positive(message="La especialidad no es válida")
    private Integer especialidadId;
    @NotNull(message="Fecha inválida")
    @JsonDeserialize(using=FechaCitaDeserializer.class)
    private LocalDateTime fechaHoraInicio;

    // Convierte la fecha del JSON. Si el formato o la fecha no son válidos, @NotNull responde el mismo mensaje.
    public static class FechaCitaDeserializer extends ValueDeserializer<LocalDateTime> {
        @Override
        public LocalDateTime deserialize(JsonParser parser, DeserializationContext context) {
            if (parser.currentToken() != JsonToken.VALUE_STRING) {
                parser.skipChildren();
                return null;
            }
            String valor = parser.getString();
            if (!valor.matches("[0-9]{4}-[0-9]{2}-[0-9]{2}T[0-9]{2}:[0-9]{2}:[0-9]{2}")) {
                return null;
            }
            try {
                return LocalDateTime.parse(valor);
            } catch (DateTimeParseException e) {
                return null;
            }
        }
    }
}