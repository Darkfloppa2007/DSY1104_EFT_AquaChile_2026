package cl.duoc.acuachile.service;

import cl.duoc.acuachile.entity.OfertaLaboral;
import cl.duoc.acuachile.entity.Postulacion;
import cl.duoc.acuachile.entity.Postulante;
import cl.duoc.acuachile.repository.PostulacionRepository;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.time.LocalDate;
import java.util.List;
import java.util.Map;
import java.util.NoSuchElementException;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class IaAsistenciaServiceTest {

    @Mock
    private PostulacionRepository postulacionRepository;

    private IaAsistenciaService service;

    @BeforeEach
    void setUp() {
        service = new IaAsistenciaService(postulacionRepository);
    }

    @Test
    void analizarPostulacionLanzaExcepcionSiNoExiste() {
        when(postulacionRepository.findById(99L)).thenReturn(Optional.empty());

        assertThrows(NoSuchElementException.class, () -> service.analizarPostulacion(99L));
    }

    @Test
    void analizarPostulacionCalculaPuntajeAltoConRequisitosEInterna() {
        OfertaLaboral oferta = new OfertaLaboral();
        oferta.setCargo("Jefe de Turno");
        oferta.setFamiliaCargo("Operaciones");
        oferta.setRequisitos("Experiencia en plantas y liderar equipos");
        oferta.setFunciones("Coordinar línea de proceso");

        Postulante postulante = new Postulante();
        postulante.setOrigen("INTERNA");
        postulante.setCvCarpetaId("carpeta_post_1");

        Postulacion postulacion = new Postulacion();
        postulacion.setId(1L);
        postulacion.setOferta(oferta);
        postulacion.setPostulante(postulante);
        postulacion.setEstadoPostulacion("RECIBIDA");
        postulacion.setFechaPostulacion(LocalDate.of(2026, 12, 16));

        when(postulacionRepository.findById(1L)).thenReturn(Optional.of(postulacion));

        Map<String, Object> res = service.analizarPostulacion(1L);

        assertEquals(1L, res.get("postulacionId"));
        assertEquals("Jefe de Turno", res.get("cargo"));
        assertEquals("Operaciones", res.get("familiaCargo"));
        assertEquals(80, res.get("puntuacionOrientativa"));
        assertEquals("ALTA", res.get("nivelAdecuacionOrientativo"));
        assertEquals("Coordinar línea de proceso", res.get("funcionesReferencia"));
        assertEquals(true, res.get("revisionHumanaObligatoria"));
        assertTrue(res.get("resumenAntecedentes").toString().contains("carpeta_post_1"));
        assertEquals(3, ((List<?>) res.get("preguntasSugeridas")).size());
        assertEquals(3, ((List<?>) res.get("criteriosUtilizados")).size());
    }

    @Test
    void analizarPostulacionUsaValoresPorDefectoCuandoHayCamposNulos() {
        Postulacion postulacion = new Postulacion();
        postulacion.setId(2L);
        postulacion.setEstadoPostulacion("EN_REVISION");
        postulacion.setFechaPostulacion(LocalDate.of(2026, 12, 15));

        when(postulacionRepository.findById(2L)).thenReturn(Optional.of(postulacion));

        Map<String, Object> res = service.analizarPostulacion(2L);

        assertEquals("Cargo no especificado", res.get("cargo"));
        assertEquals("General", res.get("familiaCargo"));
        assertEquals(65, res.get("puntuacionOrientativa"));
        assertEquals("MEDIA", res.get("nivelAdecuacionOrientativo"));
        assertEquals("", res.get("funcionesReferencia"));
        assertTrue(res.get("resumenAntecedentes").toString().contains("no informado"));
    }
}