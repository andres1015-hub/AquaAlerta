package com.example.DisenoProductosServicios.Controllers;

import com.example.DisenoProductosServicios.Models.DispositivoESP32;
import com.example.DisenoProductosServicios.Models.User;
import com.example.DisenoProductosServicios.Models.Wather;
import com.example.DisenoProductosServicios.Services.DispositivoESP32Service;
import com.example.DisenoProductosServicios.Services.UserService;
import com.example.DisenoProductosServicios.Services.WatherService;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.GetMapping;

import java.time.format.DateTimeFormatter;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import java.util.Optional;

/**
 * Vista detallada: muestra las mediciones REALES (últimas 24 horas) del dispositivo
 * del usuario autenticado. No genera datos simulados.
 */
@Controller
public class DetalleController {

    private static final int MAX_PUNTOS = 60;
    private static final int HORAS_VENTANA = 24;
    private static final DateTimeFormatter FORMATO_HORA = DateTimeFormatter.ofPattern("dd/MM HH:mm");
    private static final String JSON_VACIO = "{\"hayDatos\":false,\"mediciones\":[]}";

    private final UserService userService;
    private final DispositivoESP32Service dispositivoService;
    private final WatherService watherService;

    public DetalleController(UserService userService,
                             DispositivoESP32Service dispositivoService,
                             WatherService watherService) {
        this.userService = userService;
        this.dispositivoService = dispositivoService;
        this.watherService = watherService;
    }

    @GetMapping("/vistaDetallada")
    public String detalles(Model model) {
        // El administrador no usa la vista detallada: se dirige a su gestión de usuarios
        if (esAdministrador()) {
            return "redirect:/panel";
        }
        model.addAttribute("activePage", "detalle");

        DatosDetalle datos = construirDatos();
        model.addAttribute("medicionesJson", datos.json());
        model.addAttribute("hayMediciones", datos.hayMediciones());
        model.addAttribute("dispositivoEtiqueta", datos.dispositivoEtiqueta());
        return "vistaDetalle";
    }

    private DatosDetalle construirDatos() {
        try {
            Authentication auth = SecurityContextHolder.getContext().getAuthentication();
            if (auth == null || !auth.isAuthenticated() || "anonymousUser".equals(auth.getName())) {
                return DatosDetalle.vacio();
            }
            Optional<User> userOpt = userService.buscarPorUsername(auth.getName());
            if (userOpt.isEmpty()) {
                return DatosDetalle.vacio();
            }
            List<DispositivoESP32> dispositivos =
                    dispositivoService.listarPorUsuario(userOpt.get().getIdUsuarios());
            if (dispositivos == null || dispositivos.isEmpty()) {
                return DatosDetalle.vacio();
            }

            // Elegir el dispositivo con la medición más reciente
            DispositivoESP32 dispositivo = dispositivos.get(0);
            Wather ultima = null;
            for (DispositivoESP32 d : dispositivos) {
                Optional<Wather> medicion = watherService.buscarUltimaMedicionPorDispositivo(d);
                if (medicion.isPresent() && (ultima == null || esMasReciente(medicion.get(), ultima))) {
                    ultima = medicion.get();
                    dispositivo = d;
                }
            }

            String etiqueta = dispositivo.getNombreDispositivo() != null
                    && !dispositivo.getNombreDispositivo().isBlank()
                    ? dispositivo.getNombreDispositivo() + " (" + dispositivo.getMacAddress() + ")"
                    : dispositivo.getMacAddress();

            List<Wather> mediciones =
                    new ArrayList<>(watherService.listarPorDispositivoEnLasUltimasHoras(dispositivo, HORAS_VENTANA));
            mediciones.sort(Comparator.comparing(Wather::getFechaRegistro,
                    Comparator.nullsFirst(Comparator.naturalOrder())));
            if (mediciones.size() > MAX_PUNTOS) {
                mediciones = mediciones.subList(mediciones.size() - MAX_PUNTOS, mediciones.size());
            }

            if (mediciones.isEmpty()) {
                return new DatosDetalle(JSON_VACIO, false, etiqueta);
            }

            StringBuilder json = new StringBuilder("{\"hayDatos\":true,\"mediciones\":[");
            for (int i = 0; i < mediciones.size(); i++) {
                Wather w = mediciones.get(i);
                if (i > 0) {
                    json.append(',');
                }
                json.append("{\"hora\":\"")
                        .append(w.getFechaRegistro() != null ? w.getFechaRegistro().format(FORMATO_HORA) : "")
                        .append("\",\"ph\":").append(numero(w.getPhLevel()))
                        .append(",\"turb\":").append(numero(w.getTurbidityLevel()))
                        .append(",\"alerta\":");
                if (w.getAlerts() != null) {
                    json.append('"').append(w.getAlerts().name()).append('"');
                } else {
                    json.append("null");
                }
                json.append('}');
            }
            json.append("]}");

            return new DatosDetalle(json.toString(), true, etiqueta);
        } catch (Exception e) {
            return DatosDetalle.vacio();
        }
    }

    private static String numero(Double valor) {
        return valor != null ? valor.toString() : "null";
    }

    private static boolean esMasReciente(Wather candidata, Wather actual) {
        if (candidata.getFechaRegistro() == null) {
            return false;
        }
        if (actual.getFechaRegistro() == null) {
            return true;
        }
        return candidata.getFechaRegistro().isAfter(actual.getFechaRegistro());
    }

    private boolean esAdministrador() {
        Authentication auth = SecurityContextHolder.getContext().getAuthentication();
        return auth != null && auth.getAuthorities().stream()
                .anyMatch(a -> "ROLE_ADMINISTRADOR".equals(a.getAuthority()));
    }

    private record DatosDetalle(String json, boolean hayMediciones, String dispositivoEtiqueta) {
        static DatosDetalle vacio() {
            return new DatosDetalle(JSON_VACIO, false, "");
        }
    }
}
