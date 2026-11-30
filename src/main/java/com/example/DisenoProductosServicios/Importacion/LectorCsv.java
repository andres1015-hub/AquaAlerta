package com.example.DisenoProductosServicios.Importacion;

import org.apache.commons.csv.CSVFormat;
import org.apache.commons.csv.CSVParser;
import org.apache.commons.csv.CSVRecord;

import java.io.BufferedReader;
import java.io.IOException;
import java.io.InputStream;
import java.io.InputStreamReader;
import java.io.UncheckedIOException;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.List;

/**
 * Lector de archivos CSV (UTF-8) basado en Apache Commons CSV.
 * Detecta solo el separador (coma, punto y coma o tabulador) y tolera el BOM que agrega Excel.
 */
public class LectorCsv implements LectorTabular {

    private static final int LIMITE_LINEA_ENCABEZADO = 64 * 1024;

    @Override
    public void leer(InputStream entrada, ReceptorFilas receptor) throws IOException {
        try (BufferedReader lector = new BufferedReader(new InputStreamReader(entrada, StandardCharsets.UTF_8))) {
            lector.mark(LIMITE_LINEA_ENCABEZADO);
            String primeraLinea = lector.readLine();
            if (primeraLinea == null) {
                return; // archivo vacío: el importador lo informa
            }
            lector.reset();

            CSVFormat formato = CSVFormat.DEFAULT.builder()
                    .setDelimiter(detectarSeparador(primeraLinea))
                    .setIgnoreEmptyLines(false) // para que el número de fila coincida con el del archivo
                    .setTrim(true)
                    .build();

            try (CSVParser parser = CSVParser.parse(lector, formato)) {
                for (CSVRecord registro : parser) {
                    List<String> celdas = new ArrayList<>(registro.size());
                    for (String valor : registro) {
                        celdas.add(valor);
                    }
                    if (!celdas.isEmpty()) {
                        celdas.set(0, quitarBom(celdas.get(0)));
                    }
                    receptor.recibir((int) registro.getRecordNumber(), celdas);
                }
            } catch (UncheckedIOException | IllegalStateException e) {
                throw new ArchivoImportacionException(
                        "El archivo CSV está mal formado (revisa las comillas y los separadores).", e);
            }
        }
    }

    static char detectarSeparador(String linea) {
        int comas = contar(linea, ',');
        int puntoYComa = contar(linea, ';');
        int tabs = contar(linea, '\t');
        if (puntoYComa > comas && puntoYComa >= tabs) {
            return ';';
        }
        if (tabs > comas && tabs > puntoYComa) {
            return '\t';
        }
        return ',';
    }

    private static int contar(String texto, char c) {
        int n = 0;
        for (int i = 0; i < texto.length(); i++) {
            if (texto.charAt(i) == c) {
                n++;
            }
        }
        return n;
    }

    private static String quitarBom(String texto) {
        return texto != null && texto.startsWith("﻿") ? texto.substring(1) : texto;
    }
}
