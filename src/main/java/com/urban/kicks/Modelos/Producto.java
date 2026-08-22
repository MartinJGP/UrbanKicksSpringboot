package com.urban.kicks.Modelos;

import jakarta.persistence.*;
import lombok.Getter;
import lombok.Setter;
import org.hibernate.annotations.ColumnDefault;

import java.math.BigDecimal;
import java.time.Instant;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;
import jakarta.validation.constraints.DecimalMin;

@Getter
@Setter
@Entity
@Table(name = "producto")
public class Producto {
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    @Column(name = "id_producto", nullable = false)
    private Integer id;

    @NotBlank
    @Size(max = 100)
    @Column(name = "nombre_producto", nullable = false, length = 100)
    private String nombreProducto;

    @Size(max = 50)
    @Column(name = "marca", length = 50)
    private String marca;

    @Size(max = 50)
    @Column(name = "modelo_producto", length = 50)
    private String modeloProducto;

    @Lob
    @Column(name = "descripcion")
    private String descripcion;

    @Size(max = 30)
    @Column(name = "pais_origen", length = 30)
    private String paisOrigen;

    @NotNull
    @DecimalMin(value = "0.0", inclusive = true)
    @Column(name = "precio", nullable = false, precision = 10, scale = 2)
    private BigDecimal precio;

    @ColumnDefault("'ACTIVO'")
    @Column(name = "estado", length = 10)
    private String estado;

    @ColumnDefault("CURRENT_TIMESTAMP")
    @Column(name = "fecha_creacion")
    private Instant fechaCreacion;

    @Size(max = 250)
    @Column(name = "url_img", length = 250)
    private String urlImg;
    // Relación ManyToOne con Categoria (campo usado por repositorio y consultas)
    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "id_categoria")
    private Categoria categoria;

}