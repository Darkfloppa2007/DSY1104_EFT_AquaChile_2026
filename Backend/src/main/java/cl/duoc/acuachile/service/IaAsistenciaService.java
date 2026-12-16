package cl.duoc.acuachile.service;

import cl.duoc.acuachile.entity.OfertaLaboral;
import cl.duoc.acuachile.entity.Postulacion;
import cl.duoc.acuachile.entity.Postulante;
import cl.duoc.acuachile.repository.PostulacionRepository;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.*;

@Service
@Transactional(readOnly = true)
public class IaAsistenciaService {

    private final PostulacionRepository postulacionRepository;

    public IaAsistenciaService(PostulacionRepository postulacionRepository) {
        this.postulacionRepository = postulacionRepository;
    }

    public Map<String, Object> analizarPostulacion(Long postulacionId) {
        Postulacion postulacion = postulacionRepository.findById(postulacionId)
                .orElseThrow(() -> new NoSuchElementException("Postulación no encontrada con id: " + postulacionId));

        Postulante postulante = postulacion.getPostulante();
        OfertaLaboral oferta = postulacion.getOferta();

        String cargo = oferta != null && oferta.getCargo() != null ? oferta.getCargo() : "Cargo no especificado";
        String familia = oferta != null && oferta.getFamiliaCargo() != null ? oferta.getFamiliaCargo() : "General";
        String requisitos = oferta != null && oferta.getRequisitos() != null ? oferta.getRequisitos() : "";
        String funciones = oferta != null && oferta.getFunciones() != null ? oferta.getFunciones() : "";
        String origen = postulante != null && postulante.getOrigen() != null ? postulante.getOrigen() : "EXTERNA";

        int puntaje = 65;
        if (oferta != null && oferta.getRequisitos() != null && !oferta.getRequisitos().isBlank()) {
            puntaje += 10;
        }
        if ("INTERNA".equalsIgnoreCase(origen)) {
            puntaje += 5;
        }
        puntaje = Math.min(puntaje, 90);

        String nivel = puntaje >= 80 ? "ALTA" : puntaje >= 60 ? "MEDIA" : "BAJA";

        String resumen = String.format(
                "Postulación de origen %s asociada al cargo '%s' (%s), estado actual '%s' (fecha %s). " +
                "CV respaldado en carpeta '%s'.",
                origen,
                cargo,
                familia,
                postulacion.getEstadoPostulacion(),
                postulacion.getFechaPostulacion(),
                postulante != null && postulante.getCvCarpetaId() != null ? postulante.getCvCarpetaId() : "no informado"
        );

        List<String> preguntas = List.of(
                "Cuéntame sobre tu experiencia más cercana a las funciones de " + cargo + " y qué desafíos resolviste.",
                "¿Cómo priorizas seguridad, continuidad operacional y trabajo en equipo bajo presión en entornos de " + familia + "?",
                "Revisa tu trayectoria frente a estos requisitos del cargo: " + (requisitos.isBlank() ? "criterios generales del rol" : requisitos) + ". ¿Dónde ves tu mayor fortaleza y dónde un punto a reforzar?"
        );

        List<String> criterios = List.of(
                "Alineación declarada con el cargo (" + cargo + ") y categoría/familia (" + familia + ")",
                "Disponibilidad de antecedentes y archivo de CV asociado a la postulación",
                "Pertinencia de funciones y requisitos registrados en la oferta laboral"
        );

        Map<String, Object> respuesta = new LinkedHashMap<>();
        respuesta.put("postulacionId", postulacion.getId());
        respuesta.put("cargo", cargo);
        respuesta.put("familiaCargo", familia);
        respuesta.put("puntuacionOrientativa", puntaje);
        respuesta.put("nivelAdecuacionOrientativo", nivel);
        respuesta.put("resumenAntecedentes", resumen);
        respuesta.put("preguntasSugeridas", preguntas);
        respuesta.put("criteriosUtilizados", criterios);
        respuesta.put("funcionesReferencia", funciones);
        respuesta.put("limitaciones",
                "Puntuación y sugerencias orientativas basadas únicamente en metadatos de la postulación y requisitos de la oferta; no reemplazan entrevista ni evaluación psicolaboral.");
        respuesta.put("revisionHumanaObligatoria", true);
        respuesta.put("avisoRevisionHumana",
                "Revisión humana obligatoria: este apoyo no realiza decisiones automáticas de contratación ni descarte.");

        return respuesta;
    }
}
