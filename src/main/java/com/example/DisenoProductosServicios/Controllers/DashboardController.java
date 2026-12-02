package com.example.DisenoProductosServicios.Controllers;

import com.example.DisenoProductosServicios.DTO.SemaforoInfo;
import com.example.DisenoProductosServicios.Models.DispositivoESP32;
import com.example.DisenoProductosServicios.Models.User;
import com.example.DisenoProductosServicios.Models.Wather;
import com.example.DisenoProductosServicios.Services.DispositivoESP32Service;
import com.example.DisenoProductosServicios.Services.UserService;
import com.example.DisenoProductosServicios.Services.WatherService;
import jakarta.servlet.http.HttpSession;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestParam;

import java.time.format.DateTimeFormatter;
import java.util.List;
import java.util.Optional;

@Controller
public class DashboardController {

    // Lenguaje cotidiano en pantalla (los nombres técnicos internos no cambian)
    private static final String LABEL_ACIDEZ = "Acidez del agua";
    private static final String LABEL_CLARIDAD = "Claridad del agua";
    private static final String HINT_ACIDEZ = "Escala de 0 a 14 (pH)";
    private static final String HINT_CLARIDAD = "Más bajo = agua más clara (NTU)";

    private final UserService userService;
    private final DispositivoESP32Service dispositivoESP32Service;
    private final WatherService watherService;

    public DashboardController(UserService userService, DispositivoESP32Service dispositivoESP32Service, WatherService watherService) {
        this.userService = userService;
        this.dispositivoESP32Service = dispositivoESP32Service;
        this.watherService = watherService;
    }

    @GetMapping("/Dashboard")
    public String dashboard(@RequestParam(value = "dispositivo", required = false) Long dispositivoId,
                            HttpSession session, Model model){
        // El administrador no usa el panel general: se dirige a su gestión de usuarios
        if (esAdministrador()) {
            return "redirect:/panel";
        }
        model.addAttribute("activePage", "dashboard");
        cargarDatosDashboard(model, dispositivoId, session);
        return "dashboard";
    }

    @GetMapping("/calidadAgua")
    public String obtenerCalidadGet(@RequestParam(value = "dispositivo", required = false) Long dispositivoId,
                                    HttpSession session, Model model){
        if (esAdministrador()) {
            return "redirect:/panel";
        }
        model.addAttribute("activePage", "dashboard");
        cargarDatosDashboard(model, dispositivoId, session);
        return "dashboard";
    }

    @PostMapping("/calidadAgua")
    public String obtenerCalidadPost(@RequestParam(value = "dispositivo", required = false) Long dispositivoId,
                                     HttpSession session, Model model){
        if (esAdministrador()) {
            return "redirect:/panel";
        }
        model.addAttribute("activePage", "dashboard");
        // Intentar solicitar medición al ESP32 del usuario autenticado
        try {
            org.springframework.security.core.Authentication auth = org.springframework.security.core.context.SecurityContextHolder.getContext().getAuthentication();
            if (auth != null && auth.isAuthenticated() && !"anonymousUser".equals(auth.getName())) {
                java.util.Optional<com.example.DisenoProductosServicios.Models.User> userOpt = userService.buscarPorUsername(auth.getName());
                if (userOpt.isPresent()) {
                    java.util.List<com.example.DisenoProductosServicios.Models.DispositivoESP32> dispositivos = dispositivoESP32Service.listarPorUsuario(userOpt.get().getIdUsuarios());
                    if (dispositivos != null && !dispositivos.isEmpty()) {
                        // En un entorno real aquí se haría una petición HTTP al dispositivo (IP:puerto)
                        // Para este proyecto, con solo solicitarlo, el flujo es: el ESP32 envía datos al endpoint /api/esp32/mediciones
                        // Tras recibirlos, al recargar el dashboard se mostrarán las nuevas mediciones
                    }
                }
            }
        } catch (Exception ignored) {
        }
        cargarDatosDashboard(model, dispositivoId, session);
        return "dashboard";
    }

    @GetMapping("/obtener-calidad")
    public String obtenerCalidadTrigger(@RequestParam(value = "dispositivo", required = false) Long dispositivoId){
        if (esAdministrador()) {
            return "redirect:/panel";
        }
        // Redirigir al dashboard tras "solicitar" medición al ESP32 del usuario
        return "redirect:/calidadAgua" + (dispositivoId != null ? "?dispositivo=" + dispositivoId : "");
    }

