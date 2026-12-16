package cl.duoc.acuachile.repository;

import cl.duoc.acuachile.entity.Postulacion;
import org.springframework.data.jpa.repository.JpaRepository;
import java.util.List;

public interface PostulacionRepository extends JpaRepository<Postulacion, Long> {
    List<Postulacion> findByOfertaId(Long ofertaId);
    List<Postulacion> findByPostulanteId(Long postulanteId);
    boolean existsByOfertaIdAndPostulanteId(Long ofertaId, Long postulanteId);
}