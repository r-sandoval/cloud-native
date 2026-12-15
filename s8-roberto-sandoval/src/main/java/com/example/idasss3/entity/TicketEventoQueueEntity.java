package com.example.idasss3.entity;

import jakarta.persistence.*;
import java.time.Instant;

@Entity
@Table(name = "TICKETS_COLA_S8")
public class TicketEventoQueueEntity {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(name = "TICKET_ID", nullable = false, length = 64)
    private String ticketId;

    @Column(name = "EVENTO_ID", nullable = false, length = 64)
    private String eventoId;

    @Column(name = "USUARIO_ID", nullable = false, length = 64)
    private String usuarioId;

    @Column(name = "ASIENTO", length = 32)
    private String asiento;

    @Column(name = "PRECIO", nullable = false)
    private Double precio;

    @Column(name = "ESTADO", length = 32)
    private String estado;

    @Column(name = "PROCESADO_EN", nullable = false)
    private Instant procesadoEn;

    public TicketEventoQueueEntity() {}

    public TicketEventoQueueEntity(String ticketId, String eventoId, String usuarioId,
                                   String asiento, Double precio, String estado, Instant procesadoEn) {
        this.ticketId = ticketId;
        this.eventoId = eventoId;
        this.usuarioId = usuarioId;
        this.asiento = asiento;
        this.precio = precio;
        this.estado = estado;
        this.procesadoEn = procesadoEn;
    }

    public Long getId() { return id; }
    public String getTicketId() { return ticketId; }
    public void setTicketId(String ticketId) { this.ticketId = ticketId; }
    public String getEventoId() { return eventoId; }
    public void setEventoId(String eventoId) { this.eventoId = eventoId; }
    public String getUsuarioId() { return usuarioId; }
    public void setUsuarioId(String usuarioId) { this.usuarioId = usuarioId; }
    public String getAsiento() { return asiento; }
    public void setAsiento(String asiento) { this.asiento = asiento; }
    public Double getPrecio() { return precio; }
    public void setPrecio(Double precio) { this.precio = precio; }
    public String getEstado() { return estado; }
    public void setEstado(String estado) { this.estado = estado; }
    public Instant getProcesadoEn() { return procesadoEn; }
    public void setProcesadoEn(Instant procesadoEn) { this.procesadoEn = procesadoEn; }
}
