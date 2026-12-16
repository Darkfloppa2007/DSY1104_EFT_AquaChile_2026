package cl.duoc.acuachile.controller;

import cl.duoc.acuachile.entity.Usuario;
import cl.duoc.acuachile.repository.UsuarioRepository;
import cl.duoc.acuachile.security.JwtService;
import cl.duoc.acuachile.service.NotificacionCorreoService;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.web.bind.annotation.*;

import java.lang.reflect.Method;
import java.util.List;
import java.util.Map;

@RestController
@RequestMapping("/api/auth")
public class AuthController {

    private final UsuarioRepository usuarioRepository;
    private final JwtService jwtService;
    private final PasswordEncoder passwordEncoder;
    private final NotificacionCorreoService notificacionCorreoService;
    private final String dominioInterno;

    public AuthController(
            UsuarioRepository usuarioRepository,
            JwtService jwtService,
            PasswordEncoder passwordEncoder,
            NotificacionCorreoService notificacionCorreoService,
            @Value("${app.mail.dominio-interno:acuachile.cl}") String dominioInterno
    ) {
        this.usuarioRepository = usuarioRepository;
        this.jwtService = jwtService;
        this.passwordEncoder = passwordEncoder;
        this.notificacionCorreoService = notificacionCorreoService;
        this.dominioInterno = (dominioInterno != null && !dominioInterno.isBlank())
                ? dominioInterno.trim().toLowerCase().replaceFirst("^@", "")
                : "acuachile.cl";
    }

    public record LoginRequest(String correo, String password) {}
    public record EntraIdLoginRequest(String correo, String nombre, String rol) {}

    @PostMapping("/login")
    public ResponseEntity<?> login(@RequestBody LoginRequest request) {
        if (request == null || request.correo() == null || request.correo().isBlank()
                || request.password() == null || request.password().isBlank()) {
            return ResponseEntity.status(HttpStatus.BAD_REQUEST)
                    .body(Map.of("error", "Debes ingresar correo y contraseña"));
        }

        String correoLimpio = request.correo().trim().toLowerCase();
        if (!notificacionCorreoService.esCorreoCorporativoAquachile(correoLimpio)
                && !correoLimpio.endsWith("@" + dominioInterno)) {
            return ResponseEntity.status(HttpStatus.FORBIDDEN)
                    .body(Map.of("error", "El acceso interno está restringido a cuentas institucionales @" + dominioInterno));
        }

        Usuario usuario = usuarioRepository.findAll().stream()
                .filter(u -> u.getCorreo() != null && u.getCorreo().equalsIgnoreCase(correoLimpio))
                .findFirst()
                .orElse(null);

        if (usuario == null || !isUsuarioActivo(usuario)) {
            return ResponseEntity.status(HttpStatus.UNAUTHORIZED)
                    .body(Map.of("error", "Credenciales inválidas o usuario inactivo"));
        }

        String hashGuardado = obtenerPasswordHash(usuario);
        if (hashGuardado != null && !hashGuardado.isBlank()) {
            boolean coincide = passwordEncoder.matches(request.password(), hashGuardado)
                    || request.password().equals(hashGuardado);
            if (!coincide) {
                return ResponseEntity.status(HttpStatus.UNAUTHORIZED)
                        .body(Map.of("error", "Credenciales inválidas"));
            }
        }

        String rolNormalizado = normalizarRol(usuario.getRol());
        String token = jwtService.generateToken(usuario.getCorreo(), rolNormalizado);
        return ResponseEntity.ok(Map.of(
                "token", token,
                "usuario", Map.of(
                        "id", usuario.getId(),
                        "nombre", usuario.getNombre(),
                        "correo", usuario.getCorreo(),
                        "rol", rolNormalizado
                )
        ));
    }

    @PostMapping("/entra-id/login")
    public ResponseEntity<?> loginEntraId(@RequestBody EntraIdLoginRequest request) {
        if (request == null || request.correo() == null || request.correo().isBlank()) {
            return ResponseEntity.status(HttpStatus.BAD_REQUEST)
                    .body(Map.of("error", "Debes indicar el correo corporativo para Microsoft Entra ID"));
        }

        String correoLimpio = request.correo().trim().toLowerCase();
        if (!correoLimpio.endsWith("@" + dominioInterno)) {
            return ResponseEntity.status(HttpStatus.FORBIDDEN)
                    .body(Map.of("error", "Acceso Entra ID denegado: dominio no autorizado (" + dominioInterno + ")"));
        }

        Usuario usuario = usuarioRepository.findAll().stream()
                .filter(u -> u.getCorreo() != null && u.getCorreo().equalsIgnoreCase(correoLimpio))
                .findFirst()
                .orElse(null);

        String rolFinal;
        String nombreFinal;
        Long idFinal;

        if (usuario != null) {
            if (!isUsuarioActivo(usuario)) {
                return ResponseEntity.status(HttpStatus.FORBIDDEN)
                        .body(Map.of("error", "Usuario corporativo inactivo"));
            }
            rolFinal = normalizarRol(usuario.getRol());
            nombreFinal = usuario.getNombre();
            idFinal = usuario.getId();
        } else {
            rolFinal = (request.rol() != null && !request.rol().isBlank())
                    ? normalizarRol(request.rol())
                    : "JEFATURA";
            nombreFinal = (request.nombre() != null && !request.nombre().isBlank())
                    ? request.nombre().trim()
                    : "Usuario Entra ID";
            idFinal = 0L;
        }

        String token = jwtService.generateToken(correoLimpio, rolFinal);
        return ResponseEntity.ok(Map.of(
                "token", token,
                "proveedor", "MICROSOFT_ENTRA_ID_SIMULADO",
                "usuario", Map.of(
                        "id", idFinal,
                        "nombre", nombreFinal,
                        "correo", correoLimpio,
                        "rol", rolFinal
                )
        ));
    }

    private String normalizarRol(String rol) {
        if (rol == null || rol.isBlank()) {
            return "JEFATURA";
        }
        return rol.trim().toUpperCase();
    }

    private String obtenerPasswordHash(Usuario usuario) {
        for (String methodName : new String[]{"getPassword", "getContrasena"}) {
            try {
                Method m = usuario.getClass().getMethod(methodName);
                Object val = m.invoke(usuario);
                if (val instanceof String s) {
                    return s;
                }
            } catch (ReflectiveOperationException ignored) {
            }
        }
        return null;
    }

    private boolean isUsuarioActivo(Usuario usuario) {
        for (String methodName : List.of("isActivo", "getActivo", "getEstado", "getEstadoUsuario")) {
            try {
                Method m = usuario.getClass().getMethod(methodName);
                Object estado = m.invoke(usuario);
                if (estado instanceof Boolean activo) {
                    return activo;
                }
                if (estado != null) {
                    return List.of("ACTIVO", "ACTIVE", "TRUE", "1")
                            .contains(estado.toString().trim().toUpperCase());
                }
            } catch (ReflectiveOperationException ignored) {
            }
        }
        return true;
    }
}