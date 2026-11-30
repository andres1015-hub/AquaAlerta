package com.example.DisenoProductosServicios.Security;

import com.example.DisenoProductosServicios.Models.User;
import com.example.DisenoProductosServicios.Repositories.UserRepository;
import org.springframework.security.core.userdetails.UserDetails;
import org.springframework.security.core.userdetails.UserDetailsService;
import org.springframework.security.core.userdetails.UsernameNotFoundException;
import org.springframework.stereotype.Service;

import java.util.List;

@Service
public class CustomUserDetailsService implements UserDetailsService {

    private final UserRepository userRepository;

    public CustomUserDetailsService(UserRepository userRepository) {
        this.userRepository = userRepository;
    }

    @Override
    public UserDetails loadUserByUsername(String username) throws UsernameNotFoundException {
        // Obtenemos la lista que devuelve el repositorio
        List<User> users = userRepository.findByUsername(username);

        // Si la lista está vacía o es nula, el usuario no existe
        if (users == null || users.isEmpty()) {
            throw new UsernameNotFoundException("Usuario no encontrado: " + username);
        }

        // Tomamos el primer usuario encontrado (el username es único)
        User user = users.get(0);

        return org.springframework.security.core.userdetails.User.builder()
                .username(user.getUsername())
                .password(user.getPassword())
                .authorities("ROLE_" + user.getRol().name())
                // Solo las cuentas ACTIVAS pueden iniciar sesión (INACTIVO y ELIMINADO quedan fuera)
                .disabled(user.getEstado() != User.EstadoUsuario.ACTIVO)
                .build();
    }
}