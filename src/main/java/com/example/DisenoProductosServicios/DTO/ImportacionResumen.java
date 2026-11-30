package com.example.DisenoProductosServicios.DTO;

import java.util.List;

/**
 * Resultado de una importación masiva.
 *
 * Siempre se cumple: registrosGuardados + filasRechazadas == totalFilas.
 *
 * @param nombreArchivo      nombre del archivo procesado
 * @param dispositivo        nombre/MAC del dispositivo al que se asignaron las lecturas (puede ser null)
 * @param totalFilas         filas de datos encontradas (sin contar encabezados ni filas totalmente vacías)
 * @param filasValidas       filas que superaron todas las validaciones y no estaban repetidas
 * @param registrosGuardados lecturas guardadas correctamente en la base de datos
 * @param filasRechazadas    filas no guardadas (validación, repetidas o error al guardar)
 * @param errores            detalle de cada fila rechazada, ordenado por número de fila
 */
public record ImportacionResumen(String nombreArchivo,
                                 String dispositivo,
                                 int totalFilas,
                                 int filasValidas,
                                 int registrosGuardados,
                                 int filasRechazadas,
                                 List<ImportacionError> errores) {

    public ImportacionResumen conDispositivo(String nombreDispositivo) {
        return new ImportacionResumen(nombreArchivo, nombreDispositivo, totalFilas, filasValidas,
                registrosGuardados, filasRechazadas, errores);
    }

    public boolean tieneErrores() {
        return filasRechazadas > 0;
    }
}
