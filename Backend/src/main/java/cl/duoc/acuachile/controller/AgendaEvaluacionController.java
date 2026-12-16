package cl.duoc.acuachile.controller;

import cl.duoc.acuachile.service.GoogleCalendarMeetService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import org.springframework.format.annotation.DateTimeFormat;
import org.springframework.web.bind.annotation.*;

import java.time.LocalDateTime;
import java.util.Map;

@RestController
@RequestMapping("/api/solicitudes/{solicitudId}/agenda")
@CrossOrigin(origins = "*")
@Tag(name = "Google Calendar y Meet", description = "Reserva, consulta y reprogramación de entrevistas de evaluación")
public class AgendaEvaluacionController {

    private final GoogleCalendarMeetService calendarService;

    public AgendaEvaluacionController(GoogleCalendarMeetService calendarService) {
        this.calendarService = calendarService;
    }

    public record AgendarRequest(
            @DateTimeFormat(iso = DateTimeFormat.ISO.DATE_TIME) LocalDateTime fechaHoraInicio,
            Integer duracionMinutos
    ) {}

    @GetMapping
    @Operation(summary = "Consultar evento de Google Calendar y enlace Meet de una solicitud")
    public Map<String, Object> consultar(@PathVariable Long solicitudId) {
        return calendarService.consultarAgenda(solicitudId);
    }

    @PostMapping
    @Operation(summary = "Crear reserva de evaluación en Google Calendar con enlace Meet")
    public Map<String, Object> agendar(
            @PathVariable Long solicitudId,
            @RequestBody AgendarRequest request
    ) {
        int duracion = (request != null && request.duracionMinutos() != null) ? request.duracionMinutos() : 45;
        LocalDateTime inicio = request != null ? request.fechaHoraInicio() : null;
        return calendarService.agendarEvaluacion(solicitudId, inicio, duracion);
    }

    @PutMapping("/reprogramar")
    @Operation(summary = "Reprogramar fecha y hora de la evaluación en Google Calendar / Meet")
    public Map<String, Object> reprogramar(
            @PathVariable Long solicitudId,
            @RequestBody AgendarRequest request
    ) {
        int duracion = (request != null && request.duracionMinutos() != null) ? request.duracionMinutos() : 45;
        LocalDateTime nuevaFecha = request != null ? request.fechaHoraInicio() : null;
        return calendarService.reprogramarEvaluacion(solicitudId, nuevaFecha, duracion);
    }
}