    @PostMapping("/obtener-calidad")
    public String obtenerCalidadTriggerPost(@RequestParam(value = "dispositivo", required = false) Long dispositivoId,
                                            HttpSession session, Model model){
        if (esAdministrador()) {
            return "redirect:/panel";
        }
        model.addAttribute("activePage", "dashboard");
        try {
            org.springframework.security.core.Authentication auth = org.springframework.security.core.context.SecurityContextHolder.getContext().getAuthentication();
            if (auth != null && auth.isAuthenticated() && !"anonymousUser".equals(auth.getName())) {
                java.util.Optional<com.example.DisenoProductosServicios.Models.User> userOpt = userService.buscarPorUsername(auth.getName());
                if (userOpt.isPresent()) {
                    java.util.List<com.example.DisenoProductosServicios.Models.DispositivoESP32> dispositivos = dispositivoESP32Service.listarPorUsuario(userOpt.get().getIdUsuarios());
                    // Lógica mejorada: asegurarse de obtener solo el/los dispositivos del usuario autenticado
                    // En producción se enviaría petición HTTP al IP:puerto del ESP32 para que este envíe datos a /api/esp32/mediciones
                }
            }
        } catch (Exception ignored) {
        }
        cargarDatosDashboard(model, dispositivoId, session);
        return "dashboard";
    }

