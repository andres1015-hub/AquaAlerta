package com.example.DisenoProductosServicios.Controllers;

import com.example.DisenoProductosServicios.Security.HttpSessionHelper;
import jakarta.servlet.http.HttpSession;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.GetMapping;

@Controller
public class LoginController {

    @GetMapping("/login")
    public String login(Model model, HttpSession session){
        if (HttpSessionHelper.estaLogueado(session)) {
            return "redirect:/";
        }
        model.addAttribute("title", "Iniciar Sesión");
        return "Login";
    }

}