package com.example.DisenoProductosServicios.Controllers;

import com.example.DisenoProductosServicios.Models.DispositivoESP32;
import com.example.DisenoProductosServicios.Models.User;
import com.example.DisenoProductosServicios.ResourceNotFoundException;
import com.example.DisenoProductosServicios.Services.DispositivoESP32Service;
import com.example.DisenoProductosServicios.Services.UserService;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.servlet.mvc.support.RedirectAttributes;

import java.util.List;
import java.util.regex.Pattern;

/**
 * Panel del usuario autenticado:
 *  - Cualquier usuario puede registrar / activar / desactivar / eliminar sus dispositivos ESP32.
 *  - El rol ADMINISTRADOR puede además administrar los usuarios existentes (rol, estado, eliminar).
 * La autorización de /panel/usuarios/** la garantiza SecurityConfig (hasRole ADMINISTRADOR).
 */
@Controller
public class PanelController {

    private static final Pattern MAC_PATTERN =
            Pattern.compile("^([0-9A-Fa-f]{2}[:-]){5}[0-9A-Fa-f]{2}$");

    private final UserService userService;
    private final DispositivoESP32Service dispositivoService;
    private final PasswordEncoder passwordEncoder;

    public PanelController(UserService userService, DispositivoESP32Service dispositivoService,
                           PasswordEncoder passwordEncoder) {
        this.userService = userService;
        this.dispositivoService = dispositivoService;
        this.passwordEncoder = passwordEncoder;
    }

    @GetMapping("/panel")
    public String panel(Model model) {
        User current = usuarioActual();
        model.addAttribute("title", "Panel de Usuario");
        model.addAttribute("currentUser", current);
        model.addAttribute("activePage", "panel");
        model.addAttribute("dispositivos", dispositivoService.listarPorUsuario(current.getIdUsuarios()));
        if (current.getRol() == User.Rol.ADMINISTRADOR) {
            List<User> noEliminados = userService.listarNoEliminados();
            List<User> eliminados = userService.listarEliminados();
            model.addAttribute("usuarios", noEliminados);
            model.addAttribute("usuariosEliminados", eliminados);
            // Registro total: incluye activos, inactivos y eliminados
            long totalActivos = noEliminados.stream()
                    .filter(u -> u.getEstado() == User.EstadoUsuario.ACTIVO).count();
            long totalInactivos = noEliminados.stream()
                    .filter(u -> u.getEstado() == User.EstadoUsuario.INACTIVO).count();
            model.addAttribute("totalActivos", totalActivos);
            model.addAttribute("totalInactivos", totalInactivos);
            model.addAttribute("totalEliminados", (long) eliminados.size());
            model.addAttribute("totalUsuarios", totalActivos + totalInactivos + eliminados.size());
        }
        return "panel";
    }

    // ── Dispositivos del usuario ─────────────────────────────────────

    @PostMapping("/panel/registrar-dispositivo")
    public String registrarDispositivo(@RequestParam("mac") String mac,
                                       @RequestParam(value = "nombre", required = false) String nombre,
                                       RedirectAttributes ra) {
        String macLimpia = mac == null ? "" : mac.trim().toUpperCase();
        if (!MAC_PATTERN.matcher(macLimpia).matches()) {
            ra.addFlashAttribute("error", "La dirección MAC no es válida (formato esperado: AA:BB:CC:DD:EE:FF).");
            return "redirect:/panel";
        }

        DispositivoESP32 dispositivo = new DispositivoESP32();
        dispositivo.setMacAddress(macLimpia);
        dispositivo.setNombreDispositivo(nombre == null || nombre.isBlank() ? null : nombre.trim());
        dispositivo.setActivo(true);
        dispositivo.setUsuario(usuarioActual());

        try {
            dispositivoService.crear(dispositivo);
            ra.addFlashAttribute("success", "Dispositivo " + macLimpia + " registrado correctamente.");
        } catch (DataIntegrityViolationException e) {
            ra.addFlashAttribute("error", "Ya existe un dispositivo registrado con la MAC " + macLimpia + ".");
        }
        return "redirect:/panel";
    }

    @PostMapping("/panel/dispositivo/{id}/estado")
    public String cambiarEstadoDispositivo(@PathVariable Long id, RedirectAttributes ra) {
        DispositivoESP32 dispositivo = dispositivoService.listarPorId(id);
        if (!esPropietario(usuarioActual(), dispositivo)) {
            ra.addFlashAttribute("error", "El dispositivo no pertenece a tu cuenta.");
            return "redirect:/panel";
        }
        dispositivo.setActivo(!Boolean.TRUE.equals(dispositivo.getActivo()));
        dispositivoService.actualizar(dispositivo);
        ra.addFlashAttribute("success", "Estado del dispositivo actualizado.");
        return "redirect:/panel";
    }

    @PostMapping("/panel/dispositivo/{id}/eliminar")
    public String eliminarDispositivo(@PathVariable Long id, RedirectAttributes ra) {
        DispositivoESP32 dispositivo = dispositivoService.listarPorId(id);
        if (!esPropietario(usuarioActual(), dispositivo)) {
            ra.addFlashAttribute("error", "El dispositivo no pertenece a tu cuenta.");
            return "redirect:/panel";
        }
        dispositivoService.eliminarPorId(id);
        ra.addFlashAttribute("success", "Dispositivo eliminado.");
        return "redirect:/panel";
    }

