import { useState } from "react";
import { Link, useParams } from "react-router";
import { useSolicitudes } from "../hooks/useSolicitudes";
import { iaApi } from "../services/api";

function DetalleSolicitudPage({ solicitudes: solicitudesProp }) {
  const { id } = useParams();
  const { solicitudes: solicitudesHook, loading } = useSolicitudes();
  const listaBase =
    Array.isArray(solicitudesHook) && solicitudesHook.length > 0
      ? solicitudesHook
      : solicitudesProp || [];

  const solicitud = listaBase.find((item) => String(item.id) === String(id));

  const [analisisIa, setAnalisisIa] = useState(null);
  const [cargandoIa, setCargandoIa] = useState(false);
  const [errorIa, setErrorIa] = useState("");

  const handleAnalizarIa = async () => {
    if (!solicitud?.postulacionId) {
      setErrorIa(
        "Esta solicitud no tiene una postulación asociada para generar el apoyo orientativo de IA."
      );
      return;
    }

    setCargandoIa(true);
    setErrorIa("");
    try {
      const resultado = await iaApi.analizarPostulacion(solicitud.postulacionId);
      setAnalisisIa(resultado);
    } catch (err) {
      setErrorIa(err.message || "No se pudo obtener el análisis orientativo de IA.");
    } finally {
      setCargandoIa(false);
    }
  };

  if (loading && !solicitud) {
    return (
      <main className="container py-4">
        <p className="text-secondary">Cargando detalle de la solicitud...</p>
      </main>
    );
  }

  if (!solicitud) {
    return (
      <main className="container py-4">
        <div className="alert alert-warning">Solicitud no encontrada</div>
        <Link to="/solicitudes" className="btn btn-outline-secondary btn-sm">
          ← Volver a solicitudes
        </Link>
      </main>
    );
  }

  return (
    <main className="container py-4">
      <div className="mb-3">
        <Link to="/solicitudes" className="small text-decoration-none">
          ← Volver a solicitudes
        </Link>
      </div>

      <h1 className="h3 fw-bold">Detalle de la solicitud</h1>

      <div className="card mt-3 shadow-sm border-0">
        <div className="card-body">
          <p className="mb-1">
            <strong>Candidato: </strong> {solicitud.candidato}
          </p>
          <p className="mb-1">
            <strong>Cargo: </strong> {solicitud.cargo}
          </p>
          <p className="mb-1">
            <strong>Estado: </strong> {solicitud.estado}
          </p>
          {solicitud.responsable && (
            <p className="mb-1">
              <strong>Responsable: </strong> {solicitud.responsable}
            </p>
          )}
          {solicitud.observaciones && (
            <p className="mb-0">
              <strong>Observaciones: </strong> {solicitud.observaciones}
            </p>
          )}
        </div>
      </div>

      <section className="card mt-4 shadow-sm border-0">
        <div className="card-body">
          <div className="d-flex flex-column flex-md-row justify-content-between align-items-md-center gap-2 mb-3">
            <div>
              <h2 className="h5 fw-bold mb-1">Asistencia IA (apoyo orientativo)</h2>
              <p className="small text-secondary mb-0">
                Resumen de antecedentes, preguntas sugeridas y puntuación orientativa con revisión humana obligatoria.
              </p>
            </div>

            <button
              type="button"
              className="btn btn-outline-primary btn-sm"
              onClick={handleAnalizarIa}
              disabled={cargandoIa || !solicitud.postulacionId}
            >
              {cargandoIa ? "Analizando..." : "Generar apoyo IA"}
            </button>
          </div>

          {!solicitud.postulacionId && (
            <div className="alert alert-light border small text-secondary mb-0">
              Esta solicitud no registra una postulación vinculada (`postulacionId`).
            </div>
          )}

          {errorIa && <div className="alert alert-danger py-2">{errorIa}</div>}

          {analisisIa && (
            <div className="mt-3">
              <div className="alert alert-info py-2 small">
                <strong>{analisisIa.avisoRevisionHumana}</strong>
              </div>

              <p className="small mb-2">
                <strong>Puntuación orientativa de adecuación:</strong>{" "}
                {analisisIa.puntuacionOrientativa}/100 ({analisisIa.nivelAdecuacionOrientativo})
              </p>

              <div className="mb-3">
                <strong className="small d-block mb-1">Resumen de antecedentes:</strong>
                <p className="small mb-0">{analisisIa.resumenAntecedentes}</p>
              </div>

              <div className="mb-3">
                <strong className="small d-block mb-1">Preguntas sugeridas para entrevista:</strong>
                <ul className="small mb-0">
                  {(analisisIa.preguntasSugeridas || []).map((preg, idx) => (
                    <li key={idx}>{preg}</li>
                  ))}
                </ul>
              </div>

              <div className="mb-3">
                <strong className="small d-block mb-1">Criterios utilizados:</strong>
                <ul className="small mb-0">
                  {(analisisIa.criteriosUtilizados || []).map((crit, idx) => (
                    <li key={idx}>{crit}</li>
                  ))}
                </ul>
              </div>

              <p className="small text-secondary mb-0">
                <strong>Limitaciones:</strong> {analisisIa.limitaciones}
              </p>
            </div>
          )}
        </div>
      </section>
    </main>
  );
}

export default DetalleSolicitudPage;