package cl.duoc.acuachile.service;

import cl.duoc.acuachile.entity.SolicitudEvaluacion;
import cl.duoc.acuachile.repository.SolicitudEvaluacionRepository;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.HttpHeaders;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.client.RestClient;
import org.springframework.web.server.ResponseStatusException;
import org.springframework.web.client.HttpClientErrorException;

import java.time.LocalDateTime;
import java.time.OffsetDateTime;
import java.time.ZoneId;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.UUID;

@Service
public class GoogleCalendarMeetService {

    private static final Logger log = LoggerFactory.getLogger(GoogleCalendarMeetService.class);
    private static final String GOOGLE_CALENDAR_BASE = "https://www.googleapis.com/calendar/v3/calendars";

    private final SolicitudEvaluacionRepository solicitudRepository;
    private final RestClient restClient;
    private final String accessToken;
    private final String calendarId;
    private final String zonaHoraria;

    public GoogleCalendarMeetService(
            SolicitudEvaluacionRepository solicitudRepository,
            @Value("${app.google-calendar.access-token:}") String accessToken,
            @Value("${app.google-calendar.calendar-id:primary}") String calendarId,
            @Value("${app.google-calendar.zona-horaria:America/Santiago}") String zonaHoraria
    ) {
        this.solicitudRepository = solicitudRepository;
        this.restClient = RestClient.create();
        this.accessToken = accessToken != null ? accessToken.trim() : "";
        this.calendarId = calendarId != null && !calendarId.isBlank() ? calendarId.trim() : "primary";
        this.zonaHoraria = zonaHoraria != null && !zonaHoraria.isBlank() ? zonaHoraria.trim() : "America/Santiago";
    }

    @Transactional(readOnly = true)
    public Map<String, Object> consultarAgenda(Long solicitudId) {
        SolicitudEvaluacion solicitud = buscarSolicitud(solicitudId);
        return mapearRespuestaAgenda(solicitud);
    }

    @Transactional
    public Map<String, Object> agendarEvaluacion(Long solicitudId, LocalDateTime inicio, int duracionMinutos) {
        if (inicio == null) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Debes indicar fecha y hora de inicio para la evaluación.");
        }
        int duracion = duracionMinutos > 0 ? duracionMinutos : 45;
        LocalDateTime fin = inicio.plusMinutes(duracion);

        SolicitudEvaluacion solicitud = buscarSolicitud(solicitudId);
        boolean yaTeníaEvento = solicitud.getGoogleEventId() != null && !solicitud.getGoogleEventId().isBlank();

        if (!accessToken.isBlank()) {
            boolean tieneEventoReal = yaTeníaEvento
                    && solicitud.getGoogleEventId() != null
                    && !solicitud.getGoogleEventId().startsWith("gcal-sim-");
            try {
                crearOActualizarEventoGoogleReal(solicitud, inicio, fin, tieneEventoReal);
                solicitud.setModoCalendario("GOOGLE_CALENDAR");
            } catch (Exception ex) {
                log.warn("[GCAL-MEET-FALLBACK] No se pudo sincronizar con Google Calendar ({}), usando modo SIMULADO.", ex.getMessage());
                aplicarModoSimulado(solicitud, inicio, yaTeníaEvento);
            }
        } else {
            aplicarModoSimulado(solicitud, inicio, yaTeníaEvento);
        }

        solicitud.setFechaHoraEntrevista(inicio);
        solicitud.setEstadoAgenda(yaTeníaEvento ? "REPROGRAMADA" : "PROGRAMADA");

