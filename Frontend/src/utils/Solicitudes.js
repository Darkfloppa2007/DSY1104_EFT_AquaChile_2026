export function validarSolicitud(Candidato, Cargo) {
  return String(Candidato ?? "").trim() !== "" && String(Cargo ?? "").trim() !== "";
}

export function filtrarSolicitudes(solicitudes, busqueda = "", estado = "Todos") {
  const termino = String(busqueda ?? "").trim().toLowerCase();
  return solicitudes.filter((solicitud) => {
    const candidato = String(solicitud.candidato ?? "").toLowerCase();
    const nombreOk = candidato.includes(termino);
    const estadoOk = estado === "Todos" || solicitud.estado === estado;
    return nombreOk && estadoOk;
  });
}

export function avanzarEstado(estado) {
  const estados = {
    Pendiente: "En proceso",
    "En proceso": "Finalizada",
    Finalizada: "Finalizada",
  };
  return estados[estado];
}