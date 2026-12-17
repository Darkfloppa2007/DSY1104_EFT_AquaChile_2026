import { useEffect, useState } from "react";
import { iaApi, postulacionesApi, solicitudesApi } from "../services/api";
import AgendaMeetBlock from "../components/AgendaMeetBlock";

function construirNombreCarpeta(candidato, postulanteId, solicitudId) {
  const base = (candidato || "postulante")
    .toLowerCase()
    .normalize("NFD")
    .replace(/[\u0300-\u036f]/g, "")
    .replace(/[^a-z0-9]+/g, "_")
    .replace(/^_|_$/g, "");
  const sufijo = String(postulanteId ?? solicitudId ?? "0000")
    .padStart(8, "0")
    .slice(-8);
  return `${base || "postulante"}_${sufijo}`;
}

function ModalFichaSolicitud({ solicitud, onClose, onEliminada }) {
  const [pidiendoConfirmacion, setPidiendoConfirmacion] = useState(false);
  const [textoConfirmacion, setTextoConfirmacion] = useState("");
  const [eliminando, setEliminando] = useState(false);
  const [error, setError] = useState("");

  const [descargandoCv, setDescargandoCv] = useState(false);
  const [mensajeCv, setMensajeCv] = useState("");
  const [errorCv, setErrorCv] = useState("");

  const [analisisIa, setAnalisisIa] = useState(null);
  const [cargandoIa, setCargandoIa] = useState(false);
  const [errorIa, setErrorIa] = useState("");

  useEffect(() => {
    setPidiendoConfirmacion(false);
    setTextoConfirmacion("");
    setError("");
    setDescargandoCv(false);
    setMensajeCv("");
    setErrorCv("");
    setAnalisisIa(null);
    setCargandoIa(false);
    setErrorIa("");
  }, [solicitud]);

  if (!solicitud) return null;

  const postulacionId =
    solicitud.postulacionId ??
    solicitud.idPostulacion ??
    solicitud.postulacion?.id ??
    null;

  const postulanteId =
    solicitud.postulanteId ??
    solicitud.postulacion?.postulante?.id ??
    solicitud.postulacion?.postulanteId ??
    postulacionId;

  const candidato =
    solicitud.candidato ||
    solicitud.postulacion?.postulante?.nombreCompleto ||
    "Sin nombre";
  const cargo =
    solicitud.cargo ||
    solicitud.postulacion?.oferta?.cargo ||
    solicitud.postulacion?.oferta?.titulo ||
    "—";
  const familiaCargo =
    solicitud.familiaCargo ||
    solicitud.postulacion?.oferta?.familiaCargo ||
    "—";
  const responsable =
    typeof solicitud.responsable === "string"
      ? solicitud.responsable
      : solicitud.responsable?.nombre || "—";
  const estado = solicitud.estado || "Pendiente";
  const resultado =
    solicitud.resultado || solicitud.resultadoCategoria || "Pendiente";
  const observaciones = solicitud.observaciones || "Sin observaciones.";
  const puedeConfirmar = textoConfirmacion.trim() === "Si";

  const carpetaPrivada =
    solicitud.carpetaPrivada ||
    solicitud.carpetaPostulante ||
    construirNombreCarpeta(candidato, postulanteId, solicitud.id);

  const handleDescargarCv = async () => {
    if (!postulanteId) {
      setErrorCv("No se encontró un identificador de postulante/CV asociado.");
      return;
    }

    setDescargandoCv(true);
    setErrorCv("");
    setMensajeCv("");
    try {
      const blob = await postulacionesApi.descargarCvBlob(postulanteId);
      const url = window.URL.createObjectURL(blob);
      const link = document.createElement("a");
      link.href = url;
      const nombreLimpio = candidato.toLowerCase().replace(/\s+/g, "_");
      link.download = `CV_${nombreLimpio}.pdf`;
      document.body.appendChild(link);
      link.click();
      link.remove();
      window.URL.revokeObjectURL(url);
      setMensajeCv(`CV de ${candidato} descargado correctamente.`);
    } catch (err) {
      setErrorCv(err.message || "No se pudo descargar el CV del postulante.");
    } finally {
      setDescargandoCv(false);
    }
  };

  const handleConfirmarEliminacion = async () => {
    if (!puedeConfirmar) return;
    setEliminando(true);
    setError("");

    try {
      await solicitudesApi.eliminar(solicitud.id);
      if (onEliminada) {
        await onEliminada(solicitud.id);
      }
      onClose();
    } catch (err) {
      setError(err.message || "No se pudo eliminar la solicitud.");
    } finally {
      setEliminando(false);
    }
  };

  const handleGenerarApoyoIa = async () => {
    if (!postulacionId) {
      setErrorIa(
        "Esta solicitud no tiene una postulación asociada para generar el apoyo orientativo de IA."
      );
      return;
    }

    setCargandoIa(true);
    setErrorIa("");
    try {
      const data = await iaApi.analizarPostulacion(postulacionId);
      setAnalisisIa(data);
    } catch (err) {
      setErrorIa(
        err.message || "No se pudo obtener el análisis orientativo de IA."
      );
    } finally {
      setCargandoIa(false);
    }
  };

  return (
    <>
      <div className="modal fade show d-block" tabIndex="-1">
        <div className="modal-dialog modal-dialog-centered modal-lg">
          <div className="modal-content">
            <div className="modal-header d-flex justify-content-between align-items-center">
              <h5 className="modal-title mb-0">
                Ficha de solicitud · {candidato}
              </h5>

              <div className="d-flex align-items-center gap-2">
                <button
                  type="button"
                  className="btn btn-sm btn-danger"
                  onClick={() => {
                    setPidiendoConfirmacion(true);
                    setTextoConfirmacion("");
                    setError("");
                  }}
                >
                  Eliminar
                </button>
                <button
                  type="button"
                  className="btn-close"
                  aria-label="Cerrar"
                  onClick={onClose}
                />
              </div>
            </div>

            <div className="modal-body">
              {error && <div className="alert alert-danger py-2">{error}</div>}

              {pidiendoConfirmacion && (
                <div className="alert alert-warning border-warning mb-3">
                  <p className="fw-semibold mb-2">
                    ¿Quieres eliminar esta solicitud?
                  </p>
                  <p className="small mb-2">
                    Escribe <strong>Si</strong> para habilitar la confirmación:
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
                      disabled={!puedeConfirmar || eliminando}
                      onClick={handleConfirmarEliminacion}
                    >
                      {eliminando ? "Eliminando..." : "Confirmar eliminar"}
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
                    <strong>Candidato:</strong> {candidato}
                  </p>
                  <p className="mb-1">
                    <strong>Cargo:</strong> {cargo}
                  </p>
                  <p className="mb-1">
                    <strong>Familia de cargo:</strong> {familiaCargo}
                  </p>
                </div>
                <div className="col-md-6">
                  <p className="mb-1">
                    <strong>Responsable:</strong> {responsable}
                  </p>
                  <p className="mb-1">
                    <strong>Estado:</strong> {estado}
                  </p>
                  <p className="mb-1">
                    <strong>Resultado:</strong> {resultado}
                  </p>
                </div>
              </div>

              <hr />
              <p className="mb-3">
                <strong>Observaciones:</strong> {observaciones}
              </p>

              {/* Bloque Entrevista / Google Meet */}
              <AgendaMeetBlock solicitudId={solicitud.id} />

              {/* Bloque Expediente y carpeta privada del postulante */}
              <div className="border rounded p-3 mt-3 mb-3 bg-white">
                <div className="d-flex flex-column flex-sm-row justify-content-between align-items-sm-center gap-2 mb-2">
                  <div>
                    <h6 className="fw-bold mb-1">
                      Expediente y carpeta privada del postulante
                    </h6>
                    <p className="small text-secondary mb-0">
                      <strong>Carpeta:</strong>{" "}
                      <code className="text-danger">{carpetaPrivada}</code>
                    </p>
                  </div>
                  <div className="d-flex flex-wrap align-items-center gap-2">
                    <span className="badge bg-light text-dark border">
                      Acceso restringido · Uso con datos ficticios
                    </span>
                    <button
                      type="button"
                      className="btn btn-sm btn-outline-secondary"
                      onClick={handleDescargarCv}
                      disabled={descargandoCv || !postulanteId}
                    >
                      {descargandoCv ? "Descargando CV..." : "Descargar CV"}
                    </button>
                  </div>
                </div>

                {mensajeCv && (
                  <div className="alert alert-success py-2 mt-2 mb-0 small">
                    {mensajeCv}
                  </div>
                )}

                {errorCv && (
                  <div className="alert alert-danger py-2 mt-2 mb-0 small">
                    {errorCv}
                  </div>
                )}
              </div>

              {/* Bloque Asistencia IA */}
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
                    disabled={cargandoIa || !postulacionId}
                  >
                    {cargandoIa ? "Analizando..." : "Generar apoyo IA"}
                  </button>
                </div>

                {!postulacionId && (
                  <div className="small text-secondary mt-2">
                    Esta solicitud no tiene `postulacionId` asociado.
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
            </div>

            <div className="modal-footer">
              <button
                type="button"
                className="btn btn-secondary"
                onClick={onClose}
              >
                Cerrar
              </button>
            </div>
          </div>
        </div>
      </div>
      <div className="modal-backdrop fade show" onClick={onClose} />
    </>
  );
}

export default ModalFichaSolicitud;