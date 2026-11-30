package com.example.DisenoProductosServicios.Repositories;

import com.example.DisenoProductosServicios.Models.DispositivoESP32;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;
import java.util.Optional;

public interface DispositivoESP32Repository extends JpaRepository<DispositivoESP32, Long> {

    Optional<DispositivoESP32> findByMacAddress(String macAddress);

    List<DispositivoESP32> findByUsuario_IdUsuarios(Long idUsuarios);
}