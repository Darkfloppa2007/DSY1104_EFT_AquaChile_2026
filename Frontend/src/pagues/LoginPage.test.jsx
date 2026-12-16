// @vitest-environment jsdom
import { describe, test, expect, vi, beforeEach } from "vitest";
import { render, screen, fireEvent, waitFor } from "@testing-library/react";
import LoginPage from "./LoginPage";
import { authApi } from "../services/api";
import { saveSession } from "../services/auth";

vi.mock("../services/api", () => ({
  authApi: {
    login: vi.fn(),
    loginEntraId: vi.fn(),
  },
}));

vi.mock("../services/auth", () => ({
  saveSession: vi.fn(),
}));

describe("LoginPage", () => {
  beforeEach(() => {
    vi.clearAllMocks();
  });

  test("inicia sesión con formulario tradicional y guarda sesión", async () => {
    const onLoginSuccess = vi.fn();
    const usuario = { id: 1, nombre: "Camila Soto", correo: "camila.soto@acuachile.cl", rol: "JEFATURA" };
    authApi.login.mockResolvedValue({ token: "jwt-1", usuario });

    render(<LoginPage onLoginSuccess={onLoginSuccess} />);

    fireEvent.click(screen.getByRole("button", { name: "Iniciar sesión" }));

    await waitFor(() => {
      expect(authApi.login).toHaveBeenCalledWith("camila.soto@acuachile.cl", "123456");
      expect(saveSession).toHaveBeenCalledWith("jwt-1", usuario);
      expect(onLoginSuccess).toHaveBeenCalledWith(usuario);
    });
  });

  test("inicia sesión con Microsoft Entra ID usando el rol seleccionado", async () => {
    const onLoginSuccess = vi.fn();
    const usuario = { id: 0, nombre: "camila.soto", correo: "camila.soto@acuachile.cl", rol: "EVALUADOR" };
    authApi.loginEntraId.mockResolvedValue({
      token: "jwt-entra",
      proveedor: "MICROSOFT_ENTRA_ID_SIMULADO",
      usuario,
    });

    render(<LoginPage onLoginSuccess={onLoginSuccess} />);

    fireEvent.change(screen.getByRole("combobox"), { target: { value: "EVALUADOR" } });
    fireEvent.click(screen.getByRole("button", { name: "Continuar con Microsoft Entra ID" }));

    await waitFor(() => {
      expect(authApi.loginEntraId).toHaveBeenCalledWith({
        correo: "camila.soto@acuachile.cl",
        nombre: "camila.soto",
        rol: "EVALUADOR",
      });
      expect(saveSession).toHaveBeenCalledWith("jwt-entra", usuario);
      expect(onLoginSuccess).toHaveBeenCalledWith(usuario);
    });
  });

  test("muestra mensaje de error cuando falla Entra ID", async () => {
    authApi.loginEntraId.mockRejectedValue(
      new Error("Acceso Entra ID denegado: dominio no autorizado (acuachile.cl)")
    );

    render(<LoginPage />);

    fireEvent.click(screen.getByRole("button", { name: "Continuar con Microsoft Entra ID" }));

    await waitFor(() => {
      expect(
        screen.getByText(/Acceso Entra ID denegado: dominio no autorizado/i)
      ).toBeInTheDocument();
    });
  });
});