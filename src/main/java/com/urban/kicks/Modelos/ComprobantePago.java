package com.urban.kicks.Modelos;

import jakarta.persistence.*;
import lombok.Getter;
import lombok.Setter;
import org.hibernate.annotations.ColumnDefault;

import java.math.BigDecimal;
import java.time.Instant;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;

@Getter
@Setter
@Entity
@Table(name = "comprobante_pago")
public class ComprobantePago {
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    @Column(name = "id_comprobante_pago", nullable = false)
    private Integer id;

    @Column(name = "codigo_transaccion", length = 100)
    private String codigoTransaccion;

    @ColumnDefault("'EFECTIVO'")
    @Column(name = "id_pasarela_pago", length = 20)
    private String idPasarelaPago;

    @NotBlank
    @Size(max = 20)
    @Column(name = "numero_comprobante", nullable = false, length = 20)
    private String numeroComprobante;

    @NotBlank
    @Size(max = 15)
    @Column(name = "codigo_pago", nullable = false, length = 15)
    private String codigoPago;

    @NotNull
    @OneToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "id_pedido", nullable = false)
    private Pedido idPedido;

    @NotNull
    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "id_usuario", nullable = false)
    private Usuario idUsuario;

    @ColumnDefault("'BOLETA'")
    @Column(name = "tipo_comprobante", length = 10)
    private String tipoComprobante;

    @NotBlank
    @Size(max = 100)
    @Column(name = "nombre_pago", nullable = false, length = 100)
    private String nombrePago;

    @NotBlank
    @Size(min = 8, max = 8)
    @Column(name = "dni_pago", nullable = false, length = 8)
    private String dniPago;

    @Lob
    @Column(name = "direccion_pago")
    private String direccionPago;

    @Column(name = "celular_pago", length = 15)
    private String celularPago;

    @NotNull
    @Min(0)
    @Column(name = "monto_total", nullable = false, precision = 10, scale = 2)
    private BigDecimal montoTotal;

    @ColumnDefault("CURRENT_TIMESTAMP")
    @Column(name = "fecha")
    private Instant fecha;

    @ColumnDefault("'PENDIENTE'")
    @Column(name = "estado", length = 12)
    private String estado;

    @NotBlank
    @Column(name = "metodo_pago", length = 20, nullable = false)
    private String metodoPago;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "id_usuario_cajero")
    private Usuario idUsuarioCajero;

    @Lob
    @Column(name = "observaciones")
    private String observaciones;

}