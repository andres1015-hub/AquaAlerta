package com.example.DisenoProductosServicios.Importacion;

import java.time.LocalDateTime;

/** Fila del archivo ya validada y convertida a sus tipos definitivos. */
public record LecturaImportada(int numeroFila, LocalDateTime fechaHora, double turbiedad, double ph) {
}
