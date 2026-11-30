package com.example.DisenoProductosServicios.Importacion;

import java.text.Normalizer;
import java.util.List;
import java.util.Locale;
import java.util.Set;

/** Ubica las columnas obligatorias (fecha_hora, turbiedad, ph) a partir de la fila de encabezados. */
final class Encabezados {

    static final String COL_FECHA = "fecha_hora";
    static final String COL_TURBIEDAD = "turbiedad";
    static final String COL_PH = "ph";

    private static final Set<String> ALIAS_FECHA = Set.of("fecha_hora", "fechahora", "fecha_y_hora");
    private static final Set<String> ALIAS_TURBIEDAD = Set.of("turbiedad", "turbidez");
    private static final Set<String> ALIAS_PH = Set.of("ph");

    final int indiceFecha;
    final int indiceTurbiedad;
    final int indicePh;

    private Encabezados(int indiceFecha, int indiceTurbiedad, int indicePh) {
        this.indiceFecha = indiceFecha;
        this.indiceTurbiedad = indiceTurbiedad;
        this.indicePh = indicePh;
    }

    /** @throws ArchivoImportacionException si falta alguna columna obligatoria o está repetida */
    static Encabezados resolver(List<String> fila) {
        int fecha = -1;
        int turbiedad = -1;
        int ph = -1;
        for (int i = 0; i < fila.size(); i++) {
            String nombre = normalizar(fila.get(i));
            if (ALIAS_FECHA.contains(nombre)) {
                fecha = asignar(fecha, i, COL_FECHA);
            } else if (ALIAS_TURBIEDAD.contains(nombre)) {
                turbiedad = asignar(turbiedad, i, COL_TURBIEDAD);
            } else if (ALIAS_PH.contains(nombre)) {
                ph = asignar(ph, i, COL_PH);
            }
        }
        StringBuilder faltantes = new StringBuilder();
        if (fecha < 0) faltantes.append(COL_FECHA);
        if (turbiedad < 0) faltantes.append(faltantes.length() > 0 ? ", " : "").append(COL_TURBIEDAD);
        if (ph < 0) faltantes.append(faltantes.length() > 0 ? ", " : "").append(COL_PH);
        if (faltantes.length() > 0) {
            throw new ArchivoImportacionException(
                    "El archivo no tiene el formato esperado. Falta la columna: " + faltantes
                            + ". Los encabezados deben ser: " + COL_FECHA + ", " + COL_TURBIEDAD + ", " + COL_PH
                            + ". Descarga la plantilla para ver un ejemplo.");
        }
        return new Encabezados(fecha, turbiedad, ph);
    }

    private static int asignar(int actual, int indice, String nombre) {
        if (actual >= 0) {
            throw new ArchivoImportacionException("La columna \"" + nombre + "\" aparece repetida en los encabezados.");
        }
        return indice;
    }

    /** Minúsculas, sin tildes, sin BOM y con espacios/guiones convertidos en guion bajo. */
    static String normalizar(String texto) {
        if (texto == null) {
            return "";
        }
        String s = texto.replace("﻿", "").trim().toLowerCase(Locale.ROOT);
        s = Normalizer.normalize(s, Normalizer.Form.NFD).replaceAll("\\p{M}+", "");
        return s.replaceAll("[\\s\\-]+", "_");
    }
}
