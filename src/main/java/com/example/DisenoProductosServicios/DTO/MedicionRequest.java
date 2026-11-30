package com.example.DisenoProductosServicios.DTO;

import jakarta.validation.constraints.DecimalMax;
import jakarta.validation.constraints.DecimalMin;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Pattern;

/**
 * Cuerpo JSON que envía el dispositivo ESP32 al reportar una medición.
 */
public record MedicionRequest(
        @NotBlank(message = "La dirección MAC del dispositivo es obligatoria")
        @Pattern(regexp = "^([0-9A-Fa-f]{2}[:-]){5}[0-9A-Fa-f]{2}$",
                message = "Formato de MAC inválido (ej. AA:BB:CC:DD:EE:FF)")
        String macAddress,

        @NotNull(message = "El nivel de pH es obligatorio")
        @DecimalMin(value = "0.0", message = "El pH no puede ser negativo")
        @DecimalMax(value = "14.0", message = "El pH no puede superar 14.0")
        Double phLevel,

        @NotNull(message = "El nivel de turbidez es obligatorio")
        @DecimalMin(value = "0.0", message = "La turbidez no puede ser negativa")
        Double turbidityLevel,

        String alerts
) {
}