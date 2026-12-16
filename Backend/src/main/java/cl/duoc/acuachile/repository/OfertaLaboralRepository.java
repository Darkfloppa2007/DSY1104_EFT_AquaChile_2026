package cl.duoc.acuachile.repository;

import cl.duoc.acuachile.entity.OfertaLaboral;
import org.springframework.data.jpa.repository.JpaRepository;
import java.util.List;

public interface OfertaLaboralRepository extends JpaRepository<OfertaLaboral, Long> {
    List<OfertaLaboral> findByEstadoOferta(String estadoOferta);
    List<OfertaLaboral> findByEstadoOfertaAndFamiliaCargo(String estadoOferta, String familiaCargo);
}
