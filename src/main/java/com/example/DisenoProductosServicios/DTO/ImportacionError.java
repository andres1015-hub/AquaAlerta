package com.example.DisenoProductosServicios.DTO;

/** Una fila rechazada durante la importación: su número real en el archivo y el motivo. */
public record ImportacionError(int fila, String motivo) {
}
