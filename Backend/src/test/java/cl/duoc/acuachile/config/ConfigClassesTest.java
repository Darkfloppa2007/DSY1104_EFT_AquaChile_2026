package cl.duoc.acuachile.config;

import cl.duoc.acuachile.entity.OfertaLaboral;
import cl.duoc.acuachile.entity.Postulacion;
import cl.duoc.acuachile.entity.Postulante;
import cl.duoc.acuachile.entity.SolicitudEvaluacion;
import cl.duoc.acuachile.entity.Usuario;
import cl.duoc.acuachile.repository.OfertaLaboralRepository;
import cl.duoc.acuachile.repository.PostulacionRepository;
import cl.duoc.acuachile.repository.PostulanteRepository;
import cl.duoc.acuachile.repository.SolicitudEvaluacionRepository;
import cl.duoc.acuachile.repository.UsuarioRepository;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.boot.CommandLineRunner;
import org.springframework.mock.web.MockHttpServletRequest;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.web.cors.CorsConfiguration;
import org.springframework.web.cors.CorsConfigurationSource;

import java.util.List;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class ConfigClassesTest {

    @Mock
    private UsuarioRepository usuarioRepository;

    @Mock
    private OfertaLaboralRepository ofertaRepository;

    @Mock
    private PostulanteRepository postulanteRepository;

    @Mock
    private PostulacionRepository postulacionRepository;

    @Mock
    private SolicitudEvaluacionRepository solicitudRepository;

    @Test
    void securityConfigExponeCorsYPasswordEncoder() {
        SecurityConfig config = new SecurityConfig();

        PasswordEncoder encoder = config.passwordEncoder();
        String hash = encoder.encode("123456");
        assertTrue(encoder.matches("123456", hash));

        CorsConfigurationSource corsSource = config.corsConfigurationSource();
        CorsConfiguration cors = corsSource.getCorsConfiguration(new MockHttpServletRequest("GET", "/api/ofertas"));
        assertNotNull(cors);
        assertTrue(cors.getAllowedOriginPatterns().contains("*"));
        assertTrue(cors.getAllowedMethods().contains("POST"));
    }

    @Test
    void seedDataConfigPueblaDatosInicialesCuandoEstanVacios() throws Exception {
        SeedDataConfig seedConfig = new SeedDataConfig();
        PasswordEncoder encoder = new SecurityConfig().passwordEncoder();

        when(usuarioRepository.findByCorreoIgnoreCase(any())).thenReturn(Optional.empty());
        when(usuarioRepository.save(any(Usuario.class))).thenAnswer(inv -> inv.getArgument(0));

        when(ofertaRepository.count()).thenReturn(0L);
        when(ofertaRepository.save(any(OfertaLaboral.class))).thenAnswer(inv -> inv.getArgument(0));
        when(ofertaRepository.findAll()).thenReturn(List.of());

        when(postulanteRepository.count()).thenReturn(0L);
        when(postulanteRepository.save(any(Postulante.class))).thenAnswer(inv -> inv.getArgument(0));

        when(postulacionRepository.count()).thenReturn(0L);
        when(postulacionRepository.save(any(Postulacion.class))).thenAnswer(inv -> inv.getArgument(0));

        when(solicitudRepository.count()).thenReturn(0L);
        when(solicitudRepository.save(any(SolicitudEvaluacion.class))).thenAnswer(inv -> inv.getArgument(0));

        CommandLineRunner runner = seedConfig.seedDemoData(
                usuarioRepository,
                ofertaRepository,
                postulanteRepository,
                postulacionRepository,
                solicitudRepository,
                encoder
        );
        runner.run();

        verify(usuarioRepository, times(2)).save(any(Usuario.class));
        verify(ofertaRepository, times(12)).save(any(OfertaLaboral.class));
        verify(postulanteRepository).save(any(Postulante.class));
        verify(postulacionRepository).save(any(Postulacion.class));
        verify(solicitudRepository).save(any(SolicitudEvaluacion.class));
    }

    @Test
    void seedDataConfigReutilizaRegistrosExistentesSiYaExisten() throws Exception {
        SeedDataConfig seedConfig = new SeedDataConfig();
        PasswordEncoder encoder = new SecurityConfig().passwordEncoder();

        Usuario evaluadorExistente = new Usuario();
        evaluadorExistente.setCorreo("camila.soto@acuachile.cl");
        Usuario analistaExistente = new Usuario();
        analistaExistente.setCorreo("analista.reclutamiento@acuachile.cl");

        when(usuarioRepository.findByCorreoIgnoreCase("camila.soto@acuachile.cl"))
                .thenReturn(Optional.of(evaluadorExistente));
        when(usuarioRepository.findByCorreoIgnoreCase("analista.reclutamiento@acuachile.cl"))
                .thenReturn(Optional.of(analistaExistente));

        List<OfertaLaboral> todasLasOfertas = List.of(
                ofertaConCargo("Líder Desarrollo Producción"),
                ofertaConCargo("Analista de Sistemas"),
                ofertaConCargo("Coordinador servicios generales"),
                ofertaConCargo("Gruero"),
                ofertaConCargo("Asistente Bodega Planta"),
                ofertaConCargo("Operador Sala Control"),
                ofertaConCargo("Tecnico Mantencion Senior"),
                ofertaConCargo("Supervisor Planta"),
                ofertaConCargo("Jefe Area Piscicultura"),
                ofertaConCargo("Monitor Producción"),
                ofertaConCargo("Jefe de SSO")
        );

        when(ofertaRepository.count()).thenReturn(1L);
        when(ofertaRepository.findAll()).thenReturn(todasLasOfertas);

        when(postulanteRepository.count()).thenReturn(1L);
        when(postulacionRepository.count()).thenReturn(1L);
        when(postulacionRepository.findAll()).thenReturn(List.of(new Postulacion()));
        when(solicitudRepository.count()).thenReturn(1L);

        CommandLineRunner runner = seedConfig.seedDemoData(
                usuarioRepository,
                ofertaRepository,
                postulanteRepository,
                postulacionRepository,
                solicitudRepository,
                encoder
        );
        runner.run();

        verify(usuarioRepository, never()).save(any());
        verify(ofertaRepository, never()).save(any());
        verify(postulanteRepository, never()).save(any());
        verify(postulacionRepository, never()).save(any());
        verify(solicitudRepository, never()).save(any());
    }

    private OfertaLaboral ofertaConCargo(String cargo) {
        OfertaLaboral o = new OfertaLaboral();
        o.setCargo(cargo);
        return o;
    }
}