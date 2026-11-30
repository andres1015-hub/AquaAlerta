package com.example.DisenoProductosServicios.DTO;

import com.example.DisenoProductosServicios.Models.Wather;

/**
 * Presentación accesible de un estado del semáforo: además del color, cada estado tiene nombre,
 * mensaje y acción recomendada en texto (la vista añade el ícono). No calcula el estado: solo lo describe.
 * El cálculo sigue en {@code WatherService.calcularSemaforo}.
 *
 * @param codigo    VERDE, AMARILLO, ROJO o SIN_DATOS (sin lecturas: no se muestra como "favorable")
 * @param titulo    nombre corto del estado
 * @param mensaje   qué significa
 * @param accion    qué puede hacer la persona
 * @param ariaLabel texto completo para lectores de pantalla
 */
public record SemaforoInfo(String codigo, String titulo, String mensaje, String accion, String ariaLabel) {

    public static SemaforoInfo de(Wather.Alerta alerta) {
        if (alerta == Wather.Alerta.VERDE) {
            return crear("VERDE", "Estado favorable",
                    "La calidad del agua se encuentra dentro de los parámetros establecidos.",
                    "Continúa monitoreando el agua periódicamente.");
        }
        if (alerta == Wather.Alerta.AMARILLO) {
            return crear("AMARILLO", "Estado de precaución",
                    "Se detectó una variación en la calidad del agua.",
                    "Realiza una nueva medición y revisa los indicadores.");
        }
        return crear("ROJO", "Estado crítico",
                "Se detectaron valores fuera de los parámetros establecidos.",
                "Evita considerar el agua como segura hasta realizar una evaluación adicional.");
    }

    /** Aún no hay lecturas: se informa de forma neutra para no sugerir que el agua es segura. */
    public static SemaforoInfo sinDatos(String mensaje) {
        return crear("SIN_DATOS", "Sin datos", mensaje,
                "Cuando el dispositivo envíe una medición, verás aquí el estado del agua.");
    }

    private static SemaforoInfo crear(String codigo, String titulo, String mensaje, String accion) {
        String color = switch (codigo) {
            case "VERDE" -> "Verde";
            case "AMARILLO" -> "Amarillo";
            case "ROJO" -> "Rojo";
            default -> "Gris";
        };
        return new SemaforoInfo(codigo, titulo, mensaje, accion,
                "Semáforo " + color + ". " + titulo + ". " + mensaje + " " + accion);
    }
}
