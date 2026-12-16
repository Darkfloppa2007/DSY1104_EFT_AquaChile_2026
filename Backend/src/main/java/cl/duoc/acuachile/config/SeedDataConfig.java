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
import org.springframework.boot.CommandLineRunner;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.security.crypto.password.PasswordEncoder;

import java.time.LocalDate;
import java.util.List;

@Configuration
public class SeedDataConfig {

    private static final List<String[]> CARGOS_EXCEL = List.of(
            new String[]{"Líder Desarrollo Producción", "Profesional A", "Oficina Central", "Corporativo"},
            new String[]{"Analista de Sistemas", "Profesional B C", "Planta magallanes", "Industrial"},
            new String[]{"Coordinador servicios generales", "Profesional B C", "Planta magallanes", "Industrial"},
            new String[]{"Gruero", "Operario Calificado", "Planta magallanes", "Industrial"},
            new String[]{"Asistente Bodega Planta", "Técnico B C", "Pargua PA", "Otros Producción"},
            new String[]{"Operador Sala Control", "Técnico B C", "Pargua PA", "Otros Producción"},
            new String[]{"Tecnico Mantencion Senior", "Técnico A", "AM Melinka", "Producción AM"},
            new String[]{"Supervisor Planta", "Supervisor B", "Planta magallanes", "Industrial"},
            new String[]{"Jefe Area Piscicultura", "Jefatura", "Codinhue", "Producción AD"},
            new String[]{"Monitor Producción", "Técnico B C", "Planta Calbuco", "Industrial"},
            new String[]{"Jefe de SSO", "Jefatura", "Planta Caillin", "Industrial"}
    );

    @Bean
    CommandLineRunner seedDemoData(
            UsuarioRepository usuarioRepository,
            OfertaLaboralRepository ofertaRepository,
            PostulanteRepository postulanteRepository,
            PostulacionRepository postulacionRepository,
            SolicitudEvaluacionRepository solicitudRepository,
            PasswordEncoder passwordEncoder
    ) {
        return args -> {
            Usuario evaluador;
            if (usuarioRepository.findByCorreoIgnoreCase("camila.soto@acuachile.cl").isEmpty()) {
                Usuario responsable = new Usuario();
                responsable.setNombre("Camila Soto");
                responsable.setCorreo("camila.soto@acuachile.cl");
                responsable.setPassword(passwordEncoder.encode("123456"));
                responsable.setRol("EVALUADOR");
                responsable.setActivo(true);
                evaluador = usuarioRepository.save(responsable);
            } else {
                evaluador = usuarioRepository.findByCorreoIgnoreCase("camila.soto@acuachile.cl").get();
            }

            if (usuarioRepository.findByCorreoIgnoreCase("analista.reclutamiento@acuachile.cl").isEmpty()) {
                Usuario analista = new Usuario();
                analista.setNombre("Carlos Díaz");
                analista.setCorreo("analista.reclutamiento@acuachile.cl");
                analista.setPassword(passwordEncoder.encode("123456"));
                analista.setRol("ANALISTA_RECLUTAMIENTO");
                analista.setActivo(true);
                usuarioRepository.save(analista);
            }

            OfertaLaboral ofertaPrincipal;
            if (ofertaRepository.count() == 0) {
                OfertaLaboral oferta = new OfertaLaboral();
                oferta.setCargo("Jefe de Turno Planta Proceso");
                oferta.setFamiliaCargo("Operaciones Planta");
                oferta.setDescripcion("Coordinación operativa de turno en planta de proceso acuícola.");
                oferta.setFunciones("Supervisar dotación, continuidad operacional y estándares de calidad.");
                oferta.setRequisitos("Experiencia previa en plantas de alimentos o procesos industriales.");
                oferta.setBeneficios("Seguro complementario, bus de acercamiento y colación.");
                oferta.setRangoSalarial("A convenir");
                oferta.setUbicacion("Puerto Montt");
                oferta.setUnidad("Planta Calbuco");
                oferta.setModalidad("Presencial");
                oferta.setCupos(2);
                oferta.setEstadoOferta("PUBLICADA");
                oferta.setFechaPublicacion(LocalDate.now());
                ofertaPrincipal = ofertaRepository.save(oferta);
            } else {
                ofertaPrincipal = ofertaRepository.findAll().get(0);
            }

            for (String[] fila : CARGOS_EXCEL) {
                String nombreCargo = fila[0];
                String familiaCargo = fila[1];
                String ubicacion = fila[2];
                String unidad = fila[3];

                boolean yaExiste = ofertaRepository.findAll().stream()
                        .anyMatch(o -> o.getCargo() != null && o.getCargo().equalsIgnoreCase(nombreCargo));

                if (!yaExiste) {
                    OfertaLaboral nuevaOferta = new OfertaLaboral();
                    nuevaOferta.setCargo(nombreCargo);
                    nuevaOferta.setFamiliaCargo(familiaCargo);
                    nuevaOferta.setDescripcion("Cargo cargado desde planilla de procesos AquaChile.");
                    nuevaOferta.setFunciones("Ejecución y control de procesos asociados a " + nombreCargo + ".");
                    nuevaOferta.setRequisitos("Experiencia acorde al cargo y familia " + familiaCargo + ".");
                    nuevaOferta.setBeneficios("Beneficios corporativos AquaChile.");
                    nuevaOferta.setRangoSalarial("A convenir");
                    nuevaOferta.setUbicacion(ubicacion);
                    nuevaOferta.setUnidad(unidad);
                    nuevaOferta.setModalidad("Presencial");
                    nuevaOferta.setCupos(1);
                    nuevaOferta.setEstadoOferta("PUBLICADA");
                    nuevaOferta.setFechaPublicacion(LocalDate.now());
                    ofertaRepository.save(nuevaOferta);
                }
            }

            Postulacion postulacionInicial = null;
            if (postulanteRepository.count() == 0) {
                Postulante postulante = new Postulante();
                postulante.setNombreCompleto("Valeria Fuentes");
                postulante.setOrigen("EXTERNA");
                postulante.setCorreo("valeria.fuentes.demo@acuachile.cl");
                postulante.setTelefono("+56912345678");
                postulante = postulanteRepository.save(postulante);

                if (postulacionRepository.count() == 0) {
                    Postulacion postulacion = new Postulacion();
                    postulacion.setOferta(ofertaPrincipal);
                    postulacion.setPostulante(postulante);
                    postulacion.setFechaPostulacion(LocalDate.now());
                    postulacion.setEstadoPostulacion("RECIBIDA");
                    postulacionInicial = postulacionRepository.save(postulacion);
                }
            } else if (postulacionRepository.count() > 0) {
                postulacionInicial = postulacionRepository.findAll().get(0);
            }

            if (solicitudRepository.count() == 0 && postulacionInicial != null) {
                SolicitudEvaluacion solicitud = new SolicitudEvaluacion();
                solicitud.setPostulacion(postulacionInicial);
                solicitud.setResponsable(evaluador);
                solicitud.setFechaSolicitud(LocalDate.now());
                solicitud.setEstado("Pendiente");
                solicitud.setResultadoCategoria("Pendiente");
                solicitud.setObservaciones("Solicitud semilla para evaluación psicolaboral.");
                solicitudRepository.save(solicitud);
            }
        };
    }
}