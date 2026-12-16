import { useEffect, useState } from "react";
import { iaApi, ofertasApi, postulacionesApi, solicitudesApi } from "../services/api";
import { FAMILIAS_CARGO } from "../data/acuachileData";
import AgendaMeetBlock from "../components/AgendaMeetBlock";

const CARGOS_EXCEL_BASE = [
  { id: "excel-1", cargo: "Líder Desarrollo Producción", familiaCargo: "Profesional A" },
  { id: "excel-2", cargo: "Analista de Sistemas", familiaCargo: "Profesional B C" },
  { id: "excel-3", cargo: "Coordinador servicios generales", familiaCargo: "Profesional B C" },
  { id: "excel-4", cargo: "Gruero", familiaCargo: "Operario Calificado" },
  { id: "excel-5", cargo: "Asistente Bodega Planta", familiaCargo: "Técnico B C" },
  { id: "excel-6", cargo: "Operador Sala Control", familiaCargo: "Técnico B C" },
  { id: "excel-7", cargo: "Tecnico Mantencion Senior", familiaCargo: "Técnico A" },
  { id: "excel-8", cargo: "Supervisor Planta", familiaCargo: "Supervisor B" },
  { id: "excel-9", cargo: "Jefe Area Piscicultura", familiaCargo: "Jefatura" },
  { id: "excel-10", cargo: "Monitor Producción", familiaCargo: "Técnico B C" },
  { id: "excel-11", cargo: "Jefe de SSO", familiaCargo: "Jefatura" }
];

const BADGE_ESTADO = {
  Pendiente: "bg-warning-subtle text-warning-emphasis border border-warning-subtle",
  "En proceso": "bg-primary-subtle text-primary-emphasis border border-primary-subtle",
  Finalizada: "bg-success-subtle text-success-emphasis border border-success-subtle"
};

const BADGE_RESULTADO = {
  Recomendado: "bg-success-subtle text-success-emphasis",
  "Recomendado con observaciones": "bg-warning-subtle text-warning-emphasis",
  "No recomendado": "bg-danger-subtle text-danger-emphasis",
  "En evaluación": "bg-primary-subtle text-primary-emphasis",
  Pendiente: "bg-secondary-subtle text-secondary-emphasis"
};

