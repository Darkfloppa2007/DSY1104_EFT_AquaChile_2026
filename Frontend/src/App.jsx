import { useEffect, useState } from "react";
import { Routes, Route, Link, Navigate, useNavigate } from "react-router";
import AppNavbar from "./components/AppNavbar";
import TutorialGuiadoModal from "./components/TutorialGuiadoModal";
import DashboardPage from "./pagues/DashboardPage";
import CandidatosPage from "./pagues/CandidatosPage";
import NuevaSolicitudPage from "./pagues/NuevaSolicitudPage";
import SolicitudesPage from "./pagues/SolicitudesPage";
import DetalleSolicitudPage from "./pagues/DetalleSolicitudPage";
import LoginPage from "./pagues/LoginPage";
import OfertasPublicasPage from "./pagues/OfertasPublicasPage";
import DetalleOfertaPage from "./pagues/DetalleOfertaPage";
import { SOLICITUDES_INICIALES } from "./data/acuachileData";
import { clearSession, getCurrentUser } from "./services/auth";

const SIGUIENTE_ESTADO = {
  Pendiente: "En proceso",
  "En proceso": "Finalizada",
  Finalizada: "Finalizada"
};

function RutaProtegida({ usuario, children }) {
  if (!usuario) {
    return <Navigate to="/login" replace />;
  }
  return children;
}

function App() {
  const [solicitudes, setSolicitudes] = useState(SOLICITUDES_INICIALES);
  const [usuario, setUsuario] = useState(() => getCurrentUser());
  const [mostrarTutorial, setMostrarTutorial] = useState(false);
  const navigate = useNavigate();

  useEffect(() => {
    if (!usuario) {
      setMostrarTutorial(false);
      return;
    }
    const claveTutorial = `tutorial_visto_${usuario.correo || usuario.rol}`;
    if (!localStorage.getItem(claveTutorial)) {
      setMostrarTutorial(true);
    }
  }, [usuario]);

  const cerrarTutorial = () => {
    if (usuario) {
      const claveTutorial = `tutorial_visto_${usuario.correo || usuario.rol}`;
      localStorage.setItem(claveTutorial, "true");
    }
    setMostrarTutorial(false);
  };

  const handleLoginSuccess = (usuarioLogueado) => {
    setUsuario(usuarioLogueado);
    navigate(usuarioLogueado?.rol === "JEFATURA" ? "/dashboard" : "/solicitudes");
  };

  const esSoloLectura = usuario?.rol === "JEFATURA";

  const handleLogout = () => {
    clearSession();
    setUsuario(null);
    setMostrarTutorial(false);
    navigate("/ofertas");
  };

  const agregarSolicitud = (nueva) => {
    setSolicitudes((prev) => [
      ...prev,
      {
        id: Date.now(),
        candidato: nueva.candidato.trim(),
        origen: nueva.origen || "Externa",
        familiaCargo: nueva.familiaCargo || "Profesional B C",
        cargo: nueva.cargo.trim(),
        ubicacion: nueva.ubicacion || "Planta Calbuco",
        unidad: nueva.unidad || "Industrial",
        responsable: nueva.responsable || "Laura Pérez",
        fechaSolicitud: new Date().toISOString().slice(0, 10),
        estado: "Pendiente",
        resultado: "Pendiente",
        observaciones: nueva.observaciones || "Solicitud registrada en MVP."
      }
    ]);
  };

  const cambiarEstadoSolicitud = (id) => {
    setSolicitudes((prev) =>
      prev.map((solicitud) => {
        if (solicitud.id !== id) return solicitud;
        const nuevoEstado = SIGUIENTE_ESTADO[solicitud.estado];
        return {
          ...solicitud,
          estado: nuevoEstado,
          resultado:
            nuevoEstado === "Finalizada" && solicitud.resultado === "Pendiente"
              ? "Recomendado"
              : nuevoEstado === "En proceso" && solicitud.resultado === "Pendiente"
              ? "En evaluación"
              : solicitud.resultado
        };
      })
    );
  };

  return (
    <>
      <AppNavbar usuario={usuario} />
      {esSoloLectura && (
        <span className="badge text-bg-secondary">Solo lectura</span>
      )}
      <div className="bg-light border-bottom py-2 px-3 d-flex justify-content-between align-items-center gap-3">
        <Link to="/ofertas" className="small text-decoration-none fw-semibold">
          Portal de ofertas públicas
        </Link>

        <div className="d-flex align-items-center gap-2 gap-md-3">
          {usuario ? (
            <>
              <span className="small text-secondary">
                Sesión: <strong>{usuario.nombre || usuario.correo}</strong> ({usuario.rol})
              </span>
              <button
                type="button"
                className="btn btn-outline-primary btn-sm"
                onClick={() => setMostrarTutorial(true)}
                aria-label="Abrir tutorial guiado"
              >
                ? Tutorial
              </button>
              <button
                type="button"
                className="btn btn-outline-danger btn-sm"
                onClick={handleLogout}
              >
                Cerrar sesión
              </button>
            </>
          ) : (
            <Link to="/login" className="btn btn-primary btn-sm">
              Iniciar sesión
            </Link>
          )}
        </div>
      </div>

      <TutorialGuiadoModal
        visible={mostrarTutorial}
        rol={usuario?.rol}
        onCerrar={cerrarTutorial}
      />

      <Routes>
        <Route
          path="/"
          element={
            usuario ? (
              <DashboardPage
                solicitudes={solicitudes}
                onCambiarEstado={cambiarEstadoSolicitud}
              />
            ) : (
              <OfertasPublicasPage />
            )
          }
        />
        <Route path="/ofertas" element={<OfertasPublicasPage />} />
        <Route path="/ofertas/:id" element={<DetalleOfertaPage />} />
        <Route
          path="/login"
          element={<LoginPage onLoginSuccess={handleLoginSuccess} />}
        />

        <Route
          path="/dashboard"
          element={
            <RutaProtegida usuario={usuario}>
              <DashboardPage
                solicitudes={solicitudes}
                onCambiarEstado={cambiarEstadoSolicitud}
              />
            </RutaProtegida>
          }
        />
        <Route
          path="/candidatos"
          element={
            <RutaProtegida usuario={usuario}>
              <CandidatosPage />
            </RutaProtegida>
          }
        />
        <Route
          path="/nueva-solicitud"
          element={
            <RutaProtegida usuario={usuario}>
              <NuevaSolicitudPage onAgregar={agregarSolicitud} />
            </RutaProtegida>
          }
        />
        <Route
          path="/solicitudes"
          element={
            <RutaProtegida usuario={usuario}>
              <SolicitudesPage
                solicitudes={solicitudes}
                onAgregar={agregarSolicitud}
                onCambiarEstado={cambiarEstadoSolicitud}
              />
            </RutaProtegida>
          }
        />
        <Route
          path="/solicitudes/:id"
          element={
            <RutaProtegida usuario={usuario}>
              <DetalleSolicitudPage solicitudes={solicitudes} />
            </RutaProtegida>
          }
        />
      </Routes>
    </>
  );
}

export default App;