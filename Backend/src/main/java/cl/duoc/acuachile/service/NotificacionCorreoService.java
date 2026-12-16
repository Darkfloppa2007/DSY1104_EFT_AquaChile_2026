package cl.duoc.acuachile.service;

import cl.duoc.acuachile.entity.NotificacionCorreo;
import cl.duoc.acuachile.entity.Postulacion;
import cl.duoc.acuachile.entity.SolicitudEvaluacion;
import cl.duoc.acuachile.repository.NotificacionCorreoRepository;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.client.RestClient;

import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;

@Service
public class NotificacionCorreoService {

    private static final Logger log = LoggerFactory.getLogger(NotificacionCorreoService.class);
    private static final String RESEND_ENDPOINT = "https://api.resend.com/emails";

    private final NotificacionCorreoRepository logRepository;
    private final RestClient restClient;

    private final String resendApiKey;
    private final String remitenteDefault;
    private final String correoAnalistaPrueba;
    private final String dominioInterno;
    private final boolean simularSinKey;

    public NotificacionCorreoService(
            NotificacionCorreoRepository logRepository,
            @Value("${app.mail.resend-api-key:}") String resendApiKey,
            @Value("${app.mail.from:onboarding@resend.dev}") String remitenteDefault,
            @Value("${app.mail.analista-notificacion:reclutamiento.prueba@aquachile.cl}") String correoAnalistaPrueba,
            @Value("${app.mail.dominio-interno:aquachile.cl}") String dominioInterno,
            @Value("${app.mail.simular-si-sin-key:true}") boolean simularSinKey
    ) {
        this.logRepository = logRepository;
        this.restClient = RestClient.create();
        this.resendApiKey = resendApiKey != null ? resendApiKey.trim() : "";
        this.remitenteDefault = remitenteDefault;
        this.correoAnalistaPrueba = correoAnalistaPrueba;
        this.dominioInterno = dominioInterno.toLowerCase(Locale.ROOT);
        this.simularSinKey = simularSinKey;
    }

    public boolean esCorreoCorporativoAquachile(String correo) {
        if (correo == null || correo.isBlank()) {
            return false;
        }
        String normalizado = correo.trim().toLowerCase(Locale.ROOT);
        return normalizado.endsWith("@" + dominioInterno) && normalizado.indexOf('@') > 0;
    }

    public void validarCorreoCorporativoAquachile(String correo) {
        if (!esCorreoCorporativoAquachile(correo)) {
            throw new IllegalArgumentException(
                    "El acceso o cuenta interna requiere un correo corporativo válido @" + dominioInterno + "."
            );
        }
    }

    @Transactional(readOnly = true)
    public List<NotificacionCorreo> listarHistorialReciente() {
        return logRepository.findTop50ByOrderByFechaEnvioDesc();
    }

    @Transactional
    public void notificarNuevaPostulacion(Postulacion postulacion) {
        String nombreCandidato = postulacion.getPostulante().getNombreCompleto();
        String correoCandidato = postulacion.getPostulante().getCorreo();
        String cargo = postulacion.getOferta().getCargo();
        String carpeta = postulacion.getCarpetaExpedienteId() != null
                ? postulacion.getCarpetaExpedienteId()
                : postulacion.getPostulante().getCvCarpetaId();

        String htmlPostulante = """
                <div style="font-family: Arial, sans-serif; color: #1f2937;">
                  <h2>AquaChile · Confirmación de Postulación</h2>
                  <p>Estimado/a <strong>%s</strong>,</p>
                  <p>Hemos recibido tu postulación para el cargo <strong>%s</strong>.</p>
                  <p>Código de expediente asignado: <code>%s</code></p>
                  <p>Tu postulación quedó registrada y será revisada por el equipo de reclutamiento.</p>
                </div>
                """.formatted(escaparHtml(nombreCandidato), escaparHtml(cargo), escaparHtml(carpeta));

        enviarCorreo(
                correoCandidato,
                "POSTULACION_CONFIRMADA",
                "Confirmación de postulación — " + cargo,
                htmlPostulante,
                postulacion.getId()
        );

        String htmlAnalista = """
                <div style="font-family: Arial, sans-serif; color: #1f2937;">
                  <h2>AquaChile · Nueva Postulación Recibida</h2>
                  <p>Se ha registrado una nueva postulación en el sistema.</p>
                  <ul>
                    <li><strong>Postulante:</strong> %s (%s)</li>
                    <li><strong>Cargo:</strong> %s</li>
                    <li><strong>Carpeta / Expediente:</strong> %s</li>
                  </ul>
                </div>
                """.formatted(
                escaparHtml(nombreCandidato),
                escaparHtml(correoCandidato),
                escaparHtml(cargo),
                escaparHtml(carpeta)
        );

        enviarCorreo(
                correoAnalistaPrueba,
                "NUEVA_POSTULACION_ANALISTA",
                "Nueva postulación para " + cargo + " — " + nombreCandidato,
                htmlAnalista,
                postulacion.getId()
        );
    }

