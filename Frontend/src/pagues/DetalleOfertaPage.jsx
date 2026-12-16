import { useEffect, useState } from "react";
import { Link, useParams, useSearchParams } from "react-router";
import { ofertasApi, postulacionesApi } from "../services/api";

const EXTENSIONES_PERMITIDAS = [".pdf", ".doc", ".docx"];
const MAX_TAMANO_BYTES = 5 * 1024 * 1024; // 5 MB

export default function DetalleOfertaPage() {
  const { id } = useParams();
  const [searchParams] = useSearchParams();

  const [oferta, setOferta] = useState(null);
  const [loading, setLoading] = useState(true);
  const [errorCarga, setErrorCarga] = useState("");

  const [mostrarFormulario, setMostrarFormulario] = useState(
    () => searchParams.get("postular") === "1"
  );
  const [nombreCompleto, setNombreCompleto] = useState("");
  const [origen, setOrigen] = useState("EXTERNA");
  const [correo, setCorreo] = useState("");
  const [telefono, setTelefono] = useState("");
  const [archivoCv, setArchivoCv] = useState(null);

  const [enviando, setEnviando] = useState(false);
  const [errorForm, setErrorForm] = useState("");
  const [postulacionCreada, setPostulacionCreada] = useState(null);

  useEffect(() => {
    let activo = true;
    async function cargarDetalle() {
      setLoading(true);
      setErrorCarga("");
      try {
        const data = await ofertasApi.obtenerPorId(id);
        if (activo) setOferta(data);
      } catch (err) {
        if (activo) setErrorCarga(err.message || "No se pudo cargar la oferta.");
      } finally {
        if (activo) setLoading(false);
      }
    }
    cargarDetalle();
    return () => {
      activo = false;
    };
  }, [id]);

  const handleArchivoChange = (e) => {
    const file = e.target.files?.[0] || null;
    setErrorForm("");
    if (!file) {
      setArchivoCv(null);
      return;
    }

    const nombreLower = file.name.toLowerCase();
    const extensionValida = EXTENSIONES_PERMITIDAS.some((ext) =>
      nombreLower.endsWith(ext)
    );
    if (!extensionValida) {
      setErrorForm("El CV debe ser un archivo PDF, DOC o DOCX.");
      e.target.value = "";
      setArchivoCv(null);
      return;
    }

    if (file.size > MAX_TAMANO_BYTES) {
      setErrorForm("El archivo CV no puede superar los 5 MB.");
      e.target.value = "";
      setArchivoCv(null);
      return;
    }

    setArchivoCv(file);
  };

  const handleSubmit = async (e) => {
    e.preventDefault();
    setErrorForm("");
    setPostulacionCreada(null);

    if (!nombreCompleto.trim() || !correo.trim() || !telefono.trim()) {
      setErrorForm("Completa nombre completo, correo y teléfono.");
      return;
    }

    if (!archivoCv) {
      setErrorForm("Debes adjuntar tu CV en formato PDF, DOC o DOCX.");
      return;
    }

    setEnviando(true);
    try {
      const creada = await postulacionesApi.crearConCv({
        ofertaId: oferta.id,
        nombreCompleto: nombreCompleto.trim(),
        origen,
        correo: correo.trim(),
        telefono: telefono.trim(),
        archivoCv
      });
      setPostulacionCreada(creada);
      setMostrarFormulario(false);
      setNombreCompleto("");
      setCorreo("");
      setTelefono("");
      setArchivoCv(null);
    } catch (err) {
      setErrorForm(err.message || "No se pudo registrar la postulación.");
    } finally {
      setEnviando(false);
    }
  };

  if (loading) {
    return (
      <main className="container py-4">
        <p className="text-secondary">Cargando detalle de la oferta...</p>
      </main>
    );
  }

  if (errorCarga || !oferta) {
    return (
      <main className="container py-4">
        <div className="alert alert-danger">
          {errorCarga || "Oferta no encontrada."}
        </div>
        <Link to="/ofertas" className="btn btn-outline-secondary btn-sm">
          ← Volver a ofertas
        </Link>
      </main>
    );
  }

  return (
    <main className="container py-4">
      <div className="mb-3">
        <Link to="/ofertas" className="small text-decoration-none">
          ← Volver al portal de ofertas
        </Link>
      </div>

      <div className="card shadow-sm border-0 mb-4">
        <div className="card-body p-4">
          <div className="d-flex flex-column flex-md-row justify-content-between align-items-md-start gap-3 mb-3">
            <div>
              <span className="badge text-bg-light border me-2">
                {oferta.familiaCargo || "General"}
              </span>
              <span className="badge text-bg-primary-subtle text-primary-emphasis">
                {oferta.modalidad || "Presencial"}
              </span>
              <h1 className="h3 fw-bold mt-2 mb-1">{oferta.cargo}</h1>
              <p className="text-secondary mb-0">
                {[oferta.ubicacion, oferta.unidad].filter(Boolean).join(" · ")}
              </p>
            </div>

            <button
              type="button"
              className="btn btn-primary"
              onClick={() => setMostrarFormulario((prev) => !prev)}
            >
              {mostrarFormulario ? "Ocultar formulario" : "Postular"}
            </button>
          </div>

          <div className="row g-3 small bg-light rounded p-3 mb-4">
            <div className="col-6 col-md-3">
              <strong>Fecha publicación:</strong>
              <div>{oferta.fechaPublicacion || "—"}</div>
            </div>
            <div className="col-6 col-md-3">
              <strong>Cupos:</strong>
              <div>{oferta.cupos ?? 1}</div>
            </div>
            <div className="col-6 col-md-3">
              <strong>Modalidad:</strong>
              <div>{oferta.modalidad || "Presencial"}</div>
            </div>
            <div className="col-6 col-md-3">
              <strong>Sueldo / Rango:</strong>
              <div>{oferta.rangoSalarial || "A convenir"}</div>
            </div>
          </div>

          <div className="mb-3">
            <h2 className="h6 fw-bold">Descripción del cargo</h2>
            <p className="mb-0">{oferta.descripcion || "—"}</p>
          </div>

          <div className="mb-3">
            <h2 className="h6 fw-bold">Funciones principales</h2>
            <p className="mb-0">{oferta.funciones || "—"}</p>
          </div>

          <div className="mb-3">
            <h2 className="h6 fw-bold">Requisitos</h2>
            <p className="mb-0">{oferta.requisitos || "—"}</p>
          </div>

          <div>
            <h2 className="h6 fw-bold">Beneficios</h2>
            <p className="mb-0">{oferta.beneficios || "—"}</p>
          </div>
        </div>
      </div>

      {postulacionCreada && (
        <div className="alert alert-success">
          <strong>¡Postulación registrada!</strong> Código de postulación #
          {postulacionCreada.id} para el cargo <strong>{oferta.cargo}</strong>.
        </div>
      )}

      {mostrarFormulario && (
        <section className="card shadow-sm border-0">
          <div className="card-body p-4">
            <h2 className="h5 fw-bold mb-3">
              Formulario de Postulación — {oferta.cargo}
            </h2>

            {errorForm && <div className="alert alert-danger">{errorForm}</div>}

            <form onSubmit={handleSubmit} className="row g-3">
              <div className="col-12 col-md-6">
                <label className="form-label">Nombre completo *</label>
                <input
                  type="text"
                  className="form-control"
                  value={nombreCompleto}
                  onChange={(e) => setNombreCompleto(e.target.value)}
                  required
                />
              </div>

              <div className="col-12 col-md-6">
                <label className="form-label">Tipo de postulación</label>
                <select
                  className="form-select"
                  value={origen}
                  onChange={(e) => setOrigen(e.target.value)}
                >
                  <option value="EXTERNA">Externa</option>
                  <option value="INTERNA">Interna</option>
                </select>
              </div>

              <div className="col-12 col-md-6">
                <label className="form-label">Correo electrónico *</label>
                <input
                  type="email"
                  className="form-control"
                  value={correo}
                  onChange={(e) => setCorreo(e.target.value)}
                  required
                />
              </div>

              <div className="col-12 col-md-6">
                <label className="form-label">Teléfono *</label>
                <input
                  type="tel"
                  className="form-control"
                  value={telefono}
                  onChange={(e) => setTelefono(e.target.value)}
                  required
                />
              </div>

              <div className="col-12">
                <label className="form-label">
                  Currículum Vitae (PDF, DOC o DOCX · máx. 5 MB) *
                </label>
                <input
                  type="file"
                  className="form-control"
                  accept=".pdf,.doc,.docx"
                  onChange={handleArchivoChange}
                  required
                />
              </div>

              <div className="col-12 d-flex justify-content-end gap-2">
                <button
                  type="button"
                  className="btn btn-outline-secondary"
                  onClick={() => setMostrarFormulario(false)}
                >
                  Cancelar
                </button>
                <button
                  type="submit"
                  className="btn btn-primary"
                  disabled={enviando}
                >
                  {enviando ? "Enviando postulación..." : "Confirmar postulación"}
                </button>
              </div>
            </form>
          </div>
        </section>
      )}
    </main>
  );
}