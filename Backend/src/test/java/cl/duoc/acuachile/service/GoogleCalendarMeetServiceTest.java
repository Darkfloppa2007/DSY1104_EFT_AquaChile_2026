package cl.duoc.acuachile.service;

import cl.duoc.acuachile.entity.SolicitudEvaluacion;
import cl.duoc.acuachile.repository.SolicitudEvaluacionRepository;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.http.HttpStatus;
import org.springframework.web.server.ResponseStatusException;

import java.time.LocalDateTime;
import java.util.Map;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class GoogleCalendarMeetServiceTest {

    @Mock
    private SolicitudEvaluacionRepository solicitudRepository;

    private GoogleCalendarMeetService service;

    @BeforeEach
    void setUp() {
        service = new GoogleCalendarMeetService(
                solicitudRepository,
                "",
                "primary",
                "America/Santiago"
        );
    }

    @Test
    void consultarAgendaRetornaEstadoPorDefectoYNotFoundSiNoExiste() {
        SolicitudEvaluacion s = new SolicitudEvaluacion();
        s.setId(15L);
        when(solicitudRepository.findById(15L)).thenReturn(Optional.of(s));
        when(solicitudRepository.findById(999L)).thenReturn(Optional.empty());

        Map<String, Object> agenda = service.consultarAgenda(15L);
        assertEquals(15L, agenda.get("solicitudId"));
        assertEquals("SIN_AGENDAR", agenda.get("estadoAgenda"));
        assertEquals("SIMULADO", agenda.get("modoCalendario"));

        ResponseStatusException ex = assertThrows(
                ResponseStatusException.class,
                () -> service.consultarAgenda(999L)
        );
        assertEquals(HttpStatus.NOT_FOUND, ex.getStatusCode());
    }

    @Test
    void agendarYReprogramarValidanFechaYUsanModoSimulado() {
        assertThrows(ResponseStatusException.class,
                () -> service.agendarEvaluacion(1L, null, 45));
        assertThrows(ResponseStatusException.class,
                () -> service.reprogramarEvaluacion(1L, null, 30));

        SolicitudEvaluacion s = new SolicitudEvaluacion();
        s.setId(20L);
        when(solicitudRepository.findById(20L)).thenReturn(Optional.of(s));
        when(solicitudRepository.save(any(SolicitudEvaluacion.class)))
                .thenAnswer(inv -> inv.getArgument(0));

        LocalDateTime inicio = LocalDateTime.of(2026, 12, 18, 10, 0);
        Map<String, Object> prog = service.agendarEvaluacion(20L, inicio, 0);

        assertEquals("PROGRAMADA", prog.get("estadoAgenda"));
        assertEquals("SIMULADO", prog.get("modoCalendario"));
        assertNotNull(prog.get("googleEventId"));
        assertTrue(prog.get("googleEventId").toString().startsWith("gcal-sim-20-"));
        assertTrue(prog.get("googleMeetUrl").toString().startsWith("https://meet.google.com/"));
        assertEquals(inicio, prog.get("fechaHoraEntrevista"));

        String eventIdOriginal = s.getGoogleEventId();
        String meetOriginal = s.getGoogleMeetUrl();

        LocalDateTime nuevaFecha = LocalDateTime.of(2026, 12, 19, 15, 30);
        Map<String, Object> reprog = service.reprogramarEvaluacion(20L, nuevaFecha, 60);

        assertEquals("REPROGRAMADA", reprog.get("estadoAgenda"));
        assertEquals(eventIdOriginal, reprog.get("googleEventId"));
        assertEquals(meetOriginal, reprog.get("googleMeetUrl"));
        assertEquals(nuevaFecha, reprog.get("fechaHoraEntrevista"));
    }

    @Test
    void agendarConTokenInvalidoHaceFallbackASimulado() {
        GoogleCalendarMeetService serviceConToken = new GoogleCalendarMeetService(
                solicitudRepository,
                "token-invalido-prueba",
                "primary",
                "ZonaInvalida/Falsa"
        );

        SolicitudEvaluacion s = new SolicitudEvaluacion();
        s.setId(30L);
        when(solicitudRepository.findById(30L)).thenReturn(Optional.of(s));
        when(solicitudRepository.save(any(SolicitudEvaluacion.class)))
                .thenAnswer(inv -> inv.getArgument(0));

        Map<String, Object> res = serviceConToken.agendarEvaluacion(
                30L, LocalDateTime.of(2026, 12, 20, 9, 0), 45
        );

        assertEquals("SIMULADO", res.get("modoCalendario"));
        assertEquals("PROGRAMADA", res.get("estadoAgenda"));
        assertNotNull(res.get("googleMeetUrl"));
    }
}