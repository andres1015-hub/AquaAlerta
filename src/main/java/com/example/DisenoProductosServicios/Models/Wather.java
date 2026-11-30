package com.example.DisenoProductosServicios.Models;

import jakarta.persistence.*;
import jakarta.validation.constraints.DecimalMax;
import jakarta.validation.constraints.DecimalMin;
import jakarta.validation.constraints.NotNull;
import lombok.AllArgsConstructor;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

import java.time.LocalDateTime;

@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor

@Entity
@Table(name="wather_cality")
public class Wather {
    public enum Alerta{
        ROJO, VERDE, AMARILLO
    }
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    @Column(name="id_agua",nullable = false)
    private Long idWather;

    @NotNull(message = "El nivel de pH es obligatorio")
    @DecimalMin(value = "0.0", message = "El pH no puede ser negativo")
    @DecimalMax(value = "14.0", message = "El pH no puede superar 14.0")
    @Column(name="nivel_PH",nullable = false)
    private Double phLevel;

    @NotNull(message = "El nivel de turbidez es obligatorio")
    @DecimalMin(value = "0.0", message = "La turbidez no puede ser negativa")
    @Column(name="nivel_Turbidez",nullable = false)
    private Double turbidityLevel;

    @NotNull(message = "El estado del semáforo es obligatorio")
    @Enumerated(EnumType.STRING)
    @Column(name = "semaforo",nullable = false)
    private Alerta alerts;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "id_dispositivo", nullable = false)
    @NotNull(message = "La medición debe pertenecer a un dispositivo")
    private DispositivoESP32 dispositivo;

    @Column(name = "fecha_registro")
    private LocalDateTime fechaRegistro;

    /** Registra automáticamente la fecha/hora de la medición antes de persistir. */
    @PrePersist
    public void prePersist() {
        if (fechaRegistro == null) {
            fechaRegistro = LocalDateTime.now();
        }
    }
}