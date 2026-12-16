package cl.duoc.acuachile.entity;

import jakarta.persistence.*;
import java.time.LocalDate;

@Entity
@Table(name = "postulaciones")
public class Postulacion {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @ManyToOne(optional = false)
    @JoinColumn(name = "oferta_id", nullable = false)
    private OfertaLaboral oferta;

    @ManyToOne(optional = false)
    @JoinColumn(name = "postulante_id", nullable = false)
    private Postulante postulante;

    @Column(nullable = false)
    private LocalDate fechaPostulacion = LocalDate.now();

    @Column(nullable = false, length = 30)
    private String estadoPostulacion = "RECIBIDA"; // RECIBIDA, EN_REVISION, AVANZADA, DESCARTADA

    @Column(length = 80)
    private String carpetaExpedienteId;

    @Column(length = 260)
    private String cvRutaArchivo;

    @Column(length = 260)
    private String informePsicolaboralRuta;

    @Column(length = 260)
    private String transcripcionEntrevistaRuta;

    @Column(nullable = false)
    private boolean autorizacionTranscripcion = false;

    public Long getId() { return id; }
    public void setId(Long id) { this.id = id; }
    public OfertaLaboral getOferta() { return oferta; }
    public void setOferta(OfertaLaboral oferta) { this.oferta = oferta; }
    public Postulante getPostulante() { return postulante; }
    public void setPostulante(Postulante postulante) { this.postulante = postulante; }
    public LocalDate getFechaPostulacion() { return fechaPostulacion; }
    public void setFechaPostulacion(LocalDate fechaPostulacion) { this.fechaPostulacion = fechaPostulacion; }
    public String getEstadoPostulacion() { return estadoPostulacion; }
    public void setEstadoPostulacion(String estadoPostulacion) { this.estadoPostulacion = estadoPostulacion; }
    public String getCarpetaExpedienteId() { return carpetaExpedienteId; }
    public void setCarpetaExpedienteId(String carpetaExpedienteId) { this.carpetaExpedienteId = carpetaExpedienteId; }
    public String getCvRutaArchivo() { return cvRutaArchivo; }
    public void setCvRutaArchivo(String cvRutaArchivo) { this.cvRutaArchivo = cvRutaArchivo; }
    public String getInformePsicolaboralRuta() { return informePsicolaboralRuta; }
    public void setInformePsicolaboralRuta(String informePsicolaboralRuta) { this.informePsicolaboralRuta = informePsicolaboralRuta; }
    public String getTranscripcionEntrevistaRuta() { return transcripcionEntrevistaRuta; }
    public void setTranscripcionEntrevistaRuta(String transcripcionEntrevistaRuta) { this.transcripcionEntrevistaRuta = transcripcionEntrevistaRuta; }
    public boolean isAutorizacionTranscripcion() { return autorizacionTranscripcion; }
    public void setAutorizacionTranscripcion(boolean autorizacionTranscripcion) { this.autorizacionTranscripcion = autorizacionTranscripcion; }
}