package com.example.DisenoProductosServicios.Importacion;

/**
 * Error que impide procesar el archivo completo (formato no admitido, encabezados incorrectos,
 * archivo vacío, demasiadas filas, etc.). El mensaje está pensado para mostrarse al usuario.
 * Los errores de una fila concreta NO usan esta excepción: se reportan en el resumen.
 */
public class ArchivoImportacionException extends RuntimeException {

    private static final long serialVersionUID = 1L;

    public ArchivoImportacionException(String mensaje) {
        super(mensaje);
    }

    public ArchivoImportacionException(String mensaje, Throwable causa) {
        super(mensaje, causa);
    }
}
