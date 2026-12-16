package cl.duoc.acuachile.controller;

import cl.duoc.acuachile.entity.NotificacionCorreo;
import cl.duoc.acuachile.service.NotificacionCorreoService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@RestController
@RequestMapping("/api/notificaciones")
@CrossOrigin(origins = "*")
@Tag(name = "Notificaciones Resend", description = "Bitácora de correos enviados y validación corporativa @aquachile.cl")
public class NotificacionCorreoController {

    private final NotificacionCorreoService notificacionCorreoService;

    public NotificacionCorreoController(NotificacionCorreoService notificacionCorreoService) {
        this.notificacionCorreoService = notificacionCorreoService;
    }

    @GetMapping
    @Operation(summary = "Consultar historial reciente de notificaciones de correo")
    public List<NotificacionCorreo> listarHistorial() {
        return notificacionCorreoService.listarHistorialReciente();
    }
}