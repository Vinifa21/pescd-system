import { BasePage } from './BasePage.js';

// AL.02 - envio do plano de trabalho.
export class WorkPlanPage extends BasePage {
  async abrir(inscricaoId) {
    await this.page.goto(`/aluno/ofertas/${inscricaoId}/plano`);
  }

  get opcoesDeSupervisor() {
    return this.campo('Professor supervisor').locator('option');
  }

  async preencher({ codigo, nome, curso, supervisor }) {
    await this.campo('Código da disciplina').fill(codigo);
    await this.campo('Nome da disciplina').fill(nome);
    await this.campo('Curso da disciplina').fill(curso);
    await this.campo('Professor supervisor').selectOption({ label: supervisor });
  }

  async enviar() {
    await this.page.getByRole('button', { name: 'Enviar plano' }).click();
  }
}