    private void cargarDatosDashboard(Model model, Long dispositivoId, HttpSession session) {
        try {
            Authentication auth = SecurityContextHolder.getContext().getAuthentication();
            if (auth == null || !auth.isAuthenticated() || "anonymousUser".equals(auth.getName())) {
                return;
            }
            String username = auth.getName();
            Optional<User> userOpt = userService.buscarPorUsername(username);
            if (userOpt.isEmpty()) {
                return;
            }
            User user = userOpt.get();
            List<DispositivoESP32> dispositivos = dispositivoESP32Service.listarPorUsuario(user.getIdUsuarios());
            model.addAttribute("dispositivos", dispositivos);
            if (dispositivos == null || dispositivos.isEmpty()) {
                // Sin dispositivos, mostrar valores por defecto o vacíos
                session.removeAttribute("dispositivoSeleccionado");
                model.addAttribute("dispositivoSeleccionado", null);
                model.addAttribute("waterStatusOk", true);
                model.addAttribute("waterStatusWarning", false);
                model.addAttribute("waterStatusDanger", false);
                model.addAttribute("waterMessage", "No hay dispositivos registrados. Registra un dispositivo para monitorear la calidad del agua.");
                model.addAttribute("semaforo", SemaforoInfo.sinDatos("No hay dispositivos registrados. Registra un dispositivo para monitorear la calidad del agua."));
                model.addAttribute("semaforoSinDatos", true);
                model.addAttribute("phLabel", LABEL_ACIDEZ);
                model.addAttribute("phHint", HINT_ACIDEZ);
                model.addAttribute("phValue", "--");
                model.addAttribute("phStatusOk", true);
                model.addAttribute("phStatusWarning", false);
                model.addAttribute("phStatusDanger", false);
                model.addAttribute("turbLabel", LABEL_CLARIDAD);
                model.addAttribute("turbHint", HINT_CLARIDAD);
                model.addAttribute("turbValue", "--");
                model.addAttribute("turbStatusOk", true);
                model.addAttribute("turbStatusWarning", false);
                model.addAttribute("turbStatusDanger", false);
                model.addAttribute("lastDateTime", "Sin lecturas");
                return;
            }
            // Dispositivo elegido por el usuario (si es suyo); si no, el primero de su lista
            DispositivoESP32 dispositivo = seleccionarDispositivo(dispositivos, dispositivoId);
            // Se guarda en sesión para que la vista detallada use el mismo dispositivo
            session.setAttribute("dispositivoSeleccionado", dispositivo.getIdDispositivo());
            model.addAttribute("dispositivoSeleccionado", dispositivo.getIdDispositivo());
            Optional<Wather> ultimaOpt = watherService.buscarUltimaMedicionPorDispositivo(dispositivo);
            if (ultimaOpt.isEmpty()) {
                model.addAttribute("waterStatusOk", true);
                model.addAttribute("waterStatusWarning", false);
                model.addAttribute("waterStatusDanger", false);
                model.addAttribute("waterMessage", "Sin mediciones registradas aún. Esperando datos del dispositivo.");
                model.addAttribute("semaforo", SemaforoInfo.sinDatos("Sin mediciones registradas aún. Esperando datos del dispositivo."));
                model.addAttribute("semaforoSinDatos", true);
                model.addAttribute("phLabel", LABEL_ACIDEZ);
                model.addAttribute("phHint", HINT_ACIDEZ);
                model.addAttribute("phValue", "--");
                model.addAttribute("phStatusOk", true);
                model.addAttribute("phStatusWarning", false);
                model.addAttribute("phStatusDanger", false);
                model.addAttribute("turbLabel", LABEL_CLARIDAD);
                model.addAttribute("turbHint", HINT_CLARIDAD);
                model.addAttribute("turbValue", "--");
                model.addAttribute("turbStatusOk", true);
                model.addAttribute("turbStatusWarning", false);
                model.addAttribute("turbStatusDanger", false);
                model.addAttribute("lastDateTime", "Sin lecturas");
                return;
            }
            Wather ultima = ultimaOpt.get();
            Double ph = ultima.getPhLevel();
            Double turb = ultima.getTurbidityLevel();
            Wather.Alerta alerta = ultima.getAlerts() != null ? ultima.getAlerts() : watherService.calcularSemaforo(ph, turb);

            // Estados del semáforo (la lógica de cálculo no cambia; solo se enriquece la presentación)
            SemaforoInfo semaforo = SemaforoInfo.de(alerta);
            model.addAttribute("semaforo", semaforo);
            model.addAttribute("semaforoSinDatos", false);
            model.addAttribute("waterAction", semaforo.accion());
            model.addAttribute("waterMessage", semaforo.mensaje());
            model.addAttribute("waterStatusOk", alerta == Wather.Alerta.VERDE);
            model.addAttribute("waterStatusWarning", alerta == Wather.Alerta.AMARILLO);
            model.addAttribute("waterStatusDanger", alerta != Wather.Alerta.VERDE && alerta != Wather.Alerta.AMARILLO);

            // pH
            model.addAttribute("phLabel", LABEL_ACIDEZ);
            model.addAttribute("phHint", HINT_ACIDEZ);
            model.addAttribute("phValue", ph != null ? ph : "--");
            boolean phOk = ph != null && ph >= 6.5 && ph <= 8.5;
            boolean phWarn = ph != null && ((ph >= 6.0 && ph < 6.5) || (ph > 8.5 && ph <= 9.0));
            boolean phBad = ph == null || ph < 6.0 || ph > 9.0;
            model.addAttribute("phStatusOk", phOk && !phWarn && !phBad);
            model.addAttribute("phStatusWarning", phWarn);
            model.addAttribute("phStatusDanger", phBad && !phOk && !phWarn);

            // Turbidez
            model.addAttribute("turbLabel", LABEL_CLARIDAD);
            model.addAttribute("turbHint", HINT_CLARIDAD);
            model.addAttribute("turbValue", turb != null ? turb : "--");
            boolean turbOk = turb != null && turb <= 5.0;
            boolean turbWarn = turb != null && turb > 5.0 && turb <= 10.0;
            boolean turbBad = turb == null || turb > 10.0;
            model.addAttribute("turbStatusOk", turbOk && !turbWarn && !turbBad);
            model.addAttribute("turbStatusWarning", turbWarn);
            model.addAttribute("turbStatusDanger", turbBad && !turbOk && !turbWarn);

            if (ultima.getFechaRegistro() != null) {
                DateTimeFormatter formatter = DateTimeFormatter.ofPattern("dd/MM/yyyy HH:mm");
                model.addAttribute("lastDateTime", ultima.getFechaRegistro().format(formatter));
            } else {
                model.addAttribute("lastDateTime", "Reciente");
            }
        } catch (Exception e) {
            // En caso de error, no romper la vista
        }
    }

    /** Devuelve el dispositivo solicitado si pertenece al usuario; si no, el primero disponible. */
    private DispositivoESP32 seleccionarDispositivo(List<DispositivoESP32> dispositivos, Long dispositivoId) {
        if (dispositivoId != null) {
            for (DispositivoESP32 dispositivo : dispositivos) {
                if (dispositivo.getIdDispositivo().equals(dispositivoId)) {
                    return dispositivo;
                }
            }
        }
        return dispositivos.get(0);
    }

    private boolean esAdministrador() {
        Authentication auth = SecurityContextHolder.getContext().getAuthentication();
        return auth != null && auth.getAuthorities().stream()
                .anyMatch(a -> "ROLE_ADMINISTRADOR".equals(a.getAuthority()));
    }
}