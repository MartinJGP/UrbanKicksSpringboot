package com.urban.kicks.Modelos;

import jakarta.persistence.*;
import lombok.Getter;
import lombok.Setter;

import java.math.BigDecimal;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

@Getter
@Setter
@Entity
@Table(name = "talla")
public class Talla {
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    @Column(name = "id_talla", nullable = false)
    private Integer id;

    @Column(name = "us", precision = 4, scale = 2)
    private BigDecimal us;

    @Column(name = "eu", precision = 4, scale = 2)
    private BigDecimal eu;

    @Column(name = "cm", precision = 4, scale = 2)
    private BigDecimal cm;

    @Column(name = "uk", precision = 4, scale = 2)
    private BigDecimal uk;

    @NotBlank
    @Size(max = 20)
    @Column(name = "descripcion", nullable = false, length = 20)
    private String descripcion;

}