    @Transactional
    public void notificarAsignacionEvaluador(SolicitudEvaluacion solicitud) {
        String correoEvaluador = solicitud.getResponsable() != null
                ? solicitud.getResponsable().getCorreo()
                : correoAnalistaPrueba;
        String nombreEvaluador = solicitud.getResponsable() != null
                ? solicitud.getResponsable().getNombre()
                : "Evaluador asignado";
        String candidato = solicitud.getPostulacion().getPostulante().getNombreCompleto();
        String cargo = solicitud.getPostulacion().getOferta().getCargo();

        String html = """
                <div style="font-family: Arial, sans-serif; color: #1f2937;">
                  <h2>AquaChile · Asignación de Evaluación Psicolaboral</h2>
                  <p>Hola <strong>%s</strong>,</p>
                  <p>Se te ha asignado la solicitud de evaluación <strong>#%d</strong>:</p>
                  <ul>
                    <li><strong>Candidato/a:</strong> %s</li>
                    <li><strong>Cargo:</strong> %s</li>
                    <li><strong>Estado inicial:</strong> %s</li>
                  </ul>
                </div>
                """.formatted(
                escaparHtml(nombreEvaluador),
                solicitud.getId(),
                escaparHtml(candidato),
                escaparHtml(cargo),
                escaparHtml(solicitud.getEstado())
        );

        enviarCorreo(
                correoEvaluador,
                "ASIGNACION_EVALUADOR",
                "Evaluación psicolaboral asignada — " + candidato,
                html,
                solicitud.getId()
        );
    }

    @Transactional
    public void notificarCambioEstadoSolicitud(SolicitudEvaluacion solicitud) {
        String estado = solicitud.getEstado();
        boolean esCierre = "Finalizada".equalsIgnoreCase(estado);
        String tipoEvento = esCierre ? "CIERRE_PROCESO" : "AVANCE_ESTADO";

        String correoCandidato = solicitud.getPostulacion().getPostulante().getCorreo();
        String nombreCandidato = solicitud.getPostulacion().getPostulante().getNombreCompleto();
        String cargo = solicitud.getPostulacion().getOferta().getCargo();

        String mensajeRespetuoso = esCierre
                ? "Informamos que la etapa de evaluación psicolaboral asociada al cargo <strong>%s</strong> ha finalizado. Agradecemos tu participación y tiempo en el proceso."
                .formatted(escaparHtml(cargo))
                : "Tu proceso de evaluación psicolaboral para el cargo <strong>%s</strong> ha avanzado al estado <strong>%s</strong>."
                .formatted(escaparHtml(cargo), escaparHtml(estado));

        String htmlCandidato = """
                <div style="font-family: Arial, sans-serif; color: #1f2937;">
                  <h2>AquaChile · Actualización de Proceso de Selección</h2>
                  <p>Estimado/a <strong>%s</strong>,</p>
                  <p>%s</p>
                  <p>Estado actual: <strong>%s</strong></p>
                </div>
                """.formatted(escaparHtml(nombreCandidato), mensajeRespetuoso, escaparHtml(estado));

        enviarCorreo(
                correoCandidato,
                tipoEvento,
                (esCierre ? "Cierre de evaluación — " : "Avance de proceso — ") + cargo,
                htmlCandidato,
                solicitud.getId()
        );

        if (solicitud.getResponsable() != null && solicitud.getResponsable().getCorreo() != null) {
            String htmlResponsable = """
                    <div style="font-family: Arial, sans-serif; color: #1f2937;">
                      <h2>AquaChile · Trazabilidad de Solicitud #%d</h2>
                      <p>La solicitud de <strong>%s</strong> (%s) cambió a estado <strong>%s</strong>.</p>
                    </div>
                    """.formatted(
                    solicitud.getId(),
                    escaparHtml(nombreCandidato),
                    escaparHtml(cargo),
                    escaparHtml(estado)
            );

            enviarCorreo(
                    solicitud.getResponsable().getCorreo(),
                    tipoEvento,
                    "Solicitud #" + solicitud.getId() + " en estado " + estado,
                    htmlResponsable,
                    solicitud.getId()
            );
        }
    }

