package cl.duoc.acuachile.service;

import cl.duoc.acuachile.entity.OfertaLaboral;
import cl.duoc.acuachile.repository.OfertaLaboralRepository;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDate;
import java.util.List;
import java.util.NoSuchElementException;

@Service
@Transactional
public class OfertaLaboralService {

    private final OfertaLaboralRepository ofertaRepository;

    public OfertaLaboralService(OfertaLaboralRepository ofertaRepository) {
        this.ofertaRepository = ofertaRepository;
    }

    @Transactional(readOnly = true)
    public List<OfertaLaboral> listarTodas() {
        return ofertaRepository.findAll();
    }

    @Transactional(readOnly = true)
    public List<OfertaLaboral> listarPublicadas(String familiaCargo) {
        if (familiaCargo != null && !familiaCargo.isBlank()) {
            return ofertaRepository.findByEstadoOfertaAndFamiliaCargo("PUBLICADA", familiaCargo.trim());
        }
        return ofertaRepository.findByEstadoOferta("PUBLICADA");
    }

    @Transactional(readOnly = true)
    public OfertaLaboral obtenerPorId(Long id) {
        return ofertaRepository.findById(id)
                .orElseThrow(() -> new NoSuchElementException("Oferta no encontrada con id: " + id));
    }

    public OfertaLaboral crear(OfertaLaboral oferta) {
        if (oferta.getCupos() == null || oferta.getCupos() < 1) {
            throw new IllegalArgumentException("Los cupos deben ser al menos 1.");
        }
        if (oferta.getEstadoOferta() == null || oferta.getEstadoOferta().isBlank()) {
            oferta.setEstadoOferta("BORRADOR");
        }
        if (oferta.getFechaPublicacion() == null) {
            oferta.setFechaPublicacion(LocalDate.now());
        }
        return ofertaRepository.save(oferta);
    }

    public OfertaLaboral datosActualizados(Long id, OfertaLaboral datosActualizados) {
        OfertaLaboral actual = obtenerPorId(id);
        actual.setCargo(datosActualizados.getCargo());
        actual.setFamiliaCargo(datosActualizados.getFamiliaCargo());
        actual.setUbicacion(datosActualizados.getUbicacion());
        actual.setUnidad(datosActualizados.getUnidad());
        actual.setModalidad(datosActualizados.getModalidad());
        actual.setCupos(datosActualizados.getCupos());
        actual.setRangoSalarial(datosActualizados.getRangoSalarial());
        actual.setDescripcion(datosActualizados.getDescripcion());
        actual.setFunciones(datosActualizados.getFunciones());
        actual.setRequisitos(datosActualizados.getRequisitos());
        actual.setBeneficios(datosActualizados.getBeneficios());
        return ofertaRepository.save(actual);
    }

    public OfertaLaboral cambiarEstadoPublicacion(Long id, String nuevoEstado) {
        if (!List.of("BORRADOR", "PUBLICADA", "CERRADA").contains(nuevoEstado)) {
            throw new IllegalArgumentException("Estado de oferta inválido: " + nuevoEstado);
        }
        OfertaLaboral actual = obtenerPorId(id);
        actual.setEstadoOferta(nuevoEstado);
        if ("PUBLICADA".equals(nuevoEstado)) {
            actual.setFechaPublicacion(LocalDate.now());
        }
        return ofertaRepository.save(actual);
    }

    public void eliminar(Long id) {
        OfertaLaboral actual = obtenerPorId(id);
        ofertaRepository.delete(actual);
    }
}