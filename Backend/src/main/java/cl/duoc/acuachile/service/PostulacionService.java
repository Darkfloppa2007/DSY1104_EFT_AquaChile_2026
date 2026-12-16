package cl.duoc.acuachile.service;

import cl.duoc.acuachile.entity.OfertaLaboral;
import cl.duoc.acuachile.entity.Postulacion;
import cl.duoc.acuachile.entity.Postulante;
import cl.duoc.acuachile.repository.OfertaLaboralRepository;
import cl.duoc.acuachile.repository.PostulacionRepository;
import cl.duoc.acuachile.repository.PostulanteRepository;
import org.springframework.core.io.Resource;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.multipart.MultipartFile;

import java.time.LocalDate;
import java.util.List;
import java.util.NoSuchElementException;

@Service
@Transactional
public class PostulacionService {

    private final PostulacionRepository postulacionRepository;
    private final PostulanteRepository postulanteRepository;
    private final OfertaLaboralRepository ofertaRepository;
    private final CvStorageService cvStorageService;
    private final NotificacionCorreoService notificacionCorreoService;

    public PostulacionService(
            PostulacionRepository postulacionRepository,
            PostulanteRepository postulanteRepository,
            OfertaLaboralRepository ofertaRepository,
            CvStorageService cvStorageService,
            NotificacionCorreoService notificacionCorreoService
    ) {
        this.postulacionRepository = postulacionRepository;
        this.postulanteRepository = postulanteRepository;
        this.ofertaRepository = ofertaRepository;
        this.cvStorageService = cvStorageService;
        this.notificacionCorreoService = notificacionCorreoService;
    }

    @Transactional(readOnly = true)
    public List<Postulacion> listarTodas() {
        return postulacionRepository.findAll();
    }

    @Transactional(readOnly = true)
    public Postulacion obtenerPorId(Long id) {
        return postulacionRepository.findById(id)
                .orElseThrow(() -> new NoSuchElementException("Postulación no encontrada con id: " + id));
    }

    public Postulacion postularConCv(
            Long ofertaId,
            String nombreCompleto,
            String origen,
            String correo,
            String telefono,
            MultipartFile archivoCv
    ) {
        if (nombreCompleto == null || nombreCompleto.isBlank()
                || correo == null || correo.isBlank()
                || telefono == null || telefono.isBlank()) {
            throw new IllegalArgumentException("Nombre completo, correo y teléfono son obligatorios.");
        }

        OfertaLaboral oferta = ofertaRepository.findById(ofertaId)
                .orElseThrow(() -> new NoSuchElementException("Oferta laboral no encontrada con id: " + ofertaId));

        if (!"PUBLICADA".equalsIgnoreCase(oferta.getEstadoOferta())) {
            throw new IllegalStateException("Solo se puede postular a ofertas en estado PUBLICADA.");
        }

        CvStorageService.ResultadoAlmacenamiento cvGuardado =
                cvStorageService.guardarCv(nombreCompleto, archivoCv);

        Postulante postulante = postulanteRepository.findByCorreo(correo.trim())
                .orElseGet(Postulante::new);

        postulante.setNombreCompleto(nombreCompleto.trim());
        postulante.setOrigen(origen != null && !origen.isBlank() ? origen.trim().toUpperCase() : "EXTERNA");
        postulante.setCorreo(correo.trim());
        postulante.setTelefono(telefono.trim());
        postulante.setCvCarpetaId(cvGuardado.carpetaIdentificador());
        postulante.setCvRutaArchivo(cvGuardado.rutaArchivo());

        Postulante postulanteGuardado = postulanteRepository.save(postulante);

        if (postulacionRepository.existsByOfertaIdAndPostulanteId(oferta.getId(), postulanteGuardado.getId())) {
            throw new IllegalStateException("El postulante ya registró una postulación para esta oferta.");
        }

        Postulacion postulacion = new Postulacion();
        postulacion.setOferta(oferta);
        postulacion.setPostulante(postulanteGuardado);
        postulacion.setFechaPostulacion(LocalDate.now());
        postulacion.setEstadoPostulacion("RECIBIDA");
        postulacion.setCarpetaExpedienteId(cvGuardado.carpetaIdentificador());
        postulacion.setCvRutaArchivo(cvGuardado.rutaArchivo());

        Postulacion guardada = postulacionRepository.save(postulacion);
        notificacionCorreoService.notificarNuevaPostulacion(guardada);
        return guardada;
    }

