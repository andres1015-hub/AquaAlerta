package com.example.DisenoProductosServicios.Services;

import com.example.DisenoProductosServicios.Models.DispositivoESP32;
import com.example.DisenoProductosServicios.Models.Wather;
import com.example.DisenoProductosServicios.Models.Wather.Alerta;
import com.example.DisenoProductosServicios.Repositories.WatherRepository;
import com.example.DisenoProductosServicios.ResourceNotFoundException;
import org.springframework.data.domain.PageRequest;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDateTime;
import java.util.HashSet;
import java.util.List;
import java.util.Optional;
import java.util.Set;

@Service
public class WatherService {

    // Rangos seguros (consistentes con el dashboard)
    private static final double PH_MIN = 6.5;
    private static final double PH_MAX = 8.5;
    private static final double TURBIDITY_MAX = 5.0;

    private final WatherRepository watherRepository;

    public WatherService(WatherRepository watherRepository) {
        this.watherRepository = watherRepository;
    }

    /**
     * Calcula el semáforo según los niveles:
     * - VERDE    : pH y turbidez dentro del rango seguro
     * - AMARILLO : solo uno de los dos parámetros fuera de rango
     * - ROJO     : ambos parámetros fuera de rango
     */
    public Alerta calcularSemaforo(Double phLevel, Double turbidityLevel) {
        boolean phOk = phLevel != null && phLevel >= PH_MIN && phLevel <= PH_MAX;
        boolean turbOk = turbidityLevel != null && turbidityLevel <= TURBIDITY_MAX;
        if (phOk && turbOk) {
            return Alerta.VERDE;
        }
        if (phOk || turbOk) {
            return Alerta.AMARILLO;
        }
        return Alerta.ROJO;
    }

    @Transactional(readOnly = true)
    public List<Wather> listarTodos() {
        return watherRepository.findAll();
    }

    @Transactional(readOnly = true)
    public Wather listarPorId(Long id) {
        return watherRepository.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException("Medición de agua no encontrada con ID: " + id));
    }

    @Transactional
    public Wather crear(Wather wather) {
        return watherRepository.save(wather);
    }

    /**
     * Registra una medición de forma segura: se asigna el dispositivo, se
     * registra la fecha/hora (si aún no la tiene) y se persiste en la BD.
     */
    @Transactional
    public Wather registrarMedicion(DispositivoESP32 dispositivo,
                                    Double phLevel,
                                    Double turbidityLevel,
                                    Alerta alerts) {
        Wather medicion = new Wather();
        medicion.setDispositivo(dispositivo);
        medicion.setPhLevel(phLevel);
        medicion.setTurbidityLevel(turbidityLevel);
        medicion.setAlerts(alerts);
        return watherRepository.save(medicion);
    }

    /**
     * Construye (sin guardar) una medición con fecha propia, como las que llegan por importación masiva.
     * El semáforo se calcula con la misma lógica y los mismos rangos que las mediciones del ESP32.
     */
    public Wather construirMedicion(DispositivoESP32 dispositivo, LocalDateTime fechaHora,
                                    Double phLevel, Double turbidityLevel) {
        Wather medicion = new Wather();
        medicion.setDispositivo(dispositivo);
        medicion.setPhLevel(phLevel);
        medicion.setTurbidityLevel(turbidityLevel);
        medicion.setAlerts(calcularSemaforo(phLevel, turbidityLevel));
        medicion.setFechaRegistro(fechaHora);
        return medicion;
    }

    /** Guarda varias mediciones en una sola transacción (todas o ninguna). */
    @Transactional
    public void guardarTodas(List<Wather> mediciones) {
        watherRepository.saveAll(mediciones);
    }

    /** Fechas/horas ya registradas de un dispositivo entre dos instantes (ambos incluidos). */
    @Transactional(readOnly = true)
    public Set<LocalDateTime> fechasRegistradasEntre(DispositivoESP32 dispositivo, LocalDateTime desde, LocalDateTime hasta) {
        return new HashSet<>(watherRepository.findFechasRegistroEntre(dispositivo, desde, hasta));
    }

    @Transactional
    public Wather actualizar(Wather wather) {
        return watherRepository.save(wather);
    }

    @Transactional
    public void eliminarPorId(Long id) {
        watherRepository.deleteById(id);
    }

    @Transactional
    public void eliminarPorDispositivo(DispositivoESP32 dispositivo) {
        watherRepository.deleteByDispositivo(dispositivo);
    }

    @Transactional(readOnly = true)
    public List<Wather> listarPorDispositivo(DispositivoESP32 dispositivo) {
        return watherRepository.findByDispositivo(dispositivo);
    }

    @Transactional(readOnly = true)
    public List<Wather> listarRecientesPorDispositivo(DispositivoESP32 dispositivo) {
        return watherRepository.findByDispositivoOrderByFechaRegistroDesc(dispositivo);
    }

    /** Devuelve las últimas {@code limite} mediciones de un dispositivo (más recientes primero). */
    @Transactional(readOnly = true)
    public List<Wather> listarUltimasPorDispositivo(DispositivoESP32 dispositivo, int limite) {
        int cantidad = Math.max(limite, 1);
        return watherRepository.findByDispositivoOrderByFechaRegistroDesc(
                dispositivo, PageRequest.of(0, cantidad));
    }

    /** Última medición registrada del dispositivo, si existe. */
    @Transactional(readOnly = true)
    public Optional<Wather> buscarUltimaMedicionPorDispositivo(DispositivoESP32 dispositivo) {
        return watherRepository.findFirstByDispositivoOrderByFechaRegistroDesc(dispositivo);
    }

    /** Mediciones de un dispositivo dentro de una ventana de tiempo (ej. las últimas 24 horas). */
    @Transactional(readOnly = true)
    public List<Wather> listarPorDispositivoEnLasUltimasHoras(DispositivoESP32 dispositivo, long horas) {
        LocalDateTime desde = LocalDateTime.now().minusHours(horas);
        return watherRepository.findByDispositivoAndFechaRegistroAfter(dispositivo, desde);
    }

    @Transactional(readOnly = true)
    public long contarPorDispositivo(DispositivoESP32 dispositivo) {
        return watherRepository.countByDispositivo(dispositivo);
    }
}