package com.example.DisenoProductosServicios.Importacion;

import org.apache.poi.ss.usermodel.Cell;
import org.apache.poi.ss.usermodel.CellType;
import org.apache.poi.ss.usermodel.DateUtil;
import org.apache.poi.ss.usermodel.Row;
import org.apache.poi.ss.usermodel.Sheet;
import org.apache.poi.ss.usermodel.Workbook;
import org.apache.poi.ss.usermodel.WorkbookFactory;

import java.io.IOException;
import java.io.InputStream;
import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.ArrayList;
import java.util.List;

/**
 * Lector de archivos Excel (.xlsx) basado en Apache POI. Lee la PRIMERA hoja del libro.
 * Convierte cada celda a texto para que la validación sea idéntica a la de los CSV:
 *  - celdas con formato de fecha  -> "yyyy-MM-dd HH:mm:ss"
 *  - celdas numéricas             -> número sin notación científica (7.2, 4, 0.0001)
 *  - celdas de fórmula            -> su último valor calculado
 */
public class LectorXlsx implements LectorTabular {

    private static final DateTimeFormatter FORMATO_FECHA = DateTimeFormatter.ofPattern("yyyy-MM-dd HH:mm:ss");

    @Override
    public void leer(InputStream entrada, ReceptorFilas receptor) throws IOException {
        try (Workbook libro = WorkbookFactory.create(entrada)) {
            if (libro.getNumberOfSheets() == 0) {
                throw new ArchivoImportacionException("El archivo Excel no tiene hojas.");
            }
            Sheet hoja = libro.getSheetAt(0);
            int ultima = hoja.getLastRowNum();
            for (int i = hoja.getFirstRowNum(); i <= ultima; i++) {
                Row fila = hoja.getRow(i);
                if (fila == null || fila.getLastCellNum() <= 0) {
                    continue; // fila vacía
                }
                List<String> celdas = new ArrayList<>(fila.getLastCellNum());
                for (int c = 0; c < fila.getLastCellNum(); c++) {
                    celdas.add(textoDe(fila.getCell(c)));
                }
                receptor.recibir(i + 1, celdas); // i es base 0; el número real de fila es base 1
            }
        } catch (ArchivoImportacionException e) {
            throw e;
        } catch (IOException | RuntimeException e) {
            throw new ArchivoImportacionException(
                    "No se pudo leer el archivo Excel. Verifica que sea un .xlsx válido y que no tenga contraseña.", e);
        }
    }

    private static String textoDe(Cell celda) {
        if (celda == null) {
            return "";
        }
        CellType tipo = celda.getCellType() == CellType.FORMULA ? celda.getCachedFormulaResultType() : celda.getCellType();
        switch (tipo) {
            case STRING:
                return celda.getStringCellValue().trim();
            case NUMERIC:
                if (DateUtil.isCellDateFormatted(celda)) {
                    LocalDateTime fecha = celda.getLocalDateTimeCellValue();
                    return fecha == null ? "" : fecha.format(FORMATO_FECHA);
                }
                return numeroComoTexto(celda.getNumericCellValue());
            case BOOLEAN:
                return String.valueOf(celda.getBooleanCellValue());
            case ERROR:
                return "#ERROR";
            default:
                return "";
        }
    }

    private static String numeroComoTexto(double valor) {
        if (Double.isNaN(valor) || Double.isInfinite(valor)) {
            return "";
        }
        return new BigDecimal(Double.toString(valor)).stripTrailingZeros().toPlainString();
    }
}
