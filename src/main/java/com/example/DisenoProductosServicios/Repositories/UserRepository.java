package com.example.DisenoProductosServicios.Repositories;

import com.example.DisenoProductosServicios.Models.User;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;
import java.util.Optional;

public interface UserRepository extends JpaRepository<User,Long> {
    Optional<User> findByDni(String dni);
    List<User>findByUsername(String username);
    Optional<User> findByUsernameIgnoreCase(String username);

    List<User> findByEstado(User.EstadoUsuario estado);
    List<User> findByEstadoNot(User.EstadoUsuario estado);
}
