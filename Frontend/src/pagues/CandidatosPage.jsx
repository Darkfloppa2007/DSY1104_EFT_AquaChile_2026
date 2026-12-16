import { useEffect, useState } from "react";
import { ofertasApi, postulacionesApi } from "../services/api";
import { getToken } from "../services/auth";

const BASE_URL = import.meta.env.VITE_API_URL || "http://localhost:8080/api";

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

const CANDIDATOS_INICIALES = [
 
];

const BADGE_ESTADO = {
  Pendiente: "bg-warning text-dark",
  RECIBIDA: "bg-warning text-dark",
  "En proceso": "bg-primary",
  EN_EVALUACION: "bg-primary",
  Finalizada: "bg-success",
  FINALIZADA: "bg-success"
};

function mapearPostulacionACandidato(postulacion) {
  const postulante = postulacion.postulante || {};
  const oferta = postulacion.oferta || {};
  const nombreArchivoCv =
    postulacion.cvNombre ||
    postulacion.nombreArchivoCv ||
    (postulante.id ? `cv_postulante_${postulante.id}.pdf` : null);

  return {
    id: postulacion.id,
    postulanteId: postulante.id ?? null,
    ofertaId: oferta.id ?? null,
    nombre: postulante.nombreCompleto || "Candidato sin nombre",
    edad: postulante.edad || 29,
    rut: postulante.rut || "—",
    cargo: oferta.cargo || oferta.titulo || "Cargo por asignar",
    estado: postulacion.estadoPostulacion || "Pendiente",
    correo: postulante.correo || "sin.correo@acuachile.cl",
    telefono: postulante.telefono || "+56 9 0000 0000",
    ciudad: oferta.ubicacion || postulante.ciudad || "Puerto Montt",
    experiencia:
      postulante.experiencia ||
      `Postulación registrada para ${oferta.cargo || "el cargo seleccionado"}.`,
    formacion: postulante.formacion || oferta.familiaCargo || "Antecedentes en revisión",
    cvNombre: nombreArchivoCv,
    cvTipo: nombreArchivoCv?.toLowerCase().endsWith(".pdf")
      ? "application/pdf"
      : null,
    cvUrl: null
  };
}

