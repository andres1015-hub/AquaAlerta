package com.example.DisenoProductosServicios.Importacion;

import com.example.DisenoProductosServicios.DTO.ImportacionError;
import com.example.DisenoProductosServicios.DTO.ImportacionResumen;

import java.io.IOException;
import java.io.InputStream;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;

/**
 * Flujo de importación, igual para CSV y Excel (cambia solo el {@link LectorTabular}):
 *
 *  1. Lee las filas y ubica las columnas por encabezado.
 *  2. Valida cada fila de forma independiente: una fila incorrecta no afecta a las demás.
 *  3. Descarta lecturas repetidas (misma fecha y hora, dentro del archivo o ya guardadas).
 *  4. Guarda las filas válidas en lotes; cada lote es atómico y, si uno falla, se reintenta fila por fila
 *     para que una fila problemática nunca arrastre a las demás ni quede guardada a medias.
 *  5. Devuelve un resumen con las filas rechazadas y su motivo.
 *
 * No depende de Spring ni de JPA.
 */
public class ImportadorLecturas {

    private static final System.Logger LOG = System.getLogger(ImportadorLecturas.class.getName());
    static final int TAMANO_LOTE = 500;

    private final ValidadorLectura validador;
    private final int maxFilas;

    public ImportadorLecturas(ValidadorLectura validador, int maxFilas) {
        this.validador = validador;
        this.maxFilas = maxFilas;
    }

    /**
     * @throws ArchivoImportacionException si el archivo no se puede procesar (encabezados, vacío, demasiadas filas...)
     */
    public ImportacionResumen importar(String nombreArchivo, LectorTabular lector, InputStream entrada,
                                       AlmacenLecturas almacen) throws IOException {
        Lectura lectura = new Lectura();
        lector.leer(entrada, lectura);

        if (lectura.encabezados == null) {
            throw new ArchivoImportacionException("El archivo está vacío o no tiene encabezados.");
        }
        if (lectura.totalFilas == 0) {
            throw new ArchivoImportacionException(
                    "El archivo solo tiene encabezados: no contiene registros para importar.");
        }

        List<ImportacionError> errores = lectura.errores;
        List<LecturaImportada> candidatas = descartarRepetidas(lectura.validas, almacen, errores);
        int guardados = guardar(candidatas, almacen, errores);

        errores.sort(Comparator.comparingInt(ImportacionError::fila));
        return new ImportacionResumen(nombreArchivo, null, lectura.totalFilas, candidatas.size(),
                guardados, errores.size(), List.copyOf(errores));
    }

    // ── Paso 1 y 2: lectura + validación fila a fila ───────────────────────

    private final class Lectura implements ReceptorFilas {
        Encabezados encabezados;
        int totalFilas;
        final List<LecturaImportada> validas = new ArrayList<>();
        final List<ImportacionError> errores = new ArrayList<>();

        @Override
        public void recibir(int numeroFila, List<String> celdas) {
            if (estaVacia(celdas)) {
                return; // las filas totalmente vacías se ignoran (no cuentan como registros)
            }
            if (encabezados == null) {
                encabezados = Encabezados.resolver(celdas);
                return;
            }
            totalFilas++;
            if (totalFilas > maxFilas) {
                throw new ArchivoImportacionException("El archivo supera el máximo de " + maxFilas
                        + " filas por importación. Divídelo en varios archivos.");
            }
            ValidadorLectura.Resultado resultado = validador.validar(numeroFila,
                    celda(celdas, encabezados.indiceFecha),
                    celda(celdas, encabezados.indiceTurbiedad),
                    celda(celdas, encabezados.indicePh));
            if (resultado.esValida()) {
                validas.add(resultado.lectura());
            } else {
                errores.add(new ImportacionError(numeroFila, resultado.motivo()));
            }
        }
    }

    private static String celda(List<String> celdas, int indice) {
        return indice < celdas.size() ? celdas.get(indice) : "";
    }

    private static boolean estaVacia(List<String> celdas) {
        for (String c : celdas) {
            if (c != null && !c.trim().isEmpty()) {
                return false;
            }
        }
        return true;
    }

    // ── Paso 3: repetidas ──────────────────────────────────────────────────

    private List<LecturaImportada> descartarRepetidas(List<LecturaImportada> validas, AlmacenLecturas almacen,
                                                      List<ImportacionError> errores) {
        Map<LocalDateTime, Integer> primeraFila = new HashMap<>();
        List<LecturaImportada> sinRepetidasEnArchivo = new ArrayList<>();
        for (LecturaImportada l : validas) {
            Integer previa = primeraFila.putIfAbsent(l.fechaHora(), l.numeroFila());
            if (previa != null) {
                errores.add(new ImportacionError(l.numeroFila(),
                        "Fecha y hora repetida en el archivo (ya aparece en la fila " + previa + ")"));
            } else {
                sinRepetidasEnArchivo.add(l);
            }
        }
        if (sinRepetidasEnArchivo.isEmpty()) {
            return sinRepetidasEnArchivo;
        }

        LocalDateTime desde = sinRepetidasEnArchivo.stream().map(LecturaImportada::fechaHora)
                .min(Comparator.naturalOrder()).orElseThrow();
        LocalDateTime hasta = sinRepetidasEnArchivo.stream().map(LecturaImportada::fechaHora)
                .max(Comparator.naturalOrder()).orElseThrow();
        Set<LocalDateTime> existentes = almacen.fechasExistentes(desde, hasta);

        List<LecturaImportada> candidatas = new ArrayList<>();
        for (LecturaImportada l : sinRepetidasEnArchivo) {
            if (existentes.contains(l.fechaHora())) {
                errores.add(new ImportacionError(l.numeroFila(),
                        "Ya existe una lectura guardada con esa fecha y hora para este dispositivo"));
            } else {
                candidatas.add(l);
            }
        }
        return candidatas;
    }

    // ── Paso 4: guardado en lotes ──────────────────────────────────────────

    private int guardar(List<LecturaImportada> candidatas, AlmacenLecturas almacen, List<ImportacionError> errores) {
        int guardados = 0;
        for (int i = 0; i < candidatas.size(); i += TAMANO_LOTE) {
            List<LecturaImportada> lote = List.copyOf(candidatas.subList(i, Math.min(i + TAMANO_LOTE, candidatas.size())));
            try {
                almacen.guardarLote(lote);
                guardados += lote.size();
            } catch (RuntimeException e) {
                LOG.log(System.Logger.Level.WARNING,
                        "Falló el guardado de un lote de importación; se reintenta fila por fila", e);
                for (LecturaImportada l : lote) {
                    try {
                        almacen.guardarLote(List.of(l));
                        guardados++;
                    } catch (RuntimeException ex) {
                        LOG.log(System.Logger.Level.WARNING,
                                "No se pudo guardar la fila " + l.numeroFila() + " de la importación", ex);
                        errores.add(new ImportacionError(l.numeroFila(),
                                "No se pudo guardar el registro por un error interno"));
                    }
                }
            }
        }
        return guardados;
    }
}
