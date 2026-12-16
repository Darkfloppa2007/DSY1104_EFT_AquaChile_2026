package cl.duoc.acuachile.controller;

import cl.duoc.acuachile.entity.SolicitudEvaluacion;
import cl.duoc.acuachile.service.SolicitudEvaluacionService;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.time.LocalDate;
import java.util.List;

@RestController
@RequestMapping("/api/solicitudes")
public class SolicitudEvaluacionController {

    private final SolicitudEvaluacionService service;

    public SolicitudEvaluacionController(SolicitudEvaluacionService service) {
        this.service = service;
    }

    public record CrearSolicitudRequest(
            Long postulacionId,
            Long responsableId,
            String observaciones
    ) {}

    public record AvanzarSolicitudRequest(
            String resultadoCategoria,
            String observaciones,
            LocalDate fechaEvaluacion
    ) {}

    @GetMapping
    public List<SolicitudEvaluacion> listar(
            @RequestParam(required = false) String estado
    ) {
        return service.listar(estado);
    }

    @GetMapping("/{id}")
    public SolicitudEvaluacion obtenerPorId(@PathVariable Long id) {
        return service.obtenerPorId(id);
    }

    @PostMapping
    public ResponseEntity<SolicitudEvaluacion> crear(@RequestBody CrearSolicitudRequest request) {
        SolicitudEvaluacion creada = service.crear(
                request.postulacionId(),
                request.responsableId(),
                request.observaciones()
        );
        return ResponseEntity.status(HttpStatus.CREATED).body(creada);
    }

    @PatchMapping("/{id}/avanzar")
    public SolicitudEvaluacion avanzarEstado(
            @PathVariable Long id,
            @RequestBody(required = false) AvanzarSolicitudRequest request
    ) {
        return service.avanzarEstado(
                id,
                request != null ? request.resultadoCategoria() : null,
                request != null ? request.observaciones() : null,
                request != null ? request.fechaEvaluacion() : null
        );
    }

    @DeleteMapping("/{id}")
    public ResponseEntity<Void> eliminar(@PathVariable Long id) {
        service.eliminar(id);
        return ResponseEntity.noContent().build();
    }
}