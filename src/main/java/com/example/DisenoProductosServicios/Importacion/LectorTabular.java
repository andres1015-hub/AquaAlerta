package com.example.DisenoProductosServicios.Importacion;

import java.io.IOException;
import java.io.InputStream;

/** Lee un archivo tabular (CSV, XLSX...) entregando sus filas como texto a un {@link ReceptorFilas}. */
public interface LectorTabular {

    /**
     * @throws ArchivoImportacionException si el archivo no se puede interpretar
     * @throws IOException                 si falla la lectura del flujo
     */
    void leer(InputStream entrada, ReceptorFilas receptor) throws IOException;
}
