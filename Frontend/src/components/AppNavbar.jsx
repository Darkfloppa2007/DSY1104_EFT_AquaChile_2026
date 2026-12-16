import { Link } from "react-router";

function AppNavbar({ usuario, onAbrirTutorial }) {
  return (
    <nav className="navbar navbar-expand-md navbar-dark bg-dark">
      <div className="container">
        <Link className="navbar-brand fw-semibold" to={usuario ? "/" : "/ofertas"}>
          VCM Psicolaboral — AquaChile
        </Link>

        <div className="d-flex flex-wrap align-items-center gap-3">
          <Link className="nav-link text-white" to="/ofertas">
            Ofertas
          </Link>

          {usuario && (
            <>
              <Link className="nav-link text-white" to="/dashboard">
                Dashboard
              </Link>
              <Link className="nav-link text-white" to="/candidatos">
                Candidatos
              </Link>
              <Link className="nav-link text-white" to="/solicitudes">
                Solicitudes
              </Link>
              {onAbrirTutorial && (
                <button
                  type="button"
                  className="btn btn-outline-info btn-sm"
                  onClick={onAbrirTutorial}
                  aria-label="Abrir tutorial guiado para nuevos usuarios"
                >
                  ? Guía rápida
                </button>
              )}
            </>
          )}
        </div>
      </div>
    </nav>
  );
}

export default AppNavbar;