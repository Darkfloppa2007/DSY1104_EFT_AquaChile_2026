package cl.duoc.acuachile.service;

import cl.duoc.acuachile.entity.Postulacion;
import cl.duoc.acuachile.entity.SolicitudEvaluacion;
import cl.duoc.acuachile.entity.Usuario;
import cl.duoc.acuachile.repository.PostulacionRepository;
import cl.duoc.acuachile.repository.SolicitudEvaluacionRepository;
import cl.duoc.acuachile.repository.UsuarioRepository;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.http.HttpStatus;
import org.springframework.web.server.ResponseStatusException;

import java.time.LocalDate;
import java.util.List;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class SolicitudEvaluacionServiceTest {

    @Mock
    private SolicitudEvaluacionRepository solicitudRepository;

    @Mock
    private PostulacionRepository postulacionRepository;

    @Mock
    private UsuarioRepository usuarioRepository;

    private SolicitudEvaluacionService service;

    @BeforeEach
    void setUp() {
        service = new SolicitudEvaluacionService(
                solicitudRepository,
                postulacionRepository,
                usuarioRepository
        );
    }

    @Test
    void listarFiltraPorEstadoONullOTodos() {
        SolicitudEvaluacion s1 = new SolicitudEvaluacion();
        s1.setId(1L);
        s1.setEstado("Pendiente");

        SolicitudEvaluacion s2 = new SolicitudEvaluacion();
        s2.setId(2L);
        s2.setEstado("Finalizada");

        when(solicitudRepository.findAll()).thenReturn(List.of(s1, s2));

        assertEquals(2, service.listar(null).size());
        assertEquals(2, service.listar("Todos").size());
        assertEquals(1, service.listar("  pendiente ").size());
        assertEquals(1L, service.listar("Pendiente").get(0).getId());
    }

    @Test
    void obtenerPorIdRetornaSolicitudOLanzaNotFound() {
        SolicitudEvaluacion s = new SolicitudEvaluacion();
        s.setId(7L);
        when(solicitudRepository.findById(7L)).thenReturn(Optional.of(s));
        when(solicitudRepository.findById(404L)).thenReturn(Optional.empty());

        assertSame(s, service.obtenerPorId(7L));
        ResponseStatusException ex = assertThrows(
                ResponseStatusException.class,
                () -> service.obtenerPorId(404L)
        );
        assertEquals(HttpStatus.NOT_FOUND, ex.getStatusCode());
    }

    @Test
    void crearValidaPostulacionYResponsableYGuardaConValoresPorDefecto() {
        assertThrows(ResponseStatusException.class,
                () -> service.crear(10L, 20L, "Obs"));

        Postulacion postulacion = new Postulacion();
        postulacion.setId(10L);
        when(postulacionRepository.findById(10L)).thenReturn(Optional.of(postulacion));
        when(usuarioRepository.findById(20L)).thenReturn(Optional.empty());

        assertThrows(ResponseStatusException.class,
                () -> service.crear(10L, 20L, "Obs"));

        Usuario responsable = new Usuario();
        responsable.setId(20L);
        when(usuarioRepository.findById(20L)).thenReturn(Optional.of(responsable));
        when(solicitudRepository.save(any(SolicitudEvaluacion.class)))
                .thenAnswer(inv -> inv.getArgument(0));

        SolicitudEvaluacion creada = service.crear(10L, 20L, "  Primera revisión  ");
        assertSame(postulacion, creada.getPostulacion());
        assertSame(responsable, creada.getResponsable());
        assertEquals("Pendiente", creada.getEstado());
        assertEquals("Pendiente", creada.getResultadoCategoria());
        assertEquals("Primera revisión", creada.getObservaciones());
        assertEquals(LocalDate.now(), creada.getFechaSolicitud());
    }

    @Test
    void avanzarEstadoRecorrePendienteEnProcesoYFinalizadaYElimina() {
        SolicitudEvaluacion solicitud = new SolicitudEvaluacion();
        solicitud.setId(33L);
        solicitud.setEstado("Pendiente");
        solicitud.setResultadoCategoria("Pendiente");

        when(solicitudRepository.findById(33L)).thenReturn(Optional.of(solicitud));
        when(solicitudRepository.save(any(SolicitudEvaluacion.class)))
                .thenAnswer(inv -> inv.getArgument(0));

        SolicitudEvaluacion paso1 = service.avanzarEstado(33L, null, "Iniciada", null);
        assertEquals("En proceso", paso1.getEstado());
        assertEquals("En evaluación", paso1.getResultadoCategoria());
        assertEquals("Iniciada", paso1.getObservaciones());

        LocalDate fechaEval = LocalDate.of(2026, 12, 16);
        SolicitudEvaluacion paso2 = service.avanzarEstado(33L, "Apto", "Cierre OK", fechaEval);
        assertEquals("Finalizada", paso2.getEstado());
        assertEquals("Apto", paso2.getResultadoCategoria());
        assertEquals("Cierre OK", paso2.getObservaciones());
        assertEquals(fechaEval, paso2.getFechaEvaluacion());

        service.eliminar(33L);
        verify(solicitudRepository).delete(solicitud);
    }
}