package cl.duoc.acuachile.repository;

import cl.duoc.acuachile.entity.NotificacionCorreo;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;

public interface NotificacionCorreoRepository extends JpaRepository<NotificacionCorreo, Long> {
    List<NotificacionCorreo> findTop50ByOrderByFechaEnvioDesc();
}
