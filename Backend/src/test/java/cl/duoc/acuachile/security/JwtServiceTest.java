package cl.duoc.acuachile.security;

import io.jsonwebtoken.Claims;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import cl.duoc.acuachile.security.JwtService;

import static org.junit.jupiter.api.Assertions.*;

class JwtServiceTest {

    private static final String SECRET = "ClaveSecretaSuperSeguraAquaChileDuocUC2026!123456";
    private JwtService jwtService;

    @BeforeEach
    void setUp() {
        jwtService = new JwtService(SECRET, 3_600_000L);
    }

    @Test
    void generateTokenYExtraerClaimsYUsername() {
        String token = jwtService.generateToken("camila.soto@acuachile.cl", "ANALISTA_RECLUTAMIENTO");

        assertNotNull(token);
        assertFalse(token.isBlank());
        assertEquals("camila.soto@acuachile.cl", jwtService.extractUsername(token));

        Claims claims = jwtService.extractAllClaims(token);
        assertEquals("camila.soto@acuachile.cl", claims.getSubject());
        assertEquals("ANALISTA_RECLUTAMIENTO", claims.get("rol", String.class));
        assertTrue(jwtService.isTokenValid(token));
    }

    @Test
    void isTokenValidRetornaFalseSiTokenEstaExpirado() {
        JwtService servicioExpirado = new JwtService(SECRET, -10_000L);
        String tokenExpirado = servicioExpirado.generateToken("jefe@acuachile.cl", "JEFATURA");

        assertFalse(jwtService.isTokenValid(tokenExpirado));
    }

    @Test
    void isTokenValidRetornaFalseAnteTokenMalformedOConOtraFirma() {
        assertFalse(jwtService.isTokenValid("token.invalido.aqui"));

        JwtService otroServicio = new JwtService(
                "OtraClaveDistintaSuperSeguraAquaChileDuocUC2026!654321",
                3_600_000L
        );
        String tokenOtraFirma = otroServicio.generateToken("eval@acuachile.cl", "EVALUADOR");

        assertFalse(jwtService.isTokenValid(tokenOtraFirma));
    }
}