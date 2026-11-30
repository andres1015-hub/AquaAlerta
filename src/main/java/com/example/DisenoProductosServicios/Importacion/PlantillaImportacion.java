package com.example.DisenoProductosServicios.Importacion;

import org.apache.poi.ss.usermodel.Cell;
import org.apache.poi.ss.usermodel.CellStyle;
import org.apache.poi.ss.usermodel.CreationHelper;
import org.apache.poi.ss.usermodel.Font;
import org.apache.poi.ss.usermodel.Row;
import org.apache.poi.ss.usermodel.Sheet;
import org.apache.poi.xssf.usermodel.XSSFWorkbook;

import java.io.ByteArrayOutputStream;
import java.io.IOException;
import java.io.UncheckedIOException;
import java.nio.charset.StandardCharsets;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.List;

/**
 * Genera las plantillas de importación (CSV y XLSX) con EXACTAMENTE las columnas que espera el sistema
 * y algunas filas de ejemplo válidas.
 */
public class PlantillaImportacion {

    public static final String NOMBRE_CSV = "plantilla_importacion.csv";
    public static final String NOMBRE_XLSX = "plantilla_importacion.xlsx";

    private static final List<String> ENCABEZADOS =
            List.of(Encabezados.COL_FECHA, Encabezados.COL_TURBIEDAD, Encabezados.COL_PH);

    private record Ejemplo(LocalDateTime fechaHora, double turbiedad, double ph) {
    }

    private static final List<Ejemplo> EJEMPLOS = List.of(
            new Ejemplo(LocalDateTime.of(2026, 11, 1, 8, 0, 0), 2.4, 7.2),
            new Ejemplo(LocalDateTime.of(2026, 11, 1, 12, 0, 0), 3.1, 7.4),
            new Ejemplo(LocalDateTime.of(2026, 11, 1, 16, 0, 0), 4.8, 7.1),
            new Ejemplo(LocalDateTime.of(2026, 11, 1, 20, 0, 0), 6.2, 7.9));

    private static final DateTimeFormatter FORMATO_TEXTO = DateTimeFormatter.ofPattern("yyyy-MM-dd HH:mm:ss");

    private static final List<String> INSTRUCCIONES = List.of(
            "INSTRUCCIONES DE IMPORTACIÓN",
            "",
            "1. Usa la hoja \"Lecturas\" y no cambies los nombres de las columnas de la fila 1.",
            "2. Borra las 4 filas de ejemplo antes de cargar tus propios datos.",
            "3. fecha_hora: fecha y hora de la medición. Ejemplo: 2026-11-01 08:30:00 (también se acepta 01/11/2026 08:30).",
            "4. turbiedad: claridad del agua. Número igual o mayor que 0 (ejemplo: 3.5).",
            "5. ph: acidez del agua. Número entre 0 y 14 (ejemplo: 7.2).",
            "6. Cada fila es una medición. Las filas con errores se rechazan y las demás se guardan.");

    /** Plantilla CSV (UTF-8, separada por comas). */
    public byte[] csv() {
        StringBuilder sb = new StringBuilder();
        sb.append(String.join(",", ENCABEZADOS)).append("\r\n");
        for (Ejemplo e : EJEMPLOS) {
            sb.append(e.fechaHora().format(FORMATO_TEXTO)).append(',')
                    .append(e.turbiedad()).append(',')
                    .append(e.ph()).append("\r\n");
        }
        return sb.toString().getBytes(StandardCharsets.UTF_8);
    }

    /** Plantilla Excel (.xlsx): hoja "Lecturas" con los datos de ejemplo y hoja "Instrucciones". */
    public byte[] xlsx() {
        try (XSSFWorkbook libro = new XSSFWorkbook(); ByteArrayOutputStream salida = new ByteArrayOutputStream()) {
            CreationHelper ayuda = libro.getCreationHelper();
            Font negrita = libro.createFont();
            negrita.setBold(true);
            CellStyle estiloEncabezado = libro.createCellStyle();
            estiloEncabezado.setFont(negrita);
            CellStyle estiloFecha = libro.createCellStyle();
            estiloFecha.setDataFormat(ayuda.createDataFormat().getFormat("yyyy-mm-dd hh:mm:ss"));

            Sheet hoja = libro.createSheet("Lecturas");
            Row encabezado = hoja.createRow(0);
            for (int i = 0; i < ENCABEZADOS.size(); i++) {
                Cell celda = encabezado.createCell(i);
                celda.setCellValue(ENCABEZADOS.get(i));
                celda.setCellStyle(estiloEncabezado);
            }
            for (int i = 0; i < EJEMPLOS.size(); i++) {
                Ejemplo e = EJEMPLOS.get(i);
                Row fila = hoja.createRow(i + 1);
                Cell fecha = fila.createCell(0);
                fecha.setCellValue(e.fechaHora());
                fecha.setCellStyle(estiloFecha);
                fila.createCell(1).setCellValue(e.turbiedad());
                fila.createCell(2).setCellValue(e.ph());
            }
            hoja.setColumnWidth(0, 22 * 256);
            hoja.setColumnWidth(1, 14 * 256);
            hoja.setColumnWidth(2, 10 * 256);

            Sheet info = libro.createSheet("Instrucciones");
            for (int i = 0; i < INSTRUCCIONES.size(); i++) {
                Cell celda = info.createRow(i).createCell(0);
                celda.setCellValue(INSTRUCCIONES.get(i));
                if (i == 0) {
                    celda.setCellStyle(estiloEncabezado);
                }
            }
            info.setColumnWidth(0, 110 * 256);

            libro.write(salida);
            return salida.toByteArray();
        } catch (IOException e) {
            throw new UncheckedIOException("No se pudo generar la plantilla Excel", e);
        }
    }
}
