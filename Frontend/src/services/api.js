import { clearSession, getToken } from "./auth";

const BASE_URL = import.meta.env.VITE_API_URL || "http://localhost:8080/api";

async function request(endpoint, options = {}) {
  const token = getToken();
  const isFormData = options.body instanceof FormData;

  const headers = {
    ...(isFormData ? {} : { "Content-Type": "application/json" }),
    ...(token ? { Authorization: `Bearer ${token}` } : {}),
    ...(options.headers || {})
  };

  const response = await fetch(`${BASE_URL}${endpoint}`, {
    ...options,
    headers
  });

  if (response.status === 401 && endpoint !== "/auth/login") {
    clearSession();
  }

  if (response.status === 204) {
    return null;
  }

  const data = await response.json().catch(() => null);

  if (!response.ok) {
    const mensaje =
      data?.message ||
      (data?.fields ? Object.values(data.fields).join(" · ") : null) ||
      `Error HTTP ${response.status}`;
    throw new Error(mensaje);
  }

  return data;
}

async function requestBlob(endpoint, options = {}) {
  const token = getToken();
  const headers = {
    ...(token ? { Authorization: `Bearer ${token}` } : {}),
    ...(options.headers || {})
  };

  const response = await fetch(`${BASE_URL}${endpoint}`, {
    ...options,
    headers
  });

  if (response.status === 401 && endpoint !== "/auth/login") {
    clearSession();
  }

  if (!response.ok) {
    throw new Error(`No se pudo obtener el CV (HTTP ${response.status})`);
  }

  return response.blob();
}

export const iaApi = {
  analizarPostulacion: (postulacionId) =>
    request(`/ia/postulaciones/${postulacionId}/analisis`)
};

export const authApi = {
  login: (correo, password) =>
    request("/auth/login", {
      method: "POST",
      body: JSON.stringify({ correo, password })
    }),
  loginEntraId: ({ correo, nombre = "", rol = "JEFATURA" }) =>
    request("/auth/entra-id/login", {
      method: "POST",
      body: JSON.stringify({ correo, nombre, rol })
    })
};

export const ofertasApi = {
  listarTodas: () => request("/ofertas"),
  listarPublicas: (familiaCargo = "") => {
    const query = familiaCargo ? `?familiaCargo=${encodeURIComponent(familiaCargo)}` : "";
    return request(`/ofertas/publicas${query}`);
  },
  obtenerPorId: (id) => request(`/ofertas/${id}`),
  crear: (oferta) =>
    request("/ofertas", {
      method: "POST",
      body: JSON.stringify(oferta)
    }),
  actualizar: (id, oferta) =>
    request(`/ofertas/${id}`, {
      method: "PUT",
      body: JSON.stringify(oferta)
    }),
  cambiarEstado: (id, estadoOferta) =>
    request(`/ofertas/${id}/estado`, {
      method: "PATCH",
      body: JSON.stringify({ estadoOferta })
    }),
  eliminar: (id) =>
    request(`/ofertas/${id}`, {
      method: "DELETE"
    })
};

export const postulacionesApi = {
  listarTodas: () => request("/postulaciones"),
  obtenerPorId: (id) => request(`/postulaciones/${id}`),
  subirInformePsicolaboral: (postulacionId, archivo) => {
    const formData = new FormData();
    formData.append("archivo", archivo);
    return request(`/postulaciones/${postulacionId}/informe-psicolaboral`, {
      method: "POST",
      body: formData
    });
  },
  descargarInformeBlob: (postulacionId) =>
    requestBlob(`/postulaciones/${postulacionId}/informe-psicolaboral`),
  subirTranscripcion: (postulacionId, archivo, autorizada) => {
    const formData = new FormData();
    formData.append("archivo", archivo);
    formData.append("autorizada", String(Boolean(autorizada)));
    return request(`/postulaciones/${postulacionId}/transcripcion`, {
      method: "POST",
      body: formData
    });
  },
  descargarTranscripcionBlob: (postulacionId) =>
    requestBlob(`/postulaciones/${postulacionId}/transcripcion`),
  crearConCv: ({ ofertaId, nombreCompleto, origen, correo, telefono, archivoCv }) => {
    const formData = new FormData();
    formData.append("ofertaId", ofertaId);
    formData.append("nombreCompleto", nombreCompleto);
    formData.append("origen", origen || "EXTERNA");
    formData.append("correo", correo);
    formData.append("telefono", telefono);
    formData.append("cv", archivoCv);

    return request("/postulaciones", {
      method: "POST",
      body: formData
    });
  },
  actualizarEstado: (id, estadoPostulacion) =>
    request(`/postulaciones/${id}/estado`, {
      method: "PATCH",
      body: JSON.stringify({ estadoPostulacion })
    }),
  urlDescargaCv: (postulanteId) => `${BASE_URL}/postulaciones/postulantes/${postulanteId}/cv`,
  descargarCvBlob: (postulanteId) =>
    requestBlob(`/postulaciones/postulantes/${postulanteId}/cv`)
};

export const solicitudesApi = {
  listar: (estado = "") => {
    const query =
      estado && estado !== "Todos" ? `?estado=${encodeURIComponent(estado)}` : "";
    return request(`/solicitudes${query}`);
  },
  obtenerPorId: (id) => request(`/solicitudes/${id}`),
  crear: ({ postulacionId, responsableId, observaciones = "" }) =>
    request("/solicitudes", {
      method: "POST",
      body: JSON.stringify({ postulacionId, responsableId, observaciones })
    }),
  avanzarEstado: (id, payload = {}) =>
    request(`/solicitudes/${id}/avanzar`, {
      method: "PATCH",
      body: JSON.stringify(payload)
    }),
  eliminar: (id) =>
    request(`/solicitudes/${id}`, {
      method: "DELETE"
    })
};

export const agendaApi = {
  obtener: (solicitudId) => request(`/solicitudes/${solicitudId}/agenda`),
  agendar: (solicitudId, fechaHoraInicio, duracionMinutos = 45) =>
    request(`/solicitudes/${solicitudId}/agenda`, {
      method: "POST",
      body: JSON.stringify({ fechaHoraInicio, duracionMinutos }),
    }),
  reprogramar: (solicitudId, fechaHoraInicio, duracionMinutos = 45) =>
    request(`/solicitudes/${solicitudId}/agenda/reprogramar`, {
      method: "PUT",
      body: JSON.stringify({ fechaHoraInicio, duracionMinutos }),
    }),
};

