package cl.duoc.acuachile.repository;

import cl.duoc.acuachile.entity.SolicitudEvaluacion;
import org.springframework.data.jpa.repository.JpaRepository;
import java.util.List;

public interface SolicitudEvaluacionRepository extends JpaRepository<SolicitudEvaluacion, Long> {
    List<SolicitudEvaluacion> findByEstado(String estado);
    List<SolicitudEvaluacion> findByResponsableId(Long responsableId);
}