function CandidatosPage() {
  const [candidatos, setCandidatos] = useState(CANDIDATOS_INICIALES);
  const [ofertas, setOfertas] = useState([]);
  const [busqueda, setBusqueda] = useState("");
  const [seleccionadoId, setSeleccionadoId] = useState(null);
  const [zoom, setZoom] = useState(0.65);
  const [pantallaCompleta, setPantallaCompleta] = useState(false);

  const [nuevoNombre, setNuevoNombre] = useState("");
  const [nuevoCorreo, setNuevoCorreo] = useState("");
  const [nuevoTelefono, setNuevoTelefono] = useState("+56 9 ");
  const [cargoSeleccionado, setCargoSeleccionado] = useState("");
  const [mensaje, setMensaje] = useState("");
  const [error, setError] = useState("");
  const [guardando, setGuardando] = useState(false);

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

  const cargarDatosBackend = async () => {
    setError("");
    try {
      const [dataPostulaciones, dataOfertas] = await Promise.all([
        postulacionesApi.listarTodas(),
        ofertasApi.listarTodas()
      ]);

      const ofertasSeguras = dataOfertas || [];
      setOfertas(ofertasSeguras);

      if (!cargoSeleccionado) {
        if (ofertasSeguras.length > 0) {
          setCargoSeleccionado(String(ofertasSeguras[0].id));
        } else if (CARGOS_EXCEL_BASE.length > 0) {
          setCargoSeleccionado(`excel:${CARGOS_EXCEL_BASE[0].cargo}`);
        }
      }

      if (Array.isArray(dataPostulaciones) && dataPostulaciones.length > 0) {
        const mapeados = dataPostulaciones.map(mapearPostulacionACandidato);
        setCandidatos(mapeados);
      }
    } catch (err) {
      console.warn("No se pudo sincronizar con backend:", err.message);
    }
  };

  useEffect(() => {
    cargarDatosBackend();
  }, []);

  const candidatoActivo =
    candidatos.find((c) => c.id === seleccionadoId) || null;

  useEffect(() => {
    setZoom(0.65);
    setPantallaCompleta(false);
  }, [seleccionadoId]);

  const resolverOfertaId = () => {
    if (!cargoSeleccionado) return null;
    if (/^\d+$/.test(String(cargoSeleccionado))) {
      return Number(cargoSeleccionado);
    }
    if (String(cargoSeleccionado).startsWith("excel:")) {
      const nombre = String(cargoSeleccionado).replace(/^excel:/, "").toLowerCase();
      const match = (ofertas || []).find(
        (o) => (o.cargo || o.titulo || "").trim().toLowerCase() === nombre
      );
      if (match) return Number(match.id);
      return ofertas[0]?.id ? Number(ofertas[0].id) : null;
    }
    return null;
  };

  const handleCrearCandidato = async (e) => {
    e.preventDefault();
    setError("");
    setMensaje("");

    if (!nuevoNombre.trim() || !cargoSeleccionado) {
      setError("Escribe el nombre del candidato y elige un cargo.");
      return;
    }

    const nombreLimpio = nuevoNombre.trim();
    const correoFinal =
      nuevoCorreo.trim() ||
      `${nombreLimpio.toLowerCase().replace(/[^a-z0-9]+/g, ".")}@correo.cl`;
    const telefonoFinal = nuevoTelefono.trim() || "+56 9 0000 0000";

    const opcionElegida = opcionesCargo.find((op) => op.value === cargoSeleccionado);
    const nombreCargoTexto = opcionElegida
      ? opcionElegida.label.split(" — ")[0]
      : "Cargo seleccionado";

    const ofertaIdEnvio = resolverOfertaId();

    setGuardando(true);
    try {
      if (ofertaIdEnvio) {
        const cvAuto = new File(
          [`CV del candidato: ${nombreLimpio} — Cargo: ${nombreCargoTexto}`],
          `cv_${nombreLimpio.toLowerCase().replace(/\s+/g, "_")}.pdf`,
          { type: "application/pdf" }
        );

        await postulacionesApi.crearConCv({
          ofertaId: ofertaIdEnvio,
          nombreCompleto: nombreLimpio,
          origen: "EXTERNA",
          correo: correoFinal,
          telefono: telefonoFinal,
          archivoCv: cvAuto
        });

        await cargarDatosBackend();
        setMensaje(`Candidato "${nombreLimpio}" guardado en la base de datos.`);
      } else {
        setCandidatos((prev) => [
          {
            id: `local-${Date.now()}`,
            postulanteId: null,
            ofertaId: null,
            nombre: nombreLimpio,
            edad: 30,
            rut: "—",
            cargo: nombreCargoTexto,
            estado: "Pendiente",
            correo: correoFinal,
            telefono: telefonoFinal,
            ciudad: "Puerto Montt",
            experiencia: "Registro agregado desde vista de candidatos.",
            formacion: "Antecedentes por validar",
            cvNombre: null,
            cvTipo: null,
            cvUrl: null
          },
          ...prev
        ]);
        setMensaje(`Candidato "${nombreLimpio}" agregado en la vista.`);
      }

      setNuevoNombre("");
      setNuevoCorreo("");
    } catch (err) {
      setError(err.message || "Error al registrar candidato.");
    } finally {
      setGuardando(false);
    }
  };

  const abrirCvDesdeBackend = async (candidato) => {
    if (!candidato.postulanteId) return;
    try {
      const token = getToken();
      const resp = await fetch(
        `${BASE_URL}/postulaciones/postulantes/${candidato.postulanteId}/cv`,
        {
          headers: token ? { Authorization: `Bearer ${token}` } : {}
        }
      );
      if (!resp.ok) throw new Error("No se pudo descargar el CV desde el servidor.");
      const blob = await resp.blob();
      const urlBlob = URL.createObjectURL(blob);

      setCandidatos((prev) =>
        prev.map((c) => {
          if (c.id !== candidato.id) return c;
          if (c.cvUrl) URL.revokeObjectURL(c.cvUrl);
          return {
            ...c,
            cvUrl: urlBlob,
            cvTipo: blob.type || "application/pdf",
            cvNombre: c.cvNombre || `cv_${c.postulanteId}.pdf`
          };
        })
      );
    } catch (err) {
      setError(err.message || "Error al cargar el archivo CV.");
    }
  };

  const handleVerFichaYCv = async (candidato) => {
    setSeleccionadoId(candidato.id);
    if (!candidato.cvUrl && candidato.postulanteId) {
      await abrirCvDesdeBackend(candidato);
    }
  };

  const filtrados = candidatos.filter(
    (c) =>
      c.nombre.toLowerCase().includes(busqueda.toLowerCase()) ||
      c.cargo.toLowerCase().includes(busqueda.toLowerCase())
  );

  const handleSubirCV = async (candidato, e) => {
    const archivo = e.target.files?.[0];
    if (!archivo) return;

    const urlTemporal = URL.createObjectURL(archivo);

    setCandidatos((prev) =>
      prev.map((c) => {
        if (c.id !== candidato.id) return c;
        if (c.cvUrl) URL.revokeObjectURL(c.cvUrl);
        return {
          ...c,
          cvNombre: archivo.name,
          cvTipo: archivo.type,
          cvUrl: urlTemporal
        };
      })
    );
    setZoom(0.65);

    if (candidato.ofertaId) {
      try {
        await postulacionesApi.crearConCv({
          ofertaId: candidato.ofertaId,
          nombreCompleto: candidato.nombre,
          origen: "EXTERNA",
          correo: candidato.correo,
          telefono: candidato.telefono,
          archivoCv: archivo
        });
        setMensaje(`CV "${archivo.name}" enviado al servidor.`);
      } catch (err) {
        setError(err.message || "No se pudo subir el CV al backend.");
      }
    }
  };

  const cambiarZoom = (delta) => {
    setZoom((prev) => {
      const siguiente = Math.round((prev + delta) * 100) / 100;
      return Math.min(2, Math.max(0.4, siguiente));
    });
  };

  const renderVisorCV = (candidato) => {
    if (!candidato.cvUrl) {
      return (
        <div className="text-center py-5 text-muted">
          No hay un CV cargado para este candidato. Sube un PDF o imagen para
          ver la vista previa con zoom.
        </div>
      );
    }

    const esImagen = candidato.cvTipo?.startsWith("image/");
    const esPdf =
      candidato.cvTipo === "application/pdf" ||
      candidato.cvNombre?.toLowerCase().endsWith(".pdf");

    return (
      <div className="border rounded bg-dark bg-opacity-10 p-2">
        <div className="d-flex flex-wrap justify-content-between align-items-center gap-2 bg-white border rounded px-3 py-2 mb-2">
          <span className="small fw-semibold text-truncate">
            {candidato.cvNombre}
          </span>

          <div className="d-flex align-items-center gap-1">
            <button
              type="button"
              className="btn btn-sm btn-outline-secondary"
              onClick={() => cambiarZoom(-0.15)}
              title="Alejar"
            >
              -
            </button>
            <span className="badge bg-light text-dark border px-2 py-2">
              {Math.round(zoom * 100)}%
            </span>
            <button
              type="button"
              className="btn btn-sm btn-outline-secondary"
              onClick={() => cambiarZoom(0.15)}
              title="Acercar"
            >
              +
            </button>
            <button
              type="button"
              className="btn btn-sm btn-outline-primary ms-1"
              onClick={() => setZoom(0.65)}
            >
              Miniatura (65%)
            </button>
            <button
              type="button"
              className="btn btn-sm btn-outline-primary"
              onClick={() => setZoom(1)}
            >
              100%
            </button>
            <button
              type="button"
              className="btn btn-sm btn-outline-dark ms-1"
              onClick={() => setPantallaCompleta((prev) => !prev)}
            >
              {pantallaCompleta ? "Vista normal" : "Pantalla amplia"}
            </button>
          </div>
        </div>

        <div
          className="overflow-auto bg-secondary bg-opacity-25 rounded d-flex justify-content-center align-items-start p-3"
          style={{ height: pantallaCompleta ? "75vh" : "340px" }}
        >
          <div
            style={{
              width: "760px",
              height: "980px",
              transform: `scale(${zoom})`,
              transformOrigin: "top center",
              transition: "transform 0.15s ease"
            }}
          >
            {esImagen && (
              <img
                src={candidato.cvUrl}
                alt={`CV de ${candidato.nombre}`}
                className="w-100 h-100 bg-white shadow rounded"
                style={{ objectFit: "contain" }}
              />
            )}

            {esPdf && (
              <iframe
                src={candidato.cvUrl}
                title={`CV de ${candidato.nombre}`}
                className="w-100 h-100 bg-white shadow rounded border-0"
              />
            )}

            {!esImagen && !esPdf && (
              <div className="bg-white shadow rounded p-5 text-center h-100 d-flex flex-column justify-content-center align-items-center">
                <p className="h6 mb-2">
                  Vista previa directa no disponible para este formato
                </p>
                <p className="text-muted small mb-3">
                  Sube un <strong>PDF</strong> o <strong>imagen</strong> para hacer zoom aquí mismo, o abre el archivo:
                </p>
                <a
                  href={candidato.cvUrl}
                  target="_blank"
                  rel="noreferrer"
                  className="btn btn-sm btn-success"
                >
                  Abrir archivo ({candidato.cvNombre})
                </a>
              </div>
            )}
          </div>
        </div>
      </div>
    );
  };

  return (
    <main className="container py-4">
      <div className="d-flex flex-column flex-md-row justify-content-between align-items-md-center gap-2 mb-4">
        <div>
          <h1 className="h3 mb-1">Candidatos</h1>
          <p className="text-secondary mb-0">
            Gestión de perfiles, antecedentes y vista previa de CV con zoom
          </p>
        </div>

        <div className="w-100" style={{ maxWidth: "320px" }}>
          <input
            type="text"
            className="form-control"
            placeholder="Buscar por nombre o cargo..."
            value={busqueda}
            onChange={(e) => setBusqueda(e.target.value)}
          />
        </div>
      </div>

      {error && <div className="alert alert-danger py-2">{error}</div>}
      {mensaje && <div className="alert alert-success py-2">{mensaje}</div>}

      <form onSubmit={handleCrearCandidato} className="card shadow-sm mb-4">
        <div className="card-body">
          <h2 className="h6 fw-bold mb-3">Registrar candidato y elegir cargo</h2>
          <div className="row g-2 align-items-end">
            <div className="col-12 col-md-3">
              <label className="form-label small fw-semibold mb-1">
                Nombre del candidato
              </label>
              <input
                type="text"
                className="form-control"
                placeholder="Ej. Matías Carrasco"
                value={nuevoNombre}
                onChange={(e) => setNuevoNombre(e.target.value)}
                required
              />
            </div>

            <div className="col-12 col-md-4">
              <label className="form-label small fw-semibold mb-1">
                Cargo disponible
              </label>
              <select
                className="form-select"
                value={cargoSeleccionado}
                onChange={(e) => setCargoSeleccionado(e.target.value)}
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
                Correo
              </label>
              <input
                type="email"
                className="form-control"
                placeholder="correo@ejemplo.cl"
                value={nuevoCorreo}
                onChange={(e) => setNuevoCorreo(e.target.value)}
              />
            </div>

            <div className="col-6 col-md-2">
              <label className="form-label small fw-semibold mb-1">
                Teléfono
              </label>
              <input
                type="text"
                className="form-control"
                value={nuevoTelefono}
                onChange={(e) => setNuevoTelefono(e.target.value)}
              />
            </div>

            <div className="col-6 col-md-1 d-grid">
              <button
                type="submit"
                className="btn btn-primary"
                disabled={guardando}
              >
                {guardando ? "..." : "Agregar"}
              </button>
            </div>
          </div>
        </div>
      </form>

      <div className="row g-3">
        {filtrados.map((candidato) => (
          <div key={candidato.id} className="col-12 col-md-6">
            <div className="card h-100 shadow-sm">
              <div className="card-body d-flex flex-column justify-content-between">
                <div>
                  <div className="d-flex justify-content-between align-items-start mb-2">
                    <div>
                      <h2 className="h5 mb-0">{candidato.nombre}</h2>
                      <small className="text-secondary">
                        {candidato.edad} años · {candidato.ciudad}
                      </small>
                    </div>
                    <span
                      className={`badge ${
                        BADGE_ESTADO[candidato.estado] || "bg-secondary"
                      }`}
                    >
                      {candidato.estado}
                    </span>
                  </div>

                  <p className="mb-1">
                    <strong>Cargo:</strong> {candidato.cargo}
                  </p>
                  <p className="mb-1">
                    <strong>Correo:</strong> {candidato.correo}
                  </p>
                  <p className="mb-3">
                    <strong>CV:</strong>{" "}
                    {candidato.cvNombre ? (
                      <span className="text-success fw-semibold">
                        {candidato.cvNombre}
                      </span>
                    ) : (
                      <span className="text-muted">Sin archivo adjunto</span>
                    )}
                  </p>
                </div>

                <div className="d-flex flex-wrap gap-2 pt-2 border-top">
                  <button
                    type="button"
                    className="btn btn-sm btn-primary"
                    onClick={() => handleVerFichaYCv(candidato)}
                  >
                    Ver ficha y CV
                  </button>

                  <label className="btn btn-sm btn-outline-secondary mb-0">
                    {candidato.cvNombre ? "Cambiar CV" : "Subir CV"}
                    <input
                      type="file"
                      accept=".pdf,.png,.jpg,.jpeg,.webp,.doc,.docx"
                      hidden
                      onChange={(e) => handleSubirCV(candidato, e)}
                    />
                  </label>
                </div>
              </div>
            </div>
          </div>
        ))}
      </div>

      {candidatoActivo && (
        <>
          <div className="modal fade show d-block" tabIndex="-1">
            <div
              className={`modal-dialog modal-dialog-centered ${
                pantallaCompleta ? "modal-fullscreen" : "modal-xl"
              }`}
            >
              <div className="modal-content">
                <div className="modal-header">
                  <h5 className="modal-title">
                    Ficha del candidato · {candidatoActivo.nombre}
                  </h5>
                  <button
                    type="button"
                    className="btn-close"
                    onClick={() => setSeleccionadoId(null)}
                  />
                </div>

                <div className="modal-body">
                  <div className="row g-3 mb-3">
                    <div className="col-md-4">
                      <p className="mb-1">
                        <strong>RUT:</strong> {candidatoActivo.rut}
                      </p>
                      <p className="mb-1">
                        <strong>Edad:</strong> {candidatoActivo.edad} años
                      </p>
                      <p className="mb-1">
                        <strong>Ciudad:</strong> {candidatoActivo.ciudad}
                      </p>
                    </div>
                    <div className="col-md-4">
                      <p className="mb-1">
                        <strong>Cargo postulado:</strong>{" "}
                        {candidatoActivo.cargo}
                      </p>
                      <p className="mb-1">
                        <strong>Teléfono:</strong> {candidatoActivo.telefono}
                      </p>
                      <p className="mb-1">
                        <strong>Correo:</strong> {candidatoActivo.correo}
                      </p>
                    </div>
                    <div className="col-md-4 d-flex flex-column justify-content-center align-items-md-end">
                      <label className="btn btn-sm btn-outline-primary mb-0">
                        {candidatoActivo.cvNombre
                          ? "Reemplazar archivo CV"
                          : "Adjuntar CV (PDF / Imagen)"}
                        <input
                          type="file"
                          accept=".pdf,.png,.jpg,.jpeg,.webp,.doc,.docx"
                          hidden
                          onChange={(e) =>
                            handleSubirCV(candidatoActivo, e)
                          }
                        />
                      </label>
                    </div>
                  </div>

                  <p className="mb-1">
                    <strong>Formación académica:</strong>{" "}
                    {candidatoActivo.formacion}
                  </p>
                  <p className="mb-3">
                    <strong>Experiencia:</strong> {candidatoActivo.experiencia}
                  </p>

                  {renderVisorCV(candidatoActivo)}
                </div>

                <div className="modal-footer">
                  <button
                    type="button"
                    className="btn btn-secondary"
                    onClick={() => setSeleccionadoId(null)}
                  >
                    Cerrar
                  </button>
                </div>
              </div>
            </div>
          </div>
          <div
            className="modal-backdrop fade show"
            onClick={() => setSeleccionadoId(null)}
          />
        </>
      )}
    </main>
  );
}

export default CandidatosPage;