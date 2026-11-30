package com.example.DisenoProductosServicios.Importacion;

import java.time.Clock;
import java.time.LocalDateTime;

import java.time.format.DateTimeFormatter;
import java.time.format.DateTimeParseException;
import java.time.format.ResolverStyle;
import java.time.temporal.ChronoUnit;
import java.util.ArrayList;
import java.util.List;
import java.util.regex.Pattern;

/**
 * Valida UNA fila del archivo (fecha y hora, turbiedad y pH recibidos como texto).
 * No conoce archivos ni base de datos: recibe texto y devuelve la lectura convertida o los motivos del rechazo.
 *
 * Reglas (las mismas que {@code Wather} y {@code MedicionRequest}):
 *  - todos los campos son obligatorios
 *  - fecha y hora con formato válido (ver {@link #FORMATO_ESPERADO}) y dentro de un rango razonable
 *  - turbiedad numérica y no negativa
 *  - pH numérico entre 0 y 14
 */
public class ValidadorLectura {

    public static final double PH_MIN = 0.0;
    public static final double PH_MAX = 14.0;
    public static final LocalDateTime FECHA_MINIMA = LocalDateTime.of(2000, 1, 1, 0, 0);
    public static final String FORMATO_ESPERADO = "2026-11-01 08:30:00";

    private static final DateTimeFormatter FORMATO_DIA_PRIMERO =
            DateTimeFormatter.ofPattern("d/M/uuuu H:mm[:ss]").withResolverStyle(ResolverStyle.STRICT);
    private static final Pattern ISO_CON_ESPACIO = Pattern.compile("^\\d{4}-\\d{2}-\\d{2}\\s+.*");
    private static final Pattern DIA_PRIMERO = Pattern.compile("^\\d{1,2}/\\d{1,2}/\\d{4}\\s+.*");
    private static final Pattern NUMERO = Pattern.compile("[+-]?(\\d+(\\.\\d*)?|\\.\\d+)");

    /** Resultado de validar una fila: o hay lectura válida, o hay un motivo de rechazo. */
    public record Resultado(LecturaImportada lectura, String motivo) {
        public boolean esValida() {
            return lectura != null;
        }
    }

    private final Clock reloj;

    public ValidadorLectura(Clock reloj) {
        this.reloj = reloj;
    }

    public Resultado validar(int numeroFila, String fechaTexto, String turbiedadTexto, String phTexto) {
        List<String> motivos = new ArrayList<>();

        LocalDateTime fecha = validarFecha(fechaTexto, motivos);
        Double turbiedad = validarTurbiedad(turbiedadTexto, motivos);
        Double ph = validarPh(phTexto, motivos);

        if (!motivos.isEmpty()) {
            return new Resultado(null, String.join("; ", motivos));
        }
        return new Resultado(new LecturaImportada(numeroFila, fecha, turbiedad, ph), null);
    }

    private LocalDateTime validarFecha(String texto, List<String> motivos) {
        if (estaVacio(texto)) {
            motivos.add("Falta la fecha y hora");
            return null;
        }
        LocalDateTime fecha = parsearFecha(texto.trim());
        if (fecha == null) {
            motivos.add("Fecha y hora inválida (formato esperado: " + FORMATO_ESPERADO + ")");
            return null;
        }
        // Se admite hasta 1 día en el futuro para absorber diferencias de zona horaria
        LocalDateTime maxima = LocalDateTime.now(reloj).plusDays(1);
        if (fecha.isBefore(FECHA_MINIMA) || fecha.isAfter(maxima)) {
            motivos.add("Fecha y hora fuera del rango permitido (desde el año 2000 hasta mañana)");
            return null;
        }
        return fecha.truncatedTo(ChronoUnit.MICROS);
    }

    private Double validarTurbiedad(String texto, List<String> motivos) {
        if (estaVacio(texto)) {
            motivos.add("Falta la claridad del agua (turbiedad)");
            return null;
        }
        Double valor = parsearNumero(texto);
        if (valor == null) {
            motivos.add("Claridad del agua (turbiedad) no numérica");
            return null;
        }
        if (valor < 0) {
            motivos.add("Claridad del agua (turbiedad) no puede ser negativa");
            return null;
        }
        return valor;
    }

    private Double validarPh(String texto, List<String> motivos) {
        if (estaVacio(texto)) {
            motivos.add("Falta la acidez del agua (pH)");
            return null;
        }
        Double valor = parsearNumero(texto);
        if (valor == null) {
            motivos.add("Acidez del agua (pH) no numérica");
            return null;
        }
        if (valor < PH_MIN || valor > PH_MAX) {
            motivos.add("Acidez del agua (pH) fuera del rango permitido (0 a 14)");
            return null;
        }
        return valor;
    }

    /** Admite "2026-11-01 08:30[:ss]", "2026-11-01T08:30[:ss]" y "01/11/2026 08:30[:ss]". */
    static LocalDateTime parsearFecha(String texto) {
        try {
            String s = texto.trim();
            if (ISO_CON_ESPACIO.matcher(s).matches()) {
                s = s.replaceFirst("\\s+", "T");
            }
            if (DIA_PRIMERO.matcher(s).matches()) {
                return LocalDateTime.parse(s.replaceAll("\\s+", " "), FORMATO_DIA_PRIMERO);
            }
            return LocalDateTime.parse(s, DateTimeFormatter.ISO_LOCAL_DATE_TIME);
        } catch (DateTimeParseException e) {
            return null;
        }
    }

    /** Admite punto o coma decimal ("7.2" / "7,2"). Devuelve null si no es un número finito. */
    static Double parsearNumero(String texto) {
        String s = texto.trim();
        boolean tieneComa = s.indexOf(',') >= 0;
        boolean tienePunto = s.indexOf('.') >= 0;
        if (tieneComa && tienePunto) {
            return null; // ambiguo: no se adivina el separador de miles
        }
        if (tieneComa) {
            s = s.replace(',', '.');
        }
        if (!NUMERO.matcher(s).matches()) {
            return null;
        }
        double valor = Double.parseDouble(s);
        if (Double.isNaN(valor) || Double.isInfinite(valor)) {
            return null;
        }
        return valor + 0.0; // normaliza -0.0 a 0.0
    }

    private static boolean estaVacio(String texto) {
        return texto == null || texto.trim().isEmpty();
    }
}
