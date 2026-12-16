package cl.duoc.acuachile.controller;

import cl.duoc.acuachile.entity.OfertaLaboral;
import cl.duoc.acuachile.service.OfertaLaboralService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.responses.ApiResponse;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.util.List;
import java.util.Map;

@RestController
@RequestMapping("/api/ofertas")
@CrossOrigin(origins = "*")
@Tag(name = "Ofertas Laborales", description = "Gestión pública y administrativa de ofertas para AquaChile")
public class OfertaLaboralController {

    private final OfertaLaboralService ofertaService;

    public OfertaLaboralController(OfertaLaboralService ofertaService) {
        this.ofertaService = ofertaService;
    }

    @GetMapping
    @Operation(summary = "Listar todas las ofertas (panel interno)")
    @ApiResponse(responseCode = "200", description = "Listado obtenido correctamente")
    public List<OfertaLaboral> listarTodas() {
        return ofertaService.listarTodas();
    }

    @GetMapping("/publicas")
    @Operation(summary = "Listar ofertas publicadas (portal público)")
    public List<OfertaLaboral> listarPublicadas(@RequestParam(required = false) String familiaCargo) {
        return ofertaService.listarPublicadas(familiaCargo);
    }

    @GetMapping("/{id}")
    @Operation(summary = "Consultar detalle de una oferta por ID")
    @ApiResponse(responseCode = "404", description = "Oferta no encontrada")
    public OfertaLaboral obtenerPorId(@PathVariable Long id) {
        return ofertaService.obtenerPorId(id);
    }

    @PostMapping
    @Operation(summary = "Crear una nueva oferta laboral")
    @ApiResponse(responseCode = "201", description = "Oferta creada")
    public ResponseEntity<OfertaLaboral> crear(@Valid @RequestBody OfertaLaboral oferta) {
        return ResponseEntity.status(HttpStatus.CREATED).body(ofertaService.crear(oferta));
    }

    @PutMapping("/{id}")
    @Operation(summary = "Editar una oferta laboral existente")
    public OfertaLaboral actualizar(@PathVariable Long id, @Valid @RequestBody OfertaLaboral oferta) {
        return ofertaService.datosActualizados(id, oferta);
    }

    @PatchMapping("/{id}/estado")
    @Operation(summary = "Publicar, despublicar (BORRADOR) o cerrar una oferta")
    public OfertaLaboral cambiarEstado(@PathVariable Long id, @RequestBody Map<String, String> body) {
        return ofertaService.cambiarEstadoPublicacion(id, body.get("estadoOferta"));
    }

    @DeleteMapping("/{id}")
    @Operation(summary = "Eliminar una oferta laboral")
    @ApiResponse(responseCode = "204", description = "Oferta eliminada")
    public ResponseEntity<Void> eliminar(@PathVariable Long id) {
        ofertaService.eliminar(id);
        return ResponseEntity.noContent().build();
    }
}