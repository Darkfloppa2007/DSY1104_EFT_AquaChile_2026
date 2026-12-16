import { useEffect, useState } from "react";
import { iaApi, solicitudesApi } from "../services/api";

function ModalFichaSolicitud({ solicitud, onClose, onEliminada }) {
  const [pidiendoConfirmacion, setPidiendoConfirmacion] = useState(false);
  const [textoConfirmacion, setTextoConfirmacion] = useState("");
  const [eliminando, setEliminando] = useState(false);
  const [error, setError] = useState("");

  const [analisisIa, setAnalisisIa] = useState(null);
  const [cargandoIa, setCargandoIa] = useState(false);
  const [errorIa, setErrorIa] = useState("");

  useEffect(() => {
    setPidiendoConfirmacion(false);
    setTextoConfirmacion("");
    setError("");
    setAnalisisIa(null);
    setCargandoIa(false);
    setErrorIa("");
  }, [solicitud]);

  if (!solicitud) return null;

  const postulacionId =
    solicitud.postulacionId ?? solicitud.postulacion?.id ?? null;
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