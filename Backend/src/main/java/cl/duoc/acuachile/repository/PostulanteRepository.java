package cl.duoc.acuachile.repository;

import cl.duoc.acuachile.entity.Postulante;
import org.springframework.data.jpa.repository.JpaRepository;
import java.util.Optional;

public interface PostulanteRepository extends JpaRepository<Postulante, Long> {
    Optional<Postulante> findByCorreo(String correo);
}