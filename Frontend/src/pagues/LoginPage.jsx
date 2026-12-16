import { useState } from "react";
import { authApi } from "../services/api";
import { saveSession } from "../services/auth";

export default function LoginPage({ onLoginSuccess }) {
  const [correo, setCorreo] = useState("camila.soto@acuachile.cl");
  const [password, setPassword] = useState("123456");
  const [rolEntraId, setRolEntraId] = useState("JEFATURA");
  const [error, setError] = useState("");
  const [loading, setLoading] = useState(false);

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
    setLoading(true);
    try {
      const nombreBase = correo.includes("@") ? correo.split("@")[0] : correo;
      const data = await authApi.loginEntraId({
        correo,
        nombre: nombreBase,
        rol: rolEntraId
      });
      saveSession(data.token, data.usuario);
      if (onLoginSuccess) {
        onLoginSuccess(data.usuario);
      }
    } catch (err) {
      setError(err.message || "Error al autenticar con Microsoft Entra ID");
    } finally {
      setLoading(false);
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
        <button type="submit" className="btn btn-primary w-100" disabled={loading}>
          {loading ? "Ingresando..." : "Iniciar sesión"}
        </button>

        <hr />

        <div className="mb-2">
          <label className="form-label">Rol Microsoft Entra ID</label>
          <select
            className="form-select"
            value={rolEntraId}
            onChange={(e) => setRolEntraId(e.target.value)}
          >
            <option value="JEFATURA">JEFATURA</option>
            <option value="EVALUADOR">EVALUADOR</option>
            <option value="ANALISTA_RECLUTAMIENTO">ANALISTA_RECLUTAMIENTO</option>
          </select>
        </div>
        <button
          type="button"
          className="btn btn-outline-dark w-100"
          disabled={loading}
          onClick={handleEntraIdLogin}
        >
          Continuar con Microsoft Entra ID
        </button>
      </form>
    </div>
  );
}