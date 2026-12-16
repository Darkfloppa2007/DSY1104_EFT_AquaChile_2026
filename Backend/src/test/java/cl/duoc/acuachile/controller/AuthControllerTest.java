package cl.duoc.acuachile.controller;


import cl.duoc.acuachile.controller.AuthController;
import cl.duoc.acuachile.controller.AuthController.EntraIdLoginRequest;
import cl.duoc.acuachile.controller.AuthController.LoginRequest;
import cl.duoc.acuachile.entity.Usuario;
import cl.duoc.acuachile.repository.UsuarioRepository;
import cl.duoc.acuachile.security.JwtService;
import cl.duoc.acuachile.service.NotificacionCorreoService;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.crypto.password.PasswordEncoder;

import java.util.List;
import java.util.Map;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class AuthControllerTest {

    @Mock
    private UsuarioRepository usuarioRepository;

    @Mock
    private JwtService jwtService;

    @Mock
    private PasswordEncoder passwordEncoder;

    @Mock
    private NotificacionCorreoService notificacionCorreoService;

    private AuthController authController;

    @BeforeEach
    void setUp() {
        lenient().when(notificacionCorreoService.esCorreoCorporativoAquachile(anyString()))
                .thenAnswer(inv -> {
                    String c = inv.getArgument(0);
                    return c != null && c.toLowerCase().endsWith("@acuachile.cl");
                });
        lenient().when(jwtService.generateToken(anyString(), anyString()))
                .thenReturn("jwt-mock-token");

        authController = new AuthController(
                usuarioRepository,
                jwtService,
                passwordEncoder,
                notificacionCorreoService,
                "acuachile.cl"
        );
    }

    private Usuario crearUsuario(Long id, String nombre, String correo, String rol, String password, boolean activo) {
        Usuario u = new Usuario();
        u.setId(id);
        u.setNombre(nombre);
        u.setCorreo(correo);
        u.setRol(rol);
        try {
            Usuario.class.getMethod("setPassword", String.class).invoke(u, password);
        } catch (ReflectiveOperationException ignored) {
            try {
                Usuario.class.getMethod("setContrasena", String.class).invoke(u, password);
            } catch (ReflectiveOperationException ignored2) {
            }
        }
        try {
            Usuario.class.getMethod("setActivo", Boolean.class).invoke(u, activo);
        } catch (ReflectiveOperationException ignored) {
            try {
                Usuario.class.getMethod("setActivo", boolean.class).invoke(u, activo);
            } catch (ReflectiveOperationException ignored2) {
                try {
                    Usuario.class.getMethod("setEstado", String.class)
                            .invoke(u, activo ? "ACTIVO" : "INACTIVO");
                } catch (ReflectiveOperationException ignored3) {
                }
            }
        }
        return u;
    }

    @Test
    void loginCamposVaciosRetornaBadRequest() {
        ResponseEntity<?> res = authController.login(new AuthController.LoginRequest("", "1234"));
        assertEquals(HttpStatus.BAD_REQUEST, res.getStatusCode());
    }

    @Test
    void loginDominioNoCorporativoRetornaForbidden() {
        when(notificacionCorreoService.esCorreoCorporativoAquachile("externo@gmail.com"))
                .thenReturn(false);

        ResponseEntity<?> res = authController.login(
                new AuthController.LoginRequest("externo@gmail.com", "123456")
        );
        assertEquals(HttpStatus.FORBIDDEN, res.getStatusCode());
    }

    @Test
    void loginUsuarioInexistenteRetornaUnauthorized() {
        when(usuarioRepository.findAll()).thenReturn(List.of());

        ResponseEntity<?> res = authController.login(
                new AuthController.LoginRequest("noexiste@acuachile.cl", "123456")
        );
        assertEquals(HttpStatus.UNAUTHORIZED, res.getStatusCode());
    }

    @Test
    void loginPasswordIncorrectaRetornaUnauthorized() {
        Usuario usuario = crearUsuario(1L, "Camila Soto", "camila.soto@acuachile.cl",
                "analista_reclutamiento", "$2a$10$hash", true);
        when(usuarioRepository.findAll()).thenReturn(List.of(usuario));
        when(passwordEncoder.matches("mala", "$2a$10$hash")).thenReturn(false);

        ResponseEntity<?> res = authController.login(
                new AuthController.LoginRequest("camila.soto@acuachile.cl", "mala")
        );
        assertEquals(HttpStatus.UNAUTHORIZED, res.getStatusCode());
    }

    @Test
    @SuppressWarnings("unchecked")
    void loginCredencialesValidasRetornaTokenYUsuario() {
        Usuario usuario = crearUsuario(1L, "Camila Soto", "camila.soto@acuachile.cl",
                "analista_reclutamiento", "$2a$10$hash", true);
        when(usuarioRepository.findAll()).thenReturn(List.of(usuario));
        when(passwordEncoder.matches("123456", "$2a$10$hash")).thenReturn(true);

        ResponseEntity<?> res = authController.login(
                new AuthController.LoginRequest("  CAMILA.SOTO@ACUACHILE.CL ", "123456")
        );

        assertEquals(HttpStatus.OK, res.getStatusCode());
        Map<String, Object> body = (Map<String, Object>) res.getBody();
        assertNotNull(body);
        assertEquals("jwt-mock-token", body.get("token"));
        Map<String, Object> userMap = (Map<String, Object>) body.get("usuario");
        assertEquals("ANALISTA_RECLUTAMIENTO", userMap.get("rol"));
    }

    @Test
    void loginEntraIdSinCorreoRetornaBadRequest() {
        ResponseEntity<?> res = authController.loginEntraId(
                new AuthController.EntraIdLoginRequest("  ", "Ana", "JEFATURA")
        );
        assertEquals(HttpStatus.BAD_REQUEST, res.getStatusCode());
    }

    @Test
    void loginEntraIdDominioInvalidoRetornaForbidden() {
        ResponseEntity<?> res = authController.loginEntraId(
                new AuthController.EntraIdLoginRequest("persona@otraempresa.cl", "Ana", "JEFATURA")
        );
        assertEquals(HttpStatus.FORBIDDEN, res.getStatusCode());
    }

    @Test
    @SuppressWarnings("unchecked")
    void loginEntraIdUsuarioNuevoUsaValoresPorDefecto() {
        when(usuarioRepository.findAll()).thenReturn(List.of());

        ResponseEntity<?> res = authController.loginEntraId(
                new AuthController.EntraIdLoginRequest("nuevo@acuachile.cl", null, null)
        );

        assertEquals(HttpStatus.OK, res.getStatusCode());
        Map<String, Object> body = (Map<String, Object>) res.getBody();
        assertNotNull(body);
        assertEquals("MICROSOFT_ENTRA_ID_SIMULADO", body.get("proveedor"));
        Map<String, Object> userMap = (Map<String, Object>) body.get("usuario");
        assertEquals(0L, userMap.get("id"));
        assertEquals("Usuario Entra ID", userMap.get("nombre"));
        assertEquals("JEFATURA", userMap.get("rol"));
    }

    @Test
    void loginEntraIdUsuarioInactivoRetornaForbidden() {
        Usuario inactivo = crearUsuario(5L, "Pedro Inactivo", "pedro@acuachile.cl",
                "JEFATURA", null, false);
        when(usuarioRepository.findAll()).thenReturn(List.of(inactivo));

        ResponseEntity<?> res = authController.loginEntraId(
                new AuthController.EntraIdLoginRequest("pedro@acuachile.cl", null, null)
        );
        assertEquals(HttpStatus.FORBIDDEN, res.getStatusCode());
    }
}