    // ── Administración de usuarios (solo ADMINISTRADOR) ──────────────

    @PostMapping("/panel/usuarios/{id}/rol")
    public String cambiarRol(@PathVariable Long id, @RequestParam("rol") String rol, RedirectAttributes ra) {
        User objetivo = userService.listarPorId(id);
        if (objetivo.getIdUsuarios().equals(usuarioActual().getIdUsuarios())) {
            ra.addFlashAttribute("error", "No puedes cambiar tu propio rol.");
            return "redirect:/panel";
        }
        if (objetivo.getEstado() == User.EstadoUsuario.ELIMINADO) {
            ra.addFlashAttribute("error", "Restaura al usuario " + objetivo.getUsername() + " antes de cambiar su rol.");
            return "redirect:/panel";
        }
        try {
            User.Rol nuevoRol = User.Rol.valueOf(rol.trim().toUpperCase());
            userService.cambiarRol(id, nuevoRol);
            ra.addFlashAttribute("success", "Rol de " + objetivo.getUsername() + " actualizado a " + nuevoRol + ".");
        } catch (IllegalArgumentException e) {
            ra.addFlashAttribute("error", "Rol inválido: " + rol);
        }
        return "redirect:/panel";
    }

    @PostMapping("/panel/usuarios/{id}/estado")
    public String cambiarEstadoUsuario(@PathVariable Long id, RedirectAttributes ra) {
        User objetivo = userService.listarPorId(id);
        if (objetivo.getIdUsuarios().equals(usuarioActual().getIdUsuarios())) {
            ra.addFlashAttribute("error", "No puedes desactivar tu propia cuenta.");
            return "redirect:/panel";
        }
        if (objetivo.getEstado() == User.EstadoUsuario.ELIMINADO) {
            ra.addFlashAttribute("error", "El usuario está eliminado. Usa Restaurar para reactivarlo.");
            return "redirect:/panel";
        }
        userService.alternarEstado(id);
        ra.addFlashAttribute("success", "Estado de " + objetivo.getUsername() + " actualizado.");
        return "redirect:/panel";
    }

    @PostMapping("/panel/usuarios/{id}/eliminar")
    public String eliminarUsuario(@PathVariable Long id, RedirectAttributes ra) {
        User objetivo = userService.listarPorId(id);
        if (objetivo.getIdUsuarios().equals(usuarioActual().getIdUsuarios())) {
            ra.addFlashAttribute("error", "No puedes eliminar tu propia cuenta.");
            return "redirect:/panel";
        }
        userService.marcarEliminado(id);
        ra.addFlashAttribute("success", "Usuario " + objetivo.getUsername() + " marcado como eliminado (borrado lógico).");
        return "redirect:/panel";
    }

    @PostMapping("/panel/usuarios/{id}/restaurar")
    public String restaurarUsuario(@PathVariable Long id, RedirectAttributes ra) {
        User objetivo = userService.listarPorId(id);
        userService.restaurar(id);
        ra.addFlashAttribute("success", "Usuario " + objetivo.getUsername() + " restaurado. Ya puede iniciar sesión.");
        return "redirect:/panel";
    }

    // ── Cuenta propia (todos los roles) ────────────────────────────

    @PostMapping("/panel/cambiar-password")
    public String cambiarPassword(@RequestParam("passwordActual") String passwordActual,
                                  @RequestParam("nuevaPassword") String nuevaPassword,
                                  @RequestParam("confirmarPassword") String confirmarPassword,
                                  RedirectAttributes ra) {
        User user = usuarioActual();

        if (passwordActual == null || !passwordEncoder.matches(passwordActual, user.getPassword())) {
            ra.addFlashAttribute("error", "La contraseña actual no es correcta.");
            return "redirect:/panel";
        }
        if (nuevaPassword == null || nuevaPassword.length() < 8) {
            ra.addFlashAttribute("error", "La nueva contraseña debe tener al menos 8 caracteres.");
            return "redirect:/panel";
        }
        if (!nuevaPassword.equals(confirmarPassword)) {
            ra.addFlashAttribute("error", "La confirmación no coincide con la nueva contraseña.");
            return "redirect:/panel";
        }
        if (passwordEncoder.matches(nuevaPassword, user.getPassword())) {
            ra.addFlashAttribute("error", "La nueva contraseña debe ser distinta de la actual.");
            return "redirect:/panel";
        }

        userService.cambiarPassword(user.getIdUsuarios(), nuevaPassword);
        ra.addFlashAttribute("success", "Contraseña actualizada correctamente. Úsala en tu próximo inicio de sesión.");
        return "redirect:/panel";
    }

    // ── Helpers ──────────────────────────────────────────────────────

    private User usuarioActual() {
        Authentication auth = SecurityContextHolder.getContext().getAuthentication();
        String username = auth != null ? auth.getName() : null;
        return userService.buscarPorUsername(username)
                .orElseThrow(() -> new ResourceNotFoundException("Sesión inválida o usuario inexistente"));
    }

    private boolean esPropietario(User usuario, DispositivoESP32 dispositivo) {
        return dispositivo.getUsuario() != null
                && dispositivo.getUsuario().getIdUsuarios().equals(usuario.getIdUsuarios());
    }
}