package com.urban.kicks.Modelos;

import jakarta.persistence.*;
import lombok.Getter;
import lombok.Setter;

import java.math.BigDecimal;
import java.time.Instant;
import jakarta.validation.constraints.NotNull;

@Getter
@Setter
@Entity
@Table(name = "pedido")
public class Pedido {
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    @Column(name = "id_pedido", nullable = false)
    private Integer id;

    @NotNull
    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "id_usuario", nullable = false)
    private Usuario idUsuario;

    // Usamos Instant y manejamos explícitamente la asignación en PrePersist/PreUpdate
    @NotNull
    @Column(name = "fecha", nullable = false)
    private Instant fecha;

    @Column(name = "estado")
    private String estado;

    @Lob
    @Column(name = "direccion_envio")
    private String direccionEnvio;

    @Column(name = "ciudad", length = 50)
    private String ciudad;

    @Column(name = "celular_contacto", length = 15)
    private String celularContacto;

    @Column(name = "total_pedido", precision = 10, scale = 2)
    private BigDecimal totalPedido;


    @PrePersist
    public void prePersist() {
        if (this.fecha == null) this.fecha = Instant.now();
    }

    @PreUpdate
    public void preUpdate() {

        this.fecha = Instant.now();
    }

}