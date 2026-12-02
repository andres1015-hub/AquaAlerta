package com.example.DisenoProductosServicios.Controllers;

import com.example.DisenoProductosServicios.DTO.MedicionRequest;
import com.example.DisenoProductosServicios.Models.DispositivoESP32;
import com.example.DisenoProductosServicios.Models.User;
import com.example.DisenoProductosServicios.Models.Wather;
import com.example.DisenoProductosServicios.Services.DispositivoESP32Service;
import com.example.DisenoProductosServicios.Services.UserService;
import com.example.DisenoProductosServicios.Services.WatherService;
import jakarta.validation.Valid;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;

/**
 * Endpoint para que el dispositivo ESP32 reporte sus mediciones de agua.
 *
 * POST /api/esp32/mediciones
 * Body: { "macAddress": "AA:BB:CC:DD:EE:FF", "phLevel": 7.2, "turbidityLevel": 3.4, "alerts": "VERDE" }
 */
@RestController
@RequestMapping("/api/esp32")
public class Esp32MedicionController {

    private final DispositivoESP32Service dispositivoService;
    private final WatherService watherService;
    private final UserService userService;

    public Esp32MedicionController(DispositivoESP32Service dispositivoService,
                                   WatherService watherService,
                                   UserService userService) {
        this.dispositivoService = dispositivoService;
        this.watherService = watherService;
        this.userService = userService;
    }

    @PostMapping("/mediciones")
    public ResponseEntity<?> registrarMedicion(@Valid @RequestBody MedicionRequest request) {
        Optional<DispositivoESP32> dispositivoOpt = dispositivoService.buscarPorMac(request.macAddress());
        if (dispositivoOpt.isEmpty()) {
            return ResponseEntity.status(HttpStatus.NOT_FOUND)
                    .body(Map.of("error", "Dispositivo no registrado con la MAC: " + request.macAddress()));
        }

        // Si el ESP32 no envía el semáforo, el servidor lo calcula con los rangos seguros
        Wather.Alerta alerta = parseAlerta(request.alerts())
                .orElseGet(() -> watherService.calcularSemaforo(request.phLevel(), request.turbidityLevel()));

        Wather guardada = watherService.registrarMedicion(
                dispositivoOpt.get(),
                request.phLevel(),
                request.turbidityLevel(),
                alerta);

        return ResponseEntity.status(HttpStatus.CREATED).body(Map.of(
                "idMedicion", guardada.getIdWather(),
                "macAddress", request.macAddress(),
                "phLevel", guardada.getPhLevel(),
                "turbidityLevel", guardada.getTurbidityLevel(),
                "alerts", guardada.getAlerts().name(),
                "fechaRegistro", guardada.getFechaRegistro() != null
                        ? guardada.getFechaRegistro().toString()
                        : null
        ));
    }

    /**
     * Solicita al ESP32 del usuario autenticado que envíe las últimas mediciones.
     * En una arquitectura real esto enviaría una petición HTTP al dispositivo (ej. GET/POST a su IP:puerto).
     * Aquí se crea una solicitud lógica y se devuelve información del dispositivo + última medición conocida.
     */
    @PostMapping("/obtener-medidas")
    public ResponseEntity<?> obtenerMedidasDelEsp32(
            @RequestParam(value = "dispositivo", required = false) Long dispositivoId) {
        Authentication auth = SecurityContextHolder.getContext().getAuthentication();
        if (auth == null || !auth.isAuthenticated() || "anonymousUser".equals(auth.getName())) {
            return ResponseEntity.status(HttpStatus.UNAUTHORIZED)
                    .body(Map.of("error", "Usuario no autenticado"));
        }
        String username = auth.getName();
        Optional<User> userOpt = userService.buscarPorUsername(username);
        if (userOpt.isEmpty()) {
            return ResponseEntity.status(HttpStatus.NOT_FOUND)
                    .body(Map.of("error", "Usuario no encontrado"));
        }
        User user = userOpt.get();
        List<DispositivoESP32> dispositivos = dispositivoService.listarPorUsuario(user.getIdUsuarios());
        if (dispositivos == null || dispositivos.isEmpty()) {
            return ResponseEntity.status(HttpStatus.NOT_FOUND)
                    .body(Map.of("error", "No hay dispositivos registrados para este usuario"));
        }
        // Usar el dispositivo solicitado (si es del usuario) o el primero de su lista
        DispositivoESP32 dispositivo = dispositivos.get(0);
        if (dispositivoId != null) {
            for (DispositivoESP32 candidato : dispositivos) {
                if (candidato.getIdDispositivo().equals(dispositivoId)) {
                    dispositivo = candidato;
                    break;
                }
            }
        }
        Map<String, Object> respuesta = new HashMap<>();
        respuesta.put("mensaje", "Solicitud enviada al ESP32 del usuario para obtener las últimas mediciones");
        respuesta.put("dispositivoId", dispositivo.getIdDispositivo());
        respuesta.put("macAddress", dispositivo.getMacAddress());
        respuesta.put("nombreDispositivo", dispositivo.getNombreDispositivo());
        respuesta.put("activo", dispositivo.getActivo());
        if (dispositivo.getIpAddress() != null) {
            respuesta.put("ipAddress", dispositivo.getIpAddress());
        }
        if (dispositivo.getPuerto() != null) {
            respuesta.put("puerto", dispositivo.getPuerto());
        }
        Optional<Wather> ultima = watherService.buscarUltimaMedicionPorDispositivo(dispositivo);
        if (ultima.isPresent()) {
            Wather m = ultima.get();
            respuesta.put("ultimaMedicion", Map.of(
                    "idMedicion", m.getIdWather(),
                    "phLevel", m.getPhLevel(),
                    "turbidityLevel", m.getTurbidityLevel(),
                    "alerts", m.getAlerts() != null ? m.getAlerts().name() : null,
                    "fechaRegistro", m.getFechaRegistro() != null ? m.getFechaRegistro().toString() : null
            ));
        } else {
            respuesta.put("ultimaMedicion", null);
            respuesta.put("info", "No hay mediciones registradas aún. El ESP32 debe enviar las mediciones al endpoint /api/esp32/mediciones");
        }
        return ResponseEntity.ok(respuesta);
    }

    /**
     * Variante GET para facilitar pruebas desde navegador
     */
    @GetMapping("/obtener-medidas")
    public ResponseEntity<?> obtenerMedidasDelEsp32Get(
            @RequestParam(value = "dispositivo", required = false) Long dispositivoId) {
        return obtenerMedidasDelEsp32(dispositivoId);
    }

    private Optional<Wather.Alerta> parseAlerta(String valor) {
        if (valor == null || valor.isBlank()) {
            return Optional.empty();
        }
        try {
            return Optional.of(Wather.Alerta.valueOf(valor.trim().toUpperCase()));
        } catch (IllegalArgumentException e) {
            return Optional.empty();
        }
    }
}