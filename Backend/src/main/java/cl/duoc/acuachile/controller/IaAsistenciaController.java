package cl.duoc.acuachile.controller;

import cl.duoc.acuachile.service.IaAsistenciaService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import org.springframework.web.bind.annotation.*;

import java.util.Map;

@RestController
@RequestMapping("/api/ia")
@CrossOrigin(origins = "*")
@Tag(name = "Asistencia IA", description = "Apoyo orientativo de IA para análisis de postulaciones (sin decisiones automáticas)")
public class IaAsistenciaController {

    private final IaAsistenciaService iaAsistenciaService;

    public IaAsistenciaController(IaAsistenciaService iaAsistenciaService) {
        this.iaAsistenciaService = iaAsistenciaService;
    }

    @GetMapping("/postulaciones/{postulacionId}/analisis")
    @Operation(summary = "Generar resumen, preguntas sugeridas y puntuación orientativa para una postulación")
    public Map<String, Object> analizarPostulacion(@PathVariable Long postulacionId) {
        return iaAsistenciaService.analizarPostulacion(postulacionId);
    }
}
