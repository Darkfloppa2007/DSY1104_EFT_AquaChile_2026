import { useEffect, useState } from "react";
import { agendaApi } from "../services/api";

function formatoInputDateTime(valor) {
  if (!valor) return "";
  const str = String(valor);
  return str.length >= 16 ? str.slice(0, 16) : str;
}

export default function AgendaMeetBlock({ solicitudId, esSoloLectura = false }) {
  const [agenda, setAgenda] = useState(null);
  const [fechaHora, setFechaHora] = useState("");
  const [duracion, setDuracion] = useState(45);
  const [cargando, setCargando] = useState(false);
  const [guardando, setGuardando] = useState(false);
  const [mensaje, setMensaje] = useState("");
  const [error, setError] = useState("");

  useEffect(() => {
    if (!solicitudId) return;
    let activo = true;

    async function cargarAgenda() {
      setCargando(true);
      setError("");
      setMensaje("");
      try {
        const data = await agendaApi.obtener(solicitudId);
        if (!activo) return;
        setAgenda(data);
        if (data?.fechaHoraEntrevista) {
          setFechaHora(formatoInputDateTime(data.fechaHoraEntrevista));
        } else {
          const manana = new Date(Date.now() + 24 * 60 * 60 * 1000);
          manana.setMinutes(0, 0, 0);
          const isoLocal = new Date(manana.getTime() - manana.getTimezoneOffset() * 60000)
            .toISOString()
            .slice(0, 16);
          setFechaHora(isoLocal);
        }
      } catch (err) {
        if (!activo) return;
        setError(err.message || "No se pudo consultar la agenda de la entrevista.");
      } finally {
        if (activo) setCargando(false);
      }
    }

    cargarAgenda();
    return () => {
      activo = false;
    };
  }, [solicitudId]);

  const yaAgendada =
    agenda?.estadoAgenda === "PROGRAMADA" || agenda?.estadoAgenda === "REPROGRAMADA";

  const handleGuardarAgenda = async (e) => {
    e.preventDefault();
    if (esSoloLectura || !solicitudId || !fechaHora) return;

    setGuardando(true);
    setError("");
    setMensaje("");
    try {
      const fechaIso = fechaHora.length === 16 ? `${fechaHora}:00` : fechaHora;
      const duracionNum = Number(duracion) > 0 ? Number(duracion) : 45;
      const data = yaAgendada
        ? await agendaApi.reprogramar(solicitudId, fechaIso, duracionNum)
        : await agendaApi.agendar(solicitudId, fechaIso, duracionNum);

      setAgenda(data);
      if (data?.fechaHoraEntrevista) {
        setFechaHora(formatoInputDateTime(data.fechaHoraEntrevista));
      }
      setMensaje(
        yaAgendada
          ? "Entrevista reprogramada en Google Calendar / Meet."
          : "Entrevista agendada en Google Calendar / Meet."
      );
    } catch (err) {
      setError(err.message || "No se pudo guardar la agenda de entrevista.");
    } finally {
      setGuardando(false);
    }
  };

  if (!solicitudId) return null;

  return (
    <div className="border rounded p-3 bg-light mt-3">
      <div className="d-flex flex-wrap justify-content-between align-items-center gap-2 mb-2">
        <h6 className="fw-bold mb-0">Entrevista / Google Meet</h6>
        <div className="d-flex gap-2">
          <span className="badge text-bg-secondary">
            {agenda?.modoCalendario || "SIMULADO"}
          </span>
          <span
            className={`badge ${
              agenda?.estadoAgenda === "REPROGRAMADA"
                ? "text-bg-success"
                : agenda?.estadoAgenda === "PROGRAMADA"
                ? "text-bg-primary"
                : "text-bg-light text-dark border"
            }`}
          >
            {agenda?.estadoAgenda || "SIN_AGENDAR"}
          </span>
        </div>
      </div>

      {cargando ? (
        <p className="small text-secondary mb-0">Cargando agenda...</p>
      ) : (
        <>
          {agenda?.googleMeetUrl && (
            <p className="small mb-1">
              <strong>Sala Meet:</strong>{" "}
              <a
                href={agenda.googleMeetUrl}
                target="_blank"
                rel="noopener noreferrer"
              >
                {agenda.googleMeetUrl}
              </a>
            </p>
          )}

          {agenda?.googleEventId && (
            <p className="small mb-2">
              <strong>ID Evento:</strong> <code>{agenda.googleEventId}</code>
            </p>
          )}

          {mensaje && (
            <div className="alert alert-success py-2 small mb-2">{mensaje}</div>
          )}

          {error && (
            <div className="alert alert-danger py-2 small mb-2">{error}</div>
          )}

          {!esSoloLectura ? (
            <form onSubmit={handleGuardarAgenda} className="row g-2 align-items-end">
              <div className="col-12 col-sm-6">
                <label className="form-label small mb-1">Fecha y hora</label>
                <input
                  type="datetime-local"
                  className="form-control form-control-sm"
                  value={fechaHora}
                  onChange={(e) => setFechaHora(e.target.value)}
                  disabled={guardando}
                  required
                />
              </div>

              <div className="col-6 col-sm-3">
                <label className="form-label small mb-1">Duración (min)</label>
                <input
                  type="number"
                  min="15"
                  max="240"
                  className="form-control form-control-sm"
                  value={duracion}
                  onChange={(e) => setDuracion(e.target.value)}
                  disabled={guardando}
                />
              </div>

              <div className="col-6 col-sm-3 d-grid">
                <button
                  type="submit"
                  className="btn btn-sm btn-primary"
                  disabled={guardando}
                >
                  {guardando
                    ? "Guardando..."
                    : yaAgendada
                    ? "Reprogramar"
                    : "Agendar"}
                </button>
              </div>
            </form>
          ) : (
            <p className="small text-secondary mb-0">
              Modo solo lectura activo: la programación o reprogramación de entrevistas corresponde a Reclutamiento/Evaluación.
            </p>
          )}
        </>
      )}
    </div>
  );
}