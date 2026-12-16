import { useCallback, useEffect, useMemo, useState } from "react";
import { Link } from "react-router";
import { ofertasApi } from "../services/api";
import { FAMILIAS_CARGO } from "../data/acuachileData";

export default function OfertasPublicasPage() {
  const [ofertas, setOfertas] = useState([]);
  const [familia, setFamilia] = useState("");
  const [busqueda, setBusqueda] = useState("");
  const [loading, setLoading] = useState(true);
  const [error, setError] = useState("");

  const cargarOfertas = useCallback(async (familiaFiltro = "") => {
    setLoading(true);
    setError("");
    try {
      const data = await ofertasApi.listarPublicas(familiaFiltro);
      setOfertas(Array.isArray(data) ? data : []);
    } catch (err) {
      setError(err.message || "No se pudieron cargar las ofertas laborales.");
      setOfertas([]);
    } finally {
      setLoading(false);
    }
  }, []);

  useEffect(() => {
    cargarOfertas(familia);
  }, [cargarOfertas, familia]);

  const ofertasFiltradas = useMemo(() => {
    const q = busqueda.trim().toLowerCase();
    if (!q) return ofertas;
    return ofertas.filter((o) =>
      [o.cargo, o.familiaCargo, o.ubicacion, o.unidad, o.modalidad, o.descripcion]
        .filter(Boolean)
        .some((campo) => String(campo).toLowerCase().includes(q))
    );
  }, [ofertas, busqueda]);

  return (
    <main className="container py-4">
      <section className="mb-4">
        <p className="text-secondary small mb-1">
          AquaChile · Portal Público de Oportunidades Laborales
        </p>
        <h1 className="h3 fw-bold mb-1">Ofertas Laborales Disponibles</h1>
        <p className="text-secondary mb-0">
          Explora los cargos publicados, revisa el detalle y envía tu postulación adjuntando tu CV.
        </p>
      </section>

      <section className="row g-2 mb-4">
        <div className="col-12 col-md-7">
          <input
            type="text"
            className="form-control"
            placeholder="Buscar por cargo, ubicación o modalidad..."
            value={busqueda}
            onChange={(e) => setBusqueda(e.target.value)}
          />
        </div>
        <div className="col-12 col-md-5">
          <select
            className="form-select"
            value={familia}
            onChange={(e) => setFamilia(e.target.value)}
          >
            <option value="">Todas las categorías / familias</option>
            {FAMILIAS_CARGO.map((fam) => (
              <option key={fam} value={fam}>
                {fam}
              </option>
            ))}
          </select>
        </div>
      </section>

      {error && <div className="alert alert-danger">{error}</div>}

      {loading ? (
        <div className="text-secondary py-4">Cargando ofertas publicadas...</div>
      ) : ofertasFiltradas.length === 0 ? (
        <div className="alert alert-info">
          No hay ofertas publicadas que coincidan con el filtro seleccionado.
        </div>
      ) : (
        <section className="row g-3">
          {ofertasFiltradas.map((oferta) => (
            <div key={oferta.id} className="col-12 col-md-6 col-lg-4">
              <div className="card h-100 shadow-sm border-0">
                <div className="card-body d-flex flex-column">
                  <div className="d-flex justify-content-between align-items-start gap-2 mb-2">
                    <span className="badge text-bg-light border">
                      {oferta.familiaCargo || "General"}
                    </span>
                    <span className="badge text-bg-primary-subtle text-primary-emphasis">
                      {oferta.modalidad || "Presencial"}
                    </span>
                  </div>

                  <h2 className="h5 fw-bold mb-1">{oferta.cargo}</h2>
                  <p className="small text-secondary mb-2">
                    {[oferta.ubicacion, oferta.unidad].filter(Boolean).join(" · ")}
                  </p>

                  <p className="small text-secondary flex-grow-1">
                    {oferta.descripcion || "Sin descripción disponible."}
                  </p>

                  <div className="small mb-3">
                    <div>
                      <strong>Renta / Rango:</strong> {oferta.rangoSalarial || "A convenir"}
                    </div>
                    <div>
                      <strong>Cupos:</strong> {oferta.cupos ?? 1}
                    </div>
                  </div>

                  <div className="d-flex gap-2">
                    <Link
                      to={`/ofertas/${oferta.id}`}
                      className="btn btn-outline-primary btn-sm flex-grow-1"
                    >
                      Ver detalle
                    </Link>
                    <Link
                      to={`/ofertas/${oferta.id}?postular=1`}
                      className="btn btn-primary btn-sm flex-grow-1"
                    >
                      Postular
                    </Link>
                  </div>
                </div>
              </div>
            </div>
          ))}
        </section>
      )}
    </main>
  );
}