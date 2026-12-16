package cl.duoc.acuachile.controller;

import cl.duoc.acuachile.entity.NotificacionCorreo;
import cl.duoc.acuachile.entity.OfertaLaboral;
import cl.duoc.acuachile.service.GoogleCalendarMeetService;
import cl.duoc.acuachile.service.IaAsistenciaService;
import cl.duoc.acuachile.service.NotificacionCorreoService;
import cl.duoc.acuachile.service.OfertaLaboralService;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;

import java.time.LocalDateTime;
import java.util.List;
import java.util.Map;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class ControladoresSecundariosTest {

    @Mock
    private GoogleCalendarMeetService calendarService;

    @Mock
    private IaAsistenciaService iaAsistenciaService;

    @Mock
    private NotificacionCorreoService notificacionCorreoService;

    @Mock
    private OfertaLaboralService ofertaService;

    @Test
    void agendaEvaluacionControllerDelegaConsultaAgendarYReprogramar() {
        AgendaEvaluacionController controller = new AgendaEvaluacionController(calendarService);
        LocalDateTime fecha = LocalDateTime.of(2026, 12, 18, 11, 0);

        when(calendarService.consultarAgenda(5L)).thenReturn(Map.of("estadoAgenda", "SIN_AGENDAR"));
        when(calendarService.agendarEvaluacion(5L, fecha, 60)).thenReturn(Map.of("estadoAgenda", "PROGRAMADA"));
        when(calendarService.agendarEvaluacion(5L, null, 45)).thenReturn(Map.of("estadoAgenda", "PROGRAMADA"));
        when(calendarService.reprogramarEvaluacion(5L, fecha, 30)).thenReturn(Map.of("estadoAgenda", "REPROGRAMADA"));

        assertEquals("SIN_AGENDAR", controller.consultar(5L).get("estadoAgenda"));
        assertEquals("PROGRAMADA",
                controller.agendar(5L, new AgendaEvaluacionController.AgendarRequest(fecha, 60)).get("estadoAgenda"));
        assertEquals("PROGRAMADA", controller.agendar(5L, null).get("estadoAgenda"));
        assertEquals("REPROGRAMADA",
                controller.reprogramar(5L, new AgendaEvaluacionController.AgendarRequest(fecha, 30)).get("estadoAgenda"));
    }

    @Test
    void iaYNotificacionControllersDeleganCorrectamente() {
        IaAsistenciaController iaController = new IaAsistenciaController(iaAsistenciaService);
        when(iaAsistenciaService.analizarPostulacion(9L)).thenReturn(Map.of("postulacionId", 9L));
        assertEquals(9L, iaController.analizarPostulacion(9L).get("postulacionId"));

        NotificacionCorreoController notifController = new NotificacionCorreoController(notificacionCorreoService);
        NotificacionCorreo logItem = new NotificacionCorreo();
        when(notificacionCorreoService.listarHistorialReciente()).thenReturn(List.of(logItem));
        assertEquals(1, notifController.listarHistorial().size());
    }

    @Test
    void ofertaLaboralControllerCubreCrudYCambioEstado() {
        OfertaLaboralController controller = new OfertaLaboralController(ofertaService);
        OfertaLaboral oferta = new OfertaLaboral();
        oferta.setId(4L);
        oferta.setCargo("Jefe de Planta");

        when(ofertaService.listarTodas()).thenReturn(List.of(oferta));
        when(ofertaService.listarPublicadas("Operaciones")).thenReturn(List.of(oferta));
        when(ofertaService.obtenerPorId(4L)).thenReturn(oferta);
        when(ofertaService.crear(oferta)).thenReturn(oferta);
        when(ofertaService.datosActualizados(4L, oferta)).thenReturn(oferta);
        when(ofertaService.cambiarEstadoPublicacion(4L, "PUBLICADA")).thenReturn(oferta);

        assertEquals(1, controller.listarTodas().size());
        assertEquals(1, controller.listarPublicadas("Operaciones").size());
        assertSame(oferta, controller.obtenerPorId(4L));

        ResponseEntity<OfertaLaboral> creada = controller.crear(oferta);
        assertEquals(HttpStatus.CREATED, creada.getStatusCode());
        assertSame(oferta, creada.getBody());

        assertSame(oferta, controller.actualizar(4L, oferta));
        assertSame(oferta, controller.cambiarEstado(4L, Map.of("estadoOferta", "PUBLICADA")));

        ResponseEntity<Void> eliminada = controller.eliminar(4L);
        assertEquals(HttpStatus.NO_CONTENT, eliminada.getStatusCode());
        verify(ofertaService).eliminar(4L);
    }
}
