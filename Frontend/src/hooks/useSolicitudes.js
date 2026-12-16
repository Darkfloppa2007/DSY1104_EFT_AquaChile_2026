import { useCallback, useEffect, useState } from "react";
import { solicitudesApi } from "../services/api";

export function normalizarSolicitud(item) {
  const postulacion = item?.postulacion || {};
  const postulante = postulacion?.postulante || {};
  const oferta = postulacion?.oferta || {};
  const responsable = item?.responsable || {};

  return {
    id: item.id,
    postulacionId: postulacion.id ?? item.postulacionId ?? null,
    postulanteId: postulante.id ?? item.postulanteId ?? null,
    candidato:
      postulante.nombreCompleto ||
      item.candidato ||
      item.nombreCandidato ||
      "Candidato sin nombre",
    cargo:
      oferta.cargo ||
      item.cargo ||
      "Cargo no especificado",
    familiaCargo:
      oferta.familiaCargo ||
      item.familiaCargo ||
      "",
    ubicacion:
      oferta.ubicacion ||
      item.ubicacion ||
      "",
    unidad:
      oferta.unidad ||
      item.unidad ||
      "",
    responsable:
      responsable.nombre ||
      item.responsableNombre ||
      "Camila Soto",
    estado: item.estado || "Pendiente",
    resultadoCategoria: item.resultadoCategoria || "Pendiente",
    observaciones: item.observaciones || "",
    fechaSolicitud: item.fechaSolicitud || "",
    raw: item
  };
}

export function useSolicitudes() {
  const [solicitudes, setSolicitudes] = useState([]);
  const [loading, setLoading] = useState(true);
  const [error, setError] = useState("");

  const cargarSolicitudes = useCallback(async () => {
    setLoading(true);
    setError("");
    try {
      const data = await solicitudesApi.listar();
      const lista = Array.isArray(data) ? data.map(normalizarSolicitud) : [];
      setSolicitudes(lista);
    } catch (err) {
      setError(err.message || "No se pudieron cargar las solicitudes.");
      setSolicitudes([]);
    } finally {
      setLoading(false);
    }
  }, []);

  useEffect(() => {
    cargarSolicitudes();
  }, [cargarSolicitudes]);

  return { solicitudes, loading, error, cargarSolicitudes };
}