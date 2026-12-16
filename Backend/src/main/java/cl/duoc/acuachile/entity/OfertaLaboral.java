package cl.duoc.acuachile.entity;

import jakarta.persistence.*;
import java.time.LocalDate;

@Entity
@Table(name = "ofertas_laborales")
public class OfertaLaboral {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(nullable = false, length = 120)
    private String cargo;

    @Column(nullable = false, length = 80)
    private String familiaCargo; // Ej: Profesional A, Técnico B C, Operario Calificado

    @Column(nullable = false, length = 100)
    private String ubicacion; // Ej: Planta Calbuco, Pargua PA, Oficina Central

    @Column(nullable = false, length = 80)
    private String unidad; // Ej: Industrial, Corporativo, Producción AM

    @Column(nullable = false, length = 30)
    private String modalidad = "PRESENCIAL"; // PRESENCIAL, HIBRIDA, REMOTA

    @Column(nullable = false)
    private Integer cupos = 1;

    @Column(length = 100)
    private String rangoSalarial;

    @Column(nullable = false, length = 1000)
    private String descripcion;

    @Column(length = 1000)
    private String funciones;

    @Column(length = 1000)
    private String requisitos;

    @Column(length = 1000)
    private String beneficios;

    @Column(nullable = false, length = 20)
    private String estadoOferta = "BORRADOR"; // BORRADOR, PUBLICADA, CERRADA

    @Column(nullable = false)
    private LocalDate fechaPublicacion = LocalDate.now();

    // getters y setters
    public Long getId() { return id; }
    public void setId(Long id) { this.id = id; }
    public String getCargo() { return cargo; }
    public void setCargo(String cargo) { this.cargo = cargo; }
    public String getFamiliaCargo() { return familiaCargo; }
    public void setFamiliaCargo(String familiaCargo) { this.familiaCargo = familiaCargo; }
    public String getUbicacion() { return ubicacion; }
    public void setUbicacion(String ubicacion) { this.ubicacion = ubicacion; }
    public String getUnidad() { return unidad; }
    public void setUnidad(String unidad) { this.unidad = unidad; }
    public String getModalidad() { return modalidad; }
    public void setModalidad(String modalidad) { this.modalidad = modalidad; }
    public Integer getCupos() { return cupos; }
    public void setCupos(Integer cupos) { this.cupos = cupos; }
    public String getRangoSalarial() { return rangoSalarial; }
    public void setRangoSalarial(String rangoSalarial) { this.rangoSalarial = rangoSalarial; }
    public String getDescripcion() { return descripcion; }
    public void setDescripcion(String descripcion) { this.descripcion = descripcion; }
    public String getFunciones() { return funciones; }
    public void setFunciones(String funciones) { this.funciones = funciones; }
    public String getRequisitos() { return requisitos; }
    public void setRequisitos(String requisitos) { this.requisitos = requisitos; }
    public String getBeneficios() { return beneficios; }
    public void setBeneficios(String beneficios) { this.beneficios = beneficios; }
    public String getEstadoOferta() { return estadoOferta; }
    public void setEstadoOferta(String estadoOferta) { this.estadoOferta = estadoOferta; }
    public LocalDate getFechaPublicacion() { return fechaPublicacion; }
    public void setFechaPublicacion(LocalDate fechaPublicacion) { this.fechaPublicacion = fechaPublicacion; }
}
