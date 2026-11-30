package com.example.DisenoProductosServicios.Repositories;

import java.time.LocalDateTime;
import java.util.List;
import java.util.Optional;

import com.example.DisenoProductosServicios.Models.DispositivoESP32;
import com.example.DisenoProductosServicios.Models.Wather;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

public interface WatherRepository extends JpaRepository<Wather, Long> {

    // Compatibilidad: todas las lecturas de un dispositivo
    List<Wather> findByDispositivo(DispositivoESP32 dispositivo);

    // Lecturas de un dispositivo, de la más reciente a la más antigua
    List<Wather> findByDispositivoOrderByFechaRegistroDesc(DispositivoESP32 dispositivo);

    // Lecturas de un dispositivo con paginación (ej. las últimas N)
    List<Wather> findByDispositivoOrderByFechaRegistroDesc(DispositivoESP32 dispositivo, Pageable pageable);

    // Última lectura registrada de un dispositivo
    Optional<Wather> findFirstByDispositivoOrderByFechaRegistroDesc(DispositivoESP32 dispositivo);

    // Lecturas de un dispositivo posteriores a una fecha (ej. últimas 24 horas)
    List<Wather> findByDispositivoAndFechaRegistroAfter(DispositivoESP32 dispositivo, LocalDateTime fecha);

    // Cantidad de mediciones registradas por dispositivo
    long countByDispositivo(DispositivoESP32 dispositivo);

    // Elimina todas las mediciones de un dispositivo (requiere @Transactional)
    void deleteByDispositivo(DispositivoESP32 dispositivo);

    // Fechas ya registradas de un dispositivo dentro de un rango (usado por la importación para evitar duplicados)
    @Query("select w.fechaRegistro from Wather w "
            + "where w.dispositivo = :dispositivo and w.fechaRegistro between :desde and :hasta")
    List<LocalDateTime> findFechasRegistroEntre(@Param("dispositivo") DispositivoESP32 dispositivo,
                                                @Param("desde") LocalDateTime desde,
                                                @Param("hasta") LocalDateTime hasta);
}
