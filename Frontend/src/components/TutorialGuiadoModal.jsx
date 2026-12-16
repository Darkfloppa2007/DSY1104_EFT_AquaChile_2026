import React, { useEffect, useState } from "react";

const PASOS_POR_ROL = {
  ANALISTA_RECLUTAMIENTO: [
    {
      titulo: "Bienvenido al Portal Interno de Reclutamiento",
      seccion: "Navegación general",
      descripcion:
        "Desde la barra superior puedes alternar entre Gestión de Ofertas, Candidatos, Solicitudes de Evaluación y el Portal Público sin perder tu sesión corporativa.",
      accion: "Usa el menú superior para moverte entre módulos y el botón '? Tutorial' si deseas repetir esta guía."
    },
    {
      titulo: "Publicación y administración de ofertas",
      seccion: "Módulo de Ofertas",
      descripcion:
        "Crea vacantes completas con familia de cargo, ubicación, modalidad, vacantes, requisitos y rango salarial. Puedes mantenerlas en borrador, publicarlas o cerrarlas.",
      accion: "Solo las ofertas en estado PUBLICADA aparecen en el portal público para postulantes."
    },
    {
      titulo: "Revisión de postulaciones y creación de solicitudes",
      seccion: "Postulantes y Expedientes",
      descripcion:
        "Cada postulación genera automáticamente una carpeta privada con código único y el CV respaldado. Desde allí puedes derivar al candidato creando una solicitud de evaluación.",
      accion: "Asigna un evaluador responsable y envía notificaciones por correo con trazabilidad."
    },
    {
      titulo: "Seguimiento en tablero y apoyo IA",
      seccion: "Solicitudes y Evaluación",
      descripcion:
        "Controla el avance de cada proceso entre Pendiente, En proceso y Finalizada, agenda entrevistas en Google Calendar/Meet y consulta la síntesis orientativa de IA.",
      accion: "Recuerda: la IA es solo de apoyo orientativo y toda decisión requiere revisión humana."
    }
  ],
  EVALUADOR: [
    {
      titulo: "Bienvenido al Panel de Evaluación Psicolaboral",
      seccion: "Navegación general",
      descripcion:
        "En este espacio visualizas las solicitudes asignadas a tu perfil, los expedientes de candidatos y las entrevistas programadas.",
      accion: "Utiliza los filtros por estado o búsqueda rápida para priorizar tus evaluaciones pendientes."
    },
    {
      titulo: "Consulta segura de expediente y CV",
      seccion: "Ficha del Candidato",
      descripcion:
        "Accede a la carpeta privada del postulante para revisar su CV, antecedentes de la oferta y registrar observaciones o informes psicolaborales.",
      accion: "La descarga y visualización están restringidas a personal interno autorizado."
    },
    {
      titulo: "Agenda de entrevistas con Google Calendar y Meet",
      seccion: "Agendamiento",
      descripcion:
        "Programa o reprograma la entrevista psicolaboral seleccionando fecha y hora. El sistema registra el evento y genera el enlace de Google Meet.",
      accion: "Verifica el estado de la reserva y las notificaciones enviadas al candidato."
    },
    {
      titulo: "Apoyo orientativo con IA y cierre de etapa",
      seccion: "Flujo Kanban y Cierre",
      descripcion:
        "Puedes consultar sugerencias de preguntas de entrevista y síntesis orientativa de IA, registrar tus observaciones y actualizar el estado a Finalizada.",
      accion: "La valoración final siempre corresponde al criterio profesional del evaluador."
    }
  ],
  JEFATURA: [
    {
      titulo: "Bienvenido al Dashboard de Jefatura y Gestión",
      seccion: "Navegación general",
      descripcion:
        "Este panel ofrece visibilidad ejecutiva en tiempo real sobre el estado global de reclutamiento y evaluaciones psicolaborales de AquaChile.",
      accion: "Navega entre el Dashboard de indicadores y la consulta de solicitudes activas."
    },
    {
      titulo: "Indicadores clave y carga de trabajo",
      seccion: "Métricas en tiempo real",
      descripcion:
        "Monitorea postulaciones recibidas, solicitudes pendientes, entrevistas agendadas, procesos en curso, evaluaciones finalizadas y casos con retraso.",
      accion: "Filtra por evaluador o responsable para equilibrar cargas y plazos."
    },
    {
      titulo: "Acceso de supervisión en modo consulta",
      seccion: "Gobernanza y permisos",
      descripcion:
        "Por control interno y trazabilidad, el perfil de Jefatura dispone de acceso completo de lectura sobre indicadores y avances, sin modificar evaluaciones técnicas.",
      accion: "Usa los reportes visuales para seguimiento de gestión y toma de decisiones."
    }
  ]
};

