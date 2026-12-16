package cl.duoc.acuachile.service;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;
import org.springframework.core.io.Resource;
import org.springframework.mock.web.MockMultipartFile;

import java.io.InputStream;
import java.nio.file.Path;
import java.util.NoSuchElementException;

import static org.junit.jupiter.api.Assertions.*;

class CvStorageServiceTest {

    @TempDir
    Path tempDir;

    private CvStorageService service;

    @BeforeEach
    void setUp() {
        service = new CvStorageService(tempDir.toString());
    }

    @Test
    void guardarCvValidaArchivoVacioYExtension() {
        MockMultipartFile vacio = new MockMultipartFile("cv", "cv.pdf", "application/pdf", new byte[0]);
        assertThrows(IllegalArgumentException.class, () -> service.guardarCv("Ana", vacio));

        MockMultipartFile exe = new MockMultipartFile("cv", "virus.exe", "application/octet-stream", "x".getBytes());
        assertThrows(IllegalArgumentException.class, () -> service.guardarCv("Ana", exe));
    }

    @Test
    void guardarCvYEnCarpetaExistenteCreanArchivoYCarganRecurso() throws Exception {
        MockMultipartFile cv = new MockMultipartFile(
                "cv", "Curriculum Ana.pdf", "application/pdf", "contenido-pdf".getBytes()
        );

        CvStorageService.ResultadoAlmacenamiento resCv = service.guardarCv("José Núñez", cv);
        assertTrue(resCv.carpetaIdentificador().startsWith("jose_nunez_"));
        assertEquals("Curriculum Ana.pdf", resCv.nombreOriginal());

        Resource recurso = service.cargarComoRecurso(resCv.rutaArchivo());
        assertTrue(recurso.exists());
        try (InputStream is = recurso.getInputStream()) {
            assertEquals("contenido-pdf", new String(is.readAllBytes()));
        }

        MockMultipartFile informe = new MockMultipartFile(
                "archivo", "informe.pdf", "application/pdf", "informe-ok".getBytes()
        );
        CvStorageService.ResultadoAlmacenamiento resInf = service.guardarEnCarpetaExistente(
                resCv.carpetaIdentificador(), "José Núñez", "informe_psicolaboral", informe
        );
        assertEquals(resCv.carpetaIdentificador(), resInf.carpetaIdentificador());

        Resource recursoInforme = service.cargarComoRecurso(resInf.rutaArchivo());
        assertTrue(recursoInforme.exists());
        try (InputStream isInforme = recursoInforme.getInputStream()) {
            assertEquals("informe-ok", new String(isInforme.readAllBytes()));
        }
    }

    @Test
    void cargarComoRecursoValidaRutaVaciaYInexistente() {
        assertThrows(NoSuchElementException.class, () -> service.cargarComoRecurso(""));
        assertThrows(NoSuchElementException.class,
                () -> service.cargarComoRecurso(tempDir.resolve("no_existe.pdf").toString()));
    }
}