        SolicitudEvaluacion guardada = solicitudRepository.save(solicitud);
        return mapearRespuestaAgenda(guardada);
    }

    @Transactional
    public Map<String, Object> reprogramarEvaluacion(Long solicitudId, LocalDateTime nuevaFechaHora, int duracionMinutos) {
        if (nuevaFechaHora == null) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Debes indicar la nueva fecha y hora para reprogramar.");
        }
        return agendarEvaluacion(solicitudId, nuevaFechaHora, duracionMinutos > 0 ? duracionMinutos : 45);
    }

    private void crearOActualizarEventoGoogleReal(
            SolicitudEvaluacion solicitud,
            LocalDateTime inicio,
            LocalDateTime fin,
            boolean esActualizacion
    ) {
        ZoneId zone;
        try {
            zone = ZoneId.of(zonaHoraria);
        } catch (Exception ex) {
            zone = ZoneId.of("America/Santiago");
        }

        OffsetDateTime startOffset = inicio.atZone(zone).toOffsetDateTime();
        OffsetDateTime endOffset = fin.atZone(zone).toOffsetDateTime();

        String candidato = solicitud.getPostulacion() != null && solicitud.getPostulacion().getPostulante() != null
                ? solicitud.getPostulacion().getPostulante().getNombreCompleto()
                : "Candidato";
        String cargo = solicitud.getPostulacion() != null && solicitud.getPostulacion().getOferta() != null
                ? solicitud.getPostulacion().getOferta().getCargo()
                : "Cargo";

        Map<String, Object> body = new LinkedHashMap<>();
        body.put("summary", "Evaluación Psicolaboral — " + candidato + " (" + cargo + ")");
        body.put("description", "Entrevista y evaluación psicolaboral AquaChile · Solicitud #" + solicitud.getId());
        body.put("start", Map.of("dateTime", startOffset.toString(), "timeZone", zone.getId()));
        body.put("end", Map.of("dateTime", endOffset.toString(), "timeZone", zone.getId()));

        if (!esActualizacion && "primary".equalsIgnoreCase(calendarId)) {
            body.put("conferenceData", Map.of(
                    "createRequest", Map.of(
                            "requestId", "meet-aq-" + solicitud.getId() + "-" + System.currentTimeMillis(),
                            "conferenceSolutionKey", Map.of("type", "hangoutsMeet")
                    )
            ));
        }

        String url = esActualizacion
                ? GOOGLE_CALENDAR_BASE + "/" + calendarId + "/events/" + solicitud.getGoogleEventId()
                : GOOGLE_CALENDAR_BASE + "/" + calendarId + "/events?conferenceDataVersion=1";

        ResponseEntity<String> resp;
        try {
            resp = enviarPeticionCalendar(esActualizacion, url, body);
        } catch (org.springframework.web.client.HttpClientErrorException.BadRequest ex) {
            body.remove("conferenceData");
            resp = enviarPeticionCalendar(esActualizacion, url, body);
        }

        String raw = resp.getBody();
        if (raw != null && !raw.isBlank()) {
            String eventIdExtraido = extraerCampoJsonString(raw, "id");
            String hangoutExtraido = extraerCampoJsonString(raw, "hangoutLink");

            if (eventIdExtraido != null && !eventIdExtraido.isBlank()) {
                solicitud.setGoogleEventId(eventIdExtraido);
            }
            if (hangoutExtraido != null && !hangoutExtraido.isBlank()) {
                solicitud.setGoogleMeetUrl(hangoutExtraido);
            } else if (solicitud.getGoogleMeetUrl() == null || solicitud.getGoogleMeetUrl().isBlank()) {
                solicitud.setGoogleMeetUrl(generarEnlaceMeetSimulado(solicitud.getId()));
            }
        }
    }

    private ResponseEntity<String> enviarPeticionCalendar(
            boolean esActualizacion,
            String url,
            Map<String, Object> body
    ) {
        return esActualizacion
                ? restClient.patch()
                        .uri(url)
                        .header(HttpHeaders.AUTHORIZATION, "Bearer " + accessToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .body(body)
                        .retrieve()
                        .toEntity(String.class)
                : restClient.post()
                        .uri(url)
                        .header(HttpHeaders.AUTHORIZATION, "Bearer " + accessToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .body(body)
                        .retrieve()
                        .toEntity(String.class);
    }

    private String generarEnlaceMeetSimulado(Long solicitudId) {
        String base = UUID.randomUUID().toString().replace("-", "").toLowerCase(Locale.ROOT);
        String p1 = base.substring(0, 3);
        String p2 = base.substring(3, 7);
        String p3 = base.substring(7, 10) + (solicitudId != null ? solicitudId % 10 : "");
        return "https://meet.google.com/" + p1 + "-" + p2 + "-" + p3.substring(0, Math.min(3, p3.length()));
    }

    private SolicitudEvaluacion buscarSolicitud(Long solicitudId) {
        return solicitudRepository.findById(solicitudId)
                .orElseThrow(() -> new ResponseStatusException(
                        HttpStatus.NOT_FOUND,
                        "Solicitud de evaluación no encontrada con ID: " + solicitudId
                ));
    }

    private Map<String, Object> mapearRespuestaAgenda(SolicitudEvaluacion s) {
        Map<String, Object> res = new LinkedHashMap<>();
        res.put("solicitudId", s.getId());
        res.put("estadoAgenda", s.getEstadoAgenda() != null ? s.getEstadoAgenda() : "SIN_AGENDAR");
        res.put("modoCalendario", s.getModoCalendario() != null ? s.getModoCalendario() : "SIMULADO");
        res.put("googleEventId", s.getGoogleEventId());
        res.put("googleMeetUrl", s.getGoogleMeetUrl());
        res.put("fechaHoraEntrevista", s.getFechaHoraEntrevista());
        return res;
    }

    private String extraerCampoJsonString(String json, String clave) {
    String patron = "\"" + clave + "\"";
    int idx = json.indexOf(patron);
    if (idx < 0) return null;
    int dosPuntos = json.indexOf(':', idx + patron.length());
    if (dosPuntos < 0) return null;
    int inicioComilla = json.indexOf('"', dosPuntos + 1);
    if (inicioComilla < 0) return null;
    int finComilla = json.indexOf('"', inicioComilla + 1);
    if (finComilla <= inicioComilla) return null;
    return json.substring(inicioComilla + 1, finComilla);
    }

    private void aplicarModoSimulado(SolicitudEvaluacion solicitud, LocalDateTime inicio, boolean yaTeníaEvento) {
        String eventId = (yaTeníaEvento && solicitud.getGoogleEventId() != null && solicitud.getGoogleEventId().startsWith("gcal-sim-"))
                ? solicitud.getGoogleEventId()
                : "gcal-sim-" + solicitud.getId() + "-" + UUID.randomUUID().toString().substring(0, 8);
        String meetUrl = (solicitud.getGoogleMeetUrl() != null && !solicitud.getGoogleMeetUrl().isBlank())
                ? solicitud.getGoogleMeetUrl()
                : generarEnlaceMeetSimulado(solicitud.getId());

        solicitud.setGoogleEventId(eventId);
        solicitud.setGoogleMeetUrl(meetUrl);
        solicitud.setModoCalendario("SIMULADO");
        log.info("[GCAL-MEET-SIMULADO] solicitudId={} evento={} meet={} inicio={}",
                solicitud.getId(), eventId, meetUrl, inicio);
    }

    
}