export default function TutorialGuiadoModal({ visible, rol = "ANALISTA_RECLUTAMIENTO", onCerrar }) {
  const rolNormalizado = PASOS_POR_ROL[rol] ? rol : "ANALISTA_RECLUTAMIENTO";
  const pasos = PASOS_POR_ROL[rolNormalizado];
  const [pasoActual, setPasoActual] = useState(0);

  useEffect(() => {
    if (visible) {
      setPasoActual(0);
    }
  }, [visible, rolNormalizado]);

  useEffect(() => {
    if (!visible) return;
    const manejarTeclado = (e) => {
      if (e.key === "Escape") onCerrar();
      if (e.key === "ArrowRight" && pasoActual < pasos.length - 1) {
        setPasoActual((prev) => prev + 1);
      }
      if (e.key === "ArrowLeft" && pasoActual > 0) {
        setPasoActual((prev) => prev - 1);
      }
    };
    window.addEventListener("keydown", manejarTeclado);
    return () => window.removeEventListener("keydown", manejarTeclado);
  }, [visible, pasoActual, pasos.length, onCerrar]);

  if (!visible) return null;

  const paso = pasos[pasoActual];
  const porcentaje = Math.round(((pasoActual + 1) / pasos.length) * 100);
  const esUltimo = pasoActual === pasos.length - 1;

  return (
    <div
      className="modal d-block"
      tabIndex="-1"
      role="dialog"
      aria-modal="true"
      aria-labelledby="tutorial-guiado-titulo"
      style={{ backgroundColor: "rgba(15, 23, 42, 0.65)", zIndex: 1060 }}
    >
      <div className="modal-dialog modal-dialog-centered modal-lg">
        <div className="modal-content border-0 shadow-lg">
          <div className="modal-header bg-primary text-white">
            <div>
              <span className="badge bg-light text-primary me-2">
                Paso {pasoActual + 1} de {pasos.length}
              </span>
              <small className="opacity-75">Perfil: {rolNormalizado.replace("_", " ")}</small>
              <h5 className="modal-title mt-1 mb-0" id="tutorial-guiado-titulo">
                {paso.titulo}
              </h5>
            </div>
            <button
              type="button"
              className="btn-close btn-close-white"
              aria-label="Cerrar tutorial"
              onClick={onCerrar}
            />
          </div>

          <div className="modal-body p-4">
            <div
              className="progress mb-3"
              style={{ height: "8px" }}
              role="progressbar"
              aria-valuenow={porcentaje}
              aria-valuemin="0"
              aria-valuemax="100"
              aria-label="Progreso del tutorial"
            >
              <div className="progress-bar bg-primary" style={{ width: `${porcentaje}%` }} />
            </div>

            <div className="mb-2">
              <span className="badge bg-info-subtle text-info-emphasis border border-info-subtle">
                {paso.seccion}
              </span>
            </div>

            <p className="fs-6 text-body mb-3">{paso.descripcion}</p>

            <div className="alert alert-light border-start border-4 border-primary mb-0" role="note">
              <strong>Acción clave:</strong> {paso.accion}
            </div>
          </div>

          <div className="modal-footer d-flex justify-content-between">
            <button type="button" className="btn btn-outline-secondary btn-sm" onClick={onCerrar}>
              Omitir recorrido
            </button>

            <div className="d-flex gap-2">
              <button
                type="button"
                className="btn btn-outline-primary"
                disabled={pasoActual === 0}
                onClick={() => setPasoActual((prev) => prev - 1)}
              >
                Anterior
              </button>

              {esUltimo ? (
                <button type="button" className="btn btn-success" onClick={onCerrar}>
                  Finalizar tutorial
                </button>
              ) : (
                <button
                  type="button"
                  className="btn btn-primary"
                  onClick={() => setPasoActual((prev) => prev + 1)}
                >
                  Siguiente
                </button>
              )}
            </div>
          </div>
        </div>
      </div>
    </div>
  );
}