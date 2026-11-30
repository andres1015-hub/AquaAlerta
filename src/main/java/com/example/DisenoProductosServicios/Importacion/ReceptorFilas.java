package com.example.DisenoProductosServicios.Importacion;

import java.util.List;

/** Recibe cada fila leída del archivo, sin importar si proviene de un CSV o de un Excel. */
@FunctionalInterface
public interface ReceptorFilas {

    /**
     * @param numeroFila número REAL de la fila en el archivo (la fila 1 son los encabezados)
     * @param celdas     valores de la fila como texto, en el orden del archivo
     */
    void recibir(int numeroFila, List<String> celdas);
}
