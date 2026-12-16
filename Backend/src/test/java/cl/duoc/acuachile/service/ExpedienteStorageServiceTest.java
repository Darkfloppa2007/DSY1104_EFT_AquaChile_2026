package cl.duoc.acuachile.service;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;
import org.springframework.core.io.Resource;
import org.springframework.mock.web.MockMultipartFile;

import java.io.InputStream;
import java.nio.file.Path;

import static org.junit.jupiter.api.Assertions.*;

class ExpedienteStorageServiceTest {

    @TempDir
    Path tempDir;

    private ExpedienteStorageService service;

    @BeforeEach
    void setUp() {
        service = new ExpedienteStorageService(tempDir.toString());
    }

    @Test
    void crearCarpetaExpedienteNormalizaNombreYUsaFallbackSiEsVacio() throws Exception {
        String carpeta = service.crearCarpetaExpediente("María José Ñúñez", 12L);
        assertTrue(carpeta.startsWith("maria_jose_nunez_POST12_"));
        assertTrue(tempDir.resolve(carpeta).toFile().isDirectory());

        String carpetaFallback = service.crearCarpetaExpediente("   ", 13L);
        assertTrue(carpetaFallback.startsWith("postulante_POST13_"));
    }

    @Test
    void guardarDocumentoValidaArchivoVacioYExtension() throws Exception {
        String carpeta = service.crearCarpetaExpediente("Carlos Soto", 5L);

        MockMultipartFile vacio = new MockMultipartFile("doc", "doc.pdf", "application/pdf", new byte[0]);
        assertThrows(IllegalArgumentException.class, () -> service.guardarDocumento(carpeta, "cv", vacio));

        MockMultipartFile invalido = new MockMultipartFile("doc", "script.sh", "text/plain", "echo hi".getBytes());
        assertThrows(IllegalArgumentException.class, () -> service.guardarDocumento(carpeta, "cv", invalido));
    }

    @Test
    void guardarDocumentoYCargarRecursoFuncionanCorrectamente() throws Exception {
        String carpeta = service.crearCarpetaExpediente("Lucía Vargas", 8L);
        MockMultipartFile archivo = new MockMultipartFile(
                "archivo", "informe.pdf", "application/pdf", "contenido-informe".getBytes()
        );

        String rutaGuardada = service.guardarDocumento(carpeta, "informe", archivo);
        assertTrue(rutaGuardada.contains("informe_"));
        assertTrue(rutaGuardada.endsWith(".pdf"));

        Resource recurso = service.cargarRecurso(rutaGuardada);
        assertTrue(recurso.exists());
        assertTrue(recurso.isReadable());
        try (InputStream is = recurso.getInputStream()) {
            assertEquals("contenido-informe", new String(is.readAllBytes()));
        }
    }

    @Test
    void cargarRecursoValidaRutaVaciaFueraDeRaizYInexistente() {
        assertThrows(IllegalArgumentException.class, () -> service.cargarRecurso(""));
        assertThrows(SecurityException.class, () -> service.cargarRecurso(tempDir.resolve("../fuera.pdf").toString()));
        assertThrows(IllegalArgumentException.class,
                () -> service.cargarRecurso(tempDir.resolve("no_existe.pdf").toString()));
    }
}