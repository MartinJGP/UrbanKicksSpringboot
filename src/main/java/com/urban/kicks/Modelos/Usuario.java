package com.urban.kicks.Modelos;

import jakarta.persistence.*;
import lombok.Getter;
import lombok.Setter;
import org.hibernate.annotations.ColumnDefault;

import java.time.Instant;
import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;

@Getter
@Setter
@Entity
@Table(name = "usuario")
public class Usuario {
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    @Column(name = "id_usuario", nullable = false)
    private Integer id;

    @NotBlank
    @Size(max = 25)
    @Column(name = "usuario", nullable = false, length = 25)
    private String usuario;

    @NotBlank
    @Size(min = 6, max = 150)
    @Column(name = "password", nullable = false, length = 150)
    private String password;

    @NotBlank
    @Email
    @Size(max = 50)
    @Column(name = "correo", nullable = false, length = 50)
    private String correo;

    @NotBlank
    @Size(max = 20)
    @Column(name = "rol", nullable = false, length = 20)
    private String rol;

    @Size(max = 50)
    @Column(name = "nombre", length = 50)
    private String nombre;

    @Size(max = 50)
    @Column(name = "apellido", length = 50)
    private String apellido;

    @Pattern(regexp = "^\\d{8}$", message = "DNI debe tener 8 dígitos")
    @Column(name = "dni", length = 8)
    private String dni;

    @Pattern(regexp = "^[0-9+\\- ]{6,15}$", message = "Celular inválido")
    @Column(name = "celular", length = 15)
    private String celular;

    @ColumnDefault("CURRENT_TIMESTAMP")
    @Column(name = "fecha_creacion")
    private Instant fechaCreacion;

    @NotBlank
    @ColumnDefault("'ACTIVO'")
    @Column(name = "estado", length = 12)
    private String estado;

}