    @Transactional
    @SuppressWarnings("unchecked")
    public NotificacionCorreo enviarCorreo(
            String destinatario,
            String tipoEvento,
            String asunto,
            String htmlBody,
            Long referenciaId
    ) {
        NotificacionCorreo registro = new NotificacionCorreo();
        registro.setDestinatario(destinatario != null ? destinatario.trim() : "sin-destinatario");
        registro.setTipoEvento(tipoEvento);
        registro.setAsunto(asunto);
        registro.setReferenciaId(referenciaId);

        if (destinatario == null || destinatario.isBlank() || !destinatario.contains("@")) {
            registro.setEstadoEnvio("ERROR");
            registro.setDetalleError("Correo de destino inválido o vacío.");
            return logRepository.save(registro);
        }

        if (resendApiKey.isBlank()) {
            if (simularSinKey) {
                registro.setEstadoEnvio("SIMULADO");
                registro.setProveedorId("sim-" + System.currentTimeMillis());
                registro.setDetalleError("RESEND_API_KEY no configurada; envío registrado en modo simulación.");
                log.info("[RESEND-SIMULADO] evento={} para={}", tipoEvento, destinatario);
                return logRepository.save(registro);
            }
            registro.setEstadoEnvio("ERROR");
            registro.setDetalleError("Falta configurar RESEND_API_KEY en el servidor.");
            return logRepository.save(registro);
        }

        try {
            Map<String, Object> payload = new LinkedHashMap<>();
            payload.put("from", remitenteDefault);
            payload.put("to", List.of(destinatario.trim()));
            payload.put("subject", asunto);
            payload.put("html", htmlBody);

            ResponseEntity<String> response = restClient.post()
                .uri(RESEND_ENDPOINT)
                .header("Authorization", "Bearer " + resendApiKey)
                .contentType(MediaType.APPLICATION_JSON)
                .body(payload)
                .retrieve()
                .toEntity(String.class);

            if (response.getStatusCode().is2xxSuccessful()) {
                 registro.setEstadoEnvio("ENVIADO");
                String rawBody = response.getBody();
                if (rawBody != null && rawBody.contains("\"id\"")) {
                    int idx = rawBody.indexOf("\"id\"");
                    int colon = rawBody.indexOf(':', idx);
                    int firstQuote = rawBody.indexOf('"', colon + 1);
                    int secondQuote = firstQuote >= 0 ? rawBody.indexOf('"', firstQuote + 1) : -1;
                    if (firstQuote >= 0 && secondQuote > firstQuote) {
                            registro.setProveedorId(rawBody.substring(firstQuote + 1, secondQuote));
                    }
                }
            }else {
                registro.setEstadoEnvio("ERROR");
                registro.setDetalleError("Resend HTTP " + response.getStatusCode().value());
            }
        } catch (Exception ex) {
            registro.setEstadoEnvio("ERROR");
            String msg = ex.getMessage() != null ? ex.getMessage() : ex.getClass().getSimpleName();
            registro.setDetalleError(msg.substring(0, Math.min(msg.length(), 400)));
            log.warn("Error enviando correo con Resend para {}: {}", destinatario, msg);
        }

        return logRepository.save(registro);
    }

    private String escaparHtml(String valor) {
        if (valor == null) return "";
        return valor
                .replace("&", "&amp;")
                .replace("<", "&lt;")
                .replace(">", "&gt;")
                .replace("\"", "&quot;");
    }
}