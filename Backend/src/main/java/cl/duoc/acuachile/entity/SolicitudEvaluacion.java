package cl.duoc.acuachile.entity;

import jakarta.persistence.*;
import java.time.LocalDate;
import java.time.LocalDateTime;

@Entity
@Table(name = "solicitudes_evaluacion")
public class SolicitudEvaluacion {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @ManyToOne(optional = false)
    @JoinColumn(name = "postulacion_id", nullable = false)
    private Postulacion postulacion;

    @ManyToOne(optional = false)
    @JoinColumn(name = "responsable_id", nullable = false)
    private Usuario responsable;

    @Column(nullable = false)
    private LocalDate fechaSolicitud = LocalDate.now();

    private LocalDate fechaEvaluacion;

    @Column(nullable = false, length = 25)
    private String estado = "Pendiente"; // Pendiente, En proceso, Finalizada

    @Column(length = 45)
    private String resultadoCategoria = "Pendiente"; // Recomendado, Recomendado con observaciones, No recomendado

    @Column(length = 1200)
    private String observaciones;

    @Column(length = 180)
    private String googleEventId;

    @Column(length = 260)
    private String googleMeetUrl;

    private LocalDateTime fechaHoraEntrevista;

    @Column(length = 30)
    private String estadoAgenda; // SIN_AGENDAR, PROGRAMADA, REPROGRAMADA

    @Column(length = 25)
    private String modoCalendario; // SIMULADO, GOOGLE_CALENDAR

    public Long getId() { return id; }
    public void setId(Long id) { this.id = id; }
    public Postulacion getPostulacion() { return postulacion; }
    public void setPostulacion(Postulacion postulacion) { this.postulacion = postulacion; }
    public Usuario getResponsable() { return responsable; }
    public void setResponsable(Usuario responsable) { this.responsable = responsable; }
    public LocalDate getFechaSolicitud() { return fechaSolicitud; }
    public void setFechaSolicitud(LocalDate fechaSolicitud) { this.fechaSolicitud = fechaSolicitud; }
    public LocalDate getFechaEvaluacion() { return fechaEvaluacion; }
    public void setFechaEvaluacion(LocalDate fechaEvaluacion) { this.fechaEvaluacion = fechaEvaluacion; }
    public String getEstado() { return estado; }
    public void setEstado(String estado) { this.estado = estado; }
    public String getResultadoCategoria() { return resultadoCategoria; }
    public void setResultadoCategoria(String resultadoCategoria) { this.resultadoCategoria = resultadoCategoria; }
    public String getObservaciones() { return observaciones; }
    public void setObservaciones(String observaciones) { this.observaciones = observaciones; }
    public String getGoogleEventId() { return googleEventId; }
    public void setGoogleEventId(String googleEventId) { this.googleEventId = googleEventId; }
    public String getGoogleMeetUrl() { return googleMeetUrl; }
    public void setGoogleMeetUrl(String googleMeetUrl) { this.googleMeetUrl = googleMeetUrl; }
    public LocalDateTime getFechaHoraEntrevista() { return fechaHoraEntrevista; }
    public void setFechaHoraEntrevista(LocalDateTime fechaHoraEntrevista) { this.fechaHoraEntrevista = fechaHoraEntrevista; }
    public String getEstadoAgenda() { return estadoAgenda; }
    public void setEstadoAgenda(String estadoAgenda) { this.estadoAgenda = estadoAgenda; }
    public String getModoCalendario() { return modoCalendario; }
    public void setModoCalendario(String modoCalendario) { this.modoCalendario = modoCalendario; }
}
