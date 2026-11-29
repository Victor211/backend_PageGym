package com.gym.entity;

import jakarta.persistence.*;

// Archivo del comprobante de transferencia. Se guarda aparte para no cargarlo al listar pagos.
@Entity
@Table(name = "comprobantes")
public class Comprobante {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Integer idComprobante;

    @OneToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "PAGOS_idPAGOS", nullable = false, unique = true)
    private Pago pago;

    @Column(name = "tipo", length = 50, nullable = false)
    private String tipo;

    @Column(name = "datos", length = 5 * 1024 * 1024, nullable = false)
    private byte[] datos;

    protected Comprobante() {
    }

    public Comprobante(Pago pago, String tipo, byte[] datos) {
        this.pago = pago;
        this.tipo = tipo;
        this.datos = datos;
    }

    public Pago getPago() {
        return pago;
    }

    public String getTipo() {
        return tipo;
    }

    public byte[] getDatos() {
        return datos;
    }
}
