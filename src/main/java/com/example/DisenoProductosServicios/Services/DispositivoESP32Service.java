package com.example.DisenoProductosServicios.Services;

import com.example.DisenoProductosServicios.Models.DispositivoESP32;
import com.example.DisenoProductosServicios.Repositories.DispositivoESP32Repository;
import com.example.DisenoProductosServicios.ResourceNotFoundException;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;
import java.util.Optional;

@Service
public class DispositivoESP32Service {
    private final DispositivoESP32Repository dispositivoESP32Repository;

    public DispositivoESP32Service(DispositivoESP32Repository dispositivoESP32Repository) {
        this.dispositivoESP32Repository = dispositivoESP32Repository;
    }

    @Transactional(readOnly = true)
    public List<DispositivoESP32> listarTodos() {
        return dispositivoESP32Repository.findAll();
    }

    /** Lista los dispositivos que pertenecen a un usuario concreto (usado por el panel). */
    @Transactional(readOnly = true)
    public List<DispositivoESP32> listarPorUsuario(Long idUsuario) {
        return dispositivoESP32Repository.findByUsuario_IdUsuarios(idUsuario);
    }

    @Transactional(readOnly = true)
    public DispositivoESP32 listarPorId(Long id) {
        return dispositivoESP32Repository.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException("Dispositivo no encontrado con ID: " + id));
    }

    /** Busca un dispositivo por su dirección MAC (usado por el ESP32 para reportar mediciones). */
    @Transactional(readOnly = true)
    public Optional<DispositivoESP32> buscarPorMac(String macAddress) {
        return dispositivoESP32Repository.findByMacAddress(macAddress);
    }

    @Transactional
    public DispositivoESP32 crear(DispositivoESP32 dispositivo) {
        return dispositivoESP32Repository.save(dispositivo);
    }

    @Transactional
    public DispositivoESP32 actualizar(DispositivoESP32 dispositivo) {
        return dispositivoESP32Repository.save(dispositivo);
    }

    @Transactional
    public void eliminarPorId(Long id) {
        dispositivoESP32Repository.deleteById(id);
    }
}