import { describe, test, expect, vi, beforeEach, afterEach } from "vitest";
import { authApi, agendaApi, solicitudesApi, ofertasApi, postulacionesApi, iaApi } from "./api";
import { clearSession, getToken } from "./auth";

vi.mock("./auth", () => ({
  getToken: vi.fn(),
  clearSession: vi.fn(),
  saveSession: vi.fn(),
}));

describe("Servicios API", () => {
  beforeEach(() => {
    vi.clearAllMocks();
    getToken.mockReturnValue("token-jwt-prueba");
  });

  afterEach(() => {
    vi.unstubAllGlobals();
  });

  test("authApi.login envía POST a /auth/login y retorna datos", async () => {
    const fetchMock = vi.fn().mockResolvedValue({
      ok: true,
      status: 200,
      json: async () => ({
        token: "abc",
        usuario: { id: 1, correo: "camila.soto@acuachile.cl", rol: "ANALISTA_RECLUTAMIENTO" },
      }),
    });
    vi.stubGlobal("fetch", fetchMock);

    const res = await authApi.login("camila.soto@acuachile.cl", "123456");

    expect(fetchMock).toHaveBeenCalledWith(
      expect.stringContaining("/auth/login"),
      expect.objectContaining({
        method: "POST",
        headers: expect.objectContaining({
          "Content-Type": "application/json",
          Authorization: "Bearer token-jwt-prueba",
        }),
      })
    );
    expect(res.token).toBe("abc");
  });

  test("authApi.loginEntraId envía rol por defecto JEFATURA", async () => {
    const fetchMock = vi.fn().mockResolvedValue({
      ok: true,
      status: 200,
      json: async () => ({
        token: "entra-token",
        proveedor: "MICROSOFT_ENTRA_ID_SIMULADO",
        usuario: { id: 0, correo: "jefe@acuachile.cl", rol: "JEFATURA" },
      }),
    });
    vi.stubGlobal("fetch", fetchMock);

    const res = await authApi.loginEntraId({ correo: "jefe@acuachile.cl" });
    const [, opts] = fetchMock.mock.calls[0];
    const body = JSON.parse(opts.body);

    expect(body).toEqual({
      correo: "jefe@acuachile.cl",
      nombre: "",
      rol: "JEFATURA",
    });
    expect(res.proveedor).toBe("MICROSOFT_ENTRA_ID_SIMULADO");
  });

  test("limpia sesión en 401 cuando el endpoint no es /auth/login", async () => {
    const fetchMock = vi.fn().mockResolvedValue({
      ok: false,
      status: 401,
      json: async () => ({ message: "Token expirado" }),
    });
    vi.stubGlobal("fetch", fetchMock);

    await expect(agendaApi.obtener(10)).rejects.toThrow("Token expirado");
    expect(clearSession).toHaveBeenCalledTimes(1);
  });

  test("retorna null en respuestas 204 No Content", async () => {
    const fetchMock = vi.fn().mockResolvedValue({
      ok: true,
      status: 204,
      json: async () => null,
    });
    vi.stubGlobal("fetch", fetchMock);

    const res = await ofertasApi.eliminar(3);
    expect(res).toBeNull();
  });

  test("agendaApi.agendar y reprogramar usan POST y PUT respectivamente", async () => {
    const fetchMock = vi
      .fn()
      .mockResolvedValueOnce({
        ok: true,
        status: 200,
        json: async () => ({ estadoAgenda: "PROGRAMADA", fechaHoraEntrevista: "2026-12-20T10:00:00" }),
      })
      .mockResolvedValueOnce({
        ok: true,
        status: 200,
        json: async () => ({ estadoAgenda: "REPROGRAMADA", fechaHoraEntrevista: "2026-12-21T11:00:00" }),
      });
    vi.stubGlobal("fetch", fetchMock);

    const agendada = await agendaApi.agendar(4, "2026-12-20T10:00:00", 45);
    const reprogramada = await agendaApi.reprogramar(4, "2026-12-21T11:00:00", 60);

    expect(fetchMock.mock.calls[0][1].method).toBe("POST");
    expect(fetchMock.mock.calls[1][1].method).toBe("PUT");
    expect(agendada.estadoAgenda).toBe("PROGRAMADA");
    expect(reprogramada.estadoAgenda).toBe("REPROGRAMADA");
  });

  test("solicitudesApi.listar codifica filtro de estado distinto de Todos", async () => {
    const fetchMock = vi.fn().mockResolvedValue({
      ok: true,
      status: 200,
      json: async () => [],
    });
    vi.stubGlobal("fetch", fetchMock);

    await solicitudesApi.listar("En proceso");
    expect(fetchMock).toHaveBeenCalledWith(
      expect.stringContaining("/solicitudes?estado=En%20proceso"),
      expect.any(Object)
    );
  });

  test("postulacionesApi.crearConCv envía FormData sin forzar Content-Type JSON", async () => {
    const fetchMock = vi.fn().mockResolvedValue({
      ok: true,
      status: 201,
      json: async () => ({ id: 99 }),
    });
    vi.stubGlobal("fetch", fetchMock);

    const archivo = new File(["cv"], "cv.pdf", { type: "application/pdf" });
    await postulacionesApi.crearConCv({
      ofertaId: 1,
      nombreCompleto: "Luis Vera",
      correo: "luis@test.cl",
      telefono: "+56911112222",
      archivoCv: archivo,
    });

    const [, opts] = fetchMock.mock.calls[0];
    expect(opts.body).toBeInstanceOf(FormData);
    expect(opts.headers["Content-Type"]).toBeUndefined();
  });

  test("iaApi.analizarPostulacion consulta el endpoint de análisis IA", async () => {
    const fetchMock = vi.fn().mockResolvedValue({
      ok: true,
      status: 200,
      json: async () => ({ resumen: "Perfil compatible" }),
    });
    vi.stubGlobal("fetch", fetchMock);

    const res = await iaApi.analizarPostulacion(15);
    expect(res.resumen).toBe("Perfil compatible");
    expect(fetchMock).toHaveBeenCalledWith(
      expect.stringContaining("/ia/postulaciones/15/analisis"),
      expect.any(Object)
    );
  });

  test("ofertasApi y solicitudesApi ejecutan listar, crear, actualizar, avanzarEstado y eliminar", async () => {
    const fetchMock = vi.fn().mockResolvedValue({
      ok: true,
      status: 200,
      json: async () => ({ ok: true }),
    });
    vi.stubGlobal("fetch", fetchMock);

    await ofertasApi.listarTodas();
    await ofertasApi.listarPublicas("Operaciones");
    await ofertasApi.obtenerPorId(2);
    await ofertasApi.crear({ titulo: "Operario" });
    await ofertasApi.actualizar(2, { titulo: "Operario Senior" });
    await ofertasApi.cambiarEstado(2, "CERRADA");

    await solicitudesApi.listar("Todos");
    await solicitudesApi.obtenerPorId(8);
    await solicitudesApi.crear({ postulacionId: 3, responsableId: 1 });
    await solicitudesApi.avanzarEstado(8, { estado: "EN_PROCESO" });
    await solicitudesApi.eliminar(8);

    expect(fetchMock).toHaveBeenCalledTimes(11);
  });

  test("postulacionesApi sube archivos y descarga blobs correctamente", async () => {
    const blobMock = new Blob(["contenido-pdf"], { type: "application/pdf" });
    const fetchMock = vi
      .fn()
      .mockResolvedValue({
        ok: true,
        status: 200,
        json: async () => ({ ok: true }),
        blob: async () => blobMock,
      });
    vi.stubGlobal("fetch", fetchMock);

    const archivo = new File(["pdf"], "informe.pdf", { type: "application/pdf" });
    await postulacionesApi.subirInformePsicolaboral(4, archivo);
    await postulacionesApi.subirTranscripcion(4, archivo, true);
    await postulacionesApi.actualizarEstado(4, "APROBADA");
    await postulacionesApi.listarTodas();
    await postulacionesApi.obtenerPorId(4);

    const informeBlob = await postulacionesApi.descargarInformeBlob(4);
    const transcripcionBlob = await postulacionesApi.descargarTranscripcionBlob(4);
    const cvBlob = await postulacionesApi.descargarCvBlob(9);

    expect(informeBlob).toBeInstanceOf(Blob);
    expect(transcripcionBlob).toBeInstanceOf(Blob);
    expect(cvBlob).toBeInstanceOf(Blob);
    expect(postulacionesApi.urlDescargaCv(9)).toContain("/postulaciones/postulantes/9/cv");
  });

  test("lanza error al descargar blob cuando la respuesta HTTP falla", async () => {
    const fetchMock = vi.fn().mockResolvedValue({
      ok: false,
      status: 404,
      blob: async () => new Blob(),
    });
    vi.stubGlobal("fetch", fetchMock);

    await expect(postulacionesApi.descargarCvBlob(999)).rejects.toThrow(
      /No se pudo obtener el CV \(HTTP 404\)/
    );
  });
});