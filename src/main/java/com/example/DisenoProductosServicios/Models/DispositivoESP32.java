package com.example.DisenoProductosServicios.Models;

import com.fasterxml.jackson.annotation.JsonIgnore;
import jakarta.persistence.*;
import lombok.*;

import java.util.List;

@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
@Entity
@Table(name = "dispositivos_esp32")
public class DispositivoESP32 {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    @Column(name = "id_dispositivo", nullable = false)
    private Long idDispositivo;
    @Column(name = "mac_address", nullable = false, unique = true, length = 17)
    private String macAddress;
    @Column(name = "nombre_dispositivo", length = 50)
    private String nombreDispositivo;
    @Column(name = "estado")
    private Boolean activo = true;
    @Column(name = "ip_address", length = 45)
    private String ipAddress;
    @Column(name = "puerto")
    private Integer puerto;
    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "id_usuario", nullable = false)
    private User usuario;
    @OneToMany(mappedBy = "dispositivo", cascade = CascadeType.ALL, orphanRemoval = true)
    @JsonIgnore
    private List<Wather> mediciones;
}