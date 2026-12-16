package cl.duoc.acuachile.service;

import cl.duoc.acuachile.entity.OfertaLaboral;
import cl.duoc.acuachile.entity.Postulacion;
import cl.duoc.acuachile.entity.Postulante;
import cl.duoc.acuachile.repository.OfertaLaboralRepository;
import cl.duoc.acuachile.repository.PostulacionRepository;
import cl.duoc.acuachile.repository.PostulanteRepository;
import cl.duoc.acuachile.service.CvStorageService;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.core.io.ByteArrayResource;
import org.springframework.core.io.Resource;
import org.springframework.mock.web.MockMultipartFile;

import java.util.List;
import java.util.NoSuchElementException;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class PostulacionServiceTest {

    @Mock
    private PostulacionRepository postulacionRepository;

    @Mock
    private PostulanteRepository postulanteRepository;

    @Mock
    private OfertaLaboralRepository ofertaRepository;

    @Mock
    private CvStorageService cvStorageService;

    @Mock
    private NotificacionCorreoService notificacionCorreoService;

    private PostulacionService service;

    @BeforeEach
    void setUp() {
        service = new PostulacionService(
                postulacionRepository,
                postulanteRepository,
                ofertaRepository,
                cvStorageService,
                notificacionCorreoService
        );
    }

    private OfertaLaboral crearOfertaPublicada(Long id) {
        OfertaLaboral oferta = new OfertaLaboral();
        oferta.setId(id);
        oferta.setEstadoOferta("PUBLICADA");
        return oferta;
    }

    @Test
    void listarTodasYObtenerPorIdFuncionanYFallanSiNoExiste() {
        Postulacion p = new Postulacion();
        p.setId(1L);
        when(postulacionRepository.findAll()).thenReturn(List.of(p));
        when(postulacionRepository.findById(1L)).thenReturn(Optional.of(p));
        when(postulacionRepository.findById(99L)).thenReturn(Optional.empty());

        assertEquals(1, service.listarTodas().size());
        assertSame(p, service.obtenerPorId(1L));
        assertThrows(NoSuchElementException.class, () -> service.obtenerPorId(99L));
    }

    @Test
    void postularConCvValidaCamposObligatoriosYOferta() {
        MockMultipartFile cv = new MockMultipartFile("cv", "cv.pdf", "application/pdf", "pdf".getBytes());

        assertThrows(IllegalArgumentException.class, () ->
                service.postularConCv(1L, "", "EXTERNA", "a@b.cl", "123", cv));

        when(ofertaRepository.findById(10L)).thenReturn(Optional.empty());
        assertThrows(NoSuchElementException.class, () ->
                service.postularConCv(10L, "Ana Pérez", "EXTERNA", "ana@correo.cl", "123", cv));

        OfertaLaboral cerrada = new OfertaLaboral();
        cerrada.setId(20L);
        cerrada.setEstadoOferta("CERRADA");
        when(ofertaRepository.findById(20L)).thenReturn(Optional.of(cerrada));

        assertThrows(IllegalStateException.class, () ->
                service.postularConCv(20L, "Ana Pérez", "EXTERNA", "ana@correo.cl", "123", cv));
    }

    @Test
    void postularConCvExitosoGuardaPostulanteYNotifica() {
        MockMultipartFile cv = new MockMultipartFile("cv", "cv.pdf", "application/pdf", "pdf".getBytes());
        OfertaLaboral oferta = crearOfertaPublicada(3L);

        when(ofertaRepository.findById(3L)).thenReturn(Optional.of(oferta));
        when(cvStorageService.guardarCv("  Ana Pérez  ", cv))
            .thenReturn(new CvStorageService.ResultadoAlmacenamiento("carpeta-ana", "/ruta/cv.pdf", "cv.pdf"));
        when(postulanteRepository.findByCorreo("ana@correo.cl")).thenReturn(Optional.empty());
        when(postulanteRepository.save(any(Postulante.class))).thenAnswer(inv -> {
            Postulante post = inv.getArgument(0);
            post.setId(55L);
            return post;
        });
        when(postulacionRepository.existsByOfertaIdAndPostulanteId(3L, 55L)).thenReturn(false);
        when(postulacionRepository.save(any(Postulacion.class))).thenAnswer(inv -> inv.getArgument(0));

        Postulacion creada = service.postularConCv(
                3L, "  Ana Pérez  ", null, "  ana@correo.cl  ", " +56911111111 ", cv
        );

        assertEquals("RECIBIDA", creada.getEstadoPostulacion());
        assertEquals("EXTERNA", creada.getPostulante().getOrigen());
        assertEquals("carpeta-ana", creada.getCarpetaExpedienteId());
        assertNotNull(creada.getFechaPostulacion());
        verify(notificacionCorreoService).notificarNuevaPostulacion(creada);
    }

    @Test
    void postularConCvRechazaPostulacionDuplicada() {
        MockMultipartFile cv = new MockMultipartFile("cv", "cv.pdf", "application/pdf", "pdf".getBytes());
        OfertaLaboral oferta = crearOfertaPublicada(3L);
        Postulante existente = new Postulante();
        existente.setId(55L);

        when(ofertaRepository.findById(3L)).thenReturn(Optional.of(oferta));
        when(cvStorageService.guardarCv("Ana Pérez", cv))
            .thenReturn(new CvStorageService.ResultadoAlmacenamiento("carpeta-ana", "/ruta/cv.pdf", "cv.pdf"));
        when(postulanteRepository.findByCorreo("ana@correo.cl")).thenReturn(Optional.of(existente));
        when(postulanteRepository.save(existente)).thenReturn(existente);
        when(postulacionRepository.existsByOfertaIdAndPostulanteId(3L, 55L)).thenReturn(true);

        assertThrows(IllegalStateException.class, () ->
                service.postularConCv(3L, "Ana Pérez", "INTERNA", "ana@correo.cl", "123", cv));
    }

    @Test
    void actualizarEstadoPostulacionValidaEstadoYActualiza() {
        assertThrows(IllegalArgumentException.class, () ->
                service.actualizarEstadoPostulacion(1L, "ESTADO_FALSO"));

        Postulacion p = new Postulacion();
        p.setId(1L);
        p.setEstadoPostulacion("RECIBIDA");
        when(postulacionRepository.findById(1L)).thenReturn(Optional.of(p));
        when(postulacionRepository.save(p)).thenReturn(p);

        Postulacion res = service.actualizarEstadoPostulacion(1L, "EN_REVISION");
        assertEquals("EN_REVISION", res.getEstadoPostulacion());
    }

    @Test
    void informeYTranscripcionGuardanYDescarganRespetandoAutorizacion() {
        MockMultipartFile archivo = new MockMultipartFile("archivo", "doc.pdf", "application/pdf", "x".getBytes());
        Postulante post = new Postulante();
        post.setNombreCompleto("Luis Rojas");
        post.setCvCarpetaId("carpeta-luis");
        post.setCvRutaArchivo("/ruta/cv.pdf");

        Postulacion p = new Postulacion();
        p.setId(8L);
        p.setPostulante(post);
        when(postulacionRepository.findById(8L)).thenReturn(Optional.of(p));
        when(postulacionRepository.save(any(Postulacion.class))).thenAnswer(inv -> inv.getArgument(0));

        assertThrows(IllegalArgumentException.class, () ->
                service.guardarTranscripcionEntrevista(8L, false, archivo));

       when(cvStorageService.guardarEnCarpetaExistente(
                eq("carpeta-luis"), eq("Luis Rojas"), eq("informe_psicolaboral"), eq(archivo)
        )).thenReturn(new CvStorageService.ResultadoAlmacenamiento("carpeta-luis", "/ruta/inf.pdf", "doc.pdf"));

        service.guardarInformePsicolaboral(8L, archivo);
        assertEquals("/ruta/inf.pdf", p.getInformePsicolaboralRuta());

        when(cvStorageService.guardarEnCarpetaExistente(
                eq("carpeta-luis"), eq("Luis Rojas"), eq("transcripcion_entrevista"), eq(archivo)
        )).thenReturn(new CvStorageService.ResultadoAlmacenamiento("carpeta-luis", "/ruta/trans.pdf", "doc.pdf"));

        service.guardarTranscripcionEntrevista(8L, true, archivo);
        assertTrue(p.isAutorizacionTranscripcion());

        Resource resMock = new ByteArrayResource("ok".getBytes());
        when(cvStorageService.cargarComoRecurso("/ruta/inf.pdf")).thenReturn(resMock);
        when(cvStorageService.cargarComoRecurso("/ruta/trans.pdf")).thenReturn(resMock);

        assertSame(resMock, service.descargarInformePsicolaboral(8L));
        assertSame(resMock, service.descargarTranscripcionEntrevista(8L));

        p.setAutorizacionTranscripcion(false);
        assertThrows(IllegalStateException.class, () -> service.descargarTranscripcionEntrevista(8L));

        when(postulacionRepository.findById(9L)).thenReturn(Optional.empty());
        assertThrows(NoSuchElementException.class, () -> service.descargarInformePsicolaboral(9L));
    }

    @Test
    void descargarCvPostulanteFuncionaYValidaExistencia() {
        Postulante post = new Postulante();
        post.setId(4L);
        post.setCvRutaArchivo("/ruta/cv4.pdf");
        Resource res = new ByteArrayResource("cv".getBytes());

        when(postulanteRepository.findById(4L)).thenReturn(Optional.of(post));
        when(cvStorageService.cargarComoRecurso("/ruta/cv4.pdf")).thenReturn(res);
        when(postulanteRepository.findById(404L)).thenReturn(Optional.empty());

        assertSame(res, service.descargarCvPostulante(4L));
        assertThrows(NoSuchElementException.class, () -> service.descargarCvPostulante(404L));
    }
}
