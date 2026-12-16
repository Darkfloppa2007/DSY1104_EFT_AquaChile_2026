package cl.duoc.acuachile.service;

import cl.duoc.acuachile.entity.OfertaLaboral;
import cl.duoc.acuachile.repository.OfertaLaboralRepository;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.time.LocalDate;
import java.util.List;
import java.util.NoSuchElementException;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class OfertaLaboralServiceTest {

    @Mock
    private OfertaLaboralRepository ofertaRepository;

    private OfertaLaboralService service;

    @BeforeEach
    void setUp() {
        service = new OfertaLaboralService(ofertaRepository);
    }

    @Test
    void listarYObtenerPorIdFuncionanYValidanExistencia() {
        OfertaLaboral o1 = new OfertaLaboral();
        o1.setId(1L);
        when(ofertaRepository.findAll()).thenReturn(List.of(o1));
        when(ofertaRepository.findByEstadoOferta("PUBLICADA")).thenReturn(List.of(o1));
        when(ofertaRepository.findByEstadoOfertaAndFamiliaCargo("PUBLICADA", "Operaciones"))
                .thenReturn(List.of(o1));
        when(ofertaRepository.findById(1L)).thenReturn(Optional.of(o1));
        when(ofertaRepository.findById(99L)).thenReturn(Optional.empty());

        assertEquals(1, service.listarTodas().size());
        assertEquals(1, service.listarPublicadas(null).size());
        assertEquals(1, service.listarPublicadas("  Operaciones  ").size());
        assertSame(o1, service.obtenerPorId(1L));
        assertThrows(NoSuchElementException.class, () -> service.obtenerPorId(99L));
    }

    @Test
    void crearValidaCuposYAsignaValoresPorDefecto() {
        OfertaLaboral sinCupos = new OfertaLaboral();
        sinCupos.setCupos(0);
        assertThrows(IllegalArgumentException.class, () -> service.crear(sinCupos));

        OfertaLaboral nueva = new OfertaLaboral();
        nueva.setCargo("Operador de Planta");
        nueva.setCupos(2);
        when(ofertaRepository.save(any(OfertaLaboral.class))).thenAnswer(inv -> inv.getArgument(0));

        OfertaLaboral guardada = service.crear(nueva);
        assertEquals("BORRADOR", guardada.getEstadoOferta());
        assertEquals(LocalDate.now(), guardada.getFechaPublicacion());
    }

    @Test
    void datosActualizadosCambiarEstadoYEliminarFuncionanCorrectamente() {
        OfertaLaboral actual = new OfertaLaboral();
        actual.setId(5L);
        actual.setCargo("Cargo Antiguo");
        actual.setCupos(1);
        actual.setEstadoOferta("BORRADOR");

        OfertaLaboral cambios = new OfertaLaboral();
        cambios.setCargo("Jefe de Producción");
        cambios.setFamiliaCargo("Producción");
        cambios.setUbicacion("Puerto Montt");
        cambios.setUnidad("Planta Proceso");
        cambios.setModalidad("Presencial");
        cambios.setCupos(3);
        cambios.setRangoSalarial("1.500.000 - 1.800.000");
        cambios.setDescripcion("Descripción");
        cambios.setFunciones("Funciones");
        cambios.setRequisitos("Requisitos");
        cambios.setBeneficios("Beneficios");

        when(ofertaRepository.findById(5L)).thenReturn(Optional.of(actual));
        when(ofertaRepository.save(any(OfertaLaboral.class))).thenAnswer(inv -> inv.getArgument(0));

        OfertaLaboral editada = service.datosActualizados(5L, cambios);
        assertEquals("Jefe de Producción", editada.getCargo());
        assertEquals("Puerto Montt", editada.getUbicacion());
        assertEquals(3, editada.getCupos());

        assertThrows(IllegalArgumentException.class,
                () -> service.cambiarEstadoPublicacion(5L, "INVALIDO"));

        OfertaLaboral publicada = service.cambiarEstadoPublicacion(5L, "PUBLICADA");
        assertEquals("PUBLICADA", publicada.getEstadoOferta());
        assertEquals(LocalDate.now(), publicada.getFechaPublicacion());

        service.eliminar(5L);
        verify(ofertaRepository).delete(actual);
    }
}