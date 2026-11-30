package com.example.DisenoProductosServicios.Services;

import com.example.DisenoProductosServicios.DTO.ImportacionResumen;
import com.example.DisenoProductosServicios.Importacion.AlmacenLecturas;
import com.example.DisenoProductosServicios.Importacion.ArchivoImportacionException;
import com.example.DisenoProductosServicios.Importacion.ImportadorLecturas;
import com.example.DisenoProductosServicios.Importacion.LectorCsv;
import com.example.DisenoProductosServicios.Importacion.LectorTabular;
import com.example.DisenoProductosServicios.Importacion.LectorXlsx;
import com.example.DisenoProductosServicios.Importacion.LecturaImportada;
import com.example.DisenoProductosServicios.Importacion.ValidadorLectura;
import com.example.DisenoProductosServicios.Models.DispositivoESP32;
import com.example.DisenoProductosServicios.Models.Wather;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;
import org.springframework.web.multipart.MultipartFile;

import java.io.IOException;
import java.io.InputStream;
import java.time.Clock;
import java.time.LocalDateTime;
import java.util.List;
import java.util.Locale;
import java.util.Set;

/**
 * Importación masiva de lecturas de calidad del agua desde archivos CSV o Excel (.xlsx).
 *
 * Responsabilidades de esta clase: validar el archivo recibido (nombre, extensión, tamaño), elegir el lector
 * adecuado y conectar el importador con la persistencia existente ({@link WatherService}).
 * La lectura y validación de filas viven en el paquete {@code Importacion}.
 */
@Service
public class ImportacionService {

    private final WatherService watherService;
    private final ImportadorLecturas importador;
    private final int maxFilas;
    private final long maxBytes;

    public ImportacionService(WatherService watherService,
                              @Value("${importacion.max-filas:20000}") int maxFilas,
                              @Value("${importacion.max-bytes:5242880}") long maxBytes) {
        this.watherService = watherService;
        this.maxFilas = maxFilas;
        this.maxBytes = maxBytes;
        this.importador = new ImportadorLecturas(new ValidadorLectura(Clock.systemDefaultZone()), maxFilas);
    }

    public int getMaxFilas() {
        return maxFilas;
    }

    public long getMaxMegabytes() {
        return Math.max(1, maxBytes / (1024 * 1024));
    }

    /**
     * Procesa el archivo y guarda las lecturas válidas en el dispositivo indicado.
     * El llamador es responsable de comprobar que el dispositivo pertenece al usuario autenticado.
     *
     * @throws ArchivoImportacionException si el archivo no se puede procesar (mensaje apto para el usuario)
     */
    public ImportacionResumen importar(MultipartFile archivo, DispositivoESP32 dispositivo) {
        if (archivo == null || archivo.isEmpty()) {
            throw new ArchivoImportacionException("Selecciona un archivo CSV o Excel (.xlsx) para importar.");
        }
        if (archivo.getSize() > maxBytes) {
            throw new ArchivoImportacionException("El archivo supera el tamaño máximo de " + getMaxMegabytes() + " MB.");
        }
        String nombre = nombreSeguro(archivo.getOriginalFilename());
        LectorTabular lector = elegirLector(nombre);

        try (InputStream entrada = archivo.getInputStream()) {
            ImportacionResumen resumen = importador.importar(nombre, lector, entrada, almacenPara(dispositivo));
            String etiqueta = dispositivo.getNombreDispositivo() != null && !dispositivo.getNombreDispositivo().isBlank()
                    ? dispositivo.getNombreDispositivo() + " (" + dispositivo.getMacAddress() + ")"
                    : dispositivo.getMacAddress();
            return resumen.conDispositivo(etiqueta);
        } catch (IOException e) {
            throw new ArchivoImportacionException("No se pudo leer el archivo. Inténtalo nuevamente.", e);
        }
    }

    private LectorTabular elegirLector(String nombre) {
        String minusculas = nombre.toLowerCase(Locale.ROOT);
        if (minusculas.endsWith(".csv")) {
            return new LectorCsv();
        }
        if (minusculas.endsWith(".xlsx")) {
            return new LectorXlsx();
        }
        if (minusculas.endsWith(".xls")) {
            throw new ArchivoImportacionException(
                    "El formato .xls (Excel antiguo) no es compatible. Guarda el archivo como .xlsx o .csv.");
        }
        throw new ArchivoImportacionException("Formato no permitido. Sube un archivo .csv o .xlsx.");
    }

    /** Conserva solo el nombre del archivo (sin rutas) para mostrarlo en el resumen. */
    private static String nombreSeguro(String original) {
        if (original == null || original.isBlank()) {
            return "";
        }
        String nombre = original.replace('\\', '/');
        return nombre.substring(nombre.lastIndexOf('/') + 1).trim();
    }

    private AlmacenLecturas almacenPara(DispositivoESP32 dispositivo) {
        return new AlmacenLecturas() {
            @Override
            public Set<LocalDateTime> fechasExistentes(LocalDateTime desde, LocalDateTime hasta) {
                return watherService.fechasRegistradasEntre(dispositivo, desde, hasta);
            }

            @Override
            public void guardarLote(List<LecturaImportada> lote) {
                List<Wather> mediciones = lote.stream()
                        .map(l -> watherService.construirMedicion(dispositivo, l.fechaHora(), l.ph(), l.turbiedad()))
                        .toList();
                watherService.guardarTodas(mediciones);
            }
        };
    }
}
