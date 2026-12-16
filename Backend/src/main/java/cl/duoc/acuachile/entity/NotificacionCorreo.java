package cl.duoc.acuachile.entity;

import jakarta.persistence.*;
import java.time.LocalDateTime;

@Entity
@Table(name = "notificaciones_correo")
public class NotificacionCorreo {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(nullable = false, length = 140)
    private String destinatario;

    @Column(nullable = false, length = 60)
    private String tipoEvento; // POSTULACION_CONFIRMADA, NUEVA_POSTULACION_ANALISTA, ASIGNACION_EVALUADOR, AVANCE_ESTADO, CIERRE_PROCESO

    @Column(nullable = false, length = 180)
    private String asunto;

    @Column(nullable = false, length = 25)
    private String estadoEnvio; // ENVIADO, SIMULADO, ERROR

    @Column(length = 120)
    private String proveedorId;

    @Column(length = 600)
    private String detalleError;

    private Long referenciaId;

    @Column(nullable = false)
    private LocalDateTime fechaEnvio = LocalDateTime.now();

    public Long getId() { return id; }
    public void setId(Long id) { this.id = id; }
    public String getDestinatario() { return destinatario; }
    public void setDestinatario(String destinatario) { this.destinatario = destinatario; }
    public String getTipoEvento() { return tipoEvento; }
    public void setTipoEvento(String tipoEvento) { this.tipoEvento = tipoEvento; }
    public String getAsunto() { return asunto; }
    public void setAsunto(String asunto) { this.asunto = asunto; }
    public String getEstadoEnvio() { return estadoEnvio; }
    public void setEstadoEnvio(String estadoEnvio) { this.estadoEnvio = estadoEnvio; }
    public String getProveedorId() { return proveedorId; }
    public void setProveedorId(String proveedorId) { this.proveedorId = proveedorId; }
    public String getDetalleError() { return detalleError; }
    public void setDetalleError(String detalleError) { this.detalleError = detalleError; }
    public Long getReferenciaId() { return referenciaId; }
    public void setReferenciaId(Long referenciaId) { this.referenciaId = referenciaId; }
    public LocalDateTime getFechaEnvio() { return fechaEnvio; }
    public void setFechaEnvio(LocalDateTime fechaEnvio) { this.fechaEnvio = fechaEnvio; }
}