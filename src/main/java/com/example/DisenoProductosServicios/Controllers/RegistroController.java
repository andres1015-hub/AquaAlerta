package com.example.DisenoProductosServicios.Controllers;

import com.example.DisenoProductosServicios.Models.User;
import com.example.DisenoProductosServicios.Repositories.UserRepository;
import com.example.DisenoProductosServicios.Security.HttpSessionHelper;
import jakarta.servlet.http.HttpSession;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestParam;

@Controller
public class RegistroController {

    // Longitudes máximas definidas en la entidad User (evita errores de BD por exceso de longitud)
    private static final int MAX_NOMBRE = 30;
    private static final int MAX_APELLIDO = 30;
    private static final int MAX_USERNAME = 20;

    @Autowired
    private UserRepository userRepository;

    @Autowired
    private PasswordEncoder passwordEncoder;

    @GetMapping("/registro")
    public String registro(Model model, HttpSession session){
        if (HttpSessionHelper.estaLogueado(session)) {
            return "redirect:/";
        }
        model.addAttribute("title", "Registrarse");
        model.addAttribute("user",new User());
        return "Registro";
    }

    /**
     * Registro de usuarios. Solo se solicitan nombre, apellido, usuario y contraseña:
     * el DNI ya no forma parte del registro.
     */
    @PostMapping("/registrar")
    public String registrar(@RequestParam("nombre") String nombre,
                            @RequestParam("apellido") String apellido,
                            @RequestParam("username") String username,
                            @RequestParam("password") String password,
                            Model model,
                            HttpSession session) {

        if (HttpSessionHelper.estaLogueado(session)) {
            return "redirect:/";
        }

        nombre = nombre == null ? "" : nombre.trim();
        apellido = apellido == null ? "" : apellido.trim();
        username = username == null ? "" : username.trim();

        String errorValidacion = validar(nombre, apellido, username, password);
        if (errorValidacion != null) {
            return errorRegistro(model, errorValidacion);
        }

        // Verificar si el nombre de usuario ya existe
        if (!userRepository.findByUsername(username).isEmpty()) {
            return errorRegistro(model, "El nombre de usuario ya está en uso");
        }

        // Crear nuevo usuario con contraseña encriptada (sin DNI)
        User user = new User();
        user.setName(nombre);
        user.setLastname(apellido);
        user.setUsername(username);
        user.setPassword(passwordEncoder.encode(password));
        user.setRol(User.Rol.USUARIO); // Rol por defecto

        try {
            userRepository.save(user);
            model.addAttribute("success", "Registro exitoso. Ya puede iniciar sesión.");
            return "Login";
        } catch (Exception e) {
            return errorRegistro(model, "Error al registrar el usuario: " + e.getMessage());
        }
    }

    /** Validaciones de servidor: campos obligatorios y longitudes compatibles con la BD. */
    private String validar(String nombre, String apellido, String username, String password) {
        if (nombre.isEmpty() || apellido.isEmpty() || username.isEmpty() || password == null || password.isEmpty()) {
            return "Completa todos los campos";
        }
        if (nombre.length() > MAX_NOMBRE) {
            return "El nombre no puede superar los " + MAX_NOMBRE + " caracteres";
        }
        if (apellido.length() > MAX_APELLIDO) {
            return "El apellido no puede superar los " + MAX_APELLIDO + " caracteres";
        }
        if (username.length() > MAX_USERNAME) {
            return "El usuario no puede superar los " + MAX_USERNAME + " caracteres";
        }
        return null;
    }

    private String errorRegistro(Model model, String mensaje) {
        model.addAttribute("title", "Registrarse");
        model.addAttribute("user", new User());
        model.addAttribute("error", mensaje);
        return "Registro";
    }
}
