package cl.duoc.acuachile.service;

import cl.duoc.acuachile.entity.Postulacion;
import cl.duoc.acuachile.entity.SolicitudEvaluacion;
import cl.duoc.acuachile.entity.Usuario;
import cl.duoc.acuachile.repository.PostulacionRepository;
import cl.duoc.acuachile.repository.SolicitudEvaluacionRepository;
import cl.duoc.acuachile.repository.UsuarioRepository;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;
import java.util.stream.Collectors;
import java.time.LocalDate;
import java.util.List;

@Service
public class SolicitudEvaluacionService {

    private final SolicitudEvaluacionRepository solicitudRepository;
    private final PostulacionRepository postulacionRepository;
    private final UsuarioRepository usuarioRepository;

    public SolicitudEvaluacionService(
            SolicitudEvaluacionRepository solicitudRepository,
            PostulacionRepository postulacionRepository,
            UsuarioRepository usuarioRepository
    ) {
        this.solicitudRepository = solicitudRepository;
        this.postulacionRepository = postulacionRepository;
        this.usuarioRepository = usuarioRepository;
    }

    public List<SolicitudEvaluacion> listar(String estado) {
        if (estado != null && !estado.isBlank() && !"Todos".equalsIgnoreCase(estado)) {
            String estadoBuscado = estado.trim();
            return solicitudRepository.findAll().stream()
                .filter(solicitud -> solicitud.getEstado() != null
                    && estadoBuscado.equalsIgnoreCase(solicitud.getEstado()))
                .collect(Collectors.toList());
        }
        return solicitudRepository.findAll();
    }

    public SolicitudEvaluacion obtenerPorId(Long id) {
        return solicitudRepository.findById(id)
                .orElseThrow(() -> new ResponseStatusException(
                        HttpStatus.NOT_FOUND,
                        "Solicitud de evaluación no encontrada con ID: " + id
                ));
    }

    @Transactional
    public SolicitudEvaluacion crear(Long postulacionId, Long responsableId, String observaciones) {
        Postulacion postulacion = postulacionRepository.findById(postulacionId)
                .orElseThrow(() -> new ResponseStatusException(
                        HttpStatus.NOT_FOUND,
                        "Postulación no encontrada con ID: " + postulacionId
                ));

        Usuario responsable = usuarioRepository.findById(responsableId)
                .orElseThrow(() -> new ResponseStatusException(
                        HttpStatus.NOT_FOUND,
                        "Responsable no encontrado con ID: " + responsableId
                ));

        SolicitudEvaluacion solicitud = new SolicitudEvaluacion();
        solicitud.setPostulacion(postulacion);
        solicitud.setResponsable(responsable);
        solicitud.setFechaSolicitud(LocalDate.now());
        solicitud.setEstado("Pendiente");
        solicitud.setResultadoCategoria("Pendiente");
        solicitud.setObservaciones(observaciones != null ? observaciones.trim() : "");

        return solicitudRepository.save(solicitud);
    }

    @Transactional
    public SolicitudEvaluacion avanzarEstado(
            Long id,
            String resultadoCategoria,
            String observaciones,
            LocalDate fechaEvaluacion
    ) {
        SolicitudEvaluacion solicitud = obtenerPorId(id);
        String estadoActual = solicitud.getEstado() != null ? solicitud.getEstado() : "Pendiente";

        if ("Pendiente".equalsIgnoreCase(estadoActual)) {
            solicitud.setEstado("En proceso");
            if ("Pendiente".equalsIgnoreCase(solicitud.getResultadoCategoria())) {
                solicitud.setResultadoCategoria("En evaluación");
            }
        } else if ("En proceso".equalsIgnoreCase(estadoActual)) {
            solicitud.setEstado("Finalizada");
            solicitud.setFechaEvaluacion(fechaEvaluacion != null ? fechaEvaluacion : LocalDate.now());
            solicitud.setResultadoCategoria(
                    (resultadoCategoria != null && !resultadoCategoria.isBlank())
                            ? resultadoCategoria.trim()
                            : "Recomendado"
            );
        }

        if (observaciones != null && !observaciones.isBlank()) {
            solicitud.setObservaciones(observaciones.trim());
        }

        return solicitudRepository.save(solicitud);
    }

    @Transactional
    public void eliminar(Long id) {
        SolicitudEvaluacion solicitud = obtenerPorId(id);
        solicitudRepository.delete(solicitud);
    }
}