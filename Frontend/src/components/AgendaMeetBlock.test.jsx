// @vitest-environment jsdom
import { describe, test, expect, vi, beforeEach } from "vitest";
import { render, screen, fireEvent, waitFor } from "@testing-library/react";
import AgendaMeetBlock from "./AgendaMeetBlock";
import { agendaApi } from "../services/api";

vi.mock("../services/api", () => ({
  agendaApi: {
    obtener: vi.fn(),
    agendar: vi.fn(),
    reprogramar: vi.fn(),
  },
}));

describe("AgendaMeetBlock", () => {
  beforeEach(() => {
    vi.clearAllMocks();
  });

  test("no renderiza nada si solicitudId no está definido", () => {
    const { container } = render(<AgendaMeetBlock solicitudId={null} />);
    expect(container.firstChild).toBeNull();
  });

  test("carga agenda existente y permite reprogramar en modo edición", async () => {
    agendaApi.obtener.mockResolvedValue({
      estadoAgenda: "PROGRAMADA",
      modoCalendario: "SIMULADO",
      fechaHoraEntrevista: "2026-12-20T10:00:00",
      googleMeetUrl: "https://meet.google.com/abc-defg-hij",
      googleEventId: "evt-123",
    });
    agendaApi.reprogramar.mockResolvedValue({
      estadoAgenda: "REPROGRAMADA",
      modoCalendario: "SIMULADO",
      fechaHoraEntrevista: "2026-12-22T14:30:00",
      googleMeetUrl: "https://meet.google.com/abc-defg-hij",
      googleEventId: "evt-123",
    });

    render(<AgendaMeetBlock solicitudId={12} esSoloLectura={false} />);

    await waitFor(() => {
      expect(screen.getByText("https://meet.google.com/abc-defg-hij")).toBeInTheDocument();
      expect(screen.getByRole("button", { name: "Reprogramar" })).toBeInTheDocument();
    });

    fireEvent.click(screen.getByRole("button", { name: "Reprogramar" }));

    await waitFor(() => {
      expect(agendaApi.reprogramar).toHaveBeenCalledWith(12, "2026-12-20T10:00:00", 45);
      expect(
        screen.getByText("Entrevista reprogramada en Google Calendar / Meet.")
      ).toBeInTheDocument();
    });
  });

  test("muestra mensaje de solo lectura y oculta formulario cuando esSoloLectura es true", async () => {
    agendaApi.obtener.mockResolvedValue({
      estadoAgenda: "SIN_AGENDAR",
      modoCalendario: "SIMULADO",
    });

    render(<AgendaMeetBlock solicitudId={7} esSoloLectura={true} />);

    await waitFor(() => {
      expect(
        screen.getByText(/Modo solo lectura activo: la programación o reprogramación/i)
      ).toBeInTheDocument();
    });
    expect(screen.queryByRole("button", { name: /Agendar|Reprogramar/i })).toBeNull();
  });

  test("muestra alerta de error si falla la consulta inicial", async () => {
    agendaApi.obtener.mockRejectedValue(new Error("Fallo de red en agenda"));

    render(<AgendaMeetBlock solicitudId={9} />);

    await waitFor(() => {
      expect(screen.getByText("Fallo de red en agenda")).toBeInTheDocument();
    });
  });
});