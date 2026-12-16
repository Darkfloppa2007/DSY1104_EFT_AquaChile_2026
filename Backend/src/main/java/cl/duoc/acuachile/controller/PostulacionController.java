package cl.duoc.acuachile.controller;

import cl.duoc.acuachile.entity.Postulacion;
import cl.duoc.acuachile.service.PostulacionService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.media.Content;
import io.swagger.v3.oas.annotations.responses.ApiResponse;
import io.swagger.v3.oas.annotations.tags.Tag;
import org.springframework.core.io.Resource;
import org.springframework.http.*;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.multipart.MultipartFile;

import java.util.List;
import java.util.Map;

@RestController
@RequestMapping("/api/postulaciones")
@CrossOrigin(origins = "*")
@Tag(name = "Postulaciones y CV", description = "Registro de postulaciones y almacenamiento/recuperación de CV")
public class PostulacionController {

    private final PostulacionService postulacionService;

    public PostulacionController(PostulacionService postulacionService) {
        this.postulacionService = postulacionService;
    }

    @GetMapping
    @Operation(summary = "Listar todas las postulaciones registradas")
    public List<Postulacion> listarTodas() {
        return postulacionService.listarTodas();
    }

    @GetMapping("/{id}")
    @Operation(summary = "Consultar detalle de una postulación")
    @ApiResponse(responseCode = "404", description = "Postulación no encontrada")
    public Postulacion obtenerPorId(@PathVariable Long id) {
        return postulacionService.obtenerPorId(id);
    }

    @PostMapping(consumes = MediaType.MULTIPART_FORM_DATA_VALUE)
    @Operation(summary = "Crear postulación y almacenar CV en carpeta única por postulante")
    @ApiResponse(responseCode = "201", description = "Postulación creada y CV almacenado")
    public ResponseEntity<Postulacion> crearPostulacion(
            @RequestParam Long ofertaId,
            @RequestParam String nombreCompleto,
            @RequestParam(required = false, defaultValue = "EXTERNA") String origen,
            @RequestParam String correo,
            @RequestParam String telefono,
            @RequestPart("cv") MultipartFile cv
    ) {
        Postulacion creada = postulacionService.postularConCv(
                ofertaId, nombreCompleto, origen, correo, telefono, cv
        );
        return ResponseEntity.status(HttpStatus.CREATED).body(creada);
    }

    @PatchMapping("/{id}/estado")
    @Operation(summary = "Actualizar estado de una postulación")
    public Postulacion actualizarEstado(
            @PathVariable Long id,
            @RequestBody Map<String, String> body
    ) {
        return postulacionService.actualizarEstadoPostulacion(id, body.get("estadoPostulacion"));
    }

    @GetMapping("/postulantes/{postulanteId}/cv")
    @Operation(summary = "Recuperar/descargar el CV persistido del postulante")
    @ApiResponse(
        responseCode = "200",
        description = "Archivo CV recuperado",
        content = @Content(mediaType = "application/octet-stream")
    )
    public ResponseEntity<Resource> descargarCv(@PathVariable Long postulanteId) {
        Resource recurso = postulacionService.descargarCvPostulante(postulanteId);
        String filename = recurso.getFilename() != null ? recurso.getFilename() : "cv_postulante";

        return ResponseEntity.ok()
                .contentType(MediaType.APPLICATION_OCTET_STREAM)
                .header(HttpHeaders.CONTENT_DISPOSITION, "inline; filename=\"" + filename + "\"")
                .body(recurso);
    }

    @PostMapping(value = "/{id}/informe-psicolaboral", consumes = MediaType.MULTIPART_FORM_DATA_VALUE)
    @Operation(summary = "Subir informe psicolaboral a la carpeta privada de la postulación")
    public Postulacion subirInformePsicolaboral(
            @PathVariable Long id,
            @RequestPart("archivo") MultipartFile archivo
    ) {
        return postulacionService.guardarInformePsicolaboral(id, archivo);
    }

    @GetMapping("/{id}/informe-psicolaboral")
    @Operation(summary = "Descargar informe psicolaboral de la postulación")
    public ResponseEntity<Resource> descargarInformePsicolaboral(@PathVariable Long id) {
        Resource recurso = postulacionService.descargarInformePsicolaboral(id);
        String filename = recurso.getFilename() != null ? recurso.getFilename() : "informe_psicolaboral";
        return ResponseEntity.ok()
                .contentType(MediaType.APPLICATION_OCTET_STREAM)
                .header(HttpHeaders.CONTENT_DISPOSITION, "inline; filename=\"" + filename + "\"")
                .body(recurso);
    }

    @PostMapping(value = "/{id}/transcripcion", consumes = MediaType.MULTIPART_FORM_DATA_VALUE)
    @Operation(summary = "Subir anotaciones/transcripción de entrevista (requiere autorización)")
    public Postulacion subirTranscripcion(
            @PathVariable Long id,
            @RequestParam(defaultValue = "false") boolean autorizada,
            @RequestPart("archivo") MultipartFile archivo
    ) {
        return postulacionService.guardarTranscripcionEntrevista(id, autorizada, archivo);
    }

    @GetMapping("/{id}/transcripcion")
    @Operation(summary = "Descargar transcripción de entrevista autorizada")
    public ResponseEntity<Resource> descargarTranscripcion(@PathVariable Long id) {
        Resource recurso = postulacionService.descargarTranscripcionEntrevista(id);
        String filename = recurso.getFilename() != null ? recurso.getFilename() : "transcripcion_entrevista";
        return ResponseEntity.ok()
                .contentType(MediaType.APPLICATION_OCTET_STREAM)
                .header(HttpHeaders.CONTENT_DISPOSITION, "inline; filename=\"" + filename + "\"")
                .body(recurso);
    }
}
