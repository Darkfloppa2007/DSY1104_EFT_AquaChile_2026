package cl.duoc.acuachile.controller;

import cl.duoc.acuachile.entity.SolicitudEvaluacion;
import cl.duoc.acuachile.service.SolicitudEvaluacionService;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;

import java.time.LocalDate;
import java.util.List;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class SolicitudEvaluacionControllerTest {

    @Mock
    private SolicitudEvaluacionService service;

    private SolicitudEvaluacionController controller;

    @BeforeEach
    void setUp() {
        controller = new SolicitudEvaluacionController(service);
    }

    @Test
    void listarYObtenerPorIdDeleganAlServicio() {
        SolicitudEvaluacion s1 = new SolicitudEvaluacion();
        SolicitudEvaluacion s2 = new SolicitudEvaluacion();
        when(service.listar("EN_PROCESO")).thenReturn(List.of(s1, s2));
        when(service.obtenerPorId(4L)).thenReturn(s1);

        List<SolicitudEvaluacion> resLista = controller.listar("EN_PROCESO");
        SolicitudEvaluacion resUno = controller.obtenerPorId(4L);

        assertEquals(2, resLista.size());
        assertSame(s1, resUno);
        verify(service).listar("EN_PROCESO");
        verify(service).obtenerPorId(4L);
    }

    @Test
    void crearRetornaCreatedConSolicitudCreada() {
        SolicitudEvaluacion creada = new SolicitudEvaluacion();
        SolicitudEvaluacionController.CrearSolicitudRequest req =
                new SolicitudEvaluacionController.CrearSolicitudRequest(10L, 2L, "Obs inicial");
        when(service.crear(10L, 2L, "Obs inicial")).thenReturn(creada);

        ResponseEntity<SolicitudEvaluacion> res = controller.crear(req);

        assertEquals(HttpStatus.CREATED, res.getStatusCode());
        assertSame(creada, res.getBody());
    }

    @Test
    void avanzarEstadoConRequestPasaTodosLosCampos() {
        SolicitudEvaluacion actualizada = new SolicitudEvaluacion();
        LocalDate fecha = LocalDate.of(2026, 12, 16);
        SolicitudEvaluacionController.AvanzarSolicitudRequest req =
                new SolicitudEvaluacionController.AvanzarSolicitudRequest("APTO", "Buen perfil", fecha);
        when(service.avanzarEstado(6L, "APTO", "Buen perfil", fecha)).thenReturn(actualizada);

        SolicitudEvaluacion res = controller.avanzarEstado(6L, req);

        assertSame(actualizada, res);
        verify(service).avanzarEstado(6L, "APTO", "Buen perfil", fecha);
    }

    @Test
    void avanzarEstadoConRequestNullPasaValoresNull() {
        SolicitudEvaluacion actualizada = new SolicitudEvaluacion();
        when(service.avanzarEstado(6L, null, null, null)).thenReturn(actualizada);

        SolicitudEvaluacion res = controller.avanzarEstado(6L, null);

        assertSame(actualizada, res);
        verify(service).avanzarEstado(6L, null, null, null);
    }

    @Test
    void eliminarRetornaNoContent() {
        ResponseEntity<Void> res = controller.eliminar(9L);

        assertEquals(HttpStatus.NO_CONTENT, res.getStatusCode());
        assertNull(res.getBody());
        verify(service).eliminar(9L);
    }
}