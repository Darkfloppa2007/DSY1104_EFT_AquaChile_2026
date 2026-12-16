import { useState } from "react";
import { authApi } from "../services/api";
import { saveSession } from "../services/auth";

export default function LoginPage({ onLoginSuccess }) {
  const [correo, setCorreo] = useState("camila.soto@acuachile.cl");
  const [password, setPassword] = useState("123456");
  const [rolEntraId, setRolEntraId] = useState("JEFATURA");
  const [error, setError] = useState("");
  const [loading, setLoading] = useState(false);
  const [loadingEntra, setLoadingEntra] = useState(false);

  async function handleSubmit(e) {
    e.preventDefault();
    setError("");
    setLoading(true);
    try {
      const data = await authApi.login(correo, password);
      saveSession(data.token, data.usuario);
      if (onLoginSuccess) {
        onLoginSuccess(data.usuario);
      }
    } catch (err) {
      setError(err.message || "Error al iniciar sesión");
    } finally {
      setLoading(false);
    }
  }

  async function handleEntraIdLogin() {
    setError("");
    setLoadingEntra(true);
    try {
      const correoObjetivo = correo.trim() || "jefatura@acuachile.cl";
      const data = await authApi.loginEntraId({
        correo: correoObjetivo,
        nombre: correoObjetivo.split("@")[0],
        rol: rolEntraId
      });
      saveSession(data.token, data.usuario);
      if (onLoginSuccess) {
        onLoginSuccess(data.usuario);
      }
    } catch (err) {
      setError(err.message || "Error al iniciar sesión con Microsoft Entra ID");
    } finally {
      setLoadingEntra(false);
    }
  }

  return (
    <div className="container py-4" style={{ maxWidth: 420 }}>
      <h2 className="mb-3">Acceso Interno · AquaChile</h2>
      {error && <div className="alert alert-danger">{error}</div>}
      <form onSubmit={handleSubmit} className="card p-3 shadow-sm">
        <div className="mb-3">
          <label className="form-label">Correo institucional</label>
          <input
            type="email"
            className="form-control"
            value={correo}
            onChange={(e) => setCorreo(e.target.value)}
            required
          />
        </div>
        <div className="mb-3">
          <label className="form-label">Contraseña</label>
          <input
            type="password"
            className="form-control"
            value={password}
            onChange={(e) => setPassword(e.target.value)}
            required
          />
        </div>
        <button
          type="submit"
          className="btn btn-primary w-100"
          disabled={loading || loadingEntra}
        >
          {loading ? "Ingresando..." : "Iniciar sesión"}
        </button>

        <hr className="my-3" />

        <div className="mb-2">
          <label className="form-label small text-secondary mb-1">
            Perfil simulado Entra ID (si el correo no existe en BD)
          </label>
          <select
            className="form-select form-select-sm"
            value={rolEntraId}
            onChange={(e) => setRolEntraId(e.target.value)}
            disabled={loading || loadingEntra}
          >
            <option value="JEFATURA">Jefatura (Solo lectura)</option>
            <option value="EVALUADOR">Evaluador</option>
            <option value="ANALISTA_RECLUTAMIENTO">Analista de Reclutamiento</option>
          </select>
        </div>

        <button
          type="button"
          className="btn btn-outline-dark w-100"
          disabled={loading || loadingEntra}
          onClick={handleEntraIdLogin}
        >
          {loadingEntra
            ? "Conectando con Microsoft Entra ID..."
            : "Continuar con Microsoft Entra ID"}
        </button>
      </form>
    </div>
  );
}