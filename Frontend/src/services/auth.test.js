// @vitest-environment jsdom
import { describe, test, expect, beforeEach } from "vitest";
import {
  saveSession,
  getToken,
  getCurrentUser,
  clearSession,
  isAuthenticated,
} from "./auth";

describe("Servicio de sesión (auth.js)", () => {
  beforeEach(() => {
    sessionStorage.clear();
  });

  test("guarda y recupera token y usuario desde sessionStorage", () => {
    const usuario = {
      id: 1,
      nombre: "Camila Soto",
      correo: "camila.soto@acuachile.cl",
      rol: "JEFATURA",
    };

    expect(isAuthenticated()).toBe(false);
    expect(getToken()).toBeNull();
    expect(getCurrentUser()).toBeNull();

    saveSession("jwt-token-123", usuario);

    expect(isAuthenticated()).toBe(true);
    expect(getToken()).toBe("jwt-token-123");
    expect(getCurrentUser()).toEqual(usuario);
  });

  test("limpia la sesión correctamente con clearSession", () => {
    saveSession("jwt-token-456", { correo: "test@acuachile.cl", rol: "EVALUADOR" });
    expect(isAuthenticated()).toBe(true);

    clearSession();

    expect(isAuthenticated()).toBe(false);
    expect(getToken()).toBeNull();
    expect(getCurrentUser()).toBeNull();
  });
});