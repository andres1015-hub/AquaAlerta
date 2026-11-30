package com.example.DisenoProductosServicios.Config;

import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.security.config.annotation.web.builders.HttpSecurity;
import org.springframework.security.config.annotation.web.configuration.EnableWebSecurity;
import org.springframework.security.crypto.bcrypt.BCryptPasswordEncoder;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.security.web.SecurityFilterChain;
import org.springframework.security.web.servlet.util.matcher.PathPatternRequestMatcher;

@Configuration
@EnableWebSecurity
public class SecurityConfig {

    @Bean
    public SecurityFilterChain securityFilterChain(HttpSecurity http) throws Exception {
        http
                .authorizeHttpRequests(auth -> auth
                        .requestMatchers("/", "/login", "/registro", "/registrar", "/css/**", "/images/**","/js/**",
                                "/error").permitAll()
                        // El ESP32 se identifica por MAC: su endpoint se permite sin sesión.
                        // Usamos PathPatternRequestMatcher (matcher nativo de Spring Security 7)
                        // para matchear sobre la ruta real, sin depender de los mappings de Spring MVC.
                        .requestMatchers(PathPatternRequestMatcher.pathPattern("/api/**")).permitAll()
                        // La administración de usuarios es exclusiva del rol ADMINISTRADOR
                        .requestMatchers(PathPatternRequestMatcher.pathPattern("/panel/usuarios/**")).hasRole("ADMINISTRADOR")
                        .anyRequest().authenticated()
                )
                // El ESP32 no gestiona sesiones ni tokens CSRF (es un cliente M2M):
                // se excluye del filtro CSRF toda la API /api/**.
                .csrf(csrf -> csrf.ignoringRequestMatchers(PathPatternRequestMatcher.pathPattern("/api/**")))
                .formLogin(form -> form
                        .loginPage("/login")
                        .defaultSuccessUrl("/Dashboard", true)
                        .permitAll()
                )
                .logout(logout -> logout
                        .logoutSuccessUrl("/")
                        .permitAll()
                );
        return http.build();
    }

    @Bean
    public PasswordEncoder passwordEncoder() {
        return new BCryptPasswordEncoder();
    }
}