    public Postulacion actualizarEstadoPostulacion(Long id, String nuevoEstado) {
        if (!List.of("RECIBIDA", "EN_REVISION", "AVANZADA", "DESCARTADA").contains(nuevoEstado)) {
            throw new IllegalArgumentException("Estado de postulación no válido: " + nuevoEstado);
        }
        Postulacion postulacion = obtenerPorId(id);
        postulacion.setEstadoPostulacion(nuevoEstado);
        return postulacionRepository.save(postulacion);
    }

    public Postulacion guardarInformePsicolaboral(Long postulacionId, MultipartFile archivo) {
        Postulacion postulacion = obtenerPorId(postulacionId);
        String carpeta = postulacion.getCarpetaExpedienteId() != null
                ? postulacion.getCarpetaExpedienteId()
                : postulacion.getPostulante().getCvCarpetaId();

        CvStorageService.ResultadoAlmacenamiento guardado = cvStorageService.guardarEnCarpetaExistente(
                carpeta,
                postulacion.getPostulante().getNombreCompleto(),
                "informe_psicolaboral",
                archivo
        );

        postulacion.setCarpetaExpedienteId(guardado.carpetaIdentificador());
        postulacion.setInformePsicolaboralRuta(guardado.rutaArchivo());
        return postulacionRepository.save(postulacion);
    }

    public Postulacion guardarTranscripcionEntrevista(
            Long postulacionId,
            boolean autorizada,
            MultipartFile archivo
    ) {
        if (!autorizada) {
            throw new IllegalArgumentException(
                    "Se requiere autorización explícita para almacenar o utilizar la transcripción de entrevista."
            );
        }
        Postulacion postulacion = obtenerPorId(postulacionId);
        String carpeta = postulacion.getCarpetaExpedienteId() != null
                ? postulacion.getCarpetaExpedienteId()
                : postulacion.getPostulante().getCvCarpetaId();

        CvStorageService.ResultadoAlmacenamiento guardado = cvStorageService.guardarEnCarpetaExistente(
                carpeta,
                postulacion.getPostulante().getNombreCompleto(),
                "transcripcion_entrevista",
                archivo
        );

        postulacion.setCarpetaExpedienteId(guardado.carpetaIdentificador());
        postulacion.setTranscripcionEntrevistaRuta(guardado.rutaArchivo());
        postulacion.setAutorizacionTranscripcion(true);
        return postulacionRepository.save(postulacion);
    }

    @Transactional(readOnly = true)
    public Resource descargarInformePsicolaboral(Long postulacionId) {
        Postulacion postulacion = obtenerPorId(postulacionId);
        return cvStorageService.cargarComoRecurso(postulacion.getInformePsicolaboralRuta());
    }

    @Transactional(readOnly = true)
    public Resource descargarTranscripcionEntrevista(Long postulacionId) {
        Postulacion postulacion = obtenerPorId(postulacionId);
        if (!postulacion.isAutorizacionTranscripcion()) {
            throw new IllegalStateException(
                    "El acceso a la transcripción está bloqueado porque no cuenta con autorización registrada."
            );
        }
        return cvStorageService.cargarComoRecurso(postulacion.getTranscripcionEntrevistaRuta());
    }

    @Transactional(readOnly = true)
    public Resource descargarCvPostulante(Long postulanteId) {
        Postulante postulante = postulanteRepository.findById(postulanteId)
                .orElseThrow(() -> new NoSuchElementException("Postulante no encontrado con id: " + postulanteId));
        return cvStorageService.cargarComoRecurso(postulante.getCvRutaArchivo());
    }
}
