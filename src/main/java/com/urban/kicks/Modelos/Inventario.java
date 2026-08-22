package com.urban.kicks.Modelos;

import jakarta.persistence.*;
import lombok.Getter;
import lombok.Setter;
import org.hibernate.annotations.ColumnDefault;
import org.hibernate.annotations.OnDelete;
import org.hibernate.annotations.OnDeleteAction;

import java.time.Instant;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;

@Getter
@Setter
@Entity
@Table(name = "inventario")
public class Inventario {
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    @Column(name = "id_inventario", nullable = false)
    private Integer id;

    @NotNull
    @OneToOne(fetch = FetchType.LAZY, optional = false)
    @OnDelete(action = OnDeleteAction.CASCADE)
    @JoinColumn(name = "id_producto_detalle", nullable = false)
    private ProductoDetalle idProductoDetalle;

    @NotNull
    @Min(0)
    @ColumnDefault("0")
    @Column(name = "stock", nullable = false)
    private Integer stock;

    @Min(0)
    @ColumnDefault("5")
    @Column(name = "stock_minimo")
    private Integer stockMinimo;

    @NotBlank
    @Size(max = 100)
    @Column(name = "SKU", nullable = false, length = 100)
    private String sku;

    @ColumnDefault("CURRENT_TIMESTAMP")
    @Column(name = "fecha_actualizacion")
    private Instant fechaActualizacion;

    @Column(name = "descripcion")
    private String descripcion;

}