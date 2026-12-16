package cl.duoc.acuachile.entity;

import jakarta.persistence.*;

@Entity
@Table(name = "postulantes")
public class Postulante {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(nullable = false, length = 140)
    private String nombreCompleto;

    @Column(nullable = false, length = 20)
    private String origen = "EXTERNA"; // INTERNA, EXTERNA

    @Column(nullable = false, length = 120)
    private String correo;

    @Column(nullable = false, length = 40)
    private String telefono;

    @Column(length = 80)
    private String cvCarpetaId; // Identificador único de carpeta/contenedor del CV

    @Column(length = 260)
    private String cvRutaArchivo;

    public Long getId() { return id; }
    public void setId(Long id) { this.id = id; }
    public String getNombreCompleto() { return nombreCompleto; }
    public void setNombreCompleto(String nombreCompleto) { this.nombreCompleto = nombreCompleto; }
    public String getOrigen() { return origen; }
    public void setOrigen(String origen) { this.origen = origen; }
    public String getCorreo() { return correo; }
    public void setCorreo(String correo) { this.correo = correo; }
    public String getTelefono() { return telefono; }
    public void setTelefono(String telefono) { this.telefono = telefono; }
    public String getCvCarpetaId() { return cvCarpetaId; }
    public void setCvCarpetaId(String cvCarpetaId) { this.cvCarpetaId = cvCarpetaId; }
    public String getCvRutaArchivo() { return cvRutaArchivo; }
    public void setCvRutaArchivo(String cvRutaArchivo) { this.cvRutaArchivo = cvRutaArchivo; }
}
