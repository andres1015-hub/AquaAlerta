package com.example.DisenoProductosServicios.Importacion;

import java.time.LocalDateTime;
import java.util.List;
import java.util.Set;

/**
 * Puerto de persistencia del importador. Separa la lógica de importación de JPA:
 * la implementación real vive en {@code ImportacionService}.
 */
public interface AlmacenLecturas {

    /** Fechas y horas ya guardadas (para el dispositivo elegido) dentro del rango indicado, ambos incluidos. */
    Set<LocalDateTime> fechasExistentes(LocalDateTime desde, LocalDateTime hasta);

    /** Guarda el lote completo en una única transacción: o se guardan todas o no se guarda ninguna. */
    void guardarLote(List<LecturaImportada> lote);
}