function SolicitudesPage() {
  const [solicitudes, setSolicitudes] = useState([]);
  const [postulaciones, setPostulaciones] = useState([]);
  const [ofertas, setOfertas] = useState([]);
  const [cargando, setCargando] = useState(true);
  const [error, setError] = useState("");
  const [mensajeOk, setMensajeOk] = useState("");

  const [modoNuevoCandidato, setModoNuevoCandidato] = useState(true);
  const [nombreCandidato, setNombreCandidato] = useState("");
  const [correoCandidato, setCorreoCandidato] = useState("");
  const [telefonoCandidato, setTelefonoCandidato] = useState("+56 9 ");
  const [ofertaIdSeleccionada, setOfertaIdSeleccionada] = useState("");

  const [postulacionId, setPostulacionId] = useState("");
  const [responsableId, setResponsableId] = useState("1");
  const [observaciones, setObservaciones] = useState("");

  const [busqueda, setBusqueda] = useState("");
  const [estadoFiltro, setEstadoFiltro] = useState("Todos");
  const [familiaFiltro, setFamiliaFiltro] = useState("Todas");

  const [autorizacionTranscripcion, setAutorizacionTranscripcion] = useState(false);
  const [subiendoDocumento, setSubiendoDocumento] = useState(false);
  const [mensajeExpediente, setMensajeExpediente] = useState("");
  const [errorExpediente, setErrorExpediente] = useState("");

  const [solicitudFicha, setSolicitudFicha] = useState(null);
  const [pidiendoConfirmacion, setPidiendoConfirmacion] = useState(false);
  const [textoConfirmacion, setTextoConfirmacion] = useState("");
  const [eliminando, setEliminando] = useState(false);

  const [analisisIa, setAnalisisIa] = useState(null);
  const [cargandoIa, setCargandoIa] = useState(false);
  const [errorIa, setErrorIa] = useState("");

  const postulacionIdFicha =
    solicitudFicha?.postulacion?.id ?? solicitudFicha?.postulacionId ?? null;

  const handleGenerarApoyoIa = async () => {
    if (!postulacionIdFicha) {
      setErrorIa(
        "Esta solicitud no tiene una postulación asociada para generar el apoyo orientativo de IA."
      );
      return;
    }

    setCargandoIa(true);
    setErrorIa("");
    try {
      const data = await iaApi.analizarPostulacion(postulacionIdFicha);
      setAnalisisIa(data);
    } catch (err) {
      setErrorIa(
        err.message || "No se pudo obtener el análisis orientativo de IA."
      );
    } finally {
      setCargandoIa(false);
    }
  };

  const descargarArchivoBlob = async (fetcher, nombrePorDefecto) => {
    setErrorExpediente("");
    setMensajeExpediente("");
    try {
      const blob = await fetcher();
      const url = URL.createObjectURL(blob);
      const link = document.createElement("a");
      link.href = url;
      link.download = nombrePorDefecto;
      document.body.appendChild(link);
      link.click();
      link.remove();
      setTimeout(() => URL.revokeObjectURL(url), 1000);
    } catch (err) {
      setErrorExpediente(err.message || "No se pudo descargar el documento.");
    }
  };

  const handleSubirInforme = async (e) => {
    const archivo = e.target.files?.[0];
    e.target.value = "";
    if (!archivo || !postulacionIdFicha) return;

    setSubiendoDocumento(true);
    setErrorExpediente("");
    setMensajeExpediente("");
    try {
      const postulacionActualizada =
        await postulacionesApi.subirInformePsicolaboral(
          postulacionIdFicha,
          archivo
        );
      setSolicitudFicha((prev) =>
        prev ? { ...prev, postulacion: postulacionActualizada } : prev
      );
      setMensajeExpediente(
        `Informe psicolaboral "${archivo.name}" guardado en la carpeta privada.`
      );
      await cargarDatos();
    } catch (err) {
      setErrorExpediente(
        err.message || "No se pudo guardar el informe psicolaboral."
      );
    } finally {
      setSubiendoDocumento(false);
    }
  };

  const handleSubirTranscripcion = async (e) => {
    const archivo = e.target.files?.[0];
    e.target.value = "";
    if (!archivo || !postulacionIdFicha) return;

    if (!autorizacionTranscripcion) {
      setErrorExpediente(
        "Debes marcar la autorización explícita antes de almacenar o usar la transcripción de la entrevista."
      );
      return;
    }

    setSubiendoDocumento(true);
    setErrorExpediente("");
    setMensajeExpediente("");
    try {
      const postulacionActualizada = await postulacionesApi.subirTranscripcion(
          postulacionIdFicha,
          archivo,
          autorizacionTranscripcion
      );
      setSolicitudFicha((prev) =>
        prev ? { ...prev, postulacion: postulacionActualizada } : prev
      );
      setMensajeExpediente(
        `Transcripción/anotaciones "${archivo.name}" almacenada con autorización.`
      );
      await cargarDatos();
    } catch (err) {
      setErrorExpediente(
        err.message || "No se pudo guardar la transcripción."
      );
    } finally {
      setSubiendoDocumento(false);
    }
  };

  const opcionesCargo = (() => {
    const mapa = new Map();

    (ofertas || []).forEach((o) => {
      const nombre = (o.cargo || o.titulo || "").trim();
      if (nombre) {
        mapa.set(nombre.toLowerCase(), {
          value: String(o.id),
          label: `${nombre} — ${o.familiaCargo || ""}`
        });
      }
    });

    CARGOS_EXCEL_BASE.forEach((item) => {
      const clave = item.cargo.toLowerCase();
      if (!mapa.has(clave)) {
        mapa.set(clave, {
          value: `excel:${item.cargo}`,
          label: `${item.cargo} — ${item.familiaCargo}`
        });
      }
    });

    return Array.from(mapa.values());
  })();

  const cargarDatos = async () => {
    setCargando(true);
    setError("");
    try {
      const [dataSolicitudes, dataPostulaciones, dataOfertas] = await Promise.all([
        solicitudesApi.listar(),
        postulacionesApi.listarTodas(),
        ofertasApi.listarTodas()
      ]);

      const ofertasSeguras = dataOfertas || [];
      setSolicitudes(dataSolicitudes || []);
      setPostulaciones(dataPostulaciones || []);
      setOfertas(ofertasSeguras);

      if (dataPostulaciones?.length > 0 && !postulacionId) {
        setPostulacionId(String(dataPostulaciones[0].id));
      }

      if (!ofertaIdSeleccionada) {
        if (ofertasSeguras.length > 0) {
          setOfertaIdSeleccionada(String(ofertasSeguras[0].id));
        } else if (CARGOS_EXCEL_BASE.length > 0) {
          setOfertaIdSeleccionada(`excel:${CARGOS_EXCEL_BASE[0].cargo}`);
        }
      }
    } catch (err) {
      setError(err.message || "No se pudieron cargar los datos desde el backend.");
    } finally {
      setCargando(false);
    }
  };

  useEffect(() => {
    cargarDatos();
  }, []);

  const resolverOfertaIdParaEnvio = () => {
    if (!ofertaIdSeleccionada) return null;

    if (/^\d+$/.test(String(ofertaIdSeleccionada))) {
      return Number(ofertaIdSeleccionada);
    }

    if (String(ofertaIdSeleccionada).startsWith("excel:")) {
      const nombreCargo = String(ofertaIdSeleccionada).replace(/^excel:/, "").toLowerCase();
      const coincidencia = (ofertas || []).find(
        (o) => (o.cargo || o.titulo || "").trim().toLowerCase() === nombreCargo
      );
      if (coincidencia) {
        return Number(coincidencia.id);
      }
      return ofertas[0]?.id ? Number(ofertas[0].id) : null;
    }

    return null;
  };

  const handleCrearSolicitud = async (e) => {
    e.preventDefault();
    setError("");
    setMensajeOk("");

    if (!responsableId) {
      setError("Ingresa un ID de responsable válido.");
      return;
    }

    try {
      let postulacionIdFinal = postulacionId;

      if (modoNuevoCandidato) {
        if (!nombreCandidato.trim() || !ofertaIdSeleccionada) {
          setError("Escribe el nombre del candidato y selecciona un cargo.");
          return;
        }

        const ofertaIdEnvio = resolverOfertaIdParaEnvio();
        if (!ofertaIdEnvio) {
          setError(
            "No hay ofertas registradas en el backend para asociar la postulación. Agrega al menos una oferta en SeedDataConfig."
          );
          return;
        }

        const nombreLimpio = nombreCandidato.trim();
        const cvGenerado = new File(
          [`CV registrado desde gestión interna - ${nombreLimpio}`],
          `cv_${nombreLimpio.toLowerCase().replace(/\s+/g, "_")}.pdf`,
          { type: "application/pdf" }
        );

        const correoFinal =
          correoCandidato.trim() ||
          `${nombreLimpio.toLowerCase().replace(/[^a-z0-9]+/g, ".")}@postulante.cl`;

        const nuevaPostulacion = await postulacionesApi.crearConCv({
          ofertaId: ofertaIdEnvio,
          nombreCompleto: nombreLimpio,
          origen: "EXTERNA",
          correo: correoFinal,
          telefono: telefonoCandidato.trim() || "+56 9 0000 0000",
          archivoCv: cvGenerado
        });

        postulacionIdFinal = nuevaPostulacion.id;
      } else if (!postulacionIdFinal) {
        setError("Selecciona una postulación registrada.");
        return;
      }

      const creada = await solicitudesApi.crear({
        postulacionId: Number(postulacionIdFinal),
        responsableId: Number(responsableId),
        observaciones
      });

      setSolicitudes((prev) => [...prev, creada]);
      setNombreCandidato("");
      setCorreoCandidato("");
      setObservaciones("");
      setMensajeOk("Solicitud creada y guardada en la base de datos.");
      await cargarDatos();
    } catch (err) {
      setError(err.message || "Error al crear la solicitud.");
    }
  };

  const handleAvanzarEstado = async (solicitud) => {
    setError("");
    setMensajeOk("");

    const payload =
      solicitud.estado === "En proceso"
        ? {
            resultadoCategoria: "Recomendado",
            observaciones: solicitud.observaciones || "Evaluación psicolaboral completada."
          }
        : {};

    try {
      const actualizada = await solicitudesApi.avanzarEstado(solicitud.id, payload);
      setSolicitudes((prev) =>
        prev.map((item) => (item.id === solicitud.id ? actualizada : item))
      );
      setMensajeOk(`Estado actualizado a "${actualizada.estado}".`);
    } catch (err) {
      setError(err.message || "No se pudo avanzar el estado.");
    }
  };

  const abrirFicha = (sol) => {
    setSolicitudFicha(sol);
    setPidiendoConfirmacion(false);
    setTextoConfirmacion("");
    setError("");
    setAnalisisIa(null);
    setErrorIa("");
    setAutorizacionTranscripcion(
      Boolean(sol?.postulacion?.autorizacionTranscripcion)
    );
    setMensajeExpediente("");
    setErrorExpediente("");
  };

  const cerrarFicha = () => {
    setSolicitudFicha(null);
    setPidiendoConfirmacion(false);
    setTextoConfirmacion("");
    setAnalisisIa(null);
    setErrorIa("");
    setAutorizacionTranscripcion(false);
    setMensajeExpediente("");
    setErrorExpediente("");
  };

  const handleConfirmarEliminar = async () => {
    if (!solicitudFicha || textoConfirmacion.trim() !== "Si") return;
    setEliminando(true);
    setError("");
    setMensajeOk("");

    try {
      await solicitudesApi.eliminar(solicitudFicha.id);
      setSolicitudes((prev) => prev.filter((item) => item.id !== solicitudFicha.id));
      setMensajeOk("Solicitud eliminada correctamente.");
      cerrarFicha();
      await cargarDatos();
    } catch (err) {
      setError(err.message || "No se pudo eliminar la solicitud.");
    } finally {
      setEliminando(false);
    }
  };

  const filtradas = solicitudes.filter((sol) => {
    const candidato = sol.postulacion?.postulante?.nombreCompleto || "";
    const cargo = sol.postulacion?.oferta?.cargo || sol.postulacion?.oferta?.titulo || "";
    const familiaCargo = sol.postulacion?.oferta?.familiaCargo || "";

    const textoOK =
      candidato.toLowerCase().includes(busqueda.toLowerCase()) ||
      cargo.toLowerCase().includes(busqueda.toLowerCase());
    const estadoOK = estadoFiltro === "Todos" || sol.estado === estadoFiltro;
    const familiaOK = familiaFiltro === "Todas" || familiaCargo === familiaFiltro;

    return textoOK && estadoOK && familiaOK;
  });

  return (
    <section className="container py-4">
      <div className="d-flex flex-column flex-md-row justify-content-between align-items-md-center gap-2 mb-4">
        <div>
          <p className="text-secondary small mb-1">
            AquaChile · Integración Full Stack con Spring Boot
          </p>
          <h1 className="h3 fw-bold mb-0">Solicitudes de Evaluación</h1>
        </div>
        <span className="badge bg-light text-dark border px-3 py-2">
          {filtradas.length} resultado(s)
        </span>
      </div>

      {error && <div className="alert alert-danger py-2">{error}</div>}
      {mensajeOk && <div className="alert alert-success py-2">{mensajeOk}</div>}

      <form onSubmit={handleCrearSolicitud} className="card border-0 shadow-sm mb-4">
        <div className="card-body">
          <div className="d-flex flex-wrap justify-content-between align-items-center gap-2 mb-3">
            <h2 className="h6 fw-bold mb-0">Crear solicitud de evaluación</h2>
            <div className="btn-group btn-group-sm">
              <button
                type="button"
                className={`btn ${
                  modoNuevoCandidato ? "btn-primary" : "btn-outline-primary"
                }`}
                onClick={() => setModoNuevoCandidato(true)}
              >
                Escribir candidato + Elegir cargo
              </button>
              <button
                type="button"
                className={`btn ${
                  !modoNuevoCandidato ? "btn-primary" : "btn-outline-primary"
                }`}
                onClick={() => setModoNuevoCandidato(false)}
              >
                Postulación ya registrada
              </button>
            </div>
          </div>

          <div className="row g-2 align-items-end">
            {modoNuevoCandidato ? (
              <>
                <div className="col-12 col-md-3">
                  <label className="form-label small fw-semibold mb-1">
                    Nombre del candidato
                  </label>
                  <input
                    type="text"
                    className="form-control"
                    placeholder="Ej. Matías Carrasco"
                    value={nombreCandidato}
                    onChange={(e) => setNombreCandidato(e.target.value)}
                    required
                  />
                </div>

                <div className="col-12 col-md-3">
                  <label className="form-label small fw-semibold mb-1">
                    Cargo disponible
                  </label>
                  <select
                    className="form-select"
                    value={ofertaIdSeleccionada}
                    onChange={(e) => setOfertaIdSeleccionada(e.target.value)}
                    required
                  >
                    <option value="">Selecciona un cargo...</option>
                    {opcionesCargo.map((op) => (
                      <option key={op.value} value={op.value}>
                        {op.label}
                      </option>
                    ))}
                  </select>
                </div>

                <div className="col-12 col-md-2">
                  <label className="form-label small fw-semibold mb-1">
                    Correo (opcional)
                  </label>
                  <input
                    type="email"
                    className="form-control"
                    placeholder="correo@ejemplo.cl"
                    value={correoCandidato}
                    onChange={(e) => setCorreoCandidato(e.target.value)}
                  />
                </div>

                <div className="col-6 col-md-1">
                  <label className="form-label small fw-semibold mb-1">
                    Resp. ID
                  </label>
                  <input
                    type="number"
                    min="1"
                    className="form-control"
                    value={responsableId}
                    onChange={(e) => setResponsableId(e.target.value)}
                  />
                </div>

                <div className="col-6 col-md-2">
                  <label className="form-label small fw-semibold mb-1">
                    Observaciones
                  </label>
                  <input
                    type="text"
                    className="form-control"
                    placeholder="Ej. Evaluar liderazgo"
                    value={observaciones}
                    onChange={(e) => setObservaciones(e.target.value)}
                  />
                </div>

                <div className="col-12 col-md-1 d-grid">
                  <button type="submit" className="btn btn-primary">
                    Crear
                  </button>
                </div>
              </>
            ) : (
              <>
                <div className="col-12 col-md-5">
                  <label className="form-label small fw-semibold mb-1">
                    Postulación
                  </label>
                  <select
                    className="form-select"
                    value={postulacionId}
                    onChange={(e) => setPostulacionId(e.target.value)}
                  >
                    {postulaciones.map((p) => (
                      <option key={p.id} value={p.id}>
                        #{p.id} · {p.postulante?.nombreCompleto} — {p.oferta?.cargo}
                      </option>
                    ))}
                  </select>
                </div>

                <div className="col-12 col-md-2">
                  <label className="form-label small fw-semibold mb-1">
                    ID Responsable
                  </label>
                  <input
                    type="number"
                    min="1"
                    className="form-control"
                    value={responsableId}
                    onChange={(e) => setResponsableId(e.target.value)}
                  />
                </div>

                <div className="col-12 col-md-3">
                  <label className="form-label small fw-semibold mb-1">
                    Observaciones
                  </label>
                  <input
                    type="text"
                    className="form-control"
                    placeholder="Ej. Evaluar liderazgo en planta"
                    value={observaciones}
                    onChange={(e) => setObservaciones(e.target.value)}
                  />
                </div>

                <div className="col-12 col-md-2 d-grid">
                  <button type="submit" className="btn btn-primary">
                    Crear
                  </button>
                </div>
              </>
            )}
          </div>
        </div>
      </form>

      <div className="row g-2 mb-3">
        <div className="col-12 col-md-5">
          <input
            className="form-control"
            placeholder="Buscar por candidato o cargo..."
            value={busqueda}
            onChange={(e) => setBusqueda(e.target.value)}
          />
        </div>
        <div className="col-12 col-md-4">
          <select
            className="form-select"
            value={familiaFiltro}
            onChange={(e) => setFamiliaFiltro(e.target.value)}
          >
            <option value="Todas">Todas las familias de cargo</option>
            {FAMILIAS_CARGO.map((fam) => (
              <option key={fam} value={fam}>
                {fam}
              </option>
            ))}
          </select>
        </div>
        <div className="col-12 col-md-3">
          <select
            className="form-select"
            value={estadoFiltro}
            onChange={(e) => setEstadoFiltro(e.target.value)}
          >
            <option value="Todos">Todos los estados</option>
            <option value="Pendiente">Pendiente</option>
            <option value="En proceso">En proceso</option>
            <option value="Finalizada">Finalizada</option>
          </select>
        </div>
      </div>

      <div className="card border-0 shadow-sm">
        <div className="table-responsive">
          <table className="table table-hover align-middle mb-0">
            <thead className="table-light">
              <tr>
                <th>Candidato</th>
                <th>Cargo / Familia</th>
                <th>Responsable</th>
                <th>Estado</th>
                <th>Resultado</th>
                <th className="text-end">Acción</th>
              </tr>
            </thead>
            <tbody>
              {cargando ? (
                <tr>
                  <td colSpan="6" className="text-center py-4 text-secondary">
                    Cargando solicitudes desde el servidor...
                  </td>
                </tr>
              ) : (
                filtradas.map((sol) => (
                  <tr key={sol.id}>
                    <td className="fw-semibold">
                      {sol.postulacion?.postulante?.nombreCompleto || "Sin nombre"}
                    </td>
                    <td>
                      <div>{sol.postulacion?.oferta?.cargo || "—"}</div>
                      <small className="text-secondary">
                        {sol.postulacion?.oferta?.familiaCargo || ""}
                      </small>
                    </td>
                    <td>{sol.responsable?.nombre || "—"}</td>
                    <td>
                      <span
                        className={`badge rounded-pill px-3 py-2 ${
                          BADGE_ESTADO[sol.estado] || "bg-secondary-subtle text-dark"
                        }`}
                      >
                        {sol.estado}
                      </span>
                    </td>
                    <td>
                      <span
                        className={`badge rounded-pill px-3 py-2 ${
                          BADGE_RESULTADO[sol.resultadoCategoria] ||
                          "bg-secondary-subtle text-dark"
                        }`}
                      >
                        {sol.resultadoCategoria || "Pendiente"}
                      </span>
                    </td>
                    <td className="text-end">
                      <div className="d-inline-flex gap-2">
                        <button
                          type="button"
                          className="btn btn-sm btn-outline-secondary"
                          onClick={() => abrirFicha(sol)}
                        >
                          Ver ficha
                        </button>

                        {sol.estado !== "Finalizada" ? (
                          <button
                            type="button"
                            className="btn btn-sm btn-outline-primary"
                            onClick={() => handleAvanzarEstado(sol)}
                          >
                            Avanzar estado
                          </button>
                        ) : (
                          <span className="text-secondary small align-self-center">
                            Completada
                          </span>
                        )}
                      </div>
                    </td>
                  </tr>
                ))
              )}

              {!cargando && filtradas.length === 0 && (
                <tr>
                  <td colSpan="6" className="text-center py-4 text-secondary">
                    No hay solicitudes para mostrar.
                  </td>
                </tr>
              )}
            </tbody>
          </table>
        </div>
      </div>

      {solicitudFicha && (
        <>
          <div className="modal fade show d-block" tabIndex="-1">
            <div className="modal-dialog modal-dialog-centered modal-lg">
              <div className="modal-content">
                <div className="modal-header d-flex justify-content-between align-items-center">
                  <h5 className="modal-title mb-0">
                    Ficha de solicitud ·{" "}
                    {solicitudFicha.postulacion?.postulante?.nombreCompleto || "Sin nombre"}
                  </h5>

                  <div className="d-flex align-items-center gap-2">
                    <button
                      type="button"
                      className="btn btn-sm btn-danger"
                      onClick={() => {
                        setPidiendoConfirmacion(true);
                        setTextoConfirmacion("");
                      }}
                    >
                      Eliminar
                    </button>
                    <button
                      type="button"
                      className="btn-close"
                      aria-label="Cerrar"
                      onClick={cerrarFicha}
                    />
                  </div>
                </div>

                <div className="modal-body">
                  {pidiendoConfirmacion && (
                    <div className="alert alert-warning border-warning mb-3">
                      <p className="fw-semibold mb-1">
                        ¿Quieres eliminar esta solicitud?
                      </p>
                      <p className="small mb-2">
                        Escribe <strong>Si</strong> para habilitar el botón de aceptar:
                      </p>
                      <div className="d-flex flex-wrap gap-2 align-items-center">
                        <input
                          type="text"
                          className="form-control form-control-sm"
                          style={{ maxWidth: "160px" }}
                          placeholder='Escribe "Si"'
                          value={textoConfirmacion}
                          onChange={(e) => setTextoConfirmacion(e.target.value)}
                          autoFocus
                        />
                        <button
                          type="button"
                          className="btn btn-sm btn-danger"
                          disabled={textoConfirmacion.trim() !== "Si" || eliminando}
                          onClick={handleConfirmarEliminar}
                        >
                          {eliminando ? "Eliminando..." : "Aceptar"}
                        </button>
                        <button
                          type="button"
                          className="btn btn-sm btn-outline-secondary"
                          disabled={eliminando}
                          onClick={() => {
                            setPidiendoConfirmacion(false);
                            setTextoConfirmacion("");
                          }}
                        >
                          Cancelar
                        </button>
                      </div>
                    </div>
                  )}

                  <div className="row g-3">
                    <div className="col-md-6">
                      <p className="mb-1">
                        <strong>Candidato:</strong>{" "}
                        {solicitudFicha.postulacion?.postulante?.nombreCompleto || "—"}
                      </p>
                      <p className="mb-1">
                        <strong>Cargo:</strong>{" "}
                        {solicitudFicha.postulacion?.oferta?.cargo ||
                          solicitudFicha.postulacion?.oferta?.titulo ||
                          "—"}
                      </p>
                      <p className="mb-1">
                        <strong>Familia de cargo:</strong>{" "}
                        {solicitudFicha.postulacion?.oferta?.familiaCargo || "—"}
                      </p>
                    </div>
                    <div className="col-md-6">
                      <p className="mb-1">
                        <strong>Responsable:</strong>{" "}
                        {solicitudFicha.responsable?.nombre || "—"}
                      </p>
                      <p className="mb-1">
                        <strong>Estado:</strong> {solicitudFicha.estado || "Pendiente"}
                      </p>
                      <p className="mb-1">
                        <strong>Resultado:</strong>{" "}
                        {solicitudFicha.resultadoCategoria || "Pendiente"}
                      </p>
                    </div>
                  </div>

                  <hr />
                  <p className="mb-3">
                    <strong>Observaciones:</strong>{" "}
                    {solicitudFicha.observaciones || "Sin observaciones."}
                  </p>
                  

                  <div className="border rounded p-3 bg-light">
                    <div className="d-flex flex-column flex-sm-row justify-content-between align-items-sm-center gap-2">
                      <div>
                        <h6 className="fw-bold mb-1">
                          Asistencia IA (apoyo orientativo)
                        </h6>
                        <p className="small text-secondary mb-0">
                          Resumen, preguntas sugeridas y puntuación orientativa con revisión humana obligatoria.
                        </p>
                      </div>
                      <button
                        type="button"
                        className="btn btn-sm btn-outline-primary"
                        onClick={handleGenerarApoyoIa}
                        disabled={cargandoIa || !postulacionIdFicha}
                      >
                        {cargandoIa ? "Analizando..." : "Generar apoyo IA"}
                      </button>
                    </div>

                    {!postulacionIdFicha && (
                      <div className="small text-secondary mt-2">
                        Esta solicitud no tiene postulación asociada.
                      </div>
                    )}

                    {errorIa && (
                      <div className="alert alert-danger py-2 mt-2 mb-0 small">
                        {errorIa}
                      </div>
                    )}

                    {analisisIa && (
                      <div className="mt-3 pt-3 border-top">
                        <div className="alert alert-info py-2 px-3 small mb-2">
                          <strong>{analisisIa.avisoRevisionHumana}</strong>
                        </div>

                        <p className="small mb-2">
                          <strong>Puntuación orientativa:</strong>{" "}
                          {analisisIa.puntuacionOrientativa}/100 (
                          {analisisIa.nivelAdecuacionOrientativo})
                        </p>

                        <div className="mb-2">
                          <strong className="small d-block">
                            Resumen de antecedentes:
                          </strong>
                          <p className="small mb-0">
                            {analisisIa.resumenAntecedentes}
                          </p>
                        </div>

                        <div className="mb-2">
                          <strong className="small d-block">
                            Preguntas sugeridas para entrevista:
                          </strong>
                          <ul className="small mb-0">
                            {(analisisIa.preguntasSugeridas || []).map(
                              (pregunta, index) => (
                                <li key={index}>{pregunta}</li>
                              )
                            )}
                          </ul>
                        </div>

                        <div className="mb-2">
                          <strong className="small d-block">
                            Criterios utilizados:
                          </strong>
                          <ul className="small mb-0">
                            {(analisisIa.criteriosUtilizados || []).map(
                              (criterio, index) => (
                                <li key={index}>{criterio}</li>
                              )
                            )}
                          </ul>
                        </div>

                        <p className="small text-secondary mb-0">
                          <strong>Limitaciones:</strong> {analisisIa.limitaciones}
                        </p>
                      </div>
                    )}
                  </div>
                  
                  <AgendaMeetBlock
                    solicitudId={solicitudFicha.id}
                    esSoloLectura={esSoloLectura}
                  />
                  
                  <div className="border rounded p-3 bg-light mt-3 mb-3">
                    <div className="d-flex flex-wrap justify-content-between align-items-center gap-2 mb-2">
                      <div>
                        <h6 className="fw-bold mb-0">
                          Expediente y carpeta privada del postulante
                        </h6>
                        <small className="text-secondary">
                          Carpeta:{" "}
                          <code>
                            {solicitudFicha.postulacion?.carpetaExpedienteId ||
                              solicitudFicha.postulacion?.postulante?.cvCarpetaId ||
                              "Sin carpeta asignada"}
                          </code>
                        </small>
                      </div>
                      <span className="badge bg-white text-dark border">
                        Acceso restringido · Uso con datos ficticios
                      </span>
                    </div>

                    {mensajeExpediente && (
                      <div className="alert alert-success py-2 small mb-2">
                        {mensajeExpediente}
                      </div>
                    )}
                    {errorExpediente && (
                      <div className="alert alert-danger py-2 small mb-2">
                        {errorExpediente}
                      </div>
                    )}

                    <div className="row g-2 mt-1">
                      <div className="col-12 col-md-4">
                        <div className="p-2 bg-white border rounded h-100 d-flex flex-column justify-content-between">
                          <div>
                            <div className="small fw-semibold">CV</div>
                            <div className="small text-secondary mb-2">
                              {solicitudFicha.postulacion?.cvRutaArchivo ||
                              solicitudFicha.postulacion?.postulante?.cvRutaArchivo
                                ? "Respaldado en carpeta"
                                : "Sin CV registrado"}
                            </div>
                          </div>
                          {solicitudFicha.postulacion?.postulante?.id && (
                            <button
                              type="button"
                              className="btn btn-sm btn-outline-secondary"
                              onClick={() =>
                                descargarArchivoBlob(
                                  () =>
                                    postulacionesApi.descargarCvBlob(
                                      solicitudFicha.postulacion.postulante.id
                                    ),
                                  `cv_postulante_${solicitudFicha.postulacion.postulante.id}.pdf`
                                )
                              }
                            >
                              Descargar CV
                            </button>
                          )}
                        </div>
                      </div>

                      <div className="col-12 col-md-4">
                        <div className="p-2 bg-white border rounded h-100 d-flex flex-column justify-content-between">
                          <div>
                            <div className="small fw-semibold">
                              Informe psicolaboral
                            </div>
                            <div className="small text-secondary mb-2">
                              {solicitudFicha.postulacion?.informePsicolaboralRuta
                                ? "Informe guardado"
                                : "Pendiente de adjuntar"}
                            </div>
                          </div>
                          <div className="d-flex flex-wrap gap-1">
                            <label className="btn btn-sm btn-outline-primary mb-0">
                              {subiendoDocumento ? "Subiendo..." : "Subir informe"}
                              <input
                                type="file"
                                accept=".pdf,.doc,.docx,.txt,.png,.jpg,.jpeg"
                                hidden
                                disabled={subiendoDocumento || !postulacionIdFicha}
                                onChange={handleSubirInforme}
                              />
                            </label>
                            {solicitudFicha.postulacion?.informePsicolaboralRuta && (
                              <button
                                type="button"
                                className="btn btn-sm btn-outline-secondary"
                                onClick={() =>
                                  descargarArchivoBlob(
                                    () =>
                                      postulacionesApi.descargarInformeBlob(
                                        postulacionIdFicha
                                      ),
                                    `informe_psicolaboral_${postulacionIdFicha}.pdf`
                                  )
                                }
                              >
                                Descargar
                              </button>
                            )}
                          </div>
                        </div>
                      </div>

                      <div className="col-12 col-md-4">
                        <div className="p-2 bg-white border rounded h-100 d-flex flex-column justify-content-between">
                          <div>
                            <div className="small fw-semibold">
                              Anotaciones / Transcripción entrevista
                            </div>
                            <div className="form-check my-1">
                              <input
                                id={`auth-trans-${postulacionIdFicha || "ficha"}`}
                                type="checkbox"
                                className="form-check-input"
                                checked={autorizacionTranscripcion}
                                onChange={(e) =>
                                  setAutorizacionTranscripcion(e.target.checked)
                                }
                              />
                              <label
                                htmlFor={`auth-trans-${postulacionIdFicha || "ficha"}`}
                                className="form-check-label small"
                              >
                                Autorización registrada para uso/consulta
                              </label>
                            </div>
                            <div className="small text-secondary mb-2">
                              {solicitudFicha.postulacion?.transcripcionEntrevistaRuta
                                ? "Transcripción respaldada"
                                : "Sin transcripción"}
                            </div>
                          </div>

                          <div className="d-flex flex-wrap gap-1">
                            <label className="btn btn-sm btn-outline-primary mb-0">
                              {subiendoDocumento
                                ? "Subiendo..."
                                : "Subir transcripción"}
                              <input
                                type="file"
                                accept=".pdf,.doc,.docx,.txt,.png,.jpg,.jpeg"
                                hidden
                                disabled={subiendoDocumento || !postulacionIdFicha}
                                onChange={handleSubirTranscripcion}
                              />
                            </label>
                            {solicitudFicha.postulacion?.transcripcionEntrevistaRuta && (
                              <button
                                type="button"
                                className="btn btn-sm btn-outline-secondary"
                                onClick={() =>
                                  descargarArchivoBlob(
                                    () =>
                                      postulacionesApi.descargarTranscripcionBlob(
                                        postulacionIdFicha
                                      ),
                                    `transcripcion_entrevista_${postulacionIdFicha}.txt`
                                  )
                                }
                              >
                                Descargar
                              </button>
                            )}
                          </div>
                        </div>
                      </div>
                    </div>
                  </div>
                </div>

                <div className="modal-footer">
                  <button
                    type="button"
                    className="btn btn-secondary"
                    onClick={cerrarFicha}
                  >
                    Cerrar
                  </button>
                </div>
              </div>
            </div>
          </div>
          <div className="modal-backdrop fade show" onClick={cerrarFicha} />
        </>
      )}
    </section>
  );
}

export default SolicitudesPage;