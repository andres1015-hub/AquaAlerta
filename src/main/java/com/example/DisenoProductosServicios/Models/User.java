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
@Table(name="usuarios")
public class User {
    public enum Rol{
        ADMINISTRADOR, USUARIO
    }

    public enum EstadoUsuario {
        ACTIVO, INACTIVO, ELIMINADO
    }

    @Id
    @GeneratedValue(strategy=GenerationType.IDENTITY)
    @Column(name="id_usuario", nullable=false)
    private Long idUsuarios;
    @Column(name="nombre", nullable=false, length=30)
    private String name;
    @Column(name="apellidos", nullable=false,length=30)
    private String lastname;
    /**
     * DNI: dato histórico y opcional. Ya no se solicita en el registro, por lo que puede ser nulo.
     * Se conserva para los usuarios que ya lo tienen guardado. La restricción UNIQUE se mantiene
     * (PostgreSQL permite varios NULL en una columna única).
     */
    @Column(name="DNI", nullable=true, length=8, unique=true)
    private String dni;
    @Enumerated(EnumType.STRING)
    @Column(name="rol",nullable=false)
    private Rol rol;
    @Column(name="username",nullable=false,length=20,unique=true)
    private String username;
    @Column(name="password",nullable=false)
    private String password;
    @Enumerated(EnumType.STRING)
    @Column(name="estado",nullable=false,length=20)
    private EstadoUsuario estado = EstadoUsuario.ACTIVO;
    @OneToMany(mappedBy = "usuario", cascade = CascadeType.ALL, orphanRemoval = true)
    @JsonIgnore
    private List<DispositivoESP32> dispositivos;
}
