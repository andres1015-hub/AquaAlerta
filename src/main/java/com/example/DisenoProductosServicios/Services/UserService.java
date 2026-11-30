package com.example.DisenoProductosServicios.Services;

import com.example.DisenoProductosServicios.Models.User;
import com.example.DisenoProductosServicios.Repositories.UserRepository;
import com.example.DisenoProductosServicios.ResourceNotFoundException;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;
import java.util.Optional;

@Service
public class UserService {

    private final UserRepository userRepository;
    private final PasswordEncoder passwordEncoder;

    public UserService(UserRepository userRepository, PasswordEncoder passwordEncoder) {
        this.userRepository = userRepository;
        this.passwordEncoder = passwordEncoder;
    }

    /** Registro total de usuarios: todos los estados (incluye eliminados). */
    @Transactional(readOnly = true)
    public List<User> listarTodos() {
        return userRepository.findAll();
    }

    /** Solo los usuarios vigentes (ACTIVO o INACTIVO); los eliminados se muestran aparte. */
    @Transactional(readOnly = true)
    public List<User> listarNoEliminados() {
        return userRepository.findByEstadoNot(User.EstadoUsuario.ELIMINADO);
    }

    /** Solo los usuarios con estado ELIMINADO (borrado lógico). */
    @Transactional(readOnly = true)
    public List<User> listarEliminados() {
        return userRepository.findByEstado(User.EstadoUsuario.ELIMINADO);
    }

    @Transactional(readOnly = true)
    public User listarPorId(Long id) {
        return userRepository.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException("Usuario no encontrado con ID: " + id));
    }

    @Transactional(readOnly = true)
    public User listarDNI(String dni) {
        return userRepository.findByDni(dni)
                .orElseThrow(() -> new ResourceNotFoundException("Usuario no encontrado con DNI: " + dni));
    }

    @Transactional(readOnly = true)
    public Optional<User> buscarPorUsername(String username) {
        return userRepository.findByUsernameIgnoreCase(username);
    }

    @Transactional
    public User actualizar(User user) {
        return userRepository.save(user);
    }

    @Transactional
    public void cambiarRol(Long id, User.Rol rol) {
        User user = listarPorId(id);
        user.setRol(rol);
        userRepository.save(user);
    }

    /** Cambia el estado de un usuario a un valor concreto (ACTIVO / INACTIVO / ELIMINADO). */
    @Transactional
    public void cambiarEstado(Long id, User.EstadoUsuario estado) {
        User user = listarPorId(id);
        user.setEstado(estado);
        userRepository.save(user);
    }

    /** Alterna entre ACTIVO e INACTIVO (no afecta a los eliminados). */
    @Transactional
    public void alternarEstado(Long id) {
        User user = listarPorId(id);
        User.EstadoUsuario actual = user.getEstado();
        if (actual == User.EstadoUsuario.ELIMINADO) {
            return; // los eliminados solo se restauran
        }
        user.setEstado(actual == User.EstadoUsuario.ACTIVO
                ? User.EstadoUsuario.INACTIVO
                : User.EstadoUsuario.ACTIVO);
        userRepository.save(user);
    }

    /** Borrado lógico: marca al usuario como ELIMINADO conservando su registro en la BD. */
    @Transactional
    public void marcarEliminado(Long id) {
        User user = listarPorId(id);
        user.setEstado(User.EstadoUsuario.ELIMINADO);
        userRepository.save(user);
    }

    /** Restaura un usuario eliminado (vuelve a ACTIVO). */
    @Transactional
    public void restaurar(Long id) {
        User user = listarPorId(id);
        user.setEstado(User.EstadoUsuario.ACTIVO);
        userRepository.save(user);
    }

    /** Actualiza la contraseña de un usuario (codificada con BCrypt). */
    @Transactional
    public void cambiarPassword(Long id, String nuevaPassword) {
        User user = listarPorId(id);
        user.setPassword(passwordEncoder.encode(nuevaPassword));
        userRepository.save(user);
    }
}