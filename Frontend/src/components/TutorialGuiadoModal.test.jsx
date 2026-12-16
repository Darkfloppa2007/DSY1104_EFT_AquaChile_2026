import { render, screen, fireEvent } from "@testing-library/react";
import { describe, it, expect, vi } from "vitest";
import TutorialGuiadoModal from "./TutorialGuiadoModal";

describe("TutorialGuiadoModal", () => {
  it("no renderiza nada cuando visible es false", () => {
    const { container } = render(
      <TutorialGuiadoModal visible={false} rol="EVALUADOR" onCerrar={() => {}} />
    );
    expect(container.firstChild).toBeNull();
  });

  it("permite avanzar, retroceder y finalizar el recorrido según el rol", () => {
    const onCerrar = vi.fn();
    render(<TutorialGuiadoModal visible={true} rol="JEFATURA" onCerrar={onCerrar} />);

    expect(screen.getByText(/Bienvenido al Dashboard de Jefatura/i)).toBeInTheDocument();
    expect(screen.getByText(/Paso 1 de 3/i)).toBeInTheDocument();

    fireEvent.click(screen.getByRole("button", { name: /Siguiente/i }));
    expect(screen.getByText(/Indicadores clave y carga de trabajo/i)).toBeInTheDocument();

    fireEvent.click(screen.getByRole("button", { name: /Anterior/i }));
    expect(screen.getByText(/Paso 1 de 3/i)).toBeInTheDocument();

    fireEvent.click(screen.getByRole("button", { name: /Siguiente/i }));
    fireEvent.click(screen.getByRole("button", { name: /Siguiente/i }));
    fireEvent.click(screen.getByRole("button", { name: /Finalizar tutorial/i }));
    expect(onCerrar).toHaveBeenCalledTimes(1);
  });
});