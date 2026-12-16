package cl.duoc.acuachile.controller;

import cl.duoc.acuachile.entity.Postulacion;
import cl.duoc.acuachile.service.PostulacionService;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.core.io.ByteArrayResource;
import org.springframework.core.io.Resource;
import org.springframework.http.HttpHeaders;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.mock.web.MockMultipartFile;

import java.util.List;
import java.util.Map;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class PostulacionControllerTest {

    @Mock
    private PostulacionService postulacionService;

    private PostulacionController controller;

    @BeforeEach
    void setUp() {
        controller = new PostulacionController(postulacionService);
    }

    @Test
    void listarTodasYObtenerPorIdDeleganAlServicio() {
        Postulacion p1 = new Postulacion();
        Postulacion p2 = new Postulacion();
        when(postulacionService.listarTodas()).thenReturn(List.of(p1, p2));
        when(postulacionService.obtenerPorId(10L)).thenReturn(p1);

        List<Postulacion> lista = controller.listarTodas();
        Postulacion encontrada = controller.obtenerPorId(10L);

        assertEquals(2, lista.size());
        assertSame(p1, encontrada);
        verify(postulacionService).listarTodas();
        verify(postulacionService).obtenerPorId(10L);
    }

    @Test
    void crearPostulacionRetornaCreatedConEntidad() {
        MockMultipartFile cv = new MockMultipartFile(
                "cv", "cv.pdf", "application/pdf", "contenido-cv".getBytes()
        );
        Postulacion creada = new Postulacion();
        when(postulacionService.postularConCv(
                1L, "Ana Pérez", "EXTERNA", "ana@correo.cl", "+56912345678", cv
        )).thenReturn(creada);

        ResponseEntity<Postulacion> res = controller.crearPostulacion(
                1L, "Ana Pérez", "EXTERNA", "ana@correo.cl", "+56912345678", cv
        );

        assertEquals(HttpStatus.CREATED, res.getStatusCode());
        assertSame(creada, res.getBody());
    }

    @Test
    void actualizarEstadoExtraeEstadoPostulacionDelBody() {
        Postulacion actualizada = new Postulacion();
        when(postulacionService.actualizarEstadoPostulacion(5L, "EN_EVALUACION"))
                .thenReturn(actualizada);

        Postulacion res = controller.actualizarEstado(5L, Map.of("estadoPostulacion", "EN_EVALUACION"));

        assertSame(actualizada, res);
        verify(postulacionService).actualizarEstadoPostulacion(5L, "EN_EVALUACION");
    }

    @Test
    void descargarCvRetornaRecursoYContentDispositionConNombre() {
        Resource recurso = new ByteArrayResource("pdf-bytes".getBytes()) {
            @Override
            public String getFilename() {
                return "cv_ana.pdf";
            }
        };
        when(postulacionService.descargarCvPostulante(3L)).thenReturn(recurso);

        ResponseEntity<Resource> res = controller.descargarCv(3L);

        assertEquals(HttpStatus.OK, res.getStatusCode());
        assertEquals(MediaType.APPLICATION_OCTET_STREAM, res.getHeaders().getContentType());
        assertEquals(
                "inline; filename=\"cv_ana.pdf\"",
                res.getHeaders().getFirst(HttpHeaders.CONTENT_DISPOSITION)
        );
        assertSame(recurso, res.getBody());
    }

    @Test
    void descargarCvUsaNombrePorDefectoSiFilenameEsNull() {
        Resource recurso = new ByteArrayResource("pdf-bytes".getBytes());
        when(postulacionService.descargarCvPostulante(7L)).thenReturn(recurso);

        ResponseEntity<Resource> res = controller.descargarCv(7L);

        assertEquals(
                "inline; filename=\"cv_postulante\"",
                res.getHeaders().getFirst(HttpHeaders.CONTENT_DISPOSITION)
        );
    }

    @Test
    void informePsicolaboralYTranscripcionSubirYDescargar() {
        MockMultipartFile archivo = new MockMultipartFile(
                "archivo", "doc.pdf", "application/pdf", "datos".getBytes()
        );
        Postulacion p = new Postulacion();
        when(postulacionService.guardarInformePsicolaboral(2L, archivo)).thenReturn(p);
        when(postulacionService.guardarTranscripcionEntrevista(2L, true, archivo)).thenReturn(p);

        Resource informe = new ByteArrayResource("inf".getBytes()) {
            @Override
            public String getFilename() {
                return "informe.pdf";
            }
        };
        Resource transcripcion = new ByteArrayResource("trans".getBytes());

        when(postulacionService.descargarInformePsicolaboral(2L)).thenReturn(informe);
        when(postulacionService.descargarTranscripcionEntrevista(2L)).thenReturn(transcripcion);

        assertSame(p, controller.subirInformePsicolaboral(2L, archivo));
        assertSame(p, controller.subirTranscripcion(2L, true, archivo));

        ResponseEntity<Resource> resInforme = controller.descargarInformePsicolaboral(2L);
        ResponseEntity<Resource> resTrans = controller.descargarTranscripcion(2L);

        assertEquals(
                "inline; filename=\"informe.pdf\"",
                resInforme.getHeaders().getFirst(HttpHeaders.CONTENT_DISPOSITION)
        );
        assertEquals(
                "inline; filename=\"transcripcion_entrevista\"",
                resTrans.getHeaders().getFirst(HttpHeaders.CONTENT_DISPOSITION)
        );
    }
}