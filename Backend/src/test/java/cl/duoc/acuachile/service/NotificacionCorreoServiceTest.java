package cl.duoc.acuachile.service;

import cl.duoc.acuachile.entity.NotificacionCorreo;
import cl.duoc.acuachile.entity.OfertaLaboral;
import cl.duoc.acuachile.entity.Postulacion;
import cl.duoc.acuachile.entity.Postulante;
import cl.duoc.acuachile.entity.SolicitudEvaluacion;
import cl.duoc.acuachile.entity.Usuario;
import cl.duoc.acuachile.repository.NotificacionCorreoRepository;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.util.List;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class NotificacionCorreoServiceTest {

    @Mock
    private NotificacionCorreoRepository logRepository;

    private NotificacionCorreoService service;

    @BeforeEach
    void setUp() {
        service = new NotificacionCorreoService(
                logRepository,
                "",
                "onboarding@resend.dev",
                "analista@aquachile.cl",
                "aquachile.cl",
                true
        );
    }

    private SolicitudEvaluacion crearSolicitudBase(String estado, Usuario responsable) {
        OfertaLaboral oferta = new OfertaLaboral();
        oferta.setCargo("Analista de Calidad");

        Postulante postulante = new Postulante();
        postulante.setNombreCompleto("Camila <Rojas>");
        postulante.setCorreo("camila@correo.cl");
        postulante.setCvCarpetaId("carpeta_camila");

        Postulacion postulacion = new Postulacion();
        postulacion.setId(10L);
        postulacion.setOferta(oferta);
        postulacion.setPostulante(postulante);

        SolicitudEvaluacion solicitud = new SolicitudEvaluacion();
        solicitud.setId(50L);
        solicitud.setPostulacion(postulacion);
        solicitud.setEstado(estado);
        solicitud.setResponsable(responsable);
        return solicitud;
    }

    @Test
    void validarCorreoCorporativoAquachileVerificaDominio() {
        assertTrue(service.esCorreoCorporativoAquachile("  Ana.Soto@AquaChile.cl "));
        assertFalse(service.esCorreoCorporativoAquachile("ana@gmail.com"));
        assertFalse(service.esCorreoCorporativoAquachile("@aquachile.cl"));
        assertFalse(service.esCorreoCorporativoAquachile("   "));

        assertDoesNotThrow(() -> service.validarCorreoCorporativoAquachile("juan@aquachile.cl"));
        assertThrows(IllegalArgumentException.class,
                () -> service.validarCorreoCorporativoAquachile("externo@otro.cl"));
    }

    @Test
    void listarHistorialRecienteDelegaAlRepositorio() {
        when(logRepository.findTop50ByOrderByFechaEnvioDesc()).thenReturn(List.of(new NotificacionCorreo()));

        assertEquals(1, service.listarHistorialReciente().size());
        verify(logRepository).findTop50ByOrderByFechaEnvioDesc();
    }

    @Test
    void notificarNuevaPostulacionEnviaCorreoACandidatoYAnalistaEnModoSimulado() {
        when(logRepository.save(any(NotificacionCorreo.class))).thenAnswer(inv -> inv.getArgument(0));
        SolicitudEvaluacion solicitud = crearSolicitudBase("Pendiente", null);

        service.notificarNuevaPostulacion(solicitud.getPostulacion());

        verify(logRepository, times(2)).save(argThat(reg ->
                "SIMULADO".equals(reg.getEstadoEnvio()) && reg.getProveedorId() != null
        ));
    }

    @Test
    void notificarAsignacionEvaluadorYCambioEstadoCubrenAvanceYCierre() {
        when(logRepository.save(any(NotificacionCorreo.class))).thenAnswer(inv -> inv.getArgument(0));

        Usuario responsable = new Usuario();
        responsable.setNombre("Psic. Diego");
        responsable.setCorreo("diego@aquachile.cl");

        SolicitudEvaluacion enProceso = crearSolicitudBase("En evaluación", responsable);
        service.notificarAsignacionEvaluador(enProceso);
        service.notificarCambioEstadoSolicitud(enProceso);

        SolicitudEvaluacion finalizada = crearSolicitudBase("Finalizada", null);
        service.notificarCambioEstadoSolicitud(finalizada);

        verify(logRepository, times(4)).save(any(NotificacionCorreo.class));
    }

    @Test
    void enviarCorreoManejaDestinoInvalidoSinKeyYErrorDeApi() {
        when(logRepository.save(any(NotificacionCorreo.class))).thenAnswer(inv -> inv.getArgument(0));

        NotificacionCorreo invalido = service.enviarCorreo("correo-sin-arroba", "TEST", "Asunto", "<p>Hola</p>", 1L);
        assertEquals("ERROR", invalido.getEstadoEnvio());

        NotificacionCorreoService sinSimulacion = new NotificacionCorreoService(
                logRepository, "", "onboarding@resend.dev", "analista@aquachile.cl", "aquachile.cl", false
        );
        NotificacionCorreo sinKey = sinSimulacion.enviarCorreo("user@test.cl", "TEST", "Asunto", "<p>Hola</p>", 2L);
        assertEquals("ERROR", sinKey.getEstadoEnvio());
        assertTrue(sinKey.getDetalleError().contains("RESEND_API_KEY"));

        NotificacionCorreoService conKeyInvalida = new NotificacionCorreoService(
                logRepository, "re_fake_key", "onboarding@resend.dev", "analista@aquachile.cl", "aquachile.cl", false
        );
        NotificacionCorreo falloApi = conKeyInvalida.enviarCorreo("user@test.cl", "TEST", "Asunto", "<p>Hola</p>", 3L);
        assertEquals("ERROR", falloApi.getEstadoEnvio());
        assertNotNull(falloApi.getDetalleError());
    